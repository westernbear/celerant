package io.github.westernbear.celerant.client.scene;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Saves and loads scene presets under {@code celerant/scenes/}.
 */
public final class ScenePresetStore {
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,64}");

	private ScenePresetStore() {
	}

	public static String validateName(String name) {
		if (name == null || !NAME.matcher(name).matches()) {
			throw new IllegalArgumentException("scene name must be 1-64 letters, digits, '_' or '-'");
		}
		return name;
	}

	public static Path scenesDir(Path gameDirectory) throws IOException {
		Path root = gameDirectory.toAbsolutePath().normalize();
		Path celerant = root.resolve("celerant");
		if (Files.isSymbolicLink(celerant)) {
			throw new IOException("celerant directory may not be a symbolic link");
		}
		Files.createDirectories(celerant);
		Path scenes = celerant.resolve("scenes");
		if (Files.isSymbolicLink(scenes)) {
			throw new IOException("scene directory may not be a symbolic link");
		}
		Files.createDirectories(scenes);
		return scenes;
	}

	public static Path scenePath(Path gameDirectory, String name) throws IOException {
		validateName(name);
		Path dir = scenesDir(gameDirectory);
		Path path = dir.resolve(name + ".json").normalize();
		if (!path.startsWith(dir)) {
			throw new IOException("scene path escapes celerant/scenes");
		}
		return path;
	}

	public static JsonObject toJson(SceneState state) {
		SceneState value = state == null ? SceneState.defaults() : state;
		JsonObject root = new JsonObject();
		root.addProperty("version", 1);
		root.addProperty("model", value.model());
		root.addProperty("scale", value.scale());
		if (value.position() != null) {
			JsonArray position = new JsonArray();
			for (double coordinate : value.position()) {
				position.add(coordinate);
			}
			root.add("position", position);
		}
		root.addProperty("expression", value.expression());
		root.addProperty("expressionWeight", value.expressionWeight());
		root.addProperty("avatarEnabled", value.avatarEnabled());
		root.addProperty("toonEnabled", value.toonEnabled());
		root.addProperty("toonStyle", value.toonStyle());
		root.addProperty("locomotionEnabled", value.locomotionEnabled());
		root.addProperty("breathingEnabled", value.breathingEnabled());
		root.addProperty("swayingEnabled", value.swayingEnabled());
		root.addProperty("springBoneEnabled", value.springBoneEnabled());
		root.addProperty("windX", value.windX());
		root.addProperty("windY", value.windY());
		root.addProperty("windZ", value.windZ());
		return root;
	}

	public static SceneState fromJson(JsonObject root) {
		if (root == null) {
			return SceneState.defaults();
		}
		SceneState defaults = SceneState.defaults();
		double[] position = null;
		if (root.has("position") && root.get("position").isJsonArray()) {
			JsonArray array = root.getAsJsonArray("position");
			if (array.size() == 3) {
				double[] parsed = new double[3];
				boolean valid = true;
				for (int i = 0; i < 3; i++) {
					JsonElement element = array.get(i);
					if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
						valid = false;
						break;
					}
					double coordinate = element.getAsDouble();
					if (!Double.isFinite(coordinate)) {
						valid = false;
						break;
					}
					parsed[i] = coordinate;
				}
				if (valid) {
					position = parsed;
				}
			}
		}
		return new SceneState(
			string(root, "model", defaults.model()),
			number(root, "scale", defaults.scale()),
			position,
			string(root, "expression", defaults.expression()),
			number(root, "expressionWeight", defaults.expressionWeight()),
			bool(root, "avatarEnabled", defaults.avatarEnabled()),
			bool(root, "toonEnabled", defaults.toonEnabled()),
			string(root, "toonStyle", defaults.toonStyle()),
			bool(root, "locomotionEnabled", defaults.locomotionEnabled()),
			bool(root, "breathingEnabled", defaults.breathingEnabled()),
			bool(root, "swayingEnabled", defaults.swayingEnabled()),
			bool(root, "springBoneEnabled", defaults.springBoneEnabled()),
			number(root, "windX", defaults.windX()),
			number(root, "windY", defaults.windY()),
			number(root, "windZ", defaults.windZ()));
	}

	public static void save(Path gameDirectory, String name, SceneState state) throws IOException {
		Path path = scenePath(gameDirectory, name);
		String json = new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(toJson(state));
		Files.writeString(path, json, StandardCharsets.UTF_8);
	}

	public static SceneState load(Path gameDirectory, String name) throws IOException {
		Path path = scenePath(gameDirectory, name);
		if (!Files.isRegularFile(path)) {
			throw new IOException("scene not found: " + name);
		}
		String json = Files.readString(path, StandardCharsets.UTF_8);
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		return fromJson(root);
	}

	public static List<String> list(Path gameDirectory) throws IOException {
		Path dir = scenesDir(gameDirectory);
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

	private static String string(JsonObject root, String key, String fallback) {
		if (!root.has(key) || !root.get(key).isJsonPrimitive()) {
			return fallback;
		}
		try {
			return root.get(key).getAsString();
		} catch (RuntimeException exception) {
			return fallback;
		}
	}

	private static float number(JsonObject root, String key, float fallback) {
		if (!root.has(key) || !root.get(key).isJsonPrimitive()
			|| !root.get(key).getAsJsonPrimitive().isNumber()) {
			return fallback;
		}
		float value = root.get(key).getAsFloat();
		return Float.isFinite(value) ? value : fallback;
	}

	private static boolean bool(JsonObject root, String key, boolean fallback) {
		if (!root.has(key) || !root.get(key).isJsonPrimitive()
			|| !root.get(key).getAsJsonPrimitive().isBoolean()) {
			return fallback;
		}
		return root.get(key).getAsBoolean();
	}
}
