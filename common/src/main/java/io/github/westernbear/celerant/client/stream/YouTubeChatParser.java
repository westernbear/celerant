package io.github.westernbear.celerant.client.stream;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Parses YouTube Data API v3 live chat responses.
 */
public final class YouTubeChatParser {
	public record ChatMessage(String author, String text) {
	}

	private YouTubeChatParser() {
	}

	public static String liveChatIdFromVideo(String json) {
		return nestedArrayValue(json, "liveStreamingDetails", "activeLiveChatId");
	}

	public static String videoIdFromBroadcast(String json) {
		return nestedArrayValue(json, "contentDetails", "boundStreamId");
	}

	public static String nextPageToken(String json) {
		JsonObject root = parse(json);
		return root == null ? "" : string(root, "nextPageToken");
	}

	public static List<ChatMessage> messages(String json) {
		List<ChatMessage> out = new ArrayList<>();
		JsonObject root = parse(json);
		if (root == null || !root.has("items") || !root.get("items").isJsonArray()) {
			return out;
		}
		JsonArray items = root.getAsJsonArray("items");
		for (JsonElement element : items) {
			if (!element.isJsonObject()) {
				continue;
			}
			JsonObject item = element.getAsJsonObject();
			JsonObject snippet = object(item, "snippet");
			JsonObject authorDetails = object(item, "authorDetails");
			String text = string(snippet, "displayMessage");
			if (text.isEmpty()) {
				text = string(snippet, "textMessageDetails", "messageText");
			}
			if (text.isEmpty()) {
				continue;
			}
			out.add(new ChatMessage(string(authorDetails, "displayName"), text));
		}
		return out;
	}

	private static String nestedArrayValue(String json, String objectKey, String valueKey) {
		JsonObject root = parse(json);
		JsonArray items = root == null || !root.has("items") || !root.get("items").isJsonArray()
			? null : root.getAsJsonArray("items");
		if (items == null || items.isEmpty() || !items.get(0).isJsonObject()) {
			return "";
		}
		JsonObject first = items.get(0).getAsJsonObject();
		return string(first, objectKey, valueKey);
	}

	private static JsonObject parse(String json) {
		if (json == null || json.isBlank()) {
			return null;
		}
		try {
			JsonElement root = JsonParser.parseString(json);
			return root.isJsonObject() ? root.getAsJsonObject() : null;
		} catch (RuntimeException exception) {
			return null;
		}
	}

	private static JsonObject object(JsonObject parent, String key) {
		if (parent == null || !parent.has(key) || !parent.get(key).isJsonObject()) {
			return null;
		}
		return parent.getAsJsonObject(key);
	}

	private static String string(JsonObject parent, String key) {
		if (parent == null || !parent.has(key) || !parent.get(key).isJsonPrimitive()) {
			return "";
		}
		try {
			return parent.get(key).getAsString();
		} catch (RuntimeException exception) {
			return "";
		}
	}

	private static String string(JsonObject parent, String key, String child) {
		return string(object(parent, key), child);
	}
}
