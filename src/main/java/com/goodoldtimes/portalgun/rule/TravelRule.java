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
	/** From a wall toward a floor or ceiling, a living entity's horizontal speed is multiplied by this. */
	private static final double LIVING_SCALE = 4.0;
	/** And by this as well when it is not on the ground. */
	private static final double AIR_SCALE = 0.587167162;
	/** An energy pellet leaves this far above the base of its exit cell, however it entered. */
	private static final double PELLET_HEIGHT = 0.5;

	private TravelRule() {
	}

	/** The box a portal cell watches, in whole blocks, minimum corner inclusive and maximum exclusive. */
	public record Column(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
	}

	/** A travelling body: its box and its speed in blocks per tick. */
	public record Body(double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
			double vx, double vy, double vz) {
	}

	/** A block position. */
	public record Cell(int x, int y, int z) {
	}

	/**
	 * A body entering a portal cell.
	 *
	 * @param plane        the entered cell's plane (its {@code top} says which of the two cells)
	 * @param cell         the entered cell
	 * @param exitPlane    the linked portal's plane; its {@code top} is not read
	 * @param exitCell     the linked portal's cell that owns the link (not the top one)
	 * @param exitTopCell  the linked portal's top cell
	 * @param body         the body's box and speed before the travel
	 * @param feetY        the height of the body's feet
	 * @param yaw          the body's own yaw (0 = +z, 90 = -x)
	 * @param legacyOffset the original's height of {@code y} above the feet: {@code 1.62F} for
	 *                     players, half the height for things such as items, carts and cubes, 0 for
	 *                     creatures and shots
	 * @param living       a living entity (it jumps where other entities are pushed up)
	 * @param onGround     the body stands on the ground
	 * @param pellet       an energy pellet: it leaves at a fixed height, none of the pushes and least
	 *                     speeds of the others apply to it, and its fall is left alone
	 */
	public record Entry(PortalPlane plane, Cell cell, PortalPlane exitPlane, Cell exitCell, Cell exitTopCell,
			Body body, double feetY, float yaw, float legacyOffset, boolean living, boolean onGround, boolean pellet) {
	}

	/**
	 * Where and how a body leaves the linked portal.
	 *
	 * @param jump      a living entity jumps right after being placed (the jump's own speed is the
	 *                  game's; {@code vy} is the speed before it)
	 * @param clearFall the fall distance is reset now
	 * @param rising    the body leaves going up or level (or jumps): the exit portal keeps it and
	 *                  resets its fall distance once it stops rising
	 */
	public record Exit(double x, double feetY, double z, double vx, double vy, double vz, float yaw,
			boolean jump, boolean clearFall, boolean rising) {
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
	 * Where, how fast and facing where the body leaves the linked portal: at the centre of the cell
	 * {@link #exitCell} picks.
	 */
	public static Exit exit(Entry entry) {
		Exit exit = entry.plane().set() == PortalPlane.WALL ? fromWall(entry) : fromFloorOrCeiling(entry);
		return entry.pellet()
				? new Exit(exit.x(), pelletHeight(entry), exit.z(), exit.vx(), exit.vy(), exit.vz(), exit.yaw(), false, false, false)
				: exit;
	}

	/**
	 * A fixed height over the exit cell; from the top cell of a floor or ceiling into a wall, one block
	 * more: the pellet leaves by the upper half of the wall portal.
	 */
	private static double pelletHeight(Entry entry) {
		boolean upperHalf = entry.plane().set() != PortalPlane.WALL && entry.exitPlane().set() == PortalPlane.WALL && entry.plane().top();
		return exitCell(entry).y() + PELLET_HEIGHT + (upperHalf ? 1.0 : 0.0);
	}

	/**
	 * The linked cell the body leaves from: the cell of the same kind (top for top), except a floor
	 * or ceiling entry toward a wall, which always leaves from the wall's cell that owns the link.
	 */
	public static Cell exitCell(Entry entry) {
		if (entry.plane().set() != PortalPlane.WALL && entry.exitPlane().set() == PortalPlane.WALL) {
			return entry.exitCell();
		}
		return entry.plane().top() ? entry.exitTopCell() : entry.exitCell();
	}

	private static Exit fromWall(Entry entry) {
		PortalPlane in = entry.plane();
		PortalPlane out = entry.exitPlane();
		Body body = entry.body();
		float offset = entry.legacyOffset();
		double y = entry.feetY() + offset;
		int typeDiff = out.type() - in.type();
		Cell target = exitCell(entry);
		double moX = body.vx();
		double moZ = body.vz();
		double vx = body.vx();
		double vy = body.vy();
		double vz = body.vz();
		float yaw = entry.yaw();
		double placedY;
		boolean jump = false;
		if (out.set() == PortalPlane.CEILING || out.set() == PortalPlane.FLOOR) {
			if (entry.living()) {
				if (!entry.onGround()) {
					moX *= AIR_SCALE;
					moZ *= AIR_SCALE;
				}
				moX *= LIVING_SCALE;
				moZ *= LIVING_SCALE;
			}
			float rotYaw = 0.0F;
			rotYaw += typeDiff * 90.0F;
			yaw = (yaw + rotYaw) % 360.0F;
			if (out.set() == PortalPlane.CEILING) {
				placedY = in.top()
						? target.y() + (y - entry.cell().y())
						: target.y() + (y - entry.cell().y() - offset);
				vy = switch (in.type()) {
					case 1 -> moZ;
					case 2 -> -moX;
					case 3 -> -moZ;
					case 4 -> moX;
					default -> vy;
				};
			} else {
				placedY = target.y() + (0.1 + offset);
				vy = switch (in.type()) {
					case 1 -> -moZ;
					case 2 -> moX;
					case 3 -> moZ;
					case 4 -> -moX;
					default -> vy;
				};
				if (vy <= 0.2 && !entry.pellet()) {
					if (entry.living()) {
						jump = true;
					} else {
						vy += 0.1;
					}
				}
			}
			vx = 0.0;
			vz = 0.0;
		} else {
			float rotYaw = -180.0F;
			rotYaw += typeDiff * 90.0F;
			yaw = (yaw + rotYaw) % 360.0F;
			placedY = target.y() + (y - entry.cell().y() + 0.01);
			if (typeDiff == -3 || typeDiff == 1) {
				vx = moZ;
				vz = -moX;
			} else if (typeDiff == -1 || typeDiff == 3) {
				vx = -moZ;
				vz = moX;
			} else if (typeDiff == 0) {
				vx = -moX;
				vz = -moZ;
			}
		}
		return new Exit(target.x() + 0.5, placedY - offset, target.z() + 0.5, vx, vy, vz, yaw, jump, false,
				jump || vy >= 0.0);
	}

	private static Exit fromFloorOrCeiling(Entry entry) {
		PortalPlane in = entry.plane();
		PortalPlane out = entry.exitPlane();
		Body body = entry.body();
		float offset = entry.legacyOffset();
		double y = entry.feetY() + offset;
		int typeDiff = out.type() - in.type();
		Cell target = exitCell(entry);
		float yaw = entry.yaw();
		double vy = body.vy();
		Horizontal turned = turnFlat(typeDiff, body.vx(), body.vz());
		double vx = turned.vx();
		double vz = turned.vz();
		double placedY;
		boolean jump = false;
		boolean clearFall = false;
		if (out.set() == PortalPlane.CEILING || out.set() == PortalPlane.FLOOR) {
			float rotYaw = 0.0F;
			rotYaw += typeDiff * 90.0F;
			yaw = (yaw + rotYaw) % 360.0F;
		}
		if (in.set() == PortalPlane.CEILING && out.set() == PortalPlane.CEILING) {
			vy *= -1.0;
			placedY = target.y() + (y - entry.cell().y() - 0.2);
		} else if (in.set() == PortalPlane.CEILING && out.set() == PortalPlane.FLOOR) {
			placedY = target.y() + (y - entry.cell().y() + 0.1);
			if (vy <= 0.1 && !entry.pellet()) {
				if (entry.living()) {
					jump = true;
				} else {
					vy += 0.11;
				}
			}
		} else if (in.set() == PortalPlane.FLOOR && out.set() == PortalPlane.CEILING) {
			placedY = target.y() + (1.0 - (body.maxY() - y) - 0.1);
		} else if (in.set() == PortalPlane.FLOOR && out.set() == PortalPlane.FLOOR) {
			placedY = target.y() + (y - entry.cell().y() + 0.1);
			vy *= -1.0;
			if (entry.living()) {
				vy = vy < 0.7 ? vy - vy / 20.0 : vy + vy / 12.0;
			} else if (!entry.pellet()) {
				vy = vy + vy / 3.0;
			}
			if ((vy <= 0.1 || entry.onGround()) && !entry.pellet()) {
				if (entry.living()) {
					jump = true;
				} else {
					vy += 0.2;
				}
			}
		} else {
			boolean fromCeiling = in.set() == PortalPlane.CEILING;
			if (fromCeiling) {
				placedY = target.y() + (0.1 + offset);
				if (vy < 0.17 && !entry.pellet()) {
					vy = 0.17;
				}
			} else {
				placedY = target.y() + (offset + 0.05);
				if (vy > -0.17) {
					vy = -0.17;
				}
				if (!entry.pellet()) {
					vy *= 1.2;
				}
			}
			double speed = fromCeiling ? vy : -vy;
			vx = 0.0;
			vz = 0.0;
			switch (out.type()) {
				case 1 -> {
					vz = speed;
					yaw = 0.0F;
				}
				case 2 -> {
					vx = -speed;
					yaw = 90.0F;
				}
				case 3 -> {
					vz = -speed;
					yaw = 180.0F;
				}
				case 4 -> {
					vx = speed;
					yaw = 270.0F;
				}
				default -> {
				}
			}
			yaw %= 360.0F;
			clearFall = true;
			vy = 0.0;
		}
		return new Exit(target.x() + 0.5, placedY - offset, target.z() + 0.5, vx, vy, vz, yaw, jump, clearFall,
				jump || vy >= 0.0);
	}

	private record Horizontal(double vx, double vz) {
	}

	/** The horizontal speed turned by a quarter turn per type step, between floors and ceilings. */
	private static Horizontal turnFlat(int typeDiff, double vx, double vz) {
		if (typeDiff == -3 || typeDiff == 1) {
			return new Horizontal(-vz, vx);
		}
		if (typeDiff == -2 || typeDiff == 2) {
			return new Horizontal(vx * -1.0, vz * -1.0);
		}
		if (typeDiff == -1 || typeDiff == 3) {
			return new Horizontal(vz, -vx);
		}
		return new Horizontal(vx, vz);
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
