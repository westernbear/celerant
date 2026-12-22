package io.github.westernbear.celerant.client.vmc;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure VMC state: calibrates the first bone sample as rest and emits rest-relative
 * quaternion deltas plus blend-shape expression weights.
 */
public final class VmcState {
	private static final List<String> HUMAN_BONES = List.of(
		"hips", "spine", "chest", "upperChest", "neck", "head",
		"leftEye", "rightEye", "jaw",
		"leftShoulder", "leftUpperArm", "leftLowerArm", "leftHand",
		"rightShoulder", "rightUpperArm", "rightLowerArm", "rightHand",
		"leftUpperLeg", "leftLowerLeg", "leftFoot", "leftToes",
		"rightUpperLeg", "rightLowerLeg", "rightFoot", "rightToes");
	private static final Map<String, String> CANONICAL = buildCanonical();

	private final Map<String, float[]> rest = new LinkedHashMap<>();
	private final Map<String, float[]> current = new LinkedHashMap<>();
	private final Map<String, Float> expressions = new LinkedHashMap<>();

	private static Map<String, String> buildCanonical() {
		Map<String, String> map = new LinkedHashMap<>();
		for (String bone : HUMAN_BONES) {
			map.put(bone.toLowerCase(Locale.ROOT), bone);
		}
		return Collections.unmodifiableMap(map);
	}

	public static String canonicalBone(String name) {
		if (name == null) {
			return null;
		}
		String normalized = name.trim().replace("_", "").toLowerCase(Locale.ROOT);
		return CANONICAL.get(normalized);
	}

	public synchronized boolean bone(String name, float x, float y, float z,
		float qx, float qy, float qz, float qw) {
		String bone = canonicalBone(name);
		if (bone == null) {
			return false;
		}
		float[] q = normalize(qx, qy, qz, qw);
		if (q == null) {
			return false;
		}
		current.put(bone, q);
		rest.putIfAbsent(bone, q.clone());
		return true;
	}

	public synchronized Map<String, float[]> deltas() {
		Map<String, float[]> out = new LinkedHashMap<>();
		for (Map.Entry<String, float[]> entry : current.entrySet()) {
			float[] restQ = rest.get(entry.getKey());
			if (restQ == null) {
				continue;
			}
			out.put(entry.getKey(), multiply(entry.getValue(), conjugate(restQ)));
		}
		return out;
	}

	public synchronized boolean blend(String name, float value) {
		if (name == null || name.isBlank() || !Float.isFinite(value)) {
			return false;
		}
		String key = name.trim();
		if (value <= 0.0F) {
			expressions.remove(key);
		} else {
			expressions.put(key, Math.min(1.0F, value));
		}
		return true;
	}

	public synchronized Map<String, Float> expressions() {
		return Collections.unmodifiableMap(new LinkedHashMap<>(expressions));
	}

	public synchronized void clearExpressions() {
		expressions.clear();
	}

	public synchronized void calibrate() {
		rest.clear();
		for (Map.Entry<String, float[]> entry : current.entrySet()) {
			rest.put(entry.getKey(), entry.getValue().clone());
		}
	}

	public synchronized void clear() {
		rest.clear();
		current.clear();
		expressions.clear();
	}

	private static float[] normalize(float x, float y, float z, float w) {
		if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z) || !Float.isFinite(w)) {
			return null;
		}
		float lengthSq = x * x + y * y + z * z + w * w;
		if (lengthSq < 1.0E-10F) {
			return null;
		}
		float inv = (float) (1.0 / Math.sqrt(lengthSq));
		return new float[] {x * inv, y * inv, z * inv, w * inv};
	}

	private static float[] conjugate(float[] q) {
		return new float[] {-q[0], -q[1], -q[2], q[3]};
	}

	private static float[] multiply(float[] a, float[] b) {
		return normalize(
			a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
			a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
			a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
			a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]);
	}
}
