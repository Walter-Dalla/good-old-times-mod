package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.Shape;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Zero Ring: snow, ice and obsidian around its player, at once or, switched on, at random. */
public class ZeroRingItem extends ElementRingItem {
	private static final int SNOW_CHANCE = 20;
	private static final int FREEZE_CHANCE = 3;

	public ZeroRingItem(Item.Properties properties) {
		super(properties);
	}

	/** As an ingredient it stays in the grid, as a new one. */
	@Override
	public ItemStackTemplate getCraftingRemainder(ItemStack stack) {
		return new ItemStackTemplate(this);
	}

	@Override
	void burst(ItemStack stack, ServerLevel level, ServerPlayer player) {
		freeze(level, player, head(player), charge(stack) + 1);
	}

	/**
	 * Lays snow on the solid blocks, and turns water into ice and sources of lava into obsidian where the air touches them,
	 * from two below {@code centre} to one above and {@code radius} to each side, where {@code player} may change the world.
	 */
	public static void freeze(ServerLevel level, ServerPlayer player, BlockPos centre, int radius) {
		ItemStack held = player.getMainHandItem();
		Shape.zero(AreaBinding.cell(centre), radius - 1).walk((cell, start) -> {
			BlockPos pos = AreaBinding.pos(cell);
			snow(level, player, pos, held);
			ice(level, player, pos, held);
			obsidian(level, player, pos, held);
			return true;
		});
	}

	private static void snow(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack stack) {
		if (look(level, pos).isAir() && look(level, pos.below()).isSolidRender()) {
			put(level, player, pos, Blocks.SNOW, stack);
		}
	}

	private static void ice(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack stack) {
		BlockState state = look(level, pos);
		if ((state.is(Blocks.WATER) || state.is(Blocks.BUBBLE_COLUMN)) && look(level, pos.above()).isAir()) {
			put(level, player, pos, Blocks.ICE, stack);
		}
	}

	private static void obsidian(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack stack) {
		BlockState state = look(level, pos);
		if (state.is(Blocks.LAVA) && state.getFluidState().isSource() && look(level, pos.above()).isAir()) {
			put(level, player, pos, Blocks.OBSIDIAN, stack);
		}
	}

	private static void put(ServerLevel level, ServerPlayer player, BlockPos pos, Block block, ItemStack stack) {
		if (mayChange(level, player, pos, stack)) {
			level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	@Override
	public void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
		for (Monster monster : monstersNear(level, player)) {
			Vec3 speed = monster.getDeltaMovement();
			// Only one that goes east or south is slowed, as in the original.
			if (speed.x > 0.0 || speed.z > 0.0) {
				monster.setDeltaMovement(speed.multiply(0.2, 1.0, 0.2));
			}
		}
		RandomSource random = level.getRandom();
		around(player, pos -> {
			if (random.nextInt(SNOW_CHANCE) == 0) {
				snow(level, player, pos, stack);
			}
			if (random.nextInt(FREEZE_CHANCE) == 0) {
				ice(level, player, pos, stack);
			}
			if (random.nextInt(FREEZE_CHANCE) == 0) {
				obsidian(level, player, pos, stack);
			}
		});
	}

	/** Throws a snowball, for free. */
	@Override
	public void onLeftClick(ItemStack stack, ServerLevel level, ServerPlayer player) {
		swing(stack, player);
		sound(level, player, SoundEvents.ARROW_SHOOT, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
		Projectile.spawnProjectileFromRotation(Snowball::new, level, new ItemStack(Items.SNOWBALL), player, 0.0F, 1.5F, 1.0F);
	}
}
