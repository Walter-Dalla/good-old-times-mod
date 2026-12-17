package com.goodoldtimes.portalgun;

import com.goodoldtimes.portalgun.rule.PedestalRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The gun pedestal ({@code docs/modpack/portal-gun-dispositivos.md}, section Pedestal): it holds a
 * portal gun and never leaves its place.
 *
 * <p>Saved besides what the game saves of every entity (the yaw is the entity's own): {@code gun},
 * the stored stack, absent when there is none; {@code owner}, the name of the player who stored it;
 * {@code firing} and {@code firing_timer}, the firing cycle.
 */
public class GunPedestalEntity extends Entity {
	private static final EntityDataAccessor<ItemStack> GUN = SynchedEntityData.defineId(GunPedestalEntity.class, EntityDataSerializers.ITEM_STACK);

	private static final String GUN_TAG = "gun";
	private static final String OWNER_TAG = "owner";
	private static final String FIRING_TAG = "firing";
	private static final String FIRING_TIMER_TAG = "firing_timer";

	/** Who stored the gun, for a gun with one pair per player; empty with no gun. */
	private String owner = "";
	private boolean firing;
	private int firingTimer;

	public GunPedestalEntity(EntityType<? extends GunPedestalEntity> type, Level level) {
		super(type, level);
	}

	/**
	 * The {@link PlacedDeviceItem.Placer} of the pedestal's item. On a snow layer the block under it
	 * is the support; a plant clicked in its own cell is no support.
	 */
	static boolean place(ServerLevel level, BlockPos cell, Direction face, UseOnContext context) {
		BlockPos clicked = context.getClickedPos();
		boolean onPlant = cell.equals(clicked) && !level.getBlockState(clicked).is(Blocks.SNOW);
		BlockPos below = cell.below();
		BlockState support = level.getBlockState(below);
		boolean solid = !onPlant && (support.isRedstoneConductor(level, below) || support.is(Blocks.GLOWSTONE));
		Vec3 spot = Vec3.atBottomCenterOf(cell);
		boolean occupied = !level.getEntitiesOfClass(GunPedestalEntity.class, AABB.ofSize(spot, 1.0, 1.0, 1.0),
				other -> other.distanceToSqr(spot) < PedestalRule.SPACING * PedestalRule.SPACING).isEmpty();
		if (!PedestalRule.canPlace(face == Direction.UP, solid, occupied, level.getBlockState(cell).isSolidRender(),
				level.getBlockState(cell.above()).isSolidRender())) {
			return false;
		}
		GunPedestalEntity pedestal = new GunPedestalEntity(PortalGunGear.PEDESTAL, level);
		pedestal.snapTo(spot.x, spot.y, spot.z, PedestalRule.yawAtPlacement(context.getRotation()), 0.0F);
		return level.addFreshEntity(pedestal);
	}

	/** The stored gun, empty when there is none; on both sides. Not to be changed. */
	public ItemStack gun() {
		return entityData.get(GUN);
	}

	/** It never moves by itself: no gravity, no push. A full block in one of its two cells removes it, gun and all. */
	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			BlockPos cell = blockPosition();
			if (level.getBlockState(cell).isSolidRender() || level.getBlockState(cell.above()).isSolidRender()) {
				discard();
			}
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public void push(double x, double y, double z) {
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public boolean isPushedByExplosions() {
		return false;
	}

	@Override
	public PushReaction getPistonPushReaction() {
		return PushReaction.IGNORE_ENTITY;
	}

	@Override
	public boolean canUsePortal(boolean allowPassengers) {
		return false;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(PortalGunGear.PEDESTAL_ITEM);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(GUN, ItemStack.EMPTY);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		if (!gun().isEmpty()) {
			output.store(GUN_TAG, ItemStack.CODEC, gun());
			output.putString(OWNER_TAG, owner);
		}
		output.putBoolean(FIRING_TAG, firing);
		output.putInt(FIRING_TIMER_TAG, firingTimer);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		entityData.set(GUN, input.read(GUN_TAG, ItemStack.CODEC).orElse(ItemStack.EMPTY));
		owner = input.getStringOr(OWNER_TAG, "");
		firing = input.getBooleanOr(FIRING_TAG, false);
		firingTimer = input.getIntOr(FIRING_TIMER_TAG, 0);
	}
}
