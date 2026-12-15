package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.gate.GateLogic;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.buildcraft.gate.WireColor;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The game side of the gate statements: how each trigger is read in the world, and which triggers
 * and actions a gate offers.
 * <p>
 * A trigger is read in one of two ways, as in the original. A pipe trigger reads the gate's own
 * pipe (its redstone, its wires, what it carries). A neighbour trigger reads the blocks around the
 * pipe: it holds when it holds for any of the six neighbours that is not a pipe. A trigger with no
 * reading registered is never true.
 * <p>
 * What a gate offers comes from its own pipe ({@link GateLogic#pipeTriggers},
 * {@link GateLogic#offeredActions}, and the {@link PipeProvider}s of the pipes with statements of
 * their own) and then from the {@link NeighbourProvider}s, which other parts of the mod register
 * for the blocks they know (inventories, tanks, machines, engines).
 */
public final class GateStatements {
	/** Reads a pipe trigger on the gate's own pipe; {@code parameter} is empty when the slot has none. */
	@FunctionalInterface
	public interface PipeReading {
		boolean active(GenericPipeBlockEntity pipe, ItemStack parameter);
	}

	/** Reads a neighbour trigger on one block beside the pipe (never a pipe). */
	@FunctionalInterface
	public interface NeighbourReading {
		boolean active(Neighbour neighbour, ItemStack parameter);
	}

	/**
	 * A block beside a gated pipe: its position, state and block entity (null when it has none), and
	 * {@code face}, its own face that touches the pipe.
	 */
	public record Neighbour(Level level, BlockPos pos, Direction face, BlockState state, @Nullable BlockEntity entity) {
	}

	/** Tells the gate screen what a neighbouring block offers; both lists are empty by default. */
	public interface NeighbourProvider {
		default List<Statements.Trigger> triggers(Neighbour neighbour) {
			return List.of();
		}

		default List<Statements.Action> actions(Neighbour neighbour) {
			return List.of();
		}
	}

	/**
	 * Tells what a gate offers because of the pipe it is on, beyond what every pipe has; both lists
	 * are empty by default. It is asked on the server and on the client. The trigger is read through
	 * {@link #registerPipeTrigger}; the pipe gets the action in {@link GenericPipeBlockEntity#gateActions}.
	 */
	public interface PipeProvider {
		default List<Statements.Trigger> triggers(GenericPipeBlockEntity pipe) {
			return List.of();
		}

		default List<Statements.Action> actions(GenericPipeBlockEntity pipe) {
			return List.of();
		}
	}

	private static final Map<Statements.Trigger, PipeReading> PIPE_READINGS = new ConcurrentHashMap<>();
	private static final Map<Statements.Trigger, NeighbourReading> NEIGHBOUR_READINGS = new ConcurrentHashMap<>();
	private static final List<NeighbourProvider> PROVIDERS = new CopyOnWriteArrayList<>();
	private static final List<PipeProvider> PIPE_PROVIDERS = new CopyOnWriteArrayList<>();

	static {
		registerPipeTrigger(Statements.REDSTONE_ACTIVE, (pipe, parameter) -> redstone(pipe));
		registerPipeTrigger(Statements.REDSTONE_INACTIVE, (pipe, parameter) -> !redstone(pipe));
		for (WireColor color : WireColor.values()) {
			registerPipeTrigger(Statements.signalActive(color), (pipe, parameter) -> pipe.gate().signal().strength(color) > 0);
			registerPipeTrigger(Statements.signalInactive(color), (pipe, parameter) -> pipe.gate().signal().strength(color) == 0);
		}
		registerPipeTrigger(Statements.PIPE_EMPTY, (pipe, parameter) -> pipeEmpty(pipe));
		registerPipeTrigger(Statements.PIPE_ITEMS, GateStatements::pipeItems);
		registerPipeTrigger(Statements.PIPE_LIQUIDS, GateStatements::pipeLiquids);
		registerPipeTrigger(Statements.PIPE_ENERGY, (pipe, parameter) -> pipe instanceof PowerPipeBlockEntity power && carriesPower(power));
	}

	private GateStatements() {
	}

	/** Reads {@code trigger} on the gate's own pipe; a second reading for the same trigger is an error. */
	public static synchronized void registerPipeTrigger(Statements.Trigger trigger, PipeReading reading) {
		register(trigger);
		PIPE_READINGS.put(trigger, reading);
	}

	/** Reads {@code trigger} on the blocks beside the pipe; a second reading for the same trigger is an error. */
	public static synchronized void registerNeighbourTrigger(Statements.Trigger trigger, NeighbourReading reading) {
		register(trigger);
		NEIGHBOUR_READINGS.put(trigger, reading);
	}

	private static void register(Statements.Trigger trigger) {
		if (PIPE_READINGS.containsKey(trigger) || NEIGHBOUR_READINGS.containsKey(trigger)) {
			throw new IllegalArgumentException("trigger already has a reading: " + trigger.id());
		}
	}

	/** Adds a provider of neighbour triggers and actions; the same provider twice is kept once. */
	public static void registerNeighbourProvider(NeighbourProvider provider) {
		if (!PROVIDERS.contains(provider)) {
			PROVIDERS.add(provider);
		}
	}

	/** Adds a provider of triggers and actions of the gate's own pipe; the same provider twice is kept once. */
	public static synchronized void registerPipeProvider(PipeProvider provider) {
		if (!PIPE_PROVIDERS.contains(provider)) {
			PIPE_PROVIDERS.add(provider);
		}
	}

	/** Whether {@code trigger} is a pipe trigger (reads the gate's own pipe). */
	public static boolean isPipeTrigger(Statements.Trigger trigger) {
		return PIPE_READINGS.containsKey(trigger);
	}

	/**
	 * Whether {@code trigger}, with {@code parameter}, holds for the gate on {@code pipe}: a pipe
	 * trigger reads the pipe; a neighbour trigger holds when it holds for any loaded neighbour that
	 * is not a pipe; a trigger without a reading is false.
	 */
	public static boolean active(GenericPipeBlockEntity pipe, Statements.Trigger trigger, ItemStack parameter) {
		PipeReading own = PIPE_READINGS.get(trigger);
		if (own != null) {
			return own.active(pipe, parameter);
		}
		NeighbourReading reading = NEIGHBOUR_READINGS.get(trigger);
		Level level = pipe.getLevel();
		if (reading == null || level == null) {
			return false;
		}
		for (Neighbour neighbour : neighbours(level, pipe.getBlockPos())) {
			if (reading.active(neighbour, parameter)) {
				return true;
			}
		}
		return false;
	}

	/** The triggers the gate's own pipe offers: {@link GateLogic#pipeTriggers}, then those of its providers, each once. */
	public static List<Statements.Trigger> pipeTriggers(GenericPipeBlockEntity pipe) {
		PipeGate gate = pipe.gate();
		List<Statements.Trigger> offered = new ArrayList<>(GateLogic.pipeTriggers(gate.kind(), gate.wires(), pipe.kind().transport()));
		if (gate.hasGate()) {
			for (PipeProvider provider : PIPE_PROVIDERS) {
				addNew(offered, provider.triggers(pipe));
			}
		}
		return List.copyOf(offered);
	}

	/** The actions the gate's own pipe offers: its wire actions, the redstone output, then those of its providers, each once. */
	public static List<Statements.Action> pipeActions(GenericPipeBlockEntity pipe) {
		PipeGate gate = pipe.gate();
		List<Statements.Action> offered = new ArrayList<>(GateLogic.offeredActions(gate.kind(), gate.wires(), false));
		if (gate.hasGate()) {
			for (PipeProvider provider : PIPE_PROVIDERS) {
				addNew(offered, provider.actions(pipe));
			}
		}
		return List.copyOf(offered);
	}

	/** The triggers the providers find on the six neighbours of {@code pos} that are not pipes, each once, side by side in direction order. */
	public static List<Statements.Trigger> neighbourTriggers(Level level, BlockPos pos) {
		List<Statements.Trigger> found = new ArrayList<>();
		for (Neighbour neighbour : neighbours(level, pos)) {
			for (NeighbourProvider provider : PROVIDERS) {
				addNew(found, provider.triggers(neighbour));
			}
		}
		return List.copyOf(found);
	}

	/** The actions the providers find on the six neighbours of {@code pos} that are not pipes, each once. */
	public static List<Statements.Action> neighbourActions(Level level, BlockPos pos) {
		List<Statements.Action> found = new ArrayList<>();
		for (Neighbour neighbour : neighbours(level, pos)) {
			for (NeighbourProvider provider : PROVIDERS) {
				addNew(found, provider.actions(neighbour));
			}
		}
		return List.copyOf(found);
	}

	/**
	 * What the gate screen lists for the pipe at {@code pos}: its own triggers, then the neighbours',
	 * each once; empty when there is no pipe with a gate there.
	 */
	public static List<Statements.Trigger> offeredTriggers(Level level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof GenericPipeBlockEntity pipe) || !pipe.gate().hasGate()) {
			return List.of();
		}
		List<Statements.Trigger> offered = new ArrayList<>(pipeTriggers(pipe));
		addNew(offered, neighbourTriggers(level, pos));
		return List.copyOf(offered);
	}

	/**
	 * What the gate screen lists as actions for the pipe at {@code pos}: its own, then the
	 * neighbours', each once; empty when there is no pipe with a gate there.
	 */
	public static List<Statements.Action> offeredActions(Level level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof GenericPipeBlockEntity pipe) || !pipe.gate().hasGate()) {
			return List.of();
		}
		List<Statements.Action> offered = new ArrayList<>(pipeActions(pipe));
		addNew(offered, neighbourActions(level, pos));
		return List.copyOf(offered);
	}

	private static <T> void addNew(List<T> into, List<T> more) {
		for (T statement : more) {
			if (!into.contains(statement)) {
				into.add(statement);
			}
		}
	}

	/** The loaded blocks beside {@code pos} that are not pipes, in direction order. */
	private static List<Neighbour> neighbours(Level level, BlockPos pos) {
		List<Neighbour> found = new ArrayList<>(Direction.values().length);
		for (Direction side : Direction.values()) {
			BlockPos at = pos.relative(side);
			if (!level.isLoaded(at)) {
				continue;
			}
			BlockEntity entity = level.getBlockEntity(at);
			if (entity instanceof GenericPipeBlockEntity) {
				continue;
			}
			found.add(new Neighbour(level, at, side.getOpposite(), level.getBlockState(at), entity));
		}
		return found;
	}

	/** Redstone power reaches the pipe from any side. */
	private static boolean redstone(GenericPipeBlockEntity pipe) {
		Level level = pipe.getLevel();
		return level != null && level.hasNeighborSignal(pipe.getBlockPos());
	}

	/** The pipe carries nothing: no travelling item, no liquid seen in a face section, no power shown on a face. */
	private static boolean pipeEmpty(GenericPipeBlockEntity pipe) {
		if (pipe instanceof ItemPipeBlockEntity items) {
			return items.items().isEmpty();
		}
		if (pipe instanceof FluidPipeBlockEntity fluids) {
			for (Direction face : Direction.values()) {
				if (fluids.contents().level(face) > 0) {
					return false;
				}
			}
			return true;
		}
		if (pipe instanceof PowerPipeBlockEntity power) {
			return !carriesPower(power);
		}
		return false;
	}

	/** Items travel in the pipe; with a parameter, one of them is of the parameter's item. */
	private static boolean pipeItems(GenericPipeBlockEntity pipe, ItemStack parameter) {
		if (!(pipe instanceof ItemPipeBlockEntity items)) {
			return false;
		}
		if (parameter.isEmpty()) {
			return !items.items().isEmpty();
		}
		return items.items().stream().anyMatch(item -> ItemStack.isSameItem(item.stack(), parameter));
	}

	/**
	 * Liquid is seen in a face section of the pipe; with a parameter that holds a liquid, it is that
	 * liquid (a parameter that holds none matches any).
	 */
	private static boolean pipeLiquids(GenericPipeBlockEntity pipe, ItemStack parameter) {
		if (!(pipe instanceof FluidPipeBlockEntity fluids)) {
			return false;
		}
		FluidVariant searched = heldFluid(parameter);
		for (Direction face : Direction.values()) {
			if (fluids.contents().level(face) <= 0) {
				continue;
			}
			FluidVariant there = fluids.contents().fluid(face);
			if (searched == null || there != null && there.isOf(searched.getFluid())) {
				return true;
			}
		}
		return false;
	}

	/** Power is shown on some face of the pipe. */
	private static boolean carriesPower(PowerPipeBlockEntity power) {
		for (Direction face : Direction.values()) {
			if (power.displayPower(face) != 0) {
				return true;
			}
		}
		return false;
	}

	/** The liquid a container item holds, or null (empty stack, no container, or an empty one). */
	static @Nullable FluidVariant heldFluid(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		return storage == null ? null : StorageUtil.findStoredResource(storage);
	}
}
