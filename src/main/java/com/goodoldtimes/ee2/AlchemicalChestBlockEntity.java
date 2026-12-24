package com.goodoldtimes.ee2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.storage.RepairRule;
import com.goodoldtimes.ee2.storage.StorageAdapter;
import com.goodoldtimes.ee2.storage.StorageEffects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The 104 slots of an alchemical chest and what the items in them do each tick ({@link StorageEffects}). Only the
 * items are saved: the effects are read again from them, and the repair counter and the lid start over.
 */
public class AlchemicalChestBlockEntity extends BaseContainerBlockEntity {
	public static final int SLOTS = 104;
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;

	private final RepairRule repair = new RepairRule();
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	/** What the content does; null until it is read, on the first tick or change after the chest is made or loaded. */
	private @Nullable StorageEffects effects;

	public AlchemicalChestBlockEntity(BlockPos pos, BlockState state) {
		super(Ee2Chest.ALCHEMICAL_CHEST_BLOCK_ENTITY, pos, state);
	}

	static void serverTick(Level level, BlockPos pos, BlockState state, AlchemicalChestBlockEntity chest) {
		if (chest.repair.tick(chest.effects().repair())) {
			StorageAdapter.repair(chest, SLOTS);
		}
	}

	static void clientTick(Level level, BlockPos pos, BlockState state, AlchemicalChestBlockEntity chest) {
	}

	private StorageEffects effects() {
		if (effects == null) {
			effects = StorageAdapter.effects(this, SLOTS);
		}
		return effects;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (level != null && !level.isClientSide()) {
			effects = StorageAdapter.effects(this, SLOTS);
		}
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	public int getMaxStackSize() {
		return 64;
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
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
		throw new UnsupportedOperationException("the menu comes with ee2-transmutation-33");
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		effects = null;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
	}
}
