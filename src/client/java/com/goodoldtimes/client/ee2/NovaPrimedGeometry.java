package com.goodoldtimes.client.ee2;

/** The arithmetic of the white flash of a lit nova. Pure. */
public final class NovaPrimedGeometry {
	/** Ticks each flash lasts, and each pause. */
	private static final int FLASH_TICKS = 5;
	/** The fuse at which the flash starts to be seen. */
	private static final float FLASH_FUSE = 100;
	private static final float STRONGEST_FLASH = 0.8F;
	/** The share of white of the game's strongest white overlay. */
	private static final float FULL_OVERLAY = 0.75F;

	private NovaPrimedGeometry() {
	}

	/** Ticks until the explosion, at this part of the current tick. */
	public static float remaining(int fuse, float partialTick) {
		return fuse - partialTick + 1;
	}

	/** Share of white over the block, 0 to 0.8. */
	public static float flash(int fuse, float partialTick) {
		if (fuse / FLASH_TICKS % 2 != 0) {
			return 0;
		}
		return Math.clamp((1 - remaining(fuse, partialTick) / FLASH_FUSE) * STRONGEST_FLASH, 0, STRONGEST_FLASH);
	}

	/** How far into the game's white overlay a flash is, 0 to 1; it cannot show more than its strongest. */
	public static float overlay(float flash) {
		return Math.min(1, flash / FULL_OVERLAY);
	}
}
