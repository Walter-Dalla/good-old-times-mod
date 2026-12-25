package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ee2.CondenserBlock;
import com.goodoldtimes.ee2.CondenserBlockEntity;
import com.goodoldtimes.ee2.CondenserMenu;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Machines;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.energy.EmcNode;
import com.goodoldtimes.ee2.machine.CondenserRule;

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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the machines of Equivalent Exchange 2. */
public class Ee2MachineGameTests {
	private static final BlockPos MACHINE = new BlockPos(3, 2, 3);
	private static final int LAST = CondenserRule.SLOTS - 1;

	@GameTest
	public void theCondenserMakesItsTargetOutOfTheRest(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		condenser.setItem(0, new ItemStack(Items.IRON_INGOT));
		condenser.setItem(5, new ItemStack(Items.GOLD_INGOT, 2));
		helper.runAfterDelay(5, () -> {
			int expected = 1 + 2 * Ee2Emc.of(new ItemStack(Items.GOLD_INGOT)) / Ee2Emc.of(new ItemStack(Items.IRON_INGOT));
			check(helper, condenser.countItem(Items.IRON_INGOT) == expected && condenser.countItem(Items.GOLD_INGOT) == 0,
					"iron " + condenser.countItem(Items.IRON_INGOT) + " of " + expected + ", gold " + condenser.countItem(Items.GOLD_INGOT));
			check(helper, condenser.getItem(0).getCount() == 1 && condenser.emc() == 0, "target " + condenser.getItem(0) + ", EMC " + condenser.emc());
			helper.succeed();
		});
	}

	@GameTest
	public void aDamagedTargetStopsTheCondenser(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		pickaxe.setDamageValue(1);
		condenser.setItem(0, pickaxe);
		condenser.setItem(1, new ItemStack(Items.DIAMOND, 3));
		check(helper, !condenser.receive(EmcNode.SCALE, false), "it takes energy");
		helper.runAfterDelay(5, () -> {
			check(helper, condenser.getItem(1).getCount() == 3, "it ate " + (3 - condenser.getItem(1).getCount()) + " diamonds");
			condenser.setItem(0, new ItemStack(Items.IRON_PICKAXE));
		});
		helper.runAfterDelay(10, () -> {
			check(helper, condenser.countItem(Items.DIAMOND) == 0 && condenser.countItem(Items.IRON_PICKAXE) > 1, "a new target does not work");
			helper.succeed();
		});
	}

	/** TileCondenser.java:636-647: only the target and the Klein stars are spared. */
	@GameTest
	public void itEatsRedMatterAndChestsButNoStarNorTheTarget(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		condenser.setItem(0, new ItemStack(Ee2Materials.RED_MATTER_BLOCK_ITEM));
		condenser.setItem(1, new ItemStack(Ee2Klein.KLEIN_STAR_EIN));
		condenser.setItem(2, new ItemStack(Ee2Materials.RED_MATTER_BLOCK_ITEM, 2));
		condenser.setItem(3, new ItemStack(Ee2Materials.RED_MATTER));
		condenser.setItem(4, new ItemStack(Items.CHEST));
		helper.runAfterDelay(6, () -> {
			check(helper, condenser.getItem(3).isEmpty() && condenser.getItem(4).isEmpty(), "left: " + condenser.getItem(3) + ", " + condenser.getItem(4));
			check(helper, condenser.getItem(1).getCount() == 1 && condenser.getItem(2).getCount() == 3,
					"stars " + condenser.getItem(1) + ", target " + condenser.getItem(2));
			check(helper, condenser.emc() == Ee2Emc.of(new ItemStack(Items.CHEST)), "EMC " + condenser.emc());
			helper.succeed();
		});
	}

