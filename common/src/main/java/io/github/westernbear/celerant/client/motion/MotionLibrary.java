package io.github.westernbear.celerant.client.motion;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Stores motion clips as JSON under {@code celerant/motions/}.
 */
public final class MotionLibrary {
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,64}");

	private MotionLibrary() {
	}

	public static String validateName(String name) {
		if (name == null || !NAME.matcher(name).matches()) {
			throw new IllegalArgumentException("motion name must be 1-64 letters, digits, '_' or '-'");
		}
		return name;
	}

	public static Path motionsDir(Path gameDirectory) throws IOException {
		Path root = gameDirectory.toAbsolutePath().normalize();
		Path celerant = root.resolve("celerant");
		if (Files.isSymbolicLink(celerant)) {
			throw new IOException("celerant directory may not be a symbolic link");
		}
		Files.createDirectories(celerant);
		Path motions = celerant.resolve("motions");
		if (Files.isSymbolicLink(motions)) {
			throw new IOException("motion directory may not be a symbolic link");
		}
		Files.createDirectories(motions);
		return motions;
	}

	public static Path motionPath(Path gameDirectory, String name) throws IOException {
		validateName(name);
		Path dir = motionsDir(gameDirectory);
		Path path = dir.resolve(name + ".json").normalize();
		if (!path.startsWith(dir)) {
			throw new IOException("motion path escapes celerant/motions");
		}
		return path;
	}

	public static void save(Path gameDirectory, MotionClip clip) throws IOException {
		if (clip == null) {
			throw new IOException("no motion clip to save");
		}
		Path path = motionPath(gameDirectory, clip.name());
		String json = new GsonBuilder().setPrettyPrinting().create().toJson(clip.toJson());
		Files.writeString(path, json, StandardCharsets.UTF_8);
	}

	public static MotionClip load(Path gameDirectory, String name) throws IOException {
		Path path = motionPath(gameDirectory, name);
		if (!Files.isRegularFile(path)) {
			throw new IOException("motion not found: " + name);
		}
		String json = Files.readString(path, StandardCharsets.UTF_8);
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		return MotionClip.fromJson(root);
	}

	public static List<String> list(Path gameDirectory) throws IOException {
		Path dir = motionsDir(gameDirectory);
		List<String> names = new ArrayList<>();
		try (var stream = Files.list(dir)) {
			stream.filter(Files::isRegularFile)
				.map(path -> path.getFileName().toString())
				.filter(file -> file.endsWith(".json"))
				.map(file -> file.substring(0, file.length() - ".json".length()))
				.filter(name -> NAME.matcher(name).matches())
				.sorted(Comparator.naturalOrder())
				.forEach(names::add);
		}
		return names;
	}
}
