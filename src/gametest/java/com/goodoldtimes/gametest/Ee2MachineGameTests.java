package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.AlchemicalChestBlockEntity;
import com.goodoldtimes.ee2.CondenserBlock;
import com.goodoldtimes.ee2.CondenserBlockEntity;
import com.goodoldtimes.ee2.CondenserMenu;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Machines;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.LootBallItem;
import com.goodoldtimes.ee2.MatterFurnaceBlock;
import com.goodoldtimes.ee2.MatterFurnaceBlockEntity;
import com.goodoldtimes.ee2.MatterFurnaceMenu;
import com.goodoldtimes.ee2.energy.EmcNode;
import com.goodoldtimes.ee2.energy.TimeFactor;
import com.goodoldtimes.ee2.machine.CondenserRule;
import com.goodoldtimes.ee2.machine.FurnaceLevel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the machines of Equivalent Exchange 2. */
public class Ee2MachineGameTests {
	private static final BlockPos MACHINE = new BlockPos(3, 2, 3);
	private static final List<MatterFurnaceBlock> FURNACES = List.of(Ee2Machines.DARK_MATTER_FURNACE, Ee2Machines.RED_MATTER_FURNACE);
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

	/** Several tools are made in one tick, each in its own slot: taking one leaves the others. */
	@GameTest
	public void eachToolTheCondenserMakesIsItsOwn(GameTestHelper helper) {
		CondenserBlockEntity condenser = condenser(helper);
		condenser.setItem(0, new ItemStack(Items.IRON_PICKAXE));
		condenser.setItem(1, new ItemStack(Items.DIAMOND));
		helper.runAfterDelay(6, () -> {
			int held = condenser.countItem(Items.IRON_PICKAXE);
			ItemStack taken = condenser.removeItem(1, 1);
			int left = condenser.countItem(Items.IRON_PICKAXE);
			check(helper, held > 2 && taken.getCount() == 1 && left == held - 1, "held " + held + ", took " + taken + ", left " + left);
			condenser.clearContent();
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

	@GameTest
	public void theFurnacesTakeNineAndThreeTicksAnItem(GameTestHelper helper) {
		for (MatterFurnaceBlock block : FURNACES) {
			MatterFurnaceBlockEntity furnace = furnace(helper, block);
			// One coal is 400 ticks of fire in the dark matter furnace and 133 in the red one.
			furnace.setItem(0, new ItemStack(Items.COAL, 2));
			furnace.setItem(1, new ItemStack(Items.COBBLESTONE, 64));
			work(furnace, 90, 1);
			int made = furnace.countItem(Items.STONE);
			check(helper, made == 90 / block.furnaceLevel().ticks(), block + " made " + made);
			work(furnace, 45, 1);
			check(helper, furnace.countItem(Items.STONE) - made == 45 / block.furnaceLevel().ticks(), block + " made " + furnace.countItem(Items.STONE));
			check(helper, furnace.countItem(Items.COBBLESTONE) + furnace.countItem(Items.STONE) == 64, "items lost");
		}
		helper.succeed();
	}

	/** The light follows the fire, and the fire ends with the input, though most of the coal is left. */
	@GameTest
	public void theFireGoesOutWhenTheInputEnds(GameTestHelper helper) {
		MatterFurnaceBlockEntity furnace = furnace(helper, Ee2Machines.RED_MATTER_FURNACE);
		furnace.setItem(0, new ItemStack(Items.COAL));
		furnace.setItem(1, new ItemStack(Items.COBBLESTONE, 2));
		helper.runAfterDelay(2, () -> {
			helper.assertBlockProperty(MACHINE, MatterFurnaceBlock.LIT, true);
			check(helper, helper.getBlockState(MACHINE).getLightEmission() == 15 && furnace.burnTime() > 100, "fire " + furnace.burnTime());
		});
		helper.runAfterDelay(12, () -> {
			check(helper, furnace.burnTime() == 0 && furnace.countItem(Items.STONE) == 2, "fire " + furnace.burnTime() + ", " + furnace.countItem(Items.STONE));
			helper.assertBlockProperty(MACHINE, MatterFurnaceBlock.LIT, false);
			check(helper, helper.getBlockState(MACHINE).getLightEmission() == 0, "it still shines");
			helper.succeed();
		});
	}

	/** The time factor belongs to the dimension: it is raised and put back within the tick. */
	@GameTest
	public void aWatchHurriesTheFurnace(GameTestHelper helper) {
		for (MatterFurnaceBlock block : FURNACES) {
			int[] made = new int[2];
			for (int watches : new int[] {0, 10}) {
				MatterFurnaceBlockEntity furnace = furnace(helper, block);
				furnace.setItem(0, new ItemStack(Items.COAL));
				furnace.setItem(1, new ItemStack(Items.COBBLESTONE, 64));
				float pace;
				TimeFactor.setWatches(helper.getLevel(), watches);
				try {
					pace = TimeFactor.of(helper.getLevel());
				} finally {
					TimeFactor.setWatches(helper.getLevel(), 0);
				}
				check(helper, watches == 0 || pace >= 2, "pace " + pace);
				work(furnace, 36, pace);
				made[watches == 0 ? 0 : 1] = furnace.countItem(Items.STONE);
			}
			check(helper, made[0] > 0 && made[1] > made[0], block + " made " + made[0] + " and, hurried, " + made[1]);
		}
		helper.succeed();
	}

	/** The oracle ee2-furnace: at 1 unit a tick nothing is made, at 2 or 3 the whole pace. */
	@GameTest
	public void aFurnaceWithoutFuelBurnsWhatARelayGives(GameTestHelper helper) {
		int[][] expected = {{1, 0, 0}, {2, 100, 300}, {3, 100, 300}};
		for (int[] feed : expected) {
			for (MatterFurnaceBlock block : FURNACES) {
				MatterFurnaceBlockEntity furnace = furnace(helper, block);
				check(helper, !furnace.receive(feed[0], true) && furnace.burnTime() == 0, "it takes energy with nothing to smelt");
				int made = 0;
				for (int tick = 0; tick < 900; tick++) {
					furnace.setItem(1, new ItemStack(Items.COBBLESTONE));
					check(helper, furnace.receive(feed[0], true), "refused at tick " + tick);
					furnace.work(1);
					made += furnace.getItem(1).isEmpty() ? 1 : 0;
				}
				int level = block == Ee2Machines.DARK_MATTER_FURNACE ? 1 : 2;
				check(helper, made == feed[level], block + " fed " + feed[0] + " made " + made);
			}
		}
		helper.succeed();
	}

	@GameTest
	public void onlyTheTableOfTheOriginalBurns(GameTestHelper helper) {
		for (MatterFurnaceBlock block : FURNACES) {
			for (Item fuel : List.of(Items.COAL, Items.CHARCOAL, Items.STICK, Items.OAK_SAPLING, Items.LAVA_BUCKET, Items.OAK_PLANKS, Items.BIRCH_LOG,
					Items.OAK_STAIRS, Items.OAK_FENCE, Items.OAK_FENCE_GATE, Items.OAK_TRAPDOOR, Items.OAK_PRESSURE_PLATE, Items.CHEST, Items.BOOKSHELF,
					Ee2Materials.ALCHEMICAL_COAL, Ee2Materials.MOBIUS_FUEL, Ee2Materials.AETERNALIS_FUEL)) {
				check(helper, burns(helper, block, new ItemStack(fuel)), fuel + " does not burn in " + block);
			}
			for (String wood : List.of("rubber_wood", "scaffold", "auto_workbench", "blueprint_library")) {
				Item item = BuiltInRegistries.ITEM.getValue(GoodOldTimes.id(wood));
				check(helper, burns(helper, block, new ItemStack(item)), wood + " does not burn in " + block);
			}
			for (Item other : List.of(Items.BLAZE_ROD, Items.COAL_BLOCK, Items.OAK_SLAB, Items.OAK_DOOR, Items.LADDER, Items.WOODEN_PICKAXE,
					Items.CRIMSON_PLANKS, Items.WARPED_STEM, Items.CRIMSON_STAIRS)) {
				check(helper, !burns(helper, block, new ItemStack(other)), other + " burns in " + block);
			}
		}
		helper.succeed();
	}

	private static boolean burns(GameTestHelper helper, MatterFurnaceBlock block, ItemStack fuel) {
		boolean known = MatterFurnaceBlockEntity.isFuel(block.furnaceLevel(), fuel);
		MatterFurnaceBlockEntity furnace = furnace(helper, block);
		furnace.setItem(0, fuel);
		furnace.setItem(1, new ItemStack(Items.COBBLESTONE));
		furnace.work(1);
		check(helper, furnace.burnTime() > 0 == known, "a pipe is told " + known + " for the fuel that left " + furnace.getItem(0));
		return known;
	}

	@GameTest
	public void aKleinStarPaysTheFireAndStays(GameTestHelper helper) {
		MatterFurnaceBlockEntity furnace = furnace(helper, Ee2Machines.DARK_MATTER_FURNACE);
		ItemStack star = new ItemStack(Ee2Klein.KLEIN_STAR_EIN);
		KleinStarItem.setPoints(star, 40);
		furnace.setItem(0, star);
		furnace.setItem(1, new ItemStack(Items.COBBLESTONE, 64));
		furnace.work(1);
		check(helper, KleinStarItem.points(furnace.getItem(0)) == 8 && furnace.burnTime() == 100, "points " + KleinStarItem.points(furnace.getItem(0)));
		work(furnace, 200, 1);
		check(helper, KleinStarItem.points(furnace.getItem(0)) == 8 && furnace.burnTime() == 0, "it lit again with 8 points");
		helper.succeed();
	}

	/** Raw ores count as ores: always one more in the red matter furnace, half of the times in the other. */
	@GameTest
	public void oresGiveMore(GameTestHelper helper) {
		for (Item ore : List.of(Items.RAW_IRON, Items.IRON_ORE)) {
			MatterFurnaceBlockEntity red = furnace(helper, Ee2Machines.RED_MATTER_FURNACE);
			red.setItem(0, new ItemStack(Items.COAL));
			red.setItem(1, new ItemStack(ore, 20));
			work(red, 61, 1);
			check(helper, red.countItem(Items.IRON_INGOT) == 40, "red: " + red.countItem(Items.IRON_INGOT) + " of " + ore);
			MatterFurnaceBlockEntity dark = furnace(helper, Ee2Machines.DARK_MATTER_FURNACE);
			dark.setItem(0, new ItemStack(Ee2Materials.MOBIUS_FUEL));
			for (int slot = 1; slot <= 3; slot++) {
				dark.setItem(slot, new ItemStack(ore, 64));
			}
			work(dark, 192 * 9 + 9, 1);
			int made = dark.countItem(Items.IRON_INGOT);
			// 192 draws of one in two, far beyond any luck on both sides.
			check(helper, dark.countItem(ore) == 0 && made > 230 && made < 346, "dark: " + made);
		}
		helper.succeed();
	}

	/** The original spent the input for nothing here. */
	@GameTest
	public void theInputStaysWhenItsProductHasNoRoom(GameTestHelper helper) {
		for (MatterFurnaceBlock block : FURNACES) {
			MatterFurnaceBlockEntity furnace = furnace(helper, block);
			furnace.setItem(0, new ItemStack(Items.COAL));
			furnace.setItem(1, new ItemStack(Items.COBBLESTONE));
			int first = block.furnaceLevel().firstOutput();
			furnace.setItem(first, new ItemStack(Items.IRON_INGOT, 5));
			for (int slot = first + 1; slot < furnace.getContainerSize(); slot++) {
				furnace.setItem(slot, new ItemStack(Items.GOLD_INGOT, 64));
			}
			work(furnace, 20, 1);
			check(helper, furnace.getItem(1).is(Items.COBBLESTONE) && furnace.getItem(first).getCount() == 5, "input " + furnace.getItem(1));
			check(helper, furnace.getItem(0).is(Items.COAL), "the coal was spent");
		}
		helper.succeed();
	}

	/** The original left one bucket for the whole stack. */
	@GameTest
	public void aStackOfLavaBucketsLosesOneAtATime(GameTestHelper helper) {
		for (MatterFurnaceBlock block : FURNACES) {
			MatterFurnaceBlockEntity furnace = furnace(helper, block);
			furnace.setItem(0, new ItemStack(Items.LAVA_BUCKET));
			furnace.getItem(0).setCount(2);
			furnace.setItem(1, new ItemStack(Items.COBBLESTONE));
			furnace.work(1);
			check(helper, furnace.getItem(0).is(Items.LAVA_BUCKET) && furnace.getItem(0).getCount() == 1, "left " + furnace.getItem(0));
			work(furnace, 20, 1);
			furnace.setItem(1, new ItemStack(Items.COBBLESTONE));
			furnace.work(1);
			check(helper, furnace.getItem(0).is(Items.BUCKET) && furnace.getItem(0).getCount() == 1, "after the last: " + furnace.getItem(0));
		}
		helper.succeed();
	}

	/** Up, down, east, west, south, north: the first chest takes the stack or nobody does. In the original it arrived as coal. */
	@GameTest
	public void aFullOutputGoesToTheFirstChestAsItIs(GameTestHelper helper) {
		helper.setBlock(MACHINE.above(), Ee2Chest.ALCHEMICAL_CHEST);
		helper.setBlock(MACHINE.east(), Blocks.CHEST);
		AlchemicalChestBlockEntity above = helper.getBlockEntity(MACHINE.above(), AlchemicalChestBlockEntity.class);
		ChestBlockEntity east = helper.getBlockEntity(MACHINE.east(), ChestBlockEntity.class);
		for (MatterFurnaceBlock block : FURNACES) {
			above.clearContent();
			MatterFurnaceBlockEntity furnace = furnace(helper, block);
			int stored = block.furnaceLevel().firstOutput() + 1;
			furnace.setItem(stored, new ItemStack(Items.CHARCOAL, 64));
			furnace.work(1);
			check(helper, furnace.getItem(stored).isEmpty() && ItemStack.matches(above.getItem(0), new ItemStack(Items.CHARCOAL, 64)),
					"the chest above holds " + above.getItem(0));
			for (int slot = 0; slot < above.getContainerSize(); slot++) {
				above.setItem(slot, new ItemStack(Items.BEDROCK, 64));
			}
			furnace.setItem(stored, new ItemStack(Items.CHARCOAL, 64));
			furnace.work(1);
			check(helper, furnace.getItem(stored).getCount() == 64 && east.isEmpty(), "it went past the full chest");
		}
		above.clearContent();
		helper.setBlock(MACHINE.above(), Blocks.AIR);
		furnaceAt(helper).work(1);
		check(helper, ItemStack.matches(east.getItem(0), new ItemStack(Items.CHARCOAL, 64)), "the chest to the east holds " + east.getItem(0));
		helper.succeed();
	}

	/** TileDMFurnace.java:107-217 and TileRMFurnace.java:107-207: the item chooses the slot, not the face. */
	@GameTest
	public void pipesPutEachItemInItsPlaceFromEveryFace(GameTestHelper helper) {
		for (MatterFurnaceBlock block : FURNACES) {
			MatterFurnaceBlockEntity furnace = furnace(helper, block);
			int inputs = block.furnaceLevel().lastInput();
			int first = block.furnaceLevel().firstOutput();
			for (Direction side : Direction.values()) {
				Storage<ItemVariant> storage = storage(helper, side);
				try (Transaction transaction = Transaction.openOuter()) {
					long coal = storage.insert(ItemVariant.of(Items.COAL), 1000, transaction);
					long logs = storage.insert(ItemVariant.of(Items.OAK_LOG), 64L * inputs + 1, transaction);
					long dirt = storage.insert(ItemVariant.of(Items.DIRT), 1, transaction);
					check(helper, coal == 64 && logs == 64L * inputs && dirt == 0, side + ": coal " + coal + ", logs " + logs + ", dirt " + dirt);
					check(helper, furnace.getItem(0).is(Items.COAL) && furnace.getItem(first).isEmpty(), "fuel slot " + furnace.getItem(0));
					check(helper, storage.extract(ItemVariant.of(Items.OAK_LOG), 1, transaction) == 0, "an input leaves by " + side);
					check(helper, storage.extract(ItemVariant.of(Items.COAL), 1, transaction) == 0, "the fuel leaves by " + side);
				}
			}
			furnace.setItem(first, new ItemStack(Items.STONE, 3));
			furnace.setItem(furnace.getContainerSize() - 1, new ItemStack(Items.STONE, 4));
			for (Direction side : Direction.values()) {
				boolean closed = block == Ee2Machines.DARK_MATTER_FURNACE && side == Direction.UP;
				check(helper, taken(helper, side, Items.STONE) == (closed ? 0 : 7), block + " gives " + taken(helper, side, Items.STONE) + " by " + side);
			}
			furnace.setItem(0, new ItemStack(Items.COAL));
			check(helper, taken(helper, Direction.UP, Items.STONE) == 7, "with fuel the top gives " + taken(helper, Direction.UP, Items.STONE));
			furnace.setItem(0, new ItemStack(Ee2Klein.KLEIN_STAR_EIN));
			for (Direction side : Direction.values()) {
				boolean star = block == Ee2Machines.DARK_MATTER_FURNACE && side == Direction.UP;
				check(helper, taken(helper, side, Ee2Klein.KLEIN_STAR_EIN) == (star ? 1 : 0), "the star by " + side + " of " + block);
			}
		}
		helper.succeed();
	}

	private static long taken(GameTestHelper helper, Direction side, Item item) {
		try (Transaction transaction = Transaction.openOuter()) {
			return storage(helper, side).extract(ItemVariant.of(item), 1000, transaction);
		}
	}

	@GameTest(maxTicks = 90)
	public void hoppersFeedAndEmptyTheFurnace(GameTestHelper helper) {
		MatterFurnaceBlockEntity furnace = furnace(helper, Ee2Machines.RED_MATTER_FURNACE);
		helper.setBlock(MACHINE.above(), Blocks.HOPPER);
		helper.setBlock(MACHINE.below(), Blocks.HOPPER);
		HopperBlockEntity above = helper.getBlockEntity(MACHINE.above(), HopperBlockEntity.class);
		above.setItem(0, new ItemStack(Items.DIRT));
		// The red matter furnace is done before the hopper brings the next stone, and the fire goes out: one coal for each.
		above.setItem(1, new ItemStack(Items.COAL, 2));
		above.setItem(2, new ItemStack(Items.COBBLESTONE, 2));
		helper.runAfterDelay(75, () -> {
			HopperBlockEntity below = helper.getBlockEntity(MACHINE.below(), HopperBlockEntity.class);
			check(helper, below.countItem(Items.STONE) == 2 && below.countItem(Items.COBBLESTONE) == 0, "below: " + below.getItem(0));
			check(helper, above.countItem(Items.DIRT) == 1 && above.countItem(Items.COAL) == 0, "above: " + above.getItem(0) + ", " + above.getItem(1));
			check(helper, furnace.isEmpty(), "the furnace is not empty");
			helper.succeed();
		});
	}

	@GameTest
	public void aReloadedFurnaceGoesOnWhereItStopped(GameTestHelper helper) {
		MatterFurnaceBlockEntity furnace = furnace(helper, Ee2Machines.DARK_MATTER_FURNACE);
		furnace.setItem(0, new ItemStack(Items.COAL));
		furnace.setItem(1, new ItemStack(Items.COBBLESTONE, 2));
		work(furnace, 8, 1);
		int fire = furnace.burnTime();
		MatterFurnaceMenu before = menu(helper, furnace);
		MatterFurnaceBlockEntity again = reload(helper, furnace, MatterFurnaceBlockEntity.class);
		MatterFurnaceMenu after = menu(helper, again);
		check(helper, again.burnTime() == fire && fire > 0, "fire " + again.burnTime() + " of " + fire);
		check(helper, after.arrow() == before.arrow() && after.flame() == before.flame() && after.flame() > 0, "the screen changed");
		again.work(1);
		check(helper, again.countItem(Items.STONE) == 1, "the ninth tick made nothing");
		helper.succeed();
	}

	@GameTest
	public void theFurnaceMenusShowTheirSlotsAndTheWork(GameTestHelper helper) {
		MatterFurnaceBlockEntity dark = furnace(helper, Ee2Machines.DARK_MATTER_FURNACE);
		MatterFurnaceMenu menu = menu(helper, dark);
		check(helper, menu.slots.size() == 19 + 36 && menu.level() == FurnaceLevel.DARK_MATTER, "slots " + menu.slots.size());
		int[][] places = {{0, 0, 49, 53}, {1, 1, 49, 17}, {2, 2, 13, 8}, {5, 5, 13, 62}, {6, 6, 31, 8}, {9, 9, 31, 62}, {10, 10, 109, 35}, {11, 11, 131, 8},
				{18, 18, 149, 62}, {19, 9, 8, 84}, {45, 35, 152, 120}, {46, 0, 8, 142}, {54, 8, 152, 142}};
		for (int[] place : places) {
			checkSlot(helper, menu.slots.get(place[0]), place[1], place[2], place[3]);
		}
		check(helper, menu.arrow() == 0 && menu.flame() == 0 && !menu.isBurning(), "idle: " + menu.arrow() + ", " + menu.flame());
		dark.setItem(0, new ItemStack(Items.COAL)); // 400 ticks of fire
		dark.setItem(1, new ItemStack(Items.COBBLESTONE, 64));
		work(dark, 5, 1);
		check(helper, menu.arrow() == 5 * 24 / 10 && menu.flame() == 396 * 12 / 400 && menu.isBurning(), "at tick 5: " + menu.arrow() + ", " + menu.flame());
		dark.receive(100_000, true);
		check(helper, menu.flame() == MatterFurnaceMenu.FLAME_FULL, "fed by a relay the flame is " + menu.flame());

		MatterFurnaceBlockEntity red = furnace(helper, Ee2Machines.RED_MATTER_FURNACE);
		menu = menu(helper, red);
		check(helper, menu.slots.size() == 27 + 36 && menu.level() == FurnaceLevel.RED_MATTER, "slots " + menu.slots.size());
		places = new int[][] {{0, 0, 65, 53}, {1, 1, 65, 17}, {2, 2, 11, 8}, {13, 13, 47, 62}, {14, 14, 125, 35}, {15, 15, 147, 8}, {26, 26, 183, 62},
				{27, 9, 24, 84}, {53, 35, 168, 120}, {54, 0, 24, 142}, {62, 8, 168, 142}};
		for (int[] place : places) {
			checkSlot(helper, menu.slots.get(place[0]), place[1], place[2], place[3]);
		}
		red.setItem(0, new ItemStack(Items.COAL));
		red.setItem(4, new ItemStack(Items.COBBLESTONE, 64));
		work(red, 2, 1);
		check(helper, menu.arrow() == MatterFurnaceMenu.ARROW_FULL && menu.isBurning(), "red at tick 2: " + menu.arrow());
		red.work(1);
		check(helper, menu.arrow() == 8 && red.countItem(Items.STONE) == 1, "red at tick 3: " + menu.arrow());
		helper.succeed();
	}

	/** ContainerDMFurnace.java:76-165 and ContainerRMFurnace.java:76-165. */
	@GameTest
	public void quickMovesInTheFurnacesKeepTheRangesOfTheOriginal(GameTestHelper helper) {
		for (MatterFurnaceBlock block : FURNACES) {
			MatterFurnaceBlockEntity furnace = furnace(helper, block);
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			MatterFurnaceMenu menu = (MatterFurnaceMenu) furnace.createMenu(1, player.getInventory(), player);
			int inventory = furnace.getContainerSize();
			int last = block.furnaceLevel().lastInput();
			Slot from = menu.slots.get(inventory);
			from.set(new ItemStack(Items.COAL, 5));
			check(helper, menu.quickMoveStack(player, inventory).isEmpty() && from.getItem().getCount() == 5 && furnace.isEmpty(), "the fuel moved");
			for (int slot = 1; slot < last; slot++) {
				furnace.setItem(slot, new ItemStack(Items.BEDROCK, 64));
			}
			from.set(new ItemStack(Items.COBBLESTONE, 5));
			check(helper, menu.quickMoveStack(player, inventory).isEmpty() && furnace.getItem(last).isEmpty(), "the last input was filled");
			furnace.setItem(1, ItemStack.EMPTY);
			menu.quickMoveStack(player, inventory);
			check(helper, furnace.getItem(1).getCount() == 5 && !from.hasItem(), "input " + furnace.getItem(1));
			furnace.setItem(block.furnaceLevel().firstOutput(), new ItemStack(Items.STONE, 9));
			menu.quickMoveStack(player, block.furnaceLevel().firstOutput());
			check(helper, menu.slots.get(inventory + 34).getItem().getCount() == 9, "the product is not in the last slot but one of the hotbar");
			player.getInventory().clearContent();
		}
		helper.succeed();
	}

	/** ContainerRMFurnace.java:146: a click on the last slot of the inventory doubled its stack. */
	@GameTest
	public void aQuickMoveCopiesNothing(GameTestHelper helper) {
		for (MatterFurnaceBlock block : FURNACES) {
			MatterFurnaceBlockEntity furnace = furnace(helper, block);
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			MatterFurnaceMenu menu = (MatterFurnaceMenu) furnace.createMenu(1, player.getInventory(), player);
			for (int slot = 0; slot < menu.slots.size(); slot++) {
				player.getInventory().clearContent();
				furnace.clearContent();
				menu.slots.get(slot).set(new ItemStack(Items.EMERALD, 7));
				menu.quickMoveStack(player, slot);
				int held = player.getInventory().countItem(Items.EMERALD) + furnace.countItem(Items.EMERALD);
				check(helper, held == 7, "slot " + slot + " of " + block + " made 7 emeralds " + held);
			}
			player.getInventory().clearContent();
		}
		helper.succeed();
	}

	/** Every slot holds something, the target or the fuel among them, and two stacks are above their item's limit. */
	@GameTest
	public void aBrokenMachineDropsEachItemOnce(GameTestHelper helper) {
		for (Block block : List.of(Ee2Machines.ENERGY_CONDENSER, Ee2Machines.DARK_MATTER_FURNACE, Ee2Machines.RED_MATTER_FURNACE)) {
			helper.setBlock(MACHINE, block);
			BaseContainerBlockEntity machine = helper.getBlockEntity(MACHINE, BaseContainerBlockEntity.class);
			int size = machine.getContainerSize();
			machine.setItem(0, new ItemStack(Items.EMERALD, 5));
			for (int slot = 1; slot < size - 2; slot++) {
				machine.setItem(slot, new ItemStack(Items.BEDROCK, 2));
			}
			setWhole(machine, size - 2, Items.MINECART);
			setWhole(machine, size - 1, Items.ENDER_PEARL);
			helper.getLevel().destroyBlock(helper.absolutePos(MACHINE), true);

			List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(MACHINE)).inflate(1));
			check(helper, dropped(drops, Items.EMERALD) == 5, block + ", slot 0: " + dropped(drops, Items.EMERALD));
			check(helper, dropped(drops, Items.BEDROCK) == 2 * (size - 3), block + ", other slots: " + dropped(drops, Items.BEDROCK));
			check(helper, dropped(drops, Items.MINECART) == 64, block + ", minecarts: " + dropped(drops, Items.MINECART));
			check(helper, dropped(drops, Items.ENDER_PEARL) == 64, block + ", pearls: " + dropped(drops, Items.ENDER_PEARL));
			check(helper, dropped(drops, block.asItem()) == 1, block + " itself: " + dropped(drops, block.asItem()));
			drops.forEach(ItemEntity::discard);
		}
		helper.succeed();
	}

	private static int dropped(List<ItemEntity> drops, Item item) {
		return drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/** 64 of an item, whatever its limit, as the machines themselves pile it. */
	private static void setWhole(Container container, int slot, Item item) {
		container.setItem(slot, new ItemStack(item));
		container.getItem(slot).setCount(64);
	}

	/** The outputs pile up to 64 of any item, and the chest gets the pile whole. */
	@GameTest
	public void aChestTakesAStackAboveTheLimitOfItsItem(GameTestHelper helper) {
		for (Block chestBlock : List.of(Blocks.CHEST, Ee2Chest.ALCHEMICAL_CHEST)) {
			for (MatterFurnaceBlock block : FURNACES) {
				for (Item item : List.of(Items.MINECART, Items.ENDER_PEARL)) {
					helper.setBlock(MACHINE.above(), chestBlock);
					BaseContainerBlockEntity chest = helper.getBlockEntity(MACHINE.above(), BaseContainerBlockEntity.class);
					MatterFurnaceBlockEntity furnace = furnace(helper, block);
					setWhole(furnace, block.furnaceLevel().firstOutput() + 1, item);
					furnace.work(1);
					String where = item + " from " + block + " in " + chestBlock + ": ";
					check(helper, furnace.countItem(item) == 0 && chest.countItem(item) == 64, where + chest.countItem(item));
					chest = reload(helper, chest, BaseContainerBlockEntity.class);
					check(helper, chest.countItem(item) == 64, where + chest.countItem(item) + " after a reload");
					chest.clearContent();
					helper.setBlock(MACHINE.above(), Blocks.AIR);
				}
			}
		}
		helper.succeed();
	}

	private static MatterFurnaceMenu menu(GameTestHelper helper, MatterFurnaceBlockEntity furnace) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		return (MatterFurnaceMenu) furnace.createMenu(1, player.getInventory(), player);
	}

	/** A new, empty furnace facing east. */
	private static MatterFurnaceBlockEntity furnace(GameTestHelper helper, MatterFurnaceBlock block) {
		if (helper.getLevel().getBlockEntity(helper.absolutePos(MACHINE)) instanceof MatterFurnaceBlockEntity old) {
			old.clearContent();
		}
		helper.setBlock(MACHINE, Blocks.AIR);
		helper.setBlock(MACHINE, block.defaultBlockState().setValue(MatterFurnaceBlock.FACING, Direction.EAST));
		return furnaceAt(helper);
	}

	private static MatterFurnaceBlockEntity furnaceAt(GameTestHelper helper) {
		return helper.getBlockEntity(MACHINE, MatterFurnaceBlockEntity.class);
	}

	private static void work(MatterFurnaceBlockEntity furnace, int ticks, float pace) {
		for (int tick = 0; tick < ticks; tick++) {
			furnace.work(pace);
		}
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
		return type.cast(loaded);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
