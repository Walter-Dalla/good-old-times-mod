package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerWireKit.NO_COLOUR;
import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerLogic;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateState;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.JamServer;
import com.goodoldtimes.wirelessredstone.WirelessNode;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.WirelessParts;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;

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

	/** Blocks of the game that ask what gives them signal when told, beside lit dust at the edge or behind a stone it lights. */
	@GameTest(maxTicks = TICKS)
	public void aBlockToldBesideDustAtTheEdgeLoadsNoChunk(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos last = border(helper, FAR + 1000);
		BlockPos corner = last.east().north(6);
		hold(level, corner, 0, true);
		hold(level, last, 0, true);
		helper.runBeforeTestEnd(() -> hold(level, corner, 0, false));
		List<BlockPos> wires = new ArrayList<>();
		Block[] blocks = {Blocks.PISTON, Blocks.REDSTONE_LAMP, Blocks.DISPENSER, Blocks.HOPPER};
		for (int n = 0; n < blocks.length * 2; n++) {
			// Four at the height of the dust, and four behind a stone, higher up.
			BlockPos dust = corner.south(n % 4 * 4 + 1).above(n / 4 * 8);
			boolean behind = n >= 4;
			level.setBlock(dust.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(dust, Blocks.REDSTONE_WIRE.defaultBlockState(), Block.UPDATE_ALL);
			BlockPos told = dust.east(behind ? 2 : 1);
			if (behind) {
				level.setBlock(dust.east(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
			}
			level.setBlock(told, blocks[n % 4].defaultBlockState(), Block.UPDATE_ALL);
			onStone(level, told.east(2), WireKind.RED_ALLOY, NO_COLOUR);
			level.setBlockAndUpdate(dust.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
			wires.add(told.east(2));
		}
		helper.startSequence().thenExecute(() -> hold(level, last, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(gone(level, last), "the chunk beyond is still loaded")).thenExecute(() -> {
					for (BlockPos wire : wires) {
						for (Block source : new Block[] {Blocks.REDSTONE_BLOCK, Blocks.AIR}) {
							level.setBlock(wire.east(), source.defaultBlockState(), QUIETLY);
							level.neighborChanged(wire, source, null);
							helper.assertValueEqual(strength(level, wire) > 0, source != Blocks.AIR, "the wire is lit");
							helper.assertTrue(gone(level, last), "the chunk beyond was loaded, wire " + wires.indexOf(wire));
						}
					}
				}).thenSucceed();
	}

	private static void line(ServerLevel level, BlockPos first) {
		for (int x = 0; x < 4; x++) {
			onStone(level, first.east(x), WireKind.RED_ALLOY, NO_COLOUR);
		}
	}

	private static void tell(ServerLevel level, BlockPos at) {
		level.neighborChanged(at, Blocks.STONE, null);
	}

	private static BlockPos corner(GameTestHelper helper, int away) {
		BlockPos at = border(helper, away);
		return new BlockPos(at.getX(), at.getY(), at.getZ() | 15);
	}

	/**
	 * The source, in the west chunk, goes while the line in the east one is away; that comes back twice without the west
	 * one, and then with it. The chunks to the south never come.
	 */
	private static void sourceGoneMeanwhile(GameTestHelper helper, BlockPos last, boolean fullAtTheBorder) {
		ServerLevel level = helper.getLevel();
		BlockPos first = last.east();
		BlockPos south = first.south(16);
		BlockPos counter = first.east(4);
		BlockPos source = fullAtTheBorder ? last : last.west();
		for (BlockPos at : new BlockPos[] {last, first, last.south(16), south}) {
			hold(level, at, 0, true);
		}
		line(level, first);
		if (!fullAtTheBorder) {
			onStone(level, last, WireKind.RED_ALLOY, NO_COLOUR);
		}
		gate(level, counter, GateKind.COUNTER, FaceFrame.RIGHT);
		set(level, source, Blocks.REDSTONE_BLOCK);
		int lit = fullAtTheBorder ? 255 : 254;
		BlockEntity[] old = {null};
		List<Integer> seen = new ArrayList<>();
		Runnable leave = () -> {
			old[0] = level.getBlockEntity(first);
			hold(level, first, 0, false);
		};
		Runnable left = () -> helper.assertTrue(gone(level, first) && old[0].isRemoved(), "the line is still loaded");
		GameTestSequence sequence = helper.startSequence().thenIdle(3).thenExecute(() -> {
			helper.assertValueEqual(strength(level, first), lit, "the line at the start");
			hold(level, last.south(16), 0, false);
			hold(level, south, 0, false);
			leave.run();
		}).thenWaitUntil(() -> helper.assertTrue(gone(level, first), "the line is still there")).thenExecute(() -> {
			set(level, source, Blocks.AIR);
			hold(level, last, 0, false);
		}).thenWaitUntil(() -> helper.assertTrue(gone(level, last) && gone(level, south), "the chunks around are still loaded"));
		sequence.thenWaitUntil(left);
		for (int visit = 0; visit < 2; visit++) {
			sequence.thenExecute(() -> hold(level, first, 0, true)).thenIdle(3).thenExecute(() -> {
				boolean alone = gone(level, last) && gone(level, south);
				seen.add(alone ? strength(level, first) : -1);
				leave.run();
			}).thenWaitUntil(left);
		}
		sequence.thenExecute(() -> hold(level, first, 0, true)).thenIdle(3).thenExecute(() -> hold(level, last, 0, true)).thenExecuteFor(ANSWER, () -> gateAt(level, counter).tick()).thenExecute(() -> {
			helper.assertValueEqual(seen, List.of(lit, lit), "the line at each visit, the chunks around away");
			helper.assertTrue(gone(level, south), "the south was loaded");
			for (int x = 0; x < 4; x++) {
				helper.assertValueEqual(strength(level, first.east(x)), 0, "the line with no source, " + x);
			}
			helper.assertValueEqual(gateAt(level, counter).state().inputs(), 0, "what the counter reads");
			hold(level, last, 0, false);
			hold(level, first, 0, false);
		}).thenSucceed();
	}

	@GameTest(maxTicks = TICKS)
	public void aLineWhoseSourceWentGoesDarkOnceItsChunkIsThere(GameTestHelper helper) {
		sourceGoneMeanwhile(helper, border(helper, FAR + 4000), false);
	}

	/** Its floor touches the chunk to the south, which gave it nothing. */
	@GameTest(maxTicks = TICKS)
	public void aLineAlongAMissingChunkGoesDarkOnceTheChunkOfItsSourceIsThere(GameTestHelper helper) {
		sourceGoneMeanwhile(helper, corner(helper, FAR + 1500), false);
	}

	@GameTest(maxTicks = TICKS)
	public void aWireBesideItsSourceAlongAMissingChunkGoesDarkOnceTheChunkOfTheSourceIsThere(GameTestHelper helper) {
		sourceGoneMeanwhile(helper, corner(helper, FAR + 2000), true);
	}

	/** Wires that are broken and placed again, or covered on the joint, while what feeds them is away. */
	@GameTest(maxTicks = TICKS)
	public void aWireTouchedWhileItsSourceIsAwayKeepsNothing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos broken = border(helper, FAR + 2500);
		BlockPos covered = broken.south(4);
		hold(level, broken, 0, true);
		hold(level, broken.east(), 0, true);
		helper.runBeforeTestEnd(() -> {
			hold(level, broken, 0, false);
			hold(level, broken.east(), 0, false);
		});
		for (BlockPos last : new BlockPos[] {broken, covered}) {
			line(level, last);
			set(level, last.west(), Blocks.REDSTONE_BLOCK);
		}
		helper.startSequence().thenIdle(3).thenExecute(() -> hold(level, broken, 0, false))
				.thenWaitUntil(() -> helper.assertTrue(gone(level, broken), "the west is still loaded"))
				.thenIdle(2)
				.thenExecute(() -> {
					helper.assertValueEqual(strength(level, broken.east(2)), 253, "a line whose source is away");
					helper.assertValueEqual(strength(level, covered.east()), 254, "the other one");
					level.setBlock(broken.east(), Blocks.AIR.defaultBlockState(), QUIETLY);
					tell(level, broken.east(2));
					helper.assertValueEqual(strength(level, broken.east(2)), 0, "the next wire without the one that joined it to the west");
					helper.assertTrue(host(level, covered.east()).add(Direction.WEST.get3DDataValue(), RedPowerMicroKit.part("cover_1", "minecraft:stone")), "the cover was refused");
					helper.assertValueEqual(strength(level, covered.east()), 0, "the wire with a cover on its joint to the west");
				})
				.thenIdle(2)
				.thenExecute(() -> {
					onStone(level, broken.east(), WireKind.RED_ALLOY, NO_COLOUR);
					helper.assertValueEqual(strength(level, broken.east()), 0, "a new wire");
					helper.assertTrue(gone(level, broken), "the west was loaded");
					hold(level, broken, 0, true);
				})
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertValueEqual(strength(level, broken.east()), 254, "the new wire with the west there");
					helper.assertValueEqual(strength(level, covered.east()), 0, "the covered wire with the west there");
				})
				.thenSucceed();
	}

	/** Gates turned and set otherwise while the source is away end as those whose source never left. */
	@GameTest(maxTicks = TICKS)
	public void gatesTurnedWhileTheSourceIsAwayEndAsTheirTwins(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		GateKind[] kinds = {GateKind.OR, GateKind.REPEATER, GateKind.NOT, GateKind.BUFFER};
		BlockPos last = border(helper, FAR + 3000).north(3);
		BlockPos twin = last.south(64);
		for (BlockPos at : new BlockPos[] {last, last.east(), twin, twin.east()}) {
			hold(level, at, 0, true);
			helper.runBeforeTestEnd(() -> hold(level, at, 0, false));
		}
		List<BlockPos> gates = new ArrayList<>();
		for (BlockPos base : new BlockPos[] {last, twin}) {
			for (int kind = 0; kind < kinds.length; kind++) {
				BlockPos at = base.offset(1, 0, 3 * kind);
				gates.add(at);
				gate(level, at, kinds[kind], kinds[kind] == GateKind.REPEATER ? FaceFrame.BACK : FaceFrame.RIGHT);
				set(level, at.west(), Blocks.REDSTONE_BLOCK);
			}
		}
		Runnable tick = () -> gates.forEach(at -> gateAt(level, at).tick());
		GameTestSequence sequence = helper.startSequence().thenExecuteFor(ANSWER, tick);
		for (int step = 0; step < 8; step++) {
			boolean config = step % 3 != 0;
			String when = ", step " + step;
			sequence.thenExecute(() -> hold(level, last, 0, false)).thenWaitUntil(() -> helper.assertTrue(gone(level, last), "the west is still loaded"))
					.thenExecute(() -> gates.forEach(at -> {
						GateCore gate = gateAt(level, at);
						int most = gate.maxRotation(0, config);
						if (most > 0) {
							gate.rotate(0, config, (gate.rotation(0, config) + 1) % (most + 1));
						}
					}))
					.thenExecuteFor(ANSWER, tick)
					.thenExecute(() -> {
						helper.assertTrue(gone(level, last), "a gate that turned loaded the west" + when);
						hold(level, last, 0, true);
					})
					.thenExecuteFor(ANSWER, tick)
					.thenExecute(() -> {
						for (int kind = 0; kind < kinds.length; kind++) {
							GateState is = gateAt(level, gates.get(kind)).state();
							GateState right = gateAt(level, gates.get(kind + kinds.length)).state();
							helper.assertValueEqual(is.inputs() + ", " + is.outputs(), right.inputs() + ", " + right.outputs(), "what " + kinds[kind] + " reads and lights" + when);
						}
					});
		}
		sequence.thenSucceed();
	}

	/** A jam in between, a save, and the source taken while the part is away. */
	@GameTest(maxTicks = TICKS)
	public void wirelessPartsKeepWhatTheyHadFromAChunkThatIsAway(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int frequency = 3883;
		BlockPos last = border(helper, FAR + 3500);
		BlockPos sender = last.east();
		BlockPos jammer = sender.south(5);
		for (BlockPos at : new BlockPos[] {last, sender}) {
			hold(level, at, 0, true);
			helper.runBeforeTestEnd(() -> hold(level, at, 0, false));
		}
		set(level, last, Blocks.REDSTONE_BLOCK);
		set(level, last.south(5), Blocks.REDSTONE_BLOCK);
		part(level, sender, WirelessParts.TRANSMITTER, PartRule.TRANSMITTER, frequency);
		part(level, jammer, WirelessParts.JAMMER, PartRule.JAMMER, 0);
		BlockEntity[] old = {null};
		Runnable on = () -> helper.assertTrue(isOn(level, sender) && isOn(level, jammer) && WirelessNode.isOn(level.getServer(), frequency), "a part lost the signal it had");
		helper.startSequence().thenIdle(3).thenExecute(() -> {
			on.run();
			hold(level, last, 0, false);
		}).thenWaitUntil(() -> helper.assertTrue(gone(level, last), "the west is still loaded")).thenExecute(() -> {
			tell(level, sender);
			tell(level, jammer);
			on.run();
			JamServer.jamNode(level, sender, 10);
		}).thenIdle(3).thenExecute(() -> {
			tell(level, sender);
			helper.assertFalse(WirelessNode.isOn(level.getServer(), frequency), "a jammed transmitter sends");
		}).thenWaitUntil(() -> helper.assertFalse(JamServer.isJammed(level, sender), "the jam goes on")).thenIdle(3).thenExecute(() -> {
			on.run();
			old[0] = level.getBlockEntity(sender);
			hold(level, sender, 0, false);
		}).thenWaitUntil(() -> helper.assertTrue(gone(level, sender) && old[0].isRemoved(), "the parts are still loaded")).thenExecute(() -> {
			hold(level, last, 0, true);
			set(level, last, Blocks.AIR);
			set(level, last.south(5), Blocks.AIR);
			hold(level, last, 0, false);
		}).thenWaitUntil(() -> helper.assertTrue(gone(level, last), "the west is still loaded")).thenExecute(() -> hold(level, sender, 0, true)).thenIdle(3).thenExecute(() -> {
			on.run();
			hold(level, last, 0, true);
		}).thenIdle(3).thenExecute(() -> {
			helper.assertFalse(isOn(level, sender) || WirelessNode.isOn(level.getServer(), frequency), "the transmitter is on with no source");
			tell(level, jammer);
			helper.assertFalse(isOn(level, jammer), "the jammer has a signal with no source");
			level.setBlock(jammer, Blocks.AIR.defaultBlockState(), QUIETLY);
			level.setBlock(sender, Blocks.AIR.defaultBlockState(), QUIETLY);
		}).thenSucceed();
	}
}
