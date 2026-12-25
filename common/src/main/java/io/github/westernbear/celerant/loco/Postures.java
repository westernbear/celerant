package io.github.westernbear.celerant.loco;

import static io.github.westernbear.celerant.loco.FootPlanter.fraction;
import static io.github.westernbear.celerant.loco.FootPlanter.smooth;
import static io.github.westernbear.celerant.loco.HumanoidSolver.clamp;
import static io.github.westernbear.celerant.loco.MotionPose.LEFT;
import static io.github.westernbear.celerant.loco.MotionPose.RIGHT;
import static io.github.westernbear.celerant.loco.MotionPose.arm;
import static io.github.westernbear.celerant.loco.MotionPose.leg;

/**
 * Full-body poses for everything the player can do, each a function of the input and the time only. What a person can
 * do on the ground comes from the recorded {@link MotionClip motions}; swimming, flying and riding, which the
 * recordings do not cover, are set joint by joint.
 */
final class Postures {
	private static final float TAU = (float) (Math.PI * 2.0);
	/** Upward speed at which Minecraft lets a player jump. */
	private static final float JUMP = 8.0F;

	private static final MotionClip JUMPING = MotionClip.of("jump");
	private static final MotionClip LEAPING = MotionClip.of("leap");
	private static final MotionClip FALLING = MotionClip.of("fall");
	private static final MotionClip CRAWLING = MotionClip.of("crawl");
	private static final MotionClip CLIMBING = MotionClip.of("ladder");
	private static final MotionClip ON_CHAIR = MotionClip.of("chair");
	private static final MotionClip ON_FLOOR = MotionClip.of("floor");

	private Postures() {
	}

	/** Standing, walking, running and sneaking over the feet that {@code feet} has placed. */
	static void ground(MotionInput in, HumanoidSolver body, FootPlanter feet, MotionPose still, float crouch,
		float turnRate, float surge, MotionPose p) {
		feet.update(in, body, still, crouch);
		float speed = in.speed();
		p.mix(still, 1.0F);
		p.mix(feet.walking, feet.walk);
		p.look(in.lookPitch, in.lookYaw);
		p.v[MotionPose.LOOK_ROLL] = 0.0F;
		p.v[MotionPose.SPINE_PITCH] += 0.15F * in.lookPitch;
		p.v[MotionPose.SPINE_YAW] += 0.25F * in.lookYaw;
		// Leans into a start and into a bend.
		p.v[MotionPose.HIPS_PITCH] += clamp(surge * 0.008F, -0.10F, 0.14F);
		p.v[MotionPose.SPINE_ROLL] += clamp(turnRate * speed * 0.030F, -0.2F, 0.2F) * feet.run;
		if (speed > 0.0F) {
			// Side steps are recorded upright only.
			float aside = (float) in.right(in.vx, in.vz) / speed;
			p.v[MotionPose.HIPS_UP] -= 0.17F * crouch * aside * aside * feet.walk;
		}
		p.grip(0.25F + 0.35F * feet.run);
		feet.write(in, body, p);
	}

	/** @param mirrored whether the right leg leads the leap */
	static void air(MotionInput in, boolean mirrored, MotionPose p) {
		p.clear();
		// The way up and down follows the real one: take-off, highest point and landing.
		float moment = clamp(0.5F - 0.5F * in.vy / JUMP, 0.0F, 1.0F);
		float leap = 0.35F + 0.65F * smooth((in.speed() - 1.5F) / 2.5F);
		float fall = smooth((-in.vy - JUMP) / 7.0F);
		// The recording ends with both feet ahead for a stop; a player runs on over the first one.
		LEAPING.add(p, 0.78F * moment * LEAPING.seconds, leap * (1.0F - fall), mirrored);
		JUMPING.add(p, moment * JUMPING.seconds, (1.0F - leap) * (1.0F - fall), mirrored);
		FALLING.add(p, 0.0F, fall, mirrored);
		float flutter = in.time * 11.0F;
		for (int side = 0; side < 2; side++) {
			float own = flutter + side * 2.2F;
			p.v[arm(side, MotionPose.HAND_UP)] += 0.05F * fall * (float) Math.sin(own);
			p.v[arm(side, MotionPose.HAND_FORWARD)] += 0.05F * fall * (float) Math.cos(own * 0.8F);
			p.v[leg(side, MotionPose.FOOT_FORWARD)] += 0.05F * fall * (float) Math.sin(own * 0.6F);
		}
		p.look(in.lookPitch, in.lookYaw);
		p.v[MotionPose.LOOK_ROLL] = 0.0F;
		p.v[MotionPose.SPINE_YAW] += 0.25F * in.lookYaw;
		p.grip(0.15F);
	}

