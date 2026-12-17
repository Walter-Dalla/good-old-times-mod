package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.ForestryFarmKit.blocksOnPlot;
import static com.goodoldtimes.gametest.ForestryFarmKit.check;
import static com.goodoldtimes.gametest.ForestryFarmKit.clearPlot;
import static com.goodoldtimes.gametest.ForestryFarmKit.count;
import static com.goodoldtimes.gametest.ForestryFarmKit.lying;
import static com.goodoldtimes.gametest.ForestryFarmKit.lyingOnPlot;
import static com.goodoldtimes.gametest.ForestryFarmKit.place;
import static com.goodoldtimes.gametest.ForestryFarmKit.reload;
import static com.goodoldtimes.gametest.ForestryFarmKit.removePlot;
import static com.goodoldtimes.gametest.ForestryFarmKit.step;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.forestry.BottlerBlockEntity;
import com.goodoldtimes.forestry.FarmGrowth;
import com.goodoldtimes.forestry.FarmOutput;
import com.goodoldtimes.forestry.ForesterBlockEntity;
import com.goodoldtimes.forestry.ForestryBottling;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryHarvesters;
import com.goodoldtimes.forestry.ForestryMills;
import com.goodoldtimes.forestry.ForestryPlanters;
import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.ForestrySoil;
import com.goodoldtimes.forestry.GermlingBlock;
import com.goodoldtimes.forestry.HarvesterBlockEntity;
import com.goodoldtimes.forestry.HumusBlock;
import com.goodoldtimes.forestry.PlanterBlockEntity;
import com.goodoldtimes.forestry.cultivation.AreaCursor;
import com.goodoldtimes.forestry.cultivation.FarmOutputRule;
import com.goodoldtimes.forestry.cultivation.HarvesterKind;
import com.goodoldtimes.forestry.cultivation.HarvesterRule;
import com.goodoldtimes.forestry.cultivation.PlanterKind;
import com.goodoldtimes.forestry.cultivation.PlanterRule;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.RubberWoodBlock;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of Forestry's farm soils (humus, bog earth) and of the whole farm flow from planter to harvester.
 */
public final class ForestryFarmGameTests {
	/** The germling under test, with three blocks free on every side. */
	private static final BlockPos GERMLING = new BlockPos(4, 2, 4);
	private static final BlockPos GROUND = GERMLING.below();
	/** Where the machine that sends its output would be. */
	private static final BlockPos MACHINE = new BlockPos(3, 3, 3);
	/** Ticks the light engine is given to follow the blocks placed. */
	private static final int LIGHT_TICKS = 10;
	/** Random ticks after which a draw of one in 70 has come three times, but for one case in more than 10^20. */
	private static final int MANY_TICKS = 5000;
	/** Least and most trunk blocks of a farm tree. */
	private static final int SHORTEST = 4;
	private static final int TALLEST = 6;

	/** The plots: the planter in the middle, the harvester two blocks east of it, with room for its pipe and chest. */
	private static final BlockPos PLANTER = ForestryFarmKit.PLOT_CENTRE;
	private static final BlockPos HARVESTER = PLANTER.east(2);
	/** More steps than a planter needs for its whole plot, or a harvester for a pass that cuts all of it. */
	private static final int MANY_STEPS = 1000;
	/** Soil cells and plants of an arboretum. */
	private static final int RING_SOIL = 88;
	private static final int RING_PLANTS = 44;
	/** Soil cells of a farm. */
	private static final int FIELD_SOIL = 128;
	/** Ticks a pipe is given to bring the logs to the chest at its end. */
	private static final int PIPE_TICKS = 400;
	/** The work of a harvester at the start of a pass. */
	private static final HarvesterRule.Saved START = new HarvesterRule.Saved(new AreaCursor.Saved(0, 0, 0, false), null);

