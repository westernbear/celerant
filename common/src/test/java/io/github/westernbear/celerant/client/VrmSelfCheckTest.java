package io.github.westernbear.celerant.client;

import java.io.IOException;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;
import com.modularmods.mcgltf.RenderedGltfModel;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import de.javagl.jgltf.model.impl.DefaultNodeModel;
import io.github.westernbear.celerant.client.toon.ToonShader;
import net.minecraft.client.renderer.texture.OverlayTexture;

class VrmSelfCheckTest {

	@Test
	void selfCheck() throws IOException {
		boolean toonEnabled = ToonShader.isEnabled();
		try {
			ToonShader.setEnabled(false);
			require(VrmRuntime.vrmOverlay() == OverlayTexture.NO_OVERLAY, "disabled toon overlay");
			ToonShader.setEnabled(true);
			require(VrmRuntime.vrmOverlay() == RenderedGltfModel.MTOON_OVERLAY_REQUEST, "enabled toon overlay");
		} finally {
			ToonShader.setEnabled(toonEnabled);
		}
		VrmReader.RawExpressions vrm0 = VrmReader.parseRawExpressions(JsonParser.parseString("""
			{"extensions":{"VRM":{"blendShapeMaster":{"blendShapeGroups":[
			{"name":"Joy","presetName":"joy","isBinary":true,"binds":[{"mesh":2,"index":1,"weight":75}]}
			]}}}}
			""").getAsJsonObject());
		VrmReader.RawExpressions vrm1 = VrmReader.parseRawExpressions(JsonParser.parseString("""
			{"extensions":{"VRMC_vrm":{"expressions":{"preset":{
			"happy":{"morphTargetBinds":[{"node":3,"index":0,"weight":0.5}]}
			}}}}}
			""").getAsJsonObject());
		Map<String, Integer> humanoid = VrmReader.parseHumanoid(JsonParser.parseString("""
			{"extensions":{"VRMC_vrm":{"humanoid":{"humanBones":{
			"hips":{"node":1},"head":{"node":2}
			}}}}}
			""").getAsJsonObject());
		VrmReader.RawFirstPerson vrm0View = VrmReader.parseFirstPerson(JsonParser.parseString("""
			{"extensions":{"VRM":{"firstPerson":{"firstPersonBone":2,
			"firstPersonBoneOffset":{"x":0.1,"y":0.2,"z":0.3},"meshAnnotations":[
			{"mesh":4,"firstPersonFlag":"ThirdPersonOnly"}
			]}}}}
			""").getAsJsonObject());
		VrmReader.RawFirstPerson vrm1View = VrmReader.parseFirstPerson(JsonParser.parseString("""
			{"extensions":{"VRMC_vrm":{"lookAt":{"offsetFromHeadBone":[0.0,0.06,0.02]},
			"firstPerson":{"meshAnnotations":[
			{"node":3,"type":"firstPersonOnly"}
			]}}}}
			""").getAsJsonObject());
		require("0.x".equals(vrm0.version()), "VRM0 version");
		require(Math.abs(vrm0.expressions().get("joy").bindings().getFirst().weight() - 0.75F) < 1.0E-6F,
			"VRM0 weight conversion");
		require(vrm0.expressions().get("joy").binary(), "VRM0 binary expression");
		require(VrmRuntime.expressionWeight(true, 0.49F) == 0.0F && VrmRuntime.expressionWeight(true, 0.5F) == 1.0F,
			"binary expression threshold");
		require("1.0".equals(vrm1.version()), "VRM1 version");
		require(Math.abs(vrm1.expressions().get("happy").bindings().getFirst().weight() - 0.5F) < 1.0E-6F,
			"VRM1 weight");
		require(humanoid.get("hips") == 1 && humanoid.get("head") == 2, "VRM1 humanoid bones");
		require(!vrm0View.nodeIndexed() && vrm0View.firstPersonBone() == 2
			&& Math.abs(vrm0View.offset()[1] - 0.2F) < 1.0E-6F
			&& Math.abs(vrm0View.offset()[2] + 0.3F) < 1.0E-6F
			&& vrm0View.annotations().get(4) == VrmReader.ViewType.THIRD_PERSON_ONLY,
			"VRM0 first-person mesh annotation");
		require(vrm1View.nodeIndexed() && vrm1View.annotations().get(3) == VrmReader.ViewType.FIRST_PERSON_ONLY
			&& vrm1View.offset() != null && Math.abs(vrm1View.offset()[1] - 0.06F) < 1.0E-6F
			&& Math.abs(vrm1View.offset()[2] - 0.02F) < 1.0E-6F,
			"VRM1 first-person node annotation");
		DefaultNodeModel anchorBone = new DefaultNodeModel();
		anchorBone.setTranslation(new float[] {1.0F, 2.0F, 3.0F});
		VrmReader.FirstPersonAnchor dynamicAnchor = new VrmReader.FirstPersonAnchor(anchorBone, new float[] {1.0F, 0.0F, 0.0F});
		require(Math.abs(dynamicAnchor.position()[0] - 2.0F) < 1.0E-6F,
			"first-person anchor rest position");
		anchorBone.setRotation(new float[] {0.0F, 0.0F, 0.70710677F, 0.70710677F});
		float[] rotatedAnchor = dynamicAnchor.position();
		require(Math.abs(rotatedAnchor[0] - 1.0F) < 1.0E-5F
			&& Math.abs(rotatedAnchor[1] - 3.0F) < 1.0E-5F,
			"first-person anchor follows the current bone transform");
	}

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	@Test
	void rigSelfCheck() {
		Quaternionf parent = new Quaternionf().rotationZ(0.61F);
		Quaternionf delta = new Quaternionf().rotationX(-0.43F);
		Quaternionf rest = new Quaternionf().rotationY(0.27F);
		Quaternionf local = retarget(parent, delta, rest);
		Quaternionf recovered = new Quaternionf(parent).mul(local)
			.mul(new Quaternionf(rest).conjugate()).mul(new Quaternionf(parent).conjugate()).normalize();
		if (Math.abs(recovered.dot(delta)) < 0.99999F) {
			throw new AssertionError("normalized humanoid retarget self-check failed");
		}

		DefaultNodeModel parentNode = new DefaultNodeModel();
		parentNode.setRotation(new float[] {parent.x, parent.y, parent.z, parent.w});
		parentNode.setScale(new float[] {2.0F, 2.0F, 2.0F});
		DefaultNodeModel boneNode = new DefaultNodeModel();
		Vector3f boneTranslation = new Vector3f(0.2F, 0.8F, -0.3F);
		boneNode.setMatrix(new Matrix4f().translationRotateScale(
			boneTranslation, rest, new Vector3f(1.0F, 1.0F, 1.0F)).get(new float[16]));
		parentNode.addChild(boneNode);
		VrmRig.Bone bone = VrmRig.Bone.capture(boneNode);
		if (!bone.valid()) {
			throw new AssertionError("matrix-backed humanoid transform self-check failed");
		}
		bone.activate();
		if (boneNode.getMatrix() != null) {
			throw new AssertionError("matrix-backed humanoid node was not converted to TRS");
		}
		Quaternionf capturedLocal = retarget(
			quaternion(bone.parentWorldRotation()), delta, quaternion(bone.rotation())).normalize();
		boneNode.setRotation(new float[] {capturedLocal.x, capturedLocal.y, capturedLocal.z, capturedLocal.w});
		Quaternionf actualWorld = new Matrix4f().set(boneNode.computeGlobalTransform(new float[16]))
			.getUnnormalizedRotation(new Quaternionf()).normalize();
		Quaternionf expectedWorld = new Quaternionf(delta).mul(parent).mul(rest).normalize();
		if (Math.abs(actualWorld.dot(expectedWorld)) < 0.9999F) {
			throw new AssertionError("normalized humanoid node transform self-check failed");
		}

		boneNode.setRotation(new float[] {rest.x, rest.y, rest.z, rest.w});
		float[] before = boneNode.computeGlobalTransform(new float[16]);
		float[] moved = bone.translation().clone();
		float[] crouch = bone.crouchTranslation();
		moved[0] += crouch[0];
		moved[1] += crouch[1];
		moved[2] += crouch[2];
		boneNode.setTranslation(moved);
		float[] after = boneNode.computeGlobalTransform(new float[16]);
		if (Math.abs(after[12] - before[12]) > 1.0E-5F
			|| Math.abs((after[13] - before[13]) + 0.18F) > 1.0E-5F
			|| Math.abs(after[14] - before[14]) > 1.0E-5F) {
			throw new AssertionError("normalized hips translation self-check failed");
		}

		DefaultNodeModel leftEye = new DefaultNodeModel();
		DefaultNodeModel rightEye = new DefaultNodeModel();
		VrmRig gazeRig = new VrmRig(
			Map.of("leftEye", VrmRig.Bone.capture(leftEye), "rightEye", VrmRig.Bone.capture(rightEye)), null);
		gazeRig.applyGaze(0.20F, 0.10F, 2.0F);
		if (gazeRig.rotation("leftEye") == null || gazeRig.rotation("rightEye") == null
			|| Math.abs(gazeRig.rotation("leftEye")[3]) >= 1.0F || Math.abs(gazeRig.rotation("rightEye")[3]) >= 1.0F) {
			throw new AssertionError("bounded gaze self-check failed");
		}
		gazeRig.restore();
		if (Math.abs(leftEye.getRotation()[3]) != 1.0F || Math.abs(rightEye.getRotation()[3]) != 1.0F) {
			throw new AssertionError("gaze restore self-check failed");
		}

		DefaultNodeModel leftElbow = new DefaultNodeModel();
		leftElbow.setTranslation(new float[] {1.0F, -1.0F, 0.0F});
		DefaultNodeModel rightElbow = new DefaultNodeModel();
		rightElbow.setTranslation(new float[] {-1.0F, -1.0F, 0.0F});
		VrmRig arms = new VrmRig(Map.of(
			"leftUpperArm", VrmRig.Bone.capture(new DefaultNodeModel()),
			"rightUpperArm", VrmRig.Bone.capture(new DefaultNodeModel()),
			"leftLowerArm", VrmRig.Bone.capture(leftElbow),
			"rightLowerArm", VrmRig.Bone.capture(rightElbow)), null);
		arms.applyLocoOnly(Map.of(), false);
		float expectedRoll = (float) Math.sin(Math.PI / 8.0);
		if (Math.abs(arms.rotation("leftUpperArm")[2] + expectedRoll) > 1.0E-5F
			|| Math.abs(arms.rotation("rightUpperArm")[2] - expectedRoll) > 1.0E-5F) {
			throw new AssertionError("L3 neutral pose did not lower the arms");
		}

		// An emote must look the same on a pose with bent, twisted arms as on plain hanging ones.
		float[] hanging = arms.rotation("rightUpperArm");
		arms.addMotion(Map.of("rightUpperArm", new float[] {0.7F, -0.9F, 0.4F}, "rightLowerArm", new float[] {0, 1, 0}));
		arms.hangArm(false, 1.0F);
		if (Math.abs(new Quaternionf(hanging[0], hanging[1], hanging[2], hanging[3]).dot(quaternion(arms, "rightUpperArm")))
			< 0.99999F || Math.abs(arms.rotation("rightLowerArm")[3]) < 0.99999F) {
			throw new AssertionError("the arm does not hang");
		}
	}

