package com.goodoldtimes.buildcraft.transport;

import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.Arrays;
import java.util.random.RandomGenerator;

/**
 * The liquid inside one liquid pipe, free of any game class: six face sections and a centre, each
 * holding one liquid. Liquid entering a face waits the pipe's delay, then moves at most the pipe's
 * flow per tick to the centre, and from the centre to the faces that are outputs.
 *
 * @param <L> the caller's liquid; only compared with {@link Object#equals}
 */
public final class FluidPipeRule<L> {
	/** Units a section holds besides one tick of flow; a unit is a thousandth of a bucket. */
	public static final int SECTION_UNITS = 250;
	/** Ticks a face stays an input after it last held liquid. */
	public static final int INPUT_TICKS = 20;
	/** Refusals in a row after which an output face turns back into an input. */
	public static final int BOUNCE_REFUSALS = 20;
	/** Ticks with no output after which every face stops being an input. */
	public static final int LOCK_TICKS = 20;
	/** Ticks the displayed level averages over. */
	public static final int LEVEL_TICKS = 100;

	private static final int FACES = 6;
	private static final int SHUFFLE_SWAPS = 20;
	private static final MjSide[] SIDES = MjSide.values();

	/** Where the centre may send liquid, asked by every tick. */
	public interface Outlet<L> {
		/**
		 * Whether liquid may leave through {@code face}: something that takes liquid is joined
		 * there (a liquid pipe or a container) and this pipe lets liquid out on that face.
		 */
		boolean open(MjSide face);

		/**
		 * Hands {@code units} of {@code liquid} to what is beyond {@code face}.
		 *
		 * @return the units it took, from 0 to {@code units}
		 */
		int accept(MjSide face, int units, L liquid);
	}

	private final int flow;
	private final int delay;
	private final RandomGenerator random;
	@SuppressWarnings("unchecked")
	private final Section[] faces = (Section[]) new FluidPipeRule<?>.Section[FACES];
	private final Section centre;
	private final boolean[] input = new boolean[FACES];
	private final boolean[] output = new boolean[FACES];
	private final Outlet<L> closed = new Outlet<>() {
		@Override
		public boolean open(MjSide face) {
			return false;
		}

		@Override
		public int accept(MjSide face, int units, L liquid) {
			return 0;
		}
	};
	private int lockedTicks;
	private int[] order;

	/**
	 * @param kind   a liquid pipe; gives the flow and the delay
	 * @param random draws the order the faces are served in, once per tick
	 */
	public FluidPipeRule(PipeKind kind, RandomGenerator random) {
		if (kind.transport() != PipeTransport.FLUIDS) {
			throw new IllegalArgumentException(kind + " does not carry liquids");
		}
		this.flow = kind.flow();
		this.delay = kind.delay();
		this.random = random;
		for (int i = 0; i < FACES; i++) {
			faces[i] = new Section(i);
		}
		this.centre = new Section(FACES);
	}

	/**
	 * Liquid coming in through {@code from}. Any call, even one that takes nothing, makes that
	 * face an input.
	 *
	 * @param liquid null for a source that holds nothing: takes nothing
	 * @param doFill false only asks: nothing changes but the input mark
	 * @return the units taken: up to the room left in the face section, 0 for another liquid
	 */
	public int fill(MjSide from, int units, L liquid, boolean doFill, long worldTime) {
		input[from.ordinal()] = true;
		if (liquid == null) {
			return 0;
		}
		return faces[from.ordinal()].offer(units, liquid, doFill, worldTime);
	}

	/** Units the pipe passes per tick. */
	public int flow() {
		return flow;
	}

	/** One tick with no face open. */
	public void tick(long worldTime) {
		tick(worldTime, closed);
	}

