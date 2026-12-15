package com.goodoldtimes.logisticspipes.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.logisticspipes.request.RequestRule.Kind;
import com.goodoldtimes.logisticspipes.request.RequestRule.Promise;
import com.goodoldtimes.logisticspipes.request.RequestRule.Provider;
import com.goodoldtimes.logisticspipes.request.RequestRule.Result;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RequestRuleTest {
	private static final UUID NEAR = new UUID(0, 1);
	private static final UUID FAR = new UUID(0, 2);
	private static final String IRON = "iron";

	private record Chest(UUID router, Map<String, Integer> stock) implements Provider<String> {
		@Override
		public int available(String item) {
			return stock.getOrDefault(item, 0);
		}
	}

	private static Chest chest(UUID router, int iron) {
		return new Chest(router, Map.of(IRON, iron));
	}

	private static Promise<String> stock(UUID sender, int count) {
		return new Promise<>(sender, IRON, count, null, Kind.STOCK);
	}

	@Test
	void nearestProviderIsAskedFirst() {
		Result<String> result = RequestRule.request(IRON, 5, List.of(chest(NEAR, 10), chest(FAR, 10)));
		assertEquals(new Result<>(true, List.of(stock(NEAR, 5)), List.of(), Map.of(), false), result);
	}

	@Test
	void twoProvidersShareARequest() {
		Result<String> result = RequestRule.request(IRON, 12, List.of(chest(NEAR, 10), chest(FAR, 10)));
		assertTrue(result.success());
		assertEquals(List.of(stock(NEAR, 10), stock(FAR, 2)), result.promises());
	}

	@Test
	void notEnoughFailsAndPromisesNothing() {
		Result<String> result = RequestRule.request(IRON, 21, List.of(chest(NEAR, 10), chest(FAR, 10)));
		assertFalse(result.success());
		assertFalse(result.loop());
		assertEquals(List.of(), result.promises());
		assertEquals(List.of(), result.extras());
	}

	@Test
	void missingCountsWhatIsLeft() {
		assertEquals(Map.of(IRON, 5),
				RequestRule.request(IRON, 25, List.of(chest(NEAR, 10), chest(FAR, 10))).missing());
		assertEquals(Map.of("gold", 3), RequestRule.request("gold", 3, List.of(chest(NEAR, 10))).missing());
		assertEquals(Map.of(IRON, 2), RequestRule.request(IRON, 2, List.of()).missing());
	}

	@Test
	void aProviderIsNeverPromisedTwice() {
		// The same pipe met twice still has only its 10.
		Result<String> result = RequestRule.request(IRON, 12, List.of(chest(NEAR, 10), chest(NEAR, 10)));
		assertFalse(result.success());
		assertEquals(Map.of(IRON, 2), result.missing());
	}

	@Test
	void aProviderThatOwesMoreThanItHoldsPromisesNothing() {
		Result<String> result = RequestRule.request(IRON, 4, List.of(chest(NEAR, -3), chest(FAR, 4)));
		assertEquals(List.of(stock(FAR, 4)), result.promises());
	}
}
