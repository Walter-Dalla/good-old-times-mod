package com.goodoldtimes.buildcraft.silicon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.buildcraft.energy.MjSide;

/**
 * The laser stepped with no game. The energy handed over (4 MJ a tick, then the rest) and the
 * request come from a jshell script that steps the reference statements of the laser's tick and
 * request.
 */
class LaserRuleTest {
	/** Tables named by strings; records the searches, the beam moves and the energy handed over. */
	private static final class World implements LaserRule.Surroundings<String> {
		final List<String> tables = new ArrayList<>();
		final Set<String> withRecipe = new HashSet<>();
		final List<String> beams = new ArrayList<>();
		final List<Float> given = new ArrayList<>();
		int searches;

		World table(String name) {
			tables.add(name);
			withRecipe.add(name);
			return this;
		}

		@Override
		public List<String> tablesWithRecipe() {
			searches++;
			return tables.stream().filter(withRecipe::contains).toList();
		}

		@Override
		public boolean hasRecipe(String table) {
			return withRecipe.contains(table);
		}

		@Override
		public void pointBeam(String table) {
			beams.add(table);
		}

		@Override
		public void give(String table, float mj) {
			given.add(mj);
		}
	}

	/** Always the highest draw. */
	private static final IntUnaryOperator HIGH = bound -> bound - 1;
	/** Always 0. */
	private static final IntUnaryOperator LOW = bound -> 0;

	private static LaserRule<String> laser(float stored) {
		LaserRule<String> laser = new LaserRule<>();
		laser.store().setStored(stored);
		return laser;
	}

	@Test
	void storeIsTwentyFiveInTwentyFiveOutOfAThousandAndNeverLoses() {
		LaserRule<String> laser = laser(0);
		assertEquals(25, laser.store().minReceived());
		assertEquals(25, laser.store().maxReceived());
		assertEquals(25, laser.store().minActivation());
		assertEquals(1000, laser.store().capacity());
		assertEquals(0, laser.store().loss());
		laser.store().receive(25, MjSide.UP);
		World world = new World();
		for (long time = 1; time <= 1000; time++) {
			laser.tick(time, LOW, world);
		}
		assertEquals(25, laser.store().stored());
	}

	@Test
	void anEmptyStoreNeitherSearchesNorFires() {
		LaserRule<String> laser = laser(0);
		World world = new World().table("a");
		assertEquals(0, laser.tick(500, LOW, world));
		assertEquals(0, world.searches);
		assertNull(laser.target());
	}

	@Test
	void theFirstSearchWaitsUntilTwoHundredTicksFromTimeZero() {
		LaserRule<String> laser = laser(25);
		World world = new World().table("a");
		laser.tick(199, LOW, world);
		assertEquals(0, world.searches);
		assertNull(laser.target());
		laser.tick(200, LOW, world);
		assertEquals(1, world.searches);
		assertEquals("a", laser.target());
	}

	@Test
	void theSearchPicksATableAtRandomAndPointsTheBeam() {
		LaserRule<String> laser = laser(25);
		World world = new World().table("a").table("b").table("c");
		world.withRecipe.remove("c");
		laser.tick(200, HIGH, world);
		assertEquals("b", laser.target());
		// pointed by the search, then moved on the same tick (10 ticks passed since the mark 0)
		assertEquals(List.of("b", "b"), world.beams);
	}

	@Test
	void laterSearchesComeEveryHundredNinetyTicksPlusADrawBelowTwenty() {
		LaserRule<String> laser = laser(1000);
		World world = new World();
		laser.tick(200, HIGH, world);
		assertEquals(1, world.searches);
		// 190 + 19 after the search at 200
		laser.tick(408, HIGH, world);
		assertEquals(1, world.searches);
		laser.tick(409, HIGH, world);
		assertEquals(2, world.searches);
		// 190 + 0
		LaserRule<String> other = laser(1000);
		World second = new World();
		other.tick(200, LOW, second);
		other.tick(389, LOW, second);
		assertEquals(1, second.searches);
		other.tick(390, LOW, second);
		assertEquals(2, second.searches);
	}

	@Test
	void fourMegajoulesATickThenTheRestUntilTheStoreIsEmpty() {
		LaserRule<String> laser = laser(25);
		World world = new World().table("a");
		for (long time = 200; time < 210; time++) {
			laser.tick(time, LOW, world);
		}
		assertEquals(List.of(4f, 4f, 4f, 4f, 4f, 4f, 1f), world.given);
		assertEquals(0, laser.store().stored());
		// the empty store turned the beam off
		assertNull(laser.target());
		assertEquals(0, laser.power());
	}

	@Test
	void theBeamDropsATableThatLostItsRecipe() {
		LaserRule<String> laser = laser(100);
		World world = new World().table("a");
		laser.tick(200, LOW, world);
		assertEquals("a", laser.target());
		world.withRecipe.remove("a");
		assertEquals(0, laser.tick(201, LOW, world));
		assertNull(laser.target());
		assertEquals(List.of(4f), world.given);
	}

	@Test
	void aSearchThatFindsNothingKeepsTheAim() {
		LaserRule<String> laser = laser(1000);
		World world = new World().table("a");
		laser.tick(200, LOW, world);
		world.tables.clear();
		laser.tick(390, LOW, world);
		assertEquals(2, world.searches);
		assertEquals("a", laser.target());
	}

	@Test
	void theBeamEndMovesAfterTenTicksThenEveryFivePlusADrawBelowTen() {
		LaserRule<String> laser = laser(1000);
		World world = new World().table("a");
		laser.tick(200, HIGH, world);
		// the search pointed it, and 10 ticks had passed since the mark 0: moved again
		assertEquals(2, world.beams.size());
		// next after 5 + 9
		laser.tick(213, HIGH, world);
		assertEquals(2, world.beams.size());
		laser.tick(214, HIGH, world);
		assertEquals(3, world.beams.size());
	}

	@Test
	void requestIsTwentyFiveUnlessTwoHundredStoredWithoutTarget() {
		assertEquals(25, laser(199.9F).powerRequest());
		assertEquals(0, laser(200).powerRequest());
		LaserRule<String> aiming = laser(200);
		aiming.tick(200, LOW, new World().table("a"));
		assertEquals(25, aiming.powerRequest());
	}

	@Test
	void theSearchVolumeIsTheHalfInFrontWithTheLaserLayer() {
		assertEquals(new LaserRule.Volume(10, 15, 25, 15, 25, 35), LaserRule.searchVolume(10, 20, 30, 1, 0, 0));
		assertEquals(new LaserRule.Volume(5, 15, 25, 10, 25, 35), LaserRule.searchVolume(10, 20, 30, -1, 0, 0));
		assertEquals(new LaserRule.Volume(5, 20, 25, 15, 25, 35), LaserRule.searchVolume(10, 20, 30, 0, 1, 0));
		assertEquals(new LaserRule.Volume(5, 15, 25, 15, 20, 35), LaserRule.searchVolume(10, 20, 30, 0, -1, 0));
		assertEquals(new LaserRule.Volume(5, 15, 30, 15, 25, 35), LaserRule.searchVolume(10, 20, 30, 0, 0, 1));
		assertEquals(new LaserRule.Volume(5, 15, 25, 15, 25, 30), LaserRule.searchVolume(10, 20, 30, 0, 0, -1));
	}
}
