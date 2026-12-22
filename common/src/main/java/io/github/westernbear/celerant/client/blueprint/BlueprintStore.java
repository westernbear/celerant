package io.github.westernbear.celerant.client.blueprint;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads declarative Blueprint rule files from {@code celerant/blueprints/}.
 */
public final class BlueprintStore {
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,64}");

	private BlueprintStore() {
	}

	public static String validateName(String name) {
		if (name == null || !NAME.matcher(name).matches()) {
			throw new IllegalArgumentException("blueprint name must be 1-64 letters, digits, '_' or '-'");
		}
		return name;
	}

	public static Path blueprintsDir(Path gameDirectory) throws IOException {
		Path root = gameDirectory.toAbsolutePath().normalize();
		Path celerant = root.resolve("celerant");
		if (Files.isSymbolicLink(celerant)) {
			throw new IOException("celerant directory may not be a symbolic link");
		}
		Files.createDirectories(celerant);
		Path blueprints = celerant.resolve("blueprints");
		if (Files.isSymbolicLink(blueprints)) {
			throw new IOException("blueprint directory may not be a symbolic link");
		}
		Files.createDirectories(blueprints);
		return blueprints;
	}

	public static Path blueprintPath(Path gameDirectory, String name) throws IOException {
		validateName(name);
		Path dir = blueprintsDir(gameDirectory);
		Path path = dir.resolve(name + ".json").normalize();
		if (!path.startsWith(dir)) {
			throw new IOException("blueprint path escapes celerant/blueprints");
		}
		return path;
	}

	public static List<String> list(Path gameDirectory) throws IOException {
		Path dir = blueprintsDir(gameDirectory);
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

	public static Blueprint load(Path gameDirectory, String name) throws IOException {
		Path path = blueprintPath(gameDirectory, name);
		if (!Files.isRegularFile(path)) {
			throw new IOException("blueprint not found: " + name);
		}
		String json = Files.readString(path, StandardCharsets.UTF_8);
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		return parse(name, root);
	}

	public static JsonObject toJson(Blueprint blueprint) {
		JsonObject root = new JsonObject();
		root.addProperty("version", 1);
		root.addProperty("name", blueprint.name());
		JsonArray rules = new JsonArray();
		for (Blueprint.Rule rule : blueprint.rules()) {
			JsonObject ruleJson = new JsonObject();
			JsonObject trigger = new JsonObject();
			trigger.addProperty("type", rule.trigger().type());
			if (!rule.trigger().match().isEmpty()) {
				trigger.addProperty("match", rule.trigger().match());
			}
			if ("interval".equals(rule.trigger().type())) {
				trigger.addProperty("seconds", rule.trigger().seconds());
			}
			ruleJson.add("trigger", trigger);
			JsonArray actions = new JsonArray();
			for (Blueprint.Action action : rule.actions()) {
				JsonObject actionJson = new JsonObject();
				actionJson.addProperty("type", action.type());
				if (!action.text().isEmpty()) {
					actionJson.addProperty("name", action.text());
				}
				if (action.type().equals("wind")) {
					actionJson.addProperty("x", action.a());
					actionJson.addProperty("y", action.b());
					actionJson.addProperty("z", action.c());
				} else if (action.a() != 0.0F || action.b() != 0.0F || action.c() != 0.0F) {
					actionJson.addProperty("a", action.a());
					actionJson.addProperty("b", action.b());
					actionJson.addProperty("c", action.c());
				}
				actions.add(actionJson);
			}
			ruleJson.add("actions", actions);
			rules.add(ruleJson);
		}
		root.add("rules", rules);
		return root;
	}

	public static void save(Path gameDirectory, Blueprint blueprint) throws IOException {
		validateName(blueprint.name());
		Path path = blueprintPath(gameDirectory, blueprint.name());
		String json = new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(toJson(blueprint));
		Files.writeString(path, json, StandardCharsets.UTF_8);
	}

	public static Blueprint appendRule(Path gameDirectory, String name, Blueprint.Rule rule) throws IOException {
		Path path = blueprintPath(gameDirectory, name);
		Blueprint existing = Files.isRegularFile(path) ? load(gameDirectory, name) : new Blueprint(name, List.of());
		List<Blueprint.Rule> rules = new ArrayList<>(existing.rules());
		rules.add(rule);
		Blueprint updated = new Blueprint(existing.name(), List.copyOf(rules));
		save(gameDirectory, updated);
		return updated;
	}

	public static boolean delete(Path gameDirectory, String name) throws IOException {
		return Files.deleteIfExists(blueprintPath(gameDirectory, name));
	}

	public static List<Blueprint> loadAll(Path gameDirectory) throws IOException {
		List<Blueprint> blueprints = new ArrayList<>();
		for (String name : list(gameDirectory)) {
			try {
				blueprints.add(load(gameDirectory, name));
			} catch (IOException | RuntimeException ignored) {
				// A malformed file must not prevent the other blueprints from loading.
			}
		}
		return blueprints;
	}

	public static Blueprint parse(String fallbackName, JsonObject root) {
		if (root == null) {
			return new Blueprint(fallbackName, List.of());
		}
		String name = string(root, "name", fallbackName);
		List<Blueprint.Rule> rules = new ArrayList<>();
		if (root.has("rules") && root.get("rules").isJsonArray()) {
			JsonArray array = root.getAsJsonArray("rules");
			for (JsonElement element : array) {
				if (!element.isJsonObject()) {
					continue;
				}
				Blueprint.Rule rule = parseRule(element.getAsJsonObject());
				if (rule != null) {
					rules.add(rule);
				}
			}
		}
		return new Blueprint(name, List.copyOf(rules));
	}

	private static Blueprint.Rule parseRule(JsonObject json) {
		JsonObject triggerJson = json.has("trigger") && json.get("trigger").isJsonObject()
			? json.getAsJsonObject("trigger") : null;
		if (triggerJson == null) {
			return null;
		}
		String type = string(triggerJson, "type", "manual").trim().toLowerCase(Locale.ROOT);
		if (!type.equals("chat") && !type.equals("interval") && !type.equals("manual")
				&& !type.equals("redeem")) {
			return null;
		}
		String match = string(triggerJson, "match", "");
		if (match.isBlank()) {
			match = string(triggerJson, "contains", "");
		}
		double seconds = number(triggerJson, "seconds", number(triggerJson, "interval", 1.0));
		if (type.equals("interval") && (!Double.isFinite(seconds) || seconds <= 0.0)) {
			return null;
		}
		List<Blueprint.Action> actions = new ArrayList<>();
		if (json.has("actions") && json.get("actions").isJsonArray()) {
			for (JsonElement element : json.getAsJsonArray("actions")) {
				if (!element.isJsonObject()) {
					continue;
				}
				JsonObject actionJson = element.getAsJsonObject();
				String actionType = string(actionJson, "type", "").trim().toLowerCase(Locale.ROOT);
				if (actionType.isEmpty()) {
					continue;
				}
				String text = string(actionJson, "name", string(actionJson, "text", ""));
				if (text.isBlank()) {
					text = string(actionJson, "id", "");
				}
				float a = number(actionJson, "a", number(actionJson, "weight", 0.0F));
				float b = number(actionJson, "b", 0.0F);
				float c = number(actionJson, "c", 0.0F);
				if (actionType.equals("wind")) {
					a = number(actionJson, "x", a);
					b = number(actionJson, "y", b);
					c = number(actionJson, "z", c);
				}
				actions.add(new Blueprint.Action(actionType, text.trim(), a, b, c));
			}
		}
		return new Blueprint.Rule(new Blueprint.Trigger(type, match, seconds), List.copyOf(actions));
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

	private static double number(JsonObject root, String key, double fallback) {
		if (!root.has(key) || !root.get(key).isJsonPrimitive()
			|| !root.get(key).getAsJsonPrimitive().isNumber()) {
			return fallback;
		}
		double value = root.get(key).getAsDouble();
		return Double.isFinite(value) ? value : fallback;
	}
}
