package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.buildcraft.AreaProvider;
import com.goodoldtimes.buildcraft.BuildCraftBuilders;
import com.goodoldtimes.buildcraft.BuildCraftFactory;
import com.goodoldtimes.buildcraft.QuarryBlock;
import com.goodoldtimes.buildcraft.QuarryBlockEntity;
import com.goodoldtimes.buildcraft.LandMarkBlock;
import com.goodoldtimes.buildcraft.LandMarkBlockEntity;
import com.goodoldtimes.buildcraft.PathMarkBlock;
import com.goodoldtimes.buildcraft.PathMarkBlockEntity;
import com.goodoldtimes.buildcraft.builders.Box;
import com.goodoldtimes.buildcraft.factory.QuarryArea;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;

import java.util.List;
import java.util.function.BiFunction;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the land mark and the path mark of BuildCraft Builders. */
public class BuildCraftMarkGameTests {
	/** The origin of the land mark group: the mark clicked. */
	private static final BlockPos ORIGIN = new BlockPos(1, 2, 1);
	/** The partner on the x axis, 4 blocks east. */
	private static final BlockPos ON_X = new BlockPos(5, 2, 1);
	/** The partner on the z axis, 3 blocks south. */
	private static final BlockPos ON_Z = new BlockPos(1, 2, 4);
	/** The air structure of the quarry's tests ({@code BuildCraftFactoryGameTests}). */
	private static final String QUARRY_AREA = "good-old-times-gametest:quarry_area";
	/** The quarry's spot in that structure. */
	private static final BlockPos QUARRY = new BlockPos(1, 1, 6);

	/**
	 * Three land marks on stone; a click on the first links the other two on x and z: the box runs x
	 * 1 to 5, z 1 to 4, at the marks' height, and every mark holds the same group. Only the origin
	 * saves, and a reload (fresh block entities read from the saved tags) links the group again. A
	 * powered mark shows a signal line on its free axis only.
	 */
	@GameTest
	public void landMarksLinkIntoABox(GameTestHelper helper) {
		placeMark(helper, ORIGIN);
		placeMark(helper, ON_X);
		placeMark(helper, ON_Z);
		helper.useBlock(ORIGIN, helper.makeMockPlayer(GameType.SURVIVAL));

		LandMarkBlockEntity origin = mark(helper, ORIGIN);
		Box expected = box(helper, 1, 2, 1, 5, 2, 4);
		check(helper, expected.equals(origin.box()), "the box is " + origin.box() + ", not " + expected);
		check(helper, mark(helper, ON_X).group() == origin.group(), "the x mark holds another group");
		check(helper, mark(helper, ON_Z).group() == origin.group(), "the z mark holds another group");

		CompoundTag originTag = origin.saveWithoutMetadata(helper.getLevel().registryAccess());
		CompoundTag xTag = mark(helper, ON_X).saveWithoutMetadata(helper.getLevel().registryAccess());
		CompoundTag zTag = mark(helper, ON_Z).saveWithoutMetadata(helper.getLevel().registryAccess());
		check(helper, originTag.contains("origin") && originTag.contains("axisX") && originTag.contains("axisZ")
				&& !originTag.contains("axisY"), "the origin saved " + originTag);
		check(helper, !xTag.contains("origin") && !xTag.contains("axisX") && !zTag.contains("origin") && !zTag.contains("axisZ"),
				"an axis mark saved " + xTag + " " + zTag);

		helper.setBlock(ON_Z.south(), Blocks.REDSTONE_BLOCK);
		CompoundTag drawn = mark(helper, ON_Z).getUpdateTag(helper.getLevel().registryAccess());
		check(helper, drawn.getIntOr("signals", -1) == 2, "the powered z mark sends signals " + drawn);
		CompoundTag drawnBox = origin.getUpdateTag(helper.getLevel().registryAccess());
		check(helper, drawnBox.getIntArray("box").isPresent(), "the origin sends no box " + drawnBox);

		reload(helper, ON_X, xTag);
		reload(helper, ON_Z, zTag);
		reload(helper, ORIGIN, originTag);
		helper.succeedWhen(() -> {
			LandMarkBlockEntity loaded = mark(helper, ORIGIN);
			check(helper, loaded != origin, "the origin was not replaced");
			check(helper, expected.equals(loaded.box()), "after the reload the box is " + loaded.box());
			check(helper, mark(helper, ON_X).group() == loaded.group(), "after the reload the x mark holds another group");
			check(helper, mark(helper, ON_Z).group() == loaded.group(), "after the reload the z mark holds another group");
		});
	}

