package com.goodoldtimes.portalgun.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.portalgun.rule.GrabRule.Kind;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The grab key with the pack's options and with the other values of each option. */
class GrabRuleTest {
	private static final Set<String> STONE_LISTED = Set.of("minecraft:stone");

	/** The kinds a mode catches with the gun in hand. */
	private static Set<Kind> caught(int mode) {
		Set<Kind> caught = EnumSet.noneOf(Kind.class);
		for (Kind kind : Kind.values()) {
			if (GrabRule.canGrabEntity(mode, kind, false, true)) {
				caught.add(kind);
			}
		}
		return caught;
	}

	private static boolean packBlock(String id, boolean bedrock, boolean own, boolean blockEntity, boolean cube, boolean special) {
		return GrabRule.canGrabBlock(GrabRule.GRAB_BLOCK_WHITELIST, GrabRule.GRAB_BLOCK_LIST, id, bedrock, own, blockEntity, cube, special);
	}

	@Test
	void packValuesGrabOnlyAGrabbedBlock() {
		assertEquals(EnumSet.of(Kind.GRABBED_BLOCK), caught(GrabRule.GRAB_ENTITY_MODE));
		assertFalse(packBlock("minecraft:stone", false, false, false, true, false), "full cube");
		assertFalse(packBlock("minecraft:glass", false, false, false, false, true), "special block");
		assertFalse(packBlock("minecraft:furnace", false, false, true, true, false), "block entity");
		assertFalse(packBlock("minecraft:bedrock", true, false, false, true, false), "bedrock");
		assertFalse(packBlock("good-old-times:launch_plate", false, true, true, true, false), "own block");
		assertFalse(packBlock("minecraft:torch", false, false, false, false, false), "not a cube");
	}

	@Test
	void modeOneCatchesAnythingButTheExceptions() {
		assertEquals(EnumSet.of(Kind.GRABBED_BLOCK, Kind.CUBE, Kind.RADIO, Kind.TURRET, Kind.OTHER_LIVING, Kind.OTHER), caught(1));
	}

	@Test
	void modeTwoCatchesLivingThingsAndCubes() {
		assertEquals(EnumSet.of(Kind.GRABBED_BLOCK, Kind.CUBE, Kind.RADIO, Kind.TURRET, Kind.OTHER_LIVING), caught(2));
	}

	@Test
	void modeThreeCatchesCubesAndTurrets() {
		assertEquals(EnumSet.of(Kind.GRABBED_BLOCK, Kind.CUBE, Kind.TURRET), caught(3));
	}

	@Test
	void aVehicleIsNeverCaught() {
		for (Kind kind : Kind.values()) {
			assertFalse(GrabRule.canGrabEntity(1, kind, true, true), kind.name());
		}
	}

	@Test
	void onlyACubeAndTheRadioNeedNoGun() {
		for (Kind kind : Kind.values()) {
			assertEquals(kind == Kind.CUBE || kind == Kind.RADIO, GrabRule.canGrabEntity(1, kind, false, false), kind.name());
		}
		assertFalse(GrabRule.canGrabEntity(GrabRule.GRAB_ENTITY_MODE, Kind.CUBE, false, false), "the mode still decides");
	}

	@Test
	void withTheWhitelistOffAFullCubeIsLifted() {
		assertTrue(GrabRule.canGrabBlock(false, Set.of(), "minecraft:stone", false, false, false, true, false));
		assertTrue(GrabRule.canGrabBlock(false, Set.of(), "minecraft:cake", false, false, false, false, true));
		assertFalse(GrabRule.canGrabBlock(false, Set.of(), "minecraft:bedrock", true, false, false, true, false), "bedrock");
		assertFalse(GrabRule.canGrabBlock(false, Set.of(), "good-old-times:cube_vent", false, true, false, true, false), "own block");
		assertFalse(GrabRule.canGrabBlock(false, Set.of(), "minecraft:torch", false, false, false, false, false), "not a cube");
		assertFalse(GrabRule.canGrabBlock(false, STONE_LISTED, "minecraft:stone", false, false, false, true, false), "the list refuses");
		assertFalse(GrabRule.canGrabBlock(false, Set.of(), "minecraft:furnace", false, false, true, true, false), "block entity, not listed");
	}

	@Test
	void withTheWhitelistOnOnlyAListedBlockIsLifted() {
		assertTrue(GrabRule.canGrabBlock(true, STONE_LISTED, "minecraft:stone", false, false, false, true, false));
		assertFalse(GrabRule.canGrabBlock(true, STONE_LISTED, "minecraft:dirt", false, false, false, true, false));
		assertTrue(GrabRule.canGrabBlock(true, Set.of("minecraft:furnace"), "minecraft:furnace", false, false, true, true, false),
				"a listed block with a block entity");
		assertFalse(GrabRule.canGrabBlock(true, Set.of("minecraft:bedrock"), "minecraft:bedrock", true, false, false, true, false),
				"bedrock even when listed");
	}

	@Test
	void theHeldThingIsDrawnToTheHoldPoint() {
		// Stepped in jshell: eyes at (10.5, 65.62, -3.25), yaw 30, pitch 20, thing centred on (9, 64, -1).
		Point hold = GrabRule.holdPoint(10.5, 65.62, -3.25, -0.46984631039295416, -0.3420201433256687, 0.8137976813493738);
		assertEquals(9.090461068821138, hold.x(), 1.0E-9);
		assertEquals(64.593939570023, hold.y(), 1.0E-9);
		assertEquals(-0.8086069559518787, hold.z(), 1.0E-9);
		assertEquals(0.045230534410569234, GrabRule.speed(hold.x(), 9.0), 1.0E-9);
		assertEquals(0.2969697850114983, GrabRule.speed(hold.y(), 64.0), 1.0E-9);
		assertEquals(0.09569652202406065, GrabRule.speed(hold.z(), -1.0), 1.0E-9);
	}

	@Test
	void itJumpsOnlyBeyondThreeBlocks() {
		assertFalse(GrabRule.mustSnap(3.0));
		assertTrue(GrabRule.mustSnap(3.001));
	}

	@Test
	void aThrowPushesAwayAndUp() {
		// Stepped in jshell: the thing is 3 toward +x and 4 toward -z from the player.
		Point push = GrabRule.throwPush(3.0, -4.0);
		assertEquals(0.12, push.x(), 1.0E-6);
		assertEquals(0.2, push.y(), 1.0E-6);
		assertEquals(-0.16, push.z(), 1.0E-6);
		assertEquals(new Point(0.0, 0.2, 0.0), GrabRule.throwPush(0.0, 0.0));
	}

	@Test
	void aThrowPushesNoLivingThing() {
		for (Kind kind : Kind.values()) {
			boolean pushed = kind == Kind.GRABBED_BLOCK || kind == Kind.CUBE || kind == Kind.OTHER;
			assertEquals(pushed, GrabRule.pushedByThrow(kind), kind.name());
		}
	}
}
