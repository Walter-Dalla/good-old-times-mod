package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateParts;
import com.goodoldtimes.redpower.logic.GateState;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** The block of the RedPower 2 logic gates, one for the 25 kinds: which it is, its block entity knows. */
public class GateBlock extends MicroHostBlock {
	public GateBlock(Properties properties) {
		super(properties.lightLevel(state -> state.getValue(LIGHT)));
		registerDefaultState(defaultBlockState().setValue(LIGHT, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIGHT);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new GateBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return coreTicker(level);
	}

	/**
	 * The red dust of a lit torch, of one torch chosen among all of the gate ({@code RenderLogic.java:42-48, 174-189}): a fifth
	 * of a block above the torch, whatever the face, and a little aside by chance.
	 */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		super.animateTick(state, level, pos, random);
		if (!(level.getBlockEntity(pos) instanceof MicroHostBlockEntity host) || !(host.core() instanceof GateCore gate)) {
			return;
		}
		GateKind kind = gate.gateKind();
		GateState now = gate.state();
		int torches = GateParts.torchCount(kind, now.config());
		int lit = GateParts.lit(kind, now.inputs(), now.outputs(), now.flags(), now.config(), now.count(), now.max());
		GateParts.Spot puff = torches == 0 ? null : GateParts.puff(kind, now.config(), lit, random.nextInt(torches));
		if (puff != null) {
			GateParts.Spot at = puff.turned(gate.face(), gate.rotation());
			level.addParticle(DustParticleOptions.REDSTONE, pos.getX() + 0.5 + at.x() + aside(random), pos.getY() + 0.7 + at.y() + aside(random),
					pos.getZ() + 0.5 + at.z() + aside(random), 0, 0, 0);
		}
	}

	private static double aside(RandomSource random) {
		return (random.nextDouble() - 0.5) * 0.2;
	}
}
