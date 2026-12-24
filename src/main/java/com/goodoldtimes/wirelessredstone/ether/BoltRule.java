package com.goodoldtimes.wirelessredstone.ether;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The lightning of the ether, with no game class: a broken line with branches, drawn from a seed and
 * cut by the blocks on its way. The spec is the section "Raio" of
 * {@code docs/modpack/wireless-redstone.md}.
 *
 * <p>The same ends, seed and blocks give the same bolt, so the server sends the ends and the seed
 * and the client builds the bolt again.
 */
public final class BoltRule {
	/** Pieces of the trunk of a bolt nothing cuts: seven halvings. */
	public static final int TRUNK_SEGMENTS = 128;
	/** Ticks the bolt takes per block of its length. */
	public static final float TICKS_PER_BLOCK = 3.0F;
	/** The resistance that cuts the trunk; each branching halves it, as it halves the light. */
	public static final float BUDGET = 40.0F;
	/** Added to the resistance of a block each time a segment meets it. */
	public static final float TOLL = 0.3F;
	/** Damage to a player. */
	public static final float PLAYER_DAMAGE = 3.0F;
	/** Damage to any other living creature. */
	public static final float CREATURE_DAMAGE = 5.0F;

	private static final int SHORTEST_LIFE = 10;
	private static final int LIFE_SPREAD = 20;
	/** Below this change of a coordinate, squared, the 1.2.5 trace does not see the faces across it. */
	private static final float FLAT = 1.0E-7F;

	/**
	 * One halving: how far the middle may stray (the bolt's length over {@code calm}), and the chance,
	 * length and widest angle, in radians, of a branch.
	 */
	private record Halving(double calm, double chance, double length, double angle) {
	}

	private static final List<Halving> HALVINGS = List.of(
			new Halving(1.5, 0.7F, 0.7F, 45.0),
			new Halving(4.0, 0.5, 0.8F, 50.0),
			new Halving(15.0, 0.5, 0.9F, 55.0),
			new Halving(30.0, 0.5, 1.0, 60.0),
			new Halving(60.0, 0.0, 0.0, 0.0),
			new Halving(100.0, 0.0, 0.0, 0.0),
			new Halving(400.0, 0.0, 0.0, 0.0));

	/** A point of the world, or a direction. */
	public record Point(double x, double y, double z) {
		static final Point ZERO = new Point(0.0, 0.0, 0.0);

		Point plus(Point o) {
			return new Point(x + o.x, y + o.y, z + o.z);
		}

		Point minus(Point o) {
			return new Point(x - o.x, y - o.y, z - o.z);
		}

		Point times(double d) {
			return new Point(x * d, y * d, z * d);
		}

		double dot(Point o) {
			return x * o.x + y * o.y + z * o.z;
		}

		Point cross(Point o) {
			return new Point(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x);
		}

		double length() {
			return Math.sqrt(dot(this));
		}

		Point unit() {
			double length = length();
			return length == 0.0 ? this : times(1.0 / length);
		}

		/** Turned around the axis by an angle in radians. */
		Point turned(double angle, Point axis) {
			Point unit = axis.unit();
			double cos = Math.cos(angle);
			return times(cos).plus(unit.cross(this).times(Math.sin(angle))).plus(unit.times(unit.dot(this) * (1.0 - cos)));
		}
	}

