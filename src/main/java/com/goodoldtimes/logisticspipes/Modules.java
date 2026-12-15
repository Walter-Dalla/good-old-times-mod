package com.goodoldtimes.logisticspipes;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

import com.goodoldtimes.logisticspipes.logic.ModuleKind;

/** The {@link PipeModule} of each {@link ModuleKind}, registered as the mod starts. */
public final class Modules {
	private static final Map<ModuleKind, Function<PipeModule.Context, PipeModule>> FACTORIES = new EnumMap<>(ModuleKind.class);

	private Modules() {
	}

	/** Says how the module of a kind is made; a second call for the same kind throws. */
	public static void register(ModuleKind kind, Function<PipeModule.Context, PipeModule> factory) {
		if (FACTORIES.putIfAbsent(kind, factory) != null) {
			throw new IllegalStateException("the module " + kind + " is already registered");
		}
	}

	/** A new module for a slot; one that does nothing for a kind without its own, as the blank one. */
	static PipeModule create(ModuleKind kind, PipeModule.Context context) {
		return FACTORIES.getOrDefault(kind, InertModule::new).apply(context);
	}

	private static final class InertModule extends PipeModule {
		private InertModule(Context context) {
			super(context);
		}
	}
}
