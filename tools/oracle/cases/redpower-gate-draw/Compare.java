import com.goodoldtimes.client.redpower.GateGeometry;
import com.goodoldtimes.client.redpower.GateGeometry.Held;
import com.goodoldtimes.client.redpower.GateGeometry.Look;
import com.goodoldtimes.client.redpower.GateGeometry.Models;
import com.goodoldtimes.client.redpower.GateGeometry.Picture;
import com.goodoldtimes.client.redpower.GateGeometry.Point;
import com.goodoldtimes.client.redpower.GateGeometry.Quad;
import com.goodoldtimes.client.redpower.GatePointer;
import com.goodoldtimes.redpower.logic.ClockRules;
import com.goodoldtimes.redpower.logic.CounterRule;
import com.goodoldtimes.redpower.logic.EdgeRules;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateParts;
import com.goodoldtimes.redpower.logic.GateState;
import com.goodoldtimes.redpower.logic.GateTable;
import com.goodoldtimes.redpower.logic.LatchRule;
import eloraam.logic.Masks;
import eloraam.logic.RenderLogic;
import eloraam.logic.RenderLogicAdv;
import eloraam.logic.RenderLogicArray;
import eloraam.logic.RenderLogicPointer;
import eloraam.logic.RenderLogicSimple;
import eloraam.logic.RenderLogicStorage;
import eloraam.logic.TileLogic;
import eloraam.logic.TileLogicAdv;
import eloraam.logic.TileLogicArray;
import eloraam.logic.TileLogicPointer;
import eloraam.logic.TileLogicStorage;
import eloraam.logic.TilePointerRenderer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.world.World;

/**
 * Draws gates with the original's renderers and with GateGeometry and compares them face by face: the same picture, the
 * same four corners in the same order, the same place on the picture and the same colour. Every state of every gate on
 * every face and rotation, array cells with every neighbour, the pointers at random times, the red dust, and the items as the
 * player sees them in a slot, in a hand and on the ground. With --sample, each state on one face and rotation: enough for a planted fault.
 */
public class Compare {
	private static final int TURNS = 24;
	/** In blocks; the table of the pieces is rounded to a thousandth of a sixteenth, and the original counts pointers in floats. */
	private static final double NEAR = 0.001;
	/** In tiles: the original's margin, which we leave out where a face stops inside its tile. */
	private static final double NEAR_ON_TILE = 0.0011;
	private static final double SAME_COLOUR = 0.001;
	private static final int[][] COUNTS = {{0, 10}, {1, 10}, {7, 10}, {10, 10}, {0, 1}, {1, 1}, {0, 0}};
	/** The order of the original's three families, and of the gates in each. */
	private static final List<GateKind> POINTERS = List.of(GateKind.TIMER, GateKind.SEQUENCER, GateKind.STATE_CELL);
	private static final List<ClockRules> CLOCKS = List.of(ClockRules.TIMER, ClockRules.SEQUENCER, ClockRules.STATE_CELL);
	private static final List<GateKind> SIMPLE = List.of(GateKind.RS_LATCH, GateKind.NOR, GateKind.OR, GateKind.NAND, GateKind.AND, GateKind.XNOR,
			GateKind.XOR, GateKind.PULSE_FORMER, GateKind.TOGGLE_LATCH, GateKind.NOT, GateKind.BUFFER, GateKind.MULTIPLEXER, GateKind.REPEATER,
			GateKind.SYNCHRONIZER, GateKind.RANDOMIZER, GateKind.TRANSPARENT_LATCH, GateKind.LIGHT_SENSOR);
	private static final List<GateKind> CELLS = List.of(GateKind.NULL_CELL, GateKind.INVERT_CELL, GateKind.NON_INVERT_CELL);
	private static final Map<GateKind, GateState.Rule> RULES = Map.of(GateKind.TIMER, ClockRules.TIMER, GateKind.STATE_CELL, ClockRules.STATE_CELL,
			GateKind.RS_LATCH, new LatchRule(), GateKind.PULSE_FORMER, EdgeRules.PULSE_FORMER, GateKind.TOGGLE_LATCH, EdgeRules.TOGGLE_LATCH,
			GateKind.REPEATER, EdgeRules.REPEATER, GateKind.SYNCHRONIZER, EdgeRules.SYNCHRONISER, GateKind.RANDOMIZER, EdgeRules.RANDOMISER,
			GateKind.COUNTER, new CounterRule());
	private static final Map<String, Picture> SHEETS = Map.of("/eloraam/logic/logic1.png", Picture.LOGIC_1, "/eloraam/logic/logic2.png", Picture.LOGIC_2,
			"/eloraam/logic/sensor1.png", Picture.SENSOR, "/eloraam/logic/array1.png", Picture.ARRAY);
	/** The tiles of the game's own sheet. */
	private static final Map<Integer, Picture> TILES = Map.of(6, Picture.SMOOTH_STONE, 16, Picture.COBBLESTONE, 96, Picture.LEVER, 99, Picture.TORCH_LIT,
			115, Picture.TORCH_DARK);

