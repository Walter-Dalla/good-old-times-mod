package com.goodoldtimes.logisticspipes.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.logisticspipes.request.CraftTemplate.Input;
import com.goodoldtimes.logisticspipes.request.RequestRule.Crafter;
import com.goodoldtimes.logisticspipes.request.RequestRule.Extra;
import com.goodoldtimes.logisticspipes.request.RequestRule.Kind;
import com.goodoldtimes.logisticspipes.request.RequestRule.Promise;
import com.goodoldtimes.logisticspipes.request.RequestRule.Provider;
import com.goodoldtimes.logisticspipes.request.RequestRule.Result;
import com.goodoldtimes.logisticspipes.request.RequestRule.Source;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class CraftRequestTest {
	private static final UUID CHEST = new UUID(0, 1);
	private static final UUID CHEST_2 = new UUID(0, 2);
	private static final UUID CRAFTER = new UUID(1, 1);
	private static final UUID CRAFTER_2 = new UUID(1, 2);
	private static final UUID CRAFTER_3 = new UUID(1, 3);
	private static final UUID SATELLITE = new UUID(2, 1);

	private record Chest(UUID router, Map<String, Integer> stock) implements Provider<String> {
		@Override
		public int available(String item) {
			return stock.getOrDefault(item, 0);
		}
	}

	private record Maker(UUID router, CraftTemplate<String> template, int stored) implements Crafter<String> {
		@Override
		public int extras(String item) {
			return stored;
		}
	}

	private static Source<String> chest(Map<String, Integer> stock) {
		return new Chest(CHEST, stock);
	}

	private static Input<String> in(String item, int count) {
		return new Input<>(item, count);
	}

	/** Nine slots: the given inputs first, the rest empty. */
	@SafeVarargs
	private static List<Input<String>> slots(Input<String>... inputs) {
		List<Input<String>> slots = new ArrayList<>(List.of(inputs));
		while (slots.size() < CraftTemplate.INPUTS) {
			slots.add(Input.empty());
		}
		return slots;
	}

	@SafeVarargs
	private static Source<String> crafter(UUID router, int stored, String result, int count,
			Input<String>... inputs) {
		return new Maker(router, new CraftTemplate<>(slots(inputs), result, count, null), stored);
	}

	private static Promise<String> stock(UUID sender, String item, int count, @Nullable UUID destination) {
		return new Promise<>(sender, item, count, destination, Kind.STOCK);
	}

	private static Promise<String> craft(UUID sender, String item, int count, @Nullable UUID destination) {
		return new Promise<>(sender, item, count, destination, Kind.CRAFT);
	}

	@Test
	void craftsWhatProvidersLack() {
		Result<String> result = RequestRule.request("plank", 10, List.of(chest(Map.of("plank", 2, "log", 5)),
				crafter(CRAFTER, 0, "plank", 4, in("log", 1))));
		assertEquals(new Result<>(true,
				List.of(stock(CHEST, "plank", 2, null), craft(CRAFTER, "plank", 4, null),
						craft(CRAFTER, "plank", 4, null), stock(CHEST, "log", 1, CRAFTER),
						stock(CHEST, "log", 1, CRAFTER)),
				List.of(), Map.of(), false), result);
	}

	@Test
	void extrasAreUsedBeforeCrafting() {
		Result<String> result = RequestRule.request("plank", 6,
				List.of(chest(Map.of("log", 5)), crafter(CRAFTER, 3, "plank", 4, in("log", 1))));
		assertEquals(List.of(new Promise<>(CRAFTER, "plank", 3, null, Kind.EXTRA), craft(CRAFTER, "plank", 3, null),
				stock(CHEST, "log", 1, CRAFTER)), result.promises());
		assertEquals(List.of(new Extra<>(CRAFTER, "plank", 1)), result.extras());
	}

	@Test
	void nearerCrafterExtrasComeBeforeAFartherChest() {
		Source<String> crafter = crafter(CRAFTER, 2, "x", 1, in("a", 1));
		Source<String> chest = chest(Map.of("x", 9));
		assertEquals(List.of(new Promise<>(CRAFTER, "x", 2, null, Kind.EXTRA), stock(CHEST, "x", 1, null)),
				RequestRule.request("x", 3, List.of(crafter, chest)).promises());
		assertEquals(List.of(stock(CHEST, "x", 3, null)),
				RequestRule.request("x", 3, List.of(chest, crafter)).promises());
	}

	@Test
	void storedExtrasArePromisedAsExtraKind() {
		Result<String> result = RequestRule.request("x", 2, List.of(crafter(CRAFTER, 5, "x", 1, in("a", 1))));
		assertEquals(List.of(new Promise<>(CRAFTER, "x", 2, null, Kind.EXTRA)), result.promises());
		// The three left were stored already: they are not new extras.
		assertEquals(List.of(), result.extras());
		// Extras of another item are no help.
		assertEquals(Map.of("y", 1),
				RequestRule.request("y", 1, List.of(crafter(CRAFTER, 5, "x", 1, in("a", 1)))).missing());
	}

	@Test
	void everyCrafterCraftsOncePerRound() {
		List<Source<String>> network = List.of(chest(Map.of("a", 9)), crafter(CRAFTER, 0, "x", 1, in("a", 1)),
				crafter(CRAFTER_2, 0, "x", 1, in("a", 1)));
		Result<String> one = RequestRule.request("x", 1, network);
		assertEquals(List.of(craft(CRAFTER, "x", 1, null), stock(CHEST, "a", 1, CRAFTER),
				stock(CHEST, "a", 1, CRAFTER_2)), one.promises());
		assertEquals(List.of(new Extra<>(CRAFTER_2, "x", 1)), one.extras());

		Result<String> five = RequestRule.request("x", 5, network);
		assertEquals(List.of(CRAFTER, CRAFTER_2, CRAFTER, CRAFTER_2, CRAFTER), five.promises().stream()
				.filter(promise -> promise.kind() == Kind.CRAFT).map(Promise::sender).toList());
		assertEquals(6, five.promises().stream().filter(promise -> promise.kind() == Kind.STOCK).count());
		assertEquals(List.of(new Extra<>(CRAFTER_2, "x", 1)), five.extras());
	}

	@Test
	void extrasMadeInsideServeALaterSubRequest() {
		// Two sticks asked in two slots: the second comes from the surplus of the first craft.
		Result<String> result = RequestRule.request("t", 1, List.of(chest(Map.of("log", 2)),
				crafter(CRAFTER, 0, "t", 1, in("stick", 1), in("stick", 1)),
				crafter(CRAFTER_2, 0, "stick", 4, in("log", 1))));
		assertEquals(List.of(craft(CRAFTER, "t", 1, null), craft(CRAFTER_2, "stick", 1, CRAFTER),
				craft(CRAFTER_2, "stick", 1, CRAFTER), stock(CHEST, "log", 1, CRAFTER_2)), result.promises());
		assertEquals(List.of(new Extra<>(CRAFTER_2, "stick", 2)), result.extras());
	}

	@Test
	void eightHundredAndOnePassAndTheNextAborts() {
		List<Source<String>> network = List.of(crafter(CRAFTER, 0, "x", 1));
		Result<String> passes = RequestRule.request("x", 801, network);
		assertTrue(passes.success());
		assertEquals(801, passes.promises().size());

		Result<String> aborts = RequestRule.request("x", 802, network);
		assertEquals(new Result<>(false, List.of(), List.of(), Map.of("x", 1), true), aborts);
	}

	@Test
	void theGuardStopsARoundThatIsAlreadyEnough() {
		// 1 + 900, then the 902nd from the first crafter: the second is still asked, above the guard.
		Result<String> result = RequestRule.request("x", 902,
				List.of(crafter(CRAFTER, 0, "x", 1), crafter(CRAFTER_2, 0, "x", 900)));
		assertEquals(new Result<>(false, List.of(), List.of(), Map.of(), true), result);
	}

	@Test
	void resultCountRoundsUpAndLeavesExtras() {
		Result<String> result = RequestRule.request("plank", 9,
				List.of(chest(Map.of("log", 5)), crafter(CRAFTER, 0, "plank", 4, in("log", 1))));
		Promise<String> log = stock(CHEST, "log", 1, CRAFTER);
		assertEquals(List.of(craft(CRAFTER, "plank", 4, null), craft(CRAFTER, "plank", 4, null),
				craft(CRAFTER, "plank", 1, null), log, log, log), result.promises());
		assertEquals(List.of(new Extra<>(CRAFTER, "plank", 3)), result.extras());
	}

	private static Result<String> requestWithLastSlotsUsed(@Nullable UUID satellite) {
		List<Input<String>> inputs = List.of(in("a", 1), Input.empty(), Input.empty(), Input.empty(), Input.empty(),
				in("b", 2), in("c", 3), Input.empty(), in("d", 1));
		return RequestRule.request("x", 1, List.of(chest(Map.of("a", 9, "b", 9, "c", 9, "d", 9)),
				new Maker(CRAFTER, new CraftTemplate<>(inputs, "x", 1, satellite), 0)));
	}

	@Test
	void lastThreeSlotsGoToTheSatellite() {
		assertEquals(List.of(craft(CRAFTER, "x", 1, null), stock(CHEST, "a", 1, CRAFTER),
				stock(CHEST, "b", 2, CRAFTER), stock(CHEST, "c", 3, SATELLITE), stock(CHEST, "d", 1, SATELLITE)),
				requestWithLastSlotsUsed(SATELLITE).promises());
	}

	@Test
	void withoutSatelliteAllInputsGoToTheCrafter() {
		assertEquals(List.of(craft(CRAFTER, "x", 1, null), stock(CHEST, "a", 1, CRAFTER),
				stock(CHEST, "b", 2, CRAFTER), stock(CHEST, "c", 3, CRAFTER), stock(CHEST, "d", 1, CRAFTER)),
				requestWithLastSlotsUsed(null).promises());
	}

	@Test
	void nestedCraftingAsksItsOwnInputs() {
		Result<String> result = RequestRule.request("pick", 1, List.of(chest(Map.of("log", 1, "iron", 3)),
				crafter(CRAFTER, 0, "pick", 1, in("iron", 3), in("stick", 2)),
				crafter(CRAFTER_2, 0, "stick", 4, in("plank", 2)), crafter(CRAFTER_3, 0, "plank", 4, in("log", 1))));
		assertEquals(List.of(craft(CRAFTER, "pick", 1, null), stock(CHEST, "iron", 3, CRAFTER),
				craft(CRAFTER_2, "stick", 2, CRAFTER), craft(CRAFTER_3, "plank", 2, CRAFTER_2),
				stock(CHEST, "log", 1, CRAFTER_3)), result.promises());
		assertEquals(List.of(new Extra<>(CRAFTER_2, "stick", 2), new Extra<>(CRAFTER_3, "plank", 2)),
				result.extras());
	}

	@Test
	void twoInputsShareTheStockOfAProvider() {
		Result<String> result = RequestRule.request("x", 1, List.of(chest(Map.of("a", 3)),
				new Chest(CHEST_2, Map.of("a", 3)), crafter(CRAFTER, 0, "x", 1, in("a", 2), in("a", 2))));
		assertEquals(List.of(craft(CRAFTER, "x", 1, null), stock(CHEST, "a", 2, CRAFTER),
				stock(CHEST, "a", 1, CRAFTER), stock(CHEST_2, "a", 1, CRAFTER)), result.promises());
	}

	@Test
	void missingListsTheLeaves() {
		Result<String> result = RequestRule.request("pick", 2, List.of(chest(Map.of("iron", 2)),
				crafter(CRAFTER, 0, "pick", 1, in("iron", 3), in("stick", 2)),
				crafter(CRAFTER_2, 0, "stick", 4, in("plank", 2))));
		assertFalse(result.success());
		assertFalse(result.loop());
		assertEquals(List.of(), result.promises());
		assertEquals(List.of(), result.extras());
		assertEquals(List.of(Map.entry("iron", 4), Map.entry("plank", 2)), List.copyOf(result.missing().entrySet()));
	}

	@Test
	void aRecipeThatNeedsItselfIsALoop() {
		Result<String> itself = RequestRule.request("x", 1, List.of(crafter(CRAFTER, 0, "x", 1, in("x", 1))));
		assertEquals(new Result<>(false, List.of(), List.of(), Map.of("x", 1), true), itself);

		Result<String> eachOther = RequestRule.request("x", 1, List.of(crafter(CRAFTER, 0, "x", 1, in("y", 1)),
				crafter(CRAFTER_2, 0, "y", 1, in("x", 1))));
		assertEquals(new Result<>(false, List.of(), List.of(), Map.of("x", 1), true), eachOther);
	}

	@Test
	void compactMergesEqualInputs() {
		List<Input<String>> grid = List.of(Input.empty(), in("iron", 1), in("stick", 1), in("iron", 1),
				Input.empty(), in("gold", 2), in("stick", 3), Input.empty(), in("iron", 1));
		assertEquals(slots(in("iron", 3), in("stick", 4), in("gold", 2)), CraftTemplate.compact(grid));
		assertEquals(slots(), CraftTemplate.compact(slots()));
	}

	@Test
	void aTemplateHasNineInputsAndAResult() {
		assertThrows(IllegalArgumentException.class, () -> new CraftTemplate<>(List.of(in("a", 1)), "x", 1, null));
		assertThrows(IllegalArgumentException.class, () -> new CraftTemplate<>(slots(in("a", 1)), "x", 0, null));
	}
}
