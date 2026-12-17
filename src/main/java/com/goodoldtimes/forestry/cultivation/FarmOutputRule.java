package com.goodoldtimes.forestry.cultivation;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;

/**
 * Where a planter or a harvester sends a stack, with no game class. An item pipe on any face rules
 * out the inventories, even when the stack may use none of the pipes there.
 */
public final class FarmOutputRule {
	private static final Set<Face> SIDES = EnumSet.of(Face.NORTH, Face.SOUTH, Face.WEST, Face.EAST);
	private static final Set<Face> ENDS = EnumSet.of(Face.DOWN, Face.UP);
	private static final List<Face> INVENTORY_ORDER = List.of(Face.WEST, Face.EAST, Face.NORTH, Face.SOUTH);

	/** The faces of the machine. */
	public enum Face {
		DOWN,
		UP,
		NORTH,
		SOUTH,
		WEST,
		EAST
	}

	/** What is being sent, which decides the pipes it may use. */
	public enum Source {
		/** What a planter dug up: the four sides. */
		PLANTER_WASTE,
		/** Saplings, fruit and resin of a side sensitive harvester: top and bottom. */
		HARVESTER_SIDED_WINDFALL,
		/** What a side sensitive harvester cut: the four sides. */
		HARVESTER_SIDED_PRODUCT,
		/** Anything of the other harvesters: every face. */
		HARVESTER_ANY
	}

	/** What to do with one stack. */
	public sealed interface Plan {
		/**
		 * One unit into the pipe of each face, in this order. No face = the stack stays. A pipe that
		 * refuses its unit ends the turn of the stack.
		 */
		record ToPipes(List<Face> units) implements Plan {
		}

		/**
		 * The whole stack offered to the inventory of the first face, what is left of it to the next.
		 * No face = the stack stays.
		 */
		record ToInventories(List<Face> inOrder) implements Plan {
		}
	}

	private FarmOutputRule() {
	}

	/** The pipes this source may use, among those around the machine, in the order of {@link Face}. */
	public static List<Face> pipesFor(Source source, Set<Face> pipes) {
		List<Face> allowed = new ArrayList<>();
		for (Face face : Face.values()) {
			if (pipes.contains(face) && allows(source, face)) {
				allowed.add(face);
			}
		}
		return List.copyOf(allowed);
	}

	private static boolean allows(Source source, Face face) {
		return switch (source) {
			case PLANTER_WASTE, HARVESTER_SIDED_PRODUCT -> SIDES.contains(face);
			case HARVESTER_SIDED_WINDFALL -> ENDS.contains(face);
			case HARVESTER_ANY -> true;
		};
	}

	/** The faces whose inventories are tried, in order: never the top nor the bottom. */
	public static List<Face> inventoryOrder() {
		return INVENTORY_ORDER;
	}

	/**
	 * Where one stack goes.
	 *
	 * @param pipes the faces, of all six, with an item pipe
	 * @param inventories the faces with an inventory that may be used; a neighbour that receives MJ is
	 *     left out by the caller
	 * @param count units in the stack
	 * @param chance answers a draw in {@code [0, bound)}; asked once per unit that goes to a pipe
	 */
	public static Plan plan(Source source, Set<Face> pipes, Set<Face> inventories, int count, IntUnaryOperator chance) {
		if (pipes.isEmpty()) {
			return new Plan.ToInventories(INVENTORY_ORDER.stream().filter(inventories::contains).toList());
		}
		List<Face> allowed = pipesFor(source, pipes);
		List<Face> units = new ArrayList<>();
		if (!allowed.isEmpty()) {
			for (int i = 0; i < count; i++) {
				units.add(allowed.get(chance.applyAsInt(allowed.size())));
			}
		}
		return new Plan.ToPipes(List.copyOf(units));
	}
}
