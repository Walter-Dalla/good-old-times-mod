package com.goodoldtimes.logisticspipes;

import java.util.List;

import com.goodoldtimes.buildcraft.GateStatements;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.gate.Statements;

/** Registers the gate statements of Logistics Pipes. Their ids are saved in the gates. */
public final class LogisticsGates {
	/** Holds while the network refused some request of the last round of the supplier pipe the gate is on. */
	public static final Statements.Trigger SUPPLIER_FAILED = Statements.trigger("logistics_supplier_failed", false);
	/** Switches off the logistics pipe the gate is on; see {@link LogisticsPipeBlockEntity#gateActions}. */
	public static final Statements.Action DISABLE_PIPE = Statements.action(LogisticsPipeBlockEntity.DISABLE_ACTION_ID);

	/** The trigger on the plain supplier only, not on the other two; the action on every logistics pipe. */
	private static final GateStatements.PipeProvider PROVIDER = new GateStatements.PipeProvider() {
		@Override
		public List<Statements.Trigger> triggers(GenericPipeBlockEntity pipe) {
			return pipe instanceof LogisticsPipeBlockEntity logistics && logistics.logisticsKind() == LogisticsPipeKind.SUPPLIER
					? List.of(SUPPLIER_FAILED) : List.of();
		}

		@Override
		public List<Statements.Action> actions(GenericPipeBlockEntity pipe) {
			return pipe instanceof LogisticsPipeBlockEntity ? List.of(DISABLE_PIPE) : List.of();
		}
	};

	private LogisticsGates() {
	}

	/** Called from {@code LogisticsPipes.register()}. */
	public static void register() {
		GateStatements.registerPipeTrigger(SUPPLIER_FAILED, (pipe, parameter) -> pipe instanceof LogisticsPipeBlockEntity logistics
				&& logistics.logic() instanceof SupplierLogic supplier && supplier.failed());
		GateStatements.registerPipeProvider(PROVIDER);
	}
}