	@Test
	void trackingHooksSelfCheck() {
		// VRM 0-style layout: anatomical right at +X, so the canonical frame is the identity.
		var vrm0Nodes = humanoidNodes(1.0F, 1.0F);
		VrmRig vrm0Rig = rigOf(vrm0Nodes);
		java.util.Map<String, float[]> raw = vrm0Rig.rawRestProfile();
		require(!raw.isEmpty() && raw.containsKey("hips") && raw.containsKey("leftHand"), "raw rest profile");
		require(Math.abs(raw.get("hips")[1] - 0.9F) < 1.0E-5F, "canonical hips height");
		require(Math.abs(raw.get("hips")[0]) < 1.0E-5F, "canonical hips stays centered");
		java.util.Map<String, float[]> armed = vrm0Rig.restProfile();
		require(Math.abs(armed.get("hips")[1] - raw.get("hips")[1]) < 1.0E-5F, "arm-down keeps hips");
		require(armed.get("leftHand")[1] < raw.get("leftHand")[1] - 0.05F, "arm-down lowers the hands");

		float[] point = vrm0Rig.canonicalPoint(new float[] {0.4F, 1.0F, -0.2F});
		require(point != null && Math.abs(point[0] - 0.4F) < 1.0E-5F && Math.abs(point[1] - 1.0F) < 1.0E-5F
			&& Math.abs(point[2] + 0.2F) < 1.0E-5F, "canonical point identity");

		// VRM 1-style layout: anatomical right at -X, so the canonical frame flips x and z.
		VrmRig vrm1Rig = rigOf(humanoidNodes(-1.0F, 1.0F));
		float[] mirrored = vrm1Rig.canonicalPoint(new float[] {0.4F, 1.0F, -0.2F});
		require(mirrored != null && Math.abs(mirrored[0] + 0.4F) < 1.0E-5F && Math.abs(mirrored[1] - 1.0F) < 1.0E-5F
			&& Math.abs(mirrored[2] - 0.2F) < 1.0E-5F, "canonical point mirrors for VRM 1");

		// Quaternion tracking delta on the head with unposed ancestors: world = delta * rest.
		Quaternionf headRest = worldRotation(vrm0Nodes.get("head"));
		Quaternionf delta = new Quaternionf().rotationY(0.5F);
		vrm0Rig.applyTrackingOverride(
			java.util.Map.of("head", quat(delta)), java.util.Map.of());
		Quaternionf headTracked = worldRotation(vrm0Nodes.get("head"));
		Quaternionf headExpected = new Quaternionf(delta).mul(headRest).normalize();
		require(Math.abs(headTracked.dot(headExpected)) > 0.99999F, "tracking head rotation");

		// Chained tracking deltas compose through posed ancestors: world = hipsDelta * spineDelta * rest.
		Quaternionf hipsRest = worldRotation(vrm0Nodes.get("hips"));
		Quaternionf spineRest = worldRotation(vrm0Nodes.get("spine"));
		Quaternionf hipsDelta = new Quaternionf().rotationZ(0.3F);
		Quaternionf spineDelta = new Quaternionf().rotationX(-0.2F);
		vrm0Rig.applyTrackingOverride(java.util.Map.of(
			"hips", quat(hipsDelta),
			"spine", quat(spineDelta)), java.util.Map.of());
		Quaternionf spineTracked = worldRotation(vrm0Nodes.get("spine"));
		Quaternionf spineExpected = new Quaternionf(hipsDelta).mul(spineDelta).mul(spineRest).normalize();
		require(Math.abs(spineTracked.dot(spineExpected)) > 0.99999F, "tracking spine rotation");
		require(Math.abs(worldRotation(vrm0Nodes.get("hips")).dot(
			new Quaternionf(hipsDelta).mul(hipsRest).normalize())) > 0.99999F,
			"tracking hips rotation");

		// Model-space hips translation on a root-level hips lands in global coordinates.
		vrm0Rig.applyTrackingOverride(java.util.Map.of(), java.util.Map.of("hips", new float[] {0.1F, 0.0F, 0.0F}));
		float[] hips = position(vrm0Nodes.get("hips"));
		require(Math.abs(hips[0] - 0.1F) < 1.0E-5F && Math.abs(hips[1] - 0.9F) < 1.0E-5F,
			"model-space hips translation");

		// Under a scaled root the model-space delta is still honoured in global coordinates.
		var scaledNodes = humanoidNodes(1.0F, 2.0F);
		VrmRig scaledRig = rigOf(scaledNodes);
		scaledRig.applyTrackingOverride(java.util.Map.of(), java.util.Map.of("hips", new float[] {0.1F, 0.0F, 0.0F}));
		float[] scaledHips = position(scaledNodes.get("hips"));
		require(Math.abs(scaledHips[0] - 0.1F) < 1.0E-5F, "scaled-root hips translation");
	}

