package com.goodoldtimes.redpower;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BlueprintItem;
import com.goodoldtimes.enderstorage.EnderStorage;
import com.goodoldtimes.forestry.BeeData;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.ic2.ElectricItem;
import com.goodoldtimes.ic2.Ic2Brewing;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.RemoteItem;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.redpower.machine.ItemMatch;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The works of the filter, the item detector and the regulator, which compare items. */
final class SorterWorks {
	private static final int SLOT_SIZE = 18;
	private static final int GRID = 9;
	private static final int GRID_ROW = 3;
	/** Where a work saves the colour of what it sends. */
	private static final String COLOUR = "colour";
	/** Where a work saves the colour of what it sends. */
	private SorterWorks() {
	}

	static MachineWork of(MachineKind kind) {
		return switch (kind) {
			case FILTER -> new Filter();
			default -> MachineWork.IDLE;
		};
	}

	/** Nine slots in rows of three. */
	private static List<MachineWork.Slot> grid(int first, int x, int y, boolean filled) {
		return IntStream.range(0, GRID)
				.mapToObj(slot -> new MachineWork.Slot(first + slot, x + SLOT_SIZE * (slot % GRID_ROW), y + SLOT_SIZE * (slot / GRID_ROW), filled)).toList();
	}

	private static boolean onAxis(MachineBlockEntity machine, int side) {
		return side == machine.rotation() || side == (machine.rotation() ^ 1);
	}

	/** The two faces that tubes join: the output and the work face. */
	private static int axis(MachineBlockEntity machine) {
		return 1 << machine.rotation() | 1 << (machine.rotation() ^ 1);
	}

	/** The nine slots from {@code first} on, by the four faces off the axis. */
	private static int[] besideTheAxis(MachineBlockEntity machine, int side, int first) {
		return onAxis(machine, side) ? new int[0] : IntStream.range(first, first + GRID).toArray();
	}

	private static int loadColour(ValueInput input) {
		return Math.clamp(input.getIntOr(COLOUR, 0), 0, MachineWork.Button.COLOURS - 1);
	}

	/** The stacks of the game as the machines compare them. Made at the first comparison, when every mod has its components. */
	static final class Stacks implements ItemMatch.View<ItemStack> {
		static final ItemMatch<ItemStack> MATCH = new ItemMatch<>(new Stacks());

		/** What was the id or the number of the item in 1.2.5, and is in a component now. */
		private static final List<DataComponentType<?>> KIND = List.of(DataComponents.POTION_CONTENTS, DataComponents.MAP_ID, RedPowerMicro.PART,
				EnderStorage.FREQUENCY, WirelessFrequency.FREQUENCY, RemoteItem.FREQUENCY, Ic2Brewing.BOOZE, BlueprintItem.WRITTEN,
				PortalGun.CHANNEL, PortalGun.SINGLE, PortalGun.LAST);
		/** The wear at which an electric item of the original would break; it showed the charge as wear, 1 when full and 26 when empty. */
		private static final int ELECTRIC_WEAR = 27;

		private Stacks() {
		}

		@Override
		public Object item(ItemStack stack) {
			return stack.getItem();
		}

		@Override
		public Object distinction(ItemStack stack) {
			List<Object> kind = new ArrayList<>();
			KIND.forEach(type -> kind.add(stack.get(type)));
			// The number of a bee was its species; the rest of its genes was data.
			kind.add(Optional.ofNullable(stack.get(ForestryBees.BEE)).map(BeeData::genome).map(genome -> genome.species()));
			return kind;
		}

		@Override
		public int wear(ItemStack stack) {
			if (stack.getItem() instanceof ElectricItem item) {
				long capacity = item.spec().maxCharge();
				return 1 + (int) ((capacity - Ic2Electric.charge(stack)) * (ELECTRIC_WEAR - 2) / capacity);
			}
			return stack.getDamageValue();
		}

		@Override
		public int largestWear(ItemStack stack) {
			return stack.getItem() instanceof ElectricItem ? ELECTRIC_WEAR : stack.getMaxDamage();
		}

		@Override
		public int count(ItemStack stack) {
			return stack.getCount();
		}
	}

