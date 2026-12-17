package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.ForestryFarmKit.check;
import static com.goodoldtimes.gametest.ForestryFarmKit.count;
import static com.goodoldtimes.gametest.ForestryFarmKit.lying;
import static com.goodoldtimes.gametest.ForestryFarmKit.place;
import static com.goodoldtimes.gametest.ForestryFarmKit.reload;

import java.util.Objects;

import com.goodoldtimes.forestry.BogEarthBlock;
import com.goodoldtimes.forestry.ForestryHarvesters;
import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.HarvesterBlockEntity;
import com.goodoldtimes.forestry.cultivation.AreaCursor;
import com.goodoldtimes.forestry.cultivation.HarvesterKind;
import com.goodoldtimes.forestry.cultivation.HarvesterRule;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.RubberWoodBlock;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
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
