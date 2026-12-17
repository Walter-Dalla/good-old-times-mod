package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.ForestryFarmKit.check;
import static com.goodoldtimes.gametest.ForestryFarmKit.count;
import static com.goodoldtimes.gametest.ForestryFarmKit.lying;
import static com.goodoldtimes.gametest.ForestryFarmKit.place;
import static com.goodoldtimes.gametest.ForestryFarmKit.reload;

import java.util.Objects;

import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.forestry.BogEarthBlock;
import com.goodoldtimes.forestry.FermenterBlockEntity;
import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.ForestryHarvesters;
import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.HarvesterBlockEntity;
import com.goodoldtimes.forestry.cultivation.AreaCursor;
import com.goodoldtimes.forestry.cultivation.HarvesterKind;
import com.goodoldtimes.forestry.cultivation.HarvesterRule;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.RubberWoodBlock;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of Forestry's nine harvesters. A harvester reaches ten blocks to each side, out of
 * its test: every test keeps {@link #PADDING} from the others. Each runs its machine's own ticker as
 * often as it needs within one game tick and leaves it without energy.
 */
public final class ForestryHarvesterGameTests {
	private static final int PADDING = 10;
	private static final BlockPos MACHINE = new BlockPos(4, 3, 4);
	/** The lowest block of what is cut, in the area of every kind. */
	private static final BlockPos CROP = new BlockPos(2, 2, 2);
	/** A second crop, out of reach of what happens to the first. */
	private static final BlockPos OTHER = new BlockPos(6, 2, 2);
	/** The MJ of one work step. */
	private static final float STEP_MJ = 40.0F;
	/** More steps than a pass over the largest area takes, with the few crops of a test. */
	private static final int MANY_STEPS = 100;
	/** Ticks a hopper is given to pass one item. */
	private static final int HOPPER_TICKS = 20;
	/** The work at the start of a pass. */
	private static final HarvesterRule.Saved START = new HarvesterRule.Saved(new AreaCursor.Saved(0, 0, 0, false), null);

	/** Found by its lowest log, the trunk then goes from the top: the highest one left is always next, but for the bottom of the rest. */
	@GameTest(padding = PADDING)
	public void loggerCutsATreeFromTheTopAndKeepsItsOwnLog(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		column(helper, CROP, Blocks.BIRCH_LOG.defaultBlockState(), 4);
		workUntilFirstCut(helper, logger);
		helper.assertBlockPresent(Blocks.AIR, CROP);
		check(helper, height(helper, CROP.above(), Blocks.BIRCH_LOG) == 3, "more than one log went");
		step(helper, logger);
		helper.assertBlockPresent(Blocks.AIR, CROP.above(3));
		check(helper, height(helper, CROP.above(), Blocks.BIRCH_LOG) == 2, "the top log was not the only one to go");
		step(helper, logger);
		step(helper, logger);
		check(helper, height(helper, CROP.above(), Blocks.BIRCH_LOG) == 0, "the trunk still stands");
		checkSlot(helper, logger, 0, Items.BIRCH_LOG, 4);
		check(helper, logger.rule().save().pending() == null, "still looks for " + logger.rule().save().pending());
		helper.succeed();
	}

	@GameTest(padding = PADDING)
	public void loggerCutsRubberWoodAndTheCutGivesNoResin(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		BlockState wet = Ic2Resources.RUBBER_WOOD.defaultBlockState().setValue(RubberWoodBlock.RESIN, RubberWoodBlock.Resin.WET);
		helper.setBlock(CROP, wet);
		workUntilFirstCut(helper, logger);
		checkSlot(helper, logger, 0, Ic2Resources.RUBBER_WOOD_ITEM, 1);
		// the block's own loot gives resin only now and then
		column(helper, OTHER, wet, 20);
		pass(helper, logger);
		checkSlot(helper, logger, 0, Ic2Resources.RUBBER_WOOD_ITEM, 21);
		check(helper, count(logger, Ic2Resources.STICKY_RESIN) + lying(helper, Ic2Resources.STICKY_RESIN) == 0, "the wood gave resin");
		helper.succeed();
	}

	/** The whole stack goes, and the four product slots stay for what is cut. */
	@GameTest(padding = PADDING)
	public void loggerCollectsOakSaplingAppleRubberSaplingAndResin(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		Item[] windfall = {Items.OAK_SAPLING, Items.APPLE, Ic2Resources.RUBBER_SAPLING_ITEM, Ic2Resources.STICKY_RESIN};
		for (Item item : windfall) {
			drop(helper, CROP, item, 3);
		}
		step(helper, logger);
		for (Item item : windfall) {
			check(helper, count(logger, item) == 3 && lying(helper, item) == 0, count(logger, item) + " " + item + " collected");
		}
		for (int slot = 0; slot < HarvesterRule.FIRST_WINDFALL_SLOT; slot++) {
			check(helper, logger.getItem(slot).isEmpty(), "product slot " + slot + " holds " + logger.getItem(slot));
		}
		helper.succeed();
	}

	@GameTest(padding = PADDING)
	public void loggerLeavesABirchSaplingOnTheGround(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		drop(helper, CROP, Items.BIRCH_SAPLING, 1);
		step(helper, logger);
		check(helper, logger.isEmpty() && lying(helper, Items.BIRCH_SAPLING) == 1, "the birch sapling went");
		helper.succeed();
	}

	@GameTest(padding = PADDING)
	public void rubberHarvesterIgnoresAnOakLog(GameTestHelper helper) {
		HarvesterBlockEntity harvester = harvester(helper, HarvesterKind.RUBBER_HARVESTER);
		helper.setBlock(CROP, Blocks.OAK_LOG);
		helper.setBlock(OTHER, Ic2Resources.RUBBER_WOOD);
		pass(helper, harvester);
		helper.assertBlockPresent(Blocks.OAK_LOG, CROP);
		helper.assertBlockPresent(Blocks.AIR, OTHER);
		checkSlot(helper, harvester, 0, Ic2Resources.RUBBER_WOOD_ITEM, 1);
		check(helper, count(harvester, Items.OAK_LOG) == 0, "an oak log came");
		helper.succeed();
	}

	@GameTest(padding = PADDING, skyAccess = true)
	public void combineCutsOnlyRipeWheat(GameTestHelper helper) {
		HarvesterBlockEntity combine = harvester(helper, HarvesterKind.COMBINE);
		helper.setBlock(CROP.below(), Blocks.FARMLAND);
		helper.setBlock(OTHER.below(), Blocks.FARMLAND);
		helper.setBlock(CROP, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));
		helper.setBlock(OTHER, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE - 1));
		pass(helper, combine);
		helper.assertBlockPresent(Blocks.AIR, CROP);
		helper.assertBlockPresent(Blocks.WHEAT, OTHER);
		check(helper, count(combine, Items.WHEAT) == 1, count(combine, Items.WHEAT) + " wheat");
		helper.succeed();
	}

	@GameTest(padding = PADDING)
	public void turbaryTurnsMatureBogEarthIntoDirtAndOnePeat(GameTestHelper helper) {
		HarvesterBlockEntity turbary = harvester(helper, HarvesterKind.TURBARY);
		BlockState bog = ForestryResources.BOG_EARTH.defaultBlockState();
		helper.setBlock(CROP, bog.setValue(BogEarthBlock.MATURITY, 3));
		helper.setBlock(OTHER, bog.setValue(BogEarthBlock.MATURITY, 2));
		pass(helper, turbary);
		helper.assertBlockPresent(Blocks.DIRT, CROP);
		helper.assertBlockPresent(ForestryResources.BOG_EARTH, OTHER);
		checkSlot(helper, turbary, 0, ForestryResources.PEAT, 1);
		check(helper, turbary.getItem(1).isEmpty(), "also gave " + turbary.getItem(1));
		helper.succeed();
	}

	@GameTest(padding = PADDING)
	public void cactiHarvesterLeavesTwoBlocksStanding(GameTestHelper helper) {
		HarvesterBlockEntity harvester = harvester(helper, HarvesterKind.CACTI_HARVESTER);
		helper.setBlock(CROP.below(), Blocks.SAND);
		column(helper, CROP, Blocks.CACTUS.defaultBlockState(), 3);
		pass(helper, harvester);
		check(helper, height(helper, CROP, Blocks.CACTUS) == 2, height(helper, CROP, Blocks.CACTUS) + " blocks of cactus stand");
		checkSlot(helper, harvester, 0, Items.CACTUS, 1);
		pass(helper, harvester);
		check(helper, height(helper, CROP, Blocks.CACTUS) == 2, "the second pass cut a column of two");
		helper.succeed();
	}

	@GameTest(padding = PADDING)
	public void pendingCellWithNoCropUsesNoEnergy(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		check(helper, pendingStep(helper, logger, Blocks.AIR) == 0.0F, "looking at nothing used energy");
		check(helper, logger.rule().save().pending() == null, "the cell is still pending");
		check(helper, step(helper, logger) == STEP_MJ, "the walk did not go on");
		helper.succeed();
	}

	/** Both are in the game's tag of saplings, but only the sapling is a crop: the step counts, though nothing is cut. */
	@GameTest(padding = PADDING)
	public void pendingCellWithASaplingUsesEnergyAndOneWithAnAzaleaDoesNot(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		check(helper, pendingStep(helper, logger, Blocks.OAK_SAPLING) == STEP_MJ, "the sapling is no crop");
		helper.assertBlockPresent(Blocks.OAK_SAPLING, CROP.above());
		check(helper, pendingStep(helper, logger, Blocks.AZALEA) == 0.0F, "the azalea is a crop");
		helper.succeed();
	}

	/** Reloaded with the trunk half cut, it goes on with the log it had chosen, and its walk is where it was. */
	@GameTest(padding = PADDING)
	public void harvesterGoesOnAfterReload(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		check(helper, !saved(helper, logger).contains("Pending"), "a new logger saves a pending cell");
		column(helper, CROP, Blocks.OAK_LOG.defaultBlockState(), 4);
		workUntilFirstCut(helper, logger);
		HarvesterRule.Saved before = logger.rule().save();
		BlockPos top = CROP.above(3).subtract(MACHINE);
		check(helper, new HarvesterKind.Cell(top.getX(), top.getY(), top.getZ()).equals(before.pending()), "pending " + before.pending());
		check(helper, saved(helper, logger).contains("Pending"), "the pending cell is not saved");

		HarvesterBlockEntity loaded = reload(helper, MACHINE, HarvesterBlockEntity.class);
		check(helper, loaded != logger && before.equals(loaded.rule().save()), "loaded " + loaded.rule().save() + " instead of " + before);
		checkSlot(helper, loaded, 0, Items.OAK_LOG, 1);
		settle(helper, loaded);
		step(helper, loaded);
		helper.assertBlockPresent(Blocks.AIR, CROP.above(3));
		helper.assertBlockPresent(Blocks.OAK_LOG, CROP.above(2));
		pass(helper, loaded);
		checkSlot(helper, loaded, 0, Items.OAK_LOG, 4);
		helper.succeed();
	}

	@GameTest(padding = PADDING)
	public void brokenHarvesterSpillsItsEightSlots(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		for (int slot = 0; slot < HarvesterRule.SLOTS; slot++) {
			logger.setItem(slot, new ItemStack(Items.OAK_LOG, 2));
		}
		helper.destroyBlock(MACHINE);
		check(helper, lying(helper, Items.OAK_LOG) == 16, lying(helper, Items.OAK_LOG) + " logs on the ground");
		helper.succeed();
	}

	/** With no pipe, saplings go into a chest beside the logger, although only top and bottom give them to who pulls. */
	@GameTest(padding = PADDING)
	public void sideHopperGetsTheSaplingByPush(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		ChestBlockEntity chest = place(helper, MACHINE.west(), Blocks.CHEST, ChestBlockEntity.class);
		ChestBlockEntity below = place(helper, MACHINE.below(), Blocks.CHEST, ChestBlockEntity.class);
		drop(helper, CROP, Items.OAK_SAPLING, 3);
		step(helper, logger);
		check(helper, logger.isEmpty() && below.isEmpty(), "the sapling stayed, or went down");
		check(helper, count(chest, Items.OAK_SAPLING) == 3, count(chest, Items.OAK_SAPLING) + " saplings in the chest");
		logger.setItem(0, new ItemStack(Items.OAK_SAPLING));
		check(helper, extract(helper, logger, Direction.WEST, Items.OAK_SAPLING) == 0, "the west face gives saplings");
		helper.succeed();
	}

	@GameTest(padding = PADDING)
	public void sidedPipesSplitWindfallAndLogs(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		ItemPipeBlockEntity above = pipe(helper, MACHINE.above());
		ItemPipeBlockEntity beside = pipe(helper, MACHINE.east());
		logger.setItem(0, new ItemStack(Items.OAK_LOG, 5));
		drop(helper, CROP, Items.OAK_SAPLING, 3);
		step(helper, logger);
		check(helper, logger.isEmpty(), "something stayed in the logger");
		check(helper, held(above, Items.OAK_SAPLING) == 3 && held(above, Items.OAK_LOG) == 0, "the pipe above holds " + above.items());
		check(helper, held(beside, Items.OAK_LOG) == 5 && held(beside, Items.OAK_SAPLING) == 0, "the pipe beside holds " + beside.items());
		helper.succeed();
	}

	/** The hopper goes round the logs of the first slots; the side faces give the logs and nothing else. */
	@GameTest(padding = PADDING, maxTicks = 3 * HOPPER_TICKS)
	public void hopperBelowPullsOnlyWindfallFromTheLogger(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		logger.setItem(0, new ItemStack(Items.OAK_LOG, 2));
		logger.setItem(HarvesterRule.FIRST_WINDFALL_SLOT, new ItemStack(Items.OAK_SAPLING));
		for (Direction side : Direction.values()) {
			boolean end = side.getAxis() == Direction.Axis.Y;
			check(helper, extract(helper, logger, side, Items.OAK_LOG) == (end ? 0 : 2), "logs by " + side);
			check(helper, extract(helper, logger, side, Items.OAK_SAPLING) == (end ? 1 : 0), "saplings by " + side);
		}
		HopperBlockEntity hopper = place(helper, MACHINE.below(), Blocks.HOPPER, HopperBlockEntity.class);
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			check(helper, count(hopper, Items.OAK_SAPLING) == 1 && count(logger, Items.OAK_SAPLING) == 0, "the sapling was not pulled");
			check(helper, count(hopper, Items.OAK_LOG) == 0 && count(logger, Items.OAK_LOG) == 2, "a log was pulled");
			helper.succeed();
		});
	}

	/** Saplings too, which a combine does not pick up itself. */
	@GameTest(padding = PADDING)
	public void combineGivesEverySlotToEveryFace(GameTestHelper helper) {
		HarvesterBlockEntity combine = harvester(helper, HarvesterKind.COMBINE);
		Item[] held = {Items.WHEAT, Items.WHEAT_SEEDS, Items.OAK_LOG, Items.PUMPKIN, Items.OAK_SAPLING, Items.APPLE, Items.CACTUS, Items.MELON_SLICE};
		for (int slot = 0; slot < HarvesterRule.SLOTS; slot++) {
			combine.setItem(slot, new ItemStack(held[slot], 2));
		}
		for (Direction side : Direction.values()) {
			for (Item item : held) {
				check(helper, extract(helper, combine, side, item) == 2, item + " stays by " + side);
			}
		}
		helper.succeed();
	}

	@GameTest(padding = PADDING)
	public void nothingEntersAHarvester(GameTestHelper helper) {
		for (HarvesterKind kind : HarvesterKind.values()) {
			HarvesterBlockEntity harvester = harvester(helper, kind);
			// empty slots, and one with room for more of the same
			harvester.setItem(0, new ItemStack(Items.OAK_LOG));
			for (Direction side : Direction.values()) {
				for (Item item : new Item[] {Items.OAK_LOG, Items.OAK_SAPLING, Items.WHEAT, Ic2Resources.RUBBER_WOOD_ITEM}) {
					check(helper, StorageUtil.simulateInsert(slots(helper, harvester, side), ItemVariant.of(item), 1, null) == 0,
							kind + " takes " + item + " by " + side);
				}
			}
			harvester.clearContent();
		}
		helper.succeed();
	}

	/**
	 * A planter takes saplings from a pipe and runs on MJ, and for that the harvester passes it over.
	 * The fermenter does both too, and stands for it here.
	 */
	@GameTest(padding = PADDING)
	public void harvesterBesideAPlanterNeverFeedsIt(GameTestHelper helper) {
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		FermenterBlockEntity neighbour = place(helper, MACHINE.west(), ForestryBrewing.FERMENTER, FermenterBlockEntity.class);
		Storage<ItemVariant> slots = Objects.requireNonNull(ItemStorage.SIDED.find(helper.getLevel(), neighbour.getBlockPos(), Direction.EAST));
		check(helper, StorageUtil.simulateInsert(slots, ItemVariant.of(Items.OAK_SAPLING), 1, null) == 1, "the neighbour refuses saplings");
		drop(helper, CROP, Items.OAK_SAPLING, 3);
		step(helper, logger);
		check(helper, neighbour.isEmpty() && count(logger, Items.OAK_SAPLING) == 3, "the neighbour was fed");
		ChestBlockEntity chest = place(helper, MACHINE.south(), Blocks.CHEST, ChestBlockEntity.class);
		step(helper, logger);
		check(helper, neighbour.isEmpty() && count(chest, Items.OAK_SAPLING) == 3, "the chest after it was not used");
		helper.succeed();
	}

	private static Storage<ItemVariant> slots(GameTestHelper helper, HarvesterBlockEntity harvester, Direction side) {
		return Objects.requireNonNull(ItemStorage.SIDED.find(helper.getLevel(), harvester.getBlockPos(), side));
	}

	/** How many of {@code item} the face would give; nothing leaves. */
	private static long extract(GameTestHelper helper, HarvesterBlockEntity harvester, Direction side, Item item) {
		return StorageUtil.simulateExtract(slots(helper, harvester, side), ItemVariant.of(item), Long.MAX_VALUE, null);
	}

	private static ItemPipeBlockEntity pipe(GameTestHelper helper, BlockPos pos) {
		ForestryFarmKit.pipe(helper, pos);
		return helper.getBlockEntity(pos, ItemPipeBlockEntity.class);
	}

	private static int held(ItemPipeBlockEntity pipe, Item item) {
		return pipe.items().stream().filter(travelling -> travelling.stack().is(item)).mapToInt(travelling -> travelling.stack().getCount()).sum();
	}

	private static HarvesterBlockEntity harvester(GameTestHelper helper, HarvesterKind kind) {
		HarvesterBlockEntity harvester = place(helper, MACHINE, ForestryHarvesters.block(kind), HarvesterBlockEntity.class);
		settle(helper, harvester);
		return harvester;
	}

	/** One run of the machine's own ticker. */
	private static void tick(GameTestHelper helper, HarvesterBlockEntity harvester) {
		ServerLevel level = helper.getLevel();
		BlockState state = harvester.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(level, harvester.getType());
		Objects.requireNonNull(ticker).tick(level, harvester.getBlockPos(), state, harvester);
	}

	/** Takes the loss of the MJ store that is due now, so that the next ticks of this game tick lose none. */
	private static void settle(GameTestHelper helper, HarvesterBlockEntity harvester) {
		harvester.mj().setStored(0.0F);
		tick(helper, harvester);
	}

	/** One tick with a full MJ store, which is then emptied; the MJ the tick used. */
	private static float step(GameTestHelper helper, HarvesterBlockEntity harvester) {
		harvester.mj().setStored(harvester.mj().capacity());
		tick(helper, harvester);
		float used = harvester.mj().capacity() - harvester.mj().stored();
		harvester.mj().setStored(0.0F);
		return used;
	}

	/** Steps until something is in a slot. */
	private static void workUntilFirstCut(GameTestHelper helper, HarvesterBlockEntity harvester) {
		for (int steps = 0; steps < MANY_STEPS && harvester.isEmpty(); steps++) {
			step(helper, harvester);
		}
		check(helper, !harvester.isEmpty(), "nothing was cut");
	}

	/** Steps until the walk is back at the start of the area. */
	private static void pass(GameTestHelper helper, HarvesterBlockEntity harvester) {
		for (int steps = 0; steps < MANY_STEPS; steps++) {
			step(helper, harvester);
			if (START.equals(harvester.rule().save())) {
				return;
			}
		}
		check(helper, false, "the area did not end: " + harvester.rule().save());
	}

	/** Cuts the lower of two logs, puts {@code block} in the place of the upper one and looks at it; the MJ that used. */
	private static float pendingStep(GameTestHelper helper, HarvesterBlockEntity logger, Block block) {
		logger.clearContent();
		logger.rule().load(START);
		// before its ground changes, so that a plant of an earlier call does not pop off as an item
		helper.setBlock(CROP.above(), Blocks.AIR);
		column(helper, CROP, Blocks.OAK_LOG.defaultBlockState(), 2);
		workUntilFirstCut(helper, logger);
		check(helper, logger.rule().save().pending() != null, "no pending cell");
		helper.setBlock(CROP, Blocks.DIRT);
		helper.setBlock(CROP.above(), block);
		return step(helper, logger);
	}

	private static CompoundTag saved(GameTestHelper helper, HarvesterBlockEntity harvester) {
		return harvester.saveWithFullMetadata(helper.getLevel().registryAccess());
	}

	private static void column(GameTestHelper helper, BlockPos bottom, BlockState block, int height) {
		for (int dy = 0; dy < height; dy++) {
			helper.setBlock(bottom.above(dy), block);
		}
	}

	/** How many of {@code block} stand on each other from {@code bottom} up. */
	private static int height(GameTestHelper helper, BlockPos bottom, Block block) {
		int height = 0;
		while (helper.getBlockState(bottom.above(height)).is(block)) {
			height++;
		}
		return height;
	}

	private static void drop(GameTestHelper helper, BlockPos pos, Item item, int count) {
		helper.spawnItem(item, Vec3.atBottomCenterOf(pos)).setItem(new ItemStack(item, count));
	}

	private static void checkSlot(GameTestHelper helper, HarvesterBlockEntity harvester, int slot, Item item, int count) {
		ItemStack stack = harvester.getItem(slot);
		check(helper, stack.is(item) && stack.getCount() == count, "slot " + slot + " holds " + stack);
	}
}
