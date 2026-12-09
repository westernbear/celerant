package io.github.westernbear.celerant.client.toon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ToonStyleProfileTest {
	@TempDir
	Path tempDir;

	@Test
	void genshinStyleIsNoOp() throws IOException {
		Path profile = profile();
		String before = Files.readString(profile, StandardCharsets.UTF_8);

		ToonStyleProfile.apply(profile, ToonStyle.GENSHIN);

		assertEquals(before, Files.readString(profile, StandardCharsets.UTF_8));
	}

	@Test
	void zenlessZoneZeroTunesExistingShaderFieldsWithoutRewritingMaterialData() throws IOException {
		Path profile = profile();

		ToonStyleProfile.apply(profile, ToonStyle.ZENLESS_ZONE_ZERO);
		JsonObject root = read(profile);
		JsonObject material = root.getAsJsonArray("materials").get(0).getAsJsonObject();

		assertEquals("zenless-zone-zero", root.get("celerantStyle").getAsString());
		assertEquals(1.0, root.getAsJsonArray("lightDirectionMultiplier").get(0).getAsDouble());
		assertEquals(0.70, root.getAsJsonArray("lightDirectionMultiplier").get(1).getAsDouble());
		assertEquals(0.05, material.get("shadowOffset").getAsDouble());
		assertEquals(0.216, material.get("shadowSmoothness").getAsDouble());
		assertTrue(material.get("rimIntensity").getAsDouble() > 0.45);
		assertEquals(4.0, material.get("rimPower").getAsDouble());
		assertEquals(0.2925, material.get("blushIntensity").getAsDouble(), 1.0E-9);
		assertEquals(1.0, material.get("faceShadowStrength").getAsDouble());
		assertEquals(1.0, material.get("baseColorFactor").getAsJsonArray().get(0).getAsDouble());
		assertEquals("face.png", material.get("faceLightMap").getAsString());
		assertEquals("shadow.png", material.get("faceShadow").getAsString());
		assertEquals("authored-ramp.png", material.get("rampTexture").getAsString());
		assertEquals("authored-normal.png", material.get("normalTexture").getAsString());
		assertEquals("unknown-value", material.get("unknownFutureField").getAsString());
		assertEquals("unknown-root", root.get("unknownRootField").getAsString());
		assertEquals(2, root.get("version").getAsInt());
	}

	@Test
	void endfieldSoftensBandsAndStrengthensRimWithoutClippingAlbedo() throws IOException {
		Path profile = profile();

		ToonStyleProfile.apply(profile, ToonStyle.ENDFIELD);
		JsonObject root = read(profile);
		JsonObject material = root.getAsJsonArray("materials").get(0).getAsJsonObject();

		assertEquals("endfield", root.get("celerantStyle").getAsString());
		assertEquals(0.90, root.getAsJsonArray("lightDirectionMultiplier").get(1).getAsDouble());
		assertEquals(0.495, material.get("shadowSmoothness").getAsDouble());
		assertTrue(material.get("shadowSmoothness").getAsDouble() > 0.30);
		assertTrue(material.get("rimIntensity").getAsDouble() > 0.45);
		assertTrue(material.get("rimPower").getAsDouble() < 5.0);
		assertTrue(material.get("outlineWidth").getAsDouble() < 0.90);
		assertEquals(0.58, material.get("faceShadowStrength").getAsDouble());
		assertEquals(-0.18, material.get("faceShadowOffset").getAsDouble());
		assertEquals(1.0, material.get("baseColorFactor").getAsJsonArray().get(0).getAsDouble());
		assertFalse(root.has("baseColorScale") && root.get("baseColorScale").getAsDouble() != 1.0);
	}

	@Test
	void switchingStylesRestoresTheRecordedBaseline() throws IOException {
		Path profile = profile();

		ToonStyleProfile.apply(profile, ToonStyle.ENDFIELD);
		ToonStyleProfile.apply(profile, ToonStyle.ZENLESS_ZONE_ZERO);
		JsonObject root = read(profile);
		JsonObject material = root.getAsJsonArray("materials").get(0).getAsJsonObject();

		assertEquals("zenless-zone-zero", root.get("celerantStyle").getAsString());
		assertEquals(0.70, root.getAsJsonArray("lightDirectionMultiplier").get(1).getAsDouble());
		assertEquals(0.05, material.get("shadowOffset").getAsDouble());
		assertEquals(0.216, material.get("shadowSmoothness").getAsDouble());
		assertEquals(4.0, material.get("rimPower").getAsDouble());
		assertTrue(root.has("celerantStyleBase"));

		ToonStyleProfile.apply(profile, ToonStyle.GENSHIN);
		root = read(profile);
		material = root.getAsJsonArray("materials").get(0).getAsJsonObject();

		assertFalse(root.has("celerantStyle"));
		assertFalse(root.has("celerantStyleBase"));
		assertEquals(0.55, root.getAsJsonArray("lightDirectionMultiplier").get(1).getAsDouble());
		assertEquals(0.0, material.get("shadowOffset").getAsDouble());
		assertEquals(0.30, material.get("shadowSmoothness").getAsDouble());
		assertEquals(5.0, material.get("rimPower").getAsDouble());
		assertFalse(material.has("faceShadowOffset"));
		assertEquals("authored-ramp.png", material.get("rampTexture").getAsString());
	}

	@Test
	void styleParsingAcceptsIdsAliasesAndFallsBackToGenshin() {
		assertEquals(ToonStyle.GENSHIN, ToonStyle.fromSetting(null));
		assertEquals(ToonStyle.GENSHIN, ToonStyle.fromSetting(" "));
		assertEquals(ToonStyle.GENSHIN, ToonStyle.fromSetting("not-a-style"));
		assertEquals(ToonStyle.ZENLESS_ZONE_ZERO, ToonStyle.fromSetting("zenless-zone-zero"));
		assertEquals(ToonStyle.ZENLESS_ZONE_ZERO, ToonStyle.fromSetting("ZZZ"));
		assertEquals(ToonStyle.GENSHIN, ToonStyle.fromSetting("명조"));
		assertEquals(ToonStyle.ENDFIELD, ToonStyle.fromSetting("endfield"));
		assertEquals(ToonStyle.ENDFIELD, ToonStyle.fromSetting("Arknights Endfield"));
		assertEquals(ToonStyle.ENDFIELD, ToonStyle.fromSetting("엔드필드"));
	}

	private Path profile() throws IOException {
		Path path = tempDir.resolve("model.vrm.toon.json");
		Files.writeString(path, """
			{
			  "version": 2,
			  "unknownRootField": "unknown-root",
			  "lightDirectionMultiplier": [1.0, 0.55, 1.0],
			  "smoothNormals": "generate",
			  "smoothNormalAngle": 180.0,
			  "baseColorScale": 1.0,
			  "head": {"forward": [0.0, 0.0, -1.0], "right": [1.0, 0.0, 0.0]},
			  "materials": [{
			    "index": 0,
			    "face": true,
			    "directionalFaceSdf": true,
			    "faceLightMap": "face.png",
			    "faceShadow": "shadow.png",
			    "rampTexture": "authored-ramp.png",
			    "normalTexture": "authored-normal.png",
			    "lightMap": "authored-light.png",
			    "baseColorFactor": [1.0, 1.0, 1.0, 1.0],
			    "shadeColor": [1.0, 1.0, 1.0, 1.0],
			    "outlineColor": [0.1, 0.1, 0.1, 1.0],
			    "rimColor": [1.0, 1.0, 1.0, 1.0],
			    "shadowOffset": 0.0,
			    "shadowSmoothness": 0.30,
			    "rimOffset": 4.0,
			    "rimThreshold": 0.15,
			    "rimIntensity": 0.45,
			    "rimPower": 5.0,
			    "outlineWidth": 0.90,
			    "blushIntensity": 0.45,
			    "faceShadowStrength": 1.0,
			    "unknownFutureField": "unknown-value"
			  }]
			}
			""", StandardCharsets.UTF_8);
		return path;
	}

	private static JsonObject read(Path path) throws IOException {
		return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
	}
}
