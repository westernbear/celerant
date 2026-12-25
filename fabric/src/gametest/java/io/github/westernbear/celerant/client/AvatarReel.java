package io.github.westernbear.celerant.client;

import static io.github.westernbear.celerant.client.CelerantFabricClientGameTest.require;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.function.IntConsumer;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import io.github.westernbear.celerant.client.toon.ToonShader;
import io.github.westernbear.celerant.client.toon.ToonStyle;
import io.github.westernbear.celerant.loco.EmoteCatalog;
import io.github.westernbear.celerant.loco.VrmLocomotion;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Records the pictures and clips of the README and the store pages in a generated world. Set
 * {@code CELERANT_REEL} to a comma separated list of scenes, together with {@code CELERANT_VISUAL_VRM} and,
 * for a ShaderPack, {@code CELERANT_SURVEY_PACK}. Clips are numbered by game tick, 20 per second.
 */
public final class AvatarReel {
	private static final String SEED = "celerant";
	/** A clearing between a hill and cherry trees in the world of {@link #SEED}, found with the "scout" scene. */
	private static final BlockPos STAGE = new BlockPos(-1312, 87, 2371);

	private final ClientGameTestContext context;
	private final TestSingleplayerContext world;
	private final List<String> wanted;
	private boolean staged;

	private AvatarReel(ClientGameTestContext context, TestSingleplayerContext world, List<String> wanted) {
		this.context = context;
		this.world = world;
		this.wanted = wanted;
	}

	static boolean requested() {
		String value = System.getenv("CELERANT_REEL");
		return value != null && !value.isBlank();
	}

