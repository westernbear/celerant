package io.github.westernbear.celerant.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/**
 * Drives the real player through every terrain, object and entity interaction and photographs the avatar from
 * the side. Set {@code CELERANT_MOTION_SHEET=all} or a comma separated list of scenario names, together with
 * {@code CELERANT_VISUAL_VRM}. Each picture also prints where the joints ended up, in metres, avatar space.
 */
public final class AvatarMotionSheet {
	/** World yaw the test camera looks along; NaN leaves the vanilla camera alone. */
	public static volatile float orbitYaw = Float.NaN;
	public static volatile float orbitPitch = 6.0F;
	public static volatile float orbitDistance = 4.6F;
	public static volatile float orbitHeight = 0.85F;

	private static final List<String> JOINTS = List.of("hips", "head", "leftHand", "rightHand", "leftLowerLeg",
		"rightLowerLeg", "leftFoot", "rightFoot");
	private static final float SIDE = 90.0F;
	private static final float FRONT = 0.0F;
	private static final float THREE_QUARTER = 45.0F;

	private final ClientGameTestContext context;
	private final TestSingleplayerContext world;
	private final TestServerConnection connection;
	private final List<String> wanted;
	private final int floor;

	private AvatarMotionSheet(ClientGameTestContext context, TestSingleplayerContext world, List<String> wanted) {
		this.context = context;
		this.world = world;
		this.connection = world.getConnection();
		this.wanted = wanted;
		this.floor = context.computeOnClient(client -> (int) Math.floor(client.player.getY() + 0.01));
	}

	static boolean requested() {
		String value = System.getenv("CELERANT_MOTION_SHEET");
		return value != null && !value.isBlank();
	}

