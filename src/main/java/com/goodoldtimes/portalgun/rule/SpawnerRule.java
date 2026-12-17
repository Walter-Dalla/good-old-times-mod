package com.goodoldtimes.portalgun.rule;

import java.util.Optional;
import java.util.function.Predicate;

import com.goodoldtimes.portalgun.rule.PlacementRule.Attempt;
import com.goodoldtimes.portalgun.rule.PlacementRule.Cell;
import com.goodoldtimes.portalgun.rule.PlacementRule.Pos;

/**
 * The portal spawner's rules, with no game class: the two cells it takes, the plane of its portal,
 * what a redstone change does and what each button of its screen means. The spec is the section
 * "Criador de portais" of {@code docs/modpack/portal-gun-portais.md}. Faces are numbered as in
 * {@link PlacementRule}.
 */
public final class SpawnerRule {
	/** Whether a fresh spawner closes its portal when the signal is cut. */
	public static final boolean DEFAULT_CLOSE_WHEN_CUT = true;
	/** What a fresh spawner opens. */
	public static final Choice DEFAULT_CHOICE = new Choice(PortalColour.BLUE, PortalChannel.DEF);
	/** Buttons of the screen that pick a colour and a channel: two rows of four. */
	public static final int CHOICES = 8;

	private static final PortalChannel[] COLUMNS = {PortalChannel.DEF, PortalChannel.COOP_A, PortalChannel.COOP_B, PortalChannel.SELF};

	private SpawnerRule() {
	}

	/** What a change of the redstone signal asks for. */
	public enum Edge {
		/** Open the spawner's portal, in place of a different one standing in the two cells. */
		OPEN,
		/** Close the spawner's own portal, if it is the one open. */
		CLOSE,
		NONE
	}

	/** The portal a spawner opens. */
	public record Choice(PortalColour colour, PortalChannel channel) {
	}

	/**
	 * The two cells a spawner takes, each with the plane its half of the portal will have; empty when
	 * the first cell is not free or no second one is.
	 *
	 * @param clicked   the cell against the clicked face (the clicked cell itself for thin snow and
	 *                  grass)
	 * @param playerYaw the player's yaw, read on a floor or ceiling only
	 * @param free      whether a portal would fit on a cell or one already stands there; false for a
	 *                  cell of another spawner
	 */
	public static Optional<Attempt> cells(int face, Pos clicked, float playerYaw, Predicate<Pos> free) {
		if (!free.test(clicked)) {
			return Optional.empty();
		}
		int yawDirection = yawDirection(playerYaw);
		boolean wall = face >= 2;
		int preferred = wall ? 0 : aheadFace(yawDirection);
		// On a wall the clicked cell is the top of the preferred pair, on a floor or ceiling it is not.
		Pos second = clicked.relative(preferred);
		if (free.test(second)) {
			return Optional.of(pair(face, yawDirection, clicked, second, wall));
		}
		second = clicked.relative(preferred ^ 1);
		return free.test(second) ? Optional.of(pair(face, yawDirection, clicked, second, !wall)) : Optional.empty();
	}

	/** The quarter turn the player looks toward: 0 is +x, 1 is +z, 2 is -x, 3 is -z. */
	public static int yawDirection(float playerYaw) {
		// The same statement as the shot's; a look yaw counts the x axis the other way round.
		return PlacementRule.yawDir(playerYaw);
	}

	/**
	 * The plane of the spawner's portal, as its cell that is not the top one has it.
	 *
	 * @param yawDirection {@link #yawDirection}, read on a floor or ceiling only
	 */
	public static PortalPlane plane(int face, int yawDirection) {
		if (face >= 2) {
			return new PortalPlane(PortalPlane.WALL, PlacementRule.wallType(face), false);
		}
		int type = switch (yawDirection & 3) {
			case 0 -> 2;
			case 1 -> 3;
			case 2 -> 4;
			default -> 1;
		};
		return new PortalPlane(face == 0 ? PortalPlane.CEILING : PortalPlane.FLOOR, type, false);
	}

	/**
	 * What the signal asks for.
	 *
	 * @param powered      a signal reaches either of the two cells
	 * @param closeWhenCut the spawner's option, {@link #DEFAULT_CLOSE_WHEN_CUT} at first
	 */
	public static Edge onSignal(boolean wasPowered, boolean powered, boolean closeWhenCut) {
		if (wasPowered == powered) {
			return Edge.NONE;
		}
		if (powered) {
			return Edge.OPEN;
		}
		return closeWhenCut ? Edge.CLOSE : Edge.NONE;
	}

	/**
	 * What a button of the screen picks: the top row is blue and the bottom one orange, with a column
	 * per channel.
	 *
	 * @param button 0 to 7, left to right, top row first
	 */
	public static Choice choice(int button) {
		if (button < 0 || button >= CHOICES) {
			throw new IllegalArgumentException("button " + button);
		}
		return new Choice(button < COLUMNS.length ? PortalColour.BLUE : PortalColour.ORANGE, COLUMNS[button % COLUMNS.length]);
	}

	private static Attempt pair(int face, int yawDirection, Pos first, Pos second, boolean firstIsTop) {
		PortalPlane plane = plane(face, yawDirection);
		return new Attempt(
				new Cell(first, new PortalPlane(plane.set(), plane.type(), firstIsTop)),
				new Cell(second, new PortalPlane(plane.set(), plane.type(), !firstIsTop)));
	}

	private static int aheadFace(int yawDirection) {
		return switch (yawDirection) {
			case 0 -> 5;
			case 1 -> 3;
			case 2 -> 4;
			default -> 2;
		};
	}
}
