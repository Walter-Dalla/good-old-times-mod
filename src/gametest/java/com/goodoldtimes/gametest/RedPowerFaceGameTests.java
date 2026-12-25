package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerFaceKit.isPart;
import static com.goodoldtimes.gametest.RedPowerFaceKit.partAt;
import static com.goodoldtimes.gametest.RedPowerFaceKit.put;
import static com.goodoldtimes.gametest.RedPowerMicroKit.dropped;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;

import java.util.Set;

import com.goodoldtimes.gametest.RedPowerFaceKit.Part;
import com.goodoldtimes.redpower.FacePlace;
import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.logic.FaceFrame;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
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
	}

	/** What holds a part on that face of {@link #POS}. */
	private static BlockPos support(int face) {
		return POS.relative(Direction.from3DDataValue(face));
	}

	private static Part held(GameTestHelper helper, int face, int rotation) {
		helper.setBlock(support(face), Blocks.STONE);
		return put(helper, POS, new Part(face, rotation));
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
}
