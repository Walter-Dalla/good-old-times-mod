package com.goodoldtimes.ee2.transmutation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.EmcTable;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Lock;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Piece;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Result;
import com.goodoldtimes.ee2.transmutation.TransmutationRule.Reading;

/** The results and what taking one costs. The expected slots were walked by hand through the original's loop. */
class TransmutationResultTest {
	private static final EmcTable TABLE = EmcTable.parse(new StringReader("""
			{
			  "t:cobblestone": {"emc": 1, "order": [4, 0], "listed": true},
			  "t:planks": {"emc": 8, "order": [5, 0], "listed": true},
			  "t:birch_planks": {"emc": 8, "order": [5, 2], "listed": true},
			  "t:ore": {"emc": 100, "order": [21, 0], "listed": false},
			  "t:coal": {"emc": 128, "order": [263, 0], "listed": true},
			  "t:iron": {"emc": 256, "order": [265, 0], "listed": true},
			  "t:gold": {"emc": 2048, "order": [266, 0], "listed": true},
			  "t:pickaxe": {"emc": 24584, "order": [278, 0], "listed": true},
			  "t:ein": {"emc": 24576, "order": [27557, 0], "listed": true}
			}"""));
	private static final Set<String> FUELS = Set.of("t:coal");

	private final TransmutationRule rule = new TransmutationRule(TABLE, FUELS::contains);
	private final TransmutationGrid grid = new TransmutationGrid();

	private static Piece piece(String id, int count) {
		return new Piece(id, count, 0, TABLE.base(id), FUELS.contains(id), false, 0, 0, false);
	}

	private static Piece ein(long points) {
		return new Piece("t:ein", 1, 0, EmcTable.klein(24576, points, 50000), false, true, points, 50000, false);
	}

	private static Result result(String id) {
		return new Result(id, 0, TABLE.base(id));
	}

	private void learn(String... ids) {
		for (String id : ids) {
			grid.learn(id);
		}
	}

	private static List<Result> results(TransmutationGrid grid) {
		List<Result> results = new ArrayList<>();
		for (int slot = TransmutationGrid.FIRST_RESULT; slot < TransmutationGrid.SLOTS; slot++) {
			results.add(grid.result(slot));
		}
		return results;
	}

	/** The 16 slots hold these results, then nothing. */
	private void assertResults(Result... expected) {
		assertEquals(Arrays.asList(Arrays.copyOf(expected, TransmutationGrid.SLOTS - TransmutationGrid.FIRST_RESULT)), results(grid));
	}

	@Test
	void theTargetLimitsTheValueOfTheResults() {
		learn("t:cobblestone", "t:iron", "t:gold");
		grid.setLatent(5000);
		grid.setTarget(piece("t:iron", 1));
		rule.update(grid);
		assertResults(result("t:iron"), result("t:cobblestone"));
	}

	@Test
	void fiveKnownIdsGoFromTheHighestDown() {
		learn("t:cobblestone", "t:planks", "t:birch_planks", "t:iron", "t:gold");
		grid.setLatent(5000);
		rule.update(grid);
		assertResults(result("t:gold"), result("t:iron"), result("t:planks"), result("t:birch_planks"), result("t:cobblestone"));
	}

	@Test
	void sixteenOfTwentyKnownIdsAreShown() {
		int[] values = {5, 40, 12, 12, 300, 1, 90, 2, 64, 3, 1000, 7, 64, 6000, 25, 8, 500, 4, 30, 10};
		StringBuilder json = new StringBuilder("{");
		for (int i = 0; i < values.length; i++) {
			json.append(i == 0 ? "" : ",").append("\"t:n%d\": {\"emc\": %d, \"order\": [%d, 0], \"listed\": true}".formatted(i + 1, values[i], i + 1));
			learn("t:n" + (i + 1));
		}
		TransmutationRule twenty = new TransmutationRule(EmcTable.parse(new StringReader(json.append("}").toString())), id -> false);
		grid.setLatent(5000);
		twenty.update(grid);
		assertResults(
				new Result("t:n11", 0, 1000), new Result("t:n17", 0, 500), new Result("t:n5", 0, 300), new Result("t:n7", 0, 90),
				new Result("t:n9", 0, 64), new Result("t:n13", 0, 64), new Result("t:n2", 0, 40), new Result("t:n19", 0, 30),
				new Result("t:n15", 0, 25), new Result("t:n3", 0, 12), new Result("t:n4", 0, 12), new Result("t:n20", 0, 10),
				new Result("t:n16", 0, 8), new Result("t:n12", 0, 7), new Result("t:n1", 0, 5), new Result("t:n18", 0, 4));
	}