	@GameTest
	public void pipesReachTheContentAndNeverTheTarget(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		long content = 64L * LAST;
		for (Direction side : Direction.values()) {
			try (Transaction transaction = Transaction.openOuter()) {
				Storage<ItemVariant> storage = storage(helper, side);
				long in = storage.insert(ItemVariant.of(Items.BEDROCK), content + 1, transaction);
				long out = storage.extract(ItemVariant.of(Items.BEDROCK), content + 1, transaction);
				check(helper, in == content && out == content, side + " takes " + in + " and, without a target, gives " + out);
			}
		}
		condenser.setItem(0, new ItemStack(Items.IRON_INGOT, 7));
		condenser.setItem(1, new ItemStack(Items.BEDROCK, 5));
		condenser.setItem(LAST, new ItemStack(Items.IRON_INGOT, 9));
		try (Transaction transaction = Transaction.openOuter()) {
			Storage<ItemVariant> storage = storage(helper, Direction.DOWN);
			check(helper, storage.extract(ItemVariant.of(Items.BEDROCK), 64, transaction) == 0, "it gives what is not its target");
			long out = storage.extract(ItemVariant.of(Items.IRON_INGOT), 64, transaction);
			check(helper, out == 9, "it gives " + out + " of the 9 made");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void hoppersSeeInTheCondenserWhatPipesSee(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		condenser.setItem(0, new ItemStack(Items.IRON_INGOT));
		condenser.setItem(1, new ItemStack(Items.BEDROCK));
		helper.setBlock(MACHINE.above(), Blocks.HOPPER);
		helper.setBlock(MACHINE.below(), Blocks.HOPPER);
		helper.getBlockEntity(MACHINE.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.IRON_INGOT, 2));
		helper.runAfterDelay(45, () -> {
			HopperBlockEntity below = helper.getBlockEntity(MACHINE.below(), HopperBlockEntity.class);
			check(helper, below.countItem(Items.IRON_INGOT) == 2 && below.countItem(Items.BEDROCK) == 0, "below: " + below.getItem(0));
			check(helper, condenser.getItem(0).getCount() == 1 && condenser.getItem(1).is(Items.BEDROCK), "the target or the bedrock moved");
			helper.succeed();
		});
	}

	/** The original deleted the item here. */
	@GameTest(maxTicks = 40)
	public void aFullCondenserLeavesWhatItAttractsInTheWorld(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		for (int slot = 1; slot <= LAST; slot++) {
			condenser.setItem(slot, new ItemStack(Items.BEDROCK, 64));
		}
		condenser.setItem(1, new ItemStack(Ee2Passive.BLACK_HOLE_BAND));
		ItemEntity entity = drop(helper, new ItemStack(Items.EMERALD, 10));
		helper.runAfterDelay(15, () -> {
			check(helper, entity.isAlive() && entity.getItem().getCount() == 10, "in the world: " + entity.getItem());
			check(helper, condenser.getItem(0).isEmpty(), "the item went to the target: " + condenser.getItem(0));
			condenser.setItem(LAST, ItemStack.EMPTY);
		});
		helper.runAfterDelay(25, () -> {
			check(helper, !entity.isAlive() && condenser.getItem(LAST).getCount() == 10, "the last slot holds " + condenser.getItem(LAST));
			condenser.clearContent();
			helper.succeed();
		});
	}

	/** The original left the first stack of the ball behind. */
	@GameTest(maxTicks = 40)
	public void aLootBallGivesTheCondenserEveryStack(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		condenser.setItem(1, new ItemStack(Ee2Passive.VOID_RING));
		ItemEntity ball = drop(helper, LootBallItem.of(List.of(new ItemStack(Items.EMERALD, 3), new ItemStack(Items.BEDROCK, 4))));
		helper.runAfterDelay(15, () -> {
			check(helper, !ball.isAlive() && condenser.countItem(Items.BEDROCK) == 4, "bedrock " + condenser.countItem(Items.BEDROCK));
			condenser.clearContent();
			helper.succeed();
		});
	}

	/** TileCondenser.java:190-219: 8 ingots of 256 as the target pay for gold in the sum, so the gem eats at once, but not them. */
	@GameTest
	public void aGemCountsTheTargetAndLeavesIt(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		condenser.setItem(0, new ItemStack(Items.IRON_INGOT, 8));
		condenser.setItem(1, new ItemStack(Ee2Passive.GEM_OF_ETERNAL_DENSITY));
		condenser.setItem(2, new ItemStack(Items.COBBLESTONE, 40));
		helper.runAfterDelay(2, () -> {
			long stored = condenser.getItem(1).getOrDefault(Ee2Components.STORED_EMC, 0L);
			check(helper, stored > 0 && stored % 10 == 0, "the gem holds " + stored);
			check(helper, ItemStack.matches(condenser.getItem(0), new ItemStack(Items.IRON_INGOT, 8)), "the target is " + condenser.getItem(0));
			helper.succeed();
		});
	}

	/** TileCondenser.java:526-572 looks for the gem in every slot, the target's too. */
	@GameTest
	public void aGemInTheTargetSlotCondensesTheRest(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		condenser.setItem(0, new ItemStack(Ee2Passive.GEM_OF_ETERNAL_DENSITY));
		condenser.setItem(LAST, new ItemStack(Items.OAK_LOG, 8));
		helper.runAfterDelay(3, () -> {
			check(helper, condenser.getItem(LAST).isEmpty() && condenser.getItem(1).is(Items.IRON_INGOT), "slot 1 holds " + condenser.getItem(1));
			helper.succeed();
		});
	}

	@GameTest
	public void theCondenserKeepsItsEnergyAndContentWhenReloaded(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		check(helper, !condenser.receive(EmcNode.SCALE, false), "it takes energy without a target");
		condenser.setItem(0, new ItemStack(Ee2Materials.RED_MATTER_BLOCK_ITEM));
		condenser.setItem(LAST, new ItemStack(Items.BEDROCK, 13));
		int emc = 70_000;
		check(helper, condenser.receive(emc * EmcNode.SCALE, true) && condenser.emc() == emc, "stored " + condenser.emc());
		check(helper, !condenser.receive(CondenserRule.CAPACITY, true) && condenser.emc() == emc, "it stores past its capacity");
		CondenserBlockEntity again = reload(helper, condenser, CondenserBlockEntity.class);
		check(helper, again.emc() == emc && again.getItem(LAST).getCount() == 13, "after the load: " + again.emc() + ", " + again.getItem(LAST));
		helper.assertBlockProperty(MACHINE, CondenserBlock.FACING, Direction.EAST);
		helper.succeed();
	}

	@GameTest
	public void theCondenserMenuShowsItsSlotsAndTheWholeEmc(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		condenser.setItem(0, new ItemStack(Ee2Materials.RED_MATTER_BLOCK_ITEM));
		int emc = 9_000_001;
		check(helper, condenser.receive(emc * EmcNode.SCALE, true), "it refuses the energy");
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		condenser.setItem(0, new ItemStack(Items.IRON_PICKAXE));
		CondenserMenu menu = (CondenserMenu) condenser.createMenu(1, player.getInventory(), player);
		check(helper, menu.emc() == emc, "the menu shows " + menu.emc());
		check(helper, menu.progress() == CondenserMenu.PROGRESS_FULL, "bar " + menu.progress());
		condenser.setItem(0, ItemStack.EMPTY);
		check(helper, menu.progress() == 0, "bar without a target " + menu.progress());
		check(helper, menu.slots.size() == 128, "slots: " + menu.slots.size());
		checkSlot(helper, menu.slots.get(0), 0, 12, 6);
		checkSlot(helper, menu.slots.get(1), 1, 12, 26);
		checkSlot(helper, menu.slots.get(LAST), LAST, 228, 134);
		checkSlot(helper, menu.slots.get(92), 9, 48, 154);
		checkSlot(helper, menu.slots.get(127), 8, 192, 212);
		menu.removed(player);
		helper.succeed();
	}

	/** ContainerCondenser.java:74-122. */
	@GameTest
	public void quickMovesInTheCondenserLeaveTheLastSlotsAlone(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		for (int slot = 0; slot < LAST; slot++) {
			condenser.setItem(slot, new ItemStack(Items.BEDROCK, 64));
		}
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		CondenserMenu menu = (CondenserMenu) condenser.createMenu(1, player.getInventory(), player);
		menu.slots.get(92).set(new ItemStack(Items.EMERALD, 5));
		check(helper, menu.quickMoveStack(player, 92).isEmpty() && condenser.getItem(LAST).isEmpty(), "the last slot was filled");
		check(helper, menu.quickMoveStack(player, 0).isEmpty() && condenser.getItem(0).getCount() == 64, "the target moved");
		condenser.setItem(1, ItemStack.EMPTY);
		menu.quickMoveStack(player, 92);
		check(helper, condenser.getItem(1).getCount() == 5, "slot 1 holds " + condenser.getItem(1));
		menu.quickMoveStack(player, 1);
		check(helper, menu.slots.get(92).getItem().getCount() == 5, "the emeralds did not come back first in the inventory");
		menu.removed(player);
		helper.succeed();
	}

	private static CondenserBlockEntity condenser(GameTestHelper helper) {
		helper.setBlock(MACHINE, Ee2Machines.ENERGY_CONDENSER.defaultBlockState().setValue(CondenserBlock.FACING, Direction.EAST));
		return helper.getBlockEntity(MACHINE, CondenserBlockEntity.class);
	}

	private static Storage<ItemVariant> storage(GameTestHelper helper, Direction side) {
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(MACHINE), side);
		check(helper, storage != null, "no storage on " + side);
		return storage;
	}

	private static void checkSlot(GameTestHelper helper, Slot slot, int index, int x, int y) {
		check(helper, slot.getContainerSlot() == index && slot.x == x && slot.y == y,
				"slot " + slot.getContainerSlot() + " at " + slot.x + ", " + slot.y + ", expected " + index + " at " + x + ", " + y);
	}

	/** A dropped stack without speed, on the machine. */
	private static ItemEntity drop(GameTestHelper helper, ItemStack stack) {
		Vec3 pos = helper.absoluteVec(new Vec3(3.5, 3.0, 3.5));
		ItemEntity entity = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack, 0, 0, 0);
		helper.getLevel().addFreshEntity(entity);
		return entity;
	}

	/** Puts in the machine's place what its saved data gives. */
	private static <T extends BaseContainerBlockEntity> T reload(GameTestHelper helper, T machine, Class<T> type) {
		CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = machine.getType().create(machine.getBlockPos(), machine.getBlockState());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().setBlockEntity(loaded);
		return helper.getBlockEntity(MACHINE, type);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
