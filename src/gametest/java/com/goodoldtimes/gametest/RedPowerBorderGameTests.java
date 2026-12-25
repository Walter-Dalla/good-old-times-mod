package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerWireKit.NO_COLOUR;
import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;

import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerLogic;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.WirelessParts;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;

/** What wires, gates and wireless parts read of the game's blocks beside a chunk that is not there: never that chunk. */
public class RedPowerBorderGameTests {
	private static final int FAR = 120_000;
	private static final int TICKS = WirelessEtherGameTests.CHUNK_TICKS * 4;
	private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	/** Long enough for a gate to answer. */
	private static final int ANSWER = 12;

	static {
		RedPowerMicroKit.register();
		RedPowerWireKit.register();
		RedPowerHostKit.register();
		WirelessTestKit.register();
	}

	static boolean gone(ServerLevel level, BlockPos at) {
		ChunkPos chunk = ChunkPos.containing(at);
		return level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null;
	}

	/** Holds the chunks up to a distance, that of the position read at once; or lets them go. */
	static void hold(ServerLevel level, BlockPos at, int radius, boolean held) {
		ServerChunkCache chunks = level.getChunkSource();
		if (held) {
			chunks.addTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(at), radius);
			level.getChunk(at);
		} else {
			chunks.removeTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(at), radius);
		}
	}

	/** Places a block and tells what is within two steps, but nothing in a chunk that is not there. */
	static void set(ServerLevel level, BlockPos at, Block block) {
		level.setBlock(at, block.defaultBlockState(), QUIETLY);
		BlockPos.withinManhattan(at, 2).forEach(near -> {
			BlockPos pos = near.immutable();
			if (!pos.equals(at) && !gone(level, pos)) {
				level.neighborChanged(pos, block, null);
			}
		});
	}

	static MicroHostBlockEntity host(ServerLevel level, BlockPos at) {
		return (MicroHostBlockEntity) level.getBlockEntity(at);
	}

	static GateCore gateAt(ServerLevel level, BlockPos at) {
		return (GateCore) host(level, at).core();
	}

	static int strength(ServerLevel level, BlockPos at) {
		return ((WireCore) host(level, at).core()).strength(0, 0);
	}

	private static int rotation(int local, Direction towards) {
		int rotation = 0;
		while (FaceFrame.worldFace(0, rotation, local) != towards.get3DDataValue()) {
			rotation++;
		}
		return rotation;
	}

	/** A gate on stone, one local side of it towards the west. */
	static GateCore gate(ServerLevel level, BlockPos at, GateKind kind, int local) {
		level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), QUIETLY);
		GateCore gate = GateCore.of(kind, 0, rotation(local, Direction.WEST));
		if (!MicroHostSwap.place(level, at, RedPowerLogic.GATE_BLOCK, gate)) {
			throw new IllegalStateException("refused " + kind);
		}
		return gate;
	}

	/** A wireless part on stone, its back to the west. */
	static void part(ServerLevel level, BlockPos at, Block block, int type, int frequency) {
		level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), QUIETLY);
		if (!MicroHostSwap.place(level, at, (MicroHostBlock) block, new WirelessPartCore(type, 0, rotation(FaceFrame.BACK, Direction.WEST)))) {
			throw new IllegalStateException("refused the wireless part");
		}
		if (type != PartRule.JAMMER) {
			((FrequencyPayloads.Tunable) level.getBlockEntity(at)).tune(frequency);
		}
	}

	static boolean isOn(ServerLevel level, BlockPos at) {
		return ((WirelessPartCore.View) host(level, at).core().renderData()).on();
	}

	/** The last column of a chunk to the east. */
	private static BlockPos border(GameTestHelper helper, int away) {
		BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(0, 3, away);
		return new BlockPos(base.getX() | 15, base.getY(), (base.getZ() & ~15) + 6);
	}

	/**
	 * Lit dust on the first column of a chunk, between its source and what reads it, all in that chunk; and beside it a
	 * stone that dust points at. The chunk beyond leaves: the dust would look into it to say where it gives its signal.
	 */
	private static void dustAtTheEdge(GameTestHelper helper, int away, boolean walks) {
		ServerLevel level = helper.getLevel();
		BlockPos last = border(helper, away);
		BlockPos dust = last.east();
		int radius = walks ? 3 : 0;
		BlockPos stand = walks ? dust.east(32) : dust;
		BlockPos next = walks ? dust.east(48) : last;
		hold(level, stand, radius, true);
		if (!walks) {
			hold(level, last, 0, true);
		}
		int frequency = walks ? 3882 : 3881;
		BlockPos gate = dust.east();
		BlockPos transmitter = gate.south(4);
		BlockPos wire = gate.south(8);
		for (int row = 0; row <= 8; row += 4) {
			BlockPos at = dust.south(row);
			level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(at, Blocks.REDSTONE_WIRE.defaultBlockState(), Block.UPDATE_ALL);
		}
		gate(level, gate, GateKind.REPEATER, FaceFrame.BACK);
		part(level, transmitter, WirelessParts.TRANSMITTER, PartRule.TRANSMITTER, frequency);
		onStone(level, wire, WireKind.RED_ALLOY, NO_COLOUR);
		for (int row = 0; row <= 8; row += 4) {
			level.setBlockAndUpdate(dust.south(row).north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		}
		helper.runBeforeTestEnd(() -> hold(level, walks ? next : stand, radius, false));
		Runnable lit = () -> {
			helper.assertValueEqual(level.getBlockState(dust).getValue(RedstoneWireBlock.POWER), 15, "the dust");
			helper.assertValueEqual(gateAt(level, gate).state().outputs(), FaceFrame.FRONT, "the lit sides of the repeater");
			helper.assertTrue(isOn(level, transmitter), "the transmitter went off");
			helper.assertValueEqual(strength(level, wire), 14, "the wire");
		};
		helper.startSequence().thenExecuteFor(ANSWER, () -> gateAt(level, gate).tick()).thenExecute(() -> {
			lit.run();
			if (walks) {
				hold(level, next, radius, true);
				hold(level, stand, radius, false);
			} else {
				hold(level, last, 0, false);
			}
		}).thenWaitUntil(() -> helper.assertTrue(gone(level, last), "the chunk beyond is still loaded")).thenExecuteFor(ANSWER, () -> {
			gateAt(level, gate).tick();
			// Told, they ask the dust again.
			for (BlockPos at : new BlockPos[] {gate, transmitter, wire}) {
				level.neighborChanged(at, Blocks.STONE, null);
			}
			lit.run();
			helper.assertTrue(gone(level, last), "the chunk beyond was loaded");
		}).thenSucceed();
	}

	@GameTest(maxTicks = TICKS)
	public void litDustAtTheEdgeIsAskedNothingWhenTheChunkBeyondLeaves(GameTestHelper helper) {
		dustAtTheEdge(helper, FAR, false);
	}

	@GameTest(maxTicks = TICKS)
	public void litDustAtTheEdgeIsAskedNothingWhenThePlayerWalksAway(GameTestHelper helper) {
		dustAtTheEdge(helper, FAR + 500, true);
	}
}
