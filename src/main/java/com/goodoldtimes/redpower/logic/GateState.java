package com.goodoldtimes.redpower.logic;

import java.util.Arrays;
import java.util.function.IntUnaryOperator;

/**
 * Everything a logic gate saves, with no game class. Never changed: a rule answers the next state.
 *
 * @param inputs    the local sides that were lit at the last reading: RIGHT 1, BACK 2, LEFT 4, FRONT 8
 * @param outputs   the local sides the gate lights
 * @param flags     {@link #POWERED}, {@link #DISABLED} and {@link #ACTIVE}; each rule gives them its own meaning
 * @param config    the configuration chosen with the screwdriver; in the repeater, the delay chosen with a click
 * @param tickAt    when the pending tick is due, a time of the gate clock, or {@link #NO_TICK}
 * @param start     when the present count of a timer or a state cell began, a time of the gate clock
 * @param interval  the ticks a clock gate counts; the timer keeps two less than it shows
 * @param count     the counter's number
 * @param max       the counter's highest number
 * @param up        what the counter adds
 * @param down      what the counter takes
 * @param strengths the signal strengths of an array cell (one per net) or a transceiver (per net and channel)
 * @param bus       the present and the next channel sets of a transceiver
 */
public record GateState(int inputs, int outputs, int flags, int config, long tickAt, long start, int interval,
		int count, int max, int up, int down, int[] strengths, int[] bus) {
	/** The {@link #flags}. */
	public static final int POWERED = 1;
	public static final int DISABLED = 2;
	public static final int ACTIVE = 4;

	/** No tick is pending. */
	public static final long NO_TICK = GateSchedule.NONE;

	/** A gate with nothing lit, chosen, counted or pending. */
	public static final GateState EMPTY =
			new GateState(0, 0, 0, 0, NO_TICK, 0, 0, 0, 0, 0, 0, new int[0], new int[0]);

	/** The local sides of a gate, as bits. */
	static final int RIGHT = FaceFrame.RIGHT;
	static final int BACK = FaceFrame.BACK;
	static final int LEFT = FaceFrame.LEFT;
	static final int FRONT = FaceFrame.FRONT;

	/** The arrays are copied, so that a state shares nothing with whoever made it. */
	public GateState {
		strengths = strengths.clone();
		bus = bus.clone();
	}

	/** A copy. */
	@Override
	public int[] strengths() {
		return strengths.clone();
	}

	/** A copy. */
	@Override
	public int[] bus() {
		return bus.clone();
	}

	/** Whether a flag is on. */
	public boolean is(int flag) {
		return (flags & flag) != 0;
	}

	/** Whether the pending tick is due: from now until it runs, most gates take no notice of a change. */
	public boolean isDue(long now) {
		return GateSchedule.due(tickAt, now);
	}

	/** Asks a tick that many ticks ahead. Only one is pending: the earlier of the two stays. */
	GateState ask(long now, int delay) {
		long at = GateSchedule.request(tickAt, now, delay);
		return at == tickAt ? this : withTickAt(at);
	}

	/** Turns a flag on or off. */
	GateState with(int flag, boolean on) {
		return withFlags(on ? flags | flag : flags & ~flag);
	}

	public GateState withInputs(int value) {
		return new GateState(value, outputs, flags, config, tickAt, start, interval, count, max, up, down, strengths, bus);
	}

	public GateState withOutputs(int value) {
		return new GateState(inputs, value, flags, config, tickAt, start, interval, count, max, up, down, strengths, bus);
	}

	public GateState withFlags(int value) {
		return new GateState(inputs, outputs, value, config, tickAt, start, interval, count, max, up, down, strengths, bus);
	}

	public GateState withConfig(int value) {
		return new GateState(inputs, outputs, flags, value, tickAt, start, interval, count, max, up, down, strengths, bus);
	}

	public GateState withTickAt(long value) {
		return new GateState(inputs, outputs, flags, config, value, start, interval, count, max, up, down, strengths, bus);
	}

	public GateState withStart(long value) {
		return new GateState(inputs, outputs, flags, config, tickAt, value, interval, count, max, up, down, strengths, bus);
	}

	public GateState withInterval(int value) {
		return new GateState(inputs, outputs, flags, config, tickAt, start, value, count, max, up, down, strengths, bus);
	}

	public GateState withCount(int value) {
		return new GateState(inputs, outputs, flags, config, tickAt, start, interval, value, max, up, down, strengths, bus);
	}

	public GateState withStrengths(int[] value) {
		return new GateState(inputs, outputs, flags, config, tickAt, start, interval, count, max, up, down, value, bus);
	}

	public GateState withBus(int[] value) {
		return new GateState(inputs, outputs, flags, config, tickAt, start, interval, count, max, up, down, strengths, value);
	}

	/** Equal arrays are equal by what they hold. */
	@Override
	public boolean equals(Object other) {
		return other instanceof GateState that && inputs == that.inputs && outputs == that.outputs && flags == that.flags
				&& config == that.config && tickAt == that.tickAt && start == that.start && interval == that.interval
				&& count == that.count && max == that.max && up == that.up && down == that.down
				&& Arrays.equals(strengths, that.strengths) && Arrays.equals(bus, that.bus);
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(new int[] {inputs, outputs, flags, config, Long.hashCode(tickAt), Long.hashCode(start),
				interval, count, max, up, down, Arrays.hashCode(strengths), Arrays.hashCode(bus)});
	}

	/**
	 * What a gate with memory does. A rule keeps nothing itself, so one serves every gate of its kind.
	 *
	 * <p>Whoever hosts the gate, each tick: when the pending tick is due, reads the inputs and calls {@link #onTick},
	 * tells the change, and calls {@link #afterTick} with the inputs read anew; then, due or not, {@link #eachTick}.
	 * After any call that changed the lit sides or the flags, and always after {@link #onConfig} and
	 * {@link #onClick}, it reads the inputs again and calls {@link #onInput}: a gate may read back the wire it lights.
	 * Reading again when nothing changed is harmless. The neighbours are told, before that reading, only when the lit
	 * sides changed and always after {@link #onConfig} and {@link #onClick}; a change of flags alone tells nobody.
	 * {@link GateMachine} is that host, with what a few kinds do otherwise.
	 *
	 * <p>{@code inputs} are always the sides of {@link #inputSides} that are lit now.
	 */
	public interface Rule {
		/** The state of a gate just placed. */
		GateState placed();

		/** The local sides it reads. */
		int inputSides();

		/** The local sides a gate in this state lights. */
		int lit(GateState state);

		/**
		 * The inputs may have changed. Called at any time, also while the pending tick is due: what each kind then
		 * leaves for the tick is decided here.
		 */
		GateState onInput(GateState state, int inputs, long now);

		/**
		 * Runs the pending tick, which is due.
		 *
		 * @param random a function from a bound to a number from 0 to the bound, excluded
		 */
		GateState onTick(GateState state, int inputs, long now, IntUnaryOperator random);

		/** Ends the pending tick, once the neighbours know the lit sides it left. */
		default GateState afterTick(GateState state, int inputs, long now) {
			return state;
		}

		/**
		 * Runs at every tick, after the pending one.
		 *
		 * @param dayTime the time of the day clock, which is not the gate clock
		 */
		default GateState eachTick(GateState state, long now, long dayTime) {
			return state;
		}

		/** The screwdriver chose another configuration. */
		default GateState onConfig(GateState state, int config) {
			return relit(state.withConfig(config));
		}

		/** A player clicked the gate; null when a click does nothing to this kind. */
		default GateState onClick(GateState state) {
			return null;
		}

		/** The state with its lit sides worked out again. */
		default GateState relit(GateState state) {
			int lit = lit(state);
			return lit == state.outputs ? state : state.withOutputs(lit);
		}
	}
}
