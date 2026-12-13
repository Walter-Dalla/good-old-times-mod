package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.advancedmachines.AdvancedKind;
import com.goodoldtimes.advancedmachines.AdvancedMachineBlockEntity;
import com.goodoldtimes.advancedmachines.AdvancedMachineMenu;
import com.goodoldtimes.advancedmachines.AdvancedMachines;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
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

	/** Places {@code kind} with {@code input}, energy at the ceiling and the speed at its top (7500): an operation every 16 ticks. */
	static AdvancedMachineBlockEntity fastMachine(GameTestHelper helper, BlockPos pos, AdvancedKind kind, ItemStack input) {
		AdvancedMachineBlockEntity machine = machine(helper, pos, kind);
		machine.setItem(AdvancedMachineBlockEntity.INPUT_SLOT, input);
		machine.buffer().setEnergy(5031);
		machine.setSpeedForTest(7500);
		return machine;
	}

	/** Places the machine {@code kind} facing north. */
	static AdvancedMachineBlockEntity machine(GameTestHelper helper, BlockPos pos, AdvancedKind kind) {
		helper.setBlock(pos, AdvancedMachines.block(kind).defaultBlockState());
		return helper.getBlockEntity(pos, AdvancedMachineBlockEntity.class);
	}
}
