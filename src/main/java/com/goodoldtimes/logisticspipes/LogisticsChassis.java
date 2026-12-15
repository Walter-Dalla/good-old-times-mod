package com.goodoldtimes.logisticspipes;

/** Registers the chassis pipes and their modules of Logistics Pipes. */
public final class LogisticsChassis {
	private LogisticsChassis() {
	}

	/** Called from {@code LogisticsPipes.register()}. */
	public static void register() {
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			if (kind.chassis()) {
				PipeLogics.register(kind, ChassisLogic::new);
			}
		}
	}
}
