package io.github.westernbear.celerant.client.scene;

/**
 * Serializable snapshot of the local avatar scene (Warudo scene save/load analog).
 */
public record SceneState(
	String model,
	float scale,
	double[] position,
	String expression,
	float expressionWeight,
	boolean avatarEnabled,
	boolean toonEnabled,
	String toonStyle,
	boolean locomotionEnabled,
	boolean breathingEnabled,
	boolean swayingEnabled,
	boolean springBoneEnabled,
	float windX,
	float windY,
	float windZ
) {
	public SceneState {
		model = model == null ? "" : model;
		expression = expression == null ? "" : expression;
		toonStyle = toonStyle == null || toonStyle.isBlank() ? "genshin" : toonStyle;
		position = position == null || position.length != 3 ? null : position.clone();
	}

	public static SceneState defaults() {
		return new SceneState("", 1.0F, null, "", 0.0F, false, true, "genshin",
			true, true, true, true, 0.0F, 0.0F, 0.0F);
	}
}
