package com.goodoldtimes.ic2.reactor;

import java.util.Random;

/**
 * The nuclear reactor simulation, with no game class: hull heat, the EU output of the last
 * reactor tick and the grid. The world side counts the chambers (the size), runs a reactor
 * tick every {@link #TICK_PERIOD} game ticks and acts on what it returns.
 */
public final class ReactorRule {
	/** Game ticks between two reactor ticks. */
	public static final int TICK_PERIOD = 20;
	/** Columns with no chamber. */
	public static final int MIN_SIZE = 3;
	/** Columns with a chamber on each of the six faces. */
	public static final int MAX_SIZE = ReactorGrid.COLUMNS;

	private final ReactorGrid grid = new ReactorGrid();
	private final Random random;
	private int heat;
	private int output;
	private int size = MAX_SIZE;

	public ReactorRule(Random random) {
		this.random = random;
	}

	public ReactorGrid grid() {
		return grid;
	}

	Random random() {
		return random;
	}

	/** Hull heat. */
	public int heat() {
		return heat;
	}

	public void setHeat(int heat) {
		this.heat = heat;
	}

	/** EU per game tick produced by the last reactor tick. */
	public int output() {
		return output;
	}

	public void setOutput(int output) {
		this.output = output;
	}

	/** Columns in use: 3 plus the chambers touching the reactor. */
	public int size() {
		return size;
	}

	public void setSize(int size) {
		if (size < MIN_SIZE || size > MAX_SIZE) {
			throw new IllegalArgumentException("reactor size " + size);
		}
		this.size = size;
	}
}
