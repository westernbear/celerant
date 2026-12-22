package io.github.westernbear.celerant.client.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class StreamParsersTest {

	@Test
	void parsesTwitchEventSubWelcomeAndRedeem() {
		String welcome = """
			{"metadata":{"message_type":"session_welcome"},"payload":{"session":{"id":"sess-1"}}}
			""";
		assertEquals("session_welcome", TwitchEventSubParser.messageType(welcome));
		assertEquals("sess-1", TwitchEventSubParser.sessionId(welcome));

		String redeem = """
			{"metadata":{"message_type":"notification"},"payload":{
			  "subscription":{"type":"channel.channel_points_custom_reward_redemption.add"},
			  "event":{"user_name":"viewer","user_input":"hello","reward":{"title":"Water"}}}}
			""";
		TwitchEventSubParser.Redeem parsed = TwitchEventSubParser.parseRedeem(redeem);
		assertEquals("Water", parsed.rewardTitle());
		assertEquals("hello", parsed.userInput());
		assertEquals("viewer", parsed.userName());
		assertNull(TwitchEventSubParser.parseRedeem("{\"payload\":{\"subscription\":{\"type\":\"other\"}}}"));
		assertNull(TwitchEventSubParser.parseRedeem("not json"));
	}

	@Test
	void parsesYouTubeLiveChatResponses() {
		String video = """
			{"items":[{"liveStreamingDetails":{"activeLiveChatId":"chat-1"}}]}
			""";
		assertEquals("chat-1", YouTubeChatParser.liveChatIdFromVideo(video));
		String broadcast = """
			{"items":[{"contentDetails":{"boundStreamId":"video-9"}}]}
			""";
		assertEquals("video-9", YouTubeChatParser.videoIdFromBroadcast(broadcast));
		String messages = """
			{"nextPageToken":"next","items":[
			  {"snippet":{"displayMessage":"hello"},"authorDetails":{"displayName":"Alice"}},
			  {"snippet":{"textMessageDetails":{"messageText":"second"}},"authorDetails":{"displayName":"Bob"}},
			  {"snippet":{}}
			]}
			""";
		List<YouTubeChatParser.ChatMessage> parsed = YouTubeChatParser.messages(messages);
		assertEquals(2, parsed.size());
		assertEquals("Alice", parsed.get(0).author());
		assertEquals("hello", parsed.get(0).text());
		assertEquals("second", parsed.get(1).text());
		assertEquals("next", YouTubeChatParser.nextPageToken(messages));
		assertTrue(YouTubeChatParser.messages("bad").isEmpty());
	}
}
