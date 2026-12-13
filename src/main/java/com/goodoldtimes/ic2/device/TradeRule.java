package com.goodoldtimes.ic2.device;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

/**
 * The trade-o-mat's rule ({@code docs/modpack/industrialcraft-2-pessoais.md} § Máquina de troca):
 * how many trades happen at once between its four slots and one stock beside it, and how much of
 * the offered item the stocks hold. Pure: a stack is an item key (equal keys are the same item)
 * with a count and the largest stack of that item; an empty slot is {@code null}.
 */
public final class TradeRule {
	/** The demand sample: what the customer pays per trade. */
	public static final int DEMAND = 0;
	/** The offer sample: what the customer gets per trade. */
	public static final int OFFER = 1;
	/** Where the customer puts the payment. */
	public static final int PAYMENT = 2;
	/** Where the goods come out. */
	public static final int GOODS = 3;
	public static final int SLOTS = 4;
	/** An inventory beside the machine is a stock only with at least this many slots. */
	public static final int MIN_STOCK_SLOTS = 18;

	private TradeRule() {
	}

	/**
	 * A stack of a slot.
	 *
	 * @param item     the item key; two stacks of equal keys are the same item
	 * @param count    how many, at least 1
	 * @param maxStack the largest stack of the item
	 */
	public record Stack(Object item, int count, int maxStack) {
		public Stack {
			Objects.requireNonNull(item);
		}

		public boolean sameItem(@Nullable Stack other) {
			return other != null && item.equals(other.item);
		}
	}

	/**
	 * The trades of one tick against one stock.
	 *
	 * @param trades how many trades at once, 0 for none
	 * @param paid   how many demanded items leave the payment slot and go into the stock
	 * @param goods  how many offered items leave the stock and go to the goods slot
	 */
	public record Trade(int trades, int paid, int goods) {
		public static final Trade NONE = new Trade(0, 0, 0);
	}

	/**
	 * Whether the slots allow a trade at all: demand, offer and payment set, the payment the
	 * demanded item with at least the demanded count, and the goods slot empty or holding the
	 * offered item with room for one more offer.
	 */
	public static boolean ready(@Nullable Stack demand, @Nullable Stack offer, @Nullable Stack payment, @Nullable Stack goods) {
		if (demand == null || offer == null || payment == null) {
			return false;
		}
		if (!demand.sameItem(payment) || payment.count() < demand.count()) {
			return false;
		}
		return goods == null || offer.sameItem(goods) && goods.count() + offer.count() <= goods.maxStack();
	}

	/**
	 * The trades against {@code stock}, the slots of one inventory beside the machine (an empty
	 * slot is {@code null}): none when the slots are not {@link #ready} or the stock has fewer than
	 * {@link #MIN_STOCK_SLOTS} slots; else the least of payment ÷ demand, room for the payment in the
	 * stock ÷ demand, room in the goods slot ÷ offer and offered items in the stock ÷ offer.
	 */
	public static Trade trade(@Nullable Stack demand, @Nullable Stack offer, @Nullable Stack payment, @Nullable Stack goods,
			List<@Nullable Stack> stock) {
		if (!ready(demand, offer, payment, goods) || stock.size() < MIN_STOCK_SLOTS) {
			return Trade.NONE;
		}
		int goodsRoom = goods == null ? offer.maxStack() : goods.maxStack() - goods.count();
		int trades = Math.min(Math.min(payment.count() / demand.count(), room(demand, stock) / demand.count()),
				Math.min(goodsRoom / offer.count(), available(offer, stock) / offer.count()));
		if (trades <= 0) {
			return Trade.NONE;
		}
		return new Trade(trades, demand.count() * trades, offer.count() * trades);
	}

	/** Room for {@code demand}'s item in {@code stock}: a full stack per empty slot, what is missing from each stack of the item. */
	public static int room(Stack demand, List<@Nullable Stack> stock) {
		int room = 0;
		for (Stack held : stock) {
			if (held == null) {
				room += demand.maxStack();
			} else if (demand.sameItem(held)) {
				room += held.maxStack() - held.count();
			}
		}
		return room;
	}

	/** How many of {@code offer}'s item {@code stock} holds; 0 for no offer. */
	public static int available(@Nullable Stack offer, List<@Nullable Stack> stock) {
		if (offer == null) {
			return 0;
		}
		int available = 0;
		for (Stack held : stock) {
			if (offer.sameItem(held)) {
				available += held.count();
			}
		}
		return available;
	}
}