	/**
	 * Breaking the x mark dissolves the group: the origin and the z mark hold no group and the origin
	 * offers its own block. The z mark, its stone gone, pops off.
	 */
	@GameTest
	public void brokenLandMarkDissolvesTheGroup(GameTestHelper helper) {
		placeMark(helper, ORIGIN);
		placeMark(helper, ON_X);
		placeMark(helper, ON_Z);
		helper.useBlock(ORIGIN, helper.makeMockPlayer(GameType.SURVIVAL));
		check(helper, mark(helper, ORIGIN).group().isSet(), "the click linked nothing");

		helper.destroyBlock(ON_X);
		LandMarkBlockEntity origin = mark(helper, ORIGIN);
		check(helper, !origin.group().isSet(), "the origin still holds a group");
		check(helper, !mark(helper, ON_Z).group().isSet(), "the z mark still holds a group");
		Box single = box(helper, 1, 2, 1, 1, 2, 1);
		check(helper, single.equals(origin.box()), "the origin offers " + origin.box());

		helper.setBlock(ON_Z.below(), Blocks.AIR);
		check(helper, helper.getBlockState(ON_Z).isAir(), "the z mark stayed without its stone: " + helper.getBlockState(ON_Z));
		helper.succeed();
	}

	/**
	 * Three path marks in a row, 2 blocks apart. A click on the first links it to the middle one (the
	 * nearest); a click on the last links it to the middle one too: the path from the first lists the
	 * three in walking order. The middle mark saves both links, and after a reload (fresh block
	 * entities read from the saved tags) it holds both again and the path is the same.
	 */
	@GameTest
	public void pathMarksLinkIntoAPath(GameTestHelper helper) {
		BlockPos first = new BlockPos(1, 2, 1);
		BlockPos middle = new BlockPos(3, 2, 1);
		BlockPos last = new BlockPos(5, 2, 1);
		for (BlockPos pos : new BlockPos[] { first, middle, last }) {
			placeMark(helper, pos, BuildCraftBuilders.PATH_MARK);
		}
		List<Cell> walk = List.of(cell(helper, first), cell(helper, middle), cell(helper, last));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		PathMarkBlockEntity[] before = new PathMarkBlockEntity[1];
		helper.useBlock(first, player);
		check(helper, pathMark(helper, first).links().searching(), "the click started no search");
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, pathMark(helper, first).links().isLinkedTo(cell(helper, middle)),
						"the first mark is not linked to the middle one"))
				.thenExecute(() -> helper.useBlock(last, player))
				.thenWaitUntil(() -> check(helper, pathMark(helper, last).links().isLinkedTo(cell(helper, middle)),
						"the last mark is not linked to the middle one"))
				.thenExecute(() -> {
					List<Cell> path = pathMark(helper, first).path();
					check(helper, walk.equals(path), "the path is " + path + ", not " + walk);
					check(helper, pathMark(helper, middle).links().isFullyConnected(), "the middle mark is not fully linked");
					before[0] = pathMark(helper, middle);
					CompoundTag tag = pathMark(helper, middle).saveWithoutMetadata(helper.getLevel().registryAccess());
					check(helper, tag.contains("link0") && tag.contains("link1"), "the middle mark saved " + tag);
					CompoundTag firstTag = pathMark(helper, first).saveWithoutMetadata(helper.getLevel().registryAccess());
					CompoundTag lastTag = pathMark(helper, last).saveWithoutMetadata(helper.getLevel().registryAccess());
					reload(helper, middle, tag, PathMarkBlockEntity::new);
					reload(helper, first, firstTag, PathMarkBlockEntity::new);
					reload(helper, last, lastTag, PathMarkBlockEntity::new);
				})
				.thenWaitUntil(() -> {
					PathMarkBlockEntity loaded = pathMark(helper, middle);
					check(helper, loaded != before[0], "the middle mark was not replaced");
					check(helper, loaded.links().isLinkedTo(cell(helper, first)) && loaded.links().isLinkedTo(cell(helper, last)),
							"after the reload the middle mark links " + loaded.links().link(0) + " and " + loaded.links().link(1));
					List<Cell> path = pathMark(helper, first).path();
					check(helper, walk.equals(path), "after the reload the path is " + path);
				})
				.thenSucceed();
	}

	/**
	 * A linked group of three land marks and a lone mark. Asked from the spot east of the origin (x-1
	 * comes before z+1, where the lone mark stands), the provider is the origin and hands the
	 * group's box; asked from beside the lone mark only, the lone mark hands its own block. Removing
	 * the group takes the three marks out and drops one land mark item at each; the lone mark, in no
	 * group, stays when asked to go.
	 */
	@GameTest
	public void areaProviderHandsTheBoxAndDropsTheMarks(GameTestHelper helper) {
		BlockPos lone = new BlockPos(2, 2, 2);
		placeMark(helper, ORIGIN);
		placeMark(helper, ON_X);
		placeMark(helper, ON_Z);
		placeMark(helper, lone);
		helper.useBlock(ORIGIN, helper.makeMockPlayer(GameType.SURVIVAL));

		AreaProvider group = AreaProvider.nearby(helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 1)));
		check(helper, group == mark(helper, ORIGIN), "beside the origin the provider is " + group);
		Box expected = box(helper, 1, 2, 1, 5, 2, 4);
		check(helper, expected.equals(group.box()), "the provider hands " + group.box() + ", not " + expected);

		AreaProvider single = AreaProvider.nearby(helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 3)));
		check(helper, single == mark(helper, lone), "beside the lone mark the provider is " + single);
		check(helper, box(helper, 2, 2, 2, 2, 2, 2).equals(single.box()), "the lone mark hands " + single.box());
		check(helper, AreaProvider.nearby(helper.getLevel(), helper.absolutePos(new BlockPos(6, 2, 6))) == null,
				"a spot with no mark beside it found a provider");

		group.removeFromWorld();
		for (BlockPos pos : new BlockPos[] { ORIGIN, ON_X, ON_Z }) {
			check(helper, helper.getBlockState(pos).isAir(), "the mark at " + pos + " is still there");
			helper.assertItemEntityCountIs(BuildCraftBuilders.LAND_MARK_ITEM, pos, 0.5, 1);
		}
		single.removeFromWorld();
		check(helper, helper.getBlockState(lone).is(BuildCraftBuilders.LAND_MARK), "the lone mark was taken out");
		int dropped = helper.getEntities(EntityTypes.ITEM).stream().filter(item -> item.getItem().is(BuildCraftBuilders.LAND_MARK_ITEM))
				.mapToInt(item -> item.getItem().getCount()).sum();
		check(helper, dropped == 3, dropped + " land mark items lie in the test, not 3");
		helper.succeed();
	}

	/**
	 * Placement: a clicked block that can hold the post wins; otherwise the first neighbour that can,
	 * in the order west, east, north, south, below, above (the clicked glass, south, cannot); with
	 * none, no placement. A mark held from the west pops when its stone goes.
	 */
	@GameTest
	public void landMarkPlacementFallsBackInOrder(GameTestHelper helper) {
		BlockPos spot = new BlockPos(3, 3, 3);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(spot.below(), Blocks.STONE);
		helper.setBlock(spot.west(), Blocks.STONE);
		check(helper, placed(helper, player, spot.below(), Direction.UP) == Direction.UP, "the clicked stone below did not hold the post");

		helper.setBlock(spot.east(), Blocks.STONE);
		helper.setBlock(spot.north(), Blocks.STONE);
		helper.setBlock(spot.above(), Blocks.STONE);
		helper.setBlock(spot.south(), Blocks.GLASS);
		BlockPos[] supports = { spot.west(), spot.east(), spot.north(), spot.below(), spot.above() };
		Direction[] expected = { Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.UP, Direction.DOWN };
		for (int i = 0; i < supports.length; i++) {
			Direction facing = placed(helper, player, spot.south(), Direction.NORTH);
			check(helper, facing == expected[i], "step " + i + ": the post points " + facing + ", not " + expected[i]);
			helper.setBlock(supports[i], Blocks.AIR);
		}
		Direction none = placed(helper, player, spot.south(), Direction.NORTH);
		check(helper, none == null, "with no support the post still points " + none);

		BlockPos held = new BlockPos(6, 3, 6);
		helper.setBlock(held.west(), Blocks.STONE);
		helper.setBlock(held, BuildCraftBuilders.LAND_MARK.defaultBlockState().setValue(LandMarkBlock.FACING, Direction.EAST));
		helper.setBlock(held.west(), Blocks.AIR);
		check(helper, helper.getBlockState(held).isAir(), "the mark stayed without its stone: " + helper.getBlockState(held));
		helper.succeed();
	}

	/**
	 * Three land marks east of a quarry linked into a 5 x 5 box, x 2 to 6 and z 6 to 10 at the
	 * quarry's height: on its first tick the quarry takes that box, raised to a height of 5, and the
	 * three marks leave the world, each lying as a land mark item.
	 */
	@GameTest(structure = QUARRY_AREA)
	public void quarryTakesTheMarkedBox(GameTestHelper helper) {
		BlockPos origin = new BlockPos(2, 1, 6);
		BlockPos onX = new BlockPos(6, 1, 6);
		BlockPos onZ = new BlockPos(2, 1, 10);
		placeMark(helper, origin);
		placeMark(helper, onX);
		placeMark(helper, onZ);
		helper.useBlock(origin, helper.makeMockPlayer(GameType.SURVIVAL));
		QuarryBlockEntity quarry = placeQuarry(helper);
		helper.succeedWhen(() -> {
			QuarryArea box = quarry.box();
			check(helper, box != null, "the quarry took no box");
			Box marked = box(helper, 2, 1, 6, 6, 5, 10);
			QuarryArea expected = new QuarryArea(marked.xMin(), marked.yMin(), marked.zMin(), marked.xMax(), marked.yMax(), marked.zMax());
			check(helper, expected.equals(box), "the quarry took " + box + ", not " + expected);
			for (BlockPos pos : new BlockPos[] { origin, onX, onZ }) {
				check(helper, !helper.getBlockState(pos).is(BuildCraftBuilders.LAND_MARK), "the mark at " + pos + " is still there");
				helper.assertItemEntityCountIs(BuildCraftBuilders.LAND_MARK_ITEM, pos, 1, 1);
			}
			helper.setBlock(QUARRY, Blocks.AIR);
		});
	}

	/**
	 * Two land marks east of a quarry linked on x only: the box is 1 deep, under 3, so the quarry
	 * takes its default box; the marks leave the world all the same, each lying as an item.
	 */
	@GameTest(structure = QUARRY_AREA)
	public void quarryWithTooSmallMarksFallsBackToTheDefaultBox(GameTestHelper helper) {
		BlockPos origin = new BlockPos(2, 1, 6);
		BlockPos onX = new BlockPos(6, 1, 6);
		placeMark(helper, origin);
		placeMark(helper, onX);
		helper.useBlock(origin, helper.makeMockPlayer(GameType.SURVIVAL));
		check(helper, mark(helper, origin).group().isSet(), "the click linked nothing");
		QuarryBlockEntity quarry = placeQuarry(helper);
		helper.succeedWhen(() -> {
			QuarryArea box = quarry.box();
			BlockPos at = helper.absolutePos(QUARRY);
			QuarryArea expected = QuarryArea.defaultBox(at.getX(), at.getY(), at.getZ(), QuarryArea.Looking.of(1, 0));
			check(helper, expected.equals(box), "the quarry took " + box + ", not " + expected);
			for (BlockPos pos : new BlockPos[] { origin, onX }) {
				check(helper, !helper.getBlockState(pos).is(BuildCraftBuilders.LAND_MARK), "the mark at " + pos + " is still there");
				helper.assertItemEntityCountIs(BuildCraftBuilders.LAND_MARK_ITEM, pos, 1, 1);
			}
			helper.setBlock(QUARRY, Blocks.AIR);
		});
	}

	/** A quarry at {@link #QUARRY} facing west, so its default box lies east of it; no MJ is given. */
	private static QuarryBlockEntity placeQuarry(GameTestHelper helper) {
		helper.setBlock(QUARRY, BuildCraftFactory.QUARRY.defaultBlockState().setValue(QuarryBlock.FACING, Direction.WEST));
		return helper.getBlockEntity(QUARRY, QuarryBlockEntity.class);
	}

	/**
	 * A path mark never joins a land mark group, so once powered it shows a signal line on all three
	 * axes, in the land mark's {@code signals} tag; the client reads them back. Unpowered again, none.
	 */
	@GameTest
	public void poweredPathMarkShowsItsSignalAxes(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		placeMark(helper, pos, BuildCraftBuilders.PATH_MARK);
		check(helper, pathMark(helper, pos).getUpdateTag(helper.getLevel().registryAccess()).getIntOr("signals", -1) == 0,
				"the unpowered path mark sends signals");

		helper.setBlock(pos.east(), Blocks.REDSTONE_BLOCK);
		PathMarkBlockEntity mark = pathMark(helper, pos);
		check(helper, mark.powered(), "the path mark beside a redstone block is not powered");
		CompoundTag drawn = mark.getUpdateTag(helper.getLevel().registryAccess());
		check(helper, drawn.getIntOr("signals", -1) == 7, "the powered path mark sends signals " + drawn);
		PathMarkBlockEntity client = new PathMarkBlockEntity(helper.absolutePos(pos), helper.getBlockState(pos));
		client.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), drawn));
		for (int axis = 0; axis < 3; axis++) {
			check(helper, client.drawsSignal(axis), "the client draws no signal on axis " + axis);
		}

		helper.setBlock(pos.east(), Blocks.AIR);
		check(helper, !mark.powered(), "the path mark stayed powered");
		check(helper, mark.getUpdateTag(helper.getLevel().registryAccess()).getIntOr("signals", -1) == 0,
				"the path mark without power still sends signals");
		helper.succeed();
	}

	/**
	 * A click starts the search and the block turns active at once; when the search links the other
	 * mark it ends and the block is plain again, links kept. A block left active with no search (as
	 * loaded from a save, where no search is kept) is cleared on the next tick.
	 */
	@GameTest
	public void pathMarkIsActiveWhileItSearches(GameTestHelper helper) {
		BlockPos first = new BlockPos(1, 2, 1);
		BlockPos second = new BlockPos(4, 2, 1);
		BlockPos lone = new BlockPos(1, 2, 5);
		placeMark(helper, first, BuildCraftBuilders.PATH_MARK);
		placeMark(helper, second, BuildCraftBuilders.PATH_MARK);
		check(helper, !helper.getBlockState(first).getValue(PathMarkBlock.ACTIVE), "a new path mark is active");

		helper.useBlock(first, helper.makeMockPlayer(GameType.SURVIVAL));
		check(helper, helper.getBlockState(first).getValue(PathMarkBlock.ACTIVE), "the click left the path mark plain");
		check(helper, pathMark(helper, first).links().searching(), "the search was lost with the state change");
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, pathMark(helper, first).links().isLinkedTo(cell(helper, second)),
						"the first mark is not linked to the second one"))
				.thenExecute(() -> {
					check(helper, !helper.getBlockState(first).getValue(PathMarkBlock.ACTIVE), "the path mark stayed active after its search");
					check(helper, !helper.getBlockState(second).getValue(PathMarkBlock.ACTIVE), "the found mark turned active");
					placeMark(helper, lone, BuildCraftBuilders.PATH_MARK);
					helper.setBlock(lone, helper.getBlockState(lone).setValue(PathMarkBlock.ACTIVE, true));
				})
				.thenWaitUntil(() -> check(helper, !helper.getBlockState(lone).getValue(PathMarkBlock.ACTIVE),
						"a path mark with no search stays active"))
				.thenExecute(() -> check(helper, pathMark(helper, first).links().isLinkedTo(cell(helper, second)),
						"the link was lost"))
				.thenSucceed();
	}

	/**
	 * A path mark is an area provider: asked from beside it, it hands its own block and stays in the
	 * world when asked to go. A quarry there takes the default box, the one block being under 3 wide.
	 */
	@GameTest
	public void pathMarkOffersItsOwnBlockAsArea(GameTestHelper helper) {
		BlockPos pos = new BlockPos(2, 2, 2);
		placeMark(helper, pos, BuildCraftBuilders.PATH_MARK);
		BlockPos beside = helper.absolutePos(pos.west());
		AreaProvider provider = AreaProvider.nearby(helper.getLevel(), beside);
		check(helper, provider == pathMark(helper, pos), "beside the path mark the provider is " + provider);
		Box own = box(helper, 2, 2, 2, 2, 2, 2);
		check(helper, own.equals(provider.box()), "the path mark hands " + provider.box());

		QuarryArea fallback = QuarryArea.defaultBox(beside.getX(), beside.getY(), beside.getZ(), QuarryArea.Looking.of(1, 0));
		QuarryArea taken = QuarryArea.fromMarks(provider.box(), beside.getX(), beside.getY(), beside.getZ(), QuarryArea.Looking.of(1, 0));
		check(helper, fallback.equals(taken), "a quarry beside the path mark takes " + taken + ", not " + fallback);

		provider.removeFromWorld();
		check(helper, helper.getBlockState(pos).is(BuildCraftBuilders.PATH_MARK), "the path mark was taken out");
		helper.assertItemEntityCountIs(BuildCraftBuilders.PATH_MARK_ITEM, pos, 2, 0);
		helper.succeed();
	}

	/**
	 * The direction a land mark would point if placed by clicking {@code face} of the block at
	 * {@code clicked}; null when it cannot be placed.
	 */
	private static @Nullable Direction placed(GameTestHelper helper, Player player, BlockPos clicked, Direction face) {
		BlockPos at = helper.absolutePos(clicked);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), face, at, false);
		BlockPlaceContext context = new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND,
				new ItemStack(BuildCraftBuilders.LAND_MARK_ITEM), hit);
		BlockState state = BuildCraftBuilders.LAND_MARK.getStateForPlacement(context);
		return state == null ? null : state.getValue(LandMarkBlock.FACING);
	}

	/** A land mark standing on a stone block placed below it. */
	private static void placeMark(GameTestHelper helper, BlockPos pos) {
		placeMark(helper, pos, BuildCraftBuilders.LAND_MARK);
	}

	/** A mark of either kind standing on a stone block placed below it. */
	private static void placeMark(GameTestHelper helper, BlockPos pos, LandMarkBlock block) {
		helper.setBlock(pos.below(), Blocks.STONE);
		helper.setBlock(pos, block.defaultBlockState().setValue(LandMarkBlock.FACING, Direction.UP));
	}

	private static PathMarkBlockEntity pathMark(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, PathMarkBlockEntity.class);
	}

	/** The world cell of a position given in test coordinates. */
	private static Cell cell(GameTestHelper helper, BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		return new Cell(at.getX(), at.getY(), at.getZ());
	}

	private static LandMarkBlockEntity mark(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, LandMarkBlockEntity.class);
	}

	/** A box given in test coordinates, in world coordinates. */
	private static Box box(GameTestHelper helper, int x0, int y0, int z0, int x1, int y1, int z1) {
		BlockPos min = helper.absolutePos(new BlockPos(x0, y0, z0));
		BlockPos max = helper.absolutePos(new BlockPos(x1, y1, z1));
		return new Box(Math.min(min.getX(), max.getX()), Math.min(min.getY(), max.getY()), Math.min(min.getZ(), max.getZ()),
				Math.max(min.getX(), max.getX()), Math.max(min.getY(), max.getY()), Math.max(min.getZ(), max.getZ()));
	}

	/** Puts a fresh land mark block entity, read from {@code tag}, in place of the one at {@code pos}. */
	private static void reload(GameTestHelper helper, BlockPos pos, CompoundTag tag) {
		reload(helper, pos, tag, LandMarkBlockEntity::new);
	}

	/** Puts a fresh block entity, made by {@code factory} and read from {@code tag}, in place of the one at {@code pos}. */
	private static void reload(GameTestHelper helper, BlockPos pos, CompoundTag tag, BiFunction<BlockPos, BlockState, ? extends BlockEntity> factory) {
		BlockPos at = helper.absolutePos(pos);
		BlockState state = helper.getBlockState(pos);
		BlockEntity fresh = factory.apply(at, state);
		fresh.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		helper.getLevel().setBlockEntity(fresh);
	}
}
