package io.github.westernbear.celerant.loco;

import static io.github.westernbear.celerant.loco.FootPlanter.ease;
import static io.github.westernbear.celerant.loco.FootPlanter.smooth;
import static io.github.westernbear.celerant.loco.HumanoidSolver.clamp;
import static io.github.westernbear.celerant.loco.MotionPose.LEFT;
import static io.github.westernbear.celerant.loco.MotionPose.RIGHT;
import static io.github.westernbear.celerant.loco.MotionPose.arm;

import org.joml.Vector3f;

import io.github.westernbear.celerant.loco.MotionInput.Tool;
import io.github.westernbear.celerant.loco.MotionInput.Use;

/**
 * What the hands do on top of the full-body pose: holding, aiming, eating, hitting, digging and touching things.
 * Lasting poses fade in and out; strokes follow fixed tables of hand positions.
 */
final class HandActions {
	private static final float TAU = (float) (Math.PI * 2.0);

	/**
	 * Strokes of the main hand: seconds, hand out, up, forward, elbow out, up, forward, blade tilt, torso turn towards
	 * the hand, torso bend, lunge.
	 */
	private static final float[][] SLASH_OUT = {
		{0.00F, -0.48F, 0.10F, 0.42F, 0.9F, 0.0F, 0.3F, 0.70F, -0.55F, 0.02F, 0.2F},
		{0.10F, 0.12F, 0.04F, 0.92F, 0.8F, -0.5F, 0.0F, 1.10F, 0.00F, 0.10F, 1.0F},
		{0.19F, 0.80F, 0.10F, 0.38F, 0.7F, -0.6F, -0.4F, 1.15F, 0.50F, 0.08F, 0.9F},
		{0.34F, 0.86F, 0.02F, 0.10F, 0.6F, -0.6F, -0.6F, 1.00F, 0.58F, 0.06F, 0.6F},
		{0.58F, 0.36F, -0.76F, 0.14F, 0.5F, -0.2F, -0.8F, 0.60F, 0.10F, 0.02F, 0.0F},
	};
	/** Loops while a block is being broken; the first and the last row are the same. */
	private static final float[][] DIG_DOWN = {
		{0.00F, 0.02F, -0.26F, 0.76F, 0.8F, -0.6F, -0.1F, 0.95F, -0.10F, 0.24F, 0.6F},
		{0.30F, 0.20F, 0.62F, 0.10F, 0.9F, 0.3F, 0.1F, -0.30F, 0.25F, -0.06F, 0.0F},
		{0.42F, 0.08F, 0.42F, 0.62F, 0.9F, 0.0F, 0.1F, 0.30F, 0.08F, 0.08F, 0.4F},
		{0.50F, 0.02F, -0.26F, 0.76F, 0.8F, -0.6F, -0.1F, 0.95F, -0.10F, 0.24F, 0.6F},
	};
	private static final float[][] DIG_SIDE = {
		{0.00F, -0.10F, -0.14F, 0.80F, 0.8F, -0.5F, 0.0F, 1.00F, -0.35F, 0.12F, 0.7F},
		{0.32F, 0.66F, 0.22F, 0.10F, 0.8F, 0.2F, -0.6F, 0.20F, 0.55F, 0.00F, 0.0F},
		{0.42F, 0.40F, 0.06F, 0.70F, 0.8F, -0.3F, -0.2F, 0.70F, 0.15F, 0.08F, 0.5F},
		{0.50F, -0.10F, -0.14F, 0.80F, 0.8F, -0.5F, 0.0F, 1.00F, -0.35F, 0.12F, 0.7F},
	};
	private static final float[][] SCOOP = {
		{0.00F, 0.00F, -0.46F, 0.66F, 0.7F, -0.4F, -0.6F, 1.30F, 0.10F, 0.45F, 0.8F},
		{0.16F, 0.04F, -0.60F, 0.62F, 0.7F, -0.4F, -0.6F, 1.40F, 0.05F, 0.55F, 1.0F},
		{0.36F, 0.26F, -0.18F, 0.56F, 0.8F, -0.4F, -0.6F, 0.80F, 0.35F, 0.18F, 0.2F},
		{0.60F, 0.00F, -0.46F, 0.66F, 0.7F, -0.4F, -0.6F, 1.30F, 0.10F, 0.45F, 0.8F},
	};
	private static final float[][] KNOCK = {
		{0.00F, 0.02F, -0.08F, 0.88F, 0.7F, -0.7F, -0.2F, 0.40F, -0.10F, 0.10F, 0.5F},
		{0.18F, 0.18F, -0.12F, 0.42F, 0.7F, -0.5F, -0.6F, 0.00F, 0.15F, 0.03F, 0.0F},
		{0.36F, 0.02F, -0.08F, 0.88F, 0.7F, -0.7F, -0.2F, 0.40F, -0.10F, 0.10F, 0.5F},
	};
	private static final float REACH_TIME = 0.55F;

