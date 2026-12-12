package com.goodoldtimes.ic2.generator;

/**
 * The five generators of IC2 1.95b: packet size and buffer. The single source of these numbers
 * in code; the table lives in {@code docs/modpack/industrialcraft-2-geradores.md}.
 */
public enum GeneratorKind {
	GENERATOR("ic2_generator", 10, 4000, false),
	GEOTHERMAL("geothermal_generator", 20, 100, false),
	WATER_MILL("water_mill", 2, 100, true),
	SOLAR_PANEL("ic2_solar_panel", 1, 100, true),
	WIND_MILL("wind_mill", 4, 100, true);

	private final String id;
	private final int packet;
	private final int buffer;
	private final boolean delayedLook;

	GeneratorKind(String id, int packet, int buffer, boolean delayedLook) {
		this.id = id;
		this.packet = packet;
		this.buffer = buffer;
		this.delayedLook = delayedLook;
	}

	/** Registry path, without the namespace. */
	public String id() {
		return id;
	}

	/**
	 * EU per tick: fixed for the fuel and geothermal generators and the solar panel; for the water
	 * mill and the wind mill the value the spec starts with, which their rule then changes.
	 */
	public int packet() {
		return packet;
	}

	/** EU the generator holds at most. */
	public int buffer() {
		return buffer;
	}

	/**
	 * Whether the lit look is decided every 256 ticks by an {@link ActivityMeter} (solar, water,
	 * wind) instead of following each tick.
	 */
	public boolean delayedLook() {
		return delayedLook;
	}

	/** What the block drops when mined: the water mill drops itself, every other one a generator. */
	public GeneratorKind drop() {
		return this == WATER_MILL ? WATER_MILL : GENERATOR;
	}
}