	private final Map<String, int[]> counts = new LinkedHashMap<>();
	private final Map<String, String> firsts = new LinkedHashMap<>();
	private final Block block = new Block(0);
	private final RenderLogic simple = new RenderLogicSimple(block);
	private final RenderLogic pointers = new RenderLogicPointer(block);
	private final RenderLogic storage = new RenderLogicStorage(block);
	private final RenderLogic array = new RenderLogicArray(block);
	private final RenderLogic adv = new RenderLogicAdv(block);
	private final Models models;
	private final boolean sample;
	private int next;

	private Compare(Models models, boolean sample) {
		this.models = models;
		this.sample = sample;
	}

	public static void main(String[] args) throws IOException {
		Compare compare = new Compare(models(), args.length > 0 && args[0].equals("--sample"));
		for (GateKind kind : GateKind.values()) {
			for (Held held : Held.values()) {
				compare.item(kind, held);
			}
			if (kind.family() == GateKind.Family.ARRAY) {
				compare.cells(kind);
			} else if (kind == GateKind.BUS_TRANSCEIVER) {
				compare.transceivers();
			} else {
				compare.states(kind);
			}
		}
		compare.moving();
		boolean wrong = false;
		for (Map.Entry<String, int[]> count : compare.counts.entrySet()) {
			System.out.println(count.getKey() + " cases=" + count.getValue()[0] + " differences=" + count.getValue()[1]
					+ (count.getValue()[1] == 0 ? "" : ", the first: " + compare.firsts.get(count.getKey())));
			wrong |= count.getValue()[1] > 0;
		}
		System.exit(wrong ? 1 : 0);
	}

	private static Models models() throws IOException {
		Map<String, Map<String, List<Quad>>> groups = new HashMap<>();
		Map<String, List<String>> items = new HashMap<>();
		List<Quad> group = null;
		try (BufferedReader in = new BufferedReader(new InputStreamReader(eloraam.core.Files.open("/ours.txt")))) {
			for (String line = in.readLine(); line != null; line = in.readLine()) {
				String[] words = line.split(" ");
				if (words[0].equals("G")) {
					group = new ArrayList<>();
					groups.computeIfAbsent(words[1], name -> new HashMap<>()).put(words[2], group);
				} else if (words[0].equals("I")) {
					items.put(words[1], List.of(words).subList(2, words.length));
				} else {
					double[] n = Arrays.stream(words).mapToDouble(Double::parseDouble).toArray();
					List<Point> points = new ArrayList<>();
					for (int at = 0; at < n.length; at += 8) {
						points.add(new Point(n[at], n[at + 1], n[at + 2], n[at + 3], n[at + 4]));
					}
					group.add(new Quad(Picture.ARRAY, points, GateGeometry.light(n[5], n[6], n[7]), false));
				}
			}
		}
		return new Models(groups, items);
	}

	// ---- the gates in the world ----

