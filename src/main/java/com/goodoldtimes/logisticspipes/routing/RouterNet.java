package com.goodoldtimes.logisticspipes.routing;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.logisticspipes.routing.RouteTable.Link;
import com.goodoldtimes.logisticspipes.routing.RouteTable.Route;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * The logistics pipes of one dimension: who is in the network, what each one found, the routes
 * that follow from it and the satellite ids in use. Server side only, free of any game class.
 * Spec: {@code docs/modpack/logistics-pipes-roteamento.md}.
 */
public final class RouterNet {
	/** Every router in the net with its join number, the first being 1; in join order. */
	private final Map<UUID, Integer> joined = new LinkedHashMap<>();
	/** The last links each router published. */
	private final Map<UUID, Map<UUID, Link>> published = new HashMap<>();
	private final TreeMap<Integer, UUID> satellites = new TreeMap<>();
	private int joins;

	private long version;
	/** The tables asked for since the version last moved. */
	private final Map<UUID, RouteTable> tables = new HashMap<>();
	/** The published links between routers of the net; null when the version moved. */
	private @Nullable Map<UUID, Map<UUID, Link>> liveLinks;

	/** Adds a router at the end of the join order; one already in the net keeps its place. */
	public void join(UUID id) {
		if (joined.containsKey(id)) {
			return;
		}
		joined.put(id, ++joins);
		changed();
	}

	/** Takes a router out, with its links and its satellite id. */
	public void leave(UUID id) {
		satellites.values().remove(id);
		if (joined.remove(id) != null) {
			published.remove(id);
			changed();
		}
	}

	/**
	 * What a router found in its last search.
	 *
	 * @return whether it differs from what it published before (nothing, at first); false too
	 *     for a router that is not in the net
	 */
	public boolean publish(UUID id, Map<UUID, Link> found) {
		if (!joined.containsKey(id) || linksOf(id).equals(found)) {
			return false;
		}
		published.put(id, Map.copyOf(found));
		changed();
		return true;
	}

	/** Grows whenever a route may have changed. */
	public long version() {
		return version;
	}

	/**
	 * The routers reached from one, itself first, then by ascending cost and, when equal, in
	 * join order. Empty for a router that is not in the net.
	 */
	public List<UUID> byCost(UUID from) {
		return joined.containsKey(from) ? table(from).byCost() : List.of();
	}

	/** The face of a router the way to another leaves by; null with no route or to itself. */
	public @Nullable MjSide exit(UUID from, UUID to) {
		Route route = joined.containsKey(from) ? table(from).routes().get(to) : null;
		return route == null ? null : route.exit();
	}

	/** Whether there is a route; a router in the net always reaches itself. */
	public boolean reachable(UUID from, UUID to) {
		return joined.containsKey(from) && table(from).routes().containsKey(to);
	}

	/** The faces of a router that lead to another one, by its own links. */
	public Set<MjSide> routedFaces(UUID id) {
		Set<MjSide> faces = EnumSet.noneOf(MjSide.class);
		for (Link link : linksOf(id).values()) {
			faces.add(link.face());
		}
		return Collections.unmodifiableSet(faces);
	}

	/** Whether a router searches in this tick: its first one, then every 20 at its offset. */
	public static boolean due(long gameTime, int offset, boolean first) {
		return first || gameTime % PathSearch.DETECTION_FREQUENCY == offset;
	}

	/** The tick, of every 20, in which a router searches; 0 for one that is not in the net. */
	public int offset(UUID id) {
		return joined.getOrDefault(id, 0) % PathSearch.DETECTION_FREQUENCY;
	}

	/**
	 * Gives a satellite id to a router, in place of the one it had; 0 only frees that one. The
	 * router may claim before it joins.
	 *
	 * @return false, with nothing changed, when another router holds the id or it is negative
	 */
	public boolean claim(UUID router, int satelliteId) {
		if (satelliteId < 0) {
			return false;
		}
		UUID holder = satellites.get(satelliteId);
		if (holder != null && !holder.equals(router)) {
			return false;
		}
		satellites.values().remove(router);
		if (satelliteId != 0) {
			satellites.put(satelliteId, router);
		}
		return true;
	}

	/**
	 * The next satellite id nobody holds.
	 *
	 * @param step 1 to go up, -1 to go down; going down ends at 0
	 */
	public int nextFree(int from, int step) {
		if (step != 1 && step != -1) {
			throw new IllegalArgumentException("step is neither 1 nor -1: " + step);
		}
		int id = from + step;
		while (satellites.containsKey(id)) {
			id += step;
		}
		return Math.max(id, 0);
	}

	/** The router that holds a satellite id, reachable or not. */
	public @Nullable UUID satellite(int id) {
		return satellites.get(id);
	}

	/** The satellite ids of the routers reached from one, ascending. */
	public List<Integer> satellitesReachable(UUID from) {
		return satellites.entrySet().stream()
				.filter(entry -> reachable(from, entry.getValue()))
				.map(Map.Entry::getKey)
				.toList();
	}

	private Map<UUID, Link> linksOf(UUID id) {
		return published.getOrDefault(id, Map.of());
	}

	private void changed() {
		version++;
		tables.clear();
		liveLinks = null;
	}

	private RouteTable table(UUID from) {
		RouteTable table = tables.get(from);
		if (table == null) {
			table = RouteTable.compute(from, liveLinks(), List.copyOf(joined.keySet()));
			tables.put(from, table);
		}
		return table;
	}

	/** A router that left stays in its neighbours' links until they search again: skip it. */
	private Map<UUID, Map<UUID, Link>> liveLinks() {
		if (liveLinks == null) {
			Map<UUID, Map<UUID, Link>> live = new HashMap<>();
			published.forEach((id, links) -> {
				Map<UUID, Link> kept = new HashMap<>(links);
				kept.keySet().retainAll(joined.keySet());
				live.put(id, kept);
			});
			liveLinks = live;
		}
		return liveLinks;
	}
}
