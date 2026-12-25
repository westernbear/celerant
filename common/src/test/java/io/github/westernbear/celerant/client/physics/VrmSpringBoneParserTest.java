package io.github.westernbear.celerant.client.physics;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import de.javagl.jgltf.model.impl.DefaultGltfModel;
import de.javagl.jgltf.model.impl.DefaultNodeModel;

class VrmSpringBoneParserTest {
	/** 0 ─ 1 ─ 2 with branch 1 ─ 3, and an unrelated root 4 ─ 5. */
	private final DefaultGltfModel model = new DefaultGltfModel();
	private final DefaultNodeModel[] nodes = new DefaultNodeModel[6];

	VrmSpringBoneParserTest() {
		for (int i = 0; i < nodes.length; i++) {
			nodes[i] = new DefaultNodeModel();
			nodes[i].setTranslation(new float[] {0.0F, -0.1F, 0.0F});
			model.addNodeModel(nodes[i]);
		}
		nodes[0].addChild(nodes[1]);
		nodes[1].addChild(nodes[2]);
		nodes[1].addChild(nodes[3]);
		nodes[4].addChild(nodes[5]);
	}

	@Test
	void vrm0SwaysEveryDescendantOfEachRoot() {
		BoneClothSimulator simulator = VrmSpringBoneParser.parse(json("""
			{"extensions":{"VRM":{"secondaryAnimation":{"boneGroups":[
			{"bones":[0,4],"stiffiness":0.2,"gravityPower":1,"gravityDir":{"x":1,"y":0,"z":0}}]}}}}
			"""), model, Map.of());
		assertEquals(3, simulator.graphCount(), "0-1-2, the branch at 3, and 4-5");
		simulator.step(1.0F / 30.0F, Set.of());
		for (int i = 0; i < nodes.length; i++) {
			assertNotNull(nodes[i].getRotation(), "node " + i + " must swing");
		}
		assertArrayEquals(nodes[0].getRotation(), nodes[4].getRotation(), 1.0E-6F,
			"roots of one group swing alike, whatever their order");
	}

	@Test
	void vrm1LastJointIsOnlyATail() {
		VrmSpringBoneParser.parse(json("""
			{"extensions":{"VRMC_springBone":{"springs":[{"joints":[
			{"node":0,"gravityPower":1,"gravityDir":[1,0,0]},{"node":1,"gravityPower":1,"gravityDir":[1,0,0]},
			{"node":2}]}]}}}
			"""), model, Map.of()).step(1.0F / 30.0F, Set.of());
		assertNotNull(nodes[1].getRotation());
		assertNull(nodes[2].getRotation());
	}

	private static JsonObject json(String text) {
		return JsonParser.parseString(text).getAsJsonObject();
	}
}
