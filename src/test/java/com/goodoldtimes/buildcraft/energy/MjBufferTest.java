package com.goodoldtimes.buildcraft.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** The MJ store every receiver uses, stepped tick by tick with no game. */
class MjBufferTest {
	private static MjBuffer buffer(float stored) {
		MjBuffer buffer = new MjBuffer(1, 50, 1, 100);
		buffer.setStored(stored);
		return buffer;
	}

	@ParameterizedTest
	@EnumSource(MjSide.class)
	void theOppositeOfTheOppositeIsTheSideAndNeverItself(MjSide side) {
		assertEquals(side, side.opposite().opposite());
		assertTrue(side != side.opposite());
	}

	@Test
	void receivingStopsAtTheCapacity() {
		MjBuffer buffer = buffer(0);
		buffer.receive(80, MjSide.UP);
		assertEquals(80, buffer.stored());
		buffer.receive(80, MjSide.UP);
		assertEquals(100, buffer.stored());
	}

	@Test
	void useGivesNothingBelowTheMinimum() {
		MjBuffer buffer = buffer(30);
		assertEquals(0, buffer.use(40, 50, true));
		assertEquals(30, buffer.stored());
	}

	@Test
	void useTakesEverythingUpToTheMaximum() {
		MjBuffer buffer = buffer(30);
		assertEquals(30, buffer.use(10, 50, true));
		assertEquals(0, buffer.stored());
	}

	@Test
	void useTakesTheMaximumAboveIt() {
		MjBuffer buffer = buffer(30);
		assertEquals(20, buffer.use(1, 20, true));
		assertEquals(10, buffer.stored());
	}

	@Test
	void aDryRunAnswersTheSameAndChangesNothing() {
		MjBuffer buffer = buffer(30);
		assertEquals(20, buffer.use(1, 20, false));
		assertEquals(30, buffer.use(1, 50, false));
		assertEquals(30, buffer.stored());
	}

	@Test
	void oneMjIsLostAtWorldTicks100And200AndNotAt99() {
		MjBuffer buffer = buffer(10);
		for (long time = 1; time < 100; time++) {
			buffer.tick(time);
		}
		assertEquals(10, buffer.stored());
		buffer.tick(100);
		assertEquals(9, buffer.stored());
		for (long time = 101; time < 200; time++) {
			buffer.tick(time);
		}
		assertEquals(9, buffer.stored());
		buffer.tick(200);
		assertEquals(8, buffer.stored());
	}

	@Test
	void aWorldTimeBeforeTheMarkMovesTheMarkBackWithoutLoss() {
		MjBuffer buffer = buffer(10);
		buffer.tick(200);
		assertEquals(9, buffer.stored());
		buffer.tick(50);
		assertEquals(9, buffer.stored());
		buffer.tick(149);
		assertEquals(9, buffer.stored());
		buffer.tick(150);
		assertEquals(8, buffer.stored());
	}

	@Test
	void theLossNeverGoesBelowZero() {
		MjBuffer buffer = buffer(0.5F);
		buffer.tick(100);
		assertEquals(0, buffer.stored());
	}

	@Test
	void theWorkRunsBeforeTheLossAndSeesTheFullStore() {
		MjBuffer buffer = buffer(40);
		float[] used = new float[1];
		assertTrue(buffer.tick(100, () -> used[0] = buffer.use(1, 50, true)));
		assertEquals(40, used[0]);
		assertEquals(0, buffer.stored());

		MjBuffer idle = buffer(40);
		idle.tick(100);
		assertEquals(39, idle.stored());
	}

	@Test
	void aSourceMarkLastsExactlyTwoTicks() {
		MjBuffer buffer = buffer(0);
		buffer.receive(5, MjSide.NORTH);
		assertTrue(buffer.isSource(MjSide.NORTH));
		assertFalse(buffer.isSource(MjSide.SOUTH));
		buffer.tick(1);
		assertTrue(buffer.isSource(MjSide.NORTH));
		buffer.tick(2);
		assertFalse(buffer.isSource(MjSide.NORTH));
	}

