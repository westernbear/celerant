package io.github.westernbear.celerant.loco;

import static io.github.westernbear.celerant.loco.HumanoidSolver.clamp;

/**
 * Puts the recorded steps on real ground. A foot that carries weight is fixed to one spot in the world; a free foot
 * follows the recording and lands where the ground will be under it, so feet neither slide nor hang over stairs,
 * slabs and ledges. Standing still, a foot only steps when the body has moved or turned away from it, which also
 * gives the turn on the spot.
 */
final class FootPlanter {
	private static final float MOVING = 0.3F;
	/** Share of the straight leg that a planted foot may ask for before the hips come down to it. */
	private static final float REACH = 0.99F;
	private static final int SAMPLES = 4;
	/** The highest step in metres that is walked up without a jump. */
	private static final double STEP = 0.6;
	/** How high the game lets a player sail over stairs on the way down. */
	private static final double FLIGHT = 2.2;

	private static final class Foot {
		/** Spot on the ground it stands on, or has left. */
		double x;
		double y;
		double z;
		float yaw;
		/** Spot it flies to. */
		double toX;
		double toY;
		double toZ;
		float toYaw;
		/** Where it is over the ground now. */
		double nowX;
		double nowY;
		double nowZ;
		float nowYaw;
		boolean flying;
		/** Flight progress, and its value when the foot joined the recorded step. */
		float progress;
		float joined;
		/** Way from the recorded foot to where the real one was at that moment. */
		double offX;
		double offZ;
		float offYaw;
		/** Way from the recorded landing to one that has ground. */
		double shiftX;
		double shiftZ;
		/** Height of a step on the spot, in leg lengths. */
		float lift;
	}

	private final Foot[] feet = {new Foot(), new Foot()};
	private final Gait gait = new Gait();
	private final MotionPose landing = new MotionPose();
	private boolean started;
	/** Comes down at a run, so the feet go straight on with it. */
	private boolean arriving;
	private boolean moving;
	private float phase;
	private float drop;
	private double smoothY;
	/** Smoothed climbing speed, and the speed of a moment ago. */
	private float climb;
	/** Rise or fall against the way, 0 to 1. */
	private float steep;
	private float fast;
	/** Way of the feet against the body, smoothed: the game changes its speed 20 times a second only. */
	private float goRight;
	private float goAhead;
	/** While braking, one foot is planted ahead of the body. */
	private boolean braking;
	private float brake;
	private int brakeSide;
	private double brakeX;
	private double brakeZ;
	/** World offset towards the block that carries a player who stands on its edge. */
	private double edgeX;
	private double edgeZ;
	/** Results of {@link #place}. */
	private double placeX;
	private double placeZ;
	private float placeYaw;

	/** The recorded step at this moment; keeps its last moment while {@link #walk} fades. */
	final MotionPose walking = new MotionPose();
	/** 0 standing to 1 walking. */
	float walk;
	/** 0 walking to 1 running. */
	float run;

	void reset() {
		started = false;
	}

	/** Moment in the cycle, 0 when the left foot lands. */
	float phase() {
		return phase;
	}

