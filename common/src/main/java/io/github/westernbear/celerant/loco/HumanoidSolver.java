package io.github.westernbear.celerant.loco;

import java.util.HashMap;
import java.util.Map;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Turns a {@link MotionPose} into bone rotations. It only needs the rest positions of the humanoid joints, so it
 * works for T-pose and A-pose avatars of any size and for both VRM versions, which face opposite ways.
 *
 * <p>Everything in here uses one frame: x right, y up, z backward. That is the model space of a VRM 0.x avatar;
 * a VRM 1.0 avatar is turned half around.
 */
public final class HumanoidSolver {
	/** Part of the item tilt that the wrist takes; more would fold the hand. */
	static final float WRIST_SHARE = 0.4F;

	private static final float MAX_HEAD_TURN = 1.35F;
	private static final String[] SIDES = {"left", "right"};
	private static final String[] FINGERS = {"Index", "Middle", "Ring", "Little"};
	private static final String[] SPINE = {"spine", "chest", "upperChest"};
	private static final Vector3f FORWARD = new Vector3f(0.0F, 0.0F, -1.0F);
	private static final Vector3f BACKWARD = new Vector3f(0.0F, 0.0F, 1.0F);

	/** Receives the rotation of one bone relative to its rest pose, in the avatar's own model space. */
	public interface Sink {
		void rotate(String bone, Quaternionf rotation);
	}

	private final Map<String, Vector3f> rest = new HashMap<>();
	private final boolean flipped;
	private final float legLength;
	private final float armLength;
	private final float footLength;
	private final float ankleHeight;
	private final float height;
	private final Vector3f eyeOffset;
	private final int spineCount;

	private final Vector3f hipsPosition = new Vector3f();
	private final Vector3f chestPosition = new Vector3f();
	private final Vector3f headPosition = new Vector3f();
	private final Quaternionf root = new Quaternionf();
	private final Quaternionf hips = new Quaternionf();
	private final Quaternionf chest = new Quaternionf();
	private final Quaternionf head = new Quaternionf();
	/** Turn from rest of the two bones of the limb being solved. */
	private final Quaternionf upper = new Quaternionf();
	private final Quaternionf lower = new Quaternionf();
	private final Quaternionf local = new Quaternionf();
	private final Quaternionf scratch = new Quaternionf();
	private final Quaternionf emitted = new Quaternionf();
	private final Vector3f start = new Vector3f();
	private final Vector3f target = new Vector3f();
	private final Vector3f pole = new Vector3f();
	private final Vector3f hinge = new Vector3f();
	private final Vector3f middle = new Vector3f();

	/** @param joints rest positions in model space by VRM bone name; all required bones must be present */
	public HumanoidSolver(Map<String, float[]> joints) {
		flipped = joints.get("rightUpperLeg")[0] < joints.get("leftUpperLeg")[0];
		joints.forEach((name, position) -> rest.put(name, flipped
			? new Vector3f(-position[0], position[1], -position[2])
			: new Vector3f(position[0], position[1], position[2])));
		legLength = length("leftUpperLeg", "leftLowerLeg") + length("leftLowerLeg", "leftFoot");
		armLength = length("leftUpperArm", "leftLowerArm") + length("leftLowerArm", "leftHand");
		Vector3f toes = rest.get("rightToes");
		footLength = toes == null ? legLength * 0.14F : Math.abs(toes.z - rest.get("rightFoot").z);
		ankleHeight = toes == null ? footLength * 0.6F : Math.abs(rest.get("rightFoot").y - toes.y);
		Vector3f headRest = rest.get("head");
		Vector3f eye = rest.get("leftEye");
		// Without eye bones: the eyes of an anime head sit about a tenth of the leg above the head joint.
		eyeOffset = eye == null ? new Vector3f(0.0F, legLength * 0.10F, -legLength * 0.05F)
			: new Vector3f(0.0F, eye.y - headRest.y, eye.z - headRest.z);
		height = headRest.y + legLength * 0.27F;
		int count = 0;
		for (String bone : SPINE) {
			count += rest.containsKey(bone) ? 1 : 0;
		}
		spineCount = Math.max(1, count);
	}

	private float length(String from, String to) {
		return rest.get(from).distance(rest.get(to));
	}

	public float legLength() {
		return legLength;
	}

	public float armLength() {
		return armLength;
	}

	/** Rough standing height, for sizing held items to the avatar. */
	public float height() {
		return height;
	}

	/** Whether the avatar's model space is turned half around against the frame used here. */
	public boolean flipped() {
		return flipped;
	}

	/** Rest position of a joint: x right, y up, z backward. */
	Vector3f joint(String bone) {
		return rest.get(bone);
	}