	/**
	 * One stroke with the right hand: a recorded one, or a table for want of one.
	 *
	 * @param rate how much faster than recorded it runs
	 * @param strike seconds until the blade has come round from {@code drawn} to {@code out}
	 */
	private record Stroke(MotionClip clip, float[][] rows, float rate, float strike, float drawn, float out) {
		Stroke(String clip, float rate, float strike, float drawn, float out) {
			this(MotionClip.of(clip), null, rate, strike, drawn, out);
		}

		float seconds() {
			return rows == null ? clip.seconds / rate : rows[rows.length - 1][0];
		}
	}

	private static final Stroke CUT_DOWN = new Stroke("chop", 1.7F, 0.28F, -0.4F, 1.1F);
	private static final Stroke CUT_IN = new Stroke("slash", 1.8F, 0.22F, 0.3F, 1.1F);
	private static final Stroke CUT_OUT = new Stroke(MotionClip.of("slash"), SLASH_OUT, 1.0F, 0.0F, 0.0F, 0.0F);
	private static final Stroke STAB = new Stroke("stab", 1.6F, 0.10F, 1.3F, 1.5F);
	private static final Stroke PUNCH = new Stroke("punch", 1.4F, 0.10F, 0.0F, 0.0F);
	private static final Stroke[] COMBO = {CUT_IN, CUT_OUT, CUT_DOWN};
	/** How long the feet stay set for the next stroke. */
	private static final float READY = 1.2F;

	/** Lasting pose of each arm, its share, and what it adds to the torso. */
	private final float[][] held = new float[2][MotionPose.ARM_SIZE];
	private final float[] share = new float[2];
	private final boolean[] onHead = new boolean[2];
	private final float[] wanted = new float[MotionPose.ARM_SIZE];
	private static final int[] TORSO = {MotionPose.HIPS_UP, MotionPose.HIPS_YAW, MotionPose.SPINE_PITCH,
		MotionPose.SPINE_YAW, MotionPose.LOOK_PITCH};
	private final float[] torso = new float[TORSO.length];
	private final float[] torsoWanted = new float[TORSO.length];

	private Stroke stroke;
	/** The last stroke, whose stance the feet keep for a while. */
	private Stroke stanced = CUT_DOWN;
	private float stance;
	private final MotionPose moment = new MotionPose();
	private float strokeTime;
	private int strokeSide = RIGHT;
	private int combo;
	private float sinceStroke = Float.POSITIVE_INFINITY;
	private float reachTime = Float.POSITIVE_INFINITY;
	private int reachSide = RIGHT;
	private final Vector3f reachPoint = new Vector3f();
	private boolean reachHasPoint;
	private float digTime;
	private float digShare;
	private boolean wasSwinging;
	private float lastSwing;

	/** Whether the hands are free, so that the avatar may look around. */
	boolean idle() {
		return stroke == null && reachTime >= REACH_TIME && digShare < 0.01F && share[LEFT] < 0.01F
			&& share[RIGHT] < 0.01F;
	}

	/** Whether the body has to stay turned to where the player looks. */
	boolean aiming(MotionInput in) {
		return stroke != null || sinceStroke < READY || reachTime < REACH_TIME || digShare > 0.01F
			|| in.use[LEFT] != Use.NONE || in.use[RIGHT] != Use.NONE;
	}