	/**
	 * One server tick: picks the outputs, then every section sends on what waited its delay, at
	 * most the flow: input faces to the centre, the centre to the outputs, outputs out of the pipe.
	 */
	public void tick(long worldTime, Outlet<L> outlet) {
		int outputs = markOutputs(outlet);
		lockedTicks = outputs == 0 ? lockedTicks + 1 : 0;
		if (lockedTicks > LOCK_TICKS) {
			// Stuck with nowhere to go: forget the inputs, so a face that fed the pipe may take liquid back.
			Arrays.fill(input, false);
			markOutputs(outlet);
		}
		order = shuffledFaces();
		for (int i : order) {
			faces[i].release(flow, worldTime);
		}
		centre.release(flow, worldTime);
		centre.settle(worldTime, outlet);
		for (int i : order) {
			Section face = faces[i];
			face.settle(worldTime, outlet);
			if (face.amount != 0) {
				face.emptyTicks = 0;
			}
			if (face.bounced) {
				input[i] = true;
			} else if (face.amount == 0) {
				face.emptyTicks++;
			}
			if (face.emptyTicks > INPUT_TICKS) {
				input[i] = false;
			}
		}
	}

	private int markOutputs(Outlet<L> outlet) {
		int count = 0;
		for (int i = 0; i < FACES; i++) {
			output[i] = !input[i] && outlet.open(SIDES[i]);
			if (output[i]) {
				count++;
			}
		}
		return count;
	}

	/** The six faces in an order drawn from the random source: twenty swaps of two faces. */
	private int[] shuffledFaces() {
		int[] faceOrder = {0, 1, 2, 3, 4, 5};
		for (int n = 0; n < SHUFFLE_SWAPS; n++) {
			int a = random.nextInt(FACES);
			int b = random.nextInt(FACES);
			int kept = faceOrder[a];
			faceOrder[a] = faceOrder[b];
			faceOrder[b] = kept;
		}
		return faceOrder;
	}

	/** Units in the section of {@code face}, waiting or ready. */
	public int units(MjSide face) {
		return faces[face.ordinal()].amount;
	}

	/** Units in the centre. */
	public int centreUnits() {
		return centre.amount;
	}

	/** Units in the whole pipe. */
	public int totalUnits() {
		int total = centre.amount;
		for (Section face : faces) {
			total += face.amount;
		}
		return total;
	}

	/** The liquid of the section of {@code face}, or null before any came in. */
	public L liquid(MjSide face) {
		return faces[face.ordinal()].liquid;
	}

	/** The liquid of the centre, or null before any came in. */
	public L centreLiquid() {
		return centre.liquid;
	}

	/** How full the section of {@code face} looks, 0 to 1: its units averaged over the last ticks. */
	public float level(MjSide face) {
		return faces[face.ordinal()].level();
	}

	/** How full the centre looks, 0 to 1. */
	public float centreLevel() {
		return centre.level();
	}

	/** Whether liquid came in through {@code face} lately; an input is never picked as an output. */
	public boolean isInput(MjSide face) {
		return input[face.ordinal()];
	}

	/**
	 * Whether {@code face} was picked as an output at the start of the last tick (a face that
	 * bounced during that tick is already an input again).
	 */
	public boolean isOutput(MjSide face) {
		return output[face.ordinal()];
	}

	/** One of the seven sections. */
	private final class Section {
		private final int index;
		/** Units that came in, by the tick slot they become ready at. */
		private final int[] arriving;
		/** Units sent on, by the tick slot they leave the section at. */
		private final int[] leaving;
		private final int[] history = new int[LEVEL_TICKS];
		private int ready;
		private int amount;
		private L liquid;
		private int historySum;
		private int average;
		private int emptyTicks;
		private int refusals;
		private boolean bounced;

		private Section(int index) {
			this.index = index;
			this.arriving = new int[delay];
			this.leaving = new int[delay];
		}

		private int slot(long worldTime) {
			return (int) Math.floorMod(worldTime, (long) delay);
		}

