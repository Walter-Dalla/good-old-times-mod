package com.goodoldtimes.redpower;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The block that holds microblocks; everything about it comes from the parts in its {@link MicroHostBlockEntity}. */
public class MicroHostBlock extends BaseEntityBlock {
	public MicroHostBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new MicroHostBlockEntity(pos, state);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return level.getBlockEntity(pos) instanceof MicroHostBlockEntity host ? host.aimShape() : Shapes.empty();
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return level.getBlockEntity(pos) instanceof MicroHostBlockEntity host ? host.collisionShape() : Shapes.empty();
	}

	/** A block with no part, which only a command makes, leaves without a drop. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, @Nullable Orientation orientation,
			boolean movedByPiston) {
		super.neighborChanged(state, level, pos, neighbour, orientation, movedByPiston);
		if (!(level.getBlockEntity(pos) instanceof MicroHostBlockEntity host) || host.isEmpty()) {
			level.removeBlock(pos, false);
		}
	}

	/** Light passes, whatever the parts are: the state does not know them. */
	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}
}
