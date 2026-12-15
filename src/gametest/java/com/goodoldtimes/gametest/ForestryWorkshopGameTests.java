package com.goodoldtimes.gametest;

import java.util.Objects;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.forestry.BottlerBlockEntity;
import com.goodoldtimes.forestry.CarpenterBlockEntity;
import com.goodoldtimes.forestry.CarpenterMenu;
import com.goodoldtimes.forestry.FactoryMachineBlockEntity;
import com.goodoldtimes.forestry.ForestryBottling;
import com.goodoldtimes.forestry.ForestryError;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.factory.BottlerRule;
import com.goodoldtimes.forestry.factory.CarpenterRule;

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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * In-world checks of Forestry's carpenter, moistener and centrifuge. {@link #run} ticks a machine as
 * often as asked within one game tick. The test pack has two carpenter recipes of one pattern (two
 * amethyst shards in a column, string beside the upper one): with leather in the box and 250 of
 * water, 2 glass in 10 steps; else 1 tinted glass in 5 steps.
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
