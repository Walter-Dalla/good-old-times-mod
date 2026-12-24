package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Objects;

import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.GateStatements;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.gate.ForestryStatements;
import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.forestry.ApiaryBlockEntity;
import com.goodoldtimes.forestry.BottlerBlockEntity;
import com.goodoldtimes.forestry.CarpenterBlockEntity;
import com.goodoldtimes.forestry.CentrifugeBlockEntity;
import com.goodoldtimes.forestry.FermenterBlockEntity;
import com.goodoldtimes.forestry.ForestryBeeProducts;
import com.goodoldtimes.forestry.ForestryBees;
import com.goodoldtimes.forestry.ForestryBottling;
import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.ForestryEnergy;
import com.goodoldtimes.forestry.ForestryEngineBlockEntity;
import com.goodoldtimes.forestry.ForestryEngineKind;
import com.goodoldtimes.forestry.ForestryGear;
import com.goodoldtimes.forestry.ForestryGenerator;
import com.goodoldtimes.forestry.ForestryPlanters;
import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.MoistenerBlockEntity;
import com.goodoldtimes.forestry.PlanterBlockEntity;
import com.goodoldtimes.forestry.RainTankBlockEntity;
import com.goodoldtimes.forestry.SqueezerBlockEntity;
import com.goodoldtimes.forestry.StillBlockEntity;
import com.goodoldtimes.forestry.apiculture.ApiaryRule;
import com.goodoldtimes.forestry.apiculture.Genome;
import com.goodoldtimes.forestry.cultivation.PlanterKind;
import com.goodoldtimes.forestry.cultivation.PlanterRule;
import com.goodoldtimes.forestry.energy.BiogasEngineRule;
import com.goodoldtimes.forestry.factory.BottlerRule;
import com.goodoldtimes.forestry.factory.CarpenterRule;
import com.goodoldtimes.forestry.factory.CentrifugeRule;
import com.goodoldtimes.forestry.factory.FermenterRule;
import com.goodoldtimes.forestry.factory.MoistenerRule;
import com.goodoldtimes.forestry.factory.RainTankRule;
import com.goodoldtimes.ic2.FilledFuelCanItem;
import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Machines;
import com.goodoldtimes.ic2.Ic2Materials;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;

/**
 * In-world checks of the gate triggers of Forestry's machines: a gate on a pipe beside the machine
 * offers its triggers and reads them.
 */
public class ForestryTriggerGameTests {
	private static final BlockPos MACHINE = new BlockPos(4, 2, 4);
	private static final BlockPos PIPE = MACHINE.south();
	private static final String WATER = "minecraft:water";
	private static final String BIOMASS = "good-old-times:biomass";

