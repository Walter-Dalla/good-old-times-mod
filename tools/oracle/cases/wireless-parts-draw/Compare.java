import codechicken.core.CoreUtils;
import codechicken.wirelessredstone.redpower.RenderRPWireless;
import codechicken.wirelessredstone.redpower.TileRPJammer;
import codechicken.wirelessredstone.redpower.TileRPReceiver;
import codechicken.wirelessredstone.redpower.TileRPTransmitter;
import codechicken.wirelessredstone.redpower.TileRPWireless;
import codechicken.wirelessredstone.redpower.TileRPWirelessRenderer;
import com.goodoldtimes.client.wirelessredstone.Ours;
import com.goodoldtimes.client.wirelessredstone.Ours.Face;
import com.goodoldtimes.wirelessredstone.WirelessPartCore.View;
import com.goodoldtimes.wirelessredstone.ether.PartRule;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.block.BlockRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.vertex.Tesselator;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

/**
 * Draws the wireless parts with the original's renderers and with WirelessPartGeometry and compares every quad: the
 * texture, each corner in its order (so also which side of it is seen), its place on the texture and its colour. Every
 * type on the six faces with the four rotations, on and off; the pearl and the two numbers at random times, places,
 * frequencies and states; and the three items. The plate, the rods and the dish are exact but for the rod of the
 * jammer, which shows other rows of the skin: there the row expected is worked out from the original's.
 */
public class Compare {
	/** In blocks and in parts of a texture. The bob of a receiver leans by 0.785385 and its pearl by 0.7854. */
	private static final double NEAR = 1e-5;
	private static final String SHEET = "/codechicken/wirelessredstone/redpower/wireless1.png";
	private static final String PEARL = "/codechicken/wirelessredstone/core/hedronmap.png";
	private static final String FIRE = "/mob/fire.png";
	/** The game's own sheet, where the obsidian is. */
	private static final String BLOCKS = "";
	/** The rotation the original gives to an item, as if it lay on the floor. */
	private static final int ITEM_ROTATION = 3;

	/** What is drawn: the texture, the corners, the light and whether the light of the directions is on it. */
	private record Drawn(String file, double[][] corners, float light, boolean lit) {
		private boolean isNear(Drawn other) {
			if (!file.equals(other.file) || lit != other.lit || Math.abs(light - other.light) > 1e-5) {
				return false;
			}
			for (int i = 0; i < 4; i++) {
				for (int j = 0; j < 5; j++) {
					if (Math.abs(corners[i][j] - other.corners[i][j]) > NEAR) {
						return false;
					}
				}
			}
			return true;
		}

		@Override
		public String toString() {
			return file + " " + Arrays.deepToString(corners) + " light " + light + (lit ? " lit" : "");
		}
	}

