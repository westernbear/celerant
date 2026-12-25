package io.github.westernbear.celerant.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.modularmods.mcgltf.RenderedGltfModel;
import com.modularmods.mcgltf.ToonAssetGenerator;

import de.javagl.jgltf.model.GltfModel;
import de.javagl.jgltf.model.MeshModel;
import de.javagl.jgltf.model.MeshPrimitiveModel;
import de.javagl.jgltf.model.NodeModel;
import de.javagl.jgltf.model.io.GltfModelReader;
import io.github.westernbear.celerant.Celerant;
import io.github.westernbear.celerant.client.physics.BoneClothSimulator;
import io.github.westernbear.celerant.client.physics.VrmSpringBoneParser;
import io.github.westernbear.celerant.client.toon.ToonStyleProfile;

/**
 * Reads a VRM 0.x or 1.0 file into plain data: path and container checks, humanoid bones,
 * expressions and first-person rules. Touches no render or game state, so it runs on the loader
 * thread; {@link VrmRuntime} turns the result into a live avatar.
 */
final class VrmReader {

	private static final int MAX_MEGABYTES = 256;
	private static final Set<String> SUPPORTED_REQUIRED_EXTENSIONS = Set.of(
		"VRM",
		"VRMC_vrm",
		"VRMC_springBone",
		"VRMC_materials_mtoon",
		"KHR_materials_unlit",
		"KHR_mesh_quantization"
	);

	private VrmReader() {
	}

	static ParsedModel read(Path gameDirectory, String fileName) {
		try {
			return readResolvedModel(ModelFiles.resolve(gameDirectory, "model", fileName, ".vrm"));
		} catch (IOException | RuntimeException exception) {
			throw new IllegalStateException(exception.getMessage(), exception);
		}
	}

	static ParsedModel read(Path path) {
		try {
			return readResolvedModel(resolveSelectedModelPath(path));
		} catch (IOException | RuntimeException exception) {
			throw new IllegalStateException(exception.getMessage(), exception);
		}
	}

	/**
	 * Derives the sidecar the first time a model is loaded. Derivation only reads
	 * the model and writes new files, so a failure leaves a model without generated
	 * toon data (the neutral fallback) rather than blocking the load.
	 */
	static Path sidecarFor(Path path) {
		return path.resolveSibling(path.getFileName() + ".toon.json");
	}

	private static void ensureToonProfile(Path path) {
		Path profile = sidecarFor(path);
		try {
			if (!Files.isRegularFile(profile)) {
				String name = path.getFileName().toString();
				String stem = name.substring(0, name.length() - ".vrm".length()).toLowerCase(Locale.ROOT);
				Celerant.LOGGER.info("Deriving Toon assets for {} automatically", name);
				ToonAssetGenerator.generate(path, path.getParent(), stem + "-toon", profile);
			}
			ToonStyleProfile.restoreBaseline(profile);
		} catch (IOException | RuntimeException exception) {
			Celerant.LOGGER.warn("Could not prepare Toon assets for {}", path.getFileName(), exception);
		}
	}

	private static ParsedModel readResolvedModel(Path path) throws IOException {
		byte[] data = ModelFiles.read(path, "model", MAX_MEGABYTES);
		JsonObject json = ModelFiles.glbJson(data);
		requireVrm(json);
		ModelFiles.requireSelfContained(json, SUPPORTED_REQUIRED_EXTENSIONS);
		RawExpressions rawExpressions = parseRawExpressions(json);
		Map<String, Integer> humanoid = parseHumanoid(json);
		RawFirstPerson rawFirstPerson = parseFirstPerson(json);
		GltfModel gltfModel = new GltfModelReader().readWithoutReferences(new ByteArrayInputStream(data));
		if (gltfModel.getSceneModels().isEmpty()) {
			throw new IOException("VRM has no renderable scene");
		}
		int sceneIndex = integer(json, "scene", 0);
		if (sceneIndex < 0 || sceneIndex >= gltfModel.getSceneModels().size()) {
			throw new IOException("VRM default scene index is out of range");
		}
		for (Map.Entry<String, Integer> bone : humanoid.entrySet()) {
			if (bone.getValue() >= gltfModel.getNodeModels().size()) {
				throw new IOException("VRM humanoid bone " + bone.getKey() + " has an invalid node index");
			}
		}
		Map<String, VrmExpression> expressions = resolveExpressions(gltfModel, rawExpressions);
		RenderViews renderViews = resolveRenderViews(gltfModel, humanoid, rawFirstPerson);
		BoneClothSimulator springBones =
			VrmSpringBoneParser.parse(json, gltfModel, humanoid);
		ensureToonProfile(path);
		return new ParsedModel(path, data.length, gltfModel, expressions, humanoid, renderViews, sceneIndex,
			rawExpressions.version(), "0.x".equals(rawExpressions.version()), springBones);
	}

