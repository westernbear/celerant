package io.github.westernbear.celerant.client;

import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

import de.javagl.jgltf.model.NodeModel;

/**
 * VRoid commonly splits one skinned vertex stream into many material draws.
 * MCglTF 2.5.4 deforms the whole stream for each draw, even if the draw only
 * references a small slice. Discover identical inputs once, while building a
 * Celerant model. Grouping never changes indices, materials or attribute order.
 */
public final class SharedSkinning implements AutoCloseable {
	private static final ThreadLocal<SharedSkinning> CURRENT = new ThreadLocal<>();
	private final SharedSkinning previous;
	private final IdentityHashMap<NodeModel, Map<Inputs, Slot>> groups = new IdentityHashMap<>();

	private SharedSkinning() {
		previous = CURRENT.get();
		CURRENT.set(this);
	}

	static SharedSkinning open() {
		return new SharedSkinning();
	}

	@Override
	public void close() {
		if (previous == null) {
			CURRENT.remove();
		} else {
			CURRENT.set(previous);
		}
	}

	/** Called only for CPU primitives without per-material ToonShader geometry. */
	public static Slot register(NodeModel node, int vertices, float[] positions, float[] normals,
		float[][] morphPositions, float[][] morphNormals, int influences, int[] joints, float[] weights) {
		SharedSkinning scope = CURRENT.get();
		if (scope == null || influences <= 0) {
			return null;
		}
		var inputs = new Inputs(new Object[]{vertices, positions, normals, morphPositions, morphNormals,
			influences, joints, weights});
		var slots = scope.groups.computeIfAbsent(node, ignored -> new HashMap<>());
		var slot = slots.computeIfAbsent(inputs, ignored -> new Slot());
		slot.users++;
		return slot;
	}

	// All arrays are MCglTF's immutable source data. Never group by hash alone.
	private record Inputs(Object[] arrays) {
		@Override
		public int hashCode() {
			return Arrays.deepHashCode(arrays);
		}

		@Override
		public boolean equals(Object other) {
			return other instanceof Inputs that && Arrays.deepEquals(arrays, that.arrays);
		}
	}

	/** Render-thread only. MCglTF captures a fresh immutable palette for each new pose. */
	public static final class Slot {
		private int users;
		private Object palette;
		private float[] morph;
		private Object geometry;

		public Object lookup(Object currentPalette, float[] weights) {
			return users > 1 && currentPalette == palette && Arrays.equals(weights, morph) ? geometry : null;
		}

		public void remember(Object currentPalette, float[] weights, Object result) {
			if (users <= 1) {
				return;
			}
			palette = currentPalette;
			// jglTF weight arrays can change in place, even within one pose.
			if (!Arrays.equals(morph, weights)) {
				morph = weights.clone();
			}
			geometry = result;
		}
	}
}
