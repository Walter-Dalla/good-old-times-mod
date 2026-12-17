package com.goodoldtimes.portalgun.rule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import com.goodoldtimes.portalgun.rule.TravelRule.Cell;

/**
 * The heat beam, with no game class: the walk from segment to segment, what it does on the way, how
 * it goes on through a pair of portals, and the timeout of a receiver or a sensor. The spec is the
 * section "Feixe térmico" of {@code docs/modpack/portal-gun-energia.md}.
 *
 * <p>Faces are numbered as {@code Direction.get3DDataValue()}: 0 down, 1 up, 2 north (-z),
 * 3 south (+z), 4 west (-x), 5 east (+x). Yaw and pitch are the game's degrees: yaw 0 = +z,
 * 90 = -x; pitch 90 = down.
 */
public final class BeamRule {
	/** The beam ends after this many segments. */
	public static final int SEGMENTS = 21;
	/** Longest segment, in blocks. */
	public static final double LENGTH = 39.99;
	/** Ticks a receiver or a sensor stays active after the last tick the beam lit it. */
	public static final int TIMEOUT = 5;
	/** A living thing's sideways speed per block between it and the point the beam enters its box. */
	public static final double PUSH = 0.25;
	/** Ticks of the hurt flash of a living thing in the beam. */
	public static final int FLASH = 10;
	/** Pack option {@code TDBDoesDamage = 0}: the beam hurts nothing. */
	public static final int DOES_DAMAGE = 0;
	/** How much an entity's box grows on every side for the beam. */
	public static final double MARGIN = 0.3;
	/** Seconds a turret in the beam is set on fire for. */
	public static final int TURRET_FIRE_SECONDS = 8;

	/** An emitter's beam starts inside its own cell, this far from the support behind it. */
	private static final double START = 0.1;

	private BeamRule() {
	}

	/** Where a segment starts and where it points. */
	public record Start(Point at, float yaw, float pitch) {
	}

	/** One straight piece of the beam. */
	public record Segment(Point from, Point to) {
	}

	/**
	 * The block face a segment ends on.
	 *
	 * @param at   the point on the face
	 * @param cell the block
	 * @param face the face
	 */
	public record Hit(Point at, Cell cell, int face) {
		/** The cell on the outer side of the face, which decides what the beam does there. */
		public Cell outside() {
			return switch (face) {
				case 0 -> new Cell(cell.x(), cell.y() - 1, cell.z());
				case 1 -> new Cell(cell.x(), cell.y() + 1, cell.z());
				case 2 -> new Cell(cell.x(), cell.y(), cell.z() - 1);
				case 3 -> new Cell(cell.x(), cell.y(), cell.z() + 1);
				case 4 -> new Cell(cell.x() - 1, cell.y(), cell.z());
				default -> new Cell(cell.x() + 1, cell.y(), cell.z());
			};
		}
	}

	/**
	 * The block trace of one segment.
	 *
	 * @param hit           the face that stops it, empty = nothing on the whole length
	 * @param sensorsPassed the sensors it went through before that, in order
	 */
	public record Trace(Optional<Hit> hit, List<Cell> sensorsPassed) {
	}

	/** What an entity is to the beam. Items, arrows and the gun pedestal are never reported. */
	public enum Kind {
		/** A prism cube: stops the beam and sends it on. */
		PRISM(true),
		/** A turret: stops the beam and is set on fire. */
		TURRET(true),
		/** Any other solid entity that is not a creature, and the radio: stops the beam. */
		SOLID(true),
		/** A living thing: the beam goes through it and pushes it. */
		LIVING(false),
		/** An energy pellet: the beam goes through it. */
		PELLET(false);

		private final boolean stops;

		Kind(boolean stops) {
			this.stops = stops;
		}

		/** Whether the beam ends at it. */
		public boolean stops() {
			return stops;
		}
	}

	/**
	 * An entity whose box, grown by {@link #MARGIN}, the segment crosses.
	 *
	 * @param id       the entity's id, unique in the world
	 * @param distance from the start of the segment to {@code at}
	 * @param at       where the segment meets the grown box
	 * @param onGround the entity stands on the ground
	 */
	public record Touched(int id, Kind kind, double distance, Point at, boolean onGround) {
	}

	/** A linked pair of portal cells: the one the beam enters and the matching one it leaves from. */
	public record Link(PortalPlane in, Cell inCell, PortalPlane out, Cell outCell) {
	}

	/** What stands in the cell outside the face a beam ends on. */
	public enum Target {
		RECEIVER,
		SENSOR,
		/** A portal linked to the moon: the beam ends there with no spark. */
		MOON_PORTAL,
		NONE
	}

	/** What only the game knows. */
	public interface World {
		/**
		 * The block trace over the whole length. Iron bars, glass, glass panes and blocks without a
		 * collision shape never stop it. A sensor met on any face of its own box but its front (the
		 * face looking away from its support) is passed and reported; met on its front, it stops the
		 * trace and is not reported.
		 *
		 * @param direction of length 1
		 */
		Trace trace(Point from, Point direction, double length);

