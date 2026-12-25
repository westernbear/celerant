package io.github.westernbear.celerant.client;

import io.github.westernbear.celerant.client.mixin.MinecraftAccessor;
import io.github.westernbear.celerant.loco.HumanoidSolver;
import io.github.westernbear.celerant.loco.MotionDirector;
import io.github.westernbear.celerant.loco.MotionInput;
import io.github.westernbear.celerant.loco.MotionInput.Seat;
import io.github.westernbear.celerant.loco.MotionInput.Tool;
import io.github.westernbear.celerant.loco.MotionInput.Use;
import io.github.westernbear.celerant.loco.MotionPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Reads the player and the world around them for the {@link MotionDirector}. One instance per loaded avatar. */
final class AvatarMotion {
	private static final double SIGHT = 6.0;
	private static final double WARMTH = 2.6;
	private static final int SCAN_TICKS = 5;

	private final MotionInput in = new MotionInput();
	private final MotionDirector director = new MotionDirector();
	private int lastHurt;
	private float hurtTime = Float.POSITIVE_INFINITY;
	private int scannedTick = -SCAN_TICKS;
	private LivingEntity focus;

	float stillness() {
		return director.stillness();
	}

	MotionPose sample(AbstractClientPlayer player, AvatarRenderState state, HumanoidSolver body, float modelScale,
		boolean firstPerson) {
		Minecraft client = Minecraft.getInstance();
		Level level = player.level();
		float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		in.dt = Math.min(0.1F, client.getDeltaTracker().getGameTimeDeltaTicks() / 20.0F);
		in.time = state.ageInTicks / 20.0F;
		in.firstPerson = firstPerson;
		in.scale = state.scale * modelScale;
		in.ground = (x, top, bottom, z) -> {
			BlockHitResult hit = level.clip(new ClipContext(new Vec3(x, top, z), new Vec3(x, bottom, z),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			return hit.getType() == HitResult.Type.MISS || hit.isInside() ? Double.NaN : hit.getLocation().y;
		};
		place(player, state);
		movement(player, state, level);
		seat(player, state, partial);
		hands(player, state, client);
		hurt(player);
		// A respawned or teleported player starts counting ticks again.
		if (player.tickCount - scannedTick >= SCAN_TICKS || player.tickCount < scannedTick) {
			scannedTick = player.tickCount;
			scan(player, level);
		}
		in.hasFocus = focus != null && focus.isAlive();
		if (in.hasFocus) {
			Vec3 eyes = focus.getEyePosition(partial);
			in.focusX = eyes.x;
			in.focusY = eyes.y;
			in.focusZ = eyes.z;
		}
		return director.update(in, body);
	}

	private void place(AbstractClientPlayer player, AvatarRenderState state) {
		in.x = state.x;
		in.y = state.y;
		in.z = state.z;
		// Vanilla lowers a sneaking player by two model pixels; the first-person view hangs from the camera instead.
		in.drawnLower = state.isCrouching && !in.firstPerson ? -0.125F * state.scale : 0.0F;
		in.bodyYaw = state.bodyRot;
		in.lookYaw = (float) Math.toRadians(state.yRot);
		in.lookPitch = (float) Math.toRadians(state.xRot);
		float step = 1.0F - (float) Math.exp(-25.0F * in.dt);
		// Real displacement; the motion vector already has the friction of the next tick taken off.
		in.vx += ((float) (player.getX() - player.xo) * 20.0F - in.vx) * step;
		in.vy += ((float) (player.getY() - player.yo) * 20.0F - in.vy) * step;
		in.vz += ((float) (player.getZ() - player.zo) * 20.0F - in.vz) * step;
	}

	private void movement(AbstractClientPlayer player, AvatarRenderState state, Level level) {
		boolean flying = player.getAbilities().flying;
		in.grounded = player.onGround();
		in.crouching = state.isCrouching;
		in.inWater = state.isInWater;
		in.waterDepth = (float) player.getFluidHeight(FluidTags.WATER);
		in.underwater = in.inWater && level.getFluidState(BlockPos.containing(player.getX(), player.getY() + 1.3,
			player.getZ())).is(FluidTags.WATER);
		in.swimming = state.isVisuallySwimming && state.isInWater;
		in.crawling = state.isVisuallySwimming && !state.isInWater;
		in.gliding = state.isFallFlying;
		in.hovering = flying && !player.onGround();
		in.sleeping = state.hasPose(Pose.SLEEPING);
		in.spinning = state.isAutoSpinAttack;
		in.dead = state.deathTime > 0.0F;
		in.cold = player.getPercentFrozen();
		in.pushing = player.horizontalCollision && player.zza > 0.1F && player.onGround()
			&& Math.hypot(in.vx, in.vz) < 0.5;
		in.climbing = player.onClimbable() && !player.onGround() && !flying;
		in.wallYaw = in.climbing ? wallYaw(player, level) : Float.NaN;
	}

	/** Direction of the wall behind a ladder or vine, or NaN when it hangs free. */
	private static float wallYaw(AbstractClientPlayer player, Level level) {
		BlockPos pos = player.getLastClimbablePos().orElse(player.blockPosition());
		BlockState block = level.getBlockState(pos);
		if (block.getBlock() instanceof LadderBlock) {
			return block.getValue(LadderBlock.FACING).getOpposite().toYRot();
		}
		float best = Float.NaN;
		if (block.getBlock() instanceof VineBlock) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				if (block.getValue(VineBlock.getPropertyForFace(side)) && (Float.isNaN(best)
					|| Mth.degreesDifferenceAbs(side.toYRot(), player.yBodyRot)
						< Mth.degreesDifferenceAbs(best, player.yBodyRot))) {
					best = side.toYRot();
				}
			}
		}
		return best;
	}

