package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.area.Shape.Look;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * An amulet that puts a liquid in the world: one block, or with a charge a line along the look or a square on the ground
 * ({@code docs/modpack/equivalent-exchange-2-elementos.md}, Amuletos).
 */
abstract class AmuletItem extends ElementItem implements HotbarGift {
	/** How far the use in the air looks for a block. */
	private static final double REACH = 5.0;

	private final Block liquid;
	private final SoundEvent shapeSound;

	/** @param shapeSound of a use with a charge */
	AmuletItem(Item.Properties properties, Block liquid, SoundEvent shapeSound) {
		super(properties, 4);
		this.liquid = liquid;
		this.shapeSound = shapeSound;
	}

	/** Pays for one block; true when it is free. */
	abstract boolean pay(ServerPlayer player);

	/** Whether a click without a charge puts the liquid in place of {@code state}; else it becomes a use in the air. */
	abstract boolean fills(BlockState state);

	/** As an ingredient it stays in the grid, as a new one. */
	@Override
	public ItemStackTemplate getCraftingRemainder(ItemStack stack) {
		return new ItemStackTemplate(this);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		ItemStack stack = context.getItemInHand();
		// The client only learns that the click was taken: the server swings the arm when the amulet works.
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
			return InteractionResult.CONSUME;
		}
		BlockPos clicked = context.getClickedPos();
		BlockPos first = level.getBlockState(clicked).is(Blocks.SNOW) ? clicked : clicked.relative(context.getClickedFace());
		int charge = charge(stack);
		if (charge > 0 ? pourShape(stack, level, player, first, charge) : pourOne(stack, level, player, first)) {
			return InteractionResult.SUCCESS_SERVER;
		}
		// The game of 1.2.5 went on to the use in the air.
		useInAir(stack, level, player);
		return InteractionResult.CONSUME;
	}

	/** Fills the air and the snow layers of the shape; false when it stopped because a block could not be paid. */
	private boolean pourShape(ItemStack stack, ServerLevel level, ServerPlayer player, BlockPos first, int charge) {
		sound(level, player, shapeSound, 0.8F, 1.5F);
		swing(stack, player);
		boolean[] paid = {true};
		Shape.amulet(AreaBinding.cell(first), Look.of(player.getXRot(), player.getYRot()), charge).walk((cell, start) -> {
			BlockPos pos = AreaBinding.pos(cell);
			if (mayPour(level, player, pos, stack) && (level.isEmptyBlock(pos) || level.getBlockState(pos).is(Blocks.SNOW))) {
				paid[0] = payOrBreak(level, player);
				if (paid[0]) {
					pour(level, player, pos);
				}
			}
			return paid[0];
		});
		return paid[0];
	}

	private boolean pourOne(ItemStack stack, ServerLevel level, ServerPlayer player, BlockPos pos) {
		if (!mayPour(level, player, pos, stack) || !fills(level.getBlockState(pos)) || !payOrBreak(level, player)) {
			return false;
		}
		pour(level, player, pos);
		// The step of the stone, which was the liquids' too.
		Blocks.STONE.defaultBlockState().getSounds(level).stepSound()
				.ifPresent(step -> level.playSound(null, pos, step.value(), SoundSource.BLOCKS, 1.0F, 0.8F));
		return true;
	}

	/** Beside the block in sight, in place of the air or of anything not solid. */
	@Override
	protected void useInAir(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (!(player.pick(REACH, 1.0F, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
		if (mayPour(level, player, hit.getBlockPos(), stack) && mayPour(level, player, pos, stack) && !level.getBlockState(pos).isSolid() && pay(player)) {
			pour(level, player, pos);
		}
	}

	private static boolean mayPour(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack stack) {
		return !level.isOutsideBuildHeight(pos) && level.hasChunkAt(pos) && AreaBinding.mayChange(level, player, pos, Direction.UP, stack);
	}

	private boolean payOrBreak(ServerLevel level, ServerPlayer player) {
		if (pay(player)) {
			return true;
		}
		sound(level, player, Ee2Sounds.BREAK, 0.5F, 1.0F);
		return false;
	}

	/** A source; what was there falls, unless it is of the kind that a placed block replaces. */
	private void pour(ServerLevel level, ServerPlayer player, BlockPos pos) {
		if (!level.getBlockState(pos).canBeReplaced()) {
			level.destroyBlock(pos, true, player);
		}
		level.setBlock(pos, liquid.defaultBlockState(), Block.UPDATE_ALL);
	}
}
