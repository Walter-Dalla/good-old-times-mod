package com.goodoldtimes.portalgun.rule;

/**
 * Where one cell of a portal sits. Faces are numbered as {@code Direction.get3DDataValue()}: 0 down,
 * 1 up, 2 north (-z), 3 south (+z), 4 west (-x), 5 east (+x).
 *
 * @param set  {@link #CEILING} (hit face down), {@link #FLOOR} (hit face up) or {@link #WALL}
 * @param type on a wall 1 / 2 / 3 / 4 = facing +z / -x / -z / +x (hit face 3 / 4 / 2 / 5); on a
 *             floor or ceiling, the long axis taken from the projectile's yaw
 * @param top  which of the two cells of the portal; the other cell owns the link
 */
public record PortalPlane(int set, int type, boolean top) {
	public static final int CEILING = 0;
	public static final int FLOOR = 1;
	public static final int WALL = 2;
}
