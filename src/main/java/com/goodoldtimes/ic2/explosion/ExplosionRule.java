package com.goodoldtimes.ic2.explosion;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The IC2 explosion: rays shot from the centre in every direction, each losing power to the blocks
 * it crosses. Pure rule: it reads an {@link ExplosionWorld} that does not change while the rays run
 * and returns what the binding must destroy. Spec: docs/modpack/industrialcraft-2-explosivos.md.
 */
public final class ExplosionRule {
	/** Power units that make one unit of ray length per step. */
	static final double POWER_PER_STEP = 0.4;
	/** Absorption of air and base absorption of every block. */
	static final double BASE_ABSORPTION = 0.5;
	/** Absorption above which only a whitelisted block counts as solid. */
	static final double UNBREAKABLE_ABSORPTION = 1000.0;
	/** Absorption above which a block throws secondary rays. */
	static final double SECONDARY_ABSORPTION = 10.0;
	static final int SECONDARY_RAYS = 5;
	static final double SECONDARY_POWER = 0.4;
	/** Ray power at or below which a destroyed block may drop. */
	static final double DROP_POWER_LIMIT = 8.0;
	/** Only the rays whose two indices are multiples of this hurt living things. */
	static final int HURT_EVERY = 8;
	/** Squared reach of a hurting ray step. */
	static final double HURT_REACH_SQUARED = 25.0;
	static final int MAX_STACK = 64;

	private ExplosionRule() {}

	/** A destroyed block, and whether it may drop its items. */
	public record Destroyed(int x, int y, int z, boolean mayDrop) {}

	/** A living candidate hit by the explosion: its index in the candidate list, damage and push. */
	public record Hit(int index, int damage, double pushX, double pushY, double pushZ) {}

	/** What an explosion destroys, in the order the rays first hit each block, and whom it hits. */
	public record Result(List<Destroyed> destroyed, List<Hit> hits) {
		static final Result NONE = new Result(List.of(), List.of());
	}

	/** One item stack a destroyed block drops, before merging. */
	public record Drop<K>(int x, int y, int z, K item, int count) {}

	/** A merged stack of at most 64 and where it appears. */
	public record Stack<K>(K item, int count, double x, double y, double z) {}

	/** Number of ray directions around each axis for this power. */
	public static int steps(float power) {
		return (int) Math.ceil(Math.PI / Math.atan(1.0 / (power / POWER_PER_STEP)));
	}

	/** Explodes with the given power at the given centre, hurting nobody. */
	public static Result explode(ExplosionWorld world, Random random, double x, double y, double z, float power) {
		return explode(world, random, x, y, z, power, List.of());
	}

	/**
	 * Explodes with the given power at the given centre; nothing happens at power 0 or less. Each
	 * entry of {@code living} is the x, y, z of a candidate inside the cube of side 2 x power / 0.4
	 * around the centre; each is hit at most once.
	 */
	public static Result explode(ExplosionWorld world, Random random, double x, double y, double z, float power,
			List<double[]> living) {
		if (power <= 0.0F) {
			return Result.NONE;
		}
		Walk walk = new Walk(world, random, x, y, z, living);
		int steps = steps(power);
		for (int phiN = 0; phiN < 2 * steps; phiN++) {
			for (int thetaN = 0; thetaN < steps; thetaN++) {
				double phi = Math.PI * 2 / steps * phiN;
				double theta = Math.PI / steps * thetaN;
				walk.ray(x, y, z, phi, theta, power, phiN % HURT_EVERY == 0 && thetaN % HURT_EVERY == 0);
			}
		}
		return walk.result();
	}

	/** New "may drop" flag of a block hit at this ray power, given its flag so far (null: not hit yet). */
	static boolean mayDrop(Boolean previous, double power) {
		if (previous == null) {
			return power <= DROP_POWER_LIMIT;
		}
		return previous && power <= DROP_POWER_LIMIT;
	}

	/** Push factor on a living thing at this distance from the centre, for this ray power. */
	public static double knockback(double power, double distance) {
		return power / 2.0 / (Math.pow(distance, 0.8) + 1.0);
	}

	/** Damage on a living thing at this distance from the centre, for this ray power. */
	public static int damage(double power, double distance) {
		return (int) Math.pow(knockback(power, distance) * 3.0, 2.0);
	}

	/** Whether a destroyed block that may drop really drops, drawn with the drop rate. */
	public static boolean dropsItems(Random random, float dropRate) {
		return random.nextFloat() <= dropRate;
	}

