package com.goodoldtimes.logisticspipes.routing;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Chooses which pipe of the network gets an item that has no destination. */
public final class SinkChooser {
	private SinkChooser() {
	}

	/**
	 * The candidate with the highest priority; among equals, the first of the list.
	 *
	 * @param inCostOrder the pipes the item can reach, the nearest first
	 * @return null when no enabled pipe wants the item
	 */
	public static @Nullable Assigned best(List<Candidate> inCostOrder) {
		UUID router = null;
		SinkReply best = null;
		for (Candidate candidate : inCostOrder) {
			SinkReply reply = candidate.reply();
			if (!candidate.enabled() || reply == null) {
				continue;
			}
			if (best == null || reply.priority().compareTo(best.priority()) > 0) {
				router = candidate.router();
				best = reply;
			}
		}
		if (best == null) {
			return null;
		}
		return new Assigned(router, best, best.isDefault() ? TransportMode.DEFAULT : TransportMode.PASSIVE);
	}

	/**
	 * A pipe asked about the item.
	 *
	 * @param enabled false for a pipe switched off, which is never chosen
	 * @param reply   null when the pipe does not want the item
	 */
	public record Candidate(UUID router, boolean enabled, @Nullable SinkReply reply) {
	}

	/**
	 * The pipe chosen.
	 *
	 * @param router the item's new destination
	 * @param mode   the mode the item travels in from now on
	 */
	public record Assigned(UUID router, SinkReply reply, TransportMode mode) {
	}
}