	/** Cleaning, target and walk in three separate passes would show the 256 item twice. */
	@Test
	void eachSlotIsCleanedAndFilledBeforeTheNext() {
		learn("t:cobblestone", "t:planks", "t:birch_planks", "t:iron", "t:gold");
		grid.setLatent(5000);
		grid.setResult(10, result("t:gold"));
		grid.setResult(11, result("t:iron"));
		grid.setResult(12, result("t:planks"));
		grid.setTarget(piece("t:iron", 1));
		rule.update(grid);
		assertResults(result("t:iron"), result("t:birch_planks"), result("t:planks"), result("t:cobblestone"));
	}

	@Test
	void aNewHighestIdPushesTheOthersDown() {
		learn("t:cobblestone", "t:planks", "t:iron");
		grid.setLatent(5000);
		rule.update(grid);
		assertResults(result("t:iron"), result("t:planks"), result("t:cobblestone"));
		learn("t:gold");
		rule.update(grid);
		assertResults(result("t:gold"), result("t:iron"), result("t:planks"), result("t:cobblestone"));
	}

	/** What later slots still show cannot move up, so a result that became too dear leaves a hole. */
	@Test
	void lessEnergyLeavesAHole() {
		learn("t:cobblestone", "t:planks", "t:iron", "t:gold");
		grid.setLatent(5000);
		rule.update(grid);
		grid.setLatent(300);
		rule.update(grid);
		assertResults(null, result("t:iron"), result("t:planks"), result("t:cobblestone"));
		rule.update(grid);
		assertResults(null, result("t:iron"), result("t:planks"), result("t:cobblestone"));
	}

	@Test
	void theLowerLegacyIdWinsBetweenEqualValues() {
		learn("t:birch_planks", "t:planks");
		grid.setLatent(8);
		rule.update(grid);
		assertResults(result("t:planks"), result("t:birch_planks"));
	}

	@Test
	void onlyTheKindOfTheLockIsShown() {
		learn("t:cobblestone", "t:iron", "t:coal");
		grid.setLatent(5000);
		grid.setInput(0, piece("t:coal", 1));
		rule.update(grid);
		assertResults(result("t:coal"));

		grid.setInput(0, null);
		grid.setLock(Lock.MATTER);
		grid.setTarget(piece("t:coal", 1));
		rule.update(grid);
		assertResults(result("t:cobblestone"));
	}

	/** Shown worn at its worn price, 15; a new one for that price would be EMC without end. */
	@Test
	void aWornTargetIsShownWorn() {
		learn("t:cobblestone", "t:pickaxe");
		grid.setLatent(20);
		grid.setTarget(new Piece("t:pickaxe", 1, 1560, EmcTable.worn(24584, 1560, 1561), false, false, 0, 0, false));
		rule.update(grid);
		assertResults(new Result("t:pickaxe", 1560, 15), result("t:cobblestone"));
		assertTrue(rule.take(grid, 10).isPresent());
		assertEquals(5, grid.latent());
	}

	/** As in the original: the price is the charged star's, and what is handed over is a star without points. */
	@Test
	void aChargedStarAsTargetCostsItsValueAndIsNotChanged() {
		grid.setLatent(30);
		grid.setTarget(ein(50));
		rule.update(grid);
		assertResults(new Result("t:ein", 0, 24));
		assertTrue(rule.take(grid, 10).isPresent());
		assertEquals(6, grid.latent());
		assertEquals(ein(50), grid.target());
		assertEquals(Set.of(), grid.known());
	}

	@Test
	void anUnknownTargetIsShownInTheFirstSlotOnly() {
		learn("t:cobblestone");
		grid.setLatent(5000);
		grid.setTarget(piece("t:iron", 1));
		rule.update(grid);
		assertResults(result("t:iron"), result("t:cobblestone"));
		assertFalse(grid.knows("t:iron"));
	}

	@Test
	void anUnlistedIdIsOnlyOfferedAsTarget() {
		learn("t:cobblestone", "t:ore");
		grid.setLatent(5000);
		rule.update(grid);
		assertResults(result("t:cobblestone"));
		grid.setTarget(piece("t:ore", 1));
		rule.update(grid);
		assertResults(result("t:ore"), result("t:cobblestone"));
	}

	@Test
	void aTargetWithoutValueHidesEveryResult() {
		learn("t:cobblestone", "t:iron");
		grid.setLatent(5000);
		rule.update(grid);
		grid.setTarget(new Piece("t:tome", 1, 0, 0, false, false, 0, 0, true));
		rule.update(grid);
		assertResults();
		assertFalse(grid.tomeRead());
	}

