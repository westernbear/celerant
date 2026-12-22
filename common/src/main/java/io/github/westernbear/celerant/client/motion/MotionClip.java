package io.github.westernbear.celerant.client.motion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Warudo-style motion recorder/player clip: timestamped per-bone normalized
 * rotation deltas sampled and blended with normalized lerp.
 */
public final class MotionClip {
	public static final class Frame {
		private final float time;
		private final Map<String, float[]> rotations;

		public Frame(float time, Map<String, float[]> rotations) {
			this.time = time;
			this.rotations = copyRotations(rotations);
		}

		public float time() {
			return time;
		}

		public Map<String, float[]> rotations() {
			return rotations;
		}
	}

	private final String name;
	private final List<Frame> frames;
	private final float duration;

	private MotionClip(String name, List<Frame> frames) {
		this.name = name;
		this.frames = List.copyOf(frames);
		this.duration = this.frames.isEmpty() ? 0.0F : this.frames.getLast().time();
	}

	public static MotionClip of(String name, List<Frame> input) {
		List<Frame> frames = new ArrayList<>();
		if (input != null) {
			for (Frame frame : input) {
				if (frame == null || !Float.isFinite(frame.time()) || frame.time() < 0.0F
					|| frame.rotations().isEmpty()) {
					continue;
				}
				frames.add(new Frame(frame.time(), frame.rotations()));
			}
		}
		frames.sort(Comparator.comparingDouble(Frame::time));
		return new MotionClip(name == null ? "" : name, frames);
	}

	public String name() {
		return name;
	}

	public float duration() {
		return duration;
	}

	public List<Frame> frames() {
		return frames;
	}

	public Map<String, float[]> sample(float timeSeconds) {
		if (frames.isEmpty() || !Float.isFinite(timeSeconds)) {
			return Map.of();
		}
		if (timeSeconds <= frames.getFirst().time()) {
			return frames.getFirst().rotations();
		}
		if (timeSeconds >= frames.getLast().time()) {
			return frames.getLast().rotations();
		}
		int low = 0;
		int high = frames.size() - 1;
		while (low + 1 < high) {
			int mid = (low + high) >>> 1;
			if (frames.get(mid).time() <= timeSeconds) {
				low = mid;
			} else {
				high = mid;
			}
		}
		Frame a = frames.get(low);
		Frame b = frames.get(high);
		float span = b.time() - a.time();
		float t = span <= 1.0E-6F ? 0.0F : (timeSeconds - a.time()) / span;
		Set<String> bones = new LinkedHashSet<>(a.rotations().keySet());
		bones.addAll(b.rotations().keySet());
		Map<String, float[]> out = new LinkedHashMap<>();
		for (String bone : bones) {
			float[] qa = a.rotations().get(bone);
			float[] qb = b.rotations().get(bone);
			out.put(bone, nlerp(qa, qb, t));
		}
		return Collections.unmodifiableMap(out);
	}

	public JsonObject toJson() {
		JsonObject root = new JsonObject();
		root.addProperty("version", 1);
		root.addProperty("name", name);
		root.addProperty("duration", duration);
		JsonArray array = new JsonArray();
		for (Frame frame : frames) {
			JsonObject frameJson = new JsonObject();
			frameJson.addProperty("time", frame.time());
			JsonObject bones = new JsonObject();
			for (Map.Entry<String, float[]> entry : frame.rotations().entrySet()) {
				float[] q = entry.getValue();
				JsonArray values = new JsonArray();
				for (int i = 0; i < 4; i++) {
					values.add(q[i]);
				}
				bones.add(entry.getKey(), values);
			}
			frameJson.add("bones", bones);
			array.add(frameJson);
		}
		root.add("frames", array);
		return root;
	}

	public static MotionClip fromJson(JsonObject root) {
		if (root == null) {
			return MotionClip.of("", List.of());
		}
		String name = root.has("name") && root.get("name").isJsonPrimitive()
			? root.get("name").getAsString() : "";
		List<Frame> frames = new ArrayList<>();
		JsonArray array = root.has("frames") && root.get("frames").isJsonArray()
			? root.getAsJsonArray("frames") : new JsonArray();
		for (JsonElement element : array) {
			if (!element.isJsonObject()) {
				continue;
			}
			JsonObject frameJson = element.getAsJsonObject();
			float time = frameJson.has("time") && frameJson.get("time").isJsonPrimitive()
				? frameJson.get("time").getAsFloat() : 0.0F;
			Map<String, float[]> bones = new LinkedHashMap<>();
			JsonObject bonesJson = frameJson.has("bones") && frameJson.get("bones").isJsonObject()
				? frameJson.getAsJsonObject("bones") : null;
			if (bonesJson != null) {
				for (Map.Entry<String, JsonElement> entry : bonesJson.entrySet()) {
					if (!entry.getValue().isJsonArray() || entry.getValue().getAsJsonArray().size() < 4) {
						continue;
					}
					JsonArray values = entry.getValue().getAsJsonArray();
					float[] q = {values.get(0).getAsFloat(), values.get(1).getAsFloat(),
						values.get(2).getAsFloat(), values.get(3).getAsFloat()};
					bones.put(entry.getKey(), normalizeOrIdentity(q));
				}
			}
			frames.add(new Frame(time, bones));
		}
		return MotionClip.of(name, frames);
	}

	private static Map<String, float[]> copyRotations(Map<String, float[]> source) {
		if (source == null || source.isEmpty()) {
			return Map.of();
		}
		Map<String, float[]> out = new LinkedHashMap<>();
		for (Map.Entry<String, float[]> entry : source.entrySet()) {
			float[] value = entry.getValue();
			if (entry.getKey() == null || value == null || value.length < 4) {
				continue;
			}
			out.put(entry.getKey(), normalizeOrIdentity(new float[] {value[0], value[1], value[2], value[3]}));
		}
		return Collections.unmodifiableMap(out);
	}

	private static float[] normalizeOrIdentity(float[] q) {
		float x = Float.isFinite(q[0]) ? q[0] : 0.0F;
		float y = Float.isFinite(q[1]) ? q[1] : 0.0F;
		float z = Float.isFinite(q[2]) ? q[2] : 0.0F;
		float w = Float.isFinite(q[3]) ? q[3] : 1.0F;
		float lengthSq = x * x + y * y + z * z + w * w;
		if (lengthSq < 1.0E-8F) {
			return new float[] {0.0F, 0.0F, 0.0F, 1.0F};
		}
		float inv = (float) (1.0 / Math.sqrt(lengthSq));
		return new float[] {x * inv, y * inv, z * inv, w * inv};
	}

	private static float[] nlerp(float[] a, float[] b, float t) {
		float[] qa = a == null ? new float[] {0.0F, 0.0F, 0.0F, 1.0F} : normalizeOrIdentity(a);
		float[] qb = b == null ? new float[] {0.0F, 0.0F, 0.0F, 1.0F} : normalizeOrIdentity(b);
		float dot = qa[0] * qb[0] + qa[1] * qb[1] + qa[2] * qb[2] + qa[3] * qb[3];
		float sign = dot < 0.0F ? -1.0F : 1.0F;
		float w = Math.max(0.0F, Math.min(1.0F, t));
		return normalizeOrIdentity(new float[] {
			qa[0] + (qb[0] * sign - qa[0]) * w,
			qa[1] + (qb[1] * sign - qa[1]) * w,
			qa[2] + (qb[2] * sign - qa[2]) * w,
			qa[3] + (qb[3] * sign - qa[3]) * w
		});
	}
}