	/** @param still the pose to stand in; its feet are the spots to stand on */
	void update(MotionInput in, HumanoidSolver body, MotionPose still, float crouch) {
		float leg = body.legLength() * in.scale;
		float speed = in.speed();
		if (!started) {
			started = true;
			moving = braking = false;
			drop = climb = brake = walk = goRight = goAhead = 0.0F;
			fast = speed;
			smoothY = in.y;
			edgeX = edgeZ = 0.0;
			arriving = speed > 1.5F;
			if (arriving) {
				// The leg that did not push off lands first.
				phase = phase < 0.5F ? 0.5F : 0.0F;
				walk = 1.0F;
			}
			for (int side = 0; side < 2; side++) {
				home(in, body, still, side, leg);
				land(feet[side], feet[side].toX, feet[side].toY, feet[side].toZ, feet[side].toYaw);
				feet[side].lift = 0.0F;
			}
		}
		fast += (speed - fast) * ease(in.dt, speed > fast ? 6.0F : 5.0F);
		float pace = speed * (float) Math.sqrt(MotionClip.LEG / leg);
		run = smooth((pace - 2.0F) / 1.2F);
		brake(in, speed);
		boolean going = speed > MOVING && !braking;
		// Minecraft climbs a step within one tick and falls from one to the next; the hips follow the slope instead.
		double before = smoothY;
		smoothY += ((going ? slope(in, speed) : in.y) - smoothY) * ease(in.dt, going ? 25.0F : 12.0F);
		smoothY = in.y + clamp((float) (smoothY - in.y), -1.6F, 0.5F * leg);
		if (in.dt > 0.0F) {
			climb += (clamp((float) (smoothY - before) / in.dt, -8.0F, 8.0F) - climb) * ease(in.dt, 12.0F);
		}
		walk += clamp((going ? clamp((speed - 0.1F) / 0.9F, 0.0F, 1.0F) : 0.0F) - walk, -in.dt / 0.22F, in.dt / 0.12F);
		if (going) {
			edgeX -= edgeX * ease(in.dt, 10.0F);
			edgeZ -= edgeZ * ease(in.dt, 10.0F);
			float share = goRight == 0.0F && goAhead == 0.0F ? 1.0F : ease(in.dt, 15.0F);
			goRight += ((float) in.right(in.vx, in.vz) - goRight) * share;
			goAhead += ((float) in.forward(in.vx, in.vz) - goAhead) * share;
			float way = Math.max(0.1F, (float) Math.hypot(goRight, goAhead));
			steep = Math.min(1.0F, Math.abs(climb) / speed);
			gait.choose(goRight / way, goAhead / way, way * (float) Math.sqrt(MotionClip.LEG / leg), crouch, steep);
			stride(in, body, leg, speed);
		} else {
			goRight = goAhead = steep = 0.0F;
			lean(in);
			stand(in, body, still, leg);
		}
	}

	/** Whether a falling player still has the ground: it is a step away, or goes on down step by step. */
	static boolean carried(MotionInput in) {
		double here = in.ground.height(in.x, in.y + 0.1, in.y - FLIGHT, in.z);
		return in.y - here < STEP || stairs(in, in.x, here, in.z);
	}

	private static boolean stairs(MotionInput in, double x, double here, double z) {
		float speed = in.speed();
		if (Double.isNaN(here) || speed < 1.0F) {
			return false;
		}
		double dx = in.vx / speed;
		double dz = in.vz / speed;
		double fallen = in.ground.height(x - dx, here + 1.3, here, z - dz) - here;
		double left = here - in.ground.height(x + dx, here + 0.1, here - 1.3, z + dz);
		// A ledge has only one of the two.
		return fallen + left > 1.2;
	}

	/** Mean height of the way half a metre back and ahead, as far as it can be walked: a ramp over stairs. */
	private static double slope(MotionInput in, float speed) {
		// Where the player will be once the smoothing has caught up.
		double x = in.x + in.vx * 0.04;
		double z = in.z + in.vz * 0.04;
		double here = in.ground.height(x, in.y + STEP, in.y - FLIGHT, z);
		if (!(in.y - here < STEP) && !stairs(in, x, here, z)) {
			return in.y;
		}
		double sum = here;
		for (int way = -1; way <= 1; way += 2) {
			double last = here;
			for (int step = 1; step <= SAMPLES; step++) {
				// Nine samples a ninth of a metre apart cross the edges of stairs one after the other.
				double far = way * step / (2.0 * SAMPLES + 1.0) / speed;
				double next = in.ground.height(x + in.vx * far, last + STEP, last - STEP, z + in.vz * far);
				last = Double.isNaN(next) ? last : next;
				sum += last;
			}
		}
		return sum / (2 * SAMPLES + 1);
	}

