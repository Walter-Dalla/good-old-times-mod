package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.put;

import java.util.Arrays;
import java.util.List;

import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Explosives;
import com.goodoldtimes.ic2.Ic2Foam;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.portalgun.PortalGunFixtures;
import com.goodoldtimes.redpower.WireSupport;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** The RedPower wires in the world: what holds one, how it is placed and what it joins. */
public class RedPowerWireGameTests {
	private static final BlockPos WIRE = new BlockPos(3, 3, 3);
	/** Farther than any chunk the tests load. */
	private static final int FAR = 100_000;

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

	private static boolean holds(GameTestHelper helper, Direction face) {
		return WireSupport.holds(helper.getLevel(), helper.absolutePos(WIRE), face);
	}
}