	/** Sets the feet apart for hitting, digging and aiming. */
	void stance(MotionPose still, MotionPose scratch) {
		if (stance > 0.01F) {
			float time = stroke == stanced ? strokeTime * stanced.rate : stanced.clip.seconds;
			still.mixLegs(stanced.clip.pose(scratch, time, strokeSide == LEFT), stance);
		}
	}

	private static boolean braced(Use use) {
		return switch (use) {
			case BOW, CROSSBOW_AIM, TRIDENT, SHIELD, SPEAR -> true;
			default -> false;
		};
	}

	/** @param free 0 when the full-body pose already needs the hands, as on a ladder */
	void apply(MotionInput in, HumanoidSolver body, MotionPose p, float free, float run, float walk, boolean falling) {
		java.util.Arrays.fill(torsoWanted, 0.0F);
		for (int side = 0; side < 2; side++) {
			boolean active = free > 0.5F && lasting(in, body, p, side, run);
			share[side] += ((active ? 1.0F : 0.0F) - share[side]) * ease(in.dt, 13.0F);
			if (active) {
				float step = share[side] < 0.15F ? 1.0F : ease(in.dt, 20.0F);
				for (int channel = 0; channel < MotionPose.ARM_SIZE; channel++) {
					held[side][channel] += (wanted[channel] - held[side][channel]) * step;
				}
			}
			if (share[side] > 0.001F) {
				p.anchorsHead[side] = onHead[side];
				blend(p, side, held[side], share[side]);
			}
		}
		for (int index = 0; index < TORSO.length; index++) {
			torso[index] += (torsoWanted[index] - torso[index]) * ease(in.dt, 13.0F);
			p.v[TORSO[index]] += torso[index];
		}
		strokes(in, body, p, free, walk, falling);
		boolean set = stroke != null || sinceStroke < READY || in.mining && in.swinging || braced(in.use[LEFT])
			|| braced(in.use[RIGHT]);
		stance += ((set ? 1.0F : 0.0F) - stance) * ease(in.dt, set ? 25.0F : 6.0F);
	}

	private static void blend(MotionPose p, int side, float[] values, float weight) {
		for (int channel = 0; channel < MotionPose.ARM_SIZE; channel++) {
			int index = arm(side, channel);
			p.v[index] += (values[channel] - p.v[index]) * weight;
		}
	}