	/** Notices that the player has let go of the keys at a run. */
	private void brake(MotionInput in, float speed) {
		boolean slowing = speed < 0.7F * fast && (fast > 2.5F || braking && speed < 1.2F);
		if (slowing && !braking && moving) {
			brake = 0.42F;
			double length = Math.max(1.0E-3, speed);
			brakeX = in.vx / length;
			brakeZ = in.vz / length;
			brakeSide = feet[0].flying ? 0 : feet[1].flying ? 1 : late(in);
		}
		braking = slowing;
		brake = Math.max(0.0F, brake - in.dt);
	}

	/** The foot that lags behind on the way. */
	private int late(MotionInput in) {
		return feet[0].nowX * in.vx + feet[0].nowZ * in.vz <= feet[1].nowX * in.vx + feet[1].nowZ * in.vz ? 0 : 1;
	}

	/** A box can stand with its middle over nothing; a person moves onto the block that carries them. */
	private void lean(MotionInput in) {
		double x = 0.0;
		double z = 0.0;
		if (in.grounded && !carried(in, 0.0, 0.0)) {
			search:
			for (double distance = 0.15; distance < 0.31; distance += 0.07) {
				for (int direction = 0; direction < 8; direction++) {
					x = Math.sin(direction * Math.PI / 4.0) * distance;
					z = Math.cos(direction * Math.PI / 4.0) * distance;
					if (carried(in, x, z)) {
						break search;
					}
				}
				x = z = 0.0;
			}
		}
		edgeX += (x - edgeX) * ease(in.dt, 10.0F);
		edgeZ += (z - edgeZ) * ease(in.dt, 10.0F);
	}

	private static boolean carried(MotionInput in, double x, double z) {
		return !Double.isNaN(in.ground.height(in.x + x, in.y + 0.1, in.y - 0.15, in.z + z));
	}

	private void stride(MotionInput in, HumanoidSolver body, float leg, float speed) {
		float way = gait.travel * leg;
		boolean joining = !moving;
		if (joining) {
			moving = true;
			if (walk < 0.4F) {
				int late = late(in);
				phase = fraction(gait.lands[late] + gait.duty[late]);
			}
		}
		// The steps follow the way that was really covered, whatever the player does with the speed.
		phase = fraction(phase + speed * in.dt / way);
		gait.pose(phase, walking);
		for (int side = 0; side < 2; side++) {
			Foot foot = feet[side];
			if (arriving) {
				place(in, body, walking, side, 0.0F);
				ground(in, body, foot, leg, 0.0F);
				land(foot, foot.toX, foot.toY, foot.toZ, placeYaw);
			}
			float own = gait.own(phase, side);
			float duty = gait.duty[side];
			foot.lift -= foot.lift * ease(in.dt, 25.0F);
			if (own < duty) {
				if (foot.flying) {
					land(foot, foot.nowX, foot.nowY, foot.nowZ, foot.nowYaw);
					double height = in.ground.height(foot.x, foot.y + 0.3F * leg, foot.y - 0.3F * leg, foot.z);
					foot.y = foot.nowY = Double.isNaN(height) ? foot.y : height;
				}
				drag(in, foot, leg);
				continue;
			}
			foot.progress = (own - duty) / (1.0F - duty);
			place(in, body, walking, side, 0.0F);
			if (!foot.flying || joining) {
				foot.flying = true;
				foot.joined = foot.progress;
				foot.y = foot.nowY;
				foot.offX = foot.nowX - placeX;
				foot.offZ = foot.nowZ - placeZ;
				foot.offYaw = turn(foot.nowYaw - placeYaw);
				foot.shiftX = foot.shiftZ = 0.0;
			}
			float share = (foot.progress - foot.joined) / (1.0F - foot.joined);
			float near = smooth(share);
			foot.nowX = placeX + foot.offX * (1.0F - near) + foot.shiftX * near;
			foot.nowZ = placeZ + foot.offZ * (1.0F - near) + foot.shiftZ * near;
			foot.nowYaw = placeYaw + foot.offYaw * (1.0F - near);
			float left = (1.0F - own) * way / speed;
			place(in, body, gait.pose(gait.lands[side], landing), side, left);
			ground(in, body, foot, leg, left);
			foot.shiftX += (foot.toX - placeX - foot.shiftX) * ease(in.dt, 15.0F);
			foot.shiftZ += (foot.toZ - placeZ - foot.shiftZ) * ease(in.dt, 15.0F);
			foot.nowY = level(foot, share, leg);
		}
		arriving = false;
	}

