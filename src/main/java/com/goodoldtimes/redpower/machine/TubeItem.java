package com.goodoldtimes.redpower.machine;

/**
 * One stack on its way through the tubes, with what travels with it. No Minecraft class. All of it is saved.
 *
 * @param <S> a stack that can shrink
 */
public final class TubeItem<S> {
	/** Not a mode of an item: the one a machine pushes with, and the one a search asks a tube with to go through it. */
	public static final int PUSHED = 0;
	/** Looking for a destination. */
	public static final int SEEKING = 1;
	/** Turned away once: a machine takes it back on its output face. */
	public static final int RETURNING = 2;
	/** Called by a retriever: it passes the inventories on its way. */
	public static final int CALLED = 3;

	/** The progress that takes it from a face to the centre, and again from the centre to a face. */
	public static final int HALF = 128;
	private static final int SPEED = 16;

	public S stack;
	/** Until it is {@link #scheduled} the face it came in by, then the face it leaves by; 0-5. */
	public int side;
	/** 0 to {@link #HALF}, within the half of the tube it is in. */
	public int progress;
	public int mode = SEEKING;
	/** 0 for none, 1-16 as painted by a machine. */
	public int colour;
	/** Extra speed, lost one by one. */
	public int power;
	/** Whether it went through the centre, so that {@link #side} is its way out. */
	public boolean scheduled;

	public TubeItem(S stack) {
		this.stack = stack;
	}

	/** Moves it by one tick. True when it reached the end of the half it is in, the centre or the face. */
	public boolean advance() {
		progress += power + SPEED;
		if (progress < HALF) {
			return false;
		}
		if (power > 0) {
			power--;
		}
		return true;
	}
}
