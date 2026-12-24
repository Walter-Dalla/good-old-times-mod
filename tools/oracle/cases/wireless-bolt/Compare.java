import com.goodoldtimes.wirelessredstone.ether.BoltRule;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Bolt;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Obstacle;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Point;
import com.goodoldtimes.wirelessredstone.ether.BoltRule.Segment;
import java.util.Random;

/**
 * Throws the same bolts with the original and with BoltRule, from the same seeds and through the same blocks, in the
 * open and in worlds up to almost full: each segment in order, whether the bolt arrives, how long it lives and, for
 * one bolt in twenty, what each of its ticks does.
 *
 * <p>One known difference is counted apart: when the travel takes no tick, the original never jams nor frees the
 * target, and ours does it in the first tick.
 *
 * <p>With --sample, fewer bolts: enough for a planted fault.
 */
public class Compare {
	private static long flights;
	private static long wrongFlights;
	private static long neverArrives;

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !sample) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		Random random = new Random(3);
		int bolts = sample ? 2_000 : 40_000;
		int differences = 0;
		int cut = 0;
		long segments = 0;
		for (int i = 0; i < bolts; i++) {
			World world = new World();
			world.salt = random.nextLong();
			world.density = random.nextInt(4) * random.nextInt(30);
			world.hasCreature = true;
			double reach = i % 50 == 0 ? 0.3 : random.nextBoolean() ? 10 : 40;
			// Some far from the middle of the world, and some flat along z, where the original turns another way.
			Point start = new Point(side(random, reach), side(random, reach) + (random.nextInt(5) == 0 ? 1e6 : 0), side(random, reach));
			Point end = new Point(side(random, reach), start.y() + side(random, reach), random.nextInt(6) == 0 ? start.z() : side(random, reach));
			long seed = random.nextLong();
			WirelessBolt original = new WirelessBolt(world, new Vector3(start.x(), start.y(), start.z()), new Vector3(end.x(), end.y(), end.z()), seed);
			original.defaultFractal();
			original.finalizeBolt();
			WirelessBolt.boltlist.clear();
			Bolt ours = BoltRule.bolt(start, end, seed, (x, y, z) -> {
				int id = world.getBlock(x, y, z);
				Block block = Block.BY_ID[id];
				return id == 0 ? null : new Obstacle(block.getBlastResistance(null), block.minX, block.minY, block.minZ, block.maxX, block.maxY, block.maxZ);
			});
			segments += ours.segments().size();
			cut += original.hits() ? 0 : 1;
			String what = difference(ours, original);
			if (what != null && differences++ < 5) {
				System.out.println("  DIFF bolt " + i + ": " + what);
			}
			if (what == null && i % 20 < 2) {
				fly(ours, original);
			}
		}
		System.out.println("bolts: cases=" + bolts + " differences=" + differences + " (" + segments + " segments, " + cut + " bolts cut)");
		System.out.println("ticks of flying bolts: cases=" + flights + " differences=" + wrongFlights);
		System.out.println("known, not in the line above: " + neverArrives + " bolts with no travel, which in the original never arrive");
		System.exit(differences + wrongFlights == 0 && neverArrives > 0 && cut > 0 && cut < bolts ? 0 : 1);
	}

	private static double side(Random random, double reach) {
		return random.nextDouble() * reach - reach / 2;
	}

	private static String difference(Bolt ours, WirelessBolt original) {
		if (ours.life() != original.particleMaxAge) {
			return "life " + original.particleMaxAge + ", ours " + ours.life();
		}
		if (ours.arrives() != original.hits()) {
			return "arrives " + original.hits() + ", ours " + ours.arrives();
		}
		if (ours.segments().size() != original.segments.size()) {
			return original.segments.size() + " segments, ours " + ours.segments().size();
		}
		Vector3 tip = original.start;
		for (int i = 0; i < ours.segments().size(); i++) {
			Segment one = ours.segments().get(i);
			WirelessBolt.Segment other = original.segments.get(i);
			if (one.number() != other.segmentno || one.branch() != other.splitno || one.light() != other.light) {
				return "another segment in place " + i;
			}
			if (!near(one.start(), other.startpoint.point) || !near(one.end(), other.endpoint.point)) {
				return "place of segment " + i;
			}
			if (!near(one.startDirection(), other.prevdiff) || !near(one.endDirection(), other.nextdiff)) {
				return "direction of the ends of segment " + i;
			}
			if (Math.abs(one.startSine() - other.sinprev) > 1e-4 || Math.abs(one.endSine() - other.sinnext) > 1e-4) {
				return "sine of the ends of segment " + i;
			}
			if (one.isFirst() != (other.prev == null) || one.isLast() != (other.next == null)) {
				return "round ends of segment " + i;
			}
			if (other.splitno == 0) {
				tip = other.endpoint.point;
			}
		}
		return near(ours.tip(), tip) ? null : "tip";
	}

	private static void fly(Bolt ours, WirelessBolt original) {
		boolean hasArrived = false;
		for (int tick = 1; !original.isDead; tick++) {
			original.hurting = 0;
			original.arrived = false;
			original.onUpdate();
			hasArrived |= original.arrived;
			int newest = ours.newestSegment(tick);
			long hurting = ours.segments().stream().filter(segment -> segment.number() <= newest).count();
			boolean arrives = ours.isArrival(tick) && ours.travelTicks() > 0;
			flights++;
			if (hurting != original.hurting || arrives != original.arrived || ours.isLastTick(tick) != original.isDead) {
				wrongFlights++;
			}
		}
		if (!hasArrived && ours.travelTicks() == 0) {
			neverArrives++;
		}
	}

	private static boolean near(Point one, Vector3 other) {
		return Math.abs(one.x() - other.x) < 1e-7 && Math.abs(one.y() - other.y) < 1e-7 && Math.abs(one.z() - other.z) < 1e-7;
	}
}
