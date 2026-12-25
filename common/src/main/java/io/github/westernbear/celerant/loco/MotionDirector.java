package io.github.westernbear.celerant.loco;

import static io.github.westernbear.celerant.loco.FootPlanter.ease;
import static io.github.westernbear.celerant.loco.FootPlanter.fraction;
import static io.github.westernbear.celerant.loco.FootPlanter.smooth;
import static io.github.westernbear.celerant.loco.HumanoidSolver.clamp;

/**
 * Decides what the avatar is doing, fades between those postures and adds the short reactions: landing, stopping,
 * being hit and looking at whoever is near. Keeps the state of one avatar.
 */
public final class MotionDirector {
	private enum State {
		GROUND,
		AIR,
		TREAD,
		SWIM,
		CRAWL,
		CLIMB,
		GLIDE,
		HOVER,
		SIT,
		SLEEP,
		SPIN,
		DEAD
	}

	private static final float TAU = (float) (Math.PI * 2.0);
	/** Falls in metres that end in a deep landing or a roll; above the height that starts to hurt. */
	private static final float HIGH_FALL = 4.2F;
	/** The roll is recorded at half the speed of a running player. */
	private static final float ROLL_RATE = 1.5F;
	private static final MotionClip IDLE = MotionClip.of("idle");
	private static final MotionClip CROUCH = MotionClip.of("crouch");
	private static final MotionClip PUSH = MotionClip.of("push");
	private static final MotionClip LAND = MotionClip.of("land");
	private static final MotionClip HARD = MotionClip.of("hard");
	private static final MotionClip ROLL = MotionClip.of("roll");
	private static final MotionClip CLIMB = MotionClip.of("ladder");
	private static final MotionClip CRAWL = MotionClip.of("crawl");

	private final float[] weights = new float[State.values().length];
	private final MotionPose result = new MotionPose();
	private final MotionPose posture = new MotionPose();
	private final MotionPose still = new MotionPose();
	private final MotionPose moment = new MotionPose();
	private final FootPlanter feet = new FootPlanter();
	private final HandActions hands = new HandActions();

	private boolean started;
	private double lastX;
	private double lastY;
	private double lastZ;
	private float lastYaw;
	private float turnRate;
	/** Degrees the avatar is turned away from the player's body, to face the way it goes. */
	private float facing;
	private float cruise;
	private float lastSpeed;
	private float surge;
	private float crouch;
	private float push;
	private State state = State.GROUND;
	private float airTime;
	/** Thrown into the air by a blow instead of jumping. */
	private boolean thrown;
	private double peak;
	private float climbCycle;
	private float swimCycle;
	private float crawlCycle;
	private float landing = Float.POSITIVE_INFINITY;
	private float landingDepth;
	private float hard = Float.POSITIVE_INFINITY;
	private float roll = Float.POSITIVE_INFINITY;
	private float stop = Float.POSITIVE_INFINITY;
	private float stopDepth;
	private float calm;
	private float focus;
	private float focusYaw;
	private float focusPitch;

	/** 0 to 1: how much of the pose is a quiet stand, on which breathing and idle presets may play. */
	public float stillness() {
		return weights[State.GROUND.ordinal()] * (1.0F - feet.walk) * (hard < HARD.seconds || roll < ROLL.seconds ? 0.0F
			: 1.0F);
	}

