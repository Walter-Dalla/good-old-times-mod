package com.goodoldtimes.ee2.area;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;
import com.goodoldtimes.ee2.area.Shape.Look;

/** The walks of the power items, against the original's loops run beside them. */
class ShapeTest {
	private static final Cell ORIGIN = new Cell(0, 0, 0);

	/**
	 * The shape with its numbers (charge first; faces and looks by the original's codes), then how many cells it has,
	 * the hash of all of them in order, written "x y z, x y z", and the first ones. Printed by the original's loops.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			hammer 1 0 | 27 | 551791663 | -1 0 -1, -1 0 0, -1 0 1
			hammer 1 1 | 27 | 2093188223 | -1 -2 -1, -1 -2 0, -1 -2 1
			hammer 1 2 | 27 | 728786239 | -1 -1 0, -1 -1 1, -1 -1 2
			hammer 1 3 | 27 | -1726338111 | -1 -1 -2, -1 -1 -1, -1 -1 0
			hammer 1 4 | 27 | -1694624209 | 0 -1 -1, 0 -1 0, 0 -1 1
			hammer 1 5 | 27 | -1130482051 | -2 -1 -1, -2 -1 0, -2 -1 1
			hammer 4 1 | 729 | -893904020 | -4 -8 -4, -4 -8 -3, -4 -8 -2
			axe 1 | 54 | -1549326571 | -1 3 -1, -1 3 0, -1 3 1
			axe 4 | 2700 | -1187581598 | -7 9 -7, -7 9 -6, -7 9 -5
			plane 1 0 | 9 | -678637838 | -1 0 -1, -1 0 0, -1 0 1
			plane 1 1 | 9 | -678637838 | -1 0 -1, -1 0 0, -1 0 1
			plane 1 2 | 9 | 1979794744 | -1 0 0, -1 0 1, -1 0 2
			plane 1 3 | 9 | -1430210490 | -1 0 -2, -1 0 -1, -1 0 0
			plane 1 4 | 9 | -219715532 | 0 0 -1, 0 0 0, 0 0 1
			plane 1 5 | 9 | 883032548 | -2 0 -1, -2 0 0, -2 0 1
			click 0 0 | 9 | -678637838 | -1 0 -1, -1 0 0, -1 0 1
			click 7 0 | 576 | 1267904822 | -1 0 -1, -1 0 0, -1 0 1
			click 0 1 | 9 | -678637838 | -1 0 -1, -1 0 0, -1 0 1
			click 7 1 | 576 | -819778293 | -1 0 -1, -1 0 0, -1 0 1
			click 0 2 | 9 | -363620974 | -1 -1 0, -1 0 0, -1 1 0
			click 7 2 | 576 | 948831146 | -1 -1 0, -1 0 0, -1 1 0
			click 0 3 | 9 | -363620974 | -1 -1 0, -1 0 0, -1 1 0
			click 7 3 | 576 | -1031652797 | -1 -1 0, -1 0 0, -1 1 0
			click 0 4 | 9 | -1229376366 | 0 -1 -1, 0 0 -1, 0 1 -1
			click 7 4 | 576 | -1696493606 | 0 -1 -1, 0 0 -1, 0 1 -1
			click 0 5 | 9 | -1229376366 | 0 -1 -1, 0 0 -1, 0 1 -1
			click 7 5 | 576 | 1897883407 | 0 -1 -1, 0 0 -1, 0 1 -1
			air 0 0 | 9 | -796243805 | -1 -2 -1, -1 -2 0, -1 -2 1
			air 3 0 | 144 | 1248472100 | -1 -2 -1, -1 -2 0, -1 -2 1
			air 0 1 | 9 | 1251964720 | -1 2 -1, -1 2 0, -1 2 1
			air 3 1 | 144 | -84350124 | -1 2 -1, -1 2 0, -1 2 1
			air 0 2 | 9 | -320382569 | -1 -1 1, -1 0 1, -1 1 1
			air 3 2 | 144 | 1896835191 | -1 -1 1, -1 0 1, -1 1 1
			air 0 3 | 9 | -1951575578 | -1 -1 -1, -1 0 -1, -1 1 -1
			air 3 3 | 144 | -1585102841 | -1 -1 -1, -1 0 -1, -1 1 -1
			air 0 4 | 9 | 1172635170 | -1 -1 -1, -1 0 -1, -1 1 -1
			air 3 4 | 144 | 303213347 | -1 -1 -1, -1 0 -1, -1 1 -1
			air 0 5 | 9 | 2118716111 | 1 -1 -1, 1 0 -1, 1 1 -1
			air 3 5 | 144 | 741522795 | 1 -1 -1, 1 0 -1, 1 1 -1
			around 0 | 8 | 1413908476 | -1 0 -1, -1 0 0, -1 0 1
			deep 0 | 2 | 624278397 | 0 -1 0, 0 -2 0
			around 1 | 8 | 1413908476 | -1 0 -1, -1 0 0, -1 0 1
			deep 1 | 2 | 597377453 | 0 1 0, 0 2 0
			around 2 | 8 | -1257717092 | -1 -1 0, -1 0 0, -1 1 0
			deep 2 | 2 | -1758267923 | 0 0 1, 0 0 2
			wide 2 | 2 | 605661849 | -1 0 0, 1 0 0
			tall 2 | 2 | -256953351 | 0 -1 0, 0 1 0
			tall down 2 | 2 | 1708627289 | 0 0 -1, 0 0 1
			tall up 2 | 2 | 1708627289 | 0 0 -1, 0 0 1
			around 3 | 8 | 13104348 | 0 -1 -1, 0 -1 0, 0 -1 1
			deep 3 | 2 | 1497293181 | -1 0 0, -2 0 0
			wide 3 | 2 | 1708627289 | 0 0 -1, 0 0 1
			tall 3 | 2 | -256953351 | 0 -1 0, 0 1 0
			tall down 3 | 2 | 605661849 | -1 0 0, 1 0 0
			tall up 3 | 2 | 605661849 | -1 0 0, 1 0 0
			around 4 | 8 | -1257717092 | -1 -1 0, -1 0 0, -1 1 0
			deep 4 | 2 | 1427838333 | 0 0 -1, 0 0 -2
			wide 4 | 2 | 605661849 | -1 0 0, 1 0 0
			tall 4 | 2 | -256953351 | 0 -1 0, 0 1 0
			tall down 4 | 2 | 1708627289 | 0 0 -1, 0 0 1
			tall up 4 | 2 | 1708627289 | 0 0 -1, 0 0 1
			around 5 | 8 | 13104348 | 0 -1 -1, 0 -1 0, 0 -1 1
			deep 5 | 2 | 924818797 | 1 0 0, 2 0 0
			wide 5 | 2 | 1708627289 | 0 0 -1, 0 0 1
			tall 5 | 2 | -256953351 | 0 -1 0, 0 1 0
			tall down 5 | 2 | 605661849 | -1 0 0, 1 0 0
			tall up 5 | 2 | 605661849 | -1 0 0, 1 0 0
			rod 0 3 | 45 | 931951810 | -1 -1 -1, -1 -1 0, -1 -1 1
			rod 0 16 | 162 | -715939629 | -1 -1 -1, -1 -1 0, -1 -1 1
			rod 0 64 | 594 | -967171204 | -1 -1 -1, -1 -1 0, -1 -1 1
			rod 1 3 | 45 | -1709265582 | -1 -3 -1, -1 -3 0, -1 -3 1
			rod 1 16 | 162 | -402336798 | -1 -16 -1, -1 -16 0, -1 -16 1
			rod 1 64 | 594 | 596863507 | -1 -64 -1, -1 -64 0, -1 -64 1
			rod 2 3 | 45 | -9506652 | -1 -1 -1, -1 -1 0, -1 -1 1
			rod 2 16 | 162 | 1665976579 | -1 -1 -1, -1 -1 0, -1 -1 1
			rod 2 64 | 594 | -1459169292 | -1 -1 -1, -1 -1 0, -1 -1 1
			rod 3 3 | 45 | -1935604462 | -1 -1 -3, -1 -1 -2, -1 -1 -1
			rod 3 16 | 162 | -277632276 | -1 -1 -16, -1 -1 -15, -1 -1 -14
			rod 3 64 | 594 | -827399635 | -1 -1 -64, -1 -1 -63, -1 -1 -62
			rod 4 3 | 45 | 2040930272 | -1 -1 -1, -1 -1 0, -1 -1 1
			rod 4 16 | 162 | 2062157055 | -1 -1 -1, -1 -1 0, -1 -1 1
			rod 4 64 | 594 | 974648232 | -1 -1 -1, -1 -1 0, -1 -1 1
			rod 5 3 | 45 | -1094014630 | -3 -1 -1, -3 -1 0, -3 -1 1
			rod 5 16 | 162 | -2129044640 | -16 -1 -1, -16 -1 0, -16 -1 1
			rod 5 64 | 594 | 1989715933 | -64 -1 -1, -64 -1 0, -64 -1 1
			zero 0 | 36 | 1414556668 | -1 -2 -1, 0 -2 -1, 1 -2 -1
			zero 4 | 484 | 1779760908 | -5 -2 -5, -4 -2 -5, -3 -2 -5
			hoe 1 | 25 | 645226572 | -2 0 -2, -2 0 -1, -2 0 0
			hoe 4 | 1225 | -595888862 | -17 0 -17, -17 0 -16, -17 0 -15
			grid 5 1 | 121 | -1532901170 | -5 0 -5, -5 0 -4, -5 0 -3
			grid 5 5 | 9 | 91533450 | -5 0 -5, -5 0 0, -5 0 5
			grid 8 4 | 25 | 352375656 | -8 0 -8, -8 0 -4, -8 0 0
			wall 0 0 | 9 | -678637838 | -1 0 -1, -1 0 0, -1 0 1
			wall 0 1 | 9 | -678637838 | -1 0 -1, -1 0 0, -1 0 1
			wall 0 2 | 9 | -1430210490 | -1 0 -2, -1 0 -1, -1 0 0
			wall 0 3 | 9 | 1979794744 | -1 0 0, -1 0 1, -1 0 2
			wall 0 4 | 9 | 883032548 | -2 0 -1, -2 0 0, -2 0 1
			wall 0 5 | 9 | -219715532 | 0 0 -1, 0 0 0, 0 0 1
			wall 1 0 | 9 | -678637838 | -1 0 -1, -1 0 0, -1 0 1
			wall 1 1 | 9 | -678637838 | -1 0 -1, -1 0 0, -1 0 1
			wall 1 2 | 9 | -1430210490 | -1 0 -2, -1 0 -1, -1 0 0
			wall 1 3 | 9 | 1979794744 | -1 0 0, -1 0 1, -1 0 2
			wall 1 4 | 9 | 883032548 | -2 0 -1, -2 0 0, -2 0 1
			wall 1 5 | 9 | -219715532 | 0 0 -1, 0 0 0, 0 0 1
			wall 2 0 | 9 | -909492090 | -1 -2 0, -1 -1 0, -1 0 0
			wall 2 1 | 9 | -1922541448 | -1 0 0, -1 1 0, -1 2 0
			wall 2 2 | 9 | -363620974 | -1 -1 0, -1 0 0, -1 1 0
			wall 2 3 | 9 | -363620974 | -1 -1 0, -1 0 0, -1 1 0
			wall 2 4 | 9 | 2038737604 | -2 -1 0, -2 0 0, -2 1 0
			wall 2 5 | 9 | -602409260 | 0 -1 0, 0 0 0, 0 1 0
			wall 3 0 | 9 | 1370112420 | 0 -2 -1, 0 -2 0, 0 -2 1
			wall 3 1 | 9 | 1803772788 | 0 0 -1, 0 0 0, 0 0 1
			wall 3 2 | 9 | 91250662 | 0 -1 -2, 0 -1 -1, 0 -1 0
			wall 3 3 | 9 | -2123971048 | 0 -1 0, 0 -1 1, 0 -1 2
			wall 3 4 | 9 | 988046738 | 0 -1 -1, 0 -1 0, 0 -1 1
			wall 3 5 | 9 | 988046738 | 0 -1 -1, 0 -1 0, 0 -1 1
			wall 4 0 | 9 | -909492090 | -1 -2 0, -1 -1 0, -1 0 0
			wall 4 1 | 9 | -1922541448 | -1 0 0, -1 1 0, -1 2 0
			wall 4 2 | 9 | -363620974 | -1 -1 0, -1 0 0, -1 1 0
			wall 4 3 | 9 | -363620974 | -1 -1 0, -1 0 0, -1 1 0
			wall 4 4 | 9 | 2038737604 | -2 -1 0, -2 0 0, -2 1 0
			wall 4 5 | 9 | -602409260 | 0 -1 0, 0 0 0, 0 1 0
			wall 5 0 | 9 | 1370112420 | 0 -2 -1, 0 -2 0, 0 -2 1
			wall 5 1 | 9 | 1803772788 | 0 0 -1, 0 0 0, 0 0 1
			wall 5 2 | 9 | 91250662 | 0 -1 -2, 0 -1 -1, 0 -1 0
			wall 5 3 | 9 | -2123971048 | 0 -1 0, 0 -1 1, 0 -1 2
			wall 5 4 | 9 | 988046738 | 0 -1 -1, 0 -1 0, 0 -1 1
			wall 5 5 | 9 | 988046738 | 0 -1 -1, 0 -1 0, 0 -1 1
			pillar 0 | 27 | 1618478833 | -1 0 -1, -1 1 -1, -1 2 -1
			pillar 1 | 27 | -987268603 | -1 0 -1, -1 -1 -1, -1 -2 -1
			pillar 2 | 27 | 728786239 | -1 -1 0, -1 -1 1, -1 -1 2
			pillar 3 | 27 | -343014077 | -1 -1 0, -1 -1 -1, -1 -1 -2
			pillar 4 | 27 | -612800665 | 0 -1 -1, 1 -1 -1, 2 -1 -1
			pillar 5 | 27 | 521247875 | 0 -1 -1, -1 -1 -1, -2 -1 -1
			pillar 3 2 | 81 | -1741112210 | -1 -1 0, -1 -1 -1, -1 -1 -2
			""")
	void theWalkIsTheOriginals(String shape, int count, int hash, String first) {
		String cells = text(walk(shape(shape.split(" "))));
		assertEquals(first, cells.substring(0, Math.min(first.length(), cells.length())));
		assertEquals(count, cells.split(", ").length);
		assertEquals(hash, cells.hashCode());
	}

	private static Shape shape(String[] words) {
		int[] numbers = Arrays.stream(words).filter(word -> word.matches("\\d+")).mapToInt(Integer::parseInt).toArray();
		int last = numbers[numbers.length - 1];
		return switch (words[0]) {
			case "hammer" -> Shape.hammer(ORIGIN, Face.values()[last], numbers[0]);
			case "axe" -> Shape.axe(ORIGIN, last);
			case "plane" -> Shape.plane(ORIGIN, Face.values()[last], numbers[0]);
			case "click" -> Shape.tunnel(ORIGIN, Face.values()[last], numbers[0]);
			case "air" -> Shape.tunnel(ORIGIN, Look.values()[last], numbers[0]);
			case "around" -> Shape.around(ORIGIN, Look.values()[last]);
			case "deep" -> Shape.deep(ORIGIN, Look.values()[last]);
			case "wide" -> Shape.wide(ORIGIN, Look.values()[last]);
			case "tall" -> Shape.tall(ORIGIN, switch (words[1]) {
				case "down" -> Look.DOWN;
				case "up" -> Look.UP;
				default -> Look.values()[last];
			}, Look.values()[last]);
			case "rod" -> Shape.rod(ORIGIN, Face.values()[numbers[0]], last);
			case "zero" -> Shape.zero(ORIGIN, last);
			case "hoe" -> Shape.hoe(ORIGIN, last);
			case "grid" -> Shape.planting(ORIGIN, numbers[0], last);
			case "wall" -> Shape.wall(ORIGIN, Face.values()[last], Look.values()[numbers[0]], 1);
			case "pillar" -> Shape.pillar(ORIGIN, Face.values()[numbers[0]], numbers.length == 1 ? 0 : last);
			default -> throw new IllegalArgumentException(words[0]);
		};
	}

	@Test
	void aShapeStartsFromItsOrigin() {
		Cell origin = new Cell(100, -7, -30);
		assertEquals("99 -9 -31", text(walk(Shape.hammer(origin, Face.UP, 1))).split(", ")[0]);
		assertEquals("99 -9 -31", text(walk(Shape.tunnel(origin, Look.DOWN, 0))).split(", ")[0]);
		assertEquals("99 -7 -31", text(walk(Shape.planting(origin, 1, 1))).split(", ")[0]);
		assertEquals(5 * 5 * 5, walk(Shape.shears(origin, 0)).size());
	}

	@Test
	void theLookIsVerticalFromFiftyFiveDegrees() {
		assertEquals(Look.UP, Look.of(-55.0F, 0));
		assertEquals(Look.SOUTH, Look.of(-54.9F, 0));
		assertEquals(Look.SOUTH, Look.of(54.9F, 0));
		assertEquals(Look.DOWN, Look.of(55.0F, 0));
	}

	@ParameterizedTest
	@CsvSource({"0, SOUTH", "44.9, SOUTH", "45, WEST", "90, WEST", "135, NORTH", "180, NORTH", "225, EAST", "270, EAST", "314.9, EAST",
			"315, SOUTH", "-45, SOUTH", "-45.1, EAST", "-90, EAST", "-180, NORTH", "720, SOUTH"})
	void theHeadingIsTheNearestQuarter(float yaw, Look heading) {
		assertEquals(heading, Look.heading(yaw));
		assertEquals(heading, Look.of(0, yaw));
	}

	@Test
	void theHeadIsAPlainFloorAlsoBelowZero() {
		assertEquals(new Cell(3, 65, -4), Cell.head(3.9, 64.0, -3.1));
		assertEquals(new Cell(-1, -40, 0), Cell.head(-0.1, -41.0, 0.5));
	}

	@Test
	void anAmuletPoursALineAlongTheLookOrASquareBelow() {
		assertEquals("0 0 0, -1 0 0, -2 0 0, -3 0 0, -4 0 0", text(walk(Shape.amulet(ORIGIN, Look.WEST, 4))));
		assertEquals("0 0 0, 0 1 0", text(walk(Shape.amulet(ORIGIN, Look.UP, 1))));
		for (int charge = 0; charge <= 4; charge++) {
			assertEquals("-1 0 -1, -1 0 0, -1 0 1, 0 0 -1, 0 0 0, 0 0 1, 1 0 -1, 1 0 0, 1 0 1", text(walk(Shape.amulet(ORIGIN, Look.DOWN, charge))));
		}
	}

	@Test
	void anAmuletEndsAtTheFirstRefusal() {
		List<Cell> seen = new ArrayList<>();
		Shape.amulet(ORIGIN, Look.UP, 4).walk((cell, start) -> {
			seen.add(cell);
			return cell.y() < 2;
		});
		assertEquals("0 0 0, 0 1 0, 0 2 0", text(seen));
	}

	@Test
	void aRefusalEndsOnlyItsColumnOfAPillar() {
		List<Cell> seen = new ArrayList<>();
		Shape.pillar(ORIGIN, Face.UP, 0).walk((cell, start) -> {
			seen.add(cell);
			assertEquals(start.x(), cell.x());
			assertEquals(start.z(), cell.z());
			return cell.x() != 0;
		});
		assertEquals(6 * 3 + 3, seen.size());
	}

	@Test
	void anotherShapeGoesOnAfterARefusal() {
		List<Cell> seen = new ArrayList<>();
		Shape.cube(ORIGIN, 1).walk((cell, start) -> !seen.add(cell));
		assertEquals(27, seen.size());
	}

	/** The walk by a stack against the plain recursion, which overflows on a long vein. */
	@Test
	void aVeinIsTheDepthFirstRecursion() {
		Random random = new Random(26);
		for (int n = 0; n < 400; n++) {
			Set<Cell> world = new HashSet<>();
			int size = 2 + random.nextInt(4);
			double share = 0.1 + 0.8 * random.nextDouble();
			Shape.cube(ORIGIN, size).walk((cell, start) -> random.nextDouble() < share && world.add(cell));
			// Some cells cannot be paid for: they stay, are offered again, and lead nowhere.
			int budget = random.nextInt(world.size() + 1);
			world.add(ORIGIN);

			List<Cell> recursive = new ArrayList<>();
			recurse(new HashSet<>(world), ORIGIN, recursive, budget);
			List<Cell> stacked = new ArrayList<>();
			Set<Cell> left = new HashSet<>(world);
			Shape.vein(ORIGIN).walk((cell, start) -> left.contains(cell) && stacked.size() < budget && left.remove(cell) && stacked.add(cell));
			assertEquals(text(recursive), text(stacked));
		}
	}

