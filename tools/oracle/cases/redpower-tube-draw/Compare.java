import com.goodoldtimes.redpower.machine.TubeItem;
import com.goodoldtimes.redpower.machine.TubeKind;
import com.goodoldtimes.redpower.machine.TubeShape;
import com.goodoldtimes.redpower.machine.TubeShape.Piece;
import com.goodoldtimes.redpower.machine.TubeShape.Place;
import com.goodoldtimes.redpower.machine.TubeShape.Side;
import com.goodoldtimes.redpower.micro.MicroGeometry.Corner;
import eloraam.core.RenderContext;
import eloraam.core.RenderCovers;
import eloraam.core.TubeLib;
import eloraam.machine.RenderRedstoneTube;
import eloraam.machine.RenderTube;
import eloraam.machine.TileRedstoneTube;
import eloraam.machine.TileTube;
import eloraam.machine.TileTubeRenderer;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.client.render.block.BlockRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.ItemRenderer;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Draws tubes with the original's renderers and with TubeShape and compares the surfaces: each one is cut in cells of 1/16
 * of a block, whose planes are told apart to 1/64, and a cell must show the same tiles in the same order, at the same place
 * and with the same colour. Every kind, joined sides, paint and glow; the three items; and the items on their way, with
 * their marks, at every step of the way. It takes a few seconds, so --sample, what a planted fault runs, is all of it too.
 */
public class Compare {
	private static final int CELLS = 16;
	private static final int PLANES = 64;
	/** In tiles: the original's margin of 0.001, which it leaves out in the world. */
	private static final double NEAR = 0.0015;
	/** Ours is rounded to one of 255 steps. */
	private static final double SAME_COLOUR = 0.51 / 255;
	private static final String SHEET = "/eloraam/machine/machine1.png";
	/** How the tiles of a centre are turned when nothing was drawn before it: what RenderTube.java:31 sets. */
	private static final int CENTRE_TURNS = 55;
	/** The numbers of the original's machines. */
	private static final Map<TubeKind, Integer> NUMBERS = Map.of(TubeKind.PNEUMATIC, 8, TubeKind.REDSTONE, 9, TubeKind.RESTRICTION, 10);

	/** One cell of a drawn surface: the tile, the place on it and the colour. */
	private record Cell(int tile, double u, double v, float r, float g, float b) {
		private boolean isNear(Cell other) {
			return tile == other.tile && Math.abs(u - other.u) < NEAR && Math.abs(v - other.v) < NEAR && Math.abs(r - other.r) < SAME_COLOUR
					&& Math.abs(g - other.g) < SAME_COLOUR && Math.abs(b - other.b) < SAME_COLOUR;
		}
	}

	private static final RenderTube RENDERER = new RenderTube(new Block());
	private static final RenderRedstoneTube REDSTONE = new RenderRedstoneTube(new Block());

	private static long cases;
	private static long differences;
	private static int shown;

