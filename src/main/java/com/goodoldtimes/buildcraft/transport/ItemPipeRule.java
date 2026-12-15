package com.goodoldtimes.buildcraft.transport;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The items inside one item pipe and how they move, free of any game class. The world enters
 * as parameters: which faces are open and can take an item ({@link Exits}), and the random
 * source ({@link Chooser}).
 *
 * <p>An item enters by a face, travels to the centre, picks an exit there and travels to the
 * edge, where the rule hands it out ({@link Event.Out}); the caller gives it to whatever is
 * there. With no exit at the centre the rule hands it out as dropped ({@link Event.Dropped}).
 *
 * @param <T> the stack an item carries
 */
public final class ItemPipeRule<T> {
	/** Blocks per tick of an item at normal speed. */
	public static final float NORMAL_SPEED = 0.01F;
	/** Above this many items, equal items in the pipe are joined. */
	public static final int GROUP_ABOVE = 32;
	/** Above this many items after joining, the pipe overflows. */
	public static final int MAX_ITEMS = 100;
	/** The centre counts as reached within this multiple of the item's speed. */
	private static final float CENTRE_WINDOW = 1.01F;

	/** The speed a powered golden pipe gives the items entering it. */
	public static final float GOLDEN_SPEED = NORMAL_SPEED * 20.0F;

	private final PipeMaterial material;
	private final Stacks<T> stacks;
	private final List<TravelingItem<T>> items = new ArrayList<>();

	/** An ordinary item pipe (as cobblestone). */
	public ItemPipeRule(Stacks<T> stacks) {
		this(PipeMaterial.COBBLESTONE, stacks);
	}

	/**
	 * @param material what the pipe is made of: stone and gold change the speed of entering items,
	 *                 iron sends an item back the way it came when it has no other exit
	 * @param stacks   how the rule compares and joins the stacks it carries
	 */
	public ItemPipeRule(PipeMaterial material, Stacks<T> stacks) {
		this.material = material;
		this.stacks = stacks;
	}

	/**
	 * An item entering by {@code face}: its speed is readjusted, it keeps the progress it brings
	 * (the distance it already went past the face, or where it was placed in the pipe). With more
	 * than {@link #GROUP_ABOVE} items the pipe then joins equal items.
	 *
	 * @return true when the pipe still holds more than {@link #MAX_ITEMS} items: it overflows
	 *         (in the world, an explosion at the pipe that destroys what it holds)
	 */
	public boolean enter(TravelingItem<T> item, MjSide face) {
		return enter(item, face, false);
	}

	/**
	 * The same, for a pipe that may have a redstone signal (only gold cares).
	 *
	 * @param powered whether the pipe has a redstone signal as the item enters
	 */
	public boolean enter(TravelingItem<T> item, MjSide face, boolean powered) {
		item.setSpeed(enteringSpeed(material, item.speed(), powered));
		item.enter(face);
		items.add(item);
		if (items.size() > GROUP_ABOVE) {
			group();
			return items.size() > MAX_ITEMS;
		}
		return false;
	}

	/**
	 * Joins equal items: each item, in entry order, takes in every later equal item as long as
	 * the sum stays below the full stack (a sum equal to the full stack does not join). An item
	 * with a {@link TravelingItem#tag} takes in none and is taken in by none.
	 */
	void group() {
		List<TravelingItem<T>> joined = new ArrayList<>();
		for (int i = 0; i < items.size(); i++) {
			TravelingItem<T> first = items.get(i);
			if (first.tag() != null || joined.contains(first)) {
				continue;
			}
			for (int j = i + 1; j < items.size(); j++) {
				TravelingItem<T> second = items.get(j);
				if (second.tag() != null || joined.contains(second) || !stacks.same(first.stack(), second.stack())) {
					continue;
				}
				int sum = stacks.count(first.stack()) + stacks.count(second.stack());
				if (sum < stacks.maxCount(first.stack())) {
					first.setStack(stacks.withCount(first.stack(), sum));
					joined.add(second);
				}
			}
		}
		items.removeAll(joined);
	}

	/** Puts back a saved item, as it was. */
	public void load(TravelingItem<T> item) {
		items.add(item);
	}

	/** The items in the pipe, in the order they entered. */
	public List<TravelingItem<T>> items() {
		return Collections.unmodifiableList(items);
	}

	/** Removes every item, for a pipe that breaks; equal items are joined first. Returns them. */
	public List<TravelingItem<T>> clear() {
		group();
		List<TravelingItem<T>> all = new ArrayList<>(items);
		items.clear();
		return all;
	}

