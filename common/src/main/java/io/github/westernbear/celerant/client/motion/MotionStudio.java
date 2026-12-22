package io.github.westernbear.celerant.client.motion;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Captures and plays back {@link MotionClip}s on the render thread.
 */
public final class MotionStudio {
	public static final int MAX_FRAMES = 3600;
	private static final float CAPTURE_INTERVAL_SECONDS = 1.0F / 30.0F;

	private String recordingName;
	private float recordingStart;
	private float lastCapture = Float.NaN;
	private final List<MotionClip.Frame> recordedFrames = new ArrayList<>();
	private MotionClip playback;
	private float playbackStart = Float.NaN;

	public boolean startRecording(String name, float nowSeconds) {
		if (name == null || name.isBlank() || !Float.isFinite(nowSeconds)) {
			return false;
		}
		recordingName = name;
		recordingStart = nowSeconds;
		lastCapture = Float.NaN;
		recordedFrames.clear();
		return true;
	}

	public boolean isRecording() {
		return recordingName != null;
	}

	public String recordingName() {
		return recordingName;
	}

	public float recordingStart() {
		return recordingStart;
	}

	public void capture(float nowSeconds, Map<String, float[]> rotations) {
		if (recordingName == null || rotations == null || rotations.isEmpty() || !Float.isFinite(nowSeconds)) {
			return;
		}
		if (recordedFrames.size() >= MAX_FRAMES) {
			return;
		}
		if (!Float.isNaN(lastCapture) && nowSeconds - lastCapture < CAPTURE_INTERVAL_SECONDS) {
			return;
		}
		float time = Math.max(0.0F, nowSeconds - recordingStart);
		recordedFrames.add(new MotionClip.Frame(time, rotations));
		lastCapture = nowSeconds;
	}

	public MotionClip stopRecording() {
		if (recordingName == null) {
			return null;
		}
		MotionClip clip = MotionClip.of(recordingName, recordedFrames);
		recordingName = null;
		lastCapture = Float.NaN;
		recordedFrames.clear();
		return clip;
	}

	public void play(MotionClip clip, float nowSeconds) {
		if (clip == null || clip.frames().isEmpty() || !Float.isFinite(nowSeconds)) {
			stopPlayback();
			return;
		}
		playback = clip;
		playbackStart = nowSeconds;
	}

	public void stopPlayback() {
		playback = null;
		playbackStart = Float.NaN;
	}

	public boolean isPlaying() {
		return playback != null;
	}

	public String playbackName() {
		return playback == null ? null : playback.name();
	}

	public Map<String, float[]> sample(float nowSeconds) {
		if (playback == null || !Float.isFinite(nowSeconds)) {
			return Map.of();
		}
		if (Float.isNaN(playbackStart)) {
			playbackStart = nowSeconds;
		}
		float elapsed = nowSeconds - playbackStart;
		if (elapsed < 0.0F) {
			playbackStart = nowSeconds;
			elapsed = 0.0F;
		}
		float duration = playback.duration();
		if (duration > 0.0F) {
			elapsed %= duration;
		} else {
			elapsed = 0.0F;
		}
		return playback.sample(elapsed);
	}
}
