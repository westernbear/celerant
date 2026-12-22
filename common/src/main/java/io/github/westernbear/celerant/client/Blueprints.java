package io.github.westernbear.celerant.client;

import java.io.IOException;
import java.nio.file.Path;

import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.client.blueprint.BlueprintEngine;
import net.minecraft.client.Minecraft;

/**
 * Client lifecycle facade for Blueprint rule files under {@code celerant/blueprints/}.
 */
public final class Blueprints {
	private static final BlueprintEngine ENGINE = new BlueprintEngine(new ClientBlueprintActions());
	private static Path loadedDirectory;
	private static boolean loaded;
	private static String status = "Blueprints: not loaded";

	private Blueprints() {
	}

	public static BlueprintEngine engine() {
		return ENGINE;
	}

	public static String status() {
		return status;
	}

	public static void ensureLoaded() {
		Minecraft client = Minecraft.getInstance();
		if (client.gameDirectory == null) {
			return;
		}
		ensureLoaded(client.gameDirectory.toPath());
	}

	public static void ensureLoaded(Path gameDirectory) {
		Path normalized = gameDirectory.toAbsolutePath().normalize();
		if (loaded && normalized.equals(loadedDirectory)) {
			return;
		}
		reload(normalized);
	}

	public static void reload(Path gameDirectory) {
		Path normalized = gameDirectory.toAbsolutePath().normalize();
		try {
			int count = ENGINE.load(normalized);
			loaded = true;
			loadedDirectory = normalized;
			status = "Blueprints: " + count + " loaded (" + ENGINE.ruleCount() + " rules)";
		} catch (IOException exception) {
			loaded = false;
			loadedDirectory = null;
			status = "Blueprints: failed to load: " + exception.getMessage();
			Celerant.LOGGER.warn("Could not load Blueprints from {}", normalized, exception);
		}
	}

	public static void tick() {
		ensureLoaded();
		ENGINE.tick(System.nanoTime() / 1_000_000_000.0);
	}

	public static void onChat(String message) {
		ensureLoaded();
		ENGINE.onChat(message);
	}

	public static void onRedeem(String rewardTitle, String userInput) {
		ensureLoaded();
		ENGINE.onRedeem(rewardTitle, userInput);
	}
}
