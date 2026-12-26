package com.goodoldtimes.redpower;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.goodoldtimes.redpower.MachineWork.Button;
import com.goodoldtimes.redpower.MachineWork.Layout;
import com.goodoldtimes.redpower.MachineWork.Mark;

import org.jspecify.annotations.Nullable;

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
 * The screen of every item machine, built from the {@link Layout} of its work: the slots of the machine in the order of
 * the layout, then the 27 slots of the player's inventory and the 9 of the hotbar. One data slot for each id of a button
 * or a mark carries its state.
 */
public class MachineMenu extends AbstractContainerMenu {
	/** What a press reaches; on the client nothing, for the screen asks the server. */
	private interface Presser {
		void press(int id, int state);
	}

	private static final int SLOT_SIZE = 16;

	private final Container container;
	private final Layout layout;
	private final List<Integer> ids;
	private final ContainerData states;
	private final Presser presser;

	private MachineMenu(int containerId, Inventory inventory, Container container, Layout layout, @Nullable ContainerData states, Presser presser) {
		super(RedPowerMachines.MACHINE_MENU, containerId);
		this.container = container;
		this.layout = layout;
		this.ids = ids(layout);
		this.states = states == null ? new SimpleContainerData(ids.size()) : states;
		this.presser = presser;
		checkContainerDataCount(this.states, ids.size());
		for (MachineWork.Slot slot : layout.slots()) {
			addSlot(new Slot(container, slot.index(), slot.x(), slot.y(), Slot.Section.CONTAINER));
		}
		addStandardInventorySlots(inventory, layout.playerX(), layout.playerY());
		addDataSlots(this.states);
	}

	private static List<Integer> ids(Layout layout) {
		return Stream.concat(layout.buttons().stream().map(Button::id), layout.marks().stream().map(Mark::id)).distinct().toList();
	}

	/** Server side: the menu over a placed machine, whose work has a layout. */
	public static MachineMenu server(int containerId, Inventory inventory, MachineBlockEntity machine, MachineWork work) {
		Layout layout = Objects.requireNonNull(work.layout());
		List<Integer> ids = ids(layout);
		ContainerData states = new ContainerData() {
			@Override
			public int get(int index) {
				return work.button(machine, ids.get(index));
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return ids.size();
			}
		};
		return new MachineMenu(containerId, inventory, machine.inventory(), layout, states, (id, state) -> work.press(machine, id, state));
	}

	/** Client side: built by the menu type, over an empty container and states the server fills. */
	static MachineMenu client(int containerId, Inventory inventory, MachineKind kind) {
		MachineWork work = kind.work();
		return new MachineMenu(containerId, inventory, new SimpleContainer(work.slots()), Objects.requireNonNull(work.layout()), null, (id, state) -> { });
	}

	public Layout layout() {
		return layout;
	}

	/** The state of the buttons and marks of this id, which is one of the layout's. */
	public int state(int id) {
		return states.get(ids.indexOf(id));
	}

	/** Whether a button takes a click now: one that lies over a slot leaves it to the slot while there is an item in it or on the cursor. */
	public boolean takesClick(Button button) {
		return IntStream.range(0, layout.slots().size()).mapToObj(slots::get)
				.filter(slot -> slot.x < button.x() + button.width() && button.x() < slot.x + SLOT_SIZE
						&& slot.y < button.y() + button.height() && button.y() < slot.y + SLOT_SIZE)
				.allMatch(slot -> !slot.hasItem() && getCarried().isEmpty());
	}

	/** A press that came from the screen; an id that is no button of the layout does nothing. */
	void press(int id, boolean back) {
		for (Button button : layout.buttons()) {
			if (button.id() == id) {
				presser.press(id, button.after(state(id), back));
				return;
			}
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	/** Out of the machine: to the inventory. Into it: to the slots that the layout says. */
	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack moved = stack.copy();
		int own = layout.slots().size();
		if (!(slotIndex < own ? moveItemStackTo(stack, own, slots.size(), true) : fill(stack))) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return moved;
	}

	private boolean fill(ItemStack stack) {
		int[] filled = IntStream.range(0, layout.slots().size()).filter(index -> layout.slots().get(index).filled()).toArray();
		return filled.length > 0 && moveItemStackTo(stack, filled[0], filled[filled.length - 1] + 1, false);
	}
}
