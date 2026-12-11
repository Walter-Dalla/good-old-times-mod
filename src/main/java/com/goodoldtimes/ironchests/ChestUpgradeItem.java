package com.goodoldtimes.ironchests;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ironchests.ChestUpgrade.Source;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A chest upgrade: used on a placed chest of its source tier (or, for the two copper upgrades,
 * on any of the game's copper chests), it turns that chest into its target tier in place, keeping
 * facing, waterlogging, every stack in its slot and the custom name. Refused while anyone has the
 * chest open. Handled before the block's own use, as in 1.2.5, so a plain right click upgrades
 * instead of opening the chest; a refused click falls through to the normal use.
 */
public class ChestUpgradeItem extends Item {
	private final ChestUpgrade upgrade;

	public ChestUpgradeItem(ChestUpgrade upgrade, Properties properties) {
		super(properties);
		this.upgrade = upgrade;
	}

	public ChestUpgrade upgrade() {
		return upgrade;
	}

	/** {@code UseBlockCallback} listener, registered by {@link IronChests#register()}. */
	static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSpectator() || !(stack.getItem() instanceof ChestUpgradeItem item)) {
			return InteractionResult.PASS;
		}
		BlockPos pos = hit.getBlockPos();
		if (!player.mayUseItemAt(pos, hit.getDirection(), stack)) {
			return InteractionResult.PASS;
		}
		return item.tryUpgrade(player, level, pos, stack);
	}

	/**
	 * Applies this upgrade to the chest at {@code pos}. Client side only checks the source (the
	 * server decides); server side refuses an open chest, swaps the block and consumes one item.
	 */
	public InteractionResult tryUpgrade(Player player, Level level, BlockPos pos, ItemStack stack) {
		BlockState state = level.getBlockState(pos);
		BlockEntity blockEntity = level.getBlockEntity(pos);
		Source source;
		int openCount;
		if (state.getBlock() instanceof IronChestBlock block && blockEntity instanceof IronChestBlockEntity chest) {
			source = Source.of(block.variant());
			openCount = chest.openCount();
		} else if (state.is(BlockTags.COPPER_CHESTS) && blockEntity instanceof ChestBlockEntity) {
			source = Source.VANILLA_COPPER;
			openCount = ChestBlockEntity.getOpenCount(level, pos);
		} else {
			return InteractionResult.PASS;
		}
		if (!upgrade.canUpgrade(source)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (openCount > 0) {
			return InteractionResult.PASS;
		}
		swap(level, pos, state, (BaseContainerBlockEntity) blockEntity);
		stack.consume(1, player);
		return InteractionResult.SUCCESS;
	}

	private void swap(Level level, BlockPos pos, BlockState state, BaseContainerBlockEntity old) {
		DataComponentMap oldComponents = old.collectComponents();
		DataComponentMap kept = DataComponentMap.builder()
				.set(DataComponents.CUSTOM_NAME, oldComponents.get(DataComponents.CUSTOM_NAME))
				.set(DataComponents.LOCK, oldComponents.get(DataComponents.LOCK))
				.build();
		// Empty the old chest first: replacing the block would otherwise scatter its content.
		List<ItemStack> stacks = new ArrayList<>(old.getContainerSize());
		for (int i = 0; i < old.getContainerSize(); i++) {
			stacks.add(old.removeItemNoUpdate(i));
		}

		BlockState target = IronChests.block(upgrade.target()).defaultBlockState()
				.setValue(IronChestBlock.FACING, state.getValue(IronChestBlock.FACING))
				.setValue(IronChestBlock.WATERLOGGED, state.getValue(IronChestBlock.WATERLOGGED));
		level.setBlock(pos, target, Block.UPDATE_ALL);

		if (!(level.getBlockEntity(pos) instanceof IronChestBlockEntity fresh)) {
			stacks.forEach(stack -> dropAbove(level, pos, stack));
			return;
		}
		fresh.applyComponents(kept, DataComponentPatch.EMPTY);
		for (int i = 0; i < stacks.size(); i++) {
			ItemStack stack = stacks.get(i);
			if (i < fresh.getContainerSize()) {
				fresh.setItem(i, stack);
			} else {
				// Cannot happen with the six upgrades (the target is never smaller); kept as a defence.
				dropAbove(level, pos, stack);
			}
		}
		fresh.setChanged();
	}

	private static void dropAbove(Level level, BlockPos pos, ItemStack stack) {
		if (!stack.isEmpty()) {
			Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), stack);
		}
	}
}