	private static final RenderRPWireless BLOCK_RENDERER = new RenderRPWireless(new Block());
	private static final TileRPWirelessRenderer PEARL_RENDERER = new TileRPWirelessRenderer();
	private static long differences;
	private static int shown;

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !sample) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		long blocks = 0;
		long pearls = 0;
		Random random = new Random(83);
		for (int type = 0; type < 3; type++) {
			for (int face = 0; face < 6; face++) {
				for (int rotation = 0; rotation < 4; rotation++) {
					for (boolean on : new boolean[] {false, true}) {
						block(type, face, rotation, on, random.nextFloat());
						blocks++;
					}
					for (int i = 0; i < (sample ? 5 : 2000); i++) {
						perFrame(type, face, rotation, random);
						pearls++;
					}
				}
			}
		}
		long distances = 0;
		for (int type = 0; type < 3; type++) {
			for (int i = 0; i < 2000; i++) {
				distance(type, random);
				distances++;
			}
		}
		long items = 0;
		for (int type = 0; type < 3; type++) {
			for (int i = 0; i < 50; i++) {
				item(type, random);
				items++;
			}
		}
		differences += Ours.wrongSides;
		System.out.println("cases=" + (blocks + pearls + distances + items) + " blocks=" + blocks + " pearls and numbers=" + pearls + " distances=" + distances + " items=" + items
				+ " sides that look another way=" + Ours.wrongSides + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}

	private static TileRPWireless tile(int type, int face, int rotation, boolean on) {
		TileRPWireless tile = switch (type) {
			case PartRule.TRANSMITTER -> new TileRPTransmitter();
			case PartRule.RECEIVER -> new TileRPReceiver();
			default -> new TileRPJammer();
		};
		tile.Rotation = face << 2 | rotation;
		tile.Powered = on;
		return tile;
	}

	private static void block(int type, int face, int rotation, boolean on, float brightness) {
		TileRPWireless tile = tile(type, face, rotation, on);
		Block.light = brightness;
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
		BLOCK_RENDERER.renderWorldBlock(new BlockRenderer(), world, 0, 0, 0, 0);
		// In a chunk no light of the directions is on; the original's own shades are in the colour.
		List<Drawn> ours = still(type, face, rotation, on, false, brightness);
		compare("block " + type + " on " + face + " turned " + rotation, theirs(false, 0), ours.stream().map(quad -> unlit(quad)).toList());
	}

	private static Drawn unlit(Drawn quad) {
		return new Drawn(quad.file, quad.corners, quad.light, false);
	}

	/** The plate and what stands on it. The rod of a transmitter and of a jammer has the brightness of the place; the dish, none. */
	private static List<Drawn> still(int type, int face, int rotation, boolean on, boolean item, float brightness) {
		List<Drawn> ours = new ArrayList<>();
		for (Face side : Ours.plate(on, item, face, rotation)) {
			ours.add(new Drawn(SHEET, side.corners(), side.light(), true));
		}
		switch (type) {
			case PartRule.TRANSMITTER -> add(ours, BLOCKS, Ours.obsidianRod(face, rotation), brightness);
			case PartRule.RECEIVER -> {
				add(ours, BLOCKS, Ours.dishRods(face, rotation), 1);
				add(ours, SHEET, Ours.dish(face, rotation), 1);
			}
			default -> add(ours, FIRE, Ours.blazeRod(face, rotation), brightness);
		}
		return ours;
	}

	private static void add(List<Drawn> to, String file, List<Face> faces, float light) {
		for (Face face : faces) {
			to.add(new Drawn(file, face.corners(), light, false));
		}
	}

	private static void perFrame(int type, int face, int rotation, Random random) {
		TileRPWireless tile = tile(type, face, rotation, random.nextBoolean());
		tile.Disabled = random.nextInt(4) == 0;
		tile.Deadmap = random.nextBoolean() ? 0 : random.nextInt(256);
		tile.currentfreq = random.nextInt(5) == 0 ? 0 : random.nextInt(5001);
		tile.spinoffset = random.nextInt(200000) - 100000;
		tile.j = random.nextInt(4001) - 2000;
		tile.k = random.nextInt(256);
		tile.l = random.nextInt(4001) - 2000;
		World.ONLY.time = 100000 + random.nextInt(10_000_000);
		Block.light = random.nextFloat();
		float partial = random.nextFloat();
		int seed = random.nextInt();
		World.ONLY.random = new Random(seed);

		Tesselator.INSTANCE.quads.clear();
		TextRenderer.LINES.clear();
		PEARL_RENDERER.render(tile, 0, 0, 0, partial);

		int frequency = type == PartRule.JAMMER ? PartRule.jammerFrequency(0, new Random(seed)::nextInt) : 0;
		View part = new View(type, face, rotation, tile.Powered, tile.Disabled, tile.currentfreq, tile.Deadmap, tile.spinoffset);
		double[] now = Ours.pearlNow(part, frequency, Block.light, tile.j, tile.k, tile.l, World.ONLY.time, partial);
		List<Drawn> ours = new ArrayList<>();
		add(ours, PEARL, Ours.pearl(type, (float) now[0], now[1], face, rotation), (float) now[2]);
		String what = "pearl " + type + " on " + face + " turned " + rotation;
		compare(what, theirs(false, 0), ours);
		numbers(what, type, face, rotation, tile.currentfreq);
	}

	/** From near and from far of 64 blocks: what is drawn per frame, against the game's own condition. */
	private static void distance(int type, Random random) {
		TileRPWireless tile = tile(type, 0, 0, false);
		tile.x = random.nextInt(4001) - 2000;
		tile.y = random.nextInt(256);
		tile.z = random.nextInt(4001) - 2000;
		BlockEntityRenderDispatcher camera = new BlockEntityRenderDispatcher();
		// One time in four at 64 blocks along an axis, where the pearl is not drawn any more.
		double far = random.nextInt(4) == 0 ? 64 : 60 + random.nextDouble() * 8;
		double turn = far == 64 ? 0 : random.nextDouble() * 6;
		camera.cameraX = tile.x + 0.5 + far * Math.cos(turn);
		camera.cameraY = tile.y + 0.5;
		camera.cameraZ = tile.z + 0.5 + far * Math.sin(turn);
		boolean near = camera.draws(tile);
		boolean[] expected = {type != PartRule.RECEIVER, near, near && type != PartRule.JAMMER};
		boolean[] seen = Ours.seen(type, tile.squaredDistanceTo(camera.cameraX, camera.cameraY, camera.cameraZ));
		if (!Arrays.equals(expected, seen)) {
			differ("type " + type + " from " + far + ": " + Arrays.toString(seen) + " instead of " + Arrays.toString(expected));
		}
	}

	private static void numbers(String what, int type, int face, int rotation, int frequency) {
		List<TextRenderer.Line> lines = TextRenderer.LINES;
		if (lines.size() != (type == PartRule.JAMMER ? 0 : 2)) {
			differ(what + ": " + lines.size() + " numbers");
			return;
		}
		for (TextRenderer.Line line : lines) {
			if (!line.text().equals(Integer.toString(frequency)) || line.lit() || line.colour() != 0 || line.y() != 0
					|| line.x() != -(line.text().length() * 6) / 2) {
				differ(what + ": " + line);
			}
		}
		// Both say the same, so the order in which they are drawn is of no account.
		if (!lines.isEmpty() && !(isAt(lines.get(0), false, face, rotation) && isAt(lines.get(1), true, face, rotation))
				&& !(isAt(lines.get(0), true, face, rotation) && isAt(lines.get(1), false, face, rotation))) {
			differ(what + ": the numbers are elsewhere, the first at " + Arrays.deepToString(lines.get(0).at()));
		}
	}

	/** Three points of the text settle where it is, its size and which way it is read. */
	private static boolean isAt(TextRenderer.Line line, boolean second, int face, int rotation) {
		for (int[] point : new int[][] {{0, 0}, {10, 0}, {0, 10}}) {
			double[] ours = Ours.onNumber(second, point[0], point[1], face, rotation);
			for (int axis = 0; axis < 3; axis++) {
				if (Math.abs(line.at()[axis][0] * point[0] + line.at()[axis][1] * point[1] + line.at()[axis][3] - ours[axis]) > NEAR) {
					return false;
				}
			}
		}
		return true;
	}

	private static void item(int type, Random random) {
		World.ONLY.time = random.nextInt(10_000_000);
		CoreUtils.frame = random.nextFloat();
		// The original numbers the receiver before the transmitter.
		int number = type == PartRule.JAMMER ? 2 : 1 - type;
		Tesselator.INSTANCE.quads.clear();
		BLOCK_RENDERER.renderInvBlock(new BlockRenderer(), number << 8);
		List<Drawn> ours = still(type, 0, ITEM_ROTATION, false, true, 1);
		double bob = PartRule.bob(World.ONLY.time, 0, 0, 0, CoreUtils.frame, PartRule.bobAmplitude(type));
		add(ours, PEARL, Ours.pearl(type, 0, bob, 0, ITEM_ROTATION), 1);
		compare("item " + type, theirs(true, 0.5), ours);
	}

	private static List<Drawn> theirs(boolean item, double moved) {
		List<Drawn> drawn = new ArrayList<>();
		Tesselator.INSTANCE.end();
		for (Tesselator.Quad quad : Tesselator.INSTANCE.quads) {
			double[][] corners = new double[4][];
			for (int i = 0; i < 4; i++) {
				double[] c = quad.corners()[i];
				corners[i] = new double[] {c[0] + moved, c[1] + moved, c[2] + moved, c[3], c[4]};
				if (quad.file().equals(BLOCKS)) {
					// On the tile of obsidian alone.
					corners[i][3] = c[3] * 16 - 5;
					corners[i][4] = c[4] * 16 - 2;
				} else if (quad.file().equals(FIRE)) {
					corners[i][4] = todaysRow(c[4] * 32, isSide(quad)) / 32;
				}
			}
			float[] colour = quad.colour();
			if (colour[0] != colour[1] || colour[0] != colour[2]) {
				throw new IllegalStateException("a colour");
			}
			drawn.add(new Drawn(quad.file(), corners, colour[0], item && quad.lit()));
		}
		return drawn;
	}

	private static boolean isSide(Tesselator.Quad quad) {
		return Arrays.stream(quad.corners()).anyMatch(c -> Math.abs(c[4] * 32 - 26) < 1e-3);
	}

	/** Rows 16 to 26 of the old skin, along the rod, are rows 18 to 26 of the new one; the end of the rod has the same rows in both. */
	private static double todaysRow(double row, boolean side) {
		return side ? 18 + (row - 16) * 0.8 : row;
	}

	private static void compare(String what, List<Drawn> theirs, List<Drawn> ours) {
		List<Drawn> left = new ArrayList<>(ours);
		for (Drawn quad : theirs) {
			boolean found = false;
			for (int i = 0; i < left.size() && !found; i++) {
				if (quad.isNear(left.get(i))) {
					left.remove(i);
					found = true;
				}
			}
			if (!found) {
				differ(what + ": we do not draw " + quad);
				return;
			}
		}
		if (!left.isEmpty() || theirs.isEmpty()) {
			differ(what + ": the original does not draw " + left);
		}
	}

	private static void differ(String what) {
		differences++;
		if (shown++ < 6) {
			System.out.println(what);
		}
	}
}
