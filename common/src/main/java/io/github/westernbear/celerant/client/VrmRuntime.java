package io.github.westernbear.celerant.client;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import com.modularmods.mcgltf.RenderedGltfModel;
import com.modularmods.mcgltf.RenderedGltfScene;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import de.javagl.jgltf.model.MeshModel;
import de.javagl.jgltf.model.NodeModel;
import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.api.AvatarLifecycleListener;
import io.github.westernbear.celerant.api.CelerantApiImpl;
import io.github.westernbear.celerant.client.VrmReader.FirstPersonAnchor;
import io.github.westernbear.celerant.client.VrmReader.MorphBinding;
import io.github.westernbear.celerant.client.VrmReader.OverrideMode;
import io.github.westernbear.celerant.client.VrmReader.ParsedModel;
import io.github.westernbear.celerant.client.VrmReader.VrmExpression;
import io.github.westernbear.celerant.client.mixin.AvatarRendererAccessor;
import io.github.westernbear.celerant.client.motion.MotionStudio;
import io.github.westernbear.celerant.client.net.CelerantNetworking;
import io.github.westernbear.celerant.client.physics.BoneClothSimulator;
import io.github.westernbear.celerant.client.toon.ToonShader;
import io.github.westernbear.celerant.loco.LocoParamExtractor;
import io.github.westernbear.celerant.loco.LocoParams;
import io.github.westernbear.celerant.loco.MotionPose;
import io.github.westernbear.celerant.loco.VrmLocomotion;
import io.github.westernbear.celerant.platform.LevelRenderBridge;
import io.github.westernbear.celerant.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class VrmRuntime {

	private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "Celerant VRM loader");
		thread.setDaemon(true);
		return thread;
	});
	private static final VrmRuntime INSTANCE = new VrmRuntime();

	private RenderedGltfModel model;
	private VrmRig rig;
	private AvatarMotion avatarMotion = new AvatarMotion();
	private AvatarGear avatarGear = new AvatarGear();
	/** Pose of this frame when the interaction motions drive the avatar, otherwise null. */
	private MotionPose motionPose;
	private BoneClothSimulator springBones = BoneClothSimulator.empty();
	private RenderedGltfModel.RenderView firstPersonView = RenderedGltfModel.FULL_VIEW;
	private RenderedGltfModel.RenderView thirdPersonView = RenderedGltfModel.FULL_VIEW;
	private FirstPersonAnchor firstPersonAnchor;
	/** Canonical avatar-local rest position of the VRM first-person eye anchor, or null. */
	private float[] eyeAnchorCanonical;
	private List<Runnable> cleanup = List.of();
	private Map<String, VrmExpression> expressions = Map.of();
	private IdentityHashMap<NodeModel, float[]> baseWeights = new IdentityHashMap<>();
	private Path loadedPath;
	private Vec3 position;
	private float scale = 1.0F;
	private float windX;
	private float windY;
	private float windZ;
	private final MotionStudio motion = new MotionStudio();
	private long fileSize;
	private long generation;
	private int sceneIndex;
	private boolean initialized;
	private boolean loading;
	private boolean avatarEnabled;
	private boolean vrm0;
	private boolean springBoneEnabled = true;
	// Pose/physics are prepared once per frame and reused by every submit in that frame
	// (entity-renderer submit and first-person collect can both fire in one frame).
	private long lastPoseFrameNs = Long.MIN_VALUE;
	private long poseAnchorFrameNs = Long.MIN_VALUE;
	private boolean posePrepared;
	private final float[] poseAnchor = new float[3];
	private String vrmVersion = "-";
	private String activeExpression;
	private float activeExpressionWeight;
	private volatile Map<String, float[]> poseOverride;
	private volatile Map<String, float[]> poseOverrideTranslations;
	private volatile Map<String, float[]> trackingPose;
	private volatile Map<String, float[]> trackingPoseTranslations;
	private volatile Map<String, float[]> externalPoseRotations = Map.of();

	private VrmRuntime() {
	}

	public static void initialize() {
		if (INSTANCE.initialized) {
			return;
		}
		INSTANCE.initialized = true;
		Services.PLATFORM.registerCollectSubmits(INSTANCE::render);
	}

	public static VrmRuntime getInstance() {
		return INSTANCE;
	}

	public boolean load(String fileName, Vec3 fallbackPosition) {
		Minecraft client = Minecraft.getInstance();
		Path gameDirectory = client.gameDirectory.toPath();
		return startLoad(client, () -> VrmReader.read(gameDirectory, fileName), fallbackPosition, null);
	}

	boolean load(Path path, Vec3 fallbackPosition, BiConsumer<Boolean, String> onFinished) {
		Minecraft client = Minecraft.getInstance();
		return startLoad(client, () -> VrmReader.read(path), fallbackPosition, onFinished);
	}

	private boolean startLoad(Minecraft client, Supplier<ParsedModel> reader, Vec3 fallbackPosition,
		BiConsumer<Boolean, String> onFinished) {
		if (loading) {
			return false;
		}

		long ticket = ++generation;
		loading = true;
		// Building the render model decodes every texture, which would freeze the game for seconds on the render thread.
		List<Runnable> newCleanup = new ArrayList<>();
		CompletableFuture.supplyAsync(() -> {
			ParsedModel parsed = reader.get();
			return new LoadedModel(parsed, new RenderedGltfModel(newCleanup, parsed.gltfModel(),
				VrmReader.sidecarFor(parsed.path())), VrmRig.create(parsed.gltfModel(), parsed.humanoid()));
		}, LOADER).whenComplete((loaded, error) -> client.execute(() ->
			finishLoad(ticket, loaded, newCleanup, error, fallbackPosition, onFinished)));
		return true;
	}

	private record LoadedModel(ParsedModel parsed, RenderedGltfModel model, VrmRig rig) {
	}

	boolean unload() {
		if (!loading && model == null) {
			return false;
		}
		Path wasLoaded = loadedPath;
		boolean wasAvatarEnabled = avatarEnabled;
		generation++;
		loading = false;
		releaseModel();
		if (wasLoaded != null) {
			if (wasAvatarEnabled) {
				CelerantApiImpl.fireEvent(AvatarLifecycleListener.Event.AVATAR_DISABLED, wasLoaded);
			}
			CelerantApiImpl.fireEvent(AvatarLifecycleListener.Event.UNLOADED, wasLoaded);
		}
		return true;
	}

	public void place(Vec3 position) {
		this.position = position;
	}

	public boolean setScale(float scale) {
		if (!Float.isFinite(scale) || scale < 0.001F || scale > 100.0F) {
			return false;
		}
		this.scale = scale;
		return true;
	}

	public float scale() {
		return scale;
	}

	Vec3 position() {
		return position;
	}

	public void setWind(float x, float y, float z) {
		windX = Float.isFinite(x) ? x : 0.0F;
		windY = Float.isFinite(y) ? y : 0.0F;
		windZ = Float.isFinite(z) ? z : 0.0F;
		if (springBones != null) {
			springBones.setWind(windX, windY, windZ);
		}
	}

	public float windX() {
		return windX;
	}

	public float windY() {
		return windY;
	}

	public float windZ() {
		return windZ;
	}

	public MotionStudio motionStudio() {
		return motion;
	}

	public static float motionTimeSeconds() {
		return (float) ((Minecraft.getInstance().getFrameTimeNs() % 86_400_000_000_000L) / 1_000_000_000.0);
	}

	public Path loadedPath() {
		return loadedPath;
	}

	public boolean isAvatarEnabled() {
		return avatarEnabled;
	}

	public String activeExpression() {
		return activeExpression;
	}

	public float activeExpressionWeight() {
		return activeExpressionWeight;
	}

	public boolean setAvatarEnabled(boolean enabled) {
		if (enabled && (model == null || rig == null || !rig.isUsable())) {
			return false;
		}
		boolean changed = enabled != avatarEnabled;
		avatarEnabled = enabled;
		if (!enabled && posePrepared && rig != null) {
			rig.restore();
			posePrepared = false;
		}
		if (changed) {
			CelerantApiImpl.fireEvent(enabled
				? AvatarLifecycleListener.Event.AVATAR_ENABLED
				: AvatarLifecycleListener.Event.AVATAR_DISABLED);
		}
		return true;
	}

	public void setExternalPoseRotations(Map<String, float[]> rotations) {
		if (rotations == null || rotations.isEmpty()) {
			externalPoseRotations = Map.of();
			return;
		}
		LinkedHashMap<String, float[]> copy = new LinkedHashMap<>();
		for (Map.Entry<String, float[]> entry : rotations.entrySet()) {
			float[] value = entry.getValue();
			if (entry.getKey() == null || value == null || value.length < 4
				|| !Float.isFinite(value[0]) || !Float.isFinite(value[1])
				|| !Float.isFinite(value[2]) || !Float.isFinite(value[3])) {
				continue;
			}
			copy.put(entry.getKey(), new float[] {value[0], value[1], value[2], value[3]});
		}
		externalPoseRotations = Collections.unmodifiableMap(copy);
	}

	public void clearExternalPoseRotations() {
		externalPoseRotations = Map.of();
	}

	public boolean setSpringBoneEnabled(boolean enabled) {
		springBoneEnabled = enabled;
		springBones.setEnabled(enabled);
		return true;
	}

	public boolean springBonesEnabled() {
		return springBones.isEnabled();
	}

	int springChainCount() {
		return springBones.graphCount();
	}

	boolean hasSpringBones() {
		return !springBones.isEmpty();
	}

	String avatarProblem() {
		if (model == null) {
			return "No VRM is loaded";
		}
		return rig == null || rig.isUsable() ? "-" : rig.problem();
	}

	public boolean isLocalAvatarActive() {
		return avatarEnabled && model != null && rig != null && rig.isUsable();
	}

	public boolean shouldReplacePlayer(AvatarRenderState state) {
		Minecraft client = Minecraft.getInstance();
		return isLocalAvatarActive() && client.player != null && state.id == client.player.getId();
	}

	public void submitPlayer(AvatarRenderState state, PlayerModel playerModel, PoseStack poseStack,
		SubmitNodeCollector collector) {
		if (!shouldReplacePlayer(state) || state.isInvisible || state.isSpectator || model.renderedGltfScenes.isEmpty()) {
			return;
		}
		playerModel.setupAnim(state);
		submitPosed(state, playerModel, poseStack, collector, thirdPersonView, null);
	}

	float[] debugBoneRotation(String bone) {
		return rig == null ? null : rig.rotation(bone);
	}

	public boolean setExpression(String name, float weight) {
		if (name == null || !Float.isFinite(weight) || weight < 0.0F || weight > 1.0F) {
			return false;
		}
		VrmExpression expression = expressions.get(VrmReader.normalizeName(name));
		if (model == null || expression == null) {
			return false;
		}

		float appliedWeight = expressionWeight(expression.binary(), weight);
		restoreBaseWeights();
		applyExpressionBindings(expression, appliedWeight);
		activeExpression = expression.name();
		activeExpressionWeight = appliedWeight;
		return true;
	}

	/**
	 * Applies multiple expressions at once. Weights are clamped to 0..1, binary expressions use
	 * the VRM 0.5 threshold, and VRM 1.0 overrideMouth/overrideBlink/overrideLookAt rules are
	 * applied between the emotion override and procedural mouth/blink/gaze expression groups.
	 */
	public boolean setExpressionMix(Map<String, Float> weights) {
		if (model == null || weights == null) {
			return false;
		}
		restoreBaseWeights();
		List<ActiveExpression> active = new ArrayList<>();
		for (Map.Entry<String, Float> entry : weights.entrySet()) {
			if (entry.getKey() == null || entry.getValue() == null) {
				continue;
			}
			VrmExpression expression = expressions.get(VrmReader.normalizeName(entry.getKey()));
			float value = entry.getValue();
			if (expression == null || !Float.isFinite(value) || value <= 0.0F) {
				continue;
			}
			float applied = expressionWeight(expression.binary(), value);
			if (applied > 0.0F || expression.binary()) {
				active.add(new ActiveExpression(expression, applied));
			}
		}
		if (active.isEmpty()) {
			activeExpression = null;
			activeExpressionWeight = 0.0F;
			return weights.isEmpty();
		}

		float mouthFactor = overrideFactor(active, ExpressionGroup.MOUTH);
		float blinkFactor = overrideFactor(active, ExpressionGroup.BLINK);
		float lookFactor = overrideFactor(active, ExpressionGroup.LOOK_AT);
		String dominantName = null;
		float dominantWeight = 0.0F;
		for (ActiveExpression candidate : active) {
			float factor = switch (groupOf(candidate.expression().name())) {
				case MOUTH -> mouthFactor;
				case BLINK -> blinkFactor;
				case LOOK_AT -> lookFactor;
				case CUSTOM -> 1.0F;
			};
			float effective = candidate.weight() * factor;
			if (effective <= 0.0F) {
				continue;
			}
			applyExpressionBindings(candidate.expression(), effective);
			if (effective > dominantWeight + 1e-6F) {
				dominantWeight = effective;
				dominantName = candidate.expression().name();
			}
		}
		activeExpression = dominantName;
		activeExpressionWeight = dominantWeight;
		return true;
	}

	public boolean clearExpressionMix() {
		return clearExpression();
	}

	public boolean clearExpression() {
		if (model == null) {
			return false;
		}
		restoreBaseWeights();
		activeExpression = null;
		activeExpressionWeight = 0.0F;
		return true;
	}

	private static float overrideFactor(List<ActiveExpression> active, ExpressionGroup targetGroup) {
		float factor = 1.0F;
		for (ActiveExpression candidate : active) {
			VrmExpression expression = candidate.expression();
			OverrideMode mode = switch (targetGroup) {
				case MOUTH -> expression.overrideMouth();
				case BLINK -> expression.overrideBlink();
				case LOOK_AT -> expression.overrideLookAt();
				case CUSTOM -> OverrideMode.NONE;
			};
			if (mode == OverrideMode.NONE || candidate.weight() <= 0.0F) {
				continue;
			}
			if (mode == OverrideMode.BLOCK) {
				return 0.0F;
			}
			factor *= 1.0F - VrmReader.clamp01(candidate.weight());
		}
		return VrmReader.clamp01(factor);
	}

	private static ExpressionGroup groupOf(String expressionName) {
		String name = VrmReader.normalizeName(expressionName);
		return switch (name) {
			case "aa", "ih", "ou", "ee", "oh", "a", "i", "u", "e", "o" -> ExpressionGroup.MOUTH;
			case "blink", "blinkleft", "blinkright", "blink_l", "blink_r" -> ExpressionGroup.BLINK;
			case "lookup", "lookdown", "lookleft", "lookright" -> ExpressionGroup.LOOK_AT;
			default -> ExpressionGroup.CUSTOM;
		};
	}

	private void applyExpressionBindings(VrmExpression expression, float appliedWeight) {
		for (MorphBinding binding : expression.bindings()) {
			float[] weights = binding.node().getWeights();
			weights[binding.target()] = VrmReader.clamp01(weights[binding.target()] + binding.weight() * appliedWeight);
		}
	}

	/**
	 * Installs a manual humanoid pose override. The override suppresses the automatic player
	 * retarget/locomotion base pose until {@link #clearPoseOverride()} is called, while idle
	 * breathing/sway layers and VRM spring-bone physics keep running.
	 */
	public boolean setPoseOverride(Map<String, float[]> eulerDeltas) {
		return setPoseOverride(eulerDeltas, Map.of());
	}

	/** Installs manual humanoid pose deltas plus optional per-bone local translation deltas. */
	public boolean setPoseOverride(Map<String, float[]> eulerDeltas, Map<String, float[]> translationDeltas) {
		if (eulerDeltas == null) {
			return clearPoseOverride();
		}
		if (rig == null || !rig.isUsable()) {
			return false;
		}
		LinkedHashMap<String, float[]> copy = new LinkedHashMap<>();
		for (Map.Entry<String, float[]> entry : eulerDeltas.entrySet()) {
			if (entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null
				|| entry.getValue().length < 3) {
				continue;
			}
			float[] xyz = entry.getValue();
			if (!Float.isFinite(xyz[0]) || !Float.isFinite(xyz[1]) || !Float.isFinite(xyz[2])) {
				continue;
			}
			copy.put(entry.getKey(), new float[] {xyz[0], xyz[1], xyz[2]});
		}
		LinkedHashMap<String, float[]> translationCopy = new LinkedHashMap<>();
		if (translationDeltas != null) {
			for (Map.Entry<String, float[]> entry : translationDeltas.entrySet()) {
				if (entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null
					|| entry.getValue().length < 3) {
					continue;
				}
				float[] xyz = entry.getValue();
				if (!Float.isFinite(xyz[0]) || !Float.isFinite(xyz[1]) || !Float.isFinite(xyz[2])) {
					continue;
				}
				translationCopy.put(entry.getKey(), new float[] {xyz[0], xyz[1], xyz[2]});
			}
		}
		poseOverride = Collections.unmodifiableMap(copy);
		poseOverrideTranslations = Collections.unmodifiableMap(translationCopy);
		return true;
	}

	/** Returns actual humanoid joint positions (canonical avatar-local frame, model units). */
	public Map<String, float[]> skeletonProfile() {
		if (rig == null || !rig.isUsable()) {
			return Map.of();
		}
		return rig.restProfile();
	}

	/** Returns raw rest joint positions without the arm-down stance (canonical avatar-local frame). */
	public Map<String, float[]> rawSkeletonProfile() {
		if (rig == null || !rig.isUsable()) {
			return Map.of();
		}
		return rig.rawRestProfile();
	}

	/** True when the model follows the VRM 0.x coordinate table (character faces -Z in model space). */
	public boolean isVrm0() {
		return vrm0;
	}

	/** VRM spec version reported by the model, or "-" while none is loaded. */
	public String vrmVersion() {
		return vrmVersion;
	}

	/** Canonical avatar-local rest position of the VRM first-person eye anchor, or null. */
	public float[] eyeAnchorProfile() {
		return eyeAnchorCanonical == null ? null : eyeAnchorCanonical.clone();
	}

	/**
	 * Installs an external full-body tracking pose. Quaternion deltas ({@code [x, y, z, w]}) in
	 * each bone's parent-rest space are applied on the raw rest pose (no arm-down stance, no
	 * locomotion base); translation deltas are model-space. The override suppresses gaze,
	 * VMC input, and motion playback until {@link #clearPoseOverride()} is called, while VRM
	 * spring-bone physics keep running. Intended for VR/IK addon solvers.
	 */
	public boolean setTrackingPoseOverride(Map<String, float[]> quaternionDeltas,
			Map<String, float[]> translationDeltas) {
		if (quaternionDeltas == null) {
			return clearPoseOverride();
		}
		if (rig == null || !rig.isUsable()) {
			return false;
		}
		LinkedHashMap<String, float[]> copy = new LinkedHashMap<>();
		for (Map.Entry<String, float[]> entry : quaternionDeltas.entrySet()) {
			if (entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null
				|| entry.getValue().length < 4) {
				continue;
			}
			float[] q = entry.getValue();
			if (!Float.isFinite(q[0]) || !Float.isFinite(q[1]) || !Float.isFinite(q[2]) || !Float.isFinite(q[3])) {
				continue;
			}
			copy.put(entry.getKey(), new float[] {q[0], q[1], q[2], q[3]});
		}
		LinkedHashMap<String, float[]> translationCopy = new LinkedHashMap<>();
		if (translationDeltas != null) {
			for (Map.Entry<String, float[]> entry : translationDeltas.entrySet()) {
				if (entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null
					|| entry.getValue().length < 3) {
					continue;
				}
				float[] xyz = entry.getValue();
				if (!Float.isFinite(xyz[0]) || !Float.isFinite(xyz[1]) || !Float.isFinite(xyz[2])) {
					continue;
				}
				translationCopy.put(entry.getKey(), new float[] {xyz[0], xyz[1], xyz[2]});
			}
		}
		trackingPose = Collections.unmodifiableMap(copy);
		trackingPoseTranslations = Collections.unmodifiableMap(translationCopy);
		return true;
	}

	public boolean hasTrackingPoseOverride() {
		return trackingPose != null;
	}

	public boolean clearPoseOverride() {
		if (rig == null) {
			return false;
		}
		poseOverride = null;
		poseOverrideTranslations = null;
		trackingPose = null;
		trackingPoseTranslations = null;
		externalPoseRotations = Map.of();
		return true;
	}

	public boolean hasPoseOverride() {
		return poseOverride != null;
	}

	List<String> expressionNames() {
		return expressions.values().stream().map(VrmExpression::name).toList();
	}

	public boolean isLoading() {
		return loading;
	}

	boolean isLoaded() {
		return model != null;
	}

	public String info() {
		if (model == null) {
			return loading ? "VRM: loading" : "VRM: not loaded";
		}

		int primitiveCount = model.renderedGltfScenes.stream().mapToInt(RenderedGltfScene::getPrimitiveCount).sum();
		int vertexCount = model.renderedGltfScenes.stream().mapToInt(RenderedGltfScene::getSubmittedVertexCount).sum();
		String location = position == null ? "unset" : String.format(Locale.ROOT, "%.2f %.2f %.2f", position.x, position.y, position.z);
		String expression = activeExpression == null ? "none"
			: String.format(Locale.ROOT, "%s %.2f", activeExpression, activeExpressionWeight);
		String rigInfo = rig == null ? "0" : Integer.toString(rig.boneCount());
		return String.format(Locale.ROOT,
			"VRM: %s, spec %s, %.1f MiB, scenes %d, primitives %d, submitted vertices %d, position %s, scale %.3f, avatar %s, rig %s, expression %s, available %d",
			loadedPath.getFileName(), vrmVersion, fileSize / 1048576.0, model.renderedGltfScenes.size(),
			primitiveCount, vertexCount, location, scale, avatarEnabled ? "on" : "off", rigInfo, expression,
			expressions.size());
	}

	private void render(LevelRenderBridge context) {
		if (isLocalAvatarActive()) {
			renderFirstPerson(context);
			return;
		}
		renderPlaced(context);
	}

	private void renderPlaced(LevelRenderBridge context) {
		Minecraft client = Minecraft.getInstance();
		if (model == null || position == null || client.level == null || model.renderedGltfScenes.isEmpty()) {
			return;
		}
		// Placed rendering expects the rest pose; a posed local avatar may have left nodes posed.
		if (posePrepared && rig != null) {
			rig.restore();
			posePrepared = false;
		}

		CameraRenderState camera = context.cameraRenderState();
		PoseStack poseStack = context.poseStack();
		if (camera == null || camera.pos == null || poseStack == null) {
			return;
		}
		if (!isPlacedVisible(camera)) {
			return;
		}

		int light = LightCoordsUtil.getLightCoords(client.level,
			BlockPos.containing(position.x, position.y, position.z));
		poseStack.pushPose();
		try {
			poseStack.translate(position.x - camera.pos.x, position.y - camera.pos.y, position.z - camera.pos.z);
			if (vrm0) {
				poseStack.rotate(Axis.YP.rotationDegrees(180.0F));
			}
			poseStack.scale(scale, scale, scale);
			model.submit(sceneIndex, poseStack, context.submitNodeCollector(), light, vrmOverlay(),
				activeExpression == null);
		} finally {
			poseStack.popPose();
		}
	}

	private boolean isPlacedVisible(CameraRenderState camera) {
		if (!camera.initialized || camera.cullFrustum == null) {
			return true;
		}
		float[] bounds = model.sceneBounds(sceneIndex);
		if (bounds == null) {
			return true;
		}
		double centerX = (bounds[0] + bounds[3]) * 0.5;
		double centerY = (bounds[1] + bounds[4]) * 0.5;
		double centerZ = (bounds[2] + bounds[5]) * 0.5;
		double radius = 0.5 * Math.max(bounds[3] - bounds[0],
			Math.max(bounds[4] - bounds[1], bounds[5] - bounds[2])) * Math.abs(scale);
		if (vrm0) {
			centerX = -centerX;
			centerZ = -centerZ;
		}
		double x = position.x + centerX * scale;
		double y = position.y + centerY * scale;
		double z = position.z + centerZ * scale;
		return camera.cullFrustum.isVisible(
			new AABB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius));
	}

	private void renderFirstPerson(LevelRenderBridge context) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null || client.getCameraEntity() != client.player
			|| !client.options.getCameraType().isFirstPerson() || client.player.isScoping()) {
			return;
		}

		CameraRenderState camera = context.cameraRenderState();
		PoseStack poseStack = context.poseStack();
		if (camera == null || camera.pos == null || poseStack == null) {
			return;
		}

		float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		@SuppressWarnings("unchecked")
		AvatarRenderer<AbstractClientPlayer> renderer = (AvatarRenderer<AbstractClientPlayer>) (Object) client
			.getEntityRenderDispatcher().getRenderer(client.player);
		AvatarRenderState state = renderer.createRenderState(client.player, partialTick);
		if (state.isInvisible || state.isSpectator) {
			return;
		}
		PlayerModel playerModel = renderer.getModel();
		playerModel.setupAnim(state);

		poseStack.pushPose();
		try {
			if (firstPersonAnchor == null) {
				poseStack.translate(state.x - camera.pos.x, state.y - camera.pos.y, state.z - camera.pos.z);
			}
			poseStack.scale(state.scale, state.scale, state.scale);
			((AvatarRendererAccessor) renderer).celerant$setupRotations(state, poseStack, state.bodyRot, state.scale);
			submitPosed(state, playerModel, poseStack, context.submitNodeCollector(), firstPersonView,
				firstPersonAnchor);
		} finally {
			poseStack.popPose();
		}
	}

	private void submitPosed(AvatarRenderState state, PlayerModel playerModel, PoseStack poseStack,
		SubmitNodeCollector collector, RenderedGltfModel.RenderView view, FirstPersonAnchor cameraAnchor) {
		long frameNs = Minecraft.getInstance().getFrameTimeNs();
		if (!posePrepared || frameNs != lastPoseFrameNs) {
			preparePose(state, playerModel, view);
			lastPoseFrameNs = frameNs;
			posePrepared = true;
			poseAnchorFrameNs = Long.MIN_VALUE;
		}
		float[] anchor = null;
		if (cameraAnchor != null) {
			if (poseAnchorFrameNs != frameNs) {
				float[] current = cameraAnchor.position();
				poseAnchor[0] = current[0];
				poseAnchor[1] = current[1];
				poseAnchor[2] = current[2];
				poseAnchorFrameNs = frameNs;
			}
			anchor = poseAnchor;
			if (!VrmReader.finite(anchor)) {
				rig.restore();
				posePrepared = false;
				return;
			}
		}
		poseStack.pushPose();
		try {
			if (!vrm0) {
				poseStack.rotate(Axis.YP.rotationDegrees(180.0F));
			}
			poseStack.scale(scale, scale, scale);
			if (anchor != null) {
				poseStack.translate(-anchor[0], -anchor[1], -anchor[2]);
			}
			model.renderedGltfScenes.get(sceneIndex).submit(poseStack, collector, state.lightCoords, vrmOverlay(), view);
			Props.renderAttached(poseStack, collector, state.lightCoords, rig);
			// An addon that poses the avatar itself draws its own hands.
			if (trackingPose == null && poseOverride == null) {
				avatarGear.submit(state, playerModel, poseStack, collector, rig, motionPose);
			}
		} finally {
			poseStack.popPose();
			// The pose stays applied for the rest of the frame (MCglTF snapshots node transforms
			// once per frame); the next preparePose restores first via VrmRig.apply/applyLocoOnly.
		}
	}

	private void preparePose(AvatarRenderState state, PlayerModel playerModel,
		RenderedGltfModel.RenderView view) {
		AbstractClientPlayer player = Minecraft.getInstance().player;
		boolean airborne = player != null && !player.onGround() && !player.getAbilities().flying
			&& !player.onClimbable() && !state.isInWater && state.swimAmount <= 0.0F
			&& !state.isPassenger && !state.isFallFlying && !state.isAutoSpinAttack && state.deathTime <= 0.0F;
		float verticalSpeed = player == null ? 0.0F : (float) player.getDeltaMovement().y;
		LocoParams locoParams = localLocoParams(player, state, airborne);
		Map<String, float[]> manualPose = poseOverride;
		Map<String, float[]> tracking = trackingPose;
		motionPose = null;
		if (tracking != null) {
			rig.applyTrackingOverride(tracking, trackingPoseTranslations);
		} else if (manualPose != null) {
			rig.applyPoseOverride(manualPose, poseOverrideTranslations);
			if (VrmLocomotion.locomotionEnabled()) {
				rig.addMotion(VrmLocomotion.evaluate(LocoParams.IDLE));
			}
		} else if (VrmLocomotion.locomotionEnabled() && VrmLocomotion.interactionsEnabled() && player != null
			&& externalPoseRotations.isEmpty() && !motion.isPlaying()) {
			// Received and recorded motion is made for the plain stand, so it keeps the plain walk cycle below.
			motionPose = avatarMotion.sample(player, state, rig.solver(), scale,
				Minecraft.getInstance().options.getCameraType().isFirstPerson());
			rig.applyMotion(motionPose);
			Map<String, float[]> overlay = VrmLocomotion.overlay(locoParams.timeSeconds(), avatarMotion.stillness());
			rig.hangArm(true, VrmLocomotion.armEmote(true));
			rig.hangArm(false, VrmLocomotion.armEmote(false));
			rig.addMotion(overlay);
		} else if (VrmLocomotion.locomotionEnabled()) {
			rig.applyLocoOnly(VrmLocomotion.evaluate(locoParams), state.isCrouching);
			// Keep head/look from vanilla retarget on top of L3 body motion.
			rig.applyHead(playerModel.head);
		} else {
			rig.apply(playerModel, state, verticalSpeed, airborne);
			rig.addMotion(VrmLocomotion.evaluate(locoParams));
		}
		float motionTime = motionTimeSeconds();
		if (tracking == null) {
			rig.applyGaze(-playerModel.head.yRot, -playerModel.head.xRot, 0.25F);
			if (!externalPoseRotations.isEmpty()) {
				rig.applyNormalizedRotations(externalPoseRotations);
			}
			if (motion.isPlaying()) {
				Map<String, float[]> sample = motion.sample(motionTime);
				if (!sample.isEmpty()) {
					rig.applyNormalizedRotations(sample);
				}
			}
		}
		if (motion.isRecording()) {
			motion.capture(motionTime, rig.snapshotNormalizedRotations());
		}
		CelerantNetworking.broadcastLoco(locoParams);
		float dt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaTicks() / 20.0F;
		// Skip head-attached spring chains in first person (joints already culled from submit).
		springBones.step(dt, view.hiddenJoints());
	}

	private static LocoParams localLocoParams(
		AbstractClientPlayer player, AvatarRenderState state, boolean airborne) {
		if (player == null) {
			return LocoParams.IDLE;
		}
		var delta = player.getDeltaMovement();
		// ageInTicks includes the partial tick, so the pose moves every frame instead of 20 times a second.
		float time = state.ageInTicks / 20.0F;
		return LocoParamExtractor.from(
			(float) delta.x, (float) delta.y, (float) delta.z,
			!airborne && player.onGround(), state.isCrouching, player.isSprinting(), time);
	}

	private void finishLoad(long ticket, LoadedModel loaded, List<Runnable> newCleanup, Throwable error,
		Vec3 fallbackPosition, BiConsumer<Boolean, String> onFinished) {
		if (ticket != generation) {
			runCleanup(newCleanup);
			return;
		}
		loading = false;
		if (error == null) {
			try {
				loaded.model().upload();
			} catch (RuntimeException exception) {
				error = exception;
			}
		}
		if (error != null) {
			runCleanup(newCleanup);
			Throwable cause = unwrap(error);
			Celerant.LOGGER.error("Could not load VRM", cause);
			String result = "VRM load failed: " + safeMessage(cause);
			message(result);
			if (onFinished != null) {
				onFinished.accept(false, result);
			}
			return;
		}

		ParsedModel parsed = loaded.parsed();
		Path previousPath = loadedPath;
		boolean previousAvatarEnabled = avatarEnabled;
		releaseModel();
		model = loaded.model();
		rig = loaded.rig();
		avatarGear = new AvatarGear();
		springBones = parsed.springBones();
		springBones.setEnabled(springBoneEnabled);
		springBones.setWind(windX, windY, windZ);
		firstPersonView = parsed.renderViews().firstPerson();
		thirdPersonView = parsed.renderViews().thirdPerson();
		firstPersonAnchor = parsed.renderViews().firstPersonAnchor();
		eyeAnchorCanonical = firstPersonAnchor == null || rig == null ? null
			: rig.canonicalPoint(firstPersonAnchor.position());
		cleanup = newCleanup;
		expressions = parsed.expressions();
		baseWeights = captureBaseWeights(expressions);
		loadedPath = parsed.path();
		fileSize = parsed.fileSize();
		sceneIndex = parsed.sceneIndex();
		vrmVersion = parsed.vrmVersion();
		vrm0 = parsed.vrm0();
		position = position == null ? fallbackPosition : position;
		String result = "Loaded " + loadedPath.getFileName() + " (" + expressions.size() + " expressions"
			+ (springBones.isEmpty() ? "" : ", " + springBones.graphCount() + " spring chains") + ")";
		message(result);
		if (previousAvatarEnabled) {
			CelerantApiImpl.fireEvent(AvatarLifecycleListener.Event.AVATAR_DISABLED, previousPath);
		}
		if (previousPath != null) {
			CelerantApiImpl.fireEvent(AvatarLifecycleListener.Event.UNLOADED, previousPath);
		}
		CelerantApiImpl.fireEvent(AvatarLifecycleListener.Event.LOADED);
		if (onFinished != null) {
			onFinished.accept(true, result);
		}
	}

	private void releaseModel() {
		runCleanup(cleanup);
		model = null;
		posePrepared = false;
		lastPoseFrameNs = Long.MIN_VALUE;
		poseAnchorFrameNs = Long.MIN_VALUE;
		rig = null;
		springBones = BoneClothSimulator.empty();
		firstPersonView = RenderedGltfModel.FULL_VIEW;
		thirdPersonView = RenderedGltfModel.FULL_VIEW;
		firstPersonAnchor = null;
		eyeAnchorCanonical = null;
		cleanup = List.of();
		// It holds on to the world it last moved in.
		avatarMotion = new AvatarMotion();
		motionPose = null;
		expressions = Map.of();
		baseWeights = new IdentityHashMap<>();
		loadedPath = null;
		fileSize = 0;
		sceneIndex = 0;
		vrmVersion = "-";
		avatarEnabled = false;
		vrm0 = false;
		activeExpression = null;
		activeExpressionWeight = 0.0F;
		poseOverride = null;
		poseOverrideTranslations = null;
		trackingPose = null;
		trackingPoseTranslations = null;
	}

	private void restoreBaseWeights() {
		baseWeights.forEach((node, weights) -> node.setWeights(weights.clone()));
	}

	private static IdentityHashMap<NodeModel, float[]> captureBaseWeights(Map<String, VrmExpression> expressions) {
		IdentityHashMap<NodeModel, Integer> requiredSizes = new IdentityHashMap<>();
		for (VrmExpression expression : expressions.values()) {
			for (MorphBinding binding : expression.bindings()) {
				requiredSizes.merge(binding.node(), binding.target() + 1, Math::max);
			}
		}

		IdentityHashMap<NodeModel, float[]> result = new IdentityHashMap<>();
		requiredSizes.forEach((node, requiredSize) -> {
			int size = Math.max(requiredSize, VrmReader.targetCount(node));
			float[] weights = node.getWeights();
			if (weights == null) {
				weights = node.getMeshModels().stream().map(MeshModel::getWeights).filter(value -> value != null)
					.findFirst().orElse(new float[0]);
			}
			float[] base = Arrays.copyOf(weights, Math.max(size, weights.length));
			node.setWeights(base.clone());
			result.put(node, base);
		});
		return result;
	}

	private static void runCleanup(List<Runnable> cleanup) {
		for (Runnable action : cleanup) {
			try {
				action.run();
			} catch (RuntimeException exception) {
				Celerant.LOGGER.warn("Could not release VRM render resource", exception);
			}
		}
	}

	private static void message(String text) {
		Minecraft client = Minecraft.getInstance();
		if (client.player != null) {
			client.player.sendSystemMessage(Component.literal("[Celerant] " + text));
		}
	}

	private static Throwable unwrap(Throwable error) {
		Throwable current = error;
		while (current.getCause() != null
			&& (current instanceof CompletionException
				|| current instanceof ExecutionException)) {
			current = current.getCause();
		}
		return current;
	}

	private static String safeMessage(Throwable error) {
		return error.getMessage() == null || error.getMessage().isBlank()
			? error.getClass().getSimpleName() : error.getMessage();
	}

	static float expressionWeight(boolean binary, float value) {
		return binary ? (value >= 0.5F ? 1.0F : 0.0F) : VrmReader.clamp01(value);
	}

	static int vrmOverlay() {
		return ToonShader.isEnabled()
			? RenderedGltfModel.MTOON_OVERLAY_REQUEST : OverlayTexture.NO_OVERLAY;
	}

	private record ActiveExpression(VrmExpression expression, float weight) {
	}

	enum ExpressionGroup {
		MOUTH,
		BLINK,
		LOOK_AT,
		CUSTOM
	}
}
