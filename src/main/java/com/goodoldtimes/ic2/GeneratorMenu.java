package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.generator.GeneratorKind;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A generator's screen slots, laid out by its {@link GeneratorKind} (one menu type per kind): the
 * charge slot (index 0), the fuel slot (1) for the kinds that have one, then the 27 slots of the
 * player inventory and the 9 of the hotbar. Three data slots carry the stored EU, the fuel gauge and
 * its full mark (each fits the 16-bit channel: at most 4000, 24000 and 24000).
 * <p>
 * The slot positions are where the original sheet of the kind, {@code gui/container/<id>.png}, draws
 * the slot frames.
 */
public class GeneratorMenu extends AbstractContainerMenu {
	/** Fuel generator and geothermal generator: charge (65, 17), fuel (65, 53). */
	private static final int[][] FUEL_LEFT = {{65, 17}, {65, 53}};
	/** Water mill: charge (80, 17), fuel (80, 53). */
	private static final int[][] FUEL_MIDDLE = {{80, 17}, {80, 53}};
	/** Solar panel and wind mill: the charge slot alone, (80, 26). */
	private static final int[][] CHARGE_ONLY = {{80, 26}};
	private static final int INVENTORY_X = 8;
	private static final int INVENTORY_Y = 84;
	private static final int DATA_STORED = 0;
	private static final int DATA_FUEL = 1;
	private static final int DATA_FUEL_FULL = 2;
	private static final int DATA_COUNT = 3;

	private final GeneratorKind kind;
	private final Container container;
	private final ContainerData data;
	private final int slotCount;

	private GeneratorMenu(GeneratorKind kind, int containerId, Inventory inventory, Container container, ContainerData data) {
		super(Ic2Generators.menuType(kind), containerId);
		this.kind = kind;
		this.slotCount = GeneratorBlockEntity.slotCount(kind);
		checkContainerSize(container, slotCount);
		checkContainerDataCount(data, DATA_COUNT);
		this.container = container;
		this.data = data;
		container.startOpen(inventory.player);

		int[][] positions = slotPositions(kind);
		for (int index = 0; index < slotCount; index++) {
			int slotIndex = index;
			Slot.Section section = index == GeneratorBlockEntity.CHARGE_SLOT ? Slot.Section.CONTAINER : Slot.Section.FUEL;
			addSlot(new Slot(container, index, positions[index][0], positions[index][1], section) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return GeneratorBlockEntity.acceptsInSlot(kind, slotIndex, stack) && container.canPlaceItem(slotIndex, stack);
				}
			});
		}
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlots(data);
	}

	/** The x, y of each generator slot of {@code kind}, charge slot first. */
	public static int[][] slotPositions(GeneratorKind kind) {
		return switch (kind) {
			case GENERATOR, GEOTHERMAL -> FUEL_LEFT;
			case WATER_MILL -> FUEL_MIDDLE;
			case SOLAR_PANEL, WIND_MILL -> CHARGE_ONLY;
		};
	}

	/** Server side: the menu over a placed generator. */
	public static GeneratorMenu server(int containerId, Inventory inventory, GeneratorBlockEntity generator) {
		ContainerData data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_STORED -> generator.buffer().stored();
					case DATA_FUEL -> generator.gauge();
					case DATA_FUEL_FULL -> generator.gaugeFull();
					default -> 0;
				};
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA_COUNT;
			}
		};
		return new GeneratorMenu(generator.kind(), containerId, inventory, generator, data);
	}

	/** Client side: built by the kind's menu type, over an empty container and data the server fills. */
	public static GeneratorMenu client(GeneratorKind kind, int containerId, Inventory inventory) {
		return new GeneratorMenu(kind, containerId, inventory, new SimpleContainer(GeneratorBlockEntity.slotCount(kind)),
				new SimpleContainerData(DATA_COUNT));
	}

	public GeneratorKind kind() {
		return kind;
	}

	/** EU in the generator's buffer. */
	public int stored() {
		return data.get(DATA_STORED);
	}

	/** What the fuel gauge shows, as {@link GeneratorBlockEntity#gauge()}. */
	public int gauge() {
		return data.get(DATA_FUEL);
	}

	/** The fuel gauge's full mark, as {@link GeneratorBlockEntity#gaugeFull()}. */
	public int gaugeFull() {
		return data.get(DATA_FUEL_FULL);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Out of the generator: to the inventory. Into it: an electric item it can charge to the charge slot, what it burns or drinks to the fuel slot. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		if (slotIndex < slotCount) {
			if (!moveItemStackTo(stack, slotCount, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else if (GeneratorBlockEntity.acceptsInSlot(kind, GeneratorBlockEntity.CHARGE_SLOT, stack)) {
			if (!moveItemStackTo(stack, GeneratorBlockEntity.CHARGE_SLOT, GeneratorBlockEntity.CHARGE_SLOT + 1, false)) {
				return ItemStack.EMPTY;
			}
		} else if (slotCount <= GeneratorBlockEntity.FUEL_SLOT || !slots.get(GeneratorBlockEntity.FUEL_SLOT).mayPlace(stack)
				|| !moveItemStackTo(stack, GeneratorBlockEntity.FUEL_SLOT, GeneratorBlockEntity.FUEL_SLOT + 1, false)) {
			// asked here too: a move onto a like stack never asks the slot
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		container.stopOpen(player);
	}
}
