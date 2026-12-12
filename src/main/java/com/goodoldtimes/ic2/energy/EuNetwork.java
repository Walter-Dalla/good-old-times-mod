package com.goodoldtimes.ic2.energy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
	private final Map<EuPos, List<Path>> paths = new HashMap<>();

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
		List<Path> known = paths.computeIfAbsent(source, pos -> discover(pos, node));

		List<Path> chosen = new ArrayList<>();
		double inverseLossSum = 0.0;
		for (Path path : known) {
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
			}
		}
		return amount - charged;
	}

	/**
	 * Breadth-first walk from the source. Only the source and conductors pass energy on; a node
	 * reached more than once keeps the smallest loss and is walked again from there.
	 */
	private List<Path> discover(EuPos sourcePos, EuSource source) {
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
		for (Map.Entry<EuPos, Link> entry : reached.entrySet()) {
			if (entry.getValue().node() instanceof EuSink sink) {
				Path path = walkBack(entry.getKey(), sink, entry.getValue(), sourcePos, reached);
				if (path != null) {
					found.add(path);
				}
			}
		}
		return found;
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