	public MotionPose update(MotionInput in, HumanoidSolver body) {
		in.dt = clamp(in.dt, 0.0F, 0.1F);
		double moved = Math.abs(in.x - lastX) + Math.abs(in.y - lastY) + Math.abs(in.z - lastZ);
		if (!started || moved > 4.0) {
			started = true;
			feet.reset();
			facing = surge = push = 0.0F;
			lastSpeed = in.speed();
			lastYaw = in.bodyYaw;
			lastY = in.y;
			lastX = in.x;
			lastZ = in.z;
			peak = in.y;
			landing = hard = roll = stop = Float.POSITIVE_INFINITY;
		}
		float dt = in.dt;
		State next = choose(in, body);
		float seenYaw = in.bodyYaw;
		float seenLook = in.lookYaw;
		face(in, next);
		if (dt > 0.0F) {
			float rate = (float) Math.toRadians(FootPlanter.turn(in.bodyYaw - lastYaw)) / dt;
			turnRate += (clamp(rate, -8.0F, 8.0F) - turnRate) * ease(dt, 8.0F);
			surge += (clamp((in.speed() - lastSpeed) / dt, -20.0F, 20.0F) - surge) * ease(dt, 8.0F);
		}
		lastSpeed = in.speed();
		change(in, next);
		state = next;

		float total = 0.0F;
		for (int index = 0; index < weights.length; index++) {
			weights[index] += ((index == next.ordinal() ? 1.0F : 0.0F) - weights[index])
				* ease(dt, next == State.AIR || next == State.GROUND ? 20.0F : 12.0F);
			total += weights[index] = weights[index] < 0.002F && index != next.ordinal() ? 0.0F : weights[index];
		}
		if (total <= 0.0F) {
			weights[next.ordinal()] = total = 1.0F;
		}
		crouch += ((in.crouching ? 1.0F : 0.0F) - crouch) * ease(dt, 14.0F);
		push += ((in.pushing ? 1.0F : 0.0F) - push) * ease(dt, 10.0F);
		float speed = in.speed();
		double climbed = in.y - lastY;
		climbCycle = fraction(climbCycle + (float) climbed / (CLIMB.up * body.legLength() * in.scale));
		// A crawl stroke takes 1.15 s, a breaststroke with its glide 1.9 s.
		swimCycle = fraction(swimCycle + dt * clamp(speed / 4.0F, 0.6F, 1.1F)
			/ (next == State.SWIM && !in.underwater ? 1.15F : 1.9F));
		crawlCycle = fraction(crawlCycle + speed * dt / (CRAWL.ahead * body.legLength() * in.scale));

		java.util.Arrays.fill(result.v, 0.0F);
		if (weights[State.GROUND.ordinal()] == 0.0F) {
			feet.reset();
		}
		for (State each : State.values()) {
			float weight = weights[each.ordinal()] / total;
			if (weight > 0.0F) {
				pose(each, in, body, dt);
				result.addScaled(posture, weight);
			}
		}

		react(in, speed, dt);
		boolean handsNeeded = switch (next) {
			case CLIMB, SWIM, CRAWL, GLIDE, SLEEP, SPIN, DEAD -> true;
			case SIT -> in.seat == MotionInput.Seat.BOAT && (!Float.isNaN(in.paddle[0]) || !Float.isNaN(in.paddle[1]));
			default -> roll < ROLL.seconds || hard < 0.6F;
		};
		hands.apply(in, body, result, handsNeeded ? 0.0F : 1.0F, feet.run * weights[State.GROUND.ordinal()],
			feet.walk, next == State.AIR && in.vy < -0.5F);
		watch(in, body, next, speed, dt);
		result.turn((float) Math.toRadians(facing), body);

		lastX = in.x;
		lastY = in.y;
		lastZ = in.z;
		lastYaw = in.bodyYaw;
		in.bodyYaw = seenYaw;
		in.lookYaw = seenLook;
		cruise += (speed - cruise) * ease(dt, speed > cruise ? 6.0F : 5.0F);
		return result;
	}

	/**
	 * Turns the avatar all the way into the direction it goes; the game stops at 50 degrees and would leave it running
	 * crosswise. Aiming and hitting need the body where the player looks, and so does the view from inside.
	 */
	private void face(MotionInput in, State next) {
		boolean upright = next == State.GROUND || next == State.AIR || next == State.TREAD;
		float wanted = 0.0F;
		if (upright && !in.firstPerson && !hands.aiming(in) && in.speed() > 0.6F) {
			wanted = (float) Math.toDegrees(Math.atan2(in.right(in.vx, in.vz), in.forward(in.vx, in.vz)));
			if (Math.abs(wanted) > 100.0F) {
				wanted = FootPlanter.turn(wanted + 180.0F);
			}
			wanted = clamp(wanted, -60.0F, 60.0F);
		}
		facing = switch (next) {
			case SWIM, CRAWL, GLIDE, SLEEP, SPIN, DEAD -> 0.0F;
			default -> facing + (wanted - facing) * ease(in.dt, 11.0F);
		};
		in.bodyYaw += facing;
		in.lookYaw = clamp(in.lookYaw - (float) Math.toRadians(facing), -1.3F, 1.3F);
	}

