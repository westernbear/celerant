package io.github.westernbear.celerant.client;

import java.io.IOException;
import java.nio.file.Path;

import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.client.blueprint.Blueprint;
import io.github.westernbear.celerant.client.blueprint.BlueprintEngine;
import io.github.westernbear.celerant.client.motion.MotionClip;
import io.github.westernbear.celerant.client.motion.MotionLibrary;
import io.github.westernbear.celerant.client.motion.MotionStudio;
import io.github.westernbear.celerant.client.scene.ScenePresetStore;
import io.github.westernbear.celerant.loco.VrmLocomotion;
import net.minecraft.client.Minecraft;

/**
 * Maps Blueprint actions onto Celerant's local avatar, scene, motion, and wind systems.
 */
public final class ClientBlueprintActions implements BlueprintEngine.ActionExecutor {
	@Override
	public void execute(Blueprint.Action action) {
		if (action == null || action.type() == null) {
			return;
		}
		try {
			switch (action.type()) {
				case "expression" -> {
					float weight = action.a() > 0.0F ? action.a() : 1.0F;
					VrmRuntime.getInstance().setExpression(action.text(), weight);
				}
				case "clear_expression" -> VrmRuntime.getInstance().clearExpression();
				case "emote" -> VrmLocomotion.startEmote(action.text());
				case "stop_emote" -> VrmLocomotion.stopEmote();
				case "toggle_avatar" -> {
					VrmRuntime runtime = VrmRuntime.getInstance();
					runtime.setAvatarEnabled(!runtime.isLocalAvatarActive());
				}
				case "avatar" -> {
					String value = action.text() == null ? "" : action.text().trim();
					boolean enabled = value.equalsIgnoreCase("on") || value.equalsIgnoreCase("true")
						|| (value.isEmpty() && action.a() > 0.0F);
					VrmRuntime.getInstance().setAvatarEnabled(enabled);
				}
				case "wind" -> VrmRuntime.getInstance().setWind(action.a(), action.b(), action.c());
				case "scene_save" -> ScenePresetStore.save(gameDirectory(), action.text(), ScenePresets.capture());
				case "scene_load" -> ScenePresets.apply(ScenePresetStore.load(gameDirectory(), action.text()));
				case "motion_play" -> {
					MotionClip clip = MotionLibrary.load(gameDirectory(), action.text());
					VrmRuntime.getInstance().motionStudio().play(clip, VrmRuntime.motionTimeSeconds());
				}
				case "motion_stop" -> VrmRuntime.getInstance().motionStudio().stopPlayback();
				case "motion_record_start" -> VrmRuntime.getInstance().motionStudio()
					.startRecording(action.text(), VrmRuntime.motionTimeSeconds());
				case "motion_record_stop" -> {
					MotionStudio studio = VrmRuntime.getInstance().motionStudio();
					MotionClip clip = studio.stopRecording();
					if (clip != null && !clip.frames().isEmpty()) {
						MotionLibrary.save(gameDirectory(), clip);
					}
				}
				case "sound" -> SoundCues.play(action.text(),
					action.a() > 0.0F ? action.a() : 1.0F,
					action.b() > 0.0F ? action.b() : 1.0F,
					action.c() > 0.0F);
				case "music" -> SoundCues.play(action.text(),
					action.a() > 0.0F ? action.a() : 1.0F,
					action.b() > 0.0F ? action.b() : 1.0F, true);
				case "stop_sound" -> SoundCues.stopAll();
				case "idle" -> VrmLocomotion.setIdlePreset(action.text());
				case "prop_bone" -> Props.setBone(action.text());
				case "prop_clear" -> Props.clear();
				case "blueprint_trigger" -> Blueprints.engine().triggerManual(action.text());
				default -> Celerant.LOGGER.warn("Unknown Blueprint action type: {}", action.type());
			}
		} catch (IOException | RuntimeException exception) {
			Celerant.LOGGER.warn("Blueprint action {} failed", action.type(), exception);
		}
	}

	private static Path gameDirectory() {
		return Minecraft.getInstance().gameDirectory.toPath();
	}
}
