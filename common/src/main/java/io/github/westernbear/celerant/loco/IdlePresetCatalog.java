package io.github.westernbear.celerant.loco;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Procedural idle animation presets (Warudo idle animation selection analog).
 */
public final class IdlePresetCatalog {
	public static final String DEFAULT = "default";
	private static final List<String> PRESETS = List.of(DEFAULT, "relaxed", "energetic", "sleepy", "shy");

	private IdlePresetCatalog() {
	}

	public static List<String> ids() {
		return PRESETS;
	}

	public static String normalize(String id) {
		String normalized = id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
		return PRESETS.contains(normalized) ? normalized : DEFAULT;
	}

	public static boolean contains(String id) {
		return id != null && PRESETS.contains(id.trim().toLowerCase(Locale.ROOT));
	}

	public static Map<String, float[]> sample(String presetId, float timeSeconds, float weight) {
		String preset = normalize(presetId);
		float amount = Math.max(0.0F, Math.min(1.0F, weight));
		if (DEFAULT.equals(preset) || amount <= 0.0F || !Float.isFinite(timeSeconds)) {
			return Map.of();
		}
		Map<String, float[]> out = new LinkedHashMap<>();
		float t = timeSeconds;
		switch (preset) {
			case "relaxed" -> {
				float slow = (float) Math.sin(t * 0.7F);
				add(out, "head", 0.02F * slow, 0.05F * slow, 0.03F * slow);
				add(out, "spine", 0.015F * slow, 0.0F, 0.02F * slow);
				add(out, "leftUpperArm", 0.0F, 0.0F, -0.05F);
				add(out, "rightUpperArm", 0.0F, 0.0F, 0.05F);
			}
			case "energetic" -> {
				float beat = (float) Math.sin(t * 3.2F);
				add(out, "hips", 0.0F, 0.0F, 0.03F * beat);
				add(out, "spine", -0.025F * beat, 0.0F, -0.02F * beat);
				add(out, "head", 0.03F * beat, 0.0F, 0.0F);
				add(out, "leftUpperArm", 0.12F * beat, 0.0F, -0.10F);
				add(out, "rightUpperArm", -0.12F * beat, 0.0F, 0.10F);
				add(out, "leftUpperLeg", 0.04F * beat, 0.0F, 0.0F);
				add(out, "rightUpperLeg", -0.04F * beat, 0.0F, 0.0F);
			}
			case "sleepy" -> {
				float nod = (float) Math.sin(t * 0.9F);
				add(out, "head", 0.09F + 0.05F * nod, 0.02F * nod, 0.0F);
				add(out, "spine", 0.05F + 0.015F * nod, 0.0F, 0.0F);
				add(out, "leftUpperArm", 0.0F, 0.0F, -0.03F);
				add(out, "rightUpperArm", 0.0F, 0.0F, 0.03F);
			}
			case "shy" -> {
				float fidget = (float) Math.sin(t * 1.6F);
				add(out, "head", 0.10F, 0.06F * fidget, 0.0F);
				add(out, "spine", 0.04F, 0.0F, 0.02F * fidget);
				add(out, "leftUpperArm", -0.08F, 0.12F, -0.10F);
				add(out, "rightUpperArm", -0.08F, -0.12F, 0.10F);
				add(out, "leftLowerArm", 0.0F, 0.18F, 0.0F);
				add(out, "rightLowerArm", 0.0F, -0.18F, 0.0F);
			}
			default -> {
				return Map.of();
			}
		}
		for (float[] xyz : out.values()) {
			xyz[0] *= amount;
			xyz[1] *= amount;
			xyz[2] *= amount;
		}
		return Collections.unmodifiableMap(out);
	}

	private static void add(Map<String, float[]> out, String bone, float x, float y, float z) {
		if (x == 0.0F && y == 0.0F && z == 0.0F) {
			return;
		}
		float[] previous = out.get(bone);
		if (previous == null) {
			out.put(bone, new float[] {x, y, z});
			return;
		}
		previous[0] += x;
		previous[1] += y;
		previous[2] += z;
	}
}
