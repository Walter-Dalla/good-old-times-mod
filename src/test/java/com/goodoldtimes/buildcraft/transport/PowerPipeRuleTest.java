package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import org.junit.jupiter.api.Test;

class PowerPipeRuleTest {
	private static final long START = 1000;

	/** A receiver that asks for a fixed amount and adds up what it gets. */
	static final class Receiver implements MjReceiver {
		private final int request;
		float received;

		Receiver(int request) {
			this.request = request;
		}

		@Override
		public int minReceived() {
			return 1;
		}

		@Override
		public int maxReceived() {
			return 1000;
		}

		@Override
		public int powerRequest() {
			return request;
		}

		@Override
		public void receive(float quantity, MjSide from) {
			received += quantity;
		}
	}

	/** Fixed neighbours, one per face. */
	static final class Around implements PowerPipeRule.Neighbours {
		private final PowerPipeRule[] pipes = new PowerPipeRule[6];
		private final MjReceiver[] receivers = new MjReceiver[6];

		Around pipe(MjSide face, PowerPipeRule pipe) {
			pipes[face.ordinal()] = pipe;
			return this;
		}

		Around receiver(MjSide face, MjReceiver receiver) {
			receivers[face.ordinal()] = receiver;
			return this;
		}

		@Override
		public PowerPipeRule pipe(MjSide face) {
			return pipes[face.ordinal()];
		}

		@Override
		public MjReceiver receiver(MjSide face) {
			return receivers[face.ordinal()];
		}
	}

	private static PowerPipeRule stone() {
		return new PowerPipeRule(PipeKind.STONE_CONDUCTIVE_PIPE, () -> {});
	}

	@Test
	void aLineOfThreeStonePipesDeliversTheSourceTimesEachLoss() {
		PowerPipeRule first = stone();
		PowerPipeRule second = stone();
		PowerPipeRule third = stone();
		Receiver receiver = new Receiver(100);
		Around firstAround = new Around().pipe(MjSide.EAST, second);
		Around secondAround = new Around().pipe(MjSide.WEST, first).pipe(MjSide.EAST, third);
		Around thirdAround = new Around().pipe(MjSide.WEST, second).receiver(MjSide.EAST, receiver);
		float[] delivered = new float[12];
		for (int k = 0; k < 12; k++) {
			long time = START + k;
			receiver.received = 0;
			first.receive(MjSide.WEST, 10.0, time);
			first.tick(time, firstAround);
			second.tick(time, secondAround);
			third.tick(time, thirdAround);
			delivered[k] = receiver.received;
		}
		for (int k = 0; k < 5; k++) {
			assertEquals(0f, delivered[k], "tick " + k);
		}
		for (int k = 5; k < 12; k++) {
			assertEquals(9.70299f, delivered[k], 1e-5f, "tick " + k);
		}
		assertEquals(4, second.displayPower(MjSide.WEST));
		assertEquals(4, second.displayPower(MjSide.EAST));
		assertEquals(0, second.displayPower(MjSide.UP));
	}

	@Test
	void twoReceiversShareByTheirRequests() {
		PowerPipeRule pipe = stone();
		Receiver one = new Receiver(1);
		Receiver three = new Receiver(3);
		Around around = new Around().receiver(MjSide.NORTH, one).receiver(MjSide.SOUTH, three);
		pipe.receive(MjSide.DOWN, 100.0, START);
		pipe.tick(START, around);
		// The requests come in at the first tick and count from the second.
		assertEquals(0f, one.received);
		assertEquals(0f, three.received);
		for (int k = 1; k <= 3; k++) {
			one.received = 0;
			three.received = 0;
			pipe.receive(MjSide.DOWN, 100.0, START + k);
			pipe.tick(START + k, around);
			assertEquals(24.75f, one.received, 1e-5f, "tick " + k);
			assertEquals(74.25f, three.received, 1e-5f, "tick " + k);
		}
	}

	@Test
	void noRequestNoPower() {
		PowerPipeRule pipe = stone();
		Receiver idle = new Receiver(0);
		Around around = new Around().receiver(MjSide.NORTH, idle);
		for (int k = 0; k < 5; k++) {
			pipe.receive(MjSide.DOWN, 100.0, START + k);
			pipe.tick(START + k, around);
			assertEquals(0, pipe.displayPower(MjSide.NORTH));
		}
		assertEquals(0f, idle.received);
	}

