package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.core.FluidContainers;
import com.goodoldtimes.forestry.BiogasEngineMenu;
import com.goodoldtimes.forestry.ElectricalEngineBlockEntity;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryEnergy;
import com.goodoldtimes.forestry.ForestryEngineBlock;
import com.goodoldtimes.forestry.ForestryEngineBlockEntity;
import com.goodoldtimes.forestry.ForestryEngineKind;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.forestry.ForestryItems;
import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.LiquidContainerItem;
import com.goodoldtimes.forestry.PeatEngineMenu;
import com.goodoldtimes.forestry.energy.BiogasEngineRule;
import com.goodoldtimes.forestry.energy.ElectricalEngineRule;
import com.goodoldtimes.forestry.energy.PeatEngineRule;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.StorageTier;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** In-world checks of Forestry's engines: facing, wrenches, delivery. */
public class ForestryEnergyGameTests {
	/** The engine under test. */
	private static final BlockPos ENGINE = new BlockPos(3, 2, 3);
	/** Ticks a cool engine needs to start a stroke and pass its middle (0.03 a tick), with room to spare. */
	private static final int DELIVERY_TICKS = 40;
	/** Ticks before the first energy reading of a burning engine. */
	private static final int WARM_UP = 5;
	/** Ticks between the two energy readings. */
	private static final int MEASURED = 10;

	/** Each container says which liquid it holds and how much, a pile as one item of it; a bottle holds a third of a bucket, a stick nothing. */
	@GameTest
	public void fluidContainersReadBucketCanAndBottle(GameTestHelper helper) {
		checkHeld(helper, new ItemStack(Items.WATER_BUCKET), Fluids.WATER, FluidConstants.BUCKET);
		checkHeld(helper, new ItemStack(Items.LAVA_BUCKET), Fluids.LAVA, FluidConstants.BUCKET);
		checkHeld(helper, filled(ForestryContainers.CAN, ForestryFluids.BIOMASS, 5), ForestryFluids.BIOMASS, FluidConstants.BUCKET);
		checkHeld(helper, new ItemStack(Ic2Materials.WATER_CELL, 2), Fluids.WATER, FluidConstants.BUCKET);
		checkHeld(helper, new ItemStack(Ic2Materials.LAVA_CELL), Fluids.LAVA, FluidConstants.BUCKET);
		checkHeld(helper, PotionContents.createItemStack(Items.POTION, Potions.WATER), Fluids.WATER, FluidConstants.BOTTLE);
		for (ItemStack none : new ItemStack[] {new ItemStack(Items.STICK), new ItemStack(Items.BUCKET), ItemStack.EMPTY}) {
			check(helper, FluidContainers.held(none) == null, none + " holds " + FluidContainers.held(none));
		}
		helper.succeed();
	}

	/**
	 * Emptied of exactly what it holds, a container leaves its empty form and the stack asked about
	 * stays as it was; asked for another liquid or another amount it gives nothing.
	 */
	@GameTest
	public void fluidContainersDrainToTheEmptyContainer(GameTestHelper helper) {
		ItemStack cans = filled(ForestryContainers.CAN, ForestryFluids.BIOMASS, 3);
		checkDrained(helper, new ItemStack(Items.WATER_BUCKET), Fluids.WATER, Items.BUCKET);
		checkDrained(helper, new ItemStack(Items.LAVA_BUCKET), Fluids.LAVA, Items.BUCKET);
		checkDrained(helper, cans, ForestryFluids.BIOMASS, ForestryContainers.CAN);
		checkDrained(helper, new ItemStack(Ic2Materials.WATER_CELL), Fluids.WATER, Ic2Materials.EMPTY_CELL);
		checkDrained(helper, new ItemStack(Ic2Materials.LAVA_CELL), Fluids.LAVA, Ic2Materials.EMPTY_CELL);
		check(helper, cans.getCount() == 3 && cans.is(ForestryContainers.filled(ForestryContainers.CAN, ForestryFluids.BIOMASS)),
				"the cans asked about became " + cans);
		ItemStack water = new ItemStack(Items.WATER_BUCKET);
		check(helper, FluidContainers.drained(water, Fluids.LAVA, FluidConstants.BUCKET) == null, "a water bucket gave lava");
		check(helper, FluidContainers.drained(water, Fluids.WATER, FluidConstants.BUCKET / 2) == null, "a bucket gave half");
		check(helper, FluidContainers.drained(water, Fluids.WATER, 2 * FluidConstants.BUCKET) == null, "a bucket gave two");
		check(helper, FluidContainers.drained(PotionContents.createItemStack(Items.POTION, Potions.WATER), Fluids.WATER,
				FluidConstants.BUCKET) == null, "a bottle gave a bucket");
		check(helper, FluidContainers.drained(new ItemStack(Items.STICK), Fluids.WATER, FluidConstants.BUCKET) == null, "a stick gave water");
		ItemStack rest = FluidContainers.poured(cans, ForestryFluids.BIOMASS, FluidConstants.BUCKET);
		check(helper, rest != null && rest.is(cans.getItem()) && rest.getCount() == 2, "three cans poured once left " + rest);
		helper.succeed();
	}

	private static void checkHeld(GameTestHelper helper, ItemStack stack, Fluid fluid, long droplets) {
		FluidContainers.Held held = FluidContainers.held(stack);
		check(helper, held != null && held.fluid() == fluid && held.droplets() == droplets, stack + " holds " + held);
	}

