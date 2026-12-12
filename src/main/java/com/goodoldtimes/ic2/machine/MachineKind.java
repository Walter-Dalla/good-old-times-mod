package com.goodoldtimes.ic2.machine;

/** The electric machines that run the common cycle and their numbers. */
public enum MachineKind {
	MACERATOR("macerator", 2, 400, 32),
	EXTRACTOR("extractor", 2, 400, 32),
	COMPRESSOR("compressor", 2, 400, 32),
	ELECTRIC_FURNACE("electric_furnace", 3, 130, 32),
	RECYCLER("recycler", 1, 45, 32);

	private final String id;
	private final int energyPerTick;
	private final int ticks;
	private final int maxInput;

	MachineKind(String id, int energyPerTick, int ticks, int maxInput) {
		this.id = id;
		this.energyPerTick = energyPerTick;
		this.ticks = ticks;
		this.maxInput = maxInput;
	}

	/** Registry path, without the namespace. */
	public String id() {
		return id;
	}

	/** EU spent per tick of work, without upgrades. */
	public int energyPerTick() {
		return energyPerTick;
	}

	/** Ticks of one operation, without upgrades. */
	public int ticks() {
		return ticks;
	}

	/** The largest packet taken without exploding, without upgrades. */
	public int maxInput() {
		return maxInput;
	}

	/** Energy of one operation: EU per tick × ticks. */
	public int storage() {
		return energyPerTick * ticks;
	}

	/** A cycle with this machine's numbers. */
	public ProcessCycle cycle() {
		return new ProcessCycle(energyPerTick, ticks);
	}

	/** A buffer with this machine's numbers. */
	public MachineBuffer buffer(Runnable explode) {
		return new MachineBuffer(storage(), maxInput, explode);
	}
}
