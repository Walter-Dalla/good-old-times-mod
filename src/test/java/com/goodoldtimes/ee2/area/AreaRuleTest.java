package com.goodoldtimes.ee2.area;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.area.AreaAction.Gate;
import com.goodoldtimes.ee2.area.AreaAction.Kind;
import com.goodoldtimes.ee2.area.AreaAction.Target;
import com.goodoldtimes.ee2.area.AreaRule.Outcome;
import com.goodoldtimes.ee2.area.AreaRule.Tool;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.area.Shape.Look;

/** The fuel of the area actions. The walks and the fuel of whole uses are compared with the original's by the oracle case ee2-area. */
class AreaRuleTest {
	private static final Cell ORIGIN = new Cell(0, 0, 0);
	private static final int COAL = 16;
	private static final int CHARCOAL = 4;

	private static final Block AIR = new Block("minecraft:air", 0.0F);
	private static final Block LOG = new Block("minecraft:oak_log", 2.0F, Kind.LOG);
	private static final Block LEAVES = new Block("minecraft:oak_leaves", 0.2F, Kind.LEAVES, Kind.SHEARED);
	private static final Block STONE = new Block("minecraft:stone", 1.5F, Kind.PICKAXE);
	private static final Block DIRT = new Block("minecraft:dirt", 0.5F, Kind.SHOVEL);
	private static final Block GRAVEL = new Block("minecraft:gravel", 0.6F, Kind.SHOVEL);
	private static final Block IRON = new Block("minecraft:iron_ore", 3.0F, Kind.ORE, Kind.PICKAXE);
	private static final Block COAL_ORE = new Block("minecraft:coal_ore", 3.0F, Kind.ORE, Kind.PICKAXE);

	private record Block(String block, float hardness, Set<Kind> kinds, boolean cube, boolean blockEntity, boolean flowingLava, boolean locked)
			implements Target {
		Block(String block, float hardness, Kind... kinds) {
			this(block, hardness, kinds.length == 0 ? Set.of() : EnumSet.copyOf(Arrays.asList(kinds)), true, false, false, false);
		}

		Block notACube() {
			return new Block(block, hardness, kinds, false, blockEntity, flowingLava, locked);
		}

		Block withEntity() {
			return new Block(block, hardness, kinds, cube, true, flowingLava, locked);
		}

		Block lock() {
			return new Block(block, hardness, kinds, cube, blockEntity, flowingLava, true);
		}

		@Override
		public boolean is(Kind kind) {
			return kinds.contains(kind);
		}

		@Override
		public boolean air() {
			return this.equals(AIR);
		}
	}

	private static final class World implements AreaRule.Site {
		private final Map<Cell, Block> blocks = new HashMap<>();

		World fill(Shape shape, Block block) {
			shape.walk((cell, start) -> blocks.put(cell, block) == null);
			return this;
		}

		World put(int x, int y, int z, Block block) {
			blocks.put(new Cell(x, y, z), block);
			return this;
		}

		@Override
		public Target read(Cell cell) {
			return blocks.getOrDefault(cell, AIR);
		}

		@Override
		public boolean act(Cell cell) {
			return blocks.remove(cell) != null;
		}
	}

	/** Reagents of one kind, and how many were bought. */
	private static final class Fuel implements IntSupplier {
		private final int units;
		private int left;
		private int bought;

		Fuel(int units, int left) {
			this.units = units;
			this.left = left;
		}

		@Override
		public int getAsInt() {
			if (left == 0) {
				return 0;
			}
			left--;
			bought++;
			return units;
		}
	}

	private static final IntSupplier NOTHING = () -> 0;

	@Test
	void leavesAskForFuelAndLogsSpendIt() {
		World world = new World().fill(Shape.axe(ORIGIN, 1), LEAVES).put(0, 0, 0, LOG).put(0, 1, 0, LOG);
		Outcome outcome = AreaRule.run(AreaRule.axe(ORIGIN, 1), world, 0, new Fuel(COAL, 1));
		assertEquals(54, outcome.steps().size());
		assertEquals(COAL - 2, outcome.balance());
		assertEquals(List.of(0), outcome.purchases());

		World same = new World().fill(Shape.axe(ORIGIN, 1), LEAVES);
		assertTrue(AreaRule.run(AreaRule.axe(ORIGIN, 1), same, 0, NOTHING).steps().isEmpty());
	}

	@Test
	void theShovelsSquareNeedsAUnitAndKeepsIt() {
		World world = new World().fill(Shape.plane(ORIGIN, Face.UP, 2), DIRT);
		Outcome outcome = AreaRule.run(AreaRule.plane(Tool.SHOVEL, ORIGIN, Face.UP, 2), world, 1, NOTHING);
		assertEquals(25, outcome.steps().size());
		assertEquals(1, outcome.balance());
	}

