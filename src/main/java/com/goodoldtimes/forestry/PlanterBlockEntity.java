package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.forestry.cultivation.PlanterKind;
import com.goodoldtimes.forestry.cultivation.PlanterRule;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** A planter in the world; which of the seven it is comes from its block. */
public class PlanterBlockEntity extends FactoryMachineBlockEntity implements ExtendedMenuProvider<BlockPos> {
	private static final int MIN_MJ = 10;
	private static final int MAX_MJ = 20;
	private static final int ACTIVATION_MJ = 20;
	private static final int CAPACITY_MJ = 500;

	private final PlanterKind kind;

	public PlanterBlockEntity(BlockPos pos, BlockState state) {
		super(ForestryPlanters.BLOCK_ENTITY, pos, state, PlanterRule.SLOTS, new MjBuffer(MIN_MJ, MAX_MJ, ACTIVATION_MJ, CAPACITY_MJ));
		this.kind = ((PlanterBlock) state.getBlock()).kind();
	}

	public PlanterKind kind() {
		return kind;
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
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return false;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return false;
	}

	/** The name of the block: the seven share one block entity type. */
	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return PlanterMenu.server(containerId, inventory, this);
	}

	/** The menu finds the planter by its position. */
	@Override
	public BlockPos getScreenOpeningData(ServerPlayer player) {
		return worldPosition;
	}
}
