package io.github.westernbear.celerant.client.toon;

import java.util.Locale;

/**
 * The game styles an avatar can be shaded in. {@link ToonShader#setStyle} switches between them at
 * any time, and {@link ToonShader#tune} replaces a style's values with the user's own.
 */
public enum ToonStyle {
	/** Ramp shadows from the light map, a face SDF, a thin depth rim and coloured outlines. */
	GENSHIN("genshin"),
	/** Lit, shallow and shadow steps per material, matcap in the base colour and a soft rim glow. */
	ZENLESS_ZONE_ZERO("zenless-zone-zero"),
	/** Smooth graded shadows with a warm terminator, camera-following highlights and faint outlines. */
	ENDFIELD("endfield");

	private final String id;

	ToonStyle(String id) {
		this.id = id;
	}

	public String id() {
		return id;
	}

	/** The MCglTF lighting model behind this style, which also lists its tunable values. */
	public com.modularmods.mcgltf.ToonStyle shading() {
		return com.modularmods.mcgltf.ToonStyle.valueOf(name());
	}

	public static ToonStyle fromSetting(String value) {
		if (value == null || value.isBlank()) {
			return GENSHIN;
		}
		String normalized = value.trim().toLowerCase(Locale.ROOT).replace('_', '-').replace(' ', '-');
		return switch (normalized) {
			case "zenless-zone-zero", "zzz", "zenless" -> ZENLESS_ZONE_ZERO;
			case "endfield", "arknights-endfield", "엔드필드" -> ENDFIELD;
			default -> GENSHIN;
		};
	}
}
