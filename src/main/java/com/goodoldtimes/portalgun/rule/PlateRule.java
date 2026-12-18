package com.goodoldtimes.portalgun.rule;

import com.goodoldtimes.portalgun.rule.PlacementRule.Pos;

/**
 * The launch plate, with no game class: its two cells, whether they stay, whom it launches and how
 * fast. Sets and types are those of {@link PortalPlane}; faces are numbered as
 * {@code Direction.get3DDataValue()}. The spec is the section "Plataforma de salto" of
 * {@code docs/modpack/portal-gun-dispositivos.md}.
 */
public final class PlateRule {
	/** Horizontal strength of a new plate. */
	public static final int DEFAULT_HORIZONTAL = 3;
	/** Vertical strength of a new plate. */
	public static final int DEFAULT_VERTICAL = 3;
	/** The greatest strength, on both axes. */
	public static final int MAX = 5;
	/** How far an entity standing on a floor plate is lifted before its launch, in blocks. */
	public static final double LIFT_FLOOR = 0.12;
	/** How far an entity standing at a wall plate is lifted before its launch, in blocks. */
	public static final double LIFT_WALL = 0.3501;
	/** Ticks the plate shows a launch. */
	public static final int ANIMATION = 40;
	/** A gun pedestal closer than this to the middle of a floor cell's bottom is "near", in blocks. */
	public static final float PEDESTAL_DISTANCE = 0.4F;

	private static final double CENTRED = 0.45;
	private static final double FLOOR_REACH = 0.15;
	private static final double LIVING_HORIZONTAL = 1.0;
	private static final double OTHER_HORIZONTAL = 0.33;
	private static final double HORIZONTAL_DRAG = 0.98;
	private static final double LIVING_VERTICAL = 0.5;
	private static final double OTHER_VERTICAL = 0.36;
	private static final double AIR_GRAVITY = 0.08;
	private static final float AIR_HORIZONTAL_DRAG = 0.91F;
	private static final float AIR_VERTICAL_DRAG = 0.98F;

	private PlateRule() {
	}

	/** Where the player looks, from the player's yaw: 0 toward +x, 1 toward +z, 2 toward -x, 3 toward -z. */
	public static int yawDirection(float playerYaw) {
		return (int) Math.floor((playerYaw + 180.0F) * 4.0F / 360.0F - 0.5) & 3;
	}

	/**
	 * The plate's other cell. On a floor or ceiling it is one step ahead of the player; on a wall it
	 * is above when the player looks up, else below. There is no second try.
	 *
	 * @param face    the clicked face
	 * @param clicked the cell in front of that face
	 */
	public static Pos secondCell(int face, Pos clicked, float playerYaw, float playerPitch) {
		if (face >= 2) {
			return clicked.relative(playerPitch < 0.0F ? 1 : 0);
		}
		return clicked.relative(switch (yawDirection(playerYaw)) {
			case 0 -> 5;
			case 1 -> 3;
			case 2 -> 4;
			default -> 2;
		});
	}

	/**
	 * The plane of one of the plate's cells. On a floor or ceiling the second cell is the top one; on
	 * a wall the clicked cell is, even when the second one is above it.
	 *
	 * @param yawDirection {@link #yawDirection}, read on floors and ceilings only
	 * @param clicked      for the clicked cell; false for the second one
	 */
	public static PortalPlane plane(int face, int yawDirection, boolean clicked) {
		return switch (face) {
			case 0 -> new PortalPlane(PortalPlane.CEILING, 4 - yawDirection, !clicked);
			case 1 -> new PortalPlane(PortalPlane.FLOOR, 4 - yawDirection, !clicked);
			case 2 -> new PortalPlane(PortalPlane.WALL, 3, clicked);
			case 3 -> new PortalPlane(PortalPlane.WALL, 1, clicked);
			case 4 -> new PortalPlane(PortalPlane.WALL, 2, clicked);
			case 5 -> new PortalPlane(PortalPlane.WALL, 4, clicked);
			default -> throw new IllegalArgumentException("face " + face);
		};
	}

	/**
	 * Whether a cell may hold a plate, when it is placed and when a neighbour changes.
	 *
	 * @param supportOpaqueOnItsSide the block the cell leans on is an opaque full block
	 * @param inLiquid               the cell holds water or lava
	 * @param floor                  the plate is on a floor
	 * @param pedestalNear           a gun pedestal is closer than {@link #PEDESTAL_DISTANCE}
	 */
	public static boolean canStay(boolean supportOpaqueOnItsSide, boolean inLiquid, boolean floor,
			boolean pedestalNear) {
		return supportOpaqueOnItsSide && !inLiquid && !(floor && pedestalNear);
	}

