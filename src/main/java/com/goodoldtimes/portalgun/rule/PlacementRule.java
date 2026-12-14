package com.goodoldtimes.portalgun.rule;

import java.util.List;

/**
 * Where a portal opens, with no game class. The spec is {@code docs/modpack/portal-gun-portais.md}.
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
	 *                      never the player's look yaw
	 */
	public static int yawDir(float projectileYaw) {
		float quarter = (projectileYaw + 180.0F) * 4.0F / 360.0F;
		return floor(quarter - 0.5) & 3;
	}

	/**
	 * The two ways to fit a portal on the hit face of block {@code (x, y, z)}, in the order they are
	 * tried; empty below the world's bottom.
	 */
	public static List<Attempt> attempts(int x, int y, int z, int face, int yawDir) {
		if (y < 0 || (y == 0 && face == 0)) {
			return List.of();
		}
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

	private static Cell cell(Pos pos, int set, int type, boolean top) {
		return new Cell(pos, new PortalPlane(set, type, top));
	}

	/** The wall type for a side face: 3 -> 1 (+z), 4 -> 2 (-x), 2 -> 3 (-z), 5 -> 4 (+x). */
	private static int wallType(int face) {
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
