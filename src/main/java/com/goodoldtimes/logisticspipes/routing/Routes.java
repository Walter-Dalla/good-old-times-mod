package com.goodoldtimes.logisticspipes.routing;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The ways between the logistics pipes of a network.
 *
 * @param <F> the face of a pipe
 */
public interface Routes<F> {
	/** The pipes that can be reached from a pipe, itself first, then the nearest first. */
	List<UUID> byCost(UUID from);

	/** The face an item leaves {@code from} by on its way to {@code to}; null with no route, or to itself. */
	@Nullable F exit(UUID from, UUID to);
}
