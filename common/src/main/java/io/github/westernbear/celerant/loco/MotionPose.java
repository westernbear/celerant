package io.github.westernbear.celerant.loco;

import java.util.Arrays;

/**
 * One full-body pose as plain numbers, so poses can be mixed by averaging. Distances are in leg lengths for the
 * hips and feet and in arm lengths for the hands, which keeps every motion right for tall and short avatars.
 * Angles are radians: pitch bends forward or looks down, yaw turns right, roll leans right.
 */
public final class MotionPose {
	static final int LEFT = 0;
	static final int RIGHT = 1;

	/** Offset of the hips from their rest position. */
	static final int HIPS_RIGHT = 0;
	static final int HIPS_UP = 1;
	static final int HIPS_FORWARD = 2;
	/** Turns the whole avatar, feet included, around the hips. */
	static final int ROOT_PITCH = 3;
	static final int ROOT_YAW = 4;
	static final int ROOT_ROLL = 5;
	static final int HIPS_PITCH = 6;
	static final int HIPS_YAW = 7;
	static final int HIPS_ROLL = 8;
	static final int SPINE_PITCH = 9;
	static final int SPINE_YAW = 10;
	static final int SPINE_ROLL = 11;
	/** Where the face points relative to the root, whatever the torso does. */
	static final int LOOK_PITCH = 12;
	static final int LOOK_YAW = 13;
	static final int LOOK_ROLL = 14;

	private static final int ARMS = 15;
	/** Hand from its own shoulder. */
	static final int HAND_OUT = 0;
	static final int HAND_UP = 1;
	static final int HAND_FORWARD = 2;
	/** Direction the elbow points to. */
	static final int ELBOW_OUT = 3;
	static final int ELBOW_UP = 4;
	static final int ELBOW_FORWARD = 5;
	/** Tips the held item from square to the forearm (0) towards the line of the forearm. */
	static final int TILT = 6;
	static final int GRIP = 7;
	/** 0 keeps the hand with the chest, 1 with the root, for aiming while the torso turns. */
	static final int STEADY = 8;
	/** Share of an exact point that replaces the hand position; see {@link #anchorsHead}. */
	static final int ANCHOR = 9;
	static final int ANCHOR_RIGHT = 10;
	static final int ANCHOR_UP = 11;
	static final int ANCHOR_FORWARD = 12;
	/** 0 lets a held item lie in the hand, 1 points it the way the game aims it. */
	static final int AIMED = 13;
	static final int ARM_SIZE = 14;

	private static final int LEGS = ARMS + 2 * ARM_SIZE;
	/** Ball of the foot from its rest position under the root. */
	static final int FOOT_OUT = 0;
	static final int FOOT_UP = 1;
	static final int FOOT_FORWARD = 2;
	/** Direction the knee points to, seen from the hips. */
	static final int KNEE_OUT = 3;
	static final int KNEE_UP = 4;
	static final int KNEE_FORWARD = 5;
	/** Toes up. */
	static final int FOOT_PITCH = 6;
	/** Toes outward. */
	static final int FOOT_YAW = 7;
	static final int TOE_BEND = 8;
	static final int LEG_SIZE = 9;

	private static final int SIZE = LEGS + 2 * LEG_SIZE;

	final float[] v = new float[SIZE];
	/**
	 * Whether the exact point of each hand is measured from the eyes, in leg lengths, instead of from the root in
	 * model units.
	 */
	final boolean[] anchorsHead = new boolean[2];

	static int arm(int side, int channel) {
		return ARMS + side * ARM_SIZE + channel;
	}

	static int leg(int side, int channel) {
		return LEGS + side * LEG_SIZE + channel;
	}

	/** Whether a channel of the body changes its sign in a mirror. */
	static boolean sideways(int channel) {
		return switch (channel) {
			case HIPS_RIGHT, ROOT_YAW, ROOT_ROLL, HIPS_YAW, HIPS_ROLL, SPINE_YAW, SPINE_ROLL, LOOK_YAW, LOOK_ROLL -> true;
			default -> false;
		};
	}

