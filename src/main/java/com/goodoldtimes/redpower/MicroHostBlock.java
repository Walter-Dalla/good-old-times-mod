package com.goodoldtimes.redpower;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.micro.MicroAim;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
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

	/** The time of the material's block, for the part the player looks at. */
	@Override
	protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof MicroHostBlockEntity host) || host.isEmpty()) {
			return super.getDestroyProgress(state, player, level, pos);
		}
		MicroAim.Hit hit = host.aimedBy(player);
		if (hit == null) {
			return 0;
		}
		Block material = host.parts().get(hit.place()).block();
		return material == null ? super.getDestroyProgress(state, player, level, pos)
				: material.defaultBlockState().getDestroyProgress(player, level, pos);
	}

	/** Every part, one item each, for whatever breaks the whole block; a player's break never comes here. */
	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MicroHostBlockEntity host
				? host.parts().values().stream().map(part -> RedPowerMicro.stack(part.shape(), part.material(), 1)).toList() : List.of();
	}

	/** Light passes, whatever the parts are: the state does not know them. */
	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return true;
	}
}