	@Test
	void aCatalystBuysBeforeItLooks() {
		Outcome air = AreaRule.run(AreaRule.catalyst(ORIGIN, Face.UP, 7), new World(), 0, new Fuel(COAL, 2));
		assertTrue(air.steps().isEmpty());
		assertEquals(List.of(0), air.purchases());
		assertEquals(COAL, air.balance());

		// Sixteen blocks, then air: the cell after the last block buys again.
		World world = new World();
		AreaRule.catalyst(ORIGIN, Face.UP, 1).visits().walk((cell, start) -> world.blocks.size() < COAL && world.blocks.put(cell, STONE) == null);
		Outcome ending = AreaRule.run(AreaRule.catalyst(ORIGIN, Face.UP, 1), world, 0, new Fuel(COAL, 2));
		assertEquals(COAL, ending.steps().size());
		assertEquals(List.of(0, COAL), ending.purchases());
		assertEquals(COAL, ending.balance());
	}

	@Test
	void theOthersBuyOnlyForABlockTheyTake() {
		Fuel fuel = new Fuel(COAL, 5);
		World world = new World().fill(Shape.hammer(ORIGIN, Face.UP, 1), DIRT).put(0, -1, 0, STONE);
		Outcome outcome = AreaRule.run(AreaRule.hammer(Tool.HAMMER, ORIGIN, Face.UP, 1), world, 0, fuel);
		assertEquals(1, outcome.steps().size());
		assertEquals(1, fuel.bought);
		assertEquals(COAL - 1, outcome.balance());
	}

	@Test
	void aDebtIsPaidOnePurchasePerBlockAndTheWalkGoesOn() {
		World world = new World().fill(Shape.shears(ORIGIN, 2), LEAVES);
		Fuel coal = new Fuel(COAL, 64);
		Outcome outcome = AreaRule.run(AreaRule.shears(ORIGIN, 2), world, -729, coal);
		assertEquals(64, coal.bought);
		assertEquals(295, outcome.steps().size());
		assertEquals(0, outcome.balance());
		// The first 45 purchases still leave a debt, so their leaves stay; the 46th ends it.
		assertEquals(IntStream.range(0, 46).boxed().toList(), outcome.purchases().subList(0, 46));
		assertEquals(COAL * 46 - 729 - 1, outcome.steps().getFirst().balance());
	}

	@Test
	void anUnpaidCellDoesNotEndTheWalk() {
		World world = new World().fill(Shape.shears(ORIGIN, 1), LEAVES);
		Outcome outcome = AreaRule.run(AreaRule.shears(ORIGIN, 1), world, -5, new Fuel(CHARCOAL, 3));
		assertEquals(12 - 5, outcome.steps().size());
		assertEquals(List.of(0, 1, 4), outcome.purchases());
	}

	@Test
	void theShearsClickOnlyMakesDebt() {
		Fuel fuel = new Fuel(COAL, 64);
		World world = new World().fill(Shape.shears(ORIGIN, 2), LEAVES);
		assertTrue(AreaRule.run(AreaRule.shearsClick(ORIGIN, 2), world, 1, fuel).steps().isEmpty());
		assertEquals(-729, AreaRule.run(AreaRule.shearsClick(ORIGIN, 2), world, 0, fuel).balance());
		assertEquals(0, fuel.bought);
	}

	@Test
	void aDebtPastSixteenBitsBecomesFuel() {
		World world = new World().fill(Shape.shears(ORIGIN, 1), LEAVES);
		Outcome outcome = AreaRule.run(AreaRule.shearsClick(ORIGIN, 1), world, -32767, NOTHING);
		assertEquals(2, outcome.steps().size());
		assertEquals(-32768, outcome.steps().getFirst().balance());
		assertEquals(32767, outcome.balance());
	}

	@Test
	void aVeinLinksOnlyTheBlockItBeganAt() {
		World world = new World().put(0, 0, 0, IRON).put(1, 1, 1, IRON).put(1, 0, 0, COAL_ORE).put(2, 0, 0, IRON).put(5, 0, 0, IRON);
		assertEquals(List.of(ORIGIN, new Cell(1, 1, 1), new Cell(2, 0, 0)), cells(AreaRule.run(AreaRule.oreVein(ORIGIN), world, 0, NOTHING)));
		assertEquals(Set.of(new Cell(1, 0, 0), new Cell(5, 0, 0)), world.blocks.keySet());
	}

	@Test
	void aVeinBeginsOnlyAtItsKind() {
		World world = new World().put(0, 0, 0, STONE).put(1, 0, 0, STONE);
		assertTrue(AreaRule.run(AreaRule.oreVein(ORIGIN), world, 0, NOTHING).steps().isEmpty());
		assertTrue(AreaRule.run(AreaRule.gravelVein(ORIGIN), world, 9, NOTHING).steps().isEmpty());
	}

