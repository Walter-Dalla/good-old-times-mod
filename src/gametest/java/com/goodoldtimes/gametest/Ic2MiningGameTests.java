package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import java.util.Arrays;
import java.util.List;

import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.ic2.GeneratorBlockEntity;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Mining;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.MinerBlockEntity;
import com.goodoldtimes.ic2.MinerMenu;
import com.goodoldtimes.ic2.PumpBlockEntity;
import com.goodoldtimes.ic2.PumpMenu;
import com.goodoldtimes.ic2.device.MinerRule;
import com.goodoldtimes.ic2.device.PumpRule;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of the IndustrialCraft 2 mining area. Numbers come from {@link PumpRule} and
 * {@code docs/modpack/industrialcraft-2-mineracao.md}: a pump with energy is ready after
 * {@link PumpRule#READY} ticks and pumps on that same tick.
 */
public class Ic2MiningGameTests {
	/** The pump's spot, above the source; the structure's floor is two blocks down. */
	private static final BlockPos PUMP = new BlockPos(3, 2, 3);
	private static final BlockPos BELOW = PUMP.below();
	/** Ticks a little after the first pumping, so the dropped item has settled. */
	private static final int AFTER_READY = PumpRule.READY + 5;
	/** How far from the pump a dropped item is looked for. */
	private static final double DROP_RADIUS = 2.0;
	/** What an empty geothermal generator keeps of the {@link PumpRule#LAVA_OFFER} 3000: half. */
	private static final int LAVA_TAKEN = 1500;
	/** A slot of the chest away from the first one. */
	private static final int CHEST_SLOT = 13;
	/** Ticks of charging before the menu is read. */
	private static final int MENU_TICKS = 10;
	/** Ticks a pump one charge short of ready needs to pump, with margin. */
	private static final int SHORT_WAIT = 5;
	/** The miner's spot; the floor of the structure is three blocks down. */
	private static final BlockPos MINER = new BlockPos(3, 3, 3);
	/** One tick to pick the target, then 50 ticks of the diamond drill (4 a tick toward 200). */
	private static final int MINER_DIG_TICKS = 1 + MinerRule.MINE_TICKS / 4;

	/** 200 EU charge the pump in 200 ticks; then the water source below becomes a water bucket, dropped beside it. */
	@GameTest(maxTicks = AFTER_READY + 20)
	public void pumpFillsABucketFromTheWaterBelow(GameTestHelper helper) {
		pool(helper, Blocks.WATER);
		PumpBlockEntity pump = pump(helper);
		pump.setItem(PumpBlockEntity.CONTAINER_SLOT, new ItemStack(Items.BUCKET));
		pump.rule().setEnergy(PumpRule.CAPACITY);
		helper.startSequence()
				.thenExecuteAfter(PumpRule.READY - 10, () -> {
					check(helper, pump.getItem(PumpBlockEntity.CONTAINER_SLOT).is(Items.BUCKET), "pumped before tick " + PumpRule.READY);
					check(helper, pump.rule().charge() > 0 && !pump.rule().ready(), "charge " + pump.rule().charge());
					helper.assertBlockPresent(Blocks.WATER, BELOW);
				})
				.thenExecuteAfter(AFTER_READY - (PumpRule.READY - 10), () -> {
					check(helper, pump.getItem(PumpBlockEntity.CONTAINER_SLOT).isEmpty(), "the bucket is still in the slot");
					check(helper, !helper.getBlockState(BELOW).is(Blocks.WATER) || !helper.getBlockState(BELOW).getFluidState().isSource(),
							"the source is still there: " + helper.getBlockState(BELOW));
					check(helper, pump.rule().charge() == 0 && pump.rule().energy() == 0,
							"charge " + pump.rule().charge() + ", energy " + pump.rule().energy());
					helper.assertItemEntityPresent(Items.WATER_BUCKET, PUMP, DROP_RADIUS);
				})
				.thenSucceed();
	}

	/**
	 * The lava source below goes to the geothermal generator east of the pump: 3000 offered, all
	 * taken at half worth (1500 units); the bucket in the slot stays empty and nothing drops.
	 */
	@GameTest(maxTicks = AFTER_READY + 20)
	public void pumpSendsLavaToTheGeothermalGeneratorBesideIt(GameTestHelper helper) {
		pool(helper, Blocks.LAVA);
		helper.setBlock(PUMP.east(), Ic2Generators.block(GeneratorKind.GEOTHERMAL).defaultBlockState());
		GeneratorBlockEntity generator = helper.getBlockEntity(PUMP.east(), GeneratorBlockEntity.class);
		PumpBlockEntity pump = pump(helper);
		pump.setItem(PumpBlockEntity.CONTAINER_SLOT, new ItemStack(Items.BUCKET));
		pump.rule().setEnergy(PumpRule.CAPACITY);
		helper.runAfterDelay(AFTER_READY, () -> {
			check(helper, !helper.getBlockState(BELOW).is(Blocks.LAVA), "the lava is still there");
			check(helper, pump.getItem(PumpBlockEntity.CONTAINER_SLOT).is(Items.BUCKET), "the bucket was used");
			// Taken on the pumping tick, then burnt one unit per tick while the generator works.
			int fuel = generator.fuel();
			check(helper, fuel > LAVA_TAKEN - (AFTER_READY - PumpRule.READY) - 2 && fuel <= LAVA_TAKEN, "lava in the generator " + fuel);
			helper.assertItemEntityNotPresent(Items.LAVA_BUCKET, PUMP, DROP_RADIUS);
			helper.succeed();
		});
	}

	/** With nothing in its own slot, the pump fills the empty bucket of the chest west of it, in place. */
	@GameTest(maxTicks = AFTER_READY + 20)
	public void pumpFillsABucketInsideAChestBesideIt(GameTestHelper helper) {
		pool(helper, Blocks.WATER);
		helper.setBlock(PUMP.west(), Blocks.CHEST.defaultBlockState());
		ChestBlockEntity chest = helper.getBlockEntity(PUMP.west(), ChestBlockEntity.class);
		chest.setItem(CHEST_SLOT, new ItemStack(Items.BUCKET));
		PumpBlockEntity pump = pump(helper);
		pump.rule().setEnergy(PumpRule.CAPACITY);
		helper.runAfterDelay(AFTER_READY, () -> {
			check(helper, chest.getItem(CHEST_SLOT).is(Items.WATER_BUCKET), "chest slot " + chest.getItem(CHEST_SLOT));
			check(helper, !helper.getBlockState(BELOW).is(Blocks.WATER) || !helper.getBlockState(BELOW).getFluidState().isSource(),
					"the source is still there");
			check(helper, pump.rule().charge() == 0, "charge " + pump.rule().charge());
			helper.assertItemEntityNotPresent(Items.WATER_BUCKET, PUMP, DROP_RADIUS);
			helper.succeed();
		});
	}

	/**
	 * After some ticks of charging the menu's energy and pump charge equal the block entity's, also on
	 * a client menu fed the shorts the game sends; shift-click routes a bucket and a battery.
	 */
	@GameTest
	public void pumpMenuShowsEnergyAndCharge(GameTestHelper helper) {
		PumpBlockEntity pump = pump(helper);
		pump.rule().setEnergy(PumpRule.CAPACITY);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		PumpMenu server = PumpMenu.server(1, player.getInventory(), pump);
		helper.runAfterDelay(MENU_TICKS, () -> {
			int energy = pump.rule().energy();
			int charge = pump.rule().charge();
			check(helper, charge > 0 && energy < PumpRule.CAPACITY, "the pump did not charge: charge " + charge + ", energy " + energy);
			check(helper, server.energy() == energy && server.charge() == charge,
					"server menu " + server.energy() + "/" + server.charge() + " vs " + energy + "/" + charge);

			PumpMenu client = PumpMenu.client(1, player.getInventory());
			client.setData(0, (short) energy);
			client.setData(1, (short) charge);
			check(helper, client.energy() == energy && client.charge() == charge,
					"client menu " + client.energy() + "/" + client.charge());
			check(helper, client.chargeLevel() == (float) charge / PumpRule.READY, "charge level " + client.chargeLevel());

			// Menu slots: 0 and 1 the pump, then the 27 inventory slots (player slots 9 … 35).
			int firstInventorySlot = PumpBlockEntity.SLOTS;
			player.getInventory().setItem(9, new ItemStack(Items.BUCKET));
			player.getInventory().setItem(10, new ItemStack(Ic2ElectricItems.SINGLE_USE_BATTERY));
			player.getInventory().setItem(11, new ItemStack(Items.STONE));
			server.quickMoveStack(player, firstInventorySlot);
			server.quickMoveStack(player, firstInventorySlot + 1);
			server.quickMoveStack(player, firstInventorySlot + 2);
			check(helper, pump.getItem(PumpBlockEntity.CONTAINER_SLOT).is(Items.BUCKET), "bucket not in the container slot");
			check(helper, pump.getItem(PumpBlockEntity.CHARGE_SLOT).is(Ic2ElectricItems.SINGLE_USE_BATTERY), "battery not in the charge slot");
			check(helper, player.getInventory().getItem(11).is(Items.STONE), "the stone moved");
			check(helper, !server.getSlot(PumpBlockEntity.CONTAINER_SLOT).mayPlace(new ItemStack(Items.STONE)), "the container slot takes stone");
			helper.succeed();
		});
	}

	/**
	 * A source of another fluid (BuildCraft oil) is taken by the game's bucket pickup when the slot
	 * holds a bucket: the oil bucket drops beside the pump, the slot empties and the charge goes to 0.
	 */
	@GameTest
	public void pumpPicksUpOilWithTheGameBucket(GameTestHelper helper) {
		pool(helper, BuildCraftFluids.OIL_BLOCK);
		PumpBlockEntity pump = almostReadyPump(helper);
		pump.setItem(PumpBlockEntity.CONTAINER_SLOT, new ItemStack(Items.BUCKET));
		helper.runAfterDelay(SHORT_WAIT, () -> {
			check(helper, !helper.getBlockState(BELOW).is(BuildCraftFluids.OIL_BLOCK)
					|| !helper.getBlockState(BELOW).getFluidState().isSource(), "the oil source is still there");
			check(helper, pump.getItem(PumpBlockEntity.CONTAINER_SLOT).isEmpty(), "the bucket is still in the slot");
			check(helper, pump.rule().charge() < PumpRule.READY, "charge " + pump.rule().charge());
			helper.assertItemEntityPresent(BuildCraftFluids.OIL_BUCKET, PUMP, DROP_RADIUS);
			helper.succeed();
		});
	}

	/** One cell of a stack of three becomes a water cell, dropped beside the pump; two stay in the slot. */
	@GameTest
	public void pumpFillsOneCellOfTheStack(GameTestHelper helper) {
		pool(helper, Blocks.WATER);
		PumpBlockEntity pump = almostReadyPump(helper);
		pump.setItem(PumpBlockEntity.CONTAINER_SLOT, new ItemStack(Ic2Materials.EMPTY_CELL, 3));
		helper.runAfterDelay(SHORT_WAIT, () -> {
			ItemStack left = pump.getItem(PumpBlockEntity.CONTAINER_SLOT);
			check(helper, left.is(Ic2Materials.EMPTY_CELL) && left.getCount() == 2, "slot " + left);
			helper.assertItemEntityPresent(Ic2Materials.WATER_CELL, PUMP, DROP_RADIUS);
			helper.succeed();
		});
	}

	/** Hoppers reach the charge slot through the bottom and the container slot through the other five faces. */
	@GameTest
	public void pumpHopperFacesReachTheirSlots(GameTestHelper helper) {
		PumpBlockEntity pump = pump(helper);
		for (Direction side : Direction.values()) {
			int expected = side == Direction.DOWN ? PumpBlockEntity.CHARGE_SLOT : PumpBlockEntity.CONTAINER_SLOT;
			int[] slots = pump.getSlotsForFace(side);
			check(helper, slots.length == 1 && slots[0] == expected, side + " reaches " + Arrays.toString(slots));
		}
		check(helper, pump.canPlaceItemThroughFace(PumpBlockEntity.CONTAINER_SLOT, new ItemStack(Items.BUCKET), Direction.UP),
				"a bucket does not go in from the top");
		check(helper, !pump.canPlaceItemThroughFace(PumpBlockEntity.CONTAINER_SLOT, new ItemStack(Items.STONE), Direction.UP),
				"stone goes in from the top");
		helper.succeed();
	}

	/** A packet above 32 EU blows the pump up; 32 EU is taken. */
	@GameTest
	public void pumpBlowsUpAbove32Eu(GameTestHelper helper) {
		PumpBlockEntity pump = pump(helper);
		int rest = pump.inject(EuSide.UP, PumpRule.MAX_INPUT);
		check(helper, rest == 0 && pump.rule().energy() == PumpRule.MAX_INPUT, "32 EU: rest " + rest + ", energy " + pump.rule().energy());
		pump.inject(EuSide.UP, PumpRule.MAX_INPUT + 1);
		helper.runAfterDelay(1, () -> {
			check(helper, !helper.getBlockState(PUMP).is(Ic2Mining.PUMP), "the pump stands: " + helper.getBlockState(PUMP));
			helper.succeed();
		});
	}

	/**
	 * The mining pipe's item refuses a player's placement (the slot and the stack stay as they were);
	 * a pipe and a tip set in the world stay put when a neighbour changes beside them.
	 */
	@GameTest
	public void miningPipeIsNotPlacedByHandAndStaysWhereTheMinerSetIt(GameTestHelper helper) {
		BlockPos floor = new BlockPos(1, 1, 1);
		helper.setBlock(floor, Blocks.STONE.defaultBlockState());
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack pipes = new ItemStack(Ic2Mining.MINING_PIPE_ITEM, 4);
		player.setItemInHand(InteractionHand.MAIN_HAND, pipes);
		BlockPos absolute = helper.absolutePos(floor);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(0.0, 0.5, 0.0), Direction.UP, absolute, false);
		InteractionResult result = Ic2Mining.MINING_PIPE_ITEM.place(
				new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, pipes, hit));
		check(helper, !result.consumesAction(), "placing answered " + result);
		helper.assertBlockPresent(Blocks.AIR, floor.above());
		check(helper, pipes.getCount() == 4, "pipes left " + pipes.getCount());

		BlockPos pipe = new BlockPos(3, 3, 3);
		helper.setBlock(pipe, Ic2Mining.MINING_PIPE.defaultBlockState());
		helper.setBlock(pipe.below(), Ic2Mining.MINING_PIPE_TIP.defaultBlockState());
		helper.setBlock(pipe.east(), Blocks.STONE.defaultBlockState());
		helper.setBlock(pipe.below().east(), Blocks.STONE.defaultBlockState());
		helper.setBlock(pipe.east(), Blocks.AIR.defaultBlockState());
		helper.runAfterDelay(2, () -> {
			helper.assertBlockPresent(Ic2Mining.MINING_PIPE, pipe);
			helper.assertBlockPresent(Ic2Mining.MINING_PIPE_TIP, pipe.below());
			helper.succeed();
		});
	}

	/**
	 * With a charged diamond drill, pipes and 1000 EU the miner takes a tick to pick its target, then
	 * mines the dirt under it in 50 ticks (4 a tick toward 200): the dirt drops beside it, the tip
	 * takes its place and one pipe leaves the slot. The wrench knows the miner.
	 */
	@GameTest(maxTicks = MINER_DIG_TICKS + 20)
	public void minerDigsTheBlockBelowAndLowersThePipe(GameTestHelper helper) {
		helper.setBlock(MINER.below(2), Blocks.STONE.defaultBlockState());
		helper.setBlock(MINER.below(), Blocks.DIRT.defaultBlockState());
		MinerBlockEntity miner = miner(helper);
		miner.setItem(MinerBlockEntity.DRILL_SLOT, Ic2Electric.charged(Ic2Tools.DIAMOND_DRILL));
		miner.setItem(MinerBlockEntity.PIPE_SLOT, new ItemStack(Ic2Mining.MINING_PIPE_ITEM, 4));
		miner.rule().setEnergy(MinerRule.CAPACITY);
		check(helper, Ic2Mining.MINER.wrenchTarget() == WrenchRule.Target.MINER, "wrench target " + Ic2Mining.MINER.wrenchTarget());
		helper.startSequence()
				.thenExecuteAfter(MINER_DIG_TICKS - 2, () -> {
					helper.assertBlockPresent(Blocks.DIRT, MINER.below());
					helper.assertBlockProperty(MINER, MachineBlock.ACTIVE, true);
				})
				.thenExecuteAfter(4, () -> {
					helper.assertBlockPresent(Ic2Mining.MINING_PIPE_TIP, MINER.below());
					helper.assertBlockPresent(Blocks.STONE, MINER.below(2));
					ItemStack pipes = miner.getItem(MinerBlockEntity.PIPE_SLOT);
					check(helper, pipes.getCount() == 3, "pipes left " + pipes);
					helper.assertItemEntityPresent(Items.DIRT, MINER, DROP_RADIUS);
				})
				.thenSucceed();
	}

	/**
	 * With no drill the miner pulls its pipe up, one piece every 20 ticks: the tip first, with the
	 * cobblestone of the pipe slot put in its place, then the piece above; both pieces go into the
	 * chest beside the miner as mining pipes.
	 */
	@GameTest(maxTicks = 2 * MinerRule.WITHDRAW_TICKS + 20)
	public void minerRetractsThePipeWithoutADrill(GameTestHelper helper) {
		helper.setBlock(MINER.below(), Ic2Mining.MINING_PIPE.defaultBlockState());
		helper.setBlock(MINER.below(2), Ic2Mining.MINING_PIPE_TIP.defaultBlockState());
		helper.setBlock(MINER.west(), Blocks.CHEST.defaultBlockState());
		ChestBlockEntity chest = helper.getBlockEntity(MINER.west(), ChestBlockEntity.class);
		MinerBlockEntity miner = miner(helper);
		miner.setItem(MinerBlockEntity.PIPE_SLOT, new ItemStack(Items.COBBLESTONE));
		miner.rule().setEnergy(MinerRule.CAPACITY);
		helper.startSequence()
				.thenExecuteAfter(MinerRule.WITHDRAW_TICKS + 2, () -> {
					helper.assertBlockPresent(Blocks.COBBLESTONE, MINER.below(2));
					helper.assertBlockPresent(Ic2Mining.MINING_PIPE_TIP, MINER.below());
					check(helper, miner.getItem(MinerBlockEntity.PIPE_SLOT).isEmpty(), "the cobblestone is still in the slot");
				})
				.thenExecuteAfter(MinerRule.WITHDRAW_TICKS, () -> {
					helper.assertBlockPresent(Blocks.AIR, MINER.below());
					int pipes = 0;
					for (int slot = 0; slot < chest.getContainerSize(); slot++) {
						if (chest.getItem(slot).is(Ic2Mining.MINING_PIPE_ITEM)) {
							pipes += chest.getItem(slot).getCount();
						}
					}
					check(helper, pipes == 2, "pipes in the chest " + pipes);
					check(helper, miner.rule().energy() == MinerRule.CAPACITY - 2 * 2 * MinerRule.WITHDRAW_TICKS,
							"energy " + miner.rule().energy());
				})
				.thenSucceed();
	}

	/**
	 * With the tip one block under it and a charged density scanner, the miner scans the tip's layer
	 * (range 2) and takes the iron ore east of the shaft instead of the stone under the tip; the ore
	 * goes out as raw iron and the tip stays where it was.
	 */
	@GameTest(maxTicks = MINER_DIG_TICKS + 20)
	public void minerWithScannerFetchesTheOreBesideTheShaft(GameTestHelper helper) {
		BlockPos layer = MINER.below();
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				helper.setBlock(layer.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
				helper.setBlock(layer.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
			}
		}
		helper.setBlock(layer, Ic2Mining.MINING_PIPE_TIP.defaultBlockState());
		helper.setBlock(layer.east(), Blocks.IRON_ORE.defaultBlockState());
		MinerBlockEntity miner = miner(helper);
		miner.setItem(MinerBlockEntity.DRILL_SLOT, Ic2Electric.charged(Ic2Tools.DIAMOND_DRILL));
		miner.setItem(MinerBlockEntity.SCANNER_SLOT, Ic2Electric.charged(Ic2Tools.OD_SCANNER));
		miner.setItem(MinerBlockEntity.PIPE_SLOT, new ItemStack(Ic2Mining.MINING_PIPE_ITEM, 4));
		miner.rule().setEnergy(MinerRule.CAPACITY);
		helper.runAfterDelay(MINER_DIG_TICKS + 2, () -> {
			helper.assertBlockPresent(Blocks.AIR, layer.east());
			helper.assertBlockPresent(Ic2Mining.MINING_PIPE_TIP, layer);
			helper.assertBlockPresent(Blocks.STONE, layer.below());
			check(helper, miner.getItem(MinerBlockEntity.PIPE_SLOT).getCount() == 4, "a pipe was used: " + miner.getItem(MinerBlockEntity.PIPE_SLOT));
			helper.assertItemEntityPresent(Items.RAW_IRON, MINER, DROP_RADIUS + 1.0);
			helper.succeed();
		});
	}

	/**
	 * The lava source under the miner goes to the ready pump on top of it: the pump's bucket comes
	 * out as a lava bucket, its charge goes back to 0, and a pipe tip takes the source's place.
	 */
	@GameTest(maxTicks = MINER_DIG_TICKS + 20)
	public void minerHandsLavaToThePump(GameTestHelper helper) {
		BlockPos source = MINER.below();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				helper.setBlock(source.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
				if (dx != 0 || dz != 0) {
					helper.setBlock(source.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
				}
			}
		}
		helper.setBlock(source, Blocks.LAVA.defaultBlockState());
		MinerBlockEntity miner = miner(helper);
		miner.setItem(MinerBlockEntity.DRILL_SLOT, Ic2Electric.charged(Ic2Tools.DIAMOND_DRILL));
		miner.setItem(MinerBlockEntity.PIPE_SLOT, new ItemStack(Ic2Mining.MINING_PIPE_ITEM, 4));
		miner.rule().setEnergy(MinerRule.CAPACITY);
		helper.setBlock(MINER.above(), Ic2Mining.PUMP.defaultBlockState());
		PumpBlockEntity pump = helper.getBlockEntity(MINER.above(), PumpBlockEntity.class);
		pump.setItem(PumpBlockEntity.CONTAINER_SLOT, new ItemStack(Items.BUCKET));
		pump.rule().setCharge(PumpRule.READY);
		helper.runAfterDelay(MINER_DIG_TICKS + 2, () -> {
			helper.assertBlockPresent(Ic2Mining.MINING_PIPE_TIP, source);
			check(helper, pump.getItem(PumpBlockEntity.CONTAINER_SLOT).isEmpty(), "the bucket is still in the pump");
			check(helper, pump.rule().charge() == 0, "pump charge " + pump.rule().charge());
			check(helper, miner.getItem(MinerBlockEntity.PIPE_SLOT).getCount() == 3, "pipes " + miner.getItem(MinerBlockEntity.PIPE_SLOT));
			helper.assertItemEntityPresent(Items.LAVA_BUCKET, MINER.above(), DROP_RADIUS);
			helper.succeed();
		});
	}

	/**
	 * The drill slot of the miner's menu takes the mining drill and the diamond drill and nothing
	 * else (not the chainsaw, not stone); shift-click routes a drill, a scanner, a battery and a
	 * block to their slots; the menu shows the miner's energy and ticker, also on a client menu fed
	 * the shorts the game sends.
	 */
	@GameTest
	public void minerMenuTakesOnlyDrillsInTheDrillSlot(GameTestHelper helper) {
		MinerBlockEntity miner = miner(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		MinerMenu server = MinerMenu.server(1, player.getInventory(), miner);
		Slot drill = server.getSlot(MinerBlockEntity.DRILL_SLOT);
		check(helper, drill.mayPlace(new ItemStack(Ic2Tools.MINING_DRILL)), "the mining drill is refused");
		check(helper, drill.mayPlace(new ItemStack(Ic2Tools.DIAMOND_DRILL)), "the diamond drill is refused");
		check(helper, !drill.mayPlace(new ItemStack(Ic2Tools.CHAINSAW)), "the chainsaw is taken");
		check(helper, !drill.mayPlace(new ItemStack(Items.STONE)), "stone is taken");
		check(helper, !server.getSlot(MinerBlockEntity.CHARGE_SLOT).mayPlace(new ItemStack(Ic2ElectricItems.LAPOTRON_CRYSTAL)),
				"the lapotron crystal is taken");

		// Menu slots: 0 to 3 the miner, then the 27 inventory slots (player slots 9 ... 35).
		int firstInventorySlot = MinerBlockEntity.SLOTS;
		player.getInventory().setItem(9, new ItemStack(Ic2Tools.MINING_DRILL));
		player.getInventory().setItem(10, new ItemStack(Ic2Tools.OD_SCANNER));
		player.getInventory().setItem(11, new ItemStack(Ic2ElectricItems.SINGLE_USE_BATTERY));
		player.getInventory().setItem(12, new ItemStack(Items.COBBLESTONE));
		for (int i = 0; i < 4; i++) {
			server.quickMoveStack(player, firstInventorySlot + i);
		}
		check(helper, miner.getItem(MinerBlockEntity.DRILL_SLOT).is(Ic2Tools.MINING_DRILL), "drill slot " + miner.getItem(MinerBlockEntity.DRILL_SLOT));
		check(helper, miner.getItem(MinerBlockEntity.SCANNER_SLOT).is(Ic2Tools.OD_SCANNER), "scanner slot " + miner.getItem(MinerBlockEntity.SCANNER_SLOT));
		check(helper, miner.getItem(MinerBlockEntity.CHARGE_SLOT).is(Ic2ElectricItems.SINGLE_USE_BATTERY),
				"charge slot " + miner.getItem(MinerBlockEntity.CHARGE_SLOT));
		check(helper, miner.getItem(MinerBlockEntity.PIPE_SLOT).is(Items.COBBLESTONE), "pipe slot " + miner.getItem(MinerBlockEntity.PIPE_SLOT));

		miner.rule().setEnergy(MinerRule.CAPACITY / 2);
		miner.rule().setTicker(-1);
		check(helper, server.energy() == MinerRule.CAPACITY / 2 && server.ticker() == -1, "server menu " + server.energy() + "/" + server.ticker());
		MinerMenu client = MinerMenu.client(1, player.getInventory());
		client.setData(0, (short) -40);
		client.setData(1, (short) -1);
		check(helper, client.energy() == -40 && client.ticker() == -1 && client.energyLevel() == 0.0F,
				"client menu " + client.energy() + "/" + client.ticker() + "/" + client.energyLevel());
		helper.succeed();
	}

	/**
	 * Hoppers reach the charge slot through the bottom, the pipe slot through the top, the drill slot
	 * through the face counter-clockwise from the front seen from above (west for a miner facing
	 * north, north for one facing east, as 1.95b) and the scanner slot through the other faces.
	 */
	@GameTest
	public void minerHopperFacesReachTheirSlots(GameTestHelper helper) {
		for (Direction front : List.of(Direction.NORTH, Direction.EAST)) {
			helper.setBlock(MINER, Ic2Mining.MINER.defaultBlockState().setValue(MachineBlock.FACING, front));
			MinerBlockEntity miner = helper.getBlockEntity(MINER, MinerBlockEntity.class);
			for (Direction side : Direction.values()) {
				int expected = side == Direction.DOWN ? MinerBlockEntity.CHARGE_SLOT
						: side == Direction.UP ? MinerBlockEntity.PIPE_SLOT
						: side == front.getCounterClockWise() ? MinerBlockEntity.DRILL_SLOT
						: MinerBlockEntity.SCANNER_SLOT;
				int[] slots = miner.getSlotsForFace(side);
				check(helper, slots.length == 1 && slots[0] == expected, "facing " + front + ": " + side + " reaches " + Arrays.toString(slots));
			}
		}
		helper.succeed();
	}

	/** A packet above 32 EU blows the miner up; 32 EU is taken. */
	@GameTest
	public void minerBlowsUpAbove32Eu(GameTestHelper helper) {
		MinerBlockEntity miner = miner(helper);
		int rest = miner.inject(EuSide.UP, MinerRule.MAX_INPUT);
		check(helper, rest == 0 && miner.rule().energy() == MinerRule.MAX_INPUT, "32 EU: rest " + rest + ", energy " + miner.rule().energy());
		miner.inject(EuSide.UP, MinerRule.MAX_INPUT + 1);
		helper.runAfterDelay(1, () -> {
			check(helper, !helper.getBlockState(MINER).is(Ic2Mining.MINER), "the miner stands: " + helper.getBlockState(MINER));
			helper.succeed();
		});
	}

	/**
	 * Energy, target, ticker and the block the miner is stuck on come back after a save and a load;
	 * a miner saved with no target and never stuck comes back with none.
	 */
	@GameTest
	public void minerSavesItsTargetTickerAndStuckBlock(GameTestHelper helper) {
		MinerBlockEntity miner = miner(helper);
		miner.rule().setEnergy(500);
		miner.rule().setTarget(5, -10, 7);
		miner.rule().setTicker(-1);
		miner.rule().setStuckOn("block.minecraft.bedrock");
		CompoundTag tag = miner.saveWithoutMetadata(helper.getLevel().registryAccess());
		MinerBlockEntity loaded = new MinerBlockEntity(helper.absolutePos(MINER), helper.getBlockState(MINER));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		MinerRule rule = loaded.rule();
		check(helper, rule.energy() == 500 && rule.targetX() == 5 && rule.targetY() == -10 && rule.targetZ() == 7,
				"energy " + rule.energy() + ", target " + rule.targetX() + " " + rule.targetY() + " " + rule.targetZ());
		check(helper, rule.ticker() == -1 && "block.minecraft.bedrock".equals(rule.stuckOn()), "ticker " + rule.ticker() + ", stuck on " + rule.stuckOn());

		tag.remove("target_y");
		tag.remove("stuck_on");
		MinerBlockEntity bare = new MinerBlockEntity(helper.absolutePos(MINER), helper.getBlockState(MINER));
		bare.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		check(helper, bare.rule().targetY() == MinerRule.NO_TARGET && !bare.rule().hasTarget(), "target y " + bare.rule().targetY());
		check(helper, bare.rule().stuckOn() == null, "stuck on " + bare.rule().stuckOn());
		helper.succeed();
	}

	/** The wrench on the top face (a miner never faces up) takes the miner out whole, not as a machine casing. */
	@GameTest
	public void wrenchRemovesTheMinerWhole(GameTestHelper helper) {
		miner(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack wrench = new ItemStack(Ic2Tools.WRENCH);
		player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
		Ic2Tools.WRENCH.wrench(wrench, helper.getLevel(), helper.absolutePos(MINER), player, InteractionHand.MAIN_HAND, Direction.UP);
		helper.assertBlockPresent(Blocks.AIR, MINER);
		helper.assertItemEntityPresent(Ic2Mining.MINER_ITEM, MINER, DROP_RADIUS);
		helper.assertItemEntityNotPresent(Ic2Materials.MACHINE_BLOCK_ITEM, MINER, DROP_RADIUS);
		helper.succeed();
	}

	/** Places the miner. */
	private static MinerBlockEntity miner(GameTestHelper helper) {
		helper.setBlock(MINER, Ic2Mining.MINER.defaultBlockState());
		return helper.getBlockEntity(MINER, MinerBlockEntity.class);
	}

	/** Places the pump. */
	private static PumpBlockEntity pump(GameTestHelper helper) {
		helper.setBlock(PUMP, Ic2Mining.PUMP.defaultBlockState());
		return helper.getBlockEntity(PUMP, PumpBlockEntity.class);
	}

	/** Places a pump one tick of charge short of ready, with a little energy. */
	private static PumpBlockEntity almostReadyPump(GameTestHelper helper) {
		PumpBlockEntity pump = pump(helper);
		pump.rule().setCharge(PumpRule.READY - 1);
		pump.rule().setEnergy(SHORT_WAIT);
		return pump;
	}

	/** A one-block pool of {@code fluid} under the pump: the source walled in by stone, so it neither spreads nor drains. */
	private static void pool(GameTestHelper helper, Block fluid) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				helper.setBlock(BELOW.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
				if (dx != 0 || dz != 0) {
					helper.setBlock(BELOW.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
				}
			}
		}
		helper.setBlock(BELOW, fluid.defaultBlockState());
	}
}
