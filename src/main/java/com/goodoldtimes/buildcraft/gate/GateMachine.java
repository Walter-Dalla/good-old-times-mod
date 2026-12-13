package com.goodoldtimes.buildcraft.gate;

/**
 * A machine a gate can watch (the machine active and inactive triggers) and, when it allows it,
 * drive (the on, off and loop actions).
 */
public interface GateMachine {
	/** Whether the machine is working now. */
	boolean gateActive();

	/** Whether the machine accepts the on, off and loop actions. */
	default boolean allowsGateActions() {
		return false;
	}

	/** Called for each action a neighbouring gate resolved true. */
	default void gateAction(Statements.Action action) {
	}
}
