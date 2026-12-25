package io.github.westernbear.celerant.client.toon;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ToonStyleProfileTest {
	@TempDir
	Path tempDir;

	@Test
	void aProfileStyledByAnEarlierVersionGetsItsOwnValuesBack() throws IOException {
		Path profile = tempDir.resolve("model.vrm.toon.json");
		// As 1.6.0 wrote it for Endfield: faceShadowOffset was added, the other numbers were scaled.
		Files.writeString(profile, """
			{"version": 2, "unknownRootField": "kept", "lightDirectionMultiplier": [1.0, 0.9, 1.0],
			 "materials": [
			  {"index": 0, "rampTexture": "authored.png", "outlineWidth": 0.5, "rimIntensity": 0.3, "faceShadowOffset": 0.1},
			  {"index": 1, "metalSpecular": 0.2}],
			 "celerantStyle": "endfield",
			 "celerantStyleBase": {"lightDirectionMultiplier": [1.0, 0.55, 1.0],
			  "materials": [{"outlineWidth": 0.9, "rimIntensity": 0.45}, {"metalSpecular": 0.9}]}}
			""");

		ToonStyleProfile.restoreBaseline(profile);

		assertEquals(JsonParser.parseString("""
			{"version": 2, "unknownRootField": "kept", "lightDirectionMultiplier": [1.0, 0.55, 1.0],
			 "materials": [
			  {"index": 0, "rampTexture": "authored.png", "outlineWidth": 0.9, "rimIntensity": 0.45},
			  {"index": 1, "metalSpecular": 0.9}]}
			"""), JsonParser.parseString(Files.readString(profile)));
	}

	@Test
	void anUnstyledProfileIsNotRewritten() throws IOException {
		Path profile = tempDir.resolve("model.vrm.toon.json");
		String text = "{ \"version\": 2,  \"materials\": [] }";
		Files.writeString(profile, text);

		ToonStyleProfile.restoreBaseline(profile);

		assertEquals(text, Files.readString(profile));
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
}
