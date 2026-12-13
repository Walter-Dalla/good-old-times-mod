package com.goodoldtimes.ic2.device;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.device.TradeRule.Stack;
import com.goodoldtimes.ic2.device.TradeRule.Trade;

/**
 * The trade-o-mat's rule ({@code docs/modpack/industrialcraft-2-pessoais.md} § Máquina de troca).
 * Expected numbers stepped from the 1.95b statements in jshell.
 */
class TradeRuleTest {
	private static final int CHEST = 27;
	private static final Stack TWO_COINS = new Stack("coin", 2, 64);
	private static final Stack ONE_DIAMOND = new Stack("diamond", 1, 64);

	private static List<Stack> chest() {
		return new ArrayList<>(Collections.nCopies(CHEST, null));
	}

	@Test
	void threeTradesLimitedByStock() {
		List<Stack> stock = chest();
		stock.set(0, new Stack("diamond", 3, 64));
		Trade trade = TradeRule.trade(TWO_COINS, ONE_DIAMOND, new Stack("coin", 10, 64), null, stock);
		assertEquals(new Trade(3, 6, 3), trade);
	}

	@Test
	void noTradeWhenTheStockChestIsFull() {
		List<Stack> stock = chest();
		stock.set(0, new Stack("diamond", 64, 64));
		for (int slot = 1; slot < CHEST; slot++) {
			stock.set(slot, new Stack("cobblestone", 64, 64));
		}
		assertEquals(0, TradeRule.room(TWO_COINS, stock));
		assertEquals(Trade.NONE, TradeRule.trade(TWO_COINS, ONE_DIAMOND, new Stack("coin", 10, 64), null, stock));
	}

	@Test
	void roomInTheGoodsSlotLimitsTheTrades() {
		List<Stack> stock = chest();
		stock.set(0, new Stack("diamond", 64, 64));
		Trade trade = TradeRule.trade(new Stack("coin", 3, 64), new Stack("diamond", 2, 64), new Stack("coin", 10, 64),
				new Stack("diamond", 60, 64), stock);
		assertEquals(new Trade(2, 6, 4), trade);
	}

	@Test
	void slotsThatAllowNoTrade() {
		Stack payment = new Stack("coin", 10, 64);
		assertTrue(TradeRule.ready(TWO_COINS, ONE_DIAMOND, payment, null));
		assertFalse(TradeRule.ready(null, ONE_DIAMOND, payment, null), "no demand");
		assertFalse(TradeRule.ready(TWO_COINS, null, payment, null), "no offer");
		assertFalse(TradeRule.ready(TWO_COINS, ONE_DIAMOND, null, null), "no payment");
		assertFalse(TradeRule.ready(TWO_COINS, ONE_DIAMOND, new Stack("coin", 1, 64), null), "payment short of the demand");
		assertFalse(TradeRule.ready(TWO_COINS, ONE_DIAMOND, new Stack("emerald", 10, 64), null), "payment of another item");
		assertFalse(TradeRule.ready(TWO_COINS, ONE_DIAMOND, payment, new Stack("dirt", 1, 64)), "goods slot holds another item");
		assertFalse(TradeRule.ready(TWO_COINS, ONE_DIAMOND, payment, new Stack("diamond", 64, 64)), "goods slot full");
		assertTrue(TradeRule.ready(TWO_COINS, ONE_DIAMOND, payment, new Stack("diamond", 63, 64)));
	}

	@Test
	void aSmallInventoryIsNoStock() {
		List<Stack> small = new ArrayList<>(Collections.nCopies(TradeRule.MIN_STOCK_SLOTS - 1, null));
		small.set(0, new Stack("diamond", 64, 64));
		assertEquals(Trade.NONE, TradeRule.trade(TWO_COINS, ONE_DIAMOND, new Stack("coin", 10, 64), null, small));
	}

	@Test
	void stockCountsTheOfferedItem() {
		List<Stack> stock = chest();
		stock.set(0, new Stack("diamond", 3, 64));
		stock.set(5, new Stack("coin", 7, 64));
		stock.set(9, new Stack("diamond", 40, 64));
		assertEquals(43, TradeRule.available(ONE_DIAMOND, stock));
		assertEquals(0, TradeRule.available(null, stock));
		// 24 empty slots and the 7 coins' stack short of 64
		assertEquals(24 * 64 + 57, TradeRule.room(TWO_COINS, stock));
	}
}