	@GameTest(skyAccess = true)
	public void humusUnderAFarmTreeBecomesSand(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, false);
		boneMeal(helper, 1);
		helper.assertBlockPresent(Blocks.SAND, GROUND);
		int height = trunk(helper, Blocks.OAK_LOG);
		check(helper, height >= SHORTEST && height <= TALLEST, "trunk of " + height);
		BlockPos crown = GERMLING.above(height);
		for (BlockPos leaf : new BlockPos[] {crown, crown.north(), crown.below().west(), crown.below(2).east(2), crown.below(3).south(2)}) {
			helper.assertBlockPresent(Blocks.OAK_LEAVES, leaf);
			check(helper, helper.getBlockState(leaf).getValue(LeavesBlock.DISTANCE) < LeavesBlock.DECAY_DISTANCE, "a leaf may decay at " + leaf);
		}
		check(helper, lying(helper, Items.OAK_SAPLING) == 0, "the germling dropped its sapling");
		helper.succeed();
	}

	/** The tick of a mature germling in the light grows it, without bone meal. */
	@GameTest(skyAccess = true)
	public void matureGermlingGrowsOnItsTick(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, true);
		helper.setBlock(GERMLING.east(2), Blocks.GLOWSTONE);
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			for (int i = 0; i < MANY_TICKS && helper.getBlockState(GERMLING).is(ForestrySoil.SAPLING_GERMLING); i++) {
				helper.randomTick(GERMLING);
			}
			helper.assertBlockPresent(Blocks.OAK_LOG, GERMLING);
			helper.assertBlockPresent(Blocks.SAND, GROUND);
			helper.succeed();
		});
	}

	@GameTest(skyAccess = true)
	public void failedGrowthMakesTheGermlingImmature(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, true);
		helper.setBlock(GERMLING.above(), Blocks.STONE);
		boneMeal(helper, 1);
		checkImmature(helper, ForestrySoil.SAPLING_GERMLING);
		helper.assertBlockPresent(ForestrySoil.HUMUS, GROUND);
		helper.succeed();
	}

	@GameTest(skyAccess = true)
	public void failedBoneMealIsNotSpent(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, true);
		helper.setBlock(GERMLING.above(), Blocks.STONE);
		int left = boneMeal(helper, 3);
		check(helper, left == 3, left + " bone meal left");
		helper.succeed();
	}

	@GameTest(skyAccess = true)
	public void boneMealThatGrowsSpendsOne(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, false);
		int left = boneMeal(helper, 3);
		helper.assertBlockPresent(Blocks.OAK_LOG, GERMLING);
		check(helper, left == 2, left + " bone meal left");
		helper.succeed();
	}

	/** The cell beside the fourth trunk block has leaves in a tree of any height. */
	@GameTest(skyAccess = true)
	public void spruceLeavesInTheCanopyStayAndAcaciaLeavesBlockTheTree(GameTestHelper helper) {
		BlockPos leaf = GERMLING.above(3).east();
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING, true);
		helper.setBlock(leaf, Blocks.ACACIA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		boneMeal(helper, 1);
		checkImmature(helper, ForestrySoil.SAPLING_GERMLING);
		helper.setBlock(leaf, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		boneMeal(helper, 1);
		helper.assertBlockPresent(Blocks.OAK_LOG, GERMLING);
		helper.assertBlockPresent(Blocks.SPRUCE_LEAVES, leaf);
		helper.assertBlockPresent(Blocks.OAK_LEAVES, GERMLING.above(3).west());
		helper.succeed();
	}

	/** A block on the corner of the 7 x 7 one layer up stops it; one beside its foot does not. */
	@GameTest(skyAccess = true)
	public void mushroomNeedsSevenBySeven(GameTestHelper helper) {
		BlockPos corner = GERMLING.offset(-3, 1, 3);
		plant(helper, Blocks.MYCELIUM, ForestrySoil.MUSHROOM_GERMLING, true);
		helper.setBlock(GERMLING.east(), Blocks.STONE);
		helper.setBlock(corner, Blocks.STONE);
		boneMeal(helper, 1);
		checkImmature(helper, ForestrySoil.MUSHROOM_GERMLING);
		helper.setBlock(corner, Blocks.AIR);
		boneMeal(helper, 1);
		helper.assertBlockPresent(Blocks.MUSHROOM_STEM, GERMLING);
		helper.assertBlockPresent(Blocks.MUSHROOM_STEM, GERMLING.above());
		helper.assertBlockPresent(Blocks.DIRT, GROUND);
		BlockPos middle = GERMLING.above(2);
		BlockState top = helper.getBlockState(middle);
		check(helper, top.is(Blocks.BROWN_MUSHROOM_BLOCK) || top.is(Blocks.RED_MUSHROOM_BLOCK), "the cap is " + top);
		BlockState side = helper.getBlockState(middle.north());
		check(helper, side.is(top.getBlock()) && side.getValue(HugeMushroomBlock.UP) && side.getValue(HugeMushroomBlock.NORTH),
				"no skin outside " + side);
		// only the red one has a ring around the stem
		check(helper, helper.getBlockState(GERMLING.above().north()).is(Blocks.RED_MUSHROOM_BLOCK) == top.is(Blocks.RED_MUSHROOM_BLOCK),
				"the ring of " + top);
		helper.succeed();
	}

	/** Twenty trees: every trunk block is bare or has a wet hole, at most three to a tree. */
	@GameTest(skyAccess = true)
	public void rubberGermlingGrowsRubberWoodWithNoResinOutsideItsHoles(GameTestHelper helper) {
		int bare = 0;
		int wet = 0;
		for (int tree = 0; tree < 20; tree++) {
			clear(helper);
			plant(helper, ForestrySoil.HUMUS, ForestrySoil.RUBBER_GERMLING, false);
			boneMeal(helper, 1);
			helper.assertBlockPresent(Blocks.SAND, GROUND);
			int height = trunk(helper, Ic2Resources.RUBBER_WOOD);
			check(helper, height >= SHORTEST && height <= TALLEST, "trunk of " + height);
			helper.assertBlockPresent(Ic2Resources.RUBBER_LEAVES, GERMLING.above(height));
			int holes = 0;
			for (int dy = 0; dy < height; dy++) {
				RubberWoodBlock.Resin resin = helper.getBlockState(GERMLING.above(dy)).getValue(RubberWoodBlock.RESIN);
				if (resin == RubberWoodBlock.Resin.WET) {
					holes++;
				} else {
					check(helper, resin == RubberWoodBlock.Resin.NONE, "a trunk block is " + resin);
					bare++;
				}
			}
			check(helper, holes <= 3, holes + " holes");
			wet += holes;
		}
		check(helper, bare > 0 && wet > 0, bare + " bare blocks and " + wet + " holes in twenty trees");
		helper.succeed();
	}

	/** Walled in: its own ticks leave it there, a change beside it drops one mushroom. */
	@GameTest
	public void mushroomGermlingFallsInTheDarkWhenANeighbourChanges(GameTestHelper helper) {
		helper.setBlock(GROUND, ForestrySoil.HUMUS);
		helper.setBlock(GERMLING.above(), Blocks.STONE);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(GERMLING.relative(side), Blocks.STONE);
		}
		// last, so that no wall is the change that drops it
		helper.setBlock(GERMLING, ForestrySoil.MUSHROOM_GERMLING);
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			for (int i = 0; i < 200; i++) {
				helper.randomTick(GERMLING);
			}
			helper.assertBlockPresent(ForestrySoil.MUSHROOM_GERMLING, GERMLING);
			helper.setBlock(GERMLING.north(), Blocks.COBBLESTONE);
			helper.assertBlockPresent(Blocks.AIR, GERMLING);
			int mushrooms = lying(helper, Items.BROWN_MUSHROOM) + lying(helper, Items.RED_MUSHROOM);
			check(helper, mushrooms == 1, mushrooms + " mushrooms on the ground");
			helper.succeed();
		});
	}

	@GameTest(skyAccess = true)
	public void germlingStandsOnHumusBogEarthAndMycelium(GameTestHelper helper) {
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			for (GermlingBlock germling : germlings()) {
				for (Block ground : new Block[] {ForestrySoil.HUMUS, ForestryResources.BOG_EARTH, Blocks.MYCELIUM}) {
					check(helper, stands(helper, germling, ground), germling + " falls on " + ground);
				}
				for (Block ground : new Block[] {Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.SAND}) {
					check(helper, !stands(helper, germling, ground), germling + " stands on " + ground);
				}
			}
			helper.succeed();
		});
	}

	@GameTest(skyAccess = true)
	public void treeGermlingOnBogEarthGrowsAndLeavesSand(GameTestHelper helper) {
		plant(helper, ForestryResources.BOG_EARTH, ForestrySoil.SAPLING_GERMLING, false);
		boneMeal(helper, 1);
		helper.assertBlockPresent(Blocks.OAK_LOG, GERMLING);
		helper.assertBlockPresent(Blocks.SAND, GROUND);
		helper.succeed();
	}

	@GameTest(skyAccess = true)
	public void mushroomGermlingOnHumusNeverGrows(GameTestHelper helper) {
		plant(helper, ForestrySoil.HUMUS, ForestrySoil.MUSHROOM_GERMLING, true);
		int left = boneMeal(helper, 1);
		check(helper, left == 1, "the bone meal was spent");
		checkImmature(helper, ForestrySoil.MUSHROOM_GERMLING);
		helper.assertBlockPresent(ForestrySoil.HUMUS, GROUND);
		helper.succeed();
	}

	@GameTest
	public void humusBesideALogDegradesAndUnderItDoesNot(GameTestHelper helper) {
		BlockPos beside = GROUND.east();
		helper.setBlock(beside.below(), Blocks.STONE);
		helper.setBlock(GROUND, ForestrySoil.HUMUS);
		helper.setBlock(beside, ForestrySoil.HUMUS);
		helper.setBlock(GERMLING, Blocks.OAK_LOG);
		for (int i = 0; i < MANY_TICKS; i++) {
			helper.randomTick(GROUND);
			if (helper.getBlockState(beside).is(ForestrySoil.HUMUS)) {
				helper.randomTick(beside);
			}
		}
		helper.assertBlockPresent(ForestrySoil.HUMUS, GROUND);
		helper.assertBlockProperty(GROUND, HumusBlock.GRADE, 0);
		helper.assertBlockPresent(Blocks.SAND, beside);
		helper.succeed();
	}

	/** The azalea is in the game's sapling tag, but it is a bush: it does not wear the humus. */
	@GameTest
	public void humusBesideASaplingDegradesAndBesideAnAzaleaDoesNot(GameTestHelper helper) {
		BlockPos beside = GROUND.east();
		helper.setBlock(beside.below(), Blocks.STONE);
		helper.setBlock(GROUND, Blocks.DIRT);
		helper.setBlock(beside, ForestrySoil.HUMUS);
		helper.setBlock(GERMLING, Blocks.AZALEA);
		for (int i = 0; i < MANY_TICKS; i++) {
			helper.randomTick(beside);
		}
		helper.assertBlockProperty(beside, HumusBlock.GRADE, 0);
		helper.setBlock(GERMLING, Blocks.OAK_SAPLING);
		for (int i = 0; i < MANY_TICKS && helper.getBlockState(beside).is(ForestrySoil.HUMUS); i++) {
			helper.randomTick(beside);
		}
		helper.assertBlockPresent(Blocks.SAND, beside);
		helper.succeed();
	}

	/** The units of a stack go one by one into the pipe; the chest on the other side gets none. */
	@GameTest
	public void outputPrefersAPipeAndLeavesTheChestEmpty(GameTestHelper helper) {
		ChestBlockEntity chest = chest(helper, machine(helper).west());
		ItemPipeBlockEntity pipe = pipe(helper, MACHINE.east());
		ItemStack sent = new ItemStack(Items.COBBLESTONE, 5);
		ItemStack left = push(helper, sent, FarmOutputRule.Source.HARVESTER_ANY);
		check(helper, left.isEmpty(), left + " left");
		check(helper, sent.getCount() == 5, "the caller's stack became " + sent);
		check(helper, pipe.items().size() == 5 && held(pipe) == 5, "the pipe holds " + pipe.items().size() + " stacks of " + held(pipe));
		check(helper, count(chest, Items.COBBLESTONE) == 0, "the chest got some");
		helper.succeed();
	}

	/** The west chest before the east one, which only gets what no longer fits. */
	@GameTest
	public void outputGivesTheWholeStackToTheFirstSideChest(GameTestHelper helper) {
		ChestBlockEntity west = chest(helper, machine(helper).west());
		ChestBlockEntity east = chest(helper, MACHINE.east());
		ItemStack sent = new ItemStack(Items.COBBLESTONE, 64);
		check(helper, push(helper, sent, FarmOutputRule.Source.HARVESTER_SIDED_WINDFALL).isEmpty(), "some left");
		check(helper, count(west, Items.COBBLESTONE) == 64, "the west chest holds " + count(west, Items.COBBLESTONE));
		check(helper, count(east, Items.COBBLESTONE) == 0, "the east chest holds " + count(east, Items.COBBLESTONE));
		for (int slot = 0; slot < west.getContainerSize(); slot++) {
			west.setItem(slot, new ItemStack(Items.COBBLESTONE, slot == 0 ? 54 : 64));
		}
		check(helper, push(helper, sent, FarmOutputRule.Source.PLANTER_WASTE).isEmpty(), "some left with the west chest full");
		check(helper, count(east, Items.COBBLESTONE) == 54, "the east chest holds " + count(east, Items.COBBLESTONE));
		helper.succeed();
	}

	@GameTest
	public void outputNeverUsesAChestAboveOrBelow(GameTestHelper helper) {
		ChestBlockEntity above = chest(helper, machine(helper).above());
		ChestBlockEntity below = chest(helper, MACHINE.below());
		for (FarmOutputRule.Source source : FarmOutputRule.Source.values()) {
			ItemStack left = push(helper, new ItemStack(Items.COBBLESTONE, 5), source);
			check(helper, left.is(Items.COBBLESTONE) && left.getCount() == 5, left + " left of " + source);
		}
		check(helper, above.isEmpty() && below.isEmpty(), "a chest above or below got some");
		helper.succeed();
	}

	/** Empty cans, which the bottler takes from anything else on that face. */
	@GameTest
	public void outputSkipsANeighbourThatReceivesEnergy(GameTestHelper helper) {
		BottlerBlockEntity bottler = place(helper, machine(helper).west(), ForestryBottling.BOTTLER, BottlerBlockEntity.class);
		ItemStack cans = new ItemStack(ForestryContainers.CAN, 5);
		Storage<ItemVariant> slots = ItemStorage.SIDED.find(helper.getLevel(), bottler.getBlockPos(), Direction.EAST);
		check(helper, slots != null && StorageUtil.simulateInsert(slots, ItemVariant.of(cans), 5, null) == 5, "the bottler refuses cans");
		ItemStack left = push(helper, cans, FarmOutputRule.Source.HARVESTER_ANY);
		check(helper, left.getCount() == 5, left + " left");
		check(helper, bottler.isEmpty(), "the bottler got some");
		helper.succeed();
	}

	/** Windfall of a side sensitive harvester uses no side pipe, nor the chest beside it; what was cut does. */
	@GameTest
	public void sidedWindfallIgnoresASidePipe(GameTestHelper helper) {
		ChestBlockEntity chest = chest(helper, machine(helper).east());
		ItemPipeBlockEntity side = pipe(helper, MACHINE.west());
		ItemStack windfall = new ItemStack(Items.OAK_SAPLING, 5);
		ItemStack left = push(helper, windfall, FarmOutputRule.Source.HARVESTER_SIDED_WINDFALL);
		check(helper, left.is(Items.OAK_SAPLING) && left.getCount() == 5, left + " left");
		check(helper, side.items().isEmpty() && chest.isEmpty(), "the windfall left by a side");
		ItemPipeBlockEntity top = pipe(helper, MACHINE.above());
		check(helper, push(helper, windfall, FarmOutputRule.Source.HARVESTER_SIDED_WINDFALL).isEmpty(), "the pipe above was not used");
		check(helper, held(top) == 5 && side.items().isEmpty(), "the pipe above holds " + held(top));
		check(helper, push(helper, new ItemStack(Items.OAK_LOG, 3), FarmOutputRule.Source.HARVESTER_SIDED_PRODUCT).isEmpty(), "logs left");
		check(helper, held(side) == 3 && held(top) == 5, "the side pipe holds " + held(side));
		helper.succeed();
	}

	/** The kit's reload gives a new block entity with what the old one held, and spills nothing. */
	@GameTest
	public void reloadedMachineKeepsItsSlotsAndEnergy(GameTestHelper helper) {
		BottlerBlockEntity old = place(helper, MACHINE, ForestryBottling.BOTTLER, BottlerBlockEntity.class);
		old.setItem(0, new ItemStack(ForestryContainers.CAN, 7));
		old.mj().setStored(12.5F);
		int held = count(old, ForestryContainers.CAN);
		BottlerBlockEntity loaded = reload(helper, MACHINE, BottlerBlockEntity.class);
		check(helper, loaded != old && old.isRemoved() && !loaded.isRemoved(), "the block entity was not replaced");
		check(helper, held == 7 && count(loaded, ForestryContainers.CAN) == 7, "cans " + count(loaded, ForestryContainers.CAN));
		check(helper, loaded.mj().stored() == 12.5F, "MJ " + loaded.mj().stored());
		check(helper, lying(helper, ForestryContainers.CAN) == 0, "the old machine spilled");
		helper.succeed();
	}

	/**
	 * The unit the pipe refuses is the last one offered, so the rest of the stack stays where it was, and the
	 * chest gets none of it. The next stack of a machine has its own turn.
	 */
	@GameTest
	public void pipeThatRefusesPartOfAStackEndsItsTurn(GameTestHelper helper) {
		ChestBlockEntity chest = chest(helper, machine(helper).west());
		NarrowPipe pipe = narrowPipe(helper, MACHINE.east(), 3);
		ItemStack sent = new ItemStack(Items.COBBLESTONE, 10);
		ItemStack left = push(helper, sent, FarmOutputRule.Source.HARVESTER_ANY);
		check(helper, left.is(Items.COBBLESTONE) && left.getCount() == 7, left + " left");
		check(helper, held(pipe) == 3 && pipe.refused == 1, "the pipe holds " + held(pipe) + " and refused " + pipe.refused);
		check(helper, chest.isEmpty(), "the chest got some");

		HarvesterBlockEntity combine = place(helper, MACHINE, ForestryHarvesters.block(HarvesterKind.COMBINE), HarvesterBlockEntity.class);
		pipe = narrowPipe(helper, MACHINE.east(), 3);
		combine.setItem(0, new ItemStack(Items.WHEAT, 10));
		combine.setItem(1, new ItemStack(Items.WHEAT_SEEDS, 5));
		combine.rule().load(START);
		step(helper, combine);
		check(helper, count(combine, Items.WHEAT) == 7 && count(combine, Items.WHEAT_SEEDS) == 5,
				"the combine keeps " + combine.getItem(0) + " and " + combine.getItem(1));
		check(helper, held(pipe) == 3 && pipe.refused == 2, "the pipe holds " + held(pipe) + " and refused " + pipe.refused);
		check(helper, chest.isEmpty() && lying(helper, Items.WHEAT) + lying(helper, Items.WHEAT_SEEDS) == 0, "some went elsewhere");
		helper.succeed();
	}

	/**
	 * Round after round until every sapling planted was a tree: those beside a tree only find room when it
	 * is gone. The pipe beside the logger takes the logs; the saplings, which no side gives, stay in it.
	 */
	@GameTest(skyAccess = true, padding = ForestryFarmKit.PLOT_PADDING, maxTicks = PIPE_TICKS)
	public void arboretumAndLoggerRunAnOakCycle(GameTestHelper helper) {
		clearPlot(helper);
		BlockPos inTheWay = PLANTER.offset(-6, 1, -6);
		helper.setBlock(inTheWay, Blocks.STONE);
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		ItemPipeBlockEntity pipe = pipe(helper, HARVESTER.east());
		ChestBlockEntity chest = chest(helper, HARVESTER.east(2));
		PlanterBlockEntity arboretum = plantRing(helper, Items.OAK_SAPLING, RING_PLANTS, ForestrySoil.SAPLING_GERMLING);
		check(helper, lyingOnPlot(helper, Items.COBBLESTONE) == 1, "the stone in the way was not cleared");
		check(helper, arboretum.isEmpty(), "the arboretum keeps humus or saplings");

		int logs = growAndCut(helper, logger, ForestrySoil.SAPLING_GERMLING, Blocks.OAK_LOG, RING_PLANTS);
		check(helper, count(logger, Items.OAK_LOG) + held(pipe) == logs, held(pipe) + " of " + logs + " logs in the pipe");
		collectFromTheLeaves(helper, logger, Blocks.OAK_LEAVES, Items.OAK_SAPLING);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, count(chest, Items.OAK_LOG) == logs, count(chest, Items.OAK_LOG) + " of " + logs + " logs in the chest"))
				.thenExecute(() -> {
					check(helper, count(logger, Items.OAK_LOG) == 0 && count(chest, Items.OAK_SAPLING) == 0, "the logger gave the wrong items");
					removePlot(helper);
				})
				.thenSucceed();
	}

	/** The resin comes from the ground, where a treetap mill throws it: cutting the trees gives none. */
	@GameTest(skyAccess = true, padding = ForestryFarmKit.PLOT_PADDING)
	public void arboretumAndLoggerRunARubberCycle(GameTestHelper helper) {
		int trees = 20;
		clearPlot(helper);
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		plantRing(helper, Ic2Resources.RUBBER_SAPLING_ITEM, trees, ForestrySoil.RUBBER_GERMLING);

		int wood = growAndCut(helper, logger, ForestrySoil.RUBBER_GERMLING, Ic2Resources.RUBBER_WOOD, trees);
		check(helper, held(logger, 0, Ic2Resources.RUBBER_WOOD_ITEM) == wood,
				held(logger, 0, Ic2Resources.RUBBER_WOOD_ITEM) + " of " + wood + " rubber wood among the products");
		check(helper, count(logger, Ic2Resources.STICKY_RESIN) + lyingOnPlot(helper, Ic2Resources.STICKY_RESIN) == 0, "a cut gave resin");
		collectFromTheLeaves(helper, logger, Ic2Resources.RUBBER_LEAVES, Ic2Resources.RUBBER_SAPLING_ITEM);

		helper.spawnItem(Ic2Resources.STICKY_RESIN, Vec3.atBottomCenterOf(PLANTER.offset(-6, 1, 0))).setItem(new ItemStack(Ic2Resources.STICKY_RESIN, 3));
		step(helper, logger);
		check(helper, held(logger, HarvesterRule.FIRST_WINDFALL_SLOT, Ic2Resources.STICKY_RESIN) == 3
				&& lyingOnPlot(helper, Ic2Resources.STICKY_RESIN) == 0, "the resin was not collected");
		removePlot(helper);
		helper.succeed();
	}

	/** As much wheat as was planted, and its seeds; the plot is farmland and water again, ready for the next seeds. */
	@GameTest(skyAccess = true, padding = ForestryFarmKit.PLOT_PADDING)
	public void farmAndCombineRunAWheatCycle(GameTestHelper helper) {
		int plants = 64;
		clearPlot(helper);
		HarvesterBlockEntity combine = harvester(helper, HarvesterKind.COMBINE);
		PlanterBlockEntity farm = place(helper, PLANTER, ForestryPlanters.block(PlanterKind.FORESTRY_FARM), PlanterBlockEntity.class);
		farm.setItem(0, new ItemStack(Items.DIRT, 64));
		farm.setItem(1, new ItemStack(Items.DIRT, 64));
		farm.setItem(PlanterRule.FIRST_GERMLING_SLOT, new ItemStack(Items.WHEAT_SEEDS, plants));
		steps(helper, farm, MANY_STEPS);
		int farmland = blocksOnPlot(helper, state -> state.is(Blocks.FARMLAND)).size();
		int water = blocksOnPlot(helper, state -> state.is(Blocks.WATER)).size();
		List<BlockPos> wheat = blocksOnPlot(helper, state -> state.is(Blocks.WHEAT));
		check(helper, farmland == FIELD_SOIL && water == 16 && wheat.size() == plants,
				farmland + " farmland, " + water + " water and " + wheat.size() + " wheat");
		check(helper, farm.isEmpty(), "the farm keeps dirt or seeds");

		pass(helper, combine);
		check(helper, combine.isEmpty(), "the combine cut young wheat");
		wheat.forEach(pos -> helper.setBlock(pos, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE)));
		pass(helper, combine);
		check(helper, blocksOnPlot(helper, state -> state.is(Blocks.WHEAT)).isEmpty(), "some wheat stands");
		check(helper, count(combine, Items.WHEAT) == plants, count(combine, Items.WHEAT) + " wheat in the combine");
		check(helper, count(combine, Items.WHEAT_SEEDS) > 0, "no seeds in the combine");
		check(helper, lyingOnPlot(helper, Items.WHEAT) + lyingOnPlot(helper, Items.WHEAT_SEEDS) == 0, "some lie on the ground");
		check(helper, blocksOnPlot(helper, state -> state.is(Blocks.FARMLAND)).size() == FIELD_SOIL, "the combine spoiled the farmland");
		removePlot(helper);
		helper.succeed();
	}

	/** One step each in turn, the first of the two changing, so that each finds trunks the other has begun. */
	@GameTest(padding = ForestryFarmKit.PLOT_PADDING)
	public void twoLoggersOnOnePlotLoseAndDoubleNothing(GameTestHelper helper) {
		int height = 5;
		int planted = 8 * height;
		clearPlot(helper);
		HarvesterBlockEntity west = place(helper, PLANTER.west(4), ForestryHarvesters.block(HarvesterKind.LOGGER), HarvesterBlockEntity.class);
		HarvesterBlockEntity east = place(helper, PLANTER.east(5), ForestryHarvesters.block(HarvesterKind.LOGGER), HarvesterBlockEntity.class);
		for (int tree = 0; tree < 8; tree++) {
			for (int dy = 0; dy < height; dy++) {
				helper.setBlock(PLANTER.offset(tree - 3, dy, 3), Blocks.OAK_LOG);
			}
		}
		int standing = planted;
		for (int round = 0; round < MANY_STEPS && standing > 0; round++) {
			step(helper, round % 2 == 0 ? west : east);
			checkLogs(helper, west, east, planted);
			step(helper, round % 2 == 0 ? east : west);
			standing = checkLogs(helper, west, east, planted);
		}
		check(helper, standing == 0, standing + " logs stand");
		check(helper, !west.isEmpty() && !east.isEmpty(), "only one of the loggers worked");
		pass(helper, west);
		pass(helper, east);
		checkLogs(helper, west, east, planted);
		removePlot(helper);
		helper.succeed();
	}

	/** The harvester is on the side a planter tries first, and the sand it digs up goes past it. */
	@GameTest(padding = ForestryFarmKit.PLOT_PADDING)
	public void planterBetweenAHarvesterAndAChestSendsWasteOnlyToTheChest(GameTestHelper helper) {
		int dug = 5;
		clearPlot(helper);
		PlanterBlockEntity arboretum = clearedArboretum(helper);
		HarvesterBlockEntity logger = place(helper, PLANTER.west(), ForestryHarvesters.block(HarvesterKind.LOGGER), HarvesterBlockEntity.class);
		ChestBlockEntity chest = chest(helper, PLANTER.east());
		for (int cell = 0; cell < dug; cell++) {
			helper.setBlock(PLANTER.offset(-6, 0, cell - 6), Blocks.SAND);
		}
		arboretum.setItem(0, new ItemStack(ForestrySoil.HUMUS_ITEM, dug));
		steps(helper, arboretum, 2 * dug);
		check(helper, blocksOnPlot(helper, state -> state.is(ForestrySoil.HUMUS)).size() == dug, "the sand was not replaced");
		check(helper, count(chest, Items.SAND) == dug, count(chest, Items.SAND) + " sand in the chest");
		check(helper, logger.isEmpty() && arboretum.isEmpty(), "sand in the logger or left in the arboretum");
		removePlot(helper);
		helper.succeed();
	}

	/** A pipe could put the sapling in the arboretum; the logger beside it does not, and uses the chest after it. */
	@GameTest(padding = ForestryFarmKit.PLOT_PADDING)
	public void harvesterNeverFeedsAPlanterBesideIt(GameTestHelper helper) {
		clearPlot(helper);
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		PlanterBlockEntity arboretum = place(helper, HARVESTER.west(), ForestryPlanters.block(PlanterKind.ARBORETUM), PlanterBlockEntity.class);
		Storage<ItemVariant> slots = ItemStorage.SIDED.find(helper.getLevel(), arboretum.getBlockPos(), Direction.EAST);
		check(helper, slots != null && StorageUtil.simulateInsert(slots, ItemVariant.of(Items.OAK_SAPLING), 3, null) == 3,
				"the arboretum refuses saplings");
		logger.setItem(HarvesterRule.FIRST_WINDFALL_SLOT, new ItemStack(Items.OAK_SAPLING, 3));
		step(helper, logger);
		check(helper, arboretum.isEmpty() && count(logger, Items.OAK_SAPLING) == 3, "the arboretum was fed");
		ChestBlockEntity chest = chest(helper, HARVESTER.south());
		step(helper, logger);
		check(helper, arboretum.isEmpty() && count(chest, Items.OAK_SAPLING) == 3, "the chest after it was not used");
		removePlot(helper);
		helper.succeed();
	}

	/** The same plot twice, the second time with every machine reloaded in the middle of its work: both end alike. */
	@GameTest(skyAccess = true, padding = ForestryFarmKit.PLOT_PADDING)
	public void plotGoesOnAfterEveryMachineIsReloaded(GameTestHelper helper) {
		PlotEnd alone = runPlot(helper, false);
		PlotEnd reloaded = runPlot(helper, true);
		check(helper, reloaded.equals(alone), "reloaded: " + reloaded + ", left alone: " + alone);
		removePlot(helper);
		helper.succeed();
	}

	/**
	 * How a plot ended.
	 *
	 * @param planterSteps the steps the arboretum took to lay its whole ring
	 * @param loggerSteps the steps the logger took from its first cut to the last
	 */
	private record PlotEnd(int planterSteps, int loggerSteps, int logs, List<BlockPos> humus) {
	}

	/** Lays the ring of an arboretum, cuts a trunk and grows two saplings, each machine in two halves. */
	private static PlotEnd runPlot(GameTestHelper helper, boolean reloaded) {
		int height = 5;
		BlockPos trunk = PLANTER.offset(0, 1, -4);
		BlockPos first = PLANTER.offset(-3, 0, -3);
		BlockPos second = PLANTER.offset(3, 0, 3);
		// where the forester looks before the first sapling
		BlockPos behind = PLANTER.offset(-4, 0, 0);
		clearPlot(helper);
		PlanterBlockEntity arboretum = clearedArboretum(helper);
		arboretum.setItem(0, new ItemStack(ForestrySoil.HUMUS_ITEM, 64));
		arboretum.setItem(1, new ItemStack(ForestrySoil.HUMUS_ITEM, RING_SOIL - 64));
		HarvesterBlockEntity logger = harvester(helper, HarvesterKind.LOGGER);
		ForesterBlockEntity forester = place(helper, PLANTER.west(2), ForestryMills.FORESTER, ForesterBlockEntity.class);
		forester.setItem(0, new ItemStack(ForestryMills.CATALYST, 2));
		for (int dy = 0; dy < height; dy++) {
			helper.setBlock(trunk.above(dy), Blocks.OAK_LOG);
		}
		for (BlockPos sapling : new BlockPos[] {first, second}) {
			helper.setBlock(sapling.below(), Blocks.DIRT);
			helper.setBlock(sapling, Blocks.BIRCH_SAPLING);
		}

		int planterSteps = 40;
		steps(helper, arboretum, planterSteps);
		int laid = blocksOnPlot(helper, state -> state.is(ForestrySoil.HUMUS)).size();
		check(helper, laid > 0 && laid < RING_SOIL, laid + " humus in the middle of the work");
		for (int looks = 0; looks < MANY_STEPS && logger.isEmpty(); looks++) {
			step(helper, logger);
		}
		check(helper, count(logger, Items.OAK_LOG) == 1 && logger.rule().save().pending() != null, "the logger is not in the middle of the trunk");
		turn(helper, forester);
		helper.assertBlockPresent(Blocks.BIRCH_LOG, first);
		helper.assertBlockPresent(Blocks.BIRCH_SAPLING, second);
		helper.setBlock(behind.below(), Blocks.FARMLAND);
		helper.setBlock(behind, Blocks.WHEAT);

		if (reloaded) {
			arboretum = reload(helper, PLANTER, PlanterBlockEntity.class);
			logger = reload(helper, HARVESTER, HarvesterBlockEntity.class);
			forester = reload(helper, PLANTER.west(2), ForesterBlockEntity.class);
		}

		while (planterSteps < MANY_STEPS && !arboretum.isEmpty()) {
			step(helper, arboretum);
			planterSteps++;
		}
		List<BlockPos> humus = blocksOnPlot(helper, state -> state.is(ForestrySoil.HUMUS));
		check(helper, humus.size() == RING_SOIL, humus.size() + " humus at the end");
		int loggerSteps = 0;
		while (loggerSteps < MANY_STEPS && logger.rule().save().pending() != null) {
			step(helper, logger);
			loggerSteps++;
		}
		check(helper, blocksOnPlot(helper, state -> state.is(Blocks.OAK_LOG)).isEmpty(), "the trunk still stands");
		turn(helper, forester);
		helper.assertBlockPresent(Blocks.BIRCH_LOG, second);
		helper.assertBlockProperty(behind, CropBlock.AGE, 0);
		check(helper, forester.isEmpty(), "catalyst is left");
		return new PlotEnd(planterSteps, loggerSteps, count(logger, Items.OAK_LOG), humus);
	}

	/** Arms the forester with one step's MJ and runs it until it has fired. */
	private static void turn(GameTestHelper helper, ForesterBlockEntity forester) {
		step(helper, forester);
		check(helper, forester.charge() > 0, "the forester was not armed");
		for (int tick = 0; tick < MANY_STEPS && forester.charge() > 0; tick++) {
			ForestryFarmKit.tick(helper, forester);
		}
		check(helper, forester.charge() == 0, "the forester never fired");
	}

	private static HarvesterBlockEntity harvester(GameTestHelper helper, HarvesterKind kind) {
		return place(helper, HARVESTER, ForestryHarvesters.block(kind), HarvesterBlockEntity.class);
	}

	private static void steps(GameTestHelper helper, PlanterBlockEntity planter, int count) {
		for (int step = 0; step < count; step++) {
			step(helper, planter);
		}
	}

	/** An empty arboretum past its clearing. */
	private static PlanterBlockEntity clearedArboretum(GameTestHelper helper) {
		PlanterBlockEntity arboretum = place(helper, PLANTER, ForestryPlanters.block(PlanterKind.ARBORETUM), PlanterBlockEntity.class);
		for (int step = 0; step < MANY_STEPS && !arboretum.rule().save().cleared(); step++) {
			step(helper, arboretum);
		}
		check(helper, arboretum.rule().save().cleared(), "still clearing");
		return arboretum;
	}

	/** An arboretum that clears the plot, lays its whole ring and plants that many saplings on it. */
	private static PlanterBlockEntity plantRing(GameTestHelper helper, Item sapling, int count, GermlingBlock germling) {
		PlanterBlockEntity arboretum = clearedArboretum(helper);
		arboretum.setItem(0, new ItemStack(ForestrySoil.HUMUS_ITEM, 64));
		arboretum.setItem(1, new ItemStack(ForestrySoil.HUMUS_ITEM, RING_SOIL - 64));
		arboretum.setItem(PlanterRule.FIRST_GERMLING_SLOT, new ItemStack(sapling, count));
		steps(helper, arboretum, MANY_STEPS);
		int humus = blocksOnPlot(helper, state -> state.is(ForestrySoil.HUMUS)).size();
		int planted = blocksOnPlot(helper, state -> state.is(germling)).size();
		check(helper, humus == RING_SOIL && planted == count, humus + " humus and " + planted + " germlings");
		return arboretum;
	}

	/** Grows the germlings that have room, cuts the trees and goes on until no germling is left; how many logs stood in all. */
	private static int growAndCut(GameTestHelper helper, HarvesterBlockEntity logger, GermlingBlock germling, Block wood, int count) {
		int logs = 0;
		int trees = 0;
		for (int round = 0; round < count && trees < count; round++) {
			for (BlockPos pos : blocksOnPlot(helper, state -> state.is(germling))) {
				if (FarmGrowth.grow(helper.getLevel(), helper.absolutePos(pos), helper.getLevel().getRandom())) {
					trees++;
					helper.assertBlockPresent(wood, pos);
				}
			}
			logs += blocksOnPlot(helper, state -> state.is(wood)).size();
			pass(helper, logger);
			check(helper, blocksOnPlot(helper, state -> state.is(wood)).isEmpty(), "a log stands after round " + round);
		}
		check(helper, trees == count, trees + " of " + count + " trees grew");
		int sand = blocksOnPlot(helper, state -> state.is(Blocks.SAND)).size();
		int humus = blocksOnPlot(helper, state -> state.is(ForestrySoil.HUMUS)).size();
		check(helper, sand == trees && humus == RING_SOIL - trees, sand + " sand and " + humus + " humus under " + trees + " trees");
		return logs;
	}

	/** With no trunk left the leaves decay; every sapling they drop ends in the windfall slots. */
	private static void collectFromTheLeaves(GameTestHelper helper, HarvesterBlockEntity logger, Block leaves, Item sapling) {
		// each look takes the leaves, which have no trunk near, one farther from it
		for (int look = 0; look < LeavesBlock.DECAY_DISTANCE; look++) {
			for (BlockPos pos : blocksOnPlot(helper, state -> state.is(leaves))) {
				helper.getBlockState(pos).tick(helper.getLevel(), helper.absolutePos(pos), helper.getLevel().getRandom());
			}
		}
		for (BlockPos pos : blocksOnPlot(helper, state -> state.is(leaves))) {
			helper.randomTick(pos);
		}
		check(helper, blocksOnPlot(helper, state -> state.is(leaves)).isEmpty(), "some leaves did not decay");
		int fallen = lyingOnPlot(helper, sapling);
		check(helper, fallen > 0, "no sapling fell from the leaves");
		step(helper, logger);
		check(helper, held(logger, HarvesterRule.FIRST_WINDFALL_SLOT, sapling) == fallen && lyingOnPlot(helper, sapling) == 0,
				held(logger, HarvesterRule.FIRST_WINDFALL_SLOT, sapling) + " of " + fallen + " saplings collected");
	}

	/** How many of {@code item} are in the four slots from {@code first} on. */
	private static int held(HarvesterBlockEntity harvester, int first, Item item) {
		int held = 0;
		for (int slot = first; slot < first + HarvesterRule.FIRST_WINDFALL_SLOT; slot++) {
			held += harvester.getItem(slot).is(item) ? harvester.getItem(slot).getCount() : 0;
		}
		return held;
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

	/** Every log planted either stands or is in one of the loggers; how many stand. */
	private static int checkLogs(GameTestHelper helper, HarvesterBlockEntity west, HarvesterBlockEntity east, int planted) {
		int standing = blocksOnPlot(helper, state -> state.is(Blocks.OAK_LOG)).size();
		int cut = count(west, Items.OAK_LOG) + count(east, Items.OAK_LOG);
		check(helper, standing + cut == planted && lyingOnPlot(helper, Items.OAK_LOG) == 0, standing + " logs stand and " + cut + " were cut");
		return standing;
	}

	/** A pipe that is full at {@link #room} items and counts what it refuses: the mod's own pipes take everything. */
	private static final class NarrowPipe extends ItemPipeBlockEntity {
		private final int room;
		private int refused;

		NarrowPipe(BlockPos pos, BlockState state, int room) {
			super(pos, state);
			this.room = room;
		}

		@Override
		public @Nullable Storage<ItemVariant> itemStorage(Direction side) {
			Storage<ItemVariant> entry = super.itemStorage(side);
			return entry == null ? null : (InsertionOnlyStorage<ItemVariant>) (resource, maxAmount, transaction) -> {
				if (items().size() >= room) {
					refused++;
					return 0;
				}
				return entry.insert(resource, maxAmount, transaction);
			};
		}
	}

	private static NarrowPipe narrowPipe(GameTestHelper helper, BlockPos pos, int room) {
		ForestryFarmKit.pipe(helper, pos);
		NarrowPipe pipe = new NarrowPipe(helper.absolutePos(pos), helper.getBlockState(pos), room);
		helper.getLevel().setBlockEntity(pipe);
		return pipe;
	}

	/** Puts a barrel where the farm machine would be: pipes join only a block that offers items. */
	private static BlockPos machine(GameTestHelper helper) {
		helper.setBlock(MACHINE, Blocks.BARREL);
		return MACHINE;
	}

	private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
		return place(helper, pos, Blocks.CHEST, ChestBlockEntity.class);
	}

	private static ItemPipeBlockEntity pipe(GameTestHelper helper, BlockPos pos) {
		ForestryFarmKit.pipe(helper, pos);
		return helper.getBlockEntity(pos, ItemPipeBlockEntity.class);
	}

	private static int held(ItemPipeBlockEntity pipe) {
		return pipe.items().stream().mapToInt(item -> item.stack().getCount()).sum();
	}

	private static ItemStack push(GameTestHelper helper, ItemStack stack, FarmOutputRule.Source source) {
		return FarmOutput.push(helper.getLevel(), helper.absolutePos(MACHINE), stack, source, helper.getLevel().getRandom());
	}

	private static GermlingBlock[] germlings() {
		return new GermlingBlock[] {ForestrySoil.SAPLING_GERMLING, ForestrySoil.RUBBER_GERMLING, ForestrySoil.MUSHROOM_GERMLING};
	}

	private static void plant(GameTestHelper helper, Block ground, GermlingBlock germling, boolean mature) {
		helper.setBlock(GROUND.below(), Blocks.STONE);
		helper.setBlock(GROUND, ground);
		helper.setBlock(GERMLING, germling.defaultBlockState().setValue(GermlingBlock.MATURE, mature));
	}

	private static boolean stands(GameTestHelper helper, GermlingBlock germling, Block ground) {
		helper.setBlock(GROUND.below(), Blocks.STONE);
		helper.setBlock(GROUND, ground);
		return germling.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(GERMLING));
	}

	/** Clicks the germling with {@code count} bone meal in hand, in survival, and gives what is left. */
	private static int boneMeal(GameTestHelper helper, int count) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, count));
		helper.useBlock(GERMLING, player);
		return player.getItemInHand(InteractionHand.MAIN_HAND).getCount();
	}

	private static void checkImmature(GameTestHelper helper, GermlingBlock germling) {
		helper.assertBlockPresent(germling, GERMLING);
		helper.assertBlockProperty(GERMLING, GermlingBlock.MATURE, false);
	}

	/** How many blocks of {@code wood} stand on each other from the germling up. */
	private static int trunk(GameTestHelper helper, Block wood) {
		int height = 0;
		while (helper.getBlockState(GERMLING.above(height)).is(wood)) {
			height++;
		}
		return height;
	}

	/** Empties the box a farm tree may fill. */
	private static void clear(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(GERMLING.offset(-2, 0, -2), GERMLING.offset(2, TALLEST, 2))) {
			helper.setBlock(pos, Blocks.AIR);
		}
	}
}