	@Test
	void aFaceOverloadsAtAThousand() {
		assertFalse(PowerPipeRule.overloads(999.9));
		assertTrue(PowerPipeRule.overloads(1000.0));
		int[] overloads = new int[1];
		PowerPipeRule under = new PowerPipeRule(PipeKind.STONE_CONDUCTIVE_PIPE, () -> overloads[0]++);
		under.receive(MjSide.DOWN, 1010.0, START);
		assertEquals(0, overloads[0]);
		PowerPipeRule at = new PowerPipeRule(PipeKind.STONE_CONDUCTIVE_PIPE, () -> overloads[0]++);
		at.receive(MjSide.DOWN, 1000.0 / 0.99, START);
		assertEquals(1, overloads[0]);
		PowerPipeRule gold = new PowerPipeRule(PipeKind.GOLDEN_CONDUCTIVE_PIPE, () -> overloads[0]++);
		gold.receive(MjSide.DOWN, 1000.0 / 0.999, START);
		assertEquals(2, overloads[0]);
	}

	@Test
	void theDisplayStages() {
		assertEquals(-1, PowerPipeRule.displayStage(0));
		assertEquals(1, PowerPipeRule.displayStage(1));
		assertEquals(2, PowerPipeRule.displayStage(10));
		assertEquals(16, PowerPipeRule.displayStage(100));
		assertEquals(60, PowerPipeRule.displayStage(500));
		assertEquals(79, PowerPipeRule.displayStage(999));
		assertEquals(79, PowerPipeRule.displayStage(1000));
	}

	/** Three stone pipes west to east, a receiver asking 100 east of the last. */
	private static final class Line {
		final PowerPipeRule[] pipes = new PowerPipeRule[3];
		final Around[] around = new Around[3];
		final Receiver receiver = new Receiver(100);

		Line() {
			for (int i = 0; i < pipes.length; i++) {
				pipes[i] = new PowerPipeRule(PipeKind.STONE_CONDUCTIVE_PIPE, () -> {});
			}
			for (int i = 0; i < pipes.length; i++) {
				around[i] = new Around();
				if (i > 0) {
					around[i].pipe(MjSide.WEST, pipes[i - 1]);
				}
				if (i < pipes.length - 1) {
					around[i].pipe(MjSide.EAST, pipes[i + 1]);
				}
			}
			around[pipes.length - 1].receiver(MjSide.EAST, receiver);
		}

		void tick(long time) {
			pipes[0].receive(MjSide.WEST, 10.0, time);
			for (int i = 0; i < pipes.length; i++) {
				pipes[i].tick(time, around[i]);
			}
		}
	}

	@Test
	void aRuleRebuiltFromItsSavedStateGoesOnTheSame() {
		Line original = new Line();
		int savedAt = 4;
		for (int k = 0; k < savedAt; k++) {
			original.tick(START + k);
		}
		Line copy = new Line();
		for (int i = 0; i < original.pipes.length; i++) {
			for (MjSide face : MjSide.values()) {
				PowerPipeRule from = original.pipes[i];
				copy.pipes[i].load(face, from.request(face), from.nextRequest(face), from.power(face), from.nextPower(face));
			}
		}
		float before = original.receiver.received;
		for (int k = savedAt; k < savedAt + 10; k++) {
			original.tick(START + k);
			copy.tick(START + k);
			for (int i = 0; i < original.pipes.length; i++) {
				for (MjSide face : MjSide.values()) {
					assertEquals(original.pipes[i].request(face), copy.pipes[i].request(face), "pipe " + i + " " + face + " request at " + k);
					assertEquals(original.pipes[i].power(face), copy.pipes[i].power(face), 1e-9, "pipe " + i + " " + face + " power at " + k);
				}
			}
		}
		assertTrue(copy.receiver.received > 0);
		assertEquals(original.receiver.received - before, copy.receiver.received, 1e-3);
	}

	@Test
	void onlyPowerPipesHaveTheRule() {
		assertThrows(IllegalArgumentException.class, () -> new PowerPipeRule(PipeKind.STONE_WATERPROOF_PIPE, () -> {}));
	}
}
