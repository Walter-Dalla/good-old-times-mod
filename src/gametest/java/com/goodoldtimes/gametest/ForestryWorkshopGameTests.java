package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.forestry.BottlerBlockEntity;
import com.goodoldtimes.forestry.CarpenterBlockEntity;
import com.goodoldtimes.forestry.CarpenterMenu;
import com.goodoldtimes.forestry.CentrifugeBlockEntity;
import com.goodoldtimes.forestry.CentrifugeMenu;
import com.goodoldtimes.forestry.FactoryMachineBlockEntity;
import com.goodoldtimes.forestry.ForestryBottling;
import com.goodoldtimes.forestry.ForestryError;
import com.goodoldtimes.forestry.ForestryItems;
import com.goodoldtimes.forestry.ForestryRecipes;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.MoistenerBlockEntity;
import com.goodoldtimes.forestry.MoistenerMenu;
import com.goodoldtimes.forestry.factory.BottlerRule;
import com.goodoldtimes.forestry.factory.CarpenterRule;
import com.goodoldtimes.forestry.factory.CentrifugeRule;
import com.goodoldtimes.forestry.factory.MoistenerRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * In-world checks of Forestry's carpenter, moistener and centrifuge. {@link #run} ticks a machine as
 * often as asked within one game tick. The test pack has two carpenter recipes of one pattern (two
 * amethyst shards in a column, string beside the upper one): with leather in the box and 250 of
 * water, 2 glass in 10 steps; else 1 tinted glass in 5 steps. Its centrifuge recipe splits an
 * amethyst shard in 5 steps into 2 flint, always, and 1 string, 25 times in a hundred.
 */
public class ForestryWorkshopGameTests {
	private static final BlockPos MACHINE = new BlockPos(4, 2, 4);
	/** The grid slots of the test recipes: the two shards and the string. */
	private static final int SHARD_SLOT = 0;
	private static final int STRING_SLOT = 1;
	private static final int LOWER_SHARD_SLOT = 3;
	/** Work steps of a craft with the box, and of one without: one starts it, the others count it. */
	private static final int BOX_CRAFT_STEPS = 11;
	private static final int PLAIN_CRAFT_STEPS = 6;
	/** Ticks the light engine is given to follow the blocks placed. */
	private static final int LIGHT_TICKS = 10;
	/** Ticks a hopper is given to pass one item. */
	private static final int HOPPER_TICKS = 20;
	/** Work steps and chance of the second product of the test pack's centrifuge recipe. */
	private static final int SPLIT_STEPS = 5;
	private static final int STRING_CHANCE = 25;
	/** The first slot of the moistener's stash. */
	private static final int STASH_SLOT = 0;
	/** The first hotbar slot of the moistener's menu: after its twelve and the 27 of the inventory. */
	private static final int MOISTENER_HOTBAR = MoistenerRule.SLOTS + 27;

	/** The class is registered and the game runs it. */
	@GameTest
	public void shellLoads(GameTestHelper helper) {
		helper.succeed();
	}