	private void seat(AbstractClientPlayer player, AvatarRenderState state, float partial) {
		Entity vehicle = player.getVehicle();
		in.paddle[0] = Float.NaN;
		in.paddle[1] = Float.NaN;
		if (!state.isPassenger || vehicle == null) {
			in.seat = Seat.NONE;
			return;
		}
		in.seat = vehicle instanceof AbstractBoat ? Seat.BOAT
			: vehicle instanceof LivingEntity ? Seat.SADDLE : Seat.CHAIR;
		in.seatHeight = 0.6F * state.scale;
		in.seatSpeed = (float) Math.hypot(vehicle.getX() - vehicle.xo, vehicle.getZ() - vehicle.zo) * 20.0F;
		if (vehicle instanceof AbstractBoat boat) {
			for (int side = 0; side < 2; side++) {
				if (boat.getPaddleState(side)) {
					in.paddle[side] = boat.getRowingTime(side, partial);
				}
			}
		}
	}

	private void hands(AbstractClientPlayer player, AvatarRenderState state, Minecraft client) {
		in.mainRight = state.mainArm == HumanoidArm.RIGHT;
		in.useTime = state.ticksUsingItem / 20.0F;
		boolean fished = false;
		for (HumanoidArm arm : HumanoidArm.values()) {
			int side = arm == HumanoidArm.LEFT ? 0 : 1;
			ItemStack stack = arm == HumanoidArm.LEFT ? state.leftHandItemStack : state.rightHandItemStack;
			in.tool[side] = tool(stack);
			in.use[side] = use(state, arm, stack);
			if (in.use[side] == Use.NONE && !fished && player.fishing != null && stack.is(Items.FISHING_ROD)) {
				in.use[side] = Use.FISH;
				fished = true;
			}
		}
		in.swinging = state.currentSwing != null;
		in.swing = state.swingAnimation;
		if (in.swinging) {
			in.swingRight = state.currentSwing.hand().asArm(state.mainArm) == HumanoidArm.RIGHT;
		}
		in.reaching = ((MinecraftAccessor) client).celerant$rightClickDelay() > 0;
		in.mining = client.gameMode != null && client.gameMode.isDestroying();
		HitResult aim = client.hitResult;
		in.hasAim = aim != null && aim.getType() != HitResult.Type.MISS;
		if (in.hasAim) {
			in.aimX = aim.getLocation().x;
			in.aimY = aim.getLocation().y;
			in.aimZ = aim.getLocation().z;
		}
	}