	/** Height of the ground under a flying foot: up a step early and down late, so that the toes clear the edge. */
	private static double level(Foot foot, float share, float leg) {
		double rise = foot.toY - foot.y;
		float early = smooth(rise > 0.0 ? share * 1.6F : (share - 0.2F) / 0.8F) - share;
		return foot.y + rise * share + clamp((float) rise * early, -0.15F * leg, 0.15F * leg)
			+ clamp((float) rise, 0.0F, 0.4F * leg) * 0.25 * Math.sin(Math.PI * share);
	}

	/** Knocked away or turned hard: the foot comes along instead of tearing the leg. */
	private static void drag(MotionInput in, Foot foot, float leg) {
		double dx = foot.x - in.x;
		double dz = foot.z - in.z;
		double reach = Math.hypot(dx, dz);
		if (reach > 0.95F * leg) {
			foot.x = in.x + dx * 0.95F * leg / reach;
			foot.z = in.z + dz * 0.95F * leg / reach;
		}
		foot.nowX = foot.x;
		foot.nowZ = foot.z;
	}

	private void stand(MotionInput in, HumanoidSolver body, MotionPose still, float leg) {
		boolean stopping = moving;
		moving = false;
		Foot farthest = null;
		float worst = 1.0F;
		for (int side = 0; side < 2; side++) {
			Foot foot = feet[side];
			home(in, body, still, side, leg);
			if (!foot.flying) {
				foot.lift -= foot.lift * ease(in.dt, 25.0F);
				drag(in, foot, leg);
				float error = (float) Math.max(Math.hypot(foot.toX - foot.x, foot.toZ - foot.z) / (0.11F * leg),
					Math.max(Math.abs(turn(foot.toYaw - foot.yaw)) / 32.0F, Math.abs(foot.toY - foot.y) / (0.04F * leg)));
				if (error > worst) {
					worst = error;
					farthest = foot;
				}
				continue;
			}
			if (stopping) {
				depart(foot);
			}
			foot.progress += in.dt / (brake > 0.0F ? 0.16F : 0.28F);
			if (foot.progress >= 1.0F) {
				land(foot, foot.toX, foot.toY, foot.toZ, foot.toYaw);
			} else {
				float along = smooth(foot.progress);
				foot.nowX = foot.x + (foot.toX - foot.x) * along;
				foot.nowZ = foot.z + (foot.toZ - foot.z) * along;
				foot.nowY = level(foot, foot.progress, leg);
				foot.nowYaw = foot.yaw + turn(foot.toYaw - foot.yaw) * along;
				float height = clamp(0.25F * (float) Math.hypot(foot.toX - foot.x, foot.toZ - foot.z) / leg, 0.04F, 0.10F);
				foot.lift += (height * (float) Math.sin(Math.PI * foot.progress) - foot.lift) * ease(in.dt, 40.0F);
			}
			// Out of a run the other foot follows before this one is down.
			if (brake <= 0.0F || foot.progress < 0.5F) {
				worst = Float.POSITIVE_INFINITY;
				farthest = null;
			}
		}
		if (farthest != null) {
			depart(farthest);
		}
	}

	private static void depart(Foot foot) {
		foot.flying = true;
		foot.progress = 0.0F;
		foot.x = foot.nowX;
		foot.y = foot.nowY;
		foot.z = foot.nowZ;
		foot.yaw = foot.nowYaw;
	}

