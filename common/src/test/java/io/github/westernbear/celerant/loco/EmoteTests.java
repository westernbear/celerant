package io.github.westernbear.celerant.loco;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class EmoteTests {

	@AfterEach
	void clearEmote() {
		VrmLocomotion.stopEmote();
	}

	@Test
	void catalogSamplesAreFiniteAndFadeAtEnds() {
		for (String id : EmoteCatalog.ids()) {
			assertTrue(EmoteCatalog.duration(id) > 0.0F);
			assertTrue(EmoteCatalog.sample(id, 0.0F).isEmpty(),
				"emote must fade in from zero: " + id);
			assertTrue(EmoteCatalog.sample(id, EmoteCatalog.duration(id)).isEmpty(),
				"emote must fade out at the end: " + id);
			Map<String, float[]> mid = EmoteCatalog.sample(id, EmoteCatalog.duration(id) * 0.5F);
			assertFalse(mid.isEmpty(), "emote must animate in the middle: " + id);
			for (float[] xyz : mid.values()) {
				assertEquals(3, xyz.length);
				for (float component : xyz) {
					assertTrue(Float.isFinite(component), "emote rotation must stay finite");
				}
			}
		}
	}

	@Test
	void emoteOverlaysLocoAndExpires() {
		VrmLocomotion.setLocomotionEnabled(true);
		VrmLocomotion.setBreathingEnabled(false);
		VrmLocomotion.setSwayingEnabled(false);
		try {
			LocoParams idleAtZero = LocoParamExtractor.from(0, 0, 0, true, false, false, 0.0F);
			Map<String, float[]> base = VrmLocomotion.evaluate(idleAtZero);
			assertFalse(base.containsKey("rightLowerArm"));

			assertTrue(VrmLocomotion.startEmote("wave"));
			Map<String, float[]> first = VrmLocomotion.evaluate(idleAtZero);
			assertFalse(first.containsKey("rightLowerArm"),
				"emote envelope must start at zero on the first evaluation");
			Map<String, float[]> mid = VrmLocomotion.evaluate(
				LocoParamExtractor.from(0, 0, 0, true, false, false, 1.0F));
			assertTrue(mid.containsKey("rightLowerArm"), "wave must add arm overlay deltas");

			LocoParams afterEnd = LocoParamExtractor.from(0, 0, 0, true, false, false, 3.0F);
			Map<String, float[]> ended = VrmLocomotion.evaluate(afterEnd);
			assertFalse(ended.containsKey("rightLowerArm"), "emote must expire after its duration");
			assertEquals(null, VrmLocomotion.activeEmote());
			assertEquals(0.0F, VrmLocomotion.armEmote(false));
		} finally {
			VrmLocomotion.setBreathingEnabled(true);
			VrmLocomotion.setSwayingEnabled(true);
		}
	}

	@Test
	void unknownEmoteIsRejected() {
		assertFalse(VrmLocomotion.startEmote("missing"));
		assertTrue(EmoteCatalog.contains(" WAVE "));
		assertFalse(EmoteCatalog.contains("missing"));
	}
	@Test
	void idlePresetsProduceFiniteIdleDeltas() {
		assertTrue(IdlePresetCatalog.ids().contains("default"));
		for (String id : IdlePresetCatalog.ids()) {
			assertTrue(IdlePresetCatalog.contains(id));
			Map<String, float[]> sampled = IdlePresetCatalog.sample(id, 1.3F, 1.0F);
			if (id.equals("default")) {
				assertTrue(sampled.isEmpty());
			} else {
				assertFalse(sampled.isEmpty(), "idle preset must animate: " + id);
				for (float[] xyz : sampled.values()) {
					assertEquals(3, xyz.length);
					for (float component : xyz) {
						assertTrue(Float.isFinite(component));
					}
				}
			}
		}
		VrmLocomotion.setIdlePreset("relaxed");
		try {
			LocoParams idle = LocoParamExtractor.from(0, 0, 0, true, false, false, 1.3F);
			Map<String, float[]> deltas = VrmLocomotion.evaluate(idle);
			assertTrue(deltas.containsKey("head"), "relaxed idle preset must add head motion");
			VrmLocomotion.setIdlePreset("not-a-preset");
			assertEquals("default", VrmLocomotion.idlePreset());
		} finally {
			VrmLocomotion.setIdlePreset("default");
		}
	}

}
