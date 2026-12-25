package com.goodoldtimes.redpower.logic;

import static com.goodoldtimes.redpower.logic.FaceFrame.ALL;
import static com.goodoldtimes.redpower.logic.FaceFrame.BACK;
import static com.goodoldtimes.redpower.logic.FaceFrame.FRONT;

import com.goodoldtimes.redpower.wiring.SignalNode;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.redpower.wiring.WireKind;
import java.util.Arrays;
import java.util.function.IntUnaryOperator;
import org.jspecify.annotations.Nullable;

/**
 * A logic gate of RedPower 2 with no Minecraft class: it keeps the {@link GateState}, reads the inputs through a
 * {@link GatePort}, applies the {@link GateState.Rule} of its kind and runs the one pending tick. Every side here is a
 * local one of {@link FaceFrame}. {@code tools/oracle/run.sh redpower-gates} runs it beside the original.
 *
 * <p><b>One tick</b>, in the order of the original (its classes, by line):
 * <ol>
 * <li>{@code TileExtended:95-108}: a pending time more than 1200 ahead is brought to 1200 ahead and nothing else runs;
 *     one that is due is forgotten first, and only then the kind acts, so that it may ask for the next.
 *     {@code scheduleTick} (58-64) keeps the earlier of two requests; {@code isTickRunnable} (66-68) is true while the
 *     time has come and the tick has not run yet, {@code isTickScheduled} (70-72) while any is pending.
 * <li>{@code TileLogicSimple:612-651}, {@code TileLogicPointer:246-254}, {@code TileLogicStorage:99-102},
 *     {@code TileLogicArray:117-123}, {@code TileLogicAdv:127-130}: the kind changes its state, tells the 63 positions
 *     around, and reads its inputs again ({@link GateState.Rule#onTick}, {@link GateState.Rule#afterTick}).
 * <li>{@code TileLogicSimple:766-771} and {@code TileLogicPointer:288-300}, pending or not: the light sensor with no
 *     tick pending asks for one, and the clocks count ({@link GateState.Rule#eachTick}).
 * </ol>
 *
 * <p>A change that comes while the tick is due ({@code TileLogicSimple:567-610}) is a matter of each rule: most wait for
 * the tick, the pulse former, the synchroniser, the timer and the state cell do not, and the latch in modes 0 and 1
 * keeps the inputs and does nothing else.
 */
public final class GateMachine {
	/** Ticks from a change to its answer. */
	private static final int DELAY = 2;
	/** Ticks between two looks of the light sensor. */
	private static final int LIGHT_WAIT = 8;

	private final GateKind kind;
	private final GatePort port;
	private final GateState.Rule rule;
	private GateState state;
	/** The state at the last {@link GatePort#stateChanged}. */
	private GateState saved;

	/** A gate just placed. It reads nothing until it is told to. */
	public GateMachine(GateKind kind, GatePort port) {
		this.kind = kind;
		this.port = port;
		rule = switch (kind) {
			case NOR, OR, NAND, AND, XNOR, XOR, NOT, BUFFER, MULTIPLEXER, TRANSPARENT_LATCH -> new TableRule();
			case LIGHT_SENSOR -> new SensorRule();
			case RS_LATCH -> new LatchRule();
			case PULSE_FORMER -> EdgeRules.PULSE_FORMER;
			case TOGGLE_LATCH -> EdgeRules.TOGGLE_LATCH;
			case REPEATER -> EdgeRules.REPEATER;
			case SYNCHRONIZER -> EdgeRules.SYNCHRONISER;
			case RANDOMIZER -> EdgeRules.RANDOMISER;
			case TIMER -> ClockRules.TIMER;
			case SEQUENCER -> ClockRules.SEQUENCER;
			case STATE_CELL -> ClockRules.STATE_CELL;
			case COUNTER -> new CounterRule();
			case NULL_CELL, INVERT_CELL, NON_INVERT_CELL -> new ArrayRule(kind);
			case BUS_TRANSCEIVER -> new BusRule(channel -> port.input(FRONT | BACK, channel));
		};
		state = rule.placed();
		saved = state;
	}

	/** Everything to save. */
	public GateState state() {
		return state;
	}

