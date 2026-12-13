package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.groundCount;
import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.insert;
import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.pipe;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.buildcraft.AutoWorkbenchBlockEntity;
import com.goodoldtimes.buildcraft.AutoWorkbenchMenu;
import com.goodoldtimes.buildcraft.BuildCraftFactoryMachines;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.TravelingItem;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** In-world checks of the automatic crafting table, the tank, the pump and the refinery of BuildCraft Factory. */
public class BuildCraftFactoryMachineGameTests {
	/** One oak log in the grid: the result slot shows 4 oak planks, and taking them empties the log's slot. */
	@GameTest
	public void autoWorkbenchCraftsByHand(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftFactoryMachines.AUTO_WORKBENCH);
		AutoWorkbenchBlockEntity table = table(helper, pos);
		table.grid().setItem(4, new ItemStack(Items.OAK_LOG));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		AutoWorkbenchMenu menu = AutoWorkbenchMenu.server(1, player.getInventory(), table);
		ItemStack shown = menu.getSlot(AutoWorkbenchMenu.RESULT_SLOT).getItem();
		check(helper, shown.is(Items.OAK_PLANKS) && shown.getCount() == 4, "the result shows " + shown);
		menu.clicked(AutoWorkbenchMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
		ItemStack carried = menu.getCarried();
		check(helper, carried.is(Items.OAK_PLANKS) && carried.getCount() == 4, "the player took " + carried);
		check(helper, table.grid().getItem(4).isEmpty(), "the grid slot still holds " + table.grid().getItem(4));
		check(helper, menu.getSlot(AutoWorkbenchMenu.RESULT_SLOT).getItem().isEmpty(),
				"the result still shows " + menu.getSlot(AutoWorkbenchMenu.RESULT_SLOT).getItem());
		helper.succeed();
	}

