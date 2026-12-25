package io.github.westernbear.celerant.client.mixin;

import io.github.westernbear.celerant.client.AvatarMotionSheet;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraGameTestMixin {
	@Shadow
	private Entity entity;

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(Vec3 position);

	/** The motion sheet needs side views, which no vanilla camera mode offers while the player keeps control. */
	@Inject(method = "alignWithEntity", at = @At("RETURN"))
	private void celerant$orbit(float partialTicks, CallbackInfo callbackInfo) {
		float yaw = AvatarMotionSheet.orbitYaw;
		if (Float.isNaN(yaw) || entity == null) {
			return;
		}
		setRotation(yaw, AvatarMotionSheet.orbitPitch);
		Vec3 target = entity.getPosition(partialTicks).add(0.0, AvatarMotionSheet.orbitHeight, 0.0);
		setPosition(target.subtract(Vec3.directionFromRotation(AvatarMotionSheet.orbitPitch, yaw)
			.scale(AvatarMotionSheet.orbitDistance)));
	}
}