	/** Distance from the ankle to the ball of the foot. */
	float footLength() {
		return footLength;
	}

	/** Height of the ankle over the ball of the foot. */
	float ankleHeight() {
		return ankleHeight;
	}

	/** Offset of the hips from rest in model space; valid after {@link #solve}. */
	public float[] hipsOffset() {
		Vector3f from = rest.get("hips");
		float x = hipsPosition.x - from.x;
		float z = hipsPosition.z - from.z;
		return new float[] {flipped ? -x : x, hipsPosition.y - from.y, flipped ? -z : z};
	}

	public void solve(MotionPose pose, Sink sink) {
		float[] v = pose.v;
		euler(root, v[MotionPose.ROOT_PITCH], v[MotionPose.ROOT_YAW], v[MotionPose.ROOT_ROLL]);
		euler(hips, v[MotionPose.HIPS_PITCH], v[MotionPose.HIPS_YAW], v[MotionPose.HIPS_ROLL]).premul(root);
		Vector3f from = rest.get("hips");
		hipsPosition.set(v[MotionPose.HIPS_RIGHT], v[MotionPose.HIPS_UP], -v[MotionPose.HIPS_FORWARD])
			.mul(legLength).add(from);
		emit(sink, "hips", hips);

		chest.set(hips);
		chestPosition.set(hipsPosition);
		for (String bone : SPINE) {
			Vector3f joint = rest.get(bone);
			if (joint == null) {
				continue;
			}
			follow(chestPosition, chest, from, joint);
			from = joint;
			euler(local, v[MotionPose.SPINE_PITCH] / spineCount, v[MotionPose.SPINE_YAW] / spineCount,
				v[MotionPose.SPINE_ROLL] / spineCount);
			chest.mul(local);
			emit(sink, bone, local);
		}
		solveHead(v, from, sink);
		for (int side = 0; side < 2; side++) {
			solveArm(pose, side, from, sink);
			solveLeg(v, side, sink);
		}
	}

	private void solveHead(float[] v, Vector3f from, Sink sink) {
		euler(head, v[MotionPose.LOOK_PITCH], v[MotionPose.LOOK_YAW], v[MotionPose.LOOK_ROLL]).premul(root);
		// What is left for the neck once the torso has done its part.
		Quaternionf turn = new Quaternionf(chest).conjugate().mul(head).normalize();
		if (turn.w < 0.0F) {
			turn.mul(-1.0F);
		}
		float angle = 2.0F * (float) Math.acos(Math.min(1.0F, turn.w));
		if (angle > MAX_HEAD_TURN) {
			turn.set(new Quaternionf().slerp(turn, MAX_HEAD_TURN / angle));
		}
		headPosition.set(chestPosition);
		Quaternionf neck = new Quaternionf();
		Vector3f neckRest = rest.get("neck");
		if (neckRest != null) {
			follow(headPosition, chest, from, neckRest);
			from = neckRest;
			neck.slerp(turn, 0.4F);
			emit(sink, "neck", neck);
		}
		follow(headPosition, scratch.set(chest).mul(neck), from, rest.get("head"));
		head.set(chest).mul(turn);
		emit(sink, "head", neck.conjugate().mul(turn));
	}

