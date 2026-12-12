package com.goodoldtimes.ic2.energy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The EU network of one world. Voltage is the packet size: a source emits a packet, the network
 * splits it among the sinks it reaches, each share shrinking by the loss of its path, and a sink
 * that receives more than its limit blows itself up.
 *
 * <p>The paths of a source are discovered on its first emission and kept until the network
 * changes around them.
 */
public final class EuNetwork {
	/** A conductor never adds less than this to the loss of a path. */
	private static final double MIN_CONDUCTOR_LOSS = 0.0001;
	/** A path never loses less than this, even with no conductor at all. */
	private static final double MIN_PATH_LOSS = 0.1;

	private final EuTopology topology;
	private final EuListener listener;
	/** What discovery found, per source position; dropped when the network changes around it. */
	private final Map<EuPos, Discovery> cache = new HashMap<>();
	private long discoveries;

	/** The paths of one source and every position its discovery visited. */
	private record Discovery(List<Path> paths, Set<EuPos> visited, Set<EuPos> conductors) {
	}

	/** One route from a source to a sink, with what discovery learnt about it. */
	private static final class Path {
		final EuPos sinkPos;
		final EuSink sink;
		/** The sink's own face the energy enters by. */
		final EuSide side;
		final double loss;
		/** Walked back from the sink to the source. */
		final List<EuPos> conductorPositions = new ArrayList<>();
		final List<EuConductor> conductors = new ArrayList<>();
		int minInsulationAbsorption = Integer.MAX_VALUE;
		int minInsulationBreakdown = Integer.MAX_VALUE;
		int minConductorBreakdown = Integer.MAX_VALUE;
		long conducted;

		Path(EuPos sinkPos, EuSink sink, EuSide side, double loss) {
			this.sinkPos = sinkPos;
			this.sink = sink;
			this.side = side;
			this.loss = loss;
		}

		void add(EuPos pos, EuConductor conductor) {
			conductorPositions.add(pos);
			conductors.add(conductor);
			minInsulationAbsorption = Math.min(minInsulationAbsorption, conductor.insulationAbsorption());
			minInsulationBreakdown = Math.min(minInsulationBreakdown, conductor.insulationBreakdown());
			minConductorBreakdown = Math.min(minConductorBreakdown, conductor.conductorBreakdown());
		}
	}

	/** How discovery reached a node: through which of its own faces, with what loss so far. */
	private record Link(EuNode node, EuSide entry, double loss) {
	}

	public EuNetwork(EuTopology topology, EuListener listener) {
		this.topology = topology;
		this.listener = listener;
	}

	/**
	 * Sends a packet from the source at {@code source} to every sink it reaches that demands
	 * energy now.
	 *
	 * @return the part of {@code amount} no sink used; all of it when there is no source there
	 */
	public int emit(EuPos source, int amount) {
		if (!(topology.at(source) instanceof EuSource node)) {
			return amount;
		}
		Discovery discovery = cache.computeIfAbsent(source, pos -> discover(pos, node));

		List<Path> chosen = new ArrayList<>();
		double inverseLossSum = 0.0;
		for (Path path : discovery.paths()) {
			if (path.sink.demands()) {
				inverseLossSum += 1.0 / path.loss;
				chosen.add(path);
				if (chosen.size() >= amount) {
					break;
				}
			}
		}

		int charged = 0;
		// A copy: a sink may blow up and leave the network while the packet is being shared.
		for (Path path : List.copyOf(chosen)) {
			// Rounded to five decimals before the floor, as the original does.
			int share = (int) Math.floor(Math.round(amount / inverseLossSum / path.loss * 100000.0) / 100000.0);
			int lost = (int) Math.floor(path.loss);
			if (share > lost) {
				int returned = path.sink.inject(path.side, share - lost);
				charged += share - returned;
				int injected = share - lost - returned;
				path.conducted += injected;
				applyLimits(path, injected);
			}
		}
		return amount - charged;
	}

	/**
	 * What a delivery of {@code injected} EU does to the cables of its path: energy above the
	 * insulation shocks whoever stands next to them and may break the insulation; energy at the
	 * conductor's breakdown burns the cable.
	 */
	private void applyLimits(Path path, int injected) {
		if (injected > path.minInsulationAbsorption) {
			Map<EuPos, Integer> excess = new LinkedHashMap<>();
			for (int i = 0; i < path.conductors.size(); i++) {
				int absorption = path.conductors.get(i).insulationAbsorption();
				if (injected > absorption) {
					excess.put(path.conductorPositions.get(i), injected - absorption);
				}
			}
			listener.shock(excess);
			if (injected >= path.minInsulationBreakdown) {
				for (EuConductor conductor : path.conductors) {
					if (injected >= conductor.insulationBreakdown()) {
						conductor.removeInsulation();
						// The bare cable absorbs less; the next delivery shocks by the new value.
						path.minInsulationAbsorption = Math.min(path.minInsulationAbsorption, conductor.insulationAbsorption());
					}
				}
			}
		}
		if (injected >= path.minConductorBreakdown) {
			for (EuConductor conductor : path.conductors) {
				if (injected >= conductor.conductorBreakdown()) {
					conductor.removeConductor();
				}
			}
		}
	}