	/** What stands in a cell: its resistance and the one box around its outline, inside the cell. */
	public record Obstacle(float resistance, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		/** A block that fills its cell. */
		public static Obstacle full(float resistance) {
			return new Obstacle(resistance, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0);
		}

		/** Whether the line goes through a face; a line that begins and ends inside the box does not. */
		private boolean isCrossed(Point from, Point to) {
			Point way = to.minus(from);
			return crossesX(from, way, minX) || crossesX(from, way, maxX)
					|| crossesY(from, way, minY) || crossesY(from, way, maxY)
					|| crossesZ(from, way, minZ) || crossesZ(from, way, maxZ);
		}

		private boolean crossesX(Point from, Point way, double face) {
			double t = (face - from.x) / way.x;
			return isOnTheWay(way.x, t) && isWithin(from.y + way.y * t, minY, maxY) && isWithin(from.z + way.z * t, minZ, maxZ);
		}

		private boolean crossesY(Point from, Point way, double face) {
			double t = (face - from.y) / way.y;
			return isOnTheWay(way.y, t) && isWithin(from.x + way.x * t, minX, maxX) && isWithin(from.z + way.z * t, minZ, maxZ);
		}

		private boolean crossesZ(Point from, Point way, double face) {
			double t = (face - from.z) / way.z;
			return isOnTheWay(way.z, t) && isWithin(from.x + way.x * t, minX, maxX) && isWithin(from.y + way.y * t, minY, maxY);
		}

		private static boolean isOnTheWay(double way, double t) {
			return way * way >= FLAT && t >= 0.0 && t <= 1.0;
		}

		private static boolean isWithin(double value, double min, double max) {
			return value >= min && value <= max;
		}
	}

	/**
	 * What the bolt meets in the world.
	 *
	 * <p>The resistance is today's {@code getExplosionResistance}, with <b>no conversion</b>: the
	 * 1.2.5 getter the bolt read already gave this scale (stone 6, obsidian 1200).
	 */
	@FunctionalInterface
	public interface Obstacles {
		/** The obstacle in the cell, or null for none: air, liquids, fire. */
		Obstacle at(int x, int y, int z);
	}

	/**
	 * A straight piece of the bolt.
	 *
	 * @param light          1 for the trunk, half of it for its branches, and so on
	 * @param number         its place along the way, 0 to 127; a branch goes on from where it leaves
	 * @param branch         0 for the trunk
	 * @param startDirection the direction halfway between the piece before and this one
	 * @param endDirection   the direction halfway between this one and the piece after
	 * @param startSine      by how much the width at the start is divided for the joint to close
	 * @param endSine        the same at the end
	 * @param isFirst        no piece comes before: the start is rounded
	 * @param isLast         no piece comes after: the end is rounded. A piece left last by a cut is not
	 */
	public record Segment(Point start, Point end, float light, int number, int branch, Point startDirection, Point endDirection,
			float startSine, float endSine, boolean isFirst, boolean isLast) {
	}

	/**
	 * A bolt ready to be thrown.
	 *
	 * @param segments the pieces that were not cut, brightest first
	 * @param arrives  whether the trunk gets to the end; when not, the target is freed
	 * @param tip      where the trunk ends: the end, or where it was cut
	 * @param life     ticks the bolt still lives, and hurts, after the travel: 10 to 29
	 */
	public record Bolt(Point start, Point end, long seed, double length, List<Segment> segments, boolean arrives, Point tip, int life) {
		/** Ticks from the throw to the arrival. */
		public int travelTicks() {
			return (int) (length * TICKS_PER_BLOCK);
		}

		/**
		 * Whether the target is jammed, or freed, in this tick. The original never does it when the
		 * travel takes no tick; here it is then done in the first.
		 *
		 * @param tick 1 for the first tick of the bolt
		 */
		public boolean isArrival(int tick) {
			return tick == Math.max(1, travelTicks());
		}

		/** The highest {@link Segment#number} that already hurts in this tick; over 127 after the arrival. */
		public int newestSegment(int tick) {
			return (int) ((float) tick / travelTicks() * TRUNK_SEGMENTS);
		}

		/** Whether this tick is the bolt's last; it still hurts in it. */
		public boolean isLastTick(int tick) {
			return tick >= travelTicks() + life;
		}
	}

	/** The end of a piece while the bolt is broken: the place on the straight line and the stray from it. */
	private record Joint(Point base, Point stray) {
		Point at() {
			return base.plus(stray);
		}
	}