	private void solveArm(MotionPose pose, int side, Vector3f chestRest, Sink sink) {
		float[] v = pose.v;
		int arm = MotionPose.arm(side, 0);
		float sign = side == MotionPose.LEFT ? -1.0F : 1.0F;
		String prefix = SIDES[side];
		Vector3f shoulderRest = rest.get(prefix + "UpperArm");
		Vector3f collar = rest.get(prefix + "Shoulder");
		Quaternionf parent = new Quaternionf(chest);
		start.set(chestPosition);
		if (collar != null) {
			follow(start, chest, chestRest, collar);
			// A raised arm lifts the collar bone; without this the armpit tears.
			local.rotationZ(sign * 0.35F * clamp(v[arm + MotionPose.HAND_UP], 0.0F, 1.0F));
			parent.mul(local);
			emit(sink, prefix + "Shoulder", local);
			follow(start, parent, collar, shoulderRest);
		} else {
			follow(start, chest, chestRest, shoulderRest);
		}

		Quaternionf frame = scratch.set(chest).slerp(root, clamp(v[arm + MotionPose.STEADY], 0.0F, 1.0F));
		frame.transform(target.set(sign * v[arm + MotionPose.HAND_OUT], v[arm + MotionPose.HAND_UP],
			-v[arm + MotionPose.HAND_FORWARD]).mul(armLength)).add(start);
		frame.transform(pole.set(sign * v[arm + MotionPose.ELBOW_OUT], v[arm + MotionPose.ELBOW_UP],
			-v[arm + MotionPose.ELBOW_FORWARD]));
		float anchor = clamp(v[arm + MotionPose.ANCHOR], 0.0F, 1.0F);
		if (anchor > 0.0F) {
			middle.set(v[arm + MotionPose.ANCHOR_RIGHT], v[arm + MotionPose.ANCHOR_UP],
				-v[arm + MotionPose.ANCHOR_FORWARD]);
			if (pose.anchorsHead[side]) {
				head.transform(middle.mul(legLength).add(eyeOffset)).add(headPosition);
			}
			target.lerp(middle, anchor);
		}
		bend(prefix + "UpperArm", prefix + "LowerArm", prefix + "Hand", FORWARD);
		emit(sink, prefix + "UpperArm", parent.conjugate().mul(upper));
		emit(sink, prefix + "LowerArm", local.set(upper).conjugate().mul(lower));
		// The rest hinge travels with the forearm, so it is also the axis the wrist tips around.
		restHinge(prefix + "LowerArm", prefix + "Hand", FORWARD, hinge);
		emit(sink, prefix + "Hand", local.rotationAxis(-v[arm + MotionPose.TILT] * WRIST_SHARE, hinge));
		float curl = -sign * clamp(v[arm + MotionPose.GRIP], 0.0F, 1.0F);
		for (String finger : FINGERS) {
			emit(sink, prefix + finger + "Proximal", local.rotationZ(curl * 1.15F));
			emit(sink, prefix + finger + "Intermediate", local.rotationZ(curl * 1.45F));
			emit(sink, prefix + finger + "Distal", local.rotationZ(curl * 0.9F));
		}
		// The thumb stands off sideways at rest: it comes to the index finger, and over the fingers of a fist.
		boolean metacarpal = rest.containsKey(prefix + "ThumbMetacarpal");
		emit(sink, prefix + (metacarpal ? "ThumbMetacarpal" : "ThumbProximal"),
			local.rotationY(0.30F * (curl - sign)).rotateZ(0.45F * curl));
		emit(sink, prefix + (metacarpal ? "ThumbProximal" : "ThumbIntermediate"),
			local.rotationY(0.45F * curl - 0.10F * sign));
		emit(sink, prefix + "ThumbDistal", local.rotationY(0.55F * curl - 0.10F * sign));
	}

	private void solveLeg(float[] v, int side, Sink sink) {
		int leg = MotionPose.leg(side, 0);
		float sign = side == MotionPose.LEFT ? -1.0F : 1.0F;
		String prefix = SIDES[side];
		start.set(hipsPosition);
		follow(start, hips, rest.get("hips"), rest.get(prefix + "UpperLeg"));
		// The pose places the ball of the foot; the ankle follows from the way the foot is turned.
		scratch.rotationY(-sign * v[leg + MotionPose.FOOT_YAW]).rotateX(v[leg + MotionPose.FOOT_PITCH])
			.transform(middle.set(0.0F, ankleHeight, footLength));
		target.set(sign * v[leg + MotionPose.FOOT_OUT], v[leg + MotionPose.FOOT_UP], -v[leg + MotionPose.FOOT_FORWARD])
			.mul(legLength).add(rest.get(prefix + "Foot")).add(middle).sub(0.0F, ankleHeight, footLength);
		root.transform(target.sub(hipsPosition)).add(hipsPosition);
		hips.transform(pole.set(sign * v[leg + MotionPose.KNEE_OUT], v[leg + MotionPose.KNEE_UP],
			-v[leg + MotionPose.KNEE_FORWARD]));
		bend(prefix + "UpperLeg", prefix + "LowerLeg", prefix + "Foot", BACKWARD);
		emit(sink, prefix + "UpperLeg", local.set(hips).conjugate().mul(upper));
		emit(sink, prefix + "LowerLeg", local.set(upper).conjugate().mul(lower));
		scratch.set(root).rotateY(-sign * v[leg + MotionPose.FOOT_YAW]).rotateX(v[leg + MotionPose.FOOT_PITCH]);
		emit(sink, prefix + "Foot", lower.conjugate().mul(scratch));
		emit(sink, prefix + "Toes", local.rotationX(v[leg + MotionPose.TOE_BEND]));
	}