		/** The slot read last in the delay cycle that starts now: due {@code delay - 1} ticks later. */
		private int lastSlot(long worldTime) {
			return (slot(worldTime) + delay - 1) % delay;
		}

		private void clear() {
			Arrays.fill(arriving, 0);
			Arrays.fill(leaving, 0);
			Arrays.fill(history, 0);
			ready = 0;
			amount = 0;
			historySum = 0;
			emptyTicks = 0;
			refusals = 0;
		}

		/** Takes liquid in: none of another liquid while holding some, at most the room left. */
		private int offer(int units, L incoming, boolean doFill, long worldTime) {
			if (amount > 0 && liquid != null && !liquid.equals(incoming)) {
				return 0;
			}
			int taken = Math.max(0, Math.min(units, SECTION_UNITS + flow - amount));
			if (doFill) {
				if (!incoming.equals(liquid)) {
					clear();
					liquid = incoming;
				}
				amount += taken;
				arriving[lastSlot(worldTime)] += taken;
			}
			return taken;
		}

		/** Sends on up to {@code units} of what is ready; it leaves after the delay. */
		private void release(int units, long worldTime) {
			int sent = Math.min(units, ready);
			ready -= sent;
			leaving[lastSlot(worldTime)] += sent;
		}

		private void settle(long worldTime, Outlet<L> outlet) {
			bounced = false;
			int now = slot(worldTime);
			ready += arriving[now];
			arriving[now] = 0;
			int due = leaving[now];
			if (due != 0) {
				int moved = index == FACES ? spread(due, worldTime) : pass(due, worldTime, outlet);
				amount -= moved;
				// What found no room is ready again, to try at a later tick.
				ready += due - moved;
				leaving[now] = 0;
			}
			int at = (int) Math.floorMod(worldTime, (long) LEVEL_TICKS);
			historySum += amount - history[at];
			history[at] = amount;
			average = historySum / LEVEL_TICKS;
			if (amount != 0 && average == 0) {
				average = 1;
			}
		}

		/** A face: an input feeds the centre; an output hands out, or sends back to the centre. */
		private int pass(int due, long worldTime, Outlet<L> outlet) {
			if (input[index]) {
				return centre.offer(due, liquid, true, worldTime);
			}
			if (!output[index]) {
				return 0;
			}
			int moved = Math.max(0, Math.min(due, outlet.accept(SIDES[index], due, liquid)));
			if (moved == 0) {
				refusals++;
				if (refusals > BOUNCE_REFUSALS) {
					bounced = true;
				}
				return centre.offer(due, liquid, true, worldTime);
			}
			refusals = 0;
			return moved;
		}

		/** The centre: shares among the outputs, then gives what a full output left to the others. */
		private int spread(int due, long worldTime) {
			boolean[] full = new boolean[FACES];
			int moved = share(due, outputsNotFull(full), full, worldTime);
			if (moved < due) {
				moved += share(due - moved, outputsNotFull(full), full, worldTime);
			}
			return moved;
		}

		private int outputsNotFull(boolean[] full) {
			int count = 0;
			for (int i = 0; i < FACES; i++) {
				if (output[i] && !full[i]) {
					count++;
				}
			}
			return count;
		}

		/**
		 * Offers each output a share, rounded up, in the tick's face order; a face is marked full
		 * when the running total differs from its share, as the original counts it.
		 */
		private int share(int units, int outputs, boolean[] full, long worldTime) {
			if (outputs == 0) {
				return 0;
			}
			int each = (units + outputs - 1) / outputs;
			int left = units;
			int moved = 0;
			for (int i : order) {
				int offered = Math.min(each, left);
				if (output[i] && !full[i]) {
					moved += faces[i].offer(offered, liquid, true, worldTime);
					left -= offered;
					if (moved != offered) {
						full[i] = true;
					}
				}
			}
			return moved;
		}

		private float level() {
			return Math.min(average, SECTION_UNITS) / (float) SECTION_UNITS;
		}
	}
}
