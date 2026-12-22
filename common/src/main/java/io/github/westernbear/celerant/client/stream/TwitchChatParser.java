package io.github.westernbear.celerant.client.stream;

/**
 * Extracts PRIVMSG chat text from Twitch IRC lines.
 */
public final class TwitchChatParser {
	private TwitchChatParser() {
	}

	public static String parsePrivmsg(String line) {
		if (line == null || line.isEmpty()) {
			return null;
		}
		int privmsg = line.indexOf(" PRIVMSG ");
		if (privmsg < 0) {
			return null;
		}
		int colon = line.indexOf(" :", privmsg + " PRIVMSG ".length());
		if (colon < 0) {
			return null;
		}
		String message = line.substring(colon + 2);
		if (message.startsWith("\u0001ACTION ") && message.endsWith("\u0001")) {
			message = message.substring("\u0001ACTION ".length(), message.length() - 1);
		}
		return message.isBlank() ? null : message;
	}
}
