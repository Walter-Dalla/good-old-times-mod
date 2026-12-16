package com.goodoldtimes.buildcraft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;

import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.gate.GateLogic;
import com.goodoldtimes.buildcraft.gate.GateMachine;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.buildcraft.gate.WireColor;
import com.goodoldtimes.buildcraft.gate.WireSignal;
import com.goodoldtimes.buildcraft.transport.PipeTransport;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The wires and the gate a pipe carries: which of the four wires it has, its gate kind, the eight
 * trigger slots (each with an optional item as parameter) and the eight action slots, the wire
 * signal ({@link WireSignal}: a strength and a broadcast flag per colour) and whether the pipe
 * emits redstone. Every {@link GenericPipeBlockEntity} owns one, the structure pipe included.
 * <p>
 * Saved under {@code wires} (a byte, one bit per colour ordinal) and {@code gate} (the kind by
 * name, the statements by their id, the parameters as item ids); a pipe saved without them loads
 * bare, and an id nobody knows loads as an empty slot. The strengths, the broadcasts and the
 * redstone flag are not saved: the gate works them out again. The client also gets, in the update
 * tag, which wires are lit and whether the gate is active.
 */
public final class PipeGate implements WireSignal.Host {
	static final String WIRES_TAG = "wires";
	static final String GATE_TAG = "gate";
	private static final String KIND_TAG = "kind";
	private static final String TRIGGERS_TAG = "triggers";
	private static final String PARAMETERS_TAG = "parameters";
	private static final String ACTIONS_TAG = "actions";
	private static final String LIT_TAG = "wires_lit";
	private static final String ACTIVE_TAG = "gate_active";

	private final GenericPipeBlockEntity pipe;
	private final WireSignal signal = new WireSignal(this);
	private final Set<WireColor> wires = EnumSet.noneOf(WireColor.class);
	private GateKind kind = GateKind.NONE;
	private final Statements.@Nullable Trigger[] triggers = new Statements.Trigger[GateKind.MAX_SLOTS];
	private final ItemStack[] parameters = new ItemStack[GateKind.MAX_SLOTS];
	private final Statements.@Nullable Action[] actions = new Statements.Action[GateKind.MAX_SLOTS];
	private boolean redstone;
	/** False until the first tick, which works the wire signal out again (it is not saved). */
	private boolean started;
	/** Game time of the last gate resolution. */
	private long lastResolution = -GateLogic.PERIOD;
	/** The pipe was given the actions of a gate it may have lost since. */
	private boolean actionsGiven;
	/** On the client: the lit wires and the active flag the server sent. */
	private byte litOnClient;
	private boolean activeOnClient;

	PipeGate(GenericPipeBlockEntity pipe) {
		this.pipe = pipe;
		Arrays.fill(parameters, ItemStack.EMPTY);
	}

	/** The wire signal of this pipe. */
	public WireSignal signal() {
		return signal;
	}

	/** Whether the pipe carries the wire of {@code color}. */
	@Override
	public boolean wired(WireColor color) {
		return wires.contains(color);
	}

	/** The wires the pipe carries. */
	public Set<WireColor> wires() {
		return Set.copyOf(wires);
	}

	/** Sets the wire of {@code color}; false when the pipe already has it. */
	public boolean addWire(WireColor color) {
		if (!wires.add(color)) {
			return false;
		}
		changed();
		return true;
	}

	/** The gate kind; {@link GateKind#NONE} for a pipe without a gate. */
	public GateKind kind() {
		return kind;
	}

	/** Whether the pipe has a gate. */
	public boolean hasGate() {
		return kind != GateKind.NONE;
	}

	/** Puts a gate of {@code kind} on a pipe without one; false when the pipe already has a gate. */
	public boolean setKind(GateKind kind) {
		if (hasGate() || kind == GateKind.NONE) {
			return false;
		}
		this.kind = kind;
		changed();
		return true;
	}

	public Statements.@Nullable Trigger trigger(int slot) {
		return triggers[slot];
	}

	public void setTrigger(int slot, Statements.@Nullable Trigger trigger) {
		triggers[slot] = trigger;
		changed();
	}