	/**
	 * Goes on from a saved state, or from one with other settings. A configuration out of range is brought into it, and
	 * the strengths and channel sets take the length the kind has.
	 *
	 * <p>It tells nobody, neither {@link GatePort#stateChanged} nor {@link GatePort#outputsChanged}: a caller that changes
	 * a setting, as the screens do, saves and syncs the gate itself.
	 */
	public void state(GateState loaded) {
		GateState placed = rule.placed();
		state = loaded.withConfig(clamped(loaded.config()))
				.withStrengths(Arrays.copyOf(loaded.strengths(), placed.strengths().length))
				.withBus(Arrays.copyOf(loaded.bus(), placed.bus().length));
		saved = state;
		if (rule instanceof BusRule bus) {
			bus.loaded();
		}
	}

	/** The sides lit now; of an array cell, those of its networks with any strength. */
	public int outputs() {
		return state.outputs();
	}

	/** The {@link WireClass} number of one side; -1 for one that joins nothing, as those the configuration turns off. */
	public int sideClass(int local) {
		if (kind.family() == GateKind.Family.BUS && (local & (FRONT | BACK)) != 0) {
			return WireClass.CABLE;
		}
		return (joins() & local) == 0 ? -1 : WireClass.REDSTONE;
	}

	private int joins() {
		if (kind.family() == GateKind.Family.TABLE) {
			return GateTable.joins(kind, state.config());
		}
		return kind == GateKind.PULSE_FORMER || kind == GateKind.REPEATER ? BACK | FRONT : ALL;
	}

	/**
	 * Something around may have changed. Reads the inputs again; the rule of the kind acts on them or asks for a tick.
	 * The latch in modes 0 and 1 and the pulse former change their lit sides here, and tell it before this returns.
	 * Cheap and harmless when nothing changed.
	 */
	public void inputChanged() {
		follow(rule.onInput(state, read(), port.now()));
		save();
	}

	/** Once per server tick. */
	public void tick() {
		long now = port.now();
		long pending = GateSchedule.capped(state.tickAt(), now);
		if (pending != state.tickAt()) {
			state = state.withTickAt(pending);
		}
		if (state.isDue(now)) {
			follow(rule.onTick(state, read(), now, port::random));
			follow(rule.afterTick(state, read(), now));
		}
		follow(rule.eachTick(state, now, port.dayTime()));
		save();
	}

	/**
	 * A player clicked the plate: swaps the toggle latch, chooses the next delay of the repeater.
	 *
	 * @param sneaking makes no difference to these two
	 * @return false when a click is nothing to the gate itself
	 */
	public boolean click(boolean sneaking) {
		GateState next = rule.onClick(state);
		if (next == null) {
			return false;
		}
		tell(next);
		return true;
	}

	/** How many configurations the screwdriver cycles through; 0 for none. */
	public int configs() {
		return kind.configs();
	}

	/** Chooses a configuration, one out of range brought into it; nothing on a kind that has none. */
	public void config(int value) {
		if (configs() > 0) {
			tell(rule.onConfig(state, clamped(value)));
		}
	}

	/** What it is to the signal engine when it carries signal, as {@link SignalNode.Wire#kind}; null for a plain gate. */
	public @Nullable WireKind wireKind() {
		return switch (kind.family()) {
			case ARRAY -> WireKind.ARRAY;
			case BUS -> WireKind.BUS;
			default -> null;
		};
	}

	/** The local sides of each network, as {@link SignalNode.Wire#nets} with sides for places; none for a plain gate. */
	public int[] nets() {
		return switch (kind.family()) {
			case ARRAY -> ArrayRule.nets();
			case BUS -> BusRule.nets();
			default -> new int[0];
		};
	}

	/** 0-255, or -1 for a channel the network does not carry. */
	public int strength(int net, int channel) {
		int slot = slot(net, channel);
		return slot < 0 ? -1 : state.strengths()[slot];
	}

	/** Written by the signal engine alone, which then calls {@link #inputChanged}: only there is it told and saved. */
	public void strength(int net, int channel, int value) {
		int slot = slot(net, channel);
		int[] strengths = state.strengths();
		if (slot >= 0 && strengths[slot] != value) {
			strengths[slot] = value;
			state = rule.relit(state.withStrengths(strengths));
			if (rule instanceof BusRule bus) {
				bus.cableChanged();
			}
		}
	}

	private int slot(int net, int channel) {
		return switch (kind.family()) {
			case ARRAY -> channel == 0 ? net : -1;
			case BUS -> BusRule.slot(net, channel);
			default -> -1;
		};
	}