	private static Path resolveSelectedModelPath(Path path) throws IOException {
		if (path == null || !path.toString().toLowerCase(Locale.ROOT).endsWith(".vrm")) {
			throw new IOException("only .vrm files are allowed");
		}
		Path realPath = path.toAbsolutePath().normalize().toRealPath();
		if (!realPath.toString().toLowerCase(Locale.ROOT).endsWith(".vrm")
			|| !Files.isRegularFile(realPath, LinkOption.NOFOLLOW_LINKS)) {
			throw new IOException("model is not a regular .vrm file");
		}
		return realPath;
	}

	private static void requireVrm(JsonObject root) throws IOException {
		JsonObject extensions = object(root, "extensions");
		if (object(extensions, "VRM") == null && object(extensions, "VRMC_vrm") == null) {
			throw new IOException("file does not contain a VRM 0.x or VRM 1.0 extension");
		}
	}

	static Map<String, Integer> parseHumanoid(JsonObject root) throws IOException {
		JsonObject extensions = object(root, "extensions");
		JsonObject vrm1 = object(extensions, "VRMC_vrm");
		LinkedHashMap<String, Integer> bones = new LinkedHashMap<>();
		if (vrm1 != null) {
			JsonObject humanBones = object(object(vrm1, "humanoid"), "humanBones");
			if (humanBones != null) {
				for (Map.Entry<String, JsonElement> entry : humanBones.entrySet()) {
					JsonObject bone = entry.getValue().isJsonObject() ? entry.getValue().getAsJsonObject() : null;
					addHumanoidBone(bones, entry.getKey(), integer(bone, "node", -1));
				}
			}
		} else {
			JsonArray humanBones = array(object(object(extensions, "VRM"), "humanoid"), "humanBones");
			if (humanBones != null) {
				for (JsonElement element : humanBones) {
					JsonObject bone = element.isJsonObject() ? element.getAsJsonObject() : null;
					addHumanoidBone(bones, string(bone, "bone"), integer(bone, "node", -1));
				}
			}
		}

		HashSet<Integer> nodes = new HashSet<>();
		for (Map.Entry<String, Integer> bone : bones.entrySet()) {
			if (!nodes.add(bone.getValue())) {
				throw new IOException("VRM humanoid maps more than one bone to node " + bone.getValue());
			}
		}
		return Map.copyOf(bones);
	}

	private static void addHumanoidBone(Map<String, Integer> output, String name, int node) throws IOException {
		if (name == null || name.isBlank() || node < 0) {
			return;
		}
		if (output.putIfAbsent(name, node) != null) {
			throw new IOException("VRM humanoid contains duplicate bone " + name);
		}
	}

