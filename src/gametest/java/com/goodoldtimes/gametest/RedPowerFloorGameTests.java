package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerBorderGameTests.gone;
import static com.goodoldtimes.gametest.RedPowerBorderGameTests.hold;
import static com.goodoldtimes.gametest.RedPowerWireKit.NO_COLOUR;
import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

import com.goodoldtimes.redpower.GateCore;
import com.goodoldtimes.redpower.HostCore;
import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.RedPowerLogic;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.wirelessredstone.FrequencyPayloads;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.WirelessParts;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Random floors of dust, wires, gates and wireless parts over the corner of four chunks, which come and go at random, each
 * beside a twin that never leaves. Frequencies 2000 to 2199.
 */
public class RedPowerFloorGameTests {
	private static final int FAR = 160_000;
	private static final int TWIN = 2000;
	private static final int FLOORS = 24;
	private static final int APART = 64;
	private static final int IN_A_ROW = 6;
	private static final int LOOP_ROUNDS = 8;
	private static final int HALF = 5;
	private static final int FREQUENCIES = 2000;
	/** Longer than any line of repeaters on a floor needs. */
	private static final int SETTLE = 80;
	private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
	/** Chunks that came because something asked for them, with code of the mod among those who asked. */
	private static final List<String> LOADS = new ArrayList<>();
	private static int arrivals;

	static {
		RedPowerMicroKit.register();
		RedPowerWireKit.register();
		RedPowerHostKit.register();
		WirelessTestKit.register();
		ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.register((level, chunk, before, now) -> {
			if (before == FullChunkStatus.INACCESSIBLE && Math.abs(chunk.getPos().getMinBlockZ()) >= FAR / 2) {
				arrivals++;
				List<StackTraceElement> ours = Arrays.stream(new Throwable().getStackTrace())
						.filter(at -> at.getClassName().startsWith("com.goodoldtimes.") && !at.getClassName().startsWith("com.goodoldtimes.gametest.")).toList();
				if (!ours.isEmpty()) {
					LOADS.add(chunk.getPos() + " by " + ours);
				}
			}
		});
	}

	/** One of the two of a pair. */
	private record Floor(ServerLevel level, BlockPos corner, int frequency) {
		BlockPos chunk(int index) {
			return corner.offset(index & 1, 0, index >> 1);
		}

		List<BlockPos> cells() {
			List<BlockPos> cells = new ArrayList<>();
			for (int x = 1 - HALF; x <= HALF; x++) {
				for (int z = 1 - HALF; z <= HALF; z++) {
					cells.add(corner.offset(x, 0, z));
				}
			}
			return cells;
		}

