package io.github.westernbear.celerant.loco;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Runs the motion on a T-pose skeleton of either VRM version and follows the joints like a renderer would. */
class MotionDirectorTest {
	private static final float FRAME = 1.0F / 60.0F;
	private static final boolean[] VERSIONS = {false, true};

	private record Joint(String parent, Vector3f rest) {
	}

	/** Rest positions x right, y up, z backward; parents first. */
	private static final Map<String, Joint> JOINTS = new LinkedHashMap<>();

	static {
		joint("hips", null, 0.0F, 0.90F, 0.0F);
		joint("spine", "hips", 0.0F, 1.00F, 0.01F);
		joint("chest", "spine", 0.0F, 1.12F, 0.01F);
		joint("neck", "chest", 0.0F, 1.34F, 0.01F);
		joint("head", "neck", 0.0F, 1.42F, 0.0F);
		for (int side = -1; side <= 1; side += 2) {
			String name = side < 0 ? "left" : "right";
			joint(name + "UpperArm", "chest", side * 0.14F, 1.30F, 0.01F);
			joint(name + "LowerArm", name + "UpperArm", side * 0.36F, 1.30F, 0.015F);
			joint(name + "Hand", name + "LowerArm", side * 0.58F, 1.30F, 0.01F);
			joint(name + "UpperLeg", "hips", side * 0.08F, 0.86F, 0.0F);
			joint(name + "LowerLeg", name + "UpperLeg", side * 0.08F, 0.48F, -0.005F);
			joint(name + "Foot", name + "LowerLeg", side * 0.08F, 0.09F, 0.02F);
			joint(name + "Toes", name + "Foot", side * 0.08F, 0.02F, -0.10F);
		}
	}

	private static void joint(String name, String parent, float x, float y, float z) {
		JOINTS.put(name, new Joint(parent, new Vector3f(x, y, z)));
	}

	private static final class Avatar {
		final MotionInput in = new MotionInput();
		final MotionDirector director = new MotionDirector();
		/** A VRM 1.0 model looks the other way in its own space. */
		final float facing;
		final HumanoidSolver body;
		final Map<String, Vector3f> at = new HashMap<>();

		Avatar(boolean vrm1) {
			facing = vrm1 ? -1.0F : 1.0F;
			Map<String, float[]> raw = new HashMap<>();
			JOINTS.forEach((name, joint) ->
				raw.put(name, new float[] {joint.rest.x * facing, joint.rest.y, joint.rest.z * facing}));
			body = new HumanoidSolver(raw);
			// Looks to -z, so that world and avatar axes agree.
			in.bodyYaw = 180.0F;
			in.grounded = true;
			in.ground = (x, top, bottom, z) -> 0.0;
		}

		void frame() {
			in.dt = FRAME;
			in.time += FRAME;
			in.x += in.vx * FRAME;
			in.z += in.vz * FRAME;
			Map<String, Quaternionf> turns = new HashMap<>();
			body.solve(director.update(in, body), (bone, turn) -> turns.put(bone, new Quaternionf(turn)));
			Map<String, Quaternionf> global = new HashMap<>();
			JOINTS.forEach((name, joint) -> {
				Vector3f rest = new Vector3f(joint.rest).mul(facing, 1.0F, facing);
				Quaternionf turn = turns.getOrDefault(name, new Quaternionf());
				if (joint.parent == null) {
					float[] offset = body.hipsOffset();
					at.put(name, rest.add(offset[0], offset[1], offset[2]));
				} else {
					Quaternionf above = global.get(joint.parent);
					rest.sub(new Vector3f(JOINTS.get(joint.parent).rest).mul(facing, 1.0F, facing));
					// Still in model space: the parent joint is turned back to the common frame only at the end.
					at.put(name, above.transform(rest).add(at.get(joint.parent)));
					turn = new Quaternionf(above).mul(turn);
				}
				global.put(name, turn);
			});
			at.values().forEach(position -> position.mul(facing, 1.0F, facing));
		}

		void frames(int count) {
			for (int index = 0; index < count; index++) {
				frame();
			}
		}

		Vector3f world(String joint) {
			return new Vector3f(at.get(joint)).add((float) in.x, (float) in.y, (float) in.z);
		}

		/** How far a knee points ahead of the line from hip to ankle. */
		float kneeAhead(String side) {
			Vector3f hip = at.get(side + "UpperLeg");
			Vector3f line = new Vector3f(at.get(side + "Foot")).sub(hip);
			Vector3f off = new Vector3f(at.get(side + "LowerLeg")).sub(hip);
			return -off.sub(line.mul(off.dot(line) / line.lengthSquared())).z;
		}
	}

