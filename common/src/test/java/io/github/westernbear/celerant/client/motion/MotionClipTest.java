package io.github.westernbear.celerant.client.motion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonObject;

class MotionClipTest {

	@Test
	void sampleInterpolatesAndJsonRoundTrips() {
		MotionClip clip = MotionClip.of("wave", List.of(
			new MotionClip.Frame(0.0F, Map.of("head", new float[] {0.0F, 0.0F, 0.0F, 1.0F})),
			new MotionClip.Frame(1.0F, Map.of("head", new float[] {0.0F, 0.0F, 0.70710677F, 0.70710677F}))));
		assertEquals(1.0F, clip.duration(), 1.0E-6F);
		float[] mid = clip.sample(0.5F).get("head");
		assertEquals(4, mid.length);
		float length = (float) Math.sqrt(mid[0] * mid[0] + mid[1] * mid[1] + mid[2] * mid[2] + mid[3] * mid[3]);
		assertEquals(1.0F, length, 1.0E-4F, "interpolated quaternion must stay normalized");

		JsonObject json = clip.toJson();
		MotionClip restored = MotionClip.fromJson(json);
		assertEquals("wave", restored.name());
		assertEquals(2, restored.frames().size());
		assertEquals(clip.duration(), restored.duration(), 1.0E-6F);
	}

	@Test
	void studioRecordsAndLoopsPlayback(@TempDir Path tempDir) throws Exception {
		MotionStudio studio = new MotionStudio();
		assertTrue(studio.startRecording("clip", 10.0F));
		studio.capture(10.0F, Map.of("hips", new float[] {0.0F, 0.0F, 0.0F, 1.0F}));
		studio.capture(10.5F, Map.of("hips", new float[] {0.0F, 0.0F, 0.0F, 1.0F}));
		studio.capture(11.0F, Map.of("hips", new float[] {0.0F, 0.0F, 0.38268343F, 0.92387953F}));
		MotionClip clip = studio.stopRecording();
		assertNotNull(clip);
		assertEquals(3, clip.frames().size());
		assertEquals(1.0F, clip.duration(), 1.0E-6F);

		MotionLibrary.save(tempDir, clip);
		assertTrue(Files.isRegularFile(MotionLibrary.motionPath(tempDir, "clip")));
		assertEquals(List.of("clip"), MotionLibrary.list(tempDir));
		MotionClip loaded = MotionLibrary.load(tempDir, "clip");
		assertEquals("clip", loaded.name());
		assertEquals(3, loaded.frames().size());

		studio.play(loaded, 20.0F);
		assertTrue(studio.isPlaying());
		assertFalse(studio.sample(20.5F).isEmpty());
		assertFalse(studio.sample(21.5F).isEmpty(), "playback must loop");
		studio.stopPlayback();
		assertFalse(studio.isPlaying());
	}

	@Test
	void libraryRejectsTraversalAndMissingFiles(@TempDir Path tempDir) {
		assertThrows(IllegalArgumentException.class, () -> MotionLibrary.validateName("../escape"));
		assertThrows(IllegalArgumentException.class, () -> MotionLibrary.validateName(""));
		assertThrows(java.io.IOException.class, () -> MotionLibrary.load(tempDir, "missing"));
	}
}
