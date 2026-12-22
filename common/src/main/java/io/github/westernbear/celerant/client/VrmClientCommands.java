package io.github.westernbear.celerant.client;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import io.github.westernbear.celerant.client.blueprint.Blueprint;
import io.github.westernbear.celerant.client.blueprint.BlueprintActionParser;
import io.github.westernbear.celerant.client.blueprint.BlueprintStore;
import io.github.westernbear.celerant.client.motion.MotionClip;
import io.github.westernbear.celerant.client.motion.MotionLibrary;
import io.github.westernbear.celerant.client.motion.MotionStudio;
import io.github.westernbear.celerant.client.remote.RemoteLocoApplicator;
import io.github.westernbear.celerant.client.scene.ScenePresetStore;
import io.github.westernbear.celerant.client.scene.SceneState;
import io.github.westernbear.celerant.loco.EmoteCatalog;
import io.github.westernbear.celerant.loco.IdlePresetCatalog;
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
					})))
				.then(source.literal("editor").executes(context -> {
					io.github.westernbear.celerant.client.ui.BlueprintEditorScreen.open();
					return feedback(source, context.getSource(), "Blueprint editor opened");
				}))
				.then(source.literal("add-redeem")
					.then(source.argument("name", StringArgumentType.word())
						.then(source.argument("reward", StringArgumentType.word())
							.then(source.argument("action", StringArgumentType.greedyString()).executes(context ->
								addBlueprintRule(source, context.getSource(),
									StringArgumentType.getString(context, "name"), "redeem",
									StringArgumentType.getString(context, "reward"), 0.0,
									StringArgumentType.getString(context, "action")))))))
				.then(source.literal("create")
					.then(source.argument("name", StringArgumentType.word()).executes(context -> {
						String name = StringArgumentType.getString(context, "name");
						try {
							java.nio.file.Path path = BlueprintStore.blueprintPath(gameDirectory(), name);
							if (Files.exists(path)) {
								return error(source, context.getSource(), "Blueprint already exists: " + name);
							}
							BlueprintStore.save(gameDirectory(), new Blueprint(name, List.of()));
							Blueprints.reload(gameDirectory());
						} catch (IOException | IllegalArgumentException exception) {
							return error(source, context.getSource(),
								"Could not create blueprint: " + exception.getMessage());
						}
						return feedback(source, context.getSource(), "Created blueprint " + name);
					})))
				.then(source.literal("add-chat")
					.then(source.argument("name", StringArgumentType.word())
						.then(source.argument("match", StringArgumentType.word())
							.then(source.argument("action", StringArgumentType.greedyString()).executes(context ->
								addBlueprintRule(source, context.getSource(),
									StringArgumentType.getString(context, "name"), "chat",
									StringArgumentType.getString(context, "match"), 0.0,
									StringArgumentType.getString(context, "action")))))))
				.then(source.literal("add-interval")
					.then(source.argument("name", StringArgumentType.word())
						.then(source.argument("seconds", FloatArgumentType.floatArg(0.1F, 86400.0F))
							.then(source.argument("action", StringArgumentType.greedyString()).executes(context ->
								addBlueprintRule(source, context.getSource(),
									StringArgumentType.getString(context, "name"), "interval", "",
									FloatArgumentType.getFloat(context, "seconds"),
									StringArgumentType.getString(context, "action")))))))
				.then(source.literal("add-manual")
					.then(source.argument("name", StringArgumentType.word())
						.then(source.argument("action", StringArgumentType.greedyString()).executes(context ->
							addBlueprintRule(source, context.getSource(),
								StringArgumentType.getString(context, "name"), "manual", "", 0.0,
								StringArgumentType.getString(context, "action"))))))
				.then(source.literal("delete")
					.then(source.argument("name", StringArgumentType.word()).executes(context -> {
						String name = StringArgumentType.getString(context, "name");
						try {
							if (!BlueprintStore.delete(gameDirectory(), name)) {
								return error(source, context.getSource(), "Blueprint not found: " + name);
							}
							Blueprints.reload(gameDirectory());
						} catch (IOException | IllegalArgumentException exception) {
							return error(source, context.getSource(),
								"Could not delete blueprint: " + exception.getMessage());
						}
						return feedback(source, context.getSource(), "Deleted blueprint " + name);
					}))))
			.then(source.literal("idle")
				.then(source.literal("list").executes(context -> feedback(source, context.getSource(),
					"Idle presets: " + String.join(", ", IdlePresetCatalog.ids()))))
				.then(source.argument("preset", StringArgumentType.word())
					.suggests((context, builder) -> SharedSuggestionProvider.suggest(IdlePresetCatalog.ids(), builder))
					.executes(context -> {
						String preset = StringArgumentType.getString(context, "preset");
						if (!IdlePresetCatalog.contains(preset)) {
							return error(source, context.getSource(), "Unknown idle preset: " + preset);
						}
						VrmLocomotion.setIdlePreset(preset);
						return feedback(source, context.getSource(),
							"Idle preset set to " + VrmLocomotion.idlePreset());
					})))
			.then(source.literal("sound")
				.then(source.literal("stop").executes(context -> {
					SoundCues.stopAll();
					return feedback(source, context.getSource(), "Sound cues stopped");
				}))
				.then(source.literal("play")
					.then(source.argument("id", StringArgumentType.word())
						.executes(context -> playSound(source, context.getSource(),
							StringArgumentType.getString(context, "id"), 1.0F, 1.0F, false))
						.then(source.argument("volume", FloatArgumentType.floatArg(0.0F, 4.0F))
							.executes(context -> playSound(source, context.getSource(),
								StringArgumentType.getString(context, "id"),
								FloatArgumentType.getFloat(context, "volume"), 1.0F, false))
							.then(source.argument("pitch", FloatArgumentType.floatArg(0.5F, 2.0F))
								.executes(context -> playSound(source, context.getSource(),
									StringArgumentType.getString(context, "id"),
									FloatArgumentType.getFloat(context, "volume"),
									FloatArgumentType.getFloat(context, "pitch"), false))
								.then(source.argument("loop", BoolArgumentType.bool())
									.executes(context -> playSound(source, context.getSource(),
										StringArgumentType.getString(context, "id"),
										FloatArgumentType.getFloat(context, "volume"),
										FloatArgumentType.getFloat(context, "pitch"),
										BoolArgumentType.getBool(context, "loop")))))))))
			.then(source.literal("prop")
				.then(source.literal("load")
					.then(source.argument("file", StringArgumentType.string())
						.executes(context -> loadProp(source, context.getSource(),
							StringArgumentType.getString(context, "file"), Props.bone()))
						.then(source.argument("bone", StringArgumentType.word())
							.suggests((context, builder) -> SharedSuggestionProvider.suggest(
								List.of("rightHand", "leftHand", "head", "spine", "hips"), builder))
							.executes(context -> loadProp(source, context.getSource(),
								StringArgumentType.getString(context, "file"),
								StringArgumentType.getString(context, "bone"))))))
				.then(source.literal("attach")
					.then(source.argument("bone", StringArgumentType.word())
						.suggests((context, builder) -> SharedSuggestionProvider.suggest(
							List.of("rightHand", "leftHand", "head", "spine", "hips"), builder))
						.executes(context -> {
							String bone = StringArgumentType.getString(context, "bone");
							if (!Props.setBone(bone)) {
								return error(source, context.getSource(), "Invalid prop bone: " + bone);
							}
							return feedback(source, context.getSource(), "Prop attached to " + Props.bone());
						})))
				.then(source.literal("scale")
					.then(source.argument("value", FloatArgumentType.floatArg(0.001F, 100.0F)).executes(context -> {
						float value = FloatArgumentType.getFloat(context, "value");
						if (!Props.setScale(value)) {
							return error(source, context.getSource(), "Invalid prop scale");
						}
						return feedback(source, context.getSource(), "Prop scale set to " + value);
					})))
				.then(source.literal("offset")
					.then(source.argument("x", FloatArgumentType.floatArg())
						.then(source.argument("y", FloatArgumentType.floatArg())
							.then(source.argument("z", FloatArgumentType.floatArg()).executes(context -> {
								float x = FloatArgumentType.getFloat(context, "x");
								float y = FloatArgumentType.getFloat(context, "y");
								float z = FloatArgumentType.getFloat(context, "z");
								if (!Props.setOffset(x, y, z)) {
									return error(source, context.getSource(), "Invalid prop offset");
								}
								return feedback(source, context.getSource(),
									"Prop offset set to " + x + " " + y + " " + z);
							})))))
				.then(source.literal("rotate")
					.then(source.argument("x", FloatArgumentType.floatArg())
						.then(source.argument("y", FloatArgumentType.floatArg())
							.then(source.argument("z", FloatArgumentType.floatArg()).executes(context -> {
								float x = FloatArgumentType.getFloat(context, "x");
								float y = FloatArgumentType.getFloat(context, "y");
								float z = FloatArgumentType.getFloat(context, "z");
								if (!Props.setRotationDegrees(x, y, z)) {
									return error(source, context.getSource(), "Invalid prop rotation");
								}
								return feedback(source, context.getSource(),
									"Prop rotation set to " + x + " " + y + " " + z);
							})))))
				.then(source.literal("clear").executes(context -> {
					Props.clear();
					return feedback(source, context.getSource(), "Prop cleared");
				}))
				.then(source.literal("info").executes(context ->
					feedback(source, context.getSource(), Props.info()))))
			.then(source.literal("wind")
				.then(source.literal("off").executes(context -> {
					VrmRuntime.getInstance().setWind(0.0F, 0.0F, 0.0F);
					return feedback(source, context.getSource(), "Wind disabled");
				}))
				.then(source.argument("x", FloatArgumentType.floatArg(-100.0F, 100.0F))
					.then(source.argument("y", FloatArgumentType.floatArg(-100.0F, 100.0F))
						.then(source.argument("z", FloatArgumentType.floatArg(-100.0F, 100.0F)).executes(context -> {
							float x = FloatArgumentType.getFloat(context, "x");
							float y = FloatArgumentType.getFloat(context, "y");
							float z = FloatArgumentType.getFloat(context, "z");
							VrmRuntime.getInstance().setWind(x, y, z);
							return feedback(source, context.getSource(),
								"Wind set to " + x + " " + y + " " + z);
						})))))
			.then(source.literal("vmc")
				.then(source.literal("status").executes(context -> {
					var bridge = io.github.westernbear.celerant.client.vmc.VmcBridge.INSTANCE;
					return feedback(source, context.getSource(), "VMC: " + (bridge.isRunning()
						? "listening on UDP " + bridge.port() : "stopped"));
				}))
				.then(source.literal("calibrate").executes(context -> {
					io.github.westernbear.celerant.client.vmc.VmcBridge.INSTANCE.calibrate();
					return feedback(source, context.getSource(), "VMC rest pose calibrated");
				}))
				.then(source.literal("stop").executes(context -> {
					io.github.westernbear.celerant.client.vmc.VmcBridge.INSTANCE.stop();
					VrmRuntime.getInstance().clearExternalPoseRotations();
					return feedback(source, context.getSource(), "VMC receiver stopped");
				}))
				.then(source.literal("start")
					.then(source.argument("port", FloatArgumentType.floatArg(1024.0F, 65535.0F))
						.executes(context -> {
							int port = Math.round(FloatArgumentType.getFloat(context, "port"));
							if (!io.github.westernbear.celerant.client.vmc.VmcBridge.INSTANCE.start(port)) {
								return error(source, context.getSource(),
									"Could not bind VMC/OSC UDP port " + port);
							}
							return feedback(source, context.getSource(),
								"VMC/OSC receiver listening on UDP " + port);
						}))))
			.then(source.literal("stream")
				.then(source.literal("status").executes(context -> {
					var chat = io.github.westernbear.celerant.client.stream.TwitchChatBridge.INSTANCE;
					var redeems = io.github.westernbear.celerant.client.stream.TwitchEventSubBridge.INSTANCE;
					var youtube = io.github.westernbear.celerant.client.stream.YouTubeChatBridge.INSTANCE;
					return feedback(source, context.getSource(),
						"Twitch chat: " + (chat.isRunning() ? "#" + chat.channel() : "stopped")
						+ ", Twitch redeems: " + (redeems.isRunning() ? "#" + redeems.channel() : "stopped")
						+ ", YouTube chat: " + (youtube.isRunning() ? youtube.videoId() : "stopped"));
				}))
				.then(source.literal("stop").executes(context -> {
					io.github.westernbear.celerant.client.stream.TwitchChatBridge.INSTANCE.stop();
					io.github.westernbear.celerant.client.stream.TwitchEventSubBridge.INSTANCE.stop();
					io.github.westernbear.celerant.client.stream.YouTubeChatBridge.INSTANCE.stop();
					return feedback(source, context.getSource(), "Stream integrations stopped");
				}))
				.then(source.literal("twitch")
					.then(source.argument("channel", StringArgumentType.word()).executes(context -> {
						String channel = StringArgumentType.getString(context, "channel");
						if (!io.github.westernbear.celerant.client.stream.TwitchChatBridge.INSTANCE.start(channel)) {
							return error(source, context.getSource(), "Invalid Twitch channel: " + channel);
						}
						return feedback(source, context.getSource(),
							"Connecting to Twitch chat #" + io.github.westernbear.celerant.client.stream.TwitchChatBridge.INSTANCE.channel());
					})))
				.then(source.literal("twitchredeem")
					.then(source.argument("channel", StringArgumentType.word()).executes(context -> {
						String channel = StringArgumentType.getString(context, "channel");
						if (!io.github.westernbear.celerant.client.stream.TwitchEventSubBridge.INSTANCE.start(channel)) {
							return error(source, context.getSource(),
								"Set TWITCH_ACCESS_TOKEN and TWITCH_CLIENT_ID, or invalid channel: " + channel);
						}
						return feedback(source, context.getSource(),
							"Listening for Twitch redemptions on #" + channel);
					})))
				.then(source.literal("youtube")
					.then(source.argument("videoId", StringArgumentType.word()).executes(context -> {
						String videoId = StringArgumentType.getString(context, "videoId");
						if (!io.github.westernbear.celerant.client.stream.YouTubeChatBridge.INSTANCE.start(videoId)) {
							return error(source, context.getSource(), "Set YOUTUBE_ACCESS_TOKEN first");
						}
						return feedback(source, context.getSource(),
							"Connecting to YouTube live chat for " + videoId);
					}))))
			.then(source.literal("vcam")
				.then(source.literal("status").executes(context ->
					feedback(source, context.getSource(), VirtualCameraBridge.INSTANCE.status())))
				.then(source.literal("stop").executes(context -> {
					VirtualCameraBridge.INSTANCE.stop();
					return feedback(source, context.getSource(), "Virtual camera stopped");
				}))
				.then(source.literal("start")
					.executes(context -> startVcam(source, context.getSource(), 8086, 10))
					.then(source.argument("port", FloatArgumentType.floatArg(1024.0F, 65535.0F))
						.executes(context -> startVcam(source, context.getSource(),
							Math.round(FloatArgumentType.getFloat(context, "port")), 10))
						.then(source.argument("fps", FloatArgumentType.floatArg(1.0F, 30.0F))
							.executes(context -> startVcam(source, context.getSource(),
								Math.round(FloatArgumentType.getFloat(context, "port")),
								Math.round(FloatArgumentType.getFloat(context, "fps")))))))));
	}

	private static <S> int addBlueprintRule(Source<S> source, S commandSource, String name,
		String triggerType, String match, double seconds, String actionSpec) {
		Blueprint.Action action = BlueprintActionParser.parse(actionSpec);
		if (action == null) {
			return error(source, commandSource, "Invalid action: " + actionSpec);
		}
		try {
			BlueprintStore.appendRule(gameDirectory(), name,
				new Blueprint.Rule(new Blueprint.Trigger(triggerType, match, seconds), List.of(action)));
			Blueprints.reload(gameDirectory());
		} catch (IOException | IllegalArgumentException exception) {
			return error(source, commandSource, "Could not update blueprint: " + exception.getMessage());
		}
		return feedback(source, commandSource, "Updated blueprint " + name);
	}

	private static <S> int startVcam(Source<S> source, S commandSource, int port, int fps) {
		if (!VirtualCameraBridge.INSTANCE.start(port, fps)) {
			return error(source, commandSource, "Could not start virtual camera on port " + port);
		}
		return feedback(source, commandSource, VirtualCameraBridge.INSTANCE.status());
	}

	private static <S> int playSound(Source<S> source, S commandSource, String id,
		float volume, float pitch, boolean loop) {
		if (!SoundCues.play(id, volume, pitch, loop)) {
			return error(source, commandSource, "Unknown or unavailable sound: " + id);
		}
		return feedback(source, commandSource, "Playing sound " + id);
	}

	private static <S> int loadProp(Source<S> source, S commandSource, String file, String bone) {
		if (!Props.load(file, bone, (success, result) -> {
			if (!success) {
				io.github.westernbear.celerant.Celerant.LOGGER.warn("{}", result);
			}
		})) {
			return error(source, commandSource, "A prop is already loading");
		}
		return feedback(source, commandSource, "Loading prop asynchronously");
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