	/**
	 * Sets a free leg by its joints, so that it only takes shapes a leg can take: thigh ahead and outward, knee turned
	 * outward, knee bent, toes up against the shin. The hips have to be set before.
	 */
	private static void limb(HumanoidSolver body, MotionPose p, int side, float ahead, float outward, float turned,
		float bent, float toes) {
		float thighOut = (float) Math.sin(outward);
		float thighUp = -(float) (Math.cos(outward) * Math.cos(ahead));
		float thighFront = (float) (Math.cos(outward) * Math.sin(ahead));
		// Front side of the thigh, square to it.
		float kneeOut = (float) Math.sin(turned);
		float kneeUp = (float) (Math.cos(turned) * Math.sin(ahead));
		float kneeFront = (float) (Math.cos(turned) * Math.cos(ahead));
		float along = kneeOut * thighOut + kneeUp * thighUp + kneeFront * thighFront;
		kneeOut -= along * thighOut;
		kneeUp -= along * thighUp;
		kneeFront -= along * thighFront;
		float size = (float) Math.sqrt(kneeOut * kneeOut + kneeUp * kneeUp + kneeFront * kneeFront);
		float cos = (float) Math.cos(bent);
		float sin = (float) Math.sin(bent) / size;
		float shinOut = thighOut * cos - kneeOut * sin;
		float shinUp = thighUp * cos - kneeUp * sin;
		float shinFront = thighFront * cos - kneeFront * sin;
		float pitch = (float) Math.atan2(shinFront, -shinUp) + toes;
		float high = body.ankleHeight() / body.legLength();
		float length = body.footLength() / body.legLength();
		float ballUp = high * (1.0F - (float) Math.cos(pitch)) + length * (float) Math.sin(pitch);
		float ballFront = high * (float) Math.sin(pitch) - length * (1.0F - (float) Math.cos(pitch));
		float[] v = p.v;
		int base = leg(side, 0);
		v[base + MotionPose.FOOT_OUT] = 0.5F * (thighOut + shinOut)
			+ (side == LEFT ? -v[MotionPose.HIPS_RIGHT] : v[MotionPose.HIPS_RIGHT]);
		v[base + MotionPose.FOOT_UP] = 1.0F + 0.5F * (thighUp + shinUp) + ballUp + v[MotionPose.HIPS_UP];
		v[base + MotionPose.FOOT_FORWARD] = 0.5F * (thighFront + shinFront) + ballFront + v[MotionPose.HIPS_FORWARD];
		v[base + MotionPose.KNEE_OUT] = kneeOut;
		v[base + MotionPose.KNEE_UP] = kneeUp;
		v[base + MotionPose.KNEE_FORWARD] = kneeFront;
		v[base + MotionPose.FOOT_PITCH] = pitch;
		v[base + MotionPose.FOOT_YAW] = 0.6F * turned;
		v[base + MotionPose.TOE_BEND] = 0.0F;
	}

