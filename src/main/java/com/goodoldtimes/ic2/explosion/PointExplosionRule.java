package com.goodoldtimes.ic2.explosion;

import java.util.ArrayList;
import java.util.List;

/**
 * The small box explosion of the dynamite: every block of a box around the centre whose blast
 * resistance is low enough is destroyed, then the living things around are hurt. Pure rule; spec:
 * docs/modpack/industrialcraft-2-explosivos.md, section "Explosão pontual".
 */
public final class PointExplosionRule {
	private PointExplosionRule() {}

	/** Centre coordinate as 1.95b takes it: a negative x or z is lowered by one. */
	public static int centre(int coordinate) {
		return coordinate < 0 ? coordinate - 1 : coordinate;
	}

	/**
	 * Positions of the non-air blocks destroyed in the box of {@code reach} blocks each way around
	 * the centre, in walk order (x, then y, then z): those whose resistance / 10 is at most the size.
	 * The x and z given are the raw block coordinates; {@link #centre} is applied here. Unloaded
	 * positions are left alone.
	 */
	public static List<int[]> destroyed(ExplosionWorld world, int x, int y, int z, float size, int reach) {
		int cx = centre(x);
		int cz = centre(z);
		List<int[]> destroyed = new ArrayList<>();
		for (int bx = cx - reach; bx <= cx + reach; bx++) {
			for (int by = y - reach; by <= y + reach; by++) {
				for (int bz = cz - reach; bz <= cz + reach; bz++) {
					if (!world.loaded(bx, by, bz)) {
						continue;
					}
					double resistance = world.resistance(bx, by, bz);
					if (resistance >= 0 && (float) resistance / 10.0F <= size) {
						destroyed.add(new int[] {bx, by, bz});
					}
				}
			}
		}
		return destroyed;
	}

	/** Radius around the centre in which living things are hurt: twice the size. */
	public static float entityRadius(float size) {
		return size * 2.0F;
	}

	/**
	 * Damage on a living thing; {@code distanceOverSize} is its distance from the centre divided by
	 * {@link #entityRadius}, {@code exposure} the share of the explosion that reaches it (0..1) and
	 * {@code size} the explosion size, as given to {@link #destroyed}. Beyond the radius: 0.
	 */
	public static int damage(double distanceOverSize, double exposure, float size, float factor) {
		if (distanceOverSize > 1.0) {
			return 0;
		}
		double d = push(distanceOverSize, exposure);
		return (int) (((d * d + d) / 2.0 * 8.0 * entityRadius(size) + 1.0) * factor);
	}

	/** Push along the direction from the centre, with the same arguments as {@link #damage}. */
	public static double push(double distanceOverSize, double exposure) {
		if (distanceOverSize > 1.0) {
			return 0.0;
		}
		return (1.0 - distanceOverSize) * exposure;
	}
}
