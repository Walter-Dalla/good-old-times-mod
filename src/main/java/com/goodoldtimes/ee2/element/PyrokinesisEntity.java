package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.Ee2Sounds;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The ball of fire of the Ring of Ignition. As in the original it ends in its first tick: all there is of it is a flash. */
public class PyrokinesisEntity extends EssenceEntity {
	private static final double FAST = 1.999F;
	private static final int FLAMES = 9;
	/** The flames come from a cube with this side. */
	private static final double SPREAD = 1.0 / 3.5;

	public PyrokinesisEntity(EntityType<? extends PyrokinesisEntity> type, Level level) {
		super(type, level);
	}

	public static PyrokinesisEntity fire(ServerLevel level, ServerPlayer shooter) {
		return launch(new PyrokinesisEntity(Ee2Elements.PYROKINESIS, level), level, shooter, FAST);
	}

	@Override
	protected boolean passes(ServerLevel level, ServerPlayer shooter) {
		Vec3 speed = getDeltaMovement().scale(0.8);
		// A count of 0 sends the offsets as the particle's speed.
		level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 0, 0.0, 0.0, 0.0, 1.0);
		for (int i = 0; i < FLAMES; i++) {
			level.sendParticles(ParticleTypes.FLAME, getX() + spread(), getY() + spread(), getZ() + spread(), 0, speed.x, speed.y, speed.z, 1.0);
		}
		return true;
	}

	private double spread() {
		return (random.nextFloat() - 0.5) * SPREAD;
	}

	/** In water, another sound than the other shots. */
	@Override
	protected void hiss(ServerLevel level) {
		level.playSound(null, getX(), getY(), getZ(), Ee2Sounds.HEAL, SoundSource.NEUTRAL, 1.0F, 1.2F / (random.nextFloat() * 0.2F + 0.9F));
	}

	@Override
	protected void hitEntity(ServerLevel level, ServerPlayer shooter, Entity target) {
	}

	@Override
	protected void hitBlock(ServerLevel level, ServerPlayer shooter) {
	}
}
