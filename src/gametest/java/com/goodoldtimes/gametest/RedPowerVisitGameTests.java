package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerWireKit.NO_COLOUR;
import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerLogic;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateState;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Lines and gates over a chunk border whose chunks leave and come back one by one: a visit changes nothing. */
public class RedPowerVisitGameTests {
	private static final int FAR = 110_000;
	private static final int TICKS = WirelessEtherGameTests.CHUNK_TICKS * 4;
	/** Long enough for a gate to answer. */
	private static final int ANSWER = 12;
	/** Rows of a scene, away from the borders to the north and to the south. */
	private static final int FIRST_ROW = 4;
	private static final int ROW_STEP = 3;

	/** What a player holds loaded, and what ticks. */
	private static final TicketType WALKER = Registry.register(BuiltInRegistries.TICKET_TYPE,
			Identifier.fromNamespaceAndPath("good-old-times-gametest", "redpower_walker"),
			new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

	static {
		RedPowerWireKit.register();
		RedPowerHostKit.register();
	}

	/** What brings the signal over the border. */
	private enum Line {
		RED_ALLOY, CABLE, ARRAY, NONE
	}

	/** Nothing is told beyond the chunk of the block: the game would load the next one for it. */
	private static void setAlone(ServerLevel level, BlockPos at, Block block, BlockPos... told) {
		level.setBlock(at, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		for (BlockPos pos : told) {
			level.neighborChanged(pos, block, null);
		}
	}

	/** One line per row, from a source in one chunk to a gate in the next. */
	private static final class Scene {
		final ServerLevel level;
		final GateKind kind;
		/** The last block of the chunk of the sources, in the first row. */
		final BlockPos border;
		final List<BlockPos> sources = new ArrayList<>();
		final List<BlockPos> gates = new ArrayList<>();
		/** Those beyond the border, each beside its gate. */
		final List<BlockPos> wires = new ArrayList<>();
		List<BlockEntity> placed = List.of();

		Scene(GameTestHelper helper, int away, GateKind kind) {
			this.level = helper.getLevel();
			this.kind = kind;
			BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(0, 3, away);
			this.border = new BlockPos(base.getX() | 15, base.getY(), (base.getZ() & ~15) + FIRST_ROW);
			hold(this.border, true);
			hold(this.border.east(), true);
			helper.runBeforeTestEnd(() -> {
				hold(this.border, false);
				hold(this.border.east(), false);
			});
			for (Line line : Line.values()) {
				build(line, border.south(line.ordinal() * ROW_STEP));
			}
			sources.forEach(at -> level.setBlockAndUpdate(at, Blocks.REDSTONE_BLOCK.defaultBlockState()));
			placed = List.of(level.getBlockEntity(border), level.getBlockEntity(gates.getFirst()));
		}

		private void build(Line line, BlockPos last) {
			switch (line) {
				case RED_ALLOY -> {
					onStone(level, last, WireKind.RED_ALLOY, NO_COLOUR);
					wires.add(last.east());
					onStone(level, last.east(), WireKind.RED_ALLOY, NO_COLOUR);
				}
				case CABLE -> {
					onStone(level, last.west(), WireKind.INSULATED, 5);
					onStone(level, last, WireKind.CABLE, NO_COLOUR);
					onStone(level, last.east(), WireKind.CABLE, NO_COLOUR);
					wires.add(last.east(2));
					onStone(level, last.east(2), WireKind.INSULATED, 5);
				}
				case ARRAY -> {
					put(level, last, GateCore.of(GateKind.NULL_CELL, 0, 0));
					put(level, last.east(), GateCore.of(GateKind.NULL_CELL, 0, 0));
				}
				case NONE -> {
				}
			}
			sources.add(line == Line.CABLE ? last.west(2) : line == Line.NONE ? last : last.west());
			BlockPos gate = line == Line.CABLE ? last.east(3) : line == Line.NONE ? last.east() : last.east(2);
			gates.add(gate);
			put(level, gate, facing(kind));
		}

		void hold(BlockPos at, boolean held) {
			RedPowerVisitGameTests.hold(level, at, held);
		}

		void tick() {
			gates.forEach(at -> gateAt(level, at).tick());
		}

		/** What each gate remembers and shows, and what the wires beside them hold. */
		String tell() {
			StringBuilder all = new StringBuilder(kind.id());
			for (BlockPos at : gates) {
				GateState state = gateAt(level, at).state();
				all.append(" | in ").append(state.inputs()).append(" out ").append(state.outputs()).append(" flags ").append(state.flags())
						.append(" count ").append(state.count());
			}
			for (BlockPos at : wires) {
				all.append(" | wire ").append(wireAt(level, at).strength(0, 0));
			}
			return all.toString();
		}

		boolean isLeft() {
			return placed.stream().allMatch(BlockEntity::isRemoved) && gone(level, border) && gone(level, border.east());
		}
	}

	private static GateCore facing(GateKind kind) {
		int reads = kind == GateKind.PULSE_FORMER || kind == GateKind.REPEATER ? FaceFrame.BACK : FaceFrame.RIGHT;
		int rotation = 0;
		while (FaceFrame.worldFace(0, rotation, reads) != Direction.WEST.get3DDataValue()) {
			rotation++;
		}
		return GateCore.of(kind, 0, rotation);
	}

	private static void put(ServerLevel level, BlockPos at, GateCore gate) {
		level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
		if (!MicroHostSwap.place(level, at, RedPowerLogic.GATE_BLOCK, gate)) {
			throw new IllegalStateException("the gate was refused at " + at);
		}
	}

	private static GateCore gateAt(ServerLevel level, BlockPos at) {
		return (GateCore) ((MicroHostBlockEntity) level.getBlockEntity(at)).core();
	}

	private static WireCore wireAt(ServerLevel level, BlockPos at) {
		return (WireCore) ((MicroHostBlockEntity) level.getBlockEntity(at)).core();
	}

	private static boolean gone(ServerLevel level, BlockPos at) {
		ChunkPos chunk = ChunkPos.containing(at);
		return level.getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null;
	}

	/** Holds a chunk alone, read at once; or lets it go. */
	private static void hold(ServerLevel level, BlockPos at, boolean held) {
		ServerChunkCache chunks = level.getChunkSource();
		if (held) {
			chunks.addTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(at), 0);
			level.getChunk(at);
		} else {
			chunks.removeTicketWithRadius(RedPowerWireKit.HELD, ChunkPos.containing(at), 0);
		}
	}

	private static final GateKind[] KINDS = {GateKind.COUNTER, GateKind.TOGGLE_LATCH, GateKind.RS_LATCH, GateKind.PULSE_FORMER};

	private static List<Scene> scenes(GameTestHelper helper, int away) {
		List<Scene> scenes = new ArrayList<>();
		for (GateKind kind : KINDS) {
			scenes.add(new Scene(helper, away + 64 * scenes.size(), kind));
		}
		return scenes;
	}

	private static void tellTheSame(GameTestHelper helper, List<Scene> scenes, List<String> before, String when) {
		for (int scene = 0; scene < scenes.size(); scene++) {
			helper.assertValueEqual(scenes.get(scene).tell(), before.get(scene), "the gates and the wires " + when);
		}
	}

	private enum Order {
		GATE_FIRST, SOURCE_FIRST, TOGETHER
	}

	private static void visits(GameTestHelper helper, int away, Order order) {
		List<Scene> scenes = scenes(helper, away);
		List<String> before = new ArrayList<>();
		GameTestSequence sequence = helper.startSequence().thenExecuteFor(ANSWER, () -> scenes.forEach(Scene::tick)).thenExecute(() -> {
			scenes.forEach(scene -> before.add(scene.tell()));
			helper.assertFalse(before.getFirst().contains("in 0"), "a gate reads nothing at the start: " + before);
		});
		for (int visit = 1; visit <= 3; visit++) {
			String when = ", visit " + visit;
			sequence.thenExecute(() -> scenes.forEach(scene -> {
				scene.placed = List.of(scene.level.getBlockEntity(scene.border), scene.level.getBlockEntity(scene.gates.getFirst()));
				scene.hold(scene.border, false);
				scene.hold(scene.border.east(), false);
			})).thenWaitUntil(() -> helper.assertTrue(scenes.stream().allMatch(Scene::isLeft), "the chunks are still loaded" + when));
			if (order != Order.TOGETHER) {
				boolean gateFirst = order == Order.GATE_FIRST;
				sequence.thenExecute(() -> scenes.forEach(scene -> scene.hold(gateFirst ? scene.border.east() : scene.border, true)))
						.thenIdle(3)
						.thenExecute(() -> scenes.forEach(scene -> {
							helper.assertTrue(gone(scene.level, gateFirst ? scene.border : scene.border.east()), "the other chunk came too" + when);
							if (gateFirst) {
								// A notice from close by lowers nothing.
								scene.gates.forEach(at -> scene.level.updateNeighborsAt(at.above(), Blocks.STONE));
								scene.wires.forEach(at -> scene.level.updateNeighborsAt(at.above(), Blocks.STONE));
							}
						}));
				if (gateFirst) {
					sequence.thenExecuteFor(ANSWER, () -> scenes.forEach(Scene::tick))
							.thenExecute(() -> tellTheSame(helper, scenes, before, "while the sources are away" + when));
				}
			}
			sequence.thenExecute(() -> scenes.forEach(scene -> {
				for (BlockPos at : List.of(scene.border, scene.border.east())) {
					if (gone(scene.level, at)) {
						scene.hold(at, true);
					}
				}
			})).thenExecuteFor(ANSWER, () -> scenes.forEach(Scene::tick))
					.thenExecute(() -> tellTheSame(helper, scenes, before, "with both chunks there" + when));
		}
		sequence.thenSucceed();
	}

	/** The gates hear of it once, when the chunk of the source is there again; and of the source that is put back, once more. */
	@GameTest(maxTicks = TICKS)
	public void aSourceTakenWhileTheGatesAreAwayIsOneFall(GameTestHelper helper) {
		List<Scene> scenes = scenes(helper, FAR + 3000);
		List<String> before = new ArrayList<>();
		List<GateState> states = new ArrayList<>();
		ServerLevel level = helper.getLevel();
		helper.startSequence()
				.thenExecuteFor(ANSWER, () -> scenes.forEach(Scene::tick))
				.thenExecute(() -> scenes.forEach(scene -> {
					before.add(scene.tell());
					scene.gates.forEach(at -> states.add(gateAt(level, at).state()));
					scene.hold(scene.border.east(), false);
				}))
				.thenWaitUntil(() -> helper.assertTrue(scenes.stream().allMatch(scene -> gone(level, scene.border.east())), "the gates are still loaded"))
				.thenExecute(() -> scenes.forEach(scene -> {
					scene.sources.forEach(at -> setAlone(level, at, Blocks.AIR, at.east().getX() > scene.border.getX() ? new BlockPos[0] : new BlockPos[] {at.east()}));
					helper.assertValueEqual(wireAt(level, scene.border).strength(0, 0), 0, "the wire whose source is loaded, once that went");
					helper.assertTrue(gone(level, scene.border.east()), "the fall loaded the chunk beyond");
					scene.hold(scene.border, false);
				}))
				.thenWaitUntil(() -> helper.assertTrue(scenes.stream().allMatch(Scene::isLeft), "the chunks are still loaded"))
				.thenExecute(() -> scenes.forEach(scene -> scene.hold(scene.border.east(), true)))
				.thenExecuteFor(ANSWER, () -> scenes.forEach(Scene::tick))
				.thenExecute(() -> {
					tellTheSame(helper, scenes, before, "while the chunk of the sources is away");
					scenes.forEach(scene -> scene.hold(scene.border, true));
				})
				.thenExecuteFor(ANSWER, () -> scenes.forEach(Scene::tick))
				.thenExecute(() -> {
					int gate = 0;
					for (Scene scene : scenes) {
						for (BlockPos at : scene.gates) {
							GateState now = gateAt(level, at).state();
							GateState was = states.get(gate++);
							// An RS latch lights the wire that it reads: what is left is its own.
							int own = scene.kind == GateKind.RS_LATCH ? now.outputs() : 0;
							helper.assertValueEqual(now.inputs() & ~own, 0, "what a gate reads without the source, " + scene.kind + " at " + at);
							helper.assertValueEqual(now.count(), was.count(), "the count after one fall, at " + at);
							helper.assertValueEqual(now.outputs(), was.outputs(), "the lit sides after one fall, " + scene.kind + " at " + at);
						}
						if (scene.kind != GateKind.RS_LATCH) {
							scene.wires.forEach(at -> helper.assertValueEqual(wireAt(level, at).strength(0, 0), 0, "a wire without its source"));
						}
						scene.sources.forEach(at -> level.setBlockAndUpdate(at, Blocks.REDSTONE_BLOCK.defaultBlockState()));
					}
				})
				.thenExecuteFor(ANSWER, () -> scenes.forEach(Scene::tick))
				.thenExecute(() -> {
					int gate = 0;
					for (Scene scene : scenes) {
						for (BlockPos at : scene.gates) {
							GateState now = gateAt(level, at).state();
							GateState was = states.get(gate++);
							helper.assertValueEqual(now.count() - was.count(), scene.kind == GateKind.COUNTER ? 1 : 0, "the count after one rise, at " + at);
							helper.assertValueEqual(now.outputs() != was.outputs(), scene.kind == GateKind.TOGGLE_LATCH, "whether the lit sides swapped, " + scene.kind + " at " + at);
						}
					}
				})
				.thenSucceed();
	}

	/** Then all that the loaded chunk gives goes at once, and what the other gave stays. */
	@GameTest(maxTicks = TICKS)
	public void gatesStayAsTheyAreWhenTheChunkOfTheSourceLeaves(GameTestHelper helper) {
		List<Scene> scenes = scenes(helper, FAR + 4000);
		List<String> before = new ArrayList<>();
		ServerLevel level = helper.getLevel();
		// A line lit from the loaded side alone, joined to a wire beyond the border.
		BlockPos own = scenes.getFirst().border.offset(64 * KINDS.length, 0, 0);
		WireCore first = onStone(level, own.east(), WireKind.RED_ALLOY, NO_COLOUR);
		onStone(level, own, WireKind.RED_ALLOY, NO_COLOUR);
		level.setBlockAndUpdate(own.east(2), Blocks.REDSTONE_BLOCK.defaultBlockState());
		hold(level, own.east(), true);
		helper.runBeforeTestEnd(() -> hold(level, own.east(), false));
		helper.startSequence()
				.thenExecuteFor(ANSWER, () -> scenes.forEach(Scene::tick))
				.thenExecute(() -> scenes.forEach(scene -> {
					before.add(scene.tell());
					scene.hold(scene.border, false);
				}))
				.thenWaitUntil(() -> helper.assertTrue(gone(level, own) && scenes.stream().allMatch(scene -> gone(level, scene.border)), "the sources are still loaded"))
				.thenExecute(() -> {
					scenes.forEach(scene -> {
						scene.gates.forEach(at -> level.neighborChanged(at, Blocks.STONE, null));
						scene.wires.forEach(at -> level.neighborChanged(at, Blocks.STONE, null));
					});
					helper.assertValueEqual(first.strength(0, 0), 255, "the line lit from the loaded side");
					setAlone(level, own.east(2), Blocks.AIR, own.east());
					helper.assertValueEqual(first.strength(0, 0), 0, "that line in the moment its source goes");
				})
				.thenExecuteFor(ANSWER, () -> scenes.forEach(Scene::tick))
				.thenExecute(() -> {
					tellTheSame(helper, scenes, before, "while the sources are away");
					helper.assertTrue(gone(level, own) && scenes.stream().allMatch(scene -> gone(level, scene.border)), "a chunk was loaded");
					scenes.forEach(scene -> scene.hold(scene.border, true));
				})
				.thenExecuteFor(ANSWER, () -> scenes.forEach(Scene::tick))
				.thenExecute(() -> tellTheSame(helper, scenes, before, "with the sources there again"))
				.thenSucceed();
	}

	/** The source, sixteen wires and the counter, each in a chunk of its own, and every order in which they can come back. */
	@GameTest(maxTicks = TICKS * 2)
	public void aLineOverThreeChunksComesBackInAnyOrder(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(0, 3, FAR + 5000);
		BlockPos source = new BlockPos(base.getX() | 15, base.getY(), base.getZ() & ~15 | 8);
		List<BlockPos> chunks = List.of(source, source.east(), source.east(17));
		BlockPos counter = source.east(18);
		chunks.forEach(at -> hold(level, at, true));
		helper.runBeforeTestEnd(() -> chunks.forEach(at -> hold(level, at, false)));
		for (int step = 1; step <= 17; step++) {
			onStone(level, source.east(step), WireKind.RED_ALLOY, NO_COLOUR);
		}
		put(level, counter, facing(GateKind.COUNTER));
		level.setBlockAndUpdate(source, Blocks.REDSTONE_BLOCK.defaultBlockState());
		GameTestSequence sequence = helper.startSequence().thenExecuteFor(ANSWER, () -> gateAt(level, counter).tick());
		List<BlockEntity> placed = new ArrayList<>();
		for (int[] order : new int[][] {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}}) {
			String when = " in the order " + order[0] + order[1] + order[2];
			sequence.thenExecute(() -> {
				placed.clear();
				placed.addAll(List.of(level.getBlockEntity(source.east()), level.getBlockEntity(counter)));
				chunks.forEach(at -> hold(level, at, false));
			}).thenWaitUntil(() -> helper.assertTrue(placed.stream().allMatch(BlockEntity::isRemoved) && chunks.stream().allMatch(at -> gone(level, at)),
					"the chunks are still loaded" + when));
			for (int next : order) {
				sequence.thenExecute(() -> hold(level, chunks.get(next), true)).thenExecuteFor(4, () -> {
					if (!gone(level, counter)) {
						gateAt(level, counter).tick();
						helper.assertValueEqual(wireAt(level, source.east(17)).strength(0, 0), 239, "the last wire" + when);
						helper.assertValueEqual(gateAt(level, counter).state().inputs(), FaceFrame.RIGHT, "what the counter reads" + when);
						helper.assertValueEqual(gateAt(level, counter).state().count(), 1, "the count" + when);
					}
				});
			}
		}
		sequence.thenSucceed();
	}