	/** All zero but for the half open hands, ready to add motions to. */
	MotionPose clear() {
		Arrays.fill(v, 0.0F);
		grip(0.25F);
		return this;
	}

	/** Standing straight with hanging arms. */
	MotionPose reset() {
		clear();
		arms(0.15F, -0.95F, 0.05F, 0.3F, 0.0F, -1.0F);
		v[leg(LEFT, KNEE_FORWARD)] = 1.0F;
		v[leg(RIGHT, KNEE_FORWARD)] = 1.0F;
		return this;
	}

	void grip(float closed) {
		v[arm(LEFT, GRIP)] = closed;
		v[arm(RIGHT, GRIP)] = closed;
	}

	void arm(int side, float out, float up, float forward, float elbowOut, float elbowUp, float elbowForward) {
		int base = arm(side, 0);
		v[base + HAND_OUT] = out;
		v[base + HAND_UP] = up;
		v[base + HAND_FORWARD] = forward;
		v[base + ELBOW_OUT] = elbowOut;
		v[base + ELBOW_UP] = elbowUp;
		v[base + ELBOW_FORWARD] = elbowForward;
	}

	void arms(float out, float up, float forward, float elbowOut, float elbowUp, float elbowForward) {
		arm(LEFT, out, up, forward, elbowOut, elbowUp, elbowForward);
		arm(RIGHT, out, up, forward, elbowOut, elbowUp, elbowForward);
	}

	void look(float pitch, float yaw) {
		v[LOOK_PITCH] = pitch;
		v[LOOK_YAW] = yaw;
	}

	void addScaled(MotionPose other, float weight) {
		for (int index = 0; index < SIZE; index++) {
			v[index] += other.v[index] * weight;
		}
	}

	void mix(MotionPose other, float weight) {
		mix(other, weight, 0, SIZE);
	}

	/** Leaves out the legs, whose feet already are where they have to be. */
	void mixAboveLegs(MotionPose other, float weight) {
		mix(other, weight, 0, LEGS);
	}

	void mixLegs(MotionPose other, float weight) {
		mix(other, weight, LEGS, SIZE);
	}

	private void mix(MotionPose other, float weight, int from, int to) {
		for (int index = from; index < to; index++) {
			v[index] += (other.v[index] - v[index]) * weight;
		}
	}

	/** Turns the whole pose to the right around the point under the avatar, feet and touched points included. */
	void turn(float yaw, HumanoidSolver body) {
		float sin = (float) Math.sin(yaw);
		float cos = (float) Math.cos(yaw);
		// The solver turns the feet around the hips, so both also move by what the hips move around the middle.
		float right = v[HIPS_RIGHT];
		float ahead = v[HIPS_FORWARD] - body.joint("hips").z / body.legLength();
		float toRight = right * cos + ahead * sin - right;
		float toFront = ahead * cos - right * sin - ahead;
		v[HIPS_RIGHT] += toRight;
		v[HIPS_FORWARD] += toFront;
		v[ROOT_YAW] += yaw;
		for (int side = 0; side < 2; side++) {
			v[leg(side, FOOT_OUT)] += side == LEFT ? -toRight : toRight;
			v[leg(side, FOOT_FORWARD)] += toFront;
			if (!anchorsHead[side]) {
				right = v[arm(side, ANCHOR_RIGHT)];
				ahead = v[arm(side, ANCHOR_FORWARD)];
				v[arm(side, ANCHOR_RIGHT)] = right * cos + ahead * sin;
				v[arm(side, ANCHOR_FORWARD)] = ahead * cos - right * sin;
			}
		}
	}

	/** Share of the game's own direction in that of the held item. */
	public float itemAimed(boolean left) {
		return v[arm(left ? LEFT : RIGHT, AIMED)];
	}

	/** Item tilt that the wrist does not already show. */
	public float itemTilt(boolean left) {
		return v[arm(left ? LEFT : RIGHT, TILT)] * (1.0F - HumanoidSolver.WRIST_SHARE);
	}
}
