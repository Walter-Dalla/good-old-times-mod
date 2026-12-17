package com.goodoldtimes.portalgun.rule;

import com.goodoldtimes.portalgun.rule.PlacementRule.Pos;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The checkpoint, with no game class: its options, its redstone trigger, when stepping on one sets
 * nothing new and what a return brings back. The spec is the section "Ponto de controle" of
 * {@code docs/modpack/portal-gun-dispositivos.md}.
 */
public final class CheckpointRule {
	/**
	 * The count a triggered checkpoint starts. It goes down once per tick, already in the tick that
	 * starts it, and the signal ends in the tick it reaches 0.
	 */
	public static final int POWER_TICKS = 10;

	private CheckpointRule() {
	}

	/** What over the block makes it give a redstone signal. */
	public enum Trigger {
		OFF,
		PLAYERS,
		/** Any living entity, players included; never a gun pedestal or a radio. */
		LIVING,
		/** Anything but a portal shot or a gun pedestal. */
		ANY
	}

	/** How much of the player comes back besides the place. */
	public enum Restore {
		NONE,
		INVENTORY,
		ALL
	}

	/** The buttons of the checkpoint's screen, one per option. */
	public enum Option {
		ENABLED,
		RESTORE,
		PORTALS,
		DEVICES,
		MESSAGE,
		TRIGGER
	}

	/**
	 * A checkpoint's options.
	 *
	 * @param enabled stepping on it sets the player's checkpoint
	 * @param restore how much of the player comes back
	 * @param portals the open portals come back
	 * @param devices the cubes, turrets, radios, gun pedestals and energy pellets come back
	 * @param message the player is told when it is set
	 * @param trigger what makes it give a redstone signal, enabled or not
	 */
	public record Options(boolean enabled, Restore restore, boolean portals, boolean devices, boolean message,
			Trigger trigger) {
		/** The options of a new checkpoint with no neighbour to copy. */
		public static final Options DEFAULT = new Options(true, Restore.NONE, false, false, true, Trigger.OFF);
	}

	/** The options after a click on one button: the option's next value, and the first after the last. */
	public static Options next(Options options, Option clicked) {
		boolean enabled = options.enabled();
		Restore restore = options.restore();
		boolean portals = options.portals();
		boolean devices = options.devices();
		boolean message = options.message();
		Trigger trigger = options.trigger();
		switch (clicked) {
			case ENABLED -> enabled = !enabled;
			case RESTORE -> restore = after(Restore.values(), restore);
			case PORTALS -> portals = !portals;
			case DEVICES -> devices = !devices;
			case MESSAGE -> message = !message;
			case TRIGGER -> trigger = after(Trigger.values(), trigger);
		}
		return new Options(enabled, restore, portals, devices, message, trigger);
	}

	private static <E extends Enum<E>> E after(E[] values, E value) {
		return values[(value.ordinal() + 1) % values.length];
	}

	/** What an entity over the block is to the trigger. */
	public enum Kind {
		PLAYER,
		/** A living entity that is none of the others, turrets included. */
		LIVING,
		PEDESTAL,
		RADIO,
		/** The portal gun's shot. */
		SHOT,
		OTHER
	}

	/**
	 * Whether the entities over the block start the signal. Only the last one of the list decides, as
	 * in the original: one that does not count hides those before it.
	 */
	public static boolean powers(Trigger trigger, List<Kind> column) {
		if (column.isEmpty()) {
			return false;
		}
		Kind last = column.getLast();
		return switch (trigger) {
			case OFF -> false;
			case PLAYERS -> last == Kind.PLAYER;
			case LIVING -> last == Kind.PLAYER || last == Kind.LIVING;
			case ANY -> last != Kind.SHOT && last != Kind.PEDESTAL;
		};
	}

	/**
	 * Whether a checkpoint counts as the one the player already has, so that stepping on it sets
	 * nothing. At another height it never does. At the same height it does when it is the same block,
	 * when a row of checkpoints along x or z joins the two, and also when the two are aligned on
	 * neither axis: the original only walks a row when one axis matches, and that is kept on purpose.
	 *
	 * @param current        the block of the player's checkpoint
	 * @param candidate      the checkpoint stepped on
	 * @param isCheckpointAt whether a block is a checkpoint; asked from {@code current} on, up to the
	 *                       cell before {@code candidate}
	 */
	public static boolean sameCheckpoint(Pos current, Pos candidate, Predicate<Pos> isCheckpointAt) {
		if (current.y() != candidate.y()) {
			return false;
		}
		if (current.x() != candidate.x() && current.z() != candidate.z()) {
			return true;
		}
		int stepX = Integer.signum(candidate.x() - current.x());
		int stepZ = Integer.signum(candidate.z() - current.z());
		Pos cell = current;
		while (!cell.equals(candidate)) {
			if (!isCheckpointAt.test(cell)) {
				return false;
			}
			cell = new Pos(cell.x() + stepX, cell.y(), cell.z() + stepZ);
		}
		return true;
	}

	/** A part of the player a return brings back. */
	public enum Part {
		/** Position and rotation. */
		PLACE,
		INVENTORY,
		/** Health, food, experience and effects. */
		CONDITION
	}

	/** What a return brings back of the player: the place always, the rest as the option says. */
	public static Set<Part> restores(Restore restore) {
		return switch (restore) {
			case NONE -> Set.of(Part.PLACE);
			case INVENTORY -> Set.of(Part.PLACE, Part.INVENTORY);
			case ALL -> Set.of(Part.PLACE, Part.INVENTORY, Part.CONDITION);
		};
	}
}