		void fill(BlockPos at, int what, int colour, int turn) {
			level.setBlock(at.below(3), Blocks.STONE.defaultBlockState(), QUIETLY);
			level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), QUIETLY);
			if (what < 8) {
				onStone(level, at, WireKind.RED_ALLOY, NO_COLOUR);
			} else if (what < 11) {
				onStone(level, at, WireKind.INSULATED, colour);
			} else if (what < 13) {
				onStone(level, at, WireKind.CABLE, NO_COLOUR);
			} else if (what < 19) {
				level.setBlock(at, Blocks.REDSTONE_WIRE.defaultBlockState(), Block.UPDATE_ALL);
			} else if (what < 21) {
				place(at, RedPowerLogic.GATE_BLOCK, GateCore.of(colour == 0 ? GateKind.REPEATER : GateKind.BUFFER, 0, turn));
			} else if (what == 21) {
				place(at, RedPowerLogic.GATE_BLOCK, GateCore.of(GateKind.NULL_CELL, 0, turn));
			} else if (what == 22) {
				int type = colour == 0 ? PartRule.TRANSMITTER : PartRule.RECEIVER;
				place(at, (MicroHostBlock) (colour == 0 ? WirelessParts.TRANSMITTER : WirelessParts.RECEIVER), new WirelessPartCore(type, 0, turn));
				((FrequencyPayloads.Tunable) level.getBlockEntity(at)).tune(frequency);
			}
		}

		private void place(BlockPos at, MicroHostBlock block, HostCore core) {
			if (!MicroHostSwap.place(level, at, block, core)) {
				throw new IllegalStateException("refused at " + at);
			}
		}

		/**
		 * What the game does for a block that changes, without loading what is beside it: that would hear of it, so it is
		 * kept to be told later, if it is dust. What is ours has to see by itself.
		 */
		void set(BlockPos offset, boolean on, List<BlockPos> untold) {
			BlockPos at = corner.offset(offset);
			Block block = !on ? Blocks.AIR : offset.getY() < 0 ? Blocks.REDSTONE_TORCH : Blocks.REDSTONE_BLOCK;
			level.setBlock(at, block.defaultBlockState(), QUIETLY);
			BlockPos.withinManhattan(at, 2).forEach(near -> {
				BlockPos pos = near.immutable();
				if (gone(level, pos)) {
					untold.add(pos);
				} else if (!pos.equals(at)) {
					level.neighborChanged(pos, block, null);
				}
			});
		}

		void tick() {
			for (BlockPos at : cells()) {
				if (!gone(level, at) && level.getBlockEntity(at) instanceof MicroHostBlockEntity host && host.core() != null) {
					host.core().tick();
				}
			}
		}

		int gates() {
			return (int) cells().stream().filter(at -> level.getBlockEntity(at) instanceof MicroHostBlockEntity host && host.core() != null && !(host.core() instanceof WireCore)).count();
		}

		/** Everything lit in the chunks that are there, by its place on the floor. */
		Map<String, String> lit() {
			Map<String, String> lit = new TreeMap<>();
			for (BlockPos at : cells()) {
				if (gone(level, at)) {
					continue;
				}
				String name = at.getX() - corner.getX() + "," + (at.getZ() - corner.getZ());
				BlockState state = level.getBlockState(at);
				if (state.is(Blocks.REDSTONE_WIRE)) {
					if (state.getValue(RedstoneWireBlock.POWER) > 0) {
						lit.put(name, "dust " + state.getValue(RedstoneWireBlock.POWER));
					}
				} else if (level.getBlockEntity(at) instanceof MicroHostBlockEntity host) {
					if (host.core() instanceof WireCore wire) {
						for (int channel = 0; channel <= 16; channel++) {
							if (wire.strength(0, channel) > 0) {
								lit.put(name + "/" + channel, wire.kind() + " " + wire.strength(0, channel));
							}
						}
					} else if (host.core() instanceof GateCore gate && (gate.state().outputs() | gate.state().inputs()) != 0) {
						lit.put(name, gate.gateKind() + " in " + gate.state().inputs() + " out " + gate.state().outputs());
					} else if (host.core() instanceof WirelessPartCore part && ((WirelessPartCore.View) part.renderData()).on()) {
						lit.put(name, "wireless " + ((WirelessPartCore.View) part.renderData()).type());
					}
				}
			}
			return lit;
		}

		void hold(boolean held) {
			for (int chunk = 0; chunk < 4; chunk++) {
				RedPowerBorderGameTests.hold(level, chunk(chunk), 0, held);
			}
		}
	}

	private static final class Pair {
		final int seed;
		final Random random;
		final Floor floor;
		final Floor twin;
		final boolean[] there = {true, true, true, true};
		/** Where a source may stand: in the holes of the floor, and under the stone below it. */
		final List<BlockPos> places = new ArrayList<>();
		final List<BlockPos> sources = new ArrayList<>();
		Map<String, String> before = Map.of();
		final List<BlockPos> untold = new ArrayList<>();
		boolean hadLoop;

		Pair(ServerLevel level, BlockPos corner, int seed) {
			this.seed = seed;
			this.random = new Random(seed);
			this.floor = new Floor(level, corner, FREQUENCIES + 2 * seed);
			this.twin = new Floor(level, corner.offset(0, 0, TWIN), FREQUENCIES + 2 * seed + 1);
			floor.hold(true);
			twin.hold(true);
			List<BlockPos> cells = floor.cells();
			for (int cell = 0; cell < cells.size(); cell++) {
				int what = random.nextInt(26);
				int colour = random.nextInt(2);
				int turn = random.nextInt(4);
				floor.fill(cells.get(cell), what, colour, turn);
				twin.fill(twin.cells().get(cell), what, colour, turn);
				BlockPos offset = cells.get(cell).subtract(corner);
				places.add(what > 22 ? offset : offset.below(2));
			}
		}

		/** Takes a third of the gates and receivers that hold themselves lit out of both floors. */
		void openLoops() {
			List<String> loops = twin.lit().entrySet().stream().filter(lit -> lit.getValue().startsWith("REPEATER") || lit.getValue().startsWith("BUFFER")
					|| lit.getValue().equals("wireless " + PartRule.RECEIVER)).map(Map.Entry::getKey).toList();
			hadLoop = !loops.isEmpty();
			for (int each = 0; each < loops.size(); each += 3) {
				String[] at = loops.get(each).split(",");
				BlockPos offset = new BlockPos(Integer.parseInt(at[0]), 0, Integer.parseInt(at[1]));
				floor.set(offset, false, untold);
				twin.set(offset, false, untold);
			}
		}

		void toggle() {
			BlockPos at = places.get(random.nextInt(places.size()));
			if (gone(floor.level, floor.corner.offset(at))) {
				return;
			}
			boolean on = !sources.remove(at);
			if (on) {
				sources.add(at);
			}
			floor.set(at, on, untold);
			twin.set(at, on, untold);
		}

		void walk() {
			int chunk = random.nextInt(4);
			there[chunk] = !there[chunk];
			hold(floor.level, floor.chunk(chunk), 0, there[chunk]);
		}

		void allThere() {
			for (int chunk = 0; chunk < 4; chunk++) {
				if (!there[chunk]) {
					there[chunk] = true;
					hold(floor.level, floor.chunk(chunk), 0, true);
				}
			}
			untold.stream().filter(at -> floor.level.getBlockState(at).is(Blocks.REDSTONE_WIRE)).toList().forEach(at -> floor.level.neighborChanged(at, Blocks.AIR, null));
			untold.clear();
		}

		void allOff() {
			for (BlockPos at : sources) {
				floor.set(at, false, untold);
				twin.set(at, false, untold);
			}
			sources.clear();
		}

		void tick() {
			floor.tick();
			twin.tick();
		}

		void leave() {
			allThere();
			floor.hold(false);
			twin.hold(false);
		}

		/** What is lit in one and not alike in the other, both ways; empty when they agree. */
		String differs(Map<String, String> is, Map<String, String> right, boolean ofWhatIsThere) {
			Map<String, String> extra = new TreeMap<>(is);
			extra.entrySet().removeAll(right.entrySet());
			Map<String, String> lacks = new TreeMap<>(right);
			lacks.entrySet().removeAll(is.entrySet());
			if (ofWhatIsThere) {
				lacks.keySet().removeIf(name -> {
					String[] at = name.split("/")[0].split(",");
					return gone(floor.level, floor.corner.offset(Integer.parseInt(at[0]), 0, Integer.parseInt(at[1])));
				});
			}
			return extra.isEmpty() && lacks.isEmpty() ? "" : "seed " + seed + " there " + Arrays.toString(there) + " has " + extra + " lacks " + lacks + "; ";
		}
	}

	/**
	 * A floor that stays lit after all sources were on and went has a loop through gates, and what such a loop holds hangs on
	 * when each pulse came: gates are taken out of it until it has none, or it is left out. In the others everything grows
	 * with the sources, so the end is one.
	 */
	@GameTest(maxTicks = 6000)
	public void floorsWhoseChunksComeAndGoAreAsTheirTwins(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(0, 4, FAR);
		List<Pair> pairs = new ArrayList<>();
		for (int seed = 0; seed < FLOORS; seed++) {
			pairs.add(new Pair(level, new BlockPos((base.getX() | 15) + APART * (seed % IN_A_ROW), base.getY(), (base.getZ() | 15) + APART * (seed / IN_A_ROW)), seed));
		}
		StringBuilder wrong = new StringBuilder();
		int[] counts = new int[2];
		var sequence = helper.startSequence();
		for (int round = 0; round < LOOP_ROUNDS; round++) {
			sequence.thenExecute(() -> pairs.forEach(pair -> pair.places.forEach(at -> pair.twin.set(at, true, pair.untold))))
					.thenExecuteFor(SETTLE, () -> pairs.forEach(pair -> pair.twin.tick()))
					.thenExecute(() -> pairs.forEach(pair -> pair.places.forEach(at -> pair.twin.set(at, false, pair.untold))))
					.thenExecuteFor(SETTLE, () -> pairs.forEach(pair -> pair.twin.tick()))
					.thenExecute(() -> pairs.forEach(Pair::openLoops))
					.thenExecuteFor(SETTLE, () -> pairs.forEach(pair -> pair.twin.tick()));
		}
		sequence.thenExecute(() -> {
			pairs.stream().filter(pair -> pair.hadLoop || !pair.twin.lit().isEmpty()).toList().forEach(pair -> {
				pair.leave();
				pairs.remove(pair);
			});
			LOADS.clear();
			arrivals = 0;
		});
		for (int round = 0; round < 5; round++) {
			String when = "round " + round + " ";
			sequence.thenExecuteFor(100, () -> pairs.forEach(pair -> {
				if (pair.random.nextInt(4) == 0) {
					pair.toggle();
				}
				if (pair.random.nextInt(5) == 0) {
					pair.walk();
				}
				pair.tick();
			})).thenExecute(() -> pairs.forEach(Pair::allThere)).thenExecuteFor(SETTLE, () -> pairs.forEach(Pair::tick)).thenExecute(() -> pairs.forEach(pair -> {
				pair.before = pair.floor.lit();
				counts[0] += pair.before.size();
				String differs = pair.differs(pair.before, pair.twin.lit(), false);
				wrong.append(differs.isEmpty() ? "" : when + "against the twin: " + differs);
			}))
					// No source changes now: whatever leaves and comes back, nothing that is there may change, not for a tick.
					.thenExecuteFor(100, () -> pairs.forEach(pair -> {
						if (pair.before == null) {
							return;
						}
						String differs = pair.differs(pair.floor.lit(), pair.before, true);
						counts[1]++;
						if (!differs.isEmpty()) {
							wrong.append(when).append("with nothing changed: ").append(differs);
							pair.before = null;
							return;
						}
						if (pair.random.nextInt(5) == 0) {
							pair.walk();
						}
						pair.tick();
					})).thenExecute(() -> pairs.forEach(Pair::allThere)).thenExecuteFor(SETTLE, () -> pairs.forEach(Pair::tick));
		}
		sequence.thenExecute(() -> pairs.forEach(pair -> {
			pair.walk();
			pair.walk();
		})).thenIdle(3).thenExecute(() -> pairs.forEach(Pair::allThere)).thenIdle(2).thenExecute(() -> pairs.forEach(Pair::allOff))
				.thenExecuteFor(SETTLE, () -> pairs.forEach(Pair::tick)).thenExecute(() -> {
					int gates = pairs.stream().mapToInt(pair -> pair.twin.gates()).sum();
					pairs.forEach(pair -> {
						String differs = pair.differs(pair.floor.lit(), Map.of(), false);
						wrong.append(differs.isEmpty() ? "" : "with no source: " + differs);
						pair.leave();
					});
					helper.assertTrue(wrong.isEmpty(), wrong.toString());
					helper.assertTrue(LOADS.isEmpty(), LOADS.size() + " chunks loaded by the mod, first " + (LOADS.isEmpty() ? "" : LOADS.getFirst()));
					helper.assertTrue(pairs.size() >= FLOORS / 2 && gates > pairs.size() * 5 && counts[0] > 5000 && arrivals > 1000, "too little was tried: " + pairs.size() + " floors, " + gates + " gates, " + counts[0] + " lit, " + counts[1] + " looks, " + arrivals + " chunks");
				}).thenSucceed();
	}
}
