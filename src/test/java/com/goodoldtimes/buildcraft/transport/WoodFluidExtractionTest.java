package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.Random;
import org.junit.jupiter.api.Test;

class WoodFluidExtractionTest {
	private static final long START = 1000;
	private static final String WATER = "water";

	/** A tank of water. */
	private static final class Tank implements WoodFluidExtraction.Source<String> {
		private int units;

		Tank(int units) {
			this.units = units;
		}

		@Override
		public String liquid() {
			return units > 0 ? WATER : null;
		}

		@Override
		public int drain(int wanted, boolean doDrain) {
			int taken = Math.min(wanted, units);
			if (doDrain) {
				units -= taken;
			}
			return taken;
		}
	}

	/** Only the north face is open, and what is there takes everything. */
	private static final FluidPipeRule.Outlet<String> NORTH_TAKES_ALL = new FluidPipeRule.Outlet<>() {
		@Override
		public boolean open(MjSide face) {
			return face == MjSide.NORTH;
		}

		@Override
		public int accept(MjSide face, int units, String liquid) {
			return units;
		}
	};

	/** No face is open. */
	private static final FluidPipeRule.Outlet<String> CLOSED = new FluidPipeRule.Outlet<>() {
		@Override
		public boolean open(MjSide face) {
			return false;
		}

		@Override
		public int accept(MjSide face, int units, String liquid) {
			return 0;
		}
	};

	private static WoodFluidExtraction<String> woodenPipe() {
		return new WoodFluidExtraction<>(new FluidPipeRule<>(PipeKind.WOODEN_WATERPROOF_PIPE, new Random(42)));
	}

	@Test
	void oneMjPullsAThousandUnitsInFiftyTicks() {
		WoodFluidExtraction<String> wood = woodenPipe();
		Tank tank = new Tank(1_000_000);
		wood.buffer().receive(1, MjSide.UP);
		int pullingTicks = 0;
		int spent = -1;
		for (int k = 0; k < 200 && spent < 0; k++) {
			int before = tank.units;
			wood.tick(START + k, MjSide.DOWN, tank, NORTH_TAKES_ALL);
			if (k == 0) {
				assertEquals(980, wood.credit());
			}
			if (tank.units != before) {
				pullingTicks++;
			}
			if (wood.credit() == 0) {
				spent = k;
			}
		}
		assertEquals(49, spent);
		assertEquals(50, pullingTicks);
		assertEquals(1_000_000 - 1000, tank.units);
		assertEquals(0f, wood.buffer().stored());
	}

	@Test
	void creditNeverPassesTwiceTheLimitWithAnEngineFasterThanThePipe() {
		WoodFluidExtraction<String> wood = woodenPipe();
		Tank tank = new Tank(1_000_000);
		int highest = 0;
		for (int k = 0; k < 300; k++) {
			wood.buffer().receive(1, MjSide.UP);
			wood.tick(START + k, MjSide.DOWN, tank, CLOSED);
			highest = Math.max(highest, wood.credit());
			assertTrue(wood.credit() <= 2 * WoodFluidExtraction.CREDIT_LIMIT, "tick " + k);
			if (k == 1) {
				assertEquals(1960, wood.credit());
			}
		}
		assertEquals(1960, highest);
		// The closed pipe jams once it holds 450 units; the credit left stays.
		assertEquals(1550, wood.credit());
		assertEquals(1_000_000 - 450, tank.units);
	}

	@Test
	void anEmptySourceKeepsTheCreditAndStaysAnInput() {
		FluidPipeRule<String> pipe = new FluidPipeRule<>(PipeKind.WOODEN_WATERPROOF_PIPE, new Random(42));
		WoodFluidExtraction<String> wood = new WoodFluidExtraction<>(pipe);
		Tank empty = new Tank(0);
		wood.buffer().receive(1, MjSide.UP);
		for (int k = 0; k < 10; k++) {
			wood.tick(START + k, MjSide.DOWN, empty, CLOSED);
		}
		assertEquals(1000, wood.credit());
		assertTrue(pipe.isInput(MjSide.DOWN));
		assertEquals(0f, wood.buffer().stored());
	}

	@Test
	void aFullFacePullsNothingAndKeepsTheCredit() {
		FluidPipeRule<String> pipe = new FluidPipeRule<>(PipeKind.WOODEN_WATERPROOF_PIPE, new Random(42));
		WoodFluidExtraction<String> wood = new WoodFluidExtraction<>(pipe);
		Tank tank = new Tank(1_000_000);
		assertEquals(270, pipe.fill(MjSide.DOWN, 1000, WATER, true, START));
		wood.buffer().receive(1, MjSide.UP);
		wood.tick(START, MjSide.DOWN, tank, CLOSED);
		assertEquals(1000, wood.credit());
		assertEquals(1_000_000, tank.units);
	}

	@Test
	void withNothingToDrainTheMjIsLost() {
		WoodFluidExtraction<String> wood = woodenPipe();
		wood.buffer().receive(1, MjSide.UP);
		wood.tick(START, MjSide.DOWN, null, CLOSED);
		assertEquals(0, wood.credit());
		assertEquals(0f, wood.buffer().stored());
	}
}
