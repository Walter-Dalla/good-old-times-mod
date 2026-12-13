package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.item.WrenchRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A block of the mod that answers to the wrenches ({@code docs/modpack/industrialcraft-2-ferramentas.md}
 * § Chave inglesa): which {@link WrenchRule.Target} it is, which decides whether it turns, whether
 * it comes out and its chance to come out whole, and the property that holds its facing. The
 * wrench acts before the block's own use: such a block's {@code useItemOn} goes through
 * {@link #useItemOn}.
 */
public interface Wrenchable {
	/** What the wrench sees in this block; {@code null} would leave it out of the wrench. */
	WrenchRule.@Nullable Target wrenchTarget();

	/** The property the wrench turns; {@code null} for a block with no facing. */
	default @Nullable EnumProperty<Direction> wrenchFacing() {
		return null;
	}

	/**
	 * Whether the wrench may take the block at {@code pos} out for {@code player}, asked on the
	 * server only when the wrench would take it out; the block tells the player why not. Refused,
	 * the wrench does nothing and the click goes on to the block's own use.
	 */
	default boolean wrenchCanRemove(Level level, BlockPos pos, Player player) {
		return true;
	}

	/**
	 * An item that acts on a wrenchable block before the block's own use (its screen): the
	 * wrenches and the EU meter, as 1.95b's {@code onItemUseFirst}.
	 */
	interface UsedFirst {
		/** The item used by {@code player} on face {@code face} of the block at {@code pos}; a result that does not consume goes on to the block. */
		InteractionResult useFirst(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, Direction face);
	}

	/**
	 * A use with an item on a wrenchable block: a {@link UsedFirst} item acts first, and what it
	 * does not do goes on to the block's use without an item, as the game's default.
	 */
	static InteractionResult useItemOn(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (stack.getItem() instanceof UsedFirst item) {
			InteractionResult result = item.useFirst(stack, level, pos, player, hand, hit.getDirection());
			if (result.consumesAction()) {
				return result;
			}
		}
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/** The target of a block state, through {@link #wrenchTarget}; {@code null} for a block that is not wrenchable. */
	static WrenchRule.@Nullable Target targetOf(BlockState state) {
		return state.getBlock() instanceof Wrenchable wrenchable ? wrenchable.wrenchTarget() : null;
	}
}
