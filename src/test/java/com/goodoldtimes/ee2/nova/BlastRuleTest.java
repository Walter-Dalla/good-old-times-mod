package com.goodoldtimes.ee2.nova;

import static com.goodoldtimes.ee2.nova.BlastRule.COMBUSTION;
import static com.goodoldtimes.ee2.nova.BlastRule.NOVA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.nova.BlastRule.Cell;
import com.goodoldtimes.ee2.nova.BlastRule.Drop;
import com.goodoldtimes.ee2.nova.BlastRule.Hit;
import com.goodoldtimes.ee2.nova.BlastRule.Loot;
import com.goodoldtimes.ee2.nova.BlastRule.Point;
import org.junit.jupiter.api.Test;

/** The numbers come from the original's own explosions, run by the oracle case {@code ee2-blast}. */
class BlastRuleTest {
	private static final Point CENTRE = new Point(0.5, 100.5, 0.5);

	/** An endless mass of one block. */
	private record Mass(float resistance, float resistanceInPlace) implements BlastWorld {
		@Override
		public boolean loaded(int x, int y, int z) {
			return true;
		}

		@Override
		public boolean air(int x, int y, int z) {
			return false;
		}

		@Override
		public float resistance(int x, int y, int z) {
			return resistance;
		}

		@Override
		public float resistanceInPlace(int x, int y, int z) {
			return resistanceInPlace;
		}
	}

	private static int blocks(BlastKind kind, float size, float resistance, float inPlace) {
		return BlastRule.destroyed(kind, size, CENTRE, new Mass(resistance, inPlace), () -> 0.5F).size();
	}

	@Test
	void theSizes() {
		assertEquals(8, BlastRule.CATALYST_SIZE);
		assertEquals(16, BlastRule.CATACLYSM_SIZE);
		assertEquals(4, BlastRule.ARMOR_SIZE);
		assertEquals(1, BlastRule.lensSize(0));
		assertEquals(3, BlastRule.lensSize(3));
		assertEquals(5, BlastRule.lensSize(6));
	}

	@Test
	void whatEachDestroysInStoneAndObsidian() {
		assertEquals(27, blocks(NOVA, BlastRule.CATALYST_SIZE, 6, 6));
		assertEquals(117, blocks(NOVA, BlastRule.CATACLYSM_SIZE, 6, 6));
		assertEquals(0, blocks(NOVA, BlastRule.CATALYST_SIZE, 1200, 1200));
		assertEquals(823, blocks(COMBUSTION, BlastRule.ARMOR_SIZE, 6, 6));
		assertEquals(27, blocks(COMBUSTION, BlastRule.lensSize(0), 6, 6));
		assertEquals(413, blocks(COMBUSTION, BlastRule.lensSize(3), 6, 6));
		assertEquals(1551, blocks(COMBUSTION, BlastRule.lensSize(6), 6, 6));
		assertEquals(0, blocks(COMBUSTION, BlastRule.ARMOR_SIZE, 1200, 1200));
	}

	@Test
	void aMatterBlockDoesNotStandInTheWay() {
		assertEquals(1, blocks(NOVA, BlastRule.CATALYST_SIZE, 0, 1_000_000));
		assertEquals(823, blocks(COMBUSTION, BlastRule.ARMOR_SIZE, 0, 1_000_000));
		assertTrue(BlastRule.UNDECLARED.contains("good-old-times:dark_matter_block"));
	}

	@Test
	void nothingIsDestroyedWhereTheWorldIsNotLoaded() {
		BlastWorld half = new BlastWorld() {
			@Override
			public boolean loaded(int x, int y, int z) {
				return x < 0;
			}

			@Override
			public boolean air(int x, int y, int z) {
				return true;
			}

			@Override
			public float resistance(int x, int y, int z) {
				throw new AssertionError("asked of the air");
			}

			@Override
			public float resistanceInPlace(int x, int y, int z) {
				throw new AssertionError("asked of the air");
			}
		};
		List<Cell> cells = BlastRule.destroyed(NOVA, 2, CENTRE, half, () -> 0.5F);
		assertFalse(cells.isEmpty());
		assertTrue(cells.stream().allMatch(cell -> cell.x() < 0));
	}

	@Test
	void aNovaPushesWithoutHurting() {
		// Reach 16 x 1.7 = 27.2; at 13.6 blocks, half of the way, half of the push.
		Hit hit = BlastRule.hit(NOVA, BlastRule.CATACLYSM_SIZE, CENTRE, new Point(14.1, 100.5, 0.5), 1);
		assertEquals(0.5, hit.x(), 1e-6);
		assertEquals(0, hit.y());
		assertEquals(0, hit.damage());
		assertNull(BlastRule.hit(NOVA, BlastRule.CATACLYSM_SIZE, CENTRE, new Point(28, 100.5, 0.5), 1));
	}

	@Test
	void aCombustionHurtsByTheDistanceAndTheExposure() {
		// Reach 4 x 2 = 8: at 4 blocks the force is 0.5, and (0.25 + 0.5) / 2 x 8 x 8 + 1 = 25.
		Point entity = new Point(0.5, 104.5, 0.5);
		Hit hit = BlastRule.hit(COMBUSTION, BlastRule.ARMOR_SIZE, CENTRE, entity, 1);
		assertEquals(new Hit(0, 0.5, 0, 25), hit);
		assertEquals(new Hit(0, 0, 0, 1), BlastRule.hit(COMBUSTION, BlastRule.ARMOR_SIZE, CENTRE, entity, 0));
		assertEquals(new Hit(0, 0, 0, 65), BlastRule.hit(COMBUSTION, BlastRule.ARMOR_SIZE, CENTRE, CENTRE, 1));
		assertNull(BlastRule.hit(COMBUSTION, BlastRule.ARMOR_SIZE, CENTRE, new Point(0.5, 109, 0.5), 1));
	}

	@Test
	void theBallAppearsWhereTheOwnerIs() {
		assertEquals(CENTRE, BlastRule.ballAt(CENTRE, null));
		assertEquals(new Point(-3, 65, 7), BlastRule.ballAt(CENTRE, new Point(-2.5, 65.62, 7.9)));
	}

	@Test
	void whatPassesSixtyFourStacksFallsOnTheGround() {
		List<Drop> drops = new ArrayList<>();
		for (int i = 0; i < 64; i++) {
			drops.add(new Drop("item" + i, 60, 64));
		}
		drops.add(new Drop("item3", 10, 64));
		drops.add(new Drop("late", 2, 64));
		Loot loot = BlastRule.loot(drops);
		assertEquals(64, loot.ball().size());
		assertEquals(new Drop("item3", 64, 64), loot.ball().get(3));
		assertEquals(List.of(new Drop("item3", 6, 64), new Drop("late", 2, 64)), loot.ground());
	}
}
