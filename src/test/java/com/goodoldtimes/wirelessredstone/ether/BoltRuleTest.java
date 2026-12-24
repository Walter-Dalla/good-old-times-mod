package com.goodoldtimes.wirelessredstone.ether;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.wirelessredstone.ether.BoltRule.Bolt;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Obstacle;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Obstacles;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Point;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Segment;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The bolt: drawn by its seed, cut by what it meets, and how long it lasts. */
class BoltRuleTest {
	private static final Point START = new Point(0.5, 64.5, 0.5);
	private static final Point END = new Point(10.5, 64.5, 0.5);
	/** Every segment of a bolt this long, 10 blocks and more, goes through a face of some cell. */
	private static final Point FAR = new Point(1280.5, 64.5, 0.5);
	private static final Obstacles AIR = (x, y, z) -> null;

	private static Obstacles filled(float resistance) {
		return (x, y, z) -> Obstacle.full(resistance);
	}

	/** A wall across the way, from x = 5 on. */
	private static Obstacles wall(float resistance, int thickness) {
		return (x, y, z) -> x >= 5 && x < 5 + thickness ? Obstacle.full(resistance) : null;
	}

	private static List<Segment> trunk(Bolt bolt) {
		return bolt.segments().stream().filter(segment -> segment.branch() == 0).toList();
	}

	@Test
	void theSameSeedDrawsTheSameBolt() {
		assertEquals(BoltRule.bolt(START, END, 42L, wall(6.0F, 2)), BoltRule.bolt(START, END, 42L, wall(6.0F, 2)));
		assertNotEquals(BoltRule.bolt(START, END, 42L, AIR).segments(), BoltRule.bolt(START, END, 43L, AIR).segments());
	}

	@Test
	void theTrunkIsOneBrokenLineOf128Segments() {
		Bolt bolt = BoltRule.bolt(START, END, 42L, AIR);
		List<Segment> trunk = trunk(bolt);
		assertEquals(BoltRule.TRUNK_SEGMENTS, trunk.size());
		assertEquals(START, trunk.getFirst().start());
		assertEquals(END, trunk.getLast().end());
		for (int i = 0; i < trunk.size(); i++) {
			assertEquals(i, trunk.get(i).number());
			assertEquals(1.0F, trunk.get(i).light());
			assertEquals(i == 0, trunk.get(i).isFirst());
			assertEquals(i == 127, trunk.get(i).isLast());
			if (i > 0) {
				assertEquals(trunk.get(i - 1).end(), trunk.get(i).start());
			}
		}
		assertTrue(bolt.segments().size() > trunk.size(), "and it has branches");
	}

	@Test
	void theBrightestSegmentsComeFirst() {
		List<Segment> segments = BoltRule.bolt(START, END, 42L, AIR).segments();
		for (int i = 1; i < segments.size(); i++) {
			assertTrue(segments.get(i - 1).light() >= segments.get(i).light());
		}
		assertEquals(0.5F, segments.get(BoltRule.TRUNK_SEGMENTS).light(), "a branch of the trunk has half its light");
	}

	@Test
	void obsidianCutsTheTrunkAndAirDoesNot() {
		for (long seed = 0; seed < 200; seed++) {
			Bolt open = BoltRule.bolt(START, END, seed, AIR);
			assertTrue(open.arrives());
			assertEquals(END, open.tip());
			Bolt walled = BoltRule.bolt(START, END, seed, wall(1200.0F, 1));
			assertFalse(walled.arrives());
			assertTrue(walled.tip().x() >= 5.0 && walled.tip().x() < 6.0, "it stops with the segment that goes in");
			assertEquals(walled.tip(), trunk(walled).getLast().end());
		}
	}

	@Test
	void stoneAtSixIsCutAtTheSeventhSegment() {
		// 6.3 a segment: six cost 37.8 and pass, the seventh goes over 40 and is the last one kept.
		for (long seed = 0; seed < 20; seed++) {
			Bolt bolt = BoltRule.bolt(START, FAR, seed, filled(6.0F));
			assertFalse(bolt.arrives());
			assertEquals(7, trunk(bolt).size());
			assertEquals(4, trunk(BoltRule.bolt(START, FAR, seed, filled(10.0F))).size());
		}
	}