	@Test
	void standsOnBothFeetWithHangingArms() {
		for (boolean vrm1 : VERSIONS) {
			Avatar avatar = new Avatar(vrm1);
			avatar.frames(60);
			for (String side : new String[] {"left", "right"}) {
				assertEquals(0.09F, avatar.at.get(side + "Foot").y, 0.005F);
				assertTrue(avatar.at.get(side + "Hand").y < 0.95F, "hand hangs");
				assertTrue(avatar.kneeAhead(side) > 0.0F, "knee in front");
			}
			float middle = avatar.at.get("hips").x;
			assertTrue(avatar.at.get("rightHand").x - middle > 0.12F && middle - avatar.at.get("leftHand").x > 0.12F,
				"hands at the sides");
		}
	}

	@Test
	void walkingFeetDoNotSlide() {
		for (boolean vrm1 : VERSIONS) {
			Avatar avatar = new Avatar(vrm1);
			avatar.frames(30);
			avatar.in.vz = -1.3F;
			avatar.frames(60);
			float slid = 0.0F;
			float jolt = 0.0F;
			float lifted = 0.0F;
			float lowest = 1.0F;
			for (int index = 0; index < 180; index++) {
				Map<String, Vector3f> before = new HashMap<>();
				for (String joint : new String[] {"leftToes", "leftFoot", "rightToes", "rightFoot"}) {
					before.put(joint, avatar.world(joint));
				}
				float hips = avatar.at.get("hips").y;
				avatar.frame();
				float still = Float.POSITIVE_INFINITY;
				for (var entry : before.entrySet()) {
					still = Math.min(still, entry.getValue().distance(avatar.world(entry.getKey())));
				}
				slid = Math.max(slid, still);
				jolt = Math.max(jolt, Math.abs(avatar.at.get("hips").y - hips));
				lifted = Math.max(lifted, avatar.world("leftFoot").y);
				lowest = Math.min(lowest, Math.min(avatar.world("leftToes").y, avatar.world("rightToes").y));
				assertTrue(Math.min(avatar.kneeAhead("left"), avatar.kneeAhead("right")) > -0.001F, "knees in front");
			}
			// The body covers 21.7 mm in each frame; the heel or the ball of one foot stays where it is.
			assertTrue(slid < 0.004F, "standing foot slid " + slid);
			assertTrue(jolt < 0.012F, "hips jump " + jolt);
			assertTrue(lifted > 0.13F, "free foot lifts " + lifted);
			assertTrue(lowest > 0.0F, "toes in the ground " + lowest);
		}
	}

	@Test
	void feetStandOnBothLevelsOfAStep() {
		for (boolean vrm1 : VERSIONS) {
			Avatar avatar = new Avatar(vrm1);
			avatar.in.ground = (x, top, bottom, z) -> x < 0.0 ? 0.0 : -0.25;
			avatar.frames(90);
			assertEquals(0.09F, avatar.at.get("leftFoot").y, 0.01F);
			assertEquals(-0.16F, avatar.at.get("rightFoot").y, 0.01F);
			assertTrue(avatar.kneeAhead("left") > 0.08F, "upper knee bends " + avatar.kneeAhead("left"));
		}
	}

	@Test
	void sneakingLowersAndLeansForward() {
		for (boolean vrm1 : VERSIONS) {
			Avatar avatar = new Avatar(vrm1);
			avatar.frames(30);
			float standing = avatar.at.get("hips").y;
			avatar.in.crouching = true;
			avatar.frames(60);
			assertTrue(avatar.at.get("hips").y < standing - 0.10F, "hips sink");
			assertTrue(avatar.at.get("neck").z < avatar.at.get("hips").z - 0.10F, "torso leans ahead");
			assertEquals(0.09F, avatar.at.get("leftFoot").y, 0.01F);
		}
	}

	@Test
	void handReachesTheTouchedPoint() {
		for (boolean vrm1 : VERSIONS) {
			Avatar avatar = new Avatar(vrm1);
			avatar.frames(30);
			avatar.in.swinging = true;
			avatar.in.reaching = true;
			avatar.in.hasAim = true;
			avatar.in.aimX = 0.1;
			avatar.in.aimY = 1.1;
			avatar.in.aimZ = -0.4;
			avatar.frames(14);
			assertTrue(avatar.at.get("rightHand").distance(0.1F, 1.1F, -0.4F) < 0.03F,
				"hand at " + avatar.at.get("rightHand"));
		}
	}

	@Test
	void bowArmPointsWhereThePlayerLooks() {
		for (boolean vrm1 : VERSIONS) {
			Avatar avatar = new Avatar(vrm1);
			avatar.in.use[MotionPose.LEFT] = MotionInput.Use.BOW;
			avatar.in.lookPitch = -0.5F;
			avatar.in.useTime = 1.0F;
			avatar.frames(60);
			Vector3f arm = new Vector3f(avatar.at.get("leftHand")).sub(avatar.at.get("leftUpperArm")).normalize();
			assertEquals(Math.sin(0.5), arm.y, 0.12F);
			assertTrue(arm.z < -0.75F, "ahead " + arm);
			assertTrue(avatar.at.get("rightHand").distance(avatar.at.get("head")) < 0.25F, "string hand at the face");
		}
	}
}
