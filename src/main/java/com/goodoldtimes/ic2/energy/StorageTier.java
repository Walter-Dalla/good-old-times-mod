package com.goodoldtimes.ic2.energy;

/** The three storage blocks: packet size they emit and how much they hold. */
public enum StorageTier {
	BATBOX("batbox", 32, 40000),
	MFE("mfe", 128, 600000),
	MFSU("mfsu", 512, 10000000);

	private final String id;
	private final int output;
	private final int capacity;

	StorageTier(String id, int output, int capacity) {
		this.id = id;
		this.output = output;
		this.capacity = capacity;
	}

	/** Registry path, without the namespace. */
	public String id() {
		return id;
	}

	/** EU per packet sent; also the largest packet accepted without exploding. */
	public int output() {
		return output;
	}

	/** EU held when full. */
	public int capacity() {
		return capacity;
	}
}
