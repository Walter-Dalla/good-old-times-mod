package com.goodoldtimes.ic2;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The miner's shaft ({@code docs/modpack/industrialcraft-2-mineracao.md} § O cano): the mining pipe,
 * a thin vertical pole (0.375 to 0.625 across, full height), and its tip, the lowest piece, a full
 * block. Only the miner sets them; the pipe's item cannot be placed by a player, as in 1.95b.
 */
public class MiningPipeBlock extends Block {
	/** The pole of 1.95b: from 6 to 10 sixteenths on x and z, the whole height. */
	private static final VoxelShape PIPE_SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

	private final boolean tip;

	/**
	 * @param tip whether this is the tip (a full block) rather than the thin pipe
	 */
	public MiningPipeBlock(Properties properties, boolean tip) {
		super(properties);
		this.tip = tip;
	}

	public boolean tip() {
		return tip;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return tip ? Shapes.block() : PIPE_SHAPE;
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state) {
		return !tip;
	}

	/** The mining pipe's item: it goes in the miner's pipe slot and in recipes, never into the world from a player's hand. */
	public static class PipeItem extends BlockItem {
		public PipeItem(Block block, Item.Properties properties) {
			super(block, properties);
		}

		@Override
		protected boolean canPlace(BlockPlaceContext context, BlockState state) {
			return false;
		}
	}
}
