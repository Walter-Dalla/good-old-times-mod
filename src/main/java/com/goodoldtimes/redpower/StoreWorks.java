package com.goodoldtimes.redpower;

import java.util.List;
import java.util.stream.IntStream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.MachineBlockEntity.Flag;
import com.goodoldtimes.redpower.machine.MachineBuffer;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** The works of the machines that only store: the buffer, the ejector and the relay. */
final class StoreWorks {
	private static final int SLOT_SIZE = 18;

	private StoreWorks() {
	}

	private static int[] first(int from, int count) {
		return IntStream.range(from, from + count).toArray();
	}

	/** A chest of twenty slots: all of them by the work face, four by each other one. */
	static final class Buffer implements MachineWork {
		private static final int SLOTS = 20;
		private static final int WINDOW = 4;
		/** The windows are five; the sixth face shows everything. */
		private static final int WINDOWS = 5;
		private static final int FACES = 6;
		private static final Layout LAYOUT = new Layout(GoodOldTimes.id("redpower_buffer"), 186, 70,
				IntStream.range(0, SLOTS).mapToObj(slot -> new Slot(slot, 44 + SLOT_SIZE * (slot / WINDOW), 18 + SLOT_SIZE * (slot % WINDOW), true)).toList(),
				List.of(), List.of(), 8, 104);

		@Override
		public int slots() {
			return SLOTS;
		}

		@Override
		public int[] slotsOf(MachineBlockEntity machine, int side) {
			int opposite = side ^ 1;
			return opposite == machine.rotation() ? first(0, SLOTS) : first(WINDOW * ((WINDOWS + opposite - machine.rotation()) % FACES), WINDOW);
		}

		@Override
		public Layout layout() {
			return LAYOUT;
		}
	}

	/** Nine slots, reached by all faces but the output, which puts out what is in the first that holds something. */
	private abstract static class Store implements MachineWork {
		private static final int SLOTS = 9;
		private static final int ROW = 3;
		/** The original shows it in the dispenser's screen. */
		private static final Layout LAYOUT = new Layout(Identifier.withDefaultNamespace("dispenser"), 166, 60,
				IntStream.range(0, SLOTS).mapToObj(slot -> new Slot(slot, 62 + SLOT_SIZE * (slot % ROW), 17 + SLOT_SIZE * (slot / ROW), true)).toList(),
				List.of(), List.of(), 8, 84);

		/** Takes up to so many items of the first slot that holds something and sends them; false when there is none. */
		protected static boolean sendFirst(MachineBlockEntity machine, int most) {
			for (int slot = 0; slot < SLOTS; slot++) {
				ItemStack stack = machine.inventory().removeItem(slot, most);
				if (!stack.isEmpty()) {
					machine.queue(stack, 0);
					machine.drain();
					return true;
				}
			}
			return false;
		}

		@Override
		public int slots() {
			return SLOTS;
		}

		@Override
		public int[] slotsOf(MachineBlockEntity machine, int side) {
			return side == machine.rotation() ? new int[0] : first(0, SLOTS);
		}

		@Override
		public int tubeSides(MachineBlockEntity machine) {
			return 1 << machine.rotation();
		}

		@Override
		public Layout layout() {
			return LAYOUT;
		}
	}

	/** One item for each pulse. */
	static final class Ejector extends Store {
		@Override
		public void pulse(MachineBlockEntity machine) {
			machine.set(Flag.ACTIVE, true);
			sendFirst(machine, 1);
		}
	}

	/** A whole stack at a time, by its own clock and with no regard to redstone. */
	static final class Relay extends Store {
		/** Between two looks while there is nothing to send. */
		private static final int LOOK = 10;

		@Override
		public void noticed(MachineBlockEntity machine, boolean fed) { }

		@Override
		public void tick(MachineBlockEntity machine) {
			machine.cycle();
			if (!machine.is(Flag.ACTIVE) && sendFirst(machine, Integer.MAX_VALUE)) {
				machine.set(Flag.ACTIVE, true);
				machine.schedule(MachineBuffer.EMPTIED_DELAY);
			}
		}

		@Override
		public void everyTick(MachineBlockEntity machine) {
			if (!machine.isScheduled()) {
				machine.schedule(LOOK);
			}
		}
	}
}