	private void states(GateKind kind) {
		int configs = kind == GateKind.REPEATER ? 9 : Math.max(1, kind.configs());
		for (int config = 0; config < configs; config++) {
			switch (kind.family()) {
				case TABLE -> {
					for (int inputs : subsets(GateTable.shown(kind, config))) {
						state(new Look(kind, inputs, 0, 0, config, 0, 0, List.of(), List.of()));
						state(new Look(kind, inputs, GateTable.outputSides(kind, config), 0, config, 0, 0, List.of(), List.of()));
					}
				}
				default -> {
					int sides = switch (kind) {
						case PULSE_FORMER, SEQUENCER -> 0;
						case RANDOMIZER -> FaceFrame.ALL;
						case RS_LATCH, TOGGLE_LATCH, COUNTER -> FaceFrame.RIGHT | FaceFrame.LEFT;
						case REPEATER -> FaceFrame.BACK;
						default -> FaceFrame.RIGHT | FaceFrame.BACK | FaceFrame.LEFT;
					};
					for (int inputs : subsets(sides)) {
						for (int flags = 0; flags < 8; flags++) {
							for (int[] count : kind == GateKind.COUNTER ? COUNTS : new int[][] {{0, 0}}) {
								for (int outputs : outputs(kind, inputs, flags, config, count)) {
									state(new Look(kind, inputs, outputs, flags, config, count[0], count[1], List.of(), List.of()));
								}
							}
						}
					}
				}
			}
		}
	}

	/** The sides that are lit in a state, by the rule of the gate; all that may be, where the rule keeps what was lit. */
	private static List<Integer> outputs(GateKind kind, int inputs, int flags, int config, int[] count) {
		GateState state = new GateState(inputs, 0, flags, config, -1, 0, 0, count[0], count[1], 0, 0, new int[0], new int[0]);
		return switch (kind) {
			case SEQUENCER -> List.of(1, 2, 4, 8);
			case RS_LATCH -> config > 1 ? subsets(FaceFrame.BACK | FaceFrame.FRONT) : List.of(RULES.get(kind).lit(state));
			default -> List.of(RULES.get(kind).lit(state));
		};
	}

	private static List<Integer> subsets(int sides) {
		List<Integer> subsets = new ArrayList<>();
		for (int each = 0; each <= FaceFrame.ALL; each++) {
			if ((each & ~sides) == 0) {
				subsets.add(each);
			}
		}
		return subsets;
	}

	private void state(Look look) {
		for (int turn = 0; turn < TURNS; turn++) {
			if (!sample || turn == next % TURNS) {
				World world = new World();
				TileLogic tile = tile(look, turn);
				put(world, 0, 0, 0, tile);
				gate("state", look, turn, tile, world, false, false);
				dust(look, turn, tile, world);
			}
		}
		next++;
	}

	private void cells(GateKind kind) {
		Random random = new Random(kind.ordinal());
		for (int turn = 0; turn < TURNS; turn++) {
			for (int left = -1; left < TURNS; left++) {
				for (int right = -1; right < TURNS; right++) {
					if (sample && (left + right + turn) % 7 != 0) {
						continue;
					}
					int backFront = random.nextInt(3) == 0 ? 0 : random.nextInt(256);
					Look look = new Look(kind, backFront > 0 ? 10 : 0, 0, random.nextInt(2), 0, 0, 0, List.of(backFront, random.nextInt(256)), List.of());
					World world = new World();
					TileLogic tile = tile(look, turn);
					put(world, 0, 0, 0, tile);
					boolean goesLeft = beside(world, turn, FaceFrame.LEFT, left, random);
					boolean goesRight = beside(world, turn, FaceFrame.RIGHT, right, random);
					gate("array cell", look, turn, tile, world, goesLeft, goesRight);
					if (left == 0 && right == 0) {
						dust(look, turn, tile, world);
					}
				}
			}
		}
	}

	/** Puts a gate beside another, mostly a cell; whether our rule says the raised wire goes on there. */
	private static boolean beside(World world, int turn, int side, int itsTurn, Random random) {
		if (itsTurn < 0) {
			return false;
		}
		GateKind kind = random.nextInt(8) == 0 ? GateKind.NOR : CELLS.get(random.nextInt(3));
		int to = FaceFrame.worldFace(turn / 4, turn % 4, side);
		int way = to % 2 == 0 ? -1 : 1;
		put(world, to / 2 == 2 ? way : 0, to / 2 == 0 ? way : 0, to / 2 == 1 ? way : 0,
				tile(new Look(kind, 0, 0, 0, 0, 0, 0, List.of(0, 0), List.of()), itsTurn));
		return GateGeometry.goesOn(turn / 4, turn % 4, kind, itsTurn / 4, itsTurn % 4);
	}

