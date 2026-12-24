package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.groundCount;
import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.insert;
import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.pipe;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.AutoWorkbenchBlockEntity;
import com.goodoldtimes.buildcraft.AutoWorkbenchMenu;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftFactoryMachines;
import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.FactoryPumpBlockEntity;
import com.goodoldtimes.buildcraft.FluidPipeBlockEntity;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.RefineryBlock;
import com.goodoldtimes.buildcraft.RefineryBlockEntity;
import com.goodoldtimes.buildcraft.RefineryMenu;
import com.goodoldtimes.buildcraft.TankBlock;
import com.goodoldtimes.buildcraft.TankBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.factory.LiquidPumpRule;
import com.goodoldtimes.buildcraft.factory.RefineryRule;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.goodoldtimes.ee2.Ee2Stone;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.redpower.RedPowerPaint;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the automatic crafting table, the tank, the pump and the refinery of BuildCraft Factory. */
public class BuildCraftFactoryMachineGameTests {
	private static final long DROPLETS_PER_UNIT = FluidPipeBlockEntity.DROPLETS_PER_UNIT;
	/** The pump's spot: its pool is one block below, its tank one above. */
	private static final BlockPos PUMP = new BlockPos(2, 3, 2);
	/** MJ fed to the pump each tick. */
	private static final float PUMP_FEED = 10;
	/**
	 * Up to 100 ticks to the first search (which aims the tube), 100 for the tube to come down,
	 * up to 100 more to the search from the liquid, then one tick per source; with room to spare.
	 */
	private static final int PUMP_TICKS = 400;
	/** The refinery's spot. */
	private static final BlockPos REFINERY = new BlockPos(2, 2, 2);
	/** MJ given to the refinery each tick: one recipe batch. */
	private static final float REFINERY_FEED = 10;
	private static final FluidVariant OIL = FluidVariant.of(BuildCraftFluids.OIL);
	private static final FluidVariant FUEL = FluidVariant.of(BuildCraftFluids.FUEL);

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

	/** By hand each stays in its slot: the drawplate with one more use of wear, the stone as a new one, the milk's bucket empty. */
	@GameTest
	public void autoWorkbenchLeavesWhatACraftGivesBack(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftFactoryMachines.AUTO_WORKBENCH);
		AutoWorkbenchBlockEntity table = table(helper, pos);
		Container grid = table.grid();

		grid.setItem(0, new ItemStack(Items.IRON_INGOT));
		grid.setItem(1, drawplate(7));
		ItemStack made = table.craftByHand();
		check(helper, made.is(RedPowerMaterials.FINE_IRON_WIRE), "the drawplate made " + made);
		check(helper, grid.getItem(0).isEmpty() && ItemStack.matches(grid.getItem(1), drawplate(8)), "the drawplate left " + grid.getItem(1));

		grid.setItem(0, new ItemStack(Items.DIAMOND));
		grid.setItem(1, new ItemStack(Ee2Stone.PHILOSOPHERS_STONE));
		made = table.craftByHand();
		check(helper, made.is(Items.GOLD_INGOT) && made.getCount() == 4, "the stone made " + made);
		check(helper, grid.getItem(0).isEmpty() && ItemStack.matches(grid.getItem(1), new ItemStack(Ee2Stone.PHILOSOPHERS_STONE)),
				"the stone left " + grid.getItem(1));

