package com.goodoldtimes.ee2.tool;

import java.util.List;

import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.Shape;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.power.FuelMeter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;

/** The matter hoes: with charge, a square of ground cleared of small plants for free and tilled for a unit of fuel a block; without, one block for free. */
public class MatterHoeItem extends MatterToolItem {
	public MatterHoeItem(Item.Properties properties, ToolSpec spec) {
		super(properties, spec);
	}

	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		return isSoil(state) ? spec.speedAt(charge(stack)) : spec.elsewhere();
	}

	/** Dirt of every kind and grass, but no sand, gravel or clay. */
	static boolean isSoil(BlockState state) {
		return state.is(BlockTags.DIRT) || state.is(BlockTags.GRASS_BLOCKS) || state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH);
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return false;
	}

	@Override
	protected boolean answersClick(ItemStack stack, UseOnContext context) {
		return true;
	}

	@Override
	protected void click(ToolUse use, BlockPos pos, Face face) {
		use.flash();
		// The one block tilled by hand is the only click that does not go on to the air.
		if (use.charge > 0 || !tillOne(use, pos, face)) {
			if (use.charge > 0) {
				tillAround(use, pos);
			}
			air(use);
		}
	}

	@Override
	protected boolean answersAir(ItemStack stack) {
		return true;
	}

	/** It works on what is two blocks below the head: the ground, for a player who stands on it. */
	@Override
	protected void air(ToolUse use) {
		use.flash();
		if (use.charge > 0) {
			use.swing();
			till(use, use.head().offset(0, -2, 0), false);
		}
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		air(new ToolUse(level, player, stack, InteractionHand.MAIN_HAND));
	}

	/** A click with charge: around the block, or around the one below when it is a plant. */
	static void tillAround(ToolUse use, BlockPos clicked) {
		use.swing();
		till(use, AreaBinding.cell(isPlant(use.level.getBlockState(clicked)) ? clicked.below() : clicked), true);
	}

	/** A click without charge: dirt from any side and under anything, the rest only from above or a side, with air above. Free. */
	static boolean tillOne(ToolUse use, BlockPos pos, Face face) {
		BlockState state = use.level.getBlockState(pos);
		if (!isTillable(state) || !AreaBinding.mayChange(use.area, pos)
				|| !state.is(Blocks.DIRT) && (face == Face.DOWN || !use.level.getBlockState(pos.above()).isAir())) {
			return false;
		}
		BlockState farmland = Blocks.FARMLAND.defaultBlockState();
		BlockSoundSet sounds = farmland.getSounds(use.level);
		sounds.stepSound().ifPresent(step -> use.level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, step, SoundSource.BLOCKS,
				(sounds.volume() + 1.0F) / 2.0F, sounds.pitch() * 0.8F));
		return use.level.setBlockAndUpdate(pos, farmland);
	}

	/**
	 * Clears and tills the square around {@code centre}.
	 *
	 * @param underPlants whether the ground under a plant just cleared is tilled too
	 */
	private static void till(ToolUse use, Cell centre, boolean underPlants) {
		int before = use.fuel();
		int[] fuel = {before};
		Shape.hoe(centre, use.charge).walk((cell, start) -> {
			BlockPos ground = AreaBinding.pos(cell);
			BlockPos top = ground.above();
			if (!AreaBinding.mayChange(use.area, ground)) {
				return false;
			}
			boolean cleared = isPlant(use.level.getBlockState(top)) && clear(use, top);
			if (cleared && !underPlants || !use.level.getBlockState(top).isAir() || !isTillable(use.level.getBlockState(ground))) {
				return false;
			}
			fuel[0] = FuelMeter.beforeCell(fuel[0], use::buy);
			if (fuel[0] < 1 || !use.level.setBlockAndUpdate(ground, Blocks.FARMLAND.defaultBlockState())) {
				return false;
			}
			fuel[0] = FuelMeter.spend(fuel[0], 1);
			AreaBinding.puff(use.level, ground);
			return true;
		});
		if (fuel[0] != before) {
			use.setFuel(fuel[0]);
		}
	}

	/** Takes a plant away; what it gives, as if dug with Fortune I, falls at its place. */
	private static boolean clear(ToolUse use, BlockPos pos) {
		BlockState plant = use.level.getBlockState(pos);
		ItemStack lucky = new ItemStack(use.stack.getItem());
		lucky.enchant(use.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 1);
		List<ItemStack> drops = Block.getDrops(plant, use.level, pos, null, use.player, lucky);
		if (!use.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())) {
			return false;
		}
		drops.forEach(drop -> Block.popResource(use.level, pos, drop));
		return true;
	}

	private static boolean isTillable(BlockState state) {
		return state.is(BlockTags.TURNS_INTO_FARMLAND);
	}

	private static boolean isPlant(BlockState state) {
		return state.is(BlockTags.SMALL_FLOWERS) || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.RED_MUSHROOM) || state.is(Blocks.SHORT_GRASS)
				|| state.is(Blocks.FERN) || state.is(Blocks.DEAD_BUSH);
	}
}
