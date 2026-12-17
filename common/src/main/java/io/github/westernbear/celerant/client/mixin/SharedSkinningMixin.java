package io.github.westernbear.celerant.client.mixin;

import de.javagl.jgltf.model.MeshModel;
import de.javagl.jgltf.model.NodeModel;
import de.javagl.jgltf.model.SkinModel;
import io.github.westernbear.celerant.client.SharedSkinning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Optional fast path for MCglTF 26.3-2.5.4. Use exact descriptors and no
 * shadows: missing classes or changed signatures leave the original path alone.
 * Only share CPU geometry. GPU resident buffers and toon tangents may be
 * material-specific and must retain their original identity.
 */
@Pseudo
@Mixin(targets = "com.modularmods.mcgltf.RenderedGltfModel$Primitive", remap = false)
abstract class SharedSkinningMixin {
	@Unique private SharedSkinning.Slot celerant$slot;
	@Unique private static final String DEFORM = "deform(Lcom/modularmods/mcgltf/RenderedGltfModel$SkinPalette;[FZZ)"
		+ "Lcom/modularmods/mcgltf/RenderedGltfModel$DeformedGeometry;";

	@Inject(method = "<init>(Lde/javagl/jgltf/model/NodeModel;Lde/javagl/jgltf/model/MeshModel;"
		+ "Lde/javagl/jgltf/model/SkinModel;I[I[F[F[F[F[F[[F[[FLcom/modularmods/mcgltf/ToonShaderGeometry;"
		+ "ZI[I[FLcom/modularmods/mcgltf/RenderedGltfModel$PreparedMaterial;)V",
		at = @At("RETURN"), require = 0, expect = 0)
	private void celerant$register(NodeModel node, MeshModel mesh, SkinModel skin, int vertices, int[] indices,
		float[] positions, float[] normals, float[] uv, float[] backUv, float[] colors,
		float[][] morphPositions, float[][] morphNormals, @Coerce Object toonGeometry, boolean generateSmooth,
		int influences, int[] joints, float[] weights, @Coerce Object material, CallbackInfo ci) {
		if (skin != null && toonGeometry == null) {
			celerant$slot = SharedSkinning.register(node, vertices, positions, normals,
				morphPositions, morphNormals, influences, joints, weights);
		}
	}

	@Inject(method = DEFORM, at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
	private void celerant$reuse(@Coerce Object palette, float[] weights, boolean gpu, boolean morph,
		CallbackInfoReturnable<Object> cir) {
		if (celerant$slot != null && !gpu && palette != null) {
			Object geometry = celerant$slot.lookup(palette, weights);
			if (geometry != null) {
				cir.setReturnValue(geometry);
			}
		}
	}

	@Inject(method = DEFORM, at = @At("RETURN"), require = 0, expect = 0)
	private void celerant$remember(@Coerce Object palette, float[] weights, boolean gpu, boolean morph,
		CallbackInfoReturnable<Object> cir) {
		if (celerant$slot != null && !gpu && palette != null) {
			celerant$slot.remember(palette, weights, cir.getReturnValue());
		}
	}
}