	/**
	 * Two logs in one slot and a wooden pipe beside: a pull gives 4 planks into the pipe and leaves
	 * one log; the next pull gives nothing, as the last log keeps the pattern.
	 */
	@GameTest(maxTicks = 40)
	public void autoWorkbenchKeepsThePatternForAPipe(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 3);
		BlockPos wood = pos.east();
		helper.setBlock(pos, BuildCraftFactoryMachines.AUTO_WORKBENCH);
		table(helper, pos).grid().setItem(0, new ItemStack(Items.OAK_LOG, 2));
		helper.setBlock(wood, BuildCraftTransport.block(PipeKind.WOODEN_TRANSPORT_PIPE));
		helper.runAfterDelay(2, () -> pull(helper, wood));
		helper.runAfterDelay(5, () -> {
			check(helper, carried(helper, wood, Items.OAK_PLANKS) == 4, "the first pull gave " + carried(helper, wood, Items.OAK_PLANKS));
			ItemStack left = table(helper, pos).grid().getItem(0);
			check(helper, left.is(Items.OAK_LOG) && left.getCount() == 1, "the slot holds " + left);
			pull(helper, wood);
		});
		helper.runAfterDelay(8, () -> {
			check(helper, carried(helper, wood, Items.OAK_PLANKS) == 4, "after the second pull the pipe holds "
					+ carried(helper, wood, Items.OAK_PLANKS));
			ItemStack left = table(helper, pos).grid().getItem(0);
			check(helper, left.is(Items.OAK_LOG) && left.getCount() == 1, "the slot holds " + left);
			helper.succeed();
		});
	}

	/**
	 * One log in the grid and 3 logs in a chest beside the table (not beside the pipe): three pulls
	 * give 12 planks, the grid keeps its log and the chest is emptied.
	 */
	@GameTest(maxTicks = 40)
	public void autoWorkbenchPullsFromAChestBeside(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 3);
		BlockPos wood = pos.east();
		BlockPos chest = pos.north();
		helper.setBlock(pos, BuildCraftFactoryMachines.AUTO_WORKBENCH);
		table(helper, pos).grid().setItem(0, new ItemStack(Items.OAK_LOG));
		helper.setBlock(chest, Blocks.CHEST);
		BuildCraftItemPipeGameTests.chest(helper, chest).setItem(0, new ItemStack(Items.OAK_LOG, 3));
		helper.setBlock(wood, BuildCraftTransport.block(PipeKind.WOODEN_TRANSPORT_PIPE));
		helper.runAfterDelay(2, () -> pull(helper, wood));
		helper.runAfterDelay(3, () -> pull(helper, wood));
		helper.runAfterDelay(4, () -> pull(helper, wood));
		helper.runAfterDelay(8, () -> {
			check(helper, carried(helper, wood, Items.OAK_PLANKS) == 12, "three pulls gave " + carried(helper, wood, Items.OAK_PLANKS));
			ItemStack left = table(helper, pos).grid().getItem(0);
			check(helper, left.is(Items.OAK_LOG) && left.getCount() == 1, "the slot holds " + left);
			Container beside = BuildCraftItemPipeGameTests.chest(helper, chest);
			check(helper, beside.countItem(Items.OAK_LOG) == 0, "the chest still holds " + beside.countItem(Items.OAK_LOG) + " logs");
			helper.succeed();
		});
	}

	/**
	 * Five logs and a stone block sent by a pipe (fed from a chest side) into a table whose grid
	 * holds one log: the logs join that slot; the stone is refused and stays out of the grid.
	 */
	@GameTest(maxTicks = 400)
	public void autoWorkbenchTopsUpFromAPipe(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 3);
		BlockPos cobble = pos.east();
		helper.setBlock(pos, BuildCraftFactoryMachines.AUTO_WORKBENCH);
		AutoWorkbenchBlockEntity table = table(helper, pos);
		table.grid().setItem(0, new ItemStack(Items.OAK_LOG));
		helper.setBlock(cobble, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(cobble.east(), Blocks.CHEST);
		insert(helper, cobble, Direction.EAST, new ItemStack(Items.OAK_LOG, 5));
		insert(helper, cobble, Direction.EAST, new ItemStack(Items.STONE));
		helper.succeedWhen(() -> {
			ItemStack logs = table.grid().getItem(0);
			check(helper, logs.is(Items.OAK_LOG) && logs.getCount() == 6, "the slot holds " + logs);
			for (int slot = 0; slot < table.grid().getContainerSize(); slot++) {
				check(helper, !table.grid().getItem(slot).is(Items.STONE), "stone in grid slot " + slot);
			}
			int stone = groundCount(helper, Items.STONE) + carried(helper, cobble, Items.STONE)
					+ BuildCraftItemPipeGameTests.chest(helper, cobble.east()).countItem(Items.STONE);
			check(helper, stone == 1, "the stone is " + stone + " on the ground, in the pipe or back in the chest");
		});
	}

	/**
	 * A wooden pipe holding only 1 MJ, its activation minimum, pulls a whole craft from the table:
	 * 4 planks in one work tick, where a paid pull of 1 MJ takes one item.
	 */
	@GameTest(maxTicks = 40)
	public void autoWorkbenchGivesAWholeCraftForOneMj(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 3);
		BlockPos wood = pos.east();
		helper.setBlock(pos, BuildCraftFactoryMachines.AUTO_WORKBENCH);
		table(helper, pos).grid().setItem(0, new ItemStack(Items.OAK_LOG, 2));
		helper.setBlock(wood, BuildCraftTransport.block(PipeKind.WOODEN_TRANSPORT_PIPE));
		helper.runAfterDelay(2, () -> pull(helper, wood));
		helper.runAfterDelay(5, () -> {
			check(helper, carried(helper, wood, Items.OAK_PLANKS) == 4, "1 MJ pulled " + carried(helper, wood, Items.OAK_PLANKS) + " planks");
			helper.succeed();
		});
	}

	/**
	 * The wooden pipe's pull from the table, run on a store that loses nothing (so any MJ used
	 * would show): with 10 MJ held, the pull gives 4 planks and the store still holds 10 MJ.
	 */
	@GameTest
	public void autoWorkbenchPipePullSpendsNoMj(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 3);
		helper.setBlock(pos, BuildCraftFactoryMachines.AUTO_WORKBENCH);
		AutoWorkbenchBlockEntity table = table(helper, pos);
		table.grid().setItem(0, new ItemStack(Items.OAK_LOG, 2));
		MjBuffer store = new MjBuffer(1, 64, 1, 64, 0, 1);
		store.receive(10, MjSide.UP);
		ItemStack taken = ItemPipeBlockEntity.specialPull(store, helper.getLevel().getGameTime(), table, Direction.EAST);
		check(helper, taken.is(Items.OAK_PLANKS) && taken.getCount() == 4, "the pull gave " + taken);
		check(helper, store.stored() == 10.0F, "the store holds " + store.stored() + " MJ after the pull");
		ItemStack left = table.grid().getItem(0);
		check(helper, left.is(Items.OAK_LOG) && left.getCount() == 1, "the slot holds " + left);
		helper.succeed();
	}

	/**
	 * Four honey bottles, two per slot in a 2x2 square: a pipe pull makes a honey block, and the
	 * four glass bottles, whose slots are not empty, fall at the table.
	 */
	@GameTest(maxTicks = 40)
	public void autoWorkbenchDropsTheLeftoverBottles(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 3);
		BlockPos wood = pos.east();
		helper.setBlock(pos, BuildCraftFactoryMachines.AUTO_WORKBENCH);
		Container grid = table(helper, pos).grid();
		for (int slot : new int[] {0, 1, 3, 4}) {
			grid.setItem(slot, new ItemStack(Items.HONEY_BOTTLE, 2));
		}
		helper.setBlock(wood, BuildCraftTransport.block(PipeKind.WOODEN_TRANSPORT_PIPE));
		helper.runAfterDelay(2, () -> pull(helper, wood));
		helper.runAfterDelay(5, () -> {
			check(helper, carried(helper, wood, Items.HONEY_BLOCK) == 1, "the pull gave " + carried(helper, wood, Items.HONEY_BLOCK));
			check(helper, groundCount(helper, Items.GLASS_BOTTLE) == 4, groundCount(helper, Items.GLASS_BOTTLE) + " bottles on the ground");
			for (int slot : new int[] {0, 1, 3, 4}) {
				check(helper, grid.getItem(slot).is(Items.HONEY_BOTTLE) && grid.getItem(slot).getCount() == 1,
						"slot " + slot + " holds " + grid.getItem(slot));
			}
			helper.succeed();
		});
	}

	private static AutoWorkbenchBlockEntity table(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, AutoWorkbenchBlockEntity.class);
	}

	/** Gives the wooden pipe at {@code pos} 1 MJ, its activation minimum: one pull on its next tick. */
	private static void pull(GameTestHelper helper, BlockPos pos) {
		store(helper, pos).receive(1, MjSide.UP);
	}

	private static MjBuffer store(GameTestHelper helper, BlockPos pos) {
		MjBuffer store = pipe(helper, pos).buffer();
		check(helper, store != null, "no MJ store in the pipe at " + pos);
		return store;
	}

	/** How many of {@code item} the pipe at {@code pos} carries. */
	private static int carried(GameTestHelper helper, BlockPos pos, Item item) {
		int count = 0;
		for (TravelingItem<ItemStack> traveling : pipe(helper, pos).items()) {
			if (traveling.stack().is(item)) {
				count += traveling.stack().getCount();
			}
		}
		return count;
	}
}