	@Test
	void eachBranchingHalvesTheBudget() {
		// 1.0 a segment: 40 of the trunk, 20 of its branches, 10 of theirs, less when the branch is shorter.
		Bolt whole = BoltRule.bolt(START, FAR, 5L, AIR);
		Bolt cut = BoltRule.bolt(START, FAR, 5L, filled(0.7F));
		assertEquals(40, trunk(cut).size());
		Map<Integer, List<Segment>> full = whole.segments().stream().collect(Collectors.groupingBy(Segment::branch));
		Map<Integer, List<Segment>> kept = cut.segments().stream().collect(Collectors.groupingBy(Segment::branch));
		kept.forEach((branch, segments) -> {
			int budget = Math.round(BoltRule.BUDGET * segments.getFirst().light());
			assertEquals(Math.min(budget, full.get(branch).size()), segments.size());
		});
		assertTrue(kept.values().stream().anyMatch(segments -> segments.getFirst().light() == 0.5F && segments.size() == 20));
		assertTrue(kept.size() < full.size(), "a branch that leaves after the cut goes with it");
	}

	@Test
	void theSameBlockIsCountedOnTwoSegments() {
		for (long seed = 0; seed < 200; seed++) {
			Bolt atOnce = BoltRule.bolt(START, END, seed, wall(40.0F, 1));
			Bolt atTheSecond = BoltRule.bolt(START, END, seed, wall(20.0F, 1));
			// 40.3 going in is enough; 20.3 is not, and the way out makes it 40.6.
			assertTrue(trunk(atTheSecond).size() > trunk(atOnce).size());
			assertFalse(atTheSecond.arrives());
		}
	}

	@Test
	void aSegmentInsideABlockCostsNothing() {
		// Thirteen segments lie in this block, all but two of them inside it: 12.6 is spent, not 81.9.
		int through = 0;
		for (long seed = 0; seed < 200; seed++) {
			through += BoltRule.bolt(START, END, seed, wall(6.0F, 1)).arrives() ? 1 : 0;
		}
		assertTrue(through > 150, "one block of stone rarely protects: " + through);
	}

	@Test
	void aBlockIsMetOnlyWhereItsOutlineIs() {
		Point low = new Point(0.5, 64.25, 0.5);
		Obstacles slabs = (x, y, z) -> new Obstacle(1200.0F, 0.0, 0.5, 0.0, 1.0, 1.0, 1.0);
		// Straight down out of the lower half of the cell: the upper half of the one below is in the way.
		assertFalse(BoltRule.bolt(low, new Point(0.5, 63.25, 0.5), 1L, slabs).arrives());
		assertTrue(BoltRule.bolt(low, new Point(0.5, 64.2, 0.5), 1L, slabs).arrives());
	}

	@Test
	void theBoltTakes3TicksABlockAndLives10To29More() {
		Bolt bolt = BoltRule.bolt(START, END, 42L, AIR);
		assertEquals(30, bolt.travelTicks());
		assertEquals(64, bolt.newestSegment(15), "half the way, half the trunk");
		assertFalse(bolt.isArrival(29));
		assertTrue(bolt.isArrival(30));
		assertFalse(bolt.isLastTick(29 + bolt.life()));
		assertTrue(bolt.isLastTick(30 + bolt.life()));
		int shortest = Integer.MAX_VALUE;
		int longest = 0;
		for (long seed = 0; seed < 500; seed++) {
			int life = BoltRule.bolt(START, END, seed, AIR).life();
			shortest = Math.min(shortest, life);
			longest = Math.max(longest, life);
		}
		assertEquals(10, shortest);
		assertEquals(29, longest);
	}

	@Test
	void aBoltToAPlaceAtHandArrivesInItsFirstTick() {
		Bolt bolt = BoltRule.bolt(START, new Point(0.6, 64.5, 0.5), 1L, AIR);
		assertEquals(0, bolt.travelTicks());
		assertTrue(bolt.isArrival(1));
		assertTrue(bolt.newestSegment(1) >= BoltRule.TRUNK_SEGMENTS);
		assertTrue(BoltRule.bolt(START, START, 1L, AIR).arrives());
	}
}