	private void transceivers() {
		Random random = new Random(1);
		for (int turn = 0; turn < TURNS; turn++) {
			for (int i = 0; i < (sample ? 4 : 200); i++) {
				int inputs = random.nextInt(16) & 5;
				Look look = new Look(GateKind.BUS_TRANSCEIVER, inputs, 0, 0, i % 2, 0, 0, List.of(),
						List.of(random.nextInt(1 << 16), random.nextInt(1 << 16), random.nextInt(1 << 16), random.nextInt(1 << 16)));
				World world = new World();
				TileLogic tile = tile(look, turn);
				put(world, 0, 0, 0, tile);
				gate("transceiver", look, turn, tile, world, false, false);
			}
		}
	}

	private void gate(String what, Look look, int turn, TileLogic tile, World world, boolean goesLeft, boolean goesRight) {
		start();
		renderer(look.kind()).renderWorldBlock(null, world, 0, 0, 0, tile.SubId);
		compare(what, look + " turned " + turn, original(), GateGeometry.placed(look, turn / 4, turn % 4, goesLeft, goesRight, models));
	}

	private RenderLogic renderer(GateKind kind) {
		return POINTERS.contains(kind) ? pointers : SIMPLE.contains(kind) ? simple : CELLS.contains(kind) ? array : kind == GateKind.COUNTER ? storage : adv;
	}

	private static void put(World world, int x, int y, int z, TileLogic tile) {
		tile.x = tile.j = x;
		tile.y = tile.k = y;
		tile.z = tile.l = z;
		tile.world = tile.i = world;
		world.tiles.put(List.of(x, y, z), tile);
	}

	/** The original's gate in the state that a view stands for. */
	private static TileLogic tile(Look look, int turn) {
		GateKind kind = look.kind();
		TileLogic tile;
		if (POINTERS.contains(kind)) {
			tile = new TileLogicPointer();
			tile.SubId = POINTERS.indexOf(kind);
		} else if (SIMPLE.contains(kind)) {
			tile = new TileLogic();
			tile.SubId = SIMPLE.indexOf(kind);
		} else if (CELLS.contains(kind)) {
			TileLogicArray cell = new TileLogicArray();
			cell.SubId = CELLS.indexOf(kind);
			cell.PowerVal1 = look.strengths().get(0).shortValue();
			cell.PowerVal2 = look.strengths().get(1).shortValue();
			tile = cell;
		} else if (kind == GateKind.COUNTER) {
			TileLogicStorage counter = new TileLogicStorage();
			counter.counter.Count = look.count();
			counter.counter.CountMax = look.max();
			tile = counter;
		} else {
			TileLogicAdv transceiver = new TileLogicAdv();
			transceiver.bus.State1 = look.bus().get(0);
			transceiver.bus.State2 = look.bus().get(1);
			tile = transceiver;
		}
		tile.Rotation = turn;
		boolean table = kind.family() == GateKind.Family.TABLE;
		tile.Powered = table ? look.outputs() != 0 : (look.flags() & GateState.POWERED) != 0;
		tile.Disabled = (look.flags() & GateState.DISABLED) != 0;
		tile.Active = (look.flags() & GateState.ACTIVE) != 0;
		tile.PowerState = kind == GateKind.SEQUENCER ? Integer.numberOfTrailingZeros(look.outputs())
				: kind == GateKind.RS_LATCH && look.config() > 1 ? look.inputs() | look.outputs() : look.inputs();
		tile.Deadmap = switch (kind) {
			case NOR, OR, NAND, AND -> Masks.toDead[look.config()];
			case NOT -> Masks.toDeadNot[look.config()];
			case BUFFER -> Masks.toDeadBuf[look.config()];
			default -> look.config();
		};
		return tile;
	}

	// ---- the red dust ----

	/** Every torch the original may choose, with no chance in the place: that is the block's, the same for all gates. */
	private void dust(Look look, int turn, TileLogic tile, World world) {
		int torches = GateParts.torchCount(look.kind(), look.config());
		int lit = GateParts.lit(look.kind(), look.inputs(), look.outputs(), look.flags(), look.config(), look.count(), look.max());
		for (int pick = 0; pick < Math.max(1, torches); pick++) {
			int chosen = pick;
			int[] among = {torches};
			world.dust = null;
			renderer(look.kind()).randomDisplayTick(world, 0, 0, 0, new Random() {
				@Override
				public float nextFloat() {
					return 0.5F;
				}

				@Override
				public int nextInt(int bound) {
					among[0] = bound;
					return Math.min(chosen, bound - 1);
				}
			});
			GateParts.Spot spot = torches == 0 ? null : GateParts.puff(look.kind(), look.config(), lit, pick);
			double[] ours = null;
			if (spot != null) {
				GateParts.Spot at = spot.turned(turn / 4, turn % 4);
				ours = new double[] {at.x() + 0.5, at.y() + 0.7, at.z() + 0.5};
			}
			boolean same = among[0] == torches && (ours == null ? world.dust == null : world.dust != null && near(ours, world.dust, 3, NEAR));
			count("red dust", same, look + " turned " + turn + ", torch " + pick + ": " + Arrays.toString(world.dust) + ", ours " + Arrays.toString(ours));
		}
	}

