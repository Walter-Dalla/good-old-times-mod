package com.goodoldtimes.logisticspipes.routing;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * How a logistics pipe finds the logistics pipes next to it: a depth-first walk through the
 * connected item pipes, free of any game class. Spec:
 * {@code docs/modpack/logistics-pipes-roteamento.md}.
 *
 * @param <N> a pipe, compared with {@code equals}
 */
public final class PathSearch<N> {
	/** Pipes one search may enter, every branch together, returns to a walked pipe included. */
	public static final int DETECTION_COUNT = 100;
	/** A path whose walked pipes are more than this ends. */
	public static final int DETECTION_LENGTH = 50;
	/** Ticks between two searches of the same pipe. */
	public static final int DETECTION_FREQUENCY = 20;

	/** The pipes as the search sees them. */
	public interface Graph<N> {
		/** The item pipes connected to this one, in the order of {@link MjSide}. */
		List<Step<N>> neighbours(N node);

		/** Whether it is a logistics pipe. */
		boolean routed(N node);

		/** Whether it separates networks (iron and obsidian pipes). */
		boolean blocks(N node);
	}

	/** One connected pipe and the face it is reached by. */
	public record Step<N>(MjSide side, N node) {
	}

	/**
	 * A logistics pipe that was found.
	 *
	 * @param firstHop the face of the start pipe the route leaves by
	 * @param metric   the pipes walked before reaching it, the start included
	 * @param path     the pipes from the start to the found one, both included
	 */
	public record Found<N>(MjSide firstHop, int metric, List<N> path) {
		public Found {
			path = List.copyOf(path);
		}
	}

	private final Graph<N> graph;
	private final int maxLength;
	private int visitsLeft;
	private final LinkedHashSet<N> walked = new LinkedHashSet<>();
	private final Map<N, Found<N>> found = new LinkedHashMap<>();

	private PathSearch(Graph<N> graph, int maxVisited, int maxLength) {
		this.graph = graph;
		this.visitsLeft = maxVisited;
		this.maxLength = maxLength;
	}

	/**
	 * The logistics pipes reached from the start without crossing another one, each by its
	 * shortest path (of two equal ones, the first walked).
	 */
	public static <N> Map<N, Found<N>> search(N start, Graph<N> graph, int maxVisited, int maxLength) {
		PathSearch<N> search = new PathSearch<>(graph, maxVisited, maxLength);
		search.enter(start, null);
		return search.found;
	}

	/** Enters a pipe; {@code firstHop} is null only for the start. */
	private void enter(N node, @Nullable MjSide firstHop) {
		if (visitsLeft < 1) {
			return;
		}
		visitsLeft--;
		if (walked.size() > maxLength || walked.contains(node)) {
			return;
		}
		if (firstHop != null && graph.routed(node)) {
			note(node, firstHop);
			return;
		}
		if (graph.blocks(node)) {
			return;
		}
		walked.add(node);
		for (Step<N> step : graph.neighbours(node)) {
			enter(step.node(), firstHop == null ? step.side() : firstHop);
		}
		walked.remove(node);
	}

	private void note(N node, MjSide firstHop) {
		int metric = walked.size();
		Found<N> known = found.get(node);
		if (known == null || metric < known.metric()) {
			List<N> path = new ArrayList<>(walked);
			path.add(node);
			found.put(node, new Found<>(firstHop, metric, path));
		}
	}
}
