package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerFaceKit.isPart;
import static com.goodoldtimes.gametest.RedPowerFaceKit.partAt;
import static com.goodoldtimes.gametest.RedPowerFaceKit.put;
import static com.goodoldtimes.gametest.RedPowerFaceKit.wireAt;
import static com.goodoldtimes.gametest.RedPowerMicroKit.dropped;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import com.goodoldtimes.gametest.RedPowerFaceKit.Part;
import com.goodoldtimes.redpower.FacePlace;
import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerHandTools;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The parts of RedPower that lie on one face of a block: how they are placed, held, broken and moved. */
public class RedPowerFaceGameTests {
	private static final BlockPos POS = new BlockPos(3, 3, 3);
	private static final double PLATE = 2 / 16.0;

	static {
		RedPowerMicroKit.register();
		RedPowerFaceKit.register();
		RedPowerWireKit.register();
		// Its way to unload and load a block; its blocks are registered with it.
		RedPowerHostKit.register();
	}

	/** What holds a part on that face of {@link #POS}. */
	private static BlockPos support(int face) {
		return POS.relative(Direction.from3DDataValue(face));
	}

	private static Part held(GameTestHelper helper, int face, int rotation) {
		helper.setBlock(support(face), Blocks.STONE);
		return put(helper, POS, new Part(face, rotation));
	}

	/** The local side of a part that points there. */
	private static int sideTo(Part part, Direction towards) {
		for (int local = FaceFrame.RIGHT; local <= FaceFrame.FRONT; local <<= 1) {
			if (FaceFrame.worldFace(part.face(), part.rotation(), local) == towards.get3DDataValue()) {
				return local;
			}
		}
		throw new IllegalArgumentException("no side points " + towards);
	}

	private static AABB plate(int face) {
		return switch (face) {
			case 0 -> new AABB(0, 0, 0, 1, PLATE, 1);
			case 1 -> new AABB(0, 1 - PLATE, 0, 1, 1, 1);
			case 2 -> new AABB(0, 0, 0, 1, 1, PLATE);
			case 3 -> new AABB(0, 0, 1 - PLATE, 1, 1, 1);
			case 4 -> new AABB(0, 0, 0, PLATE, 1, 1);
			default -> new AABB(1 - PLATE, 0, 0, 1, 1, 1);
		};
	}

	@GameTest
	public void aFacePartTakesOnlyTheThinOppositeCover(GameTestHelper helper) {
		for (int face = 0; face < 6; face++) {
			held(helper, face, 0);
			MicroHostBlockEntity host = host(helper, POS);
			helper.assertValueEqual(host.aimShape().bounds(), plate(face), "what is aimed at, face " + face);
			helper.assertValueEqual(host.collisionShape().bounds(), plate(face), "what stops, face " + face);
			helper.assertValueEqual(helper.getBlockState(POS).getValue(MicroHostBlock.LIGHT), 9, "light, face " + face);
			helper.assertFalse(MicroHostSwap.place(helper.getLevel(), helper.absolutePos(POS), RedPowerFaceKit.BLOCK, new Part(face ^ 1, 0)),
					"a second part entered the block");

			for (int place = 0; place < 6; place++) {
				for (String shape : Set.of("cover_1", "cover_2", "hollow_1")) {
					if (place != (face ^ 1) || !shape.equals("cover_1")) {
						helper.assertFalse(host.add(place, part(shape, "stone")), shape + " went on " + place + ", part on " + face);
					}
				}
			}
			helper.assertFalse(host.add(14, part("strip_1", "stone")), "a strip went beside the part on " + face);
			helper.assertFalse(host.add(6, part("corner_1", "stone")), "a corner went beside the part on " + face);
			helper.assertFalse(host.add(26, part("column_1", "stone")), "a column went beside the part on " + face);
			helper.assertTrue(host.add(face ^ 1, part("cover_1", "stone")), "the thin cover was refused in front of the part on " + face);
			helper.setBlock(POS, Blocks.AIR);
			helper.setBlock(support(face), Blocks.AIR);
		}
		helper.succeed();
	}

