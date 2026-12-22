package io.github.westernbear.celerant.client;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * Warudo-style sound/music cue playback through Minecraft's client sound engine.
 */
public final class SoundCues {
	private static final List<SoundInstance> LOOPING = new CopyOnWriteArrayList<>();

	private SoundCues() {
	}

	public static boolean play(String id, float volume, float pitch, boolean loop) {
		Identifier location = resolve(id);
		if (location == null) {
			return false;
		}
		Minecraft client = Minecraft.getInstance();
		if (client.getSoundManager() == null
			|| !client.getSoundManager().getAvailableSounds().contains(location)) {
			return false;
		}
		float safeVolume = Float.isFinite(volume) ? Math.max(0.0F, Math.min(4.0F, volume)) : 1.0F;
		float safePitch = Float.isFinite(pitch) ? Math.max(0.5F, Math.min(2.0F, pitch)) : 1.0F;
		SimpleSoundInstance instance = new SimpleSoundInstance(location, SoundSource.MASTER, safeVolume,
			safePitch, RandomSource.create(), loop, 0, SoundInstance.Attenuation.NONE,
			0.0, 0.0, 0.0, true);
		client.getSoundManager().play(instance);
		if (loop) {
			LOOPING.add(instance);
		}
		return true;
	}

	public static void stopAll() {
		Minecraft client = Minecraft.getInstance();
		if (client.getSoundManager() != null) {
			for (SoundInstance instance : LOOPING) {
				client.getSoundManager().stop(instance);
			}
		}
		LOOPING.clear();
	}

	public static int activeLoops() {
		return LOOPING.size();
	}

	private static Identifier resolve(String id) {
		if (id == null || id.isBlank()) {
			return null;
		}
		String trimmed = id.trim().toLowerCase(Locale.ROOT);
		Identifier location = Identifier.tryParse(trimmed);
		if (location == null && !trimmed.contains(":")) {
			location = Identifier.withDefaultNamespace(trimmed);
		}
		return location;
	}
}