	static RawFirstPerson parseFirstPerson(JsonObject root) throws IOException {
		JsonObject extensions = object(root, "extensions");
		JsonObject vrm1 = object(extensions, "VRMC_vrm");
		boolean nodeIndexed = vrm1 != null;
		JsonObject firstPerson = object(nodeIndexed ? vrm1 : object(extensions, "VRM"), "firstPerson");
		int firstPersonBone = nodeIndexed ? -1 : integer(firstPerson, "firstPersonBone", -1);
		float[] offset = null;
		if (nodeIndexed) {
			// VRM 1.0 writes the eye position as a number array in glTF space.
			JsonArray rawOffset = array(object(vrm1, "lookAt"), "offsetFromHeadBone");
			if (rawOffset != null && rawOffset.size() == 3) {
				offset = new float[] {
					rawOffset.get(0).getAsFloat(), rawOffset.get(1).getAsFloat(), rawOffset.get(2).getAsFloat()
				};
			}
		} else {
			// VRM 0.x writes it as an object in Unity space, where z is mirrored.
			JsonObject rawOffset = object(firstPerson, "firstPersonBoneOffset");
			if (rawOffset != null) {
				offset = new float[] {
					decimal(rawOffset, "x", 0.0F), decimal(rawOffset, "y", 0.0F), -decimal(rawOffset, "z", 0.0F)
				};
			}
		}
		if (offset != null && !finite(offset)) {
			throw new IOException("VRM first-person bone offset is not finite");
		}
		JsonArray annotations = array(firstPerson, "meshAnnotations");
		LinkedHashMap<Integer, ViewType> result = new LinkedHashMap<>();
		if (annotations == null) {
			return new RawFirstPerson(nodeIndexed, firstPersonBone, offset, result);
		}

		String indexName = nodeIndexed ? "node" : "mesh";
		String typeName = nodeIndexed ? "type" : "firstPersonFlag";
		for (JsonElement element : annotations) {
			JsonObject annotation = element.isJsonObject() ? element.getAsJsonObject() : null;
			int index = integer(annotation, indexName, -1);
			String rawType = string(annotation, typeName);
			if (index < 0 || rawType == null) {
				throw new IOException("invalid VRM first-person mesh annotation");
			}
			ViewType type = switch (rawType.toLowerCase(Locale.ROOT)) {
				case "auto" -> ViewType.AUTO;
				case "both" -> ViewType.BOTH;
				case "firstpersononly" -> ViewType.FIRST_PERSON_ONLY;
				case "thirdpersononly" -> ViewType.THIRD_PERSON_ONLY;
				default -> throw new IOException("unsupported VRM first-person annotation type: " + rawType);
			};
			if (result.putIfAbsent(index, type) != null) {
				throw new IOException("duplicate VRM first-person annotation index " + index);
			}
		}
		return new RawFirstPerson(nodeIndexed, firstPersonBone, offset, result);
	}

	private static RenderViews resolveRenderViews(GltfModel model, Map<String, Integer> humanoid,
		RawFirstPerson raw) throws IOException {
		Set<NodeModel> hiddenJoints = identitySet();
		Integer headIndex = raw.firstPersonBone() >= 0 ? raw.firstPersonBone() : humanoid.get("head");
		FirstPersonAnchor firstPersonAnchor = null;
		if (headIndex != null) {
			if (headIndex >= model.getNodeModels().size()) {
				throw new IOException("VRM first-person bone index is out of range");
			}
			NodeModel head = model.getNodeModels().get(headIndex);
			collectDescendants(head, hiddenJoints);
			// Always anchor FP to the head (default offset 0). Without this, FP falls back to
			// foot-relative placement and draws the full body into the near plane (huge fill-rate hit).
			float[] offset = raw.offset() != null ? raw.offset() : new float[] {0.0F, 0.0F, 0.0F};
			firstPersonAnchor = new FirstPersonAnchor(head, offset);
			if (!finite(firstPersonAnchor.position())) {
				throw new IOException("VRM first-person camera anchor is not finite");
			}
		}
		Integer neckIndex = humanoid.get("neck");
		if (neckIndex != null) {
			// ponytail: the Minecraft eye camera exposes neck-weighted head seam triangles on common VRM0 exports.
			hiddenJoints.add(model.getNodeModels().get(neckIndex));
		}

		Set<NodeModel> firstOnlyNodes = identitySet();
		Set<NodeModel> thirdOnlyNodes = identitySet();
		Set<NodeModel> autoNodes = identitySet();
		Set<MeshModel> firstOnlyMeshes = identitySet();
		Set<MeshModel> thirdOnlyMeshes = identitySet();
		Set<MeshModel> autoMeshes = identitySet();
		if (raw.nodeIndexed()) {
			List<NodeModel> nodes = model.getNodeModels();
			IdentityHashMap<NodeModel, ViewType> types = new IdentityHashMap<>();
			for (NodeModel node : nodes) {
				if (!node.getMeshModels().isEmpty()) {
					types.put(node, ViewType.AUTO);
				}
			}
			for (Map.Entry<Integer, ViewType> annotation : raw.annotations().entrySet()) {
				if (annotation.getKey() >= nodes.size()) {
					throw new IOException("VRM first-person node index is out of range");
				}
				types.put(nodes.get(annotation.getKey()), annotation.getValue());
			}
			types.forEach((node, type) -> addViewType(type, node, firstOnlyNodes, thirdOnlyNodes, autoNodes));
		} else {
			List<MeshModel> meshes = model.getMeshModels();
			IdentityHashMap<MeshModel, ViewType> types = new IdentityHashMap<>();
			for (MeshModel mesh : meshes) {
				types.put(mesh, ViewType.AUTO);
			}
			for (Map.Entry<Integer, ViewType> annotation : raw.annotations().entrySet()) {
				if (annotation.getKey() >= meshes.size()) {
					throw new IOException("VRM first-person mesh index is out of range");
				}
				types.put(meshes.get(annotation.getKey()), annotation.getValue());
			}
			types.forEach((mesh, type) -> addViewType(type, mesh, firstOnlyMeshes, thirdOnlyMeshes, autoMeshes));
		}

		return new RenderViews(
			new RenderedGltfModel.RenderView(hiddenJoints, thirdOnlyNodes, thirdOnlyMeshes, autoNodes, autoMeshes),
			new RenderedGltfModel.RenderView(Set.of(), firstOnlyNodes, firstOnlyMeshes, Set.of(), Set.of()),
			firstPersonAnchor);
	}