	/** The item given to the trigger of {@code slot}, empty when none. */
	public ItemStack parameter(int slot) {
		return parameters[slot];
	}

	public void setParameter(int slot, ItemStack parameter) {
		parameters[slot] = parameter.isEmpty() ? ItemStack.EMPTY : parameter.copyWithCount(1);
		changed();
	}

	public Statements.@Nullable Action action(int slot) {
		return actions[slot];
	}

	public void setAction(int slot, Statements.@Nullable Action action) {
		actions[slot] = action;
		changed();
	}

	/** Whether the pipe emits redstone (the gate's redstone action holds). */
	public boolean redstoneOutput() {
		return redstone;
	}

	/** Whether the wire of {@code color} carries a signal (on the client: as the server last sent it). */
	public boolean lit(WireColor color) {
		if (isClient()) {
			return (litOnClient & 1 << color.ordinal()) != 0;
		}
		return signal.active(color);
	}

	/** Whether the gate drives something: the redstone output or a wire (on the client: as last sent). */
	public boolean active() {
		if (isClient()) {
			return activeOnClient;
		}
		if (redstone) {
			return true;
		}
		for (WireColor color : WireColor.values()) {
			if (signal.broadcasting(color)) {
				return true;
			}
		}
		return false;
	}

	private boolean isClient() {
		Level level = pipe.getLevel();
		return level != null && level.isClientSide();
	}

	/** Neighbouring pipes with the wire of {@code color} whose wire joins this pipe's. */
	@Override
	public List<WireSignal> wiredNeighbours(WireColor color) {
		List<WireSignal> found = new ArrayList<>();
		for (Direction side : Direction.values()) {
			GenericPipeBlockEntity other = neighbour(side);
			if (other != null && wireJoins(side, other, color)) {
				found.add(other.gate().signal);
			}
		}
		return found;
	}

	@Override
	public List<WireSignal> neighbours() {
		List<WireSignal> found = new ArrayList<>();
		for (Direction side : Direction.values()) {
			GenericPipeBlockEntity other = neighbour(side);
			if (other != null) {
				found.add(other.gate().signal);
			}
		}
		return found;
	}

	@Override
	public void signalChanged(WireColor color) {
		pipe.sync();
	}

	/**
	 * Whether the wire of {@code color} goes on into {@code other}, the pipe towards {@code side}: it
	 * carries that wire, and either of the two is a structure pipe or the two pipes connect.
	 */
	private boolean wireJoins(Direction side, GenericPipeBlockEntity other, WireColor color) {
		if (!other.gate().wired(color)) {
			return false;
		}
		Level level = pipe.getLevel();
		return pipe.kind().transport() == PipeTransport.STRUCTURE || other.kind().transport() == PipeTransport.STRUCTURE
				|| level != null && GenericPipeBlock.connects(level, pipe.getBlockPos(), pipe.kind(), side);
	}

	private @Nullable GenericPipeBlockEntity neighbour(Direction side) {
		Level level = pipe.getLevel();
		if (level == null) {
			return null;
		}
		BlockPos at = pipe.getBlockPos().relative(side);
		if (!level.isLoaded(at)) {
			return null;
		}
		return level.getBlockEntity(at) instanceof GenericPipeBlockEntity other ? other : null;
	}

	/**
	 * Whether the trigger of {@code slot}, with its parameter, holds ({@link GateStatements#active});
	 * false for an empty slot.
	 */
	public boolean triggerValue(int slot) {
		Statements.Trigger trigger = triggers[slot];
		return trigger != null && GateStatements.active(pipe, trigger, parameters[slot]);
	}

	/**
	 * Sets whether the pipe emits redstone; when that changes, the blocks around hear it. The gate
	 * sets it at each resolution.
	 */
	public void setRedstoneOutput(boolean on) {
		if (redstone == on) {
			return;
		}
		redstone = on;
		Level level = pipe.getLevel();
		if (level != null && !level.isClientSide()) {
			level.updateNeighborsAt(pipe.getBlockPos(), pipe.getBlockState().getBlock());
		}
		pipe.sync();
	}

