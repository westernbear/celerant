package io.github.westernbear.celerant.client;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;

import io.github.westernbear.celerant.client.scene.SceneState;
import io.github.westernbear.celerant.client.toon.ToonShader;
import io.github.westernbear.celerant.client.toon.ToonStyle;
import io.github.westernbear.celerant.loco.VrmLocomotion;
import net.minecraft.world.phys.Vec3;

/**
 * Captures and restores the Warudo-like local scene state through the client runtime.
 */
public final class ScenePresets {
	private ScenePresets() {
	}

	public static SceneState capture() {
		VrmRuntime runtime = VrmRuntime.getInstance();
		Vec3 position = runtime.position();
		return new SceneState(
			runtime.loadedPath() == null ? "" : runtime.loadedPath().toString(),
			runtime.scale(),
			position == null ? null : new double[] {position.x, position.y, position.z},
			runtime.activeExpression() == null ? "" : runtime.activeExpression(),
			runtime.activeExpressionWeight(),
			runtime.isAvatarEnabled(),
			ToonShader.isEnabled(),
			ToonShader.getStyle().id(),
			VrmLocomotion.locomotionEnabled(),
			VrmLocomotion.breathingEnabled(),
			VrmLocomotion.swayingEnabled(),
			runtime.springBonesEnabled(),
			runtime.windX(),
			runtime.windY(),
			runtime.windZ());
	}

	public static boolean apply(SceneState state) {
		if (state == null) {
			return false;
		}
		VrmRuntime runtime = VrmRuntime.getInstance();
		runtime.setScale(state.scale());
		Vec3 position = state.position() == null ? null
			: new Vec3(state.position()[0], state.position()[1], state.position()[2]);
		if (position != null) {
			runtime.place(position);
		}
		ToonShader.setEnabled(state.toonEnabled());
		ToonShader.setStyle(ToonStyle.fromSetting(state.toonStyle()));
		VrmLocomotion.setLocomotionEnabled(state.locomotionEnabled());
		VrmLocomotion.setBreathingEnabled(state.breathingEnabled());
		VrmLocomotion.setSwayingEnabled(state.swayingEnabled());
		runtime.setSpringBoneEnabled(state.springBoneEnabled());
		runtime.setWind(state.windX(), state.windY(), state.windZ());

		String model = state.model() == null ? "" : state.model().trim();
		if (model.isEmpty()) {
			applyAfterModel(state);
			return true;
		}
		Path path;
		try {
			path = Path.of(model).toAbsolutePath().normalize();
		} catch (InvalidPathException exception) {
			return false;
		}
		Path loaded = runtime.loadedPath();
		if (loaded != null && loaded.toAbsolutePath().normalize().equals(path)) {
			applyAfterModel(state);
			return true;
		}
		if (!runtime.load(path, position, (success, result) -> {
			if (success) {
				applyAfterModel(state);
			}
		})) {
			return false;
		}
		return true;
	}

	private static void applyAfterModel(SceneState state) {
		VrmRuntime runtime = VrmRuntime.getInstance();
		if (state.expression() == null || state.expression().isBlank()) {
			runtime.clearExpression();
		} else {
			runtime.setExpression(state.expression(), state.expressionWeight());
		}
		runtime.setAvatarEnabled(state.avatarEnabled());
	}
}
