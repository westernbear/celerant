package io.github.westernbear.celerant.client;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import io.github.westernbear.celerant.client.mixin.LivingEntityRendererAccessor;
import io.github.westernbear.celerant.loco.MotionPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.HumanoidArm;

/** Draws what the player carries on the avatar: held items in the hands and wings on the back. One per avatar. */
final class AvatarGear {
	/** The vanilla player is drawn a little smaller than its model and stands 1.8 blocks tall. */
	private static final float VANILLA_SCALE = 0.9375F / 1.8F;

	/** How the game last aimed the item of each hand; kept while the hand comes down again. */
	private final Quaternionf[] aims = {new Quaternionf(), new Quaternionf()};

	/**
	 * @param poseStack model space of the avatar
	 * @param pose the motion driving the avatar, or null when it copies the vanilla arms
	 */
	void submit(AvatarRenderState state, PlayerModel player, PoseStack poseStack, SubmitNodeCollector collector,
		VrmRig rig, MotionPose pose) {
		float size = VANILLA_SCALE * rig.solver().height();
		aim(state, HumanoidArm.RIGHT, player.rightArm, aims[1], rig);
		aim(state, HumanoidArm.LEFT, player.leftArm, aims[0], rig);
		item(state, state.rightHandItemState, HumanoidArm.RIGHT, poseStack, collector, rig, pose, size);
		item(state, state.leftHandItemState, HumanoidArm.LEFT, poseStack, collector, rig, pose, size);
		wings(state, poseStack, collector, rig, size);
	}

	/** Item models are drawn for the arms of the game: a shield only faces the enemy as those arms hold it. */
	private static void aim(AvatarRenderState state, HumanoidArm side, ModelPart arm, Quaternionf out, VrmRig rig) {
		HumanoidModel.ArmPose use = state.getArmPose(side);
		boolean food = use == HumanoidModel.ArmPose.ITEM && state.ticksUsingItem(side) != 0.0F;
		if (food || use == HumanoidModel.ArmPose.SPYGLASS) {
			// These point at the face, wherever it looks: the top of food and bottles at the mouth.
			out.set(rig.turn("head"));
			if (rig.solver().flipped()) {
				out.rotateY((float) Math.PI);
			}
			out.rotateX((float) Math.PI / 2.0F + (food ? 0.2F : 0.0F)).rotateY(food ? 0.6F : 0.0F);
			return;
		}
		if (use == HumanoidModel.ArmPose.EMPTY || use == HumanoidModel.ArmPose.ITEM) {
			return;
		}
		// Vanilla models hang upside down, and items lie across the arm.
		out.rotationZ((float) Math.PI).rotateZYX(arm.zRot, arm.yRot, arm.xRot).rotateX((float) -Math.PI / 2.0F)
			.rotateY((float) Math.PI);
		if (rig.solver().flipped()) {
			out.rotateLocalY((float) Math.PI);
		}
	}

	private void item(AvatarRenderState state, ItemStackRenderState item, HumanoidArm arm, PoseStack poseStack,
		SubmitNodeCollector collector, VrmRig rig, MotionPose pose, float size) {
		if (item.isEmpty()) {
			return;
		}
		boolean left = arm == HumanoidArm.LEFT;
		poseStack.pushPose();
		Matrix4f grip = rig.grip(left, pose == null ? 0.0F : pose.itemTilt(left));
		poseStack.mulPose(grip.translationRotate(grip.getTranslation(new Vector3f()),
			grip.getUnnormalizedRotation(new Quaternionf()).slerp(aims[left ? 0 : 1],
				pose == null ? 0.0F : pose.itemAimed(left))));
		poseStack.scale(size, size, size);
		float used = state.ticksUsingItem(arm);
		if (used != 0.0F) {
			HumanoidModel.ArmPose armPose = left ? state.leftArmPose : state.rightArmPose;
			armPose.animateUseItem(state, poseStack, used, arm, left ? state.leftHandItemStack : state.rightHandItemStack);
		}
		item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
	}

	private static void wings(AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector collector, VrmRig rig,
		float size) {
		Minecraft client = Minecraft.getInstance();
		if (!state.chestEquipment.has(DataComponents.GLIDER) || client.player == null) {
			return;
		}
		var renderer = (LivingEntityRendererAccessor) client.getEntityRenderDispatcher().getRenderer(client.player);
		for (RenderLayer<?, ?> layer : renderer.celerant$layers()) {
			if (layer instanceof WingsLayer<?, ?> wings) {
				poseStack.pushPose();
				poseStack.mulPose(rig.back());
				// Vanilla models hang upside down.
				poseStack.scale(-size, -size, size);
				submit(wings, state, poseStack, collector);
				poseStack.popPose();
			}
		}
	}

	@SuppressWarnings({"rawtypes", "unchecked"})
	private static void submit(WingsLayer wings, AvatarRenderState state, PoseStack poseStack,
		SubmitNodeCollector collector) {
		wings.submit(poseStack, collector, state.lightCoords, state, state.yRot, state.xRot);
	}
}
