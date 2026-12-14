package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.gate.GateMachine;
import com.goodoldtimes.buildcraft.gate.Statements;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/**
 * The gate triggers read on the blocks beside a gated pipe, and the provider that offers them, as
 * BuildCraft 3.1.5's default trigger provider did: the four inventory triggers for a block with
 * item storage on the face toward the pipe, the four liquid triggers for a block with fluid
 * storage there, the two redstone triggers for a block that is a signal source. Registered once
 * from {@link BuildCraftGates#register()}.
 */
public final class GateNeighbourStatements {
	/** The inventory triggers, in the order the gate screen lists them. */
	public static final List<Statements.Trigger> INVENTORY = List.of(Statements.INVENTORY_EMPTY, Statements.INVENTORY_CONTAINS,
			Statements.INVENTORY_SPACE, Statements.INVENTORY_FULL);
	/** The liquid triggers, in the order the gate screen lists them. */
	public static final List<Statements.Trigger> LIQUID = List.of(Statements.LIQUID_EMPTY, Statements.LIQUID_CONTAINS,
			Statements.LIQUID_SPACE, Statements.LIQUID_FULL);
	/** The machine triggers, offered beside a {@link GateMachine}. */
	public static final List<Statements.Trigger> MACHINE = List.of(Statements.MACHINE_ACTIVE, Statements.MACHINE_INACTIVE);
	/** The machine actions, offered beside a machine that accepts them. */
	public static final List<Statements.Action> MACHINE_ACTIONS = List.of(Statements.ON, Statements.OFF, Statements.LOOP);
	/** The redstone triggers (read on the pipe itself), offered beside a signal source. */
	public static final List<Statements.Trigger> REDSTONE = List.of(Statements.REDSTONE_ACTIVE, Statements.REDSTONE_INACTIVE);

	/** What a trigger of the four of a kind asks of the contents. */
	private enum Fill {
		EMPTY,
		CONTAINS,
		SPACE,
		FULL
	}

	/** One tank seen by the liquid triggers: its liquid (null when empty), amount and capacity. */
	record Tank(@Nullable Fluid fluid, long amount, long capacity) {
	}

	private static final GateStatements.NeighbourProvider PROVIDER = new GateStatements.NeighbourProvider() {
		@Override
		public List<Statements.Trigger> triggers(GateStatements.Neighbour neighbour) {
			return defaultTriggers(neighbour);
		}

		@Override
		public List<Statements.Action> actions(GateStatements.Neighbour neighbour) {
			return neighbour.entity() instanceof GateMachine machine && machine.allowsGateActions() ? MACHINE_ACTIONS : List.of();
		}
	};

	private static boolean registered;

	private GateNeighbourStatements() {
	}

	/** Registers the readings and the provider; a second call does nothing. */
	static synchronized void register() {
		if (registered) {
			return;
		}
		registered = true;
		GateStatements.registerNeighbourTrigger(Statements.INVENTORY_EMPTY, (neighbour, parameter) -> inventory(neighbour, parameter, Fill.EMPTY));
		GateStatements.registerNeighbourTrigger(Statements.INVENTORY_CONTAINS, (neighbour, parameter) -> inventory(neighbour, parameter, Fill.CONTAINS));
		GateStatements.registerNeighbourTrigger(Statements.INVENTORY_SPACE, (neighbour, parameter) -> inventory(neighbour, parameter, Fill.SPACE));
		GateStatements.registerNeighbourTrigger(Statements.INVENTORY_FULL, (neighbour, parameter) -> inventory(neighbour, parameter, Fill.FULL));
		GateStatements.registerNeighbourTrigger(Statements.LIQUID_EMPTY, (neighbour, parameter) -> liquid(neighbour, parameter, Fill.EMPTY));
		GateStatements.registerNeighbourTrigger(Statements.LIQUID_CONTAINS, (neighbour, parameter) -> liquid(neighbour, parameter, Fill.CONTAINS));
		GateStatements.registerNeighbourTrigger(Statements.LIQUID_SPACE, (neighbour, parameter) -> liquid(neighbour, parameter, Fill.SPACE));
		GateStatements.registerNeighbourTrigger(Statements.LIQUID_FULL, (neighbour, parameter) -> liquid(neighbour, parameter, Fill.FULL));
		GateStatements.registerNeighbourTrigger(Statements.MACHINE_ACTIVE,
				(neighbour, parameter) -> neighbour.entity() instanceof GateMachine machine && machine.gateActive());
		GateStatements.registerNeighbourTrigger(Statements.MACHINE_INACTIVE,
				(neighbour, parameter) -> neighbour.entity() instanceof GateMachine machine && !machine.gateActive());
		GateStatements.registerNeighbourProvider(PROVIDER);
	}

