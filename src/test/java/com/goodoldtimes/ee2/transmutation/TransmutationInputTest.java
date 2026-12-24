package com.goodoldtimes.ee2.transmutation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.goodoldtimes.ee2.EmcTable;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Lock;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Piece;
import com.goodoldtimes.ee2.transmutation.TransmutationRule.Reading;
import com.goodoldtimes.ee2.transmutation.TransmutationRule.Rejected;

/** The inputs, the lock, what is learned and the burn slot, as the statements of the original give them. */
class TransmutationInputTest {
	private static final EmcTable TABLE = EmcTable.parse(new StringReader("""
			{
			  "t:cobblestone": {"emc": 1, "order": [4, 0], "listed": true},
			  "t:iron": {"emc": 256, "order": [265, 0], "listed": true},
			  "t:coal": {"emc": 128, "order": [263, 0], "listed": true},
			  "t:red_matter": {"emc": 466944, "order": [27541, 0], "listed": true},
			  "t:ein": {"emc": 24576, "order": [27557, 0], "listed": true}
			}"""));
	private static final Set<String> FUELS = Set.of("t:coal");
	private static final Piece TOME = new Piece("t:tome", 1, 0, 0, false, false, 0, 0, true);

	private final TransmutationRule rule = new TransmutationRule(TABLE, FUELS::contains);
	private final TransmutationGrid grid = new TransmutationGrid();

	private static Piece piece(String id, int count) {
		return new Piece(id, count, 0, TABLE.base(id), FUELS.contains(id), false, 0, 0, false);
	}

	private static Piece ein(long points) {
		return new Piece("t:ein", 1, 0, EmcTable.klein(24576, points, 50000), false, true, points, 50000, false);
	}

	@ParameterizedTest
	@EnumSource(Lock.class)
	void gridWithoutEnergyUnlocks(Lock lock) {
		grid.setLock(lock);
		rule.update(grid);
		assertEquals(Lock.NONE, grid.lock());
	}

	@Test
	void latentEnergyOrAChargedStarKeepsTheLock() {
		grid.setLock(Lock.FUEL);
		grid.setLatent(1);
		rule.update(grid);
		assertEquals(Lock.FUEL, grid.lock());

		grid.setLatent(0);
		grid.setInput(3, ein(1));
		rule.update(grid);
		assertEquals(Lock.FUEL, grid.lock());
	}

	@Test
	void aStackCountsAsOneItem() {
		grid.setInput(0, piece("t:cobblestone", 64));
		Reading reading = rule.update(grid);
		assertEquals(1, rule.energy(grid));
		assertEquals(new Reading(true, List.of()), reading);
		assertEquals(Set.of("t:cobblestone"), grid.known());
		assertEquals(Lock.MATTER, grid.lock());
	}

	@Test
	void energyShownIsTheInputsAndTheLatent() {
		grid.setLatent(1000);
		grid.setInput(2, piece("t:iron", 3));
		grid.setInput(7, piece("t:cobblestone", 1));
		rule.update(grid);
		assertEquals(1257, rule.energy(grid));
		assertEquals(1000, grid.latent());
	}

	/** The first piece in slot order sets the kind. The one of the other kind leaves, but it was learned. */
	@Test
	void pieceOfTheOtherKindIsRejected() {
		Piece iron = piece("t:iron", 5);
		grid.setInput(1, piece("t:coal", 1));
		grid.setInput(4, iron);
		Reading reading = rule.update(grid);
		assertEquals(Lock.FUEL, grid.lock());
		assertEquals(List.of(new Rejected(4, iron)), reading.rejected());
		assertNull(grid.input(4));
		assertEquals(128, rule.energy(grid));
		assertEquals(Set.of("t:coal", "t:iron"), grid.known());
	}

	@Test
	void pieceWithoutValueIsRejectedAndSetsNothing() {
		Piece emerald = new Piece("t:emerald", 2, 0, 0, false, false, 0, 0, false);
		grid.setInput(0, emerald);
		grid.setInput(1, piece("t:coal", 1));
		Reading reading = rule.update(grid);
		assertEquals(List.of(new Rejected(0, emerald)), reading.rejected());
		assertNull(grid.input(0));
		assertEquals(Lock.FUEL, grid.lock());
		assertEquals(Set.of("t:coal"), grid.known());
	}

	/** Its points count all the same, and it sets no lock. */
	@Test
	void starWorthNothingStaysAndIsNotLearned() {
		grid.setInput(0, ein(49));
		Reading reading = rule.update(grid);
		assertEquals(new Reading(false, List.of()), reading);
		assertEquals(ein(49), grid.input(0));
		assertEquals(49, rule.energy(grid));
		assertEquals(Set.of(), grid.known());
		assertEquals(Lock.NONE, grid.lock());
	}

