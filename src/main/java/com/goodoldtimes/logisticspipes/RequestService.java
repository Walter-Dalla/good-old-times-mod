package com.goodoldtimes.logisticspipes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.goodoldtimes.logisticspipes.request.CraftTemplate;
import com.goodoldtimes.logisticspipes.request.RequestRule;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Asks the network for items: {@link RequestRule} decides over the pipes in reach, and each pipe
 * that promised something gets its order. Nothing is kept here. Server side, outside any open
 * transaction. Spec: {@code docs/modpack/logistics-pipes-pedidos.md}.
 * <p>
 * A logic is either {@link Provides} or {@link Crafts}, never both.
 */
public final class RequestService {
	private static final String MESSAGE_DONE = "message.good-old-times.logistics.request_done";
	private static final String MESSAGE_MISSING = "message.good-old-times.logistics.request_missing";
	private static final String MESSAGE_LOOP = "message.good-old-times.logistics.request_loop";

	/** A {@link PipeLogic} that offers what some inventories hold. */
	public interface Provides {
		/** How many of each item it can still promise, less what it already owes; only counts of 1 or more. */
		Map<ItemKey, Integer> available();

		/** Accepts an order it has offered: the items go to the router {@code destination}, in time. */
		void order(ItemKey item, int count, UUID destination);
	}

	/** A {@link PipeLogic} that has items made. */
	public interface Crafts {
		/** What one craft takes and gives; null while it has no result set. */
		@Nullable CraftTemplate<ItemKey> template();

		/** Results it will have beyond what is owed to anybody. */
		int extras(ItemKey item);

		/** Accepts an order of new crafts: the results go to the router {@code destination}. */
		void orderCraft(ItemKey item, int count, UUID destination);

		/** As {@link #orderCraft}, out of the {@link #extras}, which fall by {@code count}. */
		void orderExtra(ItemKey item, int count, UUID destination);

		/** Its accepted crafts will give this many more than ordered. */
		void addExtras(ItemKey item, int count);
	}

	/**
	 * What a pipe can ask for.
	 *
	 * @param stock     how many of each item the providers offer together
	 * @param craftable the items some crafter makes, in stock or not
	 */
	public record Available(Map<ItemKey, Integer> stock, Set<ItemKey> craftable) {
	}

	private RequestService() {
	}

	/**
	 * Asks for items to be sent to a pipe. All of them are ordered or, when something is missing,
	 * none.
	 *
	 * @param requester the router that gets the items
	 * @param count     at least 1
	 * @param player    who is told the outcome; null for a pipe that asks by itself
	 * @return whether the items were ordered
	 */
	public static boolean request(ServerLevel level, UUID requester, ItemKey item, int count, @Nullable ServerPlayer player) {
		Map<UUID, Provides> providers = new HashMap<>();
		Map<UUID, Crafts> crafters = new HashMap<>();
		List<RequestRule.Source<ItemKey>> sources = new ArrayList<>();
		for (LogisticsPipeBlockEntity pipe : reached(level, requester)) {
			UUID router = pipe.host().routerId();
			Provides provides = pipe.logic(Provides.class);
			Crafts crafts = pipe.logic(Crafts.class);
			if (provides != null) {
				providers.put(router, provides);
				sources.add(new Stock(router, provides.available()));
			} else if (crafts != null) {
				CraftTemplate<ItemKey> template = crafts.template();
				if (template != null) {
					crafters.put(router, crafts);
					sources.add(new Workshop(router, template, crafts));
				}
			}
		}
		RequestRule.Result<ItemKey> result = RequestRule.request(item, count, sources);
		if (result.success()) {
			for (RequestRule.Promise<ItemKey> promise : result.promises()) {
				UUID destination = promise.destination() == null ? requester : promise.destination();
				switch (promise.kind()) {
					case STOCK -> providers.get(promise.sender()).order(promise.item(), promise.count(), destination);
					case EXTRA -> crafters.get(promise.sender()).orderExtra(promise.item(), promise.count(), destination);
					case CRAFT -> crafters.get(promise.sender()).orderCraft(promise.item(), promise.count(), destination);
				}
			}
			for (RequestRule.Extra<ItemKey> extra : result.extras()) {
				crafters.get(extra.crafter()).addExtras(extra.item(), extra.count());
			}
		}
		if (player != null) {
			player.sendSystemMessage(message(result));
		}
		return result.success();
	}

	/**
	 * Tells the pipe that was to get the items of an accepted order that they will not be sent. One
	 * that is not loaded or no longer there is told nothing.
	 *
	 * @param count how many were still to be sent
	 */
	static void giveUp(ServerLevel level, UUID destination, ItemKey item, int count) {
		LogisticsPipeBlockEntity pipe = LogisticsLevel.pipe(level, destination);
		if (pipe != null) {
			pipe.logic().givenUp(item, count);
		}
	}

	/** What a pipe can ask for now; empty for a router that is not in the network. */
	public static Available available(ServerLevel level, UUID requester) {
		Map<ItemKey, Integer> stock = new LinkedHashMap<>();
		Set<ItemKey> craftable = new LinkedHashSet<>();
		for (LogisticsPipeBlockEntity pipe : reached(level, requester)) {
			Provides provides = pipe.logic(Provides.class);
			Crafts crafts = pipe.logic(Crafts.class);
			if (provides != null) {
				provides.available().forEach((item, count) -> stock.merge(item, count, Integer::sum));
			} else if (crafts != null) {
				CraftTemplate<ItemKey> template = crafts.template();
				if (template != null) {
					craftable.add(template.result());
				}
			}
		}
		return new Available(stock, craftable);
	}

	/** The loaded and enabled pipes a router reaches, itself first, then the cheapest route first. */
	private static List<LogisticsPipeBlockEntity> reached(ServerLevel level, UUID requester) {
		List<LogisticsPipeBlockEntity> pipes = new ArrayList<>();
		for (UUID router : LogisticsLevel.of(level).byCost(requester)) {
			LogisticsPipeBlockEntity pipe = LogisticsLevel.pipe(level, router);
			if (pipe != null && pipe.host().enabled()) {
				pipes.add(pipe);
			}
		}
		return pipes;
	}

	private static Component message(RequestRule.Result<ItemKey> result) {
		if (result.success()) {
			return Component.translatable(MESSAGE_DONE);
		}
		// After a loop nothing may be missing.
		if (result.loop()) {
			return Component.translatable(MESSAGE_LOOP);
		}
		MutableComponent list = Component.empty();
		result.missing().forEach((item, count) -> {
			if (!list.getSiblings().isEmpty()) {
				list.append(", ");
			}
			list.append(count + " ").append(item.stack(1).getHoverName());
		});
		return Component.translatable(MESSAGE_MISSING, list);
	}

	/** A {@link Provides} for one request: its inventories are read once. */
	private record Stock(UUID router, Map<ItemKey, Integer> offer) implements RequestRule.Provider<ItemKey> {
		@Override
		public int available(ItemKey item) {
			return offer.getOrDefault(item, 0);
		}
	}

	/** A {@link Crafts} for one request. */
	private record Workshop(UUID router, CraftTemplate<ItemKey> template, Crafts crafts) implements RequestRule.Crafter<ItemKey> {
		@Override
		public int extras(ItemKey item) {
			return crafts.extras(item);
		}
	}
}
