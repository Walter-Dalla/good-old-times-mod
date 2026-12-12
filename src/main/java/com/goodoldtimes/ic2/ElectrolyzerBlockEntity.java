package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.machine.ElectrolyzerRule;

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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The electrolyzer over {@link ElectrolyzerRule}: not on the EU network. Every tick it works
 * against the first storage block (BatBox, MFE, MFSU) found beside it, in the order of
 * {@link #NEIGHBOURS}, and is lit while it moves energy or a cell; with none beside it, it stays
 * dark. Two slots: 0 water cells, 1 electrolyzed water cells. Hoppers reach the electrolyzed cells
 * through the bottom and the water cells through the other five faces. Saves {@code energy} (the
 * EU held inside) and the slots in the vanilla container form.
 */
public class ElectrolyzerBlockEntity extends BaseContainerBlockEntity
		implements WorldlyContainer, MachineBlock.Ticking, SpecialMachineMenu.Machine {
	public static final int WATER_SLOT = 0;
	public static final int ELECTROLYZED_SLOT = 1;
	public static final int SLOTS = 2;
	/** Screen number ({@link SpecialMachineMenu#value}): the EU held inside. */
	public static final int VALUE_ENERGY = 0;
	/** Where a storage block is looked for, in this order, as in 1.2.5: below, above, west, east, north, south. */
	static final Direction[] NEIGHBOURS = {Direction.DOWN, Direction.UP, Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};
	private static final String ENERGY_TAG = "energy";
	/** The 1.2.5 rule: the screen stays open while the player is within 8 blocks of the block's centre. */
	private static final double MAX_USE_DISTANCE_SQR = 8.0 * 8.0;

	private final ElectrolyzerRule rule = new ElectrolyzerRule();
	private final Cells cells = new Cells();
	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

	public ElectrolyzerBlockEntity(BlockPos pos, BlockState state) {
		super(Ic2Machines.ELECTROLYZER_ENTITY, pos, state);
	}

	/** The electrolyzer's rule: the EU held inside. */
	public ElectrolyzerRule rule() {
		return rule;
	}

	@Override
	public void serverTick(ServerLevel level) {
		int energy = rule.energy();
		boolean wasActive = getBlockState().getValue(MachineBlock.ACTIVE);
		EuStorageBlockEntity storage = storage(level);
		boolean active = storage != null && rule.tick(new Storage(storage), cells);
		if (active != wasActive) {
			MachineBlock.setActive(level, worldPosition, active);
		}
		if (rule.energy() != energy) {
			setChanged();
		}
	}

	/**
	 * The first storage block beside the electrolyzer, in the order of {@link #NEIGHBOURS}; null for
	 * none. A neighbour in a chunk that is not loaded counts as none: looking never loads a chunk.
	 */
	private @Nullable EuStorageBlockEntity storage(ServerLevel level) {
		for (Direction direction : NEIGHBOURS) {
			BlockPos pos = worldPosition.relative(direction);
			if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof EuStorageBlockEntity storage && !storage.isRemoved()) {
				return storage;
			}
		}
		return null;
	}

	/** A storage block seen by the rule: tier 1 BatBox, 2 MFE, 3 MFSU. */
	private record Storage(EuStorageBlockEntity block) implements ElectrolyzerRule.Storage {
		@Override
		public int energy() {
			return block.buffer().energy();
		}

		@Override
		public int capacity() {
			return block.buffer().tier().capacity();
		}

		@Override
		public int tier() {
			return switch (block.buffer().tier()) {
				case BATBOX -> 1;
				case MFE -> 2;
				case MFSU -> 3;
			};
		}

		@Override
		public void setEnergy(int energy) {
			block.buffer().setEnergy(energy);
			block.setChanged();
		}
	}

	/** The two slots seen by the rule. */
	private final class Cells implements ElectrolyzerRule.Cells {
		@Override
		public boolean canElectrolyze() {
			return items.get(WATER_SLOT).is(Ic2Materials.WATER_CELL) && hasRoom(ELECTROLYZED_SLOT, Ic2Materials.ELECTROLYZED_WATER_CELL);
		}

		@Override
		public boolean canRecover() {
			return items.get(ELECTROLYZED_SLOT).is(Ic2Materials.ELECTROLYZED_WATER_CELL) && hasRoom(WATER_SLOT, Ic2Materials.WATER_CELL);
		}

		@Override
		public void electrolyze() {
			move(WATER_SLOT, ELECTROLYZED_SLOT, Ic2Materials.ELECTROLYZED_WATER_CELL);
		}

		@Override
		public void recover() {
			move(ELECTROLYZED_SLOT, WATER_SLOT, Ic2Materials.WATER_CELL);
		}
	}

	/** {@code slot} is empty or holds {@code item} below a full stack. */
	private boolean hasRoom(int slot, Item item) {
		ItemStack stack = items.get(slot);
		return stack.isEmpty() || stack.is(item) && stack.getCount() < stack.getMaxStackSize();
	}

	/** One item leaves {@code from}; one {@code made} joins {@code to}. */
	private void move(int from, int to, Item made) {
		items.get(from).shrink(1);
		ItemStack target = items.get(to);
		if (target.isEmpty()) {
			items.set(to, new ItemStack(made));
		} else {
			target.grow(1);
		}
		setChanged();
	}

	@Override
	public int menuValue(int index) {
		return index == VALUE_ENERGY ? rule.energy() : 0;
	}

	/** Water cells in slot 0, electrolyzed water cells in slot 1. */
	public static boolean acceptsInSlot(int slot, ItemStack stack) {
		return switch (slot) {
			case WATER_SLOT -> stack.is(Ic2Materials.WATER_CELL);
			case ELECTROLYZED_SLOT -> stack.is(Ic2Materials.ELECTROLYZED_WATER_CELL);
			default -> false;
		};
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return acceptsInSlot(slot, stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return side == Direction.DOWN ? new int[] {ELECTROLYZED_SLOT} : new int[] {WATER_SLOT};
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
		return SpecialMachineMenu.server(SpecialMachineMenu.Kind.ELECTROLYZER, containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		rule.setEnergy(input.getIntOr(ENERGY_TAG, 0));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(ENERGY_TAG, rule.energy());
	}
}
