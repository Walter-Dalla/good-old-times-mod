package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.goodoldtimes.ic2.CanningMachineBlockEntity;
import com.goodoldtimes.ic2.CfPackItem;
import com.goodoldtimes.ic2.ElectricMachineBlockEntity;
import com.goodoldtimes.ic2.ElectricMachineMenu;
import com.goodoldtimes.ic2.ElectrolyzerBlockEntity;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.FilledFuelCanItem;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Foam;
import com.goodoldtimes.ic2.Ic2Machines;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.InductionFurnaceBlockEntity;
import com.goodoldtimes.ic2.IronFurnaceBlockEntity;
import com.goodoldtimes.ic2.JetpackItem;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.MassFabricatorBlockEntity;
import com.goodoldtimes.ic2.SingleUseBatteryItem;
import com.goodoldtimes.ic2.SpecialMachineMenu;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.item.JetpackRule;
import com.goodoldtimes.ic2.machine.CannerRule;
import com.goodoldtimes.ic2.machine.ElectrolyzerRule;
import com.goodoldtimes.ic2.machine.InductionRule;
import com.goodoldtimes.ic2.machine.IronFurnaceRule;
import com.goodoldtimes.ic2.machine.MachineKind;
import com.goodoldtimes.ic2.machine.MassFabricatorRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.inventory.RemoteSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * In-world checks of the IndustrialCraft 2 processing machines. Numbers come from the rules
 * ({@link MachineKind}) and {@code docs/modpack/industrialcraft-2-maquinas.md}: an operation of
 * {@code n} ticks ends on tick {@code n + 1}.
 */
public class Ic2MachineGameTests {
	/** The middle of the empty 8 × 8 × 8 structure, away from its walls. */
	private static final BlockPos A = new BlockPos(3, 2, 3);
	/** East of {@link #A}. */
	private static final BlockPos B = A.east();
	/** A second spot, three blocks south of {@link #A}. */
	private static final BlockPos C = A.south(3);
	private static final int TICKS = 10;
	/** Ticks between two steps of a sequence over which a per-tick rate is measured exactly. */
	private static final int MEASURED_TICKS = 5;
	/** The macerator's 400 ticks, plus the tick that ends the operation. */
	private static final int MACERATOR_DONE = MachineKind.MACERATOR.ticks() + 1;

	/** One redstone dust pays one operation: two iron dusts on tick 401, the ore and the dust gone. */
	@GameTest(maxTicks = 440)
	public void maceratorGrindsIronOreOnRedstone(GameTestHelper helper) {
		ElectricMachineBlockEntity macerator = machine(helper, A, MachineKind.MACERATOR);
		macerator.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		macerator.setItem(ElectricMachineBlockEntity.LOWER_SLOT, new ItemStack(Items.REDSTONE));
		helper.startSequence()
				.thenExecuteAfter(TICKS, () -> {
					check(helper, macerator.getItem(ElectricMachineBlockEntity.LOWER_SLOT).isEmpty(), "the dust was not burnt");
					helper.assertBlockProperty(A, MachineBlock.ACTIVE, true);
				})
				.thenExecuteAfter(MACERATOR_DONE - TICKS - 5, () -> check(helper, macerator.getItem(ElectricMachineBlockEntity.OUTPUT_SLOT).isEmpty(),
						"done before tick " + MACERATOR_DONE + ": " + macerator.getItem(ElectricMachineBlockEntity.OUTPUT_SLOT)))
				.thenExecuteAfter(10, () -> {
					ItemStack output = macerator.getItem(ElectricMachineBlockEntity.OUTPUT_SLOT);
					check(helper, output.is(Ic2Materials.IRON_DUST) && output.getCount() == 2, "output " + output);
					check(helper, macerator.getItem(ElectricMachineBlockEntity.INPUT_SLOT).isEmpty(), "the ore is still there");
					check(helper, macerator.buffer().energy() == 0, "energy left " + macerator.buffer().energy());
					helper.assertBlockProperty(A, MachineBlock.ACTIVE, false);
				})
				.thenSucceed();
	}

	/** Out of energy the macerator goes dark and keeps its progress; a dust lets it go on from there. */
	@GameTest
	public void maceratorPausesWithoutEnergyAndKeepsProgress(GameTestHelper helper) {
		ElectricMachineBlockEntity macerator = machine(helper, A, MachineKind.MACERATOR);
		macerator.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		int perTick = MachineKind.MACERATOR.energyPerTick();
		macerator.buffer().setEnergy(perTick * 5);
		helper.startSequence()
				.thenExecuteAfter(8, () -> {
					check(helper, macerator.cycle().progress() == 5, "progress " + macerator.cycle().progress());
					check(helper, macerator.buffer().energy() == 0, "energy " + macerator.buffer().energy());
					helper.assertBlockProperty(A, MachineBlock.ACTIVE, false);
					macerator.setItem(ElectricMachineBlockEntity.LOWER_SLOT, new ItemStack(Items.REDSTONE));
				})
				.thenExecuteAfter(5, () -> {
					check(helper, macerator.cycle().progress() > 5, "did not go on: progress " + macerator.cycle().progress());
					check(helper, macerator.cycle().progress() < 12, "started over or ran ahead: progress " + macerator.cycle().progress());
					helper.assertBlockProperty(A, MachineBlock.ACTIVE, true);
				})
				.thenSucceed();
	}

	/** An MFE's 128 EU packet is above a macerator's 32: the macerator is gone. */
	@GameTest
	public void mfeBlowsUpAMacerator(GameTestHelper helper) {
		storage(helper, A, StorageTier.MFE, Direction.EAST, 1280);
		machine(helper, B, MachineKind.MACERATOR);
		helper.runAfterDelay(TICKS, () -> {
			check(helper, !(helper.getBlockState(B).getBlock() instanceof MachineBlock), "the macerator stands: " + helper.getBlockState(B));
			helper.assertItemEntityNotPresent(Ic2Machines.electricItem(MachineKind.MACERATOR), B, 8.0);
			helper.succeed();
		});
	}

