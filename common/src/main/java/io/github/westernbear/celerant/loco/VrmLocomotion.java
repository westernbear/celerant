package io.github.westernbear.celerant.loco;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class VrmLocomotion {
	private static volatile boolean locomotionEnabled = true;
	private static volatile boolean breathingEnabled = true;
	private static volatile boolean swayingEnabled = true;
	private static volatile String idlePreset = IdlePresetCatalog.DEFAULT;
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

	public static void setIdlePreset(String preset) {
		idlePreset = IdlePresetCatalog.normalize(preset);
	}

	public static String idlePreset() {
		return idlePreset;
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
		Map<String, float[]> merged = null;
		if (!IdlePresetCatalog.DEFAULT.equals(idlePreset) && params.grounded()) {
			float idleWeight = LocoClipCatalog.weights(params, breathingEnabled, swayingEnabled).idle();
			if (idleWeight > 0.01F) {
				Map<String, float[]> idle = IdlePresetCatalog.sample(idlePreset, params.timeSeconds(), idleWeight);
				if (!idle.isEmpty()) {
					merged = new LinkedHashMap<>(base);
					addAll(merged, idle);
				}
			}
		}
		if (emoteId != null) {
			if (Float.isNaN(emoteStart)) {
				emoteStart = params.timeSeconds();
			}
			float elapsed = params.timeSeconds() - emoteStart;
			if (elapsed < 0.0F || elapsed >= EmoteCatalog.duration(emoteId)) {
				emoteId = null;
				emoteStart = Float.NaN;
			} else {
				Map<String, float[]> overlay = EmoteCatalog.sample(emoteId, elapsed);
				if (!overlay.isEmpty()) {
					if (merged == null) {
						merged = new LinkedHashMap<>(base);
					}
					addAll(merged, overlay);
				}
			}
		}
		return merged == null ? base : Collections.unmodifiableMap(merged);
	}

	private static void addAll(Map<String, float[]> target, Map<String, float[]> source) {
		for (Map.Entry<String, float[]> entry : source.entrySet()) {
			float[] delta = entry.getValue();
			float[] existing = target.get(entry.getKey());
			if (existing == null) {
				target.put(entry.getKey(), delta.clone());
			} else {
				existing[0] += delta[0];
				existing[1] += delta[1];
				existing[2] += delta[2];
			}
		}
	}
}
