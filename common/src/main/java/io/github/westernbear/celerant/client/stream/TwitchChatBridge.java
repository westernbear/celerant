package io.github.westernbear.celerant.client.stream;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.client.Blueprints;
import net.minecraft.client.Minecraft;

/**
 * Read-only Twitch IRC chat connection feeding Blueprint chat triggers
 * (the Warudo streaming-interaction analog).
 */
public final class TwitchChatBridge {
	public static final TwitchChatBridge INSTANCE = new TwitchChatBridge();
	private static final String HOST = "irc.chat.twitch.tv";
	private static final int PORT = 6667;

	private volatile boolean running;
	private volatile String channel = "";
	private Socket socket;
	private Thread thread;

	private TwitchChatBridge() {
	}

	public synchronized boolean start(String rawChannel) {
		String normalized = normalizeChannel(rawChannel);
		if (normalized.isEmpty()) {
			return false;
		}
		stop();
		running = true;
		channel = normalized;
		thread = new Thread(() -> runLoop(normalized), "Celerant Twitch chat");
		thread.setDaemon(true);
		thread.start();
		Celerant.LOGGER.info("Celerant Twitch chat connecting to #{}", normalized);
		return true;
	}

	public synchronized void stop() {
		running = false;
		Socket current = socket;
		socket = null;
		if (current != null) {
			try {
				current.close();
			} catch (IOException ignored) {
			}
		}
		thread = null;
	}

	public boolean isRunning() {
		return running;
	}

	public String channel() {
		return channel;
	}

	private static String normalizeChannel(String raw) {
		if (raw == null) {
			return "";
		}
		String value = raw.trim().toLowerCase(Locale.ROOT);
		while (value.startsWith("#")) {
			value = value.substring(1);
		}
		if (!value.matches("[a-z0-9_]{1,25}")) {
			return "";
		}
		return value;
	}

	private void runLoop(String target) {
		while (running) {
			try (Socket connection = new Socket()) {
				synchronized (this) {
					if (!running) {
						return;
					}
					socket = connection;
				}
				connection.connect(new InetSocketAddress(HOST, PORT), 10_000);
				connection.setSoTimeout(5_000);
				BufferedWriter writer = new BufferedWriter(
					new OutputStreamWriter(connection.getOutputStream(), StandardCharsets.UTF_8));
				BufferedReader reader = new BufferedReader(
					new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
				String nick = "justinfan" + ThreadLocalRandom.current().nextInt(10000, 99999);
				writer.write("NICK " + nick + "\r\n");
				writer.write("USER " + nick + " 8 * :Celerant\r\n");
				writer.write("JOIN #" + target + "\r\n");
				writer.flush();
				String line;
				while (running && (line = reader.readLine()) != null) {
					if (line.startsWith("PING ")) {
						writer.write("PONG " + line.substring(5) + "\r\n");
						writer.flush();
						continue;
					}
					String message = TwitchChatParser.parsePrivmsg(line);
					if (message != null) {
						Minecraft.getInstance().execute(() -> Blueprints.onChat(message));
					}
				}
			} catch (SocketTimeoutException ignored) {
				// Keep reading while the connection is idle.
			} catch (IOException | RuntimeException exception) {
				if (running) {
					Celerant.LOGGER.warn("Twitch chat connection failed: {}", exception.getMessage());
				}
			} finally {
				synchronized (this) {
					socket = null;
				}
			}
			if (!running) {
				return;
			}
			try {
				Thread.sleep(3_000L);
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
				return;
			}
		}
	}
}
