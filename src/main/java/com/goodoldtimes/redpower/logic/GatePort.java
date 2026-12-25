package com.goodoldtimes.redpower.logic;

/** What a {@link GateMachine} asks of whoever hosts it: the game, or the fake world of a test. No Minecraft class. */
public interface GatePort {
	/**
	 * Which of some local sides are powered now.
	 *
	 * @param locals sides of {@link FaceFrame}
	 * @param channel 0 for plain redstone, 1-16 for a colour of a cable
	 * @return a mask, a subset of {@code locals}: the bit of a side is set when any strength above 0 arrives there, the
	 *     weakest dust included. Never a strength.
	 */
	int input(int locals, int channel);

	/**
	 * What the gate gives has changed: the wires, then the game are told before this returns. They may call
	 * {@link GateMachine#inputChanged} meanwhile. Called from inside a call of the signal engine, the wires follow at
	 * the end of that call, and the gate is told then.
	 */
	void outputsChanged();

	/** Something of {@link GateMachine#state()} changed: to be saved, and drawn again. */
	void stateChanged();

	/** The gate clock, which every pending tick counts by. */
	long now();

	/** The day clock, which the sequencer follows. */
	long dayTime();

	/** A number from 0 to {@code bound}, excluded. */
	int random(int bound);

	/** The light at the block, 0-15, for the light sensor; 0 under a cover that light does not cross. */
	int light();
}