	public static void main(String[] args) throws ReflectiveOperationException {
		if (args.length > 1 || args.length == 1 && !args[0].equals("--sample")) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		for (TubeKind kind : TubeKind.values()) {
			for (int joined = 0; joined < 64; joined++) {
				for (int paint = 0; paint <= 16; paint++) {
					for (int strength : kind.carriesRedstone() ? new int[] {0, 1, 85, 86, 170, 171, 255} : new int[] {0}) {
						compare(kind + " joined " + joined + " paint " + paint + " strength " + strength, original(kind, joined, paint, strength),
								ours(TubeShape.pieces(kind, joined, paint, (strength + 84) / 85), 0, 0, 0));
					}
				}
			}
		}
		done("tubes in the world");
		for (TubeKind kind : TubeKind.values()) {
			Tesselator.INSTANCE.quads.clear();
			(kind.carriesRedstone() ? REDSTONE : RENDERER).renderInvBlock(new BlockRenderer(), NUMBERS.get(kind) << 8);
			compare("item " + kind, drawn(0.5), ours(TubeShape.itemPieces(kind), 0, 0, 0));
		}
		done("tubes as items");
		for (int side = 0; side < 6; side++) {
			for (int progress = 0; progress <= TubeItem.HALF; progress++) {
				for (boolean leaving : new boolean[] {false, true}) {
					travelling(side, progress, leaving, progress % 17);
				}
			}
		}
		done("items on their way");
		System.out.println("cases=" + cases + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}

	private static void done(String what) {
		System.out.println(what + ": cases so far=" + cases + " differences so far=" + differences);
		shown = 0;
	}

	private static Map<Long, List<Cell>> original(TubeKind kind, int joined, int paint, int strength) throws ReflectiveOperationException {
		World world = new World();
		Tesselator.INSTANCE.quads.clear();
		if (kind.carriesRedstone()) {
			TileRedstoneTube tile = new TileRedstoneTube();
			tile.PowerState = (short) strength;
			tile.paintColor = (byte) paint;
			// Half of them by the signal alone.
			TubeLib.joined = joined & 0b010110;
			tile.wired = joined & 0b101011;
			world.tile = tile;
			// It never sets this one: the original has here what the last thing drawn left.
			context(REDSTONE).setTexFlags(CENTRE_TURNS);
			context(REDSTONE).exactTextureCoordinates = true;
			REDSTONE.renderWorldBlock(new BlockRenderer(), world, 0, 0, 0, NUMBERS.get(kind));
		} else {
			TileTube tile = new TileTube();
			tile.paintColor = (byte) paint;
			TubeLib.joined = joined;
			world.tile = tile;
			RENDERER.renderWorldBlock(new BlockRenderer(), world, 0, 0, 0, NUMBERS.get(kind));
		}
		return drawn(0);
	}

	private static RenderContext context(RenderTube renderer) throws ReflectiveOperationException {
		Field context = RenderCovers.class.getDeclaredField("context");
		context.setAccessible(true);
		return (RenderContext) context.get(renderer);
	}

	private static void travelling(int side, int progress, boolean leaving, int colour) {
		TileTube tile = new TileTube();
		tile.world = new World();
		eloraam.core.TubeItem theirs = new eloraam.core.TubeItem();
		theirs.item = new ItemStack();
		theirs.side = (byte) side;
		theirs.progress = (short) progress;
		theirs.scheduled = leaving;
		theirs.color = (byte) colour;
		tile.flow.contents.add(theirs);
		ItemRenderer items = (ItemRenderer) EntityRenderDispatcher.INSTANCE.getRenderer(ItemEntity.class);
		items.places.clear();
		Tesselator.INSTANCE.quads.clear();
		new TileTubeRenderer().render(tile, 0, 0, 0, 0);

		TubeItem<String> item = new TubeItem<>("");
		item.side = side;
		item.progress = progress;
		item.scheduled = leaving;
		Place place = TubeShape.place(item, 0);
		double[] at = items.places.get(0);
		// It lowers the place by the eyes of an item, which its renderer then makes up for.
		boolean same = Math.abs(at[0] - place.x()) < 1e-6 && Math.abs(at[1] + 0.125 - place.y()) < 1e-6 && Math.abs(at[2] - place.z()) < 1e-6;
		String what = "side " + side + " progress " + progress + (leaving ? " leaving" : "") + " colour " + colour;
		if (!same) {
			cases++;
			wrong(what + ": ours at " + place);
			return;
		}
		// The frame is moved back to the middle of the block, where the grid of the cells is.
		double x = place.x() - 0.5;
		double y = place.y() - 0.5;
		double z = place.z() - 0.5;
		Map<Long, List<Cell>> frame = new HashMap<>();
		for (Tesselator.Quad quad : Tesselator.INSTANCE.quads) {
			cut(frame, quad, -x, -y, -z);
		}
		compare(what, frame, colour == 0 ? Map.of() : ours(List.of(TubeShape.mark(colour)), 0, 0, 0));
	}

	private static Map<Long, List<Cell>> drawn(double moved) {
		Map<Long, List<Cell>> cells = new HashMap<>();
		for (Tesselator.Quad quad : Tesselator.INSTANCE.quads) {
			cut(cells, quad, moved, moved, moved);
		}
		return cells;
	}

	private static void cut(Map<Long, List<Cell>> cells, Tesselator.Quad quad, double x, double y, double z) {
		if (!quad.file().equals(SHEET)) {
			throw new IllegalStateException("drawn with " + quad.file());
		}
		double[][] at = new double[4][];
		double u = 0;
		double v = 0;
		for (int i = 0; i < 4; i++) {
			double[] c = quad.corners()[i];
			at[i] = new double[] {c[0] + x, c[1] + y, c[2] + z, c[3] * 16, c[4] * 16};
			u += c[3] * 4;
			v += c[4] * 4;
		}
		int column = (int) Math.floor(u);
		int row = (int) Math.floor(v);
		for (double[] c : at) {
			c[3] -= column;
			c[4] -= row;
		}
		cut(cells, at, row * 16 + column, quad.colour());
	}

	private static Map<Long, List<Cell>> ours(List<Piece> pieces, double x, double y, double z) {
		Map<Long, List<Cell>> cells = new HashMap<>();
		for (Piece piece : pieces) {
			for (Side side : piece.sides()) {
				double[][] at = new double[4][];
				for (int i = 0; i < 4; i++) {
					Corner c = side.corners().get(i);
					at[i] = new double[] {c.x() + x, c.y() + y, c.z() + z, c.u(), c.v()};
				}
				int argb = side.colour();
				cut(cells, at, side.tile(), new float[] {(argb >> 16 & 0xFF) / 255F, (argb >> 8 & 0xFF) / 255F, (argb & 0xFF) / 255F});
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
		cases++;
		if (!theirs.keySet().equals(ours.keySet())) {
			wrong(what + ": the original draws " + theirs.size() + " cells, we " + ours.size() + ", not the same ones");
			return;
		}
		for (Map.Entry<Long, List<Cell>> entry : theirs.entrySet()) {
			List<Cell> cell = entry.getValue();
			List<Cell> mine = ours.get(entry.getKey());
			boolean same = cell.size() == mine.size();
			for (int i = 0; same && i < cell.size(); i++) {
				same = cell.get(i).isNear(mine.get(i));
			}
			if (!same) {
				wrong(what + ": the original " + cell + ", ours " + mine);
				return;
			}
		}
	}

	private static void wrong(String what) {
		differences++;
		if (shown++ < 4) {
			System.out.println(what);
		}
	}
}
