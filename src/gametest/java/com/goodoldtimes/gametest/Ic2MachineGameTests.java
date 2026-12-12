package com.goodoldtimes.gametest;

import java.util.Arrays;

import com.goodoldtimes.ic2.ElectricMachineBlockEntity;
import com.goodoldtimes.ic2.ElectricMachineMenu;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Machines;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.machine.MachineKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
			for (int index = 0; index < 6; index++) {
				client.setData(index, (short) serverData(server, index));
			}
			check(helper, client.energy() == energy && client.progress() == progress && client.ticksNeeded() == ticks
					&& client.fullCharge() == full, "client menu " + client.energy() + "/" + client.progress() + "/" + client.fullCharge());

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

	private static int serverData(ElectricMachineMenu menu, int index) {
		return switch (index) {
			case 0 -> menu.energy() & 0xFFFF;
			case 1 -> menu.energy() >>> 16;
			case 2 -> menu.fullCharge() & 0xFFFF;
			case 3 -> menu.fullCharge() >>> 16;
			case 4 -> menu.progress();
			default -> menu.ticksNeeded();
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