	private static void recurse(Set<Cell> world, Cell cell, List<Cell> taken, int budget) {
		if (taken.size() == budget) {
			return;
		}
		world.remove(cell);
		taken.add(cell);
		for (int x = -1; x <= 1; x++) {
			for (int y = -1; y <= 1; y++) {
				for (int z = -1; z <= 1; z++) {
					if (world.contains(cell.offset(x, y, z))) {
						recurse(world, cell.offset(x, y, z), taken, budget);
					}
				}
			}
		}
	}

	@Test
	void aLongVeinDoesNotOverflow() {
		Set<Cell> left = new HashSet<>();
		for (int x = 0; x < 200_000; x++) {
			left.add(new Cell(x, 0, 0));
		}
		Shape.vein(ORIGIN).walk((cell, start) -> left.remove(cell));
		assertTrue(left.isEmpty());
	}

	/** A cell taken by an earlier vein starts none; each vein tells where it began, with the very same object. */
	@Test
	void eachStartStillStandingBeginsAVein() {
		Set<Cell> left = new HashSet<>(List.of(new Cell(-2, 0, 0), new Cell(-1, 0, 0), new Cell(2, 0, 0), new Cell(3, 0, 0)));
		List<String> taken = new ArrayList<>();
		Predicate<Cell> inBox = cell -> Math.abs(cell.x()) <= 2;
		Shape.veins(Shape.cube(ORIGIN, 2)).walk((cell, start) -> {
			assertTrue(inBox.test(start));
			if (!left.remove(cell)) {
				return false;
			}
			assertEquals(cell.equals(start), cell == start);
			return taken.add(start.x() + ">" + cell.x());
		});
		assertEquals(List.of("-2>-2", "-2>-1", "2>2", "2>3"), taken);
		assertFalse(left.contains(new Cell(3, 0, 0)));
	}

	private static List<Cell> walk(Shape shape) {
		List<Cell> cells = new ArrayList<>();
		shape.walk((cell, start) -> cells.add(cell));
		return cells;
	}

	private static String text(List<Cell> cells) {
		return cells.stream().map(cell -> cell.x() + " " + cell.y() + " " + cell.z()).collect(Collectors.joining(", "));
	}
}