	@Test
	void theWorkIsDueOnlyFromTheActivationMinimum() {
		MjBuffer buffer = new MjBuffer(1, 50, 5, 100);
		int[] runs = new int[1];
		buffer.setStored(4.9F);
		assertFalse(buffer.tick(1, () -> runs[0]++));
		assertEquals(0, runs[0]);
		buffer.setStored(5);
		assertTrue(buffer.tick(2, () -> runs[0]++));
		assertEquals(1, runs[0]);
		assertTrue(buffer.tick(3));
	}

	@Test
	void theFourNumberStoreKeepsTheDefaultLoss() {
		MjBuffer buffer = buffer(0);
		assertEquals(MjBuffer.DEFAULT_LOSS, buffer.loss());
		assertEquals(MjBuffer.DEFAULT_LOSS_PERIOD, buffer.lossPeriod());
	}

	@Test
	void configuredLossRunsEveryTick() {
		MjBuffer buffer = new MjBuffer(1, 64, 1, 64, 64, 1);
		buffer.receive(1, MjSide.WEST);
		float[] used = new float[1];
		assertTrue(buffer.tick(1, () -> used[0] = buffer.use(1, 64, true)));
		assertEquals(1, used[0]);
		assertEquals(0, buffer.stored());
	}

	@Test
	void aLossLargerThanTheStoreStopsAtZero() {
		MjBuffer buffer = new MjBuffer(1, 64, 1, 64, 64, 1);
		buffer.setStored(10);
		buffer.tick(1);
		assertEquals(0, buffer.stored());
	}

	@Test
	void aPeriodOfOneLosesOnlyWhenTheWorldTimeAdvanced() {
		MjBuffer buffer = new MjBuffer(1, 64, 1, 256, 1, 1);
		buffer.setStored(5);
		buffer.tick(1);
		assertEquals(4, buffer.stored());
		buffer.tick(2);
		assertEquals(3, buffer.stored());
		buffer.tick(2);
		assertEquals(3, buffer.stored());
		buffer.tick(3);
		assertEquals(2, buffer.stored());
	}

	@Test
	void powerRequestDefaultsToMaxReceived() {
		assertEquals(50, buffer(0).powerRequest());
		MjReceiver plain = new MjReceiver() {
			@Override
			public int minReceived() {
				return 1;
			}

			@Override
			public int maxReceived() {
				return 25;
			}

			@Override
			public void receive(float quantity, MjSide from) {
			}
		};
		assertEquals(25, plain.powerRequest());
	}

	@Test
	void withRequestFixesTheAnswerAndReturnsTheSameStore() {
		MjBuffer buffer = buffer(0);
		assertSame(buffer, buffer.withRequest(7));
		assertEquals(7, buffer.powerRequest());
		assertEquals(0, buffer.withRequest(0).powerRequest());
	}

	@Test
	void reconfigureChangesTheThreeValuesAndKeepsTheStore() {
		MjBuffer buffer = new MjBuffer(25, 25, 25, 7000);
		buffer.setStored(40);
		buffer.reconfigure(30, 200, 50);
		assertEquals(30, buffer.minReceived());
		assertEquals(200, buffer.maxReceived());
		assertEquals(50, buffer.minActivation());
		assertEquals(200, buffer.powerRequest());
		assertEquals(7000, buffer.capacity());
		assertEquals(40, buffer.stored());
	}

	@Test
	void reconfigureMovesTheActivationThresholdOfTick() {
		MjBuffer buffer = new MjBuffer(25, 25, 25, 7000, 0, 100);
		buffer.setStored(40);
		assertTrue(buffer.tick(0));
		buffer.reconfigure(30, 200, 50);
		assertFalse(buffer.tick(1));
		buffer.setStored(50);
		assertTrue(buffer.tick(2));
		buffer.reconfigure(25, 25, 60);
		assertFalse(buffer.tick(3));
		assertEquals(50, buffer.stored());
	}

	@Test
	void reconfigureKeepsAFixedRequest() {
		MjBuffer buffer = new MjBuffer(1, 50, 1, 100).withRequest(7);
		buffer.reconfigure(2, 80, 3);
		assertEquals(7, buffer.powerRequest());
		assertEquals(80, buffer.maxReceived());
	}

	@Test
	void setStoredIsClamped() {
		MjBuffer buffer = buffer(-5);
		assertEquals(0, buffer.stored());
		buffer.setStored(500);
		assertEquals(100, buffer.stored());
	}
}