	private State choose(MotionInput in, HumanoidSolver body) {
		if (in.dead) {
			return State.DEAD;
		}
		if (in.sleeping) {
			return State.SLEEP;
		}
		if (in.spinning) {
			return State.SPIN;
		}
		if (in.seat != MotionInput.Seat.NONE) {
			return State.SIT;
		}
		if (in.gliding) {
			return State.GLIDE;
		}
		if (in.swimming) {
			return State.SWIM;
		}
		if (in.crawling) {
			return State.CRAWL;
		}
		if (in.climbing) {
			return State.CLIMB;
		}
		if (in.hovering) {
			return State.HOVER;
		}
		if (in.grounded) {
			return State.GROUND;
		}
		if (in.inWater && in.waterDepth > 0.55F * body.legLength() * in.scale) {
			return State.TREAD;
		}
		// Walking down stairs leaves the ground for a few ticks at every step; the feet still have it.
		if (state == State.GROUND && in.vy <= 0.05F && airTime < 0.5F && FootPlanter.carried(in)) {
			return State.GROUND;
		}
		return State.AIR;
	}

	private void change(MotionInput in, State next) {
		airTime = in.grounded ? 0.0F : airTime + in.dt;
		if (next == State.AIR) {
			thrown = state == State.AIR ? thrown : in.hurtTime < 0.25F;
			peak = state == State.AIR ? Math.max(peak, in.y) : in.y;
			return;
		}
		if (state == State.AIR && next == State.GROUND) {
			float fall = (float) (peak - in.y);
			if (fall > HIGH_FALL && !in.firstPerson) {
				if (in.speed() > 1.5F) {
					roll = 0.0F;
				} else {
					hard = 0.0F;
				}
			} else if (fall > 0.3F) {
				landing = 0.0F;
				// A runner springs on instead of sitting into the knees.
				landingDepth = clamp(0.30F + 0.30F * fall, 0.0F, 1.0F) * (1.0F - 0.5F * smooth((in.speed() - 1.0F) / 3.0F));
			}
		}
		peak = in.y;
	}

	private void pose(State each, MotionInput in, HumanoidSolver body, float dt) {
		switch (each) {
			case GROUND -> {
				stand(in, body);
				Postures.ground(in, body, feet, still, crouch, turnRate, surge, posture);
				wade(in, body);
			}
			// The foot that was on the ground pushes off, the other one leads.
			case AIR -> {
				Postures.air(in, feet.phase() < 0.5F, posture);
				if (thrown) {
					posture.mix(IDLE.pose(moment, 0.0F, false), 0.75F);
				}
			}
			case TREAD -> Postures.tread(in, body, swimCycle, posture);
			case SWIM -> Postures.swim(in, body, swimCycle, posture);
			case CRAWL -> Postures.crawl(in, body, crawlCycle, posture);
			case CLIMB -> Postures.climb(in, body, climbCycle, clamp(in.vy / 2.0F, -1.0F, 1.0F), posture);
			case GLIDE -> Postures.glide(in, body, turnRate, posture);
			case HOVER -> Postures.hover(in, body, posture);
			case SIT -> Postures.sit(in, body, posture);
			case SLEEP -> Postures.sleep(in, body, posture);
			case SPIN -> Postures.spin(body, posture);
			case DEAD -> Postures.dead(body, posture);
		}
	}

