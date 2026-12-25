package io.github.westernbear.celerant.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import com.google.gson.JsonParser;
import com.modularmods.mcgltf.Constants;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModelFilesTest {
	@Test
	void onlyFilesInsideTheirOwnFolderResolve(@TempDir Path game) throws IOException {
		Path props = Files.createDirectories(game.resolve("celerant/props"));
		Files.write(props.resolve("cup.glb"), new byte[] {1, 2, 3});
		Files.write(game.resolve("secret.glb"), new byte[] {1});

		Path cup = ModelFiles.resolve(game, "prop", " cup.glb ", ".glb", ".gltf");
		assertArrayEquals(new byte[] {1, 2, 3}, ModelFiles.read(cup, "prop", 1));
		assertEquals("prop path escapes celerant/props", assertThrows(IOException.class,
			() -> ModelFiles.resolve(game, "prop", "../../secret.glb", ".glb")).getMessage());
		assertThrows(IOException.class, () -> ModelFiles.resolve(game, "prop", "cup.glb", ".vrm"));
		assertThrows(IOException.class,
			() -> ModelFiles.resolve(game, "prop", props.resolve("cup.glb").toString(), ".glb"));
		assertThrows(IOException.class, () -> ModelFiles.read(cup, "prop", 0));
	}

	@Test
	void nothingOutsideTheFileMayBeReferenced() {
		assertDoesNotThrow(() -> check("{'buffers':[{'uri':'data:,x'},{}],'images':[{'bufferView':0}]}"));
		assertThrows(IOException.class, () -> check("{'images':[{'uri':'file:///etc/passwd'}]}"));
		assertThrows(IOException.class, () -> check("{'buffers':[{'uri':['a','b']}]}"));
		assertThrows(IOException.class,
			() -> check("{'images':[{'extras':{'" + Constants.RESOURCE_LOCATION + "':'minecraft:a.png'}}]}"));
		assertDoesNotThrow(() -> check("{'extensionsRequired':['KNOWN']}"));
		assertThrows(IOException.class, () -> check("{'extensionsRequired':['OTHER']}"));
	}

	private static void check(String json) throws IOException {
		ModelFiles.requireSelfContained(JsonParser.parseString(json.replace('\'', '"')).getAsJsonObject(),
			Set.of("KNOWN"));
	}
}