	/** Clicks a side of a block with the part in hand, looking that way. */
	private static boolean click(GameTestHelper helper, ServerPlayer player, BlockPos clicked, Direction side, float yaw, float pitch) {
		player.setYRot(yaw);
		player.setXRot(pitch);
		BlockPos at = helper.absolutePos(clicked);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), side, at, false);
		return FacePlace.place(new UseOnContext(player, InteractionHand.MAIN_HAND, hit), RedPowerFaceKit.BLOCK, Part::new);
	}

	private static ServerPlayer holder(GameTestHelper helper) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 64));
		return player;
	}

	@GameTest
	public void aFacePartNeedsAFullBlockToBePlaced(GameTestHelper helper) {
		ServerPlayer player = holder(helper);
		BlockPos below = POS.below();
		BlockState slab = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
		BlockState piston = Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.NORTH);
		for (BlockState refuses : new BlockState[] {Blocks.GLASS.defaultBlockState(), slab, piston,
				Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.HALF, Half.TOP)}) {
			helper.setBlock(below, refuses);
			helper.assertFalse(click(helper, player, below, Direction.UP, 0, 0), "a part was placed on " + refuses);
			helper.assertTrue(helper.getBlockState(POS).isAir(), "a refused part changed the block, on " + refuses);
		}
		helper.assertValueEqual(player.getMainHandItem().getCount(), 64, "items after the refusals");

		helper.setBlock(below, slab);
		put(helper, POS, new Part(0, 0));
		helper.getLevel().updateNeighborsAt(helper.absolutePos(below), Blocks.STONE_SLAB);
		helper.assertTrue(isPart(helper, POS), "the top of an upside-down slab let a part fall");
		helper.setBlock(POS, Blocks.AIR);

		helper.setBlock(below, Blocks.STONE);
		helper.assertTrue(click(helper, player, below, Direction.UP, 0, 0), "a part was refused on stone");
		helper.assertValueEqual(player.getMainHandItem().getCount(), 63, "items after one was placed");
		helper.assertFalse(click(helper, player, below, Direction.UP, 0, 0), "a second part went in the same place");
		helper.setBlock(POS, Blocks.AIR);

		helper.setBlock(below, Blocks.AIR);
		RedPowerMicroKit.put(helper, below, 1, part("cover_1", "stone"));
		helper.assertTrue(click(helper, player, below, Direction.UP, 0, 0), "a part was refused on an opaque cover");
		helper.setBlock(POS, Blocks.AIR);
		helper.setBlock(below, Blocks.AIR);
		RedPowerMicroKit.put(helper, below, 1, part("cover_1", "glass"));
		helper.assertFalse(click(helper, player, below, Direction.UP, 0, 0), "a part was placed on a cover of glass");
		helper.succeed();
	}

	/** Places a part looking that way, and says where its front points. */
	private static void turns(GameTestHelper helper, ServerPlayer player, Direction liesOn, float yaw, float pitch, Direction front) {
		BlockPos clicked = POS.relative(liesOn);
		helper.setBlock(clicked, Blocks.STONE);
		String scene = "on " + liesOn + ", yaw " + yaw + ", pitch " + pitch;
		helper.assertTrue(click(helper, player, clicked, liesOn.getOpposite(), yaw, pitch), "refused " + scene);
		Part part = partAt(helper, POS);
		helper.assertValueEqual(part.face(), liesOn.get3DDataValue(), "face " + scene);
		helper.assertValueEqual(Direction.from3DDataValue(FaceFrame.worldFace(part.face(), part.rotation(), FaceFrame.FRONT)), front, "front " + scene);
		helper.setBlock(POS, Blocks.AIR);
		helper.setBlock(clicked, Blocks.AIR);
	}

	@GameTest
	public void aFacePartTurnsToThePlayer(GameTestHelper helper) {
		ServerPlayer player = holder(helper);
		turns(helper, player, Direction.DOWN, 0, 80, Direction.SOUTH);
		turns(helper, player, Direction.DOWN, 90, 80, Direction.WEST);
		turns(helper, player, Direction.DOWN, 180, 80, Direction.NORTH);
		turns(helper, player, Direction.DOWN, -90, 80, Direction.EAST);
		turns(helper, player, Direction.UP, 0, -80, Direction.SOUTH);
		turns(helper, player, Direction.UP, -90, -80, Direction.EAST);
		for (Direction wall : Direction.Plane.HORIZONTAL) {
			turns(helper, player, wall, wall.toYRot(), 44, Direction.UP);
			turns(helper, player, wall, wall.toYRot(), 46, Direction.DOWN);
			Direction along = wall.getClockWise();
			turns(helper, player, wall, along.toYRot(), 80, along);
		}
		helper.succeed();
	}

	@GameTest
	public void aFacePartFallsWithItsSupport(GameTestHelper helper) {
		for (int face = 0; face < 6; face++) {
			held(helper, face, 0);
			helper.assertTrue(host(helper, POS).add(face ^ 1, part("cover_1", "stone")), "the cover of the scene was refused");
			helper.setBlock(support(face), Blocks.AIR);
			helper.assertTrue(isHost(helper, POS), "the part stayed in the air, or its cover left, on " + face);
			helper.assertValueEqual(host(helper, POS).parts().keySet(), Set.of(face ^ 1), "covers left, on " + face);
			helper.assertValueEqual(dropped(helper).stream().mapToInt(ItemStack::getCount).sum(), face + 1, "items on the ground");
			helper.setBlock(POS, Blocks.AIR);
		}
		helper.assertTrue(dropped(helper).stream().allMatch(stack -> stack.is(Items.STICK)), "something else than the part fell");
		helper.succeed();
	}

	/** A part on the floor of {@link #POS} whose front points east. */
	private static Part eastward(GameTestHelper helper) {
		Part part = held(helper, 0, 0);
		helper.assertValueEqual(FaceFrame.worldFace(0, 0, FaceFrame.FRONT), Direction.EAST.get3DDataValue(), "front of rotation 0");
		return part;
	}

	private static void leverOn(GameTestHelper helper, BlockPos block) {
		helper.setBlock(block, Blocks.STONE);
		helper.setBlock(block.above(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		helper.pullLever(block.above());
	}

	@GameTest
	public void aFacePartReadsALeverAndAPoweredBlock(GameTestHelper helper) {
		Part part = eastward(helper);
		helper.assertValueEqual(part.read(), 0, "read with nothing around");
		leverOn(helper, POS.west().below());
		helper.assertValueEqual(part.read(), FaceFrame.BACK, "read beside a lever that is on");
		helper.assertValueEqual(part.readNow(FaceFrame.ALL, 1), 0, "a colour read from a lever");
		helper.assertValueEqual(part.readNow(FaceFrame.FRONT | FaceFrame.LEFT, 0), 0, "sides nobody asked for");
		helper.pullLever(POS.west());
		helper.assertValueEqual(part.read(), 0, "read beside a lever that is off");
		helper.setBlock(POS.west(), Blocks.AIR);

		leverOn(helper, POS.north());
		helper.assertValueEqual(part.read(), FaceFrame.LEFT, "read beside a block under a lever");
		helper.pullLever(POS.north().above());
		helper.assertValueEqual(part.read(), 0, "read beside the block when the lever is off");
		helper.setBlock(POS.north(), Blocks.REDSTONE_BLOCK);
		helper.assertValueEqual(part.read(), FaceFrame.LEFT, "read beside a block of redstone");
		helper.succeed();
	}

	@GameTest
	public void aFacePartPowersTheBlockAheadStrongly(GameTestHelper helper) {
		BlockPos ahead = POS.east();
		BlockPos lamp = ahead.east();
		helper.setBlock(ahead, Blocks.STONE);
		helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
		Part part = eastward(helper);
		helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, false);
		part.light(FaceFrame.FRONT);
		BlockPos at = helper.absolutePos(POS);
		for (Direction side : Direction.values()) {
			// The game asks with the way from who asks to the part.
			int expected = side == Direction.EAST ? 15 : 0;
			helper.assertValueEqual(helper.getLevel().getSignal(at, side.getOpposite()), expected, "weak power to " + side);
			helper.assertValueEqual(helper.getLevel().getDirectSignal(at, side.getOpposite()), expected, "strong power to " + side);
		}
		helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true);
		part.light(0);
		helper.assertValueEqual(helper.getLevel().getDirectSignal(at, Direction.WEST), 0, "strong power of a dark part");
		helper.succeed();
	}

	/** Dust running north to south, lit at its south end, with the middle beside the east side of {@link #POS}. */
	private static BlockPos dustToTheEast(GameTestHelper helper) {
		for (int z = 2; z <= 4; z++) {
			helper.setBlock(new BlockPos(4, 2, z), Blocks.STONE);
			helper.setBlock(new BlockPos(4, 3, z), Blocks.REDSTONE_WIRE);
		}
		helper.setBlock(new BlockPos(4, 3, 5), Blocks.REDSTONE_BLOCK);
		return POS.east();
	}

	private static boolean pointsWest(GameTestHelper helper, BlockPos dust) {
		return helper.getBlockState(dust).getValue(RedstoneWireBlock.WEST).isConnected();
	}

	@GameTest
	public void dustBesideAPartPowersItWithoutPointing(GameTestHelper helper) {
		BlockPos dust = dustToTheEast(helper);
		Part onTheWall = held(helper, Direction.NORTH.get3DDataValue(), 0);
		helper.assertFalse(pointsWest(helper, dust), "the dust turned to a part on a wall");
		helper.assertValueEqual(helper.getLevel().getSignal(helper.absolutePos(dust), Direction.EAST), 0, "what the dust itself gives");
		helper.assertValueEqual(onTheWall.readNow(FaceFrame.ALL, 0), sideTo(onTheWall, Direction.EAST), "read beside the dust");

		helper.setBlock(POS, Blocks.AIR);
		Part onTheFloor = eastward(helper);
		helper.assertTrue(pointsWest(helper, dust), "the dust did not turn to a part on the floor");
		helper.assertValueEqual(onTheFloor.readNow(FaceFrame.ALL, 0), FaceFrame.FRONT, "read on the floor beside the dust");
		helper.setBlock(POS, Blocks.AIR);
		put(helper, POS, new Part(0, 0).close(FaceFrame.FRONT));
		helper.assertFalse(pointsWest(helper, dust), "the dust turned to a side that nothing joins");
		helper.succeed();
	}

	@GameTest
	public void dustTurnsAwayFromASideThatCloses(GameTestHelper helper) {
		BlockPos dust = dustToTheEast(helper);
		helper.setBlock(support(0), Blocks.STONE);
		Part part = put(helper, POS, new Part(0, 0).close(FaceFrame.LEFT));
		helper.assertTrue(pointsWest(helper, dust), "the dust did not turn to the open front");
		host(helper, POS).rotate(0, false, 1);
		helper.assertValueEqual(sideTo(part, Direction.EAST), FaceFrame.LEFT, "side to the east after the turn");
		helper.assertFalse(pointsWest(helper, dust), "the dust still points at the closed side after the turn");
		part.closeNow(0);
		helper.assertTrue(pointsWest(helper, dust), "the dust did not turn to a side that opened");
		part.closeNow(FaceFrame.LEFT);
		helper.assertFalse(pointsWest(helper, dust), "the dust still points at a side that closed");
		helper.succeed();
	}

	@GameTest
	public void aFloorPartIgnoresALitPartOnTheWallBesideIt(GameTestHelper helper) {
		Part reads = eastward(helper);
		BlockPos beside = POS.east();
		for (Direction wall : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.UP}) {
			helper.setBlock(beside.relative(wall), Blocks.STONE);
			Part lit = put(helper, beside, new Part(wall.get3DDataValue(), 0));
			lit.light(FaceFrame.ALL);
			helper.assertValueEqual(helper.getLevel().getSignal(helper.absolutePos(beside), Direction.EAST), 15, "what the game says of the part on " + wall);
			helper.assertValueEqual(reads.read(), 0, "read beside a lit part on " + wall);
			helper.setBlock(beside, Blocks.AIR);
		}
		helper.setBlock(beside.below(), Blocks.STONE);
		Part lit = put(helper, beside, new Part(0, 0));
		int before = reads.told();
		lit.light(FaceFrame.BACK);
		helper.assertTrue(reads.told() > before, "the part was not told of the one beside it");
		helper.assertValueEqual(reads.read(), FaceFrame.FRONT, "read beside a lit part on the same floor");
		helper.assertValueEqual(lit.read(), 0, "read by the lit part");
		helper.succeed();
	}

	@GameTest
	public void aPartDoesNotReadItsOwnOutputBackThroughStone(GameTestHelper helper) {
		helper.setBlock(POS.east(), Blocks.STONE);
		Part part = eastward(helper);
		part.light(FaceFrame.FRONT);
		helper.assertValueEqual(part.read(), 0, "read from the stone that only the part lights");
		leverOn(helper, POS.east());
		helper.assertValueEqual(part.read(), FaceFrame.FRONT, "read from the stone when a lever lights it too");
		helper.succeed();
	}

	/** The engine asks the game in the middle of a flood what comes through the block a wire lies on. */
	@GameTest
	public void aPlainPartStillPowersABlockWhileTheEngineSearches(GameTestHelper helper) {
		BlockPos stone = POS.east();
		helper.setBlock(stone, Blocks.STONE);
		Part part = eastward(helper);
		RedPowerFaceKit.WireOnABlock wire = new RedPowerFaceKit.WireOnABlock(helper, stone, Direction.WEST);
		helper.assertValueEqual(wire.measure(), 0, "the wire on the stone of a dark part");
		part.light(FaceFrame.FRONT);
		helper.assertValueEqual(wire.measure(), 255, "the wire on the stone that the part powers");
		helper.assertTrue(wire.askedInTheFlood(), "the game was not asked during the flood");
		part.light(0);
		helper.assertValueEqual(wire.measure(), 0, "the wire when the part goes dark");
		helper.succeed();
	}

	private static void turnAt(GameTestHelper helper, ServerPlayer player, Direction side, double height) {
		RedPowerMicroKit.click(helper, player, POS, side, new Vec3(0.5, height, 0.5));
	}

	@GameTest
	public void theScrewdriverTurnsAFacePart(GameTestHelper helper) {
		Part part = eastward(helper);
		part.light(FaceFrame.FRONT);
		helper.assertTrue(host(helper, POS).add(1, part("cover_1", "stone")), "the cover of the scene was refused");
		helper.setBlock(POS.south().below(), Blocks.STONE);
		Part toTheSouth = put(helper, POS.south(), new Part(0, 0));
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RedPowerHandTools.SCREWDRIVER));

		turnAt(helper, player, Direction.UP, 1);
		helper.assertValueEqual(part.rotation(), 0, "rotation after a click on the cover");
		player.setShiftKeyDown(true);
		turnAt(helper, player, Direction.UP, PLATE);
		helper.assertValueEqual(part.rotation(), 0, "rotation after a click of a player who sneaks");
		player.setShiftKeyDown(false);
		helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 0, "wear after the clicks that turn nothing");
		helper.assertValueEqual(toTheSouth.read(), 0, "read to the south before the turn");

		turnAt(helper, player, Direction.UP, PLATE);
		helper.assertValueEqual(part.rotation(), 1, "rotation after a click");
		helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "wear after a turn");
		BlockPos at = helper.absolutePos(POS);
		helper.assertValueEqual(helper.getLevel().getSignal(at, Direction.NORTH), 15, "power to the south after the turn");
		helper.assertValueEqual(helper.getLevel().getSignal(at, Direction.WEST), 0, "power to the east after the turn");
		helper.assertValueEqual(toTheSouth.read(), sideTo(toTheSouth, Direction.NORTH), "read to the south after the turn");
		for (int rotation : new int[] {2, 3, 0}) {
			turnAt(helper, player, Direction.UP, PLATE);
			helper.assertValueEqual(part.rotation(), rotation, "the next rotation");
		}
		helper.assertValueEqual(toTheSouth.read(), 0, "read to the south after the whole turn");
		helper.succeed();
	}

	@GameTest
	public void aFacePartKeepsFaceAndRotationThroughSaveAndLoad(GameTestHelper helper) {
		for (int face = 0; face < 6; face++) {
			int rotation = (face + 1) % 4;
			held(helper, face, rotation).light(FaceFrame.LEFT);
			Object drawn = partAt(helper, POS).renderData();
			RedPowerHostKit.unloadAndLoad(helper, POS);
			Part back = partAt(helper, POS);
			helper.assertValueEqual(back.face(), face, "face after the load");
			helper.assertValueEqual(back.rotation(), rotation, "rotation after the load");
			helper.assertValueEqual(back.renderData(), drawn, "what is drawn after the load");
			helper.assertValueEqual(host(helper, POS).aimShape().bounds(), plate(face), "what is aimed at after the load");
			helper.assertValueEqual(helper.getLevel().getSignal(helper.absolutePos(POS),
					Direction.from3DDataValue(FaceFrame.worldFace(face, rotation, FaceFrame.LEFT)).getOpposite()), 15, "power after the load");
			helper.setBlock(POS, Blocks.AIR);
			helper.setBlock(support(face), Blocks.AIR);
		}
		helper.succeed();
	}

	@GameTest
	public void aPartFeedsAWireOnChannelZeroAlone(GameTestHelper helper) {
		RedPowerFaceKit.Wire redAlloy = wireAt(helper, POS.east(), WireKind.RED_ALLOY);
		Part part = eastward(helper);
		part.light(FaceFrame.FRONT);
		helper.assertValueEqual(redAlloy.strength(0, 0), 255, "the wire beside the lit front");
		part.light(FaceFrame.BACK);
		helper.assertValueEqual(redAlloy.strength(0, 0), 0, "the wire beside a dark front");
		helper.setBlock(POS, Blocks.AIR);

		RedPowerFaceKit.Wire cable = wireAt(helper, POS.east(), WireKind.CABLE);
		Part onTheCable = put(helper, POS, new Part(0, 0).joins(WireClass.CABLE));
		onTheCable.light(FaceFrame.FRONT);
		helper.assertTrue(onTheCable.joined() != 0, "the part is not joined to the cable");
		for (int channel = 1; channel <= 16; channel++) {
			helper.assertValueEqual(cable.strength(0, channel), 0, "the cable beside the lit front, channel " + channel);
		}
		helper.succeed();
	}

	@GameTest
	public void aClosedSideReadsNothingFromAWire(GameTestHelper helper) {
		RedPowerFaceKit.Wire wire = wireAt(helper, POS.east(), WireKind.RED_ALLOY);
		Part open = eastward(helper);
		wire.strength(0, 0, 200);
		helper.assertValueEqual(open.readNow(FaceFrame.ALL, 0), FaceFrame.FRONT, "read from the wire by the open front");
		helper.setBlock(POS, Blocks.AIR);
		Part closed = put(helper, POS, new Part(0, 0).close(FaceFrame.FRONT));
		wire.strength(0, 0, 200);
		helper.assertValueEqual(closed.readNow(FaceFrame.ALL, 0), 0, "read from the wire by the closed front");
		helper.succeed();
	}

	/** What lies beyond a chunk border is read again when that chunk arrives, and when the part itself comes from disk. */
	@GameTest(maxTicks = WirelessEtherGameTests.CHUNK_TICKS)
	public void aPartAtAChunkBorderReadsWhatArrives(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = helper.absolutePos(POS).offset(0, 0, 70_000);
		BlockPos border = new BlockPos(far.getX() | 15, far.getY(), (far.getZ() & ~15) + 8);
		BlockPos lever = border.east();
		level.setBlockAndUpdate(border.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(lever.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.POWERED, true));
		Part part = new Part(0, 0);
		helper.assertTrue(MicroHostSwap.place(level, border, RedPowerFaceKit.BLOCK, part), "the part of the scene was refused");
		int east = sideTo(part, Direction.EAST);
		part.neighbourChanged();
		helper.assertValueEqual(part.read(), east, "the lever beside the part");
		ServerChunkCache chunks = level.getChunkSource();
		chunks.addTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(border), 0);
		helper.runBeforeTestEnd(() -> chunks.removeTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(border), 0));
		AtomicInteger told = new AtomicInteger();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(chunks.getChunkNow(lever.getX() >> 4, lever.getZ() >> 4) == null, "the chunk of the lever is still loaded"))
				.thenExecute(() -> {
					part.neighbourChanged();
					helper.assertValueEqual(part.read(), east, "the part told while the lever is away");
					level.getChunk(lever);
				})
				.thenExecuteAfter(1, () -> {
					helper.assertValueEqual(part.read(), east, "the part once the lever came back");
					told.set(part.told());
					part.loaded();
					helper.assertValueEqual(part.told(), told.get(), "the reads while its chunk may still be loading");
				})
				.thenExecuteAfter(1, () -> helper.assertTrue(part.told() > told.get(), "a part that came from disk read nothing"))
				.thenSucceed();
	}
}