	/** The pose to stand in: at ease, crouched, against a wall, ready to hit, or just down from a height. */
	private void stand(MotionInput in, HumanoidSolver body) {
		still.clear();
		IDLE.add(still, in.time / IDLE.seconds, 1.0F - crouch, false);
		CROUCH.add(still, in.time / CROUCH.seconds, crouch, false);
		if (push > 0.01F) {
			PUSH.pose(moment, 0.0F, false);
			// The wall is at the edge of the player's box and the leaning shoulders need an arm's length up to it.
			float wall = 0.30F / in.scale / body.legLength() - 0.62F;
			moment.v[MotionPose.HIPS_FORWARD] += wall;
			moment.v[MotionPose.leg(0, MotionPose.FOOT_FORWARD)] += wall;
			moment.v[MotionPose.leg(1, MotionPose.FOOT_FORWARD)] += wall;
			still.mix(moment, push);
		}
		hands.stance(still, moment);
		if (hard < HARD.seconds) {
			still.mix(HARD.pose(moment, hard, false), 1.0F - smooth((hard - HARD.seconds + 0.25F) / 0.25F));
		}
	}

	/** Arms out of the water and higher knees while the ground is still under the feet. */
	private void wade(MotionInput in, HumanoidSolver body) {
		float deep = smooth((in.waterDepth / (body.legLength() * in.scale) - 0.35F) / 0.5F);
		if (!in.inWater || deep <= 0.0F) {
			return;
		}
		float sway = (float) Math.cos(feet.phase() * TAU) * feet.walk;
		for (int side = 0; side < 2; side++) {
			int arm = MotionPose.arm(side, 0);
			float own = side == MotionPose.LEFT ? sway : -sway;
			posture.v[arm + MotionPose.HAND_OUT] += (0.62F - posture.v[arm + MotionPose.HAND_OUT]) * deep;
			posture.v[arm + MotionPose.HAND_UP] += (-0.30F - posture.v[arm + MotionPose.HAND_UP]) * deep;
			posture.v[arm + MotionPose.HAND_FORWARD] += (0.22F - 0.18F * own - posture.v[arm + MotionPose.HAND_FORWARD])
				* deep;
			posture.v[arm + MotionPose.ELBOW_UP] -= 0.6F * deep;
			int foot = MotionPose.leg(side, MotionPose.FOOT_UP);
			posture.v[foot] += Math.max(0.0F, posture.v[foot]) * 0.6F * deep;
		}
		posture.v[MotionPose.SPINE_YAW] += 0.10F * sway * deep;
		posture.v[MotionPose.SPINE_PITCH] += 0.06F * deep * feet.walk;
	}

