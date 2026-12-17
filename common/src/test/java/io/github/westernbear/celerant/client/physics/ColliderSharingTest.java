package io.github.westernbear.celerant.client.physics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;

import de.javagl.jgltf.model.impl.DefaultNodeModel;
import org.junit.jupiter.api.Test;

class ColliderSharingTest {
	private static final float DT = 1.0F / 60;

	private static final class Counter extends DefaultNodeModel {
		int calls;

		@Override
		public float[] computeGlobalTransform(float[] output) {
			calls++;
			return super.computeGlobalTransform(output);
		}
	}

	private BoneClothGraph graph(DefaultNodeModel joint, Counter collider) {
		return BoneClothGraph.build(List.of(joint), new float[]{1}, new float[]{0.3F},
			new float[]{0.5F}, new float[][]{{1, 0, 0}}, new float[]{0.01F},
			collider == null ? List.of() : List.of(
				new BoneClothGraph.BoundCollider(collider, SpringBoneCollider.sphere(0, 0, 0, 0.03F)),
				new BoneClothGraph.BoundCollider(collider, SpringBoneCollider.sphere(1, 0, 0, 0.03F))),
			null, Set.of());
	}

	@Test
	void sharedColliderIsReadOncePerPhysicsStepOnlyWhenVisible() {
		var collider = new Counter();
		var a = new DefaultNodeModel();
		var b = new DefaultNodeModel();
		var sim = new BoneClothSimulator(List.of(graph(a, collider), graph(b, collider)));
		sim.step(DT, Set.of(a, b));
		assertEquals(0, collider.calls);
		sim.step(2 * DT, Set.of());
		assertEquals(2, collider.calls);
		collider.setTranslation(new float[]{1, 2, 3});
		sim.step(DT, Set.of(a));
		assertEquals(3, collider.calls);
	}

	@Test
	void colliderUnderAnotherSpringIsNeverSharedAcrossGraphs() {
		var collider = new Counter();
		var parent = new DefaultNodeModel();
		parent.addChild(collider);
		var sim = new BoneClothSimulator(List.of(graph(new DefaultNodeModel(), collider),
			graph(parent, null), graph(new DefaultNodeModel(), collider)));
		sim.step(DT, Set.of());
		assertEquals(4, collider.calls);
	}
}
