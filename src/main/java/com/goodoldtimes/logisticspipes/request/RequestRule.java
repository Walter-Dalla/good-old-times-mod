package com.goodoldtimes.logisticspipes.request;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Who sends what when a pipe asks the network for items. Everything is decided before anything
 * moves: the request is covered whole or nothing is promised.
 * Spec: {@code docs/modpack/logistics-pipes-pedidos.md}.
 */
public final class RequestRule {
	/** A pipe that can send items to whoever asks. */
	public sealed interface Source<K> permits Provider {
		/** The router of the pipe. */
		UUID router();
	}

	/** A pipe that offers what the inventories beside it hold. */
	public non-sealed interface Provider<K> extends Source<K> {
		/** How many of the item it can promise, less what it already owes to earlier requests. */
		int available(K item);
	}

	/** Where the promised items come from. */
	public enum Kind {
		/** The stock of a provider. */
		STOCK,
		/** Extras a crafter had stored before the request: its counter goes down by them. */
		EXTRA,
		/** Crafts of this request, the surplus of an earlier craft of the same request included. */
		CRAFT
	}

	/**
	 * An amount one pipe is to send.
	 *
	 * @param count       at least 1
	 * @param destination the router it goes to; null for whoever made the request
	 */
	public record Promise<K>(UUID sender, K item, int count, @Nullable UUID destination, Kind kind) {
	}

	/** Results a crafter will make beyond what was needed, to be stored at it. */
	public record Extra<K>(UUID crafter, K item, int count) {
	}

	/**
	 * The answer to a request.
	 *
	 * @param promises in the order they were made; empty on failure
	 * @param extras   empty on failure
	 * @param missing  what nobody has or makes, in the order it was asked for; empty on success
	 * @param loop     the request was given up because a crafter was promising too much
	 */
	public record Result<K>(boolean success, List<Promise<K>> promises, List<Extra<K>> extras,
			Map<K, Integer> missing, boolean loop) {
	}

	private RequestRule() {
	}

	/**
	 * Answers a request.
	 *
	 * @param sourcesInCostOrder the pipes the asker reaches, the cheapest route first
	 */
	public static <K> Result<K> request(K item, int count, List<Source<K>> sourcesInCostOrder) {
		return new Plan<>(item, count, sourcesInCostOrder).answer();
	}

	/** One amount asked for by one destination. */
	private static final class Demand<K> {
		private final K item;
		private final @Nullable UUID destination;
		private int open;

		private Demand(K item, int count, @Nullable UUID destination) {
			this.item = item;
			this.open = count;
			this.destination = destination;
		}

		private boolean isOpen() {
			return open > 0;
		}
	}

	/** The request being worked out. */
	private static final class Plan<K> {
		private final List<Source<K>> sources;
		/** The request itself, then its sub-requests in the order they came up. */
		private final List<Demand<K>> demands = new ArrayList<>();
		private final List<Promise<K>> promises = new ArrayList<>();
		/** Per sender and item, over the whole request. */
		private final Map<UUID, Map<K, Integer>> promised = new HashMap<>();

		private Plan(K item, int count, List<Source<K>> sources) {
			this.sources = sources;
			demands.add(new Demand<>(item, count, null));
		}

		private Result<K> answer() {
			askSources();
			Map<K, Integer> missing = new LinkedHashMap<>();
			for (Demand<K> demand : open()) {
				missing.merge(demand.item, demand.open, Integer::sum);
			}
			boolean success = missing.isEmpty();
			return new Result<>(success, success ? List.copyOf(promises) : List.of(), List.of(), missing, false);
		}

		private List<Demand<K>> open() {
			return demands.stream().filter(Demand::isOpen).toList();
		}

		/** Each source in turn promises what it can to every open demand. */
		private void askSources() {
			for (Source<K> source : sources) {
				List<Demand<K>> open = open();
				if (open.isEmpty()) {
					return;
				}
				for (Demand<K> demand : open) {
					int left = switch (source) {
						case Provider<K> provider -> provider.available(demand.item);
					} - promisedBy(source.router(), demand.item);
					promise(demand, source.router(), left, Kind.STOCK);
				}
			}
		}

		private int promisedBy(UUID sender, K item) {
			return promised.getOrDefault(sender, Map.of()).getOrDefault(item, 0);
		}

		/**
		 * Promises up to {@code count} to a demand, never more than it still needs.
		 *
		 * @return how many were promised; 0 makes no promise
		 */
		private int promise(Demand<K> demand, UUID sender, int count, Kind kind) {
			int sent = Math.min(count, demand.open);
			if (sent < 1) {
				return 0;
			}
			demand.open -= sent;
			promises.add(new Promise<>(sender, demand.item, sent, demand.destination, kind));
			promised.computeIfAbsent(sender, key -> new HashMap<>()).merge(demand.item, sent, Integer::sum);
			return sent;
		}
	}
}