	/** Fills {@code wanted} with the pose this arm should keep, or returns false when it is free. */
	private boolean lasting(MotionInput in, HumanoidSolver body, MotionPose p, int side, float run) {
		java.util.Arrays.fill(wanted, 0.0F);
		onHead[side] = false;
		Use use = in.use[side];
		Use other = in.use[1 - side];
		if (use != Use.NONE) {
			using(in, use, side);
			return true;
		}
		if (other == Use.BOW) {
			// The drawing hand moves from the string at the bow to the cheek.
			float draw = smooth(in.useTime / 0.9F);
			face(side, 0.03F + 0.05F * draw, -0.09F, 0.42F - 0.33F * draw);
			elbow(1.0F, 0.15F, -0.4F);
			wanted[MotionPose.GRIP] = 0.75F;
			return true;
		}
		if (other == Use.CROSSBOW_LOAD) {
			float draw = clamp(in.useTime / 1.25F, 0.0F, 1.0F);
			hand(-0.20F, -0.62F + 0.36F * draw, 0.52F - 0.16F * draw);
			elbow(1.0F, 0.0F, -0.4F);
			wanted[MotionPose.GRIP] = 0.9F;
			return true;
		}
		if (other == Use.CROSSBOW_AIM) {
			aim(in, side, 0.78F, 0.02F, -0.34F);
			elbow(0.5F, -1.0F, 0.0F);
			wanted[MotionPose.GRIP] = 0.6F;
			return true;
		}
		if (other == Use.TRIDENT) {
			aim(in, side, 0.72F, 0.0F, 0.10F);
			elbow(0.6F, -0.8F, -0.2F);
			wanted[MotionPose.GRIP] = 0.05F;
			return true;
		}
		if (in.cold > 0.25F) {
			float shiver = (float) Math.sin(in.time * TAU * 8.5F) * 0.012F;
			hand(-0.30F, (side == LEFT ? -0.40F : -0.48F) + shiver, 0.36F);
			elbow(0.7F, -1.0F, 0.2F);
			wanted[MotionPose.GRIP] = 0.3F;
			torsoWanted[0] = -0.035F;
			torsoWanted[2] = 0.24F;
			torsoWanted[3] = shiver * 2.0F;
			torsoWanted[4] = 0.16F;
			return in.speed() < 1.0F && in.tool[side] == Tool.NONE;
		}
		if (in.tool[side] != Tool.NONE) {
			hold(in, p, side, run);
			return true;
		}
		if (in.pushing) {
			// Palms on the wall in front of the shoulders.
			hand(0.02F, 0.05F, 0.70F);
			elbow(0.8F, -0.8F, 0.0F);
			wanted[MotionPose.ANCHOR] = 1.0F;
			wanted[MotionPose.ANCHOR_RIGHT] = (side == LEFT ? -1.0F : 1.0F) * body.joint("rightUpperArm").x;
			wanted[MotionPose.ANCHOR_UP] = body.joint("rightUpperArm").y - 0.22F * body.legLength();
			wanted[MotionPose.ANCHOR_FORWARD] = 0.27F / in.scale;
			wanted[MotionPose.TILT] = -1.6F;
			return true;
		}
		if (in.hasFire && in.speed() < 0.3F) {
			// Palms to the flames, rubbing them from time to time.
			float turn = in.time * TAU / 2.25F;
			float rub = Math.max(0.0F, (float) Math.sin(in.time * TAU / 9.0F));
			hand(0.02F - 0.14F * rub, -0.30F + 0.02F * (float) Math.sin(turn),
				0.60F - 0.10F * rub + 0.05F * rub * (float) Math.sin(turn * 3.0F + side * Math.PI));
			elbow(0.7F, -1.0F, -0.2F);
			wanted[MotionPose.TILT] = -1.1F * (1.0F - rub);
			torsoWanted[2] = 0.13F;
			torsoWanted[4] = 0.20F;
			return true;
		}
		return false;
	}

	private void using(MotionInput in, Use use, int side) {
		float sign = side == LEFT ? -1.0F : 1.0F;
		wanted[MotionPose.GRIP] = 1.0F;
		wanted[MotionPose.AIMED] = use == Use.HORN || use == Use.BRUSH || use == Use.FISH ? 0.0F : 1.0F;
		switch (use) {
			case BOW -> {
				aim(in, side, 0.94F, 0.06F, 0.02F);
				elbow(0.4F, -1.0F, 0.0F);
				torsoWanted[1] = -sign * 0.30F;
				torsoWanted[3] = -sign * 0.45F;
			}
			case CROSSBOW_LOAD -> {
				hand(-0.02F, -0.50F, 0.62F);
				elbow(0.6F, -0.5F, -0.6F);
				wanted[MotionPose.TILT] = 0.5F;
				torsoWanted[2] = 0.22F;
				torsoWanted[4] = 0.25F;
			}
			case CROSSBOW_AIM -> {
				aim(in, side, 0.60F, -0.02F, -0.14F);
				elbow(0.6F, -1.0F, -0.4F);
				torsoWanted[1] = -sign * 0.12F;
				torsoWanted[3] = -sign * 0.18F;
			}
			case TRIDENT -> {
				float draw = smooth(in.useTime / 0.5F);
				hand(0.34F, 0.12F + 0.30F * draw, 0.10F - 0.34F * draw);
				elbow(1.0F, 0.1F, -0.5F);
				torsoWanted[1] = sign * 0.20F * draw;
				torsoWanted[3] = sign * 0.42F * draw;
				torsoWanted[2] = -0.10F * draw;
			}
			case SPEAR -> {
				aim(in, side, 0.55F, -0.30F, 0.10F);
				elbow(0.6F, -0.4F, -1.0F);
				torsoWanted[2] = 0.16F;
				torsoWanted[3] = sign * 0.20F;
			}
			case SHIELD -> {
				aim(in, side, 0.62F, -0.12F, -0.16F);
				elbow(0.8F, -1.0F, 0.0F);
				torsoWanted[0] = -0.06F;
				torsoWanted[2] = 0.12F;
				torsoWanted[3] = -sign * 0.15F;
			}
			case SPYGLASS -> {
				face(side, 0.03F, -0.01F, 0.16F);
				elbow(0.8F, -1.0F, 0.2F);
			}
			case HORN -> {
				face(side, 0.02F, -0.10F, 0.17F);
				elbow(1.0F, -0.2F, 0.2F);
				torsoWanted[2] = -0.10F;
				torsoWanted[4] = -0.30F;
			}
			case EAT -> {
				float bite = (float) Math.sin(in.time * TAU * 2.6F);
				// The hand holds the far end.
				face(side, 0.03F, -0.06F - 0.012F * bite, 0.35F + 0.012F * bite);
				elbow(0.6F, -1.0F, 0.1F);
				torsoWanted[2] = 0.05F;
				torsoWanted[4] = 0.08F + 0.05F * bite;
			}
			case BRUSH -> {
				aim(in, side, 0.80F, -0.05F, 0.16F * (float) Math.sin(in.time * TAU * 1.6F));
				elbow(0.7F, -0.8F, -0.3F);
				wanted[MotionPose.TILT] = 1.8F;
				torsoWanted[2] = 0.18F;
			}
			case FISH -> {
				hand(-0.06F, -0.36F + 0.015F * (float) Math.sin(in.time * 2.0F), 0.56F);
				elbow(0.7F, -0.8F, -0.5F);
				wanted[MotionPose.TILT] = 0.45F;
				torsoWanted[2] = 0.05F;
			}
			case NONE -> {
			}
		}
	}

