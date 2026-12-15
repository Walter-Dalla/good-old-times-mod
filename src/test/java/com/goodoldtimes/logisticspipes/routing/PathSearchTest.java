package com.goodoldtimes.logisticspipes.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.logisticspipes.routing.PathSearch.Found;
import com.goodoldtimes.logisticspipes.routing.PathSearch.Step;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PathSearchTest {
	/** Pipes named by text, joined by hand; "A" is always the start. */
	private static final class Pipes implements PathSearch.Graph<String> {
		private final Map<String, List<Step<String>>> joined = new HashMap<>();
		private final Set<String> routed = new HashSet<>();
		private final Set<String> blocking = new HashSet<>();

		Pipes routed(String... names) {
			routed.addAll(List.of(names));
			return this;
		}

		Pipes blocking(String name) {
			blocking.add(name);
			return this;
		}

		Pipes join(String from, MjSide side, String to) {
			add(from, side, to);
			add(to, side.opposite(), from);
			return this;
		}

		private void add(String from, MjSide side, String to) {
			List<Step<String>> steps = joined.computeIfAbsent(from, key -> new ArrayList<>());
			steps.add(new Step<>(side, to));
			steps.sort(Comparator.comparing(Step::side));
		}

		@Override
		public List<Step<String>> neighbours(String node) {
			return joined.getOrDefault(node, List.of());
		}

		@Override
		public boolean routed(String node) {
			return routed.contains(node);
		}

		@Override
		public boolean blocks(String node) {
			return blocking.contains(node);
		}

		Map<String, Found<String>> search() {
			return search(PathSearch.DETECTION_COUNT, PathSearch.DETECTION_LENGTH);
		}

		Map<String, Found<String>> search(int maxVisited, int maxLength) {
			return PathSearch.search("A", this, maxVisited, maxLength);
		}
	}

	/** A, then the plain pipes p1 to pn, then B, towards one side. */
	private static Pipes line(int plain, MjSide side) {
		Pipes pipes = new Pipes().routed("A", "B");
		String last = "A";
		for (int i = 1; i <= plain; i++) {
			pipes.join(last, side, "p" + i);
			last = "p" + i;
		}
		return pipes.join(last, side, "B");
	}

	private static void assertLine(int plain, int metric) {
		for (MjSide side : MjSide.values()) {
			Map<String, Found<String>> found = line(plain, side).search();
			assertEquals(Set.of("B"), found.keySet());
			assertEquals(metric, found.get("B").metric());
			assertEquals(side, found.get("B").firstHop());
		}
	}

	@Test
	void theLimitsAreTheOnesOfThePack() {
		assertEquals(100, PathSearch.DETECTION_COUNT);
		assertEquals(50, PathSearch.DETECTION_LENGTH);
		assertEquals(20, PathSearch.DETECTION_FREQUENCY);
	}

	@Test
	void touchingPipesHaveMetricOne() {
		assertLine(0, 1);
	}

	@Test
	void onePlainPipeBetweenHasMetricTwo() {
		assertLine(1, 2);
	}

	@Test
	void fortyEightPlainPipesHaveMetricFortyNine() {
		assertLine(48, 49);
	}

	@Test
	void fortyNinePlainPipesTakeExactlyTheHundredCalls() {
		assertLine(49, 50);
		assertEquals(Set.of("B"), line(49, MjSide.EAST).search(100, 50).keySet());
		assertEquals(Set.of(), line(49, MjSide.EAST).search(99, 50).keySet());
	}

	@Test
	void fiftyPlainPipesAreTooFar() {
		for (MjSide side : MjSide.values()) {
			assertEquals(Map.of(), line(50, side).search());
		}
	}

	@Test
	void theLengthLimitsAloneToo() {
		assertEquals(50, line(49, MjSide.EAST).search(1000, 50).get("B").metric());
		assertEquals(Map.of(), line(50, MjSide.EAST).search(1000, 50));
	}

	@Test
	void lowerMetricWinsOnTwoPaths() {
		// The long way leaves by a face walked first, then by one walked last.
		for (boolean longFirst : new boolean[] {true, false}) {
			MjSide longSide = longFirst ? MjSide.DOWN : MjSide.EAST;
			MjSide shortSide = longFirst ? MjSide.EAST : MjSide.DOWN;
			Found<String> found = new Pipes().routed("A", "B")
					.join("A", longSide, "l1").join("l1", MjSide.SOUTH, "l2").join("l2", MjSide.SOUTH, "B")
					.join("A", shortSide, "s1").join("s1", MjSide.SOUTH, "B")
					.search().get("B");
			assertEquals(2, found.metric());
			assertEquals(shortSide, found.firstHop());
			assertEquals(List.of("A", "s1", "B"), found.path());
		}
	}

	@Test
	void theFirstOfTwoEqualPathsStays() {
		Found<String> found = new Pipes().routed("A", "B")
				.join("A", MjSide.EAST, "e").join("e", MjSide.UP, "B")
				.join("A", MjSide.UP, "u").join("u", MjSide.EAST, "B")
				.search().get("B");
		assertEquals(MjSide.UP, found.firstHop());
	}

	@Test
	void firstHopIsTheFaceOfTheStart() {
		Map<String, Found<String>> found = new Pipes().routed("A", "B", "C")
				.join("A", MjSide.NORTH, "p1").join("p1", MjSide.WEST, "p2").join("p2", MjSide.UP, "B")
				.join("A", MjSide.SOUTH, "C")
				.search();
		assertEquals(Set.of("B", "C"), found.keySet());
		assertEquals(MjSide.NORTH, found.get("B").firstHop());
		assertEquals(MjSide.SOUTH, found.get("C").firstHop());
	}

	@Test
	void aLoopOfPlainPipesEnds() {
		Map<String, Found<String>> found = new Pipes().routed("A", "B")
				.join("A", MjSide.EAST, "p1")
				.join("p1", MjSide.EAST, "p2").join("p2", MjSide.SOUTH, "p3")
				.join("p3", MjSide.WEST, "p4").join("p4", MjSide.NORTH, "p1")
				.join("p3", MjSide.EAST, "B")
				.search();
		assertEquals(Set.of("B"), found.keySet());
		assertEquals(4, found.get("B").metric());
	}

	@Test
	void aBlockingPipeSplitsTheNetwork() {
		assertEquals(Map.of(), line(3, MjSide.EAST).blocking("p2").search());
	}

	@Test
	void enteringABlockingPipeStillCounts() {
		// Calls: A, the blocking pipe, B.
		Pipes pipes = new Pipes().routed("A", "B").blocking("iron")
				.join("A", MjSide.DOWN, "iron").join("A", MjSide.EAST, "B");
		assertEquals(Set.of("B"), pipes.search(3, 50).keySet());
		assertEquals(Set.of(), pipes.search(2, 50).keySet());
	}

	@Test
	void aLogisticsPipeIsNotWalkedThrough() {
		Map<String, Found<String>> found = new Pipes().routed("A", "B", "C")
				.join("A", MjSide.EAST, "B").join("B", MjSide.EAST, "C")
				.search();
		assertEquals(Set.of("B"), found.keySet());
		assertNull(found.get("C"));
	}

	@Test
	void pathListsThePipesInOrder() {
		assertEquals(List.of("A", "p1", "p2", "p3", "B"), line(3, MjSide.WEST).search().get("B").path());
		assertEquals(List.of("A", "B"), line(0, MjSide.WEST).search().get("B").path());
	}

	/** A line of plain pipes, each with a dead-end branch of four pipes towards one side. */
	private static Pipes comb(int plain, MjSide branch) {
		Pipes pipes = line(plain, MjSide.SOUTH);
		for (int i = 1; i <= plain; i++) {
			String last = "p" + i;
			for (int k = 1; k <= 4; k++) {
				String tooth = "p" + i + "-" + k;
				pipes.join(last, branch, tooth);
				last = tooth;
			}
		}
		return pipes;
	}

	@Test
	void theCounterIsSharedByAllBranches() {
		// Stepped with the prototype of the original search: branches walked before the line
		// (DOWN) or after it (EAST); nine pipes take 92 calls, ten take more than 100.
		assertEquals(10, comb(9, MjSide.DOWN).search().get("B").metric());
		assertEquals(10, comb(9, MjSide.EAST).search().get("B").metric());
		assertEquals(Map.of(), comb(10, MjSide.DOWN).search());
		assertEquals(11, comb(10, MjSide.EAST).search().get("B").metric());
	}
}