	/**
	 * Whether the cell at {@code (x, y, z)} acts on the body this tick. On a floor the body is centred
	 * and its feet are near the cell's bottom, or reach it within the tick; on a ceiling or wall it
	 * would pass through a portal there ({@link TravelRule#passes}).
	 *
	 * @param upper on a wall, this is the higher of the two cells (not always the plane's top one)
	 */
	public static boolean suitable(PortalPlane plane, boolean upper, int x, int y, int z, TravelRule.Body body) {
		if (plane.set() != PortalPlane.FLOOR) {
			return TravelRule.passes(new PortalPlane(plane.set(), plane.type(), upper), x, y, z, body);
		}
		double distX = Math.abs((body.minX() + body.maxX()) / 2.0 - (x + 0.5));
		double distZ = Math.abs((body.minZ() + body.maxZ()) / 2.0 - (z + 0.5));
		return (distX + distZ) / 2.0 < CENTRED
				&& (body.minY() - y <= FLOOR_REACH || body.vy() < y - body.minY() && body.vy() < 0.0);
	}

	/**
	 * How far a suitable body is lifted instead of being launched, in blocks; it then no longer stands
	 * on the ground and the next contact launches it. 0 means launch now.
	 */
	public static double lift(int set, boolean onGround) {
		if (!onGround || set == PortalPlane.CEILING) {
			return 0.0;
		}
		return set == PortalPlane.FLOOR ? LIFT_FLOOR : LIFT_WALL;
	}

	/** The speed a launched body leaves with, in blocks per tick; it replaces the one it had. */
	public record Launch(double vx, double vy, double vz) {
	}

	/**
	 * The launch of a plate.
	 *
	 * @param horizontal strength along the plate's type, 0 … {@link #MAX}
	 * @param vertical   strength upwards, or downwards from a ceiling, 0 … {@link #MAX}
	 * @param living     the body is a living entity, players included
	 */
	public static Launch launch(int set, int type, int horizontal, int vertical, boolean living) {
		double along = (living ? LIVING_HORIZONTAL : OTHER_HORIZONTAL) * horizontal * HORIZONTAL_DRAG;
		double up = (living ? LIVING_VERTICAL : OTHER_VERTICAL) * vertical;
		double vy = set == PortalPlane.CEILING ? -up : up;
		boolean wall = set == PortalPlane.WALL;
		return switch (type) {
			case 1 -> new Launch(0.0, vy, wall ? along : -along);
			case 2 -> new Launch(-along, vy, 0.0);
			case 3 -> new Launch(0.0, vy, wall ? -along : along);
			case 4 -> new Launch(along, vy, 0.0);
			default -> throw new IllegalArgumentException("type " + type);
		};
	}

	/**
	 * The speed a living body launched in the air first moves with. The original's contact came before
	 * the gravity and the drag of the same tick; the game now applies both before the contact, so a
	 * launch takes them here. A body in a liquid, or one that is not living, keeps {@link #launch}.
	 */
	public static Launch afterAirTick(Launch launch) {
		return new Launch(launch.vx() * AIR_HORIZONTAL_DRAG, (launch.vy() - AIR_GRAVITY) * AIR_VERTICAL_DRAG,
				launch.vz() * AIR_HORIZONTAL_DRAG);
	}

	/**
	 * Whether the plate's redstone option lets it launch.
	 *
	 * @param powered either of its two cells has a signal
	 */
	public static boolean needsPowerMet(boolean needsPower, boolean powered) {
		return !needsPower || powered;
	}

	/**
	 * Whether strength 0 is not offered on this axis: the horizontal one of a wall plate and the
	 * vertical one of a floor or ceiling plate. Strengths 1 to {@link #MAX} are, and they act.
	 */
	public static boolean axisUnused(int set, boolean horizontalAxis) {
		return horizontalAxis == (set == PortalPlane.WALL);
	}

	/** Whether a plate of this set may be given {@code strength} on the axis. */
	public static boolean allowsStrength(int set, boolean horizontalAxis, int strength) {
		return strength >= (axisUnused(set, horizontalAxis) ? 1 : 0) && strength <= MAX;
	}
}
