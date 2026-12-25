package com.goodoldtimes.ee2.energy;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.EmcTable;
import com.goodoldtimes.ee2.KleinStarRule;

/** What the tests of the machines put around a rule. */
final class MachineBench {
	static final int HUGE = 1 << 30;
	static final String EIN = "good-old-times:klein_star_ein";

	private MachineBench() {
	}

	/** Slots in an array. */
	record Slots(MachineStack[] items) implements MachineSlots {
		Slots(int size) {
			this(new MachineStack[size]);
		}

		@Override
		public MachineStack get(int slot) {
			return items[slot];
		}

		@Override
		public void set(int slot, MachineStack stack) {
			items[slot] = stack;
		}

		Slots with(int slot, MachineStack stack) {
			items[slot] = stack;
			return this;
		}

		int count(String id) {
			int count = 0;
			for (MachineStack stack : items) {
				count += stack != null && stack.id().equals(id) ? stack.count() : 0;
			}
			return count;
		}
	}

	/** Takes packets while they fit in {@code room}; keeps each one. */
	static final class Taker implements EmcNode {
		final List<Integer> packets = new ArrayList<>();
		private final int bonus;
		private int room;

		Taker(int room, int bonus) {
			this.room = room;
			this.bonus = bonus;
		}

		Taker(int room) {
			this(room, 0);
		}

		@Override
		public boolean receive(int scaled, boolean commit) {
			if (scaled > room) {
				return false;
			}
			if (commit) {
				room -= scaled;
				packets.add(scaled);
			}
			return true;
		}

		@Override
		public int relayBonus() {
			return bonus;
		}
	}

	/** Up to six machines, up first. */
	static Neighbours around(EmcNode... nodes) {
		return side -> side < nodes.length ? nodes[side] : null;
	}

	static MachineStack ein(long points) {
		return new MachineStack(EIN, 1, points, null);
	}

	/** The shipped values; the charge of an Ein star is counted. */
	static int emc(MachineStack stack) {
		int base = EmcTable.get().base(stack.id());
		return stack.id().equals(EIN) ? EmcTable.klein(base, stack.points(), KleinStarRule.capacity(1)) : base;
	}
}