	/** Two crafts of eleven steps of 10 MJ each, and each takes its water only at the end. */
	@GameTest
	public void carpenterCraftsWithWater(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 3);
		MjReceiver receiver = BuildCraftEnergy.MJ.find(helper.getLevel(), carpenter.getBlockPos(), null);
		check(helper, receiver != null && receiver.minReceived() == 1 && receiver.maxReceived() == 10, "the MJ receiver");
		check(helper, carpenter.mj().capacity() == 500, "stores " + carpenter.mj().capacity());
		carpenter.rule().tank().fill("minecraft:water", 600, true);
		carpenter.setItem(CarpenterRule.BOX_SLOT, new ItemStack(Items.LEATHER, 3));
		run(helper, carpenter, 3);
		check(helper, carpenter.rule().craftTime() == 0, "worked without energy");
		for (int craft = 1; craft <= 2; craft++) {
			for (int step = 1; step <= BOX_CRAFT_STEPS; step++) {
				check(helper, carpenter.getItem(CarpenterRule.PRODUCT_SLOT).getCount() == 2 * (craft - 1), "craft " + craft + " came before step " + step);
				checkUnits(helper, carpenter, 600 - 250 * (craft - 1));
				check(helper, poweredStep(helper, carpenter) == 10.0F, "step " + step + " did not use 10 MJ");
			}
			checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, Items.GLASS, 2 * craft);
			checkUnits(helper, carpenter, 600 - 250 * craft);
			checkGrid(helper, carpenter, 3 - craft);
		}
		helper.succeed();
	}

	/** With one of each left the grid is a template: no craft starts and no MJ is used. */
	@GameTest
	public void carpenterKeepsOneOfEachAsTemplate(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 2);
		steps(helper, carpenter, PLAIN_CRAFT_STEPS);
		checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, Items.TINTED_GLASS, 1);
		checkGrid(helper, carpenter, 1);
		checkIdle(helper, carpenter);
		checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, Items.TINTED_GLASS, 1);
		checkGrid(helper, carpenter, 1);
		helper.succeed();
	}

	/** Liquid and energy with nothing in the grid make nothing, and the display's click arms nothing. */
	@GameTest
	public void emptyCarpenterMakesNothing(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 0);
		carpenter.rule().tank().fill("minecraft:water", 1000, true);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		CarpenterMenu menu = CarpenterMenu.server(0, player.getInventory(), carpenter);
		menu.clickMenuButton(player, CarpenterMenu.ARM_BUTTON);
		check(helper, !carpenter.rule().armed(), "armed without a recipe");
		check(helper, !menu.display().hasItem(), "shows " + menu.display().getItem());
		checkIdle(helper, carpenter);
		check(helper, carpenter.isEmpty(), "made something from nothing");
		checkUnits(helper, carpenter, 1000);
		helper.succeed();
	}

	/** One click on the display is one craft from the last items; another button does nothing. */
	@GameTest
	public void armedCraftUsesTheLastItems(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 1);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		CarpenterMenu menu = CarpenterMenu.server(0, player.getInventory(), carpenter);
		check(helper, !menu.clickMenuButton(player, 1) && !carpenter.rule().armed(), "button 1 armed a craft");
		checkIdle(helper, carpenter);
		check(helper, menu.clickMenuButton(player, CarpenterMenu.ARM_BUTTON), "the display's button is unknown");
		steps(helper, carpenter, PLAIN_CRAFT_STEPS);
		checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, Items.TINTED_GLASS, 1);
		checkGrid(helper, carpenter, 0);
		fillGrid(carpenter, 1);
		checkIdle(helper, carpenter);
		checkGrid(helper, carpenter, 1);
		helper.succeed();
	}

	/** The string goes away halfway: the craft is dropped without using MJ, the shards or the product slot. */
	@GameTest
	public void carpenterCancelsWhenTheGridChanges(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 2);
		steps(helper, carpenter, 3);
		check(helper, carpenter.rule().craftTime() == 3, "steps left " + carpenter.rule().craftTime());
		carpenter.setItem(STRING_SLOT, ItemStack.EMPTY);
		check(helper, poweredStep(helper, carpenter) == 0.0F, "the cancelled step used MJ");
		check(helper, carpenter.rule().craftTime() == 0 && carpenter.rule().currentProduct() == null, "the craft goes on");
		checkIdle(helper, carpenter);
		checkSlot(helper, carpenter, SHARD_SLOT, Items.AMETHYST_SHARD, 2);
		checkSlot(helper, carpenter, LOWER_SHARD_SLOT, Items.AMETHYST_SHARD, 2);
		check(helper, carpenter.getItem(CarpenterRule.PRODUCT_SLOT).isEmpty(), "a product of a cancelled craft");
		helper.succeed();
	}

	/**
	 * On the tenth tick and every 61 after it, each grid stack of one item gets another from the first
	 * chest that has it, west before east. Chests above and below and a machine that takes MJ give nothing.
	 */
	@GameTest
	public void carpenterPullsFromANeighbourChest(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 1);
		carpenter.setItem(LOWER_SHARD_SLOT, new ItemStack(Items.AMETHYST_SHARD, 2));
		ChestBlockEntity above = chestWithSupplies(helper, MACHINE.above());
		ChestBlockEntity below = chestWithSupplies(helper, MACHINE.below());
		helper.setBlock(MACHINE.north(), ForestryBottling.BOTTLER);
		BottlerBlockEntity machine = helper.getBlockEntity(MACHINE.north(), BottlerBlockEntity.class);
		machine.setItem(BottlerRule.PRODUCT_SLOT, new ItemStack(Items.AMETHYST_SHARD, 5));
		try (Transaction transaction = Transaction.openOuter()) {
			Storage<ItemVariant> offered = itemsFrom(helper, machine, Direction.SOUTH);
			check(helper, offered.extract(ItemVariant.of(Items.AMETHYST_SHARD), 1, transaction) == 1, "the machine has nothing to give");
		}
		// placing it took the first tick
		run(helper, carpenter, 10);
		checkSlot(helper, carpenter, SHARD_SLOT, Items.AMETHYST_SHARD, 1);
		checkSlot(helper, carpenter, STRING_SLOT, Items.STRING, 1);
		checkSlot(helper, machine, BottlerRule.PRODUCT_SLOT, Items.AMETHYST_SHARD, 5);
		checkSupplies(helper, above, 5, 5);
		checkSupplies(helper, below, 5, 5);

		ChestBlockEntity west = chestWithSupplies(helper, MACHINE.west());
		ChestBlockEntity east = chestWithSupplies(helper, MACHINE.east());
		run(helper, carpenter, 59);
		checkSupplies(helper, west, 5, 5);
		run(helper, carpenter, 1);
		checkGrid(helper, carpenter, 2);
		checkSupplies(helper, west, 4, 4);
		checkSupplies(helper, east, 5, 5);

		west.clearContent();
		carpenter.setItem(SHARD_SLOT, new ItemStack(Items.AMETHYST_SHARD));
		run(helper, carpenter, 61);
		checkGrid(helper, carpenter, 2);
		checkSupplies(helper, east, 4, 5);
		helper.succeed();
	}

	/** The same grid makes the box's recipe with leather in the box slot, and the other with anything else there, which stays. */
	@GameTest
	public void carpenterUsesTheBox(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 10);
		carpenter.setItem(CarpenterRule.BOX_SLOT, new ItemStack(Items.LEATHER));
		checkIdle(helper, carpenter);
		checkGrid(helper, carpenter, 10);
		carpenter.rule().tank().fill("minecraft:water", 1000, true);
		steps(helper, carpenter, BOX_CRAFT_STEPS);
		checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, Items.GLASS, 2);
		check(helper, carpenter.getItem(CarpenterRule.BOX_SLOT).isEmpty(), "the box was not used");

		carpenter.setItem(CarpenterRule.PRODUCT_SLOT, ItemStack.EMPTY);
		carpenter.setItem(CarpenterRule.BOX_SLOT, new ItemStack(Items.STICK));
		steps(helper, carpenter, PLAIN_CRAFT_STEPS);
		checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, Items.TINTED_GLASS, 1);
		checkSlot(helper, carpenter, CarpenterRule.BOX_SLOT, Items.STICK, 1);
		checkUnits(helper, carpenter, 750);
		helper.succeed();
	}

	/**
	 * A water bucket in the box slot fills the tank and leaves the bucket, one of lava (which no
	 * carpenter recipe uses) stays; from a pipe any liquid goes in, one at a time, never out, and the
	 * craft uses it as if it were the right one.
	 */
	@GameTest
	public void carpenterFiltersOnlyTheContainerSlot(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 2);
		carpenter.setItem(CarpenterRule.BOX_SLOT, new ItemStack(Items.LAVA_BUCKET));
		run(helper, carpenter, 3);
		checkSlot(helper, carpenter, CarpenterRule.BOX_SLOT, Items.LAVA_BUCKET, 1);
		checkUnits(helper, carpenter, 0);
		carpenter.setItem(CarpenterRule.BOX_SLOT, new ItemStack(Items.WATER_BUCKET));
		run(helper, carpenter, 1);
		checkSlot(helper, carpenter, CarpenterRule.BOX_SLOT, Items.BUCKET, 1);
		checkUnits(helper, carpenter, 1000);

		carpenter.rule().tank().setAmount(0);
		checkTakesAnyLiquid(helper, carpenter);
		carpenter.setItem(CarpenterRule.BOX_SLOT, new ItemStack(Items.LEATHER));
		steps(helper, carpenter, BOX_CRAFT_STEPS);
		checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, Items.GLASS, 2);
		checkUnits(helper, carpenter, CarpenterRule.TANK_CAPACITY - 250);
		helper.succeed();
	}

	/** Top and bottom feed the box slot; a side only tops up a grid stack; every face gives only the product. */
	@GameTest
	public void carpenterSideAndTopAutomation(GameTestHelper helper) {
		for (Direction side : Direction.values()) {
			CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 1);
			carpenter.setItem(CarpenterRule.PRODUCT_SLOT, new ItemStack(Items.GLASS, 2));
			Storage<ItemVariant> storage = itemsFrom(helper, carpenter, side);
			try (Transaction transaction = Transaction.openOuter()) {
				check(helper, storage.extract(ItemVariant.of(Items.STRING), 1, transaction) == 0, "gave the grid away on " + side);
				check(helper, storage.extract(ItemVariant.of(Items.GLASS), 2, transaction) == 2, "kept the product on " + side);
				boolean vertical = side.getAxis().isVertical();
				check(helper, storage.insert(ItemVariant.of(Items.LEATHER), 1, transaction) == (vertical ? 1 : 0), "leather on " + side);
				check(helper, storage.insert(ItemVariant.of(Items.STRING), 1, transaction) == (vertical ? 0 : 1), "string on " + side);
				transaction.commit();
			}
			check(helper, carpenter.getItem(STRING_SLOT).getCount() == (side.getAxis().isVertical() ? 1 : 2), "string in the grid on " + side);
			check(helper, carpenter.getItem(CarpenterRule.BOX_SLOT).is(Items.LEATHER) == side.getAxis().isVertical(), "box slot on " + side);
			carpenter.clearContent();
		}
		helper.succeed();
	}

	/**
	 * Saved four steps into a craft, the carpenter keeps its liquid, MJ and slots and ends in the seven
	 * steps left; a product waiting for its slot comes back too.
	 */
	@GameTest
	public void carpenterFieldsSurviveSaveAndLoad(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 3);
		carpenter.rule().tank().fill("minecraft:water", 600, true);
		carpenter.setItem(CarpenterRule.BOX_SLOT, new ItemStack(Items.LEATHER, 2));
		steps(helper, carpenter, 4);
		carpenter.mj().setStored(55.5F);
		CarpenterBlockEntity back = reloaded(helper, carpenter);
		check(helper, back.mj().stored() == 55.5F, "MJ " + back.mj().stored());
		checkUnits(helper, back, 600);
		check(helper, "minecraft:water".equals(back.rule().tank().fluid()), "fluid " + back.rule().tank().fluid());
		check(helper, back.rule().craftTime() == 7 && back.rule().totalTime() == 10, "steps " + back.rule().craftTime() + " of " + back.rule().totalTime());
		checkGrid(helper, back, 3);
		steps(helper, back, 6);
		check(helper, back.getItem(CarpenterRule.PRODUCT_SLOT).isEmpty(), "crafted six steps after the load");
		steps(helper, back, 1);
		checkSlot(helper, back, CarpenterRule.PRODUCT_SLOT, Items.GLASS, 2);
		checkUnits(helper, back, 350);

		back.setItem(CarpenterRule.PRODUCT_SLOT, new ItemStack(Items.GLASS, 64));
		steps(helper, back, BOX_CRAFT_STEPS);
		CarpenterBlockEntity waiting = reloaded(helper, back);
		check(helper, new CarpenterRule.Product("minecraft:glass", 2).equals(waiting.rule().pendingProduct()), "pending " + waiting.rule().pendingProduct());
		check(helper, waiting.rule().currentProduct() == null, "making " + waiting.rule().currentProduct());
		settle(helper, waiting);
		waiting.setItem(CarpenterRule.PRODUCT_SLOT, ItemStack.EMPTY);
		check(helper, poweredStep(helper, waiting) == 10.0F, "the product that waited was free");
		checkSlot(helper, waiting, CarpenterRule.PRODUCT_SLOT, Items.GLASS, 2);
		helper.succeed();
	}

	/** The menu reads back the liquid (a full tank included), its fluid, both step counts, no error, and shows the grid's product. */
	@GameTest
	public void carpenterMenuValuesAreReadBack(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 1);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		CarpenterMenu menu = CarpenterMenu.server(0, player.getInventory(), carpenter);
		check(helper, menu.tankFluid(0) == null && menu.liquid() == 0, "a new carpenter reads " + menu.tankFluid(0));
		for (int units : new int[] {300, CarpenterRule.TANK_CAPACITY}) {
			carpenter.rule().tank().setFluid("minecraft:lava");
			carpenter.rule().tank().setAmount(units);
			check(helper, menu.liquid() == units, "liquid " + units + " read as " + menu.liquid());
		}
		check(helper, menu.tankFluid(0) == Fluids.LAVA, "fluid " + menu.tankFluid(0));
		carpenter.rule().restore(299, 301, null, null);
		check(helper, menu.craftTime() == 299, "steps left " + menu.craftTime());
		check(helper, menu.totalTime() == 301, "steps " + menu.totalTime());
		check(helper, menu.error() == ForestryError.OK, "error " + menu.error());

		checkDisplay(helper, menu, Items.TINTED_GLASS, 1);
		carpenter.setItem(CarpenterRule.BOX_SLOT, new ItemStack(Items.LEATHER));
		menu.broadcastChanges();
		checkDisplay(helper, menu, Items.GLASS, 2);
		check(helper, menu.display().x == 105 && menu.display().y == 35, "the display's place");
		check(helper, CarpenterMenu.client(0, player.getInventory()).slots.size() == menu.slots.size(), "the client has other slots");
		helper.succeed();
	}

	/**
	 * A shift-click tops up the box and the grid, then opens the box slot, then the grid, never the
	 * product. The product goes whole to the player's slots, none of it into the display of the same item.
	 */
	@GameTest
	public void carpenterShiftClickLeavesTheDisplayAlone(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 1);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		CarpenterMenu menu = CarpenterMenu.server(0, player.getInventory(), carpenter);
		// the first hotbar slot comes after the eleven of the machine and the 27 of the inventory
		int hotbar = CarpenterRule.SLOTS + 27;
		player.getInventory().setItem(0, new ItemStack(Items.STRING, 64));
		menu.quickMoveStack(player, hotbar);
		checkSlot(helper, carpenter, STRING_SLOT, Items.STRING, 64);
		checkSlot(helper, carpenter, CarpenterRule.BOX_SLOT, Items.STRING, 1);
		player.getInventory().setItem(0, new ItemStack(Items.TINTED_GLASS, 3));
		carpenter.setItem(CarpenterRule.PRODUCT_SLOT, new ItemStack(Items.TINTED_GLASS, 5));
		menu.quickMoveStack(player, hotbar);
		checkSlot(helper, carpenter, 2, Items.TINTED_GLASS, 3);
		checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, Items.TINTED_GLASS, 5);

		carpenter.setItem(2, ItemStack.EMPTY);
		menu.broadcastChanges();
		checkDisplay(helper, menu, Items.TINTED_GLASS, 1);
		menu.quickMoveStack(player, CarpenterRule.PRODUCT_SLOT);
		check(helper, player.getInventory().countItem(Items.TINTED_GLASS) == 5, "got " + player.getInventory().countItem(Items.TINTED_GLASS));
		checkDisplay(helper, menu, Items.TINTED_GLASS, 1);
		menu.quickMoveStack(player, menu.display().index);
		check(helper, player.getInventory().countItem(Items.TINTED_GLASS) == 5, "took the display's item");
		check(helper, !menu.display().mayPickup(player) && !menu.display().mayPlace(new ItemStack(Items.STRING)), "the display is open");
		helper.succeed();
	}

	private static void checkDisplay(GameTestHelper helper, CarpenterMenu menu, Item item, int count) {
		ItemStack shown = menu.display().getItem();
		check(helper, shown.is(item) && shown.getCount() == count, "the display shows " + shown);
	}

	/** Places a carpenter with {@code count} of each item of the test recipes in its grid, ready to count MJ. */
	private static CarpenterBlockEntity carpenterWithGrid(GameTestHelper helper, int count) {
		helper.setBlock(MACHINE, ForestryWorkshop.CARPENTER);
		CarpenterBlockEntity carpenter = helper.getBlockEntity(MACHINE, CarpenterBlockEntity.class);
		settle(helper, carpenter);
		fillGrid(carpenter, count);
		return carpenter;
	}

	private static void fillGrid(CarpenterBlockEntity carpenter, int count) {
		carpenter.setItem(SHARD_SLOT, new ItemStack(Items.AMETHYST_SHARD, count));
		carpenter.setItem(STRING_SLOT, new ItemStack(Items.STRING, count));
		carpenter.setItem(LOWER_SHARD_SLOT, new ItemStack(Items.AMETHYST_SHARD, count));
	}

	private static void checkGrid(GameTestHelper helper, CarpenterBlockEntity carpenter, int count) {
		for (int slot : new int[] {SHARD_SLOT, STRING_SLOT, LOWER_SHARD_SLOT}) {
			check(helper, carpenter.getItem(slot).getCount() == count, "grid slot " + slot + " holds " + carpenter.getItem(slot));
		}
	}

	private static ChestBlockEntity chestWithSupplies(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.CHEST);
		ChestBlockEntity chest = helper.getBlockEntity(pos, ChestBlockEntity.class);
		chest.setItem(3, new ItemStack(Items.AMETHYST_SHARD, 5));
		chest.setItem(7, new ItemStack(Items.STRING, 5));
		return chest;
	}

	private static void checkSupplies(GameTestHelper helper, ChestBlockEntity chest, int shards, int strings) {
		check(helper, chest.countItem(Items.AMETHYST_SHARD) == shards && chest.countItem(Items.STRING) == strings,
				"the chest at " + chest.getBlockPos() + " has " + chest.countItem(Items.AMETHYST_SHARD) + " and " + chest.countItem(Items.STRING));
	}

	/** One wheat of the stash is mulch back in the stash after exactly 455 ticks in the dark, with 450 of water. */
	@GameTest
	public void wheatRotsToMulchInTheDark(GameTestHelper helper) {
		withMoistener(helper, 0, moistener -> checkRotting(helper, moistener, 455, 450));
	}

	/** At light 9, the slowest, the same takes 1805 ticks and 1800 of water. */
	@GameTest
	public void wheatRotsSlowestNearTheLightLimit(GameTestHelper helper) {
		withMoistener(helper, 9, moistener -> checkRotting(helper, moistener, 1805, 1800));
	}

	private static void checkRotting(GameTestHelper helper, MoistenerBlockEntity moistener, int ticks, int water) {
		moistener.setItem(STASH_SLOT, new ItemStack(Items.WHEAT));
		moistener.setItem(MoistenerRule.RESOURCE_SLOT, new ItemStack(Items.WHEAT_SEEDS));
		moistener.rule().tank().fill("minecraft:water", 3000, true);
		run(helper, moistener, ticks - 1);
		for (int slot = STASH_SLOT; slot < MoistenerRule.RESERVOIR_SLOT; slot++) {
			check(helper, moistener.getItem(slot).isEmpty(), "in the stash a tick early: " + moistener.getItem(slot));
		}
		run(helper, moistener, 1);
		checkSlot(helper, moistener, STASH_SLOT, ForestryRecipes.MULCH, 1);
		checkUnits(helper, moistener, 3000 - water);
		check(helper, moistener.countItem(Items.WHEAT) + moistener.countItem(ForestryRecipes.MOULDY_WHEAT) + moistener.countItem(ForestryRecipes.DECAYING_WHEAT) == 0,
				"wheat left");
	}

	/** At light 12 it only empties the water bucket and says it is too bright; at 11 it works. */
	@GameTest(maxTicks = 5 * LIGHT_TICKS)
	public void moistenerStopsInBrightLight(GameTestHelper helper) {
		withMoistener(helper, MoistenerRule.MAX_LIGHT + 1, moistener -> {
			moistener.setItem(STASH_SLOT, new ItemStack(Items.WHEAT));
			moistener.setItem(MoistenerRule.RESOURCE_SLOT, new ItemStack(Items.WHEAT_SEEDS));
			moistener.setItem(MoistenerRule.PRODUCT_SLOT, new ItemStack(Items.WATER_BUCKET));
			run(helper, moistener, 20);
			check(helper, moistener.error() == ForestryError.NOT_GLOOMY, "error " + moistener.error());
			checkSlot(helper, moistener, STASH_SLOT, Items.WHEAT, 1);
			checkSlot(helper, moistener, MoistenerRule.PRODUCT_SLOT, Items.BUCKET, 1);
			checkUnits(helper, moistener, 1000);
			light(helper, MoistenerRule.MAX_LIGHT);
			helper.runAfterDelay(LIGHT_TICKS, () -> {
				// the machine has been ticking with the game: count from here
				int water = moistener.rule().tank().amount();
				int burn = moistener.rule().burnTime();
				run(helper, moistener, 20);
				check(helper, moistener.error() == ForestryError.OK, "error " + moistener.error());
				check(helper, burn > 0 && moistener.rule().burnTime() == burn - 20, "time left " + moistener.rule().burnTime() + " after " + burn);
				checkUnits(helper, moistener, water - 20);
				helper.succeed();
			});
		}, false);
	}

	/**
	 * With no recipe for its resource the wheat waits in the working slot, no water goes and it says
	 * so; seeds put in by hand are looked up at once, and taking them out drops the work at once too.
	 */
	@GameTest
	public void moistenerReportsNoRecipe(GameTestHelper helper) {
		withMoistener(helper, 0, moistener -> {
			moistener.setItem(STASH_SLOT, new ItemStack(Items.WHEAT, 3));
			moistener.setItem(MoistenerRule.RESOURCE_SLOT, new ItemStack(Items.DIRT));
			moistener.rule().tank().fill("minecraft:water", 1000, true);
			run(helper, moistener, 30);
			check(helper, moistener.error() == ForestryError.NO_RECIPE, "error " + moistener.error());
			checkSlot(helper, moistener, MoistenerRule.WORKING_SLOT, Items.WHEAT, 1);
			checkUnits(helper, moistener, 1000);

			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			MoistenerMenu menu = MoistenerMenu.server(0, player.getInventory(), moistener);
			menu.setCarried(new ItemStack(Items.WHEAT_SEEDS));
			menu.clicked(MoistenerRule.RESOURCE_SLOT, 0, ContainerInput.PICKUP, player);
			checkSlot(helper, moistener, MoistenerRule.RESOURCE_SLOT, Items.WHEAT_SEEDS, 1);
			check(helper, moistener.rule().productionTime() == 5000, "time of the seeds " + moistener.rule().productionTime());
			run(helper, moistener, 1);
			check(helper, moistener.error() == ForestryError.OK, "error " + moistener.error());
			menu.setCarried(ItemStack.EMPTY);
			menu.clicked(MoistenerRule.RESOURCE_SLOT, 0, ContainerInput.PICKUP, player);
			check(helper, moistener.rule().productionTime() == 0 && moistener.error() == ForestryError.NO_RECIPE, "still at work without seeds");
		});
	}

	/** At speed 4 the first mycelium comes on tick 1268 and the second on tick 2535, 1250 of water each. */
	@GameTest
	public void seedsBecomeMycelium(GameTestHelper helper) {
		withMoistener(helper, 0, moistener -> {
			fillForMycelium(moistener);
			run(helper, moistener, 1267);
			check(helper, moistener.getItem(MoistenerRule.PRODUCT_SLOT).isEmpty(), "mycelium a tick early");
			checkSlot(helper, moistener, MoistenerRule.RESOURCE_SLOT, Items.WHEAT_SEEDS, 2);
			run(helper, moistener, 1);
			checkSlot(helper, moistener, MoistenerRule.PRODUCT_SLOT, Items.MYCELIUM, 1);
			checkSlot(helper, moistener, MoistenerRule.RESOURCE_SLOT, Items.WHEAT_SEEDS, 1);
			checkUnits(helper, moistener, 10000 - 1250);
			run(helper, moistener, 1266);
			checkSlot(helper, moistener, MoistenerRule.PRODUCT_SLOT, Items.MYCELIUM, 1);
			run(helper, moistener, 1);
			checkSlot(helper, moistener, MoistenerRule.PRODUCT_SLOT, Items.MYCELIUM, 2);
			check(helper, moistener.getItem(MoistenerRule.RESOURCE_SLOT).isEmpty(), "seeds left");
			checkUnits(helper, moistener, 10000 - 2500);
		});
	}

	/** Each working tick takes one unit of whatever liquid the tank holds and four of time; a dry tank stops it. */
	@GameTest
	public void moistenerUsesOneWaterPerTick(GameTestHelper helper) {
		withMoistener(helper, 0, moistener -> {
			fillForMycelium(moistener);
			moistener.rule().tank().setFluid("minecraft:lava");
			moistener.rule().tank().setAmount(30);
			while (moistener.rule().burnTime() == 0) {
				run(helper, moistener, 1);
			}
			checkUnits(helper, moistener, 30);
			for (int tick = 1; tick <= 30; tick++) {
				run(helper, moistener, 1);
				checkUnits(helper, moistener, 30 - tick);
				check(helper, moistener.rule().burnTime() == 300 - 4 * tick, "time left " + moistener.rule().burnTime() + " at tick " + tick);
				check(helper, moistener.rule().productionTime() == 5000 - 4 * tick, "product in " + moistener.rule().productionTime() + " at tick " + tick);
			}
			run(helper, moistener, 10);
			check(helper, moistener.rule().burnTime() == 180, "worked dry: " + moistener.rule().burnTime());
		});
	}

	/** It takes MJ like the others and keeps all of it while it works. */
	@GameTest
	public void moistenerNeverUsesEnergy(GameTestHelper helper) {
		withMoistener(helper, 0, moistener -> {
			fillForMycelium(moistener);
			MjReceiver receiver = BuildCraftEnergy.MJ.find(helper.getLevel(), moistener.getBlockPos(), null);
			check(helper, receiver != null && receiver.minReceived() == 5 && receiver.maxReceived() == 25, "the MJ receiver");
			check(helper, moistener.mj().capacity() == 500, "stores " + moistener.mj().capacity());
			settle(helper, moistener);
			for (int tick = 0; tick < 100; tick++) {
				check(helper, poweredStep(helper, moistener) == 0.0F, "used MJ on tick " + tick);
			}
			check(helper, moistener.rule().productionTime() < 5000, "did not work");
		});
	}

	/**
	 * Water containers go to the product slot from any face. The rest goes to the resource from above
	 * and below, and from the sides to the stash, tops up first and new stacks only while more than two
	 * slots are free. The product comes out first, then what is done rotting, never wheat.
	 */
	@GameTest
	public void moistenerSideAndTopAutomation(GameTestHelper helper) {
		MoistenerBlockEntity moistener = moistenerAt(helper);
		for (Direction side : Direction.values()) {
			moistener.clearContent();
			boolean vertical = side.getAxis().isVertical();
			Storage<ItemVariant> storage = itemsFrom(helper, moistener, side);
			insert(helper, storage, Items.WATER_BUCKET, 1, 1);
			checkSlot(helper, moistener, MoistenerRule.PRODUCT_SLOT, Items.WATER_BUCKET, 1);
			moistener.clearContent();

			insert(helper, storage, Items.WHEAT, 1, 1);
			checkSlot(helper, moistener, vertical ? MoistenerRule.RESOURCE_SLOT : MoistenerRule.RESERVOIR_SLOT - 1, Items.WHEAT, 1);
			check(helper, moistener.countItem(Items.WHEAT) == 1, "wheat twice on " + side);
			if (vertical) {
				insert(helper, storage, Items.COBBLESTONE, 1, 0);
			} else {
				for (int slot = 0; slot < 3; slot++) {
					moistener.setItem(slot, new ItemStack(Items.WHEAT, 64));
				}
				insert(helper, storage, Items.COBBLESTONE, 1, 0);
				insert(helper, storage, Items.WHEAT, 1, 1);
				checkSlot(helper, moistener, MoistenerRule.RESERVOIR_SLOT - 1, Items.WHEAT, 2);
			}

			moistener.clearContent();
			moistener.setItem(0, new ItemStack(Items.WHEAT, 4));
			moistener.setItem(1, new ItemStack(ForestryRecipes.MULCH, 4));
			moistener.setItem(MoistenerRule.RESERVOIR_SLOT, new ItemStack(ForestryRecipes.MULCH));
			moistener.setItem(MoistenerRule.WORKING_SLOT, new ItemStack(ForestryRecipes.MULCH));
			moistener.setItem(MoistenerRule.RESOURCE_SLOT, new ItemStack(Items.WHEAT_SEEDS));
			moistener.setItem(MoistenerRule.PRODUCT_SLOT, new ItemStack(Items.MYCELIUM));
			extract(helper, storage, ForestryRecipes.MULCH, 1, 0);
			extract(helper, storage, Items.MYCELIUM, 1, 1);
			extract(helper, storage, ForestryRecipes.MULCH, 64, 4);
			extract(helper, storage, Items.WHEAT, 1, 0);
			extract(helper, storage, Items.WHEAT_SEEDS, 1, 0);
		}
		moistener.clearContent();
		checkTakesAnyLiquid(helper, moistener);
		moistener.rule().tank().setAmount(0);
		moistener.setItem(MoistenerRule.PRODUCT_SLOT, new ItemStack(Items.LAVA_BUCKET));
		run(helper, moistener, 3);
		checkSlot(helper, moistener, MoistenerRule.PRODUCT_SLOT, Items.LAVA_BUCKET, 1);
		checkUnits(helper, moistener, 0);
		helper.succeed();
	}

	/**
	 * Saved after 1000 of the 1268 ticks of a mycelium, the moistener ends it in the 268 left; a
	 * product waiting for its slot and the light's warning come back too.
	 */
	@GameTest
	public void moistenerFieldsSurviveSaveAndLoad(GameTestHelper helper) {
		withMoistener(helper, 0, moistener -> {
			fillForMycelium(moistener);
			run(helper, moistener, 1000);
			moistener.mj().setStored(55.5F);
			MoistenerRule rule = moistener.rule();
			MoistenerBlockEntity back = reloaded(helper, moistener);
			check(helper, back.mj().stored() == 55.5F, "MJ " + back.mj().stored());
			checkUnits(helper, back, rule.tank().amount());
			check(helper, "minecraft:water".equals(back.rule().tank().fluid()), "fluid " + back.rule().tank().fluid());
			check(helper, rule.burnTime() > 0 && back.rule().burnTime() == rule.burnTime() && back.rule().totalTime() == rule.totalTime(),
					"wheat " + back.rule().burnTime() + " of " + back.rule().totalTime());
			check(helper, back.rule().productionTime() == rule.productionTime() && back.rule().timePerItem() == 5000,
					"product " + back.rule().productionTime() + " of " + back.rule().timePerItem());
			check(helper, back.error() == ForestryError.OK, "error " + back.error());
			run(helper, back, 267);
			check(helper, back.getItem(MoistenerRule.PRODUCT_SLOT).isEmpty(), "mycelium a tick early after the load");
			run(helper, back, 1);
			checkSlot(helper, back, MoistenerRule.PRODUCT_SLOT, Items.MYCELIUM, 1);

			rule.restore(0, 300, 5000, 5000, null, new MoistenerRule.Product("minecraft:mycelium", 2), MoistenerRule.Status.NOT_GLOOMY);
			MoistenerBlockEntity waiting = reloaded(helper, moistener);
			check(helper, waiting.error() == ForestryError.NOT_GLOOMY, "error " + waiting.error());
			run(helper, waiting, 1);
			checkSlot(helper, waiting, MoistenerRule.PRODUCT_SLOT, Items.MYCELIUM, 2);
		});
	}

	/** The menu reads back the liquid (a full tank included), its fluid, the four times and each warning. */
	@GameTest
	public void moistenerMenuValuesAreReadBack(GameTestHelper helper) {
		MoistenerBlockEntity moistener = moistenerAt(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		MoistenerMenu menu = MoistenerMenu.server(0, player.getInventory(), moistener);
		check(helper, menu.tankFluid(0) == null && menu.liquid() == 0, "a new moistener reads " + menu.tankFluid(0));
		for (int units : new int[] {300, MoistenerRule.TANK_CAPACITY}) {
			moistener.rule().tank().setFluid("minecraft:water");
			moistener.rule().tank().setAmount(units);
			check(helper, menu.liquid() == units, "liquid " + units + " read as " + menu.liquid());
		}
		check(helper, menu.tankFluid(0) == Fluids.WATER, "fluid " + menu.tankFluid(0));
		for (MoistenerRule.Status status : MoistenerRule.Status.values()) {
			moistener.rule().restore(599, 600, 19999, 20000, null, null, status);
			check(helper, menu.error() == ForestryError.of(status), "error " + menu.error() + " for " + status);
		}
		check(helper, menu.burnTime() == 599 && menu.totalTime() == 600, "wheat " + menu.burnTime() + " of " + menu.totalTime());
		check(helper, menu.productionTime() == 19999 && menu.timePerItem() == 20000, "product " + menu.productionTime() + " of " + menu.timePerItem());
		check(helper, MoistenerMenu.client(0, player.getInventory()).slots.size() == menu.slots.size(), "the client has other slots");
		helper.succeed();
	}

	/** A shift-click fills the stash and the reservoir, then the product slot and the resource, never the working slot. */
	@GameTest
	public void moistenerShiftClickSkipsTheWorkingSlot(GameTestHelper helper) {
		MoistenerBlockEntity moistener = moistenerAt(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		MoistenerMenu menu = MoistenerMenu.server(0, player.getInventory(), moistener);
		for (int slot = STASH_SLOT; slot < MoistenerRule.WORKING_SLOT; slot++) {
			moistener.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
		}
		moistener.setItem(3, new ItemStack(Items.COBBLESTONE, 60));
		moistener.setItem(MoistenerRule.WORKING_SLOT, new ItemStack(Items.COBBLESTONE));
		moistener.setItem(MoistenerRule.PRODUCT_SLOT, new ItemStack(Items.COBBLESTONE));
		player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 10));
		menu.quickMoveStack(player, MOISTENER_HOTBAR);
		checkSlot(helper, moistener, 3, Items.COBBLESTONE, 64);
		checkSlot(helper, moistener, MoistenerRule.WORKING_SLOT, Items.COBBLESTONE, 1);
		checkSlot(helper, moistener, MoistenerRule.PRODUCT_SLOT, Items.COBBLESTONE, 7);
		check(helper, moistener.getItem(MoistenerRule.RESOURCE_SLOT).isEmpty(), "items skipped the product slot");
		check(helper, player.getInventory().getItem(0).isEmpty(), "items stayed in the hand");

		check(helper, menu.quickMoveStack(player, MoistenerRule.WORKING_SLOT).isEmpty(), "the working slot gave its item");
		check(helper, !menu.getSlot(MoistenerRule.WORKING_SLOT).mayPlace(new ItemStack(Items.WHEAT)), "the working slot takes items");
		checkSlot(helper, moistener, MoistenerRule.WORKING_SLOT, Items.COBBLESTONE, 1);
		helper.succeed();
	}

	/** A water bucket put by hand in the product slot goes into the tank and leaves the empty bucket there. */
	@GameTest
	public void moistenerTakesAWaterBucketByHand(GameTestHelper helper) {
		MoistenerBlockEntity moistener = moistenerAt(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		MoistenerMenu menu = MoistenerMenu.server(0, player.getInventory(), moistener);
		menu.setCarried(new ItemStack(Items.WATER_BUCKET));
		menu.clicked(MoistenerRule.PRODUCT_SLOT, 0, ContainerInput.PICKUP, player);
		check(helper, menu.getCarried().isEmpty(), "the bucket stayed in the hand");
		helper.succeedWhen(() -> {
			checkSlot(helper, moistener, MoistenerRule.PRODUCT_SLOT, Items.BUCKET, 1);
			check(helper, menu.liquid() == 1000, "the tank holds " + menu.liquid());
		});
	}

	/** A shift-click tops up the same item in the resource slot before it uses an empty stash slot. */
	@GameTest
	public void moistenerShiftClickTopsUpTheResourceFirst(GameTestHelper helper) {
		MoistenerBlockEntity moistener = moistenerAt(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		MoistenerMenu menu = MoistenerMenu.server(0, player.getInventory(), moistener);
		moistener.setItem(MoistenerRule.RESOURCE_SLOT, new ItemStack(Items.COBBLESTONE, 60));
		player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 10));
		menu.quickMoveStack(player, MOISTENER_HOTBAR);
		checkSlot(helper, moistener, MoistenerRule.RESOURCE_SLOT, Items.COBBLESTONE, 64);
		checkSlot(helper, moistener, STASH_SLOT, Items.COBBLESTONE, 6);
		helper.succeed();
	}

	/** With every slot full of another item a shift-click moves nothing and says so. */
	@GameTest
	public void shiftClickWithNoRoomMovesNothing(GameTestHelper helper) {
		MoistenerBlockEntity moistener = moistenerAt(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		MoistenerMenu menu = MoistenerMenu.server(0, player.getInventory(), moistener);
		for (int slot = 0; slot < MoistenerRule.SLOTS; slot++) {
			if (slot != MoistenerRule.WORKING_SLOT) {
				moistener.setItem(slot, new ItemStack(Items.COBBLESTONE));
			}
		}
		player.getInventory().setItem(0, new ItemStack(Items.WHEAT, 10));
		check(helper, menu.quickMoveStack(player, MOISTENER_HOTBAR).isEmpty(), "said it moved something");
		check(helper, player.getInventory().getItem(0).is(Items.WHEAT) && player.getInventory().getItem(0).getCount() == 10, "the stack changed");
		check(helper, moistener.countItem(Items.WHEAT) == 0, "wheat went in");
		helper.succeed();
	}

	/** Two logs, one over the other, of the same wood or of two, anywhere in the grid: 2 sticks for 250 of water in eleven steps. */
	@GameTest
	public void carpenterMakesImpregnatedSticksFromAnyLog(GameTestHelper helper) {
		Item[][] pairs = {{Items.OAK_LOG, Items.OAK_LOG}, {Items.BIRCH_LOG, Items.BIRCH_LOG}, {Items.OAK_LOG, Items.BIRCH_LOG}};
		for (int column = 0; column < pairs.length; column++) {
			CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 0);
			carpenter.clearContent();
			carpenter.rule().tank().setAmount(0);
			carpenter.rule().tank().fill("minecraft:water", 250, true);
			carpenter.setItem(column, new ItemStack(pairs[column][0], 2));
			carpenter.setItem(column + 3, new ItemStack(pairs[column][1], 2));
			steps(helper, carpenter, 10);
			check(helper, carpenter.getItem(CarpenterRule.PRODUCT_SLOT).isEmpty(), "sticks a step early");
			steps(helper, carpenter, 1);
			checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, ForestryRecipes.IMPREGNATED_STICK, 2);
			checkUnits(helper, carpenter, 0);
			checkSlot(helper, carpenter, column, pairs[column][0], 1);
			checkSlot(helper, carpenter, column + 3, pairs[column][1], 1);
		}
		helper.succeed();
	}

	/** A log makes 4 pulp and two pulp, one over the other, 1 paper: six steps and 250 of water each. */
	@GameTest
	public void carpenterMakesPaperFromWoodPulp(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 0);
		carpenter.rule().tank().fill("minecraft:water", 500, true);
		carpenter.setItem(4, new ItemStack(Items.SPRUCE_LOG, 2));
		steps(helper, carpenter, 6);
		checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, ForestryRecipes.WOOD_PULP, 4);
		checkUnits(helper, carpenter, 250);
		carpenter.clearContent();
		carpenter.setItem(4, new ItemStack(ForestryRecipes.WOOD_PULP, 2));
		carpenter.setItem(7, new ItemStack(ForestryRecipes.WOOD_PULP, 2));
		steps(helper, carpenter, 5);
		check(helper, carpenter.getItem(CarpenterRule.PRODUCT_SLOT).isEmpty(), "paper a step early");
		steps(helper, carpenter, 1);
		checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, Items.PAPER, 1);
		checkUnits(helper, carpenter, 0);
		helper.succeed();
	}

	/** Four diamonds in the corners and a sturdy machine: nothing with 4999 of water; with 5000, 76 steps. */
	@GameTest
	public void carpenterHardensAMachineWithFiveBuckets(GameTestHelper helper) {
		CarpenterBlockEntity carpenter = carpenterWithGrid(helper, 0);
		for (int corner : new int[] {0, 2, 6, 8}) {
			carpenter.setItem(corner, new ItemStack(Items.DIAMOND));
		}
		carpenter.setItem(4, new ItemStack(ForestryItems.STURDY_MACHINE));
		carpenter.rule().tank().fill("minecraft:water", 4999, true);
		carpenter.rule().armOneCraft();
		checkIdle(helper, carpenter);
		carpenter.rule().tank().fill("minecraft:water", 1, true);
		steps(helper, carpenter, 75);
		check(helper, carpenter.getItem(CarpenterRule.PRODUCT_SLOT).isEmpty(), "hardened a step early");
		steps(helper, carpenter, 1);
		checkSlot(helper, carpenter, CarpenterRule.PRODUCT_SLOT, ForestryRecipes.HARDENED_MACHINE, 1);
		checkUnits(helper, carpenter, 0);
		check(helper, carpenter.countItem(Items.DIAMOND) == 0 && carpenter.countItem(ForestryItems.STURDY_MACHINE) == 0, "parts left");
		helper.succeed();
	}

	/** Cobblestone takes four times the 5000 of seeds: at speed 4, with the stops to change the wheat, mossy after some 5000 ticks. */
	@GameTest
	public void moistenerMossesCobblestone(GameTestHelper helper) {
		withMoistener(helper, 0, moistener -> {
			fillForMycelium(moistener);
			moistener.setItem(MoistenerRule.RESOURCE_SLOT, new ItemStack(Items.COBBLESTONE));
			run(helper, moistener, 4999);
			check(helper, moistener.getItem(MoistenerRule.PRODUCT_SLOT).isEmpty(), "mossy before 5000 ticks");
			int ticks = 4999;
			while (moistener.getItem(MoistenerRule.PRODUCT_SLOT).isEmpty() && ticks < 5200) {
				run(helper, moistener, 1);
				ticks++;
			}
			checkSlot(helper, moistener, MoistenerRule.PRODUCT_SLOT, Items.MOSSY_COBBLESTONE, 1);
			check(helper, moistener.getItem(MoistenerRule.RESOURCE_SLOT).isEmpty(), "the cobblestone stayed");
			checkUnits(helper, moistener, 10000 - 5000);
		});
	}

	/** Broken, each machine spills every slot: the count of a slot is its number plus one. */
	@GameTest
	public void workshopMachinesDropTheirContents(GameTestHelper helper) {
		Item[] fillers = {Items.COBBLESTONE, Items.DIRT, Items.SAND};
		Block[] machines = {ForestryWorkshop.CARPENTER, ForestryWorkshop.MOISTENER, ForestryWorkshop.CENTRIFUGE};
		for (int machine = 0; machine < machines.length; machine++) {
			helper.setBlock(MACHINE, machines[machine]);
			FactoryMachineBlockEntity placed = helper.getBlockEntity(MACHINE, FactoryMachineBlockEntity.class);
			int total = 0;
			for (int slot = 0; slot < placed.getContainerSize(); slot++) {
				placed.setItem(slot, new ItemStack(fillers[machine], slot + 1));
				total += slot + 1;
			}
			helper.destroyBlock(MACHINE);
			Item filler = fillers[machine];
			int dropped = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(filler))
					.mapToInt(ItemStack::getCount).sum();
			check(helper, dropped == total, "dropped " + dropped + " of " + total + " from " + machines[machine]);
		}
		helper.succeed();
	}

	/** Any pickaxe is the tool, a shovel and the hand are not; the block drops one of itself, at the hardness of 1.2.5. */
	@GameTest
	public void workshopMachinesNeedAPickaxe(GameTestHelper helper) {
		for (Block machine : List.of(ForestryWorkshop.CARPENTER, ForestryWorkshop.MOISTENER, ForestryWorkshop.CENTRIFUGE)) {
			helper.setBlock(MACHINE, machine);
			FactoryMachineBlockEntity placed = helper.getBlockEntity(MACHINE, FactoryMachineBlockEntity.class);
			BlockState state = placed.getBlockState();
			check(helper, state.requiresCorrectToolForDrops(), "any tool will do for " + machine);
			check(helper, new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), "a wooden pickaxe is not the tool for " + machine);
			check(helper, !new ItemStack(Items.DIAMOND_SHOVEL).isCorrectToolForDrops(state), "a shovel is the tool for " + machine);
			check(helper, state.getDestroySpeed(helper.getLevel(), placed.getBlockPos()) == 1.5F, "hardness of " + machine);
			List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), placed.getBlockPos(), placed, null, new ItemStack(Items.WOODEN_PICKAXE));
			check(helper, drops.size() == 1 && drops.getFirst().is(machine.asItem()) && drops.getFirst().getCount() == 1, "drops " + drops);
		}
		helper.succeed();
	}

	private static void insert(GameTestHelper helper, Storage<ItemVariant> storage, Item item, int count, int expected) {
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = storage.insert(ItemVariant.of(item), count, transaction);
			check(helper, moved == expected, "took " + moved + " of " + item);
			transaction.commit();
		}
	}

	private static void extract(GameTestHelper helper, Storage<ItemVariant> storage, Item item, int count, int expected) {
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = storage.extract(ItemVariant.of(item), count, transaction);
			check(helper, moved == expected, "gave " + moved + " of " + item);
			transaction.commit();
		}
	}

	private static MoistenerBlockEntity moistenerAt(GameTestHelper helper) {
		helper.setBlock(MACHINE, ForestryWorkshop.MOISTENER);
		return helper.getBlockEntity(MACHINE, MoistenerBlockEntity.class);
	}

	/** A stack of wheat, two seeds and a full tank of water. */
	private static void fillForMycelium(MoistenerBlockEntity moistener) {
		moistener.setItem(STASH_SLOT, new ItemStack(Items.WHEAT, 64));
		moistener.setItem(MoistenerRule.RESOURCE_SLOT, new ItemStack(Items.WHEAT_SEEDS, 2));
		moistener.rule().tank().setAmount(0);
		moistener.rule().tank().fill("minecraft:water", MoistenerRule.TANK_CAPACITY, true);
	}

	/** Runs the checks on an empty moistener once the light above it is {@code light}, and ends the test. */
	private static void withMoistener(GameTestHelper helper, int light, Consumer<MoistenerBlockEntity> checks) {
		withMoistener(helper, light, checks, true);
	}

	private static void withMoistener(GameTestHelper helper, int light, Consumer<MoistenerBlockEntity> checks, boolean succeeds) {
		MoistenerBlockEntity moistener = moistenerAt(helper);
		// a closed box around the machine and the block above it
		helper.setBlock(MACHINE.below(), Blocks.STONE);
		helper.setBlock(MACHINE.above(2), Blocks.STONE);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(MACHINE.relative(side), Blocks.STONE);
			helper.setBlock(MACHINE.above().relative(side), Blocks.STONE);
		}
		light(helper, light);
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			int measured = helper.getLevel().getMaxLocalRawBrightness(moistener.getBlockPos().above());
			check(helper, measured == light, "light " + measured + " instead of " + light);
			checks.accept(moistener);
			if (succeeds) {
				helper.succeed();
			}
		});
	}

	/** Sets the light of the block above the machine. */
	private static void light(GameTestHelper helper, int light) {
		helper.setBlock(MACHINE.above(), light == 0 ? Blocks.AIR.defaultBlockState() : Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, light));
	}

	/**
	 * Five steps of 12 MJ split a shard: the sure product always comes, the other only when the draw is
	 * below its chance. The last product drawn goes out first, to the first free output.
	 */
	@GameTest
	public void centrifugeSplitsByChance(GameTestHelper helper) {
		CentrifugeBlockEntity centrifuge = centrifugeWithShards(helper, 2);
		MjReceiver receiver = BuildCraftEnergy.MJ.find(helper.getLevel(), centrifuge.getBlockPos(), null);
		check(helper, receiver != null && receiver.minReceived() == 1 && receiver.maxReceived() == 48, "the MJ receiver");
		check(helper, centrifuge.mj().capacity() == 100, "stores " + centrifuge.mj().capacity());
		check(helper, FluidStorage.SIDED.find(helper.getLevel(), centrifuge.getBlockPos(), Direction.UP) == null, "has a tank");
		for (int step = 1; step <= SPLIT_STEPS; step++) {
			checkOutputsEmpty(helper, centrifuge);
			if (step == SPLIT_STEPS) {
				nextDrawIsBelow(helper, false);
			}
			check(helper, poweredStep(helper, centrifuge) == 12.0F, "step " + step + " did not use 12 MJ");
		}
		checkSlot(helper, centrifuge, CentrifugeRule.INPUT_SLOT, Items.AMETHYST_SHARD, 1);
		checkSlot(helper, centrifuge, CentrifugeRule.FIRST_OUTPUT_SLOT, Items.FLINT, 2);
		check(helper, centrifuge.countItem(Items.STRING) == 0, "string above its chance");

		centrifuge.setItem(CentrifugeRule.FIRST_OUTPUT_SLOT, ItemStack.EMPTY);
		steps(helper, centrifuge, SPLIT_STEPS - 1);
		nextDrawIsBelow(helper, true);
		steps(helper, centrifuge, 1);
		checkSlot(helper, centrifuge, CentrifugeRule.FIRST_OUTPUT_SLOT, Items.STRING, 1);
		checkSlot(helper, centrifuge, CentrifugeRule.FIRST_OUTPUT_SLOT + 1, Items.FLINT, 2);
		check(helper, centrifuge.getItem(CentrifugeRule.INPUT_SLOT).isEmpty(), "shards left");
		checkIdle(helper, centrifuge);
		helper.succeed();
	}

	/** Reseeds the level's random so that its next draw of a hundred is below the string's chance, or is not. */
	private static void nextDrawIsBelow(GameTestHelper helper, boolean below) {
		RandomSource random = helper.getLevel().getRandom();
		long seed = 0;
		do {
			seed++;
			random.setSeed(seed);
		} while (random.nextInt(100) < STRING_CHANCE != below);
		random.setSeed(seed);
	}

	/** With every output taken the products wait, no MJ is used and no other shard goes; with room they go out in a free step. */
	@GameTest
	public void centrifugeWaitsWhileOutputsAreFull(GameTestHelper helper) {
		CentrifugeBlockEntity centrifuge = centrifugeWithShards(helper, 3);
		for (int slot = CentrifugeRule.FIRST_OUTPUT_SLOT; slot < CentrifugeRule.SLOTS; slot++) {
			centrifuge.setItem(slot, new ItemStack(Items.COBBLESTONE));
		}
		steps(helper, centrifuge, SPLIT_STEPS - 1);
		nextDrawIsBelow(helper, false);
		steps(helper, centrifuge, 1);
		checkIdle(helper, centrifuge);
		checkSlot(helper, centrifuge, CentrifugeRule.INPUT_SLOT, Items.AMETHYST_SHARD, 2);
		check(helper, centrifuge.rule().pendingProducts().equals(List.of(new CentrifugeRule.Product("minecraft:flint", 2))),
				"pending " + centrifuge.rule().pendingProducts());
		centrifuge.setItem(4, new ItemStack(Items.FLINT, 62));
		check(helper, poweredStep(helper, centrifuge) == 0.0F, "delivering used MJ");
		checkSlot(helper, centrifuge, 4, Items.FLINT, 64);
		check(helper, poweredStep(helper, centrifuge) == 12.0F, "did not go on");
		helper.succeed();
	}

	/** A hopper above feeds dirt, which no recipe takes and which stays; every face takes any item and gives only the outputs. */
	@GameTest(maxTicks = 3 * HOPPER_TICKS)
	public void centrifugeTakesAnyItemFromAHopper(GameTestHelper helper) {
		CentrifugeBlockEntity centrifuge = centrifugeWithShards(helper, 0);
		helper.setBlock(MACHINE.above(), Blocks.HOPPER);
		helper.getBlockEntity(MACHINE.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.DIRT));
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			checkSlot(helper, centrifuge, CentrifugeRule.INPUT_SLOT, Items.DIRT, 1);
			checkIdle(helper, centrifuge);
			checkSlot(helper, centrifuge, CentrifugeRule.INPUT_SLOT, Items.DIRT, 1);
			for (Direction side : Direction.values()) {
				centrifuge.clearContent();
				Storage<ItemVariant> storage = itemsFrom(helper, centrifuge, side);
				insert(helper, storage, Items.COBBLESTONE, 64, 64);
				insert(helper, storage, Items.DIRT, 1, 0);
				extract(helper, storage, Items.COBBLESTONE, 1, 0);
				centrifuge.setItem(CentrifugeRule.SLOTS - 1, new ItemStack(Items.FLINT, 3));
				extract(helper, storage, Items.FLINT, 3, 3);
			}
			helper.succeed();
		});
	}

	/** Saved three steps into a shard, the centrifuge ends it in the two left; products waiting for room come back in their order. */
	@GameTest
	public void centrifugeFieldsSurviveSaveAndLoad(GameTestHelper helper) {
		CentrifugeBlockEntity centrifuge = centrifugeWithShards(helper, 2);
		steps(helper, centrifuge, 3);
		centrifuge.mj().setStored(0.0F);
		CentrifugeBlockEntity back = reloaded(helper, centrifuge);
		check(helper, back.rule().productionTime() == 2 && back.rule().timePerItem() == SPLIT_STEPS,
				"steps " + back.rule().productionTime() + " of " + back.rule().timePerItem());
		checkSlot(helper, back, CentrifugeRule.INPUT_SLOT, Items.AMETHYST_SHARD, 2);
		settle(helper, back);
		steps(helper, back, 1);
		checkOutputsEmpty(helper, back);
		steps(helper, back, 1);
		check(helper, back.countItem(Items.FLINT) == 2, "flint " + back.countItem(Items.FLINT));
		checkSlot(helper, back, CentrifugeRule.INPUT_SLOT, Items.AMETHYST_SHARD, 1);

		List<CentrifugeRule.Product> products = List.of(new CentrifugeRule.Product("minecraft:flint", 2), new CentrifugeRule.Product("minecraft:string", 1));
		centrifuge.rule().restore(4, SPLIT_STEPS, products);
		centrifuge.mj().setStored(55.5F);
		CentrifugeBlockEntity waiting = reloaded(helper, centrifuge);
		check(helper, waiting.mj().stored() == 55.5F, "MJ " + waiting.mj().stored());
		check(helper, waiting.rule().pendingProducts().equals(products), "pending " + waiting.rule().pendingProducts());
		steps(helper, waiting, 2);
		checkSlot(helper, waiting, CentrifugeRule.FIRST_OUTPUT_SLOT, Items.STRING, 1);
		checkSlot(helper, waiting, CentrifugeRule.FIRST_OUTPUT_SLOT + 1, Items.FLINT, 2);
		helper.succeed();
	}

	/** The menu reads back both step counts and no error; by hand only the input takes items. */
	@GameTest
	public void centrifugeMenuValuesAreReadBack(GameTestHelper helper) {
		CentrifugeBlockEntity centrifuge = centrifugeWithShards(helper, 0);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		CentrifugeMenu menu = CentrifugeMenu.server(0, player.getInventory(), centrifuge);
		check(helper, menu.productionTime() == 0 && menu.timePerItem() == 0, "a new centrifuge reads " + menu.productionTime());
		centrifuge.rule().restore(299, 301, List.of());
		check(helper, menu.productionTime() == 299, "steps left " + menu.productionTime());
		check(helper, menu.timePerItem() == 301, "steps " + menu.timePerItem());
		check(helper, menu.error() == ForestryError.OK, "error " + menu.error());
		for (int slot = 0; slot < CentrifugeRule.SLOTS; slot++) {
			check(helper, menu.getSlot(slot).mayPlace(new ItemStack(Items.DIRT)) == (slot == CentrifugeRule.INPUT_SLOT), "by hand into slot " + slot);
		}
		check(helper, CentrifugeMenu.client(0, player.getInventory()).slots.size() == menu.slots.size(), "the client has other slots");
		helper.succeed();
	}

	/** Places a centrifuge with that many shards, its recipe looked up, ready to count MJ. */
	private static CentrifugeBlockEntity centrifugeWithShards(GameTestHelper helper, int count) {
		helper.setBlock(MACHINE, ForestryWorkshop.CENTRIFUGE);
		CentrifugeBlockEntity centrifuge = helper.getBlockEntity(MACHINE, CentrifugeBlockEntity.class);
		centrifuge.setItem(CentrifugeRule.INPUT_SLOT, new ItemStack(Items.AMETHYST_SHARD, count));
		settle(helper, centrifuge);
		return centrifuge;
	}

	private static void checkOutputsEmpty(GameTestHelper helper, CentrifugeBlockEntity centrifuge) {
		for (int slot = CentrifugeRule.FIRST_OUTPUT_SLOT; slot < CentrifugeRule.SLOTS; slot++) {
			check(helper, centrifuge.getItem(slot).isEmpty(), "output " + slot + " holds " + centrifuge.getItem(slot));
		}
	}

	/** Full MJ for a while, and none of it used. */
	private static void checkIdle(GameTestHelper helper, FactoryMachineBlockEntity machine) {
		for (int step = 0; step < 15; step++) {
			check(helper, poweredStep(helper, machine) == 0.0F, "used MJ with nothing to do");
		}
	}

	/** From every face: lava and then water go into the empty tank, but not water over lava; nothing comes out. Leaves the tank full of lava. */
	private static void checkTakesAnyLiquid(GameTestHelper helper, FactoryMachineBlockEntity machine) {
		long unit = FactoryMachineBlockEntity.DROPLETS_PER_UNIT;
		for (Direction side : Direction.values()) {
			Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), machine.getBlockPos(), side);
			check(helper, storage != null && !storage.supportsExtraction(), "storage on " + side);
			for (Fluid fluid : new Fluid[] {Fluids.WATER, Fluids.LAVA}) {
				Objects.requireNonNull(machine.resourceTank()).setAmount(0);
				try (Transaction transaction = Transaction.openOuter()) {
					FluidVariant liquid = FluidVariant.of(fluid);
					FluidVariant other = FluidVariant.of(fluid == Fluids.WATER ? Fluids.LAVA : Fluids.WATER);
					check(helper, storage.insert(liquid, 1000 * unit, transaction) == 1000 * unit, "refused " + fluid + " on " + side);
					check(helper, storage.insert(other, 1000 * unit, transaction) == 0, "mixed liquids on " + side);
					check(helper, storage.insert(liquid, 20000 * unit, transaction) == 9000 * unit, "capacity on " + side);
					check(helper, storage.extract(liquid, unit, transaction) == 0, "drained on " + side);
					transaction.commit();
				}
			}
		}
	}

	private static Storage<ItemVariant> itemsFrom(GameTestHelper helper, FactoryMachineBlockEntity machine, Direction side) {
		return Objects.requireNonNull(ItemStorage.SIDED.find(helper.getLevel(), machine.getBlockPos(), side));
	}

	/** Runs the machine's own ticker {@code ticks} times at once. */
	private static void run(GameTestHelper helper, FactoryMachineBlockEntity machine, int ticks) {
		ServerLevel level = helper.getLevel();
		BlockState state = machine.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(level, machine.getType());
		for (int tick = 0; tick < ticks; tick++) {
			Objects.requireNonNull(ticker).tick(level, machine.getBlockPos(), state, machine);
		}
	}

	/** One tick takes the loss of the MJ store that is due now, so the next ones of this game tick lose none. */
	private static void settle(GameTestHelper helper, FactoryMachineBlockEntity machine) {
		run(helper, machine, 1);
	}

	/** One tick with a full MJ store; the MJ it used. */
	private static float poweredStep(GameTestHelper helper, FactoryMachineBlockEntity machine) {
		machine.mj().setStored(machine.mj().capacity());
		run(helper, machine, 1);
		return machine.mj().capacity() - machine.mj().stored();
	}

	/** That many ticks, each with a full MJ store. */
	private static void steps(GameTestHelper helper, FactoryMachineBlockEntity machine, int count) {
		for (int step = 0; step < count; step++) {
			poweredStep(helper, machine);
		}
	}

	private static void checkUnits(GameTestHelper helper, FactoryMachineBlockEntity machine, int units) {
		int amount = Objects.requireNonNull(machine.resourceTank()).amount();
		check(helper, amount == units, "tank " + amount + " instead of " + units);
	}

	/** A new block entity with what {@code machine} saves. */
	private static <T extends FactoryMachineBlockEntity> T reloaded(GameTestHelper helper, T machine) {
		CompoundTag tag = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(machine.getBlockPos(), machine.getBlockState(), tag, helper.getLevel().registryAccess());
		check(helper, loaded != null && loaded.getClass() == machine.getClass(), "loaded " + loaded);
		loaded.setLevel(helper.getLevel());
		@SuppressWarnings("unchecked")
		T same = (T) loaded;
		return same;
	}

	private static void checkSlot(GameTestHelper helper, FactoryMachineBlockEntity machine, int slot, Item item, int count) {
		ItemStack stack = machine.getItem(slot);
		check(helper, stack.is(item) && stack.getCount() == count, "slot " + slot + " holds " + stack);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
