package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerWireKit.NO_COLOUR;
import static com.goodoldtimes.gametest.RedPowerWireKit.edge;
import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;
import static com.goodoldtimes.gametest.RedPowerWireKit.strengthIs;
import static com.goodoldtimes.gametest.RedPowerWireKit.wire;
import static com.goodoldtimes.gametest.RedPowerWireKit.wireAt;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.WireWorld;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/** The RedPower wires beside the game's own redstone, both ways. */
public class RedPowerWireRedstoneGameTests {
	private static final BlockPos MIDDLE = new BlockPos(3, 3, 3);

	/** Where the scenes larger than a structure stand, each at its own distance. */
	private static final int FAR_LINE = 70_000;
	private static final int FAR_BORDER = 71_000;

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

	// ---- what a wire reads ----

	@GameTest
	public void dustFifteenGivesFourteenAndDiesAfterFourteenWires(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos start = helper.absolutePos(MIDDLE).offset(0, 0, FAR_LINE);
		level.setBlockAndUpdate(start.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(start, Blocks.REDSTONE_WIRE.defaultBlockState());
		List<WireCore> line = new ArrayList<>();
		for (int step = 1; step <= 16; step++) {
			line.add(onStone(level, start.east(step), WireKind.RED_ALLOY, NO_COLOUR));
		}
		for (boolean lit : new boolean[] {true, false}) {
			level.setBlockAndUpdate(start.west(), (lit ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
			helper.assertValueEqual(level.getBlockState(start).getValue(RedstoneWireBlock.POWER), lit ? 15 : 0, "the dust");
			for (int wire = 0; wire < line.size(); wire++) {
				helper.assertValueEqual(line.get(wire).strength(0, 0), lit ? Math.max(0, 14 - wire) : 0, "the wire " + wire);
			}
		}
		helper.succeed();
	}

	/** The composter holds one layer, which a comparator reads as 1. */
	@GameTest
	public void aComparatorAtLevelOneLightsTheWholeLine(GameTestHelper helper) {
		BlockPos comparator = new BlockPos(1, 3, 3);
		BlockPos lamp = comparator.east(4);
		for (int step = 1; step <= 3; step++) {
			onStone(helper, comparator.east(step), WireKind.RED_ALLOY, NO_COLOUR);
		}
		helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
		helper.setBlock(comparator.below(), Blocks.STONE);
		helper.setBlock(comparator.west(), Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 1));
		helper.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState().setValue(DiodeBlock.FACING, Direction.WEST));
		helper.startSequence()
				.thenExecuteAfter(4, () -> {
					helper.assertValueEqual(helper.getBlockEntity(comparator, ComparatorBlockEntity.class).getOutputSignal(), 1, "the comparator");
					for (int step = 1; step <= 3; step++) {
						strengthIs(helper, comparator.east(step), 0, 256 - step);
					}
					helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true);
				})
				.thenSucceed();
	}

	/** Strong power, or a block that is itself a source; not weak power, nor what dust or a wire gives the block. */
	@GameTest
	public void redAlloyReadsThePoweredBlockUnderIt(GameTestHelper helper) {
		readsTheBlockUnderIt(helper, WireKind.RED_ALLOY, NO_COLOUR, 255);
		helper.succeed();
	}

	@GameTest
	public void insulatedWireIgnoresTheBlockUnderIt(GameTestHelper helper) {
		readsTheBlockUnderIt(helper, WireKind.INSULATED, 6, 0);
		helper.succeed();
	}

