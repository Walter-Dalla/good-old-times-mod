package com.goodoldtimes.portalgun.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Where a portal opens, which cells it may take, which portals a hit closes and whether an open
 * portal keeps its support, with no game class. The spec is {@code docs/modpack/portal-gun-portais.md}.
 * Faces are numbered as {@code Direction.get3DDataValue()}: 0 down, 1 up, 2 north (-z), 3 south
 * (+z), 4 west (-x), 5 east (+x).
 */
public final class PlacementRule {
	private PlacementRule() {
	}

	/** A block position. */
	public record Pos(int x, int y, int z) {
		/** The position one step toward the given face. */
		public Pos relative(int face) {
			return switch (face) {
				case 0 -> new Pos(x, y - 1, z);
				case 1 -> new Pos(x, y + 1, z);
				case 2 -> new Pos(x, y, z - 1);
				case 3 -> new Pos(x, y, z + 1);
				case 4 -> new Pos(x - 1, y, z);
				case 5 -> new Pos(x + 1, y, z);
				default -> throw new IllegalArgumentException("face " + face);
			};
		}
	}

	/** One cell of a portal and its plane. */
	public record Cell(Pos pos, PortalPlane plane) {
	}

	/**
	 * One way to fit a portal.
	 *
	 * @param first  the cell in front of the hit face
	 * @param second the other cell
	 */
	public record Attempt(Cell first, Cell second) {
	}

	/**
	 * The flight direction used on floors and ceilings: 1 toward +z, 2 toward +x, 3 toward -z, 0
	 * toward -x.
	 *
	 * @param projectileYaw the projectile's yaw in the 1.2.5 convention ({@link ProjectileRule#yaw}),
	 *                      never the player's look yaw (that one goes through {@link SpawnerRule#yawDirection})
	 */
	public static int yawDir(float projectileYaw) {
		float quarter = (projectileYaw + 180.0F) * 4.0F / 360.0F;
		return floor(quarter - 0.5) & 3;
	}

	/**
	 * Whether a hit on {@code face} of a block at height {@code y} may open a portal in a world whose
	 * lowest block is at {@code bottom}: not below it, nor on the lower face of the lowest block. The
	 * original wrote 0, the bottom of every world then.
	 */
	public static boolean inWorld(int bottom, int y, int face) {
		return y > bottom || y == bottom && face != 0;
	}

	/**
	 * The two ways to fit a portal on the hit face of block {@code (x, y, z)}, in the order they are
	 * tried.
	 */
	public static List<Attempt> attempts(int x, int y, int z, int face, int yawDir) {
		Pos first = new Pos(x, y, z).relative(face);
		if (face >= 2) {
			int type = wallType(face);
			return List.of(
					new Attempt(cell(first, PortalPlane.WALL, type, true), cell(first.relative(0), PortalPlane.WALL, type, false)),
					new Attempt(cell(first, PortalPlane.WALL, type, false), cell(first.relative(1), PortalPlane.WALL, type, true)));
		}
		int set = face == 0 ? PortalPlane.CEILING : PortalPlane.FLOOR;
		int type = 4 - (yawDir & 3);
		int ahead = aheadFace(yawDir);
		int behind = ahead ^ 1;
		return List.of(
				new Attempt(cell(first, set, type, false), cell(first.relative(ahead), set, type, true)),
				new Attempt(cell(first, set, type, true), cell(first.relative(behind), set, type, false)));
	}

	/** What the rule needs to know about the blocks around a hit; the game adapter answers it. */
	public interface Cells {
		/** The height of the world's lowest block. */
		int bottom();

		/** Air, fire or a block a placed block replaces. */
		boolean free(int x, int y, int z);

		/** Holds water or lava. */
		boolean liquid(int x, int y, int z);

		/** The block's given face is solid, as 1.2.5 meant it (see the spec). */
		boolean solidOnSide(int x, int y, int z, int face);

		boolean glowstone(int x, int y, int z);

		boolean leaves(int x, int y, int z);

		/** A solid full cube (the ceiling's support). */
		boolean solidCube(int x, int y, int z);

		/** An opaque full cube (the floor's support). */
		boolean opaqueCube(int x, int y, int z);

		/** A standing gun pedestal is within 0.4 of the point (x + 0.5, y, z + 0.5). */
		boolean pedestalNear(int x, int y, int z);

		/** The block hands the question of support to the block under it. */
		boolean readsSupportBelow(int x, int y, int z);

		/** The open portal on this cell, or null. */
		Occupant portalAt(int x, int y, int z);
	}

	/** The portal that holds a cell. */
	public record Occupant(ChannelKey key, PortalColour colour) {
	}

	/**
	 * The outcome of a hit.
	 *
	 * @param close  the portals to close first, in the order they were met; they close even when
	 *               nothing opens
	 * @param portal the two cells of the new portal, or empty when no attempt fits
	 */
	public record Placed(List<Occupant> close, Optional<Attempt> portal) {
	}

	/**
	 * Whether a portal cell fits on {@code cell} for the hit face: the cell is free and holds no
	 * liquid, and the block behind it (toward the hit block) is solid on that face or is glowstone,
	 * and is never leaves. A floor cell with a gun pedestal near does not fit. A block behind that
	 * {@link Cells#readsSupportBelow} is replaced in the test by the one under it.
	 */
	public static boolean valid(Cells cells, Pos cell, int face) {
		return cells.free(cell.x(), cell.y(), cell.z()) && supported(cells, cell, face);
	}

