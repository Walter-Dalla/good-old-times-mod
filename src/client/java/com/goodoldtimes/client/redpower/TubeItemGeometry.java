package com.goodoldtimes.client.redpower;

import java.util.Random;

/**
 * How the items in a tube are laid around the line they travel on, in blocks, as 1.2.5 drew an item on the ground with no
 * age. No Minecraft class.
 */
final class TubeItemGeometry {
	/** How far below the line the middle of a block is. */
	private static final float BLOCK_DROP = 0.025F;
	/** How far above it the middle of a block that is drawn flat is. */
	private static final float FLAT_BLOCK_RISE = 0.1F;
	/** The farthest a copy goes along each axis. */
	private static final float BLOCK_SCATTER = 0.2F;
	private static final float FLAT_SCATTER = 0.15F;
	private static final long SCATTER_SEED = 187L;

	/** From the place of the stack to the one of a copy of it. */
	record Offset(float x, float y, float z) {
	}

	private TubeItemGeometry() {
	}

	/** How many copies a stack shows. */
	static int copies(int count) {
		return count > 20 ? 4 : count > 5 ? 3 : count > 1 ? 2 : 1;
	}

	/**
	 * From the line to the middle of an item.
	 *
	 * @param flat whether it is drawn as a picture
	 * @param block whether 1.2.5 had it as a block; it matters only to a flat one
	 */
	static float rise(boolean flat, boolean block) {
		if (!flat) {
			return -BLOCK_DROP;
		}
		return block ? FLAT_BLOCK_RISE : 0;
	}

	/** Where each copy goes, the first in its place; the same in every frame. */
	static Offset[] scatter(int copies, boolean flat) {
		float farthest = flat ? FLAT_SCATTER : BLOCK_SCATTER;
		Random random = new Random(SCATTER_SEED);
		Offset[] offsets = new Offset[copies];
		offsets[0] = new Offset(0, 0, 0);
		for (int copy = 1; copy < copies; copy++) {
			offsets[copy] = new Offset(offset(random, farthest), offset(random, farthest), offset(random, farthest));
		}
		return offsets;
	}

	private static float offset(Random random, float farthest) {
		return (random.nextFloat() * 2.0F - 1.0F) * farthest;
	}
}
