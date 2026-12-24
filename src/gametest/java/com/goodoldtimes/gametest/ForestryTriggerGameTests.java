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
import com.goodoldtimes.forestry.factory.BottlerRule;
import com.goodoldtimes.forestry.factory.CarpenterRule;
import com.goodoldtimes.forestry.factory.CentrifugeRule;
import com.goodoldtimes.forestry.factory.FermenterRule;
import com.goodoldtimes.forestry.factory.MoistenerRule;
import com.goodoldtimes.forestry.factory.RainTankRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