	/**
	 * A node appeared at {@code pos}: every source whose discovery visited it or one of its six
	 * neighbours discovers again on its next emission.
	 */
	public void nodeAdded(EuPos pos) {
		List<EuPos> around = new ArrayList<>(7);
		around.add(pos);
		for (EuSide side : EuSide.values()) {
			around.add(pos.offset(side));
		}
		cache.values().removeIf(discovery -> around.stream().anyMatch(discovery.visited()::contains));
	}

	/**
	 * The node at {@code pos} left. A source there forgets its paths; a source that walked through
	 * it as a conductor discovers again; a source that only reached it as a sink loses that path.
	 */
	public void nodeRemoved(EuPos pos) {
		cache.remove(pos);
		cache.values().removeIf(discovery -> discovery.conductors().contains(pos));
		for (Discovery discovery : cache.values()) {
			discovery.paths().removeIf(path -> path.sinkPos.equals(pos));
		}
	}

	/**
	 * EU delivered through {@code pos} since the paths involved were discovered: over the paths
	 * that end at it or cross it, plus, for a source, over all of its own paths.
	 */
	public long totalConducted(EuPos pos) {
		long total = 0;
		for (Discovery discovery : cache.values()) {
			for (Path path : discovery.paths()) {
				if (path.sinkPos.equals(pos) || path.conductorPositions.contains(pos)) {
					total += path.conducted;
				}
			}
		}
		Discovery own = cache.get(pos);
		if (own != null) {
			for (Path path : own.paths()) {
				total += path.conducted;
			}
		}
		return total;
	}

	/** How many discoveries ran since the network was made. */
	public long discoveries() {
		return discoveries;
	}

	/**
	 * Breadth-first walk from the source. Only the source and conductors pass energy on; a node
	 * reached more than once keeps the smallest loss and is walked again from there.
	 */
	private Discovery discover(EuPos sourcePos, EuSource source) {
		discoveries++;
		int lossLimit = source.maxOutput();
		// Insertion order is the order of first reach, which becomes the order of the paths.
		Map<EuPos, Link> reached = new LinkedHashMap<>();
		ArrayDeque<EuPos> queue = new ArrayDeque<>();
		queue.add(sourcePos);
		while (!queue.isEmpty()) {
			EuPos pos = queue.poll();
			EuNode node;
			double loss;
			if (pos.equals(sourcePos)) {
				node = source;
				loss = 0.0;
			} else {
				Link link = reached.get(pos);
				node = link.node();
				loss = link.loss();
			}
			for (EuSide side : EuSide.values()) {
				EuPos next = pos.offset(side);
				if (next.equals(sourcePos)) {
					continue;
				}
				EuNode neighbour = topology.at(next);
				if (neighbour == null || !node.emitsTo(side, neighbour) || !neighbour.acceptsFrom(side.opposite(), node)) {
					continue;
				}
				// One addition per conductor, in path order: ten cables of 0.2 must add up to
				// 1.9999999999999998, as in the original, not to 2.
				double total = loss;
				if (neighbour instanceof EuConductor conductor) {
					total += Math.max(conductor.loss(), MIN_CONDUCTOR_LOSS);
					if (total >= lossLimit) {
						continue;
					}
				}
				Link known = reached.get(next);
				if (known == null || known.loss() > total) {
					reached.put(next, new Link(neighbour, side.opposite(), total));
					if (neighbour instanceof EuConductor) {
						queue.remove(next);
						queue.add(next);
					}
				}
			}
		}

		List<Path> found = new ArrayList<>();
		Set<EuPos> visited = new HashSet<>(reached.keySet());
		visited.add(sourcePos);
		Set<EuPos> conductors = new HashSet<>();
		for (Map.Entry<EuPos, Link> entry : reached.entrySet()) {
			EuNode node = entry.getValue().node();
			if (node instanceof EuConductor) {
				conductors.add(entry.getKey());
			}
			if (node instanceof EuSink sink) {
				Path path = walkBack(entry.getKey(), sink, entry.getValue(), sourcePos, reached);
				if (path != null) {
					found.add(path);
				}
			}
		}
		return new Discovery(found, visited, conductors);
	}

	/** Builds the path of one sink by following the entry faces back to the source. */
	private static Path walkBack(EuPos sinkPos, EuSink sink, Link sinkLink, EuPos sourcePos, Map<EuPos, Link> reached) {
		Path path = new Path(sinkPos, sink, sinkLink.entry(), Math.max(sinkLink.loss(), MIN_PATH_LOSS));
		EuPos pos = sinkPos;
		Link link = sinkLink;
		while (true) {
			pos = pos.offset(link.entry());
			if (pos.equals(sourcePos)) {
				return path;
			}
			link = reached.get(pos);
			if (link == null || !(link.node() instanceof EuConductor conductor)) {
				// Cannot happen: only conductors pass energy on. Drop the path rather than guess.
				return null;
			}
			path.add(pos, conductor);
		}
	}
}
