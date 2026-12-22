package io.github.westernbear.celerant.client.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.google.gson.JsonParser;

class BlueprintEngineTest {

	@Test
	void parsesRulesAndActions() {
		Blueprint blueprint = BlueprintStore.parse("fallback", JsonParser.parseString("""
			{"name":"interactions","rules":[
			  {"trigger":{"type":"chat","match":"wave"},
			   "actions":[{"type":"emote","name":"wave"},{"type":"expression","name":"happy","weight":0.5}]},
			  {"trigger":{"type":"interval","seconds":2.5},
			   "actions":[{"type":"wind","x":1,"y":0,"z":-2}]},
			  {"trigger":{"type":"manual"},"actions":[{"type":"toggle_avatar"}]},
			  {"trigger":{"type":"unknown"},"actions":[]}
			]}
			""").getAsJsonObject());
		assertEquals("interactions", blueprint.name());
		assertEquals(3, blueprint.rules().size());
		Blueprint.Rule chat = blueprint.rules().get(0);
		assertEquals("chat", chat.trigger().type());
		assertEquals("wave", chat.trigger().match());
		assertEquals(2, chat.actions().size());
		assertEquals(0.5F, chat.actions().get(1).a(), 1.0E-6F);
		Blueprint.Action wind = blueprint.rules().get(1).actions().get(0);
		assertEquals(1.0F, wind.a(), 1.0E-6F);
		assertEquals(-2.0F, wind.c(), 1.0E-6F);
	}

	@Test
	void chatIntervalAndManualTriggersExecute(@TempDir Path tempDir) throws Exception {
		Files.createDirectories(BlueprintStore.blueprintsDir(tempDir));
		Files.writeString(BlueprintStore.blueprintPath(tempDir, "demo"), """
			{"name":"demo","rules":[
			  {"trigger":{"type":"chat","match":"hello"},"actions":[{"type":"emote","name":"wave"}]},
			  {"trigger":{"type":"interval","seconds":1.0},"actions":[{"type":"wind","x":2,"y":0,"z":0}]},
			  {"trigger":{"type":"manual"},"actions":[{"type":"expression","name":"happy","weight":0.75}]}
			]}
			""", StandardCharsets.UTF_8);
		List<Blueprint.Action> executed = new ArrayList<>();
		BlueprintEngine engine = new BlueprintEngine(executed::add);
		assertEquals(1, engine.load(tempDir));
		assertEquals(3, engine.ruleCount());
		assertEquals(List.of("demo"), engine.blueprintNames());

		engine.onChat("Well HELLO there");
		assertEquals(1, executed.size());
		assertEquals("emote", executed.get(0).type());
		engine.onChat("nothing matching");
		assertEquals(1, executed.size());

		engine.tick(10.0);
		assertEquals(1, executed.size(), "first tick arms the interval timer");
		engine.tick(10.9);
		assertEquals(1, executed.size());
		engine.tick(11.0);
		assertEquals(2, executed.size());
		assertEquals("wind", executed.get(1).type());
		engine.tick(11.5);
		assertEquals(2, executed.size());

		engine.triggerManual("demo");
		assertEquals(3, executed.size());
		assertEquals("expression", executed.get(2).type());
		assertEquals(0.75F, executed.get(2).a(), 1.0E-6F);
	}

