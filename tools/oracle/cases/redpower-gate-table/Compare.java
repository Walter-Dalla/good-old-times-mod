import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateSchedule;
import com.goodoldtimes.redpower.logic.GateTable;
import eloraam.core.RedPowerLib;
import eloraam.core.TileExtended;
import eloraam.logic.TileLogic;
import eloraam.logic.TileLogicAdv;
import eloraam.logic.TileLogicArray;
import eloraam.logic.TileLogicPointer;
import eloraam.logic.TileLogicSimple;
import eloraam.logic.TileLogicStorage;
import java.util.Random;
import net.minecraft.world.World;

/**
 * Runs GateTable, FaceFrame and GateSchedule beside the original's gates and counts the answers that differ. The gates
 * and the placements are exhaustive; {@code --sample}, for the planted faults, changes nothing but the schedules.
 */
public class Compare {
	private static final int[][] STEPS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
	/** Enough for the light sensor, the slowest, which looks every 8 ticks. */
	private static final int SETTLED = 12;

	private static int cases;
	private static int differences;

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		report("placements", Compare::placements);
		report("configurations", Compare::configurations);
		report("gates", Compare::gates);
		report("schedules", () -> schedules(sample ? 100 : 20_000));
		System.out.println("total cases=" + cases + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}

	private static void report(String part, Runnable comparison) {
		int casesBefore = cases;
		int differencesBefore = differences;
		comparison.run();
		System.out.println(part + ": cases=" + (cases - casesBefore) + " differences=" + (differences - differencesBefore));
	}

	private static void same(String what, long original, long ours) {
		cases++;
		if (original != ours && differences++ < 10) {
			System.out.println("  DIFF " + what + ": original " + original + ", ours " + ours);
		}
	}

	/** The places of the 16 sets of sides, and the world face of each side, in the 24 placements. */
	private static void placements() {
		for (int placement = 0; placement < 24; placement++) {
			int face = placement >> 2;
			int rotation = placement & 3;
			for (int locals = 0; locals < 16; locals++) {
				same("places of " + locals + " at " + placement, RedPowerLib.mapRotToCon(locals, placement), FaceFrame.places(face, rotation, locals));
			}
			for (int local = 1; local < 16; local <<= 1) {
				int place = RedPowerLib.mapRotToCon(local, placement);
				for (int towards = 0; towards < 6; towards++) {
					same("side " + local + " at " + placement + " toward " + towards, (place & RedPowerLib.getConDirMask(towards)) != 0 ? 1 : 0,
							FaceFrame.worldFace(face, rotation, local) == towards ? 1 : 0);
				}
			}
		}
	}

	private static void configurations() {
		for (GateKind kind : GateKind.values()) {
			int last = original(kind).getPartMaxRotation(0, true);
			same("configurations of " + kind, last == 0 ? 0 : last + 1, kind.configs());
		}
	}

	/** Every table kind, configuration, state of the sides (or light, for the sensor), present output and placement. */
	private static void gates() {
		for (GateKind kind : GateKind.values()) {
			if (kind.family() != GateKind.Family.TABLE) {
				continue;
			}
			for (int config = 0; config < Math.max(1, kind.configs()); config++) {
				for (int placement = 0; placement < 24; placement++) {
					gate(kind, config, placement);
				}
			}
		}
	}