	private static <T> void addViewType(ViewType type, T value, Set<T> firstOnly, Set<T> thirdOnly,
		Set<T> automatic) {
		switch (type) {
			case FIRST_PERSON_ONLY -> firstOnly.add(value);
			case THIRD_PERSON_ONLY -> thirdOnly.add(value);
			case AUTO -> automatic.add(value);
			case BOTH -> {
			}
		}
	}

	private static void collectDescendants(NodeModel node, Set<NodeModel> output) {
		if (!output.add(node)) {
			return;
		}
		for (NodeModel child : node.getChildren()) {
			collectDescendants(child, output);
		}
	}

	private static <T> Set<T> identitySet() {
		return Collections.newSetFromMap(new IdentityHashMap<>());
	}

	static RawExpressions parseRawExpressions(JsonObject root) {
		JsonObject extensions = object(root, "extensions");
		JsonObject vrm1 = object(extensions, "VRMC_vrm");
		if (vrm1 != null) {
			LinkedHashMap<String, RawExpression> expressions = new LinkedHashMap<>();
			JsonObject groups = object(vrm1, "expressions");
			parseVrm1Expressions(object(groups, "preset"), expressions);
			parseVrm1Expressions(object(groups, "custom"), expressions);
			return new RawExpressions("1.0", expressions);
		}

		LinkedHashMap<String, RawExpression> expressions = new LinkedHashMap<>();
		JsonObject vrm0 = object(extensions, "VRM");
		JsonObject master = object(vrm0, "blendShapeMaster");
		JsonArray groups = array(master, "blendShapeGroups");
		if (groups != null) {
			for (JsonElement element : groups) {
				if (!element.isJsonObject()) {
					continue;
				}
				JsonObject group = element.getAsJsonObject();
				String preset = string(group, "presetName");
				String name = preset == null || preset.isBlank() || "unknown".equalsIgnoreCase(preset)
					? string(group, "name") : preset;
				boolean binary = bool(group, "isBinary", false);
				List<RawBinding> bindings = new ArrayList<>();
				JsonArray binds = array(group, "binds");
				if (binds != null) {
					for (JsonElement bindElement : binds) {
						JsonObject bind = bindElement.isJsonObject() ? bindElement.getAsJsonObject() : null;
						int mesh = integer(bind, "mesh", -1);
						int target = integer(bind, "index", -1);
						float weight = decimal(bind, "weight", 0.0F) / 100.0F;
						if (mesh >= 0 && target >= 0) {
							bindings.add(new RawBinding(-1, mesh, target, clamp01(weight)));
						}
					}
				}
				addRawExpression(expressions, name, bindings, binary);
			}
		}
		return new RawExpressions("0.x", expressions);
	}

