package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerMicroKit.aim;
import static com.goodoldtimes.gametest.RedPowerMicroKit.click;
import static com.goodoldtimes.gametest.RedPowerMicroKit.dropped;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;
import static com.goodoldtimes.gametest.RedPowerMicroKit.put;
import static com.goodoldtimes.gametest.RedPowerMicroKit.stack;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Explosives;
import com.goodoldtimes.ic2.Ic2Foam;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.portalgun.PortalGunFixtures;
import com.goodoldtimes.redpower.AlloyRecipe;
import com.goodoldtimes.redpower.JacketItem;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.redpower.RedPowerSaws;
import com.goodoldtimes.redpower.RedPowerWires;
import com.goodoldtimes.redpower.RedPowerWiring;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.WireItem;
import com.goodoldtimes.redpower.WireSupport;
import com.goodoldtimes.redpower.WireWorld;
import com.goodoldtimes.redpower.micro.Micro;
import com.goodoldtimes.redpower.micro.MicroMaterials;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** The RedPower wires in the world: what holds one, how it is placed and what it joins. */
public class RedPowerWireGameTests {
	static {
		RedPowerWireKit.register();
	}

	private static final BlockPos WIRE = new BlockPos(3, 3, 3);
	/** Farther than any chunk the tests load. */
	private static final int FAR = 100_000;
	/** Where the scenes larger than a structure stand, each at its own distance. */
	private static final int FAR_LINE = 60_000;
	private static final int FAR_GRID = 61_000;
	private static final int FAR_BORDER = 62_000;
	private static final int FAR_UNLOADED = 63_000;
	private static final int FAR_DISK = 64_000;
	private static final int FAR_NOTICES = 65_000;
	private static final int FAR_SOURCE = 66_000;

