package io.github.westernbear.celerant.client.stream;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.client.Blueprints;
import net.minecraft.client.Minecraft;

/**
 * Polls YouTube live chat with an OAuth access token (YOUTUBE_ACCESS_TOKEN) and feeds
 * messages into Blueprint chat triggers.
 */
public final class YouTubeChatBridge {
	public static final YouTubeChatBridge INSTANCE = new YouTubeChatBridge();
	private static final String API = "https://www.googleapis.com/youtube/v3";
	private static final long POLL_INTERVAL_MS = 5_000L;

	private volatile boolean running;
	private volatile String videoId = "";
	private volatile String liveChatId = "";
	private volatile String pageToken = "";
	private Thread thread;
	private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

	private YouTubeChatBridge() {
	}

	public synchronized boolean start(String rawVideoId) {
		String token = System.getenv("YOUTUBE_ACCESS_TOKEN");
		if (token == null || token.isBlank()) {
			return false;
		}
		stop();
		running = true;
		pageToken = "";
		liveChatId = "";
		videoId = rawVideoId == null ? "" : rawVideoId.trim();
		thread = new Thread(this::pollLoop, "Celerant YouTube chat");
		thread.setDaemon(true);
		thread.start();
		return true;
	}

	public synchronized void stop() {
		running = false;
		thread = null;
	}

	public boolean isRunning() {
		return running;
	}

	public String videoId() {
		return videoId;
	}

	private void pollLoop() {
		while (running) {
			try {
				if (liveChatId.isEmpty()) {
					resolveLiveChatId();
					if (liveChatId.isEmpty()) {
						Thread.sleep(POLL_INTERVAL_MS);
						continue;
					}
				}
				pollOnce();
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
				return;
			}
			try {
				Thread.sleep(POLL_INTERVAL_MS);
			} catch (InterruptedException exception) {
				Thread.currentThread().interrupt();
				return;
			}
		}
	}

	private void resolveLiveChatId() {
		String video = videoId;
		if (video.isEmpty()) {
			String broadcast = getJson(API + "/liveBroadcasts?part=contentDetails&mine=true");
			if (broadcast != null) {
				video = YouTubeChatParser.videoIdFromBroadcast(broadcast);
				videoId = video;
			}
		}
		if (video.isEmpty()) {
			Celerant.LOGGER.debug("No YouTube live broadcast found for the configured token");
			return;
		}
		String details = getJson(API + "/videos?part=liveStreamingDetails&id=" + video);
		if (details != null) {
			liveChatId = YouTubeChatParser.liveChatIdFromVideo(details);
		}
	}

	private void pollOnce() {
		StringBuilder url = new StringBuilder(API).append("/liveChat/messages?part=snippet,authorDetails&maxResults=50")
			.append("&liveChatId=").append(liveChatId);
		if (!pageToken.isEmpty()) {
			url.append("&pageToken=").append(pageToken);
		}
		String json = getJson(url.toString());
		if (json == null) {
			return;
		}
		pageToken = YouTubeChatParser.nextPageToken(json);
		List<YouTubeChatParser.ChatMessage> messages = YouTubeChatParser.messages(json);
		if (messages.isEmpty()) {
			return;
		}
		Minecraft.getInstance().execute(() -> {
			for (YouTubeChatParser.ChatMessage message : messages) {
				String text = message.author().isBlank() ? message.text()
					: message.author() + ": " + message.text();
				Blueprints.onChat(text);
			}
		});
	}

	private String getJson(String url) {
		try {
			String token = System.getenv("YOUTUBE_ACCESS_TOKEN");
			HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create(url))
				.header("Authorization", "Bearer " + token)
				.header("Accept", "application/json")
				.timeout(Duration.ofSeconds(15))
				.GET().build();
			HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() != 200) {
				if (running) {
					Celerant.LOGGER.warn("YouTube API request failed with status {}", response.statusCode());
				}
				return null;
			}
			return response.body();
		} catch (IOException exception) {
			if (running) {
				Celerant.LOGGER.warn("YouTube API request failed: {}", exception.getMessage());
			}
			return null;
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			return null;
		} catch (RuntimeException exception) {
			if (running) {
				Celerant.LOGGER.warn("YouTube API request failed: {}", exception.getMessage());
			}
			return null;
		}
	}
}
