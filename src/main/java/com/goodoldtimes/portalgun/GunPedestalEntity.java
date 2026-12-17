package com.goodoldtimes.portalgun;

import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.HitCounter;
import com.goodoldtimes.portalgun.rule.PedestalRule;
import com.goodoldtimes.portalgun.rule.ProjectileRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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
 * portal gun, never leaves its place and, on redstone, turns and fires the gun
 * ({@link PedestalRule#step}). The shot leaves the opposite way of its yaw: the gun's barrel points
 * to yaw + 180.
 *
 * <p>Saved besides what the game saves of every entity (the yaw is the entity's own): {@code gun},
 * the stored stack, absent when there is none; {@code owner}, the name of the player who stored it;
 * {@code firing} and {@code firing_timer}, the firing cycle.
 *
 * <p>Once removed it neither takes, gives, drops nor fires anything: a list of entities made earlier
 * in the same tick may still hold it.
 */
public class GunPedestalEntity extends Entity {
	private static final EntityDataAccessor<ItemStack> GUN = SynchedEntityData.defineId(GunPedestalEntity.class, EntityDataSerializers.ITEM_STACK);
	/** The server's yaw, exact: the game sends an entity's yaw in steps of 1.4 degrees, too coarse for a slow turn. */
	private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(GunPedestalEntity.class, EntityDataSerializers.FLOAT);

	/** Height the shot leaves from, above its foot. */
	private static final double SHOT_HEIGHT = 1.25;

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
	/** On the client, the yaw at the last tick. */
	private float lastYaw;
	private final HitCounter hits = new HitCounter(PedestalRule.HITS, PedestalRule.HIT_WINDOW);

	public GunPedestalEntity(EntityType<? extends GunPedestalEntity> type, Level level) {
		super(type, level);
	}

	/**
	 * The {@link PlacedDeviceItem.Placer} of the pedestal's item. On a snow layer the block under it
	 * is the support; a plant clicked in its own cell is no support.
	 *
	 * <p>The original asks one question here and another each tick ({@link #holdsUp}); among opaque
	 * cubes the answers differ for TNT only: no pedestal is placed on it, but one whose support becomes
	 * TNT stays.
	 */
	static boolean place(ServerLevel level, BlockPos cell, Direction face, UseOnContext context) {
		BlockPos clicked = context.getClickedPos();
		boolean onPlant = cell.equals(clicked) && !level.getBlockState(clicked).is(Blocks.SNOW);
		BlockPos below = cell.below();
		boolean solid = !onPlant && holdsUp(level, below) && !level.getBlockState(below).is(Blocks.TNT);
		Vec3 spot = Vec3.atBottomCenterOf(cell);
		boolean occupied = !level.getEntitiesOfClass(GunPedestalEntity.class, AABB.ofSize(spot, 1.0, 1.0, 1.0),
				other -> other.distanceToSqr(spot) < PedestalRule.SPACING * PedestalRule.SPACING).isEmpty();
		if (!PedestalRule.canPlace(face == Direction.UP, solid, occupied, level.getBlockState(cell).isSolidRender(),
				level.getBlockState(cell.above()).isSolidRender())) {
			return false;
		}
		GunPedestalEntity pedestal = new GunPedestalEntity(PortalGunGear.PEDESTAL, level);
		pedestal.snapTo(spot);
		pedestal.turnTo(PedestalRule.yawAtPlacement(context.getRotation()));
		return level.addFreshEntity(pedestal);
	}

	private void turnTo(float yaw) {
		setYRot(yaw);
		entityData.set(YAW, yaw);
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
		boolean first = firstTick;
		super.tick();
		if (!(level() instanceof ServerLevel level)) {
			float yaw = entityData.get(YAW);
			yRotO = first ? yaw : lastYaw;
			lastYaw = yaw;
			setYRot(yaw);
			return;
		}
		if (isRemoved()) {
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
		PedestalRule.Step step = PedestalRule.step(
				new PedestalRule.State(getYRot(), !gun().isEmpty(), level.hasNeighborSignal(cell.below()), firing, firingTimer));
		firing = step.state().firing();
		firingTimer = step.state().firingTimer();
		switch (step.event()) {
			case FIRING_SOUND -> play(level, PortalGunSounds.PEDESTAL_FIRE, PortalGunSounds.VOLUME_PEDESTAL_FIRE);
			case SHOT -> shoot(level);
			case TURN_SOUND -> play(level, PortalGunSounds.PEDESTAL_TURN, PortalGunSounds.VOLUME_PEDESTAL_TURN);
			case NONE -> {
			}
		}
		turnTo(step.state().yaw());
		hits.tick();
	}

	private void play(ServerLevel level, SoundEvent sound, float volume) {
		level.playSound(null, getX(), getY(), getZ(), sound, SoundSource.BLOCKS, volume, 1.0F);
	}

	/**
	 * A shot of the stored gun, in the colour it fired last and for the pair of whoever stored it,
	 * level and along the axis nearest to yaw + 180.
	 */
	private void shoot(ServerLevel level) {
		double radians = Math.toRadians(getYRot());
		Vec3 direction = new Vec3(Math.round(Math.sin(radians)), 0.0, -Math.round(Math.cos(radians)));
		PortalProjectileEntity.launch(level, position().add(0.0, SHOT_HEIGHT, 0.0), direction.scale(ProjectileRule.SPEED),
				ChannelKey.of(PortalGunItem.channel(gun()), owner), PortalGunItem.last(gun()));
	}

	/** A full opaque block, or one the game takes for solid though it is a little lower (soul sand, a whole cube in 1.2.5). */
	private static boolean holdsUp(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isSolidRender() || state.isRedstoneConductor(level, pos);
	}

	/** A gun in the hand goes on an empty pedestal; any click takes a stored gun back. */
	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		if (isRemoved()) {
			return InteractionResult.PASS;
		}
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

	/** The gun goes to the player's inventory and the firing cycle stops; false, with nothing changed, when there is no room or the pedestal is gone. */
	private boolean giveGun(Player player) {
		if (isRemoved() || !player.getInventory().add(gun().copy())) {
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
		if (isRemoved() || isInvulnerableToBase(source)) {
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
		if (isRemoved()) {
			return;
		}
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
		builder.define(YAW, 0.0F);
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
		turnTo(getYRot());
	}
}
