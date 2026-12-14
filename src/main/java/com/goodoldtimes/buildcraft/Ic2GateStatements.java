package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.gate.Ic2Statements;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.ic2.DetectorCableBlockEntity;
import com.goodoldtimes.ic2.ElectricItem;
import com.goodoldtimes.ic2.ElectricMachineBlockEntity;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.GeneratorBlockEntity;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.energy.StorageBuffer;
import com.goodoldtimes.ic2.generator.GeneratorBuffer;
import com.goodoldtimes.ic2.machine.MachineBuffer;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The game side of the IC2 gate triggers ({@link Ic2Statements}): how each is read on a block
 * beside the pipe, and the provider that offers them beside the IC2 blocks that have them
 * ({@code docs/modpack/buildcraft-ic2.md}). Registered once from {@link BuildCraftIc2#register()}.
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
		capacitor(Ic2Statements.CAPACITOR_EMPTY, energy -> !energy.hasEnergy());
		capacitor(Ic2Statements.CAPACITOR_HAS_ENERGY, Energy::hasEnergy);
		capacitor(Ic2Statements.CAPACITOR_HAS_ROOM, Energy::hasRoom);
		capacitor(Ic2Statements.CAPACITOR_FULL, energy -> !energy.hasRoom());
		slot(Ic2Statements.CHARGE_EMPTY, Ic2GateStatements::chargeSlot, Fill.EMPTY);
		slot(Ic2Statements.CHARGE_PARTIAL, Ic2GateStatements::chargeSlot, Fill.PARTIAL);
		slot(Ic2Statements.CHARGE_FULL, Ic2GateStatements::chargeSlot, Fill.FULL);
		slot(Ic2Statements.DISCHARGE_EMPTY, Ic2GateStatements::dischargeSlot, Fill.EMPTY);
		slot(Ic2Statements.DISCHARGE_PARTIAL, Ic2GateStatements::dischargeSlot, Fill.PARTIAL);
		slot(Ic2Statements.DISCHARGE_FULL, Ic2GateStatements::dischargeSlot, Fill.FULL);
		pair(Ic2Statements.WORKING, Ic2Statements.NOT_WORKING, Ic2GateStatements::working);
		pair(Ic2Statements.HAS_FUEL, Ic2Statements.NO_FUEL, entity -> entity instanceof GeneratorBlockEntity generator && generator.fuel() > 0);
		pair(Ic2Statements.ENERGY_FLOWING, Ic2Statements.ENERGY_NOT_FLOWING,
				entity -> entity instanceof DetectorCableBlockEntity && entity.getBlockState().getValue(CableBlock.ACTIVE));
		GateStatements.registerNeighbourProvider(PROVIDER);
	}

	/** What a charge or discharge trigger asks of the item in its slot. */
	private enum Fill {
		EMPTY,
		PARTIAL,
		FULL
	}

	/** The two answers the energy buffer triggers read: some energy above the bottom threshold, some room below the top one. */
	record Energy(boolean hasEnergy, boolean hasRoom) {
	}

	/**
	 * The energy buffer of an IC2 neighbour, by kind: a machine has energy above its max input and
	 * room below its ceiling less its max input; a generator has energy above 0 and room below its
	 * capacity; a storage block has energy above the packet it sends and room below its capacity.
	 * Null for any other block.
	 */
	static @Nullable Energy energy(@Nullable BlockEntity entity) {
		if (entity instanceof ElectricMachineBlockEntity machine) {
			MachineBuffer buffer = machine.buffer();
			return new Energy(buffer.energy() > buffer.maxInput(), buffer.energy() < buffer.ceiling() - buffer.maxInput());
		}
		if (entity instanceof GeneratorBlockEntity generator) {
			GeneratorBuffer buffer = generator.buffer();
			return new Energy(buffer.stored() > 0, buffer.stored() < buffer.capacity());
		}
		if (entity instanceof EuStorageBlockEntity storage) {
			StorageBuffer buffer = storage.buffer();
			return new Energy(buffer.energy() > buffer.tier().output(), buffer.energy() < buffer.tier().capacity());
		}
		return null;
	}

	/** The item in the slot that charges items: the upper slot of a generator or a storage block; null for other blocks. */
	static @Nullable ItemStack chargeSlot(@Nullable BlockEntity entity) {
		if (entity instanceof GeneratorBlockEntity generator) {
			return generator.getItem(GeneratorBlockEntity.CHARGE_SLOT);
		}
		if (entity instanceof EuStorageBlockEntity storage) {
			return storage.getItem(EuStorageBlockEntity.CHARGE_SLOT);
		}
		return null;
	}

	/** The item in the slot that drains items: the lower slot of a machine or a storage block; null for other blocks. */
	static @Nullable ItemStack dischargeSlot(@Nullable BlockEntity entity) {
		if (entity instanceof ElectricMachineBlockEntity machine) {
			return machine.getItem(ElectricMachineBlockEntity.LOWER_SLOT);
		}
		if (entity instanceof EuStorageBlockEntity storage) {
			return storage.getItem(EuStorageBlockEntity.DISCHARGE_SLOT);
		}
		return null;
	}

	/** A machine that is lit; a generator never reads as working, as in the original. */
	private static boolean working(BlockEntity entity) {
		return entity instanceof ElectricMachineBlockEntity && entity.getBlockState().getValue(MachineBlock.ACTIVE);
	}

	private static void capacitor(Statements.Trigger trigger, Predicate<Energy> test) {
		GateStatements.registerNeighbourTrigger(trigger, (neighbour, parameter) -> {
			Energy energy = energy(neighbour.entity());
			return energy != null && test.test(energy);
		});
	}

	/**
	 * A charge or discharge trigger: the slot is read by its role, whatever face the pipe touches.
	 * Only an electric item answers: empty at charge 0, partial between 0 and its maximum, full at
	 * its maximum; an empty slot or another item reads false for all three.
	 */
	private static void slot(Statements.Trigger trigger, Function<@Nullable BlockEntity, @Nullable ItemStack> slot, Fill fill) {
		GateStatements.registerNeighbourTrigger(trigger, (neighbour, parameter) -> {
			ItemStack stack = slot.apply(neighbour.entity());
			if (stack == null || !(stack.getItem() instanceof ElectricItem item)) {
				return false;
			}
			int charge = Ic2Electric.charge(stack);
			boolean hasCharge = charge > 0;
			boolean hasRoom = charge < item.spec().maxCharge();
			return switch (fill) {
				case EMPTY -> !hasCharge;
				case PARTIAL -> hasCharge && hasRoom;
				case FULL -> !hasRoom;
			};
		});
	}

	/**
	 * A trigger and its "not" form: the first holds when {@code test} holds for the neighbour; the
	 * second for any other neighbour that has a block entity (the original only asked neighbours
	 * with one).
	 */
	private static void pair(Statements.Trigger yes, Statements.Trigger no, Predicate<BlockEntity> test) {
		GateStatements.registerNeighbourTrigger(yes, (neighbour, parameter) -> neighbour.entity() != null && test.test(neighbour.entity()));
		GateStatements.registerNeighbourTrigger(no, (neighbour, parameter) -> neighbour.entity() != null && !test.test(neighbour.entity()));
	}

	/**
	 * What a neighbour offers, by its kind: the energy buffer four for a machine, a generator or a
	 * storage block; the charge three for a generator or a storage block; the discharge three for a
	 * machine or a storage block; working and not working for a machine or a generator; the fuel
	 * pair for a generator; the flow pair for the detector cable.
	 */
	static List<Statements.Trigger> offered(@Nullable BlockEntity entity) {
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