	private static void gate(GateKind kind, int config, int placement) {
		int face = placement >> 2;
		int rotation = placement & 3;
		String what = kind + ", configuration " + config + ", placement " + placement;
		int[][] lit = new int[2][16];
		int everLit = 0;
		for (int on = 0; on < 2; on++) {
			for (int inputs = 0; inputs < 16; inputs++) {
				TileLogic gate = original(kind);
				World world = place(gate, placement);
				RedPowerLib.lit = kind == GateKind.LIGHT_SENSOR ? 15 : inputs;
				world.light = inputs;
				gate.setPartRotation(face, true, config);
				gate.Powered = on == 1;
				gate.onBlockNeighborChange(0);
				for (int tick = 0; tick < SETTLED; tick++) {
					world.tick();
				}
				if (world.drops != 0) {
					throw new IllegalStateException("the gate fell: " + what);
				}
				String state = what + ", inputs " + inputs + ", on " + on;
				int present = on == 1 ? GateTable.outputSides(kind, config) : 0;
				same(state, gate.getPoweringMask(0), FaceFrame.places(face, rotation, GateTable.outputs(kind, inputs, config, present)));
				same("sides joined, " + state, gate.getConnectableMask(), FaceFrame.places(face, rotation, GateTable.joins(kind, config)));
				same("sides shown, " + state, gate.PowerState, RedPowerLib.lit & GateTable.shown(kind, config));
				lit[on][inputs] = RedPowerLib.mapConToRot(gate.getPoweringMask(0), placement);
				everLit |= lit[on][inputs];
			}
		}
		same("output sides, " + what, everLit, GateTable.outputSides(kind, config));
		if (kind != GateKind.LIGHT_SENSOR) {
			// An input is a side that changes what is lit in some state.
			int counted = 0;
			for (int side = 1; side < 16; side <<= 1) {
				for (int inputs = 0; inputs < 16; inputs++) {
					if (lit[0][inputs] != lit[0][inputs ^ side] || lit[1][inputs] != lit[1][inputs ^ side]) {
						counted |= side;
					}
				}
			}
			same("inputs, " + what, counted, GateTable.inputs(kind, config));
		}
	}

	/** The original's gate of a kind: both lists have the same order. */
	private static TileLogic original(GateKind kind) {
		int index = kind.ordinal();
		TileLogic gate;
		if (index < 3) {
			gate = new TileLogicPointer();
		} else if (index < 20) {
			gate = new TileLogicSimple();
			index -= 3;
		} else if (index < 23) {
			gate = new TileLogicArray();
			index -= 20;
		} else {
			gate = index == 23 ? new TileLogicStorage() : new TileLogicAdv();
			index = 0;
		}
		gate.SubId = index;
		return gate;
	}

	private static World place(TileLogic gate, int placement) {
		World world = new World();
		int[] support = STEPS[placement >> 2];
		world.put(support[0], 10 + support[1], support[2], 1, 0, null);
		gate.Rotation = placement;
		world.put(0, 10, 0, gate.getBlockID(), 0, gate);
		return world;
	}

	/** Requests and ticks at random, with a clock that also jumps, both ways. */
	private static void schedules(int runs) {
		Random random = new Random(33);
		for (int run = 0; run < runs; run++) {
			World world = new World();
			world.time = 100_000 + random.nextInt(1000);
			Pending original = new Pending();
			original.at(world, 0, 10, 0);
			long ours = GateSchedule.NONE;
			for (int step = 0; step < 60; step++) {
				String what = "run " + run + ", step " + step;
				if (random.nextInt(3) == 0) {
					int delay = random.nextBoolean() ? 2 : 1 + random.nextInt(256);
					original.scheduleTick(delay);
					ours = GateSchedule.request(ours, world.time, delay);
				}
				int jump = random.nextInt(12);
				world.time += jump == 0 ? random.nextInt(4000) : jump == 1 ? -random.nextInt(4000) : 1;
				same("due, " + what, original.isTickRunnable() ? 1 : 0, GateSchedule.due(ours, world.time) ? 1 : 0);
				int ran = original.ran;
				original.tick();
				ours = GateSchedule.capped(ours, world.time);
				boolean due = GateSchedule.due(ours, world.time);
				ours = due ? GateSchedule.NONE : ours;
				same("ran, " + what, original.ran - ran, due ? 1 : 0);
				same("pending, " + what, original.pending(), ours);
			}
		}
	}

	private static final class Pending extends TileExtended {
		private int ran;

		@Override
		public void onTileTick() {
			ran++;
		}

		@Override
		public int getBlockID() {
			return 901;
		}

		private long pending() {
			return timeSched;
		}
	}
}
