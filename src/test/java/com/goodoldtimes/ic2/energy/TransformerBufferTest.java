package com.goodoldtimes.ic2.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** The transformer rule, for every tier, with no game. */
class TransformerBufferTest {
	private int explosions;

	private TransformerBuffer buffer(TransformerTier tier, boolean steppingUp) {
		TransformerBuffer buffer = new TransformerBuffer(tier, () -> explosions++);
		buffer.setSteppingUp(steppingUp);
		return buffer;
	}

	/** Runs one tick and returns the packets sent; the network uses all of each. */
	private static List<Integer> tick(TransformerBuffer buffer) {
		List<Integer> sent = new ArrayList<>();
		buffer.tick(amount -> {
			sent.add(amount);
			return 0;
		});
		return sent;
	}

	@ParameterizedTest
	@CsvSource({
		"LV, lv_transformer, 32, 128, 256",
		"MV, mv_transformer, 128, 512, 1024",
		"HV, hv_transformer, 512, 2048, 4096"})
	void tierNumbers(TransformerTier tier, String id, int low, int high, int buffer) {
		assertEquals(id, tier.id());
		assertEquals(low, tier.low());
		assertEquals(high, tier.high());
		assertEquals(buffer, tier.buffer());
	}

	@ParameterizedTest
	@EnumSource(TransformerTier.class)
	void maxOutputFollowsTheMode(TransformerTier tier) {
		assertEquals(tier.low(), buffer(tier, false).maxOutput());
		assertEquals(tier.high(), buffer(tier, true).maxOutput());
	}

	@ParameterizedTest
	@EnumSource(TransformerTier.class)
	void oneHighPacketBecomesFourLowPacketsInOneTick(TransformerTier tier) {
		TransformerBuffer buffer = buffer(tier, false);

		assertEquals(0, buffer.inject(tier.high()));
		assertEquals(List.of(tier.low(), tier.low(), tier.low(), tier.low()), tick(buffer));
		assertEquals(0, buffer.energy());
		assertEquals(0, explosions);
	}

	@ParameterizedTest
	@EnumSource(TransformerTier.class)
	void steppingDownSendsAtMostFourPacketsATick(TransformerTier tier) {
		TransformerBuffer buffer = buffer(tier, false);
		buffer.setEnergy(tier.low() * 6);

		assertEquals(4, tick(buffer).size());
		assertEquals(tier.low() * 2, buffer.energy());
	}

	@ParameterizedTest
	@EnumSource(TransformerTier.class)
	void steppingUpSendsOneHighPacketATickAndNoneBelowHigh(TransformerTier tier) {
		TransformerBuffer buffer = buffer(tier, true);
		buffer.setEnergy(tier.high() * 2);
		assertEquals(List.of(tier.high()), tick(buffer));
		assertEquals(tier.high(), buffer.energy());

		buffer.setEnergy(tier.high() - 1);
		assertEquals(List.of(), tick(buffer));
		assertEquals(tier.high() - 1, buffer.energy());
	}

	@ParameterizedTest
	@EnumSource(TransformerTier.class)
	void tickSubtractsOnlyWhatTheNetworkUsed(TransformerTier tier) {
		TransformerBuffer buffer = buffer(tier, true);
		buffer.setEnergy(tier.high());

		buffer.tick(amount -> 5);

		assertEquals(5, buffer.energy());
	}

	@ParameterizedTest
	@EnumSource(TransformerTier.class)
	void steppingUpExplodesAboveLow(TransformerTier tier) {
		TransformerBuffer buffer = buffer(tier, true);
		assertEquals(0, buffer.inject(tier.low()));
		assertEquals(0, explosions);

		assertEquals(0, buffer.inject(tier.low() + 1));
		assertEquals(1, explosions);
	}

	@ParameterizedTest
	@EnumSource(value = TransformerTier.class, names = {"LV", "MV"})
	void steppingDownExplodesAboveHigh(TransformerTier tier) {
		TransformerBuffer buffer = buffer(tier, false);
		assertEquals(0, buffer.inject(tier.high()));
		assertEquals(0, explosions);

		assertEquals(0, buffer.inject(tier.high() + 1));
		assertEquals(1, explosions);
	}

	@Test
	void hvSteppingDownTakesAnySize() {
		TransformerBuffer buffer = buffer(TransformerTier.HV, false);

		assertEquals(0, buffer.inject(4096));
		assertEquals(4096, buffer.energy());
		assertEquals(0, explosions);
	}

	@Test
	void hvSteppingUpExplodesOn513() {
		TransformerBuffer buffer = buffer(TransformerTier.HV, true);

		assertEquals(0, buffer.inject(513));
		assertEquals(1, explosions);
		assertEquals(0, buffer.energy());
	}

	@ParameterizedTest
	@EnumSource(TransformerTier.class)
	void acceptsUpToBufferPlusHighMinusOne(TransformerTier tier) {
		TransformerBuffer buffer = buffer(tier, false);
		buffer.setEnergy(tier.buffer());
		assertFalse(buffer.demands());

		assertEquals(1, buffer.inject(tier.high()));
		assertEquals(tier.buffer() + tier.high() - 1, buffer.energy());
		assertEquals(tier.low(), buffer.inject(tier.low()));
		assertEquals(0, explosions);
	}

	@ParameterizedTest
	@EnumSource(TransformerTier.class)
	void demandsBelowTheBufferAndClampsTheEnergy(TransformerTier tier) {
		TransformerBuffer buffer = buffer(tier, false);
		buffer.setEnergy(tier.buffer() - 1);
		assertTrue(buffer.demands());
		buffer.setEnergy(-1);
		assertEquals(0, buffer.energy());
		buffer.setEnergy(Integer.MAX_VALUE);
		assertEquals(tier.buffer() + tier.high() - 1, buffer.energy());
	}
}
