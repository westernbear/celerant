package io.github.westernbear.celerant.client.toon;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Undoes the style that Celerant 1.6.0 and earlier wrote into a model's toon profile.
 *
 * <p>Styles are applied while rendering now, so a profile only describes its model. Without this, the
 * numbers an old style left behind would be multiplied by the current one.</p>
 */
public final class ToonStyleProfile {
	/** The material fields those versions changed and recorded in {@code celerantStyleBase}. */
	private static final List<String> MATERIAL_KEYS = List.of(
		"shadowOffset", "shadowSmoothness", "rimOffset", "rimThreshold", "rimIntensity", "rimPower",
		"outlineWidth", "blushIntensity", "faceShadowStrength", "faceShadowOffset", "nonMetalSpecular", "metalSpecular",
		"specularShininess");

	private ToonStyleProfile() {
	}

	/** Restores the recorded values; a profile without a record is left untouched. */
	public static void restoreBaseline(Path profile) throws IOException {
		JsonObject root;
		try (Reader reader = Files.newBufferedReader(profile, StandardCharsets.UTF_8)) {
			JsonElement parsed = JsonParser.parseReader(reader);
			if (!parsed.isJsonObject()) {
				throw new IOException("Toon profile root must be a JSON object");
			}
			root = parsed.getAsJsonObject();
		}
		if (!(root.get("celerantStyleBase") instanceof JsonObject base)) {
			return;
		}
		restore(root, base, "lightDirectionMultiplier");
		if (root.get("materials") instanceof JsonArray materials
			&& base.get("materials") instanceof JsonArray recorded) {
			for (int index = 0; index < Math.min(materials.size(), recorded.size()); index++) {
				if (materials.get(index) instanceof JsonObject material
					&& recorded.get(index) instanceof JsonObject values) {
					MATERIAL_KEYS.forEach(key -> restore(material, values, key));
				}
			}
		}
		root.remove("celerantStyle");
		root.remove("celerantStyleBase");
		Files.writeString(profile, root + System.lineSeparator(), StandardCharsets.UTF_8);
	}

	private static void restore(JsonObject target, JsonObject base, String key) {
		if (base.has(key)) {
			target.add(key, base.get(key));
		} else {
			target.remove(key);
		}
	}
}