	private void hold(MotionInput in, MotionPose p, int side, float run) {
		float[] v = p.v;
		wanted[MotionPose.GRIP] = 1.0F;
		if (in.tool[side] == Tool.LIGHT) {
			hand(0.12F, -0.52F, 0.50F + 0.12F * v[arm(side, MotionPose.HAND_FORWARD)]);
			elbow(0.5F, -0.6F, -0.8F);
			wanted[MotionPose.TILT] = 0.15F;
			return;
		}
		// Keeps part of the arm swing of the walk.
		hand(v[arm(side, MotionPose.HAND_OUT)] + 0.03F, -0.06F + 0.86F * v[arm(side, MotionPose.HAND_UP)],
			0.13F + 0.65F * v[arm(side, MotionPose.HAND_FORWARD)]);
		elbow(v[arm(side, MotionPose.ELBOW_OUT)], v[arm(side, MotionPose.ELBOW_UP)],
			v[arm(side, MotionPose.ELBOW_FORWARD)]);
		wanted[MotionPose.TILT] = switch (in.tool[side]) {
			case BLADE, SPEAR, PICKAXE, AXE, SHOVEL -> 0.55F + 0.35F * run;
			default -> 0.2F;
		};
	}

	private void strokes(MotionInput in, HumanoidSolver body, MotionPose p, float free, float walk, boolean falling) {
		boolean started = in.swinging && (!wasSwinging || in.swing < lastSwing - 0.01F);
		wasSwinging = in.swinging;
		lastSwing = in.swing;
		sinceStroke += in.dt;
		int side = in.swingRight ? RIGHT : LEFT;
		boolean digging = in.mining && in.swinging;
		digShare += ((digging ? 1.0F : 0.0F) - digShare) * ease(in.dt, 14.0F);
		if (digging) {
			stroke = null;
			strokeSide = side;
		} else if (started && in.reaching) {
			reachTime = 0.0F;
			reachSide = side;
			reachHasPoint = in.hasAim;
			if (in.hasAim) {
				double dx = in.aimX - in.x;
				double dz = in.aimZ - in.z;
				reachPoint.set((float) in.right(dx, dz), (float) (in.aimY - in.y - in.drawnLower),
					(float) in.forward(dx, dz)).div(in.scale);
			}
		} else if (started) {
			combo = sinceStroke < 1.0F ? (combo + 1) % COMBO.length : 0;
			stroke = switch (in.tool[side]) {
				case SPEAR -> STAB;
				case NONE -> PUNCH;
				case BLADE -> falling ? CUT_DOWN : COMBO[combo];
				default -> combo % 2 == 0 ? CUT_DOWN : CUT_IN;
			};
			stanced = stroke;
			strokeSide = side;
			strokeTime = 0.0F;
			sinceStroke = 0.0F;
		}
		if (digShare > 0.01F) {
			float[][] rows = switch (in.tool[strokeSide]) {
				case PICKAXE -> DIG_DOWN;
				case AXE, BLADE -> DIG_SIDE;
				case SHOVEL -> SCOOP;
				default -> KNOCK;
			};
			digTime += in.dt;
			key(in, p, strokeSide, Postures.sample(rows, digTime % rows[rows.length - 1][0]), digShare * free);
		}
		if (stroke != null) {
			strokeTime += in.dt;
			sinceStroke = 0.0F;
			float end = stroke.seconds();
			float weight = smooth(strokeTime / 0.05F) * (1.0F - smooth((strokeTime - end + 0.20F) / 0.20F));
			if (stroke.rows == null) {
				recorded(in, p, weight * free, walk);
			} else {
				key(in, p, strokeSide, Postures.sample(stroke.rows, strokeTime), weight * free);
			}
			if (strokeTime >= end) {
				stroke = null;
			}
		}
		if (reachTime < REACH_TIME) {
			reachTime += in.dt;
			float weight = smooth(reachTime / 0.14F) * (1.0F - smooth((reachTime - 0.30F) / 0.25F));
			reach(in, body, p, weight * free);
		}
	}

