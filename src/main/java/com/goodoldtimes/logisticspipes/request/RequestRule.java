package com.goodoldtimes.logisticspipes.request;

import com.goodoldtimes.logisticspipes.request.CraftTemplate.Input;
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
	/** A crafter that has promised more than this in one request is taken for a loop. */
	private static final int LOOP_GUARD = 800;

	/** A pipe that can send items to whoever asks. */
	public sealed interface Source<K> permits Provider, Crafter {
		/** The router of the pipe. */
		UUID router();
	}

	/** A pipe that offers what the inventories beside it hold. */
	public non-sealed interface Provider<K> extends Source<K> {
		/** How many of the item it can promise, less what it already owes to earlier requests. */
		int available(K item);
	}

	/** A pipe that has items made, and offers the results nobody has claimed yet. */
	public non-sealed interface Crafter<K> extends Source<K> {
		CraftTemplate<K> template();

		/** Results stored before the request and not yet claimed. */
		int extras(K item);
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
	 * @param missing  what nobody has or makes, in the order it was asked for; empty on success.
	 *                 After a loop, what was still open when the request was given up, maybe nothing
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
		/** What the crafts made for this demand gave beyond it. */
		private final List<Extra<K>> extras = new ArrayList<>();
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
		private boolean loop;

		private Plan(K item, int count, List<Source<K>> sources) {
			this.sources = sources;
			demands.add(new Demand<>(item, count, null));
		}

		private Result<K> answer() {
			do {
				askSources();
			} while (craftOpenDemands());

			Map<K, Integer> missing = new LinkedHashMap<>();
			for (Demand<K> demand : open()) {
				missing.merge(demand.item, demand.open, Integer::sum);
			}
			if (loop || !missing.isEmpty()) {
				return new Result<>(false, List.of(), List.of(), missing, loop);
			}
			List<Extra<K>> extras = demands.stream().flatMap(demand -> demand.extras.stream()).toList();
			return new Result<>(true, List.copyOf(promises), extras, missing, false);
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
					switch (source) {
						case Provider<K> provider ->
							offer(demand, provider.router(), provider.available(demand.item), Kind.STOCK);
						case Crafter<K> crafter -> {
							if (crafter.template().result().equals(demand.item)) {
								offer(demand, crafter.router(), crafter.extras(demand.item), Kind.EXTRA);
							}
						}
					}
				}
			}
		}

		/** Promises to a demand out of a stock that earlier promises of this request already used. */
		private void offer(Demand<K> demand, UUID sender, int stock, Kind kind) {
			promise(demand, sender, stock - promisedBy(sender, demand.item), kind);
		}

		/**
		 * Covers with crafts what the sources could not.
		 *
		 * @return whether the sources have something new to look at
		 */
		private boolean craftOpenDemands() {
			boolean changed = false;
			for (Demand<K> demand : open()) {
				changed |= useExtras(demand);
				List<Crafter<K>> crafters = craftersOf(demand.item);
				while (demand.isOpen() && !crafters.isEmpty()) {
					// The whole round is made, even when its first crafts are enough.
					for (Crafter<K> crafter : crafters) {
						if (promisedBy(crafter.router(), demand.item) > LOOP_GUARD) {
							loop = true;
							return false;
						}
						changed |= craft(demand, crafter);
					}
				}
			}
			return changed;
		}

		/** Takes what earlier crafts of this request gave beyond their own demands. */
		private boolean useExtras(Demand<K> demand) {
			boolean used = false;
			for (Demand<K> maker : demands) {
				for (Extra<K> extra : List.copyOf(maker.extras)) {
					if (demand.isOpen() && extra.item().equals(demand.item)) {
						maker.extras.remove(extra);
						promiseResults(demand, extra.crafter(), extra.count());
						used = true;
					}
				}
			}
			return used;
		}

		private List<Crafter<K>> craftersOf(K item) {
			List<Crafter<K>> crafters = new ArrayList<>();
			for (Source<K> source : sources) {
				if (source instanceof Crafter<K> crafter && crafter.template().result().equals(item)) {
					crafters.add(crafter);
				}
			}
			return crafters;
		}

		/**
		 * One craft for a demand.
		 *
		 * @return whether it asks for any input
		 */
		private boolean craft(Demand<K> demand, Crafter<K> crafter) {
			CraftTemplate<K> template = crafter.template();
			promiseResults(demand, crafter.router(), template.resultCount());
			boolean asks = false;
			for (int slot = 0; slot < CraftTemplate.INPUTS; slot++) {
				Input<K> input = template.inputs().get(slot);
				if (!input.isEmpty()) {
					demands.add(new Demand<>(input.item(), input.count(),
							template.destination(slot, crafter.router())));
					asks = true;
				}
			}
			return asks;
		}

		/** Promises crafted results; what the demand does not need stays beside it as an extra. */
		private void promiseResults(Demand<K> demand, UUID crafter, int count) {
			int surplus = count - promise(demand, crafter, count, Kind.CRAFT);
			if (surplus > 0) {
				demand.extras.add(new Extra<>(crafter, demand.item, surplus));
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
