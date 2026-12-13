package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A lit stick of dynamite ({@code docs/modpack/industrialcraft-2-explosivos.md} § Dinamite): flies
 * with gravity, bounces off the blocks it hits and explodes with {@link Ic2Explosives#explodePoint}
 * when its fuse runs out. The sticky kind (its own entity type) stops on the block it hits, burns
 * its fuse four times as fast there and falls when that block goes. In water the fuse grows by
 * 2000 every tick. Saved with the world.
 */
public class DynamiteEntity extends Entity implements ItemSupplier {
	/** Fuse of a thrown or dispensed stick, in ticks. */
	public static final int THROWN_FUSE = 100;
	/** Extra fuse a sticky stick burns every tick while it stays on a block. */
	public static final int STICKY_BURN = 3;
	/** Fuse added every tick the stick is in water. */
	public static final int WATER_FUSE = 2000;
	/** Ticks on the ground after which a stick is gone. */
	private static final int GROUND_LIFE = 200;
	private static final double GRAVITY = 0.04;
	private static final double DRAG = 0.98;
	private static final double WATER_DRAG = 0.75;
	private static final double BACK_OFF = 0.05;
	private static final float SIZE = 1.0F;
	private static final float DROP_RATE = 1.0F;
	private static final float ENTITY_FACTOR = 0.8F;

	private static final EntityDataAccessor<Integer> DATA_FUSE = SynchedEntityData.defineId(DynamiteEntity.class, EntityDataSerializers.INT);
	private static final String FUSE_TAG = "fuse";
	private static final String IN_GROUND_TAG = "in_ground";
	private static final String GROUND_TICKS_TAG = "ground_ticks";
	private static final String STUCK_TAG = "stuck_to";

	private boolean inGround;
	private int groundTicks;
	private @Nullable BlockPos stuckTo;

	public DynamiteEntity(EntityType<? extends DynamiteEntity> type, Level level) {
		super(type, level);
	}

	/** A stick lit where it stands: plain dynamite at the centre of the block at {@code pos}, standing still. */
	public static DynamiteEntity standing(ServerLevel level, BlockPos pos, int fuse) {
		DynamiteEntity dynamite = new DynamiteEntity(Ic2Explosives.DYNAMITE_ENTITY, level);
		dynamite.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		dynamite.setFuse(fuse);
		level.addFreshEntity(dynamite);
		return dynamite;
	}

	/**
	 * A stick thrown by {@code thrower}: from its eyes, a little to the side and below, along its
	 * look at speed 1 with a small random spread. Not yet added to the level.
	 */
	public static DynamiteEntity thrown(Level level, LivingEntity thrower, boolean sticky) {
		DynamiteEntity dynamite = new DynamiteEntity(sticky ? Ic2Explosives.STICKY_DYNAMITE_ENTITY : Ic2Explosives.DYNAMITE_ENTITY, level);
		float yaw = thrower.getYRot() * Mth.DEG_TO_RAD;
		float pitch = thrower.getXRot() * Mth.DEG_TO_RAD;
		dynamite.setPos(thrower.getX() - Mth.cos(yaw) * 0.16F, thrower.getEyeY() - 0.1F, thrower.getZ() - Mth.sin(yaw) * 0.16F);
		double dx = -Mth.sin(yaw) * Mth.cos(pitch);
		double dy = -Mth.sin(pitch);
		double dz = Mth.cos(yaw) * Mth.cos(pitch);
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		double spread = 0.0075F;
		dynamite.setDeltaMovement(dx / length + dynamite.random.nextGaussian() * spread, dy / length + dynamite.random.nextGaussian() * spread,
				dz / length + dynamite.random.nextGaussian() * spread);
		dynamite.setFuse(THROWN_FUSE);
		return dynamite;
	}

	/**
	 * A stick shot by a dispenser at {@code x, y, z} (0.3 below the dispense point), towards the
	 * horizontal facing {@code stepX, stepZ}: 0.2 to 0.3 forward, 0.2 up, with a random spread. Not
	 * yet added to the level.
	 */
	public static DynamiteEntity dispensed(Level level, double x, double y, double z, int stepX, int stepZ, boolean sticky) {
		DynamiteEntity dynamite = new DynamiteEntity(sticky ? Ic2Explosives.STICKY_DYNAMITE_ENTITY : Ic2Explosives.DYNAMITE_ENTITY, level);
		dynamite.setPos(x, y, z);
		double forward = dynamite.random.nextDouble() * 0.1 + 0.2;
		double spread = 0.0075F * 6.0;
		dynamite.setDeltaMovement(stepX * forward + dynamite.random.nextGaussian() * spread, 0.2F + dynamite.random.nextGaussian() * spread,
				stepZ * forward + dynamite.random.nextGaussian() * spread);
		dynamite.setFuse(THROWN_FUSE);
		return dynamite;
	}

	/** Whether this is the sticky kind. */
	public boolean sticky() {
		return getType() == Ic2Explosives.STICKY_DYNAMITE_ENTITY;
	}

	public int getFuse() {
		return entityData.get(DATA_FUSE);
	}

	public void setFuse(int fuse) {
		entityData.set(DATA_FUSE, fuse);
	}

	/** Whether the last move hit a block. */
	public boolean inGround() {
		return inGround;
	}

	/** The block a sticky stick hit last, if any. */
	public @Nullable BlockPos stuckTo() {
		return stuckTo;
	}

	@Override
	public ItemStack getItem() {
		return new ItemStack(sticky() ? Ic2Explosives.STICKY_DYNAMITE : Ic2Explosives.DYNAMITE);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_FUSE, THROWN_FUSE);
	}

	@Override
	protected MovementEmission getMovementEmission() {
		return MovementEmission.NONE;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public void tick() {
		super.tick();
		int fuse = getFuse() - 1;
		setFuse(fuse);
		if (fuse < 0) {
			discard();
			if (level() instanceof ServerLevel serverLevel) {
				Ic2Explosives.explodePoint(serverLevel, new BlockPos((int) getX(), (int) getY(), (int) getZ()), SIZE, DROP_RATE, ENTITY_FACTOR);
			}
			return;
		}
		if (fuse < THROWN_FUSE && fuse % 2 == 0 && level().isClientSide()) {
			level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 0.0, 0.0, 0.0);
		}
		if (inGround) {
			groundTicks++;
			if (groundTicks >= GROUND_LIFE) {
				discard();
				return;
			}
			if (sticky()) {
				setFuse(getFuse() - STICKY_BURN);
				setDeltaMovement(Vec3.ZERO);
				if (stuckTo != null && !level().getBlockState(stuckTo).isAir()) {
					return;
				}
			}
		}
		move();
	}

	/** One step of flight: straight along the motion up to the first block hit, where it backs off a little and bounces. */
	private void move() {
		Vec3 from = position();
		Vec3 motion = getDeltaMovement();
		BlockHitResult hit = level().clip(new ClipContext(from, from.add(motion), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		Vec3 at;
		if (hit.getType() != HitResult.Type.MISS) {
			Vec3 remain = hit.getLocation().subtract(from);
			double length = remain.length();
			at = length > 0.0 ? hit.getLocation().subtract(remain.scale(BACK_OFF / length)) : from;
			stuckTo = hit.getBlockPos();
			motion = new Vec3(motion.x * (0.75F - random.nextFloat()), motion.y * -0.3F, motion.z * (0.75F - random.nextFloat()));
			inGround = true;
		} else {
			at = from.add(motion);
			inGround = false;
		}
		double drag = DRAG;
		if (isInWater()) {
			setFuse(getFuse() + WATER_FUSE);
			if (level().isClientSide()) {
				for (int i = 0; i < 4; i++) {
					level().addParticle(ParticleTypes.BUBBLE, at.x - motion.x * 0.25, at.y - motion.y * 0.25, at.z - motion.z * 0.25,
							motion.x, motion.y, motion.z);
				}
			}
			drag = WATER_DRAG;
		}
		setDeltaMovement(motion.x * drag, motion.y * drag - GRAVITY, motion.z * drag);
		setPos(at);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putInt(FUSE_TAG, getFuse());
		output.putBoolean(IN_GROUND_TAG, inGround);
		output.putInt(GROUND_TICKS_TAG, groundTicks);
		output.storeNullable(STUCK_TAG, BlockPos.CODEC, stuckTo);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		setFuse(input.getIntOr(FUSE_TAG, THROWN_FUSE));
		inGround = input.getBooleanOr(IN_GROUND_TAG, false);
		groundTicks = input.getIntOr(GROUND_TICKS_TAG, 0);
		stuckTo = input.read(STUCK_TAG, BlockPos.CODEC).orElse(null);
	}
}