	/**
	 * One tick: every item moves by its speed. An item reaching the centre picks its exit there
	 * (and moves on from the next tick); an item past the exit face leaves the pipe.
	 *
	 * @return the items that left the pipe this tick, in order
	 */
	public List<Event<T>> tick(Exits<T> exits, Chooser chooser) {
		List<Event<T>> events = new ArrayList<>();
		for (TravelingItem<T> item : new ArrayList<>(items)) {
			item.setProgress(item.progress() + (double) item.speed());
			if (item.toCentre()) {
				double centre = TravelingItem.toCentre(item.entry());
				// Past the centre while still heading to it (a loaded or placed item) counts as reached.
				if (item.progress() >= centre || Math.abs(centre - item.progress()) < item.speed() * CENTRE_WINDOW) {
					item.setProgress(centre);
					MjSide exit = chooseExit(item, exits, chooser);
					if (exit == null) {
						items.remove(item);
						events.add(new Event.Dropped<>(item));
					} else {
						item.setExit(exit);
					}
				}
			} else {
				double length = TravelingItem.pathLength(item.entry(), item.exit());
				if (item.progress() > length) {
					items.remove(item);
					// The distance gone past the face is carried into the next pipe.
					item.setProgress(item.progress() - length);
					events.add(new Event.Out<>(item, item.exit()));
				}
			}
		}
		return events;
	}

	/** The exits the item may take at the centre, in face order. */
	List<MjSide> possibleExits(TravelingItem<T> item, Exits<T> exits) {
		List<MjSide> result = new ArrayList<>();
		for (MjSide face : MjSide.values()) {
			if (face != item.entry() && exits.open(face) && exits.accepts(face, item.stack())) {
				result.add(face);
			}
		}
		// Iron alone may send an item back where it came from, when nothing else takes it.
		if (result.isEmpty() && material == PipeMaterial.IRON && exits.accepts(item.entry(), item.stack())) {
			result.add(item.entry());
		}
		return exits.narrow(result, item.stack());
	}

	private MjSide chooseExit(TravelingItem<T> item, Exits<T> exits, Chooser chooser) {
		List<MjSide> possible = possibleExits(item, exits);
		if (possible.isEmpty()) {
			return null;
		}
		return possible.get(chooser.pick(possible.size()));
	}

	/**
	 * The speed of an item entering a pipe of {@code material}: stone slows a fast item by half a
	 * normal speed, a powered golden pipe sets twenty normal speeds, the others slow it by one.
	 */
	public static float enteringSpeed(PipeMaterial material, float speed, boolean powered) {
		if (material == PipeMaterial.STONE) {
			if (speed > NORMAL_SPEED) {
				speed = speed - NORMAL_SPEED / 2.0F;
			}
			if (speed < NORMAL_SPEED) {
				speed = NORMAL_SPEED;
			}
			return speed;
		}
		speed = slowDown(speed);
		if (material == PipeMaterial.GOLD && powered) {
			speed = GOLDEN_SPEED;
		}
		return speed;
	}

	/** The speed of an item entering an ordinary pipe: one normal speed less, never below normal. */
	public static float slowDown(float speed) {
		if (speed > NORMAL_SPEED) {
			speed = speed - NORMAL_SPEED;
		}
		if (speed < NORMAL_SPEED) {
			speed = NORMAL_SPEED;
		}
		return speed;
	}

	/** What the world says around the pipe, asked when an item reaches the centre. */
	public interface Exits<T> {
		/** Whether the pipe lets items out by {@code face}. */
		boolean open(MjSide face);

		/** Whether what is on {@code face} can take {@code stack}. */
		boolean accepts(MjSide face, T stack);

		/** Narrows the possible exits (a sorting pipe); a face may appear more than once. */
		default List<MjSide> narrow(List<MjSide> exits, T stack) {
			return exits;
		}
	}

	/** What the rule needs to know of the stacks it carries, given by the caller. */
	public interface Stacks<T> {
		/** Whether two stacks hold the same item and may be joined. */
		boolean same(T a, T b);

		int count(T stack);

		/** The full stack of this item. */
		int maxCount(T stack);

		/** The same item with another count. */
		T withCount(T stack, int count);
	}

	/** The random source: an index from 0 to {@code bound} - 1, each with equal chance. */
	@FunctionalInterface
	public interface Chooser {
		int pick(int bound);
	}

	/** An item leaving the pipe. */
	public sealed interface Event<T> {
		TravelingItem<T> item();

		/** The item went past {@code face}, with its speed and the progress it carries. */
		record Out<T>(TravelingItem<T> item, MjSide face) implements Event<T> {
		}

		/** No exit at the centre: the item drops at the centre of the pipe. */
		record Dropped<T>(TravelingItem<T> item) implements Event<T> {
		}
	}
}