	/** One bucket of {@code fluid} out of {@code stack} leaves one {@code empty}, also when asked inside a transaction. */
	private static void checkDrained(GameTestHelper helper, ItemStack stack, Fluid fluid, Item empty) {
		ItemStack left = FluidContainers.drained(stack, fluid, FluidConstants.BUCKET);
		check(helper, left != null && left.is(empty) && left.getCount() == 1, stack + " left " + left);
		try (Transaction transaction = Transaction.openOuter()) {
			ItemStack inside = FluidContainers.drained(stack, fluid, FluidConstants.BUCKET);
			check(helper, inside != null && inside.is(empty), stack + " left " + inside + " inside a transaction");
		}
	}

	/** An engine placed with no receiver around points west, and so does its rule. */
	@GameTest
	public void newEngineFacesWest(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		checkFacing(helper, ENGINE, Direction.WEST);
		check(helper, engineAt(helper, ENGINE).rule().facing().name().equals(Direction.WEST.name()),
				"the rule faces " + engineAt(helper, ENGINE).rule().facing());
		helper.succeed();
	}

	/** With a receiver (another engine) above, a placed engine turns up: east and down come before it. */
	@GameTest
	public void engineTurnsUpToAReceiverAbove(GameTestHelper helper) {
		helper.setBlock(ENGINE.above(), ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		checkFacing(helper, ENGINE, Direction.UP);
		helper.succeed();
	}

	/**
	 * Receivers above and north: the placed engine faces up. A sneaking click with BuildCraft's
	 * wrench does nothing; a plain click turns it to the next receiver, north.
	 */
	@GameTest
	public void wrenchTurnsToNextReceiver(GameTestHelper helper) {
		helper.setBlock(ENGINE.above(), ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		helper.setBlock(ENGINE.north(), ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.ELECTRICAL));
		checkFacing(helper, ENGINE, Direction.UP);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		player.setShiftKeyDown(true);
		helper.useBlock(ENGINE, player);
		checkFacing(helper, ENGINE, Direction.UP);
		player.setShiftKeyDown(false);
		helper.useBlock(ENGINE, player);
		checkFacing(helper, ENGINE, Direction.NORTH);
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		helper.runAfterDelay(1, () -> {
			check(helper, engine.rule().facing().name().equals(Direction.NORTH.name()), "the rule faces " + engine.rule().facing());
			helper.succeed();
		});
	}

	/**
	 * Receivers on all six sides: the placed engine turns from west to east; then each click goes
	 * to the next face in the order down, up, north, south, west and wraps back to east. Forestry's
	 * wrench and IndustrialCraft's turn it as BuildCraft's does.
	 */
	@GameTest
	public void wrenchFollowsTheTurnOrderAndWraps(GameTestHelper helper) {
		for (Direction direction : Direction.values()) {
			helper.setBlock(ENGINE.relative(direction), ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		}
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		checkFacing(helper, ENGINE, Direction.EAST);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Direction[] order = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
		for (int i = 0; i < order.length; i++) {
			ItemStack wrench = new ItemStack(i % 2 == 0 ? ForestryItems.WRENCH : Ic2Tools.WRENCH);
			player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
			helper.useBlock(ENGINE, player);
			checkFacing(helper, ENGINE, order[i]);
		}
		helper.succeed();
	}

	/**
	 * A powered engine holding energy, with another engine to its west (where it points), delivers
	 * a stroke: the receiver's store fills and turns into its energy.
	 */
	@GameTest(maxTicks = DELIVERY_TICKS)
	public void poweredEngineDeliversToTheReceiverInFront(GameTestHelper helper) {
		BlockPos receiverPos = ENGINE.west();
		helper.setBlock(receiverPos, ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		checkFacing(helper, ENGINE, Direction.WEST);
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.rule().setEnergy(1000);
		helper.setBlock(ENGINE.east(), Blocks.REDSTONE_BLOCK);
		ForestryEngineBlockEntity receiver = engineAt(helper, receiverPos);
		helper.succeedWhen(() -> {
			check(helper, receiver.rule().energy() > 0, "the receiver holds no energy");
			check(helper, engine.rule().energy() < 1000, "the engine still holds " + engine.rule().energy());
		});
	}

	/**
	 * Peat in the fuel slot of a powered peat-fired engine: one peat leaves the slot and the energy
	 * then rises by 1 each tick. Its unpowered twin takes nothing and does not burn.
	 */
	@GameTest
	public void peatBurnsOnlyUnderRedstone(GameTestHelper helper) {
		BlockPos powered = new BlockPos(2, 2, 2);
		BlockPos twin = new BlockPos(5, 2, 5);
		helper.setBlock(powered, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		helper.setBlock(twin, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		ForestryEngineBlockEntity engine = engineAt(helper, powered);
		ForestryEngineBlockEntity unpowered = engineAt(helper, twin);
		engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(ForestryResources.PEAT, 2));
		unpowered.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(ForestryResources.PEAT, 2));
		helper.setBlock(powered.west(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(WARM_UP, () -> {
			PeatEngineRule rule = (PeatEngineRule) engine.rule();
			check(helper, rule.burnTime() > 0 && engine.burning(), "the powered engine does not burn");
			check(helper, engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT).getCount() == 1,
					"the fuel slot holds " + engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT));
			int before = engine.rule().energy();
			helper.runAfterDelay(MEASURED, () -> {
				check(helper, engine.rule().energy() == before + MEASURED,
						"energy " + before + " then " + engine.rule().energy() + " after " + MEASURED + " ticks");
				check(helper, unpowered.getItem(ForestryEngineBlockEntity.FUEL_SLOT).getCount() == 2,
						"the unpowered engine took fuel: " + unpowered.getItem(ForestryEngineBlockEntity.FUEL_SLOT));
				check(helper, !unpowered.burning() && unpowered.rule().energy() == 0, "the unpowered engine burns");
				helper.succeed();
			});
		});
	}

	/** A burning engine one burn tick short of an ash puts that ash into the first waste slot and starts counting again. */
	@GameTest
	public void ashGoesToTheWasteSlots(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		burningOneTickShortOfAsh(engine);
		helper.succeedWhen(() -> {
			ItemStack waste = engine.getItem(ForestryEngineBlockEntity.FIRST_WASTE_SLOT);
			check(helper, waste.is(ForestryResources.ASH) && waste.getCount() == 1, "the first waste slot holds " + waste);
			int counter = ((PeatEngineRule) engine.rule()).ashProgress();
			check(helper, counter < PeatEngineRule.BURN_TICKS_PER_ASH - 1, "ash counter " + counter);
		});
	}

	/** With an item pipe on its east side, the new ash and the ash already in the waste slots leave into the pipe. */
	@GameTest
	public void ashLeavesIntoAPipe(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		BlockPos pipe = ENGINE.east();
		helper.setBlock(pipe, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.setItem(ForestryEngineBlockEntity.FIRST_WASTE_SLOT, new ItemStack(ForestryResources.ASH, 3));
		burningOneTickShortOfAsh(engine);
		ItemPipeBlockEntity pipeEntity = helper.getBlockEntity(pipe, ItemPipeBlockEntity.class);
		helper.succeedWhen(() -> {
			check(helper, engine.getItem(ForestryEngineBlockEntity.FIRST_WASTE_SLOT).isEmpty(),
					"the waste slot holds " + engine.getItem(ForestryEngineBlockEntity.FIRST_WASTE_SLOT));
			int inPipe = 0;
			for (TravelingItem<ItemStack> item : pipeEntity.items()) {
				if (item.stack().is(ForestryResources.ASH)) {
					inPipe += item.stack().getCount();
				}
			}
			check(helper, inPipe == 4, "the pipe carries " + inPipe + " ash");
		});
	}

	/**
	 * The item lookup on a side of the peat-fired engine takes peat (into the fuel slot) but no
	 * stone, and gives ash; on the front it reaches nothing.
	 */
	@GameTest
	public void peatEngineSlotsOpenToAutomationButOnTheFront(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.setItem(ForestryEngineBlockEntity.FIRST_WASTE_SLOT + 2, new ItemStack(ForestryResources.ASH, 5));
		Storage<ItemVariant> side = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ENGINE), Direction.UP);
		check(helper, side != null, "no item storage on the top");
		check(helper, StorageUtil.simulateInsert(side, ItemVariant.of(ForestryResources.PEAT), 1, null) == 1, "the top refuses peat");
		check(helper, StorageUtil.simulateInsert(side, ItemVariant.of(Items.STONE), 1, null) == 0, "the top takes stone");
		check(helper, StorageUtil.simulateExtract(side, ItemVariant.of(ForestryResources.ASH), 5, null) == 5, "the top gives no ash");
		Storage<ItemVariant> front = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ENGINE), Direction.WEST);
		check(helper, front == null || StorageUtil.simulateInsert(front, ItemVariant.of(ForestryResources.PEAT), 1, null) == 0,
				"the front takes peat");
		check(helper, front == null || StorageUtil.simulateExtract(front, ItemVariant.of(ForestryResources.ASH), 1, null) == 0,
				"the front gives ash");
		helper.succeed();
	}

