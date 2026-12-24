import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.goodoldtimes.ee2.stone.StoneAreaRule.Face;
import com.goodoldtimes.ee2.stone.StoneExchangeRule;
import com.goodoldtimes.ee2.stone.StoneExchangeRule.Change;

import ee.ItemPhilosopherStone;
import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Uses the original stone and ours on equal worlds and compares every change and every smoke, in order. First each
 * face, mode and charge on a world of one block; then each old block under each other one, in both dimensions,
 * sneaking or not; then random worlds of a few kinds of block. In the stub world every smoke that may come comes.
 */
public class Compare {
	private static final int RANDOM_WORLDS_PER_USE = 300;
	/** The old blocks (id * 16 + metadata) and what they are today; the first code of a name is the one we write. */
	private static final Map<Integer, String> NAMES = new LinkedHashMap<>();
	private static final Map<String, Integer> CODES = new LinkedHashMap<>();

	private static int cases;
	private static int differences;
	private static int changes;

	static {
		name(0, 0, "air");
		name(1, 0, "stone");
		name(2, 0, "grass_block");
		name(3, 0, "dirt");
		name(4, 0, "cobblestone");
		name(7, 0, "bedrock");
		String[] woods = {"oak", "spruce", "birch", "jungle"};
		for (int kind = 0; kind < 4; kind++) {
			name(6, kind, woods[kind] + "_sapling");
			name(6, kind | 8, woods[kind] + "_sapling");
			name(17, kind, woods[kind] + "_log");
			for (int marks = 0; marks < 16; marks += 4) {
				name(18, kind | marks, woods[kind] + "_leaves");
			}
		}
		name(12, 0, "sand");
		name(13, 0, "gravel");
		name(20, 0, "glass");
		name(24, 0, "sandstone");
		name(24, 1, "chiseled_sandstone");
		name(24, 2, "cut_sandstone");
		name(31, 1, "short_grass");
		name(31, 2, "fern");
		name(32, 0, "dead_bush");
		name(37, 0, "dandelion");
		name(38, 0, "poppy");
		name(39, 0, "brown_mushroom");
		name(40, 0, "red_mushroom");
		name(78, 0, "snow");
		name(86, 0, "pumpkin");
		name(87, 0, "netherrack");
		name(103, 0, "melon");
	}

	private static void name(int id, int meta, String name) {
		NAMES.put(id << 4 | meta, "minecraft:" + name);
		CODES.putIfAbsent("minecraft:" + name, id << 4 | meta);
	}

	public static void main(String[] args) {
		Faults rule = Faults.planted(args.length == 2 && args[0].equals("--fault") ? Integer.parseInt(args[1]) : 0);
		for (Face face : Face.values()) {
			for (int mode = 0; mode < 3; mode++) {
				for (int charge = 0; charge <= 4; charge++) {
					compare(rule, (x, y, z) -> 87 << 4, face, mode, charge, false, false);
				}
			}
		}
		List<Integer> codes = List.copyOf(NAMES.keySet());
		for (int clicked : codes) {
			for (int above : codes) {
				for (int flags = 0; flags < 4; flags++) {
					World.Start start = (x, y, z) -> x != 0 || z != 0 || y < 0 ? 7 << 4 : y == 0 ? clicked : y == 1 ? above : 0;
					for (Face face : Face.values()) {
						compare(rule, start, face, 2, 0, (flags & 1) != 0, (flags & 2) != 0);
					}
				}
			}
		}
		Random random = new Random(31);
		for (int n = 0; n < RANDOM_WORLDS_PER_USE; n++) {
			for (Face face : Face.values()) {
				for (int mode = 0; mode < 3; mode++) {
					for (int charge = 0; charge <= 4; charge++) {
						List<Integer> palette = new ArrayList<>();
						for (int kinds = 2 + random.nextInt(5); kinds > 0; kinds--) {
							palette.add(codes.get(random.nextInt(codes.size())));
						}
						long seed = random.nextLong();
						World.Start start = (x, y, z) -> palette.get(new Random(seed ^ (x * 73856093L + y * 19349663L + z * 83492791L) * 0x5DEECE66DL).nextInt(palette.size()));
						compare(rule, start, face, mode, charge, random.nextBoolean(), random.nextInt(4) == 0);
					}
				}
			}
		}
		System.out.println("changes and smokes of the original: " + changes);
		System.out.println("cases=" + cases + " differences=" + differences);
		System.exit(differences == 0 && changes > 0 ? 0 : 1);
	}

	private static void compare(Faults rule, World.Start start, Face face, int mode, int charge, boolean sneaking, boolean nether) {
		World theirs = new World(start);
		theirs.dimension.yeetsWater = nether;
		PlayerEntity player = new PlayerEntity();
		player.sneaking = sneaking;
		ItemPhilosopherStone stone = new ItemPhilosopherStone();
		stone.mode = mode;
		stone.charge = charge;
		stone.useOn(new ItemStack(), player, theirs, 0, 0, 0, face.ordinal());

		World ours = new World(start);
		use(rule, ours, face, mode, charge, sneaking, nether);
		cases++;
		changes += theirs.log.size();
		if (!ours.log.equals(theirs.log) && differences++ < 5) {
			System.out.println("  DIFF " + NAMES.get(start.at(0, 0, 0)) + " " + face + " mode=" + mode + " charge=" + charge + " sneaking=" + sneaking
					+ " nether=" + nether + "\n    ours     " + first(ours.log) + "\n    original " + first(theirs.log));
		}
	}

	private static List<String> first(List<String> log) {
		return log.subList(0, Math.min(6, log.size()));
	}

	/** The walk of PhilosophersStoneItem.useOn, on the stub world. */
	private static void use(Faults rule, World world, Face face, int mode, int charge, boolean sneaking, boolean nether) {
		int down = rule.clicksBelow(at(world, 0, 0, 0), face) ? -1 : 0;
		String clicked = at(world, 0, down, 0);
		List<int[]> offsets = StoneExchangeRule.changesAlone(clicked) ? List.of(new int[3]) : rule.offsets(face, mode, charge);
		for (int[] offset : offsets) {
			int x = offset[0];
			int y = down + offset[1];
			int z = offset[2];
			String block = at(world, x, y, z);
			if (!rule.sameOrigin(clicked, block)) {
				continue;
			}
			Change change = rule.exchange(block, sneaking, nether, at(world, x, y + 1, z));
			if (change != null) {
				// The plant changes first, quietly.
				if (change.beside() != null && change.beside().y() > 0) {
					world.put(x, y + 1, z, CODES.get(change.beside().block()));
				}
				world.put(x, y, z, CODES.get(change.block()));
				if (change.beside() != null && change.beside().y() < 0) {
					world.put(x, y - 1, z, CODES.get(change.beside().block()));
				}
			}
			if (rule.smokes(block)) {
				world.log.add("largesmoke " + x + " " + (y + 1) + " " + z);
			}
		}
	}

	private static String at(World world, int x, int y, int z) {
		return NAMES.get(world.code(x, y, z));
	}
}
