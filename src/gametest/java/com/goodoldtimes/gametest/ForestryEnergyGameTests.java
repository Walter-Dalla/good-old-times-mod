package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.forestry.ForestryEnergy;
import com.goodoldtimes.forestry.ForestryEngineBlock;
import com.goodoldtimes.forestry.ForestryEngineBlockEntity;
import com.goodoldtimes.forestry.ForestryEngineKind;
import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.energy.PeatEngineRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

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
