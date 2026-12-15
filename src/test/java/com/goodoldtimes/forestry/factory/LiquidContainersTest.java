package com.goodoldtimes.forestry.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.LiquidContainers.Emptied;
import com.goodoldtimes.forestry.factory.LiquidContainers.Row;

import org.junit.jupiter.api.Test;

/** The table of liquid containers and the two steps between a container and a tank. */
class LiquidContainersTest {
	private static final String WATER = "minecraft:water";
	private static final String LAVA = "minecraft:lava";
	private static final String CAN = "good-old-times:forestry_can";
	private static final String WAX = "good-old-times:wax_capsule";
	private static final String REFRACTORY = "good-old-times:refractory_capsule";

	private static Row bucket(String filled, String empty, String fluid) {
		return new Row(filled, empty, fluid, 1000, true);
	}

	private static Row can(String filled, String empty, String fluid) {
		return new Row(filled, empty, fluid, 1000, false);
	}

	private static Tank tank(int capacity, String fluid, int amount) {
		Tank tank = new Tank(capacity);
		tank.setFluid(fluid);
		tank.setAmount(amount);
		return tank;
	}

	// ForestryCore (the registered containers) and PluginBuildCraft (oil and fuel).
	@Test
	void theThirtyTwoRows() {
		assertEquals(List.of(
				bucket("minecraft:water_bucket", "minecraft:bucket", WATER),
				bucket("minecraft:lava_bucket", "minecraft:bucket", LAVA),
				bucket("minecraft:milk_bucket", "minecraft:bucket", "good-old-times:milk"),
				bucket("good-old-times:biomass_bucket", "minecraft:bucket", "good-old-times:biomass"),
				bucket("good-old-times:biofuel_bucket", "minecraft:bucket", "good-old-times:biofuel"),
				bucket("minecraft:water_bottle", "minecraft:glass_bottle", WATER),
				can("good-old-times:forestry_can_water", CAN, WATER),
				can("good-old-times:forestry_can_biomass", CAN, "good-old-times:biomass"),
				can("good-old-times:forestry_can_biofuel", CAN, "good-old-times:biofuel"),
				can("good-old-times:forestry_can_oil", CAN, "good-old-times:oil"),
				can("good-old-times:forestry_can_fuel", CAN, "good-old-times:fuel"),
				can("good-old-times:forestry_can_lava", CAN, LAVA),
				can("good-old-times:forestry_can_seed_oil", CAN, "good-old-times:seed_oil"),
				can("good-old-times:forestry_can_honey", CAN, "good-old-times:honey"),
				can("good-old-times:forestry_can_juice", CAN, "good-old-times:apple_juice"),
				can("good-old-times:wax_capsule_water", WAX, WATER),
				can("good-old-times:wax_capsule_biomass", WAX, "good-old-times:biomass"),
				can("good-old-times:wax_capsule_biofuel", WAX, "good-old-times:biofuel"),
				can("good-old-times:wax_capsule_oil", WAX, "good-old-times:oil"),
				can("good-old-times:wax_capsule_fuel", WAX, "good-old-times:fuel"),
				can("good-old-times:wax_capsule_seed_oil", WAX, "good-old-times:seed_oil"),
				can("good-old-times:wax_capsule_honey", WAX, "good-old-times:honey"),
				can("good-old-times:wax_capsule_juice", WAX, "good-old-times:apple_juice"),
				can("good-old-times:refractory_capsule_water", REFRACTORY, WATER),
				can("good-old-times:refractory_capsule_biomass", REFRACTORY, "good-old-times:biomass"),
				can("good-old-times:refractory_capsule_biofuel", REFRACTORY, "good-old-times:biofuel"),
				can("good-old-times:refractory_capsule_oil", REFRACTORY, "good-old-times:oil"),
				can("good-old-times:refractory_capsule_fuel", REFRACTORY, "good-old-times:fuel"),
				can("good-old-times:refractory_capsule_lava", REFRACTORY, LAVA),
				can("good-old-times:refractory_capsule_seed_oil", REFRACTORY, "good-old-times:seed_oil"),
				can("good-old-times:refractory_capsule_honey", REFRACTORY, "good-old-times:honey"),
				can("good-old-times:refractory_capsule_juice", REFRACTORY, "good-old-times:apple_juice")),
				LiquidContainers.ROWS);
		assertEquals(32, LiquidContainers.ROWS.size());
	}

