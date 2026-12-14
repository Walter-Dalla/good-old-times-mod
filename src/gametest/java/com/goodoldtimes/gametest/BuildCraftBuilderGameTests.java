package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.util.List;

import com.goodoldtimes.buildcraft.AreaProvider;
import com.goodoldtimes.buildcraft.BlueprintBlockRules;
import com.goodoldtimes.buildcraft.BlueprintCell;
import com.goodoldtimes.buildcraft.BlueprintItem;
import com.goodoldtimes.buildcraft.BlueprintStore;
import com.goodoldtimes.buildcraft.BuildCraftBlueprints;
import com.goodoldtimes.buildcraft.BuildCraftBuilders;
import com.goodoldtimes.buildcraft.BuildCraftItems;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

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
					builder[0].buffer().setStored(12);
					check(helper, builder[0].box() != null && !builder[0].done(), "the builder set up no build along the path");
					checkRoundTrip(helper, builder[0]);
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

	/**
	 * A 3 x 1 x 3 template of "block" cells south of the builder and 9 cobblestone in its first
	 * material slot. Each work takes the 25 MJ of the full store: nine works hand out one cell each
	 * and the tenth ends the build, so 10 x 25 MJ in all. The 9 cells end as cobblestone and the
	 * slot ends empty.
	 */
	@GameTest(maxTicks = 600)
	public void builderBuildsATemplateFromItsMaterials(GameTestHelper helper) {
		floor(helper);
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		builder.setItem(1, new ItemStack(Items.COBBLESTONE, 9));
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, template(helper, filled(3, 1, 3), "floor"));
		int[] works = countWorks(helper, builder);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					for (int x = 1; x <= 3; x++) {
						for (int z = 2; z <= 4; z++) {
							check(helper, helper.getBlockState(new BlockPos(x, 2, z)).is(Blocks.COBBLESTONE), "no cobblestone at " + x + ", " + z);
						}
					}
					check(helper, count(helper, Blocks.COBBLESTONE) == 9, count(helper, Blocks.COBBLESTONE) + " cobblestone placed, not 9");
					check(helper, builder.getItem(1).isEmpty(), "the material slot holds " + builder.getItem(1));
					check(helper, works[0] == 10, works[0] + " works of 25 MJ, not 10");
				})
				.thenSucceed();
	}

	/**
	 * A 3 x 1 x 1 blueprint whose first cell is cobblestone and the other two air, built where the
	 * world holds dirt in those two: the dirt is cleared (dropping nothing, as the original) and the
	 * cobblestone built.
	 */
	@GameTest(maxTicks = 600)
	public void builderClearsWhatTheBlueprintLeavesEmpty(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(new BlockPos(2, 2, 2), Blocks.DIRT);
		helper.setBlock(new BlockPos(3, 2, 2), Blocks.DIRT);
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 3, 1, 1);
		blueprint.set(0, 0, 0, BlueprintCell.of(Blocks.COBBLESTONE.defaultBlockState()));
		blueprint.setAnchor(0, 0, -1);
		blueprint.setName("clear");
		builder.setItem(1, new ItemStack(Items.COBBLESTONE, 1));
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, written(helper, blueprint, new ItemStack(BuildCraftBlueprints.BLUEPRINT)));
		countWorks(helper, builder);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(new BlockPos(1, 2, 2)).is(Blocks.COBBLESTONE), "no cobblestone in the first cell");
					check(helper, helper.getBlockState(new BlockPos(2, 2, 2)).isAir(), "the second cell holds " + helper.getBlockState(new BlockPos(2, 2, 2)));
					check(helper, helper.getBlockState(new BlockPos(3, 2, 2)).isAir(), "the third cell holds " + helper.getBlockState(new BlockPos(3, 2, 2)));
					check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "the clearing dropped " + helper.getEntities(EntityTypes.ITEM));
				})
				.thenSucceed();
	}

	/**
	 * A one-cell cobblestone blueprint and no material, the builder told the world is not creative
	 * (the gametest world is): after 60 ticks the cell is still air, the builder is not done and lists
	 * one cobblestone as needed. One cobblestone put in its slot is then used and the cell built.
	 */
	@GameTest(maxTicks = 600)
	public void builderWaitsForAMissingRequirement(GameTestHelper helper) {
		floor(helper);
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		builder.setCreativeOverride(false);
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 1, 1, 1);
		blueprint.set(0, 0, 0, BlueprintCell.of(Blocks.COBBLESTONE.defaultBlockState()));
		blueprint.setAnchor(0, 0, -1);
		blueprint.setName("stone");
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, written(helper, blueprint, new ItemStack(BuildCraftBlueprints.BLUEPRINT)));
		countWorks(helper, builder);
		BlockPos cell = new BlockPos(1, 2, 2);
		helper.startSequence()
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, helper.getBlockState(cell).isAir(), "the cell was built with nothing: " + helper.getBlockState(cell));
					check(helper, !builder.done() && builder.gateActive(), "the waiting builder is done");
					List<ItemStack> needed = builder.neededItems();
					check(helper, needed.size() == 1 && needed.get(0).is(Items.COBBLESTONE) && needed.get(0).getCount() == 1,
							"the builder needs " + needed);
					builder.setItem(1, new ItemStack(Items.COBBLESTONE, 1));
				})
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(cell).is(Blocks.COBBLESTONE), "the cell holds " + helper.getBlockState(cell));
					check(helper, builder.getItem(1).isEmpty(), "the material slot holds " + builder.getItem(1));
				})
				.thenSucceed();
	}

	/**
	 * Owner decision 1: a barrel holding 5 diamonds is captured by the default rule (state and the
	 * whole block entity data) and built from one barrel item, the world not creative: the new barrel
	 * holds the 5 diamonds too, and the barrel item is used.
	 */
	@GameTest(maxTicks = 600)
	public void builderRebuildsABarrelWithItsContents(GameTestHelper helper) {
		floor(helper);
		BlockPos source = new BlockPos(6, 2, 6);
		helper.setBlock(source, Blocks.BARREL);
		helper.getBlockEntity(source, BarrelBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND, 5));
		BlueprintCell captured = BlueprintBlockRules.capture(helper.getLevel(), helper.absolutePos(source));
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 1, 1, 1);
		blueprint.set(0, 0, 0, captured);
		blueprint.setAnchor(0, 0, -1);
		blueprint.setName("barrel");
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		builder.setCreativeOverride(false);
		builder.setItem(1, new ItemStack(Items.BARREL, 1));
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, written(helper, blueprint, new ItemStack(BuildCraftBlueprints.BLUEPRINT)));
		countWorks(helper, builder);
		BlockPos cell = new BlockPos(1, 2, 2);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(cell).is(Blocks.BARREL), "the cell holds " + helper.getBlockState(cell));
					ItemStack inside = helper.getBlockEntity(cell, BarrelBlockEntity.class).getItem(0);
					check(helper, inside.is(Items.DIAMOND) && inside.getCount() == 5, "the rebuilt barrel holds " + inside);
					check(helper, builder.getItem(1).isEmpty(), "the material slot holds " + builder.getItem(1));
				})
				.thenSucceed();
	}

	/**
	 * A 3 x 1 x 1 template and no material in the builder: the 3 cobblestone come from the chest north
	 * of it (a neighbour inventory), which ends empty.
	 */
	@GameTest(maxTicks = 600)
	public void builderTakesMaterialsFromAChestBesideIt(GameTestHelper helper) {
		floor(helper);
		BlockPos chestPos = BUILDER.north();
		helper.setBlock(chestPos, Blocks.CHEST);
		Container chest = helper.getBlockEntity(chestPos, ChestBlockEntity.class);
		chest.setItem(0, new ItemStack(Items.COBBLESTONE, 3));
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, template(helper, filled(3, 1, 1), "wall"));
		countWorks(helper, builder);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					for (int x = 1; x <= 3; x++) {
						check(helper, helper.getBlockState(new BlockPos(x, 2, 2)).is(Blocks.COBBLESTONE), "no cobblestone at x " + x);
					}
					check(helper, chest.isEmpty(), "the chest still holds " + chest.getItem(0));
				})
				.thenSucceed();
	}

	/**
	 * A builder placed facing west and turned once with the wrench faces south (a quarter to the
	 * left). A 2 x 1 x 1 template, a line from one block south of its anchor going east, is then
	 * built turned three times left (§ Giros: front south): the line lands one block east of the
	 * builder, from its row going north.
	 */
	@GameTest(maxTicks = 600)
	public void builderTurnsTheBuildByItsFacing(GameTestHelper helper) {
		floor(helper);
		BlockPos pos = new BlockPos(3, 2, 3);
		BuilderBlockEntity builder = placeBuilder(helper, pos);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		helper.useBlock(pos, player);
		check(helper, helper.getBlockState(pos).getValue(BuilderBlock.FACING) == Direction.SOUTH,
				"the wrench turned the builder to " + helper.getBlockState(pos).getValue(BuilderBlock.FACING));
		builder.setItem(1, new ItemStack(Items.COBBLESTONE, 2));
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, template(helper, filled(2, 1, 1), "line"));
		countWorks(helper, builder);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(new BlockPos(4, 2, 3)).is(Blocks.COBBLESTONE), "no cobblestone east of the builder");
					check(helper, helper.getBlockState(new BlockPos(4, 2, 2)).is(Blocks.COBBLESTONE), "no cobblestone north-east of the builder");
					check(helper, count(helper, Blocks.COBBLESTONE) == 2, count(helper, Blocks.COBBLESTONE) + " cobblestone placed, not 2");
				})
				.thenSucceed();
	}

	/**
	 * Asking for an area beside a position whose neighbours' chunks are not loaded finds none and
	 * loads no chunk (without the guard, reading a neighbour's block entity would load it).
	 */
	@GameTest
	public void areaProviderNearbyLoadsNoChunk(GameTestHelper helper) {
		BlockPos far = helper.absolutePos(new BlockPos(1, 2, 1)).offset(100_000, 0, 100_000);
		check(helper, !helper.getLevel().isLoaded(far.east()), "the far chunk is already loaded");
		check(helper, AreaProvider.nearby(helper.getLevel(), far) == null, "an area was found in unloaded chunks");
		for (Direction direction : AreaProvider.NEIGHBOURS) {
			check(helper, !helper.getLevel().isLoaded(far.relative(direction)), "asking loaded the chunk " + direction);
		}
		helper.succeed();
	}

	// helpers

	/**
	 * Saves the builder and reads the tag into a fresh one: the items, box, done, MJ and path come
	 * back as they were.
	 */
	private static void checkRoundTrip(GameTestHelper helper, BuilderBlockEntity builder) {
		CompoundTag tag = builder.saveWithoutMetadata(helper.getLevel().registryAccess());
		BuilderBlockEntity fresh = new BuilderBlockEntity(builder.getBlockPos(), builder.getBlockState());
		fresh.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		for (int slot = 0; slot < BuilderBlockEntity.SLOTS; slot++) {
			check(helper, ItemStack.matches(fresh.getItem(slot), builder.getItem(slot)), "slot " + slot + " read back as " + fresh.getItem(slot));
		}
		check(helper, java.util.Objects.equals(fresh.box(), builder.box()), "the box read back as " + fresh.box() + ", not " + builder.box());
		check(helper, fresh.done() == builder.done(), "done read back as " + fresh.done());
		check(helper, fresh.buffer().stored() == builder.buffer().stored(), "the MJ read back as " + fresh.buffer().stored());
		check(helper, fresh.path().equals(builder.path()), "the path read back as " + fresh.path() + ", not " + builder.path());
	}

	/** The builder's spot in the tests that place a build south of it. */
	private static final BlockPos BUILDER = new BlockPos(1, 2, 1);

	/**
	 * Keeps the builder's store full, 25 MJ every tick it is below that; returns the count of works,
	 * one each time the store is found empty (a work takes all 25 MJ; the 1 MJ loss never empties it).
	 */
	private static int[] countWorks(GameTestHelper helper, BuilderBlockEntity builder) {
		int[] works = new int[1];
		builder.buffer().setStored(BuilderBlockEntity.MJ_PER_STEP);
		helper.onEachTick(() -> {
			float stored = builder.buffer().stored();
			if (stored < BuilderBlockEntity.MJ_PER_STEP) {
				if (stored == 0) {
					works[0]++;
				}
				builder.buffer().setStored(BuilderBlockEntity.MJ_PER_STEP);
			}
		});
		return works;
	}

	/** A template of the given size, every cell "block", anchored one block north of its north-west corner. */
	private static Blueprint<Boolean> filled(int sizeX, int sizeY, int sizeZ) {
		Blueprint<Boolean> template = new Blueprint<>(Blueprint.Kind.TEMPLATE, sizeX, sizeY, sizeZ);
		for (int x = 0; x < sizeX; x++) {
			for (int y = 0; y < sizeY; y++) {
				for (int z = 0; z < sizeZ; z++) {
					template.set(x, y, z, true);
				}
			}
		}
		template.setAnchor(0, 0, -1);
		return template;
	}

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
