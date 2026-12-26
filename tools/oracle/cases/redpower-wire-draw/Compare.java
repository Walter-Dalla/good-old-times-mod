import com.goodoldtimes.redpower.micro.MicroGeometry.Corner;
import com.goodoldtimes.redpower.wiring.WireGeometry;
import com.goodoldtimes.redpower.wiring.WireGeometry.Look;
import com.goodoldtimes.redpower.wiring.WireGeometry.Piece;
import com.goodoldtimes.redpower.wiring.WireGeometry.Side;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.redpower.wiring.WireMask;
import eloraam.control.RenderRibbon;
import eloraam.wiring.RenderRedwire;
import eloraam.wiring.RenderWiring;
import eloraam.wiring.TileInsulatedWire;
import eloraam.wiring.TileRedwire;
import eloraam.wiring.TileWiring;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.block.BlockRenderer;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.world.WorldView;

/**
 * Draws wires with the original's renderers and with WireGeometry and compares the surfaces: each one is cut in cells of
 * 1/16 of a block, whose planes are told apart to 1/64, and a cell must show the same tile, the same place of it and
 * the same colour. The boxes themselves
 * may differ, since the original's share volume. Every wire alone on a face with every mask of joined, inner and outer
 * edges, every jacket, every item, and random wires on many faces. With --sample, fewer: enough for a planted fault.
 */
public class Compare {
	private static final int CELLS = 16;
	private static final int PLANES = 64;
	private static final int MATERIAL = 5;
	/** In tiles: the original's margin (0.001) and its height of 0.188 for 3 sixteenths (0.0005). */
	private static final double NEAR = 0.0026;
	/** Ours is rounded to one of 255 steps. */
	private static final double SAME_COLOUR = 0.51 / 255;
	private static final String SHEET = "/eloraam/wiring/redpower1.png";
	private static final String RIBBON_SHEET = "/eloraam/control/control1.png";
	private static final int RIBBON = 12;

	/** One cell of a drawn surface: the tile (negative: of the material), the place on it and the colour. */
	private record Cell(int tile, double u, double v, float r, float g, float b) {
		private boolean isNear(Cell other) {
			return tile == other.tile && Math.abs(u - other.u) < NEAR && Math.abs(v - other.v) < NEAR && Math.abs(r - other.r) < SAME_COLOUR
					&& Math.abs(g - other.g) < SAME_COLOUR && Math.abs(b - other.b) < SAME_COLOUR;
		}
	}

	private record Wire(WireKind kind, int colour, int strength, int faces, int joined, int around, boolean jacket) {
	}

	private static final RenderRedwire RENDERER = new RenderRedwire(new Block());
	private static final RenderRibbon RIBBON_RENDERER = new RenderRibbon(new Block());