	/**
	 * Adds the drops up per column pair (x / 2, z / 2) and item, keeping the highest y, and splits
	 * them into stacks of at most 64 at a random spot of the column pair, half a block above.
	 */
	public static <K> List<Stack<K>> mergeDrops(List<Drop<K>> drops, Random random) {
		Map<Long, Map<K, int[]>> columns = new LinkedHashMap<>();
		Map<Long, int[]> columnPos = new LinkedHashMap<>();
		for (Drop<K> drop : drops) {
			int cx = drop.x() / 2;
			int cz = drop.z() / 2;
			long column = (long) cx << 32 | (cz & 0xFFFFFFFFL);
			columnPos.putIfAbsent(column, new int[] {cx, cz});
			int[] sum = columns.computeIfAbsent(column, c -> new LinkedHashMap<>())
					.computeIfAbsent(drop.item(), i -> new int[] {0, drop.y()});
			sum[0] += drop.count();
			sum[1] = Math.max(sum[1], drop.y());
		}
		List<Stack<K>> stacks = new ArrayList<>();
		for (Map.Entry<Long, Map<K, int[]>> column : columns.entrySet()) {
			int[] pos = columnPos.get(column.getKey());
			for (Map.Entry<K, int[]> item : column.getValue().entrySet()) {
				int count = item.getValue()[0];
				double y = item.getValue()[1] + 0.5;
				while (count > 0) {
					int size = Math.min(count, MAX_STACK);
					double x = (pos[0] + random.nextFloat()) * 2.0;
					double z = (pos[1] + random.nextFloat()) * 2.0;
					stacks.add(new Stack<>(item.getKey(), size, x, y, z));
					count -= size;
				}
			}
		}
		return List.copyOf(stacks);
	}

	private static long key(int x, int y, int z) {
		return ((long) x & 0x3FFFFFFL) << 38 | ((long) z & 0x3FFFFFFL) << 12 | ((long) y & 0xFFFL);
	}

	private static final class Walk {
		private final ExplosionWorld world;
		private final Random random;
		private final int minY;
		private final int maxY;
		private final Map<Long, int[]> positions = new LinkedHashMap<>();
		private final Map<Long, Boolean> flags = new LinkedHashMap<>();
		private final double centreX;
		private final double centreY;
		private final double centreZ;
		private final List<double[]> living;
		private final boolean[] hit;
		private int remaining;
		private final List<Hit> hits = new ArrayList<>();

		Walk(ExplosionWorld world, Random random, double centreX, double centreY, double centreZ,
				List<double[]> living) {
			this.world = world;
			this.random = random;
			this.centreX = centreX;
			this.centreY = centreY;
			this.centreZ = centreZ;
			this.living = living;
			this.hit = new boolean[living.size()];
			this.remaining = living.size();
			this.minY = world.minY();
			this.maxY = world.maxY();
		}

		void ray(double x, double y, double z, double phi, double theta, double power, boolean hurts) {
			double dx = Math.sin(theta) * Math.cos(phi);
			double dy = Math.cos(theta);
			double dz = Math.sin(theta) * Math.sin(phi);
			do {
				int bx = (int) x;
				// floor, not the cast: 1.2.5 had no negative y, so both agreed there; below 0 the cast reads one layer up
				int by = (int) Math.floor(y);
				int bz = (int) z;
				if (!world.loaded(bx, by, bz)) {
					return;
				}
				double resistance = world.resistance(bx, by, bz);
				boolean air = resistance < 0;
				double absorption = air ? BASE_ABSORPTION : BASE_ABSORPTION + (resistance + 4.0) * 0.3;
				if (absorption > UNBREAKABLE_ABSORPTION && !world.whitelisted(bx, by, bz)) {
					absorption = BASE_ABSORPTION;
				} else {
					if (absorption > power) {
						return;
					}
					if (!air) {
						mark(bx, by, bz, power);
					}
				}
				if (hurts && remaining > 0) {
					hurt(x, y, z, power);
				}
				if (absorption > SECONDARY_ABSORPTION) {
					for (int i = 0; i < SECONDARY_RAYS; i++) {
						double phi2 = random.nextDouble() * 2.0 * Math.PI;
						double theta2 = random.nextDouble() * Math.PI;
						ray(x, y, z, phi2, theta2, absorption * SECONDARY_POWER, false);
					}
				}
				power -= absorption;
				x += dx;
				y += dy;
				z += dz;
			} while (Math.floor(y) >= minY && Math.floor(y) <= maxY);
		}

		private void hurt(double x, double y, double z, double power) {
			for (int i = 0; i < hit.length; i++) {
				if (hit[i]) {
					continue;
				}
				double[] e = living.get(i);
				double sx = e[0] - x;
				double sy = e[1] - y;
				double sz = e[2] - z;
				if (sx * sx + sy * sy + sz * sz > HURT_REACH_SQUARED) {
					continue;
				}
				double dx = e[0] - centreX;
				double dy = e[1] - centreY;
				double dz = e[2] - centreZ;
				double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
				double factor = knockback(power, distance);
				double scale = distance > 0 ? factor / distance : 0.0;
				hits.add(new Hit(i, damage(power, distance), dx * scale, dy * scale, dz * scale));
				hit[i] = true;
				remaining--;
			}
		}

		private void mark(int x, int y, int z, double power) {
			long key = key(x, y, z);
			Boolean previous = flags.get(key);
			boolean next = mayDrop(previous, power);
			if (previous == null) {
				positions.put(key, new int[] {x, y, z});
			}
			flags.put(key, next);
		}

		Result result() {
			List<Destroyed> destroyed = new ArrayList<>(positions.size());
			for (Map.Entry<Long, int[]> entry : positions.entrySet()) {
				int[] p = entry.getValue();
				destroyed.add(new Destroyed(p[0], p[1], p[2], flags.get(entry.getKey())));
			}
			return new Result(List.copyOf(destroyed), List.copyOf(hits));
		}
	}
}