	// ---- the pointers that move ----

	private void moving() {
		Random random = new Random(2);
		TilePointerRenderer renderer = new TilePointerRenderer();
		for (GateKind kind : POINTERS) {
			for (int i = 0; i < (sample ? 200 : 20000); i++) {
				int turn = i % TURNS;
				int flags = random.nextInt(2) == 0 ? kind == GateKind.STATE_CELL ? GateState.ACTIVE : 0 : random.nextInt(8);
				Look look = new Look(kind, 0, 1, flags, kind == GateKind.TIMER ? 0 : random.nextInt(2), 0, 0, List.of(), List.of());
				TileLogicPointer tile = (TileLogicPointer) tile(look, turn);
				World world = new World();
				put(world, 0, 0, 0, tile);
				world.time = random.nextInt(48000);
				int interval = 20 + random.nextInt(400);
				tile.interval = interval;
				tile.timestart = Math.max(0, world.time - random.nextInt(interval * 3 / 2));
				float partial = random.nextFloat();
				start();
				renderer.render(tile, 0, 0, 0, partial);
				boolean running = CLOCKS.get(POINTERS.indexOf(kind)).runs(GateState.EMPTY.withFlags(flags));
				double turns = GatePointer.turns(kind, flags, look.config(), tile.timestart, interval, running, world.time, world.time, partial);
				compare("pointer", look + " turned " + turn + " at " + world.time + " since " + tile.timestart + " of " + interval, original(),
						GateGeometry.pointer(kind, look.config(), turns, turn / 4, turn % 4));
			}
		}
	}

	// ---- the items ----

	private void item(GateKind kind, Held held) {
		int damage = POINTERS.contains(kind) ? POINTERS.indexOf(kind) : SIMPLE.contains(kind) ? 256 + SIMPLE.indexOf(kind)
				: CELLS.contains(kind) ? 512 + CELLS.indexOf(kind) : kind == GateKind.COUNTER ? 768 : 1024;
		start();
		renderer(kind).renderInvBlock(null, damage);
		compare("item " + held, kind.id(), original().stream().map(quad -> seen(quad, held, true)).toList(),
				GateGeometry.item(kind, models, held).stream().map(quad -> seen(quad, held, false)).toList());
	}

	/**
	 * A face of an item as it is seen, in blocks, around the middle of the block. Now: the angles of the game's block/block.json.
	 *
	 * <p>In a slot, right, up and toward the player: then ItemRenderer:150-164, on a screen whose y goes down; now (30, 225, 0).
	 *
	 * <p>In the hand of another player, from the frame of the arm: then PlayerRenderer:270-276, whose scale also mirrors the
	 * block, here taken back across the gate, from RIGHT to LEFT, which no turn does; now (-90, 180, 0) and then (75, 45, 0). The game now
	 * leans the item 5 degrees less, which is left out: 70 for 75.
	 *
	 * <p>Elsewhere the angles are the same.
	 */
	private static Quad seen(Quad quad, Held held, boolean then) {
		return new Quad(quad.picture(), quad.points().stream().map(point -> {
			double[] at = {point.x(), point.y(), point.z()};
			if (!then) {
				at = new double[] {at[0] - 0.5, at[1] - 0.5, at[2] - 0.5};
			}
			if (held == Held.SLOT) {
				at = then ? aroundX(aroundY(aroundY(at, -90), 45), 210) : aroundX(aroundY(at, 225), 30);
				at = then ? new double[] {at[0], -at[1], -at[2]} : at;
			} else if (held == Held.THIRD_PERSON) {
				// The original's items look along z, so x is across them.
				at = then ? aroundX(aroundY(new double[] {-at[0], -at[1], at[2]}, 45), 20) : aroundX(aroundY(aroundX(aroundY(at, 45), 70), 180), -90);
			}
			return new Point(at[0], at[1], at[2], point.u(), point.v());
		}).toList(), quad.light(), quad.red());
	}

