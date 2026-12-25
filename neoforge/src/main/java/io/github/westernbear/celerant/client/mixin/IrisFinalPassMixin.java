package io.github.westernbear.celerant.client.mixin;

import io.github.westernbear.celerant.client.toon.ToonShader;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.targets.RenderTargets;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = IrisRenderingPipeline.class, remap = false)
public abstract class IrisFinalPassMixin {
	@Shadow
	@Final
	private RenderTargets renderTargets;

	@Inject(method = "finalizeLevelRendering", at = @At("RETURN"), require = 1)
	private void celerant$renderToonShader(CallbackInfo ci) {
		// depthtex1: the scene without its translucent surfaces, which every pack gets from Iris.
		ToonShader.renderFinalPass(renderTargets.getDepthTextureView(1));
	}
}