	/** Upright in deep water: legs churn and hands scull; with speed the body tips into a breaststroke. */
	static void tread(MotionInput in, HumanoidSolver body, float cycle, MotionPose p) {
		p.reset();
		breaststroke(body, cycle, p);
		p.v[MotionPose.ROOT_PITCH] = 1.05F;
		p.look(-0.95F + 0.5F * in.lookPitch, in.lookYaw * 0.6F);
		MotionPose still = new MotionPose().reset();
		float beat = in.time * TAU / 1.3F;
		still.v[MotionPose.HIPS_UP] = 0.03F * (float) Math.sin(beat);
		still.v[MotionPose.SPINE_PITCH] = 0.10F;
		still.look(in.lookPitch, in.lookYaw);
		for (int side = 0; side < 2; side++) {
			// Each lower leg goes round from the knee, one after the other.
			float own = beat + side * (float) Math.PI;
			float cos = (float) Math.cos(own);
			float sin = (float) Math.sin(own);
			limb(body, still, side, 0.72F + 0.22F * sin, 0.40F + 0.12F * cos, 0.45F + 0.30F * cos, 1.15F + 0.50F * cos,
				-0.35F - 0.35F * sin);
			still.arm(side, 0.62F + 0.12F * (float) Math.cos(beat), -0.34F + 0.05F * (float) Math.sin(beat * 2.0F),
				0.38F + 0.14F * (float) Math.sin(beat), 0.7F, -0.7F, -0.4F);
		}
		still.grip(0.08F);
		p.mix(still, 1.0F - clamp((in.speed() - 0.5F) / 1.6F, 0.0F, 1.0F));
	}

	/** Stretched out in the water; the game has already laid the body along the view. */
	static void swim(MotionInput in, HumanoidSolver body, float cycle, MotionPose p) {
		p.reset();
		if (in.underwater) {
			breaststroke(body, cycle, p);
			p.look(-0.75F, 0.0F);
			return;
		}
		// Front crawl.
		float turn = cycle * TAU;
		float roll = (float) Math.sin(turn);
		p.v[MotionPose.SPINE_YAW] = -0.35F * roll;
		p.v[MotionPose.HIPS_YAW] = -0.12F * roll;
		p.look(-0.85F, 0.30F * roll);
		for (int side = 0; side < 2; side++) {
			float own = turn + side * (float) Math.PI;
			float sin = (float) Math.sin(own);
			float recover = Math.max(0.0F, -sin);
			p.arm(side, 0.14F + 0.32F * recover, 0.90F * (float) Math.cos(own), sin > 0.0F ? 0.62F * sin : 0.30F * sin,
				1.0F, 0.2F, -1.6F * recover);
			// Three kicks to a stroke: the thigh drives the leg down and the bent knee whips after it.
			float kick = turn * 3.0F + side * (float) Math.PI;
			float drive = (float) Math.cos(kick);
			limb(body, p, side, 0.06F + 0.20F * (float) Math.sin(kick), 0.03F, 0.0F, 0.12F + 0.32F * Math.max(0.0F, drive),
				-1.15F + 0.15F * drive);
		}
		p.grip(0.08F);
	}

	/** Time, hand out, up, forward, then the leg: thigh ahead, outward, knee turned, bent, toes. */
	private static final float[][] BREASTSTROKE = {
		{0.00F, 0.05F, 0.97F, 0.06F, 0.02F, 0.03F, 0.00F, 0.05F, -1.20F},
		{0.18F, 0.60F, 0.66F, 0.24F, 0.04F, 0.04F, 0.00F, 0.12F, -1.20F},
		{0.32F, 0.42F, 0.10F, 0.44F, 0.35F, 0.18F, 0.20F, 1.20F, -0.70F},
		{0.45F, 0.02F, 0.22F, 0.40F, 0.85F, 0.40F, 0.60F, 2.05F, 0.20F},
		{0.56F, 0.00F, 0.70F, 0.22F, 0.45F, 0.52F, 0.60F, 0.90F, 0.20F},
		{0.68F, 0.02F, 0.95F, 0.10F, 0.04F, 0.18F, 0.20F, 0.10F, -0.90F},
		{0.80F, 0.05F, 0.97F, 0.06F, 0.02F, 0.03F, 0.00F, 0.05F, -1.20F},
		{1.00F, 0.05F, 0.97F, 0.06F, 0.02F, 0.03F, 0.00F, 0.05F, -1.20F},
	};