	private static final class Piece {
		final Joint from;
		final Joint to;
		final Point way;
		final float light;
		final int number;
		final int branch;
		Piece before;
		Piece after;

		Piece(Joint from, Joint to, float light, int number, int branch, Piece before) {
			this.from = from;
			this.to = to;
			this.way = to.at().minus(from.at());
			this.light = light;
			this.number = number;
			this.branch = branch;
			this.before = before;
		}
	}

	private BoltRule() {
	}

	/** Builds the bolt from {@code start} to {@code end}. */
	public static Bolt bolt(Point start, Point end, long seed, Obstacles obstacles) {
		Random random = new Random(seed);
		double length = end.minus(start).length();
		int life = SHORTEST_LIFE + random.nextInt(LIFE_SPREAD);
		// The branch each branch leaves; the trunk leaves none.
		List<Integer> parents = new ArrayList<>(List.of(0));
		List<Piece> pieces = List.of(new Piece(new Joint(start, Point.ZERO), new Joint(end, Point.ZERO), 1.0F, 0, 0, null));
		for (Halving halving : HALVINGS) {
			pieces = halve(pieces, halving, length / halving.calm, random, parents);
		}
		pieces.sort(Comparator.<Piece>comparingInt(piece -> piece.branch).thenComparingInt(piece -> piece.number));
		Map<Integer, Integer> last = lastNumbers(pieces, parents, obstacles);
		int trunkEnd = last.get(0);
		Point tip = pieces.get(trunkEnd).to.at();
		List<Segment> segments = pieces.stream()
				.filter(piece -> piece.number <= last.get(piece.branch))
				.sorted(Comparator.comparing((Piece piece) -> piece.light).reversed())
				.map(BoltRule::segment)
				.toList();
		return new Bolt(start, end, seed, length, segments, trunkEnd + 1 >= TRUNK_SEGMENTS, tip, life);
	}

	private static List<Piece> halve(List<Piece> pieces, Halving halving, double stray, Random random, List<Integer> parents) {
		List<Piece> halves = new ArrayList<>();
		for (Piece piece : pieces) {
			Point across = (piece.way.z == 0.0 ? new Point(piece.way.y, -piece.way.x, 0.0) : new Point(0.0, piece.way.z, -piece.way.y)).unit()
					.turned(random.nextFloat() * 360.0F, piece.way);
			Joint middle = new Joint(piece.from.at().plus(piece.way.times(0.5)), across.times((random.nextFloat() - 0.5F) * stray * 2.0));
			Piece first = new Piece(piece.from, middle, piece.light, piece.number * 2, piece.branch, piece.before);
			if (piece.before != null) {
				piece.before.after = first;
			}
			halves.add(first);
			Piece second = new Piece(middle, piece.to, piece.light, piece.number * 2 + 1, piece.branch, first);
			first.after = second;
			// Drawn even when the chance is none: the seed is shared by all that comes after.
			if (random.nextFloat() < halving.chance) {
				halves.add(branch(second, halving, random, parents));
			}
			halves.add(second);
			if (piece.after != null) {
				piece.after.before = second;
			}
		}
		return halves;
	}

	private static Piece branch(Piece beside, Halving halving, Random random, List<Integer> parents) {
		Point way = beside.way;
		Point axis = new Point(0.0, way.z, -way.y).turned(random.nextFloat() * 360.0F, way);
		Point off = way.turned((random.nextFloat() * 0.66F + 0.33F) * halving.angle, axis).times(halving.length);
		parents.add(beside.branch);
		return new Piece(beside.from, new Joint(beside.to.base, beside.to.stray.plus(off)), beside.light / 2.0F, beside.number,
				parents.size() - 1, beside.before);
	}

