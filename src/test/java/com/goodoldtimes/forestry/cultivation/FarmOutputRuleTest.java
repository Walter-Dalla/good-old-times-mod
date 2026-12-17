package com.goodoldtimes.forestry.cultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

import com.goodoldtimes.forestry.cultivation.FarmOutputRule.Face;
import com.goodoldtimes.forestry.cultivation.FarmOutputRule.Plan;
import com.goodoldtimes.forestry.cultivation.FarmOutputRule.Source;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The output of planters and harvesters, with no game: pipes before inventories, which faces, the draw. */
class FarmOutputRuleTest {
	private static final Set<Face> ALL = EnumSet.allOf(Face.class);
	private static final Set<Face> NONE = Set.of();
	private static final IntUnaryOperator NO_DRAW = bound -> fail("nothing to draw");

	@ParameterizedTest
	@EnumSource
	void pipeAroundMeansNoInventory(Source source) {
		for (Face pipe : Face.values()) {
			Plan plan = FarmOutputRule.plan(source, Set.of(pipe), ALL, 3, bound -> 0);
			List<Face> expected = FarmOutputRule.pipesFor(source, Set.of(pipe)).isEmpty() ? List.of() : List.of(pipe, pipe, pipe);
			assertEquals(new Plan.ToPipes(expected), plan, "pipe on " + pipe);
		}
	}

	@Test
	void sidedWindfallUsesOnlyTopAndBottomPipes() {
		assertEquals(List.of(Face.DOWN, Face.UP), FarmOutputRule.pipesFor(Source.HARVESTER_SIDED_WINDFALL, ALL));
	}

	@Test
	void sidedProductUsesOnlySidePipes() {
		List<Face> sides = List.of(Face.NORTH, Face.SOUTH, Face.WEST, Face.EAST);
		assertEquals(sides, FarmOutputRule.pipesFor(Source.HARVESTER_SIDED_PRODUCT, ALL));
		assertEquals(sides, FarmOutputRule.pipesFor(Source.PLANTER_WASTE, ALL));
	}

	@Test
	void otherHarvestersUseEveryPipe() {
		assertEquals(List.of(Face.values()), FarmOutputRule.pipesFor(Source.HARVESTER_ANY, ALL));
		assertEquals(List.of(Face.UP, Face.EAST), FarmOutputRule.pipesFor(Source.HARVESTER_ANY, Set.of(Face.EAST, Face.UP)));
	}

	@Test
	void oneUnitPerDrawnPipe() {
		int[] draws = {1, 0, 1, 1, 0};
		int[] next = {0};
		Plan plan = FarmOutputRule.plan(Source.PLANTER_WASTE, Set.of(Face.UP, Face.NORTH, Face.EAST), NONE, 5, bound -> {
			assertEquals(2, bound, "only the pipes it may use are drawn");
			return draws[next[0]++];
		});
		assertEquals(new Plan.ToPipes(List.of(Face.EAST, Face.NORTH, Face.EAST, Face.EAST, Face.NORTH)), plan);
		assertEquals(5, next[0]);
	}

	@Test
	void inventoriesInWestEastNorthSouthOrder() {
		List<Face> order = List.of(Face.WEST, Face.EAST, Face.NORTH, Face.SOUTH);
		assertEquals(order, FarmOutputRule.inventoryOrder());
		for (Source source : Source.values()) {
			assertEquals(new Plan.ToInventories(order), FarmOutputRule.plan(source, NONE, ALL, 64, NO_DRAW),
					"the sides a source may use hold for pipes only");
		}
		assertEquals(new Plan.ToInventories(List.of(Face.EAST, Face.SOUTH)),
				FarmOutputRule.plan(Source.HARVESTER_ANY, NONE, Set.of(Face.SOUTH, Face.EAST), 64, NO_DRAW));
	}

	@Test
	void noInventoryAboveOrBelow() {
		assertEquals(new Plan.ToInventories(List.of()),
				FarmOutputRule.plan(Source.HARVESTER_SIDED_WINDFALL, NONE, Set.of(Face.UP, Face.DOWN), 1, NO_DRAW));
	}

	@Test
	void filteredOutStackStaysWhenOnlyTheWrongPipeExists() {
		Plan stays = new Plan.ToPipes(List.of());
		assertEquals(stays, FarmOutputRule.plan(Source.HARVESTER_SIDED_WINDFALL, Set.of(Face.WEST), ALL, 4, NO_DRAW));
		assertEquals(stays, FarmOutputRule.plan(Source.HARVESTER_SIDED_PRODUCT, Set.of(Face.UP), ALL, 4, NO_DRAW));
		assertEquals(stays, FarmOutputRule.plan(Source.PLANTER_WASTE, Set.of(Face.DOWN), ALL, 4, NO_DRAW));
	}
}