	static {
		RedPowerMicroKit.register();
		RedPowerHostKit.register();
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

	/** With the wall gone only the two opposite faces are left: they stay until the next notice, and then both fall. The cover stays. */
	@GameTest
	public void aWireOnTwoOppositeFacesFallsAtTheNextNotice(GameTestHelper helper) {
		helper.setBlock(WIRE.below(), Blocks.STONE);
		helper.setBlock(WIRE.above(), Blocks.STONE);
		helper.setBlock(WIRE.north(), Blocks.STONE);
		wire(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR, Direction.DOWN, Direction.UP, Direction.NORTH);
		helper.assertTrue(host(helper, WIRE).add(Direction.SOUTH.get3DDataValue(), part("cover_1", "stone")), "the cover was refused");
		helper.assertValueEqual(wireAt(helper, WIRE).wires(), mask(Direction.DOWN, Direction.UP, Direction.NORTH), "the faces before");
		helper.setBlock(WIRE.north(), Blocks.AIR);
		helper.assertTrue(isWire(helper, WIRE), "the pair fell with the wall wire");
		helper.assertValueEqual(wireAt(helper, WIRE).wires(), mask(Direction.DOWN, Direction.UP), "the faces after the wall went");
		helper.setBlock(WIRE.east(), Blocks.STONE);
		helper.assertFalse(isWire(helper, WIRE), "wires on two opposite faces stayed through a notice");
		helper.assertTrue(isHost(helper, WIRE) && host(helper, WIRE).parts().size() == 1, "the cover left with the wires");
		helper.succeed();
	}

	/** The wall was the source too: the change of strength is itself the next notice, and the pair falls at once. */
	@GameTest
	public void aLitPairFallsWithItsSource(GameTestHelper helper) {
		helper.setBlock(WIRE.below(), Blocks.STONE);
		helper.setBlock(WIRE.above(), Blocks.STONE);
		helper.setBlock(WIRE.north(), Blocks.REDSTONE_BLOCK);
		WireCore core = wire(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR, Direction.DOWN, Direction.UP, Direction.NORTH);
		helper.assertValueEqual(core.strength(0, 0), 255, "the wire on its source");
		helper.setBlock(WIRE.north(), Blocks.AIR);
		helper.assertFalse(isWire(helper, WIRE), "the pair stayed");
		helper.succeed();
	}

	/** A face that falls tells nobody by itself; only a change of strength is told around. */
	@GameTest
	public void aFallenFaceIsToldOnlyByTheStrength(GameTestHelper helper) {
		BlockPos counter = WIRE.above().east();
		for (boolean source : new boolean[] {false, true}) {
			helper.setBlock(WIRE.below(), Blocks.STONE);
			helper.setBlock(WIRE.north(), source ? Blocks.REDSTONE_BLOCK : Blocks.STONE);
			wire(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR, Direction.DOWN, Direction.NORTH);
			helper.setBlock(counter, RedPowerWireKit.COUNTER);
			RedPowerWireKit.notices(helper.absolutePos(counter));
			helper.setBlock(WIRE.north(), Blocks.AIR);
			helper.assertValueEqual(wireAt(helper, WIRE).wires(), mask(Direction.DOWN), "the faces left");
			helper.assertValueEqual(RedPowerWireKit.notices(helper.absolutePos(counter)), source ? 1 : 0, "the notices of the fall, lit " + source);
			helper.setBlock(WIRE, Blocks.AIR);
		}
		helper.succeed();
	}

	/** The cell stays lit through the wall, so the neighbour that the floor fed hears nothing; breaking the face tells it. */
	@GameTest
	public void aNeighbourOfAFallenFaceStaysLitUntilItsNextNotice(GameTestHelper helper) {
		BlockPos fed = WIRE.south();
		for (boolean broken : new boolean[] {false, true}) {
			helper.setBlock(WIRE.below(), Blocks.STONE);
			helper.setBlock(WIRE.north(), Blocks.STONE);
			wire(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR, Direction.DOWN, Direction.NORTH);
			onStone(helper, fed, WireKind.RED_ALLOY, NO_COLOUR);
			helper.setBlock(WIRE.above(), Blocks.REDSTONE_BLOCK);
			strengthIs(helper, fed, 0, 254);
			if (broken) {
				wireAt(helper, WIRE).breakPart(Direction.DOWN.get3DDataValue());
				host(helper, WIRE).notifyAround();
			} else {
				helper.setBlock(WIRE.below(), Blocks.AIR);
			}
			helper.assertValueEqual(wireAt(helper, WIRE).wires(), mask(Direction.NORTH), "the faces left");
			strengthIs(helper, WIRE, 0, 255);
			strengthIs(helper, fed, 0, broken ? 0 : 254);
			helper.getLevel().neighborChanged(helper.absolutePos(fed), Blocks.STONE, null);
			strengthIs(helper, fed, 0, 0);
			for (BlockPos gone : new BlockPos[] {WIRE.above(), WIRE, fed}) {
				helper.setBlock(gone, Blocks.AIR);
			}
		}
		helper.succeed();
	}

	/**
	 * A cable between two insulated wires, the nearer of which goes. Told once, the cable goes dark with the other feed
	 * there, and takes it at its next notice; a feed that only goes dark is a change of a wire joined to it, and tells it
	 * again.
	 */
	@GameTest
	public void aCableThatLosesItsStrongerFeedGoesDarkUntilItsNextNotice(GameTestHelper helper) {
		int white = 0;
		int channel = 1 + white;
		BlockPos cable = new BlockPos(4, 2, 3);
		BlockPos feed = cable.east();
		Map<Runnable, Integer> losses = new LinkedHashMap<>();
		losses.put(() -> helper.setBlock(feed, Blocks.AIR), 0);
		losses.put(() -> helper.setBlock(feed.below(), Blocks.AIR), 0);
		losses.put(() -> helper.setBlock(feed.east(), Blocks.AIR), 253);
		// A hand gives two notices for the last wire of a block, and one for a face of a cell that stays.
		ServerPlayer player = player(helper, GameType.CREATIVE);
		Runnable broken = () -> {
			aim(helper, player, Vec3.atCenterOf(feed).add(0, 1, 0), Vec3.atBottomCenterOf(feed));
			player.gameMode.destroyBlock(helper.absolutePos(feed));
		};
		losses.put(broken, 253);
		losses.put(() -> {
			helper.setBlock(feed.north(), Blocks.STONE);
			wireAt(helper, feed).addFace(Direction.NORTH.get3DDataValue());
			broken.run();
			helper.assertValueEqual(wireAt(helper, feed).wires(), mask(Direction.NORTH), "the faces left");
		}, 0);
		losses.forEach((loss, left) -> {
			helper.setBlock(cable.west(3), Blocks.REDSTONE_BLOCK);
			onStone(helper, cable.west(2), WireKind.INSULATED, white);
			onStone(helper, cable.west(), WireKind.CABLE, NO_COLOUR);
			onStone(helper, cable, WireKind.CABLE, NO_COLOUR);
			onStone(helper, feed, WireKind.INSULATED, white);
			helper.setBlock(feed.east(), Blocks.REDSTONE_BLOCK);
			strengthIs(helper, cable.west(), channel, 254);
			strengthIs(helper, cable, channel, 254);
			loss.run();
			strengthIs(helper, cable, channel, left);
			helper.getLevel().neighborChanged(helper.absolutePos(cable), Blocks.STONE, null);
			strengthIs(helper, cable, channel, 253);
			for (int x = -3; x <= 2; x++) {
				helper.setBlock(cable.east(x), Blocks.AIR);
			}
		});
		helper.succeed();
	}

	/**
	 * A cover in a block with no wire gives two notices, put or broken: the cable that turned around that corner goes on
	 * to the feed that is left, and so does one that a fallen face left lit.
	 */
	@GameTest
	public void aCoverInABlockWithNoWireTellsACableTwice(GameTestHelper helper) {
		int white = 0;
		int channel = 1 + white;
		BlockPos cable = new BlockPos(4, 3, 3);
		BlockPos corner = cable.east();
		helper.setBlock(cable.west(3), Blocks.REDSTONE_BLOCK);
		onStone(helper, cable.west(2), WireKind.INSULATED, white);
		onStone(helper, cable.west(), WireKind.CABLE, NO_COLOUR);
		onStone(helper, cable, WireKind.CABLE, NO_COLOUR);
		wire(helper, corner.below(), WireKind.INSULATED, white, Direction.WEST);
		helper.setBlock(corner.below(2), Blocks.REDSTONE_BLOCK);
		strengthIs(helper, cable, channel, 254);
		MicroHostBlockEntity cover = put(helper, corner, Direction.WEST.get3DDataValue(), part("cover_1", "stone"));
		strengthIs(helper, cable, channel, 253);
		// As a face that fell and told nobody leaves it.
		wireAt(helper, cable).strength(0, channel, 254);
		cover.add(Direction.UP.get3DDataValue(), part("cover_1", "stone"));
		strengthIs(helper, cable, channel, 253);
		wireAt(helper, cable).strength(0, channel, 254);
		cover.remove(Direction.UP.get3DDataValue());
		strengthIs(helper, cable, channel, 253);
		cover.remove(Direction.WEST.get3DDataValue());
		strengthIs(helper, cable, channel, 254);
		helper.succeed();
	}

	/**
	 * A cover on a wire gives two notices, put or broken, and one on another part of a face gives one: it decides what a
	 * cable near it is left with, that a fallen face left lit. Lit, the wire gives no more than those.
	 */
	@GameTest
	public void aCoverOnAWireTellsACableTwiceAndOneOnAPartOnce(GameTestHelper helper) {
		int white = 0;
		int channel = 1 + white;
		BlockPos cable = new BlockPos(4, 2, 3);
		BlockPos covered = cable.above(2);
		BlockPos counter = covered.above(2);
		helper.setBlock(cable.west(3), Blocks.REDSTONE_BLOCK);
		onStone(helper, cable.west(2), WireKind.INSULATED, white);
		onStone(helper, cable.west(), WireKind.CABLE, NO_COLOUR);
		onStone(helper, cable, WireKind.CABLE, NO_COLOUR);
		helper.setBlock(counter, RedPowerWireKit.COUNTER);
		int top = Direction.UP.get3DDataValue();
		for (boolean isWire : new boolean[] {true, false}) {
			helper.setBlock(covered.below(), Blocks.STONE);
			if (isWire) {
				wire(helper, covered, WireKind.RED_ALLOY, NO_COLOUR, Direction.DOWN);
				helper.setBlock(covered.east(), Blocks.REDSTONE_BLOCK);
				strengthIs(helper, covered, 0, 255);
			} else {
				helper.assertTrue(RedPowerHostKit.place(helper, covered, new RedPowerHostKit.FakeCore("beside a cable").wires(1)), "the part was refused");
			}
			MicroHostBlockEntity host = host(helper, covered);
			for (boolean put : new boolean[] {true, false}) {
				wireAt(helper, cable).strength(0, channel, 254);
				RedPowerWireKit.notices(helper.absolutePos(counter));
				if (put) {
					helper.assertTrue(host.add(top, part("cover_1", "stone")), "the cover was refused");
				} else {
					host.remove(top);
				}
				String what = "wire " + isWire + ", put " + put;
				helper.assertValueEqual(RedPowerWireKit.notices(helper.absolutePos(counter)), isWire ? 2 : 1, "the notices, " + what);
				helper.assertValueEqual(wireAt(helper, cable).strength(0, channel), isWire ? 253 : 0, "the cable, " + what);
			}
			helper.setBlock(covered.east(), Blocks.AIR);
			helper.setBlock(covered, Blocks.AIR);
		}
		helper.succeed();
	}

	/** The cable beyond the border comes back stronger than what is left to feed it, and is not sent dark for that. */
	@GameTest
	public void aCableAtAChunkBorderHealsToTheFeedThatIsLeft(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos border = lastOfAChunk(helper, FAR_BORDER + 128);
		List<WireCore> line = new ArrayList<>();
		for (int step = -2; step <= 3; step++) {
			line.add(onStone(level, border.east(step), step == -2 ? WireKind.INSULATED : WireKind.CABLE, step == -2 ? 0 : NO_COLOUR));
		}
		level.setBlockAndUpdate(border.west(3), Blocks.REDSTONE_BLOCK.defaultBlockState());
		helper.assertValueEqual(line.get(3).strength(0, 1), 252, "the wire beyond the border, before");
		line.get(3).strength(0, 1, 254);
		line.get(3).loaded();
		helper.startSequence()
				.thenExecuteAfter(1, () -> {
					for (int wire = 0; wire < line.size(); wire++) {
						helper.assertValueEqual(line.get(wire).strength(0, 1), 255 - wire, "the wire " + wire);
					}
				})
				.thenSucceed();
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
				new WireCore(WireKind.BLUE_ALLOY, NO_COLOUR, mask(Direction.DOWN), NO_JACKET),
				new WireCore(WireKind.RIBBON, NO_COLOUR, mask(Direction.DOWN, Direction.NORTH), NO_JACKET));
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
		for (WireKind kind : List.of(WireKind.RED_ALLOY, WireKind.BLUE_ALLOY, WireKind.RIBBON)) {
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
		saved.getCompoundOrEmpty("core").putString("kind", "lead");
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

	@GameTest
	public void aLitLineSurvivesSaveAndLoad(GameTestHelper helper) {
		List<BlockPos> line = List.of(WIRE, WIRE.east(), WIRE.east(2), WIRE.east(2).south(), WIRE.east(2).south(2));
		BlockPos source = WIRE.west();
		helper.setBlock(source, Blocks.REDSTONE_BLOCK);
		line.forEach(pos -> onStone(helper, pos, pos == WIRE ? WireKind.RED_ALLOY : WireKind.INSULATED, pos == WIRE ? NO_COLOUR : 3));
		List<WireCore.View> before = line.stream().map(pos -> wireAt(helper, pos).renderData()).toList();
		line.forEach(pos -> RedPowerHostKit.unloadAndLoad(helper, pos));
		for (int step = 0; step < line.size(); step++) {
			strengthIs(helper, line.get(step), 0, 255 - step);
			helper.assertValueEqual(wireAt(helper, line.get(step)).renderData(), before.get(step), "the wire " + step + " after the reload");
		}
		helper.setBlock(source, Blocks.AIR);
		line.forEach(pos -> strengthIs(helper, pos, 0, 0));
		helper.succeed();
	}

	/** A wire that a notice reaches at the border asks nothing of the chunk beyond, and keeps what it was joined to there. */
	@GameTest
	public void aChunkBorderDoesNotLoadTheNeighbour(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos border = lastOfAChunk(helper, FAR_UNLOADED);
		BlockPos beyond = border.east();
		int across = edge(Direction.DOWN, Direction.EAST);
		// Read as from disk: a placement tells the game's blocks around, and that loads the chunk.
		CompoundTag saved = host(helper, savedWire(helper, across)).saveCustomOnly(level.registryAccess());
		int quietly = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
		level.setBlock(border.below(), Blocks.STONE.defaultBlockState(), quietly);
		level.setBlock(border, RedPowerWiring.WIRE_BLOCK.defaultBlockState(), quietly);
		MicroHostBlockEntity host = (MicroHostBlockEntity) level.getBlockEntity(border);
		host.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));

		WireWorld world = WireWorld.of(level);
		helper.assertFalse(level.hasChunkAt(beyond), "the chunk beyond the border was loaded by the scene");
		level.neighborChanged(border, Blocks.STONE, null);
		helper.assertTrue(world.node(WireWorld.cell(border)) == host.core(), "the wire at the border is no node");
		helper.assertTrue(world.node(WireWorld.cell(beyond)) == null, "a node in a chunk that is not loaded");
		helper.assertValueEqual(world.outside(WireWorld.cell(border), WireMask.edge(0, 5)), 0, "the signal from beyond");
		helper.assertFalse(world.cornerOpen(WireWorld.cell(beyond), 0, 5), "a corner in a chunk that is not loaded is open");
		helper.assertFalse(level.hasChunkAt(beyond), "the chunk beyond the border was loaded");
		helper.assertValueEqual(((WireCore) host.core()).renderData().connected(), across, "what the wire is joined to");
		helper.succeed();
	}

