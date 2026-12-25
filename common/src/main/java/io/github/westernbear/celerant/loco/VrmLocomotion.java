package io.github.westernbear.celerant.loco;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class VrmLocomotion {
	private static volatile boolean locomotionEnabled = true;
	private static volatile boolean interactionsEnabled = true;
	private static volatile boolean breathingEnabled = true;
	private static volatile boolean swayingEnabled = true;
	private static volatile String idlePreset = IdlePresetCatalog.DEFAULT;
	private static String emoteId;
	private static float emoteStart = Float.NaN;
	private static float leftArmEmote;
	private static float rightArmEmote;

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

	/** Whether the avatar reacts to ground, objects and creatures instead of playing the plain walk cycle. */
	public static void setInteractionsEnabled(boolean enabled) {
		interactionsEnabled = enabled;
	}

	public static boolean interactionsEnabled() {
		return interactionsEnabled;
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
		return layered(base, params.timeSeconds(),
			params.grounded() ? LocoClipCatalog.weights(params, breathingEnabled, swayingEnabled).idle() : 0.0F);
	}

	/** Breathing, swaying, the idle preset and the emote alone, to be added to a pose that already stands. */
	public static synchronized Map<String, float[]> overlay(float time, float idleWeight) {
		LocoParams standing = new LocoParams(0, 0, 0, 0, true, false, false, false, 1.0F, time);
		return layered(LocoClipCatalog.boneEulerDeltas(standing, new LocoClipCatalog.Weights(0, 0, 0, 0,
			breathingEnabled ? idleWeight : 0.0F, swayingEnabled ? 0.35F * idleWeight : 0.0F, 0)), time, idleWeight);
	}

	/** How much the emote of the last {@link #overlay} owns an arm; its angles start from a hanging one. */
	public static synchronized float armEmote(boolean left) {
		return left ? leftArmEmote : rightArmEmote;
	}

	private static Map<String, float[]> layered(Map<String, float[]> base, float time, float idleWeight) {
		Map<String, float[]> merged = null;
		leftArmEmote = 0.0F;
		rightArmEmote = 0.0F;
		if (!IdlePresetCatalog.DEFAULT.equals(idlePreset) && idleWeight > 0.01F) {
			Map<String, float[]> idle = IdlePresetCatalog.sample(idlePreset, time, idleWeight);
			if (!idle.isEmpty()) {
				merged = new LinkedHashMap<>(base);
				addAll(merged, idle);
			}
		}
		if (emoteId != null) {
			if (Float.isNaN(emoteStart)) {
				emoteStart = time;
			}
			float elapsed = time - emoteStart;
			if (elapsed < 0.0F || elapsed >= EmoteCatalog.duration(emoteId)) {
				emoteId = null;
				emoteStart = Float.NaN;
			} else {
				Map<String, float[]> overlay = EmoteCatalog.sample(emoteId, elapsed);
				if (!overlay.isEmpty()) {
					float weight = EmoteCatalog.weight(emoteId, elapsed);
					leftArmEmote = overlay.containsKey("leftUpperArm") ? weight : 0.0F;
					rightArmEmote = overlay.containsKey("rightUpperArm") ? weight : 0.0F;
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
