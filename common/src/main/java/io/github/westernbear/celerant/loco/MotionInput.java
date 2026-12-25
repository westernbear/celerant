package io.github.westernbear.celerant.loco;

/**
 * What the player and the world around them do in this frame. Plain numbers without game classes, refilled every
 * frame. Positions are world metres, speeds metres per second, angles radians unless noted.
 */
public final class MotionInput {
	/** Height of the ground under a world position, or NaN when there is none between {@code top} and {@code bottom}. */
	public interface Ground {
		double height(double x, double top, double bottom, double z);
	}

	public enum Seat {
		NONE,
		/** Legs forward: minecart, raft. */
		CHAIR,
		/** Legs around: horse, pig, camel. */
		SADDLE,
		BOAT
	}

	public enum Use {
		NONE,
		BOW,
		CROSSBOW_LOAD,
		CROSSBOW_AIM,
		TRIDENT,
		SHIELD,
		SPYGLASS,
		HORN,
		EAT,
		BRUSH,
		SPEAR,
		FISH
	}

	public enum Tool {
		NONE,
		ITEM,
		/** Held up so that it can be seen: lanterns, torches, maps. */
		LIGHT,
		BLADE,
		SPEAR,
		PICKAXE,
		AXE,
		SHOVEL
	}

	public float dt;
	public float time;
	public Ground ground;
	public boolean firstPerson;

	/** World metres for one unit of the model. */
	public float scale = 1.0F;
	public double x;
	public double y;
	public double z;
	/** Offset between the entity and where the avatar is drawn. */
	public float drawnLower;
	/** Minecraft degrees: 0 looks to +z and grows clockwise. */
	public float bodyYaw;
	/** Relative to the body. */
	public float lookYaw;
	public float lookPitch;
	public float vx;
	public float vy;
	public float vz;

	public boolean grounded;
	public boolean crouching;
	public boolean inWater;
	public boolean underwater;
	public float waterDepth;
	public boolean swimming;
	public boolean crawling;
	public boolean gliding;
	public boolean hovering;
	public boolean sleeping;
	public boolean spinning;
	public boolean dead;
	public boolean climbing;
	/** Minecraft degrees towards the climbed wall, or NaN. */
	public float wallYaw = Float.NaN;
	/** The player walks against a wall. */
	public boolean pushing;

	public Seat seat = Seat.NONE;
	public float seatHeight;
	public float seatSpeed;
	/** Phase of each paddle, left then right, or NaN while it rests. */
	public final float[] paddle = {Float.NaN, Float.NaN};

	/** Left hand, then right hand. */
	public final Tool[] tool = {Tool.NONE, Tool.NONE};
	public final Use[] use = {Use.NONE, Use.NONE};
	public boolean mainRight = true;
	/** Seconds the item has been in use. */
	public float useTime;

	/** Vanilla swing progress, 0 to 1. */
	public boolean swinging;
	public float swing;
	public boolean swingRight = true;
	/** The swing came from using something instead of hitting it. */
	public boolean reaching;
	public boolean mining;
	/** What the crosshair rests on. */
	public boolean hasAim;
	public double aimX;
	public double aimY;
	public double aimZ;

	/** Seconds since the last hit, or infinity. */
	public float hurtTime = Float.POSITIVE_INFINITY;
	/** Direction the hit came from: 0 front, positive right. */
	public float hurtYaw;
	/** 0 to 1. */
	public float cold;

	public boolean hasFire;
	/** An entity worth looking at. */
	public boolean hasFocus;
	public double focusX;
	public double focusY;
	public double focusZ;

	float speed() {
		return (float) Math.hypot(vx, vz);
	}

	/** World offset to the right of the body. */
	double right(double dx, double dz) {
		double yaw = Math.toRadians(bodyYaw);
		return -dx * Math.cos(yaw) - dz * Math.sin(yaw);
	}

	/** World offset ahead of the body. */
	double forward(double dx, double dz) {
		double yaw = Math.toRadians(bodyYaw);
		return -dx * Math.sin(yaw) + dz * Math.cos(yaw);
	}
}
