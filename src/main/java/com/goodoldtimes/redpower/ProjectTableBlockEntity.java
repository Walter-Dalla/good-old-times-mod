package com.goodoldtimes.redpower;

import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.micro.BenchRefillRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The items of a project table, saved in the vanilla container form: slots 0 to 8 are the crafting
 * grid, 9 to 26 the stock. Automation reaches the stock only, through every side.
 */
public class ProjectTableBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	/** The first stock slot; the grid is before it. */
	public static final int STOCK_FIRST = BenchRefillRule.GRID;
	public static final int SLOTS = STOCK_FIRST + BenchRefillRule.STOCK;
	private static final int MAX_STACK_SIZE = 64;
	/** The screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int[] STOCK = IntStream.range(STOCK_FIRST, SLOTS).toArray();

	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

	public ProjectTableBlockEntity(BlockPos pos, BlockState state) {
		super(RedPowerBench.PROJECT_TABLE_ENTITY, pos, state);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return STOCK.clone();
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot >= STOCK_FIRST;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot >= STOCK_FIRST;
	}

	@Override
	public int getMaxStackSize() {
		return MAX_STACK_SIZE;
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container.good-old-times.project_table");
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return ProjectTableMenu.server(containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
	}
}
