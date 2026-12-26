package com.goodoldtimes.redpower;

import java.util.List;

import com.goodoldtimes.redpower.MachineBlockEntity.Flag;
import com.goodoldtimes.redpower.machine.MachineBuffer;
import com.goodoldtimes.redpower.wiring.SignalNode;

import org.jspecify.annotations.Nullable;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What one kind of machine does; {@link MachineBlockEntity} calls it, always on the server but for the
 * questions of the screen. One object per block entity, which may keep state of its own.
 *
 * <p>A side is a face 0-5 of the machine itself. Its output face is {@link MachineBlockEntity#rotation},
 * its work face the opposite one.
 */
public interface MachineWork {
	MachineWork IDLE = new MachineWork() { };

	/**
	 * A block beside it changed. As it is here, a rise of the redstone it reads is a pulse, lost while the machine is
	 * still active; without redstone an active machine that waits for no tick asks for one. A machine that works by the
	 * level and not by the rise, or whose {@link Flag#POWERED} is what it gives, has its own.
	 *
	 * @param fed whether redstone reaches it now
	 */
	default void noticed(MachineBlockEntity machine, boolean fed) {
		if (!fed) {
			if (machine.is(Flag.ACTIVE) && !machine.isScheduled()) {
				machine.schedule(MachineBuffer.EMPTIED_DELAY);
			}
			machine.set(Flag.POWERED, false);
		} else if (!machine.is(Flag.POWERED)) {
			machine.set(Flag.POWERED, true);
			if (!machine.is(Flag.ACTIVE)) {
				pulse(machine);
			}
		}
	}

	/** The redstone went on while it was not active. The work sets {@link Flag#ACTIVE}. */
	default void pulse(MachineBlockEntity machine) { }

	/** The tick asked for with {@link MachineBlockEntity#schedule} came. */
	default void tick(MachineBlockEntity machine) {
		machine.cycle();
	}

	/** Every tick of the game, after {@link #tick} when both fall together. */
	default void everyTick(MachineBlockEntity machine) { }

	/** An entity touches the work face of a machine that is {@link MachineKind.Trait#TOUCHED}; every tick while it does. */
	default void touched(MachineBlockEntity machine) { }

	/** Offers a stack that waits to what comes before the output; answers what is left. What goes whole here frees the next one at once, even in a plugged machine. */
	default ItemStack putFirst(MachineBlockEntity machine, ItemStack stack) {
		return stack;
	}

	/** Puts out a stack that waits, or what {@link #putFirst} left of it; an answer that is not empty is what is left of it, and plugs the machine. */
	default ItemStack putOut(MachineBlockEntity machine, ItemStack stack, int colour) {
		return machine.send(stack, colour);
	}

	/** The faces on which tubes join it, as a mask. */
	default int tubeSides(MachineBlockEntity machine) {
		return 0;
	}

	/** {@link TubePort#canEnter}; an item that comes back by the output face is not asked here, it is always taken. */
	default boolean canEnter(MachineBlockEntity machine, int side, int mode, TubePort.Travel item) {
		return false;
	}

	/** {@link TubePort#enter}, with the same exception as {@link #canEnter}. */
	default boolean enter(MachineBlockEntity machine, int side, int mode, TubePort.Travel item) {
		return false;
	}

	/** The size of its inventory. */
	default int slots() {
		return 0;
	}

	/** The slots a face shows to what puts items in and takes them out. */
	default int[] slotsOf(MachineBlockEntity machine, int side) {
		return new int[0];
	}

	/** The weak redstone it gives, 0-15, by one of its faces. */
	default int signal(MachineBlockEntity machine, int side) {
		return 0;
	}

	/** Its node in the wire network now; null for a machine that wires treat as a block of the game. */
	default @Nullable SignalNode node(MachineBlockEntity machine) {
		return null;
	}

	/** Null for a machine with no screen. */
	default @Nullable Layout layout() {
		return null;
	}

	/** Writes what it keeps besides the slots and what every machine has. */
	default void save(ValueOutput output) { }

	default void load(ValueInput input) { }

	/** The state now of a button or of the {@link Mark}s that share its id, from 0; sent to the screen in 16 bits. */
	default int button(MachineBlockEntity machine, int id) {
		return 0;
	}

	/** A player pressed a button of the layout, which is to show this state now: the one after or before {@link #button}. */
	default void press(MachineBlockEntity machine, int id, int state) { }

	/**
	 * The data that one menu and one screen are built from.
	 *
	 * @param texture the sheet of the screen, without the folder and the extension: {@code textures/gui/container/<path>.png}
	 * @param titleX  where the name of the machine begins
	 * @param slots   the slots that a shift-click fills follow one another in this list
	 * @param playerX the left of the player's inventory, which stands in the middle of the screen
	 */
	record Layout(Identifier texture, int height, int titleX, List<Slot> slots, List<Button> buttons, List<Mark> marks, int playerX, int playerY) {
		/** Nine slots of 18, less the 2 of the last border. */
		private static final int PLAYER_WIDTH = 160;

		public int width() {
			return 2 * playerX + PLAYER_WIDTH;
		}
	}

	/** @param filled a shift-click in the player's inventory puts items here; what tubes and hoppers reach is {@link #slotsOf} */
	record Slot(int index, int x, int y, boolean filled) { }

	/**
	 * A left click goes to the next state and any other to the one before, round and round. Over a slot, it takes the
	 * click only while the slot and the cursor are empty.
	 *
	 * @param states how many; with {@link #COLOURS} it is drawn as a small square of the colour, 0 being none
	 * @param key    the key of its tooltip in the language files
	 * @param u      where state 0 is on the sheet, the others below it; for a colour, the square of none; negative for a button that draws nothing
	 */
	record Button(int id, int x, int y, int width, int height, int states, String key, int u, int v) {
		/** None and the sixteen paints. */
		public static final int COLOURS = 17;

		/** The state a click leads to. */
		public int after(int state, boolean back) {
			return Math.floorMod(state + (back ? -1 : 1), states);
		}

		public boolean covers(double px, double py) {
			return px >= x && px < x + width && py >= y && py < y + height;
		}
	}

	/** A piece of a sheet drawn over the background, under the items, while {@link #button} of this id answers this state. The first in the list is the lowest. */
	record Mark(int id, int state, int x, int y, int width, int height, Identifier texture, int u, int v) { }
}
