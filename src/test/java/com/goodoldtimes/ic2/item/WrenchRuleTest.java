package com.goodoldtimes.ic2.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.item.WrenchRule.Act;
import com.goodoldtimes.ic2.item.WrenchRule.Click;
import com.goodoldtimes.ic2.item.WrenchRule.Kind;
import com.goodoldtimes.ic2.item.WrenchRule.Target;
import com.goodoldtimes.ic2.item.WrenchRule.Wrench;
import org.junit.jupiter.api.Test;

/** The wrench: faces, costs, chances. */
class WrenchRuleTest {
	@Test
	void theClickedFaceIsAskedAndSneakingAsksTheOpposite() {
		for (EuSide clicked : EuSide.values()) {
			assertEquals(clicked, WrenchRule.face(clicked, EuSide.NORTH, false, false));
			assertEquals(clicked.opposite(), WrenchRule.face(clicked, EuSide.NORTH, true, false));
		}
		assertEquals(EuSide.UP, WrenchRule.face(EuSide.DOWN, EuSide.EAST, true, false));
		assertEquals(EuSide.WEST, WrenchRule.face(EuSide.EAST, EuSide.EAST, true, false));
	}

	@Test
	void altStepsFromTheCurrentFacingInBothDirections() {
		assertEquals(EuSide.UP, WrenchRule.face(EuSide.SOUTH, EuSide.DOWN, false, true));
		assertEquals(EuSide.DOWN, WrenchRule.face(EuSide.SOUTH, EuSide.EAST, false, true));
		assertEquals(EuSide.EAST, WrenchRule.face(EuSide.SOUTH, EuSide.DOWN, true, true));
		assertEquals(EuSide.NORTH, WrenchRule.face(EuSide.SOUTH, EuSide.SOUTH, true, true));
	}

	@Test
	void costsOfEachActForBothWrenches() {
		assertEquals(1, WrenchRule.cost(Wrench.PLAIN, Act.TURN));
		assertEquals(10, WrenchRule.cost(Wrench.PLAIN, Act.REMOVE));
		assertEquals(50, WrenchRule.cost(Wrench.ELECTRIC, Act.TURN));
		assertEquals(500, WrenchRule.cost(Wrench.ELECTRIC, Act.REMOVE));
		assertEquals(10000, WrenchRule.cost(Wrench.ELECTRIC, Act.LOSSLESS_REMOVE));
		assertEquals(160, WrenchRule.PLAIN_USES);
		assertEquals(12000, WrenchRule.ELECTRIC_CAPACITY);
		assertEquals(250, WrenchRule.ELECTRIC_LIMIT);
		assertEquals(1, WrenchRule.ELECTRIC_TIER);
	}

	@Test
	void thePlainWrenchAlwaysPaysAndTheElectricNeedsTheWholeAmount() {
		assertTrue(WrenchRule.canPay(Wrench.PLAIN, Act.REMOVE, 0));
		assertFalse(WrenchRule.canPay(Wrench.ELECTRIC, Act.TURN, 49));
		assertTrue(WrenchRule.canPay(Wrench.ELECTRIC, Act.TURN, 50));
		assertFalse(WrenchRule.canPay(Wrench.ELECTRIC, Act.REMOVE, 499));
		assertTrue(WrenchRule.canPay(Wrench.ELECTRIC, Act.REMOVE, 500));
	}

	@Test
	void chancesOfTheBlocks() {
		assertEquals(0.9f, Target.GENERATOR.dropChance());
		assertEquals(0.9f, Target.GEOTHERMAL_GENERATOR.dropChance());
		assertEquals(0.9f, Target.WATER_MILL.dropChance());
		assertEquals(0.9f, Target.SOLAR_PANEL.dropChance());
		assertEquals(0.9f, Target.WIND_MILL.dropChance());
		for (Target t : new Target[] {Target.MACERATOR, Target.EXTRACTOR, Target.COMPRESSOR, Target.RECYCLER,
				Target.CANNING_MACHINE}) {
			assertEquals(0.85f, t.dropChance(), t.name());
		}
		assertEquals(0.8f, Target.INDUCTION_FURNACE.dropChance());
		assertEquals(0.7f, Target.MASS_FABRICATOR.dropChance());
		for (Target t : new Target[] {Target.BATBOX, Target.MFE, Target.MFSU, Target.LV_TRANSFORMER,
				Target.MV_TRANSFORMER, Target.HV_TRANSFORMER, Target.IRON_FURNACE, Target.ELECTRIC_FURNACE,
				Target.ELECTROLYZER}) {
			assertEquals(1.0f, t.dropChance(), t.name());
		}
		assertFalse(Target.CABLE.removable());
	}