	@Test
	void storeRejectsTraversalAndSkipsMalformed(@TempDir Path tempDir) throws Exception {
		assertThrows(IllegalArgumentException.class, () -> BlueprintStore.validateName("../escape"));
		Files.createDirectories(BlueprintStore.blueprintsDir(tempDir));
		Files.writeString(BlueprintStore.blueprintPath(tempDir, "good"), "{\"rules\":[]}", StandardCharsets.UTF_8);
		Files.writeString(BlueprintStore.blueprintPath(tempDir, "bad"), "{not json", StandardCharsets.UTF_8);
		assertEquals(List.of("bad", "good"), BlueprintStore.list(tempDir));
		List<Blueprint> loaded = BlueprintStore.loadAll(tempDir);
		assertTrue(loaded.stream().anyMatch(blueprint -> blueprint.name().equals("good")));
	}
	@Test
	void actionParserAndStoreSaveRoundTrip(@TempDir Path tempDir) throws Exception {
		assertEquals("emote", BlueprintActionParser.parse("emote:wave").type());
		assertEquals("wave", BlueprintActionParser.parse("emote:wave").text());
		Blueprint.Action expression = BlueprintActionParser.parse("expression:happy@0.5");
		assertEquals("happy", expression.text());
		assertEquals(0.5F, expression.a(), 1.0E-6F);
		Blueprint.Action wind = BlueprintActionParser.parse("wind:1,0,-2");
		assertEquals(1.0F, wind.a(), 1.0E-6F);
		assertEquals(-2.0F, wind.c(), 1.0E-6F);
		Blueprint.Action sound = BlueprintActionParser.parse("sound:minecraft:entity.player.levelup@0.8@1.2");
		assertEquals("minecraft:entity.player.levelup", sound.text());
		assertEquals(0.8F, sound.a(), 1.0E-6F);
		assertEquals(1.2F, sound.b(), 1.0E-6F);
		assertEquals(null, BlueprintActionParser.parse("wind:1,2"));
		assertEquals(null, BlueprintActionParser.parse("   "));

		Blueprint blueprint = BlueprintStore.appendRule(tempDir, "built",
			new Blueprint.Rule(new Blueprint.Trigger("chat", "wave", 0.0),
				List.of(BlueprintActionParser.parse("emote:wave"))));
		Blueprint updated = BlueprintStore.appendRule(tempDir, "built",
			new Blueprint.Rule(new Blueprint.Trigger("interval", "", 5.0),
				List.of(BlueprintActionParser.parse("wind:1,0,0"))));
		assertEquals(2, updated.rules().size());
		Blueprint reloaded = BlueprintStore.load(tempDir, "built");
		assertEquals("built", reloaded.name());
		assertEquals(2, reloaded.rules().size());
		assertEquals("interval", reloaded.rules().get(1).trigger().type());
		assertEquals(5.0, reloaded.rules().get(1).trigger().seconds(), 1.0E-6);
		assertTrue(BlueprintStore.delete(tempDir, "built"));
		assertTrue(BlueprintStore.list(tempDir).isEmpty());
	}

	@Test
	void redeemTriggerSubstitutesInput(@TempDir Path tempDir) throws Exception {
		Files.createDirectories(BlueprintStore.blueprintsDir(tempDir));
		Files.writeString(BlueprintStore.blueprintPath(tempDir, "redeems"), """
			{"name":"redeems","rules":[
			  {"trigger":{"type":"redeem","match":"water"},"actions":[
			    {"type":"expression","name":"happy","weight":1.0},
			    {"type":"actionbar","name":"{input} from {reward}"}
			  ]}
			]}
			""", StandardCharsets.UTF_8);
		List<Blueprint.Action> executed = new ArrayList<>();
		BlueprintEngine engine = new BlueprintEngine(executed::add);
		engine.load(tempDir);
		engine.onRedeem("Water", "big splash");
		assertEquals(2, executed.size());
		assertEquals("expression", executed.get(0).type());
		assertEquals("big splash from Water", executed.get(1).text());
		engine.onRedeem("Other", "ignored");
		assertEquals(2, executed.size());
	}

	@Test
	void graphLayoutBuildsNodesAndEdges() {
		Blueprint blueprint = BlueprintStore.parse("graph", JsonParser.parseString("""
			{"rules":[
			  {"trigger":{"type":"chat","match":"wave"},"actions":[
			    {"type":"emote","name":"wave"},{"type":"expression","name":"happy"}
			  ]},
			  {"trigger":{"type":"manual"},"actions":[{"type":"toggle_avatar"}]}
			]}
			""").getAsJsonObject());
		var nodes = BlueprintGraph.nodes(blueprint, 16, 40, 800);
		assertEquals(5, nodes.size());
		assertEquals(BlueprintGraph.Kind.TRIGGER, nodes.get(0).kind());
		assertEquals(3, BlueprintGraph.edges(nodes).size());
		assertTrue(BlueprintGraph.triggerLabel(blueprint.rules().get(0).trigger()).contains("chat"));
		assertTrue(BlueprintGraph.actionLabel(blueprint.rules().get(0).actions().get(0)).contains("emote"));
	}

}