	private static void parseVrm1Expressions(JsonObject source, LinkedHashMap<String, RawExpression> output) {
		if (source == null) {
			return;
		}
		for (Map.Entry<String, JsonElement> entry : source.entrySet()) {
			if (!entry.getValue().isJsonObject()) {
				continue;
			}
			JsonObject expression = entry.getValue().getAsJsonObject();
			List<RawBinding> bindings = new ArrayList<>();
			JsonArray binds = array(expression, "morphTargetBinds");
			if (binds != null) {
				for (JsonElement bindElement : binds) {
					JsonObject bind = bindElement.isJsonObject() ? bindElement.getAsJsonObject() : null;
					int node = integer(bind, "node", -1);
					int target = integer(bind, "index", -1);
					float weight = decimal(bind, "weight", 0.0F);
					if (node >= 0 && target >= 0) {
						bindings.add(new RawBinding(node, -1, target, clamp01(weight)));
					}
				}
			}
			addRawExpression(output, entry.getKey(), bindings, bool(expression, "isBinary", false),
				overrideMode(expression, "overrideMouth"),
				overrideMode(expression, "overrideBlink"),
				overrideMode(expression, "overrideLookAt"));
		}
	}

	private static OverrideMode overrideMode(JsonObject expression, String key) {
		String value = string(expression, key);
		if (value == null) {
			return OverrideMode.NONE;
		}
		return switch (value.trim().toLowerCase(Locale.ROOT)) {
			case "block" -> OverrideMode.BLOCK;
			case "blend" -> OverrideMode.BLEND;
			default -> OverrideMode.NONE;
		};
	}

	private static void addRawExpression(LinkedHashMap<String, RawExpression> output, String name,
		List<RawBinding> bindings, boolean binary) {
		addRawExpression(output, name, bindings, binary, OverrideMode.NONE, OverrideMode.NONE, OverrideMode.NONE);
	}

	private static void addRawExpression(LinkedHashMap<String, RawExpression> output, String name,
		List<RawBinding> bindings, boolean binary, OverrideMode overrideMouth, OverrideMode overrideBlink,
		OverrideMode overrideLookAt) {
		if (name != null && !name.isBlank() && !bindings.isEmpty()) {
			output.putIfAbsent(normalizeName(name), new RawExpression(name, List.copyOf(bindings), binary,
				overrideMouth, overrideBlink, overrideLookAt));
		}
	}

	private static Map<String, VrmExpression> resolveExpressions(GltfModel model, RawExpressions raw) {
		LinkedHashMap<String, VrmExpression> resolved = new LinkedHashMap<>();
		List<NodeModel> nodes = model.getNodeModels();
		List<MeshModel> meshes = model.getMeshModels();
		for (Map.Entry<String, RawExpression> entry : raw.expressions().entrySet()) {
			List<MorphBinding> bindings = new ArrayList<>();
			for (RawBinding rawBinding : entry.getValue().bindings()) {
				if (rawBinding.node() >= 0 && rawBinding.node() < nodes.size()) {
					addResolvedBinding(bindings, nodes.get(rawBinding.node()), rawBinding);
				} else if (rawBinding.mesh() >= 0 && rawBinding.mesh() < meshes.size()) {
					MeshModel mesh = meshes.get(rawBinding.mesh());
					for (NodeModel node : nodes) {
						if (node.getMeshModels().contains(mesh)) {
							addResolvedBinding(bindings, node, rawBinding);
						}
					}
				}
			}
			if (!bindings.isEmpty()) {
				RawExpression rawExpression = entry.getValue();
				resolved.put(entry.getKey(), new VrmExpression(
					rawExpression.name(), List.copyOf(bindings), rawExpression.binary(),
					rawExpression.overrideMouth(), rawExpression.overrideBlink(), rawExpression.overrideLookAt()));
			}
		}
		return resolved;
	}

	private static void addResolvedBinding(List<MorphBinding> output, NodeModel node, RawBinding binding) {
		if (binding.target() < targetCount(node)) {
			output.add(new MorphBinding(node, binding.target(), binding.weight()));
		}
	}

	static int targetCount(NodeModel node) {
		int count = 0;
		for (MeshModel mesh : node.getMeshModels()) {
			if (mesh.getWeights() != null) {
				count = Math.max(count, mesh.getWeights().length);
			}
			for (MeshPrimitiveModel primitive : mesh.getMeshPrimitiveModels()) {
				count = Math.max(count, primitive.getTargets().size());
			}
		}
		return count;
	}

