package io.github.westernbear.celerant.client.blueprint;

import java.util.Locale;

/**
 * Parses compact in-game action specs such as {@code emote:wave},
 * {@code expression:happy@0.5}, {@code wind:1,0,0}, or
 * {@code sound:minecraft:entity.player.levelup@1.0@1.0}.
 */
public final class BlueprintActionParser {
	private BlueprintActionParser() {
	}

	public static Blueprint.Action parse(String spec) {
		if (spec == null || spec.isBlank()) {
			return null;
		}
		String trimmed = spec.trim();
		int colon = trimmed.indexOf(':');
		String type = (colon < 0 ? trimmed : trimmed.substring(0, colon)).trim().toLowerCase(Locale.ROOT);
		String rest = colon < 0 ? "" : trimmed.substring(colon + 1).trim();
		if (type.isEmpty()) {
			return null;
		}
		return switch (type) {
			case "expression" -> {
				String name = rest;
				float weight = 1.0F;
				int at = rest.lastIndexOf('@');
				if (at > 0) {
					try {
						weight = Float.parseFloat(rest.substring(at + 1));
						name = rest.substring(0, at).trim();
					} catch (NumberFormatException ignored) {
					}
				}
				if (name.isBlank()) {
					yield null;
				}
				yield new Blueprint.Action("expression", name, Float.isFinite(weight) ? weight : 1.0F, 0.0F, 0.0F);
			}
			case "wind" -> {
				String[] parts = rest.split("[,\\s]+");
				if (parts.length < 3) {
					yield null;
				}
				try {
					yield new Blueprint.Action("wind", "", Float.parseFloat(parts[0]),
						Float.parseFloat(parts[1]), Float.parseFloat(parts[2]));
				} catch (NumberFormatException exception) {
					yield null;
				}
			}
			case "sound", "music" -> {
				String name = rest;
				float volume = 1.0F;
				float pitch = 1.0F;
				String[] parts = rest.split("@");
				if (parts.length >= 1) {
					name = parts[0].trim();
				}
				try {
					if (parts.length >= 2) {
						volume = Float.parseFloat(parts[1]);
					}
					if (parts.length >= 3) {
						pitch = Float.parseFloat(parts[2]);
					}
				} catch (NumberFormatException ignored) {
				}
				if (name.isBlank()) {
					yield null;
				}
				yield new Blueprint.Action(type, name, volume, pitch, 0.0F);
			}
			case "clear_expression", "toggle_avatar", "stop_emote", "motion_stop",
				"motion_record_stop", "stop_sound" -> new Blueprint.Action(type, "", 0.0F, 0.0F, 0.0F);
			default -> rest.isBlank() ? new Blueprint.Action(type, "", 0.0F, 0.0F, 0.0F)
				: new Blueprint.Action(type, rest, 0.0F, 0.0F, 0.0F);
		};
	}
}