	/** Places a wire in the structure that was joined toward the east by the neighbour it has there. */
	private static BlockPos savedWire(GameTestHelper helper, int joined) {
		WireCore wire = onStone(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR);
		onStone(helper, WIRE.east(), WireKind.RED_ALLOY, NO_COLOUR);
		helper.assertValueEqual(wire.renderData().connected(), joined, "the wire of the scene");
		return WIRE;
	}

	/** Two halves of a line that do not agree, as when only one of them was loaded: once lit from the source, once left lit. */
	@GameTest
	public void aLineAcrossAChunkBorderHealsWhenTheChunkLoads(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<WireCore> lines = new ArrayList<>();
		for (boolean source : new boolean[] {true, false}) {
			BlockPos border = lastOfAChunk(helper, source ? FAR_BORDER : FAR_BORDER + 64);
			List<WireCore> line = new ArrayList<>();
			for (int step = -2; step <= 3; step++) {
				line.add(onStone(level, border.east(step), WireKind.RED_ALLOY, NO_COLOUR));
			}
			if (source) {
				level.setBlockAndUpdate(border.west(3), Blocks.REDSTONE_BLOCK.defaultBlockState());
			}
			// The half beyond the border, written as it was on disk.
			for (int step = 3; step < line.size(); step++) {
				line.get(step).strength(0, 0, source ? 0 : 255 - step);
			}
			line.get(3).loaded();
			helper.assertValueEqual(line.get(3).strength(0, 0), source ? 0 : 252, "the wire beyond the border, inside its own load");
			lines.addAll(line);
		}
		helper.startSequence()
				.thenExecuteAfter(1, () -> {
					for (int wire = 0; wire < lines.size(); wire++) {
						helper.assertValueEqual(lines.get(wire).strength(0, 0), wire < 6 ? 255 - wire : 0, "the wire " + wire + " of the two lines");
					}
				})
				.thenSucceed();
	}