	@Test
	void thePickaxeInTheAirTakesEveryVeinNear() {
		World world = new World().put(-2, -2, -2, IRON).put(-3, -2, -2, IRON).put(2, 2, 2, COAL_ORE).put(0, 3, 0, COAL_ORE);
		assertEquals(3, AreaRule.run(AreaRule.oreVeins(ORIGIN), world, 0, NOTHING).steps().size());
		assertEquals(Set.of(new Cell(0, 3, 0)), world.blocks.keySet());
	}

	@Test
	void gravelIsPaidByTheBlock() {
		World world = new World().fill(Shape.cube(ORIGIN, 2), GRAVEL);
		Outcome outcome = AreaRule.run(AreaRule.gravelVein(ORIGIN), world, 0, new Fuel(COAL, 1));
		assertEquals(COAL, outcome.steps().size());
		assertEquals(0, outcome.balance());
	}

	@Test
	void aLockedBlockIsNeitherBoughtForNorTaken() {
		World world = new World().fill(Shape.hammer(ORIGIN, Face.UP, 1), STONE.lock());
		Fuel fuel = new Fuel(COAL, 5);
		assertTrue(AreaRule.run(AreaRule.hammer(Tool.HAMMER, ORIGIN, Face.UP, 1), world, 0, fuel).steps().isEmpty());
		assertEquals(0, fuel.bought);
		Outcome catalyst = AreaRule.run(AreaRule.catalyst(ORIGIN, Face.UP, 0), world, 0, fuel);
		assertTrue(catalyst.steps().isEmpty());
		assertEquals(COAL, catalyst.balance());
		assertEquals(1, fuel.bought);
	}

	/** A block that comes back after being taken would make a vein go round for ever. */
	@Test
	void aBlockThatStaysCostsNothingAndEndsTheVein() {
		AreaRule.Site stuck = new AreaRule.Site() {
			@Override
			public Target read(Cell cell) {
				return GRAVEL;
			}

			@Override
			public boolean act(Cell cell) {
				return false;
			}
		};
		Outcome outcome = AreaRule.run(AreaRule.gravelVein(ORIGIN), stuck, 3, NOTHING);
		assertTrue(outcome.steps().isEmpty());
		assertEquals(3, outcome.balance());
	}

	@Test
	void whatEachToolRefuses() {
		for (Tool tool : Tool.values()) {
			assertFalse(tool.takes(STONE.withEntity()) || tool.takes(DIRT.withEntity()), tool + " takes a block entity");
			assertFalse(tool.takes(new Block("minecraft:bedrock", -1.0F, Kind.PICKAXE, Kind.SHOVEL)), tool + " takes bedrock");
			assertFalse(tool.takes(LOG), tool + " takes a log");
		}
		assertTrue(Tool.PICKAXE.takes(STONE) && Tool.HAMMER.takes(STONE) && Tool.MORNING_STAR.takes(STONE));
		assertFalse(Tool.PICKAXE.takes(STONE.notACube()) || Tool.HAMMER.takes(STONE.notACube()));
		assertTrue(Tool.MORNING_STAR.takes(STONE.notACube()) && Tool.SHOVEL.takes(DIRT.notACube()) && Tool.MORNING_STAR.takes(DIRT));
		assertFalse(Tool.PICKAXE.takes(DIRT) || Tool.HAMMER.takes(DIRT) || Tool.SHOVEL.takes(STONE));
	}

	@Test
	void aCatalystTakesUpToHardnessTenContainersAndFlowingLava() {
		Block lava = new Block("minecraft:lava", 100.0F);
		Block flowing = new Block("minecraft:lava", 100.0F, Set.of(), false, false, true, false);
		assertEquals(1, taken(flowing));
		assertEquals(0, taken(lava));
		assertEquals(1, taken(STONE.withEntity()));
		assertEquals(1, taken(new Block("a", 0.0F)));
		assertEquals(1, taken(new Block("b", 10.0F)));
		assertEquals(0, taken(new Block("c", 10.5F)));
		assertEquals(0, taken(new Block("d", -1.0F)));
	}

	private static int taken(Block block) {
		return AreaRule.run(AreaRule.catalyst(ORIGIN, Look.EAST, 0), new World().put(1, 0, 0, block), 5, NOTHING).steps().size();
	}

	@Test
	void theEffectBeforeRunsAtEveryCellEvenWithoutFuel() {
		List<Cell> seen = new ArrayList<>();
		AreaAction action = new AreaAction(Shape.cube(ORIGIN, 1), (target, start) -> true, Gate.FUEL, target -> 1, true, seen::add);
		AreaRule.run(action, new World(), 0, NOTHING);
		assertEquals(27, seen.size());
	}

	private static List<Cell> cells(Outcome outcome) {
		return outcome.steps().stream().map(AreaRule.Step::cell).toList();
	}
}
