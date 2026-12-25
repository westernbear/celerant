package io.github.westernbear.celerant.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.modularmods.mcgltf.RenderedGltfModel;
import com.mojang.blaze3d.vertex.PoseStack;

import de.javagl.jgltf.model.GltfModel;
import de.javagl.jgltf.model.io.GltfModelReader;
import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.client.vmc.VmcState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;

import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Warudo Prop asset analog: loads a self-contained glTF/GLB/VRM prop and renders it
 * attached to a humanoid bone.
 */
public final class Props {
	private static final int MAX_MEGABYTES = 64;
	private static final Set<String> SUPPORTED_REQUIRED_EXTENSIONS = Set.of(
		"KHR_materials_unlit",
		"KHR_mesh_quantization",
		"KHR_texture_transform",
		"KHR_materials_emissive_strength",
		"KHR_materials_clearcoat",
		"KHR_materials_ior",
		"KHR_materials_specular"
	);
	private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "Celerant prop loader");
		thread.setDaemon(true);
		return thread;
	});

	private static RenderedGltfModel model;
	private static List<Runnable> cleanup = List.of();
	private static Path loadedPath;
	private static int sceneIndex;
	private static String bone = "rightHand";
	private static float scale = 1.0F;
	private static final float[] offset = new float[3];
	private static final float[] rotation = new float[3];
	private static boolean loading;
	private static long generation;

	private Props() {
	}

	public static boolean load(String fileName, String boneName, BiConsumer<Boolean, String> onFinished) {
		if (loading) {
			return false;
		}
		Minecraft client = Minecraft.getInstance();
		Path gameDirectory = client.gameDirectory.toPath();
		long ticket = ++generation;
		loading = true;
		List<Runnable> newCleanup = new ArrayList<>();
		CompletableFuture.supplyAsync(() -> {
			try {
				ParsedProp parsed = readProp(gameDirectory, fileName);
				return new LoadedProp(parsed, new RenderedGltfModel(newCleanup, parsed.gltfModel()));
			} catch (IOException | RuntimeException exception) {
				throw new IllegalStateException(exception.getMessage(), exception);
			}
		}, LOADER).whenComplete((loaded, error) -> client.execute(() -> finishLoad(ticket, loaded, newCleanup, error,
			boneName, onFinished)));
		return true;
	}

	private record LoadedProp(ParsedProp parsed, RenderedGltfModel model) {
	}

	private static void finishLoad(long ticket, LoadedProp loaded, List<Runnable> newCleanup, Throwable error,
		String boneName, BiConsumer<Boolean, String> onFinished) {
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
			Throwable cause = error.getCause() == null ? error : error.getCause();
			String result = "Prop load failed: " + cause.getMessage();
			Celerant.LOGGER.warn(result, cause);
			if (onFinished != null) {
				onFinished.accept(false, result);
			}
			return;
		}
		ParsedProp parsed = loaded.parsed();
		clearModel();
		model = loaded.model();
		cleanup = newCleanup;
		loadedPath = parsed.path();
		sceneIndex = parsed.sceneIndex();
		if (boneName != null && !boneName.isBlank()) {
			setBone(boneName);
		}
		String result = "Loaded prop " + loadedPath.getFileName() + " on " + bone;
		if (onFinished != null) {
			onFinished.accept(true, result);
		}
	}

	public static void clear() {
		generation++;
		loading = false;
		clearModel();
		loadedPath = null;
	}

	private static void clearModel() {
		runCleanup(cleanup);
		cleanup = List.of();
		model = null;
		sceneIndex = 0;
	}

	private static void runCleanup(List<Runnable> tasks) {
		for (Runnable task : tasks) {
			try {
				task.run();
			} catch (RuntimeException ignored) {
			}
		}
	}

	public static boolean isLoaded() {
		return model != null;
	}

	public static boolean isLoading() {
		return loading;
	}

	public static String bone() {
		return bone;
	}

	public static boolean setBone(String boneName) {
		if (boneName == null || boneName.isBlank()) {
			return false;
		}
		String canonical = VmcState.canonicalBone(boneName);
		bone = canonical == null ? boneName.trim() : canonical;
		return true;
	}

	public static boolean setScale(float value) {
		if (!Float.isFinite(value) || value < 0.001F || value > 100.0F) {
			return false;
		}
		scale = value;
		return true;
	}

	public static float scale() {
		return scale;
	}

	public static boolean setOffset(float x, float y, float z) {
		if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
			return false;
		}
		offset[0] = x;
		offset[1] = y;
		offset[2] = z;
		return true;
	}

	public static boolean setRotationDegrees(float x, float y, float z) {
		if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) {
			return false;
		}
		rotation[0] = x;
		rotation[1] = y;
		rotation[2] = z;
		return true;
	}

	public static String info() {
		if (loading) {
			return "Prop: loading";
		}
		if (model == null) {
			return "Prop: not loaded";
		}
		return String.format(Locale.ROOT, "Prop: %s, bone %s, scale %.3f, primitives %d",
			loadedPath.getFileName(), bone, scale,
			model.renderedGltfScenes.stream().mapToInt(scene -> scene.getPrimitiveCount()).sum());
	}

	static void renderAttached(PoseStack poseStack, SubmitNodeCollector collector, int light, VrmRig rig) {
		if (model == null || rig == null || model.renderedGltfScenes.isEmpty()) {
			return;
		}
		float[] boneTransform = rig.boneWorldTransform(bone);
		if (boneTransform == null) {
			return;
		}
		poseStack.pushPose();
		try {
			poseStack.mulPose(new Matrix4f().set(boneTransform));
			poseStack.translate(offset[0], offset[1], offset[2]);
			if (rotation[0] != 0.0F || rotation[1] != 0.0F || rotation[2] != 0.0F) {
				poseStack.rotate(new Quaternionf().rotationXYZ(
					(float) Math.toRadians(rotation[0]),
					(float) Math.toRadians(rotation[1]),
					(float) Math.toRadians(rotation[2])));
			}
			poseStack.scale(scale, scale, scale);
			model.submit(sceneIndex, poseStack, collector, light, VrmRuntime.vrmOverlay(), true);
		} finally {
			poseStack.popPose();
		}
	}

	private static ParsedProp readProp(Path gameDirectory, String fileName) throws IOException {
		Path path = ModelFiles.resolve(gameDirectory, "prop", fileName, ".glb", ".gltf", ".vrm");
		byte[] data = ModelFiles.read(path, "prop", MAX_MEGABYTES);
		JsonObject json = readJson(path, data);
		ModelFiles.requireSelfContained(json, SUPPORTED_REQUIRED_EXTENSIONS);
		GltfModel gltfModel = new GltfModelReader().readWithoutReferences(new ByteArrayInputStream(data));
		if (gltfModel.getSceneModels().isEmpty()) {
			throw new IOException("prop has no renderable scene");
		}
		int sceneIndex = 0;
		if (json.has("scene") && json.get("scene").isJsonPrimitive()
			&& json.get("scene").getAsJsonPrimitive().isNumber()) {
			sceneIndex = json.get("scene").getAsInt();
		}
		if (sceneIndex < 0 || sceneIndex >= gltfModel.getSceneModels().size()) {
			throw new IOException("prop default scene index is out of range");
		}
		return new ParsedProp(path, gltfModel, sceneIndex);
	}

	private static JsonObject readJson(Path path, byte[] data) throws IOException {
		if (!path.toString().toLowerCase(Locale.ROOT).endsWith(".gltf")) {
			return ModelFiles.glbJson(data);
		}
		JsonElement root = JsonParser.parseString(new String(data, StandardCharsets.UTF_8));
		if (!root.isJsonObject()) {
			throw new IOException("glTF JSON root is not an object");
		}
		return root.getAsJsonObject();
	}

	private record ParsedProp(Path path, GltfModel gltfModel, int sceneIndex) {
	}
}
