package com.goodoldtimes.forestry;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The apiarist's chest: {@link BeePages#SLOTS} slots for bees and nothing else. It has no use for MJ and
 * does nothing by itself. Automation, on every face, puts bees in any slot and takes them from any.
 */
public class ApiaristChestBlockEntity extends FactoryMachineBlockEntity {
	public ApiaristChestBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryApiarist.CHEST_ENTITY, pos, state, BeePages.SLOTS, new MjBuffer(0, 0, 0, 0));
	}

	@Override
	protected boolean work() {
		return false;
	}

	@Override
	protected void update() {
	}

	@Override
	protected int workState() {
		return 0;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return stack.is(ForestryBees.BEES);
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return true;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return ApiaristChestMenu.server(containerId, inventory, this, (ServerLevel) Objects.requireNonNull(level));
	}
}