	static String normalizeName(String name) {
		return name.toLowerCase(Locale.ROOT);
	}

	static float clamp01(float value) {
		return Math.max(0.0F, Math.min(1.0F, value));
	}

	private static JsonObject object(JsonObject parent, String name) {
		if (parent == null) {
			return null;
		}
		JsonElement element = parent.get(name);
		return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
	}

	private static JsonArray array(JsonObject parent, String name) {
		if (parent == null) {
			return null;
		}
		JsonElement element = parent.get(name);
		return element != null && element.isJsonArray() ? element.getAsJsonArray() : null;
	}

	private static String string(JsonObject parent, String name) {
		if (parent == null) {
			return null;
		}
		JsonElement element = parent.get(name);
		return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()
			? element.getAsString() : null;
	}

	private static int integer(JsonObject parent, String name, int fallback) {
		if (parent == null) {
			return fallback;
		}
		JsonElement element = parent.get(name);
		try {
			return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()
				? element.getAsInt() : fallback;
		} catch (NumberFormatException exception) {
			return fallback;
		}
	}

	private static float decimal(JsonObject parent, String name, float fallback) {
		if (parent == null) {
			return fallback;
		}
		JsonElement element = parent.get(name);
		try {
			float value = element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()
				? element.getAsFloat() : fallback;
			return Float.isFinite(value) ? value : fallback;
		} catch (NumberFormatException exception) {
			return fallback;
		}
	}

	private static boolean bool(JsonObject parent, String name, boolean fallback) {
		if (parent == null) {
			return fallback;
		}
		JsonElement element = parent.get(name);
		return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()
			? element.getAsBoolean() : fallback;
	}

	static boolean finite(float[] values) {
		for (float value : values) {
			if (!Float.isFinite(value)) {
				return false;
			}
		}
		return true;
	}

	record ParsedModel(Path path, long fileSize, GltfModel gltfModel,
		Map<String, VrmExpression> expressions, Map<String, Integer> humanoid, RenderViews renderViews, int sceneIndex,
		String vrmVersion, boolean vrm0,
		BoneClothSimulator springBones) {
	}

	record RenderViews(RenderedGltfModel.RenderView firstPerson,
		RenderedGltfModel.RenderView thirdPerson, FirstPersonAnchor firstPersonAnchor) {
	}

	static final class FirstPersonAnchor {
		private final NodeModel bone;
		private final float[] offset;
		private final float[] transform = new float[16];
		private final float[] position = new float[3];

		FirstPersonAnchor(NodeModel bone, float[] offset) {
			this.bone = bone;
			this.offset = offset.clone();
		}

		float[] position() {
			float[] matrix = bone.computeGlobalTransform(transform);
			float x = offset[0];
			float y = offset[1];
			float z = offset[2];
			position[0] = matrix[0] * x + matrix[4] * y + matrix[8] * z + matrix[12];
			position[1] = matrix[1] * x + matrix[5] * y + matrix[9] * z + matrix[13];
			position[2] = matrix[2] * x + matrix[6] * y + matrix[10] * z + matrix[14];
			return position;
		}
	}

	record RawFirstPerson(boolean nodeIndexed, int firstPersonBone, float[] offset,
		LinkedHashMap<Integer, ViewType> annotations) {
	}

	enum ViewType {
		AUTO,
		BOTH,
		FIRST_PERSON_ONLY,
		THIRD_PERSON_ONLY
	}

	record VrmExpression(String name, List<MorphBinding> bindings, boolean binary,
		OverrideMode overrideMouth, OverrideMode overrideBlink, OverrideMode overrideLookAt) {
	}

	record MorphBinding(NodeModel node, int target, float weight) {
	}

	enum OverrideMode {
		NONE,
		BLOCK,
		BLEND
	}

	record RawExpressions(String version, LinkedHashMap<String, RawExpression> expressions) {
	}

	record RawExpression(String name, List<RawBinding> bindings, boolean binary,
		OverrideMode overrideMouth, OverrideMode overrideBlink, OverrideMode overrideLookAt) {
	}

	record RawBinding(int node, int mesh, int target, float weight) {
	}
}