	/** Sets whether the pipe drives the wire of {@code color}; when that changes, the signal is worked out again. */
	public void setBroadcast(WireColor color, boolean on) {
		if (signal.setBroadcast(color, on)) {
			signal.update();
			pipe.sync();
		}
	}

	/** A neighbouring block changed: the wires look at their neighbours again. */
	void neighbourChanged() {
		Level level = pipe.getLevel();
		if (level != null && !level.isClientSide()) {
			signal.update();
		}
	}

	/**
	 * Server tick, after the pipe's own: on the first one the wire signal is worked out again; then
	 * the wire update a neighbour asked for, and every {@link GateLogic#PERIOD} ticks the gate.
	 */
	void tick() {
		Level level = pipe.getLevel();
		if (level == null) {
			return;
		}
		if (!started) {
			started = true;
			signal.update();
		}
		signal.tick();
		long now = level.getGameTime();
		if (now - lastResolution >= GateLogic.PERIOD) {
			lastResolution = now;
			resolve(level);
		}
	}

	/**
	 * Resolves the gate: the actions that are neither redstone nor a wire go to the neighbouring
	 * machines, the pipe itself gets every action that holds, then the redstone output and the wire
	 * broadcasts follow the result.
	 */
	private void resolve(Level level) {
		if (!hasGate()) {
			if (actionsGiven) {
				actionsGiven = false;
				pipe.gateActions(List.of());
			}
			return;
		}
		GateLogic.Result result = GateLogic.resolve(kind, triggers, actions, (slot, trigger) -> triggerValue(slot));
		for (Statements.Action action : result.actions()) {
			for (Direction side : Direction.values()) {
				BlockPos at = pipe.getBlockPos().relative(side);
				if (level.isLoaded(at) && level.getBlockEntity(at) instanceof GateMachine machine) {
					machine.gateAction(action);
				}
			}
		}
		actionsGiven = true;
		pipe.gateActions(held(result));
		setRedstoneOutput(result.redstone());
		boolean changed = false;
		for (WireColor color : WireColor.values()) {
			changed |= signal.setBroadcast(color, result.broadcasts(color));
		}
		if (changed) {
			signal.update();
			pipe.sync();
		}
	}

	/** Every action of {@code result} that holds, in registration order: redstone, the wires, the others. */
	private static List<Statements.Action> held(GateLogic.Result result) {
		List<Statements.Action> held = new ArrayList<>();
		if (result.redstone()) {
			held.add(Statements.REDSTONE);
		}
		for (WireColor color : WireColor.values()) {
			if (result.broadcasts(color)) {
				held.add(Statements.signal(color));
			}
		}
		held.addAll(result.actions());
		return List.copyOf(held);
	}

