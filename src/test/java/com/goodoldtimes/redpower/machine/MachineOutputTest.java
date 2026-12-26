package com.goodoldtimes.redpower.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The order of an output's attempts; the oracle case {@code redpower-machine} compares it with the original. */
class MachineOutputTest {
	private static final int EAST = 5;
	private static final int BLUE = 12;

	/** A world where a stack is its number of items; it answers what it is told to and records what it is asked. */
	private static final class World implements MachineWorld<String, Integer> {
		final List<String> asked = new ArrayList<>();
		int tubeTakes;
		int inventoryTakes;
		boolean holdsItems;
		boolean solid;

		@Override
		public boolean isEmpty(Integer stack) {
			return stack == 0;
		}

		@Override
		public Integer nothing() {
			return 0;
		}

		@Override
		public Integer enterTube(String cell, int side, Integer stack, int colour) {
			asked.add("tube " + cell + side + " " + stack + " colour " + colour);
			return stack - Math.min(stack, tubeTakes);
		}

		@Override
		public Integer insert(String cell, int side, Integer stack) {
			asked.add("inventory " + cell + side + " " + stack);
			return stack - Math.min(stack, inventoryTakes);
		}

		@Override
		public boolean holdsItems(String cell, int side) {
			return holdsItems;
		}

		@Override
		public boolean isSolid(String cell, int side) {
			return solid;
		}

		@Override
		public void throwOut(String cell, int side, Integer stack, double speed, int pickupDelay) {
			asked.add("throw " + cell + side + " " + stack + " at " + speed + " after " + pickupDelay);
		}
	}

	private final World world = new World();

	private int send(int stack) {
		return MachineOutput.send(world, "machine", EAST, stack, BLUE);
	}

	@Test
	void aTubeWithARouteTakesTheStackWithItsColour() {
		world.tubeTakes = 64;
		world.inventoryTakes = 64;
		world.holdsItems = true;
		assertEquals(0, send(10));
		assertEquals(List.of("tube machine5 10 colour 12"), world.asked);
	}

	@Test
	void withoutARouteTheInventoryIsTriedNext() {
		world.inventoryTakes = 64;
		world.holdsItems = true;
		assertEquals(0, send(10));
		assertEquals(List.of("tube machine5 10 colour 12", "inventory machine5 10"), world.asked);
	}

	@Test
	void whatDoesNotFitIsRefusedAndStaysWithTheMachine() {
		world.inventoryTakes = 4;
		world.holdsItems = true;
		assertEquals(6, send(10));
		assertEquals(List.of("tube machine5 10 colour 12", "inventory machine5 10"), world.asked);
	}

	@Test
	void whatATubeLeavesGoesOnToTheInventory() {
		world.tubeTakes = 3;
		world.inventoryTakes = 4;
		world.holdsItems = true;
		assertEquals(3, send(10));
		assertEquals("inventory machine5 7", world.asked.getLast());
	}

	@Test
	void aSolidFaceRefuses() {
		world.solid = true;
		assertEquals(10, send(10));
		assertEquals("inventory machine5 10", world.asked.getLast());
	}

	@Test
	void intoTheOpenItIsThrown() {
		assertEquals(0, send(10));
		assertEquals("throw machine5 10 at 0.3 after 10", world.asked.getLast());
	}

	@Test
	void anEmptyStackIsSentWithoutAsking() {
		world.solid = true;
		assertEquals(0, send(0));
		assertEquals(List.of(), world.asked);
	}
}
