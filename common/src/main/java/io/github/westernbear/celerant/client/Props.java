package io.github.westernbear.celerant.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;

import com.google.gson.JsonArray;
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
	private static final int MAX_BYTES = 64 * 1024 * 1024;
	private static final int GLB_MAGIC = 0x46546C67;
	private static final int GLB_JSON = 0x4E4F534A;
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
		CompletableFuture.supplyAsync(() -> {
			try {
				return readProp(gameDirectory, fileName);
			} catch (IOException | RuntimeException exception) {
				throw new IllegalStateException(exception.getMessage(), exception);
			}
		}, LOADER).whenComplete((parsed, error) -> client.execute(() -> finishLoad(ticket, parsed, error,
			boneName, onFinished)));
		return true;
	}

	private static void finishLoad(long ticket, ParsedProp parsed, Throwable error, String boneName,
		BiConsumer<Boolean, String> onFinished) {
		if (ticket != generation) {
			return;
		}
		loading = false;
		if (error != null) {
			Throwable cause = error.getCause() == null ? error : error.getCause();
			String result = "Prop load failed: " + cause.getMessage();
			Celerant.LOGGER.warn(result, cause);
			if (onFinished != null) {
				onFinished.accept(false, result);
			}
			return;
		}
		List<Runnable> newCleanup = new ArrayList<>();
		RenderedGltfModel newModel;
		try {
			newModel = new RenderedGltfModel(newCleanup, parsed.gltfModel());
		} catch (RuntimeException exception) {
			runCleanup(newCleanup);
			String result = "Prop render preparation failed: " + exception.getMessage();
			Celerant.LOGGER.warn(result, exception);
			if (onFinished != null) {
				onFinished.accept(false, result);
			}
			return;
		}
		clearModel();
		model = newModel;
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
		Path path = resolvePropPath(gameDirectory, fileName);
		long size = Files.size(path);
		if (size <= 0 || size > MAX_BYTES) {
			throw new IOException("prop must be between 1 byte and 64 MiB");
		}
		byte[] data = Files.readAllBytes(path);
		JsonObject json = readJson(path, data);
		validateSelfContained(json);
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

	private static Path resolvePropPath(Path gameDirectory, String fileName) throws IOException {
		if (fileName == null || fileName.isBlank()) {
			throw new IOException("prop file is empty");
		}
		Path relative;
		try {
			relative = Path.of(fileName.trim());
		} catch (InvalidPathException exception) {
			throw new IOException("invalid prop path", exception);
		}
		String lower = relative.toString().toLowerCase(Locale.ROOT);
		if (relative.isAbsolute() || !(lower.endsWith(".glb") || lower.endsWith(".gltf") || lower.endsWith(".vrm"))) {
			throw new IOException("only relative .glb, .gltf, or .vrm prop paths are allowed");
		}
		Path realGameRoot = gameDirectory.toAbsolutePath().normalize().toRealPath();
		Path celerant = realGameRoot.resolve("celerant");
		if (Files.isSymbolicLink(celerant)) {
			throw new IOException("celerant directory may not be a symbolic link");
		}
		Files.createDirectories(celerant);
		Path propRoot = celerant.resolve("props");
		if (Files.isSymbolicLink(propRoot)) {
			throw new IOException("prop directory may not be a symbolic link");
		}
		Files.createDirectories(propRoot);
		Path realPropRoot = propRoot.toRealPath();
		if (!realPropRoot.startsWith(realGameRoot)) {
			throw new IOException("prop directory escapes the game directory");
		}
		Path candidate = realPropRoot.resolve(relative).normalize();
		if (!candidate.startsWith(realPropRoot)) {
			throw new IOException("prop path escapes celerant/props");
		}
		Path realPath = candidate.toRealPath();
		if (!realPath.startsWith(realPropRoot) || !Files.isRegularFile(realPath, LinkOption.NOFOLLOW_LINKS)) {
			throw new IOException("prop is not a regular file inside celerant/props");
		}
		return realPath;
	}

	private static JsonObject readJson(Path path, byte[] data) throws IOException {
		String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
		if (name.endsWith(".gltf")) {
			JsonElement root = JsonParser.parseString(new String(data, StandardCharsets.UTF_8));
			if (!root.isJsonObject()) {
				throw new IOException("glTF JSON root is not an object");
			}
			return root.getAsJsonObject();
		}
		if (data.length < 20) {
			throw new IOException("not a GLB/VRM file");
		}
		ByteBuffer header = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
		if (header.getInt(0) != GLB_MAGIC || header.getInt(4) != 2
			|| Integer.toUnsignedLong(header.getInt(8)) != data.length) {
			throw new IOException("invalid GLB 2.0 header");
		}
		int jsonLength = header.getInt(12);
		if (jsonLength < 2 || header.getInt(16) != GLB_JSON || jsonLength > data.length - 20) {
			throw new IOException("invalid GLB JSON chunk");
		}
		int jsonEnd = 20 + jsonLength;
		while (jsonEnd > 20 && (data[jsonEnd - 1] == 0 || Character.isWhitespace(data[jsonEnd - 1]))) {
			jsonEnd--;
		}
		JsonElement root = JsonParser.parseString(new String(data, 20, jsonEnd - 20, StandardCharsets.UTF_8));
		if (!root.isJsonObject()) {
			throw new IOException("GLB JSON root is not an object");
		}
		return root.getAsJsonObject();
	}

	private static void validateSelfContained(JsonObject root) throws IOException {
		if (root.has("extensionsRequired") && root.get("extensionsRequired").isJsonArray()) {
			JsonArray required = root.getAsJsonArray("extensionsRequired");
			for (JsonElement element : required) {
				if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
					throw new IOException("invalid required glTF extension name");
				}
				String extension = element.getAsString();
				if (!SUPPORTED_REQUIRED_EXTENSIONS.contains(extension)) {
					throw new IOException("unsupported required glTF extension: " + extension);
				}
			}
		}
		validateResources(root, "buffers");
		validateResources(root, "images");
	}

	private static void validateResources(JsonObject root, String key) throws IOException {
		if (!root.has(key) || !root.get(key).isJsonArray()) {
			return;
		}
		for (JsonElement element : root.getAsJsonArray(key)) {
			if (!element.isJsonObject()) {
				throw new IOException("invalid glTF resource entry");
			}
			JsonObject resource = element.getAsJsonObject();
			if (resource.has("uri") && resource.get("uri").isJsonPrimitive()) {
				String uri = resource.get("uri").getAsString();
				if (!uri.startsWith("data:")) {
					throw new IOException("external glTF resources are not allowed");
				}
			}
		}
	}

	private record ParsedProp(Path path, GltfModel gltfModel, int sceneIndex) {
	}
}
