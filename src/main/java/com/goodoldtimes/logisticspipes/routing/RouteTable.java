package com.goodoldtimes.logisticspipes.routing;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The shortest routes from one router (a logistics pipe) to every other it reaches, over what
 * each router published. Spec: {@code docs/modpack/logistics-pipes-roteamento.md}.
 */
public final class RouteTable {
	/**
	 * A neighbour a router found.
	 *
	 * @param face   the face of that router the way to the neighbour leaves by
	 * @param metric the pipes walked to it, at least 1
	 */
	public record Link(MjSide face, int metric) {
		public Link {
			if (metric < 1) {
				throw new IllegalArgumentException("metric below 1: " + metric);
			}
		}
	}

	/**
	 * A route of the table.
	 *
	 * @param exit the face of the first router it leaves by; null for the router itself
	 * @param cost the sum of the metrics; 0 for the router itself
	 */
	public record Route(@Nullable MjSide exit, int cost) {
	}

	/** A router waiting to be settled; {@code rank} is its place in the join order. */
	private record Candidate(UUID id, Route route, int rank) {
		private static final Comparator<Candidate> ORDER = Comparator
				.comparingInt((Candidate candidate) -> candidate.route().cost())
				.thenComparingInt(Candidate::rank)
				.thenComparing(Candidate::id);
	}

	/** In the order by cost. */
	private final Map<UUID, Route> routes;
	private final List<UUID> byCost;

	private RouteTable(Map<UUID, Route> routes) {
		this.routes = Collections.unmodifiableMap(routes);
		this.byCost = List.copyOf(routes.keySet());
	}

	/**
	 * The routes from one router. Links count only in the direction they were published; a
	 * router with no link state can be reached but leads nowhere.
	 *
	 * @param linkStates what each router found: neighbour to link
	 * @param joinOrder  breaks ties of cost; a router missing from it comes after the others
	 */
	public static RouteTable compute(UUID from, Map<UUID, Map<UUID, Link>> linkStates, List<UUID> joinOrder) {
		Map<UUID, Integer> ranks = new HashMap<>();
		for (UUID id : joinOrder) {
			ranks.putIfAbsent(id, ranks.size());
		}
		// With every metric at least 1, routers are settled exactly in the order by cost.
		Map<UUID, Route> settled = new LinkedHashMap<>();
		Map<UUID, Integer> cheapest = new HashMap<>();
		PriorityQueue<Candidate> candidates = new PriorityQueue<>(Candidate.ORDER);
		candidates.add(new Candidate(from, new Route(null, 0), 0));
		while (!candidates.isEmpty()) {
			Candidate next = candidates.remove();
			if (settled.putIfAbsent(next.id(), next.route()) != null) {
				continue;
			}
			linkStates.getOrDefault(next.id(), Map.of()).forEach((neighbour, link) -> {
				int cost = next.route().cost() + link.metric();
				if (settled.containsKey(neighbour) || cost >= cheapest.getOrDefault(neighbour, Integer.MAX_VALUE)) {
					return;
				}
				cheapest.put(neighbour, cost);
				MjSide exit = next.route().exit() == null ? link.face() : next.route().exit();
				int rank = ranks.getOrDefault(neighbour, Integer.MAX_VALUE);
				candidates.add(new Candidate(neighbour, new Route(exit, cost), rank));
			});
		}
		return new RouteTable(settled);
	}

	/** Every router reached, the router itself included, in the order by cost. */
	public Map<UUID, Route> routes() {
		return routes;
	}

	/** The router itself, then the others by ascending cost; equal costs in join order. */
	public List<UUID> byCost() {
		return byCost;
	}
}
