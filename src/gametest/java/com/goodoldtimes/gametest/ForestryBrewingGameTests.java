package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.FactoryMachineBlockEntity;
import com.goodoldtimes.forestry.FermenterBlockEntity;
import com.goodoldtimes.forestry.FermenterMenu;
import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryError;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.forestry.ForestryRecipes;
import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.SqueezerBlockEntity;
import com.goodoldtimes.forestry.SqueezerMenu;
import com.goodoldtimes.forestry.StillBlockEntity;
import com.goodoldtimes.forestry.StillMenu;
import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.FermenterRule;
import com.goodoldtimes.forestry.factory.SqueezerRule;
import com.goodoldtimes.forestry.factory.StillRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * In-world checks of Forestry's fermenter, still and squeezer, over the recipes the mod ships. Each
 * test ticks its machine as often as it needs within one game tick ({@link #run}).
 */
public class ForestryBrewingGameTests {
	private static final BlockPos MACHINE = new BlockPos(2, 2, 2);
	private static final long UNIT = FactoryMachineBlockEntity.DROPLETS_PER_UNIT;
	/** Work steps of a sapling with fertilizer: one takes the sapling, one the fertilizer, fifteen ferment. */
	private static final int SAPLING_STEPS = 17;
	/** Work steps of a batch in the still: one takes the bucket of biomass, a hundred distil it. */
	private static final int STILL_STEPS = 101;
	/** Work steps of every squeezer recipe the mod ships. */
	private static final int SQUEEZER_STEPS = 10;

	/** The class is registered and the game runs it. */
	@GameTest
	public void shellLoads(GameTestHelper helper) {
		helper.succeed();
	}

	/** A sapling, one fertilizer and water: 17 steps of exactly 80 MJ turn 840 water into 840 biomass, and then it rests. */
	@GameTest
	public void fermenterMakesBiomassFromASaplingAndFertilizer(GameTestHelper helper) {
		FermenterBlockEntity fermenter = fermenter(helper, Fluids.WATER, 1000, Items.BIRCH_SAPLING, 1, ForestryResources.FORESTRY_FERTILIZER);
		MjReceiver receiver = BuildCraftEnergy.MJ.find(helper.getLevel(), fermenter.getBlockPos(), null);
		check(helper, receiver != null && receiver.minReceived() == 5 && receiver.maxReceived() == 80, "the MJ receiver");
		fermenter.mj().setStored(79.0F);
		run(helper, fermenter, 3);
		checkSlot(helper, fermenter, FermenterRule.SLOT_RESOURCE, Items.BIRCH_SAPLING, 1);
		checkSteps(helper, fermenter, SAPLING_STEPS, 80.0F);
		checkTank(helper, fermenter.resourceTank(), Fluids.WATER, 160);
		checkTank(helper, fermenter.productTank(), ForestryFluids.BIOMASS, 840);
		check(helper, fermenter.getItem(FermenterRule.SLOT_RESOURCE).isEmpty(), "the sapling stayed");
		check(helper, fermenter.getItem(FermenterRule.SLOT_FUEL).isEmpty(), "the fertilizer stayed");
		check(helper, fermenter.rule().fuelBurnTime() == 185, "fertilizer steps left " + fermenter.rule().fuelBurnTime());
		check(helper, poweredStep(helper, fermenter) == 0.0F, "a step with nothing to do used MJ");
		helper.succeed();
	}

	/** Apple juice gives half as much again: 1260 biomass of 840 juice, in the same steps; honey likewise. */
	@GameTest
	public void juiceFermentsOneAndAHalfTimes(GameTestHelper helper) {
		for (Fluid liquid : new Fluid[] {ForestryFluids.APPLE_JUICE, ForestryFluids.HONEY}) {
			FermenterBlockEntity fermenter = fermenter(helper, liquid, 1000, Items.OAK_SAPLING, 1, ForestryResources.FORESTRY_FERTILIZER);
			checkSteps(helper, fermenter, SAPLING_STEPS, 80.0F);
			checkTank(helper, fermenter.resourceTank(), liquid, 160);
			checkTank(helper, fermenter.productTank(), ForestryFluids.BIOMASS, 1260);
		}
		helper.succeed();
	}

	/** Without fertilizer the sapling is taken and nothing ferments; with mulch it ends 18 steps later. */
	@GameTest
	public void fermenterNeedsFuel(GameTestHelper helper) {
		FermenterBlockEntity fermenter = fermenter(helper, Fluids.WATER, 1000, Items.OAK_SAPLING, 1, Items.BONE_MEAL);
		checkSteps(helper, fermenter, 1, 80.0F);
		for (int step = 0; step < 3; step++) {
			check(helper, poweredStep(helper, fermenter) == 0.0F, "worked without fertilizer");
		}
		check(helper, fermenter.productTank().amount() == 0, "biomass without fertilizer");
		checkSlot(helper, fermenter, FermenterRule.SLOT_FUEL, Items.BONE_MEAL, 1);
		fermenter.setItem(FermenterRule.SLOT_FUEL, new ItemStack(ForestryRecipes.MULCH));
		checkSteps(helper, fermenter, 18, 80.0F);
		checkTank(helper, fermenter.productTank(), ForestryFluids.BIOMASS, 816);
		check(helper, poweredStep(helper, fermenter) == 0.0F, "a step with nothing to do used MJ");
		helper.succeed();
	}

	/** The step that fills the product tank loses what does not fit; then it waits, using nothing, until there is room. */
	@GameTest
	public void fermenterStopsAtAFullProductTank(GameTestHelper helper) {
		FermenterBlockEntity fermenter = fermenter(helper, Fluids.WATER, 1000, Items.OAK_SAPLING, 1, ForestryResources.FORESTRY_FERTILIZER);
		fill(fermenter.productTank(), ForestryFluids.BIOMASS, FermenterRule.TANK_CAPACITY - 10);
		checkSteps(helper, fermenter, 3, 80.0F);
		checkTank(helper, fermenter.productTank(), ForestryFluids.BIOMASS, FermenterRule.TANK_CAPACITY);
		for (int step = 0; step < 3; step++) {
			check(helper, poweredStep(helper, fermenter) == 0.0F, "worked with the product tank full");
		}
		checkTank(helper, fermenter.resourceTank(), Fluids.WATER, 944);
		check(helper, fermenter.rule().fermentationTime() == 744, "units left " + fermenter.rule().fermentationTime());
		fermenter.productTank().setAmount(0);
		checkSteps(helper, fermenter, 1, 80.0F);
		checkTank(helper, fermenter.productTank(), ForestryFluids.BIOMASS, 56);
		helper.succeed();
	}

	/**
	 * Saved seven steps into a batch with juice, a new fermenter ends it in the ten steps left with
	 * the batch's own modifier, and takes no second sapling for it.
	 */
	@GameTest
	public void fermenterFieldsSurviveSaveAndLoad(GameTestHelper helper) {
		FermenterBlockEntity fermenter = fermenter(helper, ForestryFluids.APPLE_JUICE, 2000, Items.OAK_SAPLING, 2,
				ForestryResources.FORESTRY_FERTILIZER);
		checkSteps(helper, fermenter, 7, 80.0F);
		fermenter.mj().setStored(55.5F);
		FermenterBlockEntity back = reloaded(helper, fermenter, FermenterBlockEntity.class);
		check(helper, back.mj().stored() == 55.5F, "MJ " + back.mj().stored());
		settle(helper, back);
		checkTank(helper, back.resourceTank(), ForestryFluids.APPLE_JUICE, 1720);
		checkTank(helper, back.productTank(), ForestryFluids.BIOMASS, 420);
		FermenterRule rule = back.rule();
		check(helper, new FermenterRule.Recipe(800, 1.5F, "good-old-times:biomass").equals(rule.batch()), "batch " + rule.batch());
		check(helper, rule.fermentationTime() == 520 && rule.fermentationTotalTime() == 800,
				"units " + rule.fermentationTime() + " of " + rule.fermentationTotalTime());
		check(helper, rule.fuelBurnTime() == 195 && rule.fuelTotalTime() == 200 && rule.fuelCurrentFerment() == 56,
				"fertilizer " + rule.fuelBurnTime() + " of " + rule.fuelTotalTime() + " at " + rule.fuelCurrentFerment());
		for (int step = 0; step < 10; step++) {
			check(helper, rule.batch() != null, "the batch ended " + step + " steps after the load");
			check(helper, poweredStep(helper, back) == 80.0F, "step " + step + " after the load");
		}
		check(helper, rule.batch() == null, "the batch goes on 10 steps after the load");
		checkTank(helper, back.productTank(), ForestryFluids.BIOMASS, 1260);
		checkSlot(helper, back, FermenterRule.SLOT_RESOURCE, Items.OAK_SAPLING, 1);

		FermenterBlockEntity idle = reloaded(helper, back, FermenterBlockEntity.class);
		check(helper, idle.rule().batch() == null, "a batch out of nothing: " + idle.rule().batch());
		helper.succeed();
	}

	/** The screen's menu reads back both tanks with their fluids and the four counts; the filled slot takes nothing by hand. */
	@GameTest
	public void fermenterMenuValuesAreReadBack(GameTestHelper helper) {
		FermenterBlockEntity fermenter = place(helper, ForestryBrewing.FERMENTER, FermenterBlockEntity.class);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		FermenterMenu menu = FermenterMenu.server(0, player.getInventory(), fermenter);
		check(helper, menu.tankFluid(0) == null && menu.tankFluid(1) == null, "new tanks read " + menu.tankFluid(0) + ", " + menu.tankFluid(1));
		fill(fermenter.resourceTank(), ForestryFluids.HONEY, 10000);
		fill(fermenter.productTank(), ForestryFluids.BIOMASS, 4321);
		fermenter.rule().restore(null, 520, 800, 195, 250, 48);
		checkMenuTank(helper, menu.tankAmount(0), menu.tankFluid(0), ForestryFluids.HONEY, 10000);
		checkMenuTank(helper, menu.tankAmount(1), menu.tankFluid(1), ForestryFluids.BIOMASS, 4321);
		check(helper, menu.fuelBurnTime() == 195, "fertilizer steps left " + menu.fuelBurnTime());
		check(helper, menu.fuelTotalTime() == 250, "fertilizer steps " + menu.fuelTotalTime());
		check(helper, menu.fermentationTime() == 520, "units left " + menu.fermentationTime());
		check(helper, menu.fermentationTotalTime() == 800, "units " + menu.fermentationTotalTime());
		check(helper, menu.error() == ForestryError.OK, "error " + menu.error());
		check(helper, FermenterMenu.client(0, player.getInventory()).slots.size() == menu.slots.size(), "the client has other slots");
		for (int slot = 0; slot < FermenterRule.SLOTS; slot++) {
			check(helper, menu.getSlot(slot).mayPlace(new ItemStack(Items.COBBLESTONE)) == (slot != FermenterRule.SLOT_CAN_OUTPUT),
					"slot " + slot + " by hand");
		}
		helper.succeed();
	}

	/** From every face each item goes only to the slot it serves, and only the filled containers come out. */
	@GameTest
	public void fermenterAutomationSortsItemsToTheirSlots(GameTestHelper helper) {
		FermenterBlockEntity fermenter = place(helper, ForestryBrewing.FERMENTER, FermenterBlockEntity.class);
		for (Direction side : Direction.values()) {
			checkGoesTo(helper, fermenter, side, Items.OAK_SAPLING, FermenterRule.SLOT_RESOURCE);
			checkGoesTo(helper, fermenter, side, ForestryResources.FORESTRY_FERTILIZER, FermenterRule.SLOT_FUEL);
			checkGoesTo(helper, fermenter, side, ForestryContainers.CAN, FermenterRule.SLOT_CAN_INPUT);
			checkGoesTo(helper, fermenter, side, filledCan(Fluids.WATER), FermenterRule.SLOT_FILLED_INPUT);
			checkRefused(helper, fermenter, side, filledCan(Fluids.LAVA));
			checkRefused(helper, fermenter, side, Items.COBBLESTONE);
			checkOnlyGivesFrom(helper, fermenter, side, FermenterRule.SLOT_CAN_OUTPUT);
		}
		helper.succeed();
	}

	/** From every face a liquid of some recipe goes into the resource tank, any other is refused, and only the product comes out. */
	@GameTest
	public void fermenterPipesFillRecipeLiquidsAndDrainTheProduct(GameTestHelper helper) {
		FermenterBlockEntity fermenter = place(helper, ForestryBrewing.FERMENTER, FermenterBlockEntity.class);
		for (Direction side : Direction.values()) {
			fill(fermenter.productTank(), ForestryFluids.BIOMASS, 500);
			for (Fluid liquid : new Fluid[] {Fluids.WATER, ForestryFluids.APPLE_JUICE, ForestryFluids.HONEY}) {
				fermenter.resourceTank().setAmount(0);
				checkPipeFills(helper, fermenter, side, liquid, 10000);
				checkTank(helper, fermenter.resourceTank(), liquid, 10000);
			}
			fermenter.resourceTank().setAmount(0);
			for (Fluid liquid : new Fluid[] {Fluids.LAVA, ForestryFluids.BIOMASS}) {
				checkPipeFills(helper, fermenter, side, liquid, 0);
			}
			fill(fermenter.resourceTank(), Fluids.WATER, 700);
			checkPipeFills(helper, fermenter, side, ForestryFluids.HONEY, 0);
			checkOnlyTheProductDrains(helper, fermenter, side, Fluids.WATER, ForestryFluids.BIOMASS);
		}
		helper.succeed();
	}

	/** Without MJ a filled can is used up, a bucket leaves the empty one, and the biomass goes into a can. */
	@GameTest
	public void fermenterPoursAndFillsContainers(GameTestHelper helper) {
		FermenterBlockEntity fermenter = place(helper, ForestryBrewing.FERMENTER, FermenterBlockEntity.class);
		fermenter.setItem(FermenterRule.SLOT_FILLED_INPUT, new ItemStack(filledCan(Fluids.WATER), 2));
		run(helper, fermenter, 1);
		checkTank(helper, fermenter.resourceTank(), Fluids.WATER, 1000);
		checkSlot(helper, fermenter, FermenterRule.SLOT_FILLED_INPUT, filledCan(Fluids.WATER), 1);
		fermenter.setItem(FermenterRule.SLOT_FILLED_INPUT, new ItemStack(Items.WATER_BUCKET));
		run(helper, fermenter, 1);
		checkTank(helper, fermenter.resourceTank(), Fluids.WATER, 2000);
		checkSlot(helper, fermenter, FermenterRule.SLOT_FILLED_INPUT, Items.BUCKET, 1);
		fermenter.resourceTank().setAmount(0);
		fermenter.setItem(FermenterRule.SLOT_FILLED_INPUT, new ItemStack(Items.LAVA_BUCKET));
		fill(fermenter.productTank(), ForestryFluids.BIOMASS, 1200);
		fermenter.setItem(FermenterRule.SLOT_CAN_INPUT, new ItemStack(ForestryContainers.CAN));
		run(helper, fermenter, 1);
		checkSlot(helper, fermenter, FermenterRule.SLOT_FILLED_INPUT, Items.LAVA_BUCKET, 1);
		check(helper, fermenter.getItem(FermenterRule.SLOT_CAN_INPUT).isEmpty(), "the empty can stayed");
		checkSlot(helper, fermenter, FermenterRule.SLOT_CAN_OUTPUT, filledCan(ForestryFluids.BIOMASS), 1);
		checkTank(helper, fermenter.productTank(), ForestryFluids.BIOMASS, 200);
		helper.succeed();
	}

	/** A bucket of biomass: 101 steps of exactly 18 MJ, the first taking it whole, give 300 biofuel, and then it rests. */
	@GameTest
	public void stillTurnsABucketOfBiomassIntoBiofuel(GameTestHelper helper) {
		StillBlockEntity still = still(helper, 1000);
		MjReceiver receiver = BuildCraftEnergy.MJ.find(helper.getLevel(), still.getBlockPos(), null);
		check(helper, receiver != null && receiver.minReceived() == 1 && receiver.maxReceived() == 90, "the MJ receiver");
		still.mj().setStored(17.0F);
		run(helper, still, 3);
		checkTank(helper, still.resourceTank(), ForestryFluids.BIOMASS, 1000);
		checkSteps(helper, still, 1, 18.0F);
		checkTank(helper, still.resourceTank(), ForestryFluids.BIOMASS, 0);
		check(helper, still.productTank().amount() == 0, "biofuel in the first step");
		checkSteps(helper, still, STILL_STEPS - 1, 18.0F);
		checkTank(helper, still.productTank(), ForestryFluids.BIOFUEL, 300);
		check(helper, poweredStep(helper, still) == 0.0F, "a step with nothing to do used MJ");
		helper.succeed();
	}

	/** 999 units wait, using nothing; one more starts the batch. */
	@GameTest
	public void stillWaitsForAWholeBatch(GameTestHelper helper) {
		StillBlockEntity still = still(helper, 999);
		for (int step = 0; step < 3; step++) {
			check(helper, poweredStep(helper, still) == 0.0F, "worked with 999 units");
		}
		checkTank(helper, still.resourceTank(), ForestryFluids.BIOMASS, 999);
		still.resourceTank().setAmount(1000);
		checkSteps(helper, still, 1, 18.0F);
		check(helper, still.rule().distillationTime() == 1000, "units to distil " + still.rule().distillationTime());
		helper.succeed();
	}

	/**
	 * Without MJ a can takes 1000 units of biofuel; nothing moves with less in the tank, with another
	 * filled can in the output, nor for a glass bottle, which holds no biofuel.
	 */
	@GameTest
	public void stillBottlesBiofuelIntoACan(GameTestHelper helper) {
		StillBlockEntity still = still(helper, 0);
		Item biofuelCan = filledCan(ForestryFluids.BIOFUEL);
		still.setItem(StillRule.SLOT_CAN_INPUT, new ItemStack(ForestryContainers.CAN, 3));
		fill(still.productTank(), ForestryFluids.BIOFUEL, 999);
		checkDoesNotBottle(helper, still, StillRule.SLOT_CAN_INPUT, ForestryContainers.CAN, 3, 999);
		check(helper, still.getItem(StillRule.SLOT_CAN_OUTPUT).isEmpty(), "filled a can with 999 units");

		still.productTank().setAmount(2500);
		run(helper, still, 1);
		checkSlot(helper, still, StillRule.SLOT_CAN_INPUT, ForestryContainers.CAN, 2);
		checkSlot(helper, still, StillRule.SLOT_CAN_OUTPUT, biofuelCan, 1);
		checkTank(helper, still.productTank(), ForestryFluids.BIOFUEL, 1500);
		run(helper, still, 2);
		checkSlot(helper, still, StillRule.SLOT_CAN_INPUT, ForestryContainers.CAN, 1);
		checkSlot(helper, still, StillRule.SLOT_CAN_OUTPUT, biofuelCan, 2);
		checkTank(helper, still.productTank(), ForestryFluids.BIOFUEL, 500);

		still.productTank().setAmount(2500);
		still.setItem(StillRule.SLOT_CAN_OUTPUT, new ItemStack(filledCan(Fluids.WATER)));
		checkDoesNotBottle(helper, still, StillRule.SLOT_CAN_INPUT, ForestryContainers.CAN, 1, 2500);
		checkSlot(helper, still, StillRule.SLOT_CAN_OUTPUT, filledCan(Fluids.WATER), 1);

		still.setItem(StillRule.SLOT_CAN_OUTPUT, ItemStack.EMPTY);
		still.setItem(StillRule.SLOT_CAN_INPUT, new ItemStack(Items.GLASS_BOTTLE));
		checkDoesNotBottle(helper, still, StillRule.SLOT_CAN_INPUT, Items.GLASS_BOTTLE, 1, 2500);
		check(helper, still.getItem(StillRule.SLOT_CAN_OUTPUT).isEmpty(), "filled a glass bottle with biofuel");
		helper.succeed();
	}

	/** Without MJ a can of biomass is used up and a bucket leaves the empty one; a can of a liquid it does not distil stays. */
	@GameTest
	public void stillPoursBiomassContainers(GameTestHelper helper) {
		StillBlockEntity still = still(helper, 0);
		still.setItem(StillRule.SLOT_FILLED_INPUT, new ItemStack(filledCan(ForestryFluids.BIOMASS), 2));
		run(helper, still, 1);
		checkSlot(helper, still, StillRule.SLOT_FILLED_INPUT, filledCan(ForestryFluids.BIOMASS), 1);
		still.setItem(StillRule.SLOT_FILLED_INPUT, new ItemStack(ForestryFluids.BIOMASS_BUCKET));
		run(helper, still, 1);
		checkSlot(helper, still, StillRule.SLOT_FILLED_INPUT, Items.BUCKET, 1);
		checkTank(helper, still.resourceTank(), ForestryFluids.BIOMASS, 2000);
		still.resourceTank().setAmount(0);
		still.setItem(StillRule.SLOT_FILLED_INPUT, new ItemStack(filledCan(Fluids.WATER)));
		run(helper, still, 1);
		checkSlot(helper, still, StillRule.SLOT_FILLED_INPUT, filledCan(Fluids.WATER), 1);
		checkTank(helper, still.resourceTank(), ForestryFluids.BIOMASS, 0);
		helper.succeed();
	}

	/**
	 * From every face the product drains and nothing a pipe brings reaches its tank, not even more
	 * biofuel; only an input goes in, to the resource tank.
	 */
	@GameTest
	public void stillProductTankDrainsAndTakesNothingByPipe(GameTestHelper helper) {
		StillBlockEntity still = still(helper, 0);
		for (Direction side : Direction.values()) {
			fill(still.productTank(), ForestryFluids.BIOFUEL, 500);
			still.resourceTank().setAmount(0);
			for (Fluid liquid : new Fluid[] {ForestryFluids.BIOFUEL, Fluids.WATER, ForestryFluids.HONEY}) {
				checkPipeFills(helper, still, side, liquid, 0);
			}
			checkPipeFills(helper, still, side, ForestryFluids.BIOMASS, 10000);
			checkTank(helper, still.resourceTank(), ForestryFluids.BIOMASS, 10000);
			checkTank(helper, still.productTank(), ForestryFluids.BIOFUEL, 500);
			checkOnlyTheProductDrains(helper, still, side, ForestryFluids.BIOMASS, ForestryFluids.BIOFUEL);
		}
		helper.succeed();
	}

	/**
	 * Saved 41 steps into a batch that emptied the resource tank, a new still ends it in the 60 steps
	 * left: the tank remembers its liquid.
	 */
	@GameTest
	public void stillFieldsSurviveSaveAndLoad(GameTestHelper helper) {
		StillBlockEntity still = still(helper, 1000);
		checkSteps(helper, still, 41, 18.0F);
		still.mj().setStored(17.5F);
		StillBlockEntity back = reloaded(helper, still, StillBlockEntity.class);
		check(helper, back.mj().stored() == 17.5F, "MJ " + back.mj().stored());
		settle(helper, back);
		checkTank(helper, back.resourceTank(), ForestryFluids.BIOMASS, 0);
		checkTank(helper, back.productTank(), ForestryFluids.BIOFUEL, 120);
		check(helper, back.rule().distillationTime() == 600 && back.rule().distillationTotalTime() == 1000,
				"units " + back.rule().distillationTime() + " of " + back.rule().distillationTotalTime());
		// the first tick after the load looks the recipe up
		run(helper, back, 1);
		checkSteps(helper, back, 60, 18.0F);
		checkTank(helper, back.productTank(), ForestryFluids.BIOFUEL, 300);
		check(helper, poweredStep(helper, back) == 0.0F, "the batch goes on 60 steps after the load");
		helper.succeed();
	}

	/** The screen's menu reads back both tanks with their fluids and both counts; the filled slot takes nothing by hand. */
	@GameTest
	public void stillMenuValuesAreReadBack(GameTestHelper helper) {
		StillBlockEntity still = place(helper, ForestryBrewing.STILL, StillBlockEntity.class);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		StillMenu menu = StillMenu.server(0, player.getInventory(), still);
		check(helper, menu.tankFluid(0) == null && menu.tankFluid(1) == null, "new tanks read " + menu.tankFluid(0) + ", " + menu.tankFluid(1));
		fill(still.resourceTank(), ForestryFluids.BIOMASS, 10000);
		fill(still.productTank(), ForestryFluids.BIOFUEL, 4321);
		still.rule().restore(600, 1000);
		checkMenuTank(helper, menu.tankAmount(0), menu.tankFluid(0), ForestryFluids.BIOMASS, 10000);
		checkMenuTank(helper, menu.tankAmount(1), menu.tankFluid(1), ForestryFluids.BIOFUEL, 4321);
		check(helper, menu.distillationTime() == 600, "units left " + menu.distillationTime());
		check(helper, menu.distillationTotalTime() == 1000, "units " + menu.distillationTotalTime());
		check(helper, menu.error() == ForestryError.OK, "error " + menu.error());
		check(helper, StillMenu.client(0, player.getInventory()).slots.size() == menu.slots.size(), "the client has other slots");
		for (int slot = 0; slot < StillRule.SLOTS; slot++) {
			check(helper, menu.getSlot(slot).mayPlace(new ItemStack(Items.COBBLESTONE)) == (slot != StillRule.SLOT_CAN_OUTPUT),
					"slot " + slot + " by hand");
		}
		helper.succeed();
	}

	/** From every face each container goes only to the slot it serves, and only the filled ones come out. */
	@GameTest
	public void stillAutomationSortsContainersToTheirSlots(GameTestHelper helper) {
		StillBlockEntity still = place(helper, ForestryBrewing.STILL, StillBlockEntity.class);
		for (Direction side : Direction.values()) {
			checkGoesTo(helper, still, side, ForestryContainers.CAN, StillRule.SLOT_CAN_INPUT);
			checkGoesTo(helper, still, side, filledCan(ForestryFluids.BIOMASS), StillRule.SLOT_FILLED_INPUT);
			checkRefused(helper, still, side, filledCan(Fluids.WATER));
			checkRefused(helper, still, side, Items.COBBLESTONE);
			checkOnlyGivesFrom(helper, still, side, StillRule.SLOT_CAN_OUTPUT);
		}
		helper.succeed();
	}

	/** Two apples, in any slot: ten steps of exactly 25 MJ each give 200 juice, and then it rests. */
	@GameTest
	public void squeezerMakesJuiceFromAnApple(GameTestHelper helper) {
		SqueezerBlockEntity squeezer = squeezer(helper, 8, Items.APPLE, 2);
		MjReceiver receiver = BuildCraftEnergy.MJ.find(helper.getLevel(), squeezer.getBlockPos(), null);
		check(helper, receiver != null && receiver.minReceived() == 5 && receiver.maxReceived() == 25, "the MJ receiver");
		squeezer.mj().setStored(24.0F);
		run(helper, squeezer, 3);
		check(helper, squeezer.rule().productionTime() == SQUEEZER_STEPS, "worked on 24 MJ");
		checkSteps(helper, squeezer, SQUEEZER_STEPS - 1, 25.0F);
		checkSlot(helper, squeezer, 8, Items.APPLE, 2);
		check(helper, squeezer.productTank().amount() == 0, "juice before the tenth step");
		checkSteps(helper, squeezer, 1, 25.0F);
		checkSlot(helper, squeezer, 8, Items.APPLE, 1);
		checkTank(helper, squeezer.productTank(), ForestryFluids.APPLE_JUICE, 200);
		checkSteps(helper, squeezer, SQUEEZER_STEPS, 25.0F);
		checkTank(helper, squeezer.productTank(), ForestryFluids.APPLE_JUICE, 400);
		check(helper, poweredStep(helper, squeezer) == 0.0F, "a step with nothing to do used MJ");
		check(helper, squeezer.getItem(8).isEmpty(), "an apple stayed");
		helper.succeed();
	}

	/**
	 * The test pack's recipes of chance 100 and 0 always and never leave their flint; thirty apples
	 * leave some mulch, but not thirty (either end is a chance below one in a million).
	 */
	@GameTest
	public void squeezerRemnantFollowsTheChance(GameTestHelper helper) {
		SqueezerBlockEntity always = squeezer(helper, 0, Items.ECHO_SHARD, 5);
		checkSteps(helper, always, 5 * 3, 25.0F);
		poweredStep(helper, always);
		checkSlot(helper, always, SqueezerRule.SLOT_REMNANT, Items.FLINT, 5);
		SqueezerBlockEntity never = squeezer(helper, 0, Items.DISC_FRAGMENT_5, 5);
		checkSteps(helper, never, 5 * 3, 25.0F);
		poweredStep(helper, never);
		checkTank(helper, never.productTank(), Fluids.WATER, 500);
		check(helper, never.getItem(SqueezerRule.SLOT_REMNANT).isEmpty(), "a remnant of chance 0");

		SqueezerBlockEntity apples = squeezer(helper, 0, Items.APPLE, 30);
		checkSteps(helper, apples, 30 * SQUEEZER_STEPS, 25.0F);
		poweredStep(helper, apples);
		checkTank(helper, apples.productTank(), ForestryFluids.APPLE_JUICE, 6000);
		ItemStack mulch = apples.getItem(SqueezerRule.SLOT_REMNANT);
		check(helper, mulch.is(ForestryRecipes.MULCH) && mulch.getCount() < 30, "thirty apples left " + mulch);
		helper.succeed();
	}

	/** Each can the mod fills is pressed into the 1000 units it holds and is used up: at most a tin ingot is left. */
	@GameTest
	public void squeezerEmptiesAFilledCan(GameTestHelper helper) {
		for (Fluid liquid : new Fluid[] {Fluids.LAVA, ForestryFluids.BIOMASS, ForestryFluids.SEED_OIL}) {
			SqueezerBlockEntity squeezer = squeezer(helper, 4, filledCan(liquid), 1);
			checkSteps(helper, squeezer, SQUEEZER_STEPS, 25.0F);
			poweredStep(helper, squeezer);
			checkTank(helper, squeezer.productTank(), liquid, 1000);
			ItemStack left = squeezer.getItem(SqueezerRule.SLOT_REMNANT);
			check(helper, left.isEmpty() || left.is(CoreItems.TIN_INGOT) && left.getCount() == 1, "left " + left);
			squeezer.setItem(SqueezerRule.SLOT_REMNANT, ItemStack.EMPTY);
			check(helper, squeezer.isEmpty(), "a container stayed");
		}
		helper.succeed();
	}

	/**
	 * Without MJ a can takes 1000 units of juice; nothing moves with less in the tank, with another
	 * filled can in the output, nor for a glass bottle, which holds no juice.
	 */
	@GameTest
	public void squeezerBottlesIntoACan(GameTestHelper helper) {
		SqueezerBlockEntity squeezer = place(helper, ForestryBrewing.SQUEEZER, SqueezerBlockEntity.class);
		Item juiceCan = filledCan(ForestryFluids.APPLE_JUICE);
		squeezer.setItem(SqueezerRule.SLOT_CAN_INPUT, new ItemStack(ForestryContainers.CAN, 2));
		fill(squeezer.productTank(), ForestryFluids.APPLE_JUICE, 999);
		checkDoesNotBottle(helper, squeezer, SqueezerRule.SLOT_CAN_INPUT, ForestryContainers.CAN, 2, 999);
		check(helper, squeezer.getItem(SqueezerRule.SLOT_CAN_OUTPUT).isEmpty(), "filled a can with 999 units");

		squeezer.productTank().setAmount(1200);
		run(helper, squeezer, 1);
		checkSlot(helper, squeezer, SqueezerRule.SLOT_CAN_INPUT, ForestryContainers.CAN, 1);
		checkSlot(helper, squeezer, SqueezerRule.SLOT_CAN_OUTPUT, juiceCan, 1);
		checkTank(helper, squeezer.productTank(), ForestryFluids.APPLE_JUICE, 200);

		squeezer.productTank().setAmount(2000);
		squeezer.setItem(SqueezerRule.SLOT_CAN_OUTPUT, new ItemStack(filledCan(Fluids.WATER)));
		checkDoesNotBottle(helper, squeezer, SqueezerRule.SLOT_CAN_INPUT, ForestryContainers.CAN, 1, 2000);
		checkSlot(helper, squeezer, SqueezerRule.SLOT_CAN_OUTPUT, filledCan(Fluids.WATER), 1);

		squeezer.setItem(SqueezerRule.SLOT_CAN_OUTPUT, ItemStack.EMPTY);
		squeezer.setItem(SqueezerRule.SLOT_CAN_INPUT, new ItemStack(Items.GLASS_BOTTLE));
		checkDoesNotBottle(helper, squeezer, SqueezerRule.SLOT_CAN_INPUT, Items.GLASS_BOTTLE, 1, 2000);
		check(helper, squeezer.getItem(SqueezerRule.SLOT_CAN_OUTPUT).isEmpty(), "filled a glass bottle with juice");
		helper.succeed();
	}

	/**
	 * Saved four steps into an apple, a new squeezer presses it in the six steps left. Saved with
	 * liquid and remnant waiting for room, it waits on, using nothing, and delivers both once there is.
	 */
	@GameTest
	public void squeezerFieldsSurviveSaveAndLoad(GameTestHelper helper) {
		SqueezerBlockEntity squeezer = squeezer(helper, 0, Items.APPLE, 1);
		checkSteps(helper, squeezer, 4, 25.0F);
		squeezer.mj().setStored(24.5F);
		SqueezerBlockEntity back = reloaded(helper, squeezer, SqueezerBlockEntity.class);
		check(helper, back.mj().stored() == 24.5F, "MJ " + back.mj().stored());
		settle(helper, back);
		check(helper, back.rule().productionTime() == 6 && back.rule().timePerItem() == 10,
				"steps " + back.rule().productionTime() + " of " + back.rule().timePerItem());
		check(helper, "good-old-times:forestry_squeezer/apple".equals(back.rule().recipeId()), "recipe " + back.rule().recipeId());
		check(helper, back.rule().pendingLiquid() == null && back.rule().pendingRemnant() == null, "a product out of nothing");
		// the first tick after the load looks the recipe up
		run(helper, back, 1);
		checkSteps(helper, back, 5, 25.0F);
		checkSlot(helper, back, 0, Items.APPLE, 1);
		checkSteps(helper, back, 1, 25.0F);
		check(helper, back.getItem(0).isEmpty(), "the apple stayed");
		checkTank(helper, back.productTank(), ForestryFluids.APPLE_JUICE, 200);

		SqueezerBlockEntity blocked = squeezer(helper, 0, Items.ECHO_SHARD, 1);
		fill(blocked.productTank(), Fluids.WATER, SqueezerRule.TANK_CAPACITY - 40);
		blocked.setItem(SqueezerRule.SLOT_REMNANT, new ItemStack(Items.COBBLESTONE));
		checkSteps(helper, blocked, 3, 25.0F);
		SqueezerBlockEntity waiting = reloaded(helper, blocked, SqueezerBlockEntity.class);
		settle(helper, waiting);
		checkTank(helper, waiting.productTank(), Fluids.WATER, SqueezerRule.TANK_CAPACITY);
		check(helper, new SqueezerRule.Liquid("minecraft:water", 60).equals(waiting.rule().pendingLiquid()), "pending " + waiting.rule().pendingLiquid());
		check(helper, new SqueezerRule.Remnant("minecraft:flint", 1).equals(waiting.rule().pendingRemnant()), "pending " + waiting.rule().pendingRemnant());
		check(helper, poweredStep(helper, waiting) == 0.0F, "worked with a product waiting");
		waiting.productTank().setAmount(0);
		waiting.setItem(SqueezerRule.SLOT_REMNANT, ItemStack.EMPTY);
		poweredStep(helper, waiting);
		poweredStep(helper, waiting);
		checkTank(helper, waiting.productTank(), Fluids.WATER, 60);
		checkSlot(helper, waiting, SqueezerRule.SLOT_REMNANT, Items.FLINT, 1);
		helper.succeed();
	}

	/** The screen's menu reads back the tank with its fluid and both counts; the remnant and the filled slot take nothing by hand. */
	@GameTest
	public void squeezerMenuValuesAreReadBack(GameTestHelper helper) {
		SqueezerBlockEntity squeezer = place(helper, ForestryBrewing.SQUEEZER, SqueezerBlockEntity.class);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SqueezerMenu menu = SqueezerMenu.server(0, player.getInventory(), squeezer);
		check(helper, menu.tankFluid(0) == null, "a new tank reads " + menu.tankFluid(0));
		fill(squeezer.productTank(), ForestryFluids.SEED_OIL, 10000);
		squeezer.rule().restore(null, 300, 400, null, null);
		checkMenuTank(helper, menu.tankAmount(0), menu.tankFluid(0), ForestryFluids.SEED_OIL, 10000);
		check(helper, menu.productionTime() == 300, "steps left " + menu.productionTime());
		check(helper, menu.timePerItem() == 400, "steps " + menu.timePerItem());
		check(helper, menu.error() == ForestryError.OK, "error " + menu.error());
		check(helper, SqueezerMenu.client(0, player.getInventory()).slots.size() == menu.slots.size(), "the client has other slots");
		for (int slot = 0; slot < SqueezerRule.SLOTS; slot++) {
			boolean output = slot == SqueezerRule.SLOT_REMNANT || slot == SqueezerRule.SLOT_CAN_OUTPUT;
			check(helper, menu.getSlot(slot).mayPlace(new ItemStack(Items.COBBLESTONE)) != output, "slot " + slot + " by hand");
		}
		check(helper, menu.getSlot(5).x == 55 && menu.getSlot(5).y == 36, "slot 5 at " + menu.getSlot(5).x + ", " + menu.getSlot(5).y);
		helper.succeed();
	}

	/**
	 * From every face an empty can goes to its slot and anything else, a filled can too, to the
	 * inputs; the filled containers come out, and the remnant only while there is none.
	 */
	@GameTest
	public void squeezerAutomationSendsCansToTheCanSlot(GameTestHelper helper) {
		SqueezerBlockEntity squeezer = place(helper, ForestryBrewing.SQUEEZER, SqueezerBlockEntity.class);
		for (Direction side : Direction.values()) {
			checkGoesTo(helper, squeezer, side, ForestryContainers.CAN, SqueezerRule.SLOT_CAN_INPUT);
			checkGoesTo(helper, squeezer, side, filledCan(Fluids.LAVA), 0);
			checkGoesTo(helper, squeezer, side, Items.APPLE, 0);
			checkGoesTo(helper, squeezer, side, Items.COBBLESTONE, 0);
			checkOnlyGivesFrom(helper, squeezer, side, SqueezerRule.SLOT_CAN_OUTPUT);
			squeezer.setItem(0, new ItemStack(Items.APPLE));
			squeezer.setItem(SqueezerRule.SLOT_REMNANT, new ItemStack(ForestryRecipes.MULCH));
			try (Transaction transaction = Transaction.openOuter()) {
				check(helper, items(helper, squeezer, side).extract(ItemVariant.of(Items.APPLE), 1, transaction) == 0, "gave an input on " + side);
				check(helper, items(helper, squeezer, side).extract(ItemVariant.of(ForestryRecipes.MULCH), 1, transaction) == 1,
						"kept the remnant on " + side);
			}
			squeezer.clearContent();
		}
		helper.succeed();
	}

	/** From every face the product drains and no liquid goes in, not even the one the tank holds. */
	@GameTest
	public void squeezerTankOnlyDrainsByPipe(GameTestHelper helper) {
		SqueezerBlockEntity squeezer = place(helper, ForestryBrewing.SQUEEZER, SqueezerBlockEntity.class);
		for (Direction side : Direction.values()) {
			fill(squeezer.productTank(), ForestryFluids.APPLE_JUICE, 500);
			checkPipeFills(helper, squeezer, side, ForestryFluids.APPLE_JUICE, 0);
			checkPipeFills(helper, squeezer, side, Fluids.WATER, 0);
			checkOnlyTheProductDrains(helper, squeezer, side, Fluids.WATER, ForestryFluids.APPLE_JUICE);
		}
		helper.succeed();
	}

	/**
	 * From apples to a can of biofuel, the test moving the liquids between the sides of the three
	 * machines: 17 apples give 3400 juice, 4 saplings turn 3360 of it into 5040 biomass on one
	 * fertilizer, five batches of 1000 give 1500 biofuel, and a can takes 1000 of them.
	 */
	@GameTest
	public void appleToBiofuelChain(GameTestHelper helper) {
		SqueezerBlockEntity squeezer = placeAt(helper, MACHINE.west(), ForestryBrewing.SQUEEZER, SqueezerBlockEntity.class);
		FermenterBlockEntity fermenter = placeAt(helper, MACHINE, ForestryBrewing.FERMENTER, FermenterBlockEntity.class);
		StillBlockEntity still = placeAt(helper, MACHINE.east(), ForestryBrewing.STILL, StillBlockEntity.class);
		squeezer.setItem(0, new ItemStack(Items.APPLE, 17));
		run(helper, squeezer, 1);
		checkSteps(helper, squeezer, 17 * SQUEEZER_STEPS, 25.0F);
		checkTank(helper, squeezer.productTank(), ForestryFluids.APPLE_JUICE, 3400);

		checkMoves(helper, squeezer, fermenter, 3400);
		fermenter.setItem(FermenterRule.SLOT_RESOURCE, new ItemStack(Items.OAK_SAPLING, 4));
		fermenter.setItem(FermenterRule.SLOT_FUEL, new ItemStack(ForestryResources.FORESTRY_FERTILIZER));
		// only the first sapling has the step that takes the fertilizer
		checkSteps(helper, fermenter, 4 * (SAPLING_STEPS - 1) + 1, 80.0F);
		checkTank(helper, fermenter.resourceTank(), ForestryFluids.APPLE_JUICE, 40);
		checkTank(helper, fermenter.productTank(), ForestryFluids.BIOMASS, 5040);
		check(helper, fermenter.isEmpty(), "a sapling or the fertilizer stayed");

		checkMoves(helper, fermenter, still, 5040);
		run(helper, still, 1);
		checkSteps(helper, still, 5 * STILL_STEPS, 18.0F);
		checkTank(helper, still.resourceTank(), ForestryFluids.BIOMASS, 40);
		checkTank(helper, still.productTank(), ForestryFluids.BIOFUEL, 1500);
		still.setItem(StillRule.SLOT_CAN_INPUT, new ItemStack(ForestryContainers.CAN));
		run(helper, still, 1);
		checkSlot(helper, still, StillRule.SLOT_CAN_OUTPUT, filledCan(ForestryFluids.BIOFUEL), 1);
		checkTank(helper, still.productTank(), ForestryFluids.BIOFUEL, 500);
		helper.succeed();
	}

	/** Wheat, melon and pumpkin seeds are all pressed into 100 units of seed oil, with nothing left. */
	@GameTest
	public void shippedSeedRecipeTakesAnyTaggedSeed(GameTestHelper helper) {
		for (Item seeds : List.of(Items.WHEAT_SEEDS, Items.MELON_SEEDS, Items.PUMPKIN_SEEDS)) {
			SqueezerBlockEntity squeezer = squeezer(helper, 0, seeds, 1);
			checkSteps(helper, squeezer, SQUEEZER_STEPS, 25.0F);
			check(helper, poweredStep(helper, squeezer) == 0.0F, "a step with nothing to do used MJ");
			checkTank(helper, squeezer.productTank(), ForestryFluids.SEED_OIL, 100);
			check(helper, squeezer.isEmpty(), seeds + " left something");
		}
		helper.succeed();
	}

	/** Broken, each machine spills every one of its slots. */
	@GameTest
	public void brewingMachinesDropTheirContents(GameTestHelper helper) {
		checkSpills(helper, ForestryBrewing.FERMENTER, Items.DIAMOND);
		checkSpills(helper, ForestryBrewing.STILL, Items.EMERALD);
		checkSpills(helper, ForestryBrewing.SQUEEZER, Items.LAPIS_LAZULI);
		helper.succeed();
	}

	/** Any pickaxe is the tool of each machine, a shovel is not, and it drops itself. */
	@GameTest
	public void brewingMachinesNeedAPickaxe(GameTestHelper helper) {
		for (Block block : List.of(ForestryBrewing.FERMENTER, ForestryBrewing.STILL, ForestryBrewing.SQUEEZER)) {
			FactoryMachineBlockEntity machine = place(helper, block, FactoryMachineBlockEntity.class);
			BlockState state = machine.getBlockState();
			check(helper, state.requiresCorrectToolForDrops(), "any tool will do for " + block);
			check(helper, new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), "a wooden pickaxe is not the tool of " + block);
			check(helper, !new ItemStack(Items.DIAMOND_SHOVEL).isCorrectToolForDrops(state), "a shovel is the tool of " + block);
			List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), machine.getBlockPos(), machine, null, new ItemStack(Items.WOODEN_PICKAXE));
			check(helper, drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1, "drops " + drops);
		}
		helper.succeed();
	}

	/** A shift-click tops up the empty cans in their slot before it uses an empty ingredient slot. */
	@GameTest
	public void squeezerShiftClickTopsUpTheCansFirst(GameTestHelper helper) {
		SqueezerBlockEntity squeezer = squeezer(helper, SqueezerRule.SLOT_CAN_INPUT, Items.COBBLESTONE, 60);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SqueezerMenu menu = SqueezerMenu.server(0, player.getInventory(), squeezer);
		player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 10));
		menu.quickMoveStack(player, SqueezerRule.SLOTS + 27);
		checkSlot(helper, squeezer, SqueezerRule.SLOT_CAN_INPUT, Items.COBBLESTONE, 64);
		checkSlot(helper, squeezer, 0, Items.COBBLESTONE, 6);
		helper.succeed();
	}

	private static <T extends FactoryMachineBlockEntity> T place(GameTestHelper helper, Block block, Class<T> type) {
		return placeAt(helper, MACHINE, block, type);
	}

	/** Places a new machine and takes the loss of its MJ store that is due now, so the next ticks of this game tick lose none. */
	private static <T extends FactoryMachineBlockEntity> T placeAt(GameTestHelper helper, BlockPos pos, Block block, Class<T> type) {
		helper.destroyBlock(pos);
		helper.setBlock(pos, block);
		T machine = helper.getBlockEntity(pos, type);
		run(helper, machine, 1);
		return machine;
	}

	/** A new fermenter with {@code units} of the liquid, {@code count} of the resource and one fertilizer. */
	private static FermenterBlockEntity fermenter(GameTestHelper helper, Fluid liquid, int units, Item resource, int count, Item fertilizer) {
		FermenterBlockEntity fermenter = place(helper, ForestryBrewing.FERMENTER, FermenterBlockEntity.class);
		fill(fermenter.resourceTank(), liquid, units);
		fermenter.setItem(FermenterRule.SLOT_RESOURCE, new ItemStack(resource, count));
		fermenter.setItem(FermenterRule.SLOT_FUEL, new ItemStack(fertilizer));
		return fermenter;
	}

	/** A new still with {@code units} of biomass, its recipe already looked up. */
	private static StillBlockEntity still(GameTestHelper helper, int units) {
		StillBlockEntity still = place(helper, ForestryBrewing.STILL, StillBlockEntity.class);
		fill(still.resourceTank(), ForestryFluids.BIOMASS, units);
		run(helper, still, 1);
		return still;
	}

	/** A new squeezer with the items in one input slot, its recipe already looked up. */
	private static SqueezerBlockEntity squeezer(GameTestHelper helper, int slot, Item item, int count) {
		SqueezerBlockEntity squeezer = place(helper, ForestryBrewing.SQUEEZER, SqueezerBlockEntity.class);
		squeezer.setItem(slot, new ItemStack(item, count));
		run(helper, squeezer, 1);
		return squeezer;
	}

	/** Three ticks leave the empty containers of {@code slot} and the product tank as they are. */
	private static void checkDoesNotBottle(GameTestHelper helper, FactoryMachineBlockEntity machine, int slot, Item empty, int count, int units) {
		run(helper, machine, 3);
		checkSlot(helper, machine, slot, empty, count);
		check(helper, Objects.requireNonNull(machine.productTank()).amount() == units, "the product tank has " + machine.productTank().amount());
	}

	/** Runs the machine's own ticker {@code ticks} times at once. */
	private static void run(GameTestHelper helper, FactoryMachineBlockEntity machine, int ticks) {
		ServerLevel level = helper.getLevel();
		BlockState state = machine.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(level, machine.getType());
		for (int tick = 0; tick < ticks; tick++) {
			Objects.requireNonNull(ticker).tick(level, machine.getBlockPos(), state, machine);
		}
	}

	/** One tick with a full MJ store; the MJ it used. */
	private static float poweredStep(GameTestHelper helper, FactoryMachineBlockEntity machine) {
		machine.mj().setStored(machine.mj().capacity());
		run(helper, machine, 1);
		return machine.mj().capacity() - machine.mj().stored();
	}

	/** {@code steps} ticks with a full MJ store, each of which must use exactly {@code mj}. */
	private static void checkSteps(GameTestHelper helper, FactoryMachineBlockEntity machine, int steps, float mj) {
		for (int step = 1; step <= steps; step++) {
			float used = poweredStep(helper, machine);
			check(helper, used == mj, "step " + step + " used " + used + " MJ");
		}
	}

	/**
	 * Takes the loss of a loaded machine's MJ store that is due now, without a work step, so the next
	 * ticks of this game tick lose none. A new store has its first loss due or not by the game time.
	 */
	private static void settle(GameTestHelper helper, FactoryMachineBlockEntity machine) {
		machine.mj().setStored(0.0F);
		machine.mj().tick(helper.getLevel().getGameTime());
	}

	/** A new block entity with what {@code machine} saves. */
	private static <T extends FactoryMachineBlockEntity> T reloaded(GameTestHelper helper, T machine, Class<T> type) {
		CompoundTag tag = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(machine.getBlockPos(), machine.getBlockState(), tag, helper.getLevel().registryAccess());
		check(helper, type.isInstance(loaded), "loaded " + loaded);
		loaded.setLevel(helper.getLevel());
		return type.cast(loaded);
	}

	private static String id(Fluid fluid) {
		return BuiltInRegistries.FLUID.getKey(fluid).toString();
	}

	private static void fill(Tank tank, Fluid fluid, int units) {
		tank.setFluid(id(fluid));
		tank.setAmount(units);
	}

	private static Item filledCan(Fluid fluid) {
		return Objects.requireNonNull(ForestryContainers.filled(ForestryContainers.CAN, fluid));
	}

	private static Storage<ItemVariant> items(GameTestHelper helper, FactoryMachineBlockEntity machine, Direction side) {
		return Objects.requireNonNull(ItemStorage.SIDED.find(helper.getLevel(), machine.getBlockPos(), side));
	}

	private static Storage<FluidVariant> fluids(GameTestHelper helper, FactoryMachineBlockEntity machine, Direction side) {
		return Objects.requireNonNull(FluidStorage.SIDED.find(helper.getLevel(), machine.getBlockPos(), side));
	}

	/** Three of the item offered to the side all go to that slot of the empty machine, which ends empty again. */
	private static void checkGoesTo(GameTestHelper helper, FactoryMachineBlockEntity machine, Direction side, Item item, int slot) {
		try (Transaction transaction = Transaction.openOuter()) {
			long taken = items(helper, machine, side).insert(ItemVariant.of(item), 3, transaction);
			check(helper, taken == 3, "took " + taken + " " + item + " on " + side);
			transaction.commit();
		}
		checkSlot(helper, machine, slot, item, 3);
		machine.clearContent();
	}

	private static void checkRefused(GameTestHelper helper, FactoryMachineBlockEntity machine, Direction side, Item item) {
		try (Transaction transaction = Transaction.openOuter()) {
			check(helper, items(helper, machine, side).insert(ItemVariant.of(item), 1, transaction) == 0, "took " + item + " on " + side);
		}
	}

	/** With an item in every slot of the machine, the side gives only those of {@code slot}; the machine ends empty. */
	private static void checkOnlyGivesFrom(GameTestHelper helper, FactoryMachineBlockEntity machine, Direction side, int slot) {
		for (int other = 0; other < machine.getContainerSize(); other++) {
			machine.setItem(other, new ItemStack(other == slot ? Items.DIAMOND : Items.COBBLESTONE, 2));
		}
		try (Transaction transaction = Transaction.openOuter()) {
			check(helper, items(helper, machine, side).extract(ItemVariant.of(Items.COBBLESTONE), 1, transaction) == 0, "gave another slot on " + side);
			check(helper, items(helper, machine, side).extract(ItemVariant.of(Items.DIAMOND), 2, transaction) == 2, "kept its product on " + side);
		}
		machine.clearContent();
	}

	/** A pipe offers 12000 units to the side, which takes {@code expected} of them. */
	private static void checkPipeFills(GameTestHelper helper, FactoryMachineBlockEntity machine, Direction side, Fluid fluid, int expected) {
		try (Transaction transaction = Transaction.openOuter()) {
			long taken = fluids(helper, machine, side).insert(FluidVariant.of(fluid), 12000 * UNIT, transaction);
			check(helper, taken == expected * UNIT, "took " + taken / UNIT + " of " + id(fluid) + " on " + side);
			transaction.commit();
		}
	}

	/** The side gives 400 units of the product and none of the resource. */
	private static void checkOnlyTheProductDrains(GameTestHelper helper, FactoryMachineBlockEntity machine, Direction side, Fluid resource,
			Fluid product) {
		int before = Objects.requireNonNull(machine.productTank()).amount();
		try (Transaction transaction = Transaction.openOuter()) {
			check(helper, fluids(helper, machine, side).extract(FluidVariant.of(resource), UNIT, transaction) == 0, "gave its resource on " + side);
			check(helper, fluids(helper, machine, side).extract(FluidVariant.of(product), 400 * UNIT, transaction) == 400 * UNIT,
					"kept its product on " + side);
			transaction.commit();
		}
		checkTank(helper, machine.productTank(), product, before - 400);
	}

	/** Moves all the product of one machine into the next through their sides; {@code units} must go. */
	private static void checkMoves(GameTestHelper helper, FactoryMachineBlockEntity from, FactoryMachineBlockEntity to, int units) {
		long moved = StorageUtil.move(fluids(helper, from, Direction.EAST), fluids(helper, to, Direction.WEST), fluid -> true, Long.MAX_VALUE, null);
		check(helper, moved == units * UNIT, "moved " + moved / UNIT + " units instead of " + units);
	}

	/** A machine of this block with one {@code item} in every slot, broken, leaves them all on the ground. */
	private static void checkSpills(GameTestHelper helper, Block block, Item item) {
		FactoryMachineBlockEntity machine = place(helper, block, FactoryMachineBlockEntity.class);
		int slots = machine.getContainerSize();
		for (int slot = 0; slot < slots; slot++) {
			machine.setItem(slot, new ItemStack(item));
		}
		helper.destroyBlock(MACHINE);
		int dropped = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item))
				.mapToInt(ItemStack::getCount).sum();
		check(helper, dropped == slots, block + " dropped " + dropped + " of " + slots);
	}

	private static void checkTank(GameTestHelper helper, Tank tank, Fluid fluid, int units) {
		check(helper, tank.amount() == units && id(fluid).equals(tank.fluid()),
				"tank of " + tank.amount() + " " + tank.fluid() + " instead of " + units + " " + id(fluid));
	}

	private static void checkMenuTank(GameTestHelper helper, int amount, @Nullable Fluid fluid, Fluid expected, int units) {
		check(helper, amount == units && fluid == expected, "the menu reads " + amount + " of " + fluid);
	}

	private static void checkSlot(GameTestHelper helper, FactoryMachineBlockEntity machine, int slot, ItemLike item, int count) {
		ItemStack stack = machine.getItem(slot);
		check(helper, stack.is(item.asItem()) && stack.getCount() == count, "slot " + slot + " holds " + stack);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
