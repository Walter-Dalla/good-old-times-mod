package com.goodoldtimes.ic2.energy;

/** The three transformers: the two packet sizes they convert between and the energy they hold. */
public enum TransformerTier {
	LV("lv_transformer", 32, 128, 256),
	MV("mv_transformer", 128, 512, 1024),
	HV("hv_transformer", 512, 2048, 4096);

	private final String id;
	private final int low;
	private final int high;
	private final int buffer;

	TransformerTier(String id, int low, int high, int buffer) {
		this.id = id;
		this.low = low;
		this.high = high;
		this.buffer = buffer;
	}

	/** Registry path, without the namespace. */
	public String id() {
		return id;
	}

	/** The smaller packet size. */
	public int low() {
		return low;
	}

	/** The larger packet size. */
	public int high() {
		return high;
	}

	/** EU held before the transformer stops demanding. */
	public int buffer() {
		return buffer;
	}
}