	private static Use use(AvatarRenderState state, HumanoidArm arm, ItemStack stack) {
		HumanoidModel.ArmPose pose = arm == HumanoidArm.LEFT ? state.leftArmPose : state.rightArmPose;
		if (pose == HumanoidModel.ArmPose.CROSSBOW_HOLD) {
			return Use.CROSSBOW_AIM;
		}
		if (!state.isUsingItem || state.useItemHand.asArm(state.mainArm) != arm) {
			return Use.NONE;
		}
		return switch (stack.getUseAnimation()) {
			case BOW -> Use.BOW;
			case CROSSBOW -> Use.CROSSBOW_LOAD;
			case TRIDENT -> Use.TRIDENT;
			case BLOCK -> Use.SHIELD;
			case SPYGLASS -> Use.SPYGLASS;
			case TOOT_HORN -> Use.HORN;
			case BRUSH -> Use.BRUSH;
			case SPEAR -> Use.SPEAR;
			case EAT, DRINK -> Use.EAT;
			default -> Use.NONE;
		};
	}

	private static Tool tool(ItemStack stack) {
		if (stack.isEmpty()) {
			return Tool.NONE;
		}
		if (stack.is(ItemTags.SWORDS) || stack.is(Items.MACE)) {
			return Tool.BLADE;
		}
		if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.HOES)) {
			return Tool.PICKAXE;
		}
		if (stack.is(ItemTags.AXES)) {
			return Tool.AXE;
		}
		if (stack.is(ItemTags.SHOVELS)) {
			return Tool.SHOVEL;
		}
		if (stack.is(ItemTags.SPEARS) || stack.is(Items.TRIDENT)) {
			return Tool.SPEAR;
		}
		return stack.getItem() instanceof BlockItem block && block.getBlock().defaultBlockState().getLightEmission() > 6
			? Tool.LIGHT : Tool.ITEM;
	}

	private void hurt(AbstractClientPlayer player) {
		hurtTime = player.hurtTime > lastHurt ? 0.0F : hurtTime + in.dt;
		lastHurt = player.hurtTime;
		in.hurtTime = hurtTime;
		// The game keeps the angle of the blow from the +x axis; 90 degrees is straight ahead.
		in.hurtYaw = (float) Math.toRadians(player.getHurtDir() - 90.0F);
	}

	private void scan(AbstractClientPlayer player, Level level) {
		in.hasFire = false;
		focus = null;
		if (Math.hypot(in.vx, in.vz) > 0.5) {
			return;
		}
		BlockPos feet = player.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 1, 2))) {
			BlockState block = level.getBlockState(pos);
			boolean burning = block.getBlock() instanceof BaseFireBlock || (block.is(BlockTags.CAMPFIRES)
				|| block.getLightEmission() >= 13) && block.getOptionalValue(BlockStateProperties.LIT).orElse(false);
			double dx = pos.getX() + 0.5 - player.getX();
			double dz = pos.getZ() + 0.5 - player.getZ();
			double distance = Math.hypot(dx, dz);
			if (burning && distance < WARMTH && ahead(player, dx, dz) > 0.6 * distance) {
				in.hasFire = true;
				break;
			}
		}
		double nearest = SIGHT * SIGHT;
		for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SIGHT),
			entity -> entity != player && entity.isAlive() && !entity.isInvisible() && !(entity instanceof ArmorStand))) {
			double dx = other.getX() - player.getX();
			double dz = other.getZ() - player.getZ();
			double distance = player.distanceToSqr(other);
			if (distance < nearest && ahead(player, dx, dz) > 0.2 * Math.hypot(dx, dz)) {
				nearest = distance;
				focus = other;
			}
		}
	}

	private static double ahead(AbstractClientPlayer player, double dx, double dz) {
		double yaw = Math.toRadians(player.yBodyRot);
		return -dx * Math.sin(yaw) + dz * Math.cos(yaw);
	}
}
