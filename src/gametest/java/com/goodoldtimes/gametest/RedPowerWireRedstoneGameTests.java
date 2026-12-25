package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerWireKit.NO_COLOUR;
import static com.goodoldtimes.gametest.RedPowerWireKit.edge;
import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;
import static com.goodoldtimes.gametest.RedPowerWireKit.strengthIs;
import static com.goodoldtimes.gametest.RedPowerWireKit.wire;
import static com.goodoldtimes.gametest.RedPowerWireKit.wireAt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerLogic;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.WireWorld;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldDataConfiguration;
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
import net.minecraft.world.level.storage.WorldData;

/** The RedPower wires beside the game's own redstone, both ways. */
public class RedPowerWireRedstoneGameTests {
	private static final BlockPos MIDDLE = new BlockPos(3, 3, 3);

	/** Where the scenes larger than a structure stand, each at its own distance. */
	private static final int FAR_LINE = 70_000;
	private static final int FAR_BORDER = 71_000;
	private static final int FAR_FLOOR = 72_000;
	private static final int FAR_SAVE = 73_000;
	private static final int FAR_LOOP = 74_000;

	static {
		RedPowerWireKit.register();
		RedPowerFaceKit.register();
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
		helper.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState().setValue(DiodeBlock.FACING, Direction.WEST));
		helper.setBlock(comparator.west(), Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 1));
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

	/** A gate is a source as any other, also through the block: the engine reads it as a node only where it is joined. */
	@GameTest
	public void redAlloyReadsAGateThroughTheBlockUnderIt(GameTestHelper helper) {
		helper.setBlock(MIDDLE.below(), Blocks.STONE);
		RedPowerFaceKit.Part gate = RedPowerFaceKit.put(helper, MIDDLE, new RedPowerFaceKit.Part(0, 0));
		BlockPos block = MIDDLE.relative(Direction.from3DDataValue(FaceFrame.worldFace(0, 0, FaceFrame.FRONT)));
		onStone(helper, block.above(), WireKind.RED_ALLOY, NO_COLOUR);
		for (boolean lit : new boolean[] {true, false}) {
			gate.light(lit ? FaceFrame.FRONT : 0);
			strengthIs(helper, block.above(), 0, lit ? 255 : 0);
		}
		helper.succeed();
	}

	/** The same with a gate of the mod: a NOT gate that opens and closes. */
	@GameTest(maxTicks = 60)
	public void redAlloyReadsANotGateThroughTheBlockUnderIt(GameTestHelper helper) {
		BlockPos block = MIDDLE.east();
		onStone(helper, block.above(), WireKind.RED_ALLOY, NO_COLOUR);
		gate(helper, GateKind.NOT);
		helper.startSequence()
				.thenExecuteAfter(10, () -> {
					strengthIs(helper, block.above(), 0, 255);
					helper.setBlock(MIDDLE.west(), Blocks.REDSTONE_BLOCK);
				})
				.thenExecuteAfter(10, () -> {
					strengthIs(helper, block.above(), 0, 0);
					helper.setBlock(MIDDLE.west(), Blocks.AIR);
				})
				.thenExecuteAfter(10, () -> strengthIs(helper, block.above(), 0, 255))
				.thenSucceed();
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
					level.neighborChanged(wire, Blocks.STONE, null);
					helper.assertValueEqual(core.strength(0, 0), 255, "the wire told while the lever is away");
					helper.assertTrue(chunks.getChunkNow(beyond.x(), beyond.z()) == null, "the wire that was told loaded the chunk beyond");
					level.getChunk(lever);
				})
				.thenExecuteAfter(1, () -> helper.assertValueEqual(core.strength(0, 0), 255, "the wire once the lever came back"))
				.thenSucceed();
	}

	/** A gate that saves a change beside a block at the border loads nothing, and the change is on the disk all the same. */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS * 2)
	public void aGateSavesItsChangeAndLoadsNoChunk(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = helper.absolutePos(MIDDLE).offset(0, 0, FAR_SAVE);
		BlockPos at = new BlockPos(far.getX() & ~15 | 14, far.getY(), far.getZ() & ~15 | 8);
		ChunkPos own = ChunkPos.containing(at);
		ChunkPos beyond = ChunkPos.containing(at.east(2));
		level.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(at.east(), Blocks.STONE.defaultBlockState());
		helper.assertTrue(MicroHostSwap.place(level, at, RedPowerLogic.GATE_BLOCK, GateCore.of(GateKind.NOT, 0, 0)), "the gate was refused");
		MicroHostBlockEntity placed = (MicroHostBlockEntity) level.getBlockEntity(at);
		ServerChunkCache chunks = level.getChunkSource();
		chunks.addTicketWithRadius(RedPowerWireKit.HELD, own, 0);
		helper.runBeforeTestEnd(() -> chunks.removeTicketWithRadius(RedPowerWireKit.HELD, own, 0));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(chunks.getChunkNow(beyond.x(), beyond.z()) == null, "the chunk beyond is still loaded"))
				.thenExecute(() -> {
					// As after a save: from here only the gate can ask for another.
					level.getChunkAt(at).tryMarkSaved();
					placed.rotate(0, true, 3);
					helper.assertValueEqual(((GateCore) placed.core()).state().config(), 3, "the configuration chosen");
					helper.assertTrue(level.getChunkAt(at).isUnsaved(), "the chunk of the gate has nothing to save");
					helper.assertTrue(chunks.getChunkNow(beyond.x(), beyond.z()) == null, "the gate loaded the chunk beyond");
					chunks.removeTicketWithRadius(RedPowerWireKit.HELD, own, 0);
				})
				.thenWaitUntil(() -> helper.assertTrue(placed.isRemoved() && chunks.getChunkNow(own.x(), own.z()) == null, "the chunk of the gate is still loaded"))
				.thenExecute(() -> {
					MicroHostBlockEntity read = (MicroHostBlockEntity) level.getBlockEntity(at);
					helper.assertTrue(read != null && read != placed, "the gate was not read again: " + read + " in " + level.getBlockState(at));
					helper.assertValueEqual(((GateCore) read.core()).state().config(), 3, "the configuration read from the disk");
				})
				.thenSucceed();
	}

	// ---- what a wire gives, and the loop of wire and dust ----

	/** At 16 or more it gives dust full signal, and to anything else as soon as it is lit. */
	@GameTest
	public void aWireAtFifteenGivesDustNothing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (WireKind kind : new WireKind[] {WireKind.RED_ALLOY, WireKind.INSULATED}) {
			WireCore core = onStone(helper, MIDDLE, kind, kind == WireKind.INSULATED ? 2 : NO_COLOUR);
			dust(helper, MIDDLE.east());
			helper.setBlock(MIDDLE.north(), Blocks.REDSTONE_LAMP);
			for (int strength : new int[] {0, 1, 15, 16, 255}) {
				core.strength(0, 0, strength);
				String at = kind + " at " + strength;
				helper.assertValueEqual(level.getSignal(helper.absolutePos(MIDDLE), Direction.WEST), strength > 15 ? 15 : 0, "to dust, " + at);
				helper.assertValueEqual(level.getSignal(helper.absolutePos(MIDDLE), Direction.SOUTH), strength > 0 ? 15 : 0, "to the lamp, " + at);
			}
			core.strength(0, 0, 0);
			clear(helper, MIDDLE.north(), MIDDLE.east(), MIDDLE);
		}
		helper.succeed();
	}

	/** A wall wire, the block it lies on, and dust from that block round to the wire: a short trail, and one far longer than a wire is heard. */
	@GameTest
	public void theDustLoopGoesDark(GameTestHelper helper) {
		for (List<BlockPos> trail : List.of(SHORT_TRAIL, LONG_TRAIL)) {
			loop(helper, trail);
			helper.setBlock(MIDDLE.north(), Blocks.REDSTONE_BLOCK);
			strengthIs(helper, MIDDLE, 0, 255);
			helper.assertBlockProperty(trail.getFirst(), RedstoneWireBlock.POWER, 15);
			// At full strength the wire lights the last dust itself.
			helper.assertBlockProperty(trail.getLast(), RedstoneWireBlock.POWER, 15);
			helper.setBlock(MIDDLE.north(), Blocks.AIR);
			strengthIs(helper, MIDDLE, 0, 0);
			trailIs(helper, trail, false);
			clear(helper, trail.toArray(BlockPos[]::new));
			clear(helper, MIDDLE);
		}
		helper.succeed();
	}

	/** Two wires that only dust joins, each lighting the dust that the other reads. */
	@GameTest
	public void aDustLoopThroughTwoWiresGoesDark(GameTestHelper helper) {
		BlockPos second = new BlockPos(2, 3, 5);
		List<BlockPos> back = List.of(new BlockPos(0, 3, 5), new BlockPos(0, 3, 4), new BlockPos(0, 3, 3), new BlockPos(0, 3, 2), new BlockPos(0, 3, 1),
				new BlockPos(1, 3, 1), new BlockPos(2, 3, 1), new BlockPos(3, 3, 1), new BlockPos(3, 3, 2));
		loop(helper, back);
		dust(helper, second.north());
		helper.setBlock(second.west(), Blocks.STONE);
		wire(helper, second, WireKind.RED_ALLOY, NO_COLOUR, Direction.WEST);
		BlockPos source = MIDDLE.below();
		helper.setBlock(source, Blocks.REDSTONE_BLOCK);
		strengthIs(helper, second, 0, 14);
		helper.setBlock(source, Blocks.AIR);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					strengthIs(helper, MIDDLE, 0, 0);
					strengthIs(helper, second, 0, 0);
					trailIs(helper, back, false);
				})
				.thenSucceed();
	}

	/** An array cell and a wire, or two cells, that nothing joins: each keeps lit, for the other, the one dust they read. */
	@GameTest
	public void twoNetworksThatLightTheSameDustGoDark(GameTestHelper helper) {
		BlockPos second = MIDDLE.east(4);
		GateCore south = gate(helper, MIDDLE.south(), GateKind.NULL_CELL);
		onStone(helper, MIDDLE.west(), WireKind.RED_ALLOY, NO_COLOUR);
		gate(helper, second.south(), GateKind.NULL_CELL);
		gate(helper, second.west(), GateKind.NULL_CELL);
		List<BlockPos> both = List.of(MIDDLE, second);
		both.forEach(at -> {
			dust(helper, at);
			helper.setBlock(at.north(), Blocks.REDSTONE_BLOCK);
		});
		strengthIs(helper, MIDDLE.west(), 0, 14);
		helper.assertTrue(Arrays.stream(south.state().strengths()).anyMatch(strength -> strength == 14), "the cell does not read the dust");
		helper.startSequence()
				.thenExecuteAfter(2, () -> both.forEach(at -> helper.setBlock(at.north(), Blocks.AIR)))
				.thenExecuteAfter(2, () -> {
					both.forEach(at -> helper.assertBlockProperty(at, RedstoneWireBlock.POWER, 0));
					strengthIs(helper, MIDDLE.west(), 0, 0);
					helper.assertTrue(Arrays.stream(south.state().strengths()).allMatch(strength -> strength == 0), "the cell stays lit");
				})
				.thenSucceed();
	}

	/** A floor of wires as far as dust carries, with a trail of dust under every second row: put out, lit and tried, it is one piece of work each time. */
	@GameTest
	public void aLargeNetWithMuchDustIsWorkedOutOnce(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int side = 15;
		BlockPos corner = helper.absolutePos(MIDDLE).offset(0, 0, FAR_FLOOR);
		for (int x = 0; x < side; x++) {
			for (int z = 0; z < side; z++) {
				BlockPos at = corner.offset(x, 0, z);
				if (z % 2 == 0 || x == 0) {
					onStone(level, at, WireKind.RED_ALLOY, NO_COLOUR);
				} else {
					level.setBlockAndUpdate(at.below(2), Blocks.STONE.defaultBlockState());
					level.setBlockAndUpdate(at.below(), Blocks.REDSTONE_WIRE.defaultBlockState());
				}
			}
		}
		BlockPos feed = corner.west();
		level.setBlockAndUpdate(feed.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(feed, Blocks.REDSTONE_WIRE.defaultBlockState());
		for (boolean lit : new boolean[] {true, false, true}) {
			long floods = SignalEngine.floods();
			level.setBlockAndUpdate(feed.west(), (lit ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
			helper.assertTrue(SignalEngine.floods() - floods <= 2, "networks worked out for one toggle: " + (SignalEngine.floods() - floods));
			helper.assertValueEqual(level.getBlockState(corner.offset(4, -1, 1)).getValue(RedstoneWireBlock.POWER), lit ? 15 : 0, "the dust under the floor");
		}
		WireWorld.endOfTick(level.getServer());
		long floods = SignalEngine.floods();
		for (int z = 1; z < side; z += 2) {
			level.neighborChanged(corner.offset(4, -1, z), Blocks.STONE, null);
		}
		WireWorld.endOfTick(level.getServer());
		helper.assertValueEqual(SignalEngine.floods() - floods, 1L, "networks worked out for dust asked under every row");
		helper.assertValueEqual(level.getBlockState(corner.offset(4, -1, 1)).getValue(RedstoneWireBlock.POWER), 15, "the dust under the floor, tried");
		helper.succeed();
	}

	/** Whoever is told while the source goes finds the wire lit, and the dust is told of nothing. */
	@GameTest
	public void dustWithItsOwnSourceKeepsTheWireLitWithoutABlink(GameTestHelper helper) {
		loop(helper, SHORT_TRAIL);
		BlockPos first = SHORT_TRAIL.getFirst();
		helper.setBlock(first.west(), Blocks.REDSTONE_BLOCK);
		helper.setBlock(MIDDLE.north(), Blocks.REDSTONE_BLOCK);
		strengthIs(helper, MIDDLE, 0, 255);
		helper.setBlock(MIDDLE.east(), RedPowerWireKit.COUNTER);
		List<Integer> seen = new ArrayList<>();
		watch(helper, MIDDLE.east(), seen);
		helper.setBlock(MIDDLE.north(), Blocks.AIR);
		strengthIs(helper, MIDDLE, 0, 13);
		trailIs(helper, SHORT_TRAIL, true);
		helper.assertTrue(!seen.isEmpty() && !seen.contains(0), "the strengths seen by the block beside the wire: " + seen);
		seen.clear();
		helper.startSequence()
				.thenExecuteAfter(3, () -> {
					helper.assertValueEqual(seen, List.of(), "what the block beside the wire heard afterwards");
					strengthIs(helper, MIDDLE, 0, 13);
					trailIs(helper, SHORT_TRAIL, true);
				})
				.thenSucceed();
	}

	/** The source stands beside the first dust, and then beside dust that the wire reads and that no block lights. */
	@GameTest
	public void aDustLoopFedThroughItsDustGoesDark(GameTestHelper helper) {
		loop(helper, SHORT_TRAIL);
		BlockPos first = SHORT_TRAIL.getFirst();
		helper.setBlock(first.west(), Blocks.REDSTONE_BLOCK);
		strengthIs(helper, MIDDLE, 0, 13);
		helper.startSequence()
				// A wire that changed in a tick is not tried in it.
				.thenExecuteAfter(1, () -> helper.setBlock(first.west(), Blocks.AIR))
				.thenExecuteAfter(2, () -> {
					strengthIs(helper, MIDDLE, 0, 0);
					trailIs(helper, SHORT_TRAIL, false);
					dust(helper, MIDDLE.north());
					helper.setBlock(MIDDLE.north(2), Blocks.REDSTONE_BLOCK);
					strengthIs(helper, MIDDLE, 0, 14);
					trailIs(helper, SHORT_TRAIL, true);
				})
				.thenExecuteAfter(1, () -> helper.setBlock(MIDDLE.north(2), Blocks.AIR))
				.thenExecuteAfter(2, () -> {
					helper.assertBlockProperty(MIDDLE.north(), RedstoneWireBlock.POWER, 0);
					strengthIs(helper, MIDDLE, 0, 0);
					trailIs(helper, SHORT_TRAIL, false);
				})
				.thenSucceed();
	}

	/**
	 * The source stands at the end of a line of dust, so the dust of the loop is never told that it went: a line on the
	 * floor of the loop, one that comes down a step, and one that comes up over glass, which takes nothing back.
	 * A longer one would bring the wire nothing.
	 */
	@GameTest(maxTicks = 100)
	public void aDustLoopFedThroughALineOfDustGoesDark(GameTestHelper helper) {
		GameTestSequence sequence = helper.startSequence();
		for (int up : new int[] {0, 1, -1}) {
			for (int length : new int[] {1, 4, 8, LONGEST_LEAD}) {
				List<BlockPos> line = LEAD.subList(0, length).stream().map(at -> at.above(up)).toList();
				BlockPos source = LEAD.get(length).above(up);
				String which = length + " long, " + up + " higher";
				sequence.thenExecute(() -> {
					loop(helper, SHORT_TRAIL);
					helper.setBlock(SHORT_TRAIL.getFirst().below(), up < 0 ? Blocks.GLASS : Blocks.STONE);
					line.forEach(at -> helper.setBlock(at.below(), Blocks.STONE));
					line.forEach(at -> helper.setBlock(at, Blocks.REDSTONE_WIRE));
					helper.setBlock(source, Blocks.REDSTONE_BLOCK);
					helper.assertValueEqual(wireAt(helper, MIDDLE).strength(0, 0), 13, "the wire fed by a line " + which);
				}).thenExecuteAfter(2, () -> helper.setBlock(source, Blocks.AIR)).thenExecuteAfter(2, () -> {
					helper.assertValueEqual(wireAt(helper, MIDDLE).strength(0, 0), 0, "the wire once the source went, line " + which);
					trailIs(helper, SHORT_TRAIL, false);
					line.forEach(at -> helper.assertBlockProperty(at, RedstoneWireBlock.POWER, 0));
					clear(helper, MIDDLE);
					clear(helper, SHORT_TRAIL.toArray(BlockPos[]::new));
					clear(helper, line.toArray(BlockPos[]::new));
					clear(helper, line.stream().map(BlockPos::below).toArray(BlockPos[]::new));
				});
			}
		}
		sequence.thenSucceed();
	}

	/** The wire is lit in the tick in which its source goes again, and so is tried in the next. */
	@GameTest
	public void aSourceThatComesAndGoesInOneTickLeavesTheLoopDark(GameTestHelper helper) {
		BlockPos first = SHORT_TRAIL.getFirst();
		loop(helper, SHORT_TRAIL);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					helper.setBlock(first.west(), Blocks.REDSTONE_BLOCK);
					helper.setBlock(first.west(), Blocks.AIR);
				})
				.thenExecuteAfter(3, () -> {
					strengthIs(helper, MIDDLE, 0, 0);
					trailIs(helper, SHORT_TRAIL, false);
				})
				.thenSucceed();
	}

	/** Every tick ends by hand. A block of redstone comes and goes beside the wire, and halfway the source of the dust goes for good. */
	@GameTest
	public void aLoopWhoseWireChangesEveryTickGoesDarkAllTheSame(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		BlockPos first = SHORT_TRAIL.getFirst();
		loop(helper, SHORT_TRAIL);
		helper.setBlock(MIDDLE.east(), RedPowerWireKit.COUNTER);
		helper.setBlock(first.west(), Blocks.REDSTONE_BLOCK);
		for (int tick = 0; tick < 40; tick++) {
			boolean beat = tick % 2 == 0;
			if (tick == 20) {
				helper.setBlock(first.west(), Blocks.AIR);
			}
			helper.setBlock(MIDDLE.above(), beat ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
			int strength = beat ? 255 : tick < 20 ? 13 : 0;
			strengthIs(helper, MIDDLE, 0, strength);
			trailIs(helper, SHORT_TRAIL.subList(0, 1), strength > 0);
			RedPowerWireKit.notices(helper.absolutePos(MIDDLE.east()));
			WireWorld.endOfTick(server);
			helper.assertValueEqual(RedPowerWireKit.notices(helper.absolutePos(MIDDLE.east())), 0, "what the block beside the wire heard at the end of tick " + tick);
		}
		helper.succeed();
	}

	/** The loop feeds the line back at more than the comparator gave: when that goes, no dust changes. */
	@GameTest(maxTicks = 60)
	public void aDustLoopLitByAWeakSourceGoesDark(GameTestHelper helper) {
		loop(helper, SHORT_TRAIL);
		List<BlockPos> line = LEAD.subList(0, 4);
		line.forEach(at -> dust(helper, at));
		BlockPos comparator = LEAD.get(4);
		helper.setBlock(comparator.below(), Blocks.STONE);
		helper.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState().setValue(DiodeBlock.FACING, Direction.EAST));
		helper.setBlock(comparator.east(), Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 7));
		List<Integer> seen = new ArrayList<>();
		helper.startSequence()
				.thenExecuteAfter(8, () -> {
					strengthIs(helper, MIDDLE, 0, 13);
					helper.assertBlockProperty(line.getLast(), RedstoneWireBlock.POWER, 11);
					helper.setBlock(MIDDLE.east(), RedPowerWireKit.COUNTER);
				})
				// Told, and with its source still there: nothing changes and nobody hears of it.
				.thenExecuteAfter(2, () -> {
					watch(helper, MIDDLE.east(), seen);
					helper.getLevel().neighborChanged(helper.absolutePos(line.getLast()), Blocks.STONE, null);
				})
				.thenExecuteAfter(3, () -> {
					helper.assertValueEqual(seen, List.of(), "what the block beside the wire heard of dust that was told");
					strengthIs(helper, MIDDLE, 0, 13);
					trailIs(helper, SHORT_TRAIL, true);
					helper.setBlock(comparator, Blocks.AIR);
				})
				.thenExecuteAfter(2, () -> {
					strengthIs(helper, MIDDLE, 0, 0);
					trailIs(helper, SHORT_TRAIL, false);
					line.forEach(at -> helper.assertBlockProperty(at, RedstoneWireBlock.POWER, 0));
				})
				.thenSucceed();
	}

	/** The wire itself is two blocks from the border. */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS)
	public void aLoopAtTheBorderGoesDarkWithTheChunkBeyond(GameTestHelper helper) {
		loopAtABorder(helper, FAR_LOOP, 14, SHORT_TRAIL, false);
	}

	/** Only dust is that near: the wire is four blocks from the border. */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS)
	public void aLoopWhoseDustIsAtTheBorderGoesDarkWithTheChunkBeyond(GameTestHelper helper) {
		loopAtABorder(helper, FAR_LOOP + 1000, 12, BORDER_TRAIL, false);
	}

	/**
	 * The loop leaves before the chunk beyond comes, and both come back from disk. Nothing in memory knows of its dust any
	 * more, as after a restart: only the wire that is read again can put it out.
	 */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS * 2)
	public void aLoopSavedLitWithoutItsSourceGoesDarkWhenItComesBack(GameTestHelper helper) {
		loopAtABorder(helper, FAR_LOOP + 2000, 12, BORDER_TRAIL, true);
	}

	/**
	 * The wire goes dark and the dust at the border, too weak to light it, stays: with the experiment dust does not listen
	 * to dust, and only the notice that it gets with the chunk can put it out.
	 */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS)
	public void dustLeftLitAtTheBorderGoesOutWithTheRedstoneExperimentToo(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos start = helper.absolutePos(MIDDLE).offset(0, 0, FAR_LOOP + 3000);
		BlockPos at = new BlockPos(start.getX() & ~15 | 12, start.getY(), start.getZ() & ~15 | 8);
		List<BlockPos> dust = FADING_TRAIL.stream().map(pos -> at.offset(pos.subtract(MIDDLE))).toList();
		// The dust near it would keep its level without it.
		level.getChunk(at.east(8));
		WireCore wire = loopAt(helper, at, dust);
		BlockPos last = dust.getLast();
		helper.assertValueEqual(level.getBlockState(last).getValue(RedstoneWireBlock.POWER), 4, "the last dust while the source is there");
		ServerChunkCache chunks = level.getChunkSource();
		ChunkPos own = ChunkPos.containing(at);
		chunks.addTicketWithRadius(RedPowerWireKit.HELD, own, 0);
		helper.runBeforeTestEnd(() -> chunks.removeTicketWithRadius(RedPowerWireKit.HELD, own, 0));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(chunks.getChunkNow(own.x() + 1, own.z()) == null, "the chunk beyond is still loaded"))
				.thenExecute(() -> withTheExperiment(helper, () -> {
					level.setBlockAndUpdate(dust.getFirst().west(), Blocks.AIR.defaultBlockState());
					WireWorld.endOfTick(level.getServer());
					helper.assertTrue(chunks.getChunkNow(own.x() + 1, own.z()) == null, "the loop loaded the chunk beyond");
					helper.assertValueEqual(wire.strength(0, 0), 0, "the wire while the chunk beyond is away");
					helper.assertValueEqual(level.getBlockState(last).getValue(RedstoneWireBlock.POWER), 4, "the last dust while the chunk beyond is away");
					level.getChunk(own.x() + 1, own.z());
					WireWorld.endOfTick(level.getServer());
					dust.forEach(pos -> helper.assertValueEqual(level.getBlockState(pos).getValue(RedstoneWireBlock.POWER), 0, "the dust at " + pos));
				}))
				.thenSucceed();
	}

	/** Within the call only: the setting is of the whole server, and the other scenes run without it. */
	private static void withTheExperiment(GameTestHelper helper, Runnable scene) {
		WorldData world = helper.getLevel().getServer().getWorldData();
		WorldDataConfiguration before = world.getDataConfiguration();
		world.setDataConfiguration(before.expandFeatures(FeatureFlagSet.of(FeatureFlags.REDSTONE_EXPERIMENTS)));
		try {
			helper.assertTrue(helper.getLevel().enabledFeatures().contains(FeatureFlags.REDSTONE_EXPERIMENTS), "the experiment is off");
			scene.run();
		} finally {
			world.setDataConfiguration(before);
		}
	}

	/** The game would load the chunk beyond for dust that near it, so that dust keeps its level, and the loop with it, until the chunk comes. */
	private static void loopAtABorder(GameTestHelper helper, int far, int wireX, List<BlockPos> trail, boolean saved) {
		ServerLevel level = helper.getLevel();
		BlockPos start = helper.absolutePos(MIDDLE).offset(0, 0, far);
		BlockPos at = new BlockPos(start.getX() & ~15 | wireX, start.getY(), start.getZ() & ~15 | 8);
		List<BlockPos> dust = trail.stream().map(pos -> at.offset(pos.subtract(MIDDLE))).toList();
		WireCore wire = loopAt(helper, at, dust);
		BlockPos source = dust.getFirst().west();
		MicroHostBlockEntity host = (MicroHostBlockEntity) level.getBlockEntity(at);
		int lit = 15 - dust.size();
		helper.assertValueEqual(wire.strength(0, 0), lit, "the wire while the source is there");
		ServerChunkCache chunks = level.getChunkSource();
		ChunkPos own = ChunkPos.containing(at);
		chunks.addTicketWithRadius(RedPowerWireKit.HELD, own, 0);
		helper.runBeforeTestEnd(() -> chunks.removeTicketWithRadius(RedPowerWireKit.HELD, own, 0));
		GameTestSequence sequence = helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(chunks.getChunkNow(own.x() + 1, own.z()) == null, "the chunk beyond is still loaded"))
				.thenExecute(() -> level.setBlock(source, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS))
				.thenExecute(() -> level.neighborChanged(dust.getFirst(), Blocks.REDSTONE_BLOCK, null))
				.thenExecuteAfter(4, () -> {
					helper.assertTrue(chunks.getChunkNow(own.x() + 1, own.z()) == null, "the loop loaded the chunk beyond");
					helper.assertValueEqual(wire.strength(0, 0), lit, "the wire while the chunk beyond is away");
				});
		if (saved) {
			sequence.thenExecute(() -> chunks.removeTicketWithRadius(RedPowerWireKit.HELD, own, 0))
					.thenWaitUntil(() -> helper.assertTrue(host.isRemoved() && chunks.getChunkNow(own.x(), own.z()) == null, "the chunk of the loop is still loaded"))
					// A chunk that comes while the dust is away has the dust that waits for one forgotten.
					.thenExecuteFor(4, () -> level.getChunk(own.x() + 40, own.z()))
					.thenExecute(() -> helper.assertTrue(chunks.getChunkNow(own.x(), own.z()) == null, "the chunk of the loop came back by itself"))
					.thenExecute(() -> chunks.addTicketWithRadius(RedPowerWireKit.HELD, own, 0))
					.thenExecuteFor(4, () -> level.getChunk(own.x(), own.z()));
		}
		sequence.thenExecuteFor(4, () -> level.getChunk(own.x() + 1, own.z()))
				.thenExecute(() -> {
					WireCore now = (WireCore) ((MicroHostBlockEntity) level.getBlockEntity(at)).core();
					helper.assertValueEqual(now != wire, saved, "whether the wire was read from disk");
					helper.assertValueEqual(now.strength(0, 0), 0, "the wire once the chunk beyond came");
					dust.forEach(pos -> helper.assertValueEqual(level.getBlockState(pos).getValue(RedstoneWireBlock.POWER), 0, "the dust at " + pos));
				})
				.thenSucceed();
	}

	/** {@link #loop} at a position of the level, with its source beside the first dust. */
	private static WireCore loopAt(GameTestHelper helper, BlockPos at, List<BlockPos> dust) {
		ServerLevel level = helper.getLevel();
		level.setBlockAndUpdate(at.west(), Blocks.STONE.defaultBlockState());
		dust.forEach(pos -> level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState()));
		dust.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.REDSTONE_WIRE.defaultBlockState()));
		WireCore wire = new WireCore(WireKind.RED_ALLOY, NO_COLOUR, RedPowerWireKit.mask(Direction.WEST), RedPowerWireKit.NO_JACKET);
		helper.assertTrue(RedPowerWireKit.place(level, at, wire), "the wire was refused");
		level.setBlockAndUpdate(dust.getFirst().west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		return wire;
	}

	/** An array cell gives the dust beside it full signal, and reads it: the two alone are a loop, fed here through 13 more. */
	@GameTest
	public void dustBesideAnArrayCellGoesDark(GameTestHelper helper) {
		GateCore cell = gate(helper, GateKind.NULL_CELL);
		List<BlockPos> line = new ArrayList<>(List.of(MIDDLE.west(), MIDDLE.west(2), MIDDLE.west(3)));
		line.addAll(LEAD.subList(1, LEAD.size() - 1));
		BlockPos source = LEAD.getLast();
		dust(helper, MIDDLE.east());
		line.forEach(at -> dust(helper, at));
		helper.setBlock(source, Blocks.REDSTONE_BLOCK);
		helper.assertValueEqual(line.size(), 14, "the dust of the line");
		helper.assertValueEqual(cell.state().strengths()[0], 14, "the line of the cell beside dust 15");
		helper.assertBlockProperty(MIDDLE.east(), RedstoneWireBlock.POWER, 15);
		helper.startSequence()
				.thenExecuteAfter(2, () -> helper.setBlock(source, Blocks.AIR))
				.thenExecuteAfter(2, () -> {
					helper.assertValueEqual(cell.state().strengths()[0], 0, "the line of the cell once the source went");
					line.forEach(at -> helper.assertBlockProperty(at, RedstoneWireBlock.POWER, 0));
					helper.assertBlockProperty(MIDDLE.east(), RedstoneWireBlock.POWER, 0);
				})
				.thenSucceed();
	}

	/** A change beside that dust has the wire tried once, and nobody hears of it. */
	@GameTest(maxTicks = 40)
	public void dustThroughAWireStillLightsTheDustBehindItsBlock(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos behind = MIDDLE.west(2);
		loop(helper, List.of(behind));
		dust(helper, MIDDLE.north());
		helper.setBlock(MIDDLE.north(2).below(), Blocks.STONE);
		helper.setBlock(MIDDLE.north(2), Blocks.REDSTONE_TORCH);
		helper.setBlock(behind.south(), RedPowerWireKit.COUNTER);
		Runnable lit = () -> {
			strengthIs(helper, MIDDLE, 0, 14);
			helper.assertBlockProperty(behind, RedstoneWireBlock.POWER, 15);
		};
		lit.run();
		helper.startSequence()
				.thenExecuteAfter(20, lit)
				.thenExecute(() -> {
					WireWorld.endOfTick(level.getServer());
					WireWorld.endOfTick(level.getServer());
					RedPowerWireKit.notices(helper.absolutePos(behind.south()));
					long settles = SignalEngine.settles();
					long floods = SignalEngine.floods();
					level.neighborChanged(helper.absolutePos(behind), Blocks.STONE, null);
					WireWorld.endOfTick(level.getServer());
					helper.assertValueEqual(SignalEngine.settles() - settles, 1L, "the times the wire was tried");
					helper.assertValueEqual(SignalEngine.floods() - floods, 1L, "the networks worked out");
					WireWorld.endOfTick(level.getServer());
					helper.assertValueEqual(SignalEngine.settles() - settles, 1L, "the times the wire was tried, a tick later");
					helper.assertValueEqual(RedPowerWireKit.notices(helper.absolutePos(behind.south())), 0, "what the block beside the dust heard");
					lit.run();
				})
				.thenSucceed();
	}

	/**
	 * A source that comes and goes in turn, tick by tick: the wire changes in each and is never tried. A slower beat, which
	 * stays lit for two ticks or more, has it tried once for each time it lights, in the tick after, and nobody hears of
	 * it. Every tick ends by hand, so that only this scene is counted.
	 */
	@GameTest
	public void aBeatThroughDustAndWireIsNotSettledEachBeatOfOneTick(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		BlockPos behind = MIDDLE.west(2);
		loop(helper, List.of(behind));
		dust(helper, MIDDLE.north());
		// Twice: a wire of another scene that changed in this tick waits for the next.
		WireWorld.endOfTick(server);
		WireWorld.endOfTick(server);
		long settles = SignalEngine.settles();
		for (int tick = 0; tick < 40; tick++) {
			boolean lit = tick % 2 == 0;
			helper.setBlock(MIDDLE.north(2), lit ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
			strengthIs(helper, MIDDLE, 0, lit ? 14 : 0);
			helper.assertBlockProperty(behind, RedstoneWireBlock.POWER, lit ? 15 : 0);
			WireWorld.endOfTick(server);
			helper.assertValueEqual(SignalEngine.settles() - settles, 0L, "the times the wire was tried, tick " + tick);
		}
		helper.succeed();
	}

	/** From the block the wire of {@link #loop} lies on to the wire. */
	private static final List<BlockPos> SHORT_TRAIL = List.of(MIDDLE.west().south(), MIDDLE.south());
	/** Over the block, down two steps and back under the wire. */
	private static final List<BlockPos> LONG_TRAIL = List.of(new BlockPos(2, 4, 3), new BlockPos(2, 4, 4), new BlockPos(2, 4, 5), new BlockPos(2, 4, 6),
			new BlockPos(3, 3, 6), new BlockPos(4, 2, 6), new BlockPos(4, 2, 5), new BlockPos(4, 2, 4), new BlockPos(4, 2, 3), new BlockPos(3, 2, 3));

	private static final int LONGEST_LEAD = 12;
	/** From the first dust of {@link #SHORT_TRAIL} away; the last place is for a source only. */
	private static final List<BlockPos> LEAD = List.of(new BlockPos(1, 3, 4), new BlockPos(0, 3, 4), new BlockPos(0, 3, 5), new BlockPos(0, 3, 6),
			new BlockPos(1, 3, 6), new BlockPos(2, 3, 6), new BlockPos(3, 3, 6), new BlockPos(4, 3, 6), new BlockPos(5, 3, 6), new BlockPos(6, 3, 6),
			new BlockPos(7, 3, 6), new BlockPos(7, 3, 5), new BlockPos(7, 3, 4));

	/** From the block of the wire of {@link #loop} round to its other side, two blocks east of it at the farthest. */
	private static final List<BlockPos> BORDER_TRAIL = List.of(new BlockPos(2, 3, 4), new BlockPos(2, 3, 5), new BlockPos(3, 3, 5), new BlockPos(4, 3, 5),
			new BlockPos(5, 3, 5), new BlockPos(5, 3, 4), new BlockPos(5, 3, 3), new BlockPos(5, 3, 2), new BlockPos(4, 3, 2), new BlockPos(3, 3, 2));

	/** {@link #SHORT_TRAIL}, and on from the wire until the dust is at 4, two blocks east of the wire. */
	private static final List<BlockPos> FADING_TRAIL = List.of(new BlockPos(2, 3, 4), new BlockPos(3, 3, 4), new BlockPos(3, 3, 5), new BlockPos(3, 3, 6),
			new BlockPos(2, 3, 6), new BlockPos(1, 3, 6), new BlockPos(1, 3, 7), new BlockPos(1, 3, 8), new BlockPos(2, 3, 8), new BlockPos(3, 3, 8),
			new BlockPos(4, 3, 8), new BlockPos(5, 3, 8));

	/** A wire on the west wall of {@link #MIDDLE}, and dust. */
	private static void loop(GameTestHelper helper, List<BlockPos> trail) {
		helper.setBlock(MIDDLE.west(), Blocks.STONE);
		trail.forEach(at -> helper.setBlock(at.below(), Blocks.STONE));
		trail.forEach(at -> helper.setBlock(at, Blocks.REDSTONE_WIRE));
		wire(helper, MIDDLE, WireKind.RED_ALLOY, NO_COLOUR, Direction.WEST);
	}

	/** Lit, each dust is one weaker than the one before it, from 15. */
	private static void trailIs(GameTestHelper helper, List<BlockPos> trail, boolean lit) {
		for (int step = 0; step < trail.size(); step++) {
			helper.assertBlockProperty(trail.get(step), RedstoneWireBlock.POWER, lit ? 15 - step : 0);
		}
	}

	/** Writes down, at each notice of the counter at a place, the strength of the wire. */
	private static void watch(GameTestHelper helper, BlockPos counter, List<Integer> seen) {
		RedPowerWireKit.answer(helper.absolutePos(counter), () -> {
			seen.add(wireAt(helper, MIDDLE).strength(0, 0));
			watch(helper, counter, seen);
		});
	}

	/** A gate on a stone at {@link #MIDDLE}, its back to the west and its front to the east. */
	private static GateCore gate(GameTestHelper helper, GateKind kind) {
		return gate(helper, MIDDLE, kind);
	}

	private static GateCore gate(GameTestHelper helper, BlockPos at, GateKind kind) {
		helper.setBlock(at.below(), Blocks.STONE);
		GateCore gate = GateCore.of(kind, 0, 0);
		helper.assertTrue(MicroHostSwap.place(helper.getLevel(), helper.absolutePos(at), RedPowerLogic.GATE_BLOCK, gate), "the gate was refused");
		return gate;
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