	@Test
	void newDeviceTargetsFollowTheOriginalFlags() {
		for (Target t : new Target[] {Target.PUMP, Target.MINER, Target.TELEPORTER, Target.TESLA_COIL,
				Target.MAGNETIZER, Target.TERRAFORMER, Target.CROPMATRON, Target.PERSONAL_SAFE,
				Target.TRADE_O_MAT}) {
			assertFalse(t.turns(), t.name());
			assertTrue(t.removable(), t.name());
			assertEquals(1.0f, t.dropChance(), t.name());
		}
		for (Target t : new Target[] {Target.NUCLEAR_REACTOR, Target.REACTOR_CHAMBER}) {
			assertFalse(t.turns(), t.name());
			assertTrue(t.removable(), t.name());
			assertEquals(0.8f, t.dropChance(), t.name());
		}
	}

	@Test
	void addonTargetsAreRemovedAlwaysWhole() {
		for (Target t : new Target[] {Target.ROTARY_MACERATOR, Target.SINGULARITY_COMPRESSOR,
				Target.CENTRIFUGE_EXTRACTOR, Target.LV_SOLAR_ARRAY, Target.MV_SOLAR_ARRAY, Target.HV_SOLAR_ARRAY}) {
			assertTrue(t.removable(), t.name());
			assertEquals(1.0f, t.dropChance(), t.name());
		}
	}

	@Test
	void advancedMachinesTurnOnlyToTheOtherHorizontalFaces() {
		EuSide[] horizontal = {EuSide.NORTH, EuSide.SOUTH, EuSide.WEST, EuSide.EAST};
		for (Target t : new Target[] {Target.ROTARY_MACERATOR, Target.SINGULARITY_COMPRESSOR,
				Target.CENTRIFUGE_EXTRACTOR}) {
			assertEquals(WrenchRule.Turn.HORIZONTAL, t.turn(), t.name());
			assertTrue(t.turns(), t.name());
			for (EuSide facing : horizontal) {
				for (EuSide wanted : horizontal) {
					assertEquals(facing != wanted, t.canTurn(facing, wanted), t.name() + " " + facing + "→" + wanted);
				}
				assertFalse(t.canTurn(facing, EuSide.UP), t.name());
				assertFalse(t.canTurn(facing, EuSide.DOWN), t.name());
			}
		}
		// A click on top asks for UP: refused as a turn, so the machine comes out whole.
		assertEquals(new Click(Kind.REMOVE, EuSide.UP, true, 10), WrenchRule.click(Wrench.PLAIN, 0, false,
				Target.ROTARY_MACERATOR, EuSide.UP, EuSide.NORTH, false, false, 0.99f));
		assertEquals(new Click(Kind.TURN, EuSide.EAST, false, 1), WrenchRule.click(Wrench.PLAIN, 0, false,
				Target.CENTRIFUGE_EXTRACTOR, EuSide.EAST, EuSide.NORTH, false, false, 0.99f));
	}

	@Test
	void solarArraysNeverTurn() {
		for (Target t : new Target[] {Target.LV_SOLAR_ARRAY, Target.MV_SOLAR_ARRAY, Target.HV_SOLAR_ARRAY}) {
			assertEquals(WrenchRule.Turn.NONE, t.turn(), t.name());
			assertFalse(t.turns(), t.name());
			for (EuSide facing : EuSide.values()) {
				for (EuSide wanted : EuSide.values()) {
					assertFalse(t.canTurn(facing, wanted), t.name());
				}
			}
		}
		assertEquals(new Click(Kind.REMOVE, EuSide.WEST, true, 10), WrenchRule.click(Wrench.PLAIN, 0, false,
				Target.HV_SOLAR_ARRAY, EuSide.WEST, EuSide.NORTH, false, false, 0.99f));
	}

	@Test
	void existingTargetsKeepTheirTurnMode() {
		assertEquals(WrenchRule.Turn.ANY_FACE, Target.BATBOX.turn());
		assertEquals(WrenchRule.Turn.ANY_FACE, Target.HV_TRANSFORMER.turn());
		assertEquals(WrenchRule.Turn.NONE, Target.MACERATOR.turn());
		assertEquals(WrenchRule.Turn.NONE, Target.CABLE.turn());
	}