	/** Adds a stack to the first of the list that has the same data and room, or as one more. */
	private static void gather(List<ItemStack> stacks, ItemStack more) {
		for (ItemStack stack : stacks) {
			if (ItemStack.isSameItemSameComponents(stack, more) && stack.getCount() + more.getCount() <= stack.getMaxStackSize()) {
				stack.grow(more.getCount());
				return;
			}
		}
		stacks.add(more);
	}

	/** A transposer with a pattern of nine slots, which paints what it sends. With no pattern a pulse takes a whole stack. */
	private static final class Filter extends BasicWorks.Transposer {
		private static final int COLOUR_BUTTON = 0;
		private static final Layout LAYOUT = new Layout(GoodOldTimes.id("redpower_filter"), 166, 60, grid(0, 62, 17, true),
				List.of(new Button(COLOUR_BUTTON, 118, 55, 12, 12, Button.COLOURS, "gui.good-old-times.redpower.machine_colour", 176, 0)),
				List.of(), 8, 84);

		private int colour;

		private static ItemMatch<ItemStack>.Pattern pattern(MachineBlockEntity machine) {
			return Stacks.MATCH.pattern(machine.inventory().getItems());
		}

		@Override
		protected boolean accepts(MachineBlockEntity machine, ItemStack stack) {
			return pattern(machine).accepts(stack);
		}

		@Override
		protected int colour(MachineBlockEntity machine) {
			return colour;
		}

		/** The amount of the first stack of the pattern that the inventory completes, or nothing; what differs in data comes in stacks of its own. */
		@Override
		protected List<ItemStack> take(MachineBlockEntity machine, Storage<ItemVariant> from) {
			List<StorageView<ItemVariant>> views = new ArrayList<>();
			List<ItemStack> stock = new ArrayList<>();
			for (StorageView<ItemVariant> view : from.nonEmptyViews()) {
				ItemStack offered = offered(view);
				if (!offered.isEmpty()) {
					views.add(view);
					stock.add(offered);
				}
			}
			int[] taken = choose(machine, stock);
			List<ItemStack> stacks = new ArrayList<>();
			try (Transaction transaction = Transaction.openOuter()) {
				for (int slot = 0; slot < taken.length; slot++) {
					if (taken[slot] > 0) {
						if (views.get(slot).extract(ItemVariant.of(stock.get(slot)), taken[slot], transaction) != taken[slot]) {
							return List.of();
						}
						gather(stacks, stock.get(slot).copyWithCount(taken[slot]));
					}
				}
				transaction.commit();
			}
			return stacks;
		}

		/** What a slot gives, which may be less than it shows. */
		private static ItemStack offered(StorageView<ItemVariant> view) {
			ItemVariant item = view.getResource();
			try (Transaction transaction = Transaction.openOuter()) {
				return item.toStack((int) Math.min(view.extract(item, view.getAmount(), transaction), Integer.MAX_VALUE));
			}
		}

		/** How many to take of each stack. */
		private static int[] choose(MachineBlockEntity machine, List<ItemStack> stock) {
			ItemMatch<ItemStack>.Pattern pattern = pattern(machine);
			if (pattern.isEmpty()) {
				int[] whole = new int[stock.size()];
				if (whole.length > 0) {
					whole[0] = Math.min(stock.getFirst().getCount(), stock.getFirst().getMaxStackSize());
				}
				return whole;
			}
			int complete = pattern.firstComplete(stock);
			if (complete < 0) {
				return new int[0];
			}
			ItemStack wanted = machine.inventory().getItem(complete);
			return Stacks.MATCH.gather(wanted, wanted.getCount(), stock);
		}

		@Override
		public int slots() {
			return GRID;
		}

		@Override
		public int[] slotsOf(MachineBlockEntity machine, int side) {
			return besideTheAxis(machine, side, 0);
		}

		@Override
		public Layout layout() {
			return LAYOUT;
		}

		@Override
		public int button(MachineBlockEntity machine, int id) {
			return colour;
		}

		@Override
		public void press(MachineBlockEntity machine, int id, int state) {
			colour = state;
			machine.setChanged();
		}

		@Override
		public void save(ValueOutput output) {
			output.putInt(COLOUR, colour);
		}

		@Override
		public void load(ValueInput input) {
			colour = loadColour(input);
		}
	}
}