	/** 16 of 64 peat is exactly a quarter; the engine has no 10 % trigger. */
	@GameTest
	public void peatEngineFuel(GameTestHelper helper) {
		ForestryEngineBlockEntity engine = machine(helper, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED), ForestryEngineBlockEntity.class);
		offers(helper, ForestryStatements.PEAT_ENGINE);
		reads(helper, ForestryStatements.LOW_FUEL_25, true);
		engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(ForestryResources.PEAT, 16));
		reads(helper, ForestryStatements.LOW_FUEL_25, true);
		engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(ForestryResources.PEAT, 17));
		reads(helper, ForestryStatements.LOW_FUEL_25, false);
		helper.succeed();
	}

	/** Bottles, which stack to 64, and water enough for one bucket of them. */
	@GameTest
	public void bottlerResourceAndWork(GameTestHelper helper) {
		BottlerBlockEntity bottler = machine(helper, ForestryBottling.BOTTLER, BottlerBlockEntity.class);
		offers(helper, ForestryStatements.RESOURCE_AND_WORK);
		resourceLimits(helper, count -> bottler.setItem(BottlerRule.EMPTY_SLOT, new ItemStack(Items.GLASS_BOTTLE, count)));
		tick(helper, bottler);
		reads(helper, ForestryStatements.HAS_WORK, false);
		bottler.rule().tank().fill(WATER, 1000, true);
		tick(helper, bottler);
		reads(helper, ForestryStatements.HAS_WORK, true);
		helper.succeed();
	}

	@GameTest
	public void centrifugeResourceAndWork(GameTestHelper helper) {
		CentrifugeBlockEntity centrifuge = machine(helper, ForestryWorkshop.CENTRIFUGE, CentrifugeBlockEntity.class);
		offers(helper, ForestryStatements.RESOURCE_AND_WORK);
		resourceLimits(helper, count -> centrifuge.setItem(CentrifugeRule.INPUT_SLOT, new ItemStack(Items.DIRT, count)));
		tick(helper, centrifuge);
		reads(helper, ForestryStatements.HAS_WORK, false);
		centrifuge.setItem(CentrifugeRule.INPUT_SLOT, new ItemStack(ForestryBeeProducts.HONEY_COMB));
		tick(helper, centrifuge);
		reads(helper, ForestryStatements.HAS_WORK, true);
		helper.succeed();
	}

	@GameTest
	public void rainTankResourceAndWork(GameTestHelper helper) {
		RainTankBlockEntity tank = machine(helper, ForestryBottling.RAIN_TANK, RainTankBlockEntity.class);
		offers(helper, ForestryStatements.RESOURCE_AND_WORK);
		resourceLimits(helper, count -> tank.setItem(RainTankRule.EMPTY_SLOT, new ItemStack(Items.GLASS_BOTTLE, count)));
		tank.rule().tank().fill(WATER, 999, true);
		reads(helper, ForestryStatements.HAS_WORK, false);
		tank.rule().tank().fill(WATER, 1, true);
		reads(helper, ForestryStatements.HAS_WORK, true);
		tank.setItem(RainTankRule.EMPTY_SLOT, ItemStack.EMPTY);
		reads(helper, ForestryStatements.HAS_WORK, false);
		helper.succeed();
	}

	@GameTest
	public void squeezerWork(GameTestHelper helper) {
		SqueezerBlockEntity squeezer = machine(helper, ForestryBrewing.SQUEEZER, SqueezerBlockEntity.class);
		offers(helper, ForestryStatements.WORK);
		tick(helper, squeezer);
		reads(helper, ForestryStatements.HAS_WORK, false);
		squeezer.setItem(0, new ItemStack(Items.APPLE));
		tick(helper, squeezer);
		reads(helper, ForestryStatements.HAS_WORK, true);
		helper.succeed();
	}

	/** A batch takes 1000 of biomass. */
	@GameTest
	public void stillWork(GameTestHelper helper) {
		StillBlockEntity still = machine(helper, ForestryBrewing.STILL, StillBlockEntity.class);
		offers(helper, ForestryStatements.WORK);
		reads(helper, ForestryStatements.HAS_WORK, false);
		still.rule().resourceTank().fill(BIOMASS, 999, true);
		reads(helper, ForestryStatements.HAS_WORK, false);
		still.rule().resourceTank().fill(BIOMASS, 1, true);
		reads(helper, ForestryStatements.HAS_WORK, true);
		helper.succeed();
	}

	/** Wood pulp, four from a log and 250 of water: the last log is the template, and the product needs room. */
	@GameTest
	public void carpenterWork(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = machine(helper, ForestryWorkshop.CARPENTER, CarpenterBlockEntity.class);
		offers(helper, ForestryStatements.WORK);
		carpenter.setItem(0, new ItemStack(Items.OAK_LOG, 2));
		reads(helper, ForestryStatements.HAS_WORK, false);
		carpenter.rule().tank().fill(WATER, 250, true);
		reads(helper, ForestryStatements.HAS_WORK, true);
		carpenter.setItem(CarpenterRule.PRODUCT_SLOT, new ItemStack(Items.DIRT, 61));
		reads(helper, ForestryStatements.HAS_WORK, false);
		carpenter.setItem(CarpenterRule.PRODUCT_SLOT, ItemStack.EMPTY);
		carpenter.setItem(0, new ItemStack(Items.OAK_LOG));
		reads(helper, ForestryStatements.HAS_WORK, false);
		carpenter.rule().armOneCraft();
		reads(helper, ForestryStatements.HAS_WORK, true);
		helper.succeed();
	}

	@GameTest
	public void fermenterFuelResourceAndWork(GameTestHelper helper) {
		FermenterBlockEntity fermenter = machine(helper, ForestryBrewing.FERMENTER, FermenterBlockEntity.class);
		offers(helper, ForestryStatements.FERMENTER);
		resourceLimits(helper, count -> fermenter.setItem(FermenterRule.SLOT_RESOURCE, new ItemStack(Items.OAK_SAPLING, count)));
		fuelLimits(helper, count -> fermenter.setItem(FermenterRule.SLOT_FUEL, new ItemStack(ForestryResources.FORESTRY_FERTILIZER, count)));
		reads(helper, ForestryStatements.HAS_WORK, false);
		fermenter.rule().resourceTank().fill(WATER, 1000, true);
		reads(helper, ForestryStatements.HAS_WORK, true);
		fermenter.setItem(FermenterRule.SLOT_FUEL, ItemStack.EMPTY);
		reads(helper, ForestryStatements.HAS_WORK, false);
		fermenter.setItem(FermenterRule.SLOT_FUEL, new ItemStack(ForestryResources.FORESTRY_FERTILIZER));
		fermenter.rule().productTank().fill(BIOMASS, FermenterRule.TANK_CAPACITY, true);
		reads(helper, ForestryStatements.HAS_WORK, false);
		helper.succeed();
	}

	/** Six stash slots of 64: 96 wheat is a quarter. A slot with anything else is not counted. */
	@GameTest
	public void moistenerFuelAndResource(GameTestHelper helper) {
		MoistenerBlockEntity moistener = machine(helper, ForestryWorkshop.MOISTENER, MoistenerBlockEntity.class);
		offers(helper, ForestryStatements.MOISTENER);
		resourceLimits(helper, count -> moistener.setItem(MoistenerRule.RESOURCE_SLOT, new ItemStack(Items.WHEAT_SEEDS, count)));
		moistener.setItem(0, new ItemStack(Items.WHEAT, 64));
		moistener.setItem(1, new ItemStack(Items.WHEAT, 32));
		reads(helper, ForestryStatements.LOW_FUEL_25, true);
		reads(helper, ForestryStatements.LOW_FUEL_10, false);
		moistener.setItem(2, new ItemStack(Items.COBBLESTONE));
		reads(helper, ForestryStatements.LOW_FUEL_25, false);
		helper.succeed();
	}

	/** Four slots of 64 for the soil and four for the germlings. */
	@GameTest
	public void planterSoilAndGermlings(GameTestHelper helper) {
		PlanterBlockEntity planter = machine(helper, ForestryPlanters.block(PlanterKind.FORESTRY_FARM), PlanterBlockEntity.class);
		offers(helper, ForestryStatements.PLANTER);
		reads(helper, ForestryStatements.LOW_SOIL_10, true);
		reads(helper, ForestryStatements.LOW_GERMLINGS_10, true);
		planter.setItem(0, new ItemStack(Items.DIRT, 64));
		reads(helper, ForestryStatements.LOW_SOIL_25, true);
		reads(helper, ForestryStatements.LOW_SOIL_10, false);
		planter.setItem(PlanterRule.SOIL_SLOTS - 1, new ItemStack(Items.DIRT));
		reads(helper, ForestryStatements.LOW_SOIL_25, false);
		reads(helper, ForestryStatements.LOW_GERMLINGS_25, true);
		planter.setItem(PlanterRule.FIRST_GERMLING_SLOT, new ItemStack(Items.WHEAT_SEEDS, 64));
		reads(helper, ForestryStatements.LOW_GERMLINGS_25, true);
		reads(helper, ForestryStatements.LOW_GERMLINGS_10, false);
		planter.setItem(PlanterRule.FIRST_WASTE_SLOT - 1, new ItemStack(Items.WHEAT_SEEDS));
		reads(helper, ForestryStatements.LOW_GERMLINGS_25, false);
		helper.succeed();
	}

	/** The peat bog plants nothing, so it only offers its soil. */
	@GameTest
	public void peatBogOffersOnlyItsSoil(GameTestHelper helper) {
		PlanterBlockEntity bog = machine(helper, ForestryPlanters.block(PlanterKind.PEAT_BOG), PlanterBlockEntity.class);
		offers(helper, ForestryStatements.PEAT_BOG);
		reads(helper, ForestryStatements.LOW_SOIL_25, true);
		bog.setItem(0, new ItemStack(Items.DIRT, 64));
		bog.setItem(1, new ItemStack(Items.DIRT));
		reads(helper, ForestryStatements.LOW_SOIL_25, false);
		helper.succeed();
	}

	/** An empty apiary misses a queen; a princess alone, a drone; with both, nothing. */
	@GameTest
	public void apiaryWithoutAQueenFiresMissingQueen(GameTestHelper helper) {
		machine(helper, ForestryBottling.BOTTLER, BottlerBlockEntity.class);
		ApiaryBlockEntity apiary = ForestryBeeKit.apiary(helper, MACHINE, ForestryBeeKit.MILD);
		offers(helper, ForestryStatements.APIARY);
		tick(helper, apiary);
		reads(helper, ForestryStatements.MISSING_QUEEN, true);
		reads(helper, ForestryStatements.MISSING_DRONE, false);
		apiary.setItem(ApiaryRule.QUEEN_SLOT, ForestryBeeKit.bee(ForestryBees.PRINCESS, Genome.template("forest")));
		tick(helper, apiary);
		reads(helper, ForestryStatements.MISSING_QUEEN, false);
		reads(helper, ForestryStatements.MISSING_DRONE, true);
		apiary.setItem(ApiaryRule.DRONE_SLOT, ForestryBeeKit.bee(ForestryBees.DRONE, Genome.template("forest")));
		tick(helper, apiary);
		reads(helper, ForestryStatements.MISSING_QUEEN, false);
		reads(helper, ForestryStatements.MISSING_DRONE, false);
		helper.succeed();
	}

	/** As in the original: a Forestry machine without fuel reads as low on it, whatever the engine on the other side holds. */
	@GameTest
	public void aMachineWithoutFuelReadsLow(GameTestHelper helper) {
		ForestryEngineBlockEntity engine = machine(helper, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED), ForestryEngineBlockEntity.class);
		engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(ForestryResources.PEAT, 64));
		helper.setBlock(PIPE.east(), Blocks.CHEST);
		reads(helper, ForestryStatements.LOW_FUEL_25, false);
		helper.setBlock(PIPE.east(), ForestryWorkshop.CARPENTER);
		reads(helper, ForestryStatements.LOW_FUEL_25, true);
		reads(helper, ForestryStatements.LOW_SOIL_25, false);
		helper.succeed();
	}

	/** One tick pours the cell into the heating tank and uses it up: no empty cell is left. */
	@GameTest
	public void biogasEngineTakesALavaCell(GameTestHelper helper) {
		helper.setBlock(MACHINE, ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		ForestryEngineBlockEntity engine = helper.getBlockEntity(MACHINE, ForestryEngineBlockEntity.class);
		engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(Ic2Materials.LAVA_CELL));
		tick(helper, engine);
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		check(helper, rule.heatingTank().amount() == 1000, "lava " + rule.heatingTank().amount());
		check(helper, engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT).isEmpty(), "left " + engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT));
		helper.succeed();
	}

	@GameTest
	public void bottlerFillsAnEmptyCellWithWater(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottler(helper, WATER, new ItemStack(Ic2Materials.EMPTY_CELL));
		check(helper, bottler.canPlaceItemThroughFace(BottlerRule.EMPTY_SLOT, new ItemStack(Ic2Materials.EMPTY_CELL), Direction.UP), "refuses the cell");
		steps(helper, bottler, 5);
		check(helper, ItemStack.matches(bottler.getItem(BottlerRule.PRODUCT_SLOT), new ItemStack(Ic2Materials.WATER_CELL)),
				"made " + bottler.getItem(BottlerRule.PRODUCT_SLOT));
		check(helper, bottler.getItem(BottlerRule.EMPTY_SLOT).isEmpty() && bottler.rule().tank().amount() == 1000, "left " + bottler.rule().tank().amount());
		helper.succeed();
	}

	/** The first step takes the cell and the water, ten count it. */
	@GameTest
	public void rainTankFillsAnEmptyCell(GameTestHelper helper) {
		helper.setBlock(MACHINE, ForestryBottling.RAIN_TANK);
		RainTankBlockEntity tank = helper.getBlockEntity(MACHINE, RainTankBlockEntity.class);
		tank.rule().tank().fill(WATER, 1000, true);
		tank.setItem(RainTankRule.EMPTY_SLOT, new ItemStack(Ic2Materials.EMPTY_CELL));
		for (int step = 0; step < 1 + RainTankRule.STEPS; step++) {
			check(helper, tank.getItem(RainTankRule.PRODUCT_SLOT).isEmpty(), "a cell before step " + step);
			check(helper, tank.rule().work(), "step " + step + " did nothing");
		}
		check(helper, ItemStack.matches(tank.getItem(RainTankRule.PRODUCT_SLOT), new ItemStack(Ic2Materials.WATER_CELL)),
				"made " + tank.getItem(RainTankRule.PRODUCT_SLOT));
		check(helper, tank.getItem(RainTankRule.EMPTY_SLOT).isEmpty() && tank.rule().tank().amount() == 0, "left " + tank.rule().tank().amount());
		helper.succeed();
	}

	/** Mead goes into a glass bottle, and the bottle of short mead pours it back and is left. */
	@GameTest
	public void bottlerFillsABottleWithMead(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottler(helper, "good-old-times:mead", new ItemStack(Items.GLASS_BOTTLE));
		steps(helper, bottler, 5);
		ItemStack made = bottler.getItem(BottlerRule.PRODUCT_SLOT);
		check(helper, ItemStack.matches(made, new ItemStack(ForestryGear.SHORT_MEAD)), "made " + made);
		check(helper, bottler.getItem(BottlerRule.EMPTY_SLOT).isEmpty() && bottler.rule().tank().amount() == 1000, "left " + bottler.rule().tank().amount());
		bottler.setItem(BottlerRule.INPUT_SLOT, made.copy());
		bottler.rule().update();
		check(helper, bottler.rule().tank().amount() == 2000 && bottler.getItem(BottlerRule.INPUT_SLOT).is(Items.GLASS_BOTTLE),
				"poured to " + bottler.rule().tank().amount() + ", left " + bottler.getItem(BottlerRule.INPUT_SLOT));
		helper.succeed();
	}

	/** Saved ten steps into a can and loaded, the bottler needs only the other ten; the can holds the creative one's value. */
	@GameTest
	public void bottlerFillsAFuelCanAcrossAReload(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottler(helper, "good-old-times:biofuel", new ItemStack(Ic2Armor.FUEL_CAN));
		steps(helper, bottler, 10);
		ServerLevel level = helper.getLevel();
		BlockEntity loaded = BlockEntity.loadStatic(bottler.getBlockPos(), bottler.getBlockState(),
				bottler.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
		level.setBlockEntity(Objects.requireNonNull(loaded));
		BottlerBlockEntity back = helper.getBlockEntity(MACHINE, BottlerBlockEntity.class);
		check(helper, back != bottler && back.rule().fillingTime() == 10, "steps left: " + back.rule().fillingTime());
		steps(helper, back, 9);
		check(helper, back.getItem(BottlerRule.PRODUCT_SLOT).isEmpty(), "a can before the twentieth step");
		steps(helper, back, 1);
		ItemStack made = back.getItem(BottlerRule.PRODUCT_SLOT);
		check(helper, ItemStack.matches(made, FilledFuelCanItem.filled(Ic2Armor.FILLED_FUEL_CAN, FilledFuelCanItem.CREATIVE_VALUE)), "made " + made);
		check(helper, FilledFuelCanItem.value(made) == 15288, "value " + FilledFuelCanItem.value(made));
		check(helper, back.getItem(BottlerRule.EMPTY_SLOT).isEmpty() && back.rule().tank().amount() == 0, "left " + back.rule().tank().amount());
		helper.succeed();
	}

	/** A filled fuel can stays in the bottler's input slot, and the biogas engine, the generator and the fermenter do not let it in. */
	@GameTest
	public void noMachineEmptiesAFuelCan(GameTestHelper helper) {
		ItemStack can = FilledFuelCanItem.filled(Ic2Armor.FILLED_FUEL_CAN, FilledFuelCanItem.CREATIVE_VALUE);
		BottlerBlockEntity bottler = bottler(helper, null, ItemStack.EMPTY);
		bottler.setItem(BottlerRule.INPUT_SLOT, can.copy());
		tick(helper, bottler);
		check(helper, bottler.rule().tank().amount() == 0 && ItemStack.matches(bottler.getItem(BottlerRule.INPUT_SLOT), can), "the bottler took the can");
		for (Block block : List.of(ForestryEnergy.block(ForestryEngineKind.BIOGAS), ForestryGenerator.BLOCK, ForestryBrewing.FERMENTER)) {
			helper.setBlock(MACHINE, block);
			Storage<ItemVariant> side = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(MACHINE), Direction.UP);
			check(helper, StorageUtil.simulateInsert(side, ItemVariant.of(can), 1, null) == 0, block + " takes the can");
		}
		helper.succeed();
	}

	/** The three bees are among what the recycler eats without ever giving scrap. */
	@GameTest
	public void recyclerMakesNoScrapOfBees(GameTestHelper helper) {
		for (Item bee : List.of(ForestryBees.QUEEN, ForestryBees.PRINCESS, ForestryBees.DRONE)) {
			check(helper, new ItemStack(bee).is(Ic2Machines.RECYCLER_BLACKLIST), bee + " makes scrap");
		}
		helper.succeed();
	}

	/** A bottler with 2000 units of the liquid and that in the slot of empty containers. */
	private static BottlerBlockEntity bottler(GameTestHelper helper, String fluid, ItemStack empty) {
		helper.setBlock(MACHINE, ForestryBottling.BOTTLER);
		BottlerBlockEntity bottler = helper.getBlockEntity(MACHINE, BottlerBlockEntity.class);
		if (fluid != null) {
			bottler.rule().tank().fill(fluid, 2000, true);
		}
		bottler.setItem(BottlerRule.EMPTY_SLOT, empty);
		return bottler;
	}

	/** Work steps, with the energy each needs. */
	private static void steps(GameTestHelper helper, BottlerBlockEntity bottler, int steps) {
		for (int step = 0; step < steps; step++) {
			bottler.rule().update();
			check(helper, bottler.rule().work(), "step " + step + " did nothing");
		}
	}

	/** Puts this many of the store's item in it, 0 for none. */
	@FunctionalInterface
	private interface Filling {
		void put(int count);
	}

	private static void resourceLimits(GameTestHelper helper, Filling filling) {
		limits(helper, ForestryStatements.LOW_RESOURCE_25, ForestryStatements.LOW_RESOURCE_10, filling);
	}

	private static void fuelLimits(GameTestHelper helper, Filling filling) {
		limits(helper, ForestryStatements.LOW_FUEL_25, ForestryStatements.LOW_FUEL_10, filling);
	}

	/** One slot of an item that stacks to 64: 6 is the last count below 10 %, 16 is exactly 25 %. It is left with 17. */
	private static void limits(GameTestHelper helper, Statements.Trigger quarter, Statements.Trigger tenth, Filling filling) {
		for (int count : new int[] {0, 6, 7, 16, 17}) {
			filling.put(count);
			reads(helper, quarter, count <= 16);
			reads(helper, tenth, count <= 6);
		}
	}

	/** The machine and, beside it, a pipe with a gate. */
	private static <T extends BlockEntity> T machine(GameTestHelper helper, Block block, Class<T> type) {
		helper.setBlock(MACHINE, block);
		helper.setBlock(PIPE, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		pipe(helper).gate().setKind(GateKind.SINGLE);
		return helper.getBlockEntity(MACHINE, type);
	}

	private static GenericPipeBlockEntity pipe(GameTestHelper helper) {
		return helper.getBlockEntity(PIPE, GenericPipeBlockEntity.class);
	}

	/** Checks the Forestry triggers the gate lists, in order, and that the inventory ones are still there. */
	private static void offers(GameTestHelper helper, List<Statements.Trigger> expected) {
		List<Statements.Trigger> offered = GateStatements.offeredTriggers(helper.getLevel(), helper.absolutePos(PIPE));
		List<Statements.Trigger> forestry = offered.stream().filter(ForestryStatements.TRIGGERS::contains).toList();
		check(helper, forestry.equals(expected), "offers " + forestry);
		check(helper, offered.contains(Statements.INVENTORY_EMPTY), "no inventory triggers among " + offered);
	}

	private static void reads(GameTestHelper helper, Statements.Trigger trigger, boolean expected) {
		check(helper, GateStatements.active(pipe(helper), trigger, ItemStack.EMPTY) == expected, trigger.id() + " is not " + expected);
	}

	/** One tick of the machine, now. */
	private static void tick(GameTestHelper helper, BlockEntity machine) {
		ServerLevel level = helper.getLevel();
		BlockState state = machine.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(level, machine.getType());
		Objects.requireNonNull(ticker).tick(level, machine.getBlockPos(), state, machine);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
