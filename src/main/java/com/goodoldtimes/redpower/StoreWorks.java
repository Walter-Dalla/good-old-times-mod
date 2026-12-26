package com.goodoldtimes.redpower;

import java.util.List;
import java.util.stream.IntStream;

import com.goodoldtimes.GoodOldTimes;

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
}
