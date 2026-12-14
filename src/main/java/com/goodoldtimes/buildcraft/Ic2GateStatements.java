package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.buildcraft.gate.Ic2Statements;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.ic2.DetectorCableBlockEntity;
import com.goodoldtimes.ic2.ElectricMachineBlockEntity;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.GeneratorBlockEntity;

import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The game side of the IC2 gate triggers ({@link Ic2Statements}): the provider that offers them
 * beside the IC2 blocks that have them. Registered once from {@link BuildCraftIc2#register()}.
 */
public final class Ic2GateStatements {
	private static final GateStatements.NeighbourProvider PROVIDER = new GateStatements.NeighbourProvider() {
		@Override
		public List<Statements.Trigger> triggers(GateStatements.Neighbour neighbour) {
			return offered(neighbour.entity());
		}
	};

	private static boolean registered;

	private Ic2GateStatements() {
	}

	/** Registers the provider; a second call does nothing. */
	static synchronized void register() {
		if (registered) {
			return;
		}
		registered = true;
		GateStatements.registerNeighbourProvider(PROVIDER);
	}

	/**
	 * What a neighbour offers, by its kind: the energy buffer four for a machine, a generator or a
	 * storage block; the charge three for a generator or a storage block; the discharge three for a
	 * machine or a storage block; working and not working for a machine or a generator; the fuel
	 * pair for a generator; the flow pair for the detector cable.
	 */
	static List<Statements.Trigger> offered(BlockEntity entity) {
		boolean machine = entity instanceof ElectricMachineBlockEntity;
		boolean generator = entity instanceof GeneratorBlockEntity;
		boolean storage = entity instanceof EuStorageBlockEntity;
		List<Statements.Trigger> offered = new ArrayList<>();
		if (machine || generator || storage) {
			offered.addAll(Ic2Statements.CAPACITOR);
		}
		if (generator || storage) {
			offered.addAll(Ic2Statements.CHARGE);
		}
		if (machine || storage) {
			offered.addAll(Ic2Statements.DISCHARGE);
		}
		if (machine || generator) {
			offered.addAll(Ic2Statements.WORK);
		}
		if (generator) {
			offered.addAll(Ic2Statements.FUEL);
		}
		if (entity instanceof DetectorCableBlockEntity) {
			offered.addAll(Ic2Statements.FLOW);
		}
		return offered;
	}
}