	private static double[] aroundX(double[] at, double degrees) {
		double sin = Math.sin(Math.toRadians(degrees));
		double cos = Math.cos(Math.toRadians(degrees));
		return new double[] {at[0], at[1] * cos - at[2] * sin, at[1] * sin + at[2] * cos};
	}

	private static double[] aroundY(double[] at, double degrees) {
		double sin = Math.sin(Math.toRadians(degrees));
		double cos = Math.cos(Math.toRadians(degrees));
		return new double[] {at[0] * cos + at[2] * sin, at[1], at[2] * cos - at[0] * sin};
	}

	// ---- the comparison ----

	private static void start() {
		Tesselator.INSTANCE.quads.clear();
		Tesselator.INSTANCE.begin();
	}

	/** What the original drew, with the pictures of ours. */
	private static List<Quad> original() {
		return Tesselator.INSTANCE.quads.stream().map(quad -> {
			Picture sheet = SHEETS.get(quad.file());
			double middleU = Arrays.stream(quad.corners()).mapToDouble(corner -> corner[3]).average().orElseThrow();
			double middleV = Arrays.stream(quad.corners()).mapToDouble(corner -> corner[4]).average().orElseThrow();
			int column = (int) (middleU * 16);
			int row = (int) (middleV * 16);
			Picture picture = sheet != null ? sheet : quad.file().isEmpty() ? TILES.get(row * 16 + column) : null;
			if (picture == null) {
				throw new IllegalStateException("a picture we do not know: " + quad.file() + " " + (row * 16 + column));
			}
			float[] colour = quad.colour();
			boolean red = colour[0] > 0 && colour[1] == 0 && colour[2] == 0;
			if (!red && (colour[0] != colour[1] || colour[0] != colour[2])) {
				throw new IllegalStateException("a colour we do not know: " + Arrays.toString(colour));
			}
			return new Quad(picture, Arrays.stream(quad.corners()).map(corner -> new Point(corner[0], corner[1], corner[2],
					sheet != null ? corner[3] : corner[3] * 16 - column, sheet != null ? corner[4] : corner[4] * 16 - row)).toList(), colour[0], red);
		}).toList();
	}

	private void compare(String what, String which, List<Quad> theirs, List<Quad> ours) {
		List<Quad> left = new ArrayList<>(ours);
		Quad missing = null;
		for (Quad quad : theirs) {
			int at = 0;
			while (at < left.size() && !same(quad, left.get(at))) {
				at++;
			}
			if (at < left.size()) {
				left.remove(at);
			} else if (missing == null) {
				missing = quad;
			}
		}
		count(what, !theirs.isEmpty() && missing == null && left.isEmpty(), which + ": the original's " + missing + ", ours " + (left.isEmpty() ? "none" : left.get(0)));
	}

	private static boolean same(Quad a, Quad b) {
		if (a.picture() != b.picture() || a.red() != b.red() || Math.abs(a.light() - b.light()) > SAME_COLOUR) {
			return false;
		}
		double tile = a.picture().ordinal() <= Picture.ARRAY.ordinal() ? 1 / 16.0 : 1;
		for (int turn = 0; turn < 4; turn++) {
			boolean all = true;
			for (int i = 0; i < 4 && all; i++) {
				Point p = a.points().get(i);
				Point q = b.points().get(i + turn & 3);
				all = near(new double[] {p.x(), p.y(), p.z()}, new double[] {q.x(), q.y(), q.z()}, 3, NEAR)
						&& near(new double[] {p.u(), p.v()}, new double[] {q.u(), q.v()}, 2, NEAR_ON_TILE * tile);
			}
			if (all) {
				return true;
			}
		}
		return false;
	}

	private static boolean near(double[] a, double[] b, int length, double most) {
		for (int i = 0; i < length; i++) {
			if (Math.abs(a[i] - b[i]) > most) {
				return false;
			}
		}
		return true;
	}

	private void count(String what, boolean same, String which) {
		int[] count = counts.computeIfAbsent(what, name -> new int[2]);
		count[0]++;
		if (!same) {
			count[1]++;
			firsts.putIfAbsent(what, which);
		}
	}
}
