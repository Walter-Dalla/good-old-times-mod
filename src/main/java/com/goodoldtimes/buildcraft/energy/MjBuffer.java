package com.goodoldtimes.buildcraft.energy;

/**
 * The MJ store every receiver uses, free of any game class: receives from engines, loses 1 MJ
 * every 100 world ticks and remembers for two ticks which faces delivered.
 */
public final class MjBuffer implements MjReceiver {
	/** MJ lost at each loss mark. */
	public static final int LOSS = 1;
	/** World ticks between two losses. */
	public static final int LOSS_PERIOD = 100;
	/** The source mark a face gets when it delivers; it lasts that many ticks. */
	public static final int SOURCE_MARK = 2;

	private final int minReceived;
	private final int maxReceived;
	private final int minActivation;
	private final int capacity;
	private final int[] sources = new int[MjSide.values().length];
	private float stored;
	private long lossMark;

	public MjBuffer(int minReceived, int maxReceived, int minActivation, int capacity) {
		this.minReceived = minReceived;
		this.maxReceived = maxReceived;
		this.minActivation = minActivation;
		this.capacity = capacity;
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
		if (lossDue(worldTime)) {
			stored -= LOSS;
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

	/** True when {@link #LOSS_PERIOD} ticks passed since the mark; a time before the mark moves it back. */
	private boolean lossDue(long worldTime) {
		if (worldTime < lossMark) {
			lossMark = worldTime;
			return false;
		}
		if (lossMark + LOSS_PERIOD <= worldTime) {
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
