package com.goodoldtimes.redpower;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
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

	/** Asked for every face shaded near this block: the block entity knows the answer already. */
	@Override
	protected boolean isCollisionShapeFullBlock(BlockState state, BlockGetter level, BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MicroHostBlockEntity host && host.fillsBlock();
	}

	/** Light passes, whatever the parts are: the state does not know them. */
	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}
}
