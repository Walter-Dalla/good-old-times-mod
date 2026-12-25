package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.put;
import static com.goodoldtimes.gametest.RedPowerWireKit.NO_COLOUR;
import static com.goodoldtimes.gametest.RedPowerWireKit.NO_JACKET;
import static com.goodoldtimes.gametest.RedPowerWireKit.edge;
import static com.goodoldtimes.gametest.RedPowerWireKit.isWire;
import static com.goodoldtimes.gametest.RedPowerWireKit.mask;
import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;
import static com.goodoldtimes.gametest.RedPowerWireKit.place;
import static com.goodoldtimes.gametest.RedPowerWireKit.strengthIs;
import static com.goodoldtimes.gametest.RedPowerWireKit.wire;
import static com.goodoldtimes.gametest.RedPowerWireKit.wireAt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Explosives;
import com.goodoldtimes.ic2.Ic2Foam;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.portalgun.PortalGunFixtures;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.WireSupport;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.TagValueInput;

/** The RedPower wires in the world: what holds one, how it is placed and what it joins. */
public class RedPowerWireGameTests {
	private static final BlockPos WIRE = new BlockPos(3, 3, 3);
	/** Farther than any chunk the tests load. */
	private static final int FAR = 100_000;
	/** Where the scenes larger than a structure stand, each at its own distance. */
	private static final int FAR_LINE = 60_000;

	static {
		RedPowerMicroKit.register();
	}