	/** The default list: inventory, liquid, then redstone, each when the neighbour has what it reads. */
	private static List<Statements.Trigger> defaultTriggers(GateStatements.Neighbour neighbour) {
		List<Statements.Trigger> offered = new ArrayList<>();
		if (hasSlot(itemStorage(neighbour))) {
			offered.addAll(INVENTORY);
		}
		if (!tanks(neighbour).isEmpty()) {
			offered.addAll(LIQUID);
		}
		if (neighbour.entity() instanceof GateMachine) {
			offered.addAll(MACHINE);
		}
		if (neighbour.state().isSignalSource()) {
			offered.addAll(REDSTONE);
		}
		return offered;
	}

	private static @Nullable Storage<ItemVariant> itemStorage(GateStatements.Neighbour neighbour) {
		return ItemStorage.SIDED.find(neighbour.level(), neighbour.pos(), neighbour.state(), neighbour.entity(), neighbour.face());
	}

	private static boolean hasSlot(@Nullable Storage<ItemVariant> storage) {
		return storage != null && storage.iterator().hasNext();
	}

	/**
	 * The inventory triggers over the slots seen from the pipe's side. Items: some slot holds
	 * something (with a parameter, something of the parameter's item). Space: some slot is empty,
	 * or, with a parameter, holds less than a full stack of the parameter's item. Empty is no
	 * items, full is no space. A block with no slot there reads false for all four.
	 */
	private static boolean inventory(GateStatements.Neighbour neighbour, ItemStack parameter, Fill fill) {
		Storage<ItemVariant> storage = itemStorage(neighbour);
		if (!hasSlot(storage)) {
			return false;
		}
		boolean items = false;
		boolean space = false;
		for (StorageView<ItemVariant> slot : storage) {
			boolean filled = !slot.isResourceBlank() && slot.getAmount() > 0;
			boolean searched = filled && !parameter.isEmpty() && slot.getResource().getItem() == parameter.getItem();
			items |= parameter.isEmpty() ? filled : searched;
			space |= !filled || searched && slot.getAmount() < slot.getCapacity();
		}
		return switch (fill) {
			case EMPTY -> !items;
			case CONTAINS -> items;
			case SPACE -> space;
			case FULL -> !space;
		};
	}

	/** The tanks seen from the pipe's side: every view of the neighbour's fluid storage on that face. */
	static List<Tank> tanks(GateStatements.Neighbour neighbour) {
		Storage<FluidVariant> storage = FluidStorage.SIDED.find(neighbour.level(), neighbour.pos(), neighbour.state(), neighbour.entity(),
				neighbour.face());
		if (storage == null) {
			return List.of();
		}
		List<Tank> found = new ArrayList<>();
		for (StorageView<FluidVariant> view : storage) {
			Fluid fluid = view.isResourceBlank() ? null : view.getResource().getFluid();
			found.add(new Tank(fluid, view.getAmount(), view.getCapacity()));
		}
		return found;
	}

	/**
	 * The liquid triggers over the tanks seen from the pipe's side; the parameter is a container
	 * item, and its liquid (none: any liquid) is the one looked for. Empty: no tank holds liquid.
	 * Contains: some tank holds the liquid looked for. Space: some tank is empty, or holds the
	 * liquid looked for below its capacity. Full: every tank is at its capacity. No tank: false.
	 */
	private static boolean liquid(GateStatements.Neighbour neighbour, ItemStack parameter, Fill fill) {
		List<Tank> tanks = tanks(neighbour);
		if (tanks.isEmpty()) {
			return false;
		}
		FluidVariant held = GateStatements.heldFluid(parameter);
		Fluid searched = held == null ? null : held.getFluid();
		return switch (fill) {
			case EMPTY -> tanks.stream().allMatch(tank -> tank.amount() == 0);
			case CONTAINS -> tanks.stream().anyMatch(tank -> tank.amount() != 0 && matches(tank, searched));
			case SPACE -> tanks.stream().anyMatch(tank -> tank.amount() == 0 || tank.amount() < tank.capacity() && matches(tank, searched));
			case FULL -> tanks.stream().allMatch(tank -> tank.amount() >= tank.capacity());
		};
	}

	private static boolean matches(Tank tank, @Nullable Fluid searched) {
		return searched == null || searched == tank.fluid();
	}
}
