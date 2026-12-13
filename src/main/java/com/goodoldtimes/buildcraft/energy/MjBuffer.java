package com.goodoldtimes.buildcraft.energy;

/**
 * The MJ store every receiver uses, free of any game class: receives from engines, loses a
 * configured amount at a configured period of world ticks (by default 1 MJ every 100) and
 * remembers for two ticks which faces delivered.
 */
public final class MjBuffer implements MjReceiver {
	/** MJ lost at each loss mark, unless the store is built with its own loss. */
	public static final int DEFAULT_LOSS = 1;
	/** World ticks between two losses, unless the store is built with its own period. */
	public static final int DEFAULT_LOSS_PERIOD = 100;
	/** The source mark a face gets when it delivers; it lasts that many ticks. */
	public static final int SOURCE_MARK = 2;

	private int minReceived;
	private int maxReceived;
	private int minActivation;
	private final int capacity;
	private final int loss;
	private final int lossPeriod;
	private final int[] sources = new int[MjSide.values().length];
	private float stored;
	private long lossMark;
	private boolean requestFixed;
	private int request;

	/** A store with the default loss, {@link #DEFAULT_LOSS} every {@link #DEFAULT_LOSS_PERIOD} ticks. */
	public MjBuffer(int minReceived, int maxReceived, int minActivation, int capacity) {
		this(minReceived, maxReceived, minActivation, capacity, DEFAULT_LOSS, DEFAULT_LOSS_PERIOD);
	}

	/**
	 * @param loss       MJ lost at each loss mark; 0 never loses
	 * @param lossPeriod world ticks between two losses; 1 loses on every tick the world time advanced
	 */
	public MjBuffer(int minReceived, int maxReceived, int minActivation, int capacity, int loss, int lossPeriod) {
		this.minReceived = minReceived;
		this.maxReceived = maxReceived;
		this.minActivation = minActivation;
		this.capacity = capacity;
		this.loss = loss;
		this.lossPeriod = lossPeriod;
	}

	@Override
	public int minReceived() {
		return minReceived;
	}

	@Override
	public int maxReceived() {
		return maxReceived;
	}

	public int minActivation() {
		return minActivation;
	}

	public int capacity() {
		return capacity;
	}

	/**
	 * Changes the three receiving values while the store runs, for an owner whose needs change
	 * with its phase. Capacity, loss, the stored MJ and a request fixed by {@link #withRequest}
	 * stay as they are.
	 */
	public void reconfigure(int minReceived, int maxReceived, int minActivation) {
		this.minReceived = minReceived;
		this.maxReceived = maxReceived;
		this.minActivation = minActivation;
	}

	/**
	 * Fixes the answer of {@link #powerRequest()}, for an owner that asks power pipes for another
	 * amount than its maximum (an engine asks for none).
	 *
	 * @return this store
	 */
	public MjBuffer withRequest(int request) {
		this.requestFixed = true;
		this.request = request;
		return this;
	}

	@Override
	public int powerRequest() {
		return requestFixed ? request : maxReceived;
	}

	/** MJ lost at each loss mark. */
	public int loss() {
		return loss;
	}

	/** World ticks between two losses. */
	public int lossPeriod() {
		return lossPeriod;
	}

	/**
	 * One game tick: the work when the store reaches the activation minimum, then the loss, then
	 * the ageing of the source marks. The work runs before the loss, so it sees the full store.
	 *
	 * @param work uses the energy (through {@link #use}); run only when due
	 * @return whether the work ran this tick
	 */
	public boolean tick(long worldTime, Runnable work) {
		boolean due = stored >= minActivation;
		if (due) {
			work.run();
		}
		if (loss > 0 && lossDue(worldTime)) {
			stored -= loss;
			if (stored < 0) {
				stored = 0;
			}
		}
		for (int i = 0; i < sources.length; i++) {
			if (sources[i] > 0) {
				sources[i]--;
			}
		}
		return due;
	}

	/** The same tick with no work; whether work was due. */
	public boolean tick(long worldTime) {
		return tick(worldTime, () -> {});
	}

	/** True when the loss period passed since the mark; a time before the mark moves it back. */
	private boolean lossDue(long worldTime) {
		if (worldTime < lossMark) {
			lossMark = worldTime;
			return false;
		}
		if (lossMark + lossPeriod <= worldTime) {
			lossMark = worldTime;
			return true;
		}
		return false;
	}

	/**
	 * Takes energy: nothing below {@code min}, everything when the store is at most {@code max},
	 * else {@code max}.
	 *
	 * @param doUse false only asks: the store does not change
	 * @return the MJ taken (or that would be taken)
	 */
	public float use(float min, float max, boolean doUse) {
		float result = 0;
		if (stored >= min) {
			if (stored <= max) {
				result = stored;
				if (doUse) {
					stored = 0;
				}
			} else {
				result = max;
				if (doUse) {
					stored -= max;
				}
			}
		}
		return result;
	}

	@Override
	public void receive(float quantity, MjSide from) {
		sources[from.ordinal()] = SOURCE_MARK;
		stored += quantity;
		if (stored > capacity) {
			stored = capacity;
		}
	}

	/** Whether {@code side} delivered energy in the last two ticks. */
	public boolean isSource(MjSide side) {
		return sources[side.ordinal()] != 0;
	}

	public float stored() {
		return stored;
	}

	/** For loading; clamped to 0 … capacity. */
	public void setStored(float stored) {
		this.stored = Math.max(0, Math.min(stored, capacity));
	}
}
