package io.github.westernbear.celerant.client.stream;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Parses Twitch EventSub WebSocket frames, especially channel point redemptions.
 */
public final class TwitchEventSubParser {
	public record Redeem(String rewardTitle, String userInput, String userName) {
	}

	private TwitchEventSubParser() {
	}

	public static String messageType(String json) {
		JsonObject root = parse(json);
		if (root == null || !root.has("metadata") || !root.get("metadata").isJsonObject()) {
			return "";
		}
		JsonObject metadata = root.getAsJsonObject("metadata");
		return string(metadata, "message_type");
	}

	public static String sessionId(String json) {
		JsonObject root = parse(json);
		if (root == null) {
			return "";
		}
		JsonObject payload = object(root, "payload");
		return string(payload, "session", "id");
	}

	public static Redeem parseRedeem(String json) {
		JsonObject root = parse(json);
		if (root == null) {
			return null;
		}
		JsonObject payload = object(root, "payload");
		JsonObject subscription = object(payload, "subscription");
		if (!"channel.channel_points_custom_reward_redemption.add".equals(string(subscription, "type"))) {
			return null;
		}
		JsonObject event = object(payload, "event");
		if (event == null) {
			return null;
		}
		String reward = string(object(event, "reward"), "title");
		if (reward.isEmpty()) {
			return null;
		}
		return new Redeem(reward, string(event, "user_input"), string(event, "user_name"));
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

	private static JsonObject object(JsonObject parent, String key, String child) {
		return object(object(parent, key), child);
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
