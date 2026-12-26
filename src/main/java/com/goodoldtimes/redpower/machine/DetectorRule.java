package com.goodoldtimes.redpower.machine;

/**
 * The redstone of the item detector. It counts what its pattern asks for as pulses, and gives them one after the
 * other, each two ticks lit and two dark; or it is lit while its output is blocked.
 */
public final class DetectorRule {
	/** Their order is the order of the states of the button and the number that is saved. */
	public enum Mode {
		/** A pulse for each item of a stack. */
		ITEMS,
		/** A pulse for each stack. */
		STACKS,
		/** Lit while something it could not send waits. */
		BLOCKED
	}

	/**
	 * @param lit     whether it gives redstone
	 * @param halfway whether the first of the two ticks of this half of a pulse is what comes next
	 * @param pending the pulses it still has to begin
	 */
	public record State(boolean lit, boolean halfway, int pending) {
		public static final State DARK = new State(false, false, 0);
	}

	private DetectorRule() {
	}

	/** After a stack of {@code count} that the pattern asks for came in. */
	public static State passed(Mode mode, State state, int count) {
		int pulses = switch (mode) {
			case ITEMS -> count;
			case STACKS -> 1;
			case BLOCKED -> 0;
		};
		return new State(state.lit, state.halfway, state.pending + pulses);
	}

	/** After it tried to send what waits; {@code blocked} when something still does. */
	public static State sent(Mode mode, State state, boolean blocked) {
		if (mode != Mode.BLOCKED || blocked == state.lit) {
			return state;
		}
		return blocked ? new State(true, false, 0) : new State(false, state.halfway, state.pending);
	}

	/** One tick of the game. Pulses that were pending when the mode became {@link Mode#BLOCKED} wait for another mode. */
	public static State tick(Mode mode, State state) {
		if (mode == Mode.BLOCKED) {
			return state;
		}
		if (state.lit) {
			return state.halfway ? new State(true, false, state.pending) : new State(false, state.pending > 0, state.pending);
		}
		if (state.pending == 0) {
			return state;
		}
		return state.halfway ? new State(false, false, state.pending) : new State(true, true, state.pending - 1);
	}
}
