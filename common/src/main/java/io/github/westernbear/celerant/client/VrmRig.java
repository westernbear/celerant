package io.github.westernbear.celerant.client;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.javagl.jgltf.model.GltfModel;
import de.javagl.jgltf.model.NodeModel;
import de.javagl.jgltf.model.impl.DefaultNodeModel;
import io.github.westernbear.celerant.loco.HumanoidSolver;
import io.github.westernbear.celerant.loco.MotionPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class VrmRig {

	private static final List<String> REQUIRED_BONES = List.of(
		"hips", "spine", "head",
		"leftUpperLeg", "leftLowerLeg", "leftFoot",
		"rightUpperLeg", "rightLowerLeg", "rightFoot",
		"leftUpperArm", "leftLowerArm", "leftHand",
		"rightUpperArm", "rightLowerArm", "rightHand"
	);
	private final Map<String, Bone> bones;
	private final String problem;
	private final float leftArmDown;
	private final float rightArmDown;
	private final Bone[] spineChain;
	private final float spineWeight;
	private final Bone[] neckChain;
	private final float neckWeight;
	private final Bone hipsBone;
	private final Bone leftEyeBone;
	private final Bone rightEyeBone;
	/** Null while the skeleton is not a complete humanoid. */
	private final HumanoidSolver solver;
	// Render-thread scratch: VrmRig is only driven from submitPosed on the render thread.
	private final Quaternionf scratchDelta = new Quaternionf();
	private final Quaternionf scratchCurrent = new Quaternionf();
	private final Quaternionf scratchParent = new Quaternionf();
	private final Quaternionf scratchConjugate = new Quaternionf();
	private final Quaternionf scratchRest = new Quaternionf();
	private final Quaternionf scratchTarget = new Quaternionf();

	VrmRig(Map<String, Bone> bones, String problem) {
		this.bones = Map.copyOf(bones);
		this.problem = problem;
		leftArmDown = problem == null ? armDownRoll(bones.get("leftUpperArm"), bones.get("leftLowerArm")) : 0.0F;
		rightArmDown = problem == null ? armDownRoll(bones.get("rightUpperArm"), bones.get("rightLowerArm")) : 0.0F;
		spineChain = chain(bones, "spine", "chest", "upperChest");
		spineWeight = spineChain.length == 0 ? 0.0F : 1.0F / spineChain.length;
		neckChain = chain(bones, "neck", "head");
		neckWeight = neckChain.length == 0 ? 0.0F : 1.0F / neckChain.length;
		hipsBone = bones.get("hips");
		leftEyeBone = bones.get("leftEye");
		rightEyeBone = bones.get("rightEye");
		solver = problem == null && bones.keySet().containsAll(REQUIRED_BONES) ? new HumanoidSolver(jointPositions())
			: null;
	}

	private Map<String, float[]> jointPositions() {
		Map<String, float[]> joints = new LinkedHashMap<>();
		bones.forEach((name, bone) -> {
			float[] transform = bone.node().computeGlobalTransform(new float[16]);
			joints.put(name, new float[] {transform[12], transform[13], transform[14]});
		});
		return joints;
	}

	HumanoidSolver solver() {
		return solver;
	}

	/**
	 * Reads Euler angles of the vanilla player model, the convention all built-in motion is written in. The avatar
	 * looks the other way along x and y there, and a VRM 1.0 avatar is turned half around on top of that.
	 */
	private Quaternionf vanilla(float x, float y, float z) {
		return solver != null && solver.flipped() ? scratchDelta.rotationXYZ(x, -y, -z)
			: scratchDelta.rotationXYZ(-x, -y, z);
	}

	/** Replaces the whole pose. */
	void applyMotion(MotionPose pose) {
		restore();
		solver.solve(pose, (name, rotation) -> setNormalizedRotation(bones.get(name), rotation));
		applyModelTranslation(hipsBone, solver.hipsOffset());
	}

	/** Turns an arm of a solved pose into the straight, hanging one that {@link #addMotion} expects. */
	void hangArm(boolean left, float weight) {
		if (weight <= 0.0F) {
			return;
		}
		String side = left ? "left" : "right";
		for (String joint : new String[] {"UpperArm", "LowerArm", "Hand"}) {
			Bone bone = bones.get(side + joint);
			if (bone != null) {
				float[] current = bone.normalizedRotation();
				setNormalizedRotation(bone, new Quaternionf(current[0], current[1], current[2], current[3])
					.slerp(new Quaternionf().rotationZ(joint.equals("UpperArm") ? left ? leftArmDown : rightArmDown : 0.0F),
						weight));
			}
		}
	}

	/** Adds built-in motion to the current pose; arm angles are meant for hanging arms. */
	void addMotion(Map<String, float[]> eulerDeltas) {
		for (var entry : eulerDeltas.entrySet()) {
			float[] xyz = entry.getValue();
			vanilla(xyz[0], xyz[1], xyz[2]);
			float down = switch (entry.getKey()) {
				case "leftUpperArm" -> leftArmDown;
				case "rightUpperArm" -> rightArmDown;
				default -> 0.0F;
			};
			if (down != 0.0F) {
				scratchDelta.rotateZ(down).premul(new Quaternionf().rotationZ(-down));
			}
			Bone bone = bones.get(entry.getKey());
			if (bone != null && bone == hipsBone) {
				// The body turns as a whole, around the upright axis and not the one the pose tilted.
				float[] current = bone.normalizedRotation();
				setNormalizedRotation(bone, scratchDelta.mul(new Quaternionf(current[0], current[1], current[2], current[3])));
			} else {
				rotateCurrentBone(bone, scratchDelta);
			}
		}
	}

	/** How far a bone is turned from its rest pose, in model space. */
	Quaternionf turn(String boneName) {
		Bone bone = bones.get(boneName);
		Quaternionf rest = new Quaternionf(bone.parentWorldRotation()[0], bone.parentWorldRotation()[1],
			bone.parentWorldRotation()[2], bone.parentWorldRotation()[3])
			.mul(new Quaternionf(bone.rotation()[0], bone.rotation()[1], bone.rotation()[2], bone.rotation()[3]));
		return new Matrix4f().set(bone.node().computeGlobalTransform(new float[16]))
			.getUnnormalizedRotation(new Quaternionf()).normalize().mul(rest.conjugate()).normalize();
	}

	/** Where a held item stands, in model space without scale. */
	Matrix4f grip(boolean left, float tilt) {
		String hand = left ? "leftHand" : "rightHand";
		Quaternionf rotation = new Quaternionf();
		Vector3f offset = new Vector3f();
		solver.grip(left, tilt, rotation, offset);
		Quaternionf turn = turn(hand);
		float[] transform = boneWorldTransform(hand);
		return new Matrix4f().translation(turn.transform(offset).add(transform[12], transform[13], transform[14]))
			.rotate(turn.mul(rotation));
	}

	/** Where the vanilla body part would hang, between the shoulders, in model space without scale. */
	Matrix4f back() {
		float[] left = boneWorldTransform("leftUpperArm");
		float[] right = boneWorldTransform("rightUpperArm");
		String chest = bones.containsKey("upperChest") ? "upperChest" : bones.containsKey("chest") ? "chest" : "spine";
		Matrix4f transform = new Matrix4f().translation((left[12] + right[12]) * 0.5F, (left[13] + right[13]) * 0.5F,
			(left[14] + right[14]) * 0.5F).rotate(turn(chest));
		return solver.flipped() ? transform.rotateY((float) Math.PI) : transform;
	}

	private static Bone[] chain(Map<String, Bone> bones, String... names) {
		Bone[] present = new Bone[names.length];
		int count = 0;
		for (String name : names) {
			Bone bone = bones.get(name);
			if (bone != null) {
				present[count++] = bone;
			}
		}
		return count == present.length ? present : java.util.Arrays.copyOf(present, count);
	}

	static VrmRig create(GltfModel model, Map<String, Integer> mapping) {
		List<NodeModel> nodes = model.getNodeModels();
		LinkedHashMap<String, Bone> bones = new LinkedHashMap<>();
		String invalid = null;
		for (Map.Entry<String, Integer> entry : mapping.entrySet()) {
			int index = entry.getValue();
			if (index < 0 || index >= nodes.size()) {
				invalid = "VRM humanoid bone " + entry.getKey() + " has an invalid node";
				break;
			}
			NodeModel node = nodes.get(index);
			Bone bone = Bone.capture(node);
			if (!bone.valid()) {
				invalid = "VRM humanoid bone " + entry.getKey() + " has an invalid rest transform";
				break;
			}
			bones.put(entry.getKey(), bone);
		}

		if (invalid == null) {
			List<String> missing = REQUIRED_BONES.stream().filter(name -> !bones.containsKey(name)).toList();
			if (!missing.isEmpty()) {
				invalid = "VRM humanoid is missing required bones: " + String.join(", ", missing);
			}
		}
		if (invalid == null) {
			invalid = validateHierarchy(bones);
		}
		if (invalid == null) {
			bones.values().forEach(Bone::activate);
		}
		return new VrmRig(bones, invalid);
	}

	boolean isUsable() {
		return problem == null;
	}

	int boneCount() {
		return bones.size();
	}

	String problem() {
		return problem == null ? "-" : problem;
	}

	void apply(PlayerModel source, AvatarRenderState state, float verticalSpeed, boolean airborne) {
		restore();

		applyChain(source.body, spineChain, spineWeight);
		applyChain(source.head, neckChain, neckWeight);
		applyArm("leftUpperArm", source.leftArm, leftArmDown);
		applyArm("rightUpperArm", source.rightArm, rightArmDown);
		applyPart("leftUpperLeg", source.leftLeg, 1.0F);
		applyPart("rightUpperLeg", source.rightLeg, 1.0F);
		if (airborne) {
			applyAirPose(verticalSpeed);
		}

		applyCrouchTranslation(state.isCrouching);
	}

	// Models without separate eye bones retain the already-applied head pose.
	void applyGaze(float yawRadians, float pitchRadians, float weight) {
		float amount = clamp01(weight);
		if (amount == 0.0F) {
			return;
		}
		float pitch = solver != null && solver.flipped() ? -pitchRadians : pitchRadians;
		scratchDelta.rotationXYZ(pitch * amount, yawRadians * amount, 0.0F);
		rotateCurrentBone(leftEyeBone, scratchDelta);
		rotateCurrentBone(rightEyeBone, scratchDelta);
	}

	java.util.Map<String, float[]> snapshotNormalizedRotations() {
		java.util.Map<String, float[]> out = new java.util.LinkedHashMap<>();
		for (java.util.Map.Entry<String, Bone> entry : bones.entrySet()) {
			float[] value = entry.getValue().normalizedRotation();
			out.put(entry.getKey(), new float[] {value[0], value[1], value[2], value[3]});
		}
		return out;
	}

	void applyNormalizedRotations(java.util.Map<String, float[]> rotations) {
		if (rotations == null || rotations.isEmpty()) {
			return;
		}
		for (java.util.Map.Entry<String, float[]> entry : rotations.entrySet()) {
			float[] value = entry.getValue();
			if (value == null || value.length < 4 || !Float.isFinite(value[0]) || !Float.isFinite(value[1])
				|| !Float.isFinite(value[2]) || !Float.isFinite(value[3])) {
				continue;
			}
			if (value[0] == 0.0F && value[1] == 0.0F && value[2] == 0.0F && Math.abs(value[3]) >= 0.999999F) {
				continue;
			}
			scratchDelta.set(value[0], value[1], value[2], value[3]);
			if (scratchDelta.lengthSquared() < 1.0E-10F) {
				continue;
			}
			scratchDelta.normalize();
			rotateCurrentBone(bones.get(entry.getKey()), scratchDelta);
		}
	}

	void applyLocoDeltas(java.util.Map<String, float[]> eulerDeltas) {
		if (eulerDeltas == null || eulerDeltas.isEmpty()) {
			return;
		}
		for (var entry : eulerDeltas.entrySet()) {
			float[] xyz = entry.getValue();
			if (xyz == null || xyz.length < 3 || (xyz[0] == 0.0F && xyz[1] == 0.0F && xyz[2] == 0.0F)) {
				continue;
			}
			scratchDelta.rotationXYZ(xyz[0], xyz[1], xyz[2]);
			rotateCurrentBone(bones.get(entry.getKey()), scratchDelta);
		}
	}

	void applyLocoOnly(java.util.Map<String, float[]> eulerDeltas, boolean crouching) {
		restore();
		applyArmDown();
		addMotion(eulerDeltas);
		applyCrouchTranslation(crouching);
	}

	/**
	 * Restores the rest pose, lowers the arms to a relaxed stance and composes manual humanoid
	 * Euler deltas in parent-rest space. Does not touch the player model retarget.
	 */
	void applyPoseOverride(java.util.Map<String, float[]> eulerDeltas) {
		applyPoseOverride(eulerDeltas, java.util.Map.of());
	}

	/**
	 * Restores the rest pose, lowers the arms to a relaxed stance, composes manual humanoid
	 * Euler deltas and adds optional per-bone local translation deltas (for example VMD center
	 * motion) in model units. Does not touch the player model retarget.
	 */
	void applyPoseOverride(java.util.Map<String, float[]> eulerDeltas,
			java.util.Map<String, float[]> translationDeltas) {
		restore();
		applyArmDown();
		applyLocoDeltas(eulerDeltas);
		applyTranslations(translationDeltas);
	}

	private void applyArmDown() {
		scratchDelta.rotationZ(leftArmDown);
		rotateCurrentBone(bones.get("leftUpperArm"), scratchDelta);
		scratchDelta.rotationZ(rightArmDown);
		rotateCurrentBone(bones.get("rightUpperArm"), scratchDelta);
	}

	private void applyTranslations(java.util.Map<String, float[]> translationDeltas) {
		if (translationDeltas == null || translationDeltas.isEmpty()) {
			return;
		}
		for (var entry : translationDeltas.entrySet()) {
			Bone bone = bones.get(entry.getKey());
			float[] delta = entry.getValue();
			if (bone == null || delta == null || delta.length < 3
				|| !Float.isFinite(delta[0]) || !Float.isFinite(delta[1]) || !Float.isFinite(delta[2])) {
				continue;
			}
			if (delta[0] == 0.0F && delta[1] == 0.0F && delta[2] == 0.0F) {
				continue;
			}
			bone.setTranslationDelta(delta);
		}
	}

	/**
	 * Captures the actual VRM humanoid joint positions in a canonical avatar-local frame
	 * (x right, y up, z forward, model units) after arms are lowered to the pose-override rest
	 * stance. Used by addons to calibrate IK against the real avatar proportions.
	 */
	java.util.Map<String, float[]> restProfile() {
		return restProfile(true);
	}

	/**
	 * Rest humanoid joint positions in the canonical avatar-local frame without the arm-down
	 * stance. External tracking solvers pair this with {@link #applyTrackingOverride} so the
	 * avatar's own rest stance (for example a T-pose) is the calibration baseline.
	 */
	java.util.Map<String, float[]> rawRestProfile() {
		return restProfile(false);
	}

	private java.util.Map<String, float[]> restProfile(boolean armDown) {
		if (!isUsable()) {
			return java.util.Map.of();
		}
		restore();
		if (armDown) {
			applyArmDown();
		}
		try {
			java.util.Map<String, float[]> raw = rawJointPositions();
			float[] frame = canonicalFrame(raw);
			if (frame == null) {
				return java.util.Map.of();
			}
			java.util.Map<String, float[]> canonical = new LinkedHashMap<>();
			for (var entry : raw.entrySet()) {
				canonical.put(entry.getKey(), project(entry.getValue(), frame));
			}
			return java.util.Collections.unmodifiableMap(canonical);
		} finally {
			restore();
		}
	}

	private java.util.Map<String, float[]> rawJointPositions() {
		java.util.Map<String, float[]> raw = new LinkedHashMap<>();
		for (String name : REQUIRED_BONES) {
			Bone bone = bones.get(name);
			if (bone == null || !bone.valid()) {
				continue;
			}
			float[] transform = bone.node().computeGlobalTransform(new float[16]);
			raw.put(name, new float[] {transform[12], transform[13], transform[14]});
		}
		return raw;
	}

	/** Canonical frame axes packed as {right, up, forward}, or null without hips and shoulders. */
	private float[] canonicalFrame(java.util.Map<String, float[]> raw) {
		float[] hips = raw.get("hips");
		float[] head = raw.get("head");
		float[] leftShoulder = raw.get("leftUpperArm");
		float[] rightShoulder = raw.get("rightUpperArm");
		if (hips == null || leftShoulder == null || rightShoulder == null) {
			return null;
		}
		Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
		if (head != null) {
			Vector3f headDir = new Vector3f(head[0] - hips[0], head[1] - hips[1], head[2] - hips[2]);
			if (headDir.lengthSquared() > 1.0E-8F) {
				up.set(headDir).normalize();
			}
		}
		Vector3f right = new Vector3f(rightShoulder[0] - leftShoulder[0],
			rightShoulder[1] - leftShoulder[1], rightShoulder[2] - leftShoulder[2]);
		float projection = right.dot(up);
		right.x -= up.x * projection;
		right.y -= up.y * projection;
		right.z -= up.z * projection;
		if (right.lengthSquared() < 1.0E-8F) {
			right.set(1.0F, 0.0F, 0.0F);
		} else {
			right.normalize();
		}
		Vector3f forward = new Vector3f(right).cross(up).normalize();
		return new float[] {right.x, right.y, right.z, up.x, up.y, up.z, forward.x, forward.y, forward.z};
	}

	private static float[] project(float[] point, float[] frame) {
		return new float[] {
			point[0] * frame[0] + point[1] * frame[1] + point[2] * frame[2],
			point[0] * frame[3] + point[1] * frame[4] + point[2] * frame[5],
			point[0] * frame[6] + point[1] * frame[7] + point[2] * frame[8]
		};
	}

	/**
	 * Projects one model-space point (for example the VRM first-person eye anchor at rest) into
	 * the canonical avatar-local frame of the raw rest stance, or null when unavailable.
	 */
	float[] canonicalPoint(float[] gltfPoint) {
		if (!isUsable() || gltfPoint == null || gltfPoint.length < 3
			|| !Float.isFinite(gltfPoint[0]) || !Float.isFinite(gltfPoint[1]) || !Float.isFinite(gltfPoint[2])) {
			return null;
		}
		restore();
		try {
			float[] frame = canonicalFrame(rawJointPositions());
			return frame == null ? null : project(gltfPoint, frame);
		} finally {
			restore();
		}
	}

	/**
	 * Replaces the whole humanoid pose with an external tracking solve: quaternion deltas
	 * ({@code [x, y, z, w]}) in each bone's parent-rest space are applied directly on the raw
	 * rest pose, so there is no arm-down stance and no locomotion base to compensate for.
	 * Translation deltas are model-space and are converted through each bone's parent transform.
	 */
	void applyTrackingOverride(java.util.Map<String, float[]> quaternionDeltas,
			java.util.Map<String, float[]> modelTranslationDeltas) {
		restore();
		if (quaternionDeltas != null) {
			for (var entry : quaternionDeltas.entrySet()) {
				float[] value = entry.getValue();
				if (value == null || value.length < 4 || !Float.isFinite(value[0]) || !Float.isFinite(value[1])
					|| !Float.isFinite(value[2]) || !Float.isFinite(value[3])) {
					continue;
				}
				if (value[0] == 0.0F && value[1] == 0.0F && value[2] == 0.0F && Math.abs(value[3]) >= 0.999999F) {
					continue;
				}
				scratchDelta.set(value[0], value[1], value[2], value[3]);
				if (scratchDelta.lengthSquared() < 1.0E-10F) {
					continue;
				}
				scratchDelta.normalize();
				setNormalizedRotation(bones.get(entry.getKey()), scratchDelta);
			}
		}
		if (modelTranslationDeltas == null) {
			return;
		}
		for (var entry : modelTranslationDeltas.entrySet()) {
			Bone bone = bones.get(entry.getKey());
			float[] delta = entry.getValue();
			if (bone == null || delta == null || delta.length < 3 || !Float.isFinite(delta[0])
				|| !Float.isFinite(delta[1]) || !Float.isFinite(delta[2])
				|| (delta[0] == 0.0F && delta[1] == 0.0F && delta[2] == 0.0F)) {
				continue;
			}
			applyModelTranslation(bone, delta);
		}
	}

	/** Converts a model-space translation delta into the bone's parent-local translation slot. */
	private void applyModelTranslation(Bone bone, float[] modelDelta) {
		float x = modelDelta[0];
		float y = modelDelta[1];
		float z = modelDelta[2];
		var parent = bone.node().getParent();
		if (parent != null) {
			Matrix4f inverse = new Matrix4f().set(parent.computeGlobalTransform(new float[16])).invert();
			Vector3f direction = inverse.transformDirection(new Vector3f(x, y, z));
			if (direction.isFinite()) {
				x = direction.x;
				y = direction.y;
				z = direction.z;
			}
		}
		bone.setTranslationDelta(new float[] {x, y, z});
	}

	private void applyCrouchTranslation(boolean crouching) {
		if (crouching && hipsBone != null) {
			float[] translation = hipsBone.translation().clone();
			float[] offset = hipsBone.crouchTranslation();
			translation[0] += offset[0];
			translation[1] += offset[1];
			translation[2] += offset[2];
			hipsBone.node().setTranslation(translation);
		}
	}

	/** Turns one bone further by Euler angles of the vanilla player model. */
	private void rotateVanilla(String boneName, float x, float y, float z) {
		rotateCurrentBone(bones.get(boneName), vanilla(x, y, z));
	}

	void applyHead(ModelPart head) {
		rotateVanilla("head", head.xRot, head.yRot, head.zRot);
		rotateVanilla("neck", head.xRot * 0.35F, head.yRot * 0.35F, head.zRot * 0.35F);
	}

	private void applyAirPose(float verticalSpeed) {
		float rise = clamp01(verticalSpeed / 0.42F);
		float fall = clamp01(-verticalSpeed / 0.50F);
		addMotion(Map.of(
			"spine", new float[] {0.18F * rise - 0.12F * fall, 0.0F, 0.0F},
			"leftUpperArm", new float[] {-0.65F * rise - 0.10F * fall, 0.0F, -0.15F * rise - 0.95F * fall},
			"rightUpperArm", new float[] {-0.65F * rise - 0.10F * fall, 0.0F, 0.15F * rise + 0.95F * fall},
			"leftUpperLeg", new float[] {-1.00F * rise + 0.22F * fall, 0.0F, 0.0F},
			"rightUpperLeg", new float[] {0.25F * rise + 0.22F * fall, 0.0F, 0.0F},
			"leftLowerLeg", new float[] {1.10F * rise + 0.42F * fall, 0.0F, 0.0F},
			"rightLowerLeg", new float[] {0.35F * rise + 0.42F * fall, 0.0F, 0.0F}));
	}

	void restore() {
		for (Bone bone : bones.values()) {
			bone.restore();
		}
	}

	float[] boneWorldTransform(String boneName) {
		Bone bone = bones.get(boneName);
		if (bone == null || !bone.valid()) {
			return null;
		}
		return bone.node().computeGlobalTransform(new float[16]);
	}

	float[] rotation(String bone) {
		Bone value = bones.get(bone);
		return value == null ? null : value.lastRotation().clone();
	}

	private void applyChain(ModelPart source, Bone[] chainBones, float weight) {
		for (Bone bone : chainBones) {
			applyPartBone(bone, source, weight);
		}
	}

	private void applyPart(String name, ModelPart source, float weight) {
		Bone bone = bones.get(name);
		if (bone != null) {
			applyPartBone(bone, source, weight);
		}
	}

	private void applyPartBone(Bone bone, ModelPart source, float weight) {
		setNormalizedRotation(bone, vanilla(source.xRot * weight, source.yRot * weight, source.zRot * weight));
	}

	private void applyArm(String name, ModelPart source, float armDown) {
		Bone bone = bones.get(name);
		if (bone == null) {
			return;
		}
		setNormalizedRotation(bone, vanilla(source.xRot, source.yRot, source.zRot).rotateZ(armDown));
	}

	private static float armDownRoll(Bone shoulder, Bone elbow) {
		if (shoulder == null || elbow == null || !shoulder.valid() || !elbow.valid()) {
			return 0.0F;
		}
		float[] shoulderTransform = shoulder.node().computeGlobalTransform(new float[16]);
		float[] elbowTransform = elbow.node().computeGlobalTransform(new float[16]);
		float x = elbowTransform[12] - shoulderTransform[12];
		float y = elbowTransform[13] - shoulderTransform[13];
		return Math.hypot(x, y) > 1.0E-6 ? (float) -Math.atan2(x, -y) : 0.0F;
	}

	private void rotateCurrentBone(Bone bone, Quaternionf delta) {
		if (bone == null) {
			return;
		}
		float[] current = bone.normalizedRotation();
		scratchCurrent.set(current[0], current[1], current[2], current[3]).mul(delta);
		setNormalizedRotation(bone, scratchCurrent);
	}

	private void setNormalizedRotation(Bone bone, Quaternionf delta) {
		delta.normalize();
		if (!finite(delta)) {
			return;
		}
		float dx = delta.x;
		float dy = delta.y;
		float dz = delta.z;
		float dw = delta.w;
		float[] parentWorld = bone.parentWorldRotation();
		scratchParent.set(parentWorld[0], parentWorld[1], parentWorld[2], parentWorld[3]);
		scratchConjugate.set(scratchParent).conjugate();
		float[] rest = bone.rotation();
		scratchRest.set(rest[0], rest[1], rest[2], rest[3]);
		scratchTarget.set(scratchConjugate).mul(delta).mul(scratchParent).mul(scratchRest).normalize();
		if (!finite(scratchTarget)) {
			return;
		}
		float[] rotation = bone.writeRotation();
		rotation[0] = scratchTarget.x;
		rotation[1] = scratchTarget.y;
		rotation[2] = scratchTarget.z;
		rotation[3] = scratchTarget.w;
		bone.node().setRotation(rotation);
		bone.setLastRotation(rotation);
		bone.setNormalizedComponents(dx, dy, dz, dw);
	}


	private static boolean finite(Quaternionf value) {
		return Float.isFinite(value.x) && Float.isFinite(value.y)
			&& Float.isFinite(value.z) && Float.isFinite(value.w);
	}


	private static float clamp01(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}

	private static String validateHierarchy(Map<String, Bone> bones) {
		String[][] relations = {
			{"spine", "hips"}, {"head", "spine"},
			{"leftUpperLeg", "hips"}, {"leftLowerLeg", "leftUpperLeg"}, {"leftFoot", "leftLowerLeg"},
			{"rightUpperLeg", "hips"}, {"rightLowerLeg", "rightUpperLeg"}, {"rightFoot", "rightLowerLeg"},
			{"leftUpperArm", "spine"}, {"leftLowerArm", "leftUpperArm"}, {"leftHand", "leftLowerArm"},
			{"rightUpperArm", "spine"}, {"rightLowerArm", "rightUpperArm"}, {"rightHand", "rightLowerArm"}
		};
		for (String[] relation : relations) {
			if (!isDescendant(bones.get(relation[0]).node(), bones.get(relation[1]).node())) {
				return "VRM humanoid hierarchy is invalid at " + relation[0];
			}
		}
		return null;
	}

	private static boolean isDescendant(NodeModel child, NodeModel ancestor) {
		for (NodeModel current = child.getParent(); current != null; current = current.getParent()) {
			if (current == ancestor) {
				return true;
			}
		}
		return false;
	}

	static final class Bone {
		private final NodeModel node;
		private final float[] translation;
		private final float[] rotation;
		private final float[] scale;
		private final float[] parentWorldRotation;
		private final float[] crouchTranslation;
		private final boolean matrixBacked;
		private final boolean valid;
		private float[] lastRotation;
		private float[] normalizedRotation = {0.0F, 0.0F, 0.0F, 1.0F};
		/** Stable per-bone slot handed to {@code NodeModel#setRotation} (jgltf stores the reference). */
		private final float[] writeRotation = new float[4];
		/** Stable per-bone slot handed to {@code NodeModel#setTranslation} for pose translation deltas. */
		private final float[] writeTranslation = new float[3];

		private Bone(NodeModel node, float[] translation, float[] rotation, float[] scale,
				float[] parentWorldRotation, float[] crouchTranslation, boolean matrixBacked, boolean valid) {
			this.node = node;
			this.translation = translation;
			this.rotation = rotation;
			this.scale = scale;
			this.parentWorldRotation = parentWorldRotation;
			this.crouchTranslation = crouchTranslation;
			this.matrixBacked = matrixBacked;
			this.valid = valid;
			this.lastRotation = rotation.clone();
		}

		static Bone capture(NodeModel node) {
			float[] matrix = node.getMatrix();
			boolean matrixBacked = matrix != null;
			boolean decomposable = true;
			float[] translation;
			float[] rotation;
			float[] scale;
			if (matrixBacked && matrix.length == 16 && finite(matrix)) {
				Matrix4f local = new Matrix4f().set(matrix);
				Vector3f localTranslation = local.getTranslation(new Vector3f());
				Quaternionf localRotation = local.getUnnormalizedRotation(new Quaternionf()).normalize();
				Vector3f localScale = local.getScale(new Vector3f());
				translation = new float[] {localTranslation.x, localTranslation.y, localTranslation.z};
				rotation = new float[] {localRotation.x, localRotation.y, localRotation.z, localRotation.w};
				scale = new float[] {localScale.x, localScale.y, localScale.z};
				float[] reconstructed = new Matrix4f().translationRotateScale(
					localTranslation, localRotation, localScale).get(new float[16]);
				decomposable = near(matrix, reconstructed, 1.0E-4F);
			} else {
				translation = copyOr(node.getTranslation(), new float[] {0.0F, 0.0F, 0.0F});
				rotation = copyOr(node.getRotation(), new float[] {0.0F, 0.0F, 0.0F, 1.0F});
				scale = copyOr(node.getScale(), new float[] {1.0F, 1.0F, 1.0F});
				decomposable = !matrixBacked;
			}
			Matrix4f parentTransform = new Matrix4f();
			if (node.getParent() != null) {
				float[] transform = node.getParent().computeGlobalTransform(new float[16]);
				parentTransform.set(transform);
			}
			Quaternionf parentRotation = parentTransform.getUnnormalizedRotation(new Quaternionf()).normalize();
			float[] parentWorldRotation = {parentRotation.x, parentRotation.y, parentRotation.z, parentRotation.w};
			Vector3f crouch = new Matrix4f(parentTransform).invert()
				.transformDirection(0.0F, -0.18F, 0.0F, new Vector3f());
			float[] crouchTranslation = {crouch.x, crouch.y, crouch.z};
			boolean valid = decomposable && translation.length == 3 && rotation.length == 4 && scale.length == 3
				&& finite(translation) && finite(rotation) && finite(scale)
				&& finite(parentWorldRotation) && finite(crouchTranslation)
				&& scale[0] > 0.0F && scale[1] > 0.0F && scale[2] > 0.0F
				&& rotation[0] * rotation[0] + rotation[1] * rotation[1]
					+ rotation[2] * rotation[2] + rotation[3] * rotation[3] > 1.0E-8F;
			if (valid) {
				Quaternionf normalized = new Quaternionf(rotation[0], rotation[1], rotation[2], rotation[3]).normalize();
				rotation = new float[] {normalized.x, normalized.y, normalized.z, normalized.w};
			}
			return new Bone(node, translation, rotation, scale, parentWorldRotation, crouchTranslation,
				matrixBacked, valid);
		}

		void activate() {
			if (matrixBacked) {
				node.setMatrix(null);
				node.setTranslation(translation.clone());
				node.setRotation(rotation.clone());
				node.setScale(scale.clone());
			}
		}

		void restore() {
			// jgltf DefaultNodeModel stores array references, and this rig never mutates the
			// stored rest arrays in place (poses write to writeRotation), so no clones needed.
			node.setTranslation(translation);
			node.setRotation(rotation);
			node.setScale(scale);
			normalizedRotation[0] = 0.0F;
			normalizedRotation[1] = 0.0F;
			normalizedRotation[2] = 0.0F;
			normalizedRotation[3] = 1.0F;
		}

		void setTranslationDelta(float[] delta) {
			writeTranslation[0] = translation[0] + delta[0];
			writeTranslation[1] = translation[1] + delta[1];
			writeTranslation[2] = translation[2] + delta[2];
			node.setTranslation(writeTranslation);
		}

		NodeModel node() {
			return node;
		}

		float[] translation() {
			return translation;
		}

		float[] rotation() {
			return rotation;
		}

		float[] scale() {
			return scale;
		}

		float[] parentWorldRotation() {
			return parentWorldRotation;
		}

		float[] crouchTranslation() {
			return crouchTranslation;
		}

		boolean valid() {
			return valid;
		}

		float[] lastRotation() {
			return lastRotation;
		}

		void setLastRotation(float[] value) {
			// Callers pass the stable writeRotation slot; rotation() clones on read.
			lastRotation = value;
		}

		float[] writeRotation() {
			return writeRotation;
		}

		float[] normalizedRotation() {
			return normalizedRotation;
		}

		void setNormalizedComponents(float x, float y, float z, float w) {
			normalizedRotation[0] = x;
			normalizedRotation[1] = y;
			normalizedRotation[2] = z;
			normalizedRotation[3] = w;
		}

		private static float[] copyOr(float[] value, float[] fallback) {
			return value == null ? fallback : value.clone();
		}

		private static boolean finite(float[] values) {
			for (float value : values) {
				if (!Float.isFinite(value)) {
					return false;
				}
			}
			return true;
		}

		private static boolean near(float[] first, float[] second, float epsilon) {
			for (int index = 0; index < first.length; index++) {
				if (Math.abs(first[index] - second[index]) > epsilon) {
					return false;
				}
			}
			return true;
		}
	}
}
