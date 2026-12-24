package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.buildcraft.BuildCraftBuilders;
import com.goodoldtimes.buildcraft.FillerBlockEntity;
import com.goodoldtimes.buildcraft.LandMarkBlock;
import com.goodoldtimes.buildcraft.builders.Box;
import com.goodoldtimes.buildcraft.builders.FillerRule;
import com.goodoldtimes.buildcraft.gate.Statements;

import java.util.function.Consumer;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * In-world checks of the filler of BuildCraft Builders. Each test links four land marks into a box
 * x 1 to 3, y 2 to 3, z 1 to 3 (18 cells) and places the filler beside the origin, where its first
 * tick takes the box and the marks leave; MJ is put straight into the filler's store.
 */
public class BuildCraftFillerGameTests {
	/** The origin mark, the box's lowest corner. */
	private static final BlockPos ORIGIN = new BlockPos(1, 2, 1);
	/** The filler's usual spot: west of the origin, outside the box. */
	private static final BlockPos FILLER = new BlockPos(0, 2, 1);
	private static final int CELLS = 18;
	/** What a full store holds: one tick places three blocks from it and leaves 25 MJ for the next. */
	private static final float FULL = FillerRule.CAPACITY;

	/**
	 * Nine brick blocks select the fill pattern; 18 cobblestone in the first material slot. A full
	 * store of 100 MJ places three blocks, one per 25 MJ, keeping 25; fed on, the filler fills the 18
	 * cells, the slot ends empty and the pattern is done.
	 */
	@GameTest(maxTicks = 200)
	public void fillerFillsTheBoxOneBlockPerTwentyFiveMj(GameTestHelper helper) {
		FillerBlockEntity filler = markedFiller(helper, FILLER);
		grid(filler, Items.BRICKS);
		filler.setItem(FillerRule.FIRST_MATERIAL_SLOT, new ItemStack(Items.COBBLESTONE, CELLS));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, filler.box() != null && !filler.done(), "the filler took no box or did not start"))
				.thenExecute(() -> filler.buffer().setStored(FULL))
				.thenIdle(1)
				.thenExecute(() -> {
					int placed = count(helper, Blocks.COBBLESTONE);
					check(helper, placed == 3, "100 MJ placed " + placed + " blocks, not 3");
					check(helper, filler.buffer().stored() <= FillerRule.WORK_COST, "the store kept " + filler.buffer().stored());
					helper.onEachTick(() -> filler.buffer().setStored(FULL));
				})
				.thenWaitUntil(() -> check(helper, filler.done(), "the fill is not done"))
				.thenExecute(() -> {
					int placed = count(helper, Blocks.COBBLESTONE);
					check(helper, placed == CELLS, placed + " cobblestone in the box, not " + CELLS);
					check(helper, filler.getItem(FillerRule.FIRST_MATERIAL_SLOT).isEmpty(),
							"the material slot holds " + filler.getItem(FillerRule.FIRST_MATERIAL_SLOT));
				})
				.thenSucceed();
	}

	/**
	 * The store brought every tick to the 25 MJ of one work, which only its own update spends: two
	 * ticks place two blocks.
	 */
	@GameTest(maxTicks = 200)
	public void fillerWorksEveryTickWithPower(GameTestHelper helper) {
		FillerBlockEntity filler = markedFiller(helper, FILLER);
		grid(filler, Items.BRICKS);
		filler.setItem(FillerRule.FIRST_MATERIAL_SLOT, new ItemStack(Items.COBBLESTONE, CELLS));
		helper.onEachTick(() -> filler.buffer().setStored(FillerRule.WORK_COST));
		int[] before = new int[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, count(helper, Blocks.COBBLESTONE) > 0, "the filler did not start"))
				.thenExecute(() -> before[0] = count(helper, Blocks.COBBLESTONE))
				.thenIdle(2)
				.thenExecute(() -> {
					int placed = count(helper, Blocks.COBBLESTONE) - before[0];
					check(helper, placed == 2, placed + " blocks placed in two ticks, not 2");
				})
				.thenSucceed();
	}

	/** Nine glass select the remover: the 18 dirt blocks of the box are broken, each dropping its dirt. */
	@GameTest(maxTicks = 200)
	public void fillerRemoverEmptiesTheBox(GameTestHelper helper) {
		FillerBlockEntity filler = markedFiller(helper, FILLER);
		grid(filler, Items.GLASS);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, filler.box() != null, "the filler took no box"))
				.thenExecute(() -> {
					forEachCell(helper, pos -> helper.setBlock(pos, Blocks.DIRT));
					helper.onEachTick(() -> filler.buffer().setStored(FULL));
				})
				.thenWaitUntil(() -> check(helper, count(helper, Blocks.AIR) == CELLS, "the box still holds blocks"))
				.thenWaitUntil(() -> check(helper, filler.done(), "the remover is not done"))
				.thenExecute(() -> {
					int dirt = helper.getEntities(EntityTypes.ITEM).stream().filter(item -> item.getItem().is(Items.DIRT))
							.mapToInt(item -> item.getItem().getCount()).sum();
					check(helper, dirt == CELLS, dirt + " dirt items dropped, not " + CELLS);
				})
				.thenSucceed();
	}

	/** An empty grid selects no pattern: fed for 40 ticks, the filler places nothing and stays done. */
	@GameTest(maxTicks = 200)
	public void fillerWithoutPatternDoesNothing(GameTestHelper helper) {
		FillerBlockEntity filler = markedFiller(helper, FILLER);
		filler.setItem(FillerRule.FIRST_MATERIAL_SLOT, new ItemStack(Items.COBBLESTONE, CELLS));
		helper.onEachTick(() -> filler.buffer().setStored(FULL));
		helper.startSequence()
				.thenIdle(40)
				.thenExecute(() -> {
					check(helper, filler.box() != null, "the filler took no box");
					check(helper, filler.patternId() == 0, "the empty grid selects pattern " + filler.patternId());
					check(helper, filler.done(), "the filler without a pattern is not done");
					check(helper, !filler.gateActive(), "the filler without a pattern is active");
					int placed = count(helper, Blocks.COBBLESTONE);
					check(helper, placed == 0, placed + " blocks placed without a pattern");
					check(helper, filler.getItem(FillerRule.FIRST_MATERIAL_SLOT).getCount() == CELLS, "the material was used");
				})
				.thenSucceed();
	}

	/**
	 * A gate's loop action: the fill pattern starts over once done, so a block taken out of the
	 * filled box is put back from the material left.
	 */
	@GameTest(maxTicks = 300)
	public void fillerInLoopModeStartsAgain(GameTestHelper helper) {
		FillerBlockEntity filler = markedFiller(helper, FILLER);
		grid(filler, Items.BRICKS);
		filler.setItem(FillerRule.FIRST_MATERIAL_SLOT, new ItemStack(Items.COBBLESTONE, CELLS + 2));
		filler.gateAction(Statements.LOOP);
		check(helper, filler.mode() == FillerRule.Mode.LOOP, "the loop action set the mode " + filler.mode());
		check(helper, filler.allowsGateActions(), "the filler refuses gate actions");
		helper.onEachTick(() -> filler.buffer().setStored(FULL));
		BlockPos hole = new BlockPos(2, 3, 2);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, count(helper, Blocks.COBBLESTONE) == CELLS, "the box is not filled"))
				.thenIdle(5)
				.thenExecute(() -> helper.setBlock(hole, Blocks.AIR))
				.thenWaitUntil(() -> check(helper, helper.getBlockState(hole).is(Blocks.COBBLESTONE), "the hole was not filled again"))
				.thenExecute(() -> check(helper, filler.getItem(FillerRule.FIRST_MATERIAL_SLOT).getCount() == 1,
						"the material slot holds " + filler.getItem(FillerRule.FIRST_MATERIAL_SLOT)))
				.thenSucceed();
	}

	/**
	 * The stairs pattern from a filler inside the box with its x strictly between the box's: the
	 * pure rule puts those stairs around world x 0, outside the box; the filler answers every cell
	 * outside the box as not soft, so it is done at once with nothing placed. The refusal is read
	 * straight from the filler's cells: an air cell beside the box (absolute coordinates) is not soft
	 * while the stairs run, the air inside the box is, and once the grid selects the fill pattern the
	 * same cell beside the box is soft again (the world's truth).
	 */
	@GameTest(maxTicks = 200)
	public void fillerStairsNeverPlaceOutsideTheBox(GameTestHelper helper) {
		FillerBlockEntity filler = markedFiller(helper, new BlockPos(2, 2, 1));
		// rows top to bottom: empty empty brick, empty brick brick, brick brick brick
		for (int slot : new int[] { 2, 4, 5, 6, 7, 8 }) {
			filler.setItem(slot, new ItemStack(Items.BRICKS));
		}
		filler.setItem(FillerRule.FIRST_MATERIAL_SLOT, new ItemStack(Items.COBBLESTONE, CELLS));
		helper.onEachTick(() -> filler.buffer().setStored(FULL));
		BlockPos beside = new BlockPos(4, 2, 1);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, filler.box() != null && filler.patternId() == 6, "the filler took no box or no stairs"))
				.thenExecute(() -> {
					Box box = filler.box();
					check(helper, box.xMin() > 2 || box.xMax() < 0, "the test box " + box + " covers world x 0 to 2");
				})
				.thenWaitUntil(() -> check(helper, filler.done(), "the stairs are not done"))
				.thenIdle(10)
				.thenExecute(() -> {
					check(helper, helper.getBlockState(beside).isAir(), "the cell beside the box holds " + helper.getBlockState(beside));
					check(helper, filler.getItem(FillerRule.FIRST_MATERIAL_SLOT).getCount() == CELLS, "the stairs used material");
					BlockPos out = helper.absolutePos(beside);
					BlockPos in = helper.absolutePos(new BlockPos(3, 3, 3));
					check(helper, helper.getLevel().getBlockState(in).isAir(), "the box cell holds " + helper.getLevel().getBlockState(in));
					check(helper, !filler.cells().soft(out.getX(), out.getY(), out.getZ()), "with the stairs the air beside the box is soft");
					check(helper, filler.cells().soft(in.getX(), in.getY(), in.getZ()), "with the stairs the air inside the box is not soft");
					grid(filler, Items.BRICKS);
				})
				.thenWaitUntil(() -> check(helper, filler.patternId() == 1, "the grid does not select the fill pattern"))
				.thenExecute(() -> {
					BlockPos out = helper.absolutePos(beside);
					check(helper, filler.cells().soft(out.getX(), out.getY(), out.getZ()), "with the fill pattern the air beside the box is not soft");
				})
				.thenSucceed();
	}

	/**
	 * Four land marks linked into the box x 1 to 3, y 2 to 3, z 1 to 3: the origin and the x and z
	 * marks stand on stone, the y mark hangs from a stone west of it. Then the filler at {@code at}.
	 */
	private static FillerBlockEntity markedFiller(GameTestHelper helper, BlockPos at) {
		BlockPos onX = new BlockPos(3, 2, 1);
		BlockPos onZ = new BlockPos(1, 2, 3);
		BlockPos onY = new BlockPos(1, 3, 1);
		for (BlockPos pos : new BlockPos[] { ORIGIN, onX, onZ }) {
			helper.setBlock(pos.below(), Blocks.STONE);
			helper.setBlock(pos, BuildCraftBuilders.LAND_MARK.defaultBlockState().setValue(LandMarkBlock.FACING, Direction.UP));
		}
		helper.setBlock(onY.west(), Blocks.STONE);
		helper.setBlock(onY, BuildCraftBuilders.LAND_MARK.defaultBlockState().setValue(LandMarkBlock.FACING, Direction.EAST));
		helper.useBlock(ORIGIN, helper.makeMockPlayer(GameType.SURVIVAL));
		helper.setBlock(at, BuildCraftBuilders.FILLER);
		return helper.getBlockEntity(at, FillerBlockEntity.class);
	}

	/** Fills the nine grid slots with one {@code item} each. */
	private static void grid(FillerBlockEntity filler, Item item) {
		for (int slot = 0; slot < FillerRule.FIRST_MATERIAL_SLOT; slot++) {
			filler.setItem(slot, new ItemStack(item));
		}
	}

	/** The cells of the marked box holding {@code block}. */
	private static int count(GameTestHelper helper, Block block) {
		int[] n = { 0 };
		forEachCell(helper, pos -> {
			if (helper.getBlockState(pos).is(block)) {
				n[0]++;
			}
		});
		return n[0];
	}

	private static void forEachCell(GameTestHelper helper, Consumer<BlockPos> action) {
		for (int x = 1; x <= 3; x++) {
			for (int y = 2; y <= 3; y++) {
				for (int z = 1; z <= 3; z++) {
					action.accept(new BlockPos(x, y, z));
				}
			}
		}
	}
}