	/** A ticket that steps one chunk closer, as a player who walks; the gates tick by the game. */
	@GameTest(maxTicks = TICKS)
	public void threeVisitsOnFootCountNothing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerChunkCache chunks = level.getChunkSource();
		int around = 3;
		BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(0, 3, FAR + 6000);
		BlockPos border = new BlockPos(base.getX() | 15, base.getY(), (base.getZ() & ~15) + FIRST_ROW);
		BlockPos counter = border.east(2);
		BlockPos latch = border.east().south(ROW_STEP);
		ChunkPos near = ChunkPos.containing(border.east(1 + 16 * (around - 1)));
		ChunkPos far = ChunkPos.containing(border.east(1 + 16 * around));
		chunks.addTicketWithRadius(WALKER, near, around);
		helper.runBeforeTestEnd(() -> {
			chunks.removeTicketWithRadius(WALKER, near, around);
			chunks.removeTicketWithRadius(WALKER, far, around);
		});
		onStone(level, border, WireKind.RED_ALLOY, NO_COLOUR);
		onStone(level, border.east(), WireKind.RED_ALLOY, NO_COLOUR);
		put(level, counter, facing(GateKind.COUNTER));
		put(level, latch, facing(GateKind.TOGGLE_LATCH));
		level.setBlockAndUpdate(border.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		level.setBlockAndUpdate(border.south(ROW_STEP), Blocks.REDSTONE_BLOCK.defaultBlockState());
		Supplier<String> tell = () -> "count " + gateAt(level, counter).state().count() + ", latch " + gateAt(level, latch).state().outputs();
		List<String> seen = new ArrayList<>();
		List<BlockEntity> placed = new ArrayList<>();
		GameTestSequence sequence = helper.startSequence().thenIdle(40).thenExecute(() -> seen.add(tell.get()));
		for (int visit = 1; visit <= 3; visit++) {
			String when = " at visit " + visit;
			sequence.thenExecute(() -> {
				placed.clear();
				placed.add(level.getBlockEntity(counter));
				chunks.removeTicketWithRadius(WALKER, near, around);
			}).thenWaitUntil(() -> helper.assertTrue(placed.getFirst().isRemoved() && gone(level, border) && gone(level, counter), "the chunks are still loaded" + when))
					.thenExecute(() -> chunks.addTicketWithRadius(WALKER, far, around))
					.thenWaitUntil(() -> helper.assertFalse(gone(level, counter), "the gates did not come" + when))
					.thenIdle(10)
					.thenExecute(() -> {
						helper.assertTrue(gone(level, border), "the source came with the gates" + when);
						helper.assertValueEqual(tell.get(), seen.getFirst(), "the gates while the source is away" + when);
						chunks.addTicketWithRadius(WALKER, near, around);
						chunks.removeTicketWithRadius(WALKER, far, around);
					})
					.thenWaitUntil(() -> helper.assertFalse(gone(level, border), "the source did not come" + when))
					.thenIdle(20)
					.thenExecute(() -> helper.assertValueEqual(tell.get(), seen.getFirst(), "the gates with the source there" + when));
		}
		sequence.thenSucceed();
	}

	@GameTest(maxTicks = TICKS)
	public void visitsWithTheGateFirst(GameTestHelper helper) {
		visits(helper, FAR, Order.GATE_FIRST);
	}

	@GameTest(maxTicks = TICKS)
	public void visitsWithTheSourceFirst(GameTestHelper helper) {
		visits(helper, FAR + 1000, Order.SOURCE_FIRST);
	}

	@GameTest(maxTicks = TICKS)
	public void visitsWithBothInOneTick(GameTestHelper helper) {
		visits(helper, FAR + 2000, Order.TOGETHER);
	}
}
