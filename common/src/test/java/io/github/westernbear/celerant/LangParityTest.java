package io.github.westernbear.celerant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import io.github.westernbear.celerant.client.toon.ToonStyle;

import org.junit.jupiter.api.Test;

class LangParityTest {
	@Test
	void enAndKoKeySetsMatch() throws Exception {
		Path root = Path.of("src/main/resources/assets/celerant/lang");
		Map<String, String> en = read(root.resolve("en_us.json"));
		Map<String, String> ko = read(root.resolve("ko_kr.json"));
		Set<String> enKeys = en.keySet();
		Set<String> koKeys = ko.keySet();
		assertEquals(enKeys, koKeys, "Missing in ko: "
			+ enKeys.stream().filter(k -> !koKeys.contains(k)).collect(Collectors.toSet())
			+ " Missing in en: "
			+ koKeys.stream().filter(k -> !enKeys.contains(k)).collect(Collectors.toSet()));
	}

	@Test
	void everyToonParameterHasATitleAndADescription() throws Exception {
		Set<String> keys = read(Path.of("src/main/resources/assets/celerant/lang/en_us.json")).keySet();
		for (ToonStyle style : ToonStyle.values()) {
			assertTrue(keys.contains("celerant.toon.style." + style.id()), style.id());
			for (var parameter : style.shading().parameters()) {
				String key = "celerant.toon." + parameter.key();
				assertTrue(keys.contains(key) && keys.contains(key + ".desc"), key);
			}
		}
	}

	private static Map<String, String> read(Path path) throws Exception {
		String json = Files.readString(path, StandardCharsets.UTF_8);
		return new Gson().fromJson(json, new TypeToken<Map<String, String>>() {
		}.getType());
	}
}
