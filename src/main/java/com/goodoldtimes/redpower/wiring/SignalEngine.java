package com.goodoldtimes.redpower.wiring;

import com.goodoldtimes.redpower.wiring.SignalWorld.Cell;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The signal of the RedPower 2 wires: 255 at a source, 1 less per wire crossed, all in the tick of the change. No
 * network is kept: only the strength of every wire. No Minecraft class; {@code tools/oracle/run.sh redpower-wire} runs
 * it beside the original.
 *
 * <p>The unit of the flood is a network of a cell on one lane ({@link WireKind#lanes}). Dust counts by its level, so
 * the wire beside dust 15 holds 14; any other source of the game is worth 255. {@link SignalWorld#outside} is asked for
 * channel 0 and for the places no node of ours joins: an edge only when there is no node at all in that direction, a
 * centre also when there is one, because red alloy reads the block it lies on without being joined to it.
 *
 * <p>Pieces may close a corner from one end only; then one wire reads the other and is not read by it. A cable tells
 * nobody but the wires it reads, so a wire that reads a cable that way keeps its old strength until something else tells
 * it. The original does the same.
 *
 * <p>Two calls of one level should bring equal {@link SignalWorld}s: that is how a cell already waiting is known.
 */
public final class SignalEngine {
	/** The strength at a source. */
	public static final int FULL = 255;
	/** The strongest dust; anything above it that comes from the game is a source. */
	private static final int DUST = 15;

	/** Channel 0 as a mask. */
	private static final int REDSTONE = 1;

	private enum Look {
		/** {@link #changed} */
		CHANGED,
		/** {@link #noticed} */
		NOTICED,
		/** {@link #parted} */
		PARTED,
		/** {@link #settle} */
		SETTLE
	}

	private record Call(SignalWorld world, Cell cell, Look look) {
	}

	private static final class Run {
		final LinkedHashSet<Call> waiting = new LinkedHashSet<>();
		final LinkedHashSet<Runnable> settled = new LinkedHashSet<>();
		boolean busy;
		boolean searching;
		long floods;
		long settles;
	}

	private static final ThreadLocal<Run> RUN = ThreadLocal.withInitial(Run::new);

	private SignalEngine() {
	}

	/**
	 * Something at {@code cell} changed (a source, a connection, a node placed or removed). The one guard, first: when
	 * the cell holds a wire, or held one, and that cell and every wire cell beside it already hold what their sources and
	 * joined neighbours give (own sources, else the strongest neighbour minus 1), it returns without a flood: a wire told
	 * again by the game costs one local check, as in the original, and only the gates beside it are told. Otherwise it recomputes every network that touches the
	 * cell and does not agree, before it returns; then {@link SignalWorld#changed} per changed wire cell and
	 * {@link SignalNode#inputChanged}. Re-entrant: a call made from inside {@code inputChanged} or {@code changed} is
	 * queued and run before the outermost call returns, never recursively.
	 */
	public static void changed(SignalWorld world, Cell cell) {
		call(new Call(world, cell, Look.CHANGED));
	}

	/**
	 * The game told the wire at {@code cell} that something near it changed. As {@link #changed}, but only that wire looks
	 * at what it holds: the wires and gates beside it hear of it when its strength changes, or at a notice of their own.
	 * So the neighbour that a fallen face fed stays as it was while another face keeps the cell lit. The original does the
	 * same. For a cell with no wire it is {@link #changed}.
	 *
	 * <p>A cable that finds its stronger feed gone goes to 0 here even when a weaker one is left, and takes that one at the
	 * next notice; unless a wire joined to it changed too, which is a notice by itself. That is also the original's.
	 */
	public static void noticed(SignalWorld world, Cell cell) {
		call(new Call(world, cell, Look.NOTICED));
	}

	/**
	 * A wire left {@code cell}, or a part of one, and those around it get one notice for it. As {@link #changed}, but a
	 * cable that {@link #noticed} would send to 0 with a weaker feed left stays as it is, for that notice to do it.
	 */
	public static void parted(SignalWorld world, Cell cell) {
		call(new Call(world, cell, Look.PARTED));
	}

	/**
	 * Tries a lit wire that dust alone feeds: with its network at 0, and nobody told, the dust near it computes its level,
	 * as in a network that loses strength. Dust with a source of its own stays, and then so does the wire and nobody hears
	 * of it; a loop that only holds itself up goes dark. It is for the loop whose source left the dust and not a wire: the
	 * dust stays at 15 through the block of the wire, nothing changes and nobody calls the engine, so the world has to
	 * notice it and ask.
	 *
	 * <p>A network with a source of its own is left alone, after a walk through it. Not to be called from inside another
	 * call.
	 *
	 * @return whether the network was tried
	 */
	public static boolean settle(SignalWorld world, Cell cell) {
		Run run = RUN.get();
		if (run.busy) {
			throw new IllegalStateException("settle called from inside the engine, at " + cell);
		}
		long before = run.settles;
		call(new Call(world, cell, Look.SETTLE));
		return run.settles != before;
	}

	private static void call(Call asked) {
		Run run = RUN.get();
		run.waiting.add(asked);
		if (run.busy) {
			return;
		}
		run.busy = true;
		try {
			while (!run.waiting.isEmpty() || !run.settled.isEmpty()) {
				if (run.waiting.isEmpty()) {
					run.settled.removeFirst().run();
					continue;
				}
				Call call = run.waiting.removeFirst();
				new Flood(call.world, run).run(call.cell, call.look);
			}
		} finally {
			run.waiting.clear();
			run.settled.clear();
			run.searching = false;
			run.busy = false;
		}
	}

	/**
	 * For a {@link SignalWorld#changed}: runs something once when no cell waits any more, before the outermost call
	 * returns; the same object asked for again before that runs once. The calls it makes to {@link #changed} are queued as
	 * any other, and may ask for it again.
	 */
	public static void whenSettled(Runnable then) {
		RUN.get().settled.add(then);
	}

	/**
	 * Strength 0-255 arriving at the node of {@code cell} through the places of {@code mask} on {@code channel}: the
	 * strongest of the wires joined there, the nodes powering there (255) and {@link SignalWorld#outside}. Only places the
	 * node offers count. 0 during a flood.
	 */
	public static int powered(SignalWorld world, Cell cell, int mask, int channel) {
		Run run = RUN.get();
		if (run.searching) {
			return 0;
		}
		Flood flood = new Flood(world, run);
		Spot here = flood.spot(cell);
		int strongest = 0;
		for (int places = mask & here.offered; places != 0; places &= places - 1) {
			int place = Integer.numberOfTrailingZeros(places);
			Meeting meeting = flood.meet(here, place);
			if (meeting.outside && channel == 0) {
				strongest = Math.max(strongest, world.outside(cell, place));
			}
			if (meeting.reads) {
				strongest = Math.max(strongest, meeting.spot.gives(meeting.place, channel));
			}
		}
		return strongest;
	}

	/** The places on which the node of a cell is joined to the node beside it, of the same face or centre. */
	public static int joined(SignalWorld world, Cell cell) {
		return joined(world, cell, false);
	}

	/** The edges on which the node of a cell is joined, around an outer corner, to a wire on another side of a block. */
	public static int joinedAround(SignalWorld world, Cell cell) {
		return joined(world, cell, true);
	}

	private static int joined(SignalWorld world, Cell cell, boolean around) {
		Flood flood = new Flood(world, RUN.get());
		Spot here = flood.spot(cell);
		int joined = 0;
		for (int places = here.offered; places != 0; places &= places - 1) {
			int place = Integer.numberOfTrailingZeros(places);
			Meeting meeting = flood.meet(here, place);
			if (meeting.reads && meeting.around() == around) {
				joined |= 1 << place;
			}
		}
		return joined;
	}

	/** What {@link #unexplained} finds: a network of the cell, its places, and the lowest channel of the lane. */
	public interface Unexplained {
		void found(int net, int places, int channel, int strength);
	}

	/**
	 * The networks of a cell that hold more than their sources and joined neighbours give now, by {@link SignalWorld}. Beside
	 * a chunk that is not there it is what came from it. Nothing is worked out.
	 */
	public static void unexplained(SignalWorld world, Cell cell, Unexplained to) {
		Run run = RUN.get();
		boolean searching = run.searching;
		run.searching = true;
		try {
			Flood flood = new Flood(world, run);
			for (Strand strand : flood.spot(cell).strands()) {
				if (strand.before > flood.right(strand)) {
					to.found(strand.net, strand.places, strand.channel(), strand.before);
				}
			}
		} finally {
			run.searching = searching;
		}
	}

	/** Whether a flood is reading the world: until it ends every wire and array answers "no signal" to the game. */
	public static boolean searching() {
		return RUN.get().searching;
	}

	/** How many networks were worked out on this thread since the game started. It exists to measure the work, for the tests. */
	public static long floods() {
		return RUN.get().floods;
	}

	/** How many times {@link #settle} tried a network on this thread since the game started; for the tests, as {@link #floods}. */
	public static long settles() {
		return RUN.get().settles;
	}

	/**
	 * What a place of a cell meets.
	 *
	 * @param spot the cell of the node joined there; null when none is
	 * @param place the place of that node
	 * @param reads whether this cell reads that node
	 * @param feeds whether that node reads this cell; differs from {@code reads} only around a corner that pieces close
	 *     from one end
	 * @param outside whether the game may give signal there
	 */
	private record Meeting(Spot spot, int place, boolean reads, boolean feeds, boolean outside) {
		static final Meeting GAME = new Meeting(null, 0, false, false, true);
		static final Meeting NOTHING = new Meeting(null, 0, false, false, false);

		/** The cell between the two is empty, so the game is asked there too. */
		boolean around() {
			return spot != null && outside;
		}
	}

	/** A cell as one engine call sees it. */
	private static final class Spot {
		final Cell cell;
		final SignalNode node;
		final SignalNode.Wire wire;
		final int offered;
		final Meeting[] meetings = new Meeting[WireMask.PLACES];
		int[] nets = {};
		int[] lanes = {};
		Strand[][] strands = {};

		Spot(Cell cell, SignalNode node) {
			this.cell = cell;
			this.node = node;
			this.wire = node instanceof SignalNode.Wire w ? w : null;
			this.offered = node == null ? 0 : node.offered();
			if (wire != null) {
				WireKind kind = wire.kind();
				nets = wire.nets();
				lanes = kind.lanes(kind == WireKind.INSULATED ? wire.connectClass(0) - WireClass.INSULATED : -1);
				strands = new Strand[nets.length][lanes.length];
			}
		}

		Strand strand(int net, int lane) {
			Strand strand = strands[net][lane];
			if (strand == null) {
				strand = new Strand(this, net, lanes[lane], nets[net] & offered);
				strands[net][lane] = strand;
			}
			return strand;
		}

		/** Every strand, also of a wire that covers left with no way out. */
		List<Strand> strands() {
			List<Strand> all = new ArrayList<>(nets.length * lanes.length);
			for (int net = 0; net < nets.length; net++) {
				for (int lane = 0; lane < lanes.length; lane++) {
					all.add(strand(net, lane));
				}
			}
			return all;
		}

		/** The strands with one of these places, on one of these channels. */
		List<Strand> strands(int places, int channels) {
			List<Strand> found = new ArrayList<>(1);
			for (int net = 0; net < nets.length; net++) {
				if ((nets[net] & offered & places) == 0) {
					continue;
				}
				for (int lane = 0; lane < lanes.length; lane++) {
					if ((lanes[lane] & channels) != 0) {
						found.add(strand(net, lane));
					}
				}
			}
			return found;
		}

		int gives(int place, int channel) {
			if ((node.powering(channel) & 1 << place) != 0) {
				return FULL;
			}
			for (int net = 0; net < nets.length; net++) {
				if ((nets[net] & 1 << place) != 0) {
					return Math.max(0, wire.strength(net, channel));
				}
			}
			return 0;
		}
	}

	/** A network of a cell on one lane: what has a strength. */
	private static final class Strand {
		final Spot spot;
		final int net;
		final int channels;
		final int places;
		final int before;
		final List<Strand> readers = new ArrayList<>(4);
		int value;
		/** What it takes by itself, before any other wire. */
		int own;
		/** The places that give as much as {@link #own}; none when the node itself does, or what is held. */
		int givers;
		boolean fed;
		boolean readsDust;
		/** Read dust when the flood began, whatever became of it. */
		boolean besideDust;
		boolean hasSource;
		boolean collected;
		/** Found beside fallen dust, in a network with a source of its own. */
		boolean holds;

		Strand(Spot spot, int net, int channels, int places) {
			this.spot = spot;
			this.net = net;
			this.channels = channels;
			this.places = places;
			this.before = Math.max(0, spot.wire.strength(net, channel()));
		}

		int channel() {
			return Integer.numberOfTrailingZeros(channels);
		}

		/** Takes back that its network was collected: it has a source, and what the dust did does not put it out. */
		void leave() {
			holds = true;
			collected = false;
			readers.clear();
			fed = false;
			readsDust = false;
		}

		void write(int strength) {
			spot.wire.strength(net, channel(), strength);
		}
	}

	/** One engine call. */
	private static final class Flood {
		private final SignalWorld world;
		private final Run run;
		private final Map<Cell, Spot> spots = new HashMap<>();
		private final Set<Cell> changed = new LinkedHashSet<>();
		private final Set<Cell> told = new LinkedHashSet<>();
		/** The cells joined to another one that changed. */
		private final Set<Cell> besideChanged = new HashSet<>();
		/** The strands of cables that go down to a weaker feed. */
		private final List<Strand> toWeakerFeed = new ArrayList<>();
		/** Whether this is a call of {@link #settle}. */
		private boolean settling;

		Flood(SignalWorld world, Run run) {
			this.world = world;
			this.run = run;
		}

		void run(Cell cell, Look look) {
			run.searching = true;
			Spot here = spot(cell);
			boolean alone = look == Look.NOTICED && here.wire != null;
			settling = look == Look.SETTLE;
			if (settling) {
				tryDust(here);
			} else {
				boolean flooded = false;
				for (Strand strand : alone ? here.strands() : near(cell)) {
					if (!strand.collected && !agrees(strand)) {
						solve(collect(strand));
						flooded = true;
					}
				}
				if (alone || look == Look.PARTED) {
					loseFeed(look);
				}
				if (flooded || here.wire == null) {
					tellJoined(here);
				}
				if (here.wire != null && !alone) {
					tellGates(cell);
				}
			}
			run.searching = false;
			for (Cell wire : changed) {
				world.changed(wire);
			}
			for (Cell listener : told) {
				SignalNode node = world.node(listener);
				if (node != null) {
					node.inputChanged();
				}
			}
		}

		private void tryDust(Spot here) {
			for (Strand strand : here.strands()) {
				if (strand.collected || strand.before == 0) {
					continue;
				}
				List<Strand> network = collect(strand);
				boolean held = heldOnlyByDust(network);
				if (held) {
					run.settles++;
					solve(network);
				}
			}
		}

		/** What {@link #noticed} says of cables: only one that changes alone, or it would hear of the others and look again. */
		private void loseFeed(Look look) {
			for (Strand strand : toWeakerFeed) {
				Cell cell = strand.spot.cell;
				if (besideChanged.contains(cell)) {
					continue;
				}
				strand.value = look == Look.NOTICED ? 0 : strand.before;
				strand.write(strand.value);
				tellFeeds(strand, true);
				if (strand.spot.strands().stream().allMatch(any -> !any.collected || any.value == any.before)) {
					changed.remove(cell);
				}
			}
		}

		Spot spot(Cell cell) {
			Spot spot = spots.get(cell);
			if (spot == null) {
				spot = new Spot(cell, world.node(cell));
				spots.put(cell, spot);
			}
			return spot;
		}

		/** The strands of a cell and those beside it that are, or could have been, joined to it. */
		private List<Strand> near(Cell cell) {
			Spot here = spot(cell);
			List<Strand> near = here.strands();
			for (int side = 0; side < 6; side++) {
				Spot beside = spot(cell.at(side));
				near.addAll(beside.strands(WireMask.toward(side ^ 1), -1));
				if (beside.node == null) {
					for (int face : WireMask.TOWARDS[side]) {
						int edge = WireMask.edge(face, side);
						if (here.wire != null && (here.offered & 1 << edge) != 0 && unheard(here, meet(here, edge))) {
							continue;
						}
						int met = WireMask.around(edge);
						near.addAll(spot(beside.cell.at(face)).strands(1 << met, -1));
					}
				}
			}
			return near;
		}

		/** Whether the node a place meets reads this wire without being told of its changes. */
		private static boolean unheard(Spot spot, Meeting meeting) {
			return meeting.feeds && !meeting.reads && !spot.wire.kind().tellsAround();
		}

		private boolean agrees(Strand strand) {
			boolean agrees = right(strand) == strand.before;
			if (agrees) {
				tellFeeds(strand, false);
			}
			return agrees;
		}

		/** What its sources and its neighbours, as they are, give a strand. */
		private int right(Strand strand) {
			feed(strand);
			int right = strand.own;
			for (int places = strand.places; places != 0; places &= places - 1) {
				Meeting meeting = meet(strand.spot, Integer.numberOfTrailingZeros(places));
				if (meeting.reads) {
					for (Strand other : meeting.spot.strands(1 << meeting.place, strand.channels)) {
						right = Math.max(right, other.before - 1);
					}
				}
			}
			return right;
		}

		/** {@link SignalWorld#fed}, from the strengths as they were, or as they were worked out. */
		private void tellFeeds(Strand strand, boolean workedOut) {
			if (!world.remembers(strand.spot.cell)) {
				return;
			}
			int strength = workedOut ? strand.value : strand.before;
			int straight = strength > 0 && strand.own == strength ? strand.givers : 0;
			int around = 0;
			for (int places = strength > 0 ? strand.places : 0; places != 0; places &= places - 1) {
				int place = Integer.numberOfTrailingZeros(places);
				Meeting meeting = meet(strand.spot, place);
				if (!meeting.reads) {
					continue;
				}
				for (Strand other : meeting.spot.strands(1 << meeting.place, strand.channels)) {
					if ((workedOut && other.collected ? other.value : other.before) - 1 == strength) {
						if (meeting.around()) {
							around |= 1 << place;
						} else {
							straight |= 1 << place;
						}
					}
				}
			}
			world.fed(strand.spot.cell, strand.net, strand.channel(), strength, straight, around);
		}

		Meeting meet(Spot spot, int place) {
			Meeting meeting = spot.meetings[place];
			if (meeting == null) {
				meeting = find(spot, place);
				spot.meetings[place] = meeting;
			}
			return meeting;
		}

		private Meeting find(Spot spot, int place) {
			int towards = WireMask.towards(place);
			Spot beside = spot(spot.cell.at(towards));
			if (beside.node != null) {
				int met = WireMask.straight(place);
				if (joins(spot, towards, beside, towards ^ 1, met)) {
					return new Meeting(beside, met, true, true, false);
				}
				return place < WireMask.CENTRES ? Meeting.NOTHING : Meeting.GAME;
			}
			if (place >= WireMask.CENTRES || spot.node.cornerMode() == 0) {
				return Meeting.GAME;
			}
			int face = place / 4;
			int met = WireMask.around(place);
			Spot behind = spot(beside.cell.at(face));
			if (behind.node == null || behind.node.cornerMode() == 0 || !joins(spot, towards, behind, face ^ 1, met)) {
				return Meeting.GAME;
			}
			boolean reads = world.cornerOpen(beside.cell, face, towards);
			boolean feeds = world.cornerOpen(beside.cell, met / 4, WireMask.towards(met));
			return reads || feeds ? new Meeting(behind, met, reads, feeds, true) : Meeting.GAME;
		}

		private static boolean joins(Spot spot, int side, Spot other, int otherSide, int met) {
			return (other.offered & 1 << met) != 0 && WireClass.joins(spot.node.connectClass(side), other.node.connectClass(otherSide));
		}

		/** Reads what feeds a strand besides other wires. */
		private void feed(Strand strand) {
			if (strand.fed) {
				return;
			}
			strand.fed = true;
			strand.own = 0;
			strand.givers = 0;
			int held = world.held(strand.spot.cell, strand.net, strand.channel());
			if (held > 0) {
				source(strand, held, 0);
			}
			boolean readsSources = strand.spot.wire.kind().readsSources();
			if (powers(strand.spot.node, strand.places, strand.channels)) {
				source(strand, FULL, 0);
			}
			for (int places = strand.places; places != 0; places &= places - 1) {
				int place = Integer.numberOfTrailingZeros(places);
				Meeting meeting = meet(strand.spot, place);
				if (meeting.outside && readsSources) {
					int level = world.outside(strand.spot.cell, place);
					if (level > DUST) {
						source(strand, FULL, 1 << place);
					} else if (level > 0) {
						strand.readsDust = true;
						own(strand, level - 1, 1 << place);
					}
				}
				if (meeting.reads && meeting.spot.wire == null) {
					int there = 1 << meeting.place;
					if (readsSources && powers(meeting.spot.node, there, strand.channels & REDSTONE)) {
						source(strand, FULL, 1 << place);
					} else if (powers(meeting.spot.node, there, strand.channels)) {
						// A colour is no source of redstone: to the wire the machine is one more step of cable.
						source(strand, FULL - 1, 1 << place);
					}
				}
			}
		}

		private static void source(Strand strand, int strength, int place) {
			strand.hasSource = true;
			own(strand, strength, place);
		}

		private static void own(Strand strand, int strength, int place) {
			strand.givers = strength > strand.own ? place : strength == strand.own ? strand.givers | place : strand.givers;
			strand.own = Math.max(strand.own, strength);
		}

		private static boolean powers(SignalNode node, int places, int channels) {
			for (int left = channels; left != 0; left &= left - 1) {
				if ((node.powering(Integer.numberOfTrailingZeros(left)) & places) != 0) {
					return true;
				}
			}
			return false;
		}

		/** Every strand that hears of this one, and those they read, however far; each knows from then on who reads it. */
		private List<Strand> collect(Strand start) {
			List<Strand> network = new ArrayList<>();
			Deque<Strand> next = new ArrayDeque<>();
			start.collected = true;
			next.add(start);
			while (!next.isEmpty()) {
				Strand strand = next.remove();
				network.add(strand);
				feed(strand);
				for (int places = strand.places; places != 0; places &= places - 1) {
					Meeting meeting = meet(strand.spot, Integer.numberOfTrailingZeros(places));
					if (meeting.spot == null || meeting.spot.wire == null || unheard(strand.spot, meeting)) {
						continue;
					}
					for (Strand other : meeting.spot.strands(1 << meeting.place, strand.channels)) {
						if (meeting.reads) {
							other.readers.add(strand);
						}
						if (!other.collected) {
							other.collected = true;
							next.add(other);
						}
					}
				}
			}
			return network;
		}

		private void solve(List<Strand> network) {
			run.floods++;
			spread(network);
			if (heldOnlyByDust(network)) {
				letDustFall(network);
				spread(network);
				letDustRise(network);
			}
			for (Strand strand : network) {
				strand.write(strand.value);
				if (strand.value != strand.before) {
					changed.add(strand.spot.cell);
					told.add(strand.spot.cell);
					if (strand.spot.wire.kind() == WireKind.CABLE && strand.value > 0 && strand.value < strand.before) {
						toWeakerFeed.add(strand);
					}
					for (int places = strand.places; places != 0; places &= places - 1) {
						Meeting meeting = meet(strand.spot, Integer.numberOfTrailingZeros(places));
						if (meeting.feeds && !unheard(strand.spot, meeting)) {
							told.add(meeting.spot.cell);
							besideChanged.add(meeting.spot.cell);
						}
					}
				}
			}
			for (Strand strand : network) {
				tellFeeds(strand, true);
			}
		}

		/** From the strongest strand down, each gives its readers 1 less. */
		private static void spread(List<Strand> network) {
			List<List<Strand>> byStrength = new ArrayList<>(FULL + 1);
			for (int strength = 0; strength <= FULL; strength++) {
				byStrength.add(new ArrayList<>());
			}
			for (Strand strand : network) {
				strand.value = strand.own;
				byStrength.get(strand.value).add(strand);
			}
			for (int strength = FULL; strength > 1; strength--) {
				for (Strand strand : byStrength.get(strength)) {
					if (strand.value != strength) {
						continue;
					}
					for (Strand reader : strand.readers) {
						if (reader.value < strength - 1) {
							reader.value = strength - 1;
							byStrength.get(strength - 1).add(reader);
						}
					}
				}
			}
		}

		/** Whether only dust feeds a network that loses strength, or that is tried: that dust may be lit by the network itself. */
		private boolean heldOnlyByDust(List<Strand> network) {
			boolean dust = false;
			boolean weaker = settling;
			for (Strand strand : network) {
				if (strand.hasSource) {
					return false;
				}
				dust |= strand.readsDust;
				weaker |= strand.value < strand.before;
			}
			return dust && weaker;
		}

		/**
		 * With the network at 0, and nobody told, the dust near it computes its level: what only the network lit goes out,
		 * what has a source of its own stays. So a loop of wire and dust always goes dark, wherever it stands. The dust that
		 * fell may have fed other networks, which hold up dust in their turn: each that has no source of its own falls with
		 * this one and is worked out with it. A strand falls once, so this ends.
		 */
		private void letDustFall(List<Strand> network) {
			List<Strand> falling = List.copyOf(network);
			while (!falling.isEmpty()) {
				Set<Cell> cells = new LinkedHashSet<>();
				for (Strand strand : falling) {
					strand.write(0);
					strand.besideDust |= strand.readsDust;
					WireKind kind = strand.spot.wire.kind();
					if (strand.readsDust || kind.powersSides() || kind.touchesSupport()) {
						cells.add(strand.spot.cell);
					}
				}
				settle(cells);
				falling = fedByFallenDust();
				network.addAll(falling);
			}
			for (Strand strand : network) {
				if (strand.besideDust) {
					readAgain(strand);
				}
			}
		}

		/** The networks that read dust which has just fallen and that nothing but dust feeds. */
		private List<Strand> fedByFallenDust() {
			List<Strand> fed = new ArrayList<>();
			for (Cell cell : world.besideFallenDust()) {
				Spot beside = spot(cell);
				if (beside.wire == null || !beside.wire.kind().readsSources()) {
					continue;
				}
				for (Strand strand : beside.strands()) {
					if (!strand.collected && !strand.holds && strand.before > 0) {
						List<Strand> other = collect(strand);
						if (other.stream().anyMatch(any -> any.hasSource)) {
							other.forEach(Strand::leave);
						} else {
							fed.addAll(other);
						}
					}
					strand.besideDust |= strand.collected;
				}
			}
			return fed;
		}

		/**
		 * The dust that fell beside a wire that ends lit computes its level again here: nobody will be told of a wire that
		 * ends as it was, and beside one that changed the dust would be told of a fall that did not last. What rises may
		 * feed the network in its turn, hence the rounds; each settles new cells or is the last.
		 */
		private void letDustRise(List<Strand> network) {
			Set<Cell> settled = new LinkedHashSet<>();
			boolean rose = true;
			while (rose) {
				Set<Cell> cells = new LinkedHashSet<>();
				for (Strand strand : network) {
					strand.write(strand.value);
					if (strand.value > 0 && settled.add(strand.spot.cell)) {
						cells.add(strand.spot.cell);
					}
				}
				settle(cells);
				rose = false;
				for (Strand strand : network) {
					if (strand.besideDust && !cells.isEmpty()) {
						int own = strand.own;
						readAgain(strand);
						rose |= strand.own > own;
					}
				}
				if (rose) {
					spread(network);
				}
			}
		}

		/** Lets the dust near some wires compute its level from the strengths as written. */
		private void settle(Set<Cell> cells) {
			run.searching = false;
			world.settleDust(cells);
			run.searching = true;
		}

		private void readAgain(Strand strand) {
			strand.fed = false;
			strand.readsDust = false;
			feed(strand);
		}

		/**
		 * The gates beside a wire, joined to it or not: the call may be about a cover or a face that has just parted them,
		 * or joined them, with the strength of the wire the same.
		 */
		private void tellGates(Cell cell) {
			for (int side = 0; side < 6; side++) {
				Spot beside = spot(cell.at(side));
				if (beside.wire == null && (beside.offered & WireMask.toward(side ^ 1)) != 0) {
					told.add(beside.cell);
				}
			}
		}

		/** The nodes joined to a cell; for one with no node, those beside it that offer a place toward it. */
		private void tellJoined(Spot here) {
			if (here.node == null) {
				for (int side = 0; side < 6; side++) {
					Spot beside = spot(here.cell.at(side));
					if ((beside.offered & WireMask.toward(side ^ 1)) != 0) {
						told.add(beside.cell);
					}
				}
				return;
			}
			for (int places = here.offered; places != 0; places &= places - 1) {
				Meeting meeting = meet(here, Integer.numberOfTrailingZeros(places));
				if (meeting.spot != null) {
					told.add(meeting.spot.cell);
				}
			}
		}
	}
}
