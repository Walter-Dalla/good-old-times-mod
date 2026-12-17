package com.goodoldtimes.portalgun;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The heat beam emitter ({@code docs/modpack/portal-gun-energia.md}, section "Feixe térmico"): a thin
 * plate with no collision that sends its beam out while it has a signal ({@link #POWERED}).
 */
public class HeatBeamEmitterBlock extends FaceDeviceBlock {
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	/** How far the plate of the emitter, and that of the receiver, stands out of its support. */
	static final double PLATE_DEPTH = 0.1;
	static final Map<Direction, VoxelShape> PLATES = shapes(1.0, PLATE_DEPTH);

	public HeatBeamEmitterBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(POWERED);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return PLATES.get(state.getValue(FACING));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new HeatBeamBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, PortalGunEnergy.HEAT_BEAM_DEVICE, HeatBeamBlockEntity::emitterTick);
	}
}
