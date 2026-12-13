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

	private ExplosionRule() {}

	/** A destroyed block, and whether it may drop its items. */
	public record Destroyed(int x, int y, int z, boolean mayDrop) {}

	/** What an explosion destroys, in the order the rays first hit each block. */
	public record Result(List<Destroyed> destroyed) {
		static final Result NONE = new Result(List.of());
	}

	/** Number of ray directions around each axis for this power. */
	public static int steps(float power) {
		return (int) Math.ceil(Math.PI / Math.atan(1.0 / (power / POWER_PER_STEP)));
	}

	/** Explodes with the given power at the given centre; nothing happens at power 0 or less. */
	public static Result explode(ExplosionWorld world, Random random, double x, double y, double z, float power) {
		if (power <= 0.0F) {
			return Result.NONE;
		}
		Walk walk = new Walk(world, random);
		int steps = steps(power);
		for (int phiN = 0; phiN < 2 * steps; phiN++) {
			for (int thetaN = 0; thetaN < steps; thetaN++) {
				double phi = Math.PI * 2 / steps * phiN;
				double theta = Math.PI / steps * thetaN;
				walk.ray(x, y, z, phi, theta, power);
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

		Walk(ExplosionWorld world, Random random) {
			this.world = world;
			this.random = random;
			this.minY = world.minY();
			this.maxY = world.maxY();
		}

		void ray(double x, double y, double z, double phi, double theta, double power) {
			double dx = Math.sin(theta) * Math.cos(phi);
			double dy = Math.cos(theta);
			double dz = Math.sin(theta) * Math.sin(phi);
			do {
				int bx = (int) x;
				int by = (int) y;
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
				if (absorption > SECONDARY_ABSORPTION) {
					for (int i = 0; i < SECONDARY_RAYS; i++) {
						double phi2 = random.nextDouble() * 2.0 * Math.PI;
						double theta2 = random.nextDouble() * Math.PI;
						ray(x, y, z, phi2, theta2, absorption * SECONDARY_POWER);
					}
				}
				power -= absorption;
				x += dx;
				y += dy;
				z += dz;
			} while (y >= minY && y < maxY + 1);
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
			return new Result(List.copyOf(destroyed));
		}
	}
}