	private static Quaternionf quaternion(VrmRig rig, String bone) {
		float[] value = rig.rotation(bone);
		return new Quaternionf(value[0], value[1], value[2], value[3]);
	}

	private static float[] quat(Quaternionf value) {
		return new float[] {value.x, value.y, value.z, value.w};
	}

	/** Builds a T-pose humanoid; {@code sign} places the anatomical right shoulder. */
	private static java.util.LinkedHashMap<String, DefaultNodeModel> humanoidNodes(float sign, float rootScale) {
		DefaultNodeModel root = new DefaultNodeModel();
		root.setScale(new float[] {rootScale, rootScale, rootScale});
		java.util.LinkedHashMap<String, DefaultNodeModel> nodes = new java.util.LinkedHashMap<>();
		nodes.put("hips", node(root, 0.0F, 0.9F / rootScale, 0.0F));
		nodes.put("spine", node(nodes.get("hips"), 0.0F, 0.1F, 0.0F));
		nodes.put("head", node(nodes.get("spine"), 0.0F, 0.15F, 0.0F));
		for (String side : new String[] {"left", "right"}) {
			float direction = "left".equals(side) ? -sign : sign;
			DefaultNodeModel upperArm = node(nodes.get("spine"), direction * 0.06F, 0.05F, 0.0F);
			DefaultNodeModel lowerArm = node(upperArm, direction * 0.13F, 0.0F, 0.0F);
			DefaultNodeModel hand = node(lowerArm, direction * 0.11F, 0.0F, 0.0F);
			nodes.put(side + "UpperArm", upperArm);
			nodes.put(side + "LowerArm", lowerArm);
			nodes.put(side + "Hand", hand);
			DefaultNodeModel upperLeg = node(nodes.get("hips"), direction * 0.05F, -0.05F, 0.0F);
			DefaultNodeModel lowerLeg = node(upperLeg, 0.0F, -0.4F, 0.0F);
			DefaultNodeModel foot = node(lowerLeg, 0.0F, -0.4F, 0.0F);
			nodes.put(side + "UpperLeg", upperLeg);
			nodes.put(side + "LowerLeg", lowerLeg);
			nodes.put(side + "Foot", foot);
		}
		return nodes;
	}

