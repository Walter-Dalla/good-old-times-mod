package com.goodoldtimes.ee2;

import java.util.function.IntUnaryOperator;

import com.goodoldtimes.ee2.nova.BlastRule;

/** The two novas: how large they explode and how long they burn. Pure; spec: docs/modpack/equivalent-exchange-2-novas.md. */
public enum NovaLevel {
	CATALYST("catalyst", BlastRule.CATALYST_SIZE, 120),
	CATACLYSM("cataclysm", BlastRule.CATACLYSM_SIZE, 160);

	private final String id;
	private final float size;
	private final int fuse;

	NovaLevel(String id, float size, int fuse) {
		this.id = id;
		this.size = size;
		this.fuse = fuse;
	}

	/** The name it is saved with. */
	public String id() {
		return id;
	}

	/** Size of its explosion. */
	public float size() {
		return size;
	}

	/**
	 * The fuse of one lighting, in ticks: from a quarter of the full one to just under three quarters.
	 *
	 * @param draw gives a random number from 0 up to its argument, without it
	 */
	public int drawFuse(IntUnaryOperator draw) {
		return draw.applyAsInt(fuse / 2) + fuse / 4;
	}

	/** The level saved as {@code id}; an unknown one is the catalyst. */
	public static NovaLevel byId(String id) {
		return id.equals(CATACLYSM.id) ? CATACLYSM : CATALYST;
	}
}
