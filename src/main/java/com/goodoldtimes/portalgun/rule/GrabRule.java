package com.goodoldtimes.portalgun.rule;

import java.util.Set;

import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;

/**
 * What the gun's grab key may catch and how a held thing moves, with no game class. The spec is the
 * section "Agarrar" of {@code docs/modpack/portal-gun-portais.md}. The pack's options are the
 * {@code GRAB_*} constants; each function takes the option as a parameter, so the whole rule can be
 * tested with other values.
 */
public final class GrabRule {
	/**
	 * Pack option {@code grabEntityMode = 0}: none of the three modes, so a grabbed block is the only
	 * entity that can be caught. 1 = anything, 2 = living things and cubes, 3 = cubes and turrets.
	 */
	public static final int GRAB_ENTITY_MODE = 0;
	/** Pack option {@code grabBlockWhitelist = 1}: {@link #GRAB_BLOCK_LIST} names the blocks allowed, not the ones refused. */
	public static final boolean GRAB_BLOCK_WHITELIST = true;
	/** Pack option {@code grabBlockListIDs}, empty: with the whitelist on, no block can be lifted. */
	public static final Set<String> GRAB_BLOCK_LIST = Set.of();
	/** Pack option {@code grabBlockMode = 1}: a flying grabbed block becomes a block again where it collides. */
	public static final int GRAB_BLOCK_MODE = 1;

	/** How far the key reaches, in blocks from the eyes. */
	public static final double REACH = 4.0;
	/** How far along the look a held thing floats; beyond the same distance from that point it jumps to the player. */
	public static final double HOLD_DISTANCE = 3.0;
	/** Part of the way to the hold point a held thing covers in one tick. */
	public static final double FACTOR = 0.5;
	/** Horizontal and upward speed a throw adds. */
	public static final double THROW_SPEED = 0.2;
	/**
	 * Below this squared horizontal distance between player and thing a throw has no direction of its
	 * own: the caller draws a small random offset and passes that to {@link #throwPush}.
	 */
	public static final double THROW_MIN_DISTANCE_SQUARED = 1.0E-4;

	private GrabRule() {
	}

	/** The things the rule tells apart. The radio, the turrets and the pedestal count as living, as in the original. */
	public enum Kind {
		GRABBED_BLOCK,
		CUBE,
		RADIO,
		TURRET,
		BOUNCY_TURRET,
		PEDESTAL,
		PELLET,
		PAINTING,
		OTHER_LIVING,
		OTHER
	}

	/**
	 * Whether the key catches an entity.
	 *
	 * @param mode      {@link #GRAB_ENTITY_MODE} or another value of that option
	 * @param isVehicle the player is riding it
	 * @param gunInHand the player holds a portal gun; a cube and the radio need none
	 */
	public static boolean canGrabEntity(int mode, Kind kind, boolean isVehicle, boolean gunInHand) {
		if (isVehicle || !(gunInHand || heldWithoutGun(kind))) {
			return false;
		}
		return switch (kind) {
			case PEDESTAL, PELLET, PAINTING, BOUNCY_TURRET -> false;
			case GRABBED_BLOCK -> true;
			case CUBE, TURRET -> mode >= 1 && mode <= 3;
			case RADIO, OTHER_LIVING -> mode == 1 || mode == 2;
			case OTHER -> mode == 1;
		};
	}

	/** Whether the thing is caught, and stays held, with no portal gun in the hand. */
	public static boolean heldWithoutGun(Kind kind) {
		return kind == Kind.CUBE || kind == Kind.RADIO;
	}

	/**
	 * Whether the key lifts a block; the caller has checked that the player holds a portal gun.
	 *
	 * @param whitelist      {@link #GRAB_BLOCK_WHITELIST}: on, only a block of {@code list} is
	 *                       lifted; off, any block but those of {@code list}
	 * @param list           block ids, {@link #GRAB_BLOCK_LIST}
	 * @param ownBlock       a block of this mod, never lifted
	 * @param hasBlockEntity lifted only when the whitelist names it
	 * @param fullCube       an opaque full cube
	 * @param special        glass, glowstone, cake or TNT, accepted besides full cubes
	 */
	public static boolean canGrabBlock(boolean whitelist, Set<String> list, String blockId, boolean bedrock, boolean ownBlock,
			boolean hasBlockEntity, boolean fullCube, boolean special) {
		if (bedrock || ownBlock || !(fullCube || special)) {
			return false;
		}
		boolean listed = list.contains(blockId);
		return whitelist ? listed : !listed && !hasBlockEntity;
	}

	/**
	 * The point a held thing is drawn to, {@link #HOLD_DISTANCE} along the look.
	 *
	 * @param py the height of the player's eyes: the player's position of 1.2.5 is at the eyes, not
	 *           at the feet
	 */
	public static Point holdPoint(double px, double py, double pz, double lookX, double lookY, double lookZ) {
		return new Point(px + HOLD_DISTANCE * lookX, py + HOLD_DISTANCE * lookY, pz + HOLD_DISTANCE * lookZ);
	}

	/** Whether a held thing this far from its hold point jumps to the player's eyes first. */
	public static boolean mustSnap(double distance) {
		return distance > HOLD_DISTANCE;
	}

	/**
	 * The speed on one axis of a held thing, set each tick, not added.
	 *
	 * @param target the hold point
	 * @param centre the centre of the thing's box
	 */
	public static double speed(double target, double centre) {
		return (target - centre) * FACTOR;
	}

	/** Whether a throw pushes the thing: a living one is only let go. */
	public static boolean pushedByThrow(Kind kind) {
		return kind == Kind.GRABBED_BLOCK || kind == Kind.CUBE || kind == Kind.OTHER;
	}

	/**
	 * The speed a throw adds: away from the player horizontally, and up. Straight up below
	 * {@link #THROW_MIN_DISTANCE_SQUARED}.
	 *
	 * @param dx the thing's x minus the player's
	 * @param dz the thing's z minus the player's
	 */
	public static Point throwPush(double dx, double dz) {
		double squared = dx * dx + dz * dz;
		if (squared < THROW_MIN_DISTANCE_SQUARED) {
			return new Point(0.0, THROW_SPEED, 0.0);
		}
		double distance = Math.sqrt(squared);
		return new Point(THROW_SPEED * dx / distance, THROW_SPEED, THROW_SPEED * dz / distance);
	}
}
