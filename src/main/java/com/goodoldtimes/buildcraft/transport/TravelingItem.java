package com.goodoldtimes.buildcraft.transport;

import com.goodoldtimes.buildcraft.energy.MjSide;
import org.jspecify.annotations.Nullable;

/**
 * One item travelling inside an item pipe, free of any game class: what the pipe saves for it.
 * The path runs from the face the item entered by to the centre, then from the centre to the
 * exit face; {@link #progress()} is the distance covered along that path, in blocks.
 *
 * <p>The centre of the path is not the centre of the block: items travel on a line 0.25 above
 * the bottom of the block (the pipe's floor line), so the centre point is (0.5, 0.25, 0.5).
 *
 * @param <T> the stack the item carries; the pipe rule never looks inside it
 */
public final class TravelingItem<T> {
	/** Height of the line items travel on, from the bottom of the block. */
	public static final double FLOOR = 0.25;

	private T stack;
	private MjSide entry;
	private MjSide exit;
	private double progress;
	private float speed;
	private @Nullable Object tag;

	/**
	 * A new item, not yet in a pipe: it enters at {@code progress} from the face the pipe gives
	 * it (0 = on the face, {@link #toCentre} of that face = at the centre).
	 */
	public TravelingItem(T stack, float speed, double progress) {
		this(stack, null, null, progress, speed);
	}

	/** An item as saved: every field, the exit null while the centre is not reached. */
	public TravelingItem(T stack, MjSide entry, MjSide exit, double progress, float speed) {
		this.stack = stack;
		this.entry = entry;
		this.exit = exit;
		this.progress = progress;
		this.speed = speed;
	}

	public T stack() {
		return stack;
	}

	public void setStack(T stack) {
		this.stack = stack;
	}

	/** The face the item entered the current pipe by; null before it enters one. */
	public MjSide entry() {
		return entry;
	}

	/** The face chosen at the centre; null while the item travels towards the centre. */
	public MjSide exit() {
		return exit;
	}

	/** Distance covered from the entry face, in blocks. */
	public double progress() {
		return progress;
	}

	/** Blocks travelled per tick. */
	public float speed() {
		return speed;
	}

	public void setSpeed(float speed) {
		this.speed = speed;
	}

	/**
	 * Private data another mod put on the item, null for an ordinary one. It travels with the item
	 * from pipe to pipe; the pipes never look inside it, and only a {@link JoinableTag} lets the item
	 * be joined with another.
	 */
	public @Nullable Object tag() {
		return tag;
	}

	public void setTag(@Nullable Object tag) {
		this.tag = tag;
	}

	/** Whether the private data of the two items lets them be joined: neither has any, or the tag of this one agrees. */
	boolean tagJoins(TravelingItem<?> other) {
		if (tag == null || other.tag == null) {
			return tag == other.tag;
		}
		return tag instanceof JoinableTag joinable && joinable.joins(other.tag);
	}

	/** Whether the item still travels towards the centre (no exit chosen yet). */
	public boolean toCentre() {
		return exit == null;
	}

	void enter(MjSide face) {
		this.entry = face;
		this.exit = null;
	}

	void setExit(MjSide exit) {
		this.exit = exit;
	}

	void setProgress(double progress) {
		this.progress = progress;
	}

	/** Distance from the point where the path crosses {@code face} to the centre point. */
	public static double toCentre(MjSide face) {
		return switch (face) {
			case DOWN -> FLOOR;
			case UP -> 1 - FLOOR;
			default -> 0.5;
		};
	}

	/** The length of the whole path between two faces, through the centre. */
	public static double pathLength(MjSide entry, MjSide exit) {
		return toCentre(entry) + toCentre(exit);
	}

	/**
	 * Where the item is inside the block, each coordinate from 0 to 1 while it is inside: on the
	 * line from the entry face to the centre, then on the line from the centre to the exit face.
	 * This is the point on the floor line; a renderer lifts the drawn item above it.
	 */
	public Place place() {
		if (entry == null) {
			return new Place(0.5, FLOOR, 0.5);
		}
		if (exit == null) {
			Place start = facePoint(entry);
			MjSide towards = entry.opposite();
			return new Place(start.x + dx(towards) * progress, start.y + dy(towards) * progress,
					start.z + dz(towards) * progress);
		}
		double out = progress - toCentre(entry);
		return new Place(0.5 + dx(exit) * out, FLOOR + dy(exit) * out, 0.5 + dz(exit) * out);
	}

	/** The point where the path crosses {@code face}. */
	static Place facePoint(MjSide face) {
		double d = toCentre(face);
		return new Place(0.5 + dx(face) * d, FLOOR + dy(face) * d, 0.5 + dz(face) * d);
	}

	private static int dx(MjSide face) {
		return face == MjSide.EAST ? 1 : face == MjSide.WEST ? -1 : 0;
	}

	private static int dy(MjSide face) {
		return face == MjSide.UP ? 1 : face == MjSide.DOWN ? -1 : 0;
	}

	private static int dz(MjSide face) {
		return face == MjSide.SOUTH ? 1 : face == MjSide.NORTH ? -1 : 0;
	}

	/** A {@link #tag} that lets a crowded pipe join its item with an equal one. */
	public interface JoinableTag {
		/**
		 * Whether an equal item with the tag {@code other} may be added to the item of this one, which
		 * keeps this tag; the other tag is forgotten. The answer is the same the other way round.
		 */
		boolean joins(Object other);
	}

	/** A point inside the block, in blocks from its lowest corner. */
	public record Place(double x, double y, double z) {
	}
}
