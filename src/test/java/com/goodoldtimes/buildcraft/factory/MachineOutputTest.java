package com.goodoldtimes.buildcraft.factory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

class MachineOutputTest {
	/** A stack is just its count here. */
	private static MachineOutput<Integer> output(IntUnaryOperator random) {
		return new MachineOutput<>(Integer::intValue, random);
	}

	/** Always the first candidate. */
	private static final IntUnaryOperator FIRST = n -> 0;

	/** Six faces, each with a fixed free room (0 = no inventory) and a pipe or not; records what happened. */
	private static class FakeSite implements MachineOutput.Site<Integer> {
		final int[] room = new int[MachineOutput.SIDES];
		final boolean[] pipe = new boolean[MachineOutput.SIDES];
		final int[] stored = new int[MachineOutput.SIDES];
		final int[] piped = new int[MachineOutput.SIDES];
		final List<Integer> tossed = new ArrayList<>();
		final List<String> log = new ArrayList<>();

		@Override
		public boolean inventoryAccepts(int side, Integer stack) {
			return room[side] > 0;
		}

		@Override
		public Integer insertIntoInventory(int side, Integer stack) {
			int taken = Math.min(room[side], stack);
			room[side] -= taken;
			stored[side] += taken;
			log.add("inventory " + side + " " + taken);
			return stack - taken;
		}

		@Override
		public boolean pipeAccepts(int side, Integer stack) {
			return pipe[side];
		}

		@Override
		public void sendIntoPipe(int side, Integer stack) {
			piped[side] += stack;
			log.add("pipe " + side + " " + stack);
		}

		@Override
		public void toss(Integer stack) {
			tossed.add(stack);
			log.add("toss " + stack);
		}
	}

	@Test
	void anInventoryComesBeforeAPipe() {
		FakeSite site = new FakeSite();
		site.room[3] = 64;
		site.pipe[1] = true;
		output(FIRST).deliver(site, 5);
		assertEquals(List.of("inventory 3 5"), site.log);
		assertEquals(5, site.stored[3]);
	}

	@Test
	void whatDoesNotFitGoesWholeToAPipe() {
		FakeSite site = new FakeSite();
		site.room[0] = 3;
		site.pipe[4] = true;
		output(FIRST).deliver(site, 10);
		assertEquals(List.of("inventory 0 3", "pipe 4 7"), site.log);
	}

	@Test
	void theRestTriesTheOtherInventoriesBeforeThePipe() {
		FakeSite site = new FakeSite();
		site.room[1] = 2;
		site.room[5] = 4;
		site.pipe[2] = true;
		output(FIRST).deliver(site, 10);
		assertEquals(List.of("inventory 1 2", "inventory 5 4", "pipe 2 4"), site.log);
	}

	@Test
	void withNothingAroundTheStackIsThrown() {
		FakeSite site = new FakeSite();
		output(FIRST).deliver(site, 7);
		assertEquals(List.of("toss 7"), site.log);
	}

	@Test
	void whatNoInventoryTakesAndNoPipeIsThrown() {
		FakeSite site = new FakeSite();
		site.room[2] = 1;
		output(FIRST).deliver(site, 4);
		assertEquals(List.of("inventory 2 1", "toss 3"), site.log);
	}

	@Test
	void theRandomSourcePicksAmongTheInventoriesWithRoom() {
		List<Integer> asked = new ArrayList<>();
		IntUnaryOperator second = n -> {
			asked.add(n);
			return 1;
		};
		FakeSite site = new FakeSite();
		site.room[0] = 64;
		site.room[4] = 64;
		output(second).deliver(site, 8);
		assertEquals(List.of(2), asked);
		assertArrayEquals(new int[] {0, 0, 0, 0, 8, 0}, site.stored);
	}

	@Test
	void theRandomSourcePicksAmongTheAcceptingPipes() {
		List<Integer> asked = new ArrayList<>();
		IntUnaryOperator second = n -> {
			asked.add(n);
			return 1;
		};
		FakeSite site = new FakeSite();
		site.pipe[1] = true;
		site.pipe[3] = true;
		output(second).deliver(site, 8);
		assertEquals(List.of(2), asked);
		assertArrayEquals(new int[] {0, 0, 0, 8, 0, 0}, site.piped);
	}

	@Test
	void anInventoryThatTakesNothingIsNotAskedAgain() {
		FakeSite site = new FakeSite() {
			@Override
			public boolean inventoryAccepts(int side, Integer stack) {
				return side == 0;
			}

			@Override
			public Integer insertIntoInventory(int side, Integer stack) {
				log.add("inventory " + side + " 0");
				return stack;
			}
		};
		output(FIRST).deliver(site, 6);
		assertEquals(List.of("inventory 0 0", "toss 6"), site.log);
	}

	@Test
	void anEmptyStackGoesNowhere() {
		FakeSite site = new FakeSite();
		site.room[0] = 64;
		site.pipe[1] = true;
		output(FIRST).deliver(site, 0);
		assertEquals(List.of(), site.log);
	}
}