	private static void land(Foot foot, double x, double y, double z, float yaw) {
		foot.flying = false;
		foot.x = foot.nowX = x;
		foot.y = foot.nowY = y;
		foot.z = foot.nowZ = z;
		foot.yaw = foot.nowYaw = yaw;
	}

	/** Finds where a foot belongs in the standing pose. */
	private void home(MotionInput in, HumanoidSolver body, MotionPose still, int side, float leg) {
		// What is left of the speed carries the player on for about a tenth of a second.
		place(in, body, still, side, 0.11F);
		placeX += edgeX;
		placeZ += edgeZ;
		if (brake > 0.0F && side == brakeSide) {
			placeX += brakeX * 0.22F * leg;
			placeZ += brakeZ * 0.22F * leg;
		}
		ground(in, body, feet[side], leg, 0.0F);
		feet[side].toYaw = placeYaw;
	}

	/** Finds the ground under the last {@link #place}, or nearer to the body over an edge and inside a wall. */
	private void ground(MotionInput in, HumanoidSolver body, Foot foot, float leg, float lead) {
		double level = smoothY + climb * lead;
		double x = placeX;
		double z = placeZ;
		double height = in.ground.height(x, level + 0.75F * leg, level - 0.7F * leg, z);
		if (Double.isNaN(height)) {
			x = (x + in.x + in.vx * lead + edgeX) * 0.5;
			z = (z + in.z + in.vz * lead + edgeZ) * 0.5;
			height = in.ground.height(x, level + 0.75F * leg, level - 0.7F * leg, z);
		}
		foot.toX = x;
		foot.toZ = z;
		foot.toY = Double.isNaN(height) ? level : height;
		// Downstairs the heel needs room before the step it comes from.
		double yaw = Math.toRadians(placeYaw);
		double heel = 1.4 * body.footLength() * in.scale;
		for (double on = 0.0; climb < -1.0F && on < 0.3; on += 0.06) {
			double toX = x - Math.sin(yaw) * on;
			double toZ = z + Math.cos(yaw) * on;
			double under = in.ground.height(toX, foot.toY + 0.1, foot.toY - 0.1, toZ);
			if (Double.isNaN(under)) {
				break;
			}
			if (Double.isNaN(in.ground.height(toX + Math.sin(yaw) * heel, foot.toY + STEP, foot.toY + 0.1,
				toZ - Math.cos(yaw) * heel))) {
				foot.toX = toX;
				foot.toZ = toZ;
				break;
			}
		}
	}

	/** World position of the ball of a foot in a pose, once the body has moved on for {@code lead} seconds. */
	private void place(MotionInput in, HumanoidSolver body, MotionPose pose, int side, float lead) {
		double yaw = Math.toRadians(in.bodyYaw);
		float sign = side == MotionPose.LEFT ? -1.0F : 1.0F;
		float out = sign * (body.joint("rightFoot").x + pose.v[MotionPose.leg(side, MotionPose.FOOT_OUT)]
			* body.legLength()) * in.scale;
		float front = (body.footLength() - body.joint("rightFoot").z
			+ pose.v[MotionPose.leg(side, MotionPose.FOOT_FORWARD)] * body.legLength()) * in.scale;
		placeX = in.x + in.vx * lead - Math.cos(yaw) * out - Math.sin(yaw) * front;
		placeZ = in.z + in.vz * lead - Math.sin(yaw) * out + Math.cos(yaw) * front;
		placeYaw = in.bodyYaw + sign * (float) Math.toDegrees(pose.v[MotionPose.leg(side, MotionPose.FOOT_YAW)]);
	}

