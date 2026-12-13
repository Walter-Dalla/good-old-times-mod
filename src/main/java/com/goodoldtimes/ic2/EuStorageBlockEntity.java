package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;
import com.goodoldtimes.ic2.energy.EuSource;
import com.goodoldtimes.ic2.energy.RedstoneMode;
import com.goodoldtimes.ic2.energy.StorageBuffer;
import com.goodoldtimes.ic2.energy.StorageTier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The energy and the two slots of a storage block. A source and a sink of the EU network: it
 * emits only through its facing and accepts through the other five faces. Saves {@code energy},
 * {@code redstone_mode} (0 … 5) and the slots in the vanilla container form.
 */
public class EuStorageBlockEntity extends BaseContainerBlockEntity implements EuSource, EuSink, WorldlyContainer {
	/** The upper slot: charges an electric item. */
	public static final int CHARGE_SLOT = 0;
	/** The lower slot: discharges an electric item, burns redstone dust or spends a single-use battery. */
	public static final int DISCHARGE_SLOT = 1;
	private static final int SLOTS = 2;
	private static final String ENERGY_TAG = "energy";
	private static final String REDSTONE_MODE_TAG = "redstone_mode";
	/** EU one redstone dust gives in the lower slot. */
	public static final int REDSTONE_EU = 500;
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;

	private final StorageBuffer buffer;
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	/** The redstone answer the neighbours were last told. */
	private boolean redstone;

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

	/**
	 * Server ticker: charges the item in the upper slot, takes energy from the lower slot, sends one
	 * packet through the facing, then shows whether the block is full.
	 */
	public static void serverTick(Level level, BlockPos pos, BlockState state, EuStorageBlockEntity storage) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		int before = storage.buffer.energy();
		boolean slotsChanged = storage.chargeUpper();
		slotsChanged |= storage.dischargeLower();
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
		boolean redstone = storage.buffer.emitsRedstone();
		if (redstone != storage.redstone) {
			storage.redstone = redstone;
			level.updateNeighborsAt(pos, current.getBlock());
		}
		if (slotsChanged || storage.buffer.energy() != before) {
			storage.setChanged();
		}
	}

	/** The voltage tier of a storage block as a source or sink of electric items: BatBox 1, MFE 2, MFSU 3. */
	public static int itemTier(StorageTier tier) {
		return switch (tier) {
			case BATBOX -> 1;
			case MFE -> 2;
			case MFSU -> 3;
		};
	}

	/** The electric item in the upper slot takes what it can of the energy held, within its transfer limit. */
	private boolean chargeUpper() {
		ItemStack upper = items.get(CHARGE_SLOT);
		int energy = buffer.energy();
		if (energy <= 0 || !Ic2Electric.isElectric(upper)) {
			return false;
		}
		int sent = Ic2Electric.charge(upper, energy, itemTier(buffer.tier()), false, false);
		buffer.setEnergy(energy - sent);
		return sent > 0;
	}

	/**
	 * While the block wants energy: a providing electric item in the lower slot gives up to the room
	 * left, within its transfer limit; redstone dust gives {@link #REDSTONE_EU} and a single-use
	 * battery {@link SingleUseBatteryItem#ENERGY}, one item spent, only when the whole value fits.
	 */
	private boolean dischargeLower() {
		ItemStack lower = items.get(DISCHARGE_SLOT);
		if (!buffer.demands() || lower.isEmpty()) {
			return false;
		}
		if (Ic2Electric.isElectric(lower)) {
			if (!Ic2Electric.provides(lower)) {
				return false;
			}
			int room = buffer.tier().capacity() - buffer.energy();
			int gain = Ic2Electric.discharge(lower, room, itemTier(buffer.tier()), false, false);
			buffer.setEnergy(buffer.energy() + gain);
			return gain > 0;
		}
		int gain = lower.is(Items.REDSTONE) ? REDSTONE_EU : lower.is(Ic2ElectricItems.SINGLE_USE_BATTERY) ? SingleUseBatteryItem.ENERGY : 0;
		if (gain > 0 && buffer.feed(gain)) {
			lower.shrink(1);
			return true;
		}
		return false;
	}

	/**
	 * Whether the block gives a redstone signal now. Follows the redstone mode, but changes only in
	 * the server tick, which is also when the neighbours are told.
	 */
	public boolean emitsRedstone() {
		return redstone;
	}

	/**
	 * What a slot takes on a block of {@code tier}: an electric item of that tier at most in the upper
	 * one; in the lower one a providing electric item of that tier at most, redstone dust or a
	 * single-use battery.
	 */
	public static boolean acceptsInSlot(StorageTier tier, int slot, ItemStack stack) {
		if (slot == CHARGE_SLOT) {
			return Ic2Electric.isElectric(stack) && electricTier(stack) <= itemTier(tier);
		}
		if (slot == DISCHARGE_SLOT) {
			return Ic2Electric.provides(stack) && electricTier(stack) <= itemTier(tier)
					|| stack.is(Items.REDSTONE) || stack.is(Ic2ElectricItems.SINGLE_USE_BATTERY);
		}
		return false;
	}

	private static int electricTier(ItemStack stack) {
		return stack.getItem() instanceof ElectricItem item ? item.spec().tier() : Integer.MAX_VALUE;
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(buffer.tier(), slot, stack);
	}

	/** Hoppers reach the lower slot through the bottom face and the upper slot through the other five. */
	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? new int[] {DISCHARGE_SLOT} : new int[] {CHARGE_SLOT};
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
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= MAX_USE_DISTANCE_SQR;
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
		return EuStorageMenu.server(containerId, inventory, this);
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