	/**
	 * Tries to open a portal of {@code colour} and {@code key} on the hit face of block
	 * {@code (x, y, z)}. Each cell is checked in order: the first cell, then the second of the first
	 * attempt, then the second of the other one. A portal met on a checked cell is closed and its
	 * cell counts as free when it has the same colour or another key; a portal of the same key and
	 * the other colour stays and the cell does not fit. When the first cell does not fit, nothing
	 * else is checked.
	 */
	public static Placed place(Cells cells, ChannelKey key, PortalColour colour, int x, int y, int z, int face,
			int yawDir) {
		List<Attempt> attempts = inWorld(cells.bottom(), y, face) ? attempts(x, y, z, face, yawDir) : List.of();
		List<Occupant> close = new ArrayList<>();
		Attempt opened = null;
		if (!attempts.isEmpty() && fits(cells, key, colour, attempts.get(0).first().pos(), face, close)) {
			for (Attempt attempt : attempts) {
				if (fits(cells, key, colour, attempt.second().pos(), face, close)) {
					opened = attempt;
					break;
				}
			}
		}
		return new Placed(List.copyOf(close), Optional.ofNullable(opened));
	}

	/**
	 * Whether an open portal cell keeps its support: on a ceiling the block above is a solid cube, on
	 * a floor the block below is an opaque cube, on a wall the cell is {@link #valid} for its face
	 * except that it need not be free. A floor asks more here than to open: over glowstone, an upper
	 * slab or a block that {@link Cells#readsSupportBelow} a portal opens and does not stay.
	 */
	public static boolean stays(Cells cells, PortalPlane plane, Pos cell) {
		return switch (plane.set()) {
			case PortalPlane.CEILING -> {
				Pos above = cell.relative(1);
				yield cells.solidCube(above.x(), above.y(), above.z());
			}
			case PortalPlane.FLOOR -> {
				Pos below = cell.relative(0);
				yield cells.opaqueCube(below.x(), below.y(), below.z());
			}
			default -> supported(cells, cell, faceOf(plane));
		};
	}

	private static boolean fits(Cells cells, ChannelKey key, PortalColour colour, Pos cell, int face,
			List<Occupant> close) {
		Occupant occupant = cells.portalAt(cell.x(), cell.y(), cell.z());
		if (occupant == null) {
			return valid(cells, cell, face);
		}
		if (!close.contains(occupant)) {
			if (occupant.colour() != colour && occupant.key().equals(key)) {
				return false;
			}
			close.add(occupant);
		}
		return supported(cells, cell, face);
	}

	/** Everything {@link #valid} asks but the free cell. */
	private static boolean supported(Cells cells, Pos cell, int face) {
		if (cells.liquid(cell.x(), cell.y(), cell.z())) {
			return false;
		}
		if (face == 1 && cells.pedestalNear(cell.x(), cell.y(), cell.z())) {
			return false;
		}
		Pos back = support(cells, cell.relative(face ^ 1));
		if (cells.leaves(back.x(), back.y(), back.z())) {
			return false;
		}
		return cells.solidOnSide(back.x(), back.y(), back.z(), face) || cells.glowstone(back.x(), back.y(), back.z());
	}

	/** The block that answers for the support at {@code behind}: itself, or the one under it. */
	private static Pos support(Cells cells, Pos behind) {
		return cells.readsSupportBelow(behind.x(), behind.y(), behind.z()) ? behind.relative(0) : behind;
	}

	/** The hit face a portal of {@code plane} stands on, which is also where it looks; on a wall the inverse of {@link #wallType}. */
	public static int faceOf(PortalPlane plane) {
		return switch (plane.set()) {
			case PortalPlane.CEILING -> 0;
			case PortalPlane.FLOOR -> 1;
			default -> switch (plane.type()) {
				case 1 -> 3;
				case 2 -> 4;
				case 3 -> 2;
				default -> 5;
			};
		};
	}

	/** The face toward the top cell from the other cell of a portal of {@code plane}, as {@link #attempts} lays them. */
	public static int towardTop(PortalPlane plane) {
		return plane.set() == PortalPlane.WALL ? 1 : aheadFace(4 - plane.type());
	}

	private static Cell cell(Pos pos, int set, int type, boolean top) {
		return new Cell(pos, new PortalPlane(set, type, top));
	}

	/** The wall type for a side face: 3 -> 1 (+z), 4 -> 2 (-x), 2 -> 3 (-z), 5 -> 4 (+x). */
	static int wallType(int face) {
		return switch (face) {
			case 3 -> 1;
			case 4 -> 2;
			case 2 -> 3;
			default -> 4;
		};
	}

	/** The face one step ahead in the flight direction: 0 -> west, 1 -> south, 2 -> east, 3 -> north. */
	private static int aheadFace(int yawDir) {
		return switch (yawDir & 3) {
			case 0 -> 4;
			case 1 -> 3;
			case 2 -> 5;
			default -> 2;
		};
	}

	/** The game's floor of 1.2.5: truncate, then step down for a negative fraction. */
	private static int floor(double value) {
		int truncated = (int) value;
		return value < truncated ? truncated - 1 : truncated;
	}
}