	static void run(ClientGameTestContext context, Path gameDirectory) {
		CelerantFabricClientGameTest.require(CelerantFabricClientGameTest.prepareLocalVisualModel(gameDirectory),
			"CELERANT_VISUAL_VRM is required when CELERANT_MOTION_SHEET is set");
		enableSurveyPack(context, gameDirectory);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(true).create()) {
			CelerantFabricClientGameTest.require(!context.computeOnClient(client -> client.gui.screen() != null
				&& client.gui.screen().getClass().getSimpleName().startsWith("DebugLoadFailed")),
				"Iris cannot run this ShaderPack; its own error is in the log above");
			world.getConnection().waitForChunksRender(true, 1200);
			AvatarMotionSheet sheet = new AvatarMotionSheet(context, world,
				Arrays.asList(System.getenv("CELERANT_MOTION_SHEET").trim().split("\\s*,\\s*")));
			for (String command : List.of("weather clear", "gamerule advance_time false", "gamerule spawn_mobs false",
				"gamerule natural_health_regeneration false", "gamerule immediate_respawn true",
				"gamerule keep_inventory true", "difficulty easy", "time set 6000",
				"kill @e[type=!player]")) {
				sheet.server(command);
			}
			CelerantFabricClientGameTest.sendCommand(context, "celerant vrm load "
				+ CelerantFabricClientGameTest.LOCAL_VISUAL_VRM, "Loading VRM asynchronously");
			context.waitFor(client -> !VrmRuntime.getInstance().isLoading()
				&& VrmRuntime.getInstance().info().contains("VRM: "
					+ CelerantFabricClientGameTest.LOCAL_VISUAL_VRM), 2400);
			CelerantFabricClientGameTest.sendCommand(context, "celerant vrm avatar true", "VRM avatar enabled");
			CelerantFabricClientGameTest.setCamera(context, CameraType.THIRD_PERSON_BACK);
			context.getInput().resizeWindow(720, 720);
			context.runOnClient(client -> client.options.fov().set(35));
			context.getInput().pressKey(options -> options.keyToggleGui);
			// CELERANT_MOTION_INTERACTIONS=false photographs the plain walk cycle for comparison.
			io.github.westernbear.celerant.loco.VrmLocomotion.setInteractionsEnabled(
				!"false".equals(System.getenv("CELERANT_MOTION_INTERACTIONS")));
			context.waitTicks(20);
			try {
				sheet.scenarios();
			} finally {
				orbitYaw = Float.NaN;
				context.getInput().pressKey(options -> options.keyToggleGui);
			}
		}
	}

	/** Copies the ShaderPack in {@code CELERANT_SURVEY_PACK} into the test game and turns it on. */
	static void enableSurveyPack(ClientGameTestContext context, Path gameDirectory) {
		String pack = System.getenv("CELERANT_SURVEY_PACK");
		if (pack != null && !pack.isBlank()) {
			Path copy = gameDirectory.resolve("shaderpacks").resolve("CelerantSurvey.zip");
			try {
				Files.createDirectories(copy.getParent());
				Files.copy(Path.of(pack), copy, StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException exception) {
				throw new AssertionError("could not copy CELERANT_SURVEY_PACK", exception);
			}
			copy.toFile().deleteOnExit();
			CelerantFabricClientGameTest.enableShaderPack(context, copy);
		}
	}

	private void scenarios() {
		light();
		terrain();
		objects();
		entities();
	}

	/** The places where a shader pack can disagree with the toon pass: other light, water, glass, edges. */
	private void light() {
		scenario("pack", () -> {
			packShot("noon", THREE_QUARTER, 6000);
			frames("on");
			CelerantFabricClientGameTest.setToonShaderDisabled(context, true);
			frames("off");
			CelerantFabricClientGameTest.setToonShaderDisabled(context, false);
			packShot("morning", THREE_QUARTER, 1000);
			packShot("sunset", THREE_QUARTER, 12500);
			packShot("night", THREE_QUARTER, 18000);
			server(String.format(Locale.ROOT, "fill -1 %d 1 -1 %d 1 minecraft:glass", floor, floor));
			server(String.format(Locale.ROOT, "fill 0 %d 1 0 %d 1 minecraft:oak_fence", floor, floor + 1));
			server(String.format(Locale.ROOT, "setblock 1 %d 1 minecraft:lime_stained_glass", floor));
			packShot("behind", FRONT, 3500);
			server(String.format(Locale.ROOT, "fill -4 %d -7 4 %d 4 minecraft:stone hollow", floor, floor + 4));
			server(String.format(Locale.ROOT, "fill -3 %d -6 3 %d 3 minecraft:air", floor, floor + 3));
			packShot("cave", FRONT, 6000);
			server(String.format(Locale.ROOT, "setblock 2 %d 1 minecraft:torch", floor));
			packShot("torch", FRONT, 6000);
			server(String.format(Locale.ROOT, "fill -5 %d -8 5 %d 6 minecraft:air", floor, floor + 6));
			pool(1);
			at(0.5, floor - 1.0, 0.0);
			packShot("water", THREE_QUARTER, 3500);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(10);
			shot("pack-water-walk", SIDE);
			context.getInput().releaseKey(options -> options.keyUp);
			server(String.format(Locale.ROOT, "fill -5 %d -15 5 %d 9 minecraft:stone hollow", floor - 2, floor + 5));
			server(String.format(Locale.ROOT, "fill -5 %d -15 5 %d 9 minecraft:glass", floor + 5, floor + 5));
			server(String.format(Locale.ROOT, "fill -4 %d -14 4 %d 8 minecraft:water", floor - 1, floor + 4));
			context.waitTicks(10);
			packShot("dive", THREE_QUARTER, 3500);
			server(String.format(Locale.ROOT, "fill -5 %d -15 5 %d 9 minecraft:air", floor, floor + 5));
			server(String.format(Locale.ROOT, "fill -5 %d -15 5 %d 9 minecraft:grass_block", floor - 2, floor - 1));
			at(0.5, floor, 0.0);
			server(String.format(Locale.ROOT, "fill -2 %d -1 3 %d 2 minecraft:stone", floor + 4, floor + 4));
			packShot("shade", THREE_QUARTER, 6000);
			server(String.format(Locale.ROOT, "fill -2 %d -1 3 %d 2 minecraft:air", floor + 4, floor + 4));
			server("gamemode survival @a");
			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			context.waitTicks(10);
			context.takeScreenshot("motion-pack-inventory");
			context.setScreen(() -> null);
			server("gamemode creative @a");
			CelerantFabricClientGameTest.setCamera(context, CameraType.FIRST_PERSON);
			context.getInput().lookAt(0.0F, 0.0F);
			context.waitTicks(20);
			context.takeScreenshot("motion-pack-first");
			context.getInput().lookAt(0.0F, 60.0F);
			context.waitTicks(20);
			context.takeScreenshot("motion-pack-first-down");
			CelerantFabricClientGameTest.setCamera(context, CameraType.THIRD_PERSON_BACK);
		});
	}

	private void packShot(String name, float yaw, int time) {
		server("time set " + time);
		orbitYaw = yaw;
		// Exposure and temporal filters of the pack need a while to settle.
		context.waitTicks(40);
		shot("pack-" + name, yaw);
		// The same scene lit by the pack alone: what the character's brightness and tint should follow.
		CelerantFabricClientGameTest.setToonShaderDisabled(context, true);
		context.waitTicks(10);
		shot("pack-" + name + "-off", yaw);
		CelerantFabricClientGameTest.setToonShaderDisabled(context, false);
	}

	private void frames(String name) {
		System.out.println("[Celerant pack] toon " + name + " "
			+ CelerantFabricClientGameTest.captureFrameStats(context));
	}

	private void terrain() {
		scenario("idle", () -> {
			context.waitTicks(40);
			shot("idle-front", FRONT);
			shot("idle-side", SIDE);
		});
		scenario("walk", () -> strides("walk", false, false));
		scenario("sprint", () -> strides("sprint", true, false));
		scenario("sneak", () -> strides("sneak", false, true));
		scenario("strafe", () -> {
			context.getInput().holdKey(options -> options.keyLeft);
			context.waitTicks(12);
			burst("strafe", FRONT, 3, 3);
			context.getInput().releaseKey(options -> options.keyLeft);
			context.waitTicks(20);
			context.getInput().holdKey(options -> options.keyDown);
			context.waitTicks(12);
			burst("backpedal", SIDE, 3, 3);
			context.getInput().releaseKey(options -> options.keyDown);
		});
		scenario("stop", () -> {
			context.getInput().holdKey(options -> options.keySprint);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(30);
			context.getInput().releaseKey(options -> options.keyUp);
			context.getInput().releaseKey(options -> options.keySprint);
			burst("stop", SIDE, 4, 3);
		});
		scenario("turn", () -> {
			context.waitTicks(20);
			context.getInput().lookAt(90.0F, 0.0F);
			burst("turn", FRONT, 4, 3);
		});
		scenario("stairs", () -> {
			for (int step = 0; step < 8; step++) {
				server(String.format(Locale.ROOT, "fill -1 %d %d 1 %d %d minecraft:stone_brick_stairs[facing=north]",
					floor + step, -3 - step, floor + step, -3 - step));
				server(String.format(Locale.ROOT, "fill -1 %d %d 1 %d %d minecraft:stone_bricks",
					floor + step, -4 - step, floor + step, -12));
			}
			at(0.5, floor, 0.0);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(24);
			burst("stairs-up", SIDE, 4, 3);
			context.getInput().releaseKey(options -> options.keyUp);
			context.waitTicks(20);
			shot("stairs-stand", SIDE);
			context.getInput().lookAt(0.0F, 0.0F);
			context.waitTicks(20);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(4);
			burst("stairs-down", 270.0F, 4, 3);
			context.getInput().releaseKey(options -> options.keyUp);
			at(0.5, floor + 8.0, -11.0);
			context.getInput().holdKey(options -> options.keySprint);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(8);
			burst("stairs-run-down", 270.0F, 5, 2);
			context.getInput().releaseKey(options -> options.keyUp);
			context.getInput().releaseKey(options -> options.keySprint);
		});
		scenario("uneven", () -> {
			server(String.format(Locale.ROOT, "fill -3 %d -3 -1 %d 3 minecraft:stone_slab", floor, floor));
			at(-0.05, floor + 0.5, 0.0);
			context.waitTicks(30);
			shot("uneven-slab", FRONT);
			server(String.format(Locale.ROOT, "fill -3 %d -3 -1 %d 3 minecraft:air", floor, floor));
			server(String.format(Locale.ROOT, "fill -3 %d -3 3 %d -1 minecraft:stone_slab", floor, floor));
			at(0.5, floor + 0.5, 0.2);
			context.waitTicks(30);
			shot("uneven-ledge", SIDE);
		});
		scenario("jump", () -> {
			context.getInput().holdKeyFor(options -> options.keyJump, 2);
			burst("jump", SIDE, 6, 2);
		});
		scenario("fall", () -> {
			server("gamemode survival @a");
			at(0.5, floor + 9.0, 0.0);
			context.waitFor(client -> client.player.getY() < floor + 4.0, 100);
			shot("fall-air", SIDE);
			context.waitFor(client -> client.player.onGround(), 100);
			burst("fall-hard-landing", SIDE, 4, 3);
			context.waitTicks(20);
			at(0.5, floor + 9.0, 0.0);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitFor(client -> client.player.onGround(), 100);
			burst("fall-roll-landing", SIDE, 5, 2);
			context.getInput().releaseKey(options -> options.keyUp);
		});
		scenario("wade", () -> {
			pool(1);
			at(0.5, floor - 1.0, 0.0);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(14);
			burst("wade", SIDE, 3, 4);
			context.getInput().releaseKey(options -> options.keyUp);
		});
		scenario("swim", () -> {
			pool(4);
			at(0.5, floor - 1.4, 4.0);
			context.getInput().holdKey(options -> options.keyJump);
			context.waitTicks(20);
			burst("tread", SIDE, 2, 8);
			context.getInput().releaseKey(options -> options.keyJump);
			at(0.5, floor - 2.5, 6.0);
			context.getInput().holdKey(options -> options.keySprint);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(16);
			burst("swim", SIDE, 6, 6);
			at(0.5, floor - 0.9, 6.0);
			context.waitTicks(16);
			burst("swim-surface", SIDE, 4, 5);
			context.getInput().releaseKey(options -> options.keyUp);
			context.getInput().releaseKey(options -> options.keySprint);
		});
		scenario("crawl", () -> {
			server(String.format(Locale.ROOT, "fill -2 %d -12 2 %d 2 minecraft:glass", floor + 1, floor + 1));
			context.waitTicks(10);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(14);
			burst("crawl", SIDE, 3, 5);
			context.getInput().releaseKey(options -> options.keyUp);
		});
		scenario("climb", () -> {
			server(String.format(Locale.ROOT, "fill -1 %d -1 1 %d -1 minecraft:oak_planks", floor, floor + 12));
			server(String.format(Locale.ROOT, "fill 0 %d 0 0 %d 0 minecraft:ladder[facing=south]", floor, floor + 12));
			at(0.5, floor, 0.5);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(24);
			burst("climb", SIDE, 6, 3);
			shot("climb-back", 180.0F);
			context.getInput().releaseKey(options -> options.keyUp);
			context.getInput().holdKey(options -> options.keyShift);
			context.waitTicks(16);
			shot("climb-hang", SIDE);
			context.getInput().releaseKey(options -> options.keyShift);
		});
		scenario("glide", () -> {
			server("item replace entity @a armor.chest with minecraft:elytra");
			server("gamemode survival @a");
			at(0.5, floor + 40.0, 30.0);
			context.waitTicks(4);
			context.getInput().holdKeyFor(options -> options.keyJump, 2);
			context.waitTicks(16);
			shot("glide-side", SIDE);
			shot("glide-three-quarter", THREE_QUARTER);
			context.waitTicks(16);
			shot("glide-late", SIDE);
		});
		scenario("fly", () -> {
			// The game ends a flight that touches the ground.
			at(0.5, floor + 3.0, 0.0);
			context.runOnClient(client -> {
				client.player.getAbilities().flying = true;
				client.player.onUpdateAbilities();
			});
			context.waitTicks(20);
			shot("fly-hover", SIDE);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(16);
			shot("fly-forward", SIDE);
			context.getInput().releaseKey(options -> options.keyUp);
			context.runOnClient(client -> {
				client.player.getAbilities().flying = false;
				client.player.onUpdateAbilities();
			});
		});
		scenario("cold", () -> {
			server("gamemode survival @a");
			server(String.format(Locale.ROOT, "fill -1 %d -1 1 %d 1 minecraft:powder_snow", floor, floor));
			context.waitTicks(150);
			burst("cold", FRONT, 2, 3);
		});
	}

	private void objects() {
		scenario("boat", () -> {
			pool(2);
			server(String.format(Locale.ROOT, "summon minecraft:oak_boat 0 %d 4 {Rotation:[180f,0f]}", floor));
			at(0.5, floor + 0.3, 4.0);
			server("ride @p mount @e[type=minecraft:oak_boat,limit=1]");
			context.waitTicks(20);
			shot("boat-sit", SIDE);
			context.getInput().holdKey(options -> options.keyUp);
			context.waitTicks(10);
			burst("boat-row", SIDE, 3, 5);
			context.getInput().releaseKey(options -> options.keyUp);
		});
		scenario("horse", () -> {
			server(String.format(Locale.ROOT, "summon minecraft:horse 0 %d 0 {Tame:1b,NoAI:1b,Rotation:[180f,0f],"
				+ "equipment:{saddle:{id:\"minecraft:saddle\",count:1}}}", floor));
			server("ride @p mount @e[type=minecraft:horse,limit=1]");
			context.waitTicks(20);
			shot("horse-side", SIDE);
			shot("horse-front", FRONT);
		});
		scenario("minecart", () -> {
			server(String.format(Locale.ROOT, "summon minecraft:minecart 0 %d 0", floor));
			server("ride @p mount @e[type=minecraft:minecart,limit=1]");
			context.waitTicks(20);
			shot("minecart", SIDE);
		});
		scenario("bed", () -> {
			server("time set 18000");
			server(String.format(Locale.ROOT, "setblock 0 %d -1 minecraft:red_bed[part=foot,facing=north]", floor));
			server(String.format(Locale.ROOT, "setblock 0 %d -2 minecraft:red_bed[part=head,facing=north]", floor));
			at(0.5, floor, 0.8);
			context.getInput().lookAt(180.0F, 60.0F);
			context.waitTicks(5);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(30);
			// Daylight would wake the sleeper.
			server("effect give @a minecraft:night_vision 30 0 true");
			context.waitTicks(4);
			// The chat box of the bed screen covers the lower half.
			orbitHeight = -0.6F;
			shot("bed", SIDE);
			orbitHeight = 0.85F;
		});
		scenario("mine", () -> {
			server("gamemode survival @a");
			server(String.format(Locale.ROOT, "fill -1 %d -2 1 %d -2 minecraft:obsidian", floor, floor + 2));
			for (String tool : List.of("iron_pickaxe", "iron_axe", "iron_shovel")) {
				server("item replace entity @a weapon.mainhand with minecraft:" + tool);
				context.waitTicks(10);
				context.getInput().lookAt(180.0F, tool.contains("shovel") ? 50.0F : 15.0F);
				context.getInput().holdKey(options -> options.keyAttack);
				context.waitTicks(6);
				burst("mine-" + tool, SIDE, 4, 2);
				context.getInput().releaseKey(options -> options.keyAttack);
				context.waitTicks(10);
			}
		});
		scenario("use", () -> {
			server(String.format(Locale.ROOT, "setblock 0 %d -2 minecraft:stone", floor + 1));
			server(String.format(Locale.ROOT, "setblock 0 %d -1 minecraft:lever[face=wall,facing=south]", floor + 1));
			at(0.5, floor, -0.3);
			context.getInput().lookAt(180.0F, 10.0F);
			context.waitTicks(10);
			context.getInput().pressKey(options -> options.keyUse);
			burst("use-lever", SIDE, 4, 2);
			context.waitTicks(10);
			server(String.format(Locale.ROOT, "fill 0 %d -2 0 %d -1 minecraft:air", floor + 1, floor + 1));
			at(0.5, floor, 0.0);
			server("item replace entity @a weapon.mainhand with minecraft:oak_planks 64");
			context.waitTicks(5);
			context.getInput().lookAt(180.0F, 50.0F);
			context.waitTicks(4);
			context.getInput().pressKey(options -> options.keyUse);
			burst("use-place", SIDE, 3, 2);
		});
		scenario("items", () -> {
			server("gamemode survival @a");
			server("effect give @a minecraft:hunger 20 200 true");
			server("item replace entity @a hotbar.8 with minecraft:arrow 64");
			context.waitTicks(200);
			for (String item : List.of("bow", "crossbow", "trident", "shield", "spyglass", "goat_horn", "bread",
				"brush", "iron_spear", "fishing_rod")) {
				server("item replace entity @a weapon.mainhand with minecraft:" + item);
				context.waitTicks(8);
				if ("brush".equals(item)) {
					server(String.format(Locale.ROOT, "setblock 0 %d -2 minecraft:suspicious_sand", floor));
					context.getInput().lookAt(180.0F, 35.0F);
				}
				context.waitTicks(4);
				context.getInput().holdKey(options -> options.keyUse);
				if ("fishing_rod".equals(item)) {
					// Holding the key would cast and reel in turns.
					context.waitTicks(1);
					context.getInput().releaseKey(options -> options.keyUse);
				}
				context.waitTicks("crossbow".equals(item) ? 12 : 16);
				shot("item-" + item + "-side", SIDE);
				shot("item-" + item + "-front", FRONT);
				context.waitTicks("crossbow".equals(item) ? 16 : 0);
				if (!"fishing_rod".equals(item)) {
					context.getInput().releaseKey(options -> options.keyUse);
				}
				context.waitTicks(6);
				if ("crossbow".equals(item)) {
					shot("item-crossbow-loaded", SIDE);
				}
				context.getInput().lookAt(180.0F, 0.0F);
			}
		});
		scenario("hold", () -> {
			server("item replace entity @a weapon.mainhand with minecraft:diamond_sword");
			server("item replace entity @a weapon.offhand with minecraft:torch");
			context.waitTicks(20);
			shot("hold-side", SIDE);
			shot("hold-front", FRONT);
			strides("hold-walk", false, false);
		});
		scenario("campfire", () -> {
			server(String.format(Locale.ROOT, "setblock 0 %d -2 minecraft:campfire", floor));
			context.waitTicks(80);
			shot("campfire", SIDE);
			context.waitTicks(20);
			shot("campfire-front", THREE_QUARTER);
		});
	}

	private void entities() {
		scenario("attack", () -> {
			server("item replace entity @a weapon.mainhand with minecraft:diamond_sword");
			server(String.format(Locale.ROOT, "summon minecraft:iron_golem 0 %d -2.6 {NoAI:1b,Health:1000f}", floor));
			context.waitTicks(20);
			for (int hit = 1; hit <= 3; hit++) {
				context.getInput().pressKey(options -> options.keyAttack);
				burst("attack-" + hit, SIDE, 4, 2);
				context.waitTicks(5);
			}
			context.getInput().holdKeyFor(options -> options.keyJump, 2);
			context.waitFor(client -> client.player.getDeltaMovement().y < -0.1, 100);
			context.getInput().pressKey(options -> options.keyAttack);
			burst("attack-plunge", SIDE, 4, 2);
		});
		scenario("hurt", () -> {
			server("gamemode survival @a");
			server("effect give @a minecraft:instant_health 1 10 true");
			for (String side : List.of("front", "back", "left")) {
				String from = switch (side) {
					case "front" -> "0 " + floor + " -2";
					case "back" -> "0 " + floor + " 2";
					default -> "-2 " + floor + " 0";
				};
				at(0.5, floor, 0.0);
				server("execute positioned " + from + " run summon minecraft:armor_stand ~ ~ ~ {Tags:[\"hitter\"]}");
				server("damage @p 1 minecraft:mob_attack by @e[tag=hitter,limit=1]");
				burst("hurt-" + side, "left".equals(side) ? FRONT : SIDE, 3, 3);
				server("kill @e[tag=hitter]");
				context.waitTicks(24);
			}
		});
		scenario("look", () -> {
			server(String.format(Locale.ROOT, "summon minecraft:cat 1.6 %d -1.6 {NoAI:1b}", floor));
			context.waitTicks(60);
			shot("look-cat", FRONT);
			server("kill @e[type=minecraft:cat]");
			server(String.format(Locale.ROOT, "summon minecraft:villager -1.8 %d -1.6 {NoAI:1b}", floor));
			context.waitTicks(60);
			shot("look-villager", FRONT);
			context.getInput().lookAt(140.0F, 25.0F);
			context.waitTicks(4);
			shot("look-head-left-down", FRONT);
			shot("look-head-left-down-side", SIDE);
		});
		scenario("greet", () -> {
			server(String.format(Locale.ROOT, "summon minecraft:villager 0 %d -2 {NoAI:1b,VillagerData:"
				+ "{profession:\"minecraft:farmer\",level:2,type:\"minecraft:plains\"}}", floor));
			context.waitTicks(10);
			context.getInput().pressKey(options -> options.keyUse);
			burst("greet-villager", SIDE, 4, 3);
			context.runOnClient(client -> client.player.closeContainer());
		});
		scenario("riptide", () -> {
			pool(3);
			server("gamemode survival @a");
			server("item replace entity @a weapon.mainhand with minecraft:trident[enchantments={riptide:3}]");
			at(0.5, floor - 1.0, 5.0);
			context.getInput().lookAt(180.0F, -35.0F);
			context.waitTicks(5);
			context.getInput().holdKey(options -> options.keyUse);
			context.waitTicks(14);
			context.getInput().releaseKey(options -> options.keyUse);
			burst("riptide", SIDE, 3, 2);
		});
		scenario("death", () -> {
			server("gamemode survival @a");
			server("gamerule immediate_respawn false");
			server("damage @p 1000 minecraft:mob_attack");
			burst("death", SIDE, 4, 4);
		});
	}

	private void strides(String name, boolean sprint, boolean sneak) {
		if (sprint) {
			context.getInput().holdKey(options -> options.keySprint);
		}
		if (sneak) {
			context.getInput().holdKey(options -> options.keyShift);
			context.waitTicks(12);
			shot(name + "-stand", SIDE);
		}
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(20);
		burst(name, SIDE, 6, 2);
		context.getInput().releaseKey(options -> options.keyUp);
		context.getInput().releaseKey(options -> options.keyShift);
		context.getInput().releaseKey(options -> options.keySprint);
	}

	private void pool(int depth) {
		server(String.format(Locale.ROOT, "fill -4 %d -14 4 %d 8 minecraft:water", floor - depth, floor - 1));
	}

	private void scenario(String name, Runnable body) {
		if (!wanted.contains("all") && !wanted.contains(name)) {
			return;
		}
		if (context.computeOnClient(client -> client.player.isDeadOrDying())) {
			context.runOnClient(client -> client.player.respawn());
			context.waitFor(client -> client.player != null && client.player.isAlive(), 200);
		}
		server("ride @p dismount");
		server("effect clear @a");
		server("gamemode creative @a");
		server("time set 6000");
		server(String.format(Locale.ROOT, "fill -5 %d -15 5 %d 9 minecraft:air", floor, floor + 14));
		server(String.format(Locale.ROOT, "fill -5 %d -15 5 %d 9 minecraft:dirt", floor - 3, floor - 2));
		server(String.format(Locale.ROOT, "fill -5 %d -15 5 %d 9 minecraft:grass_block", floor - 1, floor - 1));
		// Broken blocks drop items, so these go last.
		server("kill @e[type=!player]");
		server("clear @a");
		at(0.5, floor, 0.0);
		context.getInput().lookAt(180.0F, 0.0F);
		context.runOnClient(client -> {
			// A standing player turns the head first and the body only after it.
			client.player.setYBodyRot(180.0F);
			client.player.yBodyRotO = 180.0F;
		});
		context.waitTicks(20);
		try {
			body.run();
		} catch (AssertionError | RuntimeException problem) {
			// One broken setup must not hide the other pictures.
			System.out.println("[Celerant motion] " + name + " incomplete: " + problem);
			for (var key : List.<java.util.function.Function<net.minecraft.client.Options,
				net.minecraft.client.KeyMapping>>of(options -> options.keyUp, options -> options.keySprint,
					options -> options.keyShift, options -> options.keyJump, options -> options.keyUse,
					options -> options.keyAttack)) {
				try {
					context.getInput().releaseKey(key);
				} catch (AssertionError | RuntimeException ignored) {
					// Not held.
				}
			}
		}
		context.waitTicks(4);
	}

	private void at(double x, double y, double z) {
		server(String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f", x, y, z));
		connection.waitForClientboundPackets();
		context.waitTicks(1);
	}

	private void server(String command) {
		world.getServer().runCommand(command);
		connection.waitForClientboundPackets();
	}

	private void burst(String name, float yaw, int count, int spacing) {
		for (int index = 0; index < count; index++) {
			shot(name + "-" + index, yaw);
			context.waitTicks(spacing);
		}
	}

	private void shot(String name, float yaw) {
		orbitYaw = yaw;
		context.takeScreenshot("motion-" + name);
		String joints = context.computeOnClient(client -> {
			VrmRig rig = rig();
			StringBuilder line = new StringBuilder();
			float side = 0.0F;
			float[] left = rig.boneWorldTransform("leftUpperLeg");
			float[] right = rig.boneWorldTransform("rightUpperLeg");
			if (left != null && right != null) {
				side = Math.signum(right[12] - left[12]);
			}
			for (String joint : JOINTS) {
				float[] transform = rig.boneWorldTransform(joint);
				// Right, up, forward: a VRM 0.x model has its right side at +x and looks along -z.
				line.append(String.format(Locale.ROOT, " %s=%.3f,%.3f,%.3f", joint, transform[12] * side,
					transform[13], -transform[14] * side));
			}
			return line.toString();
		});
		System.out.println("[Celerant motion] " + name + joints);
	}

	private static VrmRig rig() {
		try {
			var field = VrmRuntime.class.getDeclaredField("rig");
			field.setAccessible(true);
			return (VrmRig) field.get(VrmRuntime.getInstance());
		} catch (ReflectiveOperationException exception) {
			throw new AssertionError(exception);
		}
	}
}
