package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.ForestryFarmKit.check;
import static com.goodoldtimes.gametest.ForestryFarmKit.count;
import static com.goodoldtimes.gametest.ForestryFarmKit.lying;
import static com.goodoldtimes.gametest.ForestryFarmKit.place;
import static com.goodoldtimes.gametest.ForestryFarmKit.reload;

import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.forestry.BottlerBlockEntity;
import com.goodoldtimes.forestry.FarmOutput;
import com.goodoldtimes.forestry.ForestryBottling;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.ForestrySoil;
import com.goodoldtimes.forestry.GermlingBlock;
import com.goodoldtimes.forestry.HumusBlock;
import com.goodoldtimes.forestry.cultivation.FarmOutputRule;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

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