	@Test
	void takingUsesOneOfEachInputThenTheStars() {
		learn("t:iron");
		grid.setInput(0, piece("t:cobblestone", 64));
		grid.setInput(1, ein(1000));
		rule.update(grid);
		grid.setTarget(piece("t:iron", 1));
		rule.update(grid);
		assertEquals(result("t:iron"), grid.result(10));
		assertEquals(Optional.of(new Reading(false, List.of())), rule.take(grid, 10));
		assertEquals(piece("t:cobblestone", 63), grid.input(0));
		assertEquals(ein(745), grid.input(1));
		assertEquals(0, grid.latent());
	}

	@Test
	void starsPayInSlotOrder() {
		grid.setInput(2, ein(100));
		grid.setInput(6, ein(500));
		grid.setTarget(piece("t:iron", 1));
		rule.update(grid);
		assertTrue(rule.take(grid, 10).isPresent());
		assertEquals(ein(0), grid.input(2));
		assertEquals(ein(344), grid.input(6));
		assertEquals(0, grid.latent());
	}

	/** Worth 24576 as an object, it counts for nothing here and is never spent as a plain item would be. */
	@Test
	void anEmptyStarIsNeverSpent() {
		grid.setInput(0, ein(0));
		grid.setTarget(piece("t:iron", 1));
		rule.update(grid);
		assertEquals(0, rule.energy(grid));
		assertFalse(rule.canTake(grid, 10));

		grid.setInput(1, piece("t:iron", 1));
		rule.update(grid);
		assertTrue(rule.take(grid, 10).isPresent());
		assertEquals(ein(0), grid.input(0));
		assertNull(grid.input(1));
		assertEquals(0, grid.latent());
	}

	/** Every input that is not a star loses one item, even one the price did not need. */
	@Test
	void theChangeStaysLatent() {
		grid.setInput(0, piece("t:gold", 1));
		grid.setInput(1, piece("t:iron", 2));
		grid.setTarget(piece("t:cobblestone", 1));
		rule.update(grid);
		assertTrue(rule.take(grid, 10).isPresent());
		assertNull(grid.input(0));
		assertEquals(piece("t:iron", 1), grid.input(1));
		assertEquals(2303, grid.latent());
	}

	@Test
	void theChangeIsPouredIntoTheStars() {
		grid.setInput(0, piece("t:iron", 1));
		grid.setInput(1, ein(10));
		grid.setTarget(piece("t:cobblestone", 1));
		rule.update(grid);
		assertTrue(rule.take(grid, 10).isPresent());
		assertEquals(ein(265), grid.input(1));
		assertEquals(0, grid.latent());
	}

	@Test
	void takingTwiceInARowPaysTwice() {
		grid.setInput(0, piece("t:gold", 1));
		grid.setTarget(piece("t:iron", 1));
		rule.update(grid);
		assertTrue(rule.take(grid, 10).isPresent());
		assertNull(grid.input(0));
		assertEquals(1792, grid.latent());
		assertTrue(rule.take(grid, 10).isPresent());
		assertEquals(1536, grid.latent());
	}

	/** The original's plain click has no such check and leaves negative energy. */
	@Test
	void takingWhatTheEnergyDoesNotPayIsRefused() {
		grid.setLatent(100);
		grid.setInput(0, piece("t:gold", 1));
		rule.update(grid);
		assertEquals(result("t:gold"), grid.result(10));
		grid.setInput(0, piece("t:iron", 3));
		List<Result> shown = results(grid);
		assertFalse(rule.canTake(grid, 10));
		assertEquals(Optional.empty(), rule.take(grid, 10));
		assertEquals(piece("t:iron", 3), grid.input(0));
		assertEquals(100, grid.latent());
		assertEquals(shown, results(grid));

		assertNull(grid.result(25));
		assertFalse(rule.canTake(grid, 25));
		assertEquals(Optional.empty(), rule.take(grid, 25));
		assertEquals(100, grid.latent());
	}

	@Test
	void theShippedTableOffersItsDearestItemFirst() {
		TransmutationRule shipped = new TransmutationRule(EmcTable.get(), id -> false);
		grid.setTomeRead(true);
		grid.setLatent(30_000_000);
		shipped.update(grid);
		assertEquals(new Result("good-old-times:klein_star_omega", 0, 25165824), grid.result(10));
		for (int slot = 11; slot < TransmutationGrid.SLOTS; slot++) {
			assertTrue(grid.result(slot).value() <= grid.result(slot - 1).value(), "slot " + slot);
		}
	}
}
