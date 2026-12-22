package io.github.westernbear.celerant.client.stream;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicInteger;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.client.Blueprints;
import net.minecraft.client.Minecraft;

/**
 * Twitch EventSub WebSocket client for channel point redemptions. Credentials come from
 * TWITCH_ACCESS_TOKEN (or TWITCH_OAUTH_TOKEN) and TWITCH_CLIENT_ID.
 */
public final class TwitchEventSubBridge {
	public static final TwitchEventSubBridge INSTANCE = new TwitchEventSubBridge();
	private static final String WS_URL = "wss://eventsub.wss.twitch.tv:443/ws";

	private volatile boolean running;
	private volatile String channel = "";
	private volatile String token = "";
	private volatile String clientId = "";
	private volatile String sessionId = "";
	private WebSocket webSocket;
	private Thread thread;

	private TwitchEventSubBridge() {
	}

	public synchronized boolean start(String rawChannel) {
		String normalized = normalizeChannel(rawChannel);
		String accessToken = firstEnv("TWITCH_ACCESS_TOKEN", "TWITCH_OAUTH_TOKEN");
		String id = firstEnv("TWITCH_CLIENT_ID");
		if (normalized.isEmpty() || accessToken.isEmpty() || id.isEmpty()) {
			return false;
		}
		stop();
		running = true;
		channel = normalized;
		token = accessToken.startsWith("oauth:") ? accessToken.substring(6) : accessToken;
		clientId = id;
		sessionId = "";
		thread = new Thread(this::connectLoop, "Celerant Twitch EventSub");
		thread.setDaemon(true);
		thread.start();
		return true;
	}

	public synchronized void stop() {
		running = false;
		WebSocket socket = webSocket;
		webSocket = null;
		if (socket != null) {
			try {
				socket.sendClose(WebSocket.NORMAL_CLOSURE, "stop");
			} catch (RuntimeException ignored) {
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

	private void connectLoop() {
		while (running) {
			try {
				HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
				WebSocket socket = client.newWebSocketBuilder()
					.buildAsync(URI.create(WS_URL), new Listener()).join();
				synchronized (this) {
					if (!running) {
						socket.sendClose(WebSocket.NORMAL_CLOSURE, "stop");
						return;
					}
					webSocket = socket;
				}
				while (running && webSocket != null) {
					Thread.sleep(500L);
				}
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
				return;
			} catch (RuntimeException exception) {
				if (running) {
					Celerant.LOGGER.warn("Twitch EventSub connection failed: {}", exception.getMessage());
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

	private final class Listener implements WebSocket.Listener {
		private final StringBuilder buffer = new StringBuilder();

		@Override
		public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean last) {
			buffer.append(data);
			if (last) {
				String text = buffer.toString();
				buffer.setLength(0);
				handle(socket, text);
			}
			socket.request(1);
			return null;
		}

		@Override
		public CompletionStage<?> onClose(WebSocket socket, int statusCode, String reason) {
			synchronized (TwitchEventSubBridge.this) {
				if (webSocket == socket) {
					webSocket = null;
				}
			}
			return null;
		}

		@Override
		public void onError(WebSocket socket, Throwable error) {
			synchronized (TwitchEventSubBridge.this) {
				if (webSocket == socket) {
					webSocket = null;
				}
			}
			if (running) {
				Celerant.LOGGER.warn("Twitch EventSub socket error: {}", error.getMessage());
			}
		}
	}

	private void handle(WebSocket socket, String text) {
		String type = TwitchEventSubParser.messageType(text);
		if ("session_welcome".equals(type)) {
			sessionId = TwitchEventSubParser.sessionId(text);
			if (!sessionId.isEmpty()) {
				subscribe(socket);
			}
			return;
		}
		if ("session_keepalive".equals(type) || "session_reconnect".equals(type)) {
			return;
		}
		if ("notification".equals(type)) {
			TwitchEventSubParser.Redeem redeem = TwitchEventSubParser.parseRedeem(text);
			if (redeem != null) {
				Minecraft.getInstance().execute(() ->
					Blueprints.onRedeem(redeem.rewardTitle(), redeem.userInput()));
			}
		}
	}

	private void subscribe(WebSocket socket) {
		String userId = resolveUserId(channel);
		if (userId == null) {
			Celerant.LOGGER.warn("Could not resolve Twitch channel id for {}", channel);
			return;
		}
		JsonObject condition = new JsonObject();
		condition.addProperty("broadcaster_user_id", userId);
		condition.addProperty("user_id", userId);
		JsonObject transport = new JsonObject();
		transport.addProperty("method", "websocket");
		transport.addProperty("session_id", sessionId);
		JsonObject message = new JsonObject();
		message.addProperty("type", "channel.channel_points_custom_reward_redemption.add");
		message.addProperty("version", "1");
		message.add("condition", condition);
		message.add("transport", transport);
		JsonObject root = new JsonObject();
		root.addProperty("type", "message");
		JsonObject data = new JsonObject();
		JsonObject body = new JsonObject();
		body.add("message", message);
		data.add("message", body);
		root.add("data", data);
		socket.sendText(root.toString(), true);
	}

	private String resolveUserId(String login) {
		try {
			HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
			HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create("https://api.twitch.tv/helix/users?login="
					+ URLEncoder.encode(login, StandardCharsets.UTF_8)))
				.header("Authorization", "Bearer " + token)
				.header("Client-Id", clientId)
				.timeout(Duration.ofSeconds(15))
				.GET().build();
			HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() != 200) {
				return null;
			}
			JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
			JsonArray data = root.getAsJsonArray("data");
			if (data == null || data.isEmpty()) {
				return null;
			}
			return data.get(0).getAsJsonObject().get("id").getAsString();
		} catch (IOException | RuntimeException exception) {
			return null;
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			return null;
		}
	}

	private static String firstEnv(String... names) {
		for (String name : names) {
			String value = System.getenv(name);
			if (value != null && !value.isBlank()) {
				return value.trim();
			}
		}
		return "";
	}

	private static String normalizeChannel(String raw) {
		if (raw == null) {
			return "";
		}
		String value = raw.trim().toLowerCase(Locale.ROOT);
		while (value.startsWith("#")) {
			value = value.substring(1);
		}
		return value.matches("[a-z0-9_]{1,25}") ? value : "";
	}
}