	private static void readsTheBlockUnderIt(GameTestHelper helper, WireKind kind, int colour, int expected) {
		BlockPos block = MIDDLE.below();
		BlockPos beside = block.west();
		onStone(helper, MIDDLE, kind, colour);
		strengthIs(helper, MIDDLE, 0, 0);
		pull(helper.getLevel(), helper.absolutePos(beside), Direction.WEST);
		strengthIs(helper, MIDDLE, 0, expected);
		clear(helper, beside);
		// The same lever on another wall, beside the block and not on it.
		helper.setBlock(beside.south(), Blocks.STONE);
		pull(helper.getLevel(), helper.absolutePos(beside), Direction.NORTH);
		strengthIs(helper, MIDDLE, 0, 0);
		clear(helper, beside, beside.south());
		// Dust that runs into the block.
		dust(helper, beside);
		helper.setBlock(beside.west(), Blocks.REDSTONE_BLOCK);
		helper.assertBlockProperty(beside, RedstoneWireBlock.POWER, 15);
		strengthIs(helper, MIDDLE, 0, 0);
		clear(helper, beside.west(), beside);
		// Another wire that lies on the block, on the side where no corner joins the two.
		BlockPos under = block.below();
		wire(helper, under, WireKind.RED_ALLOY, NO_COLOUR, Direction.UP);
		helper.setBlock(under.west(), Blocks.REDSTONE_BLOCK);
		strengthIs(helper, under, 0, 255);
		helper.assertTrue(helper.getLevel().getDirectSignal(helper.absolutePos(under), Direction.DOWN) > 0, "the other wire does not power the block");
		strengthIs(helper, MIDDLE, 0, 0);
		clear(helper, under.west(), under);
		helper.setBlock(block, Blocks.REDSTONE_BLOCK);
		strengthIs(helper, MIDDLE, 0, expected);
		clear(helper, MIDDLE, block);
	}

	/** The lever is on the far side of the block that the wire lies on, and only the lever is beyond the border. */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS)
	public void aSourceTwoBlocksAwayThatComesBackLightsTheWire(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(MIDDLE).offset(0, 0, FAR_BORDER);
		BlockPos wire = new BlockPos(at.getX() & ~15 | 14, at.getY(), at.getZ() & ~15 | 8);
		BlockPos lever = wire.east(2);
		level.setBlockAndUpdate(wire.east(), Blocks.STONE.defaultBlockState());
		WireCore core = new WireCore(WireKind.RED_ALLOY, NO_COLOUR, RedPowerWireKit.mask(Direction.EAST), RedPowerWireKit.NO_JACKET);
		helper.assertTrue(RedPowerWireKit.place(level, wire, core), "the wire was refused");
		pull(level, lever, Direction.EAST);
		helper.assertValueEqual(core.strength(0, 0), 255, "the wire on the powered block");
		ServerChunkCache chunks = level.getChunkSource();
		chunks.addTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(wire), 0);
		helper.runBeforeTestEnd(() -> chunks.removeTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(wire), 0));
		ChunkPos beyond = ChunkPos.containing(lever);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(chunks.getChunkNow(beyond.x(), beyond.z()) == null, "the chunk of the lever is still loaded"))
				.thenExecute(() -> {
					helper.assertValueEqual(WireWorld.of(level).outside(WireWorld.cell(wire), WireMask.CENTRES + Direction.EAST.get3DDataValue()), 0,
							"what the block gives while the lever is away");
					// Written and not told: when the wire is saved, the game itself asks the block for a comparator behind it, and loads the chunk.
					core.strength(0, 0, 0);
					helper.assertTrue(chunks.getChunkNow(beyond.x(), beyond.z()) == null, "reading the block loaded the chunk beyond");
					level.getChunk(lever);
				})
				.thenExecuteAfter(1, () -> helper.assertValueEqual(core.strength(0, 0), 255, "the wire once the lever came back"))
				.thenSucceed();
	}

	/** Puts a lever on the block that it faces away from, and pulls it: only that tells the blocks around the other one. */
	private static void pull(ServerLevel level, BlockPos at, Direction facing) {
		level.setBlockAndUpdate(at, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, facing));
		((LeverBlock) Blocks.LEVER).pull(level.getBlockState(at), level, at, null);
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
