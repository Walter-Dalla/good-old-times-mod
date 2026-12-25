package com.goodoldtimes.ee2.energy;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.goodoldtimes.ee2.EmcTable;
import com.goodoldtimes.ee2.KleinStarRule;
import com.google.gson.JsonParser;

/** What the tests of the machines put around a rule. */
final class MachineBench {
	static final int HUGE = 1 << 30;
	static final String EIN = "good-old-times:klein_star_ein";

	static final CollectorRule.Items ITEMS = new CollectorRule.Items() {
		@Override
		public int emc(EnergyStack stack) {
			return MachineBench.emc(stack);
		}

		@Override
		public boolean isFuel(EnergyStack stack) {
			return FUELS.contains(stack.id());
		}

		@Override
		public int maxCount(EnergyStack stack) {
			return stack.id().equals(OIL_BUCKET) || stack.id().equals(EIN) ? 1 : 64;
		}

		@Override
		public EnergyStack remainder(EnergyStack stack) {
			return stack.id().equals(OIL_BUCKET) ? EnergyStack.of("minecraft:bucket", 1) : null;
		}
	};
	static final String OIL_BUCKET = "good-old-times:oil_bucket";
	/** The shipped tag of the fuels. */
	private static final Set<String> FUELS = fuels();

	private MachineBench() {
	}

	private static Set<String> fuels() {
		Set<String> fuels = new HashSet<>();
		try {
			JsonParser.parseString(Files.readString(Path.of("src/main/generated/data/good-old-times/tags/item/ee2/fuels.json")))
					.getAsJsonObject().getAsJsonArray("values").forEach(id -> fuels.add(id.getAsString()));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return fuels;
	}

	/** Slots in an array. */
	record Slots(EnergyStack[] items) implements EnergySlots {
		Slots(int size) {
			this(new EnergyStack[size]);
		}

		@Override
		public EnergyStack get(int slot) {
			return items[slot];
		}

		@Override
		public void set(int slot, EnergyStack stack) {
			items[slot] = stack;
		}

		Slots with(int slot, EnergyStack stack) {
			items[slot] = stack;
			return this;
		}

		int count(String id) {
			int count = 0;
			for (EnergyStack stack : items) {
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

	static EnergyStack ein(long points) {
		return new EnergyStack(EIN, 1, points, null);
	}

	/** The shipped values; the charge of an Ein star is counted. */
	static int emc(EnergyStack stack) {
		int base = EmcTable.get().base(stack.id());
		return stack.id().equals(EIN) ? EmcTable.klein(base, stack.points(), KleinStarRule.capacity(1)) : base;
	}
}