	private static VrmRig rigOf(java.util.LinkedHashMap<String, DefaultNodeModel> nodes) {
		java.util.Map<String, VrmRig.Bone> bones = new java.util.LinkedHashMap<>();
		nodes.forEach((name, node) -> bones.put(name, VrmRig.Bone.capture(node)));
		return new VrmRig(bones, null);
	}

	private static DefaultNodeModel node(DefaultNodeModel parent, float x, float y, float z) {
		DefaultNodeModel node = new DefaultNodeModel();
		node.setTranslation(new float[] {x, y, z});
		if (parent != null) {
			parent.addChild(node);
		}
		return node;
	}

	private static float[] position(DefaultNodeModel node) {
		float[] transform = node.computeGlobalTransform(new float[16]);
		return new float[] {transform[12], transform[13], transform[14]};
	}

	private static Quaternionf worldRotation(DefaultNodeModel node) {
		return new Matrix4f().set(node.computeGlobalTransform(new float[16]))
			.getUnnormalizedRotation(new Quaternionf()).normalize();
	}

	private static Quaternionf retarget(Quaternionf parentWorldRest, Quaternionf normalizedDelta,
			Quaternionf boneRest) {
		return new Quaternionf(parentWorldRest).conjugate()
			.mul(normalizedDelta).mul(parentWorldRest).mul(boneRest);
	}

	private static Quaternionf quaternion(float[] value) {
		return new Quaternionf(value[0], value[1], value[2], value[3]);
	}

}