		Item[] cake = {Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET, Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT};
		for (int slot = 0; slot < cake.length; slot++) {
			grid.setItem(slot, new ItemStack(cake[slot]));
		}
		made = table.craftByHand();
		check(helper, made.is(Items.CAKE), "the milk made " + made);
		for (int slot = 0; slot < cake.length; slot++) {
			ItemStack left = grid.getItem(slot);
			check(helper, slot < 3 ? left.is(Items.BUCKET) && left.getCount() == 1 : left.isEmpty(), "slot " + slot + " holds " + left);
		}
		helper.succeed();
	}

	/** By pipe the stone of the chest beside works and goes back there, so it serves every craft. */
	@GameTest
	public void autoWorkbenchPipePullKeepsTheStone(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 3);
		AutoWorkbenchBlockEntity table = tableWithChest(helper, pos, new ItemStack(Items.DIAMOND, 3), new ItemStack(Ee2Stone.PHILOSOPHERS_STONE));
		Container chest = BuildCraftItemPipeGameTests.chest(helper, pos.north());
		for (int craft = 0; craft < 2; craft++) {
			ItemStack made = table.extractForPipe(Direction.EAST);
			check(helper, made.is(Items.GOLD_INGOT) && made.getCount() == 4, "craft " + craft + " gave " + made);
			check(helper, ItemStack.matches(chest.getItem(0), new ItemStack(Ee2Stone.PHILOSOPHERS_STONE)), "the chest holds " + chest.getItem(0));
			check(helper, table.grid().getItem(1).is(Ee2Stone.PHILOSOPHERS_STONE), "the grid holds " + table.grid().getItem(1));
		}
		check(helper, table.extractForPipe(Direction.EAST).isEmpty() && table.grid().getItem(0).getCount() == 1, "the last diamond was spent");
		helper.succeed();
	}

	/** By pipe the drawplate of the chest beside comes back worn; it is no longer the one of the grid, so the next pull waits. */
	@GameTest
	public void autoWorkbenchPipePullWearsTheDrawplateBeside(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 3);
		AutoWorkbenchBlockEntity table = tableWithChest(helper, pos, new ItemStack(Items.IRON_INGOT, 3), drawplate(0));
		Container chest = BuildCraftItemPipeGameTests.chest(helper, pos.north());
		ItemStack made = table.extractForPipe(Direction.EAST);
		check(helper, made.is(RedPowerMaterials.FINE_IRON_WIRE), "the first pull gave " + made);
		made = table.extractForPipe(Direction.EAST);
		check(helper, made.isEmpty(), "the second pull gave " + made);
		check(helper, ItemStack.matches(chest.getItem(0), drawplate(1)), "the chest holds " + chest.getItem(0));
		check(helper, ItemStack.matches(table.grid().getItem(1), drawplate(0)), "the grid holds " + table.grid().getItem(1));
		check(helper, table.grid().getItem(0).getCount() == 2, "the grid holds " + table.grid().getItem(0));
		helper.succeed();
	}

	/** A table with {@code material} and {@code tool} in its grid, and one more {@code tool} in a chest to the north. */
	private static AutoWorkbenchBlockEntity tableWithChest(GameTestHelper helper, BlockPos pos, ItemStack material, ItemStack tool) {
		helper.setBlock(pos, BuildCraftFactoryMachines.AUTO_WORKBENCH);
		helper.setBlock(pos.north(), Blocks.CHEST);
		BuildCraftItemPipeGameTests.chest(helper, pos.north()).setItem(0, tool.copy());
		AutoWorkbenchBlockEntity table = table(helper, pos);
		table.grid().setItem(0, material);
		table.grid().setItem(1, tool);
		return table;
	}

	private static ItemStack drawplate(int damage) {
		ItemStack drawplate = new ItemStack(RedPowerPaint.DIAMOND_DRAWPLATE);
		if (damage > 0) {
			drawplate.set(DataComponents.DAMAGE, damage);
		}
		return drawplate;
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

	/**
	 * Three tanks placed top first (so each lower placement reaches the one above as a shape
	 * update) and 20000 units of water put in through the top block: the bottom fills to 16000,
	 * the middle takes the other 4000, the top stays empty; the two upper blocks are drawn stacked.
	 */
	@GameTest
	public void tankColumnFillsFromTheBottom(GameTestHelper helper) {
		BlockPos bottom = threeTanks(helper);
		long inserted = fill(helper, bottom.above(2), FluidVariant.of(Fluids.WATER), 20000);
		check(helper, inserted == 20000 * DROPLETS_PER_UNIT, "the column took " + inserted / DROPLETS_PER_UNIT + " units");
		checkTank(helper, bottom, 16000);
		checkTank(helper, bottom.above(), 4000);
		checkTank(helper, bottom.above(2), 0);
		check(helper, !helper.getBlockState(bottom).getValue(TankBlock.STACKED), "stacked is true on the bottom tank, which has nothing below");
		check(helper, helper.getBlockState(bottom.above()).getValue(TankBlock.STACKED), "stacked is false on the middle tank");
		check(helper, helper.getBlockState(bottom.above(2)).getValue(TankBlock.STACKED), "stacked is false on the top tank");
		helper.succeed();
	}

	/** A tank placed by a player on top of a tank is stacked; one placed on stone is not. */
	@GameTest
	public void tankPlacedOnATankIsStacked(GameTestHelper helper) {
		BlockPos tank = new BlockPos(2, 2, 3);
		BlockPos stone = new BlockPos(4, 2, 3);
		helper.setBlock(tank, BuildCraftFactoryMachines.TANK);
		helper.setBlock(stone, Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		placeTankOn(helper, player, tank);
		placeTankOn(helper, player, stone);
		BlockState onTank = helper.getBlockState(tank.above());
		BlockState onStone = helper.getBlockState(stone.above());
		check(helper, onTank.is(BuildCraftFactoryMachines.TANK) && onStone.is(BuildCraftFactoryMachines.TANK),
				"placed " + onTank + " and " + onStone);
		check(helper, onTank.getValue(TankBlock.STACKED), "stacked is false on the tank placed on a tank");
		check(helper, !onStone.getValue(TankBlock.STACKED), "stacked is true on the tank placed on stone");
		helper.succeed();
	}

	/** The player uses a tank item on the top face of the block at {@code pos}. */
	private static void placeTankOn(GameTestHelper helper, Player player, BlockPos pos) {
		ItemStack held = new ItemStack(BuildCraftFactoryMachines.TANK_ITEM);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		BlockPos absolute = helper.absolutePos(pos);
		InteractionResult result = held.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, held,
				new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
		check(helper, result.consumesAction(), "the tank item was not placed on " + pos + ": " + result);
	}

	/** The same column with 20000 units: 5000 taken out through the bottom block come from the top down. */
	@GameTest
	public void tankGivesFromTheTop(GameTestHelper helper) {
		BlockPos bottom = threeTanks(helper);
		FluidVariant water = FluidVariant.of(Fluids.WATER);
		fill(helper, bottom.above(2), water, 20000);
		long extracted;
		try (Transaction transaction = Transaction.openOuter()) {
			extracted = storage(helper, bottom).extract(water, 5000 * DROPLETS_PER_UNIT, transaction);
			transaction.commit();
		}
		check(helper, extracted == 5000 * DROPLETS_PER_UNIT, "the column gave " + extracted / DROPLETS_PER_UNIT + " units");
		checkTank(helper, bottom, 15000);
		checkTank(helper, bottom.above(), 0);
		checkTank(helper, bottom.above(2), 0);
		helper.succeed();
	}

	/** A water bucket clicked on a tank empties into it; an empty bucket clicked takes the water back. */
	@GameTest
	public void tankTakesAndGivesABucket(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftFactoryMachines.TANK);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
		helper.useBlock(pos, player);
		checkTank(helper, pos, 1000);
		check(helper, tank(helper, pos).fluid().isOf(Fluids.WATER), "the tank holds " + tank(helper, pos).fluid());
		check(helper, player.getMainHandItem().is(Items.BUCKET), "the hand holds " + player.getMainHandItem());
		helper.useBlock(pos, player);
		checkTank(helper, pos, 0);
		check(helper, player.getMainHandItem().is(Items.WATER_BUCKET), "the hand holds " + player.getMainHandItem());
		helper.succeed();
	}

	/** A tank holding water takes no lava. */
	@GameTest
	public void tankRefusesASecondFluid(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftFactoryMachines.TANK);
		fill(helper, pos, FluidVariant.of(Fluids.WATER), 1000);
		long lava = fill(helper, pos, FluidVariant.of(Fluids.LAVA), 1000);
		check(helper, lava == 0, "the tank took " + lava + " droplets of lava");
		checkTank(helper, pos, 1000);
		check(helper, tank(helper, pos).fluid().isOf(Fluids.WATER), "the tank holds " + tank(helper, pos).fluid());
		helper.succeed();
	}

	/**
	 * A pump over a corner of a 2 x 2 pool of water sources one block below, a tank on the pump,
	 * {@link #PUMP_FEED} MJ a tick: once the tube is down and a search ran, the four sources are
	 * air, the tank holds 4000 units and the pump spent 40 MJ.
	 */
	@GameTest(maxTicks = PUMP_TICKS)
	public void pumpEmptiesAPoolIntoATank(GameTestHelper helper) {
		List<BlockPos> pool = List.of(PUMP.below(), PUMP.below().east(), PUMP.below().south(), PUMP.below().east().south());
		pumpOver(helper, pool, Blocks.WATER.defaultBlockState(), Fluids.WATER, 4000, 40);
	}

	/** The same with one oil source under the pump: the tank holds 1000 units of oil. */
	@GameTest(maxTicks = PUMP_TICKS)
	public void pumpTakesOil(GameTestHelper helper) {
		pumpOver(helper, List.of(PUMP.below()), BuildCraftFluids.OIL_BLOCK.defaultBlockState(), BuildCraftFluids.OIL, 1000, 10);
	}

	/**
	 * Builds a stone basin holding {@code pool} filled with {@code source}, the pump at
	 * {@link #PUMP} and a tank on it, feeds the pump {@link #PUMP_FEED} MJ a tick and waits for the
	 * pool to be gone into the tank. The MJ spent is read off the store: each tick, what it lost
	 * since the last feed, in whole sources' worth (the store's own loss is 1 MJ a mark).
	 */
	private static void pumpOver(GameTestHelper helper, List<BlockPos> pool, BlockState source, Fluid fluid, int units, int mj) {
		for (BlockPos cell : pool) {
			helper.setBlock(cell.below(), Blocks.STONE);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				if (!pool.contains(cell.relative(side))) {
					helper.setBlock(cell.relative(side), Blocks.STONE);
				}
			}
		}
		for (BlockPos cell : pool) {
			helper.setBlock(cell, source);
		}
		helper.setBlock(PUMP, BuildCraftFactoryMachines.PUMP);
		helper.setBlock(PUMP.above(), BuildCraftFactoryMachines.TANK);
		FactoryPumpBlockEntity pump = helper.getBlockEntity(PUMP, FactoryPumpBlockEntity.class);
		MjBuffer store = pump.rule().store();
		float[] afterFeed = {store.stored()};
		int[] spent = {0};
		helper.onEachTick(() -> {
			float lost = afterFeed[0] - store.stored();
			spent[0] += (int) (lost / LiquidPumpRule.MJ_PER_SOURCE) * LiquidPumpRule.MJ_PER_SOURCE;
			pump.mjReceiver().receive(PUMP_FEED, MjSide.WEST);
			afterFeed[0] = store.stored();
		});
		helper.succeedWhen(() -> {
			for (BlockPos cell : pool) {
				check(helper, helper.getBlockState(cell).isAir(), "the pool cell " + cell + " holds " + helper.getBlockState(cell));
			}
			TankBlockEntity tank = tank(helper, PUMP.above());
			check(helper, tank.amount() == units && tank.fluid().isOf(fluid), "the tank holds " + tank.amount() + " of " + tank.fluid());
			check(helper, pump.rule().internal() == 0, "the pump still holds " + pump.rule().internal());
			check(helper, spent[0] == mj, "the pump spent " + spent[0] + " MJ");
		});
	}

	/**
	 * 100 units of oil poured in through the storage and {@link #REFINERY_FEED} MJ given through the
	 * MJ lookup each tick for 100 ticks: the result slot holds 100 units of fuel, the inputs are
	 * empty and the 1000 MJ given were all spent (10 per unit).
	 */
	@GameTest(maxTicks = 200)
	public void refineryTurnsOilIntoFuel(GameTestHelper helper) {
		helper.setBlock(REFINERY, BuildCraftFactoryMachines.REFINERY);
		long poured = fill(helper, REFINERY, OIL, 100);
		check(helper, poured == 100 * DROPLETS_PER_UNIT, "the refinery took " + poured + " droplets of oil");
		MjReceiver receiver = mj(helper, REFINERY);
		int[] fed = {0};
		helper.onEachTick(() -> {
			if (fed[0] < 100) {
				receiver.receive(REFINERY_FEED, MjSide.WEST);
				fed[0]++;
			}
		});
		helper.succeedWhen(() -> {
			RefineryBlockEntity refinery = refinery(helper, REFINERY);
			check(helper, fed[0] == 100, "fed " + fed[0] + " ticks");
			check(helper, refinery.amount(RefineryBlockEntity.RESULT) == 100 && refinery.fluid(RefineryBlockEntity.RESULT).equals(FUEL),
					"the result holds " + refinery.amount(RefineryBlockEntity.RESULT) + " of " + refinery.fluid(RefineryBlockEntity.RESULT));
			check(helper, refinery.amount(0) == 0 && refinery.amount(1) == 0,
					"the inputs hold " + refinery.amount(0) + " and " + refinery.amount(1));
			float spent = fed[0] * REFINERY_FEED - refinery.rule().store().stored();
			check(helper, spent == 1000.0F, "the refinery spent " + spent + " MJ");
		});
	}

	/**
	 * A bucket of biomass (1000 units) and {@link #REFINERY_FEED} MJ a tick for 250 ticks: 250 units
	 * of biofuel, the inputs empty and 2500 MJ spent (4 units and 10 MJ a batch). The screen shows
	 * the biofuel bucket for a biomass filter.
	 */
	@GameTest(maxTicks = 400)
	public void refineryTurnsBiomassIntoBiofuel(GameTestHelper helper) {
		FluidVariant biomass = FluidVariant.of(ForestryFluids.BIOMASS);
		helper.setBlock(REFINERY, BuildCraftFactoryMachines.REFINERY);
		RefineryBlockEntity refinery = refinery(helper, REFINERY);
		refinery.setFilter(0, biomass);
		RefineryMenu menu = RefineryMenu.server(1, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), refinery);
		check(helper, menu.getSlot(RefineryMenu.RESULT_SLOT).getItem().is(ForestryFluids.BIOFUEL_BUCKET),
				"the result shows " + menu.getSlot(RefineryMenu.RESULT_SLOT).getItem());
		long poured = fill(helper, REFINERY, biomass, 1000);
		check(helper, poured == 1000 * DROPLETS_PER_UNIT, "the refinery took " + poured + " droplets of biomass");
		MjReceiver receiver = mj(helper, REFINERY);
		int[] fed = {0};
		helper.onEachTick(() -> {
			if (fed[0] < 250) {
				receiver.receive(REFINERY_FEED, MjSide.WEST);
				fed[0]++;
			}
		});
		helper.succeedWhen(() -> {
			check(helper, fed[0] == 250, "fed " + fed[0] + " ticks");
			check(helper, refinery.amount(RefineryBlockEntity.RESULT) == 250
					&& refinery.fluid(RefineryBlockEntity.RESULT).isOf(ForestryFluids.BIOFUEL),
					"the result holds " + refinery.amount(RefineryBlockEntity.RESULT) + " of " + refinery.fluid(RefineryBlockEntity.RESULT));
			check(helper, refinery.amount(0) == 0 && refinery.amount(1) == 0,
					"the inputs hold " + refinery.amount(0) + " and " + refinery.amount(1));
			float spent = fed[0] * REFINERY_FEED - refinery.rule().store().stored();
			check(helper, spent == 2500.0F, "the refinery spent " + spent + " MJ");
		});
	}

	/** With oil and no MJ nothing is made and the MJ lookup asks 25; a refinery with no oil asks nothing. */
	@GameTest(maxTicks = 40)
	public void refineryNeedsTenMjPerUnit(GameTestHelper helper) {
		BlockPos empty = REFINERY.east(2);
		helper.setBlock(REFINERY, BuildCraftFactoryMachines.REFINERY);
		helper.setBlock(empty, BuildCraftFactoryMachines.REFINERY);
		fill(helper, REFINERY, OIL, 100);
		helper.runAfterDelay(5, () -> {
			RefineryBlockEntity refinery = refinery(helper, REFINERY);
			check(helper, refinery.amount(RefineryBlockEntity.RESULT) == 0, "made " + refinery.amount(RefineryBlockEntity.RESULT) + " with no MJ");
			check(helper, refinery.amount(0) == 100, "the input holds " + refinery.amount(0));
			int asked = mj(helper, REFINERY).powerRequest();
			check(helper, asked == RefineryRule.POWER_REQUEST, "the refinery with oil asks " + asked + " MJ");
			int idle = mj(helper, empty).powerRequest();
			check(helper, idle == 0, "the refinery with no oil asks " + idle + " MJ");
			helper.succeed();
		});
	}

	/** From the storage, oil cannot be taken back; fuel comes out of the result slot. */
	@GameTest
	public void refineryGivesOnlyFuelBack(GameTestHelper helper) {
		helper.setBlock(REFINERY, BuildCraftFactoryMachines.REFINERY);
		fill(helper, REFINERY, OIL, 100);
		RefineryBlockEntity refinery = refinery(helper, REFINERY);
		refinery.rule().result().set(FUEL, 50);
		long oil = extract(helper, REFINERY, OIL, 1000);
		check(helper, oil == 0, "took " + oil + " droplets of oil");
		check(helper, refinery.amount(0) == 100, "the input holds " + refinery.amount(0));
		long fuel = extract(helper, REFINERY, FUEL, 1000);
		check(helper, fuel == 50 * DROPLETS_PER_UNIT, "took " + fuel + " droplets of fuel");
		check(helper, refinery.amount(RefineryBlockEntity.RESULT) == 0, "the result holds " + refinery.amount(RefineryBlockEntity.RESULT));
		helper.succeed();
	}

	/**
	 * Filter 2 set to oil by a click with an oil bucket on the cursor (the bucket stays): the middle
	 * slot shows the fuel bucket, poured oil lands in slot 2 and water is refused.
	 */
	@GameTest
	public void refineryFilterRoutesTheFill(GameTestHelper helper) {
		helper.setBlock(REFINERY, BuildCraftFactoryMachines.REFINERY);
		RefineryBlockEntity refinery = refinery(helper, REFINERY);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		RefineryMenu menu = RefineryMenu.server(1, player.getInventory(), refinery);
		menu.setCarried(new ItemStack(BuildCraftFluids.OIL_BUCKET));
		menu.clicked(RefineryMenu.FILTER2_SLOT, 0, ContainerInput.PICKUP, player);
		check(helper, OIL.equals(refinery.rule().filter(1)) && refinery.rule().filter(0) == null,
				"the filters are " + refinery.rule().filter(0) + " and " + refinery.rule().filter(1));
		check(helper, menu.getCarried().is(BuildCraftFluids.OIL_BUCKET), "the cursor holds " + menu.getCarried());
		check(helper, menu.getSlot(RefineryMenu.FILTER2_SLOT).getItem().is(BuildCraftFluids.OIL_BUCKET),
				"filter 2 shows " + menu.getSlot(RefineryMenu.FILTER2_SLOT).getItem());
		check(helper, menu.getSlot(RefineryMenu.RESULT_SLOT).getItem().is(BuildCraftFluids.FUEL_BUCKET),
				"the result shows " + menu.getSlot(RefineryMenu.RESULT_SLOT).getItem());
		fill(helper, REFINERY, OIL, 100);
		check(helper, refinery.amount(1) == 100 && refinery.amount(0) == 0,
				"the inputs hold " + refinery.amount(0) + " and " + refinery.amount(1));
		long water = fill(helper, REFINERY, FluidVariant.of(Fluids.WATER), 100);
		check(helper, water == 0, "the refinery took " + water + " droplets of water");
		helper.succeed();
	}

	/** Oil in slot 1 and water in slot 2 match no recipe: with MJ given, nothing is made and nothing is asked. */
	@GameTest(maxTicks = 40)
	public void refineryIgnoresOilBesideWater(GameTestHelper helper) {
		helper.setBlock(REFINERY, BuildCraftFactoryMachines.REFINERY);
		fill(helper, REFINERY, OIL, 100);
		fill(helper, REFINERY, FluidVariant.of(Fluids.WATER), 100);
		MjReceiver receiver = mj(helper, REFINERY);
		helper.onEachTick(() -> receiver.receive(REFINERY_FEED, MjSide.WEST));
		helper.runAfterDelay(20, () -> {
			RefineryBlockEntity refinery = refinery(helper, REFINERY);
			check(helper, refinery.fluid(0).equals(OIL) && refinery.amount(0) == 100,
					"slot 1 holds " + refinery.amount(0) + " of " + refinery.fluid(0));
			check(helper, refinery.fluid(1).isOf(Fluids.WATER) && refinery.amount(1) == 100,
					"slot 2 holds " + refinery.amount(1) + " of " + refinery.fluid(1));
			check(helper, refinery.amount(RefineryBlockEntity.RESULT) == 0, "made " + refinery.amount(RefineryBlockEntity.RESULT));
			check(helper, receiver.powerRequest() == 0, "the refinery asks " + receiver.powerRequest() + " MJ");
			helper.succeed();
		});
	}

	/**
	 * An oil bucket clicked on the refinery pours a whole bucket into the inputs; with only 500 units
	 * of room left, the bucket stays full and the inputs take nothing.
	 */
	@GameTest
	public void refineryTakesOnlyAWholeBucket(GameTestHelper helper) {
		helper.setBlock(REFINERY, BuildCraftFactoryMachines.REFINERY);
		RefineryBlockEntity refinery = refinery(helper, REFINERY);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftFluids.OIL_BUCKET));
		helper.useBlock(REFINERY, player);
		check(helper, refinery.amount(0) == 1000, "the bucket poured " + refinery.amount(0));
		check(helper, player.getMainHandItem().is(Items.BUCKET), "the hand holds " + player.getMainHandItem());
		fill(helper, REFINERY, OIL, 2 * RefineryRule.SLOT_CAPACITY - 1500);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftFluids.OIL_BUCKET));
		helper.useBlock(REFINERY, player);
		int held = refinery.amount(0) + refinery.amount(1);
		check(helper, held == 2 * RefineryRule.SLOT_CAPACITY - 500, "the inputs hold " + held);
		check(helper, player.getMainHandItem().is(BuildCraftFluids.OIL_BUCKET), "the hand holds " + player.getMainHandItem());
		helper.succeed();
	}

	/**
	 * Filter 2 set to oil: a water bucket clicked on the refinery is refused and stays full, an oil one
	 * goes to slot 2; with filter 1 set to water, the water bucket goes to slot 1, never on the oil.
	 */
	@GameTest
	public void refineryPourWithAFilterKeepsTheTanksApart(GameTestHelper helper) {
		helper.setBlock(REFINERY, BuildCraftFactoryMachines.REFINERY);
		RefineryBlockEntity refinery = refinery(helper, REFINERY);
		refinery.setFilter(1, OIL);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
		helper.useBlock(REFINERY, player);
		check(helper, refinery.amount(0) == 0 && refinery.amount(1) == 0, "refused, the inputs hold " + refinery.amount(0) + " and " + refinery.amount(1));
		check(helper, player.getMainHandItem().is(Items.WATER_BUCKET), "refused, the hand holds " + player.getMainHandItem());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftFluids.OIL_BUCKET));
		helper.useBlock(REFINERY, player);
		check(helper, refinery.amount(0) == 0 && refinery.fluid(1).equals(OIL) && refinery.amount(1) == 1000,
				"the inputs hold " + refinery.amount(0) + " and " + refinery.amount(1) + " of " + refinery.fluid(1));
		refinery.setFilter(0, FluidVariant.of(Fluids.WATER));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
		helper.useBlock(REFINERY, player);
		check(helper, refinery.fluid(0).isOf(Fluids.WATER) && refinery.amount(0) == 1000, "slot 1 holds " + refinery.amount(0) + " of " + refinery.fluid(0));
		check(helper, refinery.fluid(1).equals(OIL) && refinery.amount(1) == 1000, "slot 2 holds " + refinery.amount(1) + " of " + refinery.fluid(1));
		check(helper, player.getMainHandItem().is(Items.BUCKET), "the hand holds " + player.getMainHandItem());
		helper.succeed();
	}

	/** One wrench click turns a refinery facing west to face south. */
	@GameTest
	public void wrenchTurnsTheRefinery(GameTestHelper helper) {
		helper.setBlock(REFINERY, BuildCraftFactoryMachines.REFINERY.defaultBlockState().setValue(RefineryBlock.FACING, Direction.WEST));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		helper.useBlock(REFINERY, player);
		Direction facing = helper.getBlockState(REFINERY).getValue(RefineryBlock.FACING);
		check(helper, facing == Direction.SOUTH, "the refinery faces " + facing);
		helper.succeed();
	}

	/** The camera inside oil gets the water's fog, from the fluid of a source and of flowing oil (one object). */
	@GameTest
	public void oilHasTheWaterFog(GameTestHelper helper) {
		Fluid oil = BuiltInRegistries.FLUID.getValue(GoodOldTimes.id("oil"));
		check(helper, oil == BuildCraftFluids.OIL, "the registered oil is " + oil);
		check(helper, oil.getFogType() == FogType.WATER, "the oil's fog is " + oil.getFogType());
		check(helper, BuildCraftFluids.OIL.getFlowing(3).getType() == oil, "flowing oil is " + BuildCraftFluids.OIL.getFlowing(3).getType());
		helper.succeed();
	}

	private static RefineryBlockEntity refinery(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, RefineryBlockEntity.class);
	}

	/** The MJ receiver the lookup finds at {@code pos}. */
	private static MjReceiver mj(GameTestHelper helper, BlockPos pos) {
		MjReceiver receiver = BuildCraftEnergy.MJ.find(helper.getLevel(), helper.absolutePos(pos), null);
		check(helper, receiver != null, "no MJ receiver at " + pos);
		return receiver;
	}

	/** Takes up to {@code units} of {@code fluid} from the storage at {@code pos}; returns the droplets taken. */
	private static long extract(GameTestHelper helper, BlockPos pos, FluidVariant fluid, int units) {
		try (Transaction transaction = Transaction.openOuter()) {
			long extracted = storage(helper, pos).extract(fluid, units * DROPLETS_PER_UNIT, transaction);
			transaction.commit();
			return extracted;
		}
	}

	/** Three tanks stacked at x 3, z 3 from y 2 up, placed top first; returns the bottom one's spot. */
	private static BlockPos threeTanks(GameTestHelper helper) {
		BlockPos bottom = new BlockPos(3, 2, 3);
		for (int i = 2; i >= 0; i--) {
			helper.setBlock(bottom.above(i), BuildCraftFactoryMachines.TANK);
		}
		return bottom;
	}

	private static TankBlockEntity tank(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, TankBlockEntity.class);
	}

	private static void checkTank(GameTestHelper helper, BlockPos pos, int units) {
		int amount = tank(helper, pos).amount();
		check(helper, amount == units, "the tank at " + pos + " holds " + amount + ", not " + units);
	}

	/** The fluid storage the tank at {@code pos} shows on its top face. */
	private static Storage<FluidVariant> storage(GameTestHelper helper, BlockPos pos) {
		Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP);
		check(helper, storage != null, "no fluid storage at " + pos);
		return storage;
	}

	/** Puts {@code units} of {@code fluid} into the tank at {@code pos}; returns the droplets it took. */
	private static long fill(GameTestHelper helper, BlockPos pos, FluidVariant fluid, int units) {
		try (Transaction transaction = Transaction.openOuter()) {
			long inserted = storage(helper, pos).insert(fluid, units * DROPLETS_PER_UNIT, transaction);
			transaction.commit();
			return inserted;
		}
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
