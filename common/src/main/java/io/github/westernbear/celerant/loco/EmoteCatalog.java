package io.github.westernbear.celerant.loco;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Warudo-style one-shot overlay animations applied on top of locomotion.
 * Procedural clips keep the mod free of bundled animation binaries.
 */
public final class EmoteCatalog {
	public record Emote(String id, float durationSeconds) {
	}

	private static final List<Emote> EMOTES = List.of(
		new Emote("wave", 2.4F),
		new Emote("cheer", 2.0F),
		new Emote("bow", 2.4F),
		new Emote("nod", 1.4F),
		new Emote("dance", 4.0F),
		new Emote("clap", 2.0F),
		new Emote("stretch", 2.6F),
		new Emote("think", 2.8F),
		new Emote("laugh", 2.2F),
		new Emote("sleep", 3.0F),
		new Emote("spin", 1.8F));
	private static final Map<String, Emote> BY_ID = EMOTES.stream()
		.collect(java.util.stream.Collectors.toUnmodifiableMap(Emote::id, emote -> emote));

	private EmoteCatalog() {
	}

	public static List<Emote> all() {
		return EMOTES;
	}

	public static List<String> ids() {
		return EMOTES.stream().map(Emote::id).toList();
	}

	public static String normalizeId(String id) {
		return id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
	}

	public static boolean contains(String id) {
		return BY_ID.containsKey(normalizeId(id));
	}

	public static float duration(String id) {
		Emote emote = BY_ID.get(normalizeId(id));
		return emote == null ? 0.0F : emote.durationSeconds();
	}

