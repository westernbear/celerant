package io.github.westernbear.celerant.client;

import java.util.List;

import com.modularmods.mcgltf.ToonStyle.Parameter;

import io.github.westernbear.celerant.client.toon.ToonShader;
import io.github.westernbear.celerant.client.toon.ToonStyle;
import org.polyfrost.compose.render.PolyColor;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.Visualizer;

/**
 * One settings page per toon style, built from the parameters MCglTF publishes for it. Changing an
 * option applies at once.
 */
final class ToonStylePages {
	/** The page sections in display order. */
	private static final List<String> SECTIONS = List.of("overall", "shadow", "colors", "face", "highlight", "edge");

	private ToonStylePages() {
	}

	static void addTo(Tree root) {
		for (ToonStyle style : ToonStyle.values()) {
			root.put(page(style));
		}
	}

	/** Hands every page's current values to the renderer. */
	static void apply(Tree root) {
		for (ToonStyle style : ToonStyle.values()) {
			apply(style, root.getChild(style.id()));
		}
	}

	private static Tree page(ToonStyle style) {
		Tree page = Tree.tree(style.id());
		page.addMetadata("title", "celerant.toon.style." + style.id());
		page.addMetadata("description", "celerant.toon.style." + style.id() + ".desc");
		page.addMetadata("submenu", true);
		page.addMetadata("category", "Rendering");
		page.addMetadata("subcategory", "celerant.toon.profiles");

		for (String section : SECTIONS) {
			for (Parameter parameter : style.shading().parameters()) {
				if (section(parameter).equals(section)) {
					Property<?> option = option(parameter);
					option.addMetadata("subcategory", "celerant.toon.section." + section);
					option.addCallback(ignored -> {
						apply(style, page);
						return false;
					});
					page.put(option);
				}
			}
		}

		Property<Void> reset = Properties.dummy("reset", "celerant.toon.reset", "celerant.toon.reset.desc");
		reset.addMetadata("visualizer", Visualizer.ButtonVisualizer.class);
		reset.addMetadata("text", "celerant.toon.reset.button");
		reset.addMetadata("runnable", (Runnable) () -> Config.restoreCapturedDefaults(page));
		reset.addMetadata("subcategory", "celerant.toon.section.reset");
		page.put(reset);
		return page;
	}

	private static Property<?> option(Parameter parameter) {
		String title = "celerant.toon." + parameter.key();
		String description = title + ".desc";
		List<Float> defaults = parameter.defaults();
		Property<?> option;
		if (parameter.isColor()) {
			option = Properties.simple(parameter.key(), title, description, color(defaults), PolyColor.class);
			option.addMetadata("visualizer", Visualizer.ColorVisualizer.class);
			option.addMetadata("noAlpha", true);
		} else {
			option = Properties.simple(parameter.key(), title, description, defaults.getFirst(), float.class);
			option.addMetadata("visualizer", Visualizer.SliderVisualizer.class);
			option.addMetadata("min", parameter.min());
			option.addMetadata("max", parameter.max());
			option.addMetadata("step", parameter.max() - parameter.min() < 0.7F ? 0.001F : 0.01F);
		}
		return option;
	}

	private static PolyColor color(List<Float> rgb) {
		int argb = 0xFF;
		for (float channel : rgb) {
			argb = argb << 8 | Math.round(channel * 255.0F);
		}
		return new PolyColor(argb);
	}

	private static String section(Parameter parameter) {
		if (parameter.isColor()) {
			return "colors";
		}
		return switch (parameter.key()) {
			case "whiteLevel", "saturation", "brightness", "emission" -> "overall";
			case "faceShadowStrength", "faceShadowSoftness", "blush" -> "face";
			case "specular", "metal", "matcap", "hairHighlight", "highlightFollow" -> "highlight";
			case "rimStrength", "rimWidth", "outlineWidth", "outlineBrightness" -> "edge";
			default -> "shadow";
		};
	}

	private static void apply(ToonStyle style, Tree page) {
		List<Parameter> parameters = style.shading().parameters();
		float[] values = new float[parameters.stream().mapToInt(parameter -> parameter.defaults().size()).sum()];
		int index = 0;
		for (Parameter parameter : parameters) {
			Object value = page.getProp(parameter.key()).get();
			if (value instanceof PolyColor color) {
				values[index++] = color.getRedF();
				values[index++] = color.getGreenF();
				values[index++] = color.getBlueF();
			} else {
				values[index++] = ((Number) value).floatValue();
			}
		}
		ToonShader.tune(style, values);
	}
}
