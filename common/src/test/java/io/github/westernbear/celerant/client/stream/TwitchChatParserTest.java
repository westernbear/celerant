package io.github.westernbear.celerant.client.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class TwitchChatParserTest {

	@Test
	void parsesPrivmsgAndEmotes() {
		assertEquals("wave",
			TwitchChatParser.parsePrivmsg(":viewer!viewer@viewer.tmi.twitch.tv PRIVMSG #channel :wave"));
		assertEquals("hello there",
			TwitchChatParser.parsePrivmsg(":viewer!viewer@viewer.tmi.twitch.tv PRIVMSG #channel :hello there"));
		assertEquals("dances",
			TwitchChatParser.parsePrivmsg(":viewer!viewer@viewer.tmi.twitch.tv PRIVMSG #channel :\u0001ACTION dances\u0001"));
		assertNull(TwitchChatParser.parsePrivmsg("PING :tmi.twitch.tv"));
		assertNull(TwitchChatParser.parsePrivmsg(":viewer!viewer@viewer.tmi.twitch.tv JOIN #channel"));
		assertNull(TwitchChatParser.parsePrivmsg(":viewer!viewer@viewer.tmi.twitch.tv PRIVMSG #channel :   "));
		assertNull(TwitchChatParser.parsePrivmsg(null));
	}
}