	public static Map<String, float[]> sample(String id, float timeSeconds) {
		Emote emote = BY_ID.get(normalizeId(id));
		if (emote == null || !Float.isFinite(timeSeconds) || timeSeconds < 0.0F
			|| timeSeconds >= emote.durationSeconds()) {
			return Map.of();
		}
		Map<String, float[]> out = new LinkedHashMap<>();
		float t = timeSeconds;
		switch (emote.id()) {
			case "wave" -> {
				float osc = (float) Math.sin(t * Math.PI * 4.0F);
				add(out, "rightUpperArm", -1.23F, 0.48F, 1.09F);
				add(out, "rightLowerArm", 0.0F, -1.55F + 0.35F * osc, 0.0F);
				add(out, "rightHand", 0.0F, 0.2F * osc, 0.0F);
				add(out, "spine", 0.03F, 0.08F * osc, 0.0F);
			}
			case "cheer" -> {
				float bounce = (float) Math.sin(t * Math.PI * 6.0F);
				add(out, "leftUpperArm", -1.71F, 0.88F, -1.31F);
				add(out, "rightUpperArm", -1.71F, -0.88F, 1.31F);
				add(out, "leftLowerArm", 0.0F, 0.48F + 0.15F * bounce, 0.0F);
				add(out, "rightLowerArm", 0.0F, -0.48F - 0.15F * bounce, 0.0F);
				add(out, "spine", -0.05F * bounce, 0.0F, 0.0F);
				add(out, "head", 0.05F * bounce, 0.0F, 0.0F);
			}
			case "bow" -> {
				add(out, "spine", 0.85F, 0.0F, 0.0F);
				add(out, "chest", 0.35F, 0.0F, 0.0F);
				add(out, "head", 0.25F, 0.0F, 0.0F);
				add(out, "leftUpperArm", -0.15F, 0.0F, -0.25F);
				add(out, "rightUpperArm", -0.15F, 0.0F, 0.25F);
				add(out, "leftUpperLeg", -0.2F, 0.0F, 0.0F);
				add(out, "rightUpperLeg", -0.2F, 0.0F, 0.0F);
			}
			case "nod" -> {
				float nod = (float) Math.sin(t * Math.PI * 4.0F);
				add(out, "head", 0.24F * nod, 0.0F, 0.0F);
				add(out, "neck", 0.10F * nod, 0.0F, 0.0F);
			}
			case "dance" -> {
				float beat = (float) Math.sin(t * Math.PI * 4.0F);
				add(out, "hips", 0.0F, 0.18F * beat, 0.0F);
				add(out, "spine", 0.04F, -0.12F * beat, 0.05F * beat);
				add(out, "leftUpperArm", -0.5F - 0.2F * beat, 0.0F, -0.4F);
				add(out, "rightUpperArm", -0.5F + 0.2F * beat, 0.0F, 0.4F);
				add(out, "leftUpperLeg", 0.2F * beat, 0.0F, 0.0F);
				add(out, "rightUpperLeg", -0.2F * beat, 0.0F, 0.0F);
			}
			case "clap" -> {
				float clap = (float) Math.sin(t * Math.PI * 8.0F);
				add(out, "leftUpperArm", 0.17F, 0.76F, -0.7F);
				add(out, "rightUpperArm", 0.17F, -0.76F, 0.7F);
				add(out, "leftLowerArm", 0.0F, 1.4F + 0.25F * clap, 0.0F);
				add(out, "rightLowerArm", 0.0F, -1.4F - 0.25F * clap, 0.0F);
				add(out, "head", 0.06F, 0.0F, 0.0F);
			}
			case "stretch" -> {
				float reach = (float) Math.sin(Math.PI * Math.min(1.0F, t / emote.durationSeconds()));
				add(out, "leftUpperArm", -2.01F * reach, 1.1F * reach, -1.12F * reach);
				add(out, "rightUpperArm", -2.01F * reach, -1.1F * reach, 1.12F * reach);
				add(out, "leftLowerArm", 0.0F, 0.78F * reach, 0.0F);
				add(out, "rightLowerArm", 0.0F, -0.78F * reach, 0.0F);
				add(out, "spine", -0.18F * reach, 0.0F, 0.0F);
				add(out, "head", -0.15F * reach, 0.0F, 0.0F);
			}
			case "think" -> {
				float tap = (float) Math.sin(t * Math.PI * 3.0F);
				add(out, "head", 0.08F, 0.16F, 0.05F);
				add(out, "rightUpperArm", -0.85F, -0.35F, 0.25F);
				add(out, "rightLowerArm", -0.15F, -0.85F, 0.35F);
				add(out, "rightHand", 0.05F * tap, 0.0F, 0.0F);
				add(out, "spine", 0.03F, 0.0F, 0.0F);
			}
			case "laugh" -> {
				float shake = (float) Math.sin(t * Math.PI * 10.0F);
				add(out, "spine", 0.10F + 0.04F * shake, 0.0F, 0.0F);
				add(out, "head", -0.08F + 0.06F * shake, 0.0F, 0.0F);
				add(out, "leftUpperArm", -0.2F, 0.0F, -0.25F);
				add(out, "rightUpperArm", -0.2F, 0.0F, 0.25F);
				add(out, "leftLowerArm", 0.0F, 0.45F, 0.0F);
				add(out, "rightLowerArm", 0.0F, -0.45F, 0.0F);
			}
			case "sleep" -> {
				float breathe = (float) Math.sin(t * Math.PI * 1.5F);
				add(out, "head", 0.28F + 0.04F * breathe, 0.18F, 0.08F);
				add(out, "spine", 0.18F + 0.03F * breathe, 0.0F, 0.0F);
				add(out, "hips", 0.0F, 0.0F, 0.05F);
				add(out, "leftUpperArm", 0.0F, 0.0F, -0.05F);
				add(out, "rightUpperArm", 0.0F, 0.0F, 0.05F);
			}
			case "spin" -> {
				add(out, "leftUpperArm", -0.15F, 0.0F, -0.35F);
				add(out, "rightUpperArm", -0.15F, 0.0F, 0.35F);
			}
			default -> {
				return Map.of();
			}
		}
		float envelope = envelope(t, emote.durationSeconds());
		if (envelope <= 0.0F) {
			return Map.of();
		}
		for (float[] xyz : out.values()) {
			xyz[0] *= envelope;
			xyz[1] *= envelope;
			xyz[2] *= envelope;
		}
		if (emote.id().equals("spin")) {
			// A full turn ends where it starts; fading it out would unwind it.
			float progress = t / emote.durationSeconds();
			out.put("hips", new float[] {0.0F, (float) (Math.PI * 2.0) * progress * progress * (3.0F - 2.0F * progress), 0.0F});
		}
		return Collections.unmodifiableMap(out);
	}

	/** How far an emote is faded in, 0 outside of it. */
	static float weight(String id, float timeSeconds) {
		return envelope(timeSeconds, duration(id));
	}

	private static float envelope(float time, float duration) {
		float fade = Math.min(0.18F, duration * 0.2F);
		if (fade <= 0.0F) {
			return 0.0F;
		}
		float value = Math.min(time / fade, (duration - time) / fade);
		return Math.max(0.0F, Math.min(1.0F, value));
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