		/** The entities the line crosses, in any order; a line that starts inside a grown box meets it where it leaves. */
		List<Touched> entities(Point from, Point to);

		/** The linked portal in {@link Hit#outside}, never one linked to the moon, which {@link #target} answers. */
		Optional<Link> portal(Hit hit);

		/** The centre and the facing of a prism cube; empty = it does not send the beam on, which ends at it. */
		Optional<Start> prism(Touched cube);

		/** What stands in {@link Hit#outside} when it is not a linked portal. */
		Target target(Hit hit);
	}

	/** Something the beam does this tick, in the order it happens. */
	public sealed interface Effect {
		/** A receiver or a sensor is lit: {@link Receiver#lit}. */
		record Activate(Cell cell, Target target) implements Effect {
		}

		/** A turret is set on fire for {@link #TURRET_FIRE_SECONDS}. */
		record Ignite(int entity) implements Effect {
		}

		/**
		 * A living thing on the ground: the burn sound, the sideways speed {@link BeamRule#push} of
		 * its position and {@code from}, and the hurt flash.
		 */
		record Push(int entity, Point from) implements Effect {
		}

		/** A pellet is crossed: {@link PelletRule.Fade#crossedByBeam}. */
		record FadePellet(int entity) implements Effect {
		}

		/** A prism cube sends the beam on and lights up. */
		record LightPrism(int entity) implements Effect {
		}

		/** The beam ends in a spark. */
		record Spark(Point at) implements Effect {
		}
	}

	/** One tick of the beam. */
	public record Walk(List<Segment> segments, List<Effect> effects) {
	}

	/** The start of the beam of an emitter that faces {@code facing}. */
	public static Start emitter(int facing, int x, int y, int z) {
		double far = 1.0 - START;
		return switch (facing) {
			case 0 -> new Start(new Point(x + 0.5, y + far, z + 0.5), 0F, 90F);
			case 1 -> new Start(new Point(x + 0.5, y + START, z + 0.5), 0F, -90F);
			case 2 -> new Start(new Point(x + 0.5, y + 0.5, z + far), 180F, 0F);
			case 3 -> new Start(new Point(x + 0.5, y + 0.5, z + START), 0F, 0F);
			case 4 -> new Start(new Point(x + far, y + 0.5, z + 0.5), 90F, 0F);
			default -> new Start(new Point(x + START, y + 0.5, z + 0.5), 270F, 0F);
		};
	}

	/** The unit direction of the beam of an emitter that faces {@code facing}. */
	public static Point direction(int facing) {
		Start start = emitter(facing, 0, 0, 0);
		return direction(start.yaw(), start.pitch());
	}

	/** The unit direction of a yaw and a pitch, with the sine table of 1.2.5. */
	public static Point direction(float yaw, float pitch) {
		return ProjectileRule.start(0.0, 0.0, 0.0, yaw, pitch).direction();
	}

	/** The speed along one horizontal axis the beam gives a living thing at {@code position} it enters at {@code from}. */
	public static double push(double position, double from) {
		return PUSH * (position - from);
	}

	/**
	 * Walks the beam of one tick. Each segment traces blocks first and entities after, so a sensor
	 * behind an entity is still lit; the nearest entity that stops the beam cuts the segment, and
	 * what is crossed up to there gets its effect. A prism cube sends the beam on only once in a walk;
	 * met again, it ends the beam without a spark, since the rest of the way would repeat itself.
	 */
	public static Walk walk(Start start, World world) {
		List<Segment> segments = new ArrayList<>();
		List<Effect> effects = new ArrayList<>();
		Set<Integer> usedPrisms = new HashSet<>();
		Integer leaving = null;
		Start current = start;
		while (current != null && segments.size() < SEGMENTS) {
			Point from = current.at();
			Point direction = direction(current.yaw(), current.pitch());
			Trace trace = world.trace(from, direction, LENGTH);
			for (Cell sensor : trace.sensorsPassed()) {
				effects.add(new Effect.Activate(sensor, Target.SENSOR));
			}
			Point to = trace.hit().map(Hit::at).orElseGet(() -> new Point(from.x() + direction.x() * LENGTH,
					from.y() + direction.y() * LENGTH, from.z() + direction.z() * LENGTH));

			Integer origin = leaving;
			List<Touched> touched = world.entities(from, to).stream()
					.filter(entity -> origin == null || entity.id() != origin)
					.sorted(Comparator.comparingDouble(Touched::distance))
					.toList();
			Optional<Touched> cut = touched.stream().filter(entity -> entity.kind().stops()).findFirst();
			for (Touched entity : touched) {
				if (cut.isEmpty() || entity.distance() <= cut.get().distance()) {
					touch(entity, effects);
				}
			}
			segments.add(new Segment(from, cut.map(Touched::at).orElse(to)));

			leaving = null;
			Start next = null;
			if (cut.isPresent()) {
				Touched entity = cut.get();
				Optional<Start> prism = entity.kind() == Kind.PRISM ? world.prism(entity) : Optional.empty();
				if (prism.isEmpty()) {
					effects.add(new Effect.Spark(entity.at()));
				} else if (usedPrisms.add(entity.id())) {
					effects.add(new Effect.LightPrism(entity.id()));
					leaving = entity.id();
					next = prism.get();
				}
			} else if (trace.hit().isPresent()) {
				Hit hit = trace.hit().get();
				Optional<Link> link = world.portal(hit);
				if (link.isPresent()) {
					next = through(link.get(), hit.at(), current.yaw(), current.pitch());
				} else {
					end(hit, world.target(hit), effects);
				}
			}
			current = next;
		}
		return new Walk(List.copyOf(segments), List.copyOf(effects));
	}

