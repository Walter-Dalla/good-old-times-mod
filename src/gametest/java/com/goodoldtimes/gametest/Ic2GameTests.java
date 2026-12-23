package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.ic2.CableBlockEntity;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.EuStorageMenu;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Energy;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.TransformerBlock;
import com.goodoldtimes.ic2.TransformerBlockEntity;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.RedstoneMode;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.energy.TransformerTier;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of the IndustrialCraft 2 electric blocks. Blocks stand side by side: a storage
 * block's facing touching another block's input face is a path of loss 0.1, with no cable.
 */
public class Ic2GameTests {
	/** The middle of the empty 8 × 8 × 8 structure, away from its walls. */
	private static final BlockPos A = new BlockPos(3, 2, 3);
	/** East of {@link #A}. */
	private static final BlockPos B = A.east();
	/** A second spot, three blocks south of {@link #A}, for a test that compares two setups. */
	private static final BlockPos C = A.south(3);
	private static final int TICKS = 10;
	/** Ticks between two steps of a sequence over which a per-tick rate is measured exactly. */
	private static final int MEASURED_TICKS = 5;
	/** The source of a folded cable line: a BatBox in the corner of the floor, facing up into the first cable. */
	private static final BlockPos LINE_SOURCE = new BlockPos(0, 0, 0);
	/** Long enough for two shocks to land: a hurt cow ignores the next hits for 10 ticks. */
	private static final int SHOCK_TICKS = 15;

	/** A BatBox facing another one fills it packet by packet, and loses exactly what it gives. */
	@GameTest
	public void batBoxFeedsTheBatBoxItFaces(GameTestHelper helper) {
		EuStorageBlockEntity a = storage(helper, A, StorageTier.BATBOX, Direction.EAST, 3200);
		EuStorageBlockEntity b = storage(helper, B, StorageTier.BATBOX, Direction.UP, 0);
		helper.runAfterDelay(TICKS, () -> {
			int gained = b.buffer().energy();
			check(helper, gained > 0, "B received nothing");
			check(helper, gained % 32 == 0, "B holds " + gained + ", not a multiple of 32");
			check(helper, a.buffer().energy() + gained == 3200, "A holds " + a.buffer().energy() + " after giving " + gained);
			helper.succeed();
		});
	}

	/** A BatBox beside A but not on A's facing gets nothing. */
	@GameTest
	public void batBoxOnlyFeedsThroughItsFace(GameTestHelper helper) {
		EuStorageBlockEntity a = storage(helper, A, StorageTier.BATBOX, Direction.WEST, 3200);
		EuStorageBlockEntity b = storage(helper, B, StorageTier.BATBOX, Direction.UP, 0);
		helper.runAfterDelay(TICKS, () -> {
			check(helper, b.buffer().energy() == 0, "B received " + b.buffer().energy());
			check(helper, a.buffer().energy() == 3200, "A gave " + (3200 - a.buffer().energy()));
			helper.succeed();
		});
	}

	/** An MFE packet (128) is above a BatBox's limit (32): the BatBox is gone, with no drop of itself. */
	@GameTest
	public void mfeBlowsUpTheBatBoxItFeeds(GameTestHelper helper) {
		storage(helper, A, StorageTier.MFE, Direction.EAST, 1280);
		storage(helper, B, StorageTier.BATBOX, Direction.UP, 0);
		helper.runAfterDelay(TICKS, () -> {
			helper.assertBlockPresent(Blocks.AIR, B);
			helper.assertItemEntityNotPresent(Ic2.storageItem(StorageTier.BATBOX), B, 8.0);
			helper.succeed();
		});
	}

	/** A block placed after the source's first emissions is found: the placement reaches the network. */
	@GameTest
	public void batBoxPlacedLaterIsFed(GameTestHelper helper) {
		storage(helper, A, StorageTier.BATBOX, Direction.EAST, 3200);
		helper.startSequence()
				.thenExecuteAfter(5, () -> storage(helper, B, StorageTier.BATBOX, Direction.UP, 0))
				.thenExecuteAfter(TICKS, () -> check(helper, energy(helper, B) > 0, "B placed later received nothing"))
				.thenSucceed();
	}

	/**
	 * A broken receiver leaves the network: the source stops giving energy away into it, and a new
	 * receiver placed on the same spot is fed again.
	 */
	@GameTest(maxTicks = 40)
	public void batBoxBrokenAndReplacedIsFedAgain(GameTestHelper helper) {
		storage(helper, A, StorageTier.BATBOX, Direction.EAST, 3200);
		storage(helper, B, StorageTier.BATBOX, Direction.UP, 0);
		int[] atBreak = new int[1];
		helper.startSequence()
				.thenExecuteAfter(TICKS, () -> {
					check(helper, energy(helper, B) > 0, "B was not fed before the break");
					helper.destroyBlock(B);
					atBreak[0] = energy(helper, A);
				})
				.thenExecuteAfter(5, () -> {
					check(helper, energy(helper, A) == atBreak[0],
							"A gave " + (atBreak[0] - energy(helper, A)) + " EU to a broken BatBox");
					storage(helper, B, StorageTier.BATBOX, Direction.UP, 0);
				})
				.thenExecuteAfter(TICKS, () -> check(helper, energy(helper, B) > 0, "the new B received nothing"))
				.thenSucceed();
	}

	/** Turning a feeding BatBox away from its receiver stops the flow. */
	@GameTest
	public void batBoxTurnedAwayStopsFeeding(GameTestHelper helper) {
		storage(helper, A, StorageTier.BATBOX, Direction.EAST, 3200);
		storage(helper, B, StorageTier.BATBOX, Direction.UP, 0);
		int[] atTurn = new int[1];
		helper.startSequence()
				.thenExecuteAfter(TICKS, () -> {
					check(helper, energy(helper, B) > 0, "B was not fed before the turn");
					BlockState state = helper.getBlockState(A);
					helper.setBlock(A, state.setValue(EuStorageBlock.FACING, Direction.NORTH));
					atTurn[0] = energy(helper, B);
				})
				.thenExecuteAfter(TICKS, () -> check(helper, energy(helper, B) == atTurn[0],
						"B grew from " + atTurn[0] + " to " + energy(helper, B) + " after the turn"))
				.thenSucceed();
	}

