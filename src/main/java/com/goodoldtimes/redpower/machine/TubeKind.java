package com.goodoldtimes.redpower.machine;

/** The kinds of tube, one row of parameters each. They join each other and move items alike. No Minecraft class. */
public enum TubeKind {
	PNEUMATIC("pneumatic", 0, false),
	REDSTONE("redstone", 0, true),
	/** So heavy that a search leaves by it only when nothing else will do. */
	RESTRICTION("restriction", 1_000_000, false);

	private final String id;
	private final int weight;
	private final boolean carriesRedstone;

	TubeKind(String id, int weight, boolean carriesRedstone) {
		this.id = id;
		this.weight = weight;
		this.carriesRedstone = carriesRedstone;
	}

	/** The name saved with the world. */
	public String id() {
		return id;
	}

	/** The kind saved under a name; null for a name of no kind. */
	public static TubeKind byId(String id) {
		for (TubeKind kind : values()) {
			if (kind.id.equals(id)) {
				return kind;
			}
		}
		return null;
	}

	/** What a search pays to enter it, by any face and in any mode. */
	public int weight() {
		return weight;
	}

	/** Whether it is also a red alloy wire. */
	public boolean carriesRedstone() {
		return carriesRedstone;
	}
}
