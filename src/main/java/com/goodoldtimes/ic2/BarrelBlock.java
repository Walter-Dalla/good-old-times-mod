package com.goodoldtimes.ic2;

import java.util.Random;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.brew.BarrelRule;
import com.goodoldtimes.ic2.brew.Booze;
import com.goodoldtimes.ic2.construction.ScaffoldRule;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The booze barrel of IndustrialCraft 2 (the rules are {@link BarrelRule}). A right-click with a
 * water bucket, a water cell, wheat, hops or sugar cane fills it (a sneaking player gives one
 * item); hitting it hands the barrel back as an item with its contents and leaves the wooden
 * scaffold it was made from. Broken any other way, it drops a scaffold and an empty barrel.
 */
public class BarrelBlock extends BaseEntityBlock {
	public BarrelBlock(Properties properties) {
		super(properties);
	}

	/**
	 * {@code UseBlockCallback} listener, registered by {@link Ic2Brewing#register()}: it runs before
	 * the game skips the block for a sneaking player, so a sneaking fill reaches the barrel. The
	 * client answers for any input (the server decides).
	 */
	static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		if (player.isSpectator() || !level.getBlockState(pos).is(Ic2Brewing.BARREL)) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		BarrelRule.Input input = inputOf(stack);
		if (input == null) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (!(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) {
			return InteractionResult.PASS;
		}
		int taken = barrel.rule().fill(input, stack.getCount(), player.isShiftKeyDown(), new Random(level.getRandom().nextLong()));
		if (taken <= 0) {
			return InteractionResult.PASS;
		}
		if (input == BarrelRule.Input.WATER_BUCKET) {
			player.setItemInHand(hand, new ItemStack(Items.BUCKET));
		} else {
			stack.shrink(taken);
		}
		barrel.setChanged();
		return InteractionResult.SUCCESS;
	}

	/** The barrel input an item is, or {@code null}. */
	static BarrelRule.@Nullable Input inputOf(ItemStack stack) {
		if (stack.is(Items.WATER_BUCKET)) {
			return BarrelRule.Input.WATER_BUCKET;
		}
		if (stack.is(Ic2Materials.WATER_CELL)) {
			return BarrelRule.Input.WATER_CELL;
		}
		if (stack.is(Items.WHEAT)) {
			return BarrelRule.Input.WHEAT;
		}
		if (stack.is(Ic2Crops.HOPS)) {
			return BarrelRule.Input.HOPS;
		}
		if (stack.is(Items.SUGAR_CANE)) {
			return BarrelRule.Input.SUGAR_CANE;
		}
		return null;
	}

	/** Hitting the barrel drops it as an item holding its drink and turns the block back into a wooden scaffold. */
	@Override
	protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
		if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) {
			return;
		}
		popResource(level, pos, BarrelItem.of(Booze.of(barrel.rule())));
		level.setBlock(pos, Ic2Construction.SCAFFOLD.defaultBlockState(), Block.UPDATE_ALL);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new BarrelBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, Ic2Brewing.BARREL_ENTITY, BarrelBlockEntity::serverTick);
	}

	/**
	 * The barrel item: put on a wooden scaffold that is not reinforced, it turns the scaffold into a
	 * barrel holding its drink. Named "Empty Booze Barrel" or "&lt;litres&gt;L Booze Barrel".
	 */
	public static class BarrelItem extends Item {
		/** Name of a barrel item with litres in it; the argument is the litres. */
		public static final String FILLED_NAME = "item." + GoodOldTimes.MOD_ID + ".booze_barrel.filled";

		public BarrelItem(Item.Properties properties) {
			super(properties);
		}

		/** A barrel item holding {@code booze}. */
		public static ItemStack of(Booze booze) {
			ItemStack stack = new ItemStack(Ic2Brewing.BARREL_ITEM);
			stack.set(Ic2Brewing.BOOZE, booze);
			return stack;
		}

		@Override
		public InteractionResult useOn(UseOnContext context) {
			Level level = context.getLevel();
			BlockPos pos = context.getClickedPos();
			BlockState state = level.getBlockState(pos);
			if (!state.is(Ic2Construction.SCAFFOLD) || state.getValue(ScaffoldBlock.STRENGTH) >= ScaffoldRule.Kind.WOOD.reinforced()) {
				return InteractionResult.PASS;
			}
			if (!level.isClientSide()) {
				ItemStack stack = context.getItemInHand();
				level.setBlock(pos, Ic2Brewing.BARREL.defaultBlockState(), Block.UPDATE_ALL);
				if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) {
					barrel.setRule(BarrelRule.placed(stack.getOrDefault(Ic2Brewing.BOOZE, Booze.EMPTY)));
				}
				Player player = context.getPlayer();
				if (player == null || !player.hasInfiniteMaterials()) {
					stack.shrink(1);
				}
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		public Component getName(ItemStack stack) {
			int amount = stack.getOrDefault(Ic2Brewing.BOOZE, Booze.EMPTY).amount();
			return amount > 0 ? Component.translatable(FILLED_NAME, amount) : super.getName(stack);
		}
	}
}
