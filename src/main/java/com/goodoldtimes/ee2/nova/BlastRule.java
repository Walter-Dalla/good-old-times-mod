package com.goodoldtimes.ee2.nova;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The two explosions of Equivalent Exchange 2: which blocks they destroy, how they push and hurt, and where what they
 * destroyed goes. Pure rule; spec: docs/modpack/equivalent-exchange-2-novas.md.
 */
public final class BlastRule {
	/** Of the nova catalyst and the nova cataclysm. */
	public static final BlastKind NOVA = new BlastKind(0.8F, 0.6F, true, -1, 0.3F, 30, 1.7F, false);
	/** Of the hyperkinetic lens and the armour. */
	public static final BlastKind COMBUSTION = new BlastKind(0.6F, 0.3F, false, 12, 0, 0, 2, true);

	public static final float CATALYST_SIZE = 8;
	public static final float CATACLYSM_SIZE = 16;
	public static final float ARMOR_SIZE = 4;

	/**
	 * The original gave these blocks their resistance only in place, so a nova takes the first one each ray meets and a
	 * combustion goes through them.
	 */
	public static final Set<String> UNDECLARED = Set.of("good-old-times:dark_matter_block", "good-old-times:red_matter_block");

	/** Stacks in a loot ball. */
	public static final int BALL_STACKS = 64;

	/** Rays along each edge of the cube they leave through. */
	private static final int RAYS = 16;

	private BlastRule() {
	}

	/** A sequence of numbers from 0 to 1, without the 1. */
	public interface Draws {
		float next();
	}

	/** The hash is the one of the original's position, because the order of the destroyed blocks comes from it. */
	public record Cell(int x, int y, int z) {
		@Override
		public int hashCode() {
			return x * 8976890 + y * 981131 + z;
		}
	}

	/** A place in the world. */
	public record Point(double x, double y, double z) {
	}

	/** What an entity gets: speed added, in blocks per tick, and damage, 0 = it is not hurt. */
	public record Hit(double x, double y, double z, int damage) {
	}

	/** Items a destroyed block gave. Two stacks with the same key may merge; {@code maxCount} is the size of a full one. */
	public record Drop(String key, int count, int maxCount) {
	}

	/** The stacks of the loot ball, and what did not fit in it and falls at the centre. */
	public record Loot(List<Drop> ball, List<Drop> ground) {
		public Loot {
			ball = List.copyOf(ball);
			ground = List.copyOf(ground);
		}
	}

	/** Size of the explosion of a hyperkinetic lens of this charge. */
	public static float lensSize(int power) {
		return 1 + 2 * (power / 3.0F);
	}

	/**
	 * The positions the explosion clears, in the order to clear them; the air it goes through is among them, for the
	 * smoke. Draws one number for each ray.
	 */
	public static List<Cell> destroyed(BlastKind kind, float size, Point centre, BlastWorld world, Draws draws) {
		Set<Cell> cells = new HashSet<>();
		for (int i = 0; i < RAYS; i++) {
			for (int j = 0; j < RAYS; j++) {
				for (int k = 0; k < RAYS; k++) {
					if (isEdge(i) || isEdge(j) || isEdge(k)) {
						walk(kind, size * (0.7F + draws.next() * kind.spread()), centre, direction(i, j, k), world, cells);
					}
				}
			}
		}
		return new ArrayList<>(cells).reversed();
	}

	private static boolean isEdge(int ray) {
		return ray == 0 || ray == RAYS - 1;
	}

	/** One block long, from the middle of the cube to a point of its faces. */
	private static Point direction(int i, int j, int k) {
		double x = along(i);
		double y = along(j);
		double z = along(k);
		double length = Math.sqrt(x * x + y * y + z * z);
		return new Point(x / length, y / length, z / length);
	}

	private static float along(int ray) {
		return ray / (RAYS - 1.0F) * 2 - 1;
	}

	private static void walk(BlastKind kind, float strength, Point centre, Point direction, BlastWorld world, Set<Cell> cells) {
		float step = kind.step();
		double x = centre.x();
		double y = centre.y();
		double z = centre.z();
		while (strength > 0) {
			Cell cell = new Cell((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
			if (world.loaded(cell.x(), cell.y(), cell.z())) {
				boolean falls = true;
				if (!world.air(cell.x(), cell.y(), cell.z())) {
					float declared = world.resistance(cell.x(), cell.y(), cell.z());
					float resistance = kind.inPlace() ? world.resistanceInPlace(cell.x(), cell.y(), cell.z()) : declared;
					if (resistance > kind.ignored()) {
						strength -= (resistance + kind.added()) * step;
					}
					falls = strength > 0 || declared < kind.weak();
				}
				if (falls) {
					cells.add(cell);
				}
			}
			x += direction.x() * step;
			y += direction.y() * step;
			z += direction.z() * step;
			strength -= step * 0.75F;
		}
	}

	/** How far from the centre an entity is reached. The owner of the explosion never is. */
	public static float reach(BlastKind kind, float size) {
		return size * kind.reach();
	}

	/**
	 * What an entity gets, or null out of reach.
	 *
	 * @param entity its position; a player's is that of the eyes
	 * @param exposure the share of its box that sees the centre, 0 to 1
	 */
	public static Hit hit(BlastKind kind, float size, Point centre, Point entity, double exposure) {
		double x = entity.x() - centre.x();
		double y = entity.y() - centre.y();
		double z = entity.z() - centre.z();
		double distance = (float) Math.sqrt(x * x + y * y + z * z);
		double reach = reach(kind, size);
		double share = distance / reach;
		if (share > 1) {
			return null;
		}
		double force = (1 - share) * exposure;
		int damage = kind.hurts() ? (int) ((force * force + force) / 2 * 8 * reach + 1) : 0;
		if (distance == 0) {
			return new Hit(0, 0, 0, damage); // the original divided by zero here and lost the entity
		}
		return new Hit(x / distance * force, y / distance * force, z / distance * force, damage);
	}

	/** Where the loot ball appears: the corner of the block the owner's eyes are in, or the centre when nobody owns the explosion. */
	public static Point ballAt(Point centre, Point ownerEyes) {
		return ownerEyes == null ? centre : new Point(Math.floor(ownerEyes.x()), Math.floor(ownerEyes.y()), Math.floor(ownerEyes.z()));
	}

	/** Gathers what the blocks gave, in the order they were destroyed. */
	public static Loot loot(List<Drop> drops) {
		List<Drop> ball = new ArrayList<>();
		List<Drop> ground = new ArrayList<>();
		for (Drop drop : drops) {
			int left = drop.count();
			for (int i = 0; i < ball.size() && left > 0; i++) {
				Drop held = ball.get(i);
				int moved = held.key().equals(drop.key()) ? Math.min(left, held.maxCount() - held.count()) : 0;
				if (moved > 0) {
					ball.set(i, new Drop(held.key(), held.count() + moved, held.maxCount()));
					left -= moved;
				}
			}
			if (left > 0) {
				(ball.size() < BALL_STACKS ? ball : ground).add(new Drop(drop.key(), left, drop.maxCount()));
			}
		}
		return new Loot(ball, ground);
	}
}