	/** As in the original, where the tome has no value and so never reaches the code that would read it. */
	@Test
	void tomeInAnInputIsRejectedUnread() {
		assertTrue(rule.accepts(grid, TOME));
		grid.setInput(0, TOME);
		Reading reading = rule.update(grid);
		assertEquals(new Reading(false, List.of(new Rejected(0, TOME))), reading);
		assertFalse(grid.tomeRead());
		assertFalse(grid.knows("t:tome"));
	}

	@Test
	void latentEnergyPoursIntoAStar() {
		grid.setLatent(1000);
		grid.setInput(0, ein(0));
		Reading reading = rule.update(grid);
		assertEquals(ein(1000), grid.input(0));
		assertEquals(0, grid.latent());
		assertEquals(1000, rule.energy(grid));
		assertTrue(reading.learned());
	}

	@Test
	void latentEnergyFillsTheStarsInSlotOrder() {
		grid.setLatent(60000);
		grid.setInput(2, ein(45000));
		grid.setInput(5, ein(20000));
		grid.setInput(6, ein(0));
		rule.update(grid);
		assertEquals(ein(50000), grid.input(2));
		assertEquals(ein(50000), grid.input(5));
		assertEquals(ein(25000), grid.input(6));
		assertEquals(0, grid.latent());
	}

	@Test
	void whatDoesNotFitInTheStarStaysLatent() {
		grid.setLatent(1000);
		grid.setInput(0, ein(49900));
		rule.update(grid);
		assertEquals(ein(50000), grid.input(0));
		assertEquals(900, grid.latent());
	}

	@Test
	void inputsTakeWhatHasTheKindOfTheLock() {
		Piece worthless = new Piece("t:emerald", 1, 0, 0, false, false, 0, 0, false);
		assertTrue(rule.accepts(grid, piece("t:coal", 1)));
		assertTrue(rule.accepts(grid, piece("t:iron", 1)));
		assertFalse(rule.accepts(grid, worthless));

		grid.setLock(Lock.FUEL);
		assertTrue(rule.accepts(grid, piece("t:coal", 1)));
		assertFalse(rule.accepts(grid, piece("t:iron", 1)));
		assertTrue(rule.accepts(grid, ein(49)));
		assertTrue(rule.accepts(grid, TOME));

		grid.setLock(Lock.MATTER);
		assertFalse(rule.accepts(grid, piece("t:coal", 1)));
		assertTrue(rule.accepts(grid, piece("t:iron", 1)));
	}

	@Test
	void burnSlotTakesTheSameButNoStar() {
		grid.setLock(Lock.FUEL);
		assertTrue(rule.acceptsToBurn(grid, piece("t:coal", 1)));
		assertFalse(rule.acceptsToBurn(grid, piece("t:iron", 1)));
		assertTrue(rule.acceptsToBurn(grid, TOME));
		assertFalse(rule.acceptsToBurn(grid, ein(50000)));
		assertThrows(IllegalArgumentException.class, () -> rule.burn(grid, piece("t:iron", 1)));
		assertEquals(0, grid.latent());
		assertEquals(Set.of(), grid.known());
	}

	@Test
	void burningTurnsTheWholeStackIntoLatentEnergy() {
		assertTrue(rule.burn(grid, piece("t:red_matter", 64)));
		assertEquals(29884416, grid.latent());
		assertEquals(Lock.MATTER, grid.lock());
		assertEquals(Set.of("t:red_matter"), grid.known());
		assertFalse(rule.burn(grid, piece("t:red_matter", 1)), "already known");
	}

	/** The original deletes a tome burned under the fuel lock without teaching (owner: defects that delete items are fixed). */
	@ParameterizedTest
	@EnumSource(Lock.class)
	void tomeBurnedUnderAnyLockTeachesEverything(Lock lock) {
		grid.setLock(lock);
		grid.setLatent(5);
		assertTrue(rule.burn(grid, TOME));
		assertTrue(grid.tomeRead());
		assertTrue(grid.knows("t:never_seen"));
		assertEquals(5, grid.latent());
		assertEquals(lock == Lock.NONE ? Lock.MATTER : lock, grid.lock());
	}

	/** 72 stacks pass the largest int, where the original's energy turned negative. */
	@Test
	void latentEnergyPassesTheLargestInt() {
		for (int stack = 0; stack < 72; stack++) {
			rule.burn(grid, piece("t:red_matter", 64));
		}
		assertEquals(2151677952L, grid.latent());
		grid.setInput(0, piece("t:iron", 1));
		rule.update(grid);
		assertEquals(2151678208L, rule.energy(grid));
	}

	@Test
	void learningIsByIdWhateverTheDamage() {
		grid.setInput(0, new Piece("t:pickaxe", 1, 1560, 15, false, false, 0, 0, false));
		assertTrue(rule.update(grid).learned());
		grid.setInput(0, new Piece("t:pickaxe", 1, 0, 24584, false, false, 0, 0, false));
		assertFalse(rule.update(grid).learned());
		assertEquals(Set.of("t:pickaxe"), grid.known());
	}
}