	/** The number of the last piece kept of each branch, from the pieces in order of branch and number. */
	private static Map<Integer, Integer> lastNumbers(List<Piece> pieces, List<Integer> parents, Obstacles obstacles) {
		Map<Integer, Integer> last = new HashMap<>();
		float spent = 0.0F;
		for (Piece piece : pieces) {
			Integer reached = last.get(piece.branch);
			if (reached == null) {
				// A branch starts with nothing spent, unless what it leaves was cut before it.
				reached = piece.branch == 0 ? 0 : last.get(parents.get(piece.branch));
				last.put(piece.branch, reached);
				spent = piece.branch != 0 && reached < piece.number ? Float.POSITIVE_INFINITY : 0.0F;
			}
			if (spent < BUDGET * piece.light) {
				spent += toll(piece.from.at(), piece.to.at(), obstacles);
				last.put(piece.branch, piece.number);
			}
		}
		return last;
	}

	/** What a piece spends: the first block with a face across it, walking cell by cell. */
	private static float toll(Point from, Point to, Obstacles obstacles) {
		int x = floor(from.x);
		int y = floor(from.y);
		int z = floor(from.z);
		int endX = floor(to.x);
		int endY = floor(to.y);
		int endZ = floor(to.z);
		Point at = from;
		while (true) {
			Obstacle obstacle = obstacles.at(x, y, z);
			Point cell = new Point(x, y, z);
			if (obstacle != null && obstacle.isCrossed(at.minus(cell), to.minus(cell))) {
				return obstacle.resistance + TOLL;
			}
			if (x == endX && y == endY && z == endZ) {
				return 0.0F;
			}
			Point way = to.minus(at);
			double nextX = share(at.x, way.x, x, endX);
			double nextY = share(at.y, way.y, y, endY);
			double nextZ = share(at.z, way.z, z, endZ);
			if (nextX < nextY && nextX < nextZ) {
				at = new Point(endX > x ? x + 1 : x, at.y + way.y * nextX, at.z + way.z * nextX);
				x += Integer.signum(endX - x);
			} else if (nextY < nextZ) {
				at = new Point(at.x + way.x * nextY, endY > y ? y + 1 : y, at.z + way.z * nextY);
				y += Integer.signum(endY - y);
			} else {
				at = new Point(at.x + way.x * nextZ, at.y + way.y * nextZ, endZ > z ? z + 1 : z);
				z += Integer.signum(endZ - z);
			}
		}
	}

	/** The share of the way to the next cell on one axis; more than any other when the cell is already the last. */
	private static double share(double at, double way, int cell, int end) {
		if (cell == end) {
			return Double.POSITIVE_INFINITY;
		}
		// Already on the edge, by rounding: go over it now, never 0 / 0.
		return way == 0.0 ? 0.0 : ((end > cell ? cell + 1 : cell) - at) / way;
	}

	private static int floor(double value) {
		return (int) Math.floor(value);
	}

	private static Segment segment(Piece piece) {
		Point way = piece.way.unit();
		Point startDirection = way;
		Point endDirection = way;
		float startSine = 1.0F;
		float endSine = 1.0F;
		if (piece.before != null) {
			Point other = piece.before.way.unit();
			startDirection = way.plus(other).unit();
			startSine = halfTurnSine(way, other);
		}
		if (piece.after != null) {
			Point other = piece.after.way.unit();
			endDirection = way.plus(other).unit();
			// The original measures this angle from the halfway direction, not from the piece's own.
			endSine = halfTurnSine(endDirection, other);
		}
		return new Segment(piece.from.at(), piece.to.at(), piece.light, piece.number, piece.branch, startDirection, endDirection,
				startSine, endSine, piece.before == null, piece.after == null);
	}

	/** The sine of half the angle between a direction and the opposite of another. */
	private static float halfTurnSine(Point way, Point other) {
		double cosine = Math.clamp(-way.dot(other), -1.0, 1.0);
		return (float) Math.sin(Math.acos(cosine) / 2.0);
	}
}
