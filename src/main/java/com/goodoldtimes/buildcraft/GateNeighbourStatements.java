package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.energy.EnergyStage;
import com.goodoldtimes.buildcraft.energy.EngineFuel;
import com.goodoldtimes.buildcraft.gate.GateMachine;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.forestry.ForestryFluids;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * The gate triggers read on the blocks beside a gated pipe, and the provider that offers them, as
 * BuildCraft 3.1.5's default trigger provider did: the four inventory triggers for a block with
 * item storage on the face toward the pipe, the four liquid triggers for a block with fluid
 * storage there, the machine pair for a {@link GateMachine}, the two redstone triggers for a block
 * that is a signal source, and on, off, loop beside a machine that accepts actions. An engine
 * replaces that list with its heat triggers (and its tanks or its slot). Registered once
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
	/** The engine heat triggers, one per stage colour, offered beside an engine. */
	public static final List<Statements.Trigger> ENGINE_HEAT = List.of(Statements.ENGINE_BLUE, Statements.ENGINE_GREEN,
			Statements.ENGINE_YELLOW, Statements.ENGINE_RED);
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
			return neighbour.entity() instanceof EngineBlockEntity engine ? engineTriggers(engine) : defaultTriggers(neighbour);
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
		registerHeat(Statements.ENGINE_BLUE, EnergyStage.BLUE);
		registerHeat(Statements.ENGINE_GREEN, EnergyStage.GREEN);
		registerHeat(Statements.ENGINE_YELLOW, EnergyStage.YELLOW);
		registerHeat(Statements.ENGINE_RED, EnergyStage.RED);
		GateStatements.registerNeighbourProvider(PROVIDER);
	}

	/** The heat trigger of {@code stage}: true while the neighbouring engine's stage is that colour. */
	private static void registerHeat(Statements.Trigger trigger, EnergyStage stage) {
		GateStatements.registerNeighbourTrigger(trigger,
				(neighbour, parameter) -> neighbour.entity() instanceof EngineBlockEntity engine && engine.stage() == stage);
	}

	/**
	 * An engine replaces the default list: the four heat triggers, then the liquid four for the
	 * combustion engine or the inventory four for the steam engine; nothing more for the redstone
	 * engine.
	 */
	private static List<Statements.Trigger> engineTriggers(EngineBlockEntity engine) {
		List<Statements.Trigger> offered = new ArrayList<>(ENGINE_HEAT);
		switch (engine.kind()) {
			case COMBUSTION -> offered.addAll(LIQUID);
			case STEAM -> offered.addAll(INVENTORY);
			case REDSTONE -> {
			}
		}
		return offered;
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

	/**
	 * The tanks seen from the pipe's side: every view of the neighbour's fluid storage on that face.
	 * The combustion engine's storage only takes liquid in, so its two tanks (fuel, then coolant)
	 * are read from its rule, from any side, as the original listed them.
	 */
	static List<Tank> tanks(GateStatements.Neighbour neighbour) {
		if (neighbour.entity() instanceof EngineBlockEntity engine) {
			return engine.rule() instanceof CombustionEngineRule combustion ? engineTanks(combustion) : List.of();
		}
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

	private static List<Tank> engineTanks(CombustionEngineRule combustion) {
		EngineFuel fuel = combustion.fuel();
		Fluid fuelFluid = fuel == null ? null : switch (fuel) {
			case LAVA -> Fluids.LAVA;
			case OIL -> BuildCraftFluids.OIL;
			case FUEL -> BuildCraftFluids.FUEL;
			case BIOFUEL -> ForestryFluids.BIOFUEL;
		};
		int fuelQty = combustion.fuelQty();
		int coolantQty = combustion.coolantQty();
		return List.of(new Tank(fuelQty == 0 ? null : fuelFluid, fuelQty, CombustionEngineRule.TANK),
				new Tank(coolantQty == 0 ? null : Fluids.WATER, coolantQty, CombustionEngineRule.TANK));
	}

	private static boolean matches(Tank tank, @Nullable Fluid searched) {
		return searched == null || searched == tank.fluid();
	}
}