	/** The sides of each block that hold a wire: those of 1.2.5, and by the same idea those of a later block. */
	@GameTest
	public void wireSupportTable(GameTestHelper helper) {
		Direction[] all = Direction.values();
		Direction[] none = {};
		Direction[] sides = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

		for (Block cube : new Block[] {Blocks.STONE, Blocks.SOUL_SAND, Blocks.REDSTONE_LAMP, Blocks.SPAWNER, Blocks.OBSERVER,
				Blocks.MOVING_PISTON, Ic2Foam.CONSTRUCTION_FOAM, PortalGunFixtures.TEST_CHECKPOINT}) {
			holdsOn(helper, cube.defaultBlockState(), all);
		}
		for (Block other : new Block[] {Blocks.AIR, Blocks.WATER, Blocks.GLASS, Blocks.OAK_LEAVES, Blocks.ICE, Blocks.GLOWSTONE,
				Blocks.TNT, Blocks.CHEST, Blocks.CACTUS, Blocks.ENCHANTING_TABLE, Blocks.END_PORTAL_FRAME, Blocks.PISTON_HEAD,
				Ic2Construction.REINFORCED_GLASS, Ic2Explosives.INDUSTRIAL_TNT, Ic2Explosives.NUKE_BLOCK}) {
			holdsOn(helper, other.defaultBlockState(), none);
		}

		BlockState slab = Blocks.STONE_SLAB.defaultBlockState();
		holdsOn(helper, slab.setValue(SlabBlock.TYPE, SlabType.TOP), Direction.UP);
		holdsOn(helper, slab.setValue(SlabBlock.TYPE, SlabType.BOTTOM), none);
		holdsOn(helper, slab.setValue(SlabBlock.TYPE, SlabType.DOUBLE), all);
		holdsOn(helper, Blocks.FARMLAND.defaultBlockState(), sides);
		holdsOn(helper, Ic2Construction.SCAFFOLD.defaultBlockState(), Direction.DOWN, Direction.UP);

		for (CableBlock.Foam foam : CableBlock.Foam.values()) {
			BlockState cable = Ic2.cableBlock(CableType.COPPER_CABLE).defaultBlockState().setValue(CableBlock.FOAM, foam);
			holdsOn(helper, cable, foam == CableBlock.Foam.NONE ? none : all);
		}

		for (Direction back : sides) {
			BlockState stairs = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, back);
			holdsOn(helper, stairs, back);
			holdsOn(helper, stairs.setValue(StairBlock.HALF, Half.TOP), Direction.UP, back);
			// 1.2.5 had no corner of stairs: the back of an outer one is not whole.
			holdsOn(helper, stairs.setValue(StairBlock.SHAPE, StairsShape.OUTER_LEFT), none);
		}
		for (Direction front : all) {
			Direction[] others = Arrays.stream(all).filter(side -> side != front).toArray(Direction[]::new);
			for (Block piston : new Block[] {Blocks.PISTON, Blocks.STICKY_PISTON}) {
				BlockState state = piston.defaultBlockState().setValue(PistonBaseBlock.FACING, front);
				holdsOn(helper, state, others);
				holdsOn(helper, state.setValue(PistonBaseBlock.EXTENDED, true), others);
			}
		}
		helper.succeed();
	}

	/** A full cover holds on its own face only; a hollow one, one of glass, and a face with none do not. */
	@GameTest
	public void aCoverHoldsAWire(GameTestHelper helper) {
		BlockPos below = WIRE.below();
		int top = Direction.UP.get3DDataValue();
		put(helper, below, top, part("cover_1", "stone"));
		helper.assertTrue(holds(helper, Direction.DOWN), "a full cover did not hold");
		helper.assertFalse(WireSupport.holds(helper.getLevel(), helper.absolutePos(below.below()), Direction.UP),
				"the face with no cover held");
		put(helper, WIRE.north(), Direction.SOUTH.get3DDataValue(), part("hollow_1", "stone"));
		helper.assertFalse(holds(helper, Direction.NORTH), "a hollow cover held");
		put(helper, WIRE.south(), Direction.NORTH.get3DDataValue(), part("cover_1", "glass"));
		helper.assertFalse(holds(helper, Direction.SOUTH), "a cover of glass held");
		helper.succeed();
	}

	@GameTest
	public void aChunkNotLoadedHoldsAWire(GameTestHelper helper) {
		BlockPos far = helper.absolutePos(WIRE).offset(FAR, 0, 0);
		helper.assertFalse(helper.getLevel().hasChunkAt(far), "the chunk of the test is loaded");
		helper.assertTrue(WireSupport.holds(helper.getLevel(), far, Direction.DOWN), "a chunk that is not loaded let the wire fall");
		helper.succeed();
	}

	/** With the wall gone only the two opposite faces are left, and nothing between them: every wire falls, the cover stays. */
	@GameTest
	public void aWireOnTwoOppositeFacesFalls(GameTestHelper helper) {
		helper.setBlock(WIRE.below(), Blocks.STONE);
		helper.setBlock(WIRE.above(), Blocks.STONE);
		helper.setBlock(WIRE.north(), Blocks.STONE);
		wire(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR, Direction.DOWN, Direction.UP, Direction.NORTH);
		helper.assertTrue(host(helper, WIRE).add(Direction.SOUTH.get3DDataValue(), part("cover_1", "stone")), "the cover was refused");
		helper.assertValueEqual(wireAt(helper, WIRE).wires(), mask(Direction.DOWN, Direction.UP, Direction.NORTH), "the faces before");
		helper.setBlock(WIRE.north(), Blocks.AIR);
		helper.assertFalse(isWire(helper, WIRE), "wires on two opposite faces stayed");
		helper.assertTrue(isHost(helper, WIRE) && host(helper, WIRE).parts().size() == 1, "the cover left with the wires");
		helper.succeed();
	}

	/** A wall wire, a floor wire and a jacket in one cell: without the floor, the other two stay. */
	@GameTest
	public void removingTheFloorDropsOnlyTheFloorWire(GameTestHelper helper) {
		helper.setBlock(WIRE.below(), Blocks.STONE);
		helper.setBlock(WIRE.north(), Blocks.STONE);
		WireCore core = place(helper, WIRE, new WireCore(WireKind.RED_ALLOY, NO_COLOUR, mask(Direction.DOWN, Direction.NORTH), "stone"));
		helper.setBlock(WIRE.below(), Blocks.AIR);
		helper.assertTrue(wireAt(helper, WIRE) == core, "the core left");
		helper.assertValueEqual(core.wires(), mask(Direction.NORTH), "the faces left");
		helper.assertTrue(core.jacket(), "the jacket fell");
		helper.assertTrue(host(helper, WIRE).box(Direction.DOWN.get3DDataValue()) == null, "the wire that fell can be aimed at");
		helper.setBlock(WIRE.north(), Blocks.AIR);
		helper.assertTrue(isWire(helper, WIRE) && core.jacket() && core.wires() == 0, "a jacketed wire needed a support");
		helper.succeed();
	}

	/** A cover on the side between two wires, hollow or not, and a strip on the edge part them; without it they meet again. */
	@GameTest
	public void aCoverCutsTheEdgeOfAWire(GameTestHelper helper) {
		BlockPos next = WIRE.east();
		helper.setBlock(WIRE.west(), Blocks.REDSTONE_BLOCK);
		WireCore first = onStone(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR);
		WireCore second = onStone(helper, next, WireKind.RED_ALLOY, NO_COLOUR);
		int east = Direction.EAST.get3DDataValue();
		int joined = edge(Direction.DOWN, Direction.EAST) | edge(Direction.DOWN, Direction.WEST);
		helper.assertValueEqual(first.renderData().connected(), joined, "what the first wire is joined to, the source and the wire");
		strengthIs(helper, next, 0, 254);

		int strip = 14 + 3; // Between down and east.
		for (String shape : List.of("cover_1", "hollow_1", "strip_1")) {
			int place = shape.startsWith("strip") ? strip : east;
			helper.assertTrue(host(helper, WIRE).add(place, part(shape, "stone")), shape + " was refused");
			helper.assertValueEqual(first.renderData().connected(), edge(Direction.DOWN, Direction.WEST), "the first wire with " + shape);
			helper.assertValueEqual(second.renderData().connected(), 0, "the second wire with " + shape);
			strengthIs(helper, WIRE, 0, 255);
			strengthIs(helper, next, 0, 0);
			host(helper, WIRE).remove(place);
			helper.assertValueEqual(first.renderData().connected(), joined, "the first wire without " + shape);
			strengthIs(helper, next, 0, 254);
		}
		helper.succeed();
	}

	/** A jacket lets a full cover in only as thin as 1/8, and a hollow one of any thickness, up to 2/8 beside a wire on a face. */
	@GameTest
	public void theCoversThatFitBesideAJacket(GameTestHelper helper) {
		int up = Direction.UP.get3DDataValue();
		int north = Direction.NORTH.get3DDataValue();
		BlockPos both = WIRE.east(2);
		place(helper, WIRE, new WireCore(WireKind.CABLE, NO_COLOUR, 0, "stone"));
		helper.setBlock(both.below(), Blocks.STONE);
		place(helper, both, new WireCore(WireKind.CABLE, NO_COLOUR, mask(Direction.DOWN), "stone"));
		for (int eighths = 1; eighths <= 7; eighths++) {
			Micro.Shape cover = new Micro.Shape(Micro.Family.COVER, eighths);
			Micro.Shape hollow = new Micro.Shape(Micro.Family.HOLLOW, eighths);
			helper.assertValueEqual(host(helper, WIRE).canAdd(up, cover), eighths == 1, cover + " with a jacket");
			helper.assertValueEqual(host(helper, WIRE).canAdd(up, hollow), true, hollow + " with a jacket");
			helper.assertValueEqual(host(helper, both).canAdd(north, cover), eighths == 1, cover + " with a jacket and a wire");
			helper.assertValueEqual(host(helper, both).canAdd(north, hollow), eighths <= 2, hollow + " with a jacket and a wire");
		}
		helper.succeed();
	}

	@GameTest
	public void aWireKeepsItsShapeThroughSaveAndLoad(GameTestHelper helper) {
		helper.setBlock(WIRE.below(), Blocks.STONE);
		helper.setBlock(WIRE.north(), Blocks.STONE);
		List<WireCore> wires = List.of(new WireCore(WireKind.RED_ALLOY, NO_COLOUR, mask(Direction.DOWN, Direction.NORTH), "marble"),
				new WireCore(WireKind.INSULATED, 14, mask(Direction.NORTH), NO_JACKET),
				new WireCore(WireKind.CABLE, NO_COLOUR, 0, "stone"),
				new WireCore(WireKind.CABLE, 0, mask(Direction.DOWN), NO_JACKET),
				new WireCore(WireKind.BLUE_ALLOY, NO_COLOUR, mask(Direction.DOWN), NO_JACKET));
		for (WireCore wire : wires) {
			place(helper, WIRE, wire);
			WireCore.View before = wire.renderData();
			RedPowerHostKit.unloadAndLoad(helper, WIRE);
			WireCore after = wireAt(helper, WIRE);
			helper.assertTrue(after != wire, "the core is the same object");
			helper.assertValueEqual(after.renderData(), before, "the wire after a reload");
			helper.setBlock(WIRE, Blocks.AIR);
		}
		helper.succeed();
	}

	/** A strength that changed marks the chunk, so that it is saved, and the saved core has it. */
	@GameTest
	public void aNewStrengthIsMarkedToBeSaved(GameTestHelper helper) {
		onStone(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR);
		LevelChunk chunk = helper.getLevel().getChunkAt(helper.absolutePos(WIRE));
		BlockPos far = WIRE.east();
		onStone(helper, far, WireKind.RED_ALLOY, NO_COLOUR);
		LevelChunk farChunk = helper.getLevel().getChunkAt(helper.absolutePos(far));
		chunk.tryMarkSaved();
		farChunk.tryMarkSaved();
		helper.setBlock(WIRE.west(), Blocks.REDSTONE_BLOCK);
		helper.assertTrue(farChunk.isUnsaved(), "the chunk was not marked");
		RedPowerHostKit.unloadAndLoad(helper, far);
		strengthIs(helper, far, 0, 254);
		helper.succeed();
	}

	/** The saved data alone, with no level, as the client has it. */
	@GameTest
	public void theSavedDataCarriesBothMasks(GameTestHelper helper) {
		for (WireKind kind : List.of(WireKind.RED_ALLOY, WireKind.BLUE_ALLOY)) {
			WireCore top = onStone(helper, WIRE, kind, NO_COLOUR);
			onStone(helper, WIRE.west(), kind, NO_COLOUR);
			wire(helper, WIRE.below().east(), kind, NO_COLOUR, Direction.WEST);
			WireCore.View server = top.renderData();
			helper.assertValueEqual(server.connected(), edge(Direction.DOWN, Direction.WEST), kind + " straight");
			helper.assertValueEqual(server.connectedOutside(), edge(Direction.DOWN, Direction.EAST), kind + " around the corner");

			CompoundTag saved = host(helper, WIRE).saveCustomOnly(helper.getLevel().registryAccess());
			Object drawn = new MicroHostSwap.Lifted(helper.getBlockState(WIRE), saved).renderData(helper.getLevel().registryAccess());
			helper.assertValueEqual(((MicroHostBlockEntity.CoreRenderData) drawn).core(), server, kind + " from the saved data");
			for (BlockPos pos : List.of(WIRE, WIRE.west(), WIRE.below().east())) {
				helper.setBlock(pos, Blocks.AIR);
			}
		}
		helper.succeed();
	}

	/** Not one tick later. The new wire lights what it meets, and is lit by it as well. */
	@GameTest
	public void aFaceAddedToALitCellLightsAtOnce(GameTestHelper helper) {
		helper.setBlock(WIRE.north(), Blocks.STONE);
		helper.setBlock(WIRE.north().above(), Blocks.STONE);
		helper.setBlock(WIRE.west(), Blocks.REDSTONE_BLOCK);
		WireCore core = onStone(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR);
		wire(helper, WIRE.above(), WireKind.RED_ALLOY, NO_COLOUR, Direction.NORTH);
		strengthIs(helper, WIRE, 0, 255);
		strengthIs(helper, WIRE.above(), 0, 0);
		int north = Direction.NORTH.get3DDataValue();
		helper.assertTrue(core.canAdd(WireKind.RED_ALLOY, NO_COLOUR, north), "the wall was refused");
		core.addFace(north);
		strengthIs(helper, WIRE.above(), 0, 254);
		helper.assertValueEqual(wireAt(helper, WIRE.above()).renderData().connected(), edge(Direction.NORTH, Direction.DOWN), "the wire above");

		helper.assertFalse(core.canAdd(WireKind.RED_ALLOY, NO_COLOUR, north), "a face took a second wire");
		helper.assertFalse(core.canAdd(WireKind.INSULATED, 0, Direction.SOUTH.get3DDataValue()), "a second kind was accepted");
		helper.assertFalse(core.canAdd(WireKind.RED_ALLOY, NO_COLOUR, Direction.SOUTH.get3DDataValue()), "a face that nothing holds was accepted");
		helper.assertFalse(core.canAddJacket(WireKind.CABLE, "stone"), "a jacket of a second kind was accepted");
		helper.assertTrue(core.canAddJacket(WireKind.RED_ALLOY, "stone"), "a jacket was refused");
		core.addJacket("stone");
		helper.assertFalse(core.canAddJacket(WireKind.RED_ALLOY, "stone"), "a second jacket was accepted");
		helper.succeed();
	}

	/**
	 * A strip in the corner cell on the very edge around which the wires turn, place 16. The original, run beside
	 * {@link WireMask#closesCorner}, answers by who asks: the wire on the floor reads the one on the wall, which does not
	 * read the one on the floor.
	 */
	@GameTest
	public void aCornerWithAStripOnItsPivotEdgeFollowsTheRule(GameTestHelper helper) {
		BlockPos wall = WIRE.below().east();
		WireCore floor = onStone(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR);
		WireCore side = wire(helper, wall, WireKind.RED_ALLOY, NO_COLOUR, Direction.WEST);
		helper.assertValueEqual(side.renderData().connectedOutside(), edge(Direction.WEST, Direction.UP), "the corner without the strip");
		put(helper, WIRE.east(), 14 + 2, part("strip_1", "stone"));
		helper.assertValueEqual(floor.renderData().connectedOutside(), edge(Direction.DOWN, Direction.EAST), "the wire on the floor");
		helper.assertValueEqual(side.renderData().connectedOutside(), 0, "the wire on the wall");

		helper.setBlock(WIRE.north(), Blocks.REDSTONE_BLOCK);
		strengthIs(helper, WIRE, 0, 255);
		strengthIs(helper, wall, 0, 0);
		helper.setBlock(WIRE.north(), Blocks.AIR);
		strengthIs(helper, WIRE, 0, 0);
		helper.setBlock(wall.north(), Blocks.REDSTONE_BLOCK);
		strengthIs(helper, wall, 0, 255);
		strengthIs(helper, WIRE, 0, 254);
		helper.succeed();
	}

	/** Water lets a wire turn around the corner; a torch and lava do not. */
	@GameTest
	public void whatIsInTheCornerDecidesTheTurn(GameTestHelper helper) {
		WireCore floor = onStone(helper, WIRE, WireKind.CABLE, NO_COLOUR);
		wire(helper, WIRE.below().east(), WireKind.CABLE, NO_COLOUR, Direction.WEST);
		for (Block corner : new Block[] {Blocks.WATER, Blocks.TORCH, Blocks.STONE, Blocks.LAVA, Blocks.AIR}) {
			helper.setBlock(WIRE.east(), corner);
			boolean open = corner == Blocks.WATER || corner == Blocks.AIR;
			helper.assertValueEqual(floor.renderData().connectedOutside(), open ? edge(Direction.DOWN, Direction.EAST) : 0, "the turn through " + corner);
		}
		helper.succeed();
	}

	/** A kind of a later version: no crash, the covers stay, and the block becomes one of covers at the next notice. */
	@GameTest
	public void aWireOfAnUnknownKindIsSkipped(GameTestHelper helper) {
		onStone(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR);
		helper.assertTrue(host(helper, WIRE).add(Direction.UP.get3DDataValue(), part("cover_1", "stone")), "the cover was refused");
		HolderGetter.Provider registries = helper.getLevel().registryAccess();
		CompoundTag saved = host(helper, WIRE).saveCustomOnly(registries);
		saved.getCompoundOrEmpty("core").putString("kind", "ribbon");
		host(helper, WIRE).loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
		helper.assertValueEqual(wireAt(helper, WIRE).wires(), 0, "the faces of a wire of no known kind");
		helper.setBlock(WIRE.west(), Blocks.STONE);
		helper.assertTrue(isHost(helper, WIRE) && host(helper, WIRE).parts().size() == 1, "the cover did not stay alone");
		helper.succeed();
	}

	/** Twenty wires that fold over the floor; the lamp follows the lever both ways. */
	@GameTest(maxTicks = 40)
	public void aLeverLightsALampThroughRedAlloy(GameTestHelper helper) {
		List<BlockPos> line = new ArrayList<>();
		for (int x = 1; x <= 6; x++) {
			line.add(new BlockPos(x, 2, 1));
		}
		line.add(new BlockPos(6, 2, 2));
		for (int x = 6; x >= 1; x--) {
			line.add(new BlockPos(x, 2, 3));
		}
		line.add(new BlockPos(1, 2, 4));
		for (int x = 1; x <= 6; x++) {
			line.add(new BlockPos(x, 2, 5));
		}
		helper.assertValueEqual(line.size(), 20, "the wires of the line");
		line.forEach(pos -> onStone(helper, pos, WireKind.RED_ALLOY, NO_COLOUR));
		BlockPos last = line.getLast();
		BlockPos lamp = last.south();
		helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
		BlockPos lever = line.getFirst().north();
		helper.setBlock(lever.below(), Blocks.STONE);
		helper.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		isLit(helper, lamp, false);
		helper.startSequence()
				.thenExecute(() -> {
					helper.pullLever(lever);
					strengthIs(helper, last, 0, 255 - 19);
					isLit(helper, lamp, true);
				})
				.thenExecuteAfter(5, () -> {
					isLit(helper, lamp, true);
					helper.pullLever(lever);
					strengthIs(helper, last, 0, 0);
				})
				.thenWaitUntil(() -> isLit(helper, lamp, false))
				.thenSucceed();
	}

	/** A lamp is never joined, but the wire that points at it lights it; a cable gives the game nothing. */
	@GameTest
	public void aLampBesideAnUnjoinedWireLights(GameTestHelper helper) {
		BlockPos lamp = WIRE.east();
		helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
		helper.setBlock(WIRE.west(2), Blocks.REDSTONE_BLOCK);
		onStone(helper, WIRE.west(), WireKind.INSULATED, 14);

		WireCore cable = onStone(helper, WIRE, WireKind.CABLE, NO_COLOUR);
		helper.assertValueEqual(cable.strength(0, 15), 254, "the cable that lights no lamp");
		isLit(helper, lamp, false);
		helper.setBlock(WIRE, Blocks.AIR);

		for (int colour : new int[] {NO_COLOUR, 14}) {
			WireKind kind = colour == NO_COLOUR ? WireKind.RED_ALLOY : WireKind.INSULATED;
			helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
			WireCore wire = onStone(helper, WIRE, kind, colour);
			helper.assertValueEqual(wire.renderData().connected(), edge(Direction.DOWN, Direction.WEST), "what the wire is joined to, " + kind);
			isLit(helper, lamp, true);
			helper.setBlock(WIRE, Blocks.AIR);
			helper.setBlock(lamp, Blocks.AIR);
		}
		helper.succeed();
	}

	/** Red alloy powers the block it lies on, and through it what is beyond; insulated wire does not. */
	@GameTest
	public void aLampUnderRedAlloyLights(GameTestHelper helper) {
		BlockPos beyond = WIRE.below(2);
		for (int colour : new int[] {NO_COLOUR, 14}) {
			boolean red = colour == NO_COLOUR;
			helper.setBlock(WIRE.west(), Blocks.REDSTONE_BLOCK);
			helper.setBlock(WIRE.below(), Blocks.REDSTONE_LAMP);
			WireCore wire = wire(helper, WIRE, red ? WireKind.RED_ALLOY : WireKind.INSULATED, colour, Direction.DOWN);
			helper.assertValueEqual(wire.strength(0, 0), 255, "the wire on the lamp");
			isLit(helper, WIRE.below(), red);

			helper.setBlock(beyond, Blocks.REDSTONE_LAMP);
			helper.setBlock(WIRE, Blocks.AIR);
			helper.setBlock(WIRE.below(), Blocks.STONE);
			wire(helper, WIRE, red ? WireKind.RED_ALLOY : WireKind.INSULATED, colour, Direction.DOWN);
			isLit(helper, beyond, red);
			helper.setBlock(WIRE, Blocks.AIR);
			helper.setBlock(beyond, Blocks.AIR);
		}
		helper.succeed();
	}

	/** Two colours side by side stay apart, and a red alloy wire that touches both passes the signal from one to the other. */
	@GameTest
	public void insulatedColoursDoNotMix(GameTestHelper helper) {
		BlockPos other = WIRE.south();
		helper.setBlock(WIRE.west(), Blocks.REDSTONE_BLOCK);
		WireCore white = onStone(helper, WIRE, WireKind.INSULATED, 0);
		WireCore red = onStone(helper, other, WireKind.INSULATED, 14);
		helper.assertValueEqual(white.strength(0, 0), 255, "the lit colour");
		helper.assertValueEqual(red.strength(0, 0), 0, "the colour beside it");
		helper.assertValueEqual(red.renderData().connected(), 0, "what the colour beside it is joined to");
		onStone(helper, WIRE.east(), WireKind.RED_ALLOY, NO_COLOUR);
		onStone(helper, other.east(), WireKind.RED_ALLOY, NO_COLOUR);
		helper.assertValueEqual(red.strength(0, 0), 252, "the other colour through two wires of red alloy");
		helper.succeed();
	}

	/** Red alloy, insulated wire, cable, insulated wire, lamp; two colours in one cable, each with its own lever. */
	@GameTest(maxTicks = 60)
	public void aCableCarriesSixteenChannels(GameTestHelper helper) {
		int[] colours = {14, 0};
		for (int z = 1; z <= 5; z++) {
			onStone(helper, new BlockPos(4, 2, z), WireKind.CABLE, NO_COLOUR);
		}
		for (int row = 0; row < 2; row++) {
			int z = 1 + 4 * row;
			onStone(helper, new BlockPos(2, 2, z), WireKind.RED_ALLOY, NO_COLOUR);
			onStone(helper, new BlockPos(3, 2, z), WireKind.INSULATED, colours[row]);
			// Each lamp at the far end of the cable from its lever.
			onStone(helper, new BlockPos(5, 2, 6 - z), WireKind.INSULATED, colours[row]);
			helper.setBlock(new BlockPos(6, 2, 6 - z), Blocks.REDSTONE_LAMP);
			helper.setBlock(new BlockPos(1, 1, z), Blocks.STONE);
			helper.setBlock(new BlockPos(1, 2, z), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		}
		BlockPos firstLever = new BlockPos(1, 2, 1);
		BlockPos secondLever = new BlockPos(1, 2, 5);
		BlockPos firstLamp = new BlockPos(6, 2, 5);
		BlockPos secondLamp = new BlockPos(6, 2, 1);
		BlockPos middle = new BlockPos(4, 2, 3);
		helper.startSequence()
				.thenExecute(() -> {
					helper.pullLever(firstLever);
					isLit(helper, firstLamp, true);
					isLit(helper, secondLamp, false);
					for (int channel = 1; channel <= 16; channel++) {
						strengthIs(helper, middle, channel, channel == 1 + 14 ? 251 : 0);
					}
					helper.assertValueEqual(wireAt(helper, middle).strength(0, 0), -1, "redstone in a cable");
					helper.pullLever(secondLever);
					isLit(helper, secondLamp, true);
					helper.pullLever(firstLever);
					strengthIs(helper, middle, 1 + 14, 0);
					strengthIs(helper, middle, 1, 251);
				})
				.thenWaitUntil(() -> isLit(helper, firstLamp, false))
				.thenExecute(() -> isLit(helper, secondLamp, true))
				.thenSucceed();
	}

	/** The first wire holds 255 and the 255th 1; the next one is dark. */
	@GameTest
	public void aLineLongerThan255GoesDark(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos start = helper.absolutePos(WIRE).offset(0, 0, FAR_LINE);
		List<WireCore> line = new ArrayList<>();
		for (int step = 0; step < 257; step++) {
			line.add(onStone(level, start.east(step), WireKind.RED_ALLOY, NO_COLOUR));
		}
		BlockPos lastLit = start.east(254);
		level.setBlockAndUpdate(lastLit.north(), Blocks.REDSTONE_LAMP.defaultBlockState());
		level.setBlockAndUpdate(lastLit.east().south(), Blocks.REDSTONE_LAMP.defaultBlockState());
		level.setBlockAndUpdate(start.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		for (int step = 0; step < line.size(); step++) {
			helper.assertValueEqual(line.get(step).strength(0, 0), Math.max(0, 255 - step), "the strength after " + step + " wires");
		}
		helper.assertTrue(level.getBlockState(lastLit.north()).getValue(RedstoneLampBlock.LIT), "the 255th wire lit no lamp");
		helper.assertFalse(level.getBlockState(lastLit.east().south()).getValue(RedstoneLampBlock.LIT), "the 256th wire lit a lamp");
		level.setBlockAndUpdate(start.west(), Blocks.AIR.defaultBlockState());
		helper.assertTrue(line.stream().allMatch(wire -> wire.strength(0, 0) == 0), "the line stayed lit without its source");
		helper.succeed();
	}

	/** Puts the block on each side of the wire in turn; it must hold with these sides, seen from it, and with no other. */
	private static void holdsOn(GameTestHelper helper, BlockState state, Direction... expected) {
		for (Direction side : Direction.values()) {
			BlockPos pos = WIRE.relative(side.getOpposite());
			helper.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			boolean held = holds(helper, side.getOpposite());
			helper.setBlock(pos, Blocks.AIR);
			helper.assertValueEqual(held, List.of(expected).contains(side), "whether the side " + side + " of " + state + " holds");
		}
	}

	private static void isLit(GameTestHelper helper, BlockPos lamp, boolean lit) {
		helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, lit);
	}

	private static boolean holds(GameTestHelper helper, Direction face) {
		return WireSupport.holds(helper.getLevel(), helper.absolutePos(WIRE), face);
	}
}
