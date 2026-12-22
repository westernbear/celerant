package io.github.westernbear.celerant.api;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

public interface VrmAvatarHandle {

	Optional<Path> loadedPath();

	float scale();

	boolean avatarEnabled();

	Optional<String> activeExpression();

	float activeExpressionWeight();

	/**
	 * Applies several VRM expressions at once (for example an emotion baseline plus blink and
	 * lip-sync). VRM 1.0 overrideMouth/Blink/LookAt rules and binary weights are honoured.
	 */
	default boolean setExpressions(Map<String, Float> weights) {
		return false;
	}

	default boolean clearExpressions() {
		return false;
	}

	/**
	 * Replaces the automatic locomotion/player retarget pose with manual humanoid bone deltas.
	 * Keys are VRM humanoid bone names; values are {@code [x, y, z]} Euler radians composed in
	 * each bone's parent-rest space. Spring-bone physics and optional idle layers keep running.
	 */
	default boolean setPose(Map<String, float[]> eulerDeltas) {
		return false;
	}

	/**
	 * Manual humanoid pose with optional per-bone local translation deltas in model units.
	 * Used for root motion (for example VMD center translation) and layered IK offsets.
	 */
	default boolean setPose(Map<String, float[]> eulerDeltas, Map<String, float[]> translationDeltas) {
		return false;
	}

	/**
	 * Actual humanoid joint rest positions in a canonical avatar-local frame (x right, y up,
	 * z forward, model units) after the pose-override arm-down stance. Addons use this to
	 * calibrate IK lengths against the real avatar rather than approximate proportions.
	 */
	default Map<String, float[]> skeletonProfile() {
		return Map.of();
	}

	/**
	 * Raw humanoid joint rest positions in the same canonical avatar-local frame without the
	 * arm-down stance. External tracking solvers pair this with {@link #setTrackingPose}.
	 */
	default Map<String, float[]> rawSkeletonProfile() {
		return Map.of();
	}

	/**
	 * Canonical avatar-local rest position of the VRM first-person eye anchor (model units),
	 * or empty when the model has no head anchor. VR IK solvers use it to place the avatar's
	 * eyes on the headset instead of the head joint.
	 */
	default Optional<float[]> eyeAnchorProfile() {
		return Optional.empty();
	}

	/** True when the model follows the VRM 0.x coordinate table (faces -Z in model space). */
	default boolean isVrm0() {
		return false;
	}

	/** VRM spec version reported by the model, or "-" while none is loaded. */
	default String vrmVersion() {
		return "-";
	}

	/**
	 * Installs an external full-body tracking pose: quaternion deltas {@code [x, y, z, w]} in
	 * each bone's parent-rest space applied directly on the raw rest pose (no arm-down stance,
	 * no locomotion base), plus optional model-space translation deltas. The override
	 * suppresses gaze, VMC input, and motion playback until {@link #clearPose()} while
	 * spring-bone physics keep running. Intended for VR/IK addon solvers.
	 */
	default boolean setTrackingPose(Map<String, float[]> quaternionDeltas, Map<String, float[]> translationDeltas) {
		return false;
	}

	default boolean clearPose() {
		return false;
	}

	default boolean springBonesEnabled() {
		return false;
	}

	default boolean setSpringBonesEnabled(boolean enabled) {
		return false;
	}

	/** Plays a built-in one-shot Warudo-style emote (wave, cheer, bow, nod, dance, ...). */
	default boolean playEmote(String id) {
		return false;
	}

	default boolean stopEmote() {
		return false;
	}

	/** Selects a procedural idle preset (default, relaxed, energetic, sleepy, shy). */
	default boolean setIdlePreset(String preset) {
		return false;
	}

	default String idlePreset() {
		return "default";
	}

	/** Sets the spring-bone wind acceleration in avatar/world space. */
	default void setWind(float x, float y, float z) {
	}
}