	static void run(ClientGameTestContext context, Path gameDirectory) {
		require(CelerantFabricClientGameTest.prepareLocalVisualModel(gameDirectory),
			"CELERANT_VISUAL_VRM is required when CELERANT_REEL is set");
		AvatarMotionSheet.enableSurveyPack(context, gameDirectory);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(true)
			.adjustSettings(settings -> {
				settings.setWorldType(settings.getNormalPresetList().stream()
					.filter(entry -> entry.preset() != null && entry.preset().is(WorldPresets.NORMAL))
					.findFirst().orElseThrow());
				settings.setSeed(SEED);
			}).create()) {
			AvatarReel reel = new AvatarReel(context, world,
				Arrays.asList(System.getenv("CELERANT_REEL").trim().split("\\s*,\\s*")));
			for (String command : List.of("weather clear", "gamerule advance_time false", "gamerule spawn_mobs false",
				"gamerule natural_health_regeneration false", "difficulty easy", "time set 1000",
				"gamemode creative @a", "kill @e[type=!player]")) {
				reel.server(command);
			}
			context.runOnClient(client -> {
				client.options.renderDistance().set(14);
				client.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
			});
			CelerantFabricClientGameTest.sendCommand(context, "celerant vrm load "
				+ CelerantFabricClientGameTest.LOCAL_VISUAL_VRM, "Loading VRM asynchronously");
			context.waitFor(client -> !VrmRuntime.getInstance().isLoading()
				&& VrmRuntime.getInstance().info().contains("VRM: "
					+ CelerantFabricClientGameTest.LOCAL_VISUAL_VRM), 2400);
			CelerantFabricClientGameTest.sendCommand(context, "celerant vrm avatar true", "VRM avatar enabled");
			System.out.println("[Celerant reel] skeleton " + context.computeOnClient(client -> {
				var line = new StringBuilder("eye=" + Arrays.toString(VrmRuntime.getInstance().eyeAnchorProfile()));
				VrmRuntime.getInstance().rawSkeletonProfile().forEach((joint, position) ->
					line.append(' ').append(joint).append('=').append(Arrays.toString(position).replace(" ", "")));
				return line.toString();
			}));
			CelerantFabricClientGameTest.setCamera(context, CameraType.THIRD_PERSON_BACK);
			String size = System.getenv().getOrDefault("CELERANT_REEL_SIZE", "1280x720");
			context.getInput().resizeWindow(Integer.parseInt(size.split("x")[0]), Integer.parseInt(size.split("x")[1]));
			context.runOnClient(client -> client.options.fov().set(50));
			context.getInput().pressKey(options -> options.keyToggleGui);
			try {
				reel.scenes();
			} finally {
				AvatarMotionSheet.orbitYaw = Float.NaN;
				context.getInput().pressKey(options -> options.keyToggleGui);
			}
		}
	}

	private void scenes() {
		scene("scout", this::scout);
		scene("hero", () -> {
			stage();
			time(3200);
			for (boolean avatar : new boolean[] {false, true}) {
				avatar(avatar);
				at(0.5, 0.0, 5.5);
				camera(84.0F, 3.0F, 3.4F, 1.0F);
				press(true, options -> options.keySprint, options -> options.keyUp);
				context.waitTicks(10);
				clip(avatar ? "hero-vrm" : "hero-steve", 80, frame -> camera(84.0F - frame * 0.7F, 3.0F, 3.4F, 1.0F));
				press(false, options -> options.keyUp, options -> options.keySprint);
				context.waitTicks(10);
			}
		});
		scene("styles", () -> {
			stage();
			at(0.5, 0.0, -4.5);
			context.runOnClient(client -> client.options.fov().set(30));
			camera(14.0F, 2.0F, 1.9F, 1.36F);
			context.getInput().lookAt(190.0F, 0.0F);
			context.waitTicks(60);
			// Morning to evening: the face shadow has to cross the face with the sun.
			for (boolean toon : new boolean[] {true, false}) {
				CelerantFabricClientGameTest.setToonShaderDisabled(context, !toon);
				time(400);
				context.waitTicks(30);
				for (int frame = 0; frame < 48; frame++) {
					time(400 + frame * 236);
					context.waitTicks(1);
					for (ToonStyle style : toon ? ToonStyle.values() : new ToonStyle[] {ToonStyle.GENSHIN}) {
						context.runOnClient(client -> ToonShader.setStyle(style));
						picture("styles-" + (toon ? style.id() : "off"), frame);
					}
				}
			}
			CelerantFabricClientGameTest.setToonShaderDisabled(context, false);
			context.runOnClient(client -> ToonShader.setStyle(ToonStyle.GENSHIN));
		});
		scene("tune", () -> {
			stage();
			at(0.5, 0.0, -4.5);
			context.runOnClient(client -> client.options.fov().set(30));
			camera(-20.0F, 2.0F, 2.4F, 1.25F);
			context.getInput().lookAt(164.0F, 0.0F);
			time(2600);
			context.waitTicks(60);
			float[] values = defaults(ToonStyle.GENSHIN);
			for (int frame = 0; frame < 96; frame++) {
				float swing = (float) Math.sin(Math.PI * (frame % 32 + 0.5) / 32.0);
				float[] tuned = values.clone();
				if (frame < 32) {
					tuned[index(ToonStyle.GENSHIN, "outlineWidth")] = 1.0F + 2.0F * swing;
				} else if (frame < 64) {
					tuned[0] = 1.0F - 0.55F * swing;
					tuned[1] = 1.0F - 0.35F * swing;
				} else {
					tuned[index(ToonStyle.GENSHIN, "saturation")] = 1.0F - swing;
				}
				context.runOnClient(client -> ToonShader.tune(ToonStyle.GENSHIN, tuned));
				picture("tune", frame);
				context.waitTicks(1);
			}
			context.runOnClient(client -> ToonShader.tune(ToonStyle.GENSHIN, values));
		});
		scene("day", () -> {
			stage();
			at(0.5, 0.0, -4.5);
			camera(42.0F, 3.0F, 3.0F, 1.05F);
			context.getInput().lookAt(212.0F, 0.0F);
			time(0);
			context.waitTicks(60);
			for (int frame = 0; frame < 80; frame++) {
				time(frame * 300);
				context.waitTicks(2);
				picture("day", frame);
			}
		});
		scene("still", () -> {
			stage();
			at(0.5, 0.0, -4.5);
			for (int time : new int[] {2200, 12300}) {
				time(time);
				camera(34.0F, 2.0F, 2.5F, 1.12F);
				context.getInput().lookAt(208.0F, 0.0F);
				context.waitTicks(70);
				context.takeScreenshot("still-" + time);
				CelerantFabricClientGameTest.setToonShaderDisabled(context, true);
				context.waitTicks(6);
				context.takeScreenshot("off-" + time);
				CelerantFabricClientGameTest.setToonShaderDisabled(context, false);
				camera(26.0F, 1.0F, 1.5F, 1.38F);
				context.waitTicks(6);
				context.takeScreenshot("face-" + time);
			}
		});
		scene("avatars", this::avatars);
		scene("emotes", () -> {
			stage();
			at(0.5, 0.0, -4.5);
			time(2200);
			camera(24.0F, 3.0F, 3.0F, 0.95F);
			context.getInput().lookAt(204.0F, 0.0F);
			context.waitTicks(60);
			for (var emote : EmoteCatalog.all()) {
				context.runOnClient(client -> VrmLocomotion.startEmote(emote.id()));
				clip("emote-" + emote.id(), Math.round(emote.durationSeconds() * 20.0F), frame -> { });
				context.runOnClient(client -> VrmLocomotion.stopEmote());
				context.waitTicks(12);
			}
		});
		scene("tracking", this::tracking);
		scene("motions", this::motions);
		scene("night", () -> {
			stage();
			block("campfire", 0, 0, -6);
			block("lantern", 3, 0, -8);
			block("lantern", -1, 0, -10);
			at(0.5, 0.0, -4.4);
			time(14500);
			camera(62.0F, 5.0F, 3.4F, 0.95F);
			context.waitTicks(110);
			clip("night", 80, frame -> camera(62.0F - frame * 0.3F, 5.0F, 3.4F, 0.95F));
		});
		scene("settings", () -> {
			stage();
			at(0.5, 0.0, -4.5);
			camera(20.0F, 2.0F, 2.6F, 1.1F);
			context.waitTicks(40);
			context.getInput().pressKey(options -> options.keyToggleGui);
			CelerantFabricClientGameTest.photographToonSettings(context, "settings");
			context.getInput().pressKey(options -> options.keyToggleGui);
		});
	}

	private void motions() {
		stage();
		motion("stairs", () -> {
			for (int step = 0; step < 7; step++) {
				fill(0, step, -6 - step, 2, step, -6 - step, "stone_brick_stairs[facing=north]");
				fill(0, step, -7 - step, 2, step, -18, "stone_bricks");
			}
			for (boolean natural : new boolean[] {false, true}) {
				VrmLocomotion.setInteractionsEnabled(natural);
				at(2.6, 0.0, -3.5);
				camera(82.0F, 5.0F, 3.2F, 0.85F);
				press(true, options -> options.keyUp);
				context.waitTicks(6);
				clip(natural ? "motion-stairs" : "motion-stairs-before", 60, frame -> { });
				press(false, options -> options.keyUp);
				context.waitTicks(6);
			}
		});
		motion("run", () -> {
			for (boolean natural : new boolean[] {false, true}) {
				VrmLocomotion.setInteractionsEnabled(natural);
				at(1.5, 0.0, 5.5);
				camera(90.0F, 3.0F, 3.4F, 0.9F);
				press(true, options -> options.keySprint, options -> options.keyUp);
				context.waitTicks(14);
				clip(natural ? "motion-run" : "motion-run-before", 60, frame -> { });
				press(false, options -> options.keyUp, options -> options.keySprint);
				context.waitTicks(6);
			}
		});
		motion("leap", () -> {
			at(1.5, 0.0, 5.5);
			camera(70.0F, 3.0F, 4.0F, 1.1F);
			press(true, options -> options.keySprint, options -> options.keyUp);
			context.waitTicks(10);
			press(true, options -> options.keyJump);
			clip("motion-leap", 60, frame -> { });
			press(false, options -> options.keyJump, options -> options.keyUp, options -> options.keySprint);
		});
		motion("climb", () -> {
			fill(0, 0, -7, 2, 11, -7, "cherry_planks");
			fill(1, 0, -6, 1, 11, -6, "ladder[facing=south]");
			at(1.5, 0.0, -5.4);
			camera(120.0F, 0.0F, 3.4F, 0.9F);
			press(true, options -> options.keyUp);
			context.waitTicks(16);
			clip("motion-climb", 60, frame -> { });
			press(false, options -> options.keyUp);
		});
		motion("combo", () -> {
			server("item replace entity @a weapon.mainhand with minecraft:diamond_sword");
			server(String.format(Locale.ROOT, "summon minecraft:husk %d %d %d {NoAI:1b,Silent:1b,Rotation:[0f,0f],"
				+ "attributes:[{id:\"minecraft:max_health\",base:1000}],Health:1000f}",
				STAGE.getX() + 1, STAGE.getY(), STAGE.getZ() - 7));
			at(1.5, 0.0, -4.4);
			camera(78.0F, 4.0F, 3.6F, 1.0F);
			context.waitTicks(20);
			int[] next = {2};
			clip("motion-combo", 60, tick -> {
				if (tick >= next[0]) {
					next[0] += 14;
					context.getInput().pressKey(options -> options.keyAttack);
				}
			});
		});
		motion("bow", () -> {
			server("item replace entity @a weapon.mainhand with minecraft:bow");
			server("item replace entity @a hotbar.8 with minecraft:arrow 64");
			at(1.5, 0.0, -4.4);
			camera(58.0F, 4.0F, 3.0F, 1.1F);
			context.waitTicks(20);
			clip("motion-bow", 60, tick -> {
				if (tick >= 2) {
					press(tick < 34, options -> options.keyUse);
				}
			});
		});
		motion("ride", () -> {
			server(String.format(Locale.ROOT, "summon minecraft:horse %d %d %d {Tame:1b,Variant:1,Rotation:[180f,0f],"
				+ "equipment:{saddle:{id:\"minecraft:saddle\",count:1}}}", STAGE.getX() + 1, STAGE.getY(), STAGE.getZ() + 5));
			at(1.5, 0.0, 5.5);
			server("ride @p mount @e[type=minecraft:horse,limit=1]");
			camera(66.0F, 5.0F, 4.6F, 0.9F);
			press(true, options -> options.keyUp);
			context.waitTicks(12);
			clip("motion-ride", 60, frame -> { });
			press(false, options -> options.keyUp);
			server("ride @p dismount");
		});
		motion("dance", () -> {
			at(1.5, 0.0, -4.4);
			camera(20.0F, 4.0F, 3.2F, 1.0F);
			context.waitTicks(20);
			context.runOnClient(client -> VrmLocomotion.startEmote("dance"));
			clip("motion-dance", 80, frame -> { });
			context.runOnClient(client -> VrmLocomotion.stopEmote());
		});
		motion("greet", () -> {
			server(String.format(Locale.ROOT, "summon minecraft:villager %d %d %d {NoAI:1b,Silent:1b,Rotation:[0f,0f]}",
				STAGE.getX() + 1, STAGE.getY(), STAGE.getZ() - 7));
			at(1.5, 0.0, -4.4);
			camera(75.0F, 4.0F, 3.4F, 1.0F);
			context.waitTicks(10);
			context.getInput().pressKey(options -> options.keyUse);
			clip("motion-greet", 50, frame -> { });
		});
		motion("swim", () -> {
			// A lit reef, with the camera under water as well: seen from above, waves hide the strokes.
			server(String.format(Locale.ROOT, "fillbiome %d %d %d %d %d %d minecraft:warm_ocean", STAGE.getX() - 8,
				STAGE.getY() - 8, STAGE.getZ() - 32, STAGE.getX() + 12, STAGE.getY() + 4, STAGE.getZ() + 9));
			time(6000);
			fill(-9, -7, -33, 13, -1, 10, "sandstone");
			fill(-8, -7, -32, 12, -7, 9, "sand");
			fill(-8, -6, -32, 12, -1, 9, "water");
			Random reef = new Random(5);
			String[] corals = {"tube_coral", "brain_coral", "bubble_coral", "fire_coral", "horn_coral"};
			for (int i = 0; i < 260; i++) {
				int x = reef.nextInt(21) - 8;
				int z = reef.nextInt(41) - 32;
				String coral = corals[reef.nextInt(corals.length)];
				switch (reef.nextInt(4)) {
					case 0, 1 -> block("sea_lantern", x, -7, z);
					case 2 -> {
						block(coral + "_block", x, -6, z);
						block(coral + "_fan[waterlogged=true]", x, -5, z);
					}
					default -> block(coral + "[waterlogged=true]", x, -6, z);
				}
			}
			at(1.5, -2.6, 6.0);
			camera(100.0F, 14.0F, 3.0F, 0.4F);
			press(true, options -> options.keySprint, options -> options.keyUp);
			context.waitTicks(24);
			at(1.5, -2.6, 6.0);
			context.waitTicks(8);
			clip("motion-swim", 60, frame -> { });
			press(false, options -> options.keyUp, options -> options.keySprint);
		});
		motion("glide", () -> {
			server("item replace entity @a armor.chest with minecraft:elytra");
			server("gamemode survival @a");
			server("effect give @a resistance infinite 4 true");
			at(0.5, 34.0, 40.0);
			context.waitTicks(4);
			context.getInput().holdKeyFor(options -> options.keyJump, 2);
			context.waitTicks(10);
			clip("motion-glide", 60, frame -> camera(120.0F - frame * 0.8F, 10.0F, 5.0F, 0.6F));
			server("gamemode creative @a");
		});
	}

	/** The same place and pose for every model in {@code CELERANT_REEL_MODELS}, with a turn of the camera. */
	private void avatars() {
		stage();
		at(0.5, 0.0, -4.5);
		time(2200);
		int index = 0;
		for (String model : System.getenv("CELERANT_REEL_MODELS").split(File.pathSeparator)) {
			String file = "_reel_" + index + ".vrm";
			Path target = context.computeOnClient(client -> client.gameDirectory.toPath())
				.resolve("celerant/models").resolve(file);
			try {
				Files.copy(Path.of(model), target, StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException exception) {
				throw new AssertionError("could not copy " + model, exception);
			}
			target.toFile().deleteOnExit();
			context.getInput().pressKey(options -> options.keyToggleGui);
			CelerantFabricClientGameTest.sendCommand(context, "celerant vrm load " + file, "Loading VRM asynchronously");
			context.waitFor(client -> !VrmRuntime.getInstance().isLoading()
				&& VrmRuntime.getInstance().info().contains("VRM: " + file), 2400);
			CelerantFabricClientGameTest.sendCommand(context, "celerant vrm avatar true", "VRM avatar enabled");
			context.getInput().pressKey(options -> options.keyToggleGui);
			camera(28.0F, 2.0F, 2.7F, 1.0F);
			context.getInput().lookAt(204.0F, 0.0F);
			context.waitTicks(60);
			context.takeScreenshot("avatar-" + index);
			camera(16.0F, 2.0F, 1.5F, 1.4F);
			context.waitTicks(4);
			context.takeScreenshot("avatar-face-" + index);
			context.runOnClient(client -> VrmLocomotion.startEmote("wave"));
			camera(28.0F, 2.0F, 2.7F, 1.0F);
			int current = index;
			clip("avatar-wave-" + current, 60, frame -> { });
			context.runOnClient(client -> VrmLocomotion.stopEmote());
			index++;
		}
	}

	/** Plays the poses of {@code CELERANT_REEL_POSES}, {"clip": [{"rotations": {}, "translations": {}}]}, as a VR addon would. */
	private void tracking() {
		record Pose(Map<String, float[]> rotations, Map<String, float[]> translations) {
		}
		Map<String, List<Pose>> clips;
		try {
			clips = new Gson().fromJson(Files.readString(Path.of(System.getenv("CELERANT_REEL_POSES"))),
				new TypeToken<Map<String, List<Pose>>>() { }.getType());
		} catch (IOException exception) {
			throw new AssertionError("could not read the poses", exception);
		}
		stage();
		time(2600);
		at(0.5, 0.0, -4.5);
		camera(16.0F, 3.0F, 3.3F, 1.0F);
		context.waitTicks(60);
		clips.forEach((name, poses) -> clip("tracking-" + name, poses.size(), frame -> context.runOnClient(client ->
			VrmRuntime.getInstance().setTrackingPoseOverride(poses.get(frame).rotations(), poses.get(frame).translations()))));
		context.runOnClient(client -> VrmRuntime.getInstance().clearPoseOverride());
	}

	private void scout() {
		for (String biome : System.getenv("CELERANT_REEL_BIOMES").split(",")) {
			int index = 0;
			for (BlockPos site : sites(biome)) {
				String name = "scout-" + biome + "-" + index++;
				System.out.println("[Celerant reel] " + name + " " + site.toShortString());
				server(String.format(Locale.ROOT, "tp @a %d.5 %d %d.5 180 0", site.getX(), site.getY(), site.getZ()));
				settle();
				for (int turn = 0; turn < 4; turn++) {
					camera(turn * 90.0F, 6.0F, 4.6F, 0.85F);
					context.waitTicks(4);
					context.takeScreenshot(name + "-" + turn * 90);
				}
			}
		}
	}

	/** Levels a clearing at the foot of the hill and scatters petals and grass over it again. */
	private void stage() {
		if (!staged) {
			at(0.5, 1.0, 0.0);
			settle();
			staged = true;
		}
		server("effect clear @a");
		server("clear @a");
		fill(-2, 0, -40, 9, 12, 8, "air");
		fill(-2, -5, -40, 9, -2, 8, "dirt");
		fill(-2, -1, -40, 9, -1, 8, "grass_block");
		Random random = new Random(7);
		for (int i = 0; i < 190; i++) {
			int x = random.nextInt(12) - 2;
			int z = random.nextInt(48) - 40;
			boolean path = x >= 0 && x <= 6;
			block(!path && random.nextInt(3) == 0 ? "short_grass" : "pink_petals[flower_amount="
				+ (1 + random.nextInt(4)) + "]", x, 0, z);
		}
		server("kill @e[type=!player]");
		// Until the smoke of the last scene is gone.
		context.waitTicks(40);
		time(1300);
		context.runOnClient(client -> client.options.fov().set(50));
	}

	private void motion(String name, Runnable body) {
		String only = System.getenv("CELERANT_REEL_MOTIONS");
		if (only != null && !only.isBlank() && !Arrays.asList(only.split(",")).contains(name)) {
			return;
		}
		stage();
		try {
			body.run();
		} catch (AssertionError problem) {
			// One broken setup must not cost the other clips.
			System.out.println("[Celerant reel] " + name + " incomplete: " + problem);
		}
		VrmLocomotion.setInteractionsEnabled(true);
	}

	/**
	 * Pictures numbered by game tick; {@code before} moves the camera or presses keys. Reading a picture back takes
	 * a tick, now and then two, so a number can be missing.
	 */
	private void clip(String name, int ticks, IntConsumer before) {
		int start = context.computeOnClient(client -> client.player.tickCount);
		for (int tick = 0; tick < ticks; tick = context.computeOnClient(client -> client.player.tickCount) - start) {
			before.accept(tick);
			picture(name, tick);
		}
	}

	private void picture(String name, int frame) {
		context.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "%s_%03d", name, frame))
			.disableCounterPrefix());
	}

	private static float[] defaults(ToonStyle style) {
		List<Float> values = new ArrayList<>();
		style.shading().parameters().forEach(parameter -> values.addAll(parameter.defaults()));
		float[] result = new float[values.size()];
		for (int i = 0; i < result.length; i++) {
			result[i] = values.get(i);
		}
		return result;
	}

	private static int index(ToonStyle style, String key) {
		int index = 0;
		for (var parameter : style.shading().parameters()) {
			if (parameter.key().equals(key)) {
				return index;
			}
			index += parameter.defaults().size();
		}
		throw new AssertionError(key);
	}

	private void avatar(boolean enabled) {
		require(context.computeOnClient(client -> VrmRuntime.getInstance().setAvatarEnabled(enabled)),
			"the avatar must switch");
		context.waitTicks(4);
	}

	private static void camera(float yaw, float pitch, float distance, float height) {
		AvatarMotionSheet.orbitPitch = pitch;
		AvatarMotionSheet.orbitDistance = distance;
		AvatarMotionSheet.orbitHeight = height;
		AvatarMotionSheet.orbitYaw = yaw;
	}

	@SafeVarargs
	private void press(boolean down, Function<Options, KeyMapping>... keys) {
		for (var key : keys) {
			if (down) {
				context.getInput().holdKey(key);
			} else {
				context.getInput().releaseKey(key);
			}
		}
	}

	private void time(int time) {
		server("time set " + time);
	}

	private void block(String block, int x, int y, int z) {
		server(String.format(Locale.ROOT, "setblock %d %d %d minecraft:%s", STAGE.getX() + x, STAGE.getY() + y,
			STAGE.getZ() + z, block));
	}

	private void fill(int x, int y, int z, int toX, int toY, int toZ, String block) {
		server(String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:%s", STAGE.getX() + x, STAGE.getY() + y,
			STAGE.getZ() + z, STAGE.getX() + toX, STAGE.getY() + toY, STAGE.getZ() + toZ, block));
	}

	/** The flattest places near the closest patch of a biome, with room to run north from. */
	private List<BlockPos> sites(String biome) {
		var key = ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(biome));
		return world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			var found = level.findClosestBiome3d(holder -> holder.is(key), new BlockPos(0, 90, 0), 6400, 32, 64);
			if (found == null) {
				System.out.println("[Celerant reel] no " + biome);
				return List.of();
			}
			BlockPos center = found.getFirst();
			for (int x = -5; x <= 5; x++) {
				for (int z = -5; z <= 5; z++) {
					level.getChunk((center.getX() >> 4) + x, (center.getZ() >> 4) + z);
				}
			}
			record Site(BlockPos position, int cost) {
			}
			List<Site> sites = new ArrayList<>();
			for (int x = center.getX() - 60; x <= center.getX() + 60; x += 3) {
				for (int z = center.getZ() - 50; z <= center.getZ() + 70; z += 3) {
					int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
					if (!level.getBiome(new BlockPos(x, ground, z)).is(key)) {
						continue;
					}
					int cost = 0;
					for (int dx = -3; dx <= 3; dx++) {
						for (int dz = -16; dz <= 3; dz++) {
							cost += Math.min(6, Math.abs(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
								x + dx, z + dz) - ground));
						}
					}
					sites.add(new Site(new BlockPos(x, ground, z), cost));
				}
			}
			sites.sort(Comparator.comparingInt(Site::cost));
			List<BlockPos> picked = new ArrayList<>();
			for (Site site : sites) {
				if (picked.size() < 3 && picked.stream().noneMatch(other -> other.closerThan(site.position(), 28.0))) {
					picked.add(site.position());
				}
			}
			return picked;
		});
	}

	private void scene(String name, Runnable body) {
		if (wanted.contains(name)) {
			body.run();
		}
	}

	/** Distant chunks of a generated world can keep arriving for minutes; the near ones are enough. */
	private void settle() {
		try {
			world.getConnection().waitForChunksRender(true, 500);
		} catch (AssertionError stillLoading) {
			System.out.println("[Celerant reel] not every chunk is there yet");
		}
	}

	/** Puts the player on the stage, facing north. */
	private void at(double x, double y, double z) {
		server(String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f 180 0", STAGE.getX() + x, STAGE.getY() + y,
			STAGE.getZ() + z));
		context.waitTicks(1);
		context.runOnClient(client -> {
			// A standing player turns the head first and the body only after it.
			client.player.setYBodyRot(180.0F);
			client.player.yBodyRotO = 180.0F;
		});
	}

	private void server(String command) {
		world.getServer().runCommand(command);
		world.getConnection().waitForClientboundPackets();
	}
}
