package com.goodoldtimes.logisticspipes.routing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.List;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

class TransitRuleTest {
	private static final IntUnaryOperator LAST = bound -> bound - 1;

	@Test
	void fastItemKeepsItsSpeed() {
		for (TransportMode mode : TransportMode.values()) {
			assertEquals(0.5F, TransitRule.speed(0.5F, mode));
		}
		assertEquals(0.15F, TransitRule.speed(0.15F, TransportMode.DEFAULT));
	}

	@Test
	void eachModeHasItsFloor() {
		assertEquals(0.01F, TransitRule.speed(0.001F, TransportMode.UNKNOWN));
		assertEquals(0.099999994F, TransitRule.speed(0.01F, TransportMode.DEFAULT));
		assertEquals(0.19999999F, TransitRule.speed(0.01F, TransportMode.PASSIVE));
		assertEquals(0.29999998F, TransitRule.speed(0.01F, TransportMode.ACTIVE));
	}

	@Test
	void dropSpeedIsCapped() {
		assertEquals(0.049999997F, TransitRule.dropSpeed(0.3F));
		assertEquals(0.04F, TransitRule.dropSpeed(0.04F));
	}

	@Test
	void bufferReleasesAfterFortyTicks() {
		TransitRule.Buffer<String> buffer = new TransitRule.Buffer<>();
		buffer.add("first");
		// The tick that adds the stack counts too, so the release comes on the call after forty.
		tickWithoutRelease(buffer, 1);
		buffer.add("second");
		tickWithoutRelease(buffer, 39);
		assertEquals(List.of("first", "second"), buffer.contents());
		assertEquals(List.of("first"), buffer.tick());
		assertEquals(List.of("second"), buffer.contents());
		assertEquals(List.of("second"), buffer.tick());
		assertEquals(List.of(), buffer.contents());
		assertEquals(List.of(), buffer.tick());
	}

	@Test
	void loadedBufferStartsAgain() {
		TransitRule.Buffer<String> saved = new TransitRule.Buffer<>();
		saved.add("stack");
		tickWithoutRelease(saved, 30);
		TransitRule.Buffer<String> loaded = new TransitRule.Buffer<>();
		saved.contents().forEach(loaded::load);
		tickWithoutRelease(loaded, 40);
		assertEquals(List.of("stack"), loaded.tick());
	}

	@Test
	void arrivalPrefersInventories() {
		List<MjSide> inventories = List.of(MjSide.UP, MjSide.EAST);
		List<MjSide> arms = List.of(MjSide.NORTH, MjSide.SOUTH, MjSide.WEST);
		assertEquals(MjSide.UP, TransitRule.arrivalFace(inventories, arms, bound -> 0));
		assertEquals(MjSide.EAST, TransitRule.arrivalFace(inventories, arms, LAST));
	}

	@Test
	void arrivalFallsBackToPlainArms() {
		List<MjSide> arms = List.of(MjSide.NORTH, MjSide.SOUTH, MjSide.WEST);
		assertEquals(MjSide.NORTH, TransitRule.arrivalFace(List.of(), arms, bound -> 0));
		assertEquals(MjSide.WEST, TransitRule.arrivalFace(List.of(), arms, LAST));
	}

	@Test
	void arrivalWithNothingIsNull() {
		assertNull(TransitRule.arrivalFace(List.of(), List.of(), bound -> {
			throw new AssertionError("no face to choose from");
		}));
	}

	private static void tickWithoutRelease(TransitRule.Buffer<String> buffer, int ticks) {
		for (int t = 1; t <= ticks; t++) {
			assertEquals(List.of(), buffer.tick(), "tick " + t);
		}
	}
}