	private static void breaststroke(HumanoidSolver body, float cycle, MotionPose p) {
		float[] key = sample(BREASTSTROKE, fraction(cycle));
		// A stretched body still gives with the water.
		float wave = (float) Math.sin(cycle * TAU);
		p.arms(key[1], key[2], key[3], 1.0F, 0.0F, 0.1F);
		p.v[MotionPose.SPINE_PITCH] = -0.22F * (1.0F - clamp((key[2] - 0.1F) / 0.9F, 0.0F, 1.0F)) + 0.05F * wave;
		p.v[MotionPose.HIPS_PITCH] = -0.05F * wave;
		for (int side = 0; side < 2; side++) {
			limb(body, p, side, key[4] + 0.07F * wave, key[5], key[6], key[7] + 0.05F + 0.05F * wave, key[8]);
		}
		p.grip(0.05F);
	}

	/** On hands and knees through a low gap; the game has laid the body down, its axis 0.3 m over the floor. */
	static void crawl(MotionInput in, HumanoidSolver body, float cycle, MotionPose p) {
		CRAWLING.pose(p, cycle, false);
		float leg = body.legLength();
		float middle = 1.0F / in.scale;
		float floor = 0.30F / in.scale;
		p.v[MotionPose.HIPS_UP] += (middle - body.joint("hips").y) / leg;
		p.v[MotionPose.HIPS_FORWARD] += (floor + body.joint("hips").z) / leg;
		for (int side = 0; side < 2; side++) {
			p.v[leg(side, MotionPose.FOOT_UP)] += (middle - body.joint("rightFoot").y + body.ankleHeight()) / leg;
			p.v[leg(side, MotionPose.FOOT_FORWARD)] += (floor + body.joint("rightFoot").z - body.footLength()) / leg;
		}
		p.grip(0.1F);
	}

	/** Leg lengths between the hips and the rungs in the recorded climb. */
	private static final float CLIMBING_DISTANCE = 0.55F;

	/** Hands and feet take turns on the rungs; one {@code cycle} moves each of them once. */
	static void climb(MotionInput in, HumanoidSolver body, float cycle, float moving, MotionPose p) {
		CLIMBING.pose(p, cycle, false);
		boolean wall = !Float.isNaN(in.wallYaw);
		float back = (wall ? 0.29F : 0.24F) / in.scale / body.legLength() - CLIMBING_DISTANCE;
		p.v[MotionPose.HIPS_FORWARD] += back;
		var shoulder = body.joint("rightUpperArm");
		float torso = shoulder.y - body.joint("hips").y;
		float lean = p.v[MotionPose.HIPS_PITCH] + 0.6F * p.v[MotionPose.SPINE_PITCH];
		float shoulders = p.v[MotionPose.HIPS_FORWARD] * body.legLength() - shoulder.z
			+ torso * (float) Math.sin(lean);
		float rung = ((wall ? 0.34F : 0.27F) / in.scale - shoulders) / body.armLength();
		// Short arms bring the body closer.
		float closer = clamp((rung - 0.72F) * body.armLength(), 0.0F, 0.2F * body.legLength());
		p.v[MotionPose.HIPS_FORWARD] += 0.4F * closer / body.legLength();
		p.v[MotionPose.HIPS_PITCH] += 0.6F * closer / torso;
		rung = clamp(rung - closer / body.armLength(), 0.3F, 0.9F);
		for (int side = 0; side < 2; side++) {
			p.v[leg(side, MotionPose.FOOT_FORWARD)] += back;
			// The hands close around rungs as far away as those under the feet, whatever the arms measure.
			int hand = arm(side, MotionPose.HAND_FORWARD);
			p.v[hand] = rung + 0.5F * (p.v[hand] - 0.65F);
			int up = arm(side, MotionPose.HAND_UP);
			p.v[up] = Math.min(p.v[up], (float) Math.sqrt(Math.max(0.0F, 0.92F - p.v[hand] * p.v[hand])));
			p.v[arm(side, MotionPose.STEADY)] = 1.0F;
		}
		if (wall) {
			p.v[MotionPose.ROOT_YAW] = (float) Math.toRadians(FootPlanter.turn(in.wallYaw - in.bodyYaw));
		}
		p.look(clamp(in.lookPitch, -0.7F, 0.6F) - 0.12F * moving,
			clamp(in.lookYaw - p.v[MotionPose.ROOT_YAW], -1.0F, 1.0F));
		p.v[MotionPose.LOOK_ROLL] = 0.0F;
		p.grip(0.8F);
	}

