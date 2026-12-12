package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.EuConductor;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The conductor of a cable block: the values of its block's {@link CableType}, linked through
 * every face. Saves nothing.
 */
public class CableBlockEntity extends BlockEntity implements EuConductor {
	/** Smoke puffs over a burnt cable. */
	private static final int SMOKE_PUFFS = 8;

	public CableBlockEntity(BlockPos pos, BlockState state) {
		this(Ic2.EU_CABLE, pos, state);
	}

	protected CableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public CableType cableType() {
		return getBlockState().getBlock() instanceof CableBlock cable ? cable.type() : CableType.COPPER_CABLE;
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return true;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return true;
	}

	@Override
	public double loss() {
		return cableType().loss();
	}

	@Override
	public int insulationAbsorption() {
		return cableType().insulationAbsorption();
	}

	@Override
	public int insulationBreakdown() {
		return CableType.INSULATION_BREAKDOWN;
	}

	@Override
	public int conductorBreakdown() {
		return cableType().conductorBreakdown();
	}

	/** No cable of this run loses its insulation: the breakdown is above any packet that exists. */
	@Override
	public void removeInsulation() {
	}

	/** The cable burnt: it fizzes, smokes and is gone, leaving nothing behind. */
	@Override
	public void removeConductor() {
		if (isRemoved() || !(level instanceof ServerLevel serverLevel)) {
			return;
		}
		BlockPos pos = worldPosition;
		serverLevel.removeBlock(pos, false);
		float pitch = 2.6F + (serverLevel.getRandom().nextFloat() - serverLevel.getRandom().nextFloat()) * 0.8F;
		serverLevel.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, pitch);
		for (int puff = 0; puff < SMOKE_PUFFS; puff++) {
			serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + serverLevel.getRandom().nextDouble(), pos.getY() + 1.2,
					pos.getZ() + serverLevel.getRandom().nextDouble(), 1, 0.0, 0.0, 0.0, 0.0);
		}
	}
}
