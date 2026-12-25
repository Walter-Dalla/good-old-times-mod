package com.goodoldtimes.ee2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.nova.BlastBinding;
import com.goodoldtimes.ee2.nova.BlastRule;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A lit nova: falls and bounces like the game's primed TNT, smokes, and explodes when its fuse runs out. Saved with the
 * world: {@code level}, {@code fuse} and, when known, {@code player}, the name of who placed it.
 */
public class NovaPrimedEntity extends Entity {
	static final float SIZE = 0.98F;

	private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(NovaPrimedEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> CATACLYSM = SynchedEntityData.defineId(NovaPrimedEntity.class, EntityDataSerializers.BOOLEAN);
	private static final String LEVEL_TAG = "level";
	private static final String FUSE_TAG = "fuse";
	private static final double GRAVITY = 0.04;
	private static final double DRAG = 0.98;
	private static final double GROUND_FRICTION = 0.7;
	private static final double BOUNCE = -0.5;
	private static final double HOP = 0.2;
	private static final double DRIFT = 0.02;

	private @Nullable String player;

	public NovaPrimedEntity(EntityType<? extends NovaPrimedEntity> type, Level level) {
		super(type, level);
		this.blocksBuilding = true;
	}

	/** Adds a lit nova to the level, its middle at the middle of the block at {@code pos}. It hops only when its placer is known. */
	static NovaPrimedEntity light(ServerLevel level, BlockPos pos, NovaLevel nova, int fuse, @Nullable ServerPlayer placer) {
		NovaPrimedEntity lit = new NovaPrimedEntity(Ee2Nova.NOVA_PRIMED, level);
		lit.setPos(Vec3.atCenterOf(pos).subtract(0, SIZE / 2, 0));
		lit.setOldPosAndRot();
		lit.entityData.set(CATACLYSM, nova == NovaLevel.CATACLYSM);
		lit.setFuse(fuse);
		if (placer != null) {
			lit.player = placer.getScoreboardName();
			// The original turned a random angle in radians into degrees: the drift is almost always towards -z.
			double angle = Math.toRadians(level.getRandom().nextDouble() * Math.PI * 2);
			lit.setDeltaMovement(-Math.sin(angle) * DRIFT, HOP, -Math.cos(angle) * DRIFT);
		}
		level.addFreshEntity(lit);
		return lit;
	}

	public NovaLevel nova() {
		return entityData.get(CATACLYSM) ? NovaLevel.CATACLYSM : NovaLevel.CATALYST;
	}

	/** Ticks left; it explodes in the tick that finds none. */
	public int getFuse() {
		return entityData.get(FUSE);
	}

	private void setFuse(int fuse) {
		entityData.set(FUSE, fuse);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(FUSE, 0);
		builder.define(CATACLYSM, false);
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
			if (level() instanceof ServerLevel server) {
				BlastBinding.explode(server, BlastRule.NOVA, nova().size(), getBoundingBox().getCenter(), NovaBlockEntity.playerNamed(server, player));
			}
		} else if (level().isClientSide()) {
			level().addParticle(ParticleTypes.SMOKE, getX(), getY(0.5) + 0.5, getZ(), 0.0, 0.0, 0.0);
		}
	}

	@Override
	protected double getDefaultGravity() {
		return GRAVITY;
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
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putString(LEVEL_TAG, nova().id());
		output.putInt(FUSE_TAG, getFuse());
		if (player != null) {
			output.putString(NovaBlockEntity.PLAYER_TAG, player);
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		entityData.set(CATACLYSM, NovaLevel.byId(input.getStringOr(LEVEL_TAG, "")) == NovaLevel.CATACLYSM);
		setFuse(input.getIntOr(FUSE_TAG, 0));
		player = input.getString(NovaBlockEntity.PLAYER_TAG).orElse(null);
	}
}
