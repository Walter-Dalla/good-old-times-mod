package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.GunRule.Merge;
import com.goodoldtimes.portalgun.rule.GunRule.Single;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The gun's rules: fire, reset, furnace, merge. */
class GunRuleTest {
	@Test
	void thePackOptions() {
		assertFalse(GunRule.SHOOT_THROUGH_GLASS);
		assertTrue(GunRule.AUTO_MERGE);
		assertTrue(GunRule.EQUIP_SOUND);
	}

	@Test
	void aPlainGunFiresBothColours() {
		assertTrue(GunRule.canFire(Single.NONE, PortalColour.BLUE));
		assertTrue(GunRule.canFire(Single.NONE, PortalColour.ORANGE));
	}

	@Test
	void aSingleGunFiresOnlyItsColour() {
		assertTrue(GunRule.canFire(Single.BLUE, PortalColour.BLUE));
		assertFalse(GunRule.canFire(Single.BLUE, PortalColour.ORANGE));
		assertTrue(GunRule.canFire(Single.ORANGE, PortalColour.ORANGE));
		assertFalse(GunRule.canFire(Single.ORANGE, PortalColour.BLUE));
	}

	@Test
	void onlyAPlainGunResets() {
		assertTrue(GunRule.canReset(Single.NONE));
		assertFalse(GunRule.canReset(Single.BLUE));
		assertFalse(GunRule.canReset(Single.ORANGE));
	}

	@Test
	void theFurnaceGivesTheSingleOfTheLastColour() {
		assertEquals(Single.BLUE, GunRule.smelted(PortalColour.BLUE));
		assertEquals(Single.ORANGE, GunRule.smelted(PortalColour.ORANGE));
	}

	@Test
	void theLowerSlotKeepsTheMergedGun() {
		assertEquals(Optional.of(new Merge(2, 7)), GunRule.merge(slots(null, Single.NONE, Single.ORANGE, null, null, null, null, Single.BLUE)));
		assertEquals(Optional.of(new Merge(0, 3)), GunRule.merge(slots(Single.BLUE, null, null, Single.ORANGE)));
	}

	@Test
	void theFirstOfEachKindMerges() {
		assertEquals(Optional.of(new Merge(1, 4)),
			GunRule.merge(slots(null, Single.BLUE, Single.BLUE, null, Single.ORANGE, Single.ORANGE)));
	}

	@Test
	void nothingWithOnlyOneKind() {
		assertEquals(Optional.empty(), GunRule.merge(slots(Single.BLUE, Single.BLUE, Single.NONE)));
		assertEquals(Optional.empty(), GunRule.merge(slots(Single.ORANGE, null)));
		assertEquals(Optional.empty(), GunRule.merge(slots()));
	}

	@Test
	void theMergedGun() {
		assertEquals(PortalChannel.DEF, GunRule.MERGED_CHANNEL);
		assertEquals(PortalColour.BLUE, GunRule.MERGED_LAST);
	}

	private static List<Single> slots(Single... kinds) {
		return Arrays.asList(kinds);
	}
}
