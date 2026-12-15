package com.goodoldtimes.logisticspipes.routing;

import com.goodoldtimes.logisticspipes.routing.SinkChooser.Assigned;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * What a logistics pipe does with an item that reached its centre.
 *
 * @param <F> the face of a pipe
 */
public sealed interface RouteDecision<F> {
	/** The item goes on by this face, towards its destination. */
	record Exit<F>(F face) implements RouteDecision<F> {
	}

	/** The item was sent to this pipe, which still wants it. */
	record Deliver<F>() implements RouteDecision<F> {
	}

	/** The item found no exit and waits in the pipe. */
	record Hold<F>() implements RouteDecision<F> {
	}

	/** The item found no exit and may not wait: it falls out of the pipe. */
	record Drop<F>() implements RouteDecision<F> {
	}

	/** What the pipe asks about the item at its centre. */
	interface Sinks {
		/**
		 * The best destination for the item now.
		 *
		 * @param excludeHere whether this pipe is left out of the choice
		 * @return null when nobody wants it
		 */
		@Nullable Assigned assign(boolean excludeHere);

		/** Whether this pipe, the item's destination, still wants it. Asked at most once per decision. */
		boolean stillWanted();
	}

	/**
	 * Decides for one item. The tag is changed: a new choice writes its source, destination and
	 * mode, and a delivered item is marked not to wait any more.
	 *
	 * @param here the pipe the item is in
	 */
	static <F> RouteDecision<F> decide(RoutedTag tag, UUID here, Routes<F> routes, Sinks sinks) {
		if (tag.destination() == null) {
			// A sender that named no destination: the sinks are asked only after the wait.
			if (tag.source() != null) {
				return withoutExit(tag);
			}
			assign(tag, here, sinks, false);
		} else if (!here.equals(tag.destination()) && routes.exit(here, tag.destination()) == null) {
			assign(tag, here, sinks, false);
		}
		if (here.equals(tag.destination())) {
			if (sinks.stillWanted()) {
				tag.setDoNotBuffer(true);
				return new Deliver<>();
			}
			assign(tag, here, sinks, true);
		}
		F face = tag.destination() == null ? null : routes.exit(here, tag.destination());
		return face == null ? withoutExit(tag) : new Exit<>(face);
	}

	/** The one answer for an item that cannot go on: it waits, unless it already did. */
	static <F> RouteDecision<F> withoutExit(RoutedTag tag) {
		return tag.doNotBuffer() ? new Drop<>() : new Hold<>();
	}

	private static void assign(RoutedTag tag, UUID here, Sinks sinks, boolean excludeHere) {
		Assigned assigned = sinks.assign(excludeHere);
		tag.setSource(here);
		tag.setDestination(assigned == null ? null : assigned.router());
		// With nobody to take it the item keeps the mode it came with.
		if (assigned != null) {
			tag.setMode(assigned.mode());
		}
	}
}
