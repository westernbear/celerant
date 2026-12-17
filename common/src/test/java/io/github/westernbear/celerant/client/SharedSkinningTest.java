package io.github.westernbear.celerant.client;

import static org.junit.jupiter.api.Assertions.*;

import de.javagl.jgltf.model.impl.DefaultNodeModel;
import org.junit.jupiter.api.Test;

class SharedSkinningTest {
	private final DefaultNodeModel node = new DefaultNodeModel();

	private SharedSkinning.Slot register(DefaultNodeModel owner, float position, int joint, float morph) {
		return SharedSkinning.register(owner, 1, new float[]{position, 2, 3}, new float[]{0, 0, 1},
			new float[][]{{morph, 0, 0}}, new float[][]{null}, 1, new int[]{joint}, new float[]{1});
	}

	@Test
	void onlyIdenticalInputsShareWithinTheSameLoad() {
		assertNull(register(node, 1, 0, 1));
		SharedSkinning.Slot first;
		try (var scope = SharedSkinning.open()) {
			first = register(node, 1, 0, 1);
			assertNotNull(first);
			assertSame(first, register(node, 1, 0, 1));
			assertNotSame(first, register(node, 2, 0, 1));
			assertNotSame(first, register(node, 1, 1, 1));
			assertNotSame(first, register(node, 1, 0, 2));
			assertNotSame(first, register(new DefaultNodeModel(), 1, 0, 1));
			try (var nested = SharedSkinning.open()) {
				assertNotSame(first, register(node, 1, 0, 1));
			}
			assertSame(first, register(node, 1, 0, 1));
		}
		assertNull(register(node, 1, 0, 1));
		try (var scope = SharedSkinning.open()) {
			assertNotSame(first, register(node, 1, 0, 1));
		}
	}

	@Test
	void differentPalettesAndMutableExpressionsInvalidateGeometry() {
		try (var scope = SharedSkinning.open()) {
			var a = register(node, 1, 0, 1);
			var b = register(node, 1, 0, 1);
			Object pose = new Object(), result = new Object();
			float[] expression = {0.25F};
			assertNull(a.lookup(pose, expression));
			a.remember(pose, expression, result);
			assertSame(result, b.lookup(pose, expression.clone()));
			assertNull(b.lookup(new Object(), expression));
			expression[0] = 0.75F;
			assertNull(b.lookup(pose, expression));
			assertNull(b.lookup(pose, new float[0]));
			assertSame(result, b.lookup(pose, new float[]{0.25F}));
		}
	}

	@Test
	void uniqueInputsDoNotRetainAnyExtraGeometry() {
		try (var scope = SharedSkinning.open()) {
			var only = register(node, 1, 0, 1);
			Object pose = new Object();
			float[] expression = {};
			only.remember(pose, expression, new Object());
			assertNull(only.lookup(pose, expression));
		}
	}
}
