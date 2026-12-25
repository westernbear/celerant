package io.github.westernbear.celerant.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.modularmods.mcgltf.Constants;

/**
 * The checks a model file has to pass before its content is trusted: it lies inside its own folder,
 * has a sane size and container, and refers to nothing outside itself. Avatars and props share them.
 */
final class ModelFiles {
	private static final int GLB_MAGIC = 0x46546C67;
	private static final int GLB_JSON = 0x4E4F534A;

	private ModelFiles() {
	}

	/** Finds {@code fileName} in {@code celerant/<kind>s}, creating that folder when it is missing. */
	static Path resolve(Path gameDirectory, String kind, String fileName, String... suffixes) throws IOException {
		if (fileName == null || fileName.isBlank()) {
			throw new IOException(kind + " file is empty");
		}
		Path relative;
		try {
			relative = Path.of(fileName.trim());
		} catch (InvalidPathException exception) {
			throw new IOException("invalid " + kind + " path", exception);
		}
		if (relative.isAbsolute()
			|| Stream.of(suffixes).noneMatch(relative.toString().toLowerCase(Locale.ROOT)::endsWith)) {
			throw new IOException("only relative " + String.join(", ", suffixes) + " paths are allowed");
		}

		Path gameRoot = gameDirectory.toAbsolutePath().normalize().toRealPath();
		Path celerant = gameRoot.resolve("celerant");
		if (Files.isSymbolicLink(celerant)) {
			throw new IOException("celerant directory may not be a symbolic link");
		}
		Files.createDirectories(celerant);
		Path folder = celerant.resolve(kind + "s");
		if (Files.isSymbolicLink(folder)) {
			throw new IOException(kind + " directory may not be a symbolic link");
		}
		Files.createDirectories(folder);
		Path root = folder.toRealPath();
		if (!root.startsWith(gameRoot)) {
			throw new IOException(kind + " directory escapes the game directory");
		}

		Path candidate = root.resolve(relative).normalize();
		if (!candidate.startsWith(root)) {
			throw new IOException(kind + " path escapes celerant/" + kind + "s");
		}
		Path file = candidate.toRealPath();
		if (!file.startsWith(root) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
			throw new IOException(kind + " is not a regular file inside celerant/" + kind + "s");
		}
		return file;
	}

	static byte[] read(Path path, String kind, int maxMegabytes) throws IOException {
		try (SeekableByteChannel channel = Files.newByteChannel(path, StandardOpenOption.READ)) {
			long size = channel.size();
			if (size <= 0 || size > maxMegabytes * 1024L * 1024L) {
				throw new IOException(kind + " must be between 1 byte and " + maxMegabytes + " MiB");
			}
			byte[] data = new byte[(int) size];
			ByteBuffer destination = ByteBuffer.wrap(data);
			while (destination.hasRemaining()) {
				if (channel.read(destination) < 0) {
					throw new IOException(kind + " changed while loading");
				}
			}
			if (channel.read(ByteBuffer.allocate(1)) >= 0) {
				throw new IOException(kind + " grew beyond the checked size");
			}
			return data;
		}
	}

	static JsonObject glbJson(byte[] data) throws IOException {
		if (data.length < 20) {
			throw new IOException("not a GLB/VRM file");
		}
		ByteBuffer header = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
		if (header.getInt(0) != GLB_MAGIC || header.getInt(4) != 2
			|| Integer.toUnsignedLong(header.getInt(8)) != data.length) {
			throw new IOException("invalid GLB 2.0 header");
		}
		int jsonLength = header.getInt(12);
		if (jsonLength < 2 || header.getInt(16) != GLB_JSON || jsonLength > data.length - 20) {
			throw new IOException("invalid GLB JSON chunk");
		}
		int jsonEnd = 20 + jsonLength;
		while (jsonEnd > 20 && (data[jsonEnd - 1] == 0 || Character.isWhitespace(data[jsonEnd - 1]))) {
			jsonEnd--;
		}
		JsonElement root = JsonParser.parseString(new String(data, 20, jsonEnd - 20, StandardCharsets.UTF_8));
		if (!root.isJsonObject()) {
			throw new IOException("GLB JSON root is not an object");
		}
		return root.getAsJsonObject();
	}

	static void requireSelfContained(JsonObject root, Set<String> supportedExtensions) throws IOException {
		if (root.get("extensionsRequired") instanceof JsonArray required) {
			for (JsonElement element : required) {
				if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
					throw new IOException("invalid required glTF extension name");
				}
				if (!supportedExtensions.contains(element.getAsString())) {
					throw new IOException("unsupported required glTF extension: " + element.getAsString());
				}
			}
		}
		for (String kind : new String[] {"buffer", "image"}) {
			if (!(root.get(kind + "s") instanceof JsonArray resources)) {
				continue;
			}
			for (JsonElement element : resources) {
				if (!(element instanceof JsonObject resource)) {
					throw new IOException("invalid " + kind + " entry");
				}
				boolean external = resource.get("uri") instanceof JsonElement uri && !uri.isJsonNull()
					&& !(uri.isJsonPrimitive() && uri.getAsString().startsWith("data:"));
				if (external || resource.get("extras") instanceof JsonObject extras
					&& extras.has(Constants.RESOURCE_LOCATION)) {
					throw new IOException("external " + kind + " resources are not allowed");
				}
			}
		}
	}
}
