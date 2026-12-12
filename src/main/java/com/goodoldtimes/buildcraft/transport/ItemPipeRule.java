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
	/** The centre counts as reached within this multiple of the item's speed. */
	private static final float CENTRE_WINDOW = 1.01F;

	private final List<TravelingItem<T>> items = new ArrayList<>();

	/**
	 * An item entering by {@code face}: its speed is readjusted, it keeps the progress it brings
	 * (the distance it already went past the face, or where it was placed in the pipe).
	 */
	public void enter(TravelingItem<T> item, MjSide face) {
		item.setSpeed(slowDown(item.speed()));
		item.enter(face);
		items.add(item);
	}

	/** Puts back a saved item, as it was. */
	public void load(TravelingItem<T> item) {
		items.add(item);
	}

	/** The items in the pipe, in the order they entered. */
	public List<TravelingItem<T>> items() {
		return Collections.unmodifiableList(items);
	}

	/** Removes every item, for a pipe that breaks; returns them. */
	public List<TravelingItem<T>> clear() {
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
				if (Math.abs(centre - item.progress()) < item.speed() * CENTRE_WINDOW) {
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
		return exits.narrow(result, item.stack());
	}

	private MjSide chooseExit(TravelingItem<T> item, Exits<T> exits, Chooser chooser) {
		List<MjSide> possible = possibleExits(item, exits);
		if (possible.isEmpty()) {
			return null;
		}
		return possible.get(chooser.pick(possible.size()));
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
