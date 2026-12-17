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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The heat beam receiver, a thin plate with no collision, and the heat beam sensor, a post the beam
 * goes through ({@code docs/modpack/portal-gun-energia.md}, section "Feixe térmico"). Both are
 * {@link #ACTIVE} while a beam lights them and a few ticks more.
 */
public class HeatBeamReceiverBlock extends FaceDeviceBlock {
	/** Which of the two devices a block is. */
	public enum Kind { RECEIVER, SENSOR }

	/** The sensor's post: its width and height, and how far it stands out of its support. */
	private static final double SENSOR_WIDTH = 0.4;
	private static final double SENSOR_DEPTH = 0.65;
	private static final Map<Direction, VoxelShape> SENSOR_SHAPES = shapes(SENSOR_WIDTH, SENSOR_DEPTH);

	private final Kind kind;

	public HeatBeamReceiverBlock(Kind kind, Properties properties) {
		super(properties);
		this.kind = kind;
	}

	public Kind kind() {
		return kind;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(ACTIVE);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return (kind == Kind.SENSOR ? SENSOR_SHAPES : HeatBeamEmitterBlock.PLATES).get(state.getValue(FACING));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new HeatBeamBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, PortalGunEnergy.HEAT_BEAM_DEVICE, HeatBeamBlockEntity::receiverTick);
	}
}