	@Test
	void onlyStorageAndTransformersTurnAndNeverToTheCurrentFace() {
		assertTrue(Target.BATBOX.canTurn(EuSide.NORTH, EuSide.UP));
		assertFalse(Target.BATBOX.canTurn(EuSide.NORTH, EuSide.NORTH));
		assertTrue(Target.HV_TRANSFORMER.canTurn(EuSide.DOWN, EuSide.EAST));
		assertFalse(Target.MACERATOR.canTurn(EuSide.NORTH, EuSide.SOUTH));
		assertFalse(Target.GENERATOR.canTurn(EuSide.NORTH, EuSide.SOUTH));
		assertFalse(Target.CABLE.canTurn(EuSide.NORTH, EuSide.SOUTH));
	}

	@Test
	void aBatBoxTurnsToTheClickedFaceForOneUse() {
		Click click = WrenchRule.click(Wrench.PLAIN, 0, false, Target.BATBOX, EuSide.UP, EuSide.NORTH, false,
				false, 0.5f);
		assertEquals(new Click(Kind.TURN, EuSide.UP, false, 1), click);
	}

	@Test
	void clickingTheOutputFaceRemovesTheMfeWhole() {
		Click click = WrenchRule.click(Wrench.ELECTRIC, 12000, false, Target.MFE, EuSide.WEST, EuSide.WEST, false,
				false, 0.99f);
		assertEquals(new Click(Kind.REMOVE, EuSide.WEST, true, 500), click);
	}

	@Test
	void aMachineIsRemovedWithItsChance() {
		assertTrue(WrenchRule.click(Wrench.PLAIN, 0, false, Target.MACERATOR, EuSide.UP, EuSide.NORTH, false,
				false, 0.85f).wholeBlock());
		Click lost = WrenchRule.click(Wrench.PLAIN, 0, false, Target.MACERATOR, EuSide.UP, EuSide.NORTH, false,
				false, 0.86f);
		assertEquals(new Click(Kind.REMOVE, EuSide.UP, false, 10), lost);
	}

	@Test
	void losslessModeAlwaysGivesTheBlockOrRefusesWithoutEnergy() {
		assertEquals(new Click(Kind.REMOVE, EuSide.UP, true, 10000), WrenchRule.click(Wrench.ELECTRIC, 10000,
				true, Target.MASS_FABRICATOR, EuSide.UP, EuSide.NORTH, false, false, 0.99f));
		assertEquals(new Click(Kind.NOT_ENOUGH_ENERGY, EuSide.UP, false, 0), WrenchRule.click(Wrench.ELECTRIC,
				9999, true, Target.MASS_FABRICATOR, EuSide.UP, EuSide.NORTH, false, false, 0.0f));
		// A block with chance 1 never asks for the lossless price.
		assertEquals(new Click(Kind.REMOVE, EuSide.NORTH, true, 500), WrenchRule.click(Wrench.ELECTRIC, 600,
				true, Target.BATBOX, EuSide.NORTH, EuSide.NORTH, false, false, 0.99f));
	}

	@Test
	void thePlainWrenchIgnoresTheLosslessFlag() {
		assertEquals(new Click(Kind.REMOVE, EuSide.UP, false, 10), WrenchRule.click(Wrench.PLAIN, 0, true,
				Target.MASS_FABRICATOR, EuSide.UP, EuSide.NORTH, false, false, 0.71f));
	}

	@Test
	void nothingHappensWithoutEnergyOrOnACable() {
		assertEquals(Kind.NONE, WrenchRule.click(Wrench.ELECTRIC, 49, false, Target.BATBOX, EuSide.UP,
				EuSide.NORTH, false, false, 0.0f).kind());
		assertEquals(Kind.NONE, WrenchRule.click(Wrench.ELECTRIC, 499, false, Target.MACERATOR, EuSide.UP,
				EuSide.NORTH, false, false, 0.0f).kind());
		assertEquals(new Click(Kind.NONE, EuSide.UP, false, 0), WrenchRule.click(Wrench.PLAIN, 0, false,
				Target.CABLE, EuSide.UP, EuSide.NORTH, false, false, 0.0f));
	}
}
