package com.goodoldtimes.advancedmachines;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.ElectricMachineBlockEntity;
import com.goodoldtimes.ic2.Ic2Energy;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.energy.EuNode;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.EuSink;
import com.goodoldtimes.ic2.machine.Upgrades;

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
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * An Advanced Machines machine, one class for the three {@link AdvancedKind}s: its energy
 * ({@link AdvancedBuffer}), its spin ({@link SpinRule}) and its slots: 0 input, 1 the lower slot,
 * then the {@link AdvancedKind#outputs()} outputs, then four upgrades, then for the rotary macerator
 * the supplement. A sink of the EU network on every face. Hoppers reach the input through the top,
 * the lower slot through the bottom and the outputs through the four sides; the supplement only by
 * hand. Saves {@code energy}, {@code speed}, {@code progress} and the slots in the vanilla
 * container form.
 */
public class AdvancedMachineBlockEntity extends BaseContainerBlockEntity implements EuSink, WorldlyContainer, MachineBlock.Ticking {
	public static final int INPUT_SLOT = 0;
	public static final int LOWER_SLOT = 1;
	public static final int FIRST_OUTPUT_SLOT = 2;
	public static final int UPGRADE_SLOTS = 4;
	private static final String ENERGY_TAG = "energy";
	private static final String SPEED_TAG = "speed";
	private static final String PROGRESS_TAG = "progress";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;
	private static final int[] TOP = {INPUT_SLOT};
	private static final int[] BOTTOM = {LOWER_SLOT};

	private final AdvancedKind kind;
	private final AdvancedBuffer buffer;
	private final SpinRule spin = new SpinRule();
	private final int[] sides;
	private NonNullList<ItemStack> items;

	public AdvancedMachineBlockEntity(BlockPos pos, BlockState state) {
		super(AdvancedMachines.ADVANCED_MACHINE, pos, state);
		this.kind = state.getBlock() instanceof AdvancedMachineBlock block ? block.kind() : AdvancedKind.ROTARY_MACERATOR;
		this.buffer = new AdvancedBuffer(this::explode);
		this.sides = new int[kind.outputs()];
		for (int i = 0; i < sides.length; i++) {
			sides[i] = FIRST_OUTPUT_SLOT + i;
		}
		this.items = NonNullList.withSize(slots(kind), ItemStack.EMPTY);
	}

	/** First upgrade slot: right after the outputs. */
	public static int firstUpgradeSlot(AdvancedKind kind) {
		return FIRST_OUTPUT_SLOT + kind.outputs();
	}

	/** The supplement slot, after the upgrades; only the rotary macerator has it. */
	public static int supplementSlot(AdvancedKind kind) {
		return firstUpgradeSlot(kind) + UPGRADE_SLOTS;
	}

	/** Number of slots of a machine. */
	public static int slots(AdvancedKind kind) {
		return supplementSlot(kind) + (kind.hasSupplement() ? 1 : 0);
	}

	public AdvancedKind kind() {
		return kind;
	}

	public AdvancedBuffer buffer() {
		return buffer;
	}

	public SpinRule spin() {
		return spin;
	}

	private void explode() {
		if (!isRemoved() && level instanceof ServerLevel serverLevel) {
			Ic2Energy.explodeMachine(serverLevel, worldPosition);
		}
	}

	/** The upgrades in the four upgrade slots, counted by type (a stack counts its size). */
	public Upgrades upgrades() {
		int overclockers = 0;
		int transformers = 0;
		int storages = 0;
		int first = firstUpgradeSlot(kind);
		for (int slot = first; slot < first + UPGRADE_SLOTS; slot++) {
			ItemStack stack = items.get(slot);
			if (stack.is(Ic2Materials.OVERCLOCKER_UPGRADE)) {
				overclockers += stack.getCount();
			} else if (stack.is(Ic2Materials.TRANSFORMER_UPGRADE)) {
				transformers += stack.getCount();
			} else if (stack.is(Ic2Materials.ENERGY_STORAGE_UPGRADE)) {
				storages += stack.getCount();
			}
		}
		return new Upgrades(overclockers, transformers, storages);
	}

	@Override
	public boolean emitsTo(EuSide side, EuNode receiver) {
		return false;
	}

	@Override
	public boolean acceptsFrom(EuSide side, EuNode emitter) {
		return true;
	}

	@Override
	public boolean demands() {
		return buffer.demands();
	}

	/** The upgrades are counted again first, as 4.1 did: a transformer upgrade lets a larger packet in. */
	@Override
	public int inject(EuSide from, int amount) {
		buffer.upgrades(upgrades());
		int before = buffer.energy();
		int rest = buffer.inject(amount);
		if (!isRemoved() && buffer.energy() != before) {
			setChanged();
		}
		return rest;
	}

	@Override
	public void serverTick(ServerLevel level) {
	}

	/**
	 * What a slot of {@code kind} takes: anything in the input and the supplement; in the lower slot
	 * what an IC2 machine's lower slot takes; nothing in the outputs; the three upgrades in the
	 * upgrade slots.
	 */
	public static boolean acceptsInSlot(AdvancedKind kind, int slot, ItemStack stack) {
		if (slot == INPUT_SLOT) {
			return true;
		}
		if (slot == LOWER_SLOT) {
			return ElectricMachineBlockEntity.takesInLowerSlot(stack, Integer.MAX_VALUE);
		}
		int firstUpgrade = firstUpgradeSlot(kind);
		if (slot >= firstUpgrade && slot < firstUpgrade + UPGRADE_SLOTS) {
			return ElectricMachineBlockEntity.isUpgrade(stack);
		}
		return kind.hasSupplement() && slot == supplementSlot(kind);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(kind, slot, stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return switch (side) {
			case UP -> TOP.clone();
			case DOWN -> BOTTOM.clone();
			default -> sides.clone();
		};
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

	@Override
	public int getContainerSize() {
		return items.size();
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
		return AdvancedMachineMenu.server(containerId, inventory, this);
	}

	/** The upgrades are applied before the energy: the saved energy loads whole, even above the ceiling. */
	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(slots(kind), ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		buffer.upgrades(upgrades());
		buffer.setEnergy(input.getIntOr(ENERGY_TAG, 0));
		spin.setSpeed(input.getIntOr(SPEED_TAG, 0));
		spin.setProgress(input.getIntOr(PROGRESS_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, buffer.energy());
		output.putInt(SPEED_TAG, spin.speed());
		output.putInt(PROGRESS_TAG, spin.progress());
	}
}
