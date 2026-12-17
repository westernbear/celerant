package io.github.westernbear.celerant.client.physics;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import de.javagl.jgltf.model.NodeModel;
import org.joml.Matrix4f;

/**
 * One lazy transform per stable collider node and fixed physics step. The
 * hierarchy is fixed after parsing; if any spring can move a node or one of
 * its ancestors, retain the original per-graph evaluation order instead.
 */
final class ColliderWorlds {
	private final Set<NodeModel> writers = Collections.newSetFromMap(new IdentityHashMap<>());
	private final IdentityHashMap<NodeModel, Entry> entries = new IdentityHashMap<>();
	private long step;

	ColliderWorlds(List<BoneClothGraph> graphs) {
		for (var graph : graphs) {
			graph.collectWriters(writers);
		}
	}

	void nextStep() {
		step++;
	}

	void read(NodeModel node, float[] scratch, Matrix4f target) {
		Entry entry = entries.get(node);
		if (entry == null) {
			entry = new Entry(isStable(node));
			entries.put(node, entry);
		}
		if (!entry.stable || entry.lastStep != step) {
			entry.matrix.set(node.computeGlobalTransform(scratch));
			entry.lastStep = step;
		}
		target.set(entry.matrix);
	}

	private boolean isStable(NodeModel node) {
		for (NodeModel cursor = node; cursor != null; cursor = cursor.getParent()) {
			if (writers.contains(cursor)) {
				return false;
			}
		}
		return true;
	}

	private static final class Entry {
		final Matrix4f matrix = new Matrix4f();
		final boolean stable;
		long lastStep = -1;

		Entry(boolean stable) {
			this.stable = stable;
		}
	}
}