	/** Mined with a pickaxe, a macerator drops a machine casing, not itself; its content spills. */
	@GameTest
	public void minedMaceratorDropsAMachineBlock(GameTestHelper helper) {
		ElectricMachineBlockEntity macerator = machine(helper, A, MachineKind.MACERATOR);
		macerator.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE, 3));
		BlockPos pos = helper.absolutePos(A);
		BlockState state = helper.getBlockState(A);
		Block.dropResources(state, helper.getLevel(), pos, macerator, null, new ItemStack(Items.IRON_PICKAXE));
		helper.destroyBlock(A);
		helper.assertItemEntityPresent(Ic2Materials.MACHINE_BLOCK_ITEM, A, 2.0);
		helper.assertItemEntityNotPresent(Ic2Machines.electricItem(MachineKind.MACERATOR), A, 2.0);
		helper.assertItemEntityPresent(Items.IRON_ORE, A, 2.0);
		helper.succeed();
	}

	/**
	 * A hopper above fills the input; the sides reach only the output, which pipes drain and
	 * nothing fills; the bottom reaches only the lower slot.
	 */
	@GameTest
	public void hopperFeedsTheTopAndDrainsTheSide(GameTestHelper helper) {
		ElectricMachineBlockEntity macerator = machine(helper, A, MachineKind.MACERATOR);
		check(helper, Arrays.equals(macerator.getSlotsForFace(Direction.UP), new int[] {ElectricMachineBlockEntity.INPUT_SLOT}),
				"top reaches " + Arrays.toString(macerator.getSlotsForFace(Direction.UP)));
		check(helper, Arrays.equals(macerator.getSlotsForFace(Direction.DOWN), new int[] {ElectricMachineBlockEntity.LOWER_SLOT}),
				"bottom reaches " + Arrays.toString(macerator.getSlotsForFace(Direction.DOWN)));
		for (Direction side : Direction.Plane.HORIZONTAL) {
			check(helper, Arrays.equals(macerator.getSlotsForFace(side), new int[] {ElectricMachineBlockEntity.OUTPUT_SLOT}),
					side + " reaches " + Arrays.toString(macerator.getSlotsForFace(side)));
		}
		macerator.setItem(ElectricMachineBlockEntity.OUTPUT_SLOT, new ItemStack(Ic2Materials.IRON_DUST, 4));
		helper.setBlock(A.above(), Blocks.HOPPER);
		helper.getBlockEntity(A.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.COBBLESTONE, 2));

		Storage<ItemVariant> east = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(A), Direction.EAST);
		check(helper, east != null, "no item storage on the east side");
		try (Transaction transaction = Transaction.openOuter()) {
			long inserted = east.insert(ItemVariant.of(Items.COBBLESTONE), 1, transaction);
			check(helper, inserted == 0, "the side took " + inserted + " cobblestone");
			long extracted = east.extract(ItemVariant.of(Ic2Materials.IRON_DUST), 64, transaction);
			check(helper, extracted == 4, "the side gave " + extracted + " iron dust");
			transaction.commit();
		}
		helper.runAfterDelay(TICKS, () -> {
			check(helper, macerator.getItem(ElectricMachineBlockEntity.INPUT_SLOT).is(Items.COBBLESTONE), "input " + macerator.getItem(0));
			check(helper, macerator.getItem(ElectricMachineBlockEntity.OUTPUT_SLOT).isEmpty(), "output " + macerator.getItem(2));
			helper.succeed();
		});
	}

	/**
	 * The menu tells the client which of the five machines it opened, also one renamed in an anvil
	 * (the last here); before the server's numbers arrive the client knows none, and an unknown
	 * number counts as none.
	 */
	@GameTest
	public void machineMenuTellsTheClientWhichMachineItIs(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		MachineKind[] kinds = MachineKind.values();
		for (int i = 0; i < kinds.length; i++) {
			MachineKind kind = kinds[i];
			ElectricMachineBlockEntity machine = machine(helper, A, kind);
			if (i == kinds.length - 1) {
				ItemStack named = new ItemStack(Ic2Machines.electricBlock(kind));
				named.set(DataComponents.CUSTOM_NAME, Component.literal("Spare"));
				machine.applyComponentsFromItemStack(named);
				check(helper, machine.getDisplayName().getString().equals("Spare"), "not renamed: " + machine.getDisplayName().getString());
			}
			SentData sent = new SentData();
			machine.createMenu(1, player.getInventory(), player).setSynchronizer(sent);
			ElectricMachineMenu client = ElectricMachineMenu.client(1, player.getInventory());
			check(helper, client.kind() == null, "a kind before any number arrived: " + client.kind());
			for (int index = 0; index < sent.data.length; index++) {
				client.setData(index, (short) sent.data[index]);
			}
			check(helper, client.kind() == kind, "opened " + kind + ", the client sees " + client.kind());
			client.setData(sent.data.length - 1, kinds.length + 1);
			check(helper, client.kind() == null, "an unknown number gives " + client.kind());
		}
		helper.succeed();
	}

	/**
	 * After some ticks of work the menu's energy, progress and ticks equal the block entity's, also
	 * on a client menu fed the shorts the game sends; shift-click routes dust, upgrades and the rest.
	 */
	@GameTest
	public void machineMenuReportsEnergyAndProgress(GameTestHelper helper) {
		ElectricMachineBlockEntity macerator = machine(helper, A, MachineKind.MACERATOR);
		macerator.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		macerator.setItem(ElectricMachineBlockEntity.LOWER_SLOT, new ItemStack(Items.REDSTONE));
		macerator.setItem(ElectricMachineBlockEntity.FIRST_UPGRADE_SLOT, new ItemStack(Ic2Materials.ENERGY_STORAGE_UPGRADE, 4));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ElectricMachineMenu server = ElectricMachineMenu.server(1, player.getInventory(), macerator);
		helper.runAfterDelay(TICKS, () -> {
			int energy = macerator.buffer().energy();
			int progress = macerator.cycle().progress();
			int ticks = macerator.cycle().ticksNeeded(macerator.upgrades());
			int full = macerator.buffer().ceiling() - macerator.buffer().maxInput() + 1;
			check(helper, progress > 0 && energy > 0, "the macerator did not work: progress " + progress + ", energy " + energy);
			check(helper, server.energy() == energy && server.progress() == progress && server.ticksNeeded() == ticks,
					"server menu " + server.energy() + "/" + server.progress() + "/" + server.ticksNeeded()
							+ " vs " + energy + "/" + progress + "/" + ticks);
			check(helper, full > 32767 && server.fullCharge() == full, "full mark " + server.fullCharge() + " vs " + full);

			// The game sends each data slot as a short; the client gets the halves sign-extended.
			ElectricMachineMenu client = ElectricMachineMenu.client(1, player.getInventory());
			for (int index = 0; index < 7; index++) {
				client.setData(index, (short) serverData(server, index));
			}
			check(helper, client.energy() == energy && client.progress() == progress && client.ticksNeeded() == ticks
					&& client.fullCharge() == full && client.kind() == MachineKind.MACERATOR, "client menu " + client.energy() + "/" + client.progress() + "/" + client.fullCharge());

			// Menu slots: 0 … 6 the machine, then the 27 inventory slots (player slots 9 … 35).
			int firstInventorySlot = ElectricMachineBlockEntity.SLOTS;
			player.getInventory().setItem(9, new ItemStack(Items.REDSTONE, 3));
			player.getInventory().setItem(10, new ItemStack(Ic2Materials.OVERCLOCKER_UPGRADE));
			player.getInventory().setItem(11, new ItemStack(Items.IRON_ORE));
			server.quickMoveStack(player, firstInventorySlot);
			server.quickMoveStack(player, firstInventorySlot + 1);
			server.quickMoveStack(player, firstInventorySlot + 2);
			check(helper, macerator.getItem(ElectricMachineBlockEntity.LOWER_SLOT).is(Items.REDSTONE), "dust not in the lower slot");
			check(helper, macerator.getItem(ElectricMachineBlockEntity.FIRST_UPGRADE_SLOT + 1).is(Ic2Materials.OVERCLOCKER_UPGRADE),
					"overclocker not in an upgrade slot");
			check(helper, macerator.getItem(ElectricMachineBlockEntity.INPUT_SLOT).getCount() == 2, "ore not in the input");
			server.quickMoveStack(player, ElectricMachineBlockEntity.LOWER_SLOT);
			check(helper, macerator.getItem(ElectricMachineBlockEntity.LOWER_SLOT).isEmpty(), "dust not taken out");
			check(helper, countOf(player.getInventory(), Items.REDSTONE) == 3, "dust lost on the way out");
			check(helper, !server.getSlot(ElectricMachineBlockEntity.OUTPUT_SLOT).mayPlace(new ItemStack(Items.IRON_ORE)),
					"the output takes items");
			helper.succeed();
		});
	}

	/**
	 * A full RE battery in the lower slot runs the macerator: it gives 100 EU (its transfer limit)
	 * whenever the machine asks, and every EU that left the battery is in the machine or was spent
	 * on the progress.
	 */
	@GameTest
	public void maceratorRunsFromABatteryInTheLowerSlot(GameTestHelper helper) {
		ElectricMachineBlockEntity macerator = machine(helper, A, MachineKind.MACERATOR);
		macerator.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		ItemStack battery = Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY);
		int full = Ic2Electric.charge(battery);
		check(helper, ElectricMachineBlockEntity.acceptsInSlot(ElectricMachineBlockEntity.LOWER_SLOT, battery), "the lower slot refuses the battery");
		macerator.setItem(ElectricMachineBlockEntity.LOWER_SLOT, battery);
		helper.runAfterDelay(TICKS, () -> {
			int given = full - Ic2Electric.charge(macerator.getItem(ElectricMachineBlockEntity.LOWER_SLOT));
			int progress = macerator.cycle().progress();
			// At most the limit a tick; the last draw before the ceiling can be smaller.
			check(helper, given >= 100 && given <= 100 * (TICKS + 1), "the battery gave " + given);
			check(helper, macerator.buffer().energy() <= macerator.buffer().ceiling(), "above the ceiling: " + macerator.buffer().energy());
			check(helper, progress > 0, "no progress");
			check(helper, given == macerator.buffer().energy() + MachineKind.MACERATOR.energyPerTick() * progress,
					"the battery gave " + given + ", the macerator holds " + macerator.buffer().energy() + " after " + progress + " ticks of work");
			helper.assertBlockProperty(A, MachineBlock.ACTIVE, true);
			helper.succeed();
		});
	}

	/**
	 * A macerator draws from an item as a tier-1 sink: an energy crystal (tier 2) sits in its lower
	 * slot and gives nothing; with a transformer upgrade it gives 250 EU at a time, its limit.
	 */
	@GameTest
	public void maceratorNeedsATransformerUpgradeForACrystal(GameTestHelper helper) {
		ItemStack crystal = Ic2Electric.charged(Ic2ElectricItems.ENERGY_CRYSTAL);
		int full = Ic2Electric.charge(crystal);
		check(helper, ElectricMachineBlockEntity.acceptsInSlot(ElectricMachineBlockEntity.LOWER_SLOT, crystal), "the lower slot refuses the crystal");
		ElectricMachineBlockEntity plain = machine(helper, A, MachineKind.MACERATOR);
		plain.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		plain.setItem(ElectricMachineBlockEntity.LOWER_SLOT, crystal.copy());
		ElectricMachineBlockEntity upgraded = machine(helper, C, MachineKind.MACERATOR);
		upgraded.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		upgraded.setItem(ElectricMachineBlockEntity.LOWER_SLOT, crystal.copy());
		upgraded.setItem(ElectricMachineBlockEntity.FIRST_UPGRADE_SLOT, new ItemStack(Ic2Materials.TRANSFORMER_UPGRADE));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, Ic2Electric.charge(plain.getItem(ElectricMachineBlockEntity.LOWER_SLOT)) == full, "the crystal gave to a plain macerator");
			check(helper, plain.buffer().energy() == 0 && plain.cycle().progress() == 0,
					"the plain macerator holds " + plain.buffer().energy() + ", progress " + plain.cycle().progress());
			int given = full - Ic2Electric.charge(upgraded.getItem(ElectricMachineBlockEntity.LOWER_SLOT));
			int progress = upgraded.cycle().progress();
			check(helper, given >= 250, "the crystal gave " + given + " to the upgraded macerator");
			check(helper, progress > 0, "the upgraded macerator did not work");
			check(helper, given == upgraded.buffer().energy() + MachineKind.MACERATOR.energyPerTick() * progress,
					"the crystal gave " + given + ", the macerator holds " + upgraded.buffer().energy() + " after " + progress + " ticks of work");
			helper.succeed();
		});
	}

	/**
	 * A charged mining drill provides no energy: the lower slot refuses it, and set there anyway it
	 * gives nothing.
	 */
	@GameTest
	public void maceratorTakesNothingFromANonProvidingItem(GameTestHelper helper) {
		ItemStack drill = Ic2Electric.charged(Ic2Tools.MINING_DRILL);
		int full = Ic2Electric.charge(drill);
		check(helper, !ElectricMachineBlockEntity.acceptsInSlot(ElectricMachineBlockEntity.LOWER_SLOT, drill), "the lower slot takes the drill");
		ElectricMachineBlockEntity macerator = machine(helper, A, MachineKind.MACERATOR);
		macerator.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		macerator.setItem(ElectricMachineBlockEntity.LOWER_SLOT, drill);
		helper.runAfterDelay(TICKS, () -> {
			check(helper, Ic2Electric.charge(macerator.getItem(ElectricMachineBlockEntity.LOWER_SLOT)) == full, "the drill gave energy");
			check(helper, macerator.buffer().energy() == 0 && macerator.cycle().progress() == 0,
					"the macerator holds " + macerator.buffer().energy() + ", progress " + macerator.cycle().progress());
			helper.succeed();
		});
	}

	/** A single-use battery in the lower slot adds 1000 EU and is spent, one at a time. */
	@GameTest
	public void maceratorSpendsASingleUseBattery(GameTestHelper helper) {
		ElectricMachineBlockEntity macerator = machine(helper, A, MachineKind.MACERATOR);
		macerator.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		macerator.setItem(ElectricMachineBlockEntity.LOWER_SLOT, new ItemStack(Ic2ElectricItems.SINGLE_USE_BATTERY, 2));
		helper.runAfterDelay(TICKS, () -> {
			int progress = macerator.cycle().progress();
			check(helper, macerator.getItem(ElectricMachineBlockEntity.LOWER_SLOT).getCount() == 1,
					"batteries left: " + macerator.getItem(ElectricMachineBlockEntity.LOWER_SLOT));
			check(helper, macerator.buffer().energy() + MachineKind.MACERATOR.energyPerTick() * progress == SingleUseBatteryItem.ENERGY,
					"the macerator holds " + macerator.buffer().energy() + " after " + progress + " ticks of work");
			helper.succeed();
		});
	}

	/**
	 * The lower slots of the induction furnace (tier 2) and the canning machine (tier 1) take the
	 * providing items of their tier at most; shift-click puts a battery in the furnace's lower slot,
	 * not in an input; the furnace draws from a crystal.
	 */
	@GameTest
	public void specialMachinesTakeTheEnergyItemsOfTheirTier(GameTestHelper helper) {
		ItemStack battery = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		ItemStack crystal = Ic2Electric.charged(Ic2ElectricItems.ENERGY_CRYSTAL);
		ItemStack lapotron = new ItemStack(Ic2ElectricItems.LAPOTRON_CRYSTAL);
		int furnaceLower = InductionFurnaceBlockEntity.LOWER_SLOT;
		int cannerLower = CanningMachineBlockEntity.LOWER_SLOT;
		check(helper, InductionFurnaceBlockEntity.acceptsInSlot(furnaceLower, crystal) && !InductionFurnaceBlockEntity.acceptsInSlot(furnaceLower, lapotron),
				"induction furnace lower slot: crystal / lapotron crystal");
		check(helper, CanningMachineBlockEntity.acceptsInSlot(cannerLower, battery) && !CanningMachineBlockEntity.acceptsInSlot(cannerLower, crystal),
				"canning machine lower slot: battery / crystal");
		check(helper, CanningMachineBlockEntity.acceptsInSlot(cannerLower, new ItemStack(Ic2ElectricItems.SINGLE_USE_BATTERY)),
				"canning machine lower slot refuses a single-use battery");

		InductionFurnaceBlockEntity furnace = inductionFurnace(helper, A, 0);
		furnace.rule().buffer().setEnergy(0);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SpecialMachineMenu menu = SpecialMachineMenu.server(SpecialMachineMenu.Kind.INDUCTION_FURNACE, 1, player.getInventory(), furnace);
		player.getInventory().setItem(9, crystal.copy());
		menu.quickMoveStack(player, SpecialMachineMenu.Kind.INDUCTION_FURNACE.places().size());
		check(helper, menu.getSlot(furnaceLower).getItem().is(Ic2ElectricItems.ENERGY_CRYSTAL), "the crystal is not in the lower slot");
		int full = Ic2Electric.charge(crystal);
		helper.runAfterDelay(TICKS, () -> {
			int given = full - Ic2Electric.charge(furnace.getItem(furnaceLower));
			check(helper, given > 0 && given % 250 == 0, "the crystal gave " + given + " to the furnace");
			helper.succeed();
		});
	}

	/** One redstone dust pays one smelting: an iron ingot on tick 131, no experience left in the world. */
	@GameTest(maxTicks = 180)
	public void electricFurnaceSmeltsIronDust(GameTestHelper helper) {
		ElectricMachineBlockEntity furnace = machine(helper, A, MachineKind.ELECTRIC_FURNACE);
		furnace.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Ic2Materials.IRON_DUST, 2));
		furnace.setItem(ElectricMachineBlockEntity.LOWER_SLOT, new ItemStack(Items.REDSTONE));
		int done = MachineKind.ELECTRIC_FURNACE.ticks() + 1;
		helper.startSequence()
				.thenExecuteAfter(done - 5, () -> check(helper, furnace.getItem(ElectricMachineBlockEntity.OUTPUT_SLOT).isEmpty(),
						"smelted before tick " + done))
				.thenExecuteAfter(10, () -> {
					ItemStack output = furnace.getItem(ElectricMachineBlockEntity.OUTPUT_SLOT);
					check(helper, output.is(Items.IRON_INGOT) && output.getCount() == 1, "output " + output);
					check(helper, furnace.getItem(ElectricMachineBlockEntity.INPUT_SLOT).getCount() == 1, "input " + furnace.getItem(0));
					helper.assertEntityNotPresent(EntityTypes.EXPERIENCE_ORB);
				})
				.thenSucceed();
	}

	/** Sticks are on the blacklist: 64 of them are eaten and not one scrap comes out. */
	@GameTest(maxTicks = 200)
	public void recyclerEatsSticksAndMakesNoScrap(GameTestHelper helper) {
		ElectricMachineBlockEntity recycler = fastRecycler(helper, A, new ItemStack(Items.STICK, 64));
		helper.runAfterDelay(150, () -> {
			check(helper, recycler.getItem(ElectricMachineBlockEntity.INPUT_SLOT).isEmpty(), "sticks left: " + recycler.getItem(0));
			check(helper, recycler.getItem(ElectricMachineBlockEntity.OUTPUT_SLOT).isEmpty(), "output " + recycler.getItem(2));
			helper.succeed();
		});
	}

	/** Sixteen cobblestones are eaten; the output holds scrap only, at most one per cobblestone. */
	@GameTest(maxTicks = 200)
	public void recyclerConsumesCobblestone(GameTestHelper helper) {
		ElectricMachineBlockEntity recycler = fastRecycler(helper, A, new ItemStack(Items.COBBLESTONE, 16));
		helper.runAfterDelay(100, () -> {
			check(helper, recycler.getItem(ElectricMachineBlockEntity.INPUT_SLOT).isEmpty(), "cobblestone left: " + recycler.getItem(0));
			ItemStack output = recycler.getItem(ElectricMachineBlockEntity.OUTPUT_SLOT);
			check(helper, output.isEmpty() || output.is(Ic2Materials.SCRAP) && output.getCount() <= 16, "output " + output);
			helper.succeed();
		});
	}

	/**
	 * A recycler with ten overclockers (one tick per operation) and energy for far more than the
	 * input, so a whole stack goes through in a few seconds.
	 */
	private static ElectricMachineBlockEntity fastRecycler(GameTestHelper helper, BlockPos pos, ItemStack input) {
		ElectricMachineBlockEntity recycler = machine(helper, pos, MachineKind.RECYCLER);
		recycler.setItem(ElectricMachineBlockEntity.FIRST_UPGRADE_SLOT, new ItemStack(Ic2Materials.OVERCLOCKER_UPGRADE, 10));
		recycler.setItem(ElectricMachineBlockEntity.INPUT_SLOT, input);
		recycler.buffer().setEnergy(200 * input.getCount());
		return recycler;
	}

	/**
	 * One coal and one iron ore in each: after 160 ticks the iron furnace has its ingot and the
	 * game's furnace (200 ticks) has none yet.
	 */
	@GameTest(maxTicks = 220)
	public void ironFurnaceSmeltsFasterThanTheGameFurnace(GameTestHelper helper) {
		IronFurnaceBlockEntity iron = ironFurnace(helper, A);
		iron.setItem(IronFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		iron.setItem(IronFurnaceBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
		helper.setBlock(C, Blocks.FURNACE);
		FurnaceBlockEntity game = helper.getBlockEntity(C, FurnaceBlockEntity.class);
		game.setItem(0, new ItemStack(Items.IRON_ORE));
		game.setItem(1, new ItemStack(Items.COAL));
		helper.startSequence()
				.thenExecuteAfter(TICKS, () -> {
					helper.assertBlockProperty(A, MachineBlock.ACTIVE, true);
					check(helper, iron.getItem(IronFurnaceBlockEntity.FUEL_SLOT).isEmpty(), "the coal was not taken");
					check(helper, iron.rule().maxFuel() == 1600, "coal burns " + iron.rule().maxFuel() + " ticks");
				})
				.thenExecuteAfter(IronFurnaceRule.TICKS - TICKS + 5, () -> {
					ItemStack ingot = iron.getItem(IronFurnaceBlockEntity.OUTPUT_SLOT);
					check(helper, ingot.is(Items.IRON_INGOT) && ingot.getCount() == 1, "iron furnace output " + ingot);
					check(helper, game.getItem(2).isEmpty(), "the game's furnace already made " + game.getItem(2));
					helper.assertEntityNotPresent(EntityTypes.EXPERIENCE_ORB);
				})
				.thenSucceed();
	}

	/** A lava bucket burns 2000 ticks and leaves the empty bucket in the fuel slot. */
	@GameTest
	public void ironFurnaceLeavesTheBucket(GameTestHelper helper) {
		IronFurnaceBlockEntity iron = ironFurnace(helper, A);
		iron.setItem(IronFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
		iron.setItem(IronFurnaceBlockEntity.FUEL_SLOT, new ItemStack(Items.LAVA_BUCKET));
		helper.runAfterDelay(5, () -> {
			check(helper, iron.getItem(IronFurnaceBlockEntity.FUEL_SLOT).is(Items.BUCKET), "fuel slot " + iron.getItem(1));
			check(helper, iron.rule().maxFuel() == IronFurnaceRule.LAVA_BUCKET_FUEL, "lava burns " + iron.rule().maxFuel());
			check(helper, iron.rule().progress() > 0, "not smelting");
			helper.succeed();
		});
	}

	/** With one transformer upgrade a macerator takes the MFE's 128 EU packets: it stands and fills. */
	@GameTest
	public void transformerUpgradeLetsAMaceratorTakeMediumVoltage(GameTestHelper helper) {
		storage(helper, A, StorageTier.MFE, Direction.EAST, 1280);
		ElectricMachineBlockEntity macerator = machine(helper, B, MachineKind.MACERATOR);
		macerator.setItem(ElectricMachineBlockEntity.FIRST_UPGRADE_SLOT, new ItemStack(Ic2Materials.TRANSFORMER_UPGRADE));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, helper.getBlockState(B).getBlock() == Ic2Machines.electricBlock(MachineKind.MACERATOR),
					"the macerator is gone: " + helper.getBlockState(B));
			check(helper, macerator.buffer().energy() > 0 && macerator.buffer().energy() % 128 == 0,
					"the macerator holds " + macerator.buffer().energy());
			helper.succeed();
		});
	}

	/**
	 * Two macerators side by side with the same energy, one with an overclocker: the upgraded one
	 * ends its operation first (281 ticks against 401) and has spent more (3 × 280 = 840 EU).
	 */
	@GameTest(maxTicks = 320)
	public void overclockerMakesTheMaceratorFaster(GameTestHelper helper) {
		int energy = 2000;
		ElectricMachineBlockEntity plain = machine(helper, A, MachineKind.MACERATOR);
		ElectricMachineBlockEntity fast = machine(helper, C, MachineKind.MACERATOR);
		fast.setItem(ElectricMachineBlockEntity.FIRST_UPGRADE_SLOT, new ItemStack(Ic2Materials.OVERCLOCKER_UPGRADE));
		for (ElectricMachineBlockEntity macerator : new ElectricMachineBlockEntity[] {plain, fast}) {
			macerator.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
			macerator.buffer().setEnergy(energy);
		}
		helper.runAfterDelay(290, () -> {
			check(helper, fast.getItem(ElectricMachineBlockEntity.OUTPUT_SLOT).is(Ic2Materials.IRON_DUST), "the overclocked one is not done");
			check(helper, plain.getItem(ElectricMachineBlockEntity.OUTPUT_SLOT).isEmpty(), "the plain one is already done");
			int fastUsed = energy - fast.buffer().energy();
			int plainUsed = energy - plain.buffer().energy();
			check(helper, fastUsed == 840, "the overclocked one used " + fastUsed);
			check(helper, fastUsed > plainUsed, "the overclocked one used " + fastUsed + ", the plain one " + plainUsed);
			helper.succeed();
		});
	}

	/** An energy storage upgrade lifts the ceiling by 10000: packets keep going in past the plain 831. */
	@GameTest
	public void storageUpgradeRaisesTheCeiling(GameTestHelper helper) {
		ElectricMachineBlockEntity plain = machine(helper, A, MachineKind.MACERATOR);
		ElectricMachineBlockEntity upgraded = machine(helper, C, MachineKind.MACERATOR);
		upgraded.setItem(ElectricMachineBlockEntity.FIRST_UPGRADE_SLOT, new ItemStack(Ic2Materials.ENERGY_STORAGE_UPGRADE));
		int plainCeiling = MachineKind.MACERATOR.storage() + MachineKind.MACERATOR.maxInput() - 1;
		for (int packet = 0; packet < 40; packet++) {
			plain.inject(EuSide.UP, 32);
			upgraded.inject(EuSide.UP, 32);
		}
		check(helper, plain.buffer().energy() == plainCeiling, "plain macerator holds " + plain.buffer().energy());
		check(helper, upgraded.buffer().energy() == 40 * 32, "upgraded macerator holds " + upgraded.buffer().energy());
		check(helper, upgraded.buffer().ceiling() == plainCeiling + 10000, "upgraded ceiling " + upgraded.buffer().ceiling());
		helper.succeed();
	}

	/** The machine items name their max input and its voltage level; each upgrade says its effect with the rule's numbers. */
	@GameTest
	public void tooltipsShowMaxInputAndUpgradeEffects(GameTestHelper helper) {
		List<Component> macerator = tooltip(new ItemStack(Ic2Machines.electricItem(MachineKind.MACERATOR)));
		check(helper, macerator.size() == 1 && macerator.get(0).getContents() instanceof TranslatableContents max
				&& max.getKey().equals("tooltip.good-old-times.max_input") && max.getArgs()[0].equals(32)
				&& max.getArgs()[1] instanceof Component level && level.getContents() instanceof TranslatableContents label
				&& label.getKey().equals("tooltip.good-old-times.voltage.low"), "macerator tooltip " + macerator);
		List<Component> overclocker = tooltip(new ItemStack(Ic2Materials.OVERCLOCKER_UPGRADE));
		check(helper, overclocker.size() == 1 && overclocker.get(0).getContents() instanceof TranslatableContents effect
				&& Arrays.equals(effect.getArgs(), new Object[] {"0.7", "1.6"}), "overclocker tooltip " + overclocker);
		List<Component> transformer = tooltip(new ItemStack(Ic2Materials.TRANSFORMER_UPGRADE));
		check(helper, transformer.size() == 1 && transformer.get(0).getContents() instanceof TranslatableContents effect
				&& Arrays.equals(effect.getArgs(), new Object[] {4}), "transformer tooltip " + transformer);
		List<Component> storage = tooltip(new ItemStack(Ic2Materials.ENERGY_STORAGE_UPGRADE));
		check(helper, storage.size() == 1 && storage.get(0).getContents() instanceof TranslatableContents effect
				&& Arrays.equals(effect.getArgs(), new Object[] {10000}), "storage tooltip " + storage);
		helper.succeed();
	}

	/**
	 * Heat at the maximum gives heat ÷ 30 = 333 progress per tick: 4000 is reached in 13 ticks and
	 * the operation ends on the 14th, with one ingot in each output.
	 */
	@GameTest
	public void hotInductionFurnaceSmeltsTwoStacksAtOnce(GameTestHelper helper) {
		InductionFurnaceBlockEntity furnace = inductionFurnace(helper, A, InductionRule.MAX_HEAT);
		int done = hotInductionTicks();
		helper.runAfterDelay(done + 2, () -> {
			for (int output : new int[] {InductionFurnaceBlockEntity.OUTPUT_SLOT, InductionFurnaceBlockEntity.SECOND_OUTPUT_SLOT}) {
				ItemStack ingot = furnace.getItem(output);
				check(helper, ingot.is(Items.IRON_INGOT) && ingot.getCount() == 1, "output " + output + ": " + ingot);
			}
			for (int input : new int[] {InductionFurnaceBlockEntity.INPUT_SLOT, InductionFurnaceBlockEntity.SECOND_INPUT_SLOT}) {
				check(helper, furnace.getItem(input).getCount() == 1, "input " + input + ": " + furnace.getItem(input));
			}
			helper.assertEntityNotPresent(EntityTypes.EXPERIENCE_ORB);
			helper.succeed();
		});
	}

	/** The same furnace cold: heat grows one per tick, and at the hot furnace's tick nothing is smelted. */
	@GameTest
	public void coldInductionFurnaceIsSlowerThanHot(GameTestHelper helper) {
		InductionFurnaceBlockEntity furnace = inductionFurnace(helper, A, 0);
		helper.runAfterDelay(hotInductionTicks() + 2, () -> {
			check(helper, furnace.getItem(InductionFurnaceBlockEntity.OUTPUT_SLOT).isEmpty(), "cold furnace made " + furnace.getItem(3));
			check(helper, furnace.getItem(InductionFurnaceBlockEntity.SECOND_OUTPUT_SLOT).isEmpty(), "cold furnace made " + furnace.getItem(4));
			// Below heat 30 the progress does not move yet (heat ÷ 30).
			check(helper, furnace.rule().heat() > 0, "not warming up: heat " + furnace.rule().heat());
			helper.assertBlockProperty(A, MachineBlock.ACTIVE, true);
			helper.succeed();
		});
	}

	/** An MFSU's 512 EU packet is above the induction furnace's 128: gone, and no casing dropped. */
	@GameTest
	public void inductionFurnaceBlowsUpOn512(GameTestHelper helper) {
		storage(helper, A, StorageTier.MFSU, Direction.EAST, 5120);
		helper.setBlock(B, Ic2Machines.INDUCTION_FURNACE.defaultBlockState());
		helper.runAfterDelay(TICKS, () -> {
			check(helper, !(helper.getBlockState(B).getBlock() instanceof MachineBlock), "the furnace stands: " + helper.getBlockState(B));
			helper.assertItemEntityNotPresent(Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM, B, 8.0);
			helper.assertItemEntityNotPresent(Ic2Machines.INDUCTION_FURNACE_ITEM, B, 8.0);
			helper.succeed();
		});
	}

	/**
	 * A baked potato of value ⌈hunger points ÷ 2⌉ and as many tin cans: after 50 ticks per point of
	 * value and the finishing tick, as many filled cans; the spare cans stay.
	 */
	@GameTest(maxTicks = 220)
	public void canningMachineCansABakedPotato(GameTestHelper helper) {
		int value = CannerRule.foodValue(new ItemStack(Items.BAKED_POTATO).get(DataComponents.FOOD).nutrition());
		int spare = 2;
		CanningMachineBlockEntity canner = canningMachine(helper, A, new ItemStack(Items.BAKED_POTATO), value + spare);
		int done = CannerRule.ticks(value) + 1;
		helper.startSequence()
				.thenExecuteAfter(done - 5, () -> check(helper, canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT).isEmpty(),
						"canned before tick " + done))
				.thenExecuteAfter(10, () -> {
					ItemStack output = canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT);
					check(helper, output.is(Ic2Materials.FILLED_TIN_CAN) && output.getCount() == value, "output " + output);
					check(helper, canner.getItem(CanningMachineBlockEntity.CAN_SLOT).getCount() == spare,
							"cans left " + canner.getItem(CanningMachineBlockEntity.CAN_SLOT));
					check(helper, canner.getItem(CanningMachineBlockEntity.FOOD_SLOT).isEmpty(), "the potato is still there");
				})
				.thenSucceed();
	}

	/**
	 * An empty CF pack (damage 259) and three pellets, full energy: one pellet every 50 ticks takes 2
	 * off the damage, and on tick 151 the pack, at 253, goes to the output with the pellets gone.
	 * The food slot takes the pellets; the can slot takes the pack but not the sprayer.
	 */
	@GameTest(maxTicks = 200)
	public void canningMachineRefillsACfPackFromPellets(GameTestHelper helper) {
		check(helper, CanningMachineBlockEntity.acceptsInSlot(CanningMachineBlockEntity.FOOD_SLOT, new ItemStack(Ic2Foam.CF_PELLET))
				&& CanningMachineBlockEntity.acceptsInSlot(CanningMachineBlockEntity.CAN_SLOT, new ItemStack(Ic2Foam.CF_PACK))
				&& !CanningMachineBlockEntity.acceptsInSlot(CanningMachineBlockEntity.CAN_SLOT, new ItemStack(Ic2Foam.CF_SPRAYER)),
				"slots: pellet in the food slot, CF pack / not the sprayer in the can slot");
		int pellets = 3;
		CanningMachineBlockEntity canner = canningMachine(helper, A, new ItemStack(Ic2Foam.CF_PELLET, pellets), 0);
		ItemStack pack = new ItemStack(Ic2Foam.CF_PACK);
		pack.setDamageValue(CfPackItem.MAX_DAMAGE - 1);
		canner.setItem(CanningMachineBlockEntity.CAN_SLOT, pack);
		int done = pellets * CannerRule.FOAM_TICKS + 1;
		helper.startSequence()
				.thenExecuteAfter(CannerRule.FOAM_TICKS + 5, () -> {
					check(helper, canner.getItem(CanningMachineBlockEntity.FOOD_SLOT).getCount() == pellets - 1,
							"pellets after one operation " + canner.getItem(CanningMachineBlockEntity.FOOD_SLOT));
					ItemStack inSlot = canner.getItem(CanningMachineBlockEntity.CAN_SLOT);
					check(helper, inSlot.is(Ic2Foam.CF_PACK) && inSlot.getDamageValue() == CfPackItem.MAX_DAMAGE - 1 - CannerRule.PELLET_REPAIR,
							"pack after one pellet " + inSlot + " at " + inSlot.getDamageValue());
					check(helper, canner.menuValue(CanningMachineBlockEntity.VALUE_TICKS) == CannerRule.FOAM_TICKS,
							"ticks value " + canner.menuValue(CanningMachineBlockEntity.VALUE_TICKS));
				})
				.thenExecuteAfter(done - CannerRule.FOAM_TICKS - 10, () -> check(helper,
						canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT).isEmpty(), "refilled before tick " + done))
				.thenExecuteAfter(10, () -> {
					ItemStack output = canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT);
					check(helper, output.is(Ic2Foam.CF_PACK) && output.getDamageValue() == CfPackItem.MAX_DAMAGE - 1 - pellets * CannerRule.PELLET_REPAIR,
							"output " + output + " at " + output.getDamageValue());
					check(helper, canner.getItem(CanningMachineBlockEntity.CAN_SLOT).isEmpty(), "the pack stayed in the can slot");
					check(helper, canner.getItem(CanningMachineBlockEntity.FOOD_SLOT).isEmpty(), "pellets left");
				})
				.thenSucceed();
	}

	/** A food and energy but no tin cans: nothing is consumed and the machine stays dark. */
	@GameTest
	public void canningMachineWaitsForCans(GameTestHelper helper) {
		CanningMachineBlockEntity canner = canningMachine(helper, A, new ItemStack(Items.BAKED_POTATO), 0);
		helper.runAfterDelay(TICKS, () -> {
			check(helper, canner.getItem(CanningMachineBlockEntity.FOOD_SLOT).is(Items.BAKED_POTATO), "the potato was taken");
			check(helper, canner.rule().buffer().energy() == CannerRule.STORAGE, "energy spent: " + canner.rule().buffer().energy());
			check(helper, canner.rule().progress() == 0, "progress " + canner.rule().progress());
			helper.assertBlockProperty(A, MachineBlock.ACTIVE, false);
			helper.succeed();
		});
	}

	/**
	 * Six coalfuel cells and an empty fuel can, full energy: one cell every 100 ticks, and on tick
	 * 601 the can is a filled fuel can of 6 × 2548; the other empty can stays. The fuel slot takes
	 * the cells and the boosters, the can slot the fuel can.
	 */
	@GameTest(maxTicks = 640)
	public void cannerFillsAFuelCanFromCoalfuelCells(GameTestHelper helper) {
		check(helper, CanningMachineBlockEntity.acceptsInSlot(CanningMachineBlockEntity.FOOD_SLOT, new ItemStack(Ic2Materials.BIOFUEL_CELL))
				&& CanningMachineBlockEntity.acceptsInSlot(CanningMachineBlockEntity.FOOD_SLOT, new ItemStack(Items.GUNPOWDER))
				&& !CanningMachineBlockEntity.acceptsInSlot(CanningMachineBlockEntity.FOOD_SLOT, new ItemStack(Items.COBBLESTONE)),
				"fuel slot: biofuel cell, gunpowder / cobblestone");
		check(helper, CanningMachineBlockEntity.acceptsInSlot(CanningMachineBlockEntity.CAN_SLOT, new ItemStack(Ic2Armor.FUEL_CAN))
				&& !CanningMachineBlockEntity.acceptsInSlot(CanningMachineBlockEntity.LOWER_SLOT, new ItemStack(Ic2Armor.FUEL_CAN)),
				"the fuel can goes to the can slot only");
		CanningMachineBlockEntity canner = canningMachine(helper, A, new ItemStack(Ic2Materials.COALFUEL_CELL, 6), 0);
		canner.setItem(CanningMachineBlockEntity.CAN_SLOT, new ItemStack(Ic2Armor.FUEL_CAN, 2));
		int done = CannerRule.FUEL_TICKS + 1;
		helper.startSequence()
				.thenExecuteAfter(CannerRule.FUEL_STEP_TICKS + 5, () -> {
					check(helper, canner.getItem(CanningMachineBlockEntity.FOOD_SLOT).getCount() == 5,
							"cells after one step " + canner.getItem(CanningMachineBlockEntity.FOOD_SLOT));
					check(helper, canner.rule().fuelGathered() == CannerRule.COALFUEL_VALUE, "gathered " + canner.rule().fuelGathered());
					helper.assertBlockProperty(A, MachineBlock.ACTIVE, true);
				})
				.thenExecuteAfter(done - CannerRule.FUEL_STEP_TICKS - 10, () -> check(helper,
						canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT).isEmpty(), "filled before tick " + done))
				.thenExecuteAfter(10, () -> {
					ItemStack output = canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT);
					check(helper, output.is(Ic2Armor.FILLED_FUEL_CAN) && FilledFuelCanItem.value(output) == 6 * CannerRule.COALFUEL_VALUE,
							"output " + output + " of " + FilledFuelCanItem.value(output));
					ItemStack cans = canner.getItem(CanningMachineBlockEntity.CAN_SLOT);
					check(helper, cans.is(Ic2Armor.FUEL_CAN) && cans.getCount() == 1, "cans left " + cans);
					check(helper, canner.getItem(CanningMachineBlockEntity.FOOD_SLOT).isEmpty(), "cells left");
					check(helper, canner.rule().fuelGathered() == 0 && canner.rule().progress() == 0,
							"gathered " + canner.rule().fuelGathered() + ", progress " + canner.rule().progress());
				})
				.thenSucceed();
	}

	/**
	 * A fuel jetpack with 1000 and six biofuel cells: on tick 601 the jetpack is in the output with
	 * 1000 + 6 × 868. A second machine, preset one tick short of the end with 17000 gathered, caps
	 * its jetpack at 18000. Shift-click puts a jetpack in the can slot; the electric jetpack is
	 * refused there.
	 */
	@GameTest(maxTicks = 640)
	public void cannerRefuelsAJetpack(GameTestHelper helper) {
		check(helper, !CanningMachineBlockEntity.acceptsInSlot(CanningMachineBlockEntity.CAN_SLOT, new ItemStack(Ic2Armor.ELECTRIC_JETPACK)),
				"the electric jetpack goes into the can slot");
		CanningMachineBlockEntity canner = canningMachine(helper, A, new ItemStack(Ic2Materials.BIOFUEL_CELL, 6), 0);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SpecialMachineMenu menu = SpecialMachineMenu.server(SpecialMachineMenu.Kind.CANNING_MACHINE, 1, player.getInventory(), canner);
		player.getInventory().setItem(9, JetpackItem.withFuel(Ic2Armor.JETPACK, 1000));
		menu.quickMoveStack(player, SpecialMachineMenu.Kind.CANNING_MACHINE.places().size());
		check(helper, canner.getItem(CanningMachineBlockEntity.CAN_SLOT).is(Ic2Armor.JETPACK), "the jetpack is not in the can slot");

		CanningMachineBlockEntity full = canningMachine(helper, C, new ItemStack(Ic2Materials.COALFUEL_CELL), 0);
		full.setItem(CanningMachineBlockEntity.CAN_SLOT, JetpackItem.withFuel(Ic2Armor.JETPACK, 1000));
		full.rule().setProgress(CannerRule.FUEL_TICKS);
		full.rule().setFuelGathered(17000);
		int done = CannerRule.FUEL_TICKS + 1;
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					ItemStack capped = full.getItem(CanningMachineBlockEntity.OUTPUT_SLOT);
					check(helper, capped.is(Ic2Armor.JETPACK) && JetpackItem.fuel(capped) == JetpackRule.FUEL_CAPACITY,
							"capped jetpack " + capped + " with " + JetpackItem.fuel(capped));
					check(helper, full.getItem(CanningMachineBlockEntity.CAN_SLOT).isEmpty(), "the jetpack stayed in the can slot");
				})
				.thenExecuteAfter(done - 15, () -> check(helper, canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT).isEmpty(),
						"refuelled before tick " + done))
				.thenExecuteAfter(10, () -> {
					ItemStack output = canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT);
					check(helper, output.is(Ic2Armor.JETPACK) && JetpackItem.fuel(output) == 1000 + 6 * CannerRule.BIOFUEL_VALUE,
							"output " + output + " with " + JetpackItem.fuel(output));
					check(helper, canner.getItem(CanningMachineBlockEntity.CAN_SLOT).isEmpty(), "the jetpack stayed in the can slot");
					check(helper, canner.getItem(CanningMachineBlockEntity.FOOD_SLOT).isEmpty(), "cells left");
				})
				.thenSucceed();
	}

	/**
	 * QA-machines-01: a honey bottle of a stack of two is canned, the other stays in the slot and its
	 * glass bottle drops on top of the machine; the last one leaves its glass bottle in the slot. The
	 * progress is preset to a whole operation, so each finishes on the next tick.
	 */
	@GameTest
	public void machineKeepsTheRestOfAStackWithRemainder(GameTestHelper helper) {
		int value = CanningMachineBlockEntity.foodValue(new ItemStack(Items.HONEY_BOTTLE));
		CanningMachineBlockEntity canner = canningMachine(helper, A, new ItemStack(Items.HONEY_BOTTLE, 2), value * 2);
		canner.rule().setProgress(CannerRule.ticks(value));
		helper.startSequence()
				.thenExecuteAfter(3, () -> {
					ItemStack food = canner.getItem(CanningMachineBlockEntity.FOOD_SLOT);
					check(helper, food.is(Items.HONEY_BOTTLE) && food.getCount() == 1, "food slot " + food);
					check(helper, canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT).getCount() == value,
							"output " + canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT));
					helper.assertItemEntityPresent(Items.GLASS_BOTTLE, A, 3.0);
					canner.rule().setProgress(CannerRule.ticks(value));
				})
				.thenExecuteAfter(3, () -> {
					ItemStack food = canner.getItem(CanningMachineBlockEntity.FOOD_SLOT);
					check(helper, food.is(Items.GLASS_BOTTLE) && food.getCount() == 1, "food slot " + food);
					check(helper, canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT).getCount() == value * 2,
							"output " + canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT));
				})
				.thenSucceed();
	}

	/**
	 * A full BatBox beside, two water cells, and the electrolyzer's inside preset one tick short of a
	 * cell: the first tick makes an electrolyzed cell, and the BatBox loses 2 EU on each tick it
	 * works (energy taken = 20000 × cells made + energy held now − energy held at the start).
	 */
	@GameTest
	public void electrolyzerChargesACellFromAFullBatBox(GameTestHelper helper) {
		EuStorageBlockEntity batbox = storage(helper, B, StorageTier.BATBOX, Direction.EAST, StorageTier.BATBOX.capacity());
		ElectrolyzerBlockEntity electrolyzer = electrolyzer(helper, A, new ItemStack(Ic2Materials.WATER_CELL, 2), ItemStack.EMPTY);
		int rate = ElectrolyzerRule.rate(1);
		int start = ElectrolyzerRule.CELL_ENERGY - rate;
		electrolyzer.rule().setEnergy(start);
		int[] before = new int[1];
		helper.startSequence().thenExecuteAfter(TICKS, () -> {
			ItemStack made = electrolyzer.getItem(ElectrolyzerBlockEntity.ELECTROLYZED_SLOT);
			check(helper, made.is(Ic2Materials.ELECTROLYZED_WATER_CELL) && made.getCount() == 1, "output " + made);
			check(helper, electrolyzer.getItem(ElectrolyzerBlockEntity.WATER_SLOT).getCount() == 1, "water cells left " + electrolyzer.getItem(0));
			int lost = StorageTier.BATBOX.capacity() - batbox.buffer().energy();
			int expected = ElectrolyzerRule.CELL_ENERGY + electrolyzer.rule().energy() - start;
			check(helper, lost == expected && lost > rate && lost % rate == 0, "the BatBox lost " + lost + ", expected " + expected);
			helper.assertBlockProperty(A, MachineBlock.ACTIVE, true);
			before[0] = batbox.buffer().energy();
		}).thenExecuteAfter(MEASURED_TICKS, () -> {
			// QA-special-05: exactly the BatBox's rate on each of the measured ticks.
			int lost = before[0] - batbox.buffer().energy();
			check(helper, lost == MEASURED_TICKS * rate, "the BatBox lost " + lost + " in " + MEASURED_TICKS + " ticks, not " + rate + " per tick");
		}).thenSucceed();
	}

	/**
	 * An empty BatBox beside and one electrolyzed cell: the cell becomes a water cell, which gives
	 * 12000 + 2000 × tier inside, then 2 EU go back to the BatBox each tick.
	 */
	@GameTest
	public void electrolyzerFeedsAnEmptyBatBoxFromACell(GameTestHelper helper) {
		EuStorageBlockEntity batbox = storage(helper, B, StorageTier.BATBOX, Direction.EAST, 0);
		ElectrolyzerBlockEntity electrolyzer = electrolyzer(helper, A, ItemStack.EMPTY, new ItemStack(Ic2Materials.ELECTROLYZED_WATER_CELL));
		int rate = ElectrolyzerRule.rate(1);
		int[] before = new int[1];
		helper.startSequence().thenExecuteAfter(TICKS, () -> {
			check(helper, electrolyzer.getItem(ElectrolyzerBlockEntity.WATER_SLOT).is(Ic2Materials.WATER_CELL), "no water cell back");
			check(helper, electrolyzer.getItem(ElectrolyzerBlockEntity.ELECTROLYZED_SLOT).isEmpty(), "the cell was not undone");
			int gained = batbox.buffer().energy();
			int expected = ElectrolyzerRule.recovered(1) - electrolyzer.rule().energy();
			check(helper, gained == expected && gained > 0 && gained % rate == 0, "the BatBox gained " + gained + ", expected " + expected);
			helper.assertBlockProperty(A, MachineBlock.ACTIVE, true);
			before[0] = batbox.buffer().energy();
		}).thenExecuteAfter(MEASURED_TICKS, () -> {
			// QA-special-05: exactly the BatBox's rate on each of the measured ticks.
			int gained = batbox.buffer().energy() - before[0];
			check(helper, gained == MEASURED_TICKS * rate, "the BatBox gained " + gained + " in " + MEASURED_TICKS + " ticks, not " + rate + " per tick");
		}).thenSucceed();
	}

	/** A BatBox at half, between 30 % and 70 %: nothing moves and the electrolyzer stays dark. */
	@GameTest
	public void electrolyzerIdlesBetweenThresholds(GameTestHelper helper) {
		int half = StorageTier.BATBOX.capacity() / 2;
		EuStorageBlockEntity batbox = storage(helper, B, StorageTier.BATBOX, Direction.EAST, half);
		ElectrolyzerBlockEntity electrolyzer = electrolyzer(helper, A, new ItemStack(Ic2Materials.WATER_CELL),
				new ItemStack(Ic2Materials.ELECTROLYZED_WATER_CELL));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, batbox.buffer().energy() == half, "the BatBox holds " + batbox.buffer().energy());
			check(helper, electrolyzer.rule().energy() == 0, "the electrolyzer holds " + electrolyzer.rule().energy());
			check(helper, electrolyzer.getItem(ElectrolyzerBlockEntity.WATER_SLOT).getCount() == 1
					&& electrolyzer.getItem(ElectrolyzerBlockEntity.ELECTROLYZED_SLOT).getCount() == 1, "a cell moved");
			helper.assertBlockProperty(A, MachineBlock.ACTIVE, false);
			helper.succeed();
		});
	}

	/**
	 * Energy preset one 512 EU packet short of a UU-matter, an MFSU beside it facing it: the next
	 * packet completes the million and one UU-matter comes out.
	 */
	@GameTest
	public void massFabricatorMakesUuMatterAtOneMillion(GameTestHelper helper) {
		MassFabricatorBlockEntity fabricator = massFabricator(helper, A);
		fabricator.rule().setEnergy(MassFabricatorRule.UU_MATTER_ENERGY - MassFabricatorRule.MAX_INPUT);
		storage(helper, B, StorageTier.MFSU, Direction.WEST, StorageTier.MFSU.output() * 20);
		helper.runAfterDelay(TICKS, () -> {
			ItemStack matter = fabricator.getItem(MassFabricatorBlockEntity.OUTPUT_SLOT);
			check(helper, matter.is(Ic2Materials.UU_MATTER) && matter.getCount() == 1, "output " + matter);
			check(helper, fabricator.rule().energy() < MassFabricatorRule.UU_MATTER_ENERGY, "energy " + fabricator.rule().energy());
			helper.assertBlockProperty(A, MachineBlock.ACTIVE, true);
			helper.succeed();
		});
	}

	/**
	 * A running fabricator takes its scrap into the amplifier; a packet then counts its size plus
	 * the amplifier's bonus on each amplified EU, and the running-with-scrap look shows.
	 */
	@GameTest
	public void scrapAmplifiesTheMassFabricator(GameTestHelper helper) {
		MassFabricatorBlockEntity fabricator = massFabricator(helper, A);
		fabricator.setItem(MassFabricatorBlockEntity.SCRAP_SLOT, new ItemStack(Ic2Materials.SCRAP));
		fabricator.rule().setEnergy(1);
		int packet = MassFabricatorRule.MAX_INPUT;
		helper.runAfterDelay(3, () -> {
			check(helper, fabricator.getItem(MassFabricatorBlockEntity.SCRAP_SLOT).isEmpty(), "the scrap was not taken");
			check(helper, fabricator.rule().amplifier() == MassFabricatorRule.SCRAP_AMPLIFIER, "amplifier " + fabricator.rule().amplifier());
			helper.assertBlockProperty(A, MachineBlock.Fabricator.SCRAP, true);
			int before = fabricator.rule().energy();
			int rest = fabricator.inject(EuSide.UP, packet);
			int rose = fabricator.rule().energy() - before;
			check(helper, rest == 0 && rose == packet * (1 + MassFabricatorRule.AMPLIFIER_BONUS), "the packet gave " + rose);
			check(helper, fabricator.rule().amplifier() == MassFabricatorRule.SCRAP_AMPLIFIER - packet,
					"amplifier left " + fabricator.rule().amplifier());
			helper.succeed();
		});
	}

	/** A redstone signal: no UU-matter from a full million, the scrap stays, no demand, dark. */
	@GameTest
	public void redstoneStopsTheMassFabricator(GameTestHelper helper) {
		MassFabricatorBlockEntity fabricator = massFabricator(helper, A);
		fabricator.setItem(MassFabricatorBlockEntity.SCRAP_SLOT, new ItemStack(Ic2Materials.SCRAP));
		fabricator.rule().setEnergy(MassFabricatorRule.UU_MATTER_ENERGY);
		helper.setBlock(B, Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(TICKS, () -> {
			check(helper, fabricator.getItem(MassFabricatorBlockEntity.OUTPUT_SLOT).isEmpty(), "made " + fabricator.getItem(1));
			check(helper, fabricator.getItem(MassFabricatorBlockEntity.SCRAP_SLOT).is(Ic2Materials.SCRAP), "the scrap was taken");
			check(helper, fabricator.rule().energy() == MassFabricatorRule.UU_MATTER_ENERGY, "energy " + fabricator.rule().energy());
			check(helper, !fabricator.demands(), "a powered fabricator asks for energy");
			helper.assertBlockProperty(A, MachineBlock.ACTIVE, false);
			helper.succeed();
		});
	}

	/**
	 * QA-special-01: a packet above 512 removes the fabricator without dropping it or its casing and
	 * explodes with power 15. A stone five blocks east breaks; the 2.5 of the other machines spends
	 * itself in five blocks of air, so this proves the fabricator's own power. The IC2 explosion
	 * crosses the barrier walls: its rays run up to 30 blocks through air and hurt up to 5 blocks
	 * from a ray, and the padding keeps that off the neighbouring tests.
	 */
	@GameTest(padding = 40)
	public void massFabricatorBlowsUpAbove512(GameTestHelper helper) {
		BlockPos at = new BlockPos(1, 2, 3);
		BlockPos stone = at.east(5);
		MassFabricatorBlockEntity fabricator = massFabricator(helper, at);
		helper.setBlock(stone, Blocks.STONE);
		int rest = fabricator.inject(EuSide.UP, MassFabricatorRule.MAX_INPUT + 1);
		check(helper, rest == 0, "the packet came back: " + rest);
		helper.runAfterDelay(2, () -> {
			check(helper, !(helper.getBlockState(at).getBlock() instanceof MachineBlock), "the fabricator stands: " + helper.getBlockState(at));
			helper.assertItemEntityNotPresent(Ic2Machines.MASS_FABRICATOR_ITEM, at, 8.0);
			helper.assertItemEntityNotPresent(Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM, at, 8.0);
			check(helper, !helper.getBlockState(stone).is(Blocks.STONE), "the stone five blocks away stands: not a power-15 blast");
			helper.succeed();
		});
	}

	/** A mass fabricator facing north. */
	private static MassFabricatorBlockEntity massFabricator(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Ic2Machines.MASS_FABRICATOR.defaultBlockState());
		return helper.getBlockEntity(pos, MassFabricatorBlockEntity.class);
	}

	/** An electrolyzer facing north with {@code water} and {@code electrolyzed} in its slots. */
	private static ElectrolyzerBlockEntity electrolyzer(GameTestHelper helper, BlockPos pos, ItemStack water, ItemStack electrolyzed) {
		helper.setBlock(pos, Ic2Machines.ELECTROLYZER.defaultBlockState());
		ElectrolyzerBlockEntity electrolyzer = helper.getBlockEntity(pos, ElectrolyzerBlockEntity.class);
		electrolyzer.setItem(ElectrolyzerBlockEntity.WATER_SLOT, water);
		electrolyzer.setItem(ElectrolyzerBlockEntity.ELECTROLYZED_SLOT, electrolyzed);
		return electrolyzer;
	}

	/**
	 * QA-special-03: an operation that takes 20 water buckets at once (stacked here through the max
	 * stack size component) leaves 20 buckets; the slot keeps one full stack of buckets and the
	 * rest drops on top of the machine.
	 */
	@GameTest
	public void machineCapsTheRemainderAtAStack(GameTestHelper helper) {
		ItemStack buckets = new ItemStack(Items.WATER_BUCKET);
		buckets.set(DataComponents.MAX_STACK_SIZE, 64);
		buckets.setCount(20);
		NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
		items.set(0, buckets);
		MachineBlock.consume(helper.getLevel(), helper.absolutePos(A), items, 0, 20);
		int stack = new ItemStack(Items.BUCKET).getMaxStackSize();
		check(helper, items.get(0).is(Items.BUCKET) && items.get(0).getCount() == stack, "slot " + items.get(0));
		helper.runAfterDelay(2, () -> {
			int dropped = 0;
			for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM, A, 3.0)) {
				check(helper, entity.getItem().is(Items.BUCKET) && entity.getItem().getCount() <= stack, "dropped " + entity.getItem());
				dropped += entity.getItem().getCount();
			}
			check(helper, dropped == 20 - stack, "dropped " + dropped + " buckets");
			helper.succeed();
		});
	}

	/**
	 * QA-special-02: two mushroom stews made to stack (max stack size component): the first canned
	 * drops its bowl on top of the machine, the last leaves its bowl in the food slot. The progress
	 * is preset to a whole operation, so each finishes on the next tick.
	 */
	@GameTest
	public void canningMachineKeepsTheBowlOfAStackOfStew(GameTestHelper helper) {
		ItemStack stews = new ItemStack(Items.MUSHROOM_STEW);
		stews.set(DataComponents.MAX_STACK_SIZE, 16);
		stews.setCount(2);
		int value = CanningMachineBlockEntity.foodValue(stews);
		CanningMachineBlockEntity canner = canningMachine(helper, A, stews, value * 2);
		canner.rule().setProgress(CannerRule.ticks(value));
		helper.startSequence()
				.thenExecuteAfter(3, () -> {
					ItemStack food = canner.getItem(CanningMachineBlockEntity.FOOD_SLOT);
					check(helper, food.is(Items.MUSHROOM_STEW) && food.getCount() == 1, "food slot " + food);
					helper.assertItemEntityPresent(Items.BOWL, A, 3.0);
					canner.rule().setProgress(CannerRule.ticks(value));
				})
				.thenExecuteAfter(3, () -> {
					ItemStack food = canner.getItem(CanningMachineBlockEntity.FOOD_SLOT);
					check(helper, food.is(Items.BOWL) && food.getCount() == 1, "food slot " + food);
					check(helper, canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT).getCount() == value * 2,
							"output " + canner.getItem(CanningMachineBlockEntity.OUTPUT_SLOT));
				})
				.thenSucceed();
	}

	/** A canning machine facing north, full of energy, with {@code food} and {@code cans} tin cans. */
	private static CanningMachineBlockEntity canningMachine(GameTestHelper helper, BlockPos pos, ItemStack food, int cans) {
		helper.setBlock(pos, Ic2Machines.CANNING_MACHINE.defaultBlockState());
		CanningMachineBlockEntity canner = helper.getBlockEntity(pos, CanningMachineBlockEntity.class);
		canner.rule().buffer().setEnergy(CannerRule.STORAGE);
		canner.setItem(CanningMachineBlockEntity.FOOD_SLOT, food);
		if (cans > 0) {
			canner.setItem(CanningMachineBlockEntity.CAN_SLOT, new ItemStack(Ic2Materials.TIN_CAN, cans));
		}
		return canner;
	}

	/** Ticks a furnace at the maximum heat needs, the finishing tick included: ⌈4000 ÷ 333⌉ + 1. */
	private static int hotInductionTicks() {
		int perTick = InductionRule.MAX_HEAT / InductionRule.HEAT_PER_PROGRESS;
		return (InductionRule.PROGRESS + perTick - 1) / perTick + 1;
	}

	/** An induction furnace facing north at {@code heat}, full of energy, two iron dusts in each input. */
	private static InductionFurnaceBlockEntity inductionFurnace(GameTestHelper helper, BlockPos pos, int heat) {
		helper.setBlock(pos, Ic2Machines.INDUCTION_FURNACE.defaultBlockState());
		InductionFurnaceBlockEntity furnace = helper.getBlockEntity(pos, InductionFurnaceBlockEntity.class);
		furnace.rule().setHeat(heat);
		furnace.rule().buffer().setEnergy(InductionRule.STORAGE);
		furnace.setItem(InductionFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Ic2Materials.IRON_DUST, 2));
		furnace.setItem(InductionFurnaceBlockEntity.SECOND_INPUT_SLOT, new ItemStack(Ic2Materials.IRON_DUST, 2));
		return furnace;
	}

	private static List<Component> tooltip(ItemStack stack) {
		List<Component> lines = new ArrayList<>();
		stack.getItem().appendHoverText(stack, Item.TooltipContext.EMPTY, TooltipDisplay.DEFAULT, lines::add, TooltipFlag.NORMAL);
		return lines;
	}

	/** Places an iron furnace facing north. */
	private static IronFurnaceBlockEntity ironFurnace(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Ic2Machines.IRON_FURNACE.defaultBlockState());
		return helper.getBlockEntity(pos, IronFurnaceBlockEntity.class);
	}

	/** Keeps the numbers a menu sends to the player who opens it. */
	private static final class SentData implements ContainerSynchronizer {
		private int[] data = {};

		@Override
		public void sendInitialData(AbstractContainerMenu menu, List<ItemStack> items, ItemStack carried, int[] sent) {
			data = sent.clone();
		}

		@Override
		public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack) {
		}

		@Override
		public void sendCarriedChange(AbstractContainerMenu menu, ItemStack stack) {
		}

		@Override
		public void sendDataChange(AbstractContainerMenu menu, int id, int value) {
		}

		@Override
		public RemoteSlot createSlot() {
			return RemoteSlot.PLACEHOLDER;
		}
	}

	private static int serverData(ElectricMachineMenu menu, int index) {
		return switch (index) {
			case 0 -> menu.energy() & 0xFFFF;
			case 1 -> menu.energy() >>> 16;
			case 2 -> menu.fullCharge() & 0xFFFF;
			case 3 -> menu.fullCharge() >>> 16;
			case 4 -> menu.progress();
			case 5 -> menu.ticksNeeded();
			default -> menu.kind().ordinal() + 1;
		};
	}

	/** Places the machine {@code kind} facing north. */
	static ElectricMachineBlockEntity machine(GameTestHelper helper, BlockPos pos, MachineKind kind) {
		helper.setBlock(pos, Ic2Machines.electricBlock(kind).defaultBlockState());
		return helper.getBlockEntity(pos, ElectricMachineBlockEntity.class);
	}

	/** Places a storage block of {@code tier} facing {@code facing} and sets its energy. */
	private static EuStorageBlockEntity storage(GameTestHelper helper, BlockPos pos, StorageTier tier, Direction facing, int energy) {
		helper.setBlock(pos, Ic2.storageBlock(tier).defaultBlockState().setValue(EuStorageBlock.FACING, facing));
		EuStorageBlockEntity storage = helper.getBlockEntity(pos, EuStorageBlockEntity.class);
		storage.buffer().setEnergy(energy);
		return storage;
	}

	static int countOf(Container container, Item item) {
		int count = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (stack.is(item)) {
				count += stack.getCount();
			}
		}
		return count;
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