	private void react(MotionInput in, float speed, float dt) {
		float[] v = result.v;
		boolean grounded = state == State.GROUND;
		if (landing < LAND.seconds) {
			landing += dt * (1.0F + 0.8F * smooth((speed - 1.0F) / 3.0F));
			float weight = landingDepth * (1.0F - smooth((landing - 0.30F) / (LAND.seconds - 0.30F)));
			LAND.pose(moment, landing, false).look(v[MotionPose.LOOK_PITCH], v[MotionPose.LOOK_YAW]);
			// The hips already follow the ground; the landing comes on top.
			moment.v[MotionPose.HIPS_UP] += v[MotionPose.HIPS_UP];
			moment.v[MotionPose.HIPS_RIGHT] = v[MotionPose.HIPS_RIGHT];
			moment.v[MotionPose.HIPS_FORWARD] = v[MotionPose.HIPS_FORWARD];
			result.mixAboveLegs(moment, weight);
		}
		if (hard < HARD.seconds) {
			// Walking off cuts the recovery short.
			hard += dt * (speed > 1.0F || !grounded ? 3.0F : 1.0F);
		}
		if (roll < ROLL.seconds) {
			roll += dt * ROLL_RATE;
			float weight = smooth(roll / 0.15F) * (1.0F - smooth((roll - ROLL.seconds + 0.30F) / 0.30F));
			ROLL.pose(moment, roll, false);
			// Past the half, the short way back to upright is the rest of the whole turn.
			float turned = moment.v[MotionPose.ROOT_PITCH];
			moment.v[MotionPose.ROOT_PITCH] = 0.0F;
			result.mix(moment, weight);
			v[MotionPose.ROOT_PITCH] = (turned > Math.PI ? turned - TAU : turned) * weight;
		}
		if (grounded && cruise > 4.4F && speed < 1.2F && stop > 0.5F) {
			stop = 0.0F;
			stopDepth = clamp((cruise - 3.0F) / 2.5F, 0.4F, 1.0F);
		}
		if (stop < 0.46F) {
			stop += dt * (speed > 2.0F ? 4.0F : 1.0F);
			float bump = stopDepth * (stop < 0.10F ? smooth(stop / 0.10F) : 1.0F - smooth((stop - 0.10F) / 0.36F));
			v[MotionPose.HIPS_UP] -= 0.09F * bump;
			v[MotionPose.HIPS_FORWARD] -= 0.07F * bump;
			v[MotionPose.HIPS_PITCH] -= 0.12F * bump;
			v[MotionPose.SPINE_PITCH] -= 0.06F * bump;
			for (int side = 0; side < 2; side++) {
				v[MotionPose.arm(side, MotionPose.HAND_OUT)] += 0.16F * bump;
				v[MotionPose.arm(side, MotionPose.HAND_FORWARD)] += 0.18F * bump;
				v[MotionPose.arm(side, MotionPose.HAND_UP)] += 0.12F * bump;
			}
		}
		if (in.hurtTime < 0.55F && state != State.DEAD && state != State.SLEEP) {
			float bump = in.hurtTime < 0.06F ? smooth(in.hurtTime / 0.06F) : 1.0F - smooth((in.hurtTime - 0.06F) / 0.49F);
			float front = (float) Math.cos(in.hurtYaw);
			float side = (float) Math.sin(in.hurtYaw);
			// Thrown away from the blow, the head last.
			v[MotionPose.HIPS_FORWARD] -= 0.10F * front * bump;
			v[MotionPose.HIPS_RIGHT] -= 0.07F * side * bump;
			v[MotionPose.HIPS_UP] -= 0.07F * bump;
			v[MotionPose.HIPS_PITCH] -= 0.14F * front * bump;
			v[MotionPose.SPINE_PITCH] -= (front > 0.0F ? 0.30F : 0.38F) * front * bump;
			v[MotionPose.SPINE_ROLL] -= 0.34F * side * bump;
			v[MotionPose.LOOK_PITCH] += 0.28F * Math.max(0.0F, front) * bump;
			v[MotionPose.LOOK_ROLL] -= 0.20F * side * bump;
			for (int arm = 0; arm < 2; arm++) {
				v[MotionPose.arm(arm, MotionPose.HAND_FORWARD)] += 0.34F * front * bump;
				v[MotionPose.arm(arm, MotionPose.HAND_OUT)] += 0.20F * bump;
				v[MotionPose.arm(arm, MotionPose.HAND_UP)] += 0.18F * bump;
			}
		}
	}

	/** Turns the face to a nearby creature after a moment of standing still with free hands. */
	private void watch(MotionInput in, HumanoidSolver body, State next, float speed, float dt) {
		boolean free = next == State.GROUND && speed < 0.2F && !in.crouching && hands.idle();
		calm = free ? calm + dt : 0.0F;
		boolean looking = calm > 0.8F && in.hasFocus && !in.firstPerson;
		focus += ((looking ? 1.0F : 0.0F) - focus) * ease(dt, looking ? 5.0F : 9.0F);
		if (looking) {
			double dx = in.focusX - in.x;
			double dz = in.focusZ - in.z;
			double ahead = in.forward(dx, dz);
			double right = in.right(dx, dz);
			double eyes = in.y + body.joint("head").y * in.scale;
			float yaw = clamp((float) Math.atan2(right, ahead), -1.15F, 1.15F);
			float pitch = clamp((float) -Math.atan2(in.focusY - eyes, Math.hypot(ahead, right)), -0.5F, 0.7F);
			float step = focus < 0.05F ? 1.0F : ease(dt, 8.0F);
			focusYaw += (yaw - focusYaw) * step;
			focusPitch += (pitch - focusPitch) * step;
		}
		float[] v = result.v;
		v[MotionPose.LOOK_YAW] += (focusYaw - v[MotionPose.LOOK_YAW]) * focus;
		v[MotionPose.LOOK_PITCH] += (focusPitch - v[MotionPose.LOOK_PITCH]) * focus;
		v[MotionPose.SPINE_YAW] += 0.22F * focusYaw * focus;
	}
}