	/** Behind spread wings; the game has already laid the body along the flight. */
	static void glide(MotionInput in, HumanoidSolver body, float turnRate, MotionPose p) {
		p.reset();
		float sway = (float) Math.sin(in.time * TAU / 2.6F);
		float bank = clamp(turnRate * 0.35F, -0.45F, 0.45F);
		p.v[MotionPose.ROOT_YAW] = bank;
		p.v[MotionPose.SPINE_PITCH] = -0.16F;
		p.look(-0.80F, 0.0F);
		p.arms(0.80F, 0.02F + 0.02F * sway, -0.22F, 0.2F, -0.6F, -1.0F);
		p.v[arm(LEFT, MotionPose.HAND_UP)] += 0.3F * bank;
		p.v[arm(RIGHT, MotionPose.HAND_UP)] -= 0.3F * bank;
		p.grip(0.1F);
		limb(body, p, LEFT, 0.02F + 0.03F * sway, 0.04F, 0.0F, 0.42F + 0.06F * sway, -1.05F);
		limb(body, p, RIGHT, -0.06F - 0.03F * sway, 0.05F, 0.0F, 0.14F - 0.05F * sway, -1.15F);
	}

	/** Floating in creative flight. */
	static void hover(MotionInput in, HumanoidSolver body, MotionPose p) {
		p.reset();
		float ahead = (float) in.forward(in.vx, in.vz);
		float side = (float) in.right(in.vx, in.vz);
		float lean = clamp(ahead / 11.0F, -0.5F, 1.0F);
		float bob = (float) Math.sin(in.time * TAU / 3.0F);
		p.v[MotionPose.HIPS_UP] = 0.03F * bob;
		p.v[MotionPose.ROOT_PITCH] = 0.60F * lean;
		p.v[MotionPose.ROOT_ROLL] = clamp(side / 11.0F, -1.0F, 1.0F) * 0.25F;
		p.v[MotionPose.SPINE_PITCH] = 0.05F - 0.12F * lean;
		p.look(in.lookPitch - 0.45F * lean, in.lookYaw);
		float trail = Math.max(0.0F, lean);
		p.arms(0.36F, -0.80F + 0.03F * bob, 0.16F - 0.50F * trail, 0.6F, -0.2F, -1.0F);
		limb(body, p, LEFT, 0.42F - 0.36F * trail, 0.05F, 0.05F, 0.95F - 0.40F * trail + 0.05F * bob, -0.75F);
		limb(body, p, RIGHT, 0.06F - 0.10F * trail, 0.05F, 0.05F, 0.24F - 0.05F * bob, -0.85F);
	}

	static void sit(MotionInput in, HumanoidSolver body, MotionPose p) {
		float legLength = body.legLength();
		// Hip joints lie a hand's width over the seat.
		float drop = ((in.seatHeight + 0.09F) / in.scale - body.joint("rightUpperLeg").y) / legLength;
		if (in.seat == MotionInput.Seat.SADDLE) {
			p.reset();
			float speed = clamp(in.seatSpeed / 8.0F, 0.0F, 1.0F);
			float beat = (float) Math.sin(in.time * TAU * 2.2F);
			p.v[MotionPose.HIPS_UP] = drop + 0.035F * speed * Math.abs(beat);
			p.v[MotionPose.HIPS_PITCH] = 0.05F + 0.16F * speed;
			p.v[MotionPose.SPINE_PITCH] = 0.04F + 0.12F * speed - 0.04F * speed * beat;
			for (int side = 0; side < 2; side++) {
				limb(body, p, side, 0.95F, 0.48F, 0.35F, 1.20F, 0.25F);
			}
			// Both hands on the reins.
			p.arms(-0.16F, -0.50F, 0.55F + 0.03F * speed * beat, 0.7F, -0.8F, -0.5F);
			p.grip(0.9F);
		} else {
			boolean boat = in.seat == MotionInput.Seat.BOAT;
			(boat ? ON_FLOOR : ON_CHAIR).pose(p, 0.0F, false);
			float lifted = drop - p.v[MotionPose.HIPS_UP];
			p.v[MotionPose.HIPS_UP] = drop;
			for (int side = 0; side < 2; side++) {
				p.v[leg(side, MotionPose.FOOT_UP)] += lifted;
				if (boat) {
					row(in, p, side);
				}
			}
		}
		p.look(in.lookPitch, in.lookYaw);
		p.v[MotionPose.LOOK_ROLL] = 0.0F;
		p.v[MotionPose.SPINE_YAW] += 0.25F * in.lookYaw;
	}

