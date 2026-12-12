package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;
import com.goodoldtimes.ic2.energy.EuSource;
import com.goodoldtimes.ic2.energy.RedstoneMode;
import com.goodoldtimes.ic2.energy.StorageBuffer;
import com.goodoldtimes.ic2.energy.StorageTier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The energy and the two slots of a storage block. A source and a sink of the EU network: it
 * emits only through its facing and accepts through the other five faces. Saves {@code energy},
 * {@code redstone_mode} (0 … 5) and the slots in the vanilla container form.
 */
public class EuStorageBlockEntity extends BaseContainerBlockEntity implements EuSource, EuSink {
	/** The upper slot: charges an electric item. */
	public static final int CHARGE_SLOT = 0;
	/** The lower slot: discharges an electric item or burns redstone dust. */
	public static final int DISCHARGE_SLOT = 1;
	private static final int SLOTS = 2;
	private static final String ENERGY_TAG = "energy";
	private static final String REDSTONE_MODE_TAG = "redstone_mode";

	private final StorageBuffer buffer;
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

	public EuStorageBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2.EU_STORAGE, pos, state);
		StorageTier tier = state.getBlock() instanceof EuStorageBlock block ? block.tier() : StorageTier.BATBOX;
		this.buffer = new StorageBuffer(tier, this::explode);
	}

	public StorageBuffer buffer() {
		return buffer;
	}

	private void explode() {
		if (!isRemoved() && level instanceof ServerLevel serverLevel) {
			Ic2Energy.explodeMachine(serverLevel, worldPosition);
		}
	}

	private EuSide facing() {
		return Ic2Energy.euSide(getBlockState().getValue(EuStorageBlock.FACING));
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return side == facing();
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return side != facing();
	}

	@Override
	public int maxOutput() {
		return buffer.tier().output();
	}

	@Override
	public boolean demands() {
		return buffer.demands();
	}

	@Override
	public int inject(EuSide from, int amount) {
		int before = buffer.energy();
		int rest = buffer.inject(amount);
		if (!isRemoved() && buffer.energy() != before) {
			setChanged();
		}
		return rest;
	}

	/** Server ticker: sends one packet through the facing, then shows whether the block is full. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, EuStorageBlockEntity storage) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		int before = storage.buffer.energy();
		boolean stronglyPowered = level.getDirectSignalTo(pos) > 0;
		storage.buffer.tick(stronglyPowered, amount -> Ic2Energy.network(serverLevel).emit(Ic2Energy.euPos(pos), amount));
		if (storage.isRemoved()) {
			// The packet blew up something whose explosion took this block too.
			return;
		}
		boolean full = storage.buffer.full();
		BlockState current = storage.getBlockState();
		if (current.getValue(EuStorageBlock.ACTIVE) != full) {
			level.setBlock(pos, current.setValue(EuStorageBlock.ACTIVE, full), Block.UPDATE_ALL);
		}
		if (storage.buffer.energy() != before) {
			storage.setChanged();
		}
	}

	/**
	 * A new facing on a standing block changes which neighbours it is linked to. The game marks
	 * this method deprecated for callers; the chunk calls it on every state change of the block.
	 */
	@Override
	@SuppressWarnings("deprecation")
	public void setBlockState(BlockState state) {
		boolean turned = getBlockState().getValue(EuStorageBlock.FACING) != state.getValue(EuStorageBlock.FACING);
		super.setBlockState(state);
		if (turned && !isRemoved() && level instanceof ServerLevel serverLevel) {
			Ic2Energy.nodeRemoved(serverLevel, worldPosition);
			Ic2Energy.nodeAdded(serverLevel, worldPosition);
		}
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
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
		return null;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		buffer.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		int mode = input.getIntOr(REDSTONE_MODE_TAG, 0);
		RedstoneMode[] modes = RedstoneMode.values();
		buffer.setMode(mode >= 0 && mode < modes.length ? modes[mode] : RedstoneMode.NOTHING);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, buffer.energy());
		output.putInt(REDSTONE_MODE_TAG, buffer.mode().ordinal());
	}
}
