package com.goodoldtimes.logisticspipes;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/** The {@link PipeLogic} of each {@link LogisticsPipeKind}, registered as the mod starts. */
public final class PipeLogics {
	private static final Map<LogisticsPipeKind, Function<PipeHost, PipeLogic>> FACTORIES = new EnumMap<>(LogisticsPipeKind.class);

	private PipeLogics() {
	}

	/** Says how the logic of a kind is made; a second call for the same kind throws. */
	public static void register(LogisticsPipeKind kind, Function<PipeHost, PipeLogic> factory) {
		if (FACTORIES.putIfAbsent(kind, factory) != null) {
			throw new IllegalStateException("the logic of " + kind + " is already registered");
		}
	}

	/** A new logic for a pipe; one that does nothing, so that the pipe only relays, for a kind without its own. */
	static PipeLogic create(LogisticsPipeKind kind, PipeHost host) {
		return FACTORIES.getOrDefault(kind, RelayLogic::new).apply(host);
	}

	private static final class RelayLogic extends PipeLogic {
		private RelayLogic(PipeHost host) {
			super(host);
		}
	}
}
