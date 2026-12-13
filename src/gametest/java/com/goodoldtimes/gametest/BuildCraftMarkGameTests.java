package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.buildcraft.BuildCraftBuilders;
import com.goodoldtimes.buildcraft.LandMarkBlock;
import com.goodoldtimes.buildcraft.LandMarkBlockEntity;
import com.goodoldtimes.buildcraft.builders.Box;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of the land mark and the path mark of BuildCraft Builders. */
public class BuildCraftMarkGameTests {
	/** The origin of the land mark group: the mark clicked. */
	private static final BlockPos ORIGIN = new BlockPos(1, 2, 1);
	/** The partner on the x axis, 4 blocks east. */
	private static final BlockPos ON_X = new BlockPos(5, 2, 1);
	/** The partner on the z axis, 3 blocks south. */
	private static final BlockPos ON_Z = new BlockPos(1, 2, 4);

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
		check(helper, expected.equals(origin.area()), "the box is " + origin.area() + ", not " + expected);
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
			check(helper, expected.equals(loaded.area()), "after the reload the box is " + loaded.area());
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
		check(helper, single.equals(origin.area()), "the origin offers " + origin.area());

		helper.setBlock(ON_Z.below(), Blocks.AIR);
		check(helper, helper.getBlockState(ON_Z).isAir(), "the z mark stayed without its stone: " + helper.getBlockState(ON_Z));
		helper.succeed();
	}

	/** A land mark standing on a stone block placed below it. */
	private static void placeMark(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos.below(), Blocks.STONE);
		helper.setBlock(pos, BuildCraftBuilders.LAND_MARK.defaultBlockState().setValue(LandMarkBlock.FACING, Direction.UP));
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
		BlockPos at = helper.absolutePos(pos);
		BlockState state = helper.getBlockState(pos);
		LandMarkBlockEntity fresh = new LandMarkBlockEntity(at, state);
		fresh.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		helper.getLevel().setBlockEntity(fresh);
	}
}
