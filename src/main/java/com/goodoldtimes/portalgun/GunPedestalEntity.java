package com.goodoldtimes.portalgun;

import com.goodoldtimes.portalgun.rule.HitCounter;
import com.goodoldtimes.portalgun.rule.PedestalRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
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

	/** Its items appear this far from its feet on each axis, plus up to {@link #DROP_SPREAD}. */
	private static final double DROP_OFFSET = 0.15;
	private static final double DROP_SPREAD = 0.7;
	/** Ticks before its items can be picked up. */
	private static final int DROP_PICKUP_DELAY = 10;

	private static final String GUN_TAG = "gun";
	private static final String OWNER_TAG = "owner";
	private static final String FIRING_TAG = "firing";
	private static final String FIRING_TIMER_TAG = "firing_timer";

	/** Who stored the gun, for a gun with one pair per player; empty with no gun. */
	private String owner = "";
	private boolean firing;
	private int firingTimer;
	private final HitCounter hits = new HitCounter(PedestalRule.HITS, PedestalRule.HIT_WINDOW);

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

	/**
	 * It never moves by itself: no gravity, no push. Without its support it drops; a full block in one
	 * of its two cells removes it, gun and all.
	 */
	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		BlockPos cell = blockPosition();
		if (!holdsUp(level, cell.below())) {
			drop(level);
			return;
		}
		if (level.getBlockState(cell).isSolidRender() || level.getBlockState(cell.above()).isSolidRender()) {
			discard();
			return;
		}
		hits.tick();
	}

	/** A full opaque block, or one the game takes for solid though it is a little lower (soul sand, a whole cube in 1.2.5). */
	private static boolean holdsUp(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isSolidRender() || state.isRedstoneConductor(level, pos);
	}

	/** A gun in the hand goes on an empty pedestal; any click takes a stored gun back. */
	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		ItemStack held = player.getItemInHand(hand);
		if (!gun().isEmpty()) {
			return level().isClientSide() || giveGun(player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (!(held.getItem() instanceof PortalGunItem)) {
			return InteractionResult.PASS;
		}
		// On both sides: a client that still saw the gun in the hand would ask for a shot with the same click.
		entityData.set(GUN, held.copy());
		owner = player.getName().getString();
		player.setItemInHand(hand, ItemStack.EMPTY);
		return InteractionResult.SUCCESS;
	}

	/** A player whose eyes are closer than {@link PedestalRule#GIVE_DISTANCE} takes the gun. */
	@Override
	public void playerTouch(Player player) {
		if (!level().isClientSide() && PedestalRule.gives(!gun().isEmpty(), (float) position().distanceTo(player.getEyePosition()))) {
			giveGun(player);
		}
	}

	/** The gun goes to the player's inventory and the firing cycle stops; false, with nothing changed, when there is no room. */
	private boolean giveGun(Player player) {
		if (!player.getInventory().add(gun().copy())) {
			return false;
		}
		entityData.set(GUN, ItemStack.EMPTY);
		owner = "";
		firing = false;
		return true;
	}

	/** A blow of a player's hand takes the stored gun. Any other damage is a hit: smoke, and the last quick one knocks it down. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		if (isInvulnerableToBase(source)) {
			return false;
		}
		if (!gun().isEmpty() && source.getDirectEntity() instanceof Player player) {
			return giveGun(player);
		}
		if (amount <= 0.0F) {
			return false;
		}
		if (hits.hit()) {
			drop(level);
		} else {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.0, getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		}
		return true;
	}

	/** It becomes its item, beside the stored gun. */
	private void drop(ServerLevel level) {
		discard();
		dropStack(level, new ItemStack(PortalGunGear.PEDESTAL_ITEM));
		if (!gun().isEmpty()) {
			dropStack(level, gun().copy());
		}
	}

	private void dropStack(ServerLevel level, ItemStack stack) {
		ItemEntity item = new ItemEntity(level, getX() + dropOffset(), getY() + dropOffset(), getZ() + dropOffset(), stack);
		item.setPickUpDelay(DROP_PICKUP_DELAY);
		level.addFreshEntity(item);
	}

	private double dropOffset() {
		return DROP_OFFSET + random.nextFloat() * DROP_SPREAD;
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