	/** Arms and torso of a recorded stroke; the feet follow in {@link #stance}. */
	private void recorded(MotionInput in, MotionPose p, float weight, float walk) {
		float[] v = moment.v;
		stroke.clip.pose(moment, strokeTime * stroke.rate, strokeSide == LEFT);
		float lower = 0.75F * (float) Math.sin(in.lookPitch);
		for (int side = 0; side < 2; side++) {
			int arm = arm(side, 0);
			if (side != strokeSide) {
				if (share[side] > 0.5F) {
					// The other hand keeps what it holds.
					System.arraycopy(p.v, arm, v, arm, MotionPose.ARM_SIZE);
				}
				continue;
			}
			v[arm + MotionPose.HAND_UP] -= lower * Math.max(0.0F, v[arm + MotionPose.HAND_FORWARD]);
			v[arm + MotionPose.GRIP] = 1.0F;
			v[arm + MotionPose.TILT] = stroke.drawn + (stroke.out - stroke.drawn)
				* smooth((strokeTime - 0.3F * stroke.strike) / (0.7F * stroke.strike));
		}
		System.arraycopy(p.v, MotionPose.LOOK_PITCH, v, MotionPose.LOOK_PITCH, 3);
		// While walking the hips belong to the legs, and the spine makes up for them.
		for (int axis = 0; axis < 3; axis++) {
			float missing = (v[MotionPose.HIPS_PITCH + axis] - p.v[MotionPose.HIPS_PITCH + axis]) * walk;
			v[MotionPose.HIPS_PITCH + axis] -= missing;
			v[MotionPose.SPINE_PITCH + axis] += missing;
			// Hips that stand lower or higher on uneven ground stay there.
			v[MotionPose.HIPS_RIGHT + axis] = p.v[MotionPose.HIPS_RIGHT + axis]
				+ v[MotionPose.HIPS_RIGHT + axis] * (1.0F - walk);
		}
		p.mixAboveLegs(moment, weight);
	}

