package com.goodoldtimes.redpower.wiring;

/**
 * The kinds of RedPower 2 wire, one row of parameters each, and among them the two kinds a logic plate answers when it is
 * itself part of a network. No Minecraft class. Channel 0 is plain redstone; channels 1-16 are the sixteen colours of a cable.
 */
public enum WireKind {
	RED_ALLOY("red_alloy", true, true, true, true, true, 2, 2),
	INSULATED("insulated", true, false, true, false, true, 3, 4),
	CABLE("cable", false, false, false, true, false, 4, 6),
	/** Joins only; its electricity is no signal, so it has no channel. */
	BLUE_ALLOY("blue_alloy", false, false, false, true, false, 3, 4),
	/** A cell of a logic array: never an item. */
	ARRAY("array", true, false, true, false, true, 0, 0),
	/** The bus transceiver: never an item. */
	BUS("bus", false, false, false, false, false, 0, 0),
	/** The cable of the computer: it joins its parts and has no signal, so it has no channel. */
	RIBBON("ribbon", false, false, false, false, false, 1, 8);

	private static final int COLOURS = 16;
	private static final int RIBBON_AIM_HEIGHT = 2;
	private static final int[] NO_LANE = {};
	private static final int[] REDSTONE_LANE = {1};
	private static final int[][] INSULATED_LANES = new int[COLOURS][];
	private static final int[] COLOUR_LANES = new int[COLOURS];

	static {
		for (int colour = 0; colour < COLOURS; colour++) {
			INSULATED_LANES[colour] = new int[] {1 | 2 << colour};
			COLOUR_LANES[colour] = 2 << colour;
		}
	}

	private final String id;
	private final boolean readsSources;
	private final boolean touchesSupport;
	private final boolean powersSides;
	private final boolean jacketable;
	private final boolean tellsAround;
	private final int height;
	private final int width;

	WireKind(String id, boolean readsSources, boolean touchesSupport, boolean powersSides, boolean jacketable, boolean tellsAround,
			int height, int width) {
		this.id = id;
		this.readsSources = readsSources;
		this.touchesSupport = touchesSupport;
		this.powersSides = powersSides;
		this.jacketable = jacketable;
		this.tellsAround = tellsAround;
		this.height = height;
		this.width = width;
	}

	/** The name saved with the world. */
	public String id() {
		return id;
	}

	/** The kind saved under a name; null for a name of no kind. */
	public static WireKind byId(String id) {
		for (WireKind kind : values()) {
			if (kind.id.equals(id)) {
				return kind;
			}
		}
		return null;
	}

	/** Whether a lever, dust or any other source of the game feeds it directly; a cable takes signal only from wires. */
	public boolean readsSources() {
		return readsSources;
	}

	/** Whether it reads the block it lies on and powers it, weakly and strongly. Its connection to it is the centre of that face. */
	public boolean touchesSupport() {
		return touchesSupport;
	}

	/** Whether it powers weakly the blocks its edges point at. */
	public boolean powersSides() {
		return powersSides;
	}

	/** Whether it exists inside a jacket, where it leaves by the six centres. */
	public boolean jacketable() {
		return jacketable;
	}

	/** Whether a change of strength is told to the 63 positions up to 3 blocks away; if not, only to the joined neighbours. */
	public boolean tellsAround() {
		return tellsAround;
	}

	/** Height over the face it lies on, in sixteenths. */
	public int height() {
		return height;
	}

	/** Height of the box to aim at, in sixteenths: a ribbon cable is drawn lower than it. */
	public int aimHeight() {
		return this == RIBBON ? RIBBON_AIM_HEIGHT : height;
	}

	/** Width, in sixteenths. */
	public int width() {
		return width;
	}

	/**
	 * The lanes of a wire of this kind: each one is a mask of channels (bit = channel) that share ONE strength. An
	 * insulated wire has a single lane that answers on channel 0 and on 1 + colour. The array is shared: not to be written.
	 *
	 * @param colour 0-15, read only for insulated wire; -1 for no colour
	 */
	public int[] lanes(int colour) {
		return switch (this) {
			case RED_ALLOY, ARRAY -> REDSTONE_LANE;
			case INSULATED -> INSULATED_LANES[colour];
			case CABLE, BUS -> COLOUR_LANES;
			case BLUE_ALLOY, RIBBON -> NO_LANE;
		};
	}

	/** The channels a wire of this kind carries, as a mask (bit = channel). */
	public int channels(int colour) {
		int channels = 0;
		for (int lane : lanes(colour)) {
			channels |= lane;
		}
		return channels;
	}
}
