package com.goodoldtimes.redpower.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.goodoldtimes.redpower.world.PaintRule.Slot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The paint rule, with no game: which brush a can paints and when a tool runs out. */
class PaintRuleTest {
	private static final Slot NOTHING = new Slot(false, 0);
	private static final Slot OTHER_ITEM = new Slot(false, 1);
	private static final Slot ONE_BRUSH = new Slot(true, 1);
	private static final Slot TWO_BRUSHES = new Slot(true, 2);

	/** The 36 slots of a player, all empty. */
	private static List<Slot> inventory() {
		return new ArrayList<>(Collections.nCopies(36, NOTHING));
	}

	/** One use more than the original's maximum damage of 15, 15, 63 and 255, which a tool had to pass to end. */
	@Test
	void toolsLastAsManyUsesAsIn125() {
		assertEquals(16, usesUntilEmpty(PaintRule.CAN_USES), "can");
		assertEquals(16, usesUntilEmpty(PaintRule.BRUSH_USES), "brush");
		assertEquals(64, usesUntilEmpty(PaintRule.WOOL_CARD_USES), "wool card");
		assertEquals(256, usesUntilEmpty(PaintRule.DRAWPLATE_USES), "drawplate");
	}

	private static int usesUntilEmpty(int uses) {
		int count = 0;
		for (int damage = 0; damage != PaintRule.EMPTY; damage = PaintRule.afterUse(damage, uses)) {
			count++;
		}
		return count;
	}

	@Test
	void theFirstSingleBrushOfTheHotbarIsPainted() {
		List<Slot> slots = inventory();
		slots.set(0, OTHER_ITEM);
		slots.set(3, ONE_BRUSH);
		slots.set(6, ONE_BRUSH);
		assertEquals(3, PaintRule.hotbarSlotOfDryBrush(slots));
	}

	@Test
	void aStackOfTwoBrushesIsSkipped() {
		List<Slot> slots = inventory();
		slots.set(1, TWO_BRUSHES);
		assertEquals(PaintRule.NO_SLOT, PaintRule.hotbarSlotOfDryBrush(slots));
		slots.set(5, ONE_BRUSH);
		assertEquals(5, PaintRule.hotbarSlotOfDryBrush(slots));
	}

	@Test
	void onlyTheNineHotbarSlotsAreLookedAt() {
		List<Slot> slots = inventory();
		for (int index = 9; index < slots.size(); index++) {
			slots.set(index, ONE_BRUSH);
		}
		assertEquals(PaintRule.NO_SLOT, PaintRule.hotbarSlotOfDryBrush(slots));
		slots.set(8, ONE_BRUSH);
		assertEquals(8, PaintRule.hotbarSlotOfDryBrush(slots));
	}

	@Test
	void aShortListIsReadToItsEnd() {
		assertEquals(PaintRule.NO_SLOT, PaintRule.hotbarSlotOfDryBrush(List.of()));
		assertEquals(1, PaintRule.hotbarSlotOfDryBrush(List.of(OTHER_ITEM, ONE_BRUSH)));
	}

	/** The game's durability: the tool ends on the use that takes its damage to the number of uses. */
	@ParameterizedTest
	@CsvSource({"16", "64", "256"})
	void aNewToolLastsExactlyItsUses(int uses) {
		int damage = 0;
		for (int use = 1; use < uses; use++) {
			damage = PaintRule.afterUse(damage, uses);
			assertEquals(use, damage, "after use " + use);
		}
		assertEquals(PaintRule.EMPTY, PaintRule.afterUse(damage, uses), "the last use");
	}
}
