package com.goodoldtimes.buildcraft.transport;

import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import java.util.Arrays;

/**
 * The MJ inside one power pipe, free of any game class. Per face the pipe keeps a request and a
 * power, each with a copy for the next world tick: what comes in during a tick counts at the next
 * one. Each tick the power that came in by a face is shared among the other faces by their
 * requests, minus the pipe's loss on the way in.
 */
public final class PowerPipeRule {
	/** Power on one face, for the next tick, at which the pipe overloads. */
	public static final double OVERLOAD = 1000.0;
	/** Radius of the explosion an overload makes in the world. */
	public static final float OVERLOAD_RADIUS = 2.0F;
	/** Sizes the renderer draws the power in. */
	public static final int DISPLAY_STAGES = 80;

	private static final int FACES = 6;
	private static final MjSide[] SIDES = MjSide.values();
	/** The display power at which each stage ends, growing towards {@link #OVERLOAD}. */
	private static final double[] STAGE_LIMITS = new double[DISPLAY_STAGES];

	static {
		for (int i = 0; i < DISPLAY_STAGES; i++) {
			STAGE_LIMITS[DISPLAY_STAGES - 1 - i] = OVERLOAD - Math.sqrt(12658 * i);
		}
	}

	/** What is beside each face, answered by the caller. */
	public interface Neighbours {
		/** The power pipe joined on {@code face}, or null. */
		PowerPipeRule pipe(MjSide face);

		/** The MJ receiver on {@code face} that is not a pipe, or null. */
		MjReceiver receiver(MjSide face);
	}

	private final double keptFraction;
	private final Runnable overload;
	private int[] request = new int[FACES];
	private int[] nextRequest = new int[FACES];
	private double[] power = new double[FACES];
	private double[] nextPower = new double[FACES];
	private final short[] display = new short[FACES];
	private long currentTime = Long.MIN_VALUE;

	/**
	 * @param kind     a power pipe; gives the loss
	 * @param overload called each time a face reaches {@link #OVERLOAD}; in the world an
	 *                 explosion of radius {@link #OVERLOAD_RADIUS} at the pipe
	 */
	public PowerPipeRule(PipeKind kind, Runnable overload) {
		if (kind.transport() != PipeTransport.POWER) {
			throw new IllegalArgumentException(kind + " does not carry power");
		}
		this.keptFraction = 1.0 - kind.powerLoss();
		this.overload = overload;
	}

	/** Moves the next-tick copies in, once per world tick, whoever asks first. */
	private void turn(long worldTime) {
		if (currentTime != worldTime) {
			currentTime = worldTime;
			request = nextRequest;
			nextRequest = new int[FACES];
			power = nextPower;
			nextPower = new double[FACES];
		}
	}

	/** Power coming in through {@code from}; it is shared at the next tick, minus the pipe's loss. */
	public void receive(MjSide from, double amount, long worldTime) {
		turn(worldTime);
		nextPower[from.ordinal()] += amount * keptFraction;
		if (overloads(nextPower[from.ordinal()])) {
			overload.run();
		}
	}

	/** Whether that much power on one face overloads the pipe: {@link #OVERLOAD} and above. */
	public static boolean overloads(double facePower) {
		return facePower >= OVERLOAD;
	}

	/** A request coming in through {@code from}; it counts at the next tick. */
	public void request(MjSide from, int amount, long worldTime) {
		turn(worldTime);
		nextRequest[from.ordinal()] += amount;
	}

	/**
	 * One server tick: shares the power of each face among the other faces that request, by their
	 * requests; takes the requests of the receivers beside the pipe; passes on to each neighbour
	 * pipe the sum of what the other faces request.
	 */
	public void tick(long worldTime, Neighbours neighbours) {
		turn(worldTime);
		Arrays.fill(display, (short) 0);
		for (int from = 0; from < FACES; from++) {
			if (power[from] > 0) {
				share(from, worldTime, neighbours);
			}
		}
		for (int i = 0; i < FACES; i++) {
			if (neighbours.pipe(SIDES[i]) == null) {
				MjReceiver receiver = neighbours.receiver(SIDES[i]);
				if (receiver != null && receiver.powerRequest() > 0) {
					request(SIDES[i], receiver.powerRequest(), worldTime);
				}
			}
		}
		int total = 0;
		for (int amount : request) {
			total += amount;
		}
		for (int i = 0; i < FACES; i++) {
			int others = total - request[i];
			PowerPipeRule pipe = neighbours.pipe(SIDES[i]);
			if (others != 0 && pipe != null) {
				pipe.request(SIDES[i].opposite(), others, worldTime);
			}
		}
	}

	private void share(int from, long worldTime, Neighbours neighbours) {
		double requested = 0;
		for (int to = 0; to < FACES; to++) {
			if (to != from && request[to] > 0 && reachable(SIDES[to], neighbours)) {
				requested += request[to];
			}
		}
		double incoming = power[from];
		for (int to = 0; to < FACES; to++) {
			if (to == from || request[to] <= 0) {
				continue;
			}
			MjSide face = SIDES[to];
			double part = incoming / requested * request[to];
			PowerPipeRule pipe = neighbours.pipe(face);
			if (pipe != null) {
				pipe.receive(face.opposite(), part, worldTime);
			} else {
				MjReceiver receiver = neighbours.receiver(face);
				if (receiver == null) {
					// A request left by a neighbour that is gone: nothing is handed over.
					continue;
				}
				receiver.receive((float) part, face.opposite());
			}
			addDisplay(face, part / 2.0);
			addDisplay(SIDES[from], part / 2.0);
			power[from] -= part;
		}
	}

	private static boolean reachable(MjSide face, Neighbours neighbours) {
		return neighbours.pipe(face) != null || neighbours.receiver(face) != null;
	}

	/** Adds to the display power of {@code face}, dropping the fraction as the original does. */
	void addDisplay(MjSide face, double amount) {
		display[face.ordinal()] = (short) (display[face.ordinal()] + amount);
	}

	/** The power the renderer shows on {@code face} for the last tick. */
	public int displayPower(MjSide face) {
		return display[face.ordinal()];
	}

	/**
	 * The size the renderer draws a display power in, 0 to {@link #DISPLAY_STAGES} - 1; -1 below
	 * 1, where nothing is drawn. The stages are narrow near 0 and wide near {@link #OVERLOAD}.
	 */
	public static int displayStage(int displayPower) {
		if (displayPower < 1) {
			return -1;
		}
		for (int stage = 0; stage < DISPLAY_STAGES; stage++) {
			if (STAGE_LIMITS[stage] > displayPower) {
				return stage;
			}
		}
		return DISPLAY_STAGES - 1;
	}

	/** The request on {@code face} this tick. */
	public int request(MjSide face) {
		return request[face.ordinal()];
	}

	/** The power left on {@code face} this tick, after sharing. */
	public double power(MjSide face) {
		return power[face.ordinal()];
	}

	/** The request that came in on {@code face} for the next tick. */
	public int nextRequest(MjSide face) {
		return nextRequest[face.ordinal()];
	}

	/** The power that came in on {@code face} for the next tick, after the loss. */
	public double nextPower(MjSide face) {
		return nextPower[face.ordinal()];
	}

	/** For loading: the saved values of {@code face}, as they are. */
	public void load(MjSide face, int faceRequest, int faceNextRequest, double facePower, double faceNextPower) {
		request[face.ordinal()] = faceRequest;
		nextRequest[face.ordinal()] = faceNextRequest;
		power[face.ordinal()] = facePower;
		nextPower[face.ordinal()] = faceNextPower;
	}
}
