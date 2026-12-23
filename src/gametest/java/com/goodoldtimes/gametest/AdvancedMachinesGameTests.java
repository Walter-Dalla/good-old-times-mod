package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.advancedmachines.AdvancedKind;
import com.goodoldtimes.advancedmachines.AdvancedMachineBlockEntity;
import com.goodoldtimes.advancedmachines.AdvancedMachineMenu;
import com.goodoldtimes.advancedmachines.AdvancedMachines;
import com.goodoldtimes.advancedmachines.SpinRule;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * In-world checks of Advanced Machines. Numbers come from the rules ({@code AdvancedBuffer},
 * {@code SpinRule}, {@code RotarySupplement}) and {@code docs/modpack/advanced-machines.md}.
 */
public class AdvancedMachinesGameTests {
	/** Three spots in a row, three blocks apart, so that what one drops is not counted at the next. */
	private static final BlockPos A = new BlockPos(1, 2, 3);
	private static final BlockPos B = new BlockPos(4, 2, 3);
	private static final BlockPos C = new BlockPos(7, 2, 3);
	private static final int TICKS = 10;
	/** The rotary macerator's supplement slot, in the block entity and in the menu. */
	private static final int SUPPLEMENT = AdvancedMachineBlockEntity.supplementSlot(AdvancedKind.ROTARY_MACERATOR);

	/**
	 * Mined with a pickaxe, each machine drops one advanced machine casing and every stack it held
	 * (input, lower slot, outputs, upgrades, supplement) lands whole on the ground.
	 */
	@GameTest
	public void advancedMachinesKeepTheirContentAndEnergy(GameTestHelper helper) {
		BlockPos[] spots = {A, B, C};
		AdvancedKind[] kinds = AdvancedKind.values();
		for (int i = 0; i < kinds.length; i++) {
			AdvancedKind kind = kinds[i];
			BlockPos pos = spots[i];
			AdvancedMachineBlockEntity machine = machine(helper, pos, kind);
			machine.setItem(AdvancedMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE, 17));
			machine.setItem(AdvancedMachineBlockEntity.LOWER_SLOT, new ItemStack(Items.REDSTONE, 5));
			for (int out = 0; out < kind.outputs(); out++) {
				machine.setItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT + out, new ItemStack(Items.COBBLESTONE, 64));
			}
			int firstUpgrade = AdvancedMachineBlockEntity.firstUpgradeSlot(kind);
			machine.setItem(firstUpgrade, new ItemStack(Ic2Materials.ENERGY_STORAGE_UPGRADE, 3));
			machine.setItem(firstUpgrade + 3, new ItemStack(Ic2Materials.TRANSFORMER_UPGRADE, 2));
			if (kind.hasSupplement()) {
				machine.setItem(AdvancedMachineBlockEntity.supplementSlot(kind), new ItemStack(Items.COAL, 9));
			}
			check(helper, machine.inject(EuSide.UP, 32) == 0 && machine.buffer().energy() == 32, kind + " energy " + machine.buffer().energy());

