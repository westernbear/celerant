package io.github.westernbear.celerant.client.vmc;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;

import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.client.ScenePresets;
import io.github.westernbear.celerant.client.VrmRuntime;
import io.github.westernbear.celerant.client.motion.MotionClip;
import io.github.westernbear.celerant.client.motion.MotionLibrary;
import io.github.westernbear.celerant.client.scene.ScenePresetStore;
import io.github.westernbear.celerant.loco.VrmLocomotion;
import net.minecraft.client.Minecraft;

/**
 * UDP receiver for VMC Protocol (bone/blend-shape) and simple Celerant OSC commands.
 */
public final class VmcBridge {
	public static final VmcBridge INSTANCE = new VmcBridge();
	public static final int DEFAULT_PORT = 39539;
	private static final int MAX_PACKET = 65535;

	private final VmcState state = new VmcState();
	private volatile boolean running;
	private volatile int port = DEFAULT_PORT;
	private DatagramSocket socket;
	private Thread thread;

	private VmcBridge() {
	}

	public synchronized boolean start(int newPort) {
		if (newPort < 1024 || newPort > 65535) {
			return false;
		}
		stop();
		try {
			DatagramSocket bound = new DatagramSocket(null);
			bound.setReuseAddress(true);
			bound.setSoTimeout(500);
			bound.bind(new InetSocketAddress(newPort));
			socket = bound;
			port = newPort;
			running = true;
			thread = new Thread(() -> receiveLoop(bound), "Celerant VMC receiver");
			thread.setDaemon(true);
			thread.start();
			Celerant.LOGGER.info("Celerant VMC/OSC receiver listening on UDP {}", newPort);
			return true;
		} catch (IOException | RuntimeException exception) {
			Celerant.LOGGER.warn("Could not bind VMC/OSC UDP port {}", newPort, exception);
			running = false;
			socket = null;
			return false;
		}
	}

	public synchronized void stop() {
		running = false;
		DatagramSocket current = socket;
		socket = null;
		if (current != null) {
			current.close();
		}
		thread = null;
	}

	public boolean isRunning() {
		return running;
	}

	public int port() {
		return port;
	}

	public VmcState state() {
		return state;
	}

	public void calibrate() {
		state.calibrate();
	}

	private void receiveLoop(DatagramSocket bound) {
		byte[] buffer = new byte[MAX_PACKET];
		while (running && !bound.isClosed()) {
			try {
				DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
				bound.receive(packet);
				byte[] data = java.util.Arrays.copyOf(packet.getData(), packet.getLength());
				var messages = OscCodec.decode(data);
				if (messages.isEmpty()) {
					continue;
				}
				Minecraft client = Minecraft.getInstance();
				client.execute(() -> messages.forEach(this::handle));
			} catch (java.net.SocketTimeoutException ignored) {
				// Keep polling so stop() does not depend on an interrupt.
			} catch (SocketException exception) {
				if (running) {
					Celerant.LOGGER.warn("VMC/OSC receiver socket closed unexpectedly", exception);
				}
				return;
			} catch (IOException | RuntimeException exception) {
				if (running) {
					Celerant.LOGGER.warn("VMC/OSC packet handling failed", exception);
				}
			}
		}
	}

	private void handle(OscMessage message) {
		String address = message.address();
		VrmRuntime runtime = VrmRuntime.getInstance();
		switch (address) {
			case "/VMC/Ext/Bone/Pos" -> {
				if (message.args().size() >= 8) {
					state.bone(message.stringArg(0, ""),
						message.floatArg(1, 0.0F), message.floatArg(2, 0.0F), message.floatArg(3, 0.0F),
						message.floatArg(4, 0.0F), message.floatArg(5, 0.0F), message.floatArg(6, 0.0F),
						message.floatArg(7, 1.0F));
					runtime.setExternalPoseRotations(state.deltas());
				}
			}
			case "/VMC/Ext/Blend/Val" -> {
				if (message.args().size() >= 2) {
					state.blend(message.stringArg(0, ""), message.floatArg(1, 0.0F));
					applyExpressions(runtime);
				}
			}
			case "/VMC/Ext/Blend/Clear" -> {
				state.clearExpressions();
				runtime.clearExpressionMix();
			}
			case "/celerant/expression" -> {
				if (message.args().size() >= 2) {
					runtime.setExpression(message.stringArg(0, ""), message.floatArg(1, 1.0F));
				}
			}
			case "/celerant/clear_expression" -> runtime.clearExpressionMix();
			case "/celerant/emote" -> VrmLocomotion.startEmote(message.stringArg(0, ""));
			case "/celerant/stop_emote" -> VrmLocomotion.stopEmote();
			case "/celerant/wind" -> {
				if (message.args().size() >= 3) {
					runtime.setWind(message.floatArg(0, 0.0F), message.floatArg(1, 0.0F),
						message.floatArg(2, 0.0F));
				}
			}
			case "/celerant/avatar" -> {
				if (message.args().size() >= 1) {
					runtime.setAvatarEnabled(message.floatArg(0, 0.0F) > 0.5F);
				}
			}
			case "/celerant/scene" -> {
				if (message.args().size() >= 1) {
					try {
						ScenePresets.apply(ScenePresetStore.load(gameDirectory(), message.stringArg(0, "")));
					} catch (IOException | IllegalArgumentException exception) {
						Celerant.LOGGER.warn("OSC scene load failed", exception);
					}
				}
			}
			case "/celerant/motion" -> {
				if (message.args().size() >= 1) {
					try {
						MotionClip clip = MotionLibrary.load(gameDirectory(), message.stringArg(0, ""));
						runtime.motionStudio().play(clip, VrmRuntime.motionTimeSeconds());
					} catch (IOException | IllegalArgumentException exception) {
						Celerant.LOGGER.warn("OSC motion load failed", exception);
					}
				}
			}
			default -> {
			}
		}
	}

	private void applyExpressions(VrmRuntime runtime) {
		var expressions = state.expressions();
		if (expressions.isEmpty()) {
			runtime.clearExpressionMix();
		} else {
			runtime.setExpressionMix(expressions);
		}
	}

	private static java.nio.file.Path gameDirectory() {
		return Minecraft.getInstance().gameDirectory.toPath();
	}
}
