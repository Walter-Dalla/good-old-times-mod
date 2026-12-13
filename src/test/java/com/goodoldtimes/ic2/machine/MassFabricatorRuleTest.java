package com.goodoldtimes.ic2.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The mass fabricator's energy, amplifier and UU-matter. */
class MassFabricatorRuleTest {
	private static final int PACKET = MassFabricatorRule.MAX_INPUT;

	private int explosions;
	private final MassFabricatorRule fabricator = new MassFabricatorRule(() -> explosions++);
	private int scrap;
	private int scrapTaken;
	private int matter;

	private final MassFabricatorRule.Slots slots = new MassFabricatorRule.Slots() {
		@Override
		public boolean takeScrap() {
			if (scrap == 0) {
				return false;
			}
			scrap--;
			scrapTaken++;
			return true;
		}

		@Override
		public boolean makeMatter() {
			matter++;
			return true;
		}
	};

	/** One packet of 512 and one tick at a time, until the first UU-matter. */
	private int packetsToOneMatter(boolean scrapAlways) {
		int packets = 0;
		while (matter == 0 && packets < 100_000) {
			if (scrapAlways) {
				scrap = 64;
			}
			assertTrue(fabricator.demands(false));
			fabricator.inject(PACKET);
			packets++;
			fabricator.tick(false, slots);
		}
		return packets;
	}

	@Test
	void withoutScrapOneMatterTakesAMillionInPackets() {
		int packets = packetsToOneMatter(false);

		// The doc: 1 000 000 ÷ 512 rounded up.
		assertEquals(Math.ceilDiv(MassFabricatorRule.UU_MATTER_ENERGY, PACKET), packets);
		assertEquals(1954, packets);
		assertEquals(1, matter);
		assertEquals(packets * PACKET - MassFabricatorRule.UU_MATTER_ENERGY, fabricator.energy());
	}

	@Test
	void withScrapItIsAboutSixTimesFaster() {
		int packets = packetsToOneMatter(true);

		// The doc: the first packet is not amplified, every later one is worth 6 × 512.
		int amplified = PACKET * (1 + MassFabricatorRule.AMPLIFIER_BONUS);
		int expected = 1 + Math.ceilDiv(MassFabricatorRule.UU_MATTER_ENERGY - PACKET, amplified);
		assertEquals(expected, packets);
		assertEquals(327, packets);
		assertTrue(Math.ceilDiv(MassFabricatorRule.UU_MATTER_ENERGY, PACKET) / packets >= 5);
		// Every amplified EU came from scrap.
		int bonus = (packets - 1) * PACKET;
		assertEquals(scrapTaken * MassFabricatorRule.SCRAP_AMPLIFIER - bonus, fabricator.amplifier());
	}

	@Test
	void redstoneStopsDemandAndWork() {
		fabricator.setEnergy(MassFabricatorRule.UU_MATTER_ENERGY);
		scrap = 1;
		assertFalse(fabricator.demands(true));
		assertEquals(MassFabricatorRule.State.IDLE, fabricator.tick(true, slots));
		assertEquals(0, matter);
		assertEquals(1, scrap);

		assertTrue(fabricator.demands(false));
		assertEquals(MassFabricatorRule.State.RUNNING, fabricator.tick(false, slots));
		assertEquals(1, matter);
		assertEquals(0, scrap);
		assertEquals(MassFabricatorRule.SCRAP_AMPLIFIER, fabricator.amplifier());
	}

	@Test
	void statesFollowEnergyAndAmplifier() {
		assertEquals(MassFabricatorRule.State.IDLE, fabricator.tick(false, slots));
		fabricator.setEnergy(1);
		assertEquals(MassFabricatorRule.State.RUNNING, fabricator.tick(false, slots));
		fabricator.setAmplifier(1);
		assertEquals(MassFabricatorRule.State.RUNNING_WITH_SCRAP, fabricator.tick(false, slots));
	}

	@Test
	void noDemandAtTheCeilingAndTheRestGoesBack() {
		fabricator.setEnergy(MassFabricatorRule.CEILING - 100);
		assertTrue(fabricator.demands(false));
		assertEquals(PACKET - 100, fabricator.inject(PACKET));
		assertEquals(MassFabricatorRule.CEILING, fabricator.energy());
		assertFalse(fabricator.demands(false));
	}

	@Test
	void packet513CallsTheBigExplosion() {
		assertEquals(0, fabricator.inject(512));
		assertEquals(0, explosions);
		assertEquals(0, fabricator.inject(513));
		assertEquals(1, explosions);
		assertEquals(512, fabricator.energy());
		assertEquals(15.0F, MassFabricatorRule.EXPLOSION_POWER);
		assertEquals(0.01F, MassFabricatorRule.EXPLOSION_DROP_RATE);
	}
}