	/**
	 * Lays two bones from {@code start} to {@code target} by the law of cosines with the middle joint towards
	 * {@code pole}, and leaves the turn from rest of both in {@code upper} and {@code lower}.
	 */
	private void bend(String first, String second, String third, Vector3f flexAtRest) {
		float a = length(first, second);
		float b = length(second, third);
		Vector3f axis = new Vector3f(target).sub(start);
		float distance = axis.length();
		if (distance < 1.0E-5F) {
			axis.set(0.0F, -1.0F, 0.0F);
		} else {
			axis.div(distance);
		}
		float full = a + b;
		float soft = full * 0.985F;
		if (distance > soft) {
			// Eases into the straight limb, otherwise the joint snaps at full reach.
			distance = soft + (full * 0.999F - soft) * (1.0F - (float) Math.exp((soft - distance) / (full - soft)));
		}
		distance = Math.max(distance, Math.abs(a - b) + full * 0.02F);
		square(pole, axis);
		if (pole.lengthSquared() < 1.0E-8F) {
			square(pole.set(flexAtRest).negate(), axis);
		}
		pole.normalize();
		float cos = clamp((a * a + distance * distance - b * b) / (2.0F * a * distance), -1.0F, 1.0F);
		float sin = (float) Math.sqrt(1.0F - cos * cos);
		middle.set(axis).mul(cos * a).add(new Vector3f(pole).mul(sin * a));
		Vector3f firstDirection = new Vector3f(middle).normalize();
		Vector3f secondDirection = new Vector3f(axis).mul(distance).sub(middle).normalize();
		hinge.set(pole).cross(axis).normalize();
		turn(upper, first, second, flexAtRest, firstDirection);
		turn(lower, second, third, flexAtRest, secondDirection);
	}

	private static void square(Vector3f vector, Vector3f axis) {
		vector.sub(new Vector3f(axis).mul(vector.dot(axis)));
	}

	private void turn(Quaternionf out, String from, String to, Vector3f flexAtRest, Vector3f direction) {
		Vector3f restDirection = new Vector3f(rest.get(to)).sub(rest.get(from)).normalize();
		Vector3f restNormal = restHinge(from, to, flexAtRest, new Vector3f());
		Matrix3f resting = new Matrix3f(restDirection, new Vector3f(restNormal).cross(restDirection), restNormal);
		Matrix3f posed = new Matrix3f(direction, new Vector3f(hinge).cross(direction), hinge);
		out.setFromNormalized(posed.mul(resting.transpose()));
	}

	/** Axis at rest around which the bone folds towards {@code flexAtRest}. */
	private Vector3f restHinge(String from, String to, Vector3f flexAtRest, Vector3f out) {
		return out.set(rest.get(to)).sub(rest.get(from)).cross(flexAtRest).normalize();
	}

	/** Moves {@code position} from joint {@code from} to joint {@code to} of a body part turned by {@code turn}. */
	private static void follow(Vector3f position, Quaternionf turn, Vector3f from, Vector3f to) {
		position.add(turn.transform(new Vector3f(to).sub(from)));
	}

	private void emit(Sink sink, String bone, Quaternionf rotation) {
		if (rest.containsKey(bone)) {
			sink.rotate(bone, flipped ? emitted.set(-rotation.x, rotation.y, -rotation.z, rotation.w)
				: emitted.set(rotation));
		}
	}

	/**
	 * Turn and place of a held item relative to the hand bone's turn from rest, in model space. An item stands
	 * across the palm like the vanilla one: its y axis points where the forearm bends to, its z axis up the arm.
	 */
	public void grip(boolean left, float tilt, Quaternionf rotation, Vector3f offset) {
		String prefix = SIDES[left ? MotionPose.LEFT : MotionPose.RIGHT];
		Vector3f direction = new Vector3f(rest.get(prefix + "Hand")).sub(rest.get(prefix + "LowerArm")).normalize();
		Vector3f y = new Vector3f(FORWARD);
		square(y, direction);
		y.normalize();
		Vector3f z = new Vector3f(direction).negate();
		rotation.setFromNormalized(new Matrix3f(new Vector3f(y).cross(z), y, z))
			.premul(new Quaternionf().rotationAxis(-tilt, new Vector3f(direction).cross(y)));
		Vector3f knuckle = rest.get(prefix + "MiddleProximal");
		float palm = knuckle == null ? legLength * 0.08F : knuckle.distance(rest.get(prefix + "Hand"));
		// The palm faces down in a T-pose, which is the inner side of the arm.
		Vector3f inner = new Vector3f(0.0F, -1.0F, 0.0F);
		square(inner, direction);
		offset.set(direction).mul(palm * 0.85F).add(inner.normalize().mul(palm * 0.3F));
		if (flipped) {
			offset.set(-offset.x, offset.y, -offset.z);
			rotation.premul(new Quaternionf(0.0F, 1.0F, 0.0F, 0.0F));
		}
	}

	private static Quaternionf euler(Quaternionf out, float pitch, float yaw, float roll) {
		return out.rotationYXZ(-yaw, -pitch, -roll);
	}

	static float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}
}
