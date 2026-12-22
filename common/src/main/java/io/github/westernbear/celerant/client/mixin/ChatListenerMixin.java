package io.github.westernbear.celerant.client.mixin;

import com.mojang.authlib.GameProfile;

import io.github.westernbear.celerant.client.Blueprints;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Feeds incoming player chat into the Blueprint chat trigger (Warudo interaction analog).
 */
@Mixin(ChatListener.class)
abstract class ChatListenerMixin {

	@Inject(method = "handlePlayerChatMessage", at = @At("HEAD"))
	private void celerant$playerChat(PlayerChatMessage message, GameProfile sender, ChatType.Bound boundChatType,
		CallbackInfo callbackInfo) {
		if (message != null) {
			Blueprints.onChat(message.decoratedContent().getString());
		}
	}

	@Inject(method = "handleDisguisedChatMessage", at = @At("HEAD"))
	private void celerant$disguisedChat(Component message, ChatType.Bound boundChatType, CallbackInfo callbackInfo) {
		if (message != null) {
			Blueprints.onChat(message.getString());
		}
	}
}
