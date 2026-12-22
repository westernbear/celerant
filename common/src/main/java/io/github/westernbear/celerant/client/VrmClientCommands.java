package io.github.westernbear.celerant.client;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import io.github.westernbear.celerant.client.motion.MotionClip;
import io.github.westernbear.celerant.client.motion.MotionLibrary;
import io.github.westernbear.celerant.client.motion.MotionStudio;
import io.github.westernbear.celerant.client.remote.RemoteLocoApplicator;
import io.github.westernbear.celerant.client.scene.ScenePresetStore;
import io.github.westernbear.celerant.client.scene.SceneState;
import io.github.westernbear.celerant.loco.EmoteCatalog;
import io.github.westernbear.celerant.loco.VrmLocomotion;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.world.phys.Vec3;

public final class VrmClientCommands {

	public interface Source<S> {
		LiteralArgumentBuilder<S> literal(String name);

		<T> RequiredArgumentBuilder<S, T> argument(String name, ArgumentType<T> type);

		Vec3 position(S source);

		int feedback(S source, String message);

		int error(S source, String message);
	}

	private static boolean registered;

	private VrmClientCommands() {
	}

	public static <S> void register(CommandDispatcher<S> dispatcher, Source<S> source) {
		if (registered) {
			return;
		}
		registered = true;
		dispatcher.register(
			source.literal("celerant").then(source.literal("vrm")
				.then(source.literal("load")
					.then(source.argument("file", StringArgumentType.string()).executes(context -> {
						VrmRuntime runtime = VrmRuntime.getInstance();
						if (!runtime.load(StringArgumentType.getString(context, "file"),
							source.position(context.getSource()))) {
							return error(source, context.getSource(), "A VRM is already loading");
						}
						return feedback(source, context.getSource(), "Loading VRM asynchronously");
					})))
				.then(source.literal("unload").executes(context -> {
					if (!VrmRuntime.getInstance().unload()) {
						return error(source, context.getSource(), "No VRM is loaded");
					}
					return feedback(source, context.getSource(), "VRM unloaded");
				}))
				.then(source.literal("here").executes(context -> {
					VrmRuntime.getInstance().place(source.position(context.getSource()));
					return feedback(source, context.getSource(), "VRM position set to your current position");
				}))
				.then(source.literal("scale")
					.then(source.argument("value", FloatArgumentType.floatArg(0.001F, 100.0F))
						.executes(context -> {
							float scale = FloatArgumentType.getFloat(context, "value");
							VrmRuntime.getInstance().setScale(scale);
							return feedback(source, context.getSource(), "VRM scale set to " + scale);
						})))
				.then(source.literal("avatar")
					.then(source.argument("enabled", BoolArgumentType.bool()).executes(context -> {
						boolean enabled = BoolArgumentType.getBool(context, "enabled");
						VrmRuntime runtime = VrmRuntime.getInstance();
						if (!runtime.setAvatarEnabled(enabled)) {
							return error(source, context.getSource(),
								"Cannot enable avatar: " + runtime.avatarProblem());
						}
						return feedback(source, context.getSource(),
							"VRM avatar " + (enabled ? "enabled" : "disabled"));
					})))
				.then(source.literal("expression")
					.executes(context -> {
						VrmRuntime runtime = VrmRuntime.getInstance();
						String names = String.join(", ", runtime.expressionNames());
						return feedback(source, context.getSource(),
							names.isEmpty() ? "No morph expressions" : names);
					})
					.then(source.literal("clear").executes(context -> {
						if (!VrmRuntime.getInstance().clearExpression()) {
							return error(source, context.getSource(), "No VRM is loaded");
						}
						return feedback(source, context.getSource(), "VRM expression cleared");
					}))
					.then(source.argument("name", StringArgumentType.word())
						.suggests((context, builder) -> SharedSuggestionProvider.suggest(
							VrmRuntime.getInstance().expressionNames(), builder))
						.executes(context -> setExpression(source, context.getSource(),
							StringArgumentType.getString(context, "name"), 1.0F))
						.then(source.argument("weight", FloatArgumentType.floatArg(0.0F, 1.0F))
							.executes(context -> setExpression(source, context.getSource(),
								StringArgumentType.getString(context, "name"),
								FloatArgumentType.getFloat(context, "weight"))))))
				.then(source.literal("remotes").executes(context ->
					feedback(source, context.getSource(), RemoteLocoApplicator.summarize())))
				.then(source.literal("info").executes(context ->
					feedback(source, context.getSource(), VrmRuntime.getInstance().info()))))
			.then(source.literal("emote")
				.then(source.literal("list").executes(context -> feedback(source, context.getSource(),
					"Emotes: " + String.join(", ", EmoteCatalog.ids()))))
				.then(source.literal("stop").executes(context -> {
					VrmLocomotion.stopEmote();
					return feedback(source, context.getSource(), "Emote stopped");
				}))
				.then(source.argument("name", StringArgumentType.word())
					.suggests((context, builder) -> SharedSuggestionProvider.suggest(EmoteCatalog.ids(), builder))
					.executes(context -> {
						String name = StringArgumentType.getString(context, "name");
						if (!VrmLocomotion.startEmote(name)) {
							return error(source, context.getSource(), "Unknown emote: " + name);
						}
						return feedback(source, context.getSource(),
							"Playing emote: " + EmoteCatalog.normalizeId(name));
					})))
			.then(source.literal("motion")
				.then(source.literal("record")
					.then(source.literal("start")
						.then(source.argument("name", StringArgumentType.word()).executes(context -> {
							String name = StringArgumentType.getString(context, "name");
							MotionStudio studio = VrmRuntime.getInstance().motionStudio();
							if (!studio.startRecording(name, VrmRuntime.motionTimeSeconds())) {
								return error(source, context.getSource(), "Could not start motion recording");
							}
							return feedback(source, context.getSource(), "Recording motion: " + name);
						})))
					.then(source.literal("stop").executes(context -> {
						MotionStudio studio = VrmRuntime.getInstance().motionStudio();
						MotionClip clip = studio.stopRecording();
						if (clip == null) {
							return error(source, context.getSource(), "Not recording a motion");
						}
						if (clip.frames().isEmpty()) {
							return error(source, context.getSource(), "Motion clip is empty");
						}
						try {
							MotionLibrary.save(gameDirectory(), clip);
						} catch (IOException | IllegalArgumentException exception) {
							return error(source, context.getSource(),
								"Could not save motion: " + exception.getMessage());
						}
						return feedback(source, context.getSource(), "Saved motion " + clip.name()
							+ " (" + String.format(Locale.ROOT, "%.2f", clip.duration()) + "s)");
					})))
				.then(source.literal("play")
					.then(source.argument("name", StringArgumentType.word())
						.suggests((context, builder) -> SharedSuggestionProvider.suggest(motionNames(), builder))
						.executes(context -> {
							String name = StringArgumentType.getString(context, "name");
							try {
								MotionClip clip = MotionLibrary.load(gameDirectory(), name);
								if (clip.frames().isEmpty()) {
									return error(source, context.getSource(), "Motion clip is empty: " + name);
								}
								VrmRuntime.getInstance().motionStudio().play(clip, VrmRuntime.motionTimeSeconds());
							} catch (IOException | IllegalArgumentException exception) {
								return error(source, context.getSource(),
									"Could not load motion: " + exception.getMessage());
							}
							return feedback(source, context.getSource(), "Playing motion: " + name);
						})))
				.then(source.literal("stop").executes(context -> {
					VrmRuntime.getInstance().motionStudio().stopPlayback();
					return feedback(source, context.getSource(), "Motion playback stopped");
				}))
				.then(source.literal("list").executes(context -> {
					List<String> names = motionNames();
					return feedback(source, context.getSource(),
						names.isEmpty() ? "No motions saved" : String.join(", ", names));
				})))
			.then(source.literal("scene")
				.then(source.literal("save")
					.then(source.argument("name", StringArgumentType.word()).executes(context -> {
						String name = StringArgumentType.getString(context, "name");
						try {
							ScenePresetStore.save(gameDirectory(), name, ScenePresets.capture());
						} catch (IOException | IllegalArgumentException exception) {
							return error(source, context.getSource(),
								"Could not save scene: " + exception.getMessage());
						}
						return feedback(source, context.getSource(), "Saved scene " + name);
					})))
				.then(source.literal("load")
					.then(source.argument("name", StringArgumentType.word())
						.suggests((context, builder) -> SharedSuggestionProvider.suggest(sceneNames(), builder))
						.executes(context -> {
							String name = StringArgumentType.getString(context, "name");
							try {
								SceneState state = ScenePresetStore.load(gameDirectory(), name);
								if (!ScenePresets.apply(state)) {
									return error(source, context.getSource(),
										"Could not apply scene: " + name);
								}
							} catch (IOException | IllegalArgumentException exception) {
								return error(source, context.getSource(),
									"Could not load scene: " + exception.getMessage());
							}
							return feedback(source, context.getSource(), "Loaded scene " + name);
						})))
				.then(source.literal("list").executes(context -> {
					List<String> names = sceneNames();
					return feedback(source, context.getSource(),
						names.isEmpty() ? "No scenes saved" : String.join(", ", names));
				})))
			.then(source.literal("blueprint")
				.then(source.literal("list").executes(context -> {
					Blueprints.ensureLoaded();
					List<String> names = Blueprints.engine().blueprintNames();
					return feedback(source, context.getSource(),
						names.isEmpty() ? "No blueprints loaded" : String.join(", ", names));
				}))
				.then(source.literal("status").executes(context -> {
					Blueprints.ensureLoaded();
					return feedback(source, context.getSource(), Blueprints.status());
				}))
				.then(source.literal("reload").executes(context -> {
					Blueprints.reload(gameDirectory());
					return feedback(source, context.getSource(), Blueprints.status());
				}))
				.then(source.literal("trigger")
					.then(source.argument("name", StringArgumentType.word())
						.suggests((context, builder) -> SharedSuggestionProvider.suggest(
							Blueprints.engine().blueprintNames(), builder))
						.executes(context -> {
							Blueprints.ensureLoaded();
							String name = StringArgumentType.getString(context, "name");
							Blueprints.engine().triggerManual(name);
							return feedback(source, context.getSource(), "Triggered blueprint: " + name);
						})))
				.then(source.literal("chat")
					.then(source.argument("message", StringArgumentType.greedyString()).executes(context -> {
						Blueprints.ensureLoaded();
						Blueprints.engine().onChat(StringArgumentType.getString(context, "message"));
						return feedback(source, context.getSource(), "Blueprint chat trigger fired");
					})))));
	}

	private static java.nio.file.Path gameDirectory() {
		return Minecraft.getInstance().gameDirectory.toPath();
	}

	private static List<String> motionNames() {
		try {
			return MotionLibrary.list(gameDirectory());
		} catch (IOException exception) {
			return List.of();
		}
	}

	private static List<String> sceneNames() {
		try {
			return ScenePresetStore.list(gameDirectory());
		} catch (IOException exception) {
			return List.of();
		}
	}

	private static <S> int setExpression(Source<S> source, S commandSource, String name, float weight) {
		if (!VrmRuntime.getInstance().setExpression(name, weight)) {
			return error(source, commandSource, "Unknown expression or no VRM loaded: " + name);
		}
		return feedback(source, commandSource, "VRM expression set to " + name + " at " + weight);
	}

	private static <S> int feedback(Source<S> source, S commandSource, String message) {
		return source.feedback(commandSource, "[Celerant] " + message);
	}

	private static <S> int error(Source<S> source, S commandSource, String message) {
		return source.error(commandSource, "[Celerant] " + message);
	}
}
