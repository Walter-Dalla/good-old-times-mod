package com.goodoldtimes.ic2.crop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.ic2.crop.CropSite.Side;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Crossing on the double stick; numbers stepped in jshell from the original. */
class CrossingRuleTest {
	@Test
	void ratiosBetweenSpecies() {
		assertEquals(500, CrossingRule.ratio(CropSpecies.WHEAT, CropSpecies.WHEAT));
		assertEquals(6, CrossingRule.ratio(CropSpecies.WHEAT, CropSpecies.HOPS));
		assertEquals(2, CrossingRule.ratio(CropSpecies.HOPS, CropSpecies.WHEAT));
		assertEquals(0, CrossingRule.ratio(CropSpecies.AURELIA, CropSpecies.WHEAT));
		assertEquals(0, CrossingRule.ratio(CropSpecies.WHEAT, CropSpecies.AURELIA));
		assertEquals(25, CrossingRule.ratio(CropSpecies.ROSE, CropSpecies.BLACKTHORN));
		assertEquals(0, CrossingRule.ratio(CropSpecies.COFFEE, CropSpecies.HOPS));
		assertEquals(11, CrossingRule.ratio(CropSpecies.WEED, CropSpecies.WHEAT));
	}

	/** Total of the weights for wheat and hops parents on an empty double stick in full light. */
	@Test
	void theModernSpeciesJoinTheDraw() {
		CropState crop = emptyDoubleStick();
		CropFakes.Site site = wheatAndHops();
		int total = 0;
		int modern = 0;
		for (CropCard card : CropSpecies.all().subList(1, CropSpecies.all().size())) {
			if (card.canGrow(crop, site)) {
				int weight = CrossingRule.ratio(card, CropSpecies.WHEAT) + CrossingRule.ratio(card, CropSpecies.HOPS);
				total += weight;
				if (card.id() >= 20 && card.id() <= 27) {
					modern += weight;
				}
			}
		}
		assertEquals(1349, total);
		assertEquals(136, modern);
	}

	/** Empty double stick in full light, wheat to the west and hops to the east, both ripe. */
	private static CropFakes.Site wheatAndHops() {
		CropFakes.Site site = new CropFakes.Site();
		site.light = 15;
		site.neighbours.put(Side.WEST, CropFakes.plant(CropSpecies.WHEAT, 7, 10, 10, 10));
		site.neighbours.put(Side.EAST, CropFakes.plant(CropSpecies.HOPS, 7, 20, 5, 28));
		return site;
	}

	private static CropState emptyDoubleStick() {
		CropState crop = new CropState();
		crop.upgraded = true;
		return crop;
	}

	private static void assertChild(CropState crop, CropCard species, int growth, int gain, int resistance) {
		assertEquals(species.id(), crop.species);
		assertEquals(1, crop.size);
		assertFalse(crop.upgraded);
		assertEquals(growth, crop.growth);
		assertEquals(gain, crop.gain);
		assertEquals(resistance, crop.resistance);
	}

	@Test
	void twoParentsCrossWithFixedSeeds() {
		CropState wheat = emptyDoubleStick();
		assertTrue(CrossingRule.attempt(wheat, wheatAndHops(), new Random(28)));
		assertChild(wheat, CropSpecies.WHEAT, 15, 5, 19);

		// With the eight modern species registered the draw that gave a rose among the 20 originals
		// gives a carrot (same stats: only the species draw moved); the rose comes from another seed.
		CropState carrot = emptyDoubleStick();
		assertTrue(CrossingRule.attempt(carrot, wheatAndHops(), new Random(358)));
		assertChild(carrot, ModernCropSpecies.CARROT, 17, 9, 21);

		CropState rose = emptyDoubleStick();
		assertTrue(CrossingRule.attempt(rose, wheatAndHops(), new Random(5672)));
		assertChild(rose, CropSpecies.ROSE, 15, 8, 17);

		CropState hops = emptyDoubleStick();
		assertTrue(CrossingRule.attempt(hops, wheatAndHops(), new Random(49)));
		assertChild(hops, CropSpecies.HOPS, 14, 8, 20);
	}

	@Test
	void onlyOneTryInThree() {
		CropState crop = emptyDoubleStick();
		assertFalse(CrossingRule.attempt(crop, wheatAndHops(), new CropFakes.Rolls(1)));
		assertFalse(crop.hasPlant());
		assertTrue(crop.upgraded);
	}

	@Test
	void fewerThanTwoParentsMakeNothing() {
		CropState crop = emptyDoubleStick();
		assertFalse(CrossingRule.attempt(crop, wheatAndHops(), new CropFakes.Rolls(0, 0, 5)));
		assertFalse(crop.hasPlant());
		assertTrue(crop.upgraded);
	}

	@Test
	void whoJoins() {
		CropState crop = emptyDoubleStick();
		CropFakes.Site site = new CropFakes.Site();
		site.light = 15;
		CropState plain = CropFakes.plant(CropSpecies.WHEAT, 3, 0, 0, 0);
		assertTrue(CrossingRule.joins(crop, site, plain, new CropFakes.Rolls(4)));
		assertFalse(CrossingRule.joins(crop, site, plain, new CropFakes.Rolls(5)));
		CropState fast = CropFakes.plant(CropSpecies.WHEAT, 3, 30, 0, 0);
		assertTrue(CrossingRule.joins(crop, site, fast, new CropFakes.Rolls(6)));
		assertFalse(CrossingRule.joins(crop, site, fast, new CropFakes.Rolls(7)));
		CropState tough = CropFakes.plant(CropSpecies.WHEAT, 3, 0, 0, 31);
		assertTrue(CrossingRule.joins(crop, site, tough, new CropFakes.Rolls(0)));
		assertFalse(CrossingRule.joins(crop, site, tough, new CropFakes.Rolls(1)));

		assertFalse(CrossingRule.joins(crop, site, CropFakes.plant(CropSpecies.WHEAT, 2, 0, 0, 0), new CropFakes.Rolls()));
		assertFalse(CrossingRule.joins(crop, site, CropFakes.plant(CropSpecies.WEED, 3, 0, 0, 0), new CropFakes.Rolls()));
		assertFalse(CrossingRule.joins(crop, site, new CropState(), new CropFakes.Rolls()));
		site.light = 8;
		assertFalse(CrossingRule.joins(crop, site, plain, new CropFakes.Rolls()));
	}

	@Test
	void theCropTickCrossesAnEmptyDoubleStick() {
		CropState crop = emptyDoubleStick();
		CropRule.tick(crop, wheatAndHops(), 256, new Random(28));
		assertEquals(CropSpecies.WHEAT.id(), crop.species);
		assertFalse(crop.upgraded);
	}
}
