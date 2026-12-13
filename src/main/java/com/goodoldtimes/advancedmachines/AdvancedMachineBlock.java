package com.goodoldtimes.advancedmachines;

import com.goodoldtimes.ic2.MachineBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The block of an Advanced Machines machine: an IC2 machine block ({@link MachineBlock}: horizontal
 * facing, {@code active}, wrench target found by the block id, screen on right click) whose block
 * entity is an {@link AdvancedMachineBlockEntity} of {@link #kind()}. Lit, the rotary macerator and
 * the singularity compressor puff smoke over their top.
 */
public class AdvancedMachineBlock extends MachineBlock {
	/** Smoke puffs per display tick, as in 4.1. */
	private static final int SMOKE_PUFFS = 4;

	private final AdvancedKind kind;

	public AdvancedMachineBlock(AdvancedKind kind, Properties properties) {
		super(AdvancedMachineBlockEntity::new, properties);
		this.kind = kind;
	}

	public AdvancedKind kind() {
		return kind;
	}

	/**
	 * Client side: four puffs of smoke at random spots just around the top face, within its middle
	 * 0.6 of a block on each horizontal axis, while a rotary macerator or a singularity compressor
	 * is lit. The centrifuge extractor smokes not.
	 */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (kind == AdvancedKind.CENTRIFUGE_EXTRACTOR || !state.getValue(ACTIVE)) {
			return;
		}
		for (int i = 0; i < SMOKE_PUFFS; i++) {
			double x = pos.getX() + 0.2 + random.nextDouble() * 0.6;
			double y = pos.getY() + 0.9 + random.nextDouble() * 0.2;
			double z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
			level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.0, 0.0);
		}
	}
}
