package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.util.List;

import com.goodoldtimes.buildcraft.BlueprintItem;
import com.goodoldtimes.buildcraft.BlueprintStore;
import com.goodoldtimes.buildcraft.BuildCraftBlueprints;
import com.goodoldtimes.buildcraft.BuildCraftBuilders;
import com.goodoldtimes.buildcraft.BuilderBlock;
import com.goodoldtimes.buildcraft.BuilderBlockEntity;
import com.goodoldtimes.buildcraft.LandMarkBlock;
import com.goodoldtimes.buildcraft.PathMarkBlockEntity;
import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * In-world checks of the builder of BuildCraft Builders. The 8 x 8 x 8 test area gets a stone floor at
 * y = 1; templates and blueprints are written straight into the world's {@link BlueprintStore} and
 * MJ is put straight into the builder's store, 25 every tick.
 */
public class BuildCraftBuilderGameTests {
	private static final int FLOOR_Y = 1;
	private static final int SIZE = 8;

	/**
	 * A path mark beside the builder linked to a second one 5 blocks east, on the same row. The
	 * builder's first tick takes the path (its first point moved to the builder) and the two marks
	 * leave as items. A one-cell template anchored one block south of its cell is then repeated along
	 * the path, one copy per block from the builder to the far mark (6 copies, stepped in jshell):
	 * 6 cobblestone in a row, 6 taken from the material slot, and the builder ends done.
	 */
	@GameTest(maxTicks = 600)
	public void builderRepeatsATemplateAlongAPath(GameTestHelper helper) {
		floor(helper);
		BlockPos builderPos = new BlockPos(1, 2, 2);
		BlockPos near = new BlockPos(2, 2, 2);
		BlockPos far = new BlockPos(6, 2, 2);
		for (BlockPos pos : new BlockPos[] { near, far }) {
			helper.setBlock(pos, BuildCraftBuilders.PATH_MARK.defaultBlockState().setValue(LandMarkBlock.FACING, Direction.UP));
		}
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.useBlock(near, player);
		ItemStack template = template(helper, oneCellSouth(), "row");
		BuilderBlockEntity[] builder = new BuilderBlockEntity[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.getBlockEntity(near, PathMarkBlockEntity.class).links().isLinkedTo(cell(helper, far)),
						"the path marks did not link"))
				.thenExecute(() -> builder[0] = placeBuilder(helper, builderPos))
				.thenIdle(2)
				.thenExecute(() -> {
					List<Cell> expected = List.of(cell(helper, builderPos), cell(helper, far));
					check(helper, builder[0].path().equals(expected), "the builder took the path " + builder[0].path());
					check(helper, helper.getBlockState(near).isAir() && helper.getBlockState(far).isAir(), "the path marks stayed");
					int marks = helper.getEntities(EntityTypes.ITEM).stream()
							.filter(item -> item.getItem().is(BuildCraftBuilders.PATH_MARK_ITEM)).mapToInt(item -> item.getItem().getCount()).sum();
					check(helper, marks == 2, marks + " path marks dropped, not 2");
					builder[0].setItem(1, new ItemStack(Items.COBBLESTONE, 10));
					builder[0].setItem(BuilderBlockEntity.TEMPLATE_SLOT, template);
					helper.onEachTick(() -> builder[0].buffer().setStored(BuilderBlockEntity.MJ_PER_STEP));
				})
				.thenWaitUntil(() -> check(helper, builder[0].done() && builder[0].queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					for (int x = 1; x <= 6; x++) {
						check(helper, helper.getBlockState(new BlockPos(x, 2, 3)).is(Blocks.COBBLESTONE), "no cobblestone at x " + x);
					}
					int placed = count(helper, Blocks.COBBLESTONE);
					check(helper, placed == 6, placed + " cobblestone placed, not 6");
					check(helper, builder[0].getItem(1).getCount() == 4, "the material slot holds " + builder[0].getItem(1));
					check(helper, !builder[0].gateActive(), "the done builder is active");
				})
				.thenSucceed();
	}

	// helpers

	/** Stone under the whole test area, at y = 1. */
	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				helper.setBlock(new BlockPos(x, FLOOR_Y, z), Blocks.STONE);
			}
		}
	}

	/** A builder whose front looks west (no turn), with an empty store. */
	private static BuilderBlockEntity placeBuilder(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, BuildCraftBlueprints.BUILDER.defaultBlockState().setValue(BuilderBlock.FACING, Direction.WEST));
		return helper.getBlockEntity(pos, BuilderBlockEntity.class);
	}

	/** A template of one "block" cell, anchored one block north of it: the cell lands one block south of the anchor. */
	private static Blueprint<Boolean> oneCellSouth() {
		Blueprint<Boolean> template = new Blueprint<>(Blueprint.Kind.TEMPLATE, 1, 1, 1);
		template.set(0, 0, 0, true);
		template.setAnchor(0, 0, -1);
		return template;
	}

	/** A template item written with {@code template}, stored under {@code name} in the world's store. */
	private static ItemStack template(GameTestHelper helper, Blueprint<Boolean> template, String name) {
		template.setName(name);
		return written(helper, template, new ItemStack(BuildCraftBlueprints.TEMPLATE));
	}

	/** {@code stack} written with the entry {@code blueprint} gets in the world's store. */
	private static ItemStack written(GameTestHelper helper, Blueprint<?> blueprint, ItemStack stack) {
		BlueprintStore store = BlueprintStore.get(helper.getLevel().getServer());
		int number = store.store(blueprint).orElseThrow();
		BlueprintItem.write(stack, number, store.get(number).orElseThrow().name());
		return stack;
	}

	/** The world cell of a position given in test coordinates. */
	private static Cell cell(GameTestHelper helper, BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		return new Cell(at.getX(), at.getY(), at.getZ());
	}

	/** Blocks of {@code block} above the floor of the test area. */
	private static int count(GameTestHelper helper, Block block) {
		int result = 0;
		for (int x = 0; x < SIZE; x++) {
			for (int y = FLOOR_Y + 1; y < SIZE; y++) {
				for (int z = 0; z < SIZE; z++) {
					if (helper.getBlockState(new BlockPos(x, y, z)).is(block)) {
						result++;
					}
				}
			}
		}
		return result;
	}
}