	/** Puts the feet into a pose whose hips are already set, and lowers the hips as far as the feet need it. */
	void write(MotionInput in, HumanoidSolver body, MotionPose pose) {
		float[] v = pose.v;
		float leg = body.legLength() * in.scale;
		float ball = body.footLength() * in.scale;
		float ankle = body.ankleHeight() * in.scale;
		double rootY = in.y + in.drawnLower;
		v[MotionPose.HIPS_RIGHT] += (float) in.right(edgeX, edgeZ) / leg;
		v[MotionPose.HIPS_FORWARD] += (float) in.forward(edgeX, edgeZ) / leg;
		v[MotionPose.HIPS_UP] += (float) (smoothY - rootY) / leg;
		float hipsRight = v[MotionPose.HIPS_RIGHT] * leg;
		float hipsFront = v[MotionPose.HIPS_FORWARD] * leg - body.joint("rightUpperLeg").z * in.scale;
		float hipHeight = body.joint("rightUpperLeg").y * in.scale + v[MotionPose.HIPS_UP] * leg;
		float need = 0.0F;
		for (int side = 0; side < 2; side++) {
			Foot foot = feet[side];
			float sign = side == MotionPose.LEFT ? -1.0F : 1.0F;
			int base = MotionPose.leg(side, 0);
			double right = in.right(foot.nowX - in.x, foot.nowZ - in.z);
			double front = in.forward(foot.nowX - in.x, foot.nowZ - in.z);
			double up = foot.nowY - rootY + (v[base + MotionPose.FOOT_UP] + foot.lift) * leg;
			if (foot.flying) {
				// On steep ground the swing would fold the leg up to the hips.
				double most = Math.max(0.42 * leg, foot.toY - smoothY) + smoothY - rootY;
				up = up > most ? most + 0.3 * (up - most) : up;
			}
			if (foot.flying && !moving) {
				// The heel leaves the ground first in a step on the spot.
				v[base + MotionPose.FOOT_PITCH] -= 5.0F * foot.lift * (1.0F - foot.progress);
			}
			v[base + MotionPose.FOOT_OUT] = (float) (sign * right - body.joint("rightFoot").x * in.scale) / leg;
			v[base + MotionPose.FOOT_UP] = (float) up / leg;
			v[base + MotionPose.FOOT_FORWARD] = (float) (front + body.joint("rightFoot").z * in.scale - ball) / leg;
			v[base + MotionPose.FOOT_YAW] = sign * (float) Math.toRadians(clamp(turn(foot.nowYaw - in.bodyYaw),
				-50.0F, 50.0F));
			// How far the hips must sink for this leg to reach its spot.
			float sin = (float) Math.sin(v[base + MotionPose.FOOT_PITCH]);
			float cos = (float) Math.cos(v[base + MotionPose.FOOT_PITCH]);
			double across = Math.hypot(right - hipsRight - sign * body.joint("rightUpperLeg").x * in.scale,
				front - ankle * sin - ball * cos - hipsFront) / leg;
			double tall = Math.sqrt(Math.max(0.05, REACH * REACH - across * across)) * leg;
			double high = body.joint("rightFoot").y * in.scale - ankle + up + ankle * cos - ball * sin;
			// They start sinking before the foot lands, or the landing would jolt them.
			float weight = foot.flying ? Math.max(1.0F - smooth(foot.progress * 2.5F), smooth(foot.progress * 2.0F - 1.0F))
				: 1.0F;
			need = Math.min(need, (float) (high + tall - hipHeight) * weight);
		}
		// Short legs would sit down on steep stairs; there the lower foot leaves its step early instead.
		float wanted = clamp(need, -(0.42F - 0.27F * steep) * leg, 0.0F);
		drop += (wanted - drop) * ease(in.dt, wanted < drop ? 14.0F : 8.0F);
		v[MotionPose.HIPS_UP] += drop / leg;
	}

	/** Share of the remaining way to go in this frame. */
	static float ease(float dt, float rate) {
		return 1.0F - (float) Math.exp(-rate * dt);
	}

	static float smooth(float value) {
		float t = clamp(value, 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}

	static float fraction(float value) {
		return value - (float) Math.floor(value);
	}

	/** Shortest way round, in degrees. */
	static float turn(float degrees) {
		float wrapped = degrees % 360.0F;
		return wrapped > 180.0F ? wrapped - 360.0F : wrapped < -180.0F ? wrapped + 360.0F : wrapped;
	}
}
