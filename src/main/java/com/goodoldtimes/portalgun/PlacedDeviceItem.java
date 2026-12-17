package com.goodoldtimes.portalgun;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An item that places one entity when used on a block face. It knows no device: which entity, its
 * yaw and whether it fits belong to the {@link Placer}.
 */
public class PlacedDeviceItem extends Item {
	private final Placer placer;

	/** Places the device of one item. */
	@FunctionalInterface
	public interface Placer {
		/**
		 * Called on the server only.
		 *
		 * @param cell    where the device stands, from {@link PlacedDeviceItem#cell}
		 * @param face    the clicked face
		 * @param context the use; its player, whose yaw turns the device, may be null
		 * @return false when nothing was placed: the stack is kept
		 */
		boolean place(ServerLevel level, BlockPos cell, Direction face, UseOnContext context);
	}

	public PlacedDeviceItem(Item.Properties properties, Placer placer) {
		super(properties);
		this.placer = placer;
	}

	/**
	 * The cell a device placed on {@code face} of {@code clicked} stands in: the cell next to that
	 * face, or the clicked cell itself for the top of a snow layer, short grass or a fern.
	 */
	public static BlockPos cell(Level level, BlockPos clicked, Direction face) {
		if (face == Direction.UP) {
			BlockState state = level.getBlockState(clicked);
			if (state.is(Blocks.SNOW) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.FERN)) {
				return clicked;
			}
		}
		return clicked.relative(face);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		Direction face = context.getClickedFace();
		if (!placer.place(level, cell(level, context.getClickedPos(), face), face, context)) {
			return InteractionResult.FAIL;
		}
		context.getItemInHand().consume(1, context.getPlayer());
		return InteractionResult.SUCCESS;
	}
}
