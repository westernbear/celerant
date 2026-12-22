package io.github.westernbear.celerant.client.scene;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;

class ScenePresetStoreTest {

	@Test
	void roundTripPreservesSceneState(@TempDir Path tempDir) throws Exception {
		SceneState state = new SceneState("/models/avatar.vrm", 1.25F, new double[] {1.0, 2.0, 3.0},
			"happy", 0.5F, true, true, "endfield", true, false, true, true, 1.5F, 0.0F, -2.0F);
		ScenePresetStore.save(tempDir, "my_scene", state);
		assertTrue(ScenePresetStore.list(tempDir).contains("my_scene"));
		SceneState loaded = ScenePresetStore.load(tempDir, "my_scene");
		assertEquals(state.model(), loaded.model());
		assertEquals(state.scale(), loaded.scale(), 1.0E-6F);
		assertArrayEquals(state.position(), loaded.position(), 1.0E-9);
		assertEquals(state.expression(), loaded.expression());
		assertEquals(state.expressionWeight(), loaded.expressionWeight(), 1.0E-6F);
		assertTrue(loaded.avatarEnabled());
		assertTrue(loaded.toonEnabled());
		assertEquals("endfield", loaded.toonStyle());
		assertTrue(loaded.locomotionEnabled());
		assertFalse(loaded.breathingEnabled());
		assertTrue(loaded.swayingEnabled());
		assertTrue(loaded.springBoneEnabled());
		assertEquals(1.5F, loaded.windX(), 1.0E-6F);
		assertEquals(-2.0F, loaded.windZ(), 1.0E-6F);
	}

	@Test
	void jsonDefaultsAreTolerant() {
		SceneState state = ScenePresetStore.fromJson(new JsonObject());
		assertEquals(SceneState.defaults(), state);
		JsonObject malformed = new JsonObject();
		malformed.addProperty("scale", "not-a-number");
		malformed.add("position", new com.google.gson.JsonArray());
		SceneState parsed = ScenePresetStore.fromJson(malformed);
		assertEquals(1.0F, parsed.scale(), 1.0E-6F);
		assertEquals(null, parsed.position());
	}

	@Test
	void rejectsTraversalNames(@TempDir Path tempDir) throws Exception {
		assertThrows(IllegalArgumentException.class, () -> ScenePresetStore.validateName("../escape"));
		assertThrows(IllegalArgumentException.class, () -> ScenePresetStore.validateName(""));
		assertThrows(java.io.IOException.class, () -> ScenePresetStore.load(tempDir, "missing"));
		assertEquals(List.of(), ScenePresetStore.list(tempDir));
	}
}
