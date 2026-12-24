package com.goodoldtimes.redpower.micro;

import java.util.Map;
import java.util.SortedMap;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.micro.MicroGeometry.Box;

/**
 * Which part of a block is aimed at. The parts come as boxes by place; where two share the point, the
 * lower place wins. Points are inside the block, 0 to 1.
 * Spec: {@code docs/modpack/redpower-2-hospedeiro.md}, § Mira.
 */
public final class MicroAim {
	/** A click comes from the client with its point rounded. */
	private static final double ROUNDING = 1.0E-4;

	/** The part hit, the face of its box and the point. */
	public record Hit(int place, int face, double x, double y, double z) {
	}

	private MicroAim() {
	}

	/**
	 * The nearest part on a ray; null when it meets none. A ray that starts inside a box hits the side it leaves by.
	 *
	 * @param dx with {@code dy} and {@code dz}, the direction, as long as the ray
	 */
	public static @Nullable Hit aim(SortedMap<Integer, Box> boxes, double x, double y, double z, double dx, double dy, double dz) {
		Hit nearest = null;
		double least = Double.POSITIVE_INFINITY;
		for (Map.Entry<Integer, Box> entry : boxes.entrySet()) {
			Box box = entry.getValue();
			// In the original's order, x, y and z: on an edge the first of them is the face hit.
			for (int face : new int[] {4, 5, 0, 1, 2, 3}) {
				double along = along(face, dx, dy, dz);
				double t = (plane(box, face) - along(face, x, y, z)) / along;
				if (along == 0 || t < 0 || t > 1 || t >= least) {
					continue;
				}
				Hit hit = new Hit(entry.getKey(), face, x + dx * t, y + dy * t, z + dz * t);
				if (isOnFace(box, hit, 0)) {
					nearest = hit;
					least = t;
				}
			}
		}
		return nearest;
	}

	/** The place of the part whose face {@code face} was clicked at a point; -1 when there is none. */
	public static int clicked(SortedMap<Integer, Box> boxes, int face, double x, double y, double z) {
		for (Map.Entry<Integer, Box> entry : boxes.entrySet()) {
			Box box = entry.getValue();
			Hit hit = new Hit(entry.getKey(), face, x, y, z);
			if (Math.abs(plane(box, face) - along(face, x, y, z)) <= ROUNDING && isOnFace(box, hit, ROUNDING)) {
				return hit.place;
			}
		}
		return -1;
	}

	private static boolean isOnFace(Box box, Hit hit, double margin) {
		int axis = hit.face >> 1;
		return (axis == 2 || hit.x >= box.x0() - margin && hit.x <= box.x1() + margin)
				&& (axis == 0 || hit.y >= box.y0() - margin && hit.y <= box.y1() + margin)
				&& (axis == 1 || hit.z >= box.z0() - margin && hit.z <= box.z1() + margin);
	}

	private static double along(int face, double x, double y, double z) {
		return switch (face >> 1) {
			case 0 -> y;
			case 1 -> z;
			default -> x;
		};
	}

	private static double plane(Box box, int face) {
		return switch (face) {
			case 0 -> box.y0();
			case 1 -> box.y1();
			case 2 -> box.z0();
			case 3 -> box.z1();
			case 4 -> box.x0();
			default -> box.x1();
		};
	}
}
