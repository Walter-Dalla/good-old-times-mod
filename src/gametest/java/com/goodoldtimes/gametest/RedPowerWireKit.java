package com.goodoldtimes.gametest;

import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerWiring;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** What the gametests of the wires share: placing one with no item, and reading it. Beside {@link RedPowerMicroKit}. */
final class RedPowerWireKit {
	static final int NO_COLOUR = -1;
	static final String NO_JACKET = "";

	private RedPowerWireKit() {
	}

	static int mask(Direction... faces) {
		int mask = 0;
		for (Direction face : faces) {
			mask |= 1 << face.get3DDataValue();
		}
		return mask;
	}

	/** The place of a wire lying on a face that leaves in a direction, as a mask. */
	static int edge(Direction face, Direction towards) {
		return 1 << WireMask.edge(face.get3DDataValue(), towards.get3DDataValue());
	}

	/** Places a wire as its item will; what holds it is the test's to put first. */
	static WireCore wire(GameTestHelper helper, BlockPos pos, WireKind kind, int colour, Direction... faces) {
		return place(helper, pos, new WireCore(kind, colour, mask(faces), NO_JACKET));
	}

	static WireCore place(GameTestHelper helper, BlockPos pos, WireCore core) {
		helper.assertTrue(place(helper.getLevel(), helper.absolutePos(pos), core), "the wire was refused at " + pos);
		return core;
	}

	/** At a position of the level, for a scene larger than the structure. */
	static boolean place(ServerLevel level, BlockPos at, WireCore core) {
		return MicroHostSwap.place(level, at, RedPowerWiring.WIRE_BLOCK, core);
	}

	/** A block of stone with a wire on top of it. */
	static WireCore onStone(GameTestHelper helper, BlockPos pos, WireKind kind, int colour) {
		helper.setBlock(pos.below(), Blocks.STONE);
		return wire(helper, pos, kind, colour, Direction.DOWN);
	}

	static WireCore onStone(ServerLevel level, BlockPos at, WireKind kind, int colour) {
		level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
		WireCore core = new WireCore(kind, colour, mask(Direction.DOWN), NO_JACKET);
		if (!place(level, at, core)) {
			throw new IllegalStateException("the wire was refused at " + at);
		}
		return core;
	}

	static boolean isWire(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).is(RedPowerWiring.WIRE_BLOCK);
	}

	/** The wire that is at a place now, which is another after a reload. */
	static WireCore wireAt(GameTestHelper helper, BlockPos pos) {
		return (WireCore) helper.getBlockEntity(pos, MicroHostBlockEntity.class).core();
	}

	static void strengthIs(GameTestHelper helper, BlockPos pos, int channel, int expected) {
		helper.assertValueEqual(wireAt(helper, pos).strength(0, channel), expected, "the strength of channel " + channel + " at " + pos);
	}
}
