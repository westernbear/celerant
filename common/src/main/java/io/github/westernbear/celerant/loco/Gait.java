package io.github.westernbear.celerant.loco;

import static io.github.westernbear.celerant.loco.FootPlanter.fraction;

import java.util.Arrays;

/**
 * Mixes the recorded walks and runs for one speed, direction and height of the hips. All of them start when the left
 * foot lands, so they can be averaged at the same moment of the step.
 */
final class Gait {
	/** Slowest first. */
	private static final MotionClip[] AHEAD = clips("walk1", "walk2", "walk3", "run1", "run2", "run3", "run4");
	private static final MotionClip[] BACK = clips("back1", "back2");
	private static final MotionClip[] LEFT = clips("left1", "left2");
	private static final MotionClip[] RIGHT = clips("right1", "right2");
	private static final MotionClip[] SNEAK = clips("sneak1", "sneak2");
	private static final MotionClip[] SNEAK_BACK = clips("sneakb");
	private static final MotionClip[][] ALL = {AHEAD, BACK, LEFT, RIGHT, SNEAK, SNEAK_BACK};
	/** How much longer than recorded a step may get before the steps get quicker instead. */
	private static final float LONGEST = 1.15F;

	private final float[][] weights = new float[ALL.length][];
	/** Length of the steps against the recorded ones. */
	private float stretch = 1.0F;
	private float low = 1.0F;

	/** Way of the body during one left and right step, in leg lengths. */
	float travel = 1.0F;
	/** Moment of the cycle at which each foot lands, and the share of the cycle it then stays on the ground. */
	final float[] lands = new float[2];
	final float[] duty = new float[2];

	Gait() {
		for (int set = 0; set < ALL.length; set++) {
			weights[set] = new float[ALL[set].length];
		}
	}

	private static MotionClip[] clips(String... names) {
		return Arrays.stream(names).map(MotionClip::of).toArray(MotionClip[]::new);
	}

	/**
	 * @param right share of the way that goes to the right
	 * @param ahead share of the way that goes ahead; both together have the length 1
	 * @param speed in m/s for a leg of the recorded length
	 * @param steep rise or fall of the ground against the way, 0 to 1; people take short, low steps there
	 */
	void choose(float right, float ahead, float speed, float crouch, float steep) {
		float straight = ahead * ahead;
		travel = stretch = 0.0F;
		Arrays.fill(lands, 0.0F);
		Arrays.fill(duty, 0.0F);
		choose(0, ahead > 0.0F ? straight * (1.0F - crouch) : 0.0F, speed);
		choose(1, ahead < 0.0F ? straight * (1.0F - crouch) : 0.0F, speed);
		choose(2, right < 0.0F ? right * right : 0.0F, speed);
		choose(3, right > 0.0F ? right * right : 0.0F, speed);
		choose(4, ahead > 0.0F ? straight * crouch : 0.0F, speed);
		choose(5, ahead < 0.0F ? straight * crouch : 0.0F, speed);
		travel /= 1.0F + 0.8F * steep;
		stretch /= 1.0F + 0.8F * steep;
		low = 1.0F - 0.45F * steep;
	}

	private void choose(int set, float weight, float speed) {
		float[] shares = weights[set];
		MotionClip[] clips = ALL[set];
		Arrays.fill(shares, 0.0F);
		if (weight <= 0.0F) {
			return;
		}
		int next = 0;
		while (next < clips.length && clips[next].speed() < speed) {
			next++;
		}
		float reach = 1.0F;
		if (next == 0) {
			// Slower than any take: shorter steps, and fewer of them.
			reach = (float) Math.pow(speed / clips[0].speed(), 0.6);
			shares[0] = weight;
		} else if (next == clips.length) {
			reach = Math.min(LONGEST, (float) Math.sqrt(speed / clips[next - 1].speed()));
			shares[next - 1] = weight;
		} else {
			float share = (speed - clips[next - 1].speed()) / (clips[next].speed() - clips[next - 1].speed());
			shares[next - 1] = weight * (1.0F - share);
			shares[next] = weight * share;
		}
		stretch += reach * weight;
		for (int index = 0; index < clips.length; index++) {
			MotionClip clip = clips[index];
			travel += (float) Math.hypot(clip.right, clip.ahead) * reach * shares[index];
			for (int side = 0; side < 2; side++) {
				lands[side] += clip.lands[side] * shares[index];
				duty[side] += clip.duty[side] * shares[index];
			}
		}
	}

	/** Share of the time between landing and landing that has passed for one foot. */
	float own(float phase, int side) {
		return fraction(phase - lands[side]);
	}

	MotionPose pose(float phase, MotionPose pose) {
		pose.clear();
		for (int set = 0; set < ALL.length; set++) {
			for (int index = 0; index < weights[set].length; index++) {
				if (weights[set][index] > 0.0F) {
					ALL[set][index].add(pose, phase, weights[set][index], false);
				}
			}
		}
		for (int side = 0; side < 2; side++) {
			int leg = MotionPose.leg(side, 0);
			pose.v[leg + MotionPose.FOOT_FORWARD] *= stretch;
			pose.v[leg + MotionPose.FOOT_OUT] *= stretch;
			float lift = Math.min(1.0F, 0.3F + 0.7F * stretch) * low;
			pose.v[leg + MotionPose.FOOT_UP] *= lift;
			pose.v[leg + MotionPose.FOOT_PITCH] *= lift;
			pose.v[leg + MotionPose.TOE_BEND] *= lift;
		}
		return pose;
	}
}