	private static long differences;
	/** Cells that the original draws more than once, always with the same picture unless counted as a difference. */
	private static long twice;
	private static int shown;

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !sample) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		long total = 0;
		List<Wire> wires = new ArrayList<>();
		for (WireKind kind : sample ? new WireKind[] {WireKind.CABLE} : new WireKind[] {WireKind.RED_ALLOY, WireKind.CABLE, WireKind.INSULATED,
				WireKind.RIBBON}) {
			alone(kind, wires);
		}
		total += judge("a wire on one face", wires);

		wires.clear();
		for (int colour = -1; colour < 16; colour++) {
			for (int strength : new int[] {0, 1, 77, 255}) {
				if (colour < 0) {
					wires.add(new Wire(WireKind.RED_ALLOY, colour, strength, 1, 0b0111, 0, true));
					wires.add(new Wire(WireKind.BLUE_ALLOY, colour, strength, 1, 0b0111, 0, true));
					wires.add(new Wire(WireKind.RIBBON, colour, strength, 1, 0b0111, 0, false));
				} else {
					wires.add(new Wire(WireKind.INSULATED, colour, strength, 1, 0b0111, 0, false));
				}
				wires.add(new Wire(WireKind.CABLE, colour, strength, 1, 0b0111, 0, colour < 0));
			}
		}
		total += judge("kinds, colours and strengths", wires);

		wires.clear();
		for (WireKind kind : new WireKind[] {WireKind.RED_ALLOY, WireKind.CABLE, WireKind.BLUE_ALLOY}) {
			for (int open = 0; open < 64; open++) {
				for (int faces = 0; faces < 64; faces++) {
					wires.add(new Wire(kind, -1, open % 2 * 200, faces, open << WireMask.CENTRES, 0, true));
				}
			}
		}
		total += judge("jackets", wires);

		wires.clear();
		Random random = new Random(32);
		for (int i = 0; i < (sample ? 2000 : 60000); i++) {
			WireKind kind = WireKind.values()[random.nextInt(4)];
			int colour = kind == WireKind.INSULATED ? random.nextInt(16) : kind == WireKind.CABLE ? random.nextInt(17) - 1 : -1;
			int around = random.nextInt() & random.nextInt() & WireMask.ALL_EDGES;
			wires.add(new Wire(kind, colour, random.nextInt(256), random.nextInt(64), random.nextInt() & (1 << WireMask.PLACES) - 1, around,
					colour < 0 && random.nextInt(3) == 0));
		}
		total += judge("random wires", wires);

		wires.clear();
		for (int i = 0; i < (sample ? 500 : 15000); i++) {
			wires.add(new Wire(WireKind.RIBBON, -1, 0, random.nextInt(64), random.nextInt() & WireMask.ALL_EDGES,
					random.nextInt() & random.nextInt() & WireMask.ALL_EDGES, false));
		}
		total += judge("random ribbon cables", wires);
		total += items();
		System.out.println("cases=" + total + " cells the original draws twice=" + twice + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}

	/** Every mask of the four edges joined, of the walls beside and of the outer corners. */
	private static void alone(WireKind kind, List<Wire> wires) {
		for (int face = 0; face < 6; face++) {
			for (int masks = 0; masks < 1 << 12; masks++) {
				int faces = 1 << face;
				for (int turn = 0; turn < 4; turn++) {
					faces |= (masks >> 4 + turn & 1) << WireMask.TOWARDS[face][turn];
				}
				wires.add(new Wire(kind, kind == WireKind.INSULATED ? 3 : -1, 0, faces, (masks & 15) << face * 4, (masks >> 8) << face * 4, false));
			}
		}
	}

	private static long judge(String what, List<Wire> wires) {
		long before = differences;
		shown = 0;
		for (Wire wire : wires) {
			compare(wire.toString(), original(wire), ours(WireGeometry.boxes(wire.kind.width(), wire.kind.height(), wire.faces, wire.joined, wire.around,
					wire.jacket), wire.kind, wire.colour, wire.strength));
		}
		System.out.println(what + ": cases=" + wires.size() + " differences=" + (differences - before));
		return wires.size();
	}

	private static long items() {
		long before = differences;
		shown = 0;
		long cases = 0;
		int[][] numbers = {{1, 64}, {2, -1}, {3, 65}, {5, 66}};
		for (int i = 0; i < numbers.length; i++) {
			WireKind kind = WireKind.values()[i];
			for (int colour = kind == WireKind.INSULATED ? 0 : -1; colour < (kind == WireKind.INSULATED || kind == WireKind.CABLE ? 16 : 0); colour++) {
				int meta = kind == WireKind.INSULATED ? colour : colour + 1;
				compare("item " + kind + " " + colour, item(numbers[i][0] << 8 | meta),
						ours(WireGeometry.itemBoxes(kind.width(), kind.height(), false), kind, colour, WireGeometry.itemStrength(kind, false)));
				cases++;
			}
			if (numbers[i][1] > 0) {
				Map<Long, List<Cell>> theirs = item(numbers[i][1] << 8 | MATERIAL);
				theirs.keySet().removeIf(Compare::isInsideTheJacket);
				compare("jacketed item " + kind, theirs,
						ours(WireGeometry.itemBoxes(kind.width(), kind.height(), true), kind, -1, WireGeometry.itemStrength(kind, true)));
				cases++;
			}
		}
		compare("item " + WireKind.RIBBON, item(RIBBON << 8), ours(WireGeometry.itemBoxes(WireKind.RIBBON.width(), WireKind.RIBBON.height(), false),
				WireKind.RIBBON, -1, WireGeometry.itemStrength(WireKind.RIBBON, false)));
		cases++;
		System.out.println("items: cases=" + cases + " differences=" + (differences - before));
		return cases;
	}

	/** The original draws the item of a jacket as three crossed bars, whose faces also run through the middle, where nobody sees them. */
	private static boolean isInsideTheJacket(long key) {
		long plane = (key >> 20) % 1024 - 256;
		long across = (key >> 10) % 1024 - 256;
		long along = key % 1024 - 256;
		return (plane == PLANES / 4 || plane == PLANES * 3 / 4) && across >= CELLS / 4 && across < CELLS * 3 / 4 && along >= CELLS / 4 && along < CELLS * 3 / 4;
	}

	private static Map<Long, List<Cell>> original(Wire wire) {
		TileWiring tile = switch (wire.kind) {
			case RED_ALLOY -> {
				TileRedwire red = new TileRedwire();
				red.PowerState = (short) wire.strength;
				yield red;
			}
			case INSULATED -> {
				TileInsulatedWire insulated = new TileInsulatedWire();
				insulated.PowerState = (short) wire.strength;
				yield insulated;
			}
			default -> new TileWiring();
		};
		tile.Metadata = wire.kind == WireKind.INSULATED ? wire.colour : wire.colour + 1;
		tile.ConSides = wire.faces | (wire.jacket ? 64 : 0);
		tile.CenterPost = MATERIAL;
		tile.joined = wire.joined;
		tile.around = wire.around;
		WorldView world = new WorldView() {
			@Override
			public int getBlock(int i, int j, int k) {
				return 0;
			}

			@Override
			public BlockEntity getBlockEntity(int i, int j, int k) {
				return tile;
			}
		};
		Tesselator.INSTANCE.quads.clear();
		int number = switch (wire.kind) {
			case RED_ALLOY -> 1;
			case INSULATED -> 2;
			case CABLE -> 3;
			case RIBBON -> RIBBON;
			default -> 5;
		};
		renderer(number).renderWorldBlock(new BlockRenderer(), world, 0, 0, 0, number);
		return drawn(0, sheet(number));
	}

	private static Map<Long, List<Cell>> item(int number) {
		Tesselator.INSTANCE.quads.clear();
		renderer(number >> 8).renderInvBlock(new BlockRenderer(), number);
		return drawn(0.5, sheet(number >> 8));
	}

	private static RenderWiring renderer(int kind) {
		return kind == RIBBON ? RIBBON_RENDERER : RENDERER;
	}

	private static String sheet(int kind) {
		return kind == RIBBON ? RIBBON_SHEET : SHEET;
	}

	private static Map<Long, List<Cell>> drawn(double moved, String tiles) {
		Map<Long, List<Cell>> cells = new HashMap<>();
		for (Tesselator.Quad quad : Tesselator.INSTANCE.quads) {
			double[][] at = new double[4][];
			double u = 0;
			double v = 0;
			for (int i = 0; i < 4; i++) {
				double[] c = quad.corners()[i];
				at[i] = new double[] {c[0] + moved, c[1] + moved, c[2] + moved, c[3] * 16, c[4] * 16};
				u += c[3] * 4;
				v += c[4] * 4;
			}
			int column = (int) Math.floor(u);
			int row = (int) Math.floor(v);
			for (double[] c : at) {
				c[3] -= column;
				c[4] -= row;
			}
			int tile = row * 16 + column;
			boolean sheet = quad.file().equals(tiles);
			if (!sheet && !quad.file().equals("cover")) {
				throw new IllegalStateException("drawn with " + quad.file());
			}
			cut(cells, at, sheet ? tile : -1 - tile, quad.colour());
		}
		return cells;
	}

	private static Map<Long, List<Cell>> ours(List<Piece> pieces, WireKind kind, int colour, int strength) {
		Map<Long, List<Cell>> cells = new HashMap<>();
		for (Piece piece : pieces) {
			for (Side side : piece.sides()) {
				double[][] at = new double[4][];
				for (int i = 0; i < 4; i++) {
					Corner c = side.corners().get(i);
					at[i] = new double[] {c.x(), c.y(), c.z(), c.u(), c.v()};
				}
				int tile = side.look() == Look.JACKET ? -1 - (MATERIAL * 8 + side.face()) : WireGeometry.tile(kind, colour, strength > 0, side.look());
				int argb = WireGeometry.colour(kind, side.look(), side.shade(), strength);
				cut(cells, at, tile, new float[] {(argb >> 16 & 0xFF) / 255F, (argb >> 8 & 0xFF) / 255F, (argb & 0xFF) / 255F});
			}
		}
		return cells;
	}

	/** Cuts a quad in cells, each named by its plane, the way it looks and its place on the grid. */
	private static void cut(Map<Long, List<Cell>> cells, double[][] at, int tile, float[] colour) {
		double[] down = new double[5];
		double[] right = new double[5];
		for (int i = 0; i < 5; i++) {
			down[i] = at[1][i] - at[0][i];
			right[i] = at[3][i] - at[0][i];
		}
		double[] normal = {down[1] * right[2] - down[2] * right[1], down[2] * right[0] - down[0] * right[2], down[0] * right[1] - down[1] * right[0]};
		int axis = Math.abs(normal[0]) > 1e-9 ? 0 : Math.abs(normal[1]) > 1e-9 ? 1 : 2;
		int looks = axis * 2 + (normal[axis] > 0 ? 1 : 0);
		int across = (axis + 1) % 3;
		int along = (axis + 2) % 3;
		long plane = Math.round(at[0][axis] * PLANES) + 256;
		boolean downIsAcross = Math.abs(down[across]) > 1e-9;
		int a = downIsAcross ? across : along;
		int b = downIsAcross ? along : across;
		for (int i = first(at[0][a], down[a]); i < last(at[0][a], down[a]); i++) {
			double s = ((i + 0.5) / CELLS - at[0][a]) / down[a];
			for (int j = first(at[0][b], right[b]); j < last(at[0][b], right[b]); j++) {
				double t = ((j + 0.5) / CELLS - at[0][b]) / right[b];
				long key = ((looks * 1024L + plane) * 1024 + (downIsAcross ? i : j) + 256) * 1024 + (downIsAcross ? j : i) + 256;
				cells.computeIfAbsent(key, unused -> new ArrayList<>(1))
						.add(new Cell(tile, at[0][3] + s * down[3] + t * right[3], at[0][4] + s * down[4] + t * right[4], colour[0], colour[1], colour[2]));
			}
		}
	}

	private static int first(double from, double size) {
		return (int) Math.ceil(Math.min(from, from + size) * CELLS - 0.5);
	}

	private static int last(double from, double size) {
		return (int) Math.ceil(Math.max(from, from + size) * CELLS - 0.5);
	}

	private static void compare(String what, Map<Long, List<Cell>> theirs, Map<Long, List<Cell>> ours) {
		String wrong = null;
		for (Map.Entry<Long, List<Cell>> entry : theirs.entrySet()) {
			List<Cell> mine = ours.get(entry.getKey());
			if (entry.getValue().size() > 1) {
				twice++;
			}
			if (mine == null) {
				wrong = "we do not draw " + entry;
			} else if (!entry.getValue().stream().allMatch(cell -> mine.stream().anyMatch(cell::isNear))) {
				wrong = "the original " + entry + ", ours " + mine;
			}
		}
		for (Map.Entry<Long, List<Cell>> entry : ours.entrySet()) {
			if (!theirs.containsKey(entry.getKey())) {
				wrong = "the original does not draw " + entry;
			} else if (entry.getValue().size() > theirs.get(entry.getKey()).size()) {
				wrong = "we draw more than once " + entry;
			}
		}
		if (wrong != null) {
			differences++;
			if (shown++ < 4) {
				System.out.println(what + ": " + wrong);
			}
		}
	}
}
