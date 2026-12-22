package io.github.westernbear.celerant.client;

import com.mojang.blaze3d.platform.InputConstants;

import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.api.CelerantApiImpl;
import io.github.westernbear.celerant.client.net.CelerantNetworking;
import io.github.westernbear.celerant.platform.Services;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class CelerantClientBootstrap {

	private static final KeyMapping.Category INTERFACE_CATEGORY =
		KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Celerant.MOD_ID, "interface"));
	private static final KeyMapping OPEN_UI_KEY = new KeyMapping("key.celerant.open_ui",
		InputConstants.Type.KEYBOARD, InputConstants.KEY_V, INTERFACE_CATEGORY);
	private static final KeyMapping OPEN_RADIAL_KEY = new KeyMapping("key.celerant.open_radial",
		InputConstants.Type.KEYBOARD, InputConstants.KEY_B, INTERFACE_CATEGORY);
	private static final KeyMapping NEXT_EXPRESSION_KEY = new KeyMapping("key.celerant.next_expression",
		InputConstants.Type.KEYBOARD, InputConstants.KEY_K, INTERFACE_CATEGORY);
	private static final KeyMapping CLEAR_EXPRESSION_KEY = new KeyMapping("key.celerant.clear_expression",
		InputConstants.Type.KEYBOARD, InputConstants.KEY_L, INTERFACE_CATEGORY);
	private static volatile boolean disconnectPending;

	private CelerantClientBootstrap() {
	}

	public static void start(Runnable initializeConfig, Runnable syncConfig) {
		new CelerantApiImpl();
		Services.PLATFORM.registerKeyMapping(OPEN_UI_KEY);
		Services.PLATFORM.registerKeyMapping(OPEN_RADIAL_KEY);
		Services.PLATFORM.registerKeyMapping(NEXT_EXPRESSION_KEY);
		Services.PLATFORM.registerKeyMapping(CLEAR_EXPRESSION_KEY);
		VrmRuntime.initialize();
		initializeConfig.run();
		Services.PLATFORM.registerClientNetworking();
		Services.PLATFORM.registerClientCommands();
		Services.PLATFORM.registerJoin(CelerantNetworking::announce);
		Services.PLATFORM.registerDisconnect(() -> {
			disconnectPending = true;
			CelerantNetworking.onDisconnect();
		});
		Services.PLATFORM.registerClientTick(() -> {
			syncConfig.run();
			Blueprints.tick();
			VirtualCameraBridge.INSTANCE.tick();
			while (OPEN_UI_KEY.consumeClick()) {
				Services.PLATFORM.openConfig();
			}
			while (OPEN_RADIAL_KEY.consumeClick()) {
				RadialMenuActions.open();
			}
			while (NEXT_EXPRESSION_KEY.consumeClick()) {
				RadialMenuActions.cycleExpression();
			}
			while (CLEAR_EXPRESSION_KEY.consumeClick()) {
				VrmRuntime.getInstance().clearExpression();
			}
			if (!disconnectPending) {
				return;
			}
			disconnectPending = false;
			io.github.westernbear.celerant.client.vmc.VmcBridge.INSTANCE.stop();
			io.github.westernbear.celerant.client.stream.TwitchChatBridge.INSTANCE.stop();
			io.github.westernbear.celerant.client.stream.TwitchEventSubBridge.INSTANCE.stop();
			io.github.westernbear.celerant.client.stream.YouTubeChatBridge.INSTANCE.stop();
			VirtualCameraBridge.INSTANCE.stop();
			Props.clear();
			SoundCues.stopAll();
			VrmRuntime runtime = VrmRuntime.getInstance();
			runtime.clearExternalPoseRotations();
			runtime.unload();
			runtime.place(null);
		});
	}

	static KeyMapping uiKey() {
		return OPEN_UI_KEY;
	}

	static KeyMapping radialKey() {
		return OPEN_RADIAL_KEY;
	}
}
