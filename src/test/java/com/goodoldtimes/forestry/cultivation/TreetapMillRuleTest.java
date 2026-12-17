package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.forestry.cultivation.HarvesterKind.Cell;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The treetap mill, with no game: when it is armed, which wood it empties, the resin and the walk. */
class TreetapMillRuleTest {
	private static final Cell FIRST = new Cell(-10, -2, -9);

	private static final class FakeHost implements TreetapMillRule.Host {
		private record Thrown(Cell cell, int count) {
		}

		final Map<Cell, String> wood = new HashMap<>();
		final List<Thrown> thrown = new ArrayList<>();
		final Set<Cell> looked = new HashSet<>();
		int charge;
		float speed;
		int draw;

		@Override
		public int charge() {
			return charge;
		}

		@Override
		public void arm(float speed) {
			charge = 1;
			this.speed = speed;
		}

		@Override
		public String resinAt(int dx, int dy, int dz) {
			looked.add(new Cell(dx, dy, dz));
			return wood.get(new Cell(dx, dy, dz));
		}

		@Override
		public void empty(int dx, int dy, int dz) {
			wood.put(new Cell(dx, dy, dz), "none");
		}

		@Override
		public void throwResin(int dx, int dy, int dz, int count) {
			thrown.add(new Thrown(new Cell(dx, dy, dz), count));
		}

		@Override
		public int nextInt(int bound) {
			assertEquals(3, bound);
			return draw;
		}
	}

	private final FakeHost host = new FakeHost();
	private final TreetapMillRule mill = new TreetapMillRule(host);

	@Test
	void armsAtRestAndUsesNoEnergyWhileItTurns() {
		assertTrue(mill.work());
		assertEquals(1, host.charge);
		assertEquals(0.025F, host.speed);
		assertFalse(mill.work());
	}

	@ParameterizedTest
	@ValueSource(strings = {"natural", "wet", "dry"})
	void tapsNaturalWetAndDry(String resin) {
		host.wood.put(FIRST, resin);
		mill.fire();
		assertEquals("none", host.wood.get(FIRST));
		assertEquals(1, host.thrown.size());
	}

	@Test
	void skipsWoodWithoutResin() {
		Cell last = new Cell(10, 10, 10);
		host.wood.put(FIRST, "none");
		host.wood.put(last, "wet");
		mill.fire();
		assertEquals("none", host.wood.get(last));
		assertEquals(1, host.thrown.size());
	}

	@Test
	void oneToThreeResinPerFiring() {
		for (int draw = 0; draw < 3; draw++) {
			host.draw = draw;
			host.wood.put(FIRST, "wet");
			mill.load(new AreaCursor.Saved(0, 0, 0, false));
			mill.fire();
			assertEquals(new FakeHost.Thrown(new Cell(-9, -2, -9), draw + 1), host.thrown.getLast(), "one block east");
		}
	}

	@Test
	void searchGoesOnFromTheLastCellAtTheNextFiring() {
		Cell middle = new Cell(0, 4, 0);
		host.wood.put(FIRST, "wet");
		host.wood.put(middle, "wet");
		mill.fire();
		assertEquals("wet", host.wood.get(middle), "one wood per firing");
		host.wood.put(FIRST, "wet");

		TreetapMillRule loaded = new TreetapMillRule(host);
		loaded.load(mill.save());
		loaded.fire();
		assertEquals("none", host.wood.get(middle));
		assertEquals("wet", host.wood.get(FIRST), "not the first one again, even after a reload");
		loaded.fire();
		assertEquals(2, host.thrown.size(), "the pass ends with nothing more to empty");
		assertEquals(new AreaCursor.Saved(0, 0, 0, false), loaded.save());
		loaded.fire();
		assertEquals("none", host.wood.get(FIRST), "a new pass");
	}

	@Test
	void walksTheWholeAreaInOneFiring() {
		mill.fire();
		assertEquals(21 * 13 * 21 - 1, host.looked.size(), "every cell but the start corner");
		assertFalse(host.looked.contains(new Cell(-10, -2, -10)));
		assertTrue(host.looked.contains(new Cell(10, 10, 10)));
	}
}
