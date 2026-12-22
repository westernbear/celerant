package io.github.westernbear.celerant.loco;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class VrmLocomotion {
	private static volatile boolean locomotionEnabled = true;
	private static volatile boolean breathingEnabled = true;
	private static volatile boolean swayingEnabled = true;
	private static String emoteId;
	private static float emoteStart = Float.NaN;

	private VrmLocomotion() {
	}

	public static void setLocomotionEnabled(boolean enabled) {
		locomotionEnabled = enabled;
	}

	public static void setBreathingEnabled(boolean enabled) {
		breathingEnabled = enabled;
	}

	public static void setSwayingEnabled(boolean enabled) {
		swayingEnabled = enabled;
	}

	public static boolean locomotionEnabled() {
		return locomotionEnabled;
	}

	public static boolean breathingEnabled() {
		return breathingEnabled;
	}

	public static boolean swayingEnabled() {
		return swayingEnabled;
	}

	public static synchronized boolean startEmote(String id) {
		String normalized = EmoteCatalog.normalizeId(id);
		if (!EmoteCatalog.contains(normalized)) {
			return false;
		}
		emoteId = normalized;
		emoteStart = Float.NaN;
		return true;
	}

	public static synchronized void stopEmote() {
		emoteId = null;
		emoteStart = Float.NaN;
	}

	public static synchronized String activeEmote() {
		return emoteId;
	}

	public static synchronized Map<String, float[]> evaluate(LocoParams params) {
		Map<String, float[]> base = LocoLayerMixer.mix(params, locomotionEnabled, breathingEnabled, swayingEnabled);
		if (emoteId == null) {
			return base;
		}
		if (Float.isNaN(emoteStart)) {
			emoteStart = params.timeSeconds();
		}
		float elapsed = params.timeSeconds() - emoteStart;
		if (elapsed < 0.0F || elapsed >= EmoteCatalog.duration(emoteId)) {
			emoteId = null;
			emoteStart = Float.NaN;
			return base;
		}
		Map<String, float[]> overlay = EmoteCatalog.sample(emoteId, elapsed);
		if (overlay.isEmpty()) {
			return base;
		}
		Map<String, float[]> merged = new LinkedHashMap<>(base);
		for (Map.Entry<String, float[]> entry : overlay.entrySet()) {
			float[] delta = entry.getValue();
			float[] existing = merged.get(entry.getKey());
			if (existing == null) {
				merged.put(entry.getKey(), delta.clone());
			} else {
				existing[0] += delta[0];
				existing[1] += delta[1];
				existing[2] += delta[2];
			}
		}
		return Collections.unmodifiableMap(merged);
	}
}
