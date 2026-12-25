package com.goodoldtimes.redpower;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.logic.ClockRules;
import com.goodoldtimes.redpower.logic.CounterRule;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.logic.GateKind;
import com.goodoldtimes.redpower.logic.GateMachine;
import com.goodoldtimes.redpower.logic.GatePort;
import com.goodoldtimes.redpower.logic.GateSettings;
import com.goodoldtimes.redpower.logic.GateState;
import com.goodoldtimes.redpower.micro.MicroGeometry.Box;
import com.goodoldtimes.redpower.wiring.SignalEngine;
import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.SignalWorld;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.redstone.Redstone;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A logic gate in the world: it hosts the {@link GateMachine} of its kind on a face of the block, which decides
 * everything the gate does, and lends it the level. The kind never changes; {@link #of} makes one.
 *
 * <p>Spec: {@code RedPowerLogic-2.0pr5b2/eloraam/logic/TileLogic*.java}. The click sound of the original is off in the
 * pack ({@code redpower.cfg:145}), so there is none.
 */
public class GateCore extends FacePartCore {
	/** The key of the kind, which {@link GateBlockEntity} reads before there is a core. */
	static final String KIND = "kind";
	private static final String INPUTS = "inputs";
	private static final String OUTPUTS = "outputs";
	private static final String FLAGS = "flags";
	private static final String CONFIG = "config";
	private static final String TICK_AT = "tick_at";
	private static final String START = "start";
	private static final String GAME_START = "game_start";
	private static final String INTERVAL = "interval";
	private static final String COUNT = "count";
	private static final String MAX = "max";
	private static final String UP = "up";
	private static final String DOWN = "down";
	private static final String STRENGTHS = "strengths";
	private static final String BUS = "bus";

	/** {@link #joinedSides} while no configuration is being chosen. */
	private static final int SETTLED = -1;

	private final GateKind kind;
	final GateMachine machine;
	/** What a gate of this kind has when just placed, for what a save lacks. */
	private final GateState placed;
	/** {@link View#start} as last sent or saved: the client, which has no gate clock, has only this. */
	private long gameStart;
	/** What the players were last sent; null when that is not known. */
	private @Nullable View sent;
	/** While a configuration is chosen, the places its neighbours were told it joins; {@link #SETTLED} otherwise. */
	private int joinedSides = SETTLED;

	/**
	 * What the client draws.
	 *
	 * @param inputs the local sides the gate reads that are lit
	 * @param outputs the local sides it lights
	 * @param flags of {@link GateState}
	 * @param start when the count of the timer or the state cell began, in the time of the game; 0 for another kind
	 * @param running whether the pointer moves
	 * @param strengths as {@link GateState#strengths}; empty for a kind with no network
	 * @param bus as {@link GateState#bus}; empty for all but the transceiver
	 */
	public record View(GateKind kind, int face, int rotation, int inputs, int outputs, int flags, int config, int count,
			int max, long start, int interval, boolean running, List<Integer> strengths, List<Integer> bus) {
	}

	/** A gate to be placed or loaded. */
	public static GateCore of(GateKind kind, int face, int rotation) {
		return switch (kind.family()) {
			case ARRAY, BUS -> new Networked(kind, face, rotation);
			default -> new GateCore(kind, face, rotation);
		};
	}

	private GateCore(GateKind kind, int face, int rotation) {
		super(face, rotation);
		this.kind = kind;
		this.machine = new GateMachine(kind, new Port());
		this.placed = machine.state();
	}

	public final GateKind gateKind() {
		return kind;
	}

	/** Everything the gate keeps. */
	public final GateState state() {
		return machine.state();
	}

	/** What the machine asks of the world. */
	private final class Port implements GatePort {
		@Override
		public int input(int locals, int channel) {
			return GateCore.this.input(locals, channel);
		}

		@Override
		public void outputsChanged() {
			if (joinedSides != SETTLED && joinedSides != offered()) {
				joinedSides = offered();
				sidesChanged();
			} else {
				GateCore.this.outputsChanged();
			}
		}

		@Override
		public void stateChanged() {
			GateCore.this.stateChanged();
		}

		@Override
		public long now() {
			return RedPowerClock.now(level());
		}

		@Override
		public long dayTime() {
			return RedPowerClock.dayTime(level());
		}

		@Override
		public int random(int bound) {
			return level().getRandom().nextInt(bound);
		}

		/**
		 * The light in the block of the gate itself, the night, the rain and the storm taken off the sky's
		 * ({@code TileLogicSimple.java:443-455}, {@code World.java:557-603}); 0 under a cover that is not of glass.
		 *
		 * <p>The sky of the game darkens in a straight line and that of 1.2.5 in a curve ({@code World.java:1039-1056}):
		 * while the night falls or ends each step comes up to 20 ticks sooner or later than it did, never more than one
		 * level apart. By day, in the dead of night, in full rain and in a full storm the two are the same.
		 */
		@Override
		public int light() {
			MicroPart cover = host().coverAt(face() ^ 1);
			if (cover != null && (cover.knownMaterial() == null || !cover.knownMaterial().transparent())) {
				return 0;
			}
			return FlaxBlock.lightAbove(level(), host().getBlockPos().below());
		}
	}

	/** The machine runs on the server alone. */
	private ServerLevel level() {
		return (ServerLevel) host().getLevel();
	}

	/** Always saved; sent only when it is drawn otherwise, since a pending tick alone changes the state too. */
	private void stateChanged() {
		View view = view();
		gameStart = view.start();
		if (view.equals(sent)) {
			host().setChanged();
		} else {
			sent = view;
			host().coreChanged();
		}
	}

	// ---- what a part supplies ----

	@Override
	protected SignalWorld world() {
		return WireWorld.of(host().getLevel());
	}

	@Override
	protected int outputs() {
		return machine.outputs();
	}

	@Override
	protected int sideClass(int local) {
		return machine.sideClass(local);
	}

	@Override
	protected int partLight() {
		return kind == GateKind.LIGHT_SENSOR ? 0 : super.partLight();
	}

	@Override
	protected ItemStack item() {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(kind.id())).map(ItemStack::new).orElse(ItemStack.EMPTY);
	}

	@Override
	protected View view() {
		GateState state = machine.state();
		return new View(kind, face(), rotation(), state.inputs(), state.outputs(), state.flags(), state.config(), state.count(),
				state.max(), gameStart(), state.interval(), isRunning(state), list(state.strengths()), list(state.bus()));
	}

	private static List<Integer> list(int[] values) {
		return Arrays.stream(values).boxed().toList();
	}

	/** The gate clock is ahead of the time of the game, and only the server knows by how much. */
	private long gameStart() {
		if (kind != GateKind.TIMER && kind != GateKind.STATE_CELL) {
			return 0;
		}
		return host() != null && host().getLevel() instanceof ServerLevel level ? machine.state().start() - RedPowerClock.jumps(level) : gameStart;
	}

	/** {@code TileLogicPointer.java:302-350}. */
	private boolean isRunning(GateState state) {
		return switch (kind) {
			case TIMER -> state.flags() == 0;
			case SEQUENCER -> true;
			case STATE_CELL -> state.flags() == GateState.ACTIVE;
			default -> false;
		};
	}

	// ---- notices ----

	/** The network first: a transceiver takes the cable that was lit before it came for what it is, not for a change. */
	@Override
	public void placed() {
		SignalEngine.changed(world(), cell());
		machine.inputChanged();
	}

	@Override
	public void landed() {
		placed();
	}

	/** The block is gone already: the wires beside it work their strength out again. */
	@Override
	public void removed() {
		SignalEngine.changed(world(), cell());
	}

	@Override
	public void lifted() {
		removed();
	}

	/** The engine or the game told of a change around. */
	@Override
	public void inputChanged() {
		machine.inputChanged();
	}

	/** A slept night moves the start of a pointer in the time of the game, and no state: the players are told all the same. */
	@Override
	public void tick() {
		machine.tick();
		if (gameStart() != gameStart) {
			stateChanged();
		}
	}

	// ---- the player ----

	/** Sneaking chooses the configuration ({@code TileLogicSimple.java:21-49}). */
	@Override
	public int maxRotation(int part, boolean sneaking) {
		return sneaking ? Math.max(0, machine.configs() - 1) : super.maxRotation(part, false);
	}

	@Override
	public int rotation(int part, boolean sneaking) {
		return sneaking ? machine.state().config() : super.rotation(part, false);
	}

	@Override
	public void rotate(int part, boolean sneaking, int rotation) {
		if (!sneaking) {
			super.rotate(part, false, rotation);
			return;
		}
		joinedSides = offered();
		machine.config(rotation);
		joinedSides = SETTLED;
	}

	/**
	 * Swaps the toggle latch, chooses the next delay of the repeater, or opens the screen of a gate that has one; the
	 * counter's not to who sneaks ({@code TileLogicStorage.java:115}, {@code TileLogicPointer.java:279-286}).
	 */
	@Override
	public boolean use(Player player, int part) {
		if (settings().length > 0) {
			if (kind == GateKind.COUNTER && player.isSecondaryUseActive()) {
				return false;
			}
			if (player instanceof ServerPlayer onServer) {
				GatePayloads.open(onServer, host().getBlockPos());
			}
			return true;
		}
		if (kind != GateKind.TOGGLE_LATCH && kind != GateKind.REPEATER) {
			return false;
		}
		if (!player.level().isClientSide()) {
			machine.click(player.isSecondaryUseActive());
		}
		return true;
	}

	/** {@link GatePayloads.Target#settings()}. */
	final int[] settings() {
		GateState state = machine.state();
		return switch (kind.family()) {
			case CLOCK -> new int[] {clock().shown(state)};
			case COUNTER -> {
				int[] values = new int[GateSettings.COUNTER_VALUES];
				values[GateSettings.MAXIMUM] = state.max();
				values[GateSettings.UP] = state.up();
				values[GateSettings.DOWN] = state.down();
				yield values;
			}
			default -> new int[0];
		};
	}

	/** {@link GatePayloads.Target#settings(int[])}. Nobody around is told, as in the original. */
	final void settings(int[] values) {
		GateState state = machine.state();
		machine.state(switch (kind.family()) {
			case CLOCK -> clock().withShown(state, values[0]);
			case COUNTER -> new CounterRule().withSettings(state, values[GateSettings.MAXIMUM], values[GateSettings.UP], values[GateSettings.DOWN]);
			default -> state;
		});
		stateChanged();
	}

	private ClockRules clock() {
		return switch (kind) {
			case TIMER -> ClockRules.TIMER;
			case SEQUENCER -> ClockRules.SEQUENCER;
			default -> ClockRules.STATE_CELL;
		};
	}

	// ---- state ----

	@Override
	protected void saveKind(ValueOutput output) {
		GateState state = machine.state();
		output.putString(KIND, kind.id());
		output.putInt(INPUTS, state.inputs());
		output.putInt(OUTPUTS, state.outputs());
		output.putInt(FLAGS, state.flags());
		output.putInt(CONFIG, state.config());
		output.putLong(TICK_AT, state.tickAt());
		output.putLong(START, state.start());
		output.putLong(GAME_START, gameStart());
		output.putInt(INTERVAL, state.interval());
		output.putInt(COUNT, state.count());
		output.putInt(MAX, state.max());
		output.putInt(UP, state.up());
		output.putInt(DOWN, state.down());
		output.putIntArray(STRENGTHS, state.strengths());
		output.putIntArray(BUS, state.bus());
	}

	/** The kind is not read here: {@link GateBlockEntity} made this core by it. */
	@Override
	protected void loadKind(ValueInput input) {
		int[] strengths = input.getIntArray(STRENGTHS).orElse(placed.strengths());
		machine.state(new GateState(input.getIntOr(INPUTS, placed.inputs()) & FaceFrame.ALL,
				input.getIntOr(OUTPUTS, placed.outputs()) & FaceFrame.ALL, input.getIntOr(FLAGS, placed.flags()),
				input.getIntOr(CONFIG, placed.config()), input.getLongOr(TICK_AT, placed.tickAt()), input.getLongOr(START, placed.start()),
				input.getIntOr(INTERVAL, placed.interval()), input.getIntOr(COUNT, placed.count()), input.getIntOr(MAX, placed.max()),
				input.getIntOr(UP, placed.up()), input.getIntOr(DOWN, placed.down()),
				Arrays.stream(strengths).map(strength -> Math.clamp(strength, 0, SignalEngine.FULL)).toArray(),
				input.getIntArray(BUS).orElse(placed.bus())));
		gameStart = input.getLongOr(GAME_START, 0);
		sent = null;
	}

	/** An array cell or the transceiver: a gate that is also part of the network, with wires of its own. */
	private static final class Networked extends GateCore implements SignalNode.Wire {
		/** How high the wires stand from the floor, the north and the west, and from the other three, where the original has 0.15 left. */
		private static final float LOW = 12 / 16.0F;
		private static final float HIGH = 1 - 0.15F;

		private Networked(GateKind kind, int face, int rotation) {
			super(kind, face, rotation);
		}

		/** The wires of an array cell stand high ({@code TileLogicArray.java:130-160}); the transceiver is a plate as any. */
		@Override
		public Map<Integer, Box> aimBoxes() {
			return machine.wireKind() == WireKind.ARRAY ? Map.of(face(), plate(face(), face() % 2 == 0 ? LOW : HIGH)) : super.aimBoxes();
		}

		/** A lever or a powered block beside it is a source of its own network, and only this notice tells of it. */
		@Override
		public void neighbourChanged() {
			if (stays()) {
				SignalEngine.noticed(world(), cell());
				inputChanged();
			}
		}

		/** A line as weak as dust leaves it, asked: if it is dust that asks, the two may be holding each other up. */
		@Override
		public int weakPower(Direction side, int edge) {
			int power = super.weakPower(side, edge);
			if (power > 0 && Arrays.stream(state().strengths()).anyMatch(strength -> strength > 0 && strength < Redstone.SIGNAL_MAX)) {
				WireWorld.of(host().getLevel()).noteAsked(host().getBlockPos());
			}
			return power;
		}

		@Override
		public WireKind kind() {
			return machine.wireKind();
		}

		@Override
		public int[] nets() {
			return Arrays.stream(machine.nets()).map(this::places).toArray();
		}

		@Override
		public int strength(int net, int channel) {
			return machine.strength(net, channel);
		}

		/** Only keeps it: {@link WireWorld#changed} saves and sends it once the engine is done. */
		@Override
		public void strength(int net, int channel, int value) {
			machine.strength(net, channel, value);
		}

		@Override
		public int powering(int channel) {
			return places(machine.powering(channel));
		}
	}
}