	private static void row(MotionInput in, MotionPose p, int side) {
		boolean rowing = !Float.isNaN(in.paddle[side]);
		float turn = rowing ? in.paddle[side] : 0.0F;
		float pull = rowing ? (float) Math.cos(turn) : 0.0F;
		p.arm(side, 0.16F, -0.30F + 0.12F * (float) Math.sin(turn), 0.62F + 0.22F * pull, 0.8F, -0.7F, -0.6F);
		p.v[arm(side, MotionPose.GRIP)] = 1.0F;
		p.v[MotionPose.SPINE_PITCH] += 0.10F * pull;
		p.v[MotionPose.HIPS_PITCH] += 0.04F * pull;
	}

	static void sleep(MotionInput in, HumanoidSolver body, MotionPose p) {
		p.reset();
		float breath = (float) Math.sin(in.time * TAU / 4.2F);
		p.v[MotionPose.HIPS_FORWARD] = 0.02F;
		p.v[MotionPose.SPINE_PITCH] = 0.03F + 0.012F * breath;
		p.look(0.12F, 0.0F);
		p.v[MotionPose.LOOK_ROLL] = 0.14F;
		limb(body, p, LEFT, 0.22F, 0.22F, 0.55F, 0.55F, -0.45F);
		limb(body, p, RIGHT, 0.04F, 0.06F, 0.20F, 0.08F, -0.50F);
		p.arm(LEFT, 0.34F, -0.80F, 0.04F, 1.0F, 0.0F, 0.0F);
		p.arm(RIGHT, -0.24F, -0.52F, 0.30F + 0.015F * breath, 1.0F, -0.3F, 0.1F);
		p.v[arm(RIGHT, MotionPose.GRIP)] = 0.1F;
	}

	/** Arrow-straight behind a riptide trident. */
	static void spin(HumanoidSolver body, MotionPose p) {
		p.reset();
		p.look(-0.5F, 0.0F);
		p.arms(-0.08F, 0.98F, 0.10F, 1.0F, 0.0F, 0.0F);
		p.grip(0.9F);
		limb(body, p, LEFT, 0.03F, -0.02F, 0.0F, 0.10F, -1.2F);
		limb(body, p, RIGHT, -0.03F, -0.02F, 0.0F, 0.03F, -1.2F);
	}

	/** Limp; the game tips the body over. */
	static void dead(HumanoidSolver body, MotionPose p) {
		p.reset();
		p.v[MotionPose.HIPS_UP] = -0.10F;
		p.v[MotionPose.SPINE_PITCH] = 0.30F;
		p.v[MotionPose.HIPS_PITCH] = 0.12F;
		p.look(0.65F, 0.2F);
		limb(body, p, LEFT, 0.40F, 0.06F, 0.15F, 0.62F, -0.5F);
		limb(body, p, RIGHT, -0.05F, 0.08F, 0.20F, 0.40F, -0.7F);
		p.arms(0.28F, -0.70F, 0.36F, 0.6F, 0.0F, -0.8F);
	}

	/** Reads a table of {time, values...} rows with eased steps between the rows. */
	static float[] sample(float[][] rows, float time) {
		int next = 0;
		while (next < rows.length && rows[next][0] <= time) {
			next++;
		}
		float[] before = rows[Math.max(0, next - 1)];
		float[] after = rows[Math.min(rows.length - 1, next)];
		float span = after[0] - before[0];
		float share = span <= 0.0F ? 0.0F : smooth((time - before[0]) / span);
		float[] out = new float[before.length];
		for (int index = 0; index < before.length; index++) {
			out[index] = before[index] + (after[index] - before[index]) * share;
		}
		return out;
	}
}
