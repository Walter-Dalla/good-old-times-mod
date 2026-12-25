package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerWireKit.NO_COLOUR;
import static com.goodoldtimes.gametest.RedPowerWireKit.edge;
import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;
import static com.goodoldtimes.gametest.RedPowerWireKit.wire;
import static com.goodoldtimes.gametest.RedPowerWireKit.wireAt;

import java.util.List;

import com.goodoldtimes.redpower.wiring.WireKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** The RedPower wires beside the game's own redstone, both ways. */
public class RedPowerWireRedstoneGameTests {
	private static final BlockPos MIDDLE = new BlockPos(3, 3, 3);

	static {
		RedPowerWireKit.register();
	}

	// ---- who joins ----

	/** Beside it, one block higher and one block lower, as the game's dust does with dust. */
	@GameTest
	public void dustTurnsTowardAWireOnEverySide(GameTestHelper helper) {
		for (WireKind kind : new WireKind[] {WireKind.RED_ALLOY, WireKind.INSULATED}) {
			int colour = kind == WireKind.INSULATED ? 4 : NO_COLOUR;
			for (Direction side : Direction.Plane.HORIZONTAL) {
				for (int up = -1; up <= 1; up++) {
					BlockPos at = MIDDLE.relative(side).above(up);
					onStone(helper, at, kind, colour);
					dust(helper, MIDDLE);
					String where = kind + " to the " + side + ", " + up + " higher";
					helper.assertValueEqual(sideOf(helper, side), up == 1 ? RedstoneSide.UP : RedstoneSide.SIDE, "the dust, " + where);
					helper.assertValueEqual(sideOf(helper, side.getClockWise()), RedstoneSide.NONE, "the dust across, " + where);
					helper.assertValueEqual(wireAt(helper, at).renderData().connected(), up == 0 ? edge(Direction.DOWN, side.getOpposite()) : 0,
							"what the wire is joined to, " + where);
					clear(helper, MIDDLE, at, at.below());
				}
			}
		}
		helper.succeed();
	}

	/** The dust has a neighbour of its own to turn to: alone it would be a cross whatever stands beside it. */
	@GameTest
	public void aCableIgnoresDust(GameTestHelper helper) {
		for (WireKind kind : new WireKind[] {WireKind.CABLE, WireKind.BLUE_ALLOY}) {
			dust(helper, MIDDLE.north());
			dust(helper, MIDDLE);
			onStone(helper, MIDDLE.east(), kind, NO_COLOUR);
			helper.assertValueEqual(sideOf(helper, Direction.NORTH), RedstoneSide.SIDE, "the dust toward the other dust");
			helper.assertValueEqual(sideOf(helper, Direction.EAST), RedstoneSide.NONE, "the dust toward " + kind);
			helper.assertValueEqual(wireAt(helper, MIDDLE.east()).renderData().connected(), 0, "what is joined to " + kind);
			clear(helper, MIDDLE.east(), MIDDLE, MIDDLE.north());
		}
		helper.succeed();
	}

	/** As the repeater of the original: its two ends, and only for a wire on the floor. */
	@GameTest
	public void aComparatorJoinsOnlyFrontAndBack(GameTestHelper helper) {
		for (Block block : new Block[] {Blocks.COMPARATOR, Blocks.REPEATER}) {
			for (Direction facing : Direction.Plane.HORIZONTAL) {
				helper.setBlock(MIDDLE.below(), Blocks.STONE);
				helper.setBlock(MIDDLE, block.defaultBlockState().setValue(DiodeBlock.FACING, facing));
				for (Direction side : Direction.Plane.HORIZONTAL) {
					BlockPos at = MIDDLE.relative(side);
					helper.setBlock(at.below(), Blocks.STONE);
					helper.setBlock(at.relative(side.getClockWise()), Blocks.STONE);
					wire(helper, at, WireKind.RED_ALLOY, NO_COLOUR, Direction.DOWN, side.getClockWise());
					int expected = side.getAxis() == facing.getAxis() ? edge(Direction.DOWN, side.getOpposite()) : 0;
					helper.assertValueEqual(wireAt(helper, at).renderData().connected(), expected, "the wire " + side + " of " + block + " that faces " + facing);
					clear(helper, at, at.relative(side.getClockWise()));
				}
				clear(helper, MIDDLE);
			}
		}
		helper.succeed();
	}

	/** Up and down too, where a wire on a wall reaches it. */
	@GameTest
	public void anObserverJoinsOnlyAtItsBack(GameTestHelper helper) {
		for (Direction facing : Direction.values()) {
			joins(helper, Blocks.OBSERVER.defaultBlockState().setValue(ObserverBlock.FACING, facing), List.of(facing.getOpposite()));
		}
		helper.succeed();
	}

	@GameTest
	public void theBlocksOfTheOriginalJoinAsTheyDid(GameTestHelper helper) {
		List<Direction> all = List.of(Direction.values());
		for (Direction facing : Direction.values()) {
			joins(helper, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, facing), all.stream().filter(side -> side != facing).toList());
		}
		for (Block block : new Block[] {Blocks.DISPENSER, Blocks.REDSTONE_BLOCK, Blocks.TARGET}) {
			joins(helper, block.defaultBlockState(), all);
		}
		for (Block block : new Block[] {Blocks.STONE, Blocks.REDSTONE_LAMP}) {
			joins(helper, block.defaultBlockState(), List.of());
		}
		helper.succeed();
	}

	/** Puts a wire on each side of a block in turn, held by something else, and asks which of them it joins. */
	private static void joins(GameTestHelper helper, BlockState state, List<Direction> expected) {
		helper.setBlock(MIDDLE, state, Block.UPDATE_CLIENTS);
		for (Direction side : Direction.values()) {
			Direction wall = side.getAxis().isVertical() ? Direction.NORTH : Direction.DOWN;
			BlockPos at = MIDDLE.relative(side);
			helper.setBlock(at.relative(wall), Blocks.STONE);
			wire(helper, at, WireKind.INSULATED, 0, wall);
			helper.assertValueEqual(wireAt(helper, at).renderData().connected(), expected.contains(side) ? edge(wall, side.getOpposite()) : 0,
					"the wire " + side + " of " + state);
			clear(helper, at, at.relative(wall));
		}
		clear(helper, MIDDLE);
	}

	/** Dust on a stone of its own. It works its shape out when a block above it changes, not when it is set. */
	private static void dust(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at.below(), Blocks.STONE);
		helper.setBlock(at, Blocks.REDSTONE_WIRE);
		helper.setBlock(at.above(), Blocks.GLASS);
		helper.setBlock(at.above(), Blocks.AIR);
	}

	private static RedstoneSide sideOf(GameTestHelper helper, Direction side) {
		return helper.getBlockState(MIDDLE).getValue(RedstoneWireBlock.PROPERTY_BY_DIRECTION.get(side));
	}

	private static void clear(GameTestHelper helper, BlockPos... all) {
		for (BlockPos at : all) {
			helper.setBlock(at, Blocks.AIR);
		}
	}
}
