package io.github.westernbear.celerant.client.mixin;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {

	/** Ticks until the use key repeats; above zero right after something was used. */
	@Accessor("rightClickDelay")
	int celerant$rightClickDelay();
}