	private static void touch(Touched entity, List<Effect> effects) {
		switch (entity.kind()) {
			case TURRET -> effects.add(new Effect.Ignite(entity.id()));
			case PELLET -> effects.add(new Effect.FadePellet(entity.id()));
			case LIVING -> {
				if (entity.onGround()) {
					effects.add(new Effect.Push(entity.id(), entity.at()));
				}
			}
			case PRISM, SOLID -> {
			}
		}
	}

	private static void end(Hit hit, Target target, List<Effect> effects) {
		if (target == Target.RECEIVER || target == Target.SENSOR) {
			effects.add(new Effect.Activate(hit.outside(), target));
		}
		if (target == Target.SENSOR || target == Target.NONE) {
			effects.add(new Effect.Spark(hit.at()));
		}
	}

	/**
	 * Where a beam that enters a portal at {@code hit} goes on. Out of a floor or a ceiling it goes
	 * straight away from it, and so it does out of a wall when it entered by a floor or a ceiling.
	 * From wall to wall it keeps its height and its distance from the middle of the cell, its yaw
	 * turns with the pair and its pitch becomes level.
	 */
	public static Start through(Link link, Point hit, float yaw, float pitch) {
		PortalPlane in = link.in();
		PortalPlane out = link.out();
		Point centre = centre(out, link.outCell());
		if (out.set() == PortalPlane.CEILING) {
			return new Start(centre, 0F, 90F);
		}
		if (out.set() == PortalPlane.FLOOR) {
			return new Start(centre, 0F, -90F);
		}
		if (in.set() != PortalPlane.WALL) {
			return new Start(centre, yawOut(out), 0F);
		}
		Point entered = centre(in, link.inCell());
		float turn = yawOut(out) - yawIn(in);
		Point turned = direction(turn, 0F);
		double level = direction(0F, pitch).z();
		double x = centre.x();
		double z = centre.z();
		if (in.type() == 2 || in.type() == 4) {
			double aside = (hit.z() - entered.z()) * level;
			x += aside * turned.x();
			z += aside * turned.z();
		} else {
			double aside = (hit.x() - entered.x()) * level;
			x += aside * turned.z();
			z -= aside * turned.x();
		}
		return new Start(new Point(x, centre.y() + hit.y() - entered.y(), z), (yaw + turn) % 360.0F, 0F);
	}

	/** The middle of a portal cell's surface, 0.05 off the block it is on. */
	private static Point centre(PortalPlane plane, Cell cell) {
		double x = 0.5;
		double y = 0.5;
		double z = 0.5;
		if (plane.set() == PortalPlane.CEILING) {
			y = 0.95;
		} else if (plane.set() == PortalPlane.FLOOR) {
			y = 0.05;
		} else {
			switch (plane.type()) {
				case 1 -> z = 0.05;
				case 2 -> x = 0.95;
				case 3 -> z = 0.95;
				default -> x = 0.05;
			}
		}
		return new Point(cell.x() + x, cell.y() + y, cell.z() + z);
	}

	/** The yaw of something that looks straight into a wall portal. */
	private static float yawIn(PortalPlane wall) {
		return switch (wall.type()) {
			case 1 -> 180F;
			case 2 -> 270F;
			case 4 -> 90F;
			default -> 0F;
		};
	}

	/** The yaw of something that looks straight out of a wall portal. */
	private static float yawOut(PortalPlane wall) {
		return (yawIn(wall) + 180F) % 360F;
	}

	/**
	 * A receiver or a sensor, both fields saved. The original saves only {@code active}, and a device
	 * saved lit never goes off again; ours does.
	 *
	 * @param timeout ticks left
	 */
	public record Receiver(boolean active, int timeout) {
		public static final Receiver OFF = new Receiver(false, 0);

		/** The beam lights it this tick. */
		public Receiver lit() {
			return new Receiver(true, TIMEOUT);
		}

		/** One tick: an active one counts down and goes off at 0. */
		public Receiver step() {
			return active && timeout > 1 ? new Receiver(true, timeout - 1) : OFF;
		}
	}
}