	/** The click on a pipe with a gate: on the server, opens the gate menu ({@link GateMenu}) titled with the gate's name. */
	public InteractionResult open(Player player) {
		Item gateItem = BuildCraftGates.gate(kind);
		if (gateItem == null || !(pipe.getLevel() instanceof ServerLevel)) {
			return InteractionResult.SUCCESS;
		}
		Component title = gateItem.getName(new ItemStack(gateItem));
		player.openMenu(new ExtendedMenuProvider<BlockPos>() {
			@Override
			public BlockPos getScreenOpeningData(ServerPlayer opener) {
				return pipe.getBlockPos();
			}

			@Override
			public Component getDisplayName() {
				return title;
			}

			@Override
			public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
				return GateMenu.server(containerId, inventory, pipe);
			}
		});
		return InteractionResult.SUCCESS;
	}

	/** Drops the wires and the gate where the pipe stood (the pipe is being removed). */
	void dropItems() {
		Level level = pipe.getLevel();
		if (level == null || level.isClientSide()) {
			return;
		}
		BlockPos at = pipe.getBlockPos();
		for (WireColor color : wires) {
			Containers.dropItemStack(level, at.getX(), at.getY(), at.getZ(), new ItemStack(BuildCraftGates.wire(color)));
		}
		Item gateItem = BuildCraftGates.gate(kind);
		if (gateItem != null) {
			Containers.dropItemStack(level, at.getX(), at.getY(), at.getZ(), new ItemStack(gateItem));
		}
	}

	private void changed() {
		pipe.setChanged();
		pipe.sync();
	}

	void save(ValueOutput output) {
		byte bits = 0;
		for (WireColor color : wires) {
			bits |= (byte) (1 << color.ordinal());
		}
		if (bits != 0) {
			output.putByte(WIRES_TAG, bits);
		}
		if (!hasGate()) {
			return;
		}
		ValueOutput gate = output.child(GATE_TAG);
		gate.putString(KIND_TAG, kind.name());
		ValueOutput.TypedOutputList<String> triggerIds = gate.list(TRIGGERS_TAG, Codec.STRING);
		ValueOutput.TypedOutputList<String> parameterIds = gate.list(PARAMETERS_TAG, Codec.STRING);
		ValueOutput.TypedOutputList<String> actionIds = gate.list(ACTIONS_TAG, Codec.STRING);
		for (int slot = 0; slot < GateKind.MAX_SLOTS; slot++) {
			Statements.Trigger trigger = triggers[slot];
			Statements.Action action = actions[slot];
			triggerIds.add(trigger == null ? "" : trigger.id());
			parameterIds.add(parameters[slot].isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(parameters[slot].getItem()).toString());
			actionIds.add(action == null ? "" : action.id());
		}
	}

	/** The update tag's extra: which wires are lit and whether the gate is active. */
	void saveForClient(ValueOutput output) {
		byte lit = 0;
		for (WireColor color : WireColor.values()) {
			if (lit(color)) {
				lit |= (byte) (1 << color.ordinal());
			}
		}
		output.putByte(LIT_TAG, lit);
		output.putBoolean(ACTIVE_TAG, active());
	}

	void load(ValueInput input) {
		byte bits = input.getByteOr(WIRES_TAG, (byte) 0);
		wires.clear();
		for (WireColor color : WireColor.values()) {
			if ((bits & 1 << color.ordinal()) != 0) {
				wires.add(color);
			}
		}
		kind = GateKind.NONE;
		Arrays.fill(triggers, null);
		Arrays.fill(parameters, ItemStack.EMPTY);
		Arrays.fill(actions, null);
		input.child(GATE_TAG).ifPresent(gate -> {
			kind = kindNamed(gate.getStringOr(KIND_TAG, ""));
			List<String> triggerIds = gate.listOrEmpty(TRIGGERS_TAG, Codec.STRING).stream().toList();
			List<String> parameterIds = gate.listOrEmpty(PARAMETERS_TAG, Codec.STRING).stream().toList();
			List<String> actionIds = gate.listOrEmpty(ACTIONS_TAG, Codec.STRING).stream().toList();
			for (int slot = 0; slot < GateKind.MAX_SLOTS; slot++) {
				triggers[slot] = slot < triggerIds.size() ? Statements.TRIGGERS.get(triggerIds.get(slot)) : null;
				parameters[slot] = slot < parameterIds.size() ? itemNamed(parameterIds.get(slot)) : ItemStack.EMPTY;
				actions[slot] = slot < actionIds.size() ? Statements.ACTIONS.get(actionIds.get(slot)) : null;
			}
		});
		litOnClient = input.getByteOr(LIT_TAG, (byte) 0);
		activeOnClient = input.getBooleanOr(ACTIVE_TAG, false);
	}

	private static GateKind kindNamed(String name) {
		for (GateKind candidate : GateKind.values()) {
			if (candidate.name().equals(name)) {
				return candidate;
			}
		}
		return GateKind.NONE;
	}

	private static ItemStack itemNamed(String id) {
		Identifier key = id.isEmpty() ? null : Identifier.tryParse(id);
		if (key == null) {
			return ItemStack.EMPTY;
		}
		Item item = BuiltInRegistries.ITEM.getOptional(key).orElse(null);
		return item == null ? ItemStack.EMPTY : new ItemStack(item);
	}
}