	/** Energy and redstone mode are written and read back. */
	@GameTest
	public void storageKeepsEnergyAndModeThroughSaveAndLoad(GameTestHelper helper) {
		EuStorageBlockEntity saved = storage(helper, A, StorageTier.MFSU, Direction.UP, 1234567);
		saved.buffer().setMode(RedstoneMode.HOLD_WHEN_POWERED_UNLESS_FULL);
		CompoundTag tag = saved.saveWithoutMetadata(helper.getLevel().registryAccess());
		check(helper, tag.getIntOr("energy", -1) == 1234567, "saved energy " + tag);
		check(helper, tag.getIntOr("redstone_mode", -1) == 5, "saved mode " + tag);

		EuStorageBlockEntity loaded = new EuStorageBlockEntity(helper.absolutePos(B), saved.getBlockState());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		check(helper, loaded.buffer().energy() == 1234567, "loaded energy " + loaded.buffer().energy());
		check(helper, loaded.buffer().mode() == RedstoneMode.HOLD_WHEN_POWERED_UNLESS_FULL, "loaded mode " + loaded.buffer().mode());

		CompoundTag wrong = tag.copy();
		wrong.putInt("redstone_mode", 9);
		wrong.putInt("energy", Integer.MAX_VALUE);
		EuStorageBlockEntity clamped = new EuStorageBlockEntity(helper.absolutePos(B), saved.getBlockState());
		clamped.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), wrong));
		check(helper, clamped.buffer().mode() == RedstoneMode.NOTHING, "mode 9 read as " + clamped.buffer().mode());
		check(helper, clamped.buffer().energy() == StorageTier.MFSU.capacity() + StorageTier.MFSU.output() - 1,
				"energy read as " + clamped.buffer().energy());
		helper.succeed();
	}

	/**
	 * A full MFSU's 10000000 EU crosses the 16-bit data channel in two halves; shift-click puts dust
	 * only in the lower slot and takes anything out; the screen stays usable within 8 blocks.
	 */
	@GameTest
	public void storageMenuCarriesTenMillionAndRoutesShiftClick(GameTestHelper helper) {
		int full = StorageTier.MFSU.capacity();
		EuStorageBlockEntity storage = storage(helper, A, StorageTier.MFSU, Direction.UP, full);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		EuStorageMenu server = EuStorageMenu.server(1, player.getInventory(), storage);
		check(helper, server.energy() == full, "server menu reads " + server.energy());

		// The game sends each data slot as a short; the client gets the halves sign-extended.
		EuStorageMenu client = EuStorageMenu.client(1, player.getInventory());
		client.setData(0, (short) (full & 0xFFFF));
		client.setData(1, (short) (full >>> 16));
		client.setData(2, (short) RedstoneMode.SIGNAL_WHEN_EMPTY.ordinal());
		client.setData(3, (short) StorageTier.MFSU.ordinal());
		check(helper, client.energy() == full, "client menu reads " + client.energy());
		check(helper, client.mode() == RedstoneMode.SIGNAL_WHEN_EMPTY && client.tier() == StorageTier.MFSU,
				"client menu reads " + client.mode() + " " + client.tier());

		// Menu slots: 0 upper, 1 lower, then the 27 inventory slots (player slots 9 … 35), then the hotbar.
		int firstInventorySlot = 2;
		player.getInventory().setItem(9, new ItemStack(Items.REDSTONE, 5));
		player.getInventory().setItem(10, new ItemStack(Items.STICK));
		server.quickMoveStack(player, firstInventorySlot);
		check(helper, storage.getItem(EuStorageBlockEntity.DISCHARGE_SLOT).getCount() == 5, "dust not moved to the lower slot");
		check(helper, storage.getItem(EuStorageBlockEntity.CHARGE_SLOT).isEmpty(), "dust went to the upper slot");
		server.quickMoveStack(player, firstInventorySlot + 1);
		check(helper, player.getInventory().getItem(10).is(Items.STICK), "the stick left the inventory");
		check(helper, storage.getItem(EuStorageBlockEntity.CHARGE_SLOT).isEmpty(), "the stick went into the storage");
		server.quickMoveStack(player, EuStorageBlockEntity.DISCHARGE_SLOT);
		check(helper, storage.getItem(EuStorageBlockEntity.DISCHARGE_SLOT).isEmpty(), "dust not taken out");
		check(helper, countOf(player.getInventory(), Items.REDSTONE) == 5, "dust lost on the way out");

		Vec3 centre = Vec3.atCenterOf(helper.absolutePos(A));
		player.setPos(centre.x + 7, centre.y, centre.z);
		check(helper, server.stillValid(player), "not usable at 7 blocks");
		player.setPos(centre.x + 9, centre.y, centre.z);
		check(helper, !server.stillValid(player), "still usable at 9 blocks");
		helper.succeed();
	}

	/** Each redstone dust in the lower slot gives 500 EU, one per tick, only while the 500 fit whole. */
	@GameTest
	public void redstoneDustGivesFiveHundredEu(GameTestHelper helper) {
		EuStorageBlockEntity empty = storage(helper, A, StorageTier.BATBOX, Direction.UP, 0);
		empty.setItem(EuStorageBlockEntity.DISCHARGE_SLOT, new ItemStack(Items.REDSTONE, 2));
		EuStorageBlockEntity nearlyFull = storage(helper, C, StorageTier.BATBOX, Direction.UP, 39600);
		nearlyFull.setItem(EuStorageBlockEntity.DISCHARGE_SLOT, new ItemStack(Items.REDSTONE, 2));
		helper.runAfterDelay(5, () -> {
			check(helper, empty.buffer().energy() == 1000, "empty BatBox holds " + empty.buffer().energy());
			check(helper, empty.getItem(EuStorageBlockEntity.DISCHARGE_SLOT).isEmpty(), "dust left: " + empty.getItem(1));
			check(helper, nearlyFull.buffer().energy() == 39600, "nearly full BatBox holds " + nearlyFull.buffer().energy());
			check(helper, nearlyFull.getItem(EuStorageBlockEntity.DISCHARGE_SLOT).getCount() == 2, "dust burnt: " + nearlyFull.getItem(1));
			helper.succeed();
		});
	}

	/**
	 * Mode 4 holds the output under strong power: a lever on the block gives it, a redstone torch
	 * on the ground beside it does not.
	 */
	@GameTest
	public void modeFourStopsOutputUnderALeverNotBesideATorch(GameTestHelper helper) {
		EuStorageBlockEntity levered = storage(helper, A, StorageTier.BATBOX, Direction.EAST, 3200);
		levered.buffer().setMode(RedstoneMode.HOLD_WHEN_POWERED);
		storage(helper, B, StorageTier.BATBOX, Direction.UP, 0);
		helper.setBlock(A.above(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		helper.pullLever(A.above());

		EuStorageBlockEntity torched = storage(helper, C, StorageTier.BATBOX, Direction.EAST, 3200);
		torched.buffer().setMode(RedstoneMode.HOLD_WHEN_POWERED);
		storage(helper, C.east(), StorageTier.BATBOX, Direction.UP, 0);
		helper.setBlock(C.north().below(), Blocks.STONE);
		helper.setBlock(C.north(), Blocks.REDSTONE_TORCH);

		helper.runAfterDelay(TICKS, () -> {
			helper.assertBlockProperty(A.above(), LeverBlock.POWERED, true);
			check(helper, energy(helper, B) == 0, "the levered BatBox gave " + energy(helper, B));
			check(helper, energy(helper, C.east()) > 0, "the BatBox beside a torch gave nothing");
			helper.succeed();
		});
	}

	/** Six clicks of the screen button walk through the six modes back to the first, each one saved. */
	@GameTest
	public void modeButtonCyclesSixModes(GameTestHelper helper) {
		EuStorageBlockEntity storage = storage(helper, A, StorageTier.MFE, Direction.UP, 0);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		EuStorageMenu menu = EuStorageMenu.server(1, player.getInventory(), storage);
		for (int click = 1; click <= 6; click++) {
			check(helper, menu.clickMenuButton(player, EuStorageMenu.BUTTON_NEXT_MODE), "button refused");
			CompoundTag tag = storage.saveWithoutMetadata(helper.getLevel().registryAccess());
			int saved = tag.getIntOr("redstone_mode", -1);
			check(helper, saved == click % 6, "after click " + click + " the saved mode is " + saved);
			check(helper, menu.mode().ordinal() == saved, "the menu shows mode " + menu.mode());
		}
		helper.succeed();
	}

	/** A lamp beside a full BatBox lights in mode 1, not in mode 0. */
	@GameTest
	public void fullBatBoxGivesRedstoneInModeOne(GameTestHelper helper) {
		int full = StorageTier.BATBOX.capacity();
		storage(helper, A, StorageTier.BATBOX, Direction.UP, full).buffer().setMode(RedstoneMode.SIGNAL_WHEN_FULL);
		helper.setBlock(A.west(), Blocks.REDSTONE_LAMP);
		storage(helper, C, StorageTier.BATBOX, Direction.UP, full);
		helper.setBlock(C.west(), Blocks.REDSTONE_LAMP);
		helper.runAfterDelay(5, () -> {
			helper.assertBlockProperty(A.west(), RedstoneLampBlock.LIT, true);
			helper.assertBlockProperty(C.west(), RedstoneLampBlock.LIT, false);
			helper.succeed();
		});
	}

	/** Through the bottom face only the lower slot is reachable; a hopper below takes the dust and leaves the upper slot. */
	@GameTest
	public void hopperBelowTakesOnlyTheLowerSlot(GameTestHelper helper) {
		EuStorageBlockEntity storage = storage(helper, A, StorageTier.BATBOX, Direction.UP, 39600);
		check(helper, Arrays.equals(storage.getSlotsForFace(Direction.DOWN), new int[] {EuStorageBlockEntity.DISCHARGE_SLOT}),
				"bottom face reaches " + Arrays.toString(storage.getSlotsForFace(Direction.DOWN)));
		for (Direction side : List.of(Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST)) {
			check(helper, Arrays.equals(storage.getSlotsForFace(side), new int[] {EuStorageBlockEntity.CHARGE_SLOT}),
					side + " face reaches " + Arrays.toString(storage.getSlotsForFace(side)));
		}
		storage.setItem(EuStorageBlockEntity.CHARGE_SLOT, new ItemStack(Items.STICK));
		storage.setItem(EuStorageBlockEntity.DISCHARGE_SLOT, new ItemStack(Items.REDSTONE, 3));
		helper.setBlock(A.below(), Blocks.HOPPER);
		helper.runAfterDelay(TICKS, () -> {
			Container hopper = helper.getBlockEntity(A.below(), HopperBlockEntity.class);
			check(helper, countOf(hopper, Items.REDSTONE) > 0, "the hopper took no dust");
			check(helper, countOf(hopper, Items.STICK) == 0, "the hopper took from the upper slot");
			check(helper, storage.getItem(EuStorageBlockEntity.CHARGE_SLOT).is(Items.STICK), "upper slot emptied");
			helper.succeed();
		});
	}

	/**
	 * An RE battery in the upper slot takes 100 EU a tick, its transfer limit, and the BatBox loses
	 * exactly what the battery gains.
	 */
	@GameTest
	public void batboxChargesABatteryInTheUpperSlot(GameTestHelper helper) {
		int start = 10000;
		EuStorageBlockEntity storage = storage(helper, A, StorageTier.BATBOX, Direction.UP, start);
		storage.setItem(EuStorageBlockEntity.CHARGE_SLOT, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		int[] first = new int[1];
		helper.startSequence()
				.thenExecuteAfter(1, () -> first[0] = Ic2Electric.charge(storage.getItem(EuStorageBlockEntity.CHARGE_SLOT)))
				.thenExecuteAfter(MEASURED_TICKS, () -> {
					int charge = Ic2Electric.charge(storage.getItem(EuStorageBlockEntity.CHARGE_SLOT));
					check(helper, first[0] > 0, "the battery took nothing");
					check(helper, charge - first[0] == 100 * MEASURED_TICKS, "the battery took " + (charge - first[0]) + " in " + MEASURED_TICKS + " ticks");
					check(helper, charge + storage.buffer().energy() == start, "battery " + charge + " + BatBox " + storage.buffer().energy());
				})
				.thenSucceed();
	}

	/**
	 * A BatBox is a tier-1 block: an energy crystal (tier 2) fits neither of its slots, by hand or by
	 * shift-click, and set there anyway it is not charged. An MFE takes it; shift-click sends an RE
	 * battery to the upper slot.
	 */
	@GameTest
	public void batboxRefusesACrystalAboveItsTier(GameTestHelper helper) {
		ItemStack crystal = new ItemStack(Ic2ElectricItems.ENERGY_CRYSTAL);
		for (int slot : new int[] {EuStorageBlockEntity.CHARGE_SLOT, EuStorageBlockEntity.DISCHARGE_SLOT}) {
			check(helper, !EuStorageBlockEntity.acceptsInSlot(StorageTier.BATBOX, slot, crystal), "BatBox slot " + slot + " takes the crystal");
			check(helper, EuStorageBlockEntity.acceptsInSlot(StorageTier.MFE, slot, crystal), "MFE slot " + slot + " refuses the crystal");
		}
		check(helper, !EuStorageBlockEntity.acceptsInSlot(StorageTier.MFSU, EuStorageBlockEntity.DISCHARGE_SLOT, new ItemStack(Ic2Tools.MINING_DRILL)),
				"the lower slot takes a drill, which gives no energy");
		check(helper, EuStorageBlockEntity.acceptsInSlot(StorageTier.BATBOX, EuStorageBlockEntity.CHARGE_SLOT, new ItemStack(Ic2Tools.MINING_DRILL)),
				"the upper slot refuses a drill");

		EuStorageBlockEntity storage = storage(helper, A, StorageTier.BATBOX, Direction.UP, 10000);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		EuStorageMenu menu = EuStorageMenu.server(1, player.getInventory(), storage);
		int firstInventorySlot = 2;
		player.getInventory().setItem(9, crystal.copy());
		player.getInventory().setItem(10, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		menu.quickMoveStack(player, firstInventorySlot);
		check(helper, player.getInventory().getItem(9).is(Ic2ElectricItems.ENERGY_CRYSTAL), "the crystal left the inventory");
		menu.quickMoveStack(player, firstInventorySlot + 1);
		check(helper, storage.getItem(EuStorageBlockEntity.CHARGE_SLOT).is(Ic2ElectricItems.RE_BATTERY), "the battery is not in the upper slot");

		EuStorageBlockEntity forced = storage(helper, C, StorageTier.BATBOX, Direction.UP, 10000);
		forced.setItem(EuStorageBlockEntity.CHARGE_SLOT, crystal.copy());
		helper.runAfterDelay(TICKS, () -> {
			check(helper, Ic2Electric.charge(forced.getItem(EuStorageBlockEntity.CHARGE_SLOT)) == 0, "the crystal was charged");
			check(helper, forced.buffer().energy() == 10000, "the BatBox spent " + (10000 - forced.buffer().energy()));
			helper.succeed();
		});
	}

	/**
	 * A full RE battery in the lower slot gives 100 EU a tick to an empty BatBox; a drill there, which
	 * provides no energy, gives nothing.
	 */
	@GameTest
	public void batboxDischargesABatteryInTheLowerSlot(GameTestHelper helper) {
		EuStorageBlockEntity storage = storage(helper, A, StorageTier.BATBOX, Direction.UP, 0);
		storage.setItem(EuStorageBlockEntity.DISCHARGE_SLOT, Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY));
		EuStorageBlockEntity drill = storage(helper, C, StorageTier.BATBOX, Direction.UP, 0);
		drill.setItem(EuStorageBlockEntity.DISCHARGE_SLOT, Ic2Electric.charged(Ic2Tools.MINING_DRILL));
		int full = Ic2Electric.charge(Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY));
		int[] first = new int[1];
		helper.startSequence()
				.thenExecuteAfter(1, () -> first[0] = storage.buffer().energy())
				.thenExecuteAfter(MEASURED_TICKS, () -> {
					int energy = storage.buffer().energy();
					int left = Ic2Electric.charge(storage.getItem(EuStorageBlockEntity.DISCHARGE_SLOT));
					check(helper, first[0] > 0, "the BatBox took nothing");
					check(helper, energy - first[0] == 100 * MEASURED_TICKS, "the BatBox took " + (energy - first[0]) + " in " + MEASURED_TICKS + " ticks");
					check(helper, energy + left == full, "BatBox " + energy + " + battery " + left);
					check(helper, drill.buffer().energy() == 0, "the drill gave " + drill.buffer().energy());
				})
				.thenSucceed();
	}

	/** A single-use battery in the lower slot gives 1000 EU and is spent, only while the 1000 fit whole. */
	@GameTest
	public void singleUseBatteryGivesAThousand(GameTestHelper helper) {
		EuStorageBlockEntity empty = storage(helper, A, StorageTier.BATBOX, Direction.UP, 0);
		empty.setItem(EuStorageBlockEntity.DISCHARGE_SLOT, new ItemStack(Ic2ElectricItems.SINGLE_USE_BATTERY, 2));
		EuStorageBlockEntity nearlyFull = storage(helper, C, StorageTier.BATBOX, Direction.UP, 39100);
		nearlyFull.setItem(EuStorageBlockEntity.DISCHARGE_SLOT, new ItemStack(Ic2ElectricItems.SINGLE_USE_BATTERY, 2));
		helper.runAfterDelay(5, () -> {
			check(helper, empty.buffer().energy() == 2000, "empty BatBox holds " + empty.buffer().energy());
			check(helper, empty.getItem(EuStorageBlockEntity.DISCHARGE_SLOT).isEmpty(), "batteries left: " + empty.getItem(1));
			check(helper, nearlyFull.buffer().energy() == 39100, "nearly full BatBox holds " + nearlyFull.buffer().energy());
			check(helper, nearlyFull.getItem(EuStorageBlockEntity.DISCHARGE_SLOT).getCount() == 2, "battery spent: " + nearlyFull.getItem(1));
			helper.succeed();
		});
	}

	/**
	 * An unpowered LV transformer takes the MFE's 128 EU packets on its facing and passes them on
	 * as packets of 32, up to four a tick.
	 */
	@GameTest
	public void lvTransformerStepsAnMfePacketDown(GameTestHelper helper) {
		storage(helper, A, StorageTier.MFE, Direction.EAST, 12800);
		transformer(helper, B, TransformerTier.LV, Direction.WEST);
		BlockPos batBox = B.east();
		storage(helper, batBox, StorageTier.BATBOX, Direction.UP, 0);
		int[] last = new int[1];
		boolean[] notMultiple = new boolean[1];
		boolean[] moreThanOnePacket = new boolean[1];
		helper.onEachTick(() -> {
			if (!(helper.getLevel().getBlockEntity(helper.absolutePos(batBox)) instanceof EuStorageBlockEntity receiver)) {
				return;
			}
			int delta = receiver.buffer().energy() - last[0];
			last[0] = receiver.buffer().energy();
			notMultiple[0] |= delta % 32 != 0;
			moreThanOnePacket[0] |= delta > 32;
		});
		helper.runAfterDelay(15, () -> {
			helper.assertBlockPresent(Ic2.storageBlock(StorageTier.MFE), A);
			helper.assertBlockPresent(Ic2.transformerBlock(TransformerTier.LV), B);
			helper.assertBlockPresent(Ic2.storageBlock(StorageTier.BATBOX), batBox);
			check(helper, energy(helper, batBox) > 0, "the BatBox received nothing");
			check(helper, !notMultiple[0], "the BatBox grew by a step that is not a multiple of 32");
			check(helper, moreThanOnePacket[0], "the BatBox never received more than one packet in a tick");
			helper.succeed();
		});
	}

	/** A powered LV transformer gathers the BatBox's 32 EU packets and sends 128 EU packets out of its facing. */
	@GameTest
	public void poweredLvTransformerStepsUp(GameTestHelper helper) {
		storage(helper, A, StorageTier.BATBOX, Direction.EAST, 3200);
		transformer(helper, B, TransformerTier.LV, Direction.EAST);
		helper.setBlock(B.north(), Blocks.REDSTONE_BLOCK);
		BlockPos mfe = B.east();
		storage(helper, mfe, StorageTier.MFE, Direction.UP, 0);
		helper.runAfterDelay(15, () -> {
			helper.assertBlockProperty(B, TransformerBlock.ACTIVE, true);
			int received = energy(helper, mfe);
			check(helper, received > 0, "the MFE received nothing");
			check(helper, received % 128 == 0, "the MFE holds " + received + ", not a multiple of 128");
			helper.succeed();
		});
	}

	/** An MFSU packet (512) is above what an LV transformer takes stepping down (128): it is gone. */
	@GameTest
	public void mfsuBlowsUpTheLvTransformer(GameTestHelper helper) {
		storage(helper, A, StorageTier.MFSU, Direction.EAST, 5120);
		transformer(helper, B, TransformerTier.LV, Direction.WEST);
		helper.runAfterDelay(TICKS, () -> {
			helper.assertBlockPresent(Blocks.AIR, B);
			helper.succeed();
		});
	}

	/** The HV transformer stepping down takes a packet of any size. */
	@GameTest
	public void hvTransformerSteppingDownTakesAnyPacket(GameTestHelper helper) {
		TransformerBlockEntity hv = transformer(helper, A, TransformerTier.HV, Direction.UP);
		int rest = hv.inject(EuSide.UP, 4096);
		helper.assertBlockPresent(Ic2.transformerBlock(TransformerTier.HV), A);
		check(helper, rest == 0 && hv.buffer().energy() == 4096, "took " + hv.buffer().energy() + ", returned " + rest);
		helper.succeed();
	}

	/** A redstone torch beside a transformer is enough to switch it to stepping up. */
	@GameTest
	public void torchBesideATransformerSwitchesIt(GameTestHelper helper) {
		transformer(helper, A, TransformerTier.LV, Direction.UP);
		helper.setBlock(A.north().below(), Blocks.STONE);
		helper.setBlock(A.north(), Blocks.REDSTONE_TORCH);
		helper.runAfterDelay(5, () -> {
			helper.assertBlockProperty(A, TransformerBlock.ACTIVE, true);
			check(helper, helper.getBlockEntity(A, TransformerBlockEntity.class).buffer().steppingUp(), "not stepping up");
			helper.succeed();
		});
	}

	/** Four insulated copper cables lose 0.8 EU per packet, less than one: the whole packet arrives. */
	@GameTest
	public void fourCopperCablesDeliverTheWholePacket(GameTestHelper helper) {
		BlockPos source = new BlockPos(1, 2, 3);
		EuStorageBlockEntity a = storage(helper, source, StorageTier.BATBOX, Direction.EAST, 3200);
		for (int step = 1; step <= 4; step++) {
			cable(helper, source.east(step), CableType.COPPER_CABLE);
		}
		EuStorageBlockEntity b = storage(helper, source.east(5), StorageTier.BATBOX, Direction.UP, 0);
		helper.runAfterDelay(TICKS, () -> {
			int gained = b.buffer().energy();
			int lost = 3200 - a.buffer().energy();
			check(helper, gained > 0, "B received nothing");
			check(helper, gained % 32 == 0 && gained == lost, "A lost " + lost + ", B gained " + gained);
			helper.succeed();
		});
	}

	/** Eleven insulated copper cables lose 2.2 EU per packet: 30 of each 32 arrive. */
	@GameTest
	public void elevenCopperCablesLoseTwoEuPerPacket(GameTestHelper helper) {
		List<BlockPos> line = foldedLine(11);
		EuStorageBlockEntity a = storage(helper, LINE_SOURCE, StorageTier.BATBOX, Direction.UP, 3200);
		for (BlockPos pos : line.subList(0, 11)) {
			cable(helper, pos, CableType.COPPER_CABLE);
		}
		EuStorageBlockEntity b = storage(helper, line.get(11), StorageTier.BATBOX, Direction.UP, 0);
		helper.runAfterDelay(TICKS, () -> {
			int gained = b.buffer().energy();
			int lost = 3200 - a.buffer().energy();
			check(helper, gained > 0, "B received nothing");
			check(helper, gained % 30 == 0 && gained / 30 * 32 == lost, "A lost " + lost + ", B gained " + gained);
			helper.succeed();
		});
	}

	/** An MFE packet (128) is above what insulated copper carries (33): the cable burns away, the MFEs stand. */
	@GameTest
	public void mfePacketBurnsACopperCable(GameTestHelper helper) {
		BlockPos wire = A.east();
		storage(helper, A, StorageTier.MFE, Direction.EAST, 12800);
		cable(helper, wire, CableType.COPPER_CABLE);
		storage(helper, wire.east(), StorageTier.MFE, Direction.UP, 0);
		helper.runAfterDelay(TICKS, () -> {
			helper.assertBlockPresent(Blocks.AIR, wire);
			helper.assertItemEntityNotPresent(Ic2.cableItem(CableType.COPPER_CABLE), wire, 8.0);
			helper.assertBlockPresent(Ic2.storageBlock(StorageTier.MFE), A);
			helper.assertBlockPresent(Ic2.storageBlock(StorageTier.MFE), wire.east());
			helper.succeed();
		});
	}

	/**
	 * A cable reaches out to an EU block beside it, whatever that block's facing, and pulls back
	 * when it leaves; a cable placed beside a block that already stands reaches out too.
	 */
	@GameTest
	public void cableGrowsAnArmTowardsABatBox(GameTestHelper helper) {
		cable(helper, A, CableType.COPPER_CABLE);
		storage(helper, A.east(), StorageTier.BATBOX, Direction.UP, 0);
		storage(helper, C.east(), StorageTier.BATBOX, Direction.UP, 0);
		cable(helper, C, CableType.GOLD_CABLE);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					checkArms(helper, A, Direction.EAST);
					checkArms(helper, C, Direction.EAST);
					helper.setBlock(A.east(), Blocks.AIR);
				})
				.thenExecuteAfter(1, () -> checkArms(helper, A, null))
				.thenSucceed();
	}

	/** A cable broken with no tool drops itself. */
	@GameTest
	public void cableDropsItself(GameTestHelper helper) {
		cable(helper, A, CableType.ULTRA_LOW_CURRENT_CABLE);
		helper.getLevel().destroyBlock(helper.absolutePos(A), true);
		helper.runAfterDelay(1, () -> {
			helper.assertItemEntityPresent(Ic2.cableItem(CableType.ULTRA_LOW_CURRENT_CABLE), A, 2.0);
			helper.succeed();
		});
	}

	/** 32 EU through bare copper (absorbs 8) shocks by 24 a tick, one point of damage: the cow beside it is hurt. */
	@GameTest
	public void uninsulatedCopperCableHurtsACowBesideIt(GameTestHelper helper) {
		BlockPos wire = shockLine(helper, CableType.UNINSULATED_COPPER_CABLE);
		Cow cow = cowOnStone(helper, wire.north());
		helper.runAfterDelay(SHOCK_TICKS, () -> {
			check(helper, cow.getHealth() < cow.getMaxHealth(), "the cow beside the bare cable has full health");
			helper.succeed();
		});
	}

	/** 32 EU through insulated copper (absorbs 32) shock nobody. */
	@GameTest
	public void insulatedCopperCableHurtsNothing(GameTestHelper helper) {
		BlockPos wire = shockLine(helper, CableType.COPPER_CABLE);
		Cow cow = cowOnStone(helper, wire.north());
		helper.runAfterDelay(SHOCK_TICKS, () -> {
			check(helper, energy(helper, wire.east()) > 0, "no energy flowed");
			check(helper, cow.getHealth() == cow.getMaxHealth(), "the cow beside the insulated cable lost health");
			helper.succeed();
		});
	}

	/** A cow three blocks from a bare cable is out of its reach. */
	@GameTest
	public void cowFarFromTheCableIsSafe(GameTestHelper helper) {
		BlockPos wire = shockLine(helper, CableType.UNINSULATED_COPPER_CABLE);
		Cow cow = cowOnStone(helper, wire.north(3));
		helper.runAfterDelay(SHOCK_TICKS, () -> {
			check(helper, energy(helper, wire.east()) > 0, "no energy flowed");
			check(helper, cow.getHealth() == cow.getMaxHealth(), "the cow three blocks away lost health");
			helper.succeed();
		});
	}

	/** A lamp beside a detector cable lights while energy flows through it and goes out once the source is empty. */
	@GameTest(maxTicks = 140)
	public void detectorCableGivesRedstoneWhileEnergyFlows(GameTestHelper helper) {
		BlockPos detector = shockLine(helper, CableType.EU_DETECTOR_CABLE);
		BlockPos lamp = detector.north();
		helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
		BlockPos dust = detector.south();
		helper.setBlock(dust.below(), Blocks.STONE);
		helper.setBlock(dust, Blocks.REDSTONE_WIRE);
		helper.startSequence()
				.thenExecuteAfter(60, () -> {
					helper.assertBlockProperty(dust, RedstoneWireBlock.NORTH, RedstoneSide.SIDE);
					helper.assertBlockProperty(detector, CableBlock.ACTIVE, true);
					helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true);
					helper.getBlockEntity(detector.west(), EuStorageBlockEntity.class).buffer().setEnergy(0);
				})
				.thenExecuteAfter(60, () -> {
					helper.assertBlockProperty(detector, CableBlock.ACTIVE, false);
					helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, false);
				})
				.thenSucceed();
	}

	/**
	 * A lever drives redstone dust into the splitter, a strong signal: within 40 ticks the line is cut
	 * and the receiver stops growing; with the lever off it grows again. The lever stands on the
	 * ground and not on the cable, which has no full face to hold it.
	 */
	@GameTest(maxTicks = 100)
	public void splitterCutsTheLineUnderALever(GameTestHelper helper) {
		BlockPos splitter = shockLine(helper, CableType.EU_SPLITTER_CABLE);
		BlockPos receiver = splitter.east();
		BlockPos dust = splitter.north();
		BlockPos lever = dust.north();
		helper.setBlock(dust.below(), Blocks.STONE);
		helper.setBlock(dust, Blocks.REDSTONE_WIRE);
		helper.setBlock(lever.below(), Blocks.STONE);
		helper.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		// A dead-end branch under the splitter: its arm follows the block, so it stays while the splitter is cut.
		BlockPos branch = splitter.below();
		cable(helper, branch, CableType.COPPER_CABLE);
		int[] atCut = new int[1];
		helper.startSequence()
				.thenExecuteAfter(TICKS, () -> {
					check(helper, energy(helper, receiver) > 0, "the receiver got nothing before the cut");
					helper.assertBlockProperty(splitter, CableBlock.ACTIVE, true);
					helper.assertBlockProperty(dust, RedstoneWireBlock.SOUTH, RedstoneSide.SIDE);
					helper.pullLever(lever);
				})
				.thenExecuteAfter(30, () -> {
					helper.assertBlockProperty(splitter, CableBlock.ACTIVE, false);
					helper.assertBlockProperty(branch, CableBlock.CONNECTED.get(Direction.UP), true);
					atCut[0] = energy(helper, receiver);
				})
				.thenExecuteAfter(TICKS, () -> {
					check(helper, energy(helper, receiver) == atCut[0],
							"the receiver grew from " + atCut[0] + " to " + energy(helper, receiver) + " while cut");
					helper.pullLever(lever);
				})
				.thenExecuteAfter(30, () -> {
					helper.assertBlockProperty(splitter, CableBlock.ACTIVE, true);
					check(helper, energy(helper, receiver) > atCut[0], "the receiver did not grow after the lever went off");
				})
				.thenSucceed();
	}

	/** A redstone torch on the ground beside the splitter gives no strong signal: the line stays whole. */
	@GameTest(maxTicks = 60)
	public void torchBesideTheSplitterDoesNotCutIt(GameTestHelper helper) {
		BlockPos splitter = shockLine(helper, CableType.EU_SPLITTER_CABLE);
		BlockPos receiver = splitter.east();
		helper.setBlock(splitter.north().below(), Blocks.STONE);
		helper.setBlock(splitter.north(), Blocks.REDSTONE_TORCH);
		int[] at = new int[1];
		helper.startSequence()
				.thenExecuteAfter(40, () -> {
					helper.assertBlockProperty(splitter, CableBlock.ACTIVE, true);
					at[0] = energy(helper, receiver);
				})
				.thenExecuteAfter(TICKS, () -> check(helper, energy(helper, receiver) > at[0],
						"the receiver stopped at " + at[0] + " beside a torch"))
				.thenSucceed();
	}

	/** The missing cable of a line, placed after the source has emitted for a while, completes it. */
	@GameTest
	public void cablePlacedLaterJoinsTheLine(GameTestHelper helper) {
		BlockPos gap = straightLine(helper, CableType.COPPER_CABLE).get(2);
		helper.setBlock(gap, Blocks.AIR);
		BlockPos receiver = gap.east(3);
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					check(helper, energy(helper, receiver) == 0, "the receiver got " + energy(helper, receiver) + " through a gap");
					cable(helper, gap, CableType.COPPER_CABLE);
				})
				.thenExecuteAfter(TICKS, () -> check(helper, energy(helper, receiver) > 0, "the line with its cable placed later carried nothing"))
				.thenSucceed();
	}

	/** Breaking a cable of a working line cuts it: the receiver stops growing. */
	@GameTest(maxTicks = 40)
	public void cableRemovedCutsTheLine(GameTestHelper helper) {
		List<BlockPos> line = straightLine(helper, CableType.COPPER_CABLE);
		BlockPos receiver = line.get(line.size() - 1).east();
		int[] atBreak = new int[1];
		helper.startSequence()
				.thenExecuteAfter(TICKS, () -> {
					check(helper, energy(helper, receiver) > 0, "the receiver got nothing before the break");
					helper.destroyBlock(line.get(2));
					atBreak[0] = energy(helper, receiver);
				})
				.thenExecuteAfter(TICKS, () -> check(helper, energy(helper, receiver) == atBreak[0],
						"the receiver grew from " + atBreak[0] + " to " + energy(helper, receiver) + " after the break"))
				.thenSucceed();
	}

	/**
	 * 64 insulated copper cables lose 12.8 EU per packet: 20 of each 32 arrive. The path is found
	 * once and kept: over 40 ticks of emission the network runs at most one discovery. The test runs
	 * in the Nether, alone there, so no other test's blocks share its network.
	 */
	@GameTest(dimension = "minecraft:the_nether", maxTicks = 60)
	public void sixtyFourCablesAreDiscoveredOnce(GameTestHelper helper) {
		List<BlockPos> line = foldedLine(64);
		EuStorageBlockEntity a = storage(helper, LINE_SOURCE, StorageTier.BATBOX, Direction.UP, 3200);
		for (BlockPos pos : line.subList(0, 64)) {
			cable(helper, pos, CableType.COPPER_CABLE);
		}
		EuStorageBlockEntity b = storage(helper, line.get(64), StorageTier.BATBOX, Direction.UP, 0);
		long[] start = new long[3];
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					// By now both BatBoxes have emitted once: each found its paths already.
					start[0] = Ic2Energy.network(helper.getLevel()).discoveries();
					start[1] = a.buffer().energy();
					start[2] = b.buffer().energy();
				})
				.thenExecuteAfter(40, () -> {
					long runs = Ic2Energy.network(helper.getLevel()).discoveries() - start[0];
					check(helper, runs <= 1, runs + " discoveries in 40 ticks");
					long lost = start[1] - a.buffer().energy();
					long gained = b.buffer().energy() - start[2];
					check(helper, gained > 0, "B received nothing");
					check(helper, gained % 20 == 0 && gained / 20 * 32 == lost, "A lost " + lost + ", B gained " + gained);
				})
				.thenSucceed();
	}

	/** A lever on one side of a BatBox does not light a lamp on the other side; through stone, it does. */
	@GameTest
	public void batBoxDoesNotPassRedstone(GameTestHelper helper) {
		storage(helper, A, StorageTier.BATBOX, Direction.UP, 0);
		helper.setBlock(C, Blocks.STONE);
		for (BlockPos middle : List.of(A, C)) {
			helper.setBlock(middle.east(), Blocks.REDSTONE_LAMP);
			helper.setBlock(middle.west(), Blocks.LEVER.defaultBlockState()
					.setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, Direction.WEST));
			helper.pullLever(middle.west());
		}
		helper.runAfterDelay(5, () -> {
			helper.assertBlockProperty(A.west(), LeverBlock.POWERED, true);
			helper.assertBlockProperty(C.east(), RedstoneLampBlock.LIT, true);
			helper.assertBlockProperty(A.east(), RedstoneLampBlock.LIT, false);
			helper.succeed();
		});
	}

	/** BatBox → five cables of {@code type} → BatBox, along x; returns the cables' positions. */
	private static List<BlockPos> straightLine(GameTestHelper helper, CableType type) {
		BlockPos source = new BlockPos(1, 2, 3);
		storage(helper, source, StorageTier.BATBOX, Direction.EAST, 3200);
		List<BlockPos> line = new ArrayList<>();
		for (int step = 1; step <= 5; step++) {
			line.add(source.east(step));
			cable(helper, source.east(step), type);
		}
		storage(helper, source.east(6), StorageTier.BATBOX, Direction.UP, 0);
		return line;
	}

	/** BatBox → one cable of {@code type} → BatBox, on the first layer; returns the cable's position. */
	private static BlockPos shockLine(GameTestHelper helper, CableType type) {
		BlockPos wire = new BlockPos(3, 1, 5);
		storage(helper, wire.west(), StorageTier.BATBOX, Direction.EAST, 3200);
		cable(helper, wire, type);
		storage(helper, wire.east(), StorageTier.BATBOX, Direction.UP, 0);
		return wire;
	}

	/** A cow that does not wander, standing on a stone block at {@code pos}. */
	private static Cow cowOnStone(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos.below(), Blocks.STONE);
		return helper.spawnWithNoFreeWill(EntityTypes.COW, pos);
	}

	/** Checks that the cable at {@code pos} has an arm towards {@code side} only (none at all when null). */
	private static void checkArms(GameTestHelper helper, BlockPos pos, Direction side) {
		BlockState state = helper.getBlockState(pos);
		for (Direction direction : Direction.values()) {
			boolean arm = state.getValue(CableBlock.CONNECTED.get(direction));
			check(helper, arm == (direction == side), "the cable at " + pos + " has arm " + direction + " = " + arm);
		}
	}

	/** Places a cable of {@code type}. */
	private static CableBlockEntity cable(GameTestHelper helper, BlockPos pos, CableType type) {
		helper.setBlock(pos, Ic2.cableBlock(type));
		return helper.getBlockEntity(pos, CableBlockEntity.class);
	}

	/**
	 * Positions of a line folded inside the 8 × 8 × 8 box, starting above {@link #LINE_SOURCE}, where
	 * only consecutive positions touch, so that cables laid on them form one path with no shortcut.
	 * On the floor layer (y 1) rows run along x on z 0, 2, 4 and 6, joined at alternate ends; one
	 * step up (y 2) leads to the y 3 layer, which runs the same rows back. Holds {@code count + 1}
	 * positions: the last one is for the receiver.
	 */
	private static List<BlockPos> foldedLine(int count) {
		List<int[]> layer = new ArrayList<>();
		for (int row = 0; row < 4; row++) {
			int z = row * 2;
			for (int step = 0; step < 8; step++) {
				layer.add(new int[] {row % 2 == 0 ? step : 7 - step, z});
			}
			if (row < 3) {
				layer.add(new int[] {row % 2 == 0 ? 7 : 0, z + 1});
			}
		}
		List<BlockPos> line = new ArrayList<>();
		for (int[] cell : layer) {
			line.add(new BlockPos(cell[0], 1, cell[1]));
		}
		int[] turn = layer.get(layer.size() - 1);
		line.add(new BlockPos(turn[0], 2, turn[1]));
		for (int index = layer.size() - 1; index >= 0; index--) {
			line.add(new BlockPos(layer.get(index)[0], 3, layer.get(index)[1]));
		}
		return line.subList(0, count + 1);
	}

	/** Places a transformer of {@code tier} facing {@code facing}. */
	private static TransformerBlockEntity transformer(GameTestHelper helper, BlockPos pos, TransformerTier tier, Direction facing) {
		helper.setBlock(pos, Ic2.transformerBlock(tier).defaultBlockState().setValue(TransformerBlock.FACING, facing));
		return helper.getBlockEntity(pos, TransformerBlockEntity.class);
	}

	private static int countOf(Container container, Item item) {
		int count = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (stack.is(item)) {
				count += stack.getCount();
			}
		}
		return count;
	}

	/** Places a storage block of {@code tier} facing {@code facing} and sets its energy. */
	private static EuStorageBlockEntity storage(GameTestHelper helper, BlockPos pos, StorageTier tier, Direction facing, int energy) {
		helper.setBlock(pos, Ic2.storageBlock(tier).defaultBlockState().setValue(EuStorageBlock.FACING, facing));
		EuStorageBlockEntity storage = helper.getBlockEntity(pos, EuStorageBlockEntity.class);
		storage.buffer().setEnergy(energy);
		return storage;
	}

	private static int energy(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, EuStorageBlockEntity.class).buffer().energy();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