	private static void key(MotionInput in, MotionPose p, int side, float[] key, float weight) {
		float sign = side == LEFT ? -1.0F : 1.0F;
		float up = key[2] - 0.75F * (float) Math.sin(in.lookPitch) * Math.max(0.0F, key[3]);
		float[] values = new float[MotionPose.ARM_SIZE];
		values[MotionPose.HAND_OUT] = key[1];
		values[MotionPose.HAND_UP] = up;
		values[MotionPose.HAND_FORWARD] = key[3];
		values[MotionPose.ELBOW_OUT] = key[4];
		values[MotionPose.ELBOW_UP] = key[5];
		values[MotionPose.ELBOW_FORWARD] = key[6];
		values[MotionPose.TILT] = key[7];
		values[MotionPose.GRIP] = 1.0F;
		blend(p, side, values, weight);
		p.v[MotionPose.SPINE_YAW] += sign * key[8] * 0.7F * weight;
		p.v[MotionPose.HIPS_YAW] += sign * key[8] * 0.3F * weight;
		p.v[MotionPose.SPINE_PITCH] += key[9] * weight;
		p.v[MotionPose.HIPS_FORWARD] += 0.09F * key[10] * weight;
		p.v[MotionPose.HIPS_UP] -= 0.06F * key[10] * weight;
	}

	private void reach(MotionInput in, HumanoidSolver body, MotionPose p, float weight) {
		float sign = reachSide == LEFT ? -1.0F : 1.0F;
		float[] values = new float[MotionPose.ARM_SIZE];
		values[MotionPose.HAND_OUT] = -0.05F;
		values[MotionPose.HAND_UP] = -0.10F - 0.7F * (float) Math.sin(in.lookPitch);
		values[MotionPose.HAND_FORWARD] = 0.85F;
		values[MotionPose.ELBOW_OUT] = 0.7F;
		values[MotionPose.ELBOW_UP] = -1.0F;
		values[MotionPose.ELBOW_FORWARD] = -0.2F;
		values[MotionPose.GRIP] = in.tool[reachSide] == Tool.NONE ? 0.1F : 1.0F;
		float bend = 0.10F;
		if (reachHasPoint) {
			p.anchorsHead[reachSide] = false;
			values[MotionPose.ANCHOR] = 1.0F;
			values[MotionPose.ANCHOR_RIGHT] = reachPoint.x;
			values[MotionPose.ANCHOR_UP] = reachPoint.y;
			values[MotionPose.ANCHOR_FORWARD] = reachPoint.z;
			// Bend down to low things, stretch up to high ones.
			bend += clamp((body.joint("rightUpperArm").y - reachPoint.y) / body.legLength(), -0.4F, 1.2F) * 0.35F;
		}
		blend(p, reachSide, values, weight);
		p.v[MotionPose.SPINE_PITCH] += bend * weight;
		p.v[MotionPose.SPINE_YAW] -= sign * 0.22F * weight;
		p.v[MotionPose.HIPS_UP] -= Math.max(0.0F, bend - 0.2F) * 0.35F * weight;
	}

	private void hand(float out, float up, float forward) {
		wanted[MotionPose.HAND_OUT] = out;
		wanted[MotionPose.HAND_UP] = up;
		wanted[MotionPose.HAND_FORWARD] = forward;
	}

	private void elbow(float out, float up, float forward) {
		wanted[MotionPose.ELBOW_OUT] = out;
		wanted[MotionPose.ELBOW_UP] = up;
		wanted[MotionPose.ELBOW_FORWARD] = forward;
	}

	/** Puts the hand on the line of sight, moved up and outward by the given shares of the arm. */
	private void aim(MotionInput in, int side, float reach, float up, float out) {
		float sign = side == LEFT ? -1.0F : 1.0F;
		float level = (float) Math.cos(in.lookPitch) * reach;
		hand(sign * (float) Math.sin(in.lookYaw) * level + out, up - (float) Math.sin(in.lookPitch) * reach,
			(float) Math.cos(in.lookYaw) * level);
		wanted[MotionPose.STEADY] = 1.0F;
	}

	/** Puts the hand to the face: outward, up and forward from between the eyes. */
	private void face(int side, float out, float up, float forward) {
		onHead[side] = true;
		hand(0.0F, 0.1F, 0.4F);
		wanted[MotionPose.ANCHOR] = 1.0F;
		wanted[MotionPose.ANCHOR_RIGHT] = (side == LEFT ? -1.0F : 1.0F) * out;
		wanted[MotionPose.ANCHOR_UP] = up;
		wanted[MotionPose.ANCHOR_FORWARD] = forward;
	}
}
