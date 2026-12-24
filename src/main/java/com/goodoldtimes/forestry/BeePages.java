package com.goodoldtimes.forestry;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntSupplier;

import com.goodoldtimes.forestry.apiculture.BeeTables;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * The part a menu over {@link #SLOTS} slots of bees shares with any other: it shows one page of them at a
 * time, and what the world has bred so far ({@link BeeTracker}), the counts and the mutations found. The
 * menu puts its slots over {@link #view}, adds {@link #data} and hands its button clicks to {@link #click}.
 * Only the slots of the open page exist in the menu, so no click reaches a hidden one.
 */
public final class BeePages {
	public static final int PAGES = 5;
	public static final int PAGE_SLOTS = 25;
	public static final int SLOTS = PAGES * PAGE_SLOTS;
	/** The menu buttons; at the first and the last page they do nothing. */
	public static final int BUTTON_PREVIOUS = 0;
	public static final int BUTTON_NEXT = 1;
	/** How many species count for the total on the screen. */
	public static final int SPECIES_TOTAL = (int) BeeTables.SPECIES.values().stream().filter(BeeTables.Species::counted).count();

	private static final int PAGE = 0;
	private static final int SPECIES = 1;
	private static final int QUEENS = 2;
	private static final int PRINCESSES = 3;
	private static final int DRONES = 4;
	private static final int VALUES = 5;
	private static final int HALF = 16;
	/** The data slots after the values: one bit for each mutation, in the order of {@link BeeTables#MUTATIONS}. */
	private static final int FOUND_SLOTS = (BeeTables.MUTATIONS.size() + HALF - 1) / HALF;
	private static final int DATA_SLOTS = 2 * VALUES + FOUND_SLOTS;

	/**
	 * A mutation of a species as the screen shows it.
	 *
	 * @param partner the other parent; the player sees it only when {@code found}
	 * @param chance in 100, before the mode of the world changes it
	 * @param found whether the two parents have mutated in this world
	 */
	public record Pairing(String partner, int chance, boolean found) {
	}

	private final Container view;
	/** Each value in two data slots, the low 16 bits first: a data slot travels as a short. Then the mutations found. */
	private final ContainerData data;
	/** The open page on the server; the client reads it from {@link #data}. */
	private int page;

	/** Client side: a page and values the server fills. */
	public BeePages() {
		view = new SimpleContainer(PAGE_SLOTS);
		data = new SimpleContainerData(DATA_SLOTS);
	}

	/** Server side, over all the slots. */
	public BeePages(Container bees, ServerLevel level) {
		BeeTracker tracker = BeeTracker.get(level);
		List<IntSupplier> values = List.of(() -> page, tracker::speciesSeen, tracker::queens, tracker::princesses, tracker::drones);
		view = new View(bees);
		data = new ContainerData() {
			private Set<String> found = Set.of();
			private long readAt = -1;

			@Override
			public int get(int index) {
				return (short) (index < 2 * VALUES ? values.get(index / 2).getAsInt() >> index % 2 * HALF : found(index - 2 * VALUES));
			}

			/** The bits of one data slot; the record is read once a tick, as it compares every pair of mutations. */
			private int found(int slot) {
				if (readAt != level.getGameTime()) {
					readAt = level.getGameTime();
					found = tracker.mutations();
				}
				int bits = 0;
				for (int bit = 0; bit < HALF && slot * HALF + bit < BeeTables.MUTATIONS.size(); bit++) {
					if (found.contains(BeeTables.MUTATIONS.get(slot * HALF + bit).id())) {
						bits |= 1 << bit;
					}
				}
				return bits;
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA_SLOTS;
			}
		};
	}

	/** The slots of the open page. */
	public Container view() {
		return view;
	}

	public ContainerData data() {
		return data;
	}

	private int value(int index) {
		return data.get(2 * index) & 0xFFFF | data.get(2 * index + 1) << HALF;
	}

	/** The open page, from 0. */
	public int page() {
		return value(PAGE);
	}

	/** The species seen; those outside {@link #SPECIES_TOTAL} count too, so it can be the greater of the two. */
	public int speciesSeen() {
		return value(SPECIES);
	}

	public int queens() {
		return value(QUEENS);
	}

	public int princesses() {
		return value(PRINCESSES);
	}

	public int drones() {
		return value(DRONES);
	}

	/** What a species mutates with, in the original's order, but for the secret mutations and those that cannot happen. */
	public List<Pairing> pairings(String species) {
		List<Pairing> pairings = new ArrayList<>();
		for (int index = 0; index < BeeTables.MUTATIONS.size(); index++) {
			BeeTables.Mutation mutation = BeeTables.MUTATIONS.get(index);
			if (mutation.registered() && !mutation.secret() && (mutation.a().equals(species) || mutation.b().equals(species))) {
				boolean found = (data.get(2 * VALUES + index / HALF) >> index % HALF & 1) != 0;
				pairings.add(new Pairing(mutation.a().equals(species) ? mutation.b() : mutation.a(), mutation.chance(), found));
			}
		}
		return pairings;
	}

	/** On the server, a click on a menu button; whether it was one of the two. */
	public boolean click(int button) {
		switch (button) {
			case BUTTON_PREVIOUS -> page = Math.max(page - 1, 0);
			case BUTTON_NEXT -> page = Math.min(page + 1, PAGES - 1);
			default -> {
				return false;
			}
		}
		return true;
	}

	/** The open page of a larger container. */
	private final class View implements Container {
		private final Container bees;

		View(Container bees) {
			this.bees = bees;
		}

		private int slot(int slot) {
			return page * PAGE_SLOTS + slot;
		}

		@Override
		public int getContainerSize() {
			return PAGE_SLOTS;
		}

		@Override
		public boolean isEmpty() {
			for (int slot = 0; slot < PAGE_SLOTS; slot++) {
				if (!getItem(slot).isEmpty()) {
					return false;
				}
			}
			return true;
		}

		@Override
		public ItemStack getItem(int slot) {
			return bees.getItem(slot(slot));
		}

		@Override
		public ItemStack removeItem(int slot, int count) {
			return bees.removeItem(slot(slot), count);
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			return bees.removeItemNoUpdate(slot(slot));
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			bees.setItem(slot(slot), stack);
		}

		@Override
		public void setChanged() {
			bees.setChanged();
		}

		@Override
		public boolean stillValid(Player player) {
			return bees.stillValid(player);
		}

		@Override
		public void clearContent() {
			for (int slot = 0; slot < PAGE_SLOTS; slot++) {
				setItem(slot, ItemStack.EMPTY);
			}
		}
	}
}
