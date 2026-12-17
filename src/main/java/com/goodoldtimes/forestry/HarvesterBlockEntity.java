package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.cultivation.HarvesterRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** A harvester in the world, of the kind of its {@link HarvesterBlock}. */
public class HarvesterBlockEntity extends FactoryMachineBlockEntity {
	private static final int MIN_MJ = 20;
	private static final int MAX_MJ = 40;
	private static final int ACTIVATION_MJ = 40;
	private static final int CAPACITY_MJ = 500;

	public HarvesterBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryHarvesters.BLOCK_ENTITY, pos, state, HarvesterRule.SLOTS,
				new MjBuffer(MIN_MJ, MAX_MJ, ACTIVATION_MJ, CAPACITY_MJ));
	}

	@Override
	protected boolean work() {
		return false;
	}

	/** Nothing: a harvester only works on its energy. */
	@Override
	protected void update() {
	}

	@Override
	protected int workState() {
		return 0;
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return false;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return false;
	}

	/** Never reached: {@link HarvesterBlock} gives no menu. */
	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		throw new UnsupportedOperationException("a harvester has no screen");
	}
}