	/**
	 * The local sides on which it is a source of a channel now, as {@link SignalNode#powering} with sides for places: the
	 * lit sides of a plain gate, the network an array cell feeds, the cables the transceiver feeds.
	 */
	public int powering(int channel) {
		return switch (kind.family()) {
			case ARRAY -> channel == 0 ? ArrayRule.powering(state) : 0;
			case BUS -> BusRule.powering(state, channel);
			default -> channel == 0 ? state.outputs() : 0;
		};
	}

	private int clamped(int config) {
		int count = kind == GateKind.REPEATER ? EdgeRules.REPEATER_DELAYS.length : Math.max(1, configs());
		return Math.clamp(config, 0, count - 1);
	}

	/** The sides of the rule that are lit now. An array cell reads its own network, not what is around. */
	private int read() {
		int sides = rule.inputSides();
		if (kind.family() == GateKind.Family.ARRAY) {
			return strength(ArrayRule.READ, 0) > 0 ? sides : 0;
		}
		return sides == 0 ? 0 : port.input(sides, 0);
	}

	/** The sides that were lit at the last reading. The pulse former keeps only that its input has not gone dark since. */
	public int litInputs() {
		if (kind == GateKind.PULSE_FORMER) {
			return state.flags() == 0 ? 0 : BACK;
		}
		return kind.family() == GateKind.Family.ARRAY ? 0 : state.inputs() & rule.inputSides();
	}

	/** Takes the next state: tells what the gate gives when that changed, and then what it reads may be new. */
	private void follow(GateState next) {
		GateState before = state;
		state = next;
		if (givesOther(before, next)) {
			port.outputsChanged();
			inputChanged();
		} else if (before.flags() != next.flags()) {
			inputChanged();
		}
	}

	/** Takes a state that a player chose: always told. */
	private void tell(GateState next) {
		state = next;
		port.outputsChanged();
		inputChanged();
		save();
	}

	/**
	 * Whether what the gate gives changed, by the state its rule left. The counter tells when its number changes, so
	 * that sides the screen changed in silence are told then, and not at a rise that moves nothing.
	 */
	private boolean givesOther(GateState before, GateState next) {
		return switch (kind.family()) {
			case COUNTER -> before.count() != next.count();
			case ARRAY -> ArrayRule.powering(before) != ArrayRule.powering(next);
			case BUS -> !BusRule.feedSame(before, next);
			default -> before.outputs() != next.outputs();
		};
	}

	/** Nested calls and what the signal engine wrote are told once. */
	private void save() {
		if (!state.equals(saved)) {
			saved = state;
			port.stateChanged();
		}
	}

	/** Hosts {@link GateTable}: 2 ticks from a change to its answer. {@code inputs} are the sides the plate shows. */
	private class TableRule implements GateState.Rule {
		@Override
		public GateState placed() {
			return GateState.EMPTY;
		}

		@Override
		public int inputSides() {
			return GateTable.shown(kind, state.config());
		}

		@Override
		public int lit(GateState state) {
			return state.outputs() == 0 ? 0 : GateTable.outputSides(kind, state.config());
		}

		@Override
		public GateState onInput(GateState state, int inputs, long now) {
			return state.isDue(now) ? state : afterTick(state, inputs, now);
		}

		@Override
		public GateState onTick(GateState state, int inputs, long now, IntUnaryOperator random) {
			// By the inputs of the last reading: what came while the tick was due is read after it.
			return state.withTickAt(GateSchedule.NONE).withOutputs(wanted(state));
		}

		@Override
		public GateState afterTick(GateState state, int inputs, long now) {
			GateState next = state.withInputs(inputs);
			return wanted(next) != 0 == (next.outputs() != 0) ? next : next.ask(now, DELAY);
		}

		int wanted(GateState state) {
			return GateTable.outputs(kind, state.inputs(), state.config(), state.outputs());
		}
	}

	/** Looks at the light every 8 ticks and lights at once; after a change it looks again 2 ticks later. */
	private final class SensorRule extends TableRule {
		@Override
		public GateState onTick(GateState state, int inputs, long now, IntUnaryOperator random) {
			GateState next = state.withTickAt(GateSchedule.NONE)
					.withOutputs(GateTable.outputs(kind, port.light(), state.config(), state.outputs()));
			return next.outputs() == state.outputs() ? next : next.ask(now, DELAY);
		}

		@Override
		public GateState eachTick(GateState state, long now, long dayTime) {
			return state.tickAt() == GateSchedule.NONE ? state.ask(now, LIGHT_WAIT) : state;
		}

		/** The light alone decides, not what is read. */
		@Override
		int wanted(GateState state) {
			return state.outputs();
		}
	}
}