	@Test
	void everyRowIsFoundByBothLookups() {
		for (Row row : LiquidContainers.ROWS) {
			assertSame(row, LiquidContainers.byFilled(row.filled()));
			assertSame(row, LiquidContainers.byEmpty(row.empty(), row.fluid()));
			assertTrue(LiquidContainers.isEmpty(row.empty()));
			assertFalse(LiquidContainers.isEmpty(row.filled()));
			assertTrue(LiquidContainers.holds(row.fluid()));
		}
	}

	@Test
	void whatIsNotInTheTableIsNotFound() {
		assertNull(LiquidContainers.byFilled(CAN));
		assertNull(LiquidContainers.byFilled("minecraft:potion"));
		assertNull(LiquidContainers.byFilled(null));
		assertNull(LiquidContainers.byEmpty(WAX, LAVA));
		assertNull(LiquidContainers.byEmpty("minecraft:glass_bottle", LAVA));
		assertNull(LiquidContainers.byEmpty(null, WATER));
		assertNull(LiquidContainers.byEmpty(CAN, null));
		assertFalse(LiquidContainers.isEmpty(null));
		assertFalse(LiquidContainers.holds("good-old-times:mead"));
		assertFalse(LiquidContainers.holds(null));
	}

	// Machine.replenishByContainer
	@Test
	void aBucketPoursAndLeavesItsEmptyOne() {
		Tank tank = tank(10000, null, 0);
		assertEquals(new Emptied(true, "minecraft:bucket"),
				LiquidContainers.replenish(LiquidContainers.byFilled("minecraft:water_bucket"), tank));
		assertEquals(WATER, tank.fluid());
		assertEquals(1000, tank.amount());
		assertEquals(new Emptied(true, "minecraft:glass_bottle"),
				LiquidContainers.replenish(LiquidContainers.byFilled(LiquidContainers.WATER_BOTTLE), tank));
		assertEquals(2000, tank.amount());
	}

	@Test
	void aCanOrCapsuleIsUsedUp() {
		Tank tank = tank(10000, WATER, 9000);
		assertEquals(new Emptied(true, null),
				LiquidContainers.replenish(LiquidContainers.byFilled("good-old-times:forestry_can_water"), tank));
		assertEquals(10000, tank.amount());
	}

	@Test
	void nothingPoursUnlessAllOfItFits() {
		Row can = LiquidContainers.byFilled("good-old-times:forestry_can_water");
		Tank tank = tank(10000, WATER, 9001);
		assertEquals(new Emptied(false, null), LiquidContainers.replenish(can, tank));
		assertEquals(9001, tank.amount());
	}

	@Test
	void anotherLiquidDoesNotPour() {
		Row can = LiquidContainers.byFilled("good-old-times:forestry_can_water");
		Tank tank = tank(10000, LAVA, 1);
		assertEquals(new Emptied(false, null), LiquidContainers.replenish(can, tank));
		assertEquals(LAVA, tank.fluid());
		assertEquals(1, tank.amount());
	}

	// Machine.bottleIntoContainer
	@Test
	void bottlingTakesAWholeContainer() {
		Row can = LiquidContainers.byEmpty(CAN, WATER);
		Tank tank = tank(10000, WATER, 1999);
		assertTrue(LiquidContainers.bottle(can, tank, null, 0, 64));
		assertEquals(999, tank.amount());
		assertFalse(LiquidContainers.bottle(can, tank, null, 0, 64));
		assertEquals(999, tank.amount());
	}

	@Test
	void bottlingNeedsRoomInTheOutput() {
		Row can = LiquidContainers.byEmpty(CAN, WATER);
		Tank tank = tank(10000, WATER, 5000);
		assertTrue(LiquidContainers.bottle(can, tank, can.filled(), 63, 64));
		assertFalse(LiquidContainers.bottle(can, tank, can.filled(), 64, 64));
		assertFalse(LiquidContainers.bottle(can, tank, "good-old-times:forestry_can_lava", 1, 64));
		assertEquals(4000, tank.amount());

		Row bucket = LiquidContainers.byEmpty("minecraft:bucket", WATER);
		assertFalse(LiquidContainers.bottle(bucket, tank, bucket.filled(), 1, 1));
		assertEquals(4000, tank.amount());
	}
}
