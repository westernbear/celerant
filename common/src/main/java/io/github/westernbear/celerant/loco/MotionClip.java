package io.github.westernbear.celerant.loco;

import static io.github.westernbear.celerant.loco.HumanoidSolver.clamp;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/**
 * One recorded motion in the units of {@link MotionPose}: a loop such as a walk, a single action or one still pose.
 * The takes were generated with NVIDIA Kimodo and reduced to these channels by {@code scripts/motion/bake.py}.
 */
final class MotionClip {
	/** Leg length of the recorded body in metres; the speeds of the takes belong to this size. */
	static final float LEG = 0.8555F;

	private static final int BODY = 15;
	private static final int ARM = 6;
	private static final int CHANNELS = BODY + 2 * ARM + 2 * MotionPose.LEG_SIZE;
	private static final float UNIT = 1.0F / 4096.0F;
	private static final Map<String, MotionClip> ALL = load();

	final float seconds;
	/** Way of the body during one loop in leg lengths. */
	final float right;
	final float up;
	final float ahead;
	/** Moment of the loop at which each foot lands, and the share of the loop it then stays on the ground. */
	final float[] lands = new float[2];
	final float[] duty = new float[2];
	private final boolean loop;
	private final int frames;
	private final float[] data;

	private MotionClip(DataInputStream in) throws IOException {
		loop = in.readBoolean();
		seconds = in.readFloat();
		right = in.readFloat();
		up = in.readFloat();
		ahead = -in.readFloat();
		for (int side = 0; side < 2; side++) {
			lands[side] = in.readFloat();
			duty[side] = in.readFloat();
		}
		frames = in.readUnsignedShort();
		data = new float[frames * CHANNELS];
		for (int index = 0; index < data.length; index++) {
			data[index] = in.readShort() * UNIT;
		}
	}

	private static Map<String, MotionClip> load() {
		try (InputStream file = MotionClip.class.getResourceAsStream("/assets/celerant/motion/clips.bin")) {
			if (file == null) {
				throw new IOException("clips.bin is missing");
			}
			DataInputStream in = new DataInputStream(new BufferedInputStream(file));
			int count = in.readUnsignedShort();
			if (in.readUnsignedShort() != CHANNELS) {
				throw new IOException("clips.bin has another layout");
			}
			Map<String, MotionClip> clips = new HashMap<>();
			for (int index = 0; index < count; index++) {
				clips.put(in.readUTF(), new MotionClip(in));
			}
			return clips;
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	static MotionClip of(String name) {
		MotionClip clip = ALL.get(name);
		if (clip == null) {
			throw new IllegalArgumentException("No motion called " + name);
		}
		return clip;
	}

	/** Speed of the recorded body in metres per second. */
	float speed() {
		return (float) Math.hypot(right, ahead) * LEG / seconds;
	}

	/** Replaces a whole pose; see {@link #add}. */
	MotionPose pose(MotionPose pose, float at, boolean mirrored) {
		pose.clear();
		add(pose, at, 1.0F, mirrored);
		return pose;
	}

	/**
	 * Adds a share of this motion to a pose. {@code at} is the share of the loop, or seconds in a single action. A
	 * mirrored motion swaps left and right.
	 */
	void add(MotionPose pose, float at, float weight, boolean mirrored) {
		float frame = loop ? FootPlanter.fraction(at) * frames
			: seconds <= 0.0F ? 0.0F : clamp(at / seconds, 0.0F, 1.0F) * (frames - 1);
		int first = Math.min((int) frame, frames - 1);
		int second = loop ? (first + 1) % frames : Math.min(first + 1, frames - 1);
		float later = (frame - first) * weight;
		float now = weight - later;
		int from = first * CHANNELS;
		int to = second * CHANNELS;
		for (int channel = 0; channel < BODY; channel++) {
			float value = data[from + channel] * now + data[to + channel] * later;
			pose.v[channel] += mirrored && MotionPose.sideways(channel) ? -value : value;
		}
		from += BODY;
		to += BODY;
		for (int limb = 0; limb < 4; limb++) {
			int side = mirrored ? 1 - limb % 2 : limb % 2;
			int size = limb < 2 ? ARM : MotionPose.LEG_SIZE;
			int target = limb < 2 ? MotionPose.arm(side, 0) : MotionPose.leg(side, 0);
			for (int channel = 0; channel < size; channel++) {
				pose.v[target + channel] += data[from + channel] * now + data[to + channel] * later;
			}
			from += size;
			to += size;
		}
	}
}
