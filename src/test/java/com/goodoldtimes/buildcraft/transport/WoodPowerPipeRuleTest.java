package com.goodoldtimes.buildcraft.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.buildcraft.energy.MjSide;
import org.junit.jupiter.api.Test;

class WoodPowerPipeRuleTest {
	private static final long START = 1000;

	private final PowerPipeRule own = new PowerPipeRule(PipeKind.WOODEN_CONDUCTIVE_PIPE, () -> {});
	private final WoodPowerPipeRule wood = new WoodPowerPipeRule(own);
	private final PowerPipeRule north = new PowerPipeRule(PipeKind.STONE_CONDUCTIVE_PIPE, () -> {});
	private final PowerPipeRule south = new PowerPipeRule(PipeKind.STONE_CONDUCTIVE_PIPE, () -> {});

	/**
	 * A first tick on the empty store takes the first loss mark, then the store gets
	 * {@code stored} MJ and the pipe ticks once more.
	 */
	private void sendOnce(float stored, PowerPipeRuleTest.Around around) {
		wood.tick(START, around);
		wood.buffer().receive(stored, MjSide.UP);
		wood.tick(START + 1, around);
	}

	/** The power the neighbour holds on its face towards the wooden pipe, at the next tick. */
	private static double receivedBy(PowerPipeRule neighbour, MjSide towardsWood) {
		neighbour.tick(START + 2, new PowerPipeRuleTest.Around());
		return neighbour.power(towardsWood);
	}

	@Test
	void aboveFortyItSendsTheStoreOverFortyPlusFour() {
		sendOnce(41, new PowerPipeRuleTest.Around().pipe(MjSide.NORTH, north));
		assertEquals(35.975f, wood.buffer().stored());
		assertEquals(4.974750094413757, receivedBy(north, MjSide.SOUTH), 1e-12);
		assertEquals(5, own.displayPower(MjSide.NORTH));
	}

	@Test
	void aboveTenItSendsATenth() {
		sendOnce(11, new PowerPipeRuleTest.Around().pipe(MjSide.NORTH, north));
		assertEquals(9.9f, wood.buffer().stored());
		assertEquals(1.0890000236034394, receivedBy(north, MjSide.SOUTH), 1e-12);
		assertEquals(1, own.displayPower(MjSide.NORTH));
	}

	@Test
	void atTenOrLessItSendsOne() {
		sendOnce(5, new PowerPipeRuleTest.Around().pipe(MjSide.NORTH, north));
		assertEquals(4.0f, wood.buffer().stored());
		assertEquals(0.99, receivedBy(north, MjSide.SOUTH), 1e-12);
		assertEquals(1, own.displayPower(MjSide.NORTH));
	}

	@Test
	void theSliceIsWorkedOutAgainForTheSecondNeighbour() {
		sendOnce(41, new PowerPipeRuleTest.Around().pipe(MjSide.NORTH, north).pipe(MjSide.SOUTH, south));
		assertEquals(32.3775f, wood.buffer().stored());
		assertEquals(4.974750094413757, receivedBy(north, MjSide.SOUTH), 1e-12);
		assertEquals(3.5615248489379883, receivedBy(south, MjSide.NORTH), 1e-12);
		assertEquals(5, own.displayPower(MjSide.NORTH));
		assertEquals(3, own.displayPower(MjSide.SOUTH));
	}

	@Test
	void anEmptyStoreSendsNothing() {
		sendOnce(0, new PowerPipeRuleTest.Around().pipe(MjSide.NORTH, north));
		assertEquals(0f, wood.buffer().stored());
		assertEquals(0.0, receivedBy(north, MjSide.SOUTH));
		assertEquals(0, own.displayPower(MjSide.NORTH));
	}

	@Test
	void lessThanOneMjStaysInTheStore() {
		sendOnce(0.5f, new PowerPipeRuleTest.Around().pipe(MjSide.NORTH, north));
		assertEquals(0.5f, wood.buffer().stored());
		assertEquals(0.0, receivedBy(north, MjSide.SOUTH));
	}

	@Test
	void theBands() {
		assertEquals(5.025f, WoodPowerPipeRule.slice(41));
		assertEquals(4.0f, WoodPowerPipeRule.slice(40));
		assertEquals(1.1f, WoodPowerPipeRule.slice(11));
		assertEquals(1.0f, WoodPowerPipeRule.slice(10));
		assertEquals(1.0f, WoodPowerPipeRule.slice(5));
	}
}
