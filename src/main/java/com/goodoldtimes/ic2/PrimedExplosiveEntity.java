package com.goodoldtimes.ic2;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A primed IC2 explosive: falls and bounces like the game's primed TNT, smokes, and explodes with
 * the IC2 explosion of its block's {@link ExplosiveBlock.Spec} when the fuse runs out. Saved with
 * the world (fuse, block and igniter).
 */
public class PrimedExplosiveEntity extends Entity {
	private static final EntityDataAccessor<Integer> DATA_FUSE = SynchedEntityData.defineId(PrimedExplosiveEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<BlockState> DATA_BLOCK = SynchedEntityData.defineId(PrimedExplosiveEntity.class,
			EntityDataSerializers.BLOCK_STATE);
	private static final String FUSE_TAG = "fuse";
	private static final String BLOCK_TAG = "block_state";
	private static final String IGNITER_TAG = "igniter";
	private static final double GRAVITY = 0.04;
	private static final double DRAG = 0.98;
	private static final double GROUND_FRICTION = 0.7;
	private static final double BOUNCE = -0.5;

	private @Nullable UUID igniter;

	public PrimedExplosiveEntity(EntityType<? extends PrimedExplosiveEntity> type, Level level) {
		super(type, level);
		this.blocksBuilding = true;
	}

	/**
	 * Adds to the level the primed form of {@code state} on the block at {@code pos}, with a fuse
	 * of {@code fuse} ticks and a small sideways and upward start.
	 */
	public static PrimedExplosiveEntity prime(ServerLevel level, BlockPos pos, BlockState state, int fuse, @Nullable UUID igniter) {
		PrimedExplosiveEntity primed = new PrimedExplosiveEntity(Ic2Explosives.PRIMED, level);
		primed.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		// the original turned a random angle in radians into degrees: the push is almost always towards -z
		double angle = Math.toRadians(level.getRandom().nextDouble() * Math.PI * 2.0);
		primed.setDeltaMovement(-Math.sin(angle) * 0.02, 0.2, -Math.cos(angle) * 0.02);
		primed.xo = primed.getX();
		primed.yo = primed.getY();
		primed.zo = primed.getZ();
		primed.setFuse(fuse);
		primed.setBlockState(state);
		primed.igniter = igniter;
		level.addFreshEntity(primed);
		return primed;
	}

	public int getFuse() {
		return entityData.get(DATA_FUSE);
	}

	public void setFuse(int fuse) {
		entityData.set(DATA_FUSE, fuse);
	}

	/** The block this entity shows and whose spec it explodes with. */
	public BlockState getBlockState() {
		return entityData.get(DATA_BLOCK);
	}

	private void setBlockState(BlockState state) {
		entityData.set(DATA_BLOCK, state);
	}

	public @Nullable UUID igniter() {
		return igniter;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_FUSE, 0);
		builder.define(DATA_BLOCK, Ic2Explosives.INDUSTRIAL_TNT.defaultBlockState());
	}

	@Override
	protected MovementEmission getMovementEmission() {
		return MovementEmission.NONE;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	protected double getDefaultGravity() {
		return GRAVITY;
	}

	@Override
	public void tick() {
		applyGravity();
		move(MoverType.SELF, getDeltaMovement());
		applyEffectsFromBlocks();
		setDeltaMovement(getDeltaMovement().scale(DRAG));
		if (onGround()) {
			setDeltaMovement(getDeltaMovement().multiply(GROUND_FRICTION, BOUNCE, GROUND_FRICTION));
		}
		int fuse = getFuse();
		setFuse(fuse - 1);
		if (fuse <= 0) {
			discard();
			if (level() instanceof ServerLevel serverLevel) {
				explode(serverLevel);
			}
		} else if (level().isClientSide()) {
			level().addParticle(ParticleTypes.SMOKE, getX(), getY(0.5) + 0.5, getZ(), 0.0, 0.0, 0.0);
		}
	}

	private void explode(ServerLevel level) {
		ExplosiveBlock.Spec spec = getBlockState().getBlock() instanceof ExplosiveBlock block ? block.spec() : Ic2Explosives.INDUSTRIAL_TNT.spec();
		ServerPlayer player = igniter == null ? null : level.getServer().getPlayerList().getPlayer(igniter);
		Ic2Explosives.explode(level, getX(), getY(0.5), getZ(), spec.power(), spec.dropRate(), spec.damageType(), player);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putShort(FUSE_TAG, (short) getFuse());
		output.store(BLOCK_TAG, BlockState.CODEC, getBlockState());
		output.storeNullable(IGNITER_TAG, UUIDUtil.CODEC, igniter);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		setFuse(input.getShortOr(FUSE_TAG, (short) 0));
		setBlockState(input.read(BLOCK_TAG, BlockState.CODEC).orElse(Ic2Explosives.INDUSTRIAL_TNT.defaultBlockState()));
		igniter = input.read(IGNITER_TAG, UUIDUtil.CODEC).orElse(null);
	}
}