	/**
	 * A lava bucket, then a water bucket, in the biogas engine's slot: the lava goes to the heating
	 * tank, the water to the fuel tank, a bucket each, and the empty bucket stays in the slot.
	 */
	@GameTest
	public void bucketsFillTheTwoTanks(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(Items.LAVA_BUCKET));
		helper.runAfterDelay(2, () -> {
			check(helper, rule.heatingTank().amount() == 1000 && rule.fuelTank().amount() == 0,
					"heating " + rule.heatingTank().amount() + ", fuel " + rule.fuelTank().amount());
			checkEmptyBucket(helper, engine);
			engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(Items.WATER_BUCKET));
			helper.runAfterDelay(2, () -> {
				check(helper, rule.fuelTank().amount() == 1000 && "minecraft:water".equals(rule.fuelTank().fluid()),
						"fuel " + rule.fuelTank().amount() + " of " + rule.fuelTank().fluid());
				check(helper, rule.heatingTank().amount() == 1000, "heating " + rule.heatingTank().amount());
				checkEmptyBucket(helper, engine);
				helper.succeed();
			});
		});
	}

	/**
	 * Two cans of biomass in the biogas engine's slot: each tick pours one and uses it up, and no
	 * empty can stays in the slot or falls.
	 */
	@GameTest
	public void stackOfTwoBiomassCansEmptiesOnePerTick(GameTestHelper helper) {
		ForestryEngineBlockEntity engine = biogasHolding(helper, filled(ForestryContainers.CAN, ForestryFluids.BIOMASS, 2));
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		tickOnce(helper, engine);
		ItemStack slot = engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT);
		check(helper, rule.fuelTank().amount() == 1000 && "good-old-times:biomass".equals(rule.fuelTank().fluid()),
				"after a tick: " + rule.fuelTank().amount() + " of " + rule.fuelTank().fluid());
		check(helper, slot.is(ForestryContainers.filled(ForestryContainers.CAN, ForestryFluids.BIOMASS)) && slot.getCount() == 1,
				"after a tick the slot holds " + slot);
		tickOnce(helper, engine);
		check(helper, rule.fuelTank().amount() == 2000, "after two ticks: " + rule.fuelTank().amount());
		checkUsedUp(helper, engine);
		helper.succeed();
	}

	/** A milk bucket in the biogas engine's slot: the fuel tank gets 1000 units of milk and the empty bucket stays. */
	@GameTest
	public void milkBucketFillsTheEngineAndLeavesABucket(GameTestHelper helper) {
		ForestryEngineBlockEntity engine = biogasHolding(helper, new ItemStack(Items.MILK_BUCKET));
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		tickOnce(helper, engine);
		check(helper, rule.fuelTank().amount() == 1000 && "good-old-times:milk".equals(rule.fuelTank().fluid()),
				"fuel " + rule.fuelTank().amount() + " of " + rule.fuelTank().fluid());
		checkEmptyBucket(helper, engine);
		helper.succeed();
	}

	/** A bottle of water counts as a whole bucket and leaves the glass bottle; another potion stays. */
	@GameTest
	public void waterBottleFillsTheEngineAndLeavesTheGlass(GameTestHelper helper) {
		ForestryEngineBlockEntity engine = biogasHolding(helper, PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS));
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		tickOnce(helper, engine);
		check(helper, rule.fuelTank().amount() == 0 && engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT).is(Items.POTION),
				"the engine took a potion of swiftness");
		engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, PotionContents.createItemStack(Items.POTION, Potions.WATER));
		tickOnce(helper, engine);
		check(helper, rule.fuelTank().amount() == 1000 && "minecraft:water".equals(rule.fuelTank().fluid()),
				"fuel " + rule.fuelTank().amount() + " of " + rule.fuelTank().fluid());
		ItemStack slot = engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT);
		check(helper, slot.is(Items.GLASS_BOTTLE) && slot.getCount() == 1, "the slot holds " + slot);
		helper.succeed();
	}

	/** A wax capsule of seed oil in the biogas engine's slot: the fuel tank gets 1000 units and nothing is left. */
	@GameTest
	public void seedOilCapsuleIsUsedUp(GameTestHelper helper) {
		ForestryEngineBlockEntity engine = biogasHolding(helper, filled(ForestryContainers.WAX_CAPSULE, ForestryFluids.SEED_OIL, 1));
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		tickOnce(helper, engine);
		check(helper, rule.fuelTank().amount() == 1000 && "good-old-times:seed_oil".equals(rule.fuelTank().fluid()),
				"fuel " + rule.fuelTank().amount() + " of " + rule.fuelTank().fluid());
		checkUsedUp(helper, engine);
		helper.succeed();
	}

	/** A lava can goes to the heating tank, and one that does not fit whole waits in the slot. */
	@GameTest
	public void lavaCanHeatsAndWaitsForRoom(GameTestHelper helper) {
		ForestryEngineBlockEntity engine = biogasHolding(helper, filled(ForestryContainers.CAN, Fluids.LAVA, 2));
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		rule.heatingTank().fill("minecraft:lava", BiogasEngineRule.TANK_CAPACITY - 1999, true);
		tickOnce(helper, engine);
		tickOnce(helper, engine);
		check(helper, rule.heatingTank().amount() == BiogasEngineRule.TANK_CAPACITY - 999 && rule.fuelTank().amount() == 0,
				"heating " + rule.heatingTank().amount() + ", fuel " + rule.fuelTank().amount());
		ItemStack slot = engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT);
		check(helper, slot.is(ForestryContainers.filled(ForestryContainers.CAN, Fluids.LAVA)) && slot.getCount() == 1,
				"the slot holds " + slot);
		helper.succeed();
	}

	/** Apple juice is no fuel: its can stays in the biogas engine's slot and the tanks stay empty. */
	@GameTest
	public void juiceCanStaysInTheSlot(GameTestHelper helper) {
		ForestryEngineBlockEntity engine = biogasHolding(helper, filled(ForestryContainers.CAN, ForestryFluids.APPLE_JUICE, 1));
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		tickOnce(helper, engine);
		check(helper, rule.fuelTank().amount() == 0 && rule.heatingTank().amount() == 0,
				"fuel " + rule.fuelTank().amount() + ", heating " + rule.heatingTank().amount());
		ItemStack slot = engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT);
		check(helper, slot.is(ForestryContainers.filled(ForestryContainers.CAN, ForestryFluids.APPLE_JUICE)) && slot.getCount() == 1,
				"the slot holds " + slot);
		helper.succeed();
	}

	/**
	 * Two lava cells, a container the table does not list: one pours each tick, the first of the pair
	 * is used up and the last leaves the empty cell.
	 */
	@GameTest
	public void cellsOfAnotherModFillTheEngine(GameTestHelper helper) {
		ForestryEngineBlockEntity engine = biogasHolding(helper, new ItemStack(Ic2Materials.LAVA_CELL, 2));
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		tickOnce(helper, engine);
		ItemStack slot = engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT);
		check(helper, rule.heatingTank().amount() == 1000 && slot.is(Ic2Materials.LAVA_CELL) && slot.getCount() == 1,
				"after a tick: heating " + rule.heatingTank().amount() + ", slot " + slot);
		tickOnce(helper, engine);
		tickOnce(helper, engine);
		slot = engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT);
		check(helper, rule.heatingTank().amount() == 2000 && slot.is(Ic2Materials.EMPTY_CELL) && slot.getCount() == 1,
				"in the end: heating " + rule.heatingTank().amount() + ", slot " + slot);
		helper.succeed();
	}

	/**
	 * The item lookup on every side of the biogas engine takes full containers of its fuels and of
	 * lava, of any mod, and refuses apple juice, biofuel, empty containers and stone; it gives
	 * nothing back, and the front takes nothing. A real insert puts the bucket in the slot.
	 */
	@GameTest
	public void hopperFeedsTheBiogasEngineOnlyItsLiquids(GameTestHelper helper) {
		ForestryEngineBlockEntity engine = biogasHolding(helper, ItemStack.EMPTY);
		ItemStack[] taken = {new ItemStack(Items.LAVA_BUCKET), new ItemStack(ForestryFluids.BIOMASS_BUCKET),
				filled(ForestryContainers.CAN, ForestryFluids.BIOMASS, 1), new ItemStack(Items.MILK_BUCKET),
				PotionContents.createItemStack(Items.POTION, Potions.WATER), new ItemStack(Ic2Materials.WATER_CELL)};
		ItemStack[] refused = {filled(ForestryContainers.CAN, ForestryFluids.APPLE_JUICE, 1), new ItemStack(ForestryFluids.BIOFUEL_BUCKET),
				new ItemStack(Items.BUCKET), new ItemStack(ForestryContainers.CAN), new ItemStack(Items.STONE)};
		for (Direction direction : Direction.values()) {
			Storage<ItemVariant> side = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ENGINE), direction);
			boolean front = direction == Direction.WEST;
			check(helper, front || side != null, "no item storage on " + direction);
			for (ItemStack container : taken) {
				long in = side == null ? 0 : StorageUtil.simulateInsert(side, ItemVariant.of(container), 1, null);
				check(helper, in == (front ? 0 : 1), direction + " took " + in + " of " + container);
			}
			for (ItemStack container : refused) {
				check(helper, side == null || StorageUtil.simulateInsert(side, ItemVariant.of(container), 1, null) == 0,
						direction + " took " + container);
			}
		}
		Storage<ItemVariant> top = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ENGINE), Direction.UP);
		try (Transaction transaction = Transaction.openOuter()) {
			top.insert(ItemVariant.of(Items.LAVA_BUCKET), 1, transaction);
			transaction.commit();
		}
		tickOnce(helper, engine);
		check(helper, ((BiogasEngineRule) engine.rule()).heatingTank().amount() == 1000, "the lava did not reach the tank");
		checkEmptyBucket(helper, engine);
		check(helper, StorageUtil.simulateExtract(top, ItemVariant.of(Items.BUCKET), 1, null) == 0, "the top gives the empty bucket");
		helper.succeed();
	}

	/**
	 * Shift-clicked in the screens of the peat-fired and of the biogas engine, cobblestone stays in the
	 * inventory, also with cobblestone already in the slot (from a world saved before the filter);
	 * a fuel goes in. No engine slot takes cobblestone by hand, and a waste slot not even ash.
	 */
	@GameTest
	public void shiftClickOfCobblestoneStaysInTheInventory(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		ForestryEngineBlockEntity peat = engineAt(helper, ENGINE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		AbstractContainerMenu menu = PeatEngineMenu.server(0, player.getInventory(), peat);
		checkShiftClick(helper, menu, player, peat, new ItemStack(ForestryResources.PEAT));
		for (int slot = 0; slot < peat.getContainerSize(); slot++) {
			check(helper, !menu.getSlot(slot).mayPlace(new ItemStack(Items.COBBLESTONE)), "peat slot " + slot + " takes cobblestone");
			check(helper, !menu.getSlot(slot).mayPlace(new ItemStack(ForestryResources.ASH)), "peat slot " + slot + " takes ash");
			check(helper, menu.getSlot(slot).mayPlace(new ItemStack(ForestryResources.PEAT)) == (slot == ForestryEngineBlockEntity.FUEL_SLOT),
					"peat slot " + slot + " is wrong about peat");
		}
		ForestryEngineBlockEntity biogas = biogasHolding(helper, ItemStack.EMPTY);
		menu = BiogasEngineMenu.server(0, player.getInventory(), biogas);
		checkShiftClick(helper, menu, player, biogas, new ItemStack(Items.WATER_BUCKET));
		check(helper, !menu.getSlot(0).mayPlace(new ItemStack(Items.COBBLESTONE)), "the biogas slot takes cobblestone");
		check(helper, !menu.getSlot(0).mayPlace(filled(ForestryContainers.CAN, ForestryFluids.APPLE_JUICE, 1)), "the biogas slot takes juice");
		helper.succeed();
	}

	/** The biogas engine's menu says which fluid heats and how much of it there is, apart from the fuel. */
	@GameTest
	public void biogasMenuSyncsTheHeatingFluid(GameTestHelper helper) {
		ForestryEngineBlockEntity engine = biogasHolding(helper, ItemStack.EMPTY);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BiogasEngineMenu menu = BiogasEngineMenu.server(0, player.getInventory(), engine);
		check(helper, menu.heatingFluid() == null && menu.fuelFluid() == null, "an empty engine names a fluid");
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		rule.heatingTank().fill("minecraft:lava", 3000, true);
		rule.fuelTank().fill("minecraft:water", 500, true);
		check(helper, menu.heatingFluid() == Fluids.LAVA && menu.heatingQty() == 3000, "heating " + menu.heatingFluid() + " " + menu.heatingQty());
		check(helper, menu.fuelFluid() == Fluids.WATER && menu.fuelQty() == 500, "fuel " + menu.fuelFluid() + " " + menu.fuelQty());
		BiogasEngineMenu client = BiogasEngineMenu.client(0, player.getInventory());
		client.setData(BiogasEngineMenu.DATA_HEATING_FLUID, BuiltInRegistries.FLUID.getId(Fluids.LAVA) + 1);
		check(helper, client.heatingFluid() == Fluids.LAVA, "the client reads " + client.heatingFluid());
		helper.succeed();
	}

	/** Shift-clicks cobblestone, twice, and {@code fuel} from the first hotbar slot (the ninth from the end of the menu). */
	private static void checkShiftClick(GameTestHelper helper, AbstractContainerMenu menu, Player player, ForestryEngineBlockEntity engine,
			ItemStack fuel) {
		int hotbar = menu.slots.size() - 9;
		player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 3));
		menu.quickMoveStack(player, hotbar);
		check(helper, engine.isEmpty() && player.getInventory().getItem(0).getCount() == 3, "cobblestone went into " + engine.kind());
		engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(Items.COBBLESTONE));
		menu.quickMoveStack(player, hotbar);
		check(helper, engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT).getCount() == 1, "cobblestone joined cobblestone in " + engine.kind());
		engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, ItemStack.EMPTY);
		player.getInventory().setItem(0, fuel.copy());
		menu.quickMoveStack(player, hotbar);
		check(helper, engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT).is(fuel.getItem()) && player.getInventory().getItem(0).isEmpty(),
				fuel + " did not go into " + engine.kind());
	}

	/** Places a biogas engine with {@code container} in its slot. */
	private static ForestryEngineBlockEntity biogasHolding(GameTestHelper helper, ItemStack container) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, container);
		return engine;
	}

	/** One server tick of the engine, run here so that a check sees exactly that many. */
	private static void tickOnce(GameTestHelper helper, ForestryEngineBlockEntity engine) {
		ForestryEngineBlockEntity.serverTick(helper.getLevel(), engine.getBlockPos(), engine.getBlockState(), engine);
	}

	private static ItemStack filled(LiquidContainerItem empty, Fluid fluid, int count) {
		return new ItemStack(ForestryContainers.filled(empty, fluid), count);
	}

	/** The container was used up: the slot is empty and nothing lies on the ground. */
	private static void checkUsedUp(GameTestHelper helper, ForestryEngineBlockEntity engine) {
		ItemStack slot = engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT);
		check(helper, slot.isEmpty(), "the slot holds " + slot);
		check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "an item fell");
	}

	/**
	 * Lava and biomass in the tanks, the heat just short of 1000 and redstone: the lava heats the
	 * engine past 1000, a cycle of biomass starts and the energy then rises by 5 each tick.
	 */
	@GameTest
	public void biomassBurnsOnceHeated(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		rule.heatingTank().fill("minecraft:lava", 1000, true);
		rule.fuelTank().fill("good-old-times:biomass", 5000, true);
		rule.setHeat(BiogasEngineRule.BURN_HEAT - 10);
		rule.setShutdown(true);
		helper.setBlock(ENGINE.east(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(WARM_UP, () -> {
			check(helper, rule.heat() > BiogasEngineRule.BURN_HEAT, "heat " + rule.heat());
			check(helper, rule.burnTime() > 0 && engine.burning(), "no cycle runs");
			check(helper, rule.fuelTank().amount() == 4000, "fuel " + rule.fuelTank().amount());
			int before = rule.energy();
			helper.runAfterDelay(MEASURED, () -> {
				check(helper, rule.energy() == before + 5 * MEASURED,
						"energy " + before + " then " + rule.energy() + " after " + MEASURED + " ticks");
				helper.succeed();
			});
		});
	}

	/**
	 * The fluid lookup finds the biogas engine's tanks on a side, not on the front: water goes to
	 * the fuel tank, lava to the heating tank, and the fuel tank holding water refuses biomass.
	 */
	@GameTest
	public void tanksTakeFluidsOnTheSidesOnly(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		BiogasEngineRule rule = (BiogasEngineRule) engine.rule();
		check(helper, FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ENGINE), Direction.WEST) == null,
				"a fluid storage on the front");
		Storage<FluidVariant> side = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ENGINE), Direction.UP);
		check(helper, side != null, "no fluid storage on the top");
		check(helper, insert(side, FluidVariant.of(Fluids.WATER)) == FluidConstants.BUCKET,
				"the top refuses water");
		check(helper, insert(side, FluidVariant.of(Fluids.LAVA)) == FluidConstants.BUCKET,
				"the top refuses lava");
		check(helper, insert(side, FluidVariant.of(ForestryFluids.BIOMASS)) == 0, "the water tank takes biomass");
		check(helper, rule.fuelTank().amount() == 1000 && rule.heatingTank().amount() == 1000,
				"fuel " + rule.fuelTank().amount() + ", heating " + rule.heatingTank().amount());
		helper.succeed();
	}

	private static long insert(Storage<FluidVariant> storage, FluidVariant fluid) {
		try (Transaction transaction = Transaction.openOuter()) {
			long inserted = storage.insert(fluid, FluidConstants.BUCKET, transaction);
			transaction.commit();
			return inserted;
		}
	}

	private static void checkEmptyBucket(GameTestHelper helper, ForestryEngineBlockEntity engine) {
		ItemStack slot = engine.getItem(ForestryEngineBlockEntity.FUEL_SLOT);
		check(helper, slot.is(Items.BUCKET) && slot.getCount() == 1, "the slot holds " + slot);
	}

	/**
	 * A BatBox facing a powered electrical engine: the engine takes EU and its energy then rises by
	 * 2 each tick. Its unpowered twin, fed the same way, takes no EU and gains nothing.
	 */
	@GameTest
	public void euBecomesMjUnderRedstone(GameTestHelper helper) {
		BlockPos powered = new BlockPos(2, 2, 2);
		BlockPos twin = new BlockPos(2, 2, 5);
		ElectricalEngineBlockEntity engine = electricalFedFromTheEast(helper, powered);
		ElectricalEngineBlockEntity unpowered = electricalFedFromTheEast(helper, twin);
		helper.setBlock(powered.north(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(WARM_UP, () -> {
			check(helper, engine.burning(), "the powered engine holds " + ((ElectricalEngineRule) engine.rule()).eu() + " EU");
			int before = engine.rule().energy();
			helper.runAfterDelay(MEASURED, () -> {
				check(helper, engine.rule().energy() == before + 2 * MEASURED,
						"energy " + before + " then " + engine.rule().energy() + " after " + MEASURED + " ticks");
				check(helper, ((ElectricalEngineRule) unpowered.rule()).eu() == 0 && unpowered.rule().energy() == 0,
						"the unpowered engine holds " + ((ElectricalEngineRule) unpowered.rule()).eu() + " EU, "
								+ unpowered.rule().energy() + " MJ");
				helper.succeed();
			});
		});
	}

	/** A packet of 2048 EU into a powered electrical engine: it keeps 12, gives back the rest and stays. */
	@GameTest
	public void hugePacketDoesNotExplode(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.ELECTRICAL));
		helper.setBlock(ENGINE.north(), Blocks.REDSTONE_BLOCK);
		ElectricalEngineBlockEntity engine = helper.getBlockEntity(ENGINE, ElectricalEngineBlockEntity.class);
		int rest = engine.inject(EuSide.EAST, 2048);
		check(helper, rest == 2048 - ElectricalEngineRule.NET_LIMIT, "gave back " + rest);
		check(helper, ((ElectricalEngineRule) engine.rule()).eu() == ElectricalEngineRule.NET_LIMIT,
				"holds " + ((ElectricalEngineRule) engine.rule()).eu() + " EU");
		helper.runAfterDelay(1, () -> {
			helper.assertBlockPresent(ForestryEnergy.block(ForestryEngineKind.ELECTRICAL), ENGINE);
			helper.succeed();
		});
	}

	/** A click with a charged RE battery: the battery gives all it holds and the engine's store takes exactly that. */
	@GameTest
	public void batteryClickFillsTheStore(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.ELECTRICAL));
		ElectricalEngineBlockEntity engine = helper.getBlockEntity(ENGINE, ElectricalEngineBlockEntity.class);
		ItemStack battery = Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY);
		int charge = Ic2Electric.charge(battery);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, battery);
		helper.useBlock(ENGINE, player);
		ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
		int eu = ((ElectricalEngineRule) engine.rule()).eu();
		check(helper, charge > 0 && eu == charge, "the store took " + eu + " of a battery holding " + charge);
		check(helper, Ic2Electric.charge(held) == charge - eu, "the battery still holds " + Ic2Electric.charge(held));
		helper.succeed();
	}

	/** An electrical engine at {@code pos} fed by a charged BatBox on its east side, facing it. */
	private static ElectricalEngineBlockEntity electricalFedFromTheEast(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, ForestryEnergy.block(ForestryEngineKind.ELECTRICAL));
		BlockPos box = pos.east();
		helper.setBlock(box, Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.WEST));
		helper.getBlockEntity(box, EuStorageBlockEntity.class).buffer().setEnergy(10000);
		return helper.getBlockEntity(pos, ElectricalEngineBlockEntity.class);
	}

	/**
	 * Each kind saved and loaded into a new block entity, before any tick: energy, heat (negative
	 * for the peat-fired one, as an idle one gets), piston progress and the MJ store come back, with
	 * the burn times, fuel and ash counter of the peat-fired engine, the tanks and shutdown of the
	 * biogas engine, the EU store of the electrical engine and the slots. The original lost energy
	 * and progress on load; here they are kept.
	 */
	@GameTest
	public void engineKeepsEnergyAndProgressThroughSave(GameTestHelper helper) {
		BlockPos peatPos = new BlockPos(1, 2, 1);
		BlockPos biogasPos = new BlockPos(3, 2, 3);
		BlockPos electricalPos = new BlockPos(5, 2, 5);
		helper.setBlock(peatPos, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		helper.setBlock(biogasPos, ForestryEnergy.block(ForestryEngineKind.BIOGAS));
		helper.setBlock(electricalPos, ForestryEnergy.block(ForestryEngineKind.ELECTRICAL));

		ForestryEngineBlockEntity peat = engineAt(helper, peatPos);
		fillCommon(peat, 1234, -56);
		PeatEngineRule peatRule = (PeatEngineRule) peat.rule();
		peatRule.setBurnTime(300);
		peatRule.setTotalBurnTime(5000);
		peatRule.setFuelItem("good-old-times:peat");
		peatRule.setAshProgress(4321);
		peat.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(ForestryResources.PEAT, 7));
		peat.setItem(ForestryEngineBlockEntity.FIRST_WASTE_SLOT + 1, new ItemStack(ForestryResources.ASH, 9));
		ForestryEngineBlockEntity peatLoaded = reload(helper, peat);
		checkCommon(helper, peatLoaded, 1234, -56);
		PeatEngineRule peatBack = (PeatEngineRule) peatLoaded.rule();
		check(helper, peatBack.burnTime() == 300 && peatBack.totalBurnTime() == 5000,
				"peat burn times " + peatBack.burnTime() + " / " + peatBack.totalBurnTime());
		check(helper, "good-old-times:peat".equals(peatBack.fuelItem()), "peat fuel " + peatBack.fuelItem());
		check(helper, peatBack.ashProgress() == 4321, "peat ash counter " + peatBack.ashProgress());
		ItemStack fuel = peatLoaded.getItem(ForestryEngineBlockEntity.FUEL_SLOT);
		ItemStack waste = peatLoaded.getItem(ForestryEngineBlockEntity.FIRST_WASTE_SLOT + 1);
		check(helper, fuel.is(ForestryResources.PEAT) && fuel.getCount() == 7, "peat fuel slot " + fuel);
		check(helper, waste.is(ForestryResources.ASH) && waste.getCount() == 9, "peat waste slot " + waste);

		ForestryEngineBlockEntity biogas = engineAt(helper, biogasPos);
		fillCommon(biogas, 45678, 1700);
		BiogasEngineRule biogasRule = (BiogasEngineRule) biogas.rule();
		biogasRule.fuelTank().fill("good-old-times:biomass", 2500, true);
		biogasRule.heatingTank().fill("minecraft:lava", 3000, true);
		biogasRule.setBurnTime(50);
		biogasRule.setTotalBurnTime(10000);
		biogasRule.setShutdown(true);
		biogas.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(Items.BUCKET));
		ForestryEngineBlockEntity biogasLoaded = reload(helper, biogas);
		checkCommon(helper, biogasLoaded, 45678, 1700);
		BiogasEngineRule biogasBack = (BiogasEngineRule) biogasLoaded.rule();
		check(helper, "good-old-times:biomass".equals(biogasBack.fuelTank().fluid()) && biogasBack.fuelTank().amount() == 2500,
				"fuel tank " + biogasBack.fuelTank().amount() + " of " + biogasBack.fuelTank().fluid());
		check(helper, biogasBack.heatingTank().amount() == 3000, "heating tank " + biogasBack.heatingTank().amount());
		check(helper, biogasBack.heatingTank().fill("minecraft:lava", 1, false) == 1, "the loaded heating tank refuses lava");
		check(helper, biogasBack.burnTime() == 50 && biogasBack.totalBurnTime() == 10000 && biogasBack.shutdown(),
				"biogas burn " + biogasBack.burnTime() + " / " + biogasBack.totalBurnTime() + ", shutdown " + biogasBack.shutdown());
		check(helper, biogasLoaded.getItem(ForestryEngineBlockEntity.FUEL_SLOT).is(Items.BUCKET),
				"biogas slot " + biogasLoaded.getItem(ForestryEngineBlockEntity.FUEL_SLOT));

		ForestryEngineBlockEntity electrical = engineAt(helper, electricalPos);
		fillCommon(electrical, 900, 0);
		((ElectricalEngineRule) electrical.rule()).setEu(4000);
		ForestryEngineBlockEntity electricalLoaded = reload(helper, electrical);
		checkCommon(helper, electricalLoaded, 900, 0);
		check(helper, electricalLoaded instanceof ElectricalEngineBlockEntity, "loaded " + electricalLoaded);
		check(helper, ((ElectricalEngineRule) electricalLoaded.rule()).eu() == 4000,
				"electrical store " + ((ElectricalEngineRule) electricalLoaded.rule()).eu());
		helper.succeed();
	}

	private static void fillCommon(ForestryEngineBlockEntity engine, int energy, int heat) {
		engine.rule().setEnergy(energy);
		engine.rule().setHeat(heat);
		engine.rule().setProgress(0.25F);
		engine.rule().buffer().setStored(7.5F);
	}

	private static void checkCommon(GameTestHelper helper, ForestryEngineBlockEntity engine, int energy, int heat) {
		check(helper, engine.rule().energy() == energy, engine.kind() + " energy " + engine.rule().energy());
		check(helper, engine.rule().heat() == heat, engine.kind() + " heat " + engine.rule().heat());
		check(helper, engine.rule().progress() == 0.25F, engine.kind() + " progress " + engine.rule().progress());
		check(helper, engine.rule().buffer().stored() == 7.5F, engine.kind() + " mj " + engine.rule().buffer().stored());
	}

	/** Saves {@code engine} and loads the tag into a new block entity of the same block. */
	private static ForestryEngineBlockEntity reload(GameTestHelper helper, ForestryEngineBlockEntity engine) {
		CompoundTag tag = engine.saveWithFullMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(engine.getBlockPos(), engine.getBlockState(), tag, helper.getLevel().registryAccess());
		check(helper, loaded instanceof ForestryEngineBlockEntity, "loaded " + loaded);
		return (ForestryEngineBlockEntity) loaded;
	}

	/** A peat-fired engine broken with fuel and ash in its slots spills them as items on the ground. */
	@GameTest
	public void brokenEngineDropsItsSlots(GameTestHelper helper) {
		helper.setBlock(ENGINE, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		ForestryEngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.setItem(ForestryEngineBlockEntity.FUEL_SLOT, new ItemStack(ForestryResources.PEAT, 7));
		engine.setItem(ForestryEngineBlockEntity.FIRST_WASTE_SLOT + 3, new ItemStack(ForestryResources.ASH, 9));
		helper.destroyBlock(ENGINE);
		int peat = 0;
		int ash = 0;
		for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM)) {
			if (entity.getItem().is(ForestryResources.PEAT)) {
				peat += entity.getItem().getCount();
			} else if (entity.getItem().is(ForestryResources.ASH)) {
				ash += entity.getItem().getCount();
			}
		}
		check(helper, peat == 7 && ash == 9, "on the ground: " + peat + " peat, " + ash + " ash");
		helper.succeed();
	}

	/** Sets the peat-fired engine burning peat, its ash counter one tick short of an ash. */
	private static void burningOneTickShortOfAsh(ForestryEngineBlockEntity engine) {
		PeatEngineRule rule = (PeatEngineRule) engine.rule();
		rule.setFuelItem("good-old-times:peat");
		rule.setBurnTime(100);
		rule.setTotalBurnTime(5000);
		rule.setAshProgress(PeatEngineRule.BURN_TICKS_PER_ASH - 1);
	}

	private static ForestryEngineBlockEntity engineAt(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, ForestryEngineBlockEntity.class);
	}

	private static void checkFacing(GameTestHelper helper, BlockPos pos, Direction expected) {
		Direction facing = helper.getBlockState(pos).getValue(ForestryEngineBlock.FACING);
		check(helper, facing == expected, "the engine at " + pos + " faces " + facing + ", not " + expected);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