	/** The same with a chunk that really leaves and is read from disk again. */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS)
	public void aChunkReadFromDiskHealsItsBorder(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos border = lastOfAChunk(helper, FAR_DISK);
		WireCore wire = onStone(level, border, WireKind.RED_ALLOY, NO_COLOUR);
		BlockEntity placed = level.getBlockEntity(border);
		AtomicReference<WireCore> read = new AtomicReference<>();
		ServerChunkCache chunks = level.getChunkSource();
		chunks.addTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(border), 0);
		helper.startSequence()
				// Once the chunks that placing it loaded were looked at.
				.thenExecuteAfter(2, () -> {
					// With no source, and nobody told.
					wire.strength(0, 0, 200);
					placed.setChanged();
					chunks.removeTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(border), 0);
				})
				.thenWaitUntil(() -> helper.assertTrue(placed.isRemoved() && !level.hasChunkAt(border), "the far chunk is still loaded"))
				.thenExecute(() -> {
					level.getChunk(border);
					read.set((WireCore) ((MicroHostBlockEntity) level.getBlockEntity(border)).core());
					helper.assertTrue(read.get() != wire, "the core did not come from disk");
					helper.assertValueEqual(read.get().strength(0, 0), 200, "the strength as it was saved");
				})
				.thenExecuteAfter(1, () -> helper.assertValueEqual(read.get().strength(0, 0), 0, "the strength once the tick ended"))
				.thenSucceed();
	}

	/**
	 * The chunk with the lever leaves and comes back, and the wire beyond the border stays loaded. The game keeps in memory a
	 * chunk beside a loaded one, so nothing is read from disk here.
	 */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS)
	public void aSourceThatComesBackLightsTheWireBeyondTheBorder(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos border = lastOfAChunk(helper, FAR_SOURCE);
		WireCore wire = onStone(level, border, WireKind.RED_ALLOY, NO_COLOUR);
		level.setBlockAndUpdate(border.east().below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(border.east(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.POWERED, true));
		hold(helper, border);
		helper.assertValueEqual(wire.strength(0, 0), 255, "the wire beside the lever");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(isGone(level, border.east()), "the chunk of the lever is still loaded"))
				.thenExecute(() -> {
					level.neighborChanged(border, Blocks.STONE, null);
					helper.assertValueEqual(wire.strength(0, 0), 255, "the wire told while the lever is away");
					level.getChunk(border.east());
				})
				.thenExecuteAfter(1, () -> {
					helper.assertValueEqual(wire.strength(0, 0), 255, "the wire beside the lever that came back");
					helper.assertTrue(isGone(level, border.west(16)) && isGone(level, border.north(16)), "another chunk was loaded");
				})
				.thenSucceed();
	}

	/** Both chunks come from disk, the one with the source later than the one with the wire. */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS)
	public void aSourceReadFromDiskLaterLightsTheWireBeyondTheBorder(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos border = lastOfAChunk(helper, FAR_SOURCE + 500);
		onStone(level, border, WireKind.RED_ALLOY, NO_COLOUR);
		// Out of reach of the first; it tells when its chunk was let go of.
		onStone(level, border.east(8), WireKind.RED_ALLOY, NO_COLOUR);
		level.setBlockAndUpdate(border.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		List<BlockEntity> placed = List.of(level.getBlockEntity(border), level.getBlockEntity(border.east(8)));
		AtomicReference<WireCore> read = new AtomicReference<>();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(placed.stream().allMatch(BlockEntity::isRemoved), "the two chunks are still kept"))
				.thenExecute(() -> {
					hold(helper, border);
					level.getChunk(border);
					read.set((WireCore) ((MicroHostBlockEntity) level.getBlockEntity(border)).core());
				})
				.thenExecuteAfter(1, () -> {
					helper.assertTrue(isGone(level, border.east()), "the chunk of the source came with the other");
					helper.assertValueEqual(read.get().strength(0, 0), 255, "the wire while its source is away");
					level.getChunk(border.east());
				})
				.thenExecuteAfter(1, () -> helper.assertValueEqual(read.get().strength(0, 0), 255, "the wire once its source is there"))
				.thenSucceed();
	}

	/** Keeps the chunk of a position loaded until the test ends. */
	private static void hold(GameTestHelper helper, BlockPos at) {
		ServerChunkCache chunks = helper.getLevel().getChunkSource();
		chunks.addTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(at), 0);
		helper.runBeforeTestEnd(() -> chunks.removeTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(at), 0));
	}

	private static boolean isGone(ServerLevel level, BlockPos at) {
		ChunkPos chunk = ChunkPos.containing(at);
		return level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null;
	}

	/** One toggle of the source is one piece of work for the whole floor, and not one for each wire told by its neighbours. */
	@GameTest
	public void aGridSettlesInOneCall(GameTestHelper helper) {
		int side = 24;
		ServerLevel level = helper.getLevel();
		BlockPos corner = helper.absolutePos(WIRE).offset(0, 0, FAR_GRID);
		WireCore[][] floor = new WireCore[side][side];
		for (int x = 0; x < side; x++) {
			for (int z = 0; z < side; z++) {
				floor[x][z] = onStone(level, corner.offset(x, 0, z), WireKind.RED_ALLOY, NO_COLOUR);
			}
		}
		BlockPos lamp = corner.offset(side, 0, side - 1);
		level.setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
		for (boolean lit : new boolean[] {true, false}) {
			long before = SignalEngine.floods();
			level.setBlockAndUpdate(corner.west(), (lit ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
			long floods = SignalEngine.floods() - before;
			helper.assertTrue(floods >= 1 && floods <= 2, "networks worked out for one toggle: " + floods);
			for (int x = 0; x < side; x++) {
				for (int z = 0; z < side; z++) {
					helper.assertValueEqual(floor[x][z].strength(0, 0), lit ? 255 - x - z : 0, "the wire at " + x + ", " + z);
				}
			}
			if (lit) {
				helper.assertTrue(level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "the lamp at the far corner is dark");
			}
		}
		helper.succeed();
	}

	/** Each block near a floor of wires hears of one toggle once, however many wires around it changed. */
	@GameTest
	public void aToggleTellsEachPositionOnce(GameTestHelper helper) {
		int side = 24;
		ServerLevel level = helper.getLevel();
		BlockPos corner = helper.absolutePos(WIRE).offset(0, 0, FAR_NOTICES);
		List<BlockPos> counters = new ArrayList<>();
		for (int x = 0; x < side; x++) {
			for (int z = 0; z < side; z++) {
				BlockPos at = corner.offset(x, 0, z);
				onStone(level, at, WireKind.RED_ALLOY, NO_COLOUR);
				level.setBlock(at.above(), RedPowerWireKit.COUNTER.defaultBlockState(), Block.UPDATE_CLIENTS);
				counters.add(at.above());
			}
		}
		for (boolean lit : new boolean[] {true, false}) {
			counters.forEach(RedPowerWireKit::notices);
			level.setBlockAndUpdate(corner.west(), (lit ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
			int heard = 0;
			for (BlockPos counter : counters) {
				int notices = RedPowerWireKit.notices(counter);
				helper.assertTrue(notices > 0, "nobody told " + counter);
				heard += notices;
			}
			helper.assertValueEqual(heard, counters.size(), "the notices of one toggle over " + counters.size() + " positions");
		}
		helper.succeed();
	}

	/** A block told by one line lights another at once: that line and its lamp are done before the toggle returns. */
	@GameTest
	public void aNoticeThatLightsAnotherLineIsFollowed(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos first = helper.absolutePos(WIRE);
		BlockPos second = first.offset(0, 0, 4);
		WireCore told = onStone(level, first, WireKind.RED_ALLOY, NO_COLOUR);
		WireCore near = onStone(level, second, WireKind.RED_ALLOY, NO_COLOUR);
		WireCore far = onStone(level, second.east(), WireKind.RED_ALLOY, NO_COLOUR);
		level.setBlockAndUpdate(second.east(2), Blocks.REDSTONE_LAMP.defaultBlockState());
		level.setBlockAndUpdate(first.above(), RedPowerWireKit.COUNTER.defaultBlockState());
		for (int strength : new int[] {255, 0}) {
			BlockState source = (strength > 0 ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState();
			RedPowerWireKit.answer(first.above(), () -> level.setBlockAndUpdate(second.west(), source));
			level.setBlockAndUpdate(first.west(), source);
			helper.assertValueEqual(told.strength(0, 0), strength, "the line that tells");
			helper.assertValueEqual(near.strength(0, 0), strength, "the first wire of the other line");
			helper.assertValueEqual(far.strength(0, 0), Math.max(0, strength - 1), "the second wire of the other line");
			if (strength > 0) {
				helper.assertTrue(level.getBlockState(second.east(2)).getValue(RedstoneLampBlock.LIT), "the lamp of the other line is dark");
			}
		}
		helper.succeed();
	}

	/** A click with an item in the middle of a side of a block, in survival; whether one item was spent. */
	private static boolean spends(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos clicked, Direction side) {
		int before = stack.getCount();
		Vec3 at = new Vec3(0.5 + side.getStepX() * 0.5, 0.5 + side.getStepY() * 0.5, 0.5 + side.getStepZ() * 0.5);
		ItemStack left = click(helper, player, stack, clicked, side, at);
		helper.assertTrue(before - left.getCount() == 0 || before - left.getCount() == 1, "the click spent " + (before - left.getCount()) + " items");
		return left.getCount() < before;
	}

	private static ItemStack stackOf(ItemLike item) {
		return new ItemStack(item, 8);
	}

	/** One kind and one colour in a cell: neither another colour nor another kind joins the wire that is there, and its own does. */
	@GameTest
	public void aSecondColourIsRefusedInTheSameCell(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		helper.setBlock(WIRE.below(), Blocks.STONE);
		helper.setBlock(WIRE.north(), Blocks.STONE);
		helper.assertTrue(spends(helper, player, stackOf(RedPowerWires.DYE_INSULATED_WIRE.get(3)), WIRE.below(), Direction.UP), "the first wire was refused");
		for (WireItem other : List.of(RedPowerWires.DYE_INSULATED_WIRE.get(4), RedPowerWires.RED_ALLOY_WIRE, RedPowerWires.DYE_BUNDLED_CABLE.get(3))) {
			helper.assertFalse(spends(helper, player, stackOf(other), WIRE.north(), Direction.SOUTH), other + " joined a wire of another kind or colour");
		}
		helper.assertValueEqual(wireAt(helper, WIRE).wires(), mask(Direction.DOWN), "the faces after the refusals");
		helper.assertFalse(spends(helper, player, stackOf(RedPowerWires.DYE_INSULATED_WIRE.get(3)), WIRE.below(), Direction.UP), "two wires on one face");
		helper.assertTrue(spends(helper, player, stackOf(RedPowerWires.DYE_INSULATED_WIRE.get(3)), WIRE.north(), Direction.SOUTH), "its own colour was refused");
		WireCore.View view = wireAt(helper, WIRE).renderData();
		helper.assertValueEqual(view.faces(), mask(Direction.DOWN, Direction.NORTH), "the faces");
		helper.assertTrue(view.kind() == WireKind.INSULATED && view.colour() == 3, "the wire is " + view);
		helper.succeed();
	}

	/** What does not hold a wire takes none; in creative nothing is spent. */
	@GameTest
	public void aWireIsRefusedOnGlass(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		helper.setBlock(WIRE.below(), Blocks.GLASS);
		helper.assertFalse(spends(helper, player, stackOf(RedPowerWires.RED_ALLOY_WIRE), WIRE.below(), Direction.UP), "glass took a wire");
		helper.assertTrue(helper.getBlockState(WIRE).isAir(), "the refused wire is there");
		player.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
		helper.setBlock(WIRE.below(), Blocks.STONE);
		helper.assertFalse(spends(helper, player, stackOf(RedPowerWires.RED_ALLOY_WIRE), WIRE.below(), Direction.UP), "creative spent a wire");
		helper.assertTrue(isWire(helper, WIRE), "stone took no wire");
		helper.succeed();
	}

	/** Floor and ceiling alone are refused; with a wire on a wall as well, the ceiling takes one. */
	@GameTest
	public void aWireOnTheCeilingAloneOverAFloorWireIsRefused(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		for (Direction side : List.of(Direction.DOWN, Direction.UP, Direction.WEST)) {
			helper.setBlock(WIRE.relative(side), Blocks.STONE);
		}
		ItemStack wires = stackOf(RedPowerWires.RED_ALLOY_WIRE);
		helper.assertTrue(spends(helper, player, wires, WIRE.below(), Direction.UP), "the floor was refused");
		helper.assertFalse(spends(helper, player, wires, WIRE.above(), Direction.DOWN), "the ceiling took a wire over the floor's alone");
		helper.assertTrue(spends(helper, player, wires, WIRE.west(), Direction.EAST), "the wall was refused");
		helper.assertTrue(spends(helper, player, wires, WIRE.above(), Direction.DOWN), "the ceiling was refused with a wall");
		helper.assertValueEqual(wireAt(helper, WIRE).wires(), mask(Direction.DOWN, Direction.UP, Direction.WEST), "the faces");
		helper.succeed();
	}

	/** A block of covers takes a wire and keeps them; a face under a cover takes none. */
	@GameTest
	public void aWireEntersABlockOfCovers(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		helper.setBlock(WIRE.below(), Blocks.STONE);
		helper.setBlock(WIRE.north(), Blocks.STONE);
		put(helper, WIRE, Direction.NORTH.get3DDataValue(), part("cover_1", "stone"));
		ItemStack wires = stackOf(RedPowerWires.BUNDLED_CABLE);
		helper.assertFalse(spends(helper, player, wires, WIRE.north(), Direction.SOUTH), "a wire went on a covered face");
		helper.assertTrue(isHost(helper, WIRE), "the refusal changed the block");
		helper.assertTrue(spends(helper, player, wires, WIRE.below(), Direction.UP), "the covers left no room");
		helper.assertTrue(isWire(helper, WIRE) && host(helper, WIRE).parts().size() == 1, "the cover left");
		helper.succeed();
	}

	/** A player breaks one wire of several: its item alone falls, and what stays works on. */
	@GameTest
	public void breakingOneFaceDropsOneWire(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		for (Direction side : List.of(Direction.DOWN, Direction.NORTH, Direction.WEST)) {
			helper.setBlock(WIRE.relative(side), Blocks.STONE);
		}
		WireCore core = wire(helper, WIRE, WireKind.INSULATED, 5, Direction.DOWN, Direction.NORTH, Direction.WEST);
		helper.assertValueEqual(core.drops().size(), 3, "the items of three wires");
		breakAt(helper, player, new Vec3(0.5, 0.05, 0.5));
		helper.assertValueEqual(wireAt(helper, WIRE).wires(), mask(Direction.NORTH, Direction.WEST), "the faces left");
		droppedIs(helper, RedPowerWires.DYE_INSULATED_WIRE.get(5), 1);
		helper.succeed();
	}

	/** Breaking the wire on the wall leaves an opposite pair, which the notice of the break itself takes: every wire falls once. */
	@GameTest
	public void breakingTheWallWireDropsThePairLeftOver(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		for (Direction side : List.of(Direction.DOWN, Direction.UP, Direction.WEST)) {
			helper.setBlock(WIRE.relative(side), Blocks.STONE);
		}
		wire(helper, WIRE, WireKind.CABLE, NO_COLOUR, Direction.DOWN, Direction.UP, Direction.WEST);
		breakAt(helper, player, new Vec3(0.05, 0.5, 0.5));
		helper.assertTrue(helper.getBlockState(WIRE).isAir(), "the pair stayed");
		droppedIs(helper, RedPowerWires.BUNDLED_CABLE, 3);
		helper.succeed();
	}

	/** A lit wire taken up goes dark behind it, and lights again where it lands beside a source; no item falls. */
	@GameTest
	public void aLitWireIsLiftedAndLands(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		BlockPos next = WIRE.east();
		BlockPos landing = WIRE.south(2);
		helper.setBlock(WIRE.west(), Blocks.REDSTONE_BLOCK);
		for (BlockPos pos : List.of(WIRE, next, landing)) {
			helper.setBlock(pos.below(), Blocks.STONE);
		}
		helper.assertTrue(spends(helper, player, stackOf(RedPowerWires.RED_ALLOY_WIRE), WIRE.below(), Direction.UP), "the wire was refused");
		helper.assertTrue(spends(helper, player, stackOf(RedPowerWires.RED_ALLOY_WIRE), next.below(), Direction.UP), "the next wire was refused");
		strengthIs(helper, next, 0, 254);
		MicroHostSwap.Lifted lifted = host(helper, WIRE).lift();
		helper.assertTrue(lifted != null && helper.getBlockState(WIRE).isAir(), "the wire was not lifted");
		strengthIs(helper, next, 0, 0);
		helper.assertTrue(MicroHostSwap.land(helper.getLevel(), helper.absolutePos(landing), lifted), "the wire did not land");
		strengthIs(helper, landing, 0, 0);
		helper.setBlock(landing, Blocks.AIR);
		helper.assertTrue(MicroHostSwap.land(helper.getLevel(), helper.absolutePos(WIRE), lifted), "the wire did not land back");
		strengthIs(helper, WIRE, 0, 255);
		strengthIs(helper, next, 0, 254);
		helper.assertTrue(dropped(helper).isEmpty(), "items fell: " + dropped(helper));
		helper.succeed();
	}

	/** It goes in the middle of the block in front, with nothing around it; its item comes back in its material. */
	@GameTest
	public void aJacketedWireNeedsNoSupport(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		helper.setBlock(WIRE.below(), Blocks.GLASS);
		helper.assertTrue(spends(helper, player, RedPowerWires.JACKETED_WIRE.stack("stone", 8), WIRE.below(), Direction.UP), "the jacketed wire was refused on glass");
		helper.setBlock(WIRE.below(), Blocks.AIR);
		WireCore core = wireAt(helper, WIRE);
		helper.assertTrue(core.wires() == 0 && core.renderData().jacket().equals("stone"), "the wire in the air is " + core.renderData());
		breakAt(helper, player, new Vec3(0.5, 0.5, 0.26), new Vec3(0.5, 0.5, -0.5));
		helper.assertTrue(helper.getBlockState(WIRE).isAir(), "the jacketed wire stayed");
		List<ItemStack> items = dropped(helper);
		helper.assertTrue(items.size() == 1 && ItemStack.matches(items.getFirst(), RedPowerWires.JACKETED_WIRE.stack("stone", 1)), "what fell is " + items);

		helper.assertFalse(spends(helper, player, RedPowerWires.JACKETED_WIRE.stack("glass", 8), WIRE.west(), Direction.EAST), "glass is no jacket");
		helper.assertFalse(spends(helper, player, new ItemStack(RedPowerWires.JACKETED_WIRE, 8), WIRE.west(), Direction.EAST), "a jacket of nothing went in");
		helper.succeed();
	}

	/** Two in a row in the air join through the middle, whatever their materials, and carry the signal; a cable beside them does not. */
	@GameTest
	public void aJacketedWireJoinsThroughItsCentres(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		helper.setBlock(WIRE.west(), Blocks.REDSTONE_BLOCK);
		helper.assertTrue(spends(helper, player, RedPowerWires.JACKETED_WIRE.stack("stone", 8), WIRE.west(), Direction.EAST), "the first was refused");
		helper.assertTrue(spends(helper, player, RedPowerWires.JACKETED_WIRE.stack("planks", 8), WIRE, Direction.EAST), "the second was refused");
		helper.assertTrue(spends(helper, player, RedPowerWires.JACKETED_CABLE.stack("stone", 8), WIRE.east(), Direction.EAST), "the cable was refused");
		int towardsEast = 1 << WireMask.CENTRES + Direction.EAST.get3DDataValue();
		int towardsWest = 1 << WireMask.CENTRES + Direction.WEST.get3DDataValue();
		helper.assertValueEqual(wireAt(helper, WIRE).renderData().connected(), towardsEast | towardsWest, "what the first is joined to");
		helper.assertValueEqual(wireAt(helper, WIRE.east()).renderData().connected(), towardsWest, "what the second is joined to");
		helper.assertValueEqual(wireAt(helper, WIRE.east(2)).renderData().connected(), 0, "what the cable is joined to");
		strengthIs(helper, WIRE, 0, 255);
		strengthIs(helper, WIRE.east(), 0, 254);
		helper.succeed();
	}

	/** The wire on the floor keeps its place, and the jacket goes around the middle once; another kind does not go in. */
	@GameTest
	public void aJacketGoesIntoACellThatAlreadyHasAFloorWire(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		WireCore core = onStone(helper, WIRE, WireKind.RED_ALLOY, NO_COLOUR);
		helper.setBlock(WIRE.above(), Blocks.STONE);
		helper.assertFalse(spends(helper, player, RedPowerWires.JACKETED_CABLE.stack("stone", 8), WIRE.above(), Direction.DOWN), "a cable joined red alloy");
		helper.assertTrue(spends(helper, player, RedPowerWires.JACKETED_WIRE.stack("stone", 8), WIRE.above(), Direction.DOWN), "the jacket was refused");
		helper.assertTrue(wireAt(helper, WIRE) == core && core.jacket(), "the jacket is not in the cell of the wire");
		helper.assertValueEqual(core.wires(), mask(Direction.DOWN), "the faces");
		helper.assertFalse(spends(helper, player, RedPowerWires.JACKETED_WIRE.stack("stone", 8), WIRE.above(), Direction.DOWN), "two jackets in a cell");
		helper.succeed();
	}

	/** On a wire, or on a cover with room, the jacket goes into the clicked block; a second one goes in front of it. */
	@GameTest
	public void aJacketTriesTheClickedCellFirst(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		onStone(helper, WIRE, WireKind.BLUE_ALLOY, NO_COLOUR);
		helper.assertTrue(spends(helper, player, RedPowerWires.JACKETED_BLUE_ALLOY_WIRE.stack("stone", 8), WIRE, Direction.UP), "the jacket was refused");
		helper.assertTrue(wireAt(helper, WIRE).jacket() && helper.getBlockState(WIRE.above()).isAir(), "the jacket went past the clicked wire");
		helper.assertTrue(spends(helper, player, RedPowerWires.JACKETED_BLUE_ALLOY_WIRE.stack("stone", 8), WIRE, Direction.UP), "the next was refused");
		helper.assertTrue(isWire(helper, WIRE.above()), "the second jacket is not in front of the clicked one");

		BlockPos covers = WIRE.south(2);
		put(helper, covers, Direction.DOWN.get3DDataValue(), part("cover_1", "stone"));
		helper.assertTrue(spends(helper, player, RedPowerWires.JACKETED_WIRE.stack("stone", 8), covers, Direction.UP), "the covers refused the jacket");
		helper.assertTrue(isWire(helper, covers) && host(helper, covers).parts().size() == 1, "the jacket is not with the cover");
		helper.assertTrue(helper.getBlockState(covers.above()).isAir(), "the jacket went past the clicked cover");
		helper.succeed();
	}

	/** Eight thin covers of one material and a centre; four from an ingot, one from a cable. */
	@GameTest
	public void theJacketRecipeKeepsTheMaterial(GameTestHelper helper) {
		ItemStack stone = stack("cover_1", "stone", 1);
		ItemStack red = new ItemStack(RedPowerMaterials.RED_ALLOY_INGOT);
		for (String material : List.of("stone", "marble", "red_wool")) {
			ItemStack cover = stack("cover_1", material, 1);
			gives(helper, RedPowerWires.JACKETED_WIRE.stack(material, 4), 3, ring(cover, cover, red));
			gives(helper, RedPowerWires.JACKETED_CABLE.stack(material, 1), 3, ring(cover, cover, new ItemStack(RedPowerWires.BUNDLED_CABLE)));
			gives(helper, RedPowerWires.JACKETED_BLUE_ALLOY_WIRE.stack(material, 4), 3, ring(cover, cover, new ItemStack(RedPowerMaterials.BLUE_ALLOY_INGOT)));
		}
		ItemStack glass = stack("cover_1", "glass", 1);
		gives(helper, ItemStack.EMPTY, 3, ring(glass, glass, red));
		gives(helper, ItemStack.EMPTY, 3, ring(stone, stack("cover_1", "planks", 1), red));
		gives(helper, ItemStack.EMPTY, 3, ring(stone, ItemStack.EMPTY, red));
		gives(helper, ItemStack.EMPTY, 3, ring(stone, RedPowerWires.JACKETED_WIRE.stack("stone", 1), red));
		gives(helper, ItemStack.EMPTY, 3, ring(stack("cover_2", "stone", 1), stack("cover_2", "stone", 1), red));
		gives(helper, ItemStack.EMPTY, 3, ring(stone, stone, new ItemStack(RedPowerWires.DYE_BUNDLED_CABLE.get(0))));
		helper.succeed();
	}

	/** It carries its material as a cover does, and is none: nothing joins two, and a saw does not cut one. */
	@GameTest
	public void aJacketedWireIsNoMicroblock(GameTestHelper helper) {
		ItemStack saw = new ItemStack(RedPowerSaws.DIAMOND_HANDSAW);
		for (JacketItem item : List.of(RedPowerWires.JACKETED_WIRE, RedPowerWires.JACKETED_CABLE, RedPowerWires.JACKETED_BLUE_ALLOY_WIRE)) {
			ItemStack jacketed = item.stack("stone", 1);
			gives(helper, ItemStack.EMPTY, 2, jacketed, jacketed);
			gives(helper, ItemStack.EMPTY, 2, jacketed, stack("cover_1", "stone", 1));
			gives(helper, ItemStack.EMPTY, 1, saw, jacketed);
			gives(helper, ItemStack.EMPTY, 2, saw, jacketed);
			gives(helper, ItemStack.EMPTY, 3, ring(jacketed, jacketed, ItemStack.EMPTY));
		}
		gives(helper, stack("cover_2", "stone", 1), 2, stack("cover_1", "stone", 1), stack("cover_1", "stone", 1));
		helper.succeed();
	}

	/** The search has each jacketed item once in every material but glass; the tab itself has none of them. */
	@GameTest
	public void theJacketedWiresAreOnlyInTheSearch(GameTestHelper helper) {
		CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CoreCreativeTab.key(CoreCreativeTab.Tab.REDPOWER_WIRING));
		tab.buildContents(new CreativeModeTab.ItemDisplayParameters(FeatureFlags.VANILLA_SET, false, helper.getLevel().registryAccess()));
		List<String> materials = MicroMaterials.all().stream().map(MicroMaterials.Material::id).filter(id -> !id.equals("glass")).toList();
		helper.assertValueEqual(materials.size(), 58, "the materials of a jacket");
		for (JacketItem item : List.of(RedPowerWires.JACKETED_WIRE, RedPowerWires.JACKETED_CABLE, RedPowerWires.JACKETED_BLUE_ALLOY_WIRE)) {
			List<ItemStack> found = tab.getSearchTabDisplayItems().stream().filter(stack -> stack.is(item)).toList();
			helper.assertValueEqual(found.size(), 58, "the stacks of " + item);
			for (String material : materials) {
				helper.assertTrue(found.stream().anyMatch(stack -> ItemStack.matches(stack, item.stack(material, 1))), item + " is not there in " + material);
			}
			helper.assertTrue(tab.getDisplayItems().stream().noneMatch(stack -> stack.is(item)), item + " is in the tab itself");
		}
		helper.succeed();
	}

	/** The alloy furnace adds up only one material, in any slots, and takes nothing of the others. */
	@GameTest
	public void theFurnaceMeltsOneMaterialOfJacketsAtATime(GameTestHelper helper) {
		for (JacketItem item : List.of(RedPowerWires.JACKETED_WIRE, RedPowerWires.JACKETED_CABLE, RedPowerWires.JACKETED_BLUE_ALLOY_WIRE)) {
			int half = item == RedPowerWires.JACKETED_CABLE ? 4 : 2;
			ItemStack stone = item.stack("stone", half);
			ItemStack planks = item.stack("planks", half);
			AlloyRecipe.Input mixed = new AlloyRecipe.Input(List.of(stone, planks));
			helper.assertTrue(AlloyRecipe.find(helper.getLevel(), mixed).isEmpty(), item + " of two materials melted");
			AlloyRecipe.Input enough = new AlloyRecipe.Input(List.of(stone, planks, ItemStack.EMPTY, planks));
			AlloyRecipe recipe = AlloyRecipe.find(helper.getLevel(), enough).orElseThrow(() -> helper.assertionException(item + " did not melt")).value();
			ItemStack ingot = new ItemStack(item == RedPowerWires.JACKETED_BLUE_ALLOY_WIRE ? RedPowerMaterials.BLUE_ALLOY_INGOT
					: RedPowerMaterials.RED_ALLOY_INGOT, item == RedPowerWires.JACKETED_CABLE ? 5 : 1);
			helper.assertTrue(ItemStack.matches(recipe.assemble(enough), ingot), item + " gave " + recipe.assemble(enough));
			List<ItemStack> left = recipe.consume(enough);
			helper.assertTrue(ItemStack.matches(left.getFirst(), stone), "the stone ones changed: " + left);
			helper.assertTrue(left.subList(1, 4).stream().allMatch(ItemStack::isEmpty), "the planks ones were not taken: " + left);
		}
		helper.succeed();
	}

	/** Placed by its item, it joins its own and neither a wire nor a cable; it takes nothing from a lever and gives nothing on. */
	@GameTest
	public void ribbonJoinsOnlyRibbon(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		BlockPos east = WIRE.east();
		for (BlockPos ribbon : List.of(WIRE, east)) {
			helper.setBlock(ribbon.below(), Blocks.STONE);
			helper.assertTrue(spends(helper, player, stackOf(RedPowerWires.RIBBON_CABLE), ribbon.below(), Direction.UP), "the ribbon cable was refused");
		}
		onStone(helper, WIRE.north(), WireKind.RED_ALLOY, NO_COLOUR);
		onStone(helper, WIRE.west(), WireKind.CABLE, NO_COLOUR);
		helper.assertValueEqual(wireAt(helper, WIRE).renderData().connected(), edge(Direction.DOWN, Direction.EAST), "the first ribbon cable");
		helper.assertValueEqual(wireAt(helper, east).renderData().connected(), edge(Direction.DOWN, Direction.WEST), "the second ribbon cable");
		helper.assertValueEqual(wireAt(helper, WIRE.west()).renderData().connected(), 0, "the bundled cable");
		int support = 1 << WireMask.CENTRES;
		helper.assertValueEqual(wireAt(helper, WIRE.north()).renderData().connected() & ~support, 0, "the red alloy wire");

		BlockPos lamp = WIRE.south();
		helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
		helper.setBlock(east.south().below(), Blocks.STONE);
		helper.setBlock(east.east().below(), Blocks.STONE);
		helper.setBlock(east.east(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.POWERED, true));
		helper.assertValueEqual(wireAt(helper, east).renderData().connected(), edge(Direction.DOWN, Direction.WEST), "beside the lever");
		isLit(helper, lamp, false);
		strengthIs(helper, WIRE.north(), 0, 0);
		strengthIs(helper, east, 0, -1);

		breakAt(helper, player, new Vec3(0.5, 0.05, 0.5));
		droppedIs(helper, RedPowerWires.RIBBON_CABLE, 1);
		helper.assertValueEqual(wireAt(helper, east).renderData().connected(), 0, "the one left alone");
		helper.succeed();
	}

	/** No jacket is made around one, and none goes into its block. */
	@GameTest
	public void ribbonTakesNoJacket(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		ItemStack cover = stack("cover_1", "stone", 1);
		gives(helper, ItemStack.EMPTY, 3, ring(cover, cover, new ItemStack(RedPowerWires.RIBBON_CABLE)));
		WireCore ribbon = onStone(helper, WIRE, WireKind.RIBBON, NO_COLOUR);
		helper.assertFalse(ribbon.canAddJacket(WireKind.RIBBON, "stone"), "a jacket of its own kind was accepted");
		helper.setBlock(WIRE.above(), Blocks.STONE);
		for (JacketItem jacket : List.of(RedPowerWires.JACKETED_WIRE, RedPowerWires.JACKETED_CABLE, RedPowerWires.JACKETED_BLUE_ALLOY_WIRE)) {
			helper.assertFalse(spends(helper, player, jacket.stack("stone", 8), WIRE.above(), Direction.DOWN), jacket + " went into the block of a ribbon cable");
		}
		helper.assertFalse(wireAt(helper, WIRE).jacket(), "it has a jacket");
		helper.succeed();
	}

	/** Seven of one, the last of another and a centre, in rows of three. */
	private static ItemStack[] ring(ItemStack seven, ItemStack last, ItemStack centre) {
		return new ItemStack[] {seven, seven, seven, seven, centre, seven, seven, seven, last};
	}

	/** Checks what the game's crafting table gives for a grid of that width; the empty stack for no recipe. */
	private static void gives(GameTestHelper helper, ItemStack expected, int width, ItemStack... cells) {
		CraftingInput input = CraftingInput.of(width, cells.length / width, List.of(cells));
		ItemStack made = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
		helper.assertTrue(ItemStack.matches(made, expected), List.of(cells) + " give " + made + " instead of " + expected);
	}

	/** The player breaks the part at a point of the wire's block, looked at from its middle. */
	private static void breakAt(GameTestHelper helper, ServerPlayer player, Vec3 at) {
		breakAt(helper, player, at, new Vec3(0.5, 0.5, 0.5));
	}

	private static void breakAt(GameTestHelper helper, ServerPlayer player, Vec3 at, Vec3 eyes) {
		Vec3 corner = Vec3.atLowerCornerOf(WIRE);
		aim(helper, player, corner.add(eyes), corner.add(at));
		player.gameMode.destroyBlock(helper.absolutePos(WIRE));
	}

	private static void droppedIs(GameTestHelper helper, ItemLike item, int count) {
		List<ItemStack> items = dropped(helper);
		helper.assertTrue(items.stream().allMatch(stack -> stack.is(item.asItem())), "other items fell: " + items);
		helper.assertValueEqual(items.stream().mapToInt(ItemStack::getCount).sum(), count, "the items that fell");
	}

	/** The position of the structure moved away along z, on the last block of its chunk along x. */
	private static BlockPos lastOfAChunk(GameTestHelper helper, int away) {
		BlockPos at = helper.absolutePos(WIRE).offset(0, 0, away);
		return new BlockPos(at.getX() | 15, at.getY(), (at.getZ() & ~15) + 8);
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
