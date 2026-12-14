package com.goodoldtimes.portalgun.rule;

/**
 * Travel through a portal, with no game class: the column a portal cell watches, whether a body
 * passes this tick, and where, how fast and facing where it leaves the linked portal. The spec is
 * {@code docs/modpack/portal-gun-travessia.md}.
 *
 * <p>Coordinates are block coordinates; a portal cell is the block at {@code (x, y, z)}. Bodies are
 * read by their box and their speed in blocks per tick.
 */
public final class TravelRule {
	/** How far from the cell's centre a body may be and still pass. */
	private static final double CENTRED = 0.45;
	/** How far the body's head or feet may be from the edge of a wall cell. */
	private static final double EDGE = 0.15;
	/** Blocks in front of the portal watched besides the cell itself. */
	private static final int REACH = 4;

	private TravelRule() {
	}

	/** The box a portal cell watches, in whole blocks, minimum corner inclusive and maximum exclusive. */
	public record Column(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
	}

	/** A travelling body: its box and its speed in blocks per tick. */
	public record Body(double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
			double vx, double vy, double vz) {
	}

	/** The cell plus four blocks in front of the portal. */
	public static Column column(PortalPlane plane, int x, int y, int z) {
		return new Column(bound(plane, x, y, z, 0, true), bound(plane, x, y, z, 1, true), bound(plane, x, y, z, 2, true),
				bound(plane, x, y, z, 0, false), bound(plane, x, y, z, 1, false), bound(plane, x, y, z, 2, false));
	}

	/**
	 * Whether the body passes through the cell this tick: centred on it and touching the plane, or
	 * reaching it within the tick; on a wall also with the head near the top of the upper cell or
	 * the feet near the floor of the lower cell.
	 */
	public static boolean passes(PortalPlane plane, int x, int y, int z, Body body) {
		double distX = Math.abs((body.minX() + body.maxX()) / 2.0 - (x + 0.5));
		double distZ = Math.abs((body.minZ() + body.maxZ()) / 2.0 - (z + 0.5));
		double distXZ = (distX + distZ) / 2.0;
		if (plane.set() == PortalPlane.CEILING) {
			double gap = bound(plane, x, y, z, 1, false) - body.maxY();
			return distXZ < CENTRED && (gap == 0.0 || body.vy() > gap && body.vy() > 0.0);
		}
		if (plane.set() == PortalPlane.FLOOR) {
			return distXZ < CENTRED
					&& (body.minY() - y == 0.0 || body.vy() < y - body.minY() && body.vy() < 0.0);
		}
		if (plane.set() != PortalPlane.WALL) {
			return false;
		}
		boolean atEdge = plane.top()
				? body.maxY() - bound(plane, x, y, z, 1, false) < EDGE
				: body.minY() - bound(plane, x, y, z, 1, true) > -EDGE;
		if (!atEdge) {
			return false;
		}
		switch (plane.type()) {
			case 1: {
				double gap = z - body.minZ();
				return distX < CENTRED && (gap == 0.0 || 2.0 * body.vz() < gap);
			}
			case 2: {
				double gap = bound(plane, x, y, z, 0, false) - body.maxX();
				return distZ < CENTRED && (gap == 0.0 || 2.0 * body.vx() > gap);
			}
			case 3: {
				double gap = bound(plane, x, y, z, 2, false) - body.maxZ();
				return distX < CENTRED && (gap == 0.0 || 2.0 * body.vz() > gap);
			}
			case 4: {
				double gap = x - body.minX();
				return distZ < CENTRED && (gap == 0.0 || 2.0 * body.vx() < gap);
			}
			default:
				return false;
		}
	}

	/**
	 * One bound of the watched column along an axis (0 x, 1 y, 2 z), the start or the end. An
	 * unknown wall type falls back to {@code x}, as the original does.
	 */
	private static int bound(PortalPlane plane, int x, int y, int z, int axis, boolean start) {
		int coordinate = axis == 0 ? x : axis == 1 ? y : z;
		int from = coordinate;
		int to = coordinate + 1;
		if (plane.set() == PortalPlane.CEILING && axis == 1) {
			from = y - REACH;
		} else if (plane.set() == PortalPlane.FLOOR && axis == 1) {
			to = y + 1 + REACH;
		} else if (plane.set() == PortalPlane.WALL && axis != 1) {
			int type = plane.type();
			if (type < 1 || type > 4) {
				return x;
			}
			if (type == 1 && axis == 2 || type == 4 && axis == 0) {
				to = coordinate + 1 + REACH;
			} else if (type == 2 && axis == 0 || type == 3 && axis == 2) {
				from = coordinate - REACH;
			}
		} else if (plane.set() != PortalPlane.CEILING && plane.set() != PortalPlane.FLOOR
				&& plane.set() != PortalPlane.WALL) {
			return x;
		}
		return start ? from : to;
	}
}