			BlockState state = helper.getBlockState(pos);
			Block.dropResources(state, helper.getLevel(), helper.absolutePos(pos), machine, null, new ItemStack(Items.IRON_PICKAXE));
			helper.destroyBlock(pos);
			helper.assertItemEntityCountIs(Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM, pos, 1.0, 1);
			helper.assertItemEntityCountIs(AdvancedMachines.item(kind), pos, 1.0, 0);
			helper.assertItemEntityCountIs(Items.IRON_ORE, pos, 1.0, 17);
			helper.assertItemEntityCountIs(Items.REDSTONE, pos, 1.0, 5);
			helper.assertItemEntityCountIs(Items.COBBLESTONE, pos, 1.0, 64 * kind.outputs());
			helper.assertItemEntityCountIs(Ic2Materials.ENERGY_STORAGE_UPGRADE, pos, 1.0, 3);
			helper.assertItemEntityCountIs(Ic2Materials.TRANSFORMER_UPGRADE, pos, 1.0, 2);
			helper.assertItemEntityCountIs(Items.COAL, pos, 1.0, kind.hasSupplement() ? 9 : 0);
		}
		helper.succeed();
	}

	/** A packet of 33 is above the max input of 32: the machine is gone; 32 is taken whole. */
	@GameTest
	public void packetAboveThirtyTwoBlowsTheMachineUp(GameTestHelper helper) {
		AdvancedMachineBlockEntity safe = machine(helper, A, AdvancedKind.SINGULARITY_COMPRESSOR);
		AdvancedMachineBlockEntity doomed = machine(helper, C, AdvancedKind.SINGULARITY_COMPRESSOR);
		check(helper, safe.inject(EuSide.NORTH, 32) == 0 && safe.buffer().energy() == 32, "32 not taken: " + safe.buffer().energy());
		check(helper, helper.getBlockState(A).getBlock() == AdvancedMachines.block(AdvancedKind.SINGULARITY_COMPRESSOR), "32 broke it");
		check(helper, doomed.inject(EuSide.NORTH, 33) == 0, "33 given back");
		check(helper, !(helper.getBlockState(C).getBlock() instanceof MachineBlock), "33 did not blow it up: " + helper.getBlockState(C));
		helper.succeed();
	}

	/** One transformer upgrade takes the max input to 128: such a packet is taken whole. */
	@GameTest
	public void transformerUpgradeTakes128(GameTestHelper helper) {
		AdvancedMachineBlockEntity machine = machine(helper, B, AdvancedKind.CENTRIFUGE_EXTRACTOR);
		machine.setItem(AdvancedMachineBlockEntity.firstUpgradeSlot(AdvancedKind.CENTRIFUGE_EXTRACTOR), new ItemStack(Ic2Materials.TRANSFORMER_UPGRADE));
		check(helper, machine.inject(EuSide.UP, 128) == 0, "128 given back");
		check(helper, helper.getBlockState(B).getBlock() instanceof MachineBlock, "128 blew it up");
		check(helper, machine.buffer().energy() == 128, "energy " + machine.buffer().energy());
		helper.succeed();
	}

	/** The ceiling is 5031 without upgrades and 10031 with one storage upgrade; the menu reports it. */
	@GameTest
	public void storageUpgradeRaisesTheCeiling(GameTestHelper helper) {
		AdvancedMachineBlockEntity plain = machine(helper, A, AdvancedKind.ROTARY_MACERATOR);
		AdvancedMachineBlockEntity stored = machine(helper, C, AdvancedKind.ROTARY_MACERATOR);
		stored.setItem(AdvancedMachineBlockEntity.firstUpgradeSlot(AdvancedKind.ROTARY_MACERATOR) + 1,
				new ItemStack(Ic2Materials.ENERGY_STORAGE_UPGRADE));
		plain.inject(EuSide.UP, 1);
		stored.inject(EuSide.UP, 1);
		check(helper, plain.buffer().ceiling() == 5031, "plain ceiling " + plain.buffer().ceiling());
		check(helper, stored.buffer().ceiling() == 10031, "stored ceiling " + stored.buffer().ceiling());
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		AdvancedMachineMenu menu = AdvancedMachineMenu.server(1, player.getInventory(), stored);
		check(helper, menu.ceiling() == 10031 && menu.energy() == 1, "menu " + menu.energy() + "/" + menu.ceiling());
		helper.succeed();
	}

	/** Each machine's wrench target is the one named as its id. */
	@GameTest
	public void wrenchTargetsFollowTheIds(GameTestHelper helper) {
		Map<AdvancedKind, WrenchRule.Target> expected = Map.of(
				AdvancedKind.ROTARY_MACERATOR, WrenchRule.Target.ROTARY_MACERATOR,
				AdvancedKind.SINGULARITY_COMPRESSOR, WrenchRule.Target.SINGULARITY_COMPRESSOR,
				AdvancedKind.CENTRIFUGE_EXTRACTOR, WrenchRule.Target.CENTRIFUGE_EXTRACTOR);
		for (AdvancedKind kind : AdvancedKind.values()) {
			WrenchRule.Target target = AdvancedMachines.block(kind).wrenchTarget();
			check(helper, target == expected.get(kind), kind + " target " + target);
		}
		helper.succeed();
	}

	/**
	 * Shift-click as the 4.1 containers: from the player an upgrade goes to the upgrade slots and
	 * anything else to the input; out of the machine back to the player. The outputs take nothing.
	 */
	@GameTest
	public void menuMovesUpgradesAndInputs(GameTestHelper helper) {
		AdvancedKind kind = AdvancedKind.ROTARY_MACERATOR;
		AdvancedMachineBlockEntity machine = machine(helper, B, kind);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		AdvancedMachineMenu menu = AdvancedMachineMenu.server(1, player.getInventory(), machine);
		int firstInventorySlot = AdvancedMachineBlockEntity.slots(kind);
		player.getInventory().setItem(9, new ItemStack(Items.REDSTONE, 3));
		player.getInventory().setItem(10, new ItemStack(Ic2Materials.OVERCLOCKER_UPGRADE));
		menu.quickMoveStack(player, firstInventorySlot);
		menu.quickMoveStack(player, firstInventorySlot + 1);
		check(helper, machine.getItem(AdvancedMachineBlockEntity.INPUT_SLOT).is(Items.REDSTONE), "dust not in the input");
		check(helper, machine.getItem(AdvancedMachineBlockEntity.LOWER_SLOT).isEmpty(), "dust went to the lower slot");
		check(helper, machine.getItem(AdvancedMachineBlockEntity.firstUpgradeSlot(kind)).is(Ic2Materials.OVERCLOCKER_UPGRADE),
				"overclocker not in an upgrade slot");
		menu.quickMoveStack(player, AdvancedMachineBlockEntity.INPUT_SLOT);
		check(helper, machine.getItem(AdvancedMachineBlockEntity.INPUT_SLOT).isEmpty(), "dust not taken out");
		check(helper, Ic2MachineGameTests.countOf(player.getInventory(), Items.REDSTONE) == 3, "dust lost on the way out");
		for (int out = 0; out < kind.outputs(); out++) {
			check(helper, !menu.getSlot(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT + out).mayPlace(new ItemStack(Items.IRON_ORE)),
					"output " + out + " takes items");
		}
		check(helper, menu.getSlot(AdvancedMachineBlockEntity.supplementSlot(kind)).mayPlace(new ItemStack(Items.DIRT)),
				"the supplement refuses an item");
		helper.succeed();
	}

	/**
	 * Fed a packet whenever it asks, a compressor at rest makes its first ice on tick 505 (its speed,
	 * which grows by 1 a tick, is 505 when the ice appears); one already at max speed makes one every
	 * 16 ticks (SpinRuleTest).
	 */
	@GameTest(maxTicks = 600)
	public void singularityCompressorSpinsUpAndCompresses(GameTestHelper helper) {
		AdvancedMachineBlockEntity fromRest = machine(helper, A, AdvancedKind.SINGULARITY_COMPRESSOR);
		fromRest.setItem(AdvancedMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.SNOWBALL, 16));
		AdvancedMachineBlockEntity atMax = machine(helper, C, AdvancedKind.SINGULARITY_COMPRESSOR);
		atMax.setItem(AdvancedMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.SNOWBALL, 16));
		atMax.setSpeedForTest(7500);
		int[] firstAtSpeed = {-1};
		List<Long> results = new ArrayList<>();
		helper.onEachTick(() -> {
			for (AdvancedMachineBlockEntity machine : List.of(fromRest, atMax)) {
				if (machine.demands()) {
					machine.inject(EuSide.UP, 32);
				}
			}
			if (firstAtSpeed[0] < 0 && !fromRest.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT).isEmpty()) {
				firstAtSpeed[0] = fromRest.spin().speed();
			}
			int made = atMax.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT).getCount();
			if (made > results.size()) {
				results.add(helper.getTick());
			}
		});
		helper.runAfterDelay(560, () -> {
			check(helper, firstAtSpeed[0] == 505, "first ice at speed " + firstAtSpeed[0]);
			ItemStack ice = fromRest.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT);
			check(helper, ice.is(Items.ICE), "output " + ice);
			check(helper, results.size() >= 5, "at max speed only " + results.size() + " ice");
			for (int i = 1; i < 5; i++) {
				check(helper, results.get(i) - results.get(i - 1) == 16, "ice at ticks " + results);
			}
			helper.assertBlockProperty(A, MachineBlock.ACTIVE, true);
			helper.succeed();
		});
	}

	/** The centrifuge's result goes to the next output when the first is full, and splits over two when the first has some room. */
	@GameTest(maxTicks = 40)
	public void centrifugeExtractorFillsItsNextOutput(GameTestHelper helper) {
		AdvancedMachineBlockEntity full = fastMachine(helper, A, AdvancedKind.CENTRIFUGE_EXTRACTOR, new ItemStack(Ic2Resources.STICKY_RESIN));
		full.setItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT, new ItemStack(Ic2Resources.RUBBER, 64));
		AdvancedMachineBlockEntity split = fastMachine(helper, C, AdvancedKind.CENTRIFUGE_EXTRACTOR, new ItemStack(Ic2Resources.STICKY_RESIN));
		split.setItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT, new ItemStack(Ic2Resources.RUBBER, 63));
		helper.runAfterDelay(30, () -> {
			int second = AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT + 1;
			check(helper, full.getItem(AdvancedMachineBlockEntity.INPUT_SLOT).isEmpty(), "the full one did not work");
			check(helper, full.getItem(second).is(Ic2Resources.RUBBER) && full.getItem(second).getCount() == 3, "second output " + full.getItem(second));
			check(helper, split.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT).getCount() == 64
					&& split.getItem(second).getCount() == 2, "split " + split.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT) + " + " + split.getItem(second));
			helper.succeed();
		});
	}

	/** Netherrack compresses three at a time: five make one nether brick block and two wait, with no progress. */
	@GameTest(maxTicks = 60)
	public void compressorTakesTheRecipeCount(GameTestHelper helper) {
		AdvancedMachineBlockEntity machine = fastMachine(helper, B, AdvancedKind.SINGULARITY_COMPRESSOR, new ItemStack(Items.NETHERRACK, 5));
		helper.startSequence()
				.thenExecuteAfter(25, () -> {
					check(helper, machine.getItem(AdvancedMachineBlockEntity.INPUT_SLOT).getCount() == 2, "input " + machine.getItem(AdvancedMachineBlockEntity.INPUT_SLOT));
					check(helper, machine.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT).getCount() == 1, "output " + machine.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT));
				})
				.thenExecuteAfter(25, () -> {
					check(helper, machine.getItem(AdvancedMachineBlockEntity.INPUT_SLOT).getCount() == 2, "the two were taken");
					check(helper, machine.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT).getCount() == 1, "a second block");
					check(helper, machine.spin().progress() == 0, "progress " + machine.spin().progress());
				})
				.thenSucceed();
	}

	/** A redstone signal alone spins a machine with energy and no input: lit, speed up 1 and 3 EU spent a tick, progress 0. */
	@GameTest
	public void redstoneSignalAloneSpinsTheMachine(GameTestHelper helper) {
		AdvancedMachineBlockEntity machine = machine(helper, B, AdvancedKind.SINGULARITY_COMPRESSOR);
		machine.buffer().setEnergy(1000);
		helper.setBlock(B.east(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(TICKS, () -> {
			int speed = machine.spin().speed();
			check(helper, speed >= TICKS - 2, "speed " + speed);
			check(helper, machine.buffer().energy() == 1000 - 3 * speed, "energy " + machine.buffer().energy() + " at speed " + speed);
			check(helper, machine.spin().progress() == 0, "progress " + machine.spin().progress());
			helper.assertBlockProperty(B, MachineBlock.ACTIVE, true);
			helper.succeed();
		});
	}

	/** Without energy the speed falls by 4 a tick. */
	@GameTest
	public void withoutEnergyTheSpeedFallsBy4(GameTestHelper helper) {
		AdvancedMachineBlockEntity machine = machine(helper, B, AdvancedKind.ROTARY_MACERATOR);
		machine.setItem(AdvancedMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		machine.setSpeedForTest(1000);
		List<Integer> speeds = new ArrayList<>();
		helper.onEachTick(() -> speeds.add(machine.spin().speed()));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, speeds.size() >= TICKS - 2 && speeds.get(speeds.size() - 1) < 1000, "speeds " + speeds);
			for (int i = 1; i < speeds.size(); i++) {
				check(helper, speeds.get(i - 1) - speeds.get(i) == 4, "speeds " + speeds);
			}
			helper.succeed();
		});
	}

	/**
	 * The compressor's lower slot: a redstone dust adds a whole ceiling and a single-use battery
	 * 1000, both spent; a charged RE battery (tier 1) gives nothing without a transformer upgrade and
	 * gives with one.
	 */
	@GameTest
	public void lowerSlotFeedsTheCompressor(GameTestHelper helper) {
		AdvancedMachineBlockEntity dust = machine(helper, new BlockPos(1, 2, 1), AdvancedKind.SINGULARITY_COMPRESSOR);
		dust.setItem(AdvancedMachineBlockEntity.LOWER_SLOT, new ItemStack(Items.REDSTONE));
		AdvancedMachineBlockEntity single = machine(helper, new BlockPos(4, 2, 1), AdvancedKind.SINGULARITY_COMPRESSOR);
		single.setItem(AdvancedMachineBlockEntity.LOWER_SLOT, new ItemStack(Ic2ElectricItems.SINGLE_USE_BATTERY));
		ItemStack battery = Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY);
		int full = Ic2Electric.charge(battery);
		AdvancedMachineBlockEntity plain = machine(helper, new BlockPos(1, 2, 5), AdvancedKind.SINGULARITY_COMPRESSOR);
		plain.setItem(AdvancedMachineBlockEntity.LOWER_SLOT, battery.copy());
		AdvancedMachineBlockEntity upgraded = machine(helper, new BlockPos(4, 2, 5), AdvancedKind.SINGULARITY_COMPRESSOR);
		upgraded.setItem(AdvancedMachineBlockEntity.LOWER_SLOT, battery.copy());
		upgraded.setItem(AdvancedMachineBlockEntity.firstUpgradeSlot(AdvancedKind.SINGULARITY_COMPRESSOR), new ItemStack(Ic2Materials.TRANSFORMER_UPGRADE));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, dust.getItem(AdvancedMachineBlockEntity.LOWER_SLOT).isEmpty() && dust.buffer().energy() == 5031,
					"redstone: energy " + dust.buffer().energy());
			check(helper, single.getItem(AdvancedMachineBlockEntity.LOWER_SLOT).isEmpty() && single.buffer().energy() == 1000,
					"single-use battery: energy " + single.buffer().energy());
			check(helper, plain.buffer().energy() == 0 && Ic2Electric.charge(plain.getItem(AdvancedMachineBlockEntity.LOWER_SLOT)) == full,
					"the RE battery gave " + plain.buffer().energy() + " without a transformer");
			int given = full - Ic2Electric.charge(upgraded.getItem(AdvancedMachineBlockEntity.LOWER_SLOT));
			check(helper, given > 0 && upgraded.buffer().energy() == given, "with a transformer: gave " + given + ", holds " + upgraded.buffer().energy());
			helper.succeed();
		});
	}

	/** The rotary macerator never reads its lower slot: a redstone dust there stays, and the machine has no energy. */
	@GameTest
	public void rotaryMaceratorNeverTakesFromItsLowerSlot(GameTestHelper helper) {
		AdvancedMachineBlockEntity machine = machine(helper, B, AdvancedKind.ROTARY_MACERATOR);
		machine.setItem(AdvancedMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		machine.setItem(AdvancedMachineBlockEntity.LOWER_SLOT, new ItemStack(Items.REDSTONE, 2));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, machine.getItem(AdvancedMachineBlockEntity.LOWER_SLOT).getCount() == 2, "the dust was taken");
			check(helper, machine.buffer().energy() == 0 && machine.spin().speed() == 0,
					"energy " + machine.buffer().energy() + ", speed " + machine.spin().speed());
			helper.assertBlockProperty(B, MachineBlock.ACTIVE, false);
			helper.succeed();
		});
	}

	/**
	 * The rotary macerator's lower slot, never read, takes nothing: not by hand, not from below. What a
	 * saved world left there comes out both ways.
	 */
	@GameTest
	public void rotaryMaceratorLowerSlotRefusesRedstoneAndBatteries(GameTestHelper helper) {
		AdvancedMachineBlockEntity machine = machine(helper, B, AdvancedKind.ROTARY_MACERATOR);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		AdvancedMachineMenu menu = AdvancedMachineMenu.server(1, player.getInventory(), machine);
		for (ItemStack stack : List.of(new ItemStack(Items.REDSTONE), new ItemStack(Ic2ElectricItems.SINGLE_USE_BATTERY),
				Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY))) {
			check(helper, !menu.getSlot(AdvancedMachineBlockEntity.LOWER_SLOT).mayPlace(stack), "the slot takes " + stack + " by hand");
			long inserted = insertFromBelow(helper, B, stack);
			check(helper, inserted == 0, "the slot took " + inserted + " of " + stack + " from below");
		}
		check(helper, machine.getItem(AdvancedMachineBlockEntity.LOWER_SLOT).isEmpty(), "holds " + machine.getItem(AdvancedMachineBlockEntity.LOWER_SLOT));

		machine.setItem(AdvancedMachineBlockEntity.LOWER_SLOT, new ItemStack(Items.REDSTONE, 2));
		check(helper, machine.canTakeItemThroughFace(AdvancedMachineBlockEntity.LOWER_SLOT, new ItemStack(Items.REDSTONE), Direction.DOWN),
				"the old dust is locked in for a hopper");
		menu.clicked(AdvancedMachineBlockEntity.LOWER_SLOT, 0, ContainerInput.PICKUP, player);
		check(helper, menu.getCarried().is(Items.REDSTONE) && menu.getCarried().getCount() == 2, "picked up " + menu.getCarried());
		helper.succeed();
	}

	/** The compressor's lower slot still takes redstone dust, by hand and from below. */
	@GameTest
	public void compressorLowerSlotStillTakesRedstone(GameTestHelper helper) {
		AdvancedMachineBlockEntity machine = machine(helper, B, AdvancedKind.SINGULARITY_COMPRESSOR);
		AdvancedMachineMenu menu = AdvancedMachineMenu.server(1, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), machine);
		ItemStack dust = new ItemStack(Items.REDSTONE);
		check(helper, menu.getSlot(AdvancedMachineBlockEntity.LOWER_SLOT).mayPlace(dust), "the slot refuses dust by hand");
		long inserted = insertFromBelow(helper, B, dust);
		check(helper, inserted == 1, "from below the slot took " + inserted);
		check(helper, machine.getItem(AdvancedMachineBlockEntity.LOWER_SLOT).is(Items.REDSTONE), "holds " + machine.getItem(AdvancedMachineBlockEntity.LOWER_SLOT));
		helper.succeed();
	}

	/** How many of {@code stack} the bottom face of the machine at {@code pos} took. */
	private static long insertFromBelow(GameTestHelper helper, BlockPos pos, ItemStack stack) {
		Storage<ItemVariant> below = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.DOWN);
		check(helper, below != null, "no item storage on the bottom");
		try (Transaction transaction = Transaction.openOuter()) {
			long inserted = below.insert(ItemVariant.of(stack), stack.getCount(), transaction);
			transaction.commit();
			return inserted;
		}
	}

	/**
	 * Iron ore with coal as supplement: refined iron dust, two per ore, and the coal still there after
	 * four operations (a coal lasts 128 placements).
	 */
	@GameTest(maxTicks = 100)
	public void coalTurnsIronDustIntoRefinedIronDust(GameTestHelper helper) {
		AdvancedMachineBlockEntity machine = rotary(helper, B, new ItemStack(Items.IRON_ORE, 4), new ItemStack(Items.COAL));
		helper.runAfterDelay(80, () -> {
			ItemStack output = machine.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT);
			check(helper, output.is(AdvancedMachines.REFINED_IRON_DUST) && output.getCount() == 8, "output " + output);
			check(helper, machine.getItem(AdvancedMachineBlockEntity.INPUT_SLOT).isEmpty(), "ore left " + machine.getItem(AdvancedMachineBlockEntity.INPUT_SLOT));
			check(helper, machine.getItem(SUPPLEMENT).is(Items.COAL) && machine.getItem(SUPPLEMENT).getCount() == 1, "coal " + machine.getItem(SUPPLEMENT));
			check(helper, machine.supplementBatchLeft() == 128 - 4, "batch left " + machine.supplementBatchLeft());
			helper.succeed();
		});
	}

	/** Copper ore with a tin ingot as supplement: bronze dust, two per ore; the 4th placement takes one tin ingot. */
	@GameTest(maxTicks = 100)
	public void tinIngotTurnsCopperDustIntoBronzeDust(GameTestHelper helper) {
		AdvancedMachineBlockEntity machine = rotary(helper, B, new ItemStack(Items.COPPER_ORE, 6), new ItemStack(CoreItems.TIN_INGOT, 2));
		helper.startSequence()
				.thenExecuteAfter(56, () -> {
					ItemStack output = machine.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT);
					check(helper, output.is(Ic2Materials.BRONZE_DUST) && output.getCount() == 6, "after 3: output " + output);
					check(helper, machine.getItem(SUPPLEMENT).getCount() == 2, "after 3: tin " + machine.getItem(SUPPLEMENT));
				})
				.thenExecuteAfter(16, () -> {
					ItemStack output = machine.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT);
					check(helper, output.is(Ic2Materials.BRONZE_DUST) && output.getCount() == 8, "after 4: output " + output);
					check(helper, machine.getItem(SUPPLEMENT).getCount() == 1, "after 4: tin " + machine.getItem(SUPPLEMENT));
					// The pair is still there: the next tick's check of the work starts a new batch of 4.
					check(helper, machine.supplementBatchLeft() == 4, "batch left " + machine.supplementBatchLeft());
				})
				.thenSucceed();
	}

	/** Coal with a water cell as supplement: one hydrated coal dust per coal; with no supplement, the normal coal dust. */
	@GameTest(maxTicks = 40)
	public void waterCellHydratesCoalDustAndNoSupplementGivesTheNormalDust(GameTestHelper helper) {
		AdvancedMachineBlockEntity watered = rotary(helper, A, new ItemStack(Items.COAL, 2), new ItemStack(Ic2Materials.WATER_CELL));
		AdvancedMachineBlockEntity plain = rotary(helper, C, new ItemStack(Items.IRON_ORE, 2), ItemStack.EMPTY);
		helper.runAfterDelay(25, () -> {
			ItemStack hydrated = watered.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT);
			check(helper, hydrated.is(Ic2Materials.HYDRATED_COAL_DUST) && hydrated.getCount() == 1, "watered " + hydrated);
			check(helper, watered.getItem(SUPPLEMENT).is(Ic2Materials.WATER_CELL), "the water cell is gone");
			ItemStack dust = plain.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT);
			check(helper, dust.is(Ic2Materials.IRON_DUST) && dust.getCount() == 2, "plain " + dust);
			helper.succeed();
		});
	}

	/**
	 * A click on the supplement slot with a batch going costs one supplement item and ends the batch;
	 * with no batch it costs nothing.
	 */
	@GameTest(maxTicks = 40)
	public void clickOnTheSupplementEndsTheBatch(GameTestHelper helper) {
		AdvancedMachineBlockEntity running = rotary(helper, A, new ItemStack(Items.IRON_ORE, 4), new ItemStack(Items.COAL, 3));
		AdvancedMachineBlockEntity idle = machine(helper, C, AdvancedKind.ROTARY_MACERATOR);
		idle.setItem(SUPPLEMENT, new ItemStack(Items.COAL, 3));
		helper.runAfterDelay(25, () -> {
			check(helper, running.supplementBatchLeft() > 0, "no batch going");
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			AdvancedMachineMenu menu = AdvancedMachineMenu.server(1, player.getInventory(), running);
			menu.clicked(SUPPLEMENT, 0, ContainerInput.PICKUP, player);
			check(helper, menu.getCarried().is(Items.COAL) && menu.getCarried().getCount() == 2, "picked up " + menu.getCarried());
			check(helper, running.supplementBatchLeft() == 0, "batch left " + running.supplementBatchLeft());

			Player other = helper.makeMockPlayer(GameType.SURVIVAL);
			AdvancedMachineMenu idleMenu = AdvancedMachineMenu.server(2, other.getInventory(), idle);
			idleMenu.clicked(SUPPLEMENT, 0, ContainerInput.PICKUP, other);
			check(helper, idleMenu.getCarried().getCount() == 3, "idle: picked up " + idleMenu.getCarried());
			helper.succeed();
		});
	}

	/** The coal taken away mid-batch: the batch ends and the machine goes on with plain iron dust, into the next output. */
	@GameTest(maxTicks = 80)
	public void supplementTakenAwayMidBatch(GameTestHelper helper) {
		AdvancedMachineBlockEntity machine = rotary(helper, B, new ItemStack(Items.IRON_ORE, 4), new ItemStack(Items.COAL));
		helper.startSequence()
				.thenExecuteAfter(25, () -> {
					check(helper, machine.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT).is(AdvancedMachines.REFINED_IRON_DUST), "no refined dust first");
					machine.setItem(SUPPLEMENT, ItemStack.EMPTY);
				})
				.thenExecuteAfter(40, () -> {
					ItemStack refined = machine.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT);
					ItemStack dust = machine.getItem(AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT + 1);
					check(helper, refined.getCount() == 2, "refined " + refined);
					check(helper, dust.is(Ic2Materials.IRON_DUST) && dust.getCount() >= 4, "plain " + dust);
					check(helper, machine.supplementBatchLeft() == 0, "batch left " + machine.supplementBatchLeft());
				})
				.thenSucceed();
	}

	/**
	 * Saved and loaded, each machine keeps its energy (whole, even above the ceiling), speed, progress
	 * and every slot, in the game's container form.
	 */
	@GameTest
	public void advancedMachinesSaveAndReload(GameTestHelper helper) {
		for (AdvancedKind kind : AdvancedKind.values()) {
			AdvancedMachineBlockEntity saved = machine(helper, A, kind);
			for (int slot = 0; slot < saved.getContainerSize(); slot++) {
				saved.setItem(slot, new ItemStack(Items.COBBLESTONE, slot + 1));
			}
			saved.buffer().setEnergy(7000);
			saved.spin().setSpeed(1234);
			saved.spin().setProgress(567);
			CompoundTag tag = saved.saveWithoutMetadata(helper.getLevel().registryAccess());
			check(helper, tag.keySet().stream().allMatch(key -> List.of("energy", "speed", "progress", "Items", "components").contains(key)),
					kind + " saved keys " + tag.keySet());

			AdvancedMachineBlockEntity loaded = machine(helper, C, kind);
			loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
			check(helper, loaded.buffer().energy() == 7000 && loaded.spin().speed() == 1234 && loaded.spin().progress() == 567,
					kind + " loaded " + loaded.buffer().energy() + "/" + loaded.spin().speed() + "/" + loaded.spin().progress());
			check(helper, loaded.getContainerSize() == AdvancedMachineBlockEntity.slots(kind), kind + " size " + loaded.getContainerSize());
			for (int slot = 0; slot < loaded.getContainerSize(); slot++) {
				ItemStack stack = loaded.getItem(slot);
				check(helper, stack.is(Items.COBBLESTONE) && stack.getCount() == slot + 1, kind + " slot " + slot + ": " + stack);
			}
		}
		helper.succeed();
	}

	/**
	 * Hopper faces: the top reaches the input, the bottom the lower slot, the four sides the outputs;
	 * no face reaches the upgrades or the supplement, and nothing goes into an output through a face.
	 */
	@GameTest
	public void hopperFacesReachInputLowerSlotAndOutputs(GameTestHelper helper) {
		for (AdvancedKind kind : AdvancedKind.values()) {
			AdvancedMachineBlockEntity machine = machine(helper, B, kind);
			check(helper, Arrays.equals(machine.getSlotsForFace(Direction.UP), new int[] {AdvancedMachineBlockEntity.INPUT_SLOT}), kind + " top");
			check(helper, Arrays.equals(machine.getSlotsForFace(Direction.DOWN), new int[] {AdvancedMachineBlockEntity.LOWER_SLOT}), kind + " bottom");
			int[] outputs = new int[kind.outputs()];
			for (int i = 0; i < outputs.length; i++) {
				outputs[i] = AdvancedMachineBlockEntity.FIRST_OUTPUT_SLOT + i;
			}
			for (Direction side : Direction.Plane.HORIZONTAL) {
				int[] slots = machine.getSlotsForFace(side);
				check(helper, Arrays.equals(slots, outputs), kind + " " + side + ": " + Arrays.toString(slots));
				check(helper, !machine.canPlaceItemThroughFace(outputs[0], new ItemStack(Items.IRON_ORE), side), kind + " output fillable from " + side);
			}
			for (Direction face : Direction.values()) {
				for (int slot : machine.getSlotsForFace(face)) {
					check(helper, slot < AdvancedMachineBlockEntity.firstUpgradeSlot(kind), kind + " " + face + " reaches slot " + slot);
				}
			}
		}
		helper.succeed();
	}

	/** A rotary macerator at top speed with energy, {@code input} and {@code supplement}. */
	static AdvancedMachineBlockEntity rotary(GameTestHelper helper, BlockPos pos, ItemStack input, ItemStack supplement) {
		AdvancedMachineBlockEntity machine = fastMachine(helper, pos, AdvancedKind.ROTARY_MACERATOR, input);
		machine.setItem(SUPPLEMENT, supplement);
		return machine;
	}

	/** Places {@code kind} with {@code input}, energy at the ceiling and the speed at its top (7500): an operation every 16 ticks. */
	static AdvancedMachineBlockEntity fastMachine(GameTestHelper helper, BlockPos pos, AdvancedKind kind, ItemStack input) {
		AdvancedMachineBlockEntity machine = machine(helper, pos, kind);
		machine.setItem(AdvancedMachineBlockEntity.INPUT_SLOT, input);
		machine.buffer().setEnergy(5031);
		machine.setSpeedForTest(7500);
		return machine;
	}

	/**
	 * The operation sound follows the spin (advanced-machines.md § Sons): a compressor at top
	 * speed starts, finishes one operation (an end, then a start again in the same tick since it
	 * spins on), then loses its energy and stops: START, END, START, INTERRUPT, never a START per tick.
	 */
	@GameTest(maxTicks = 100)
	public void operationSoundEventsFollowTheSpin(GameTestHelper helper) {
		AdvancedMachineBlockEntity machine = fastMachine(helper, B, AdvancedKind.SINGULARITY_COMPRESSOR, new ItemStack(Items.SNOWBALL, 16));
		machine.recordEventsForTest();
		boolean[] cut = {false};
		helper.onEachTick(() -> {
			if (!cut[0] && machine.sentEventsForTest().contains(SpinRule.Event.END)) {
				cut[0] = true;
				machine.buffer().setEnergy(0);
				machine.setSpeedForTest(8);
			}
		});
		helper.runAfterDelay(60, () -> {
			List<SpinRule.Event> events = machine.sentEventsForTest();
			check(helper, cut[0], "no operation finished: " + events);
			check(helper, events.equals(List.of(SpinRule.Event.START, SpinRule.Event.END, SpinRule.Event.START, SpinRule.Event.INTERRUPT)),
					"events " + events);
			check(helper, machine.spin().speed() == 0, "speed " + machine.spin().speed());
			helper.assertBlockProperty(B, MachineBlock.ACTIVE, false);
			helper.succeed();
		});
	}

	/** Places the machine {@code kind} facing north. */
	static AdvancedMachineBlockEntity machine(GameTestHelper helper, BlockPos pos, AdvancedKind kind) {
		helper.setBlock(pos, AdvancedMachines.block(kind).defaultBlockState());
		return helper.getBlockEntity(pos, AdvancedMachineBlockEntity.class);
	}
}
