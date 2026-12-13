package com.goodoldtimes.buildcraft.transport;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjSide;

/**
 * The wooden conductive pipe, free of any game class: the only power pipe an engine feeds. Its MJ
 * store sends, every tick, a slice of what it holds to each joined power pipe, whether or not that
 * pipe asks.
 */
public final class WoodPowerPipeRule {
	/** Above this many MJ stored, the slice is the store / 40 plus 4. */
	public static final float HIGH_BAND = 40.0F;
	/** Above this many MJ stored (and up to {@link #HIGH_BAND}), the slice is the store / 10. */
	public static final float MIDDLE_BAND = 10.0F;

	private static final MjSide[] SIDES = MjSide.values();

	private final MjBuffer buffer = PipeKind.WOODEN_CONDUCTIVE_PIPE.newBuffer();
	private final PowerPipeRule pipe;

	/** @param pipe the wooden pipe's own power rule; this rule ticks it */
	public WoodPowerPipeRule(PowerPipeRule pipe) {
		this.pipe = pipe;
	}

	/**
	 * One server tick, in this order: the MJ store (its loss), the pipe's own power, then a slice
	 * of the store to each neighbour pipe, face by face, the slice worked out again from what is
	 * left before each one.
	 */
	public void tick(long worldTime, PowerPipeRule.Neighbours neighbours) {
		buffer.tick(worldTime);
		pipe.tick(worldTime, neighbours);
		for (MjSide face : SIDES) {
			PowerPipeRule neighbour = neighbours.pipe(face);
			if (neighbour != null) {
				// Below 1 MJ the store gives nothing; the neighbour still receives the zero.
				float sent = buffer.use(1, slice(buffer.stored()), true);
				neighbour.receive(face.opposite(), sent, worldTime);
				pipe.addDisplay(face, sent);
			}
		}
	}

	/** What the store sends one neighbour when it holds {@code stored} MJ. */
	public static float slice(float stored) {
		if (stored > HIGH_BAND) {
			return stored / 40.0F + 4.0F;
		}
		if (stored > MIDDLE_BAND) {
			return stored / 10.0F;
		}
		return 1.0F;
	}

	/** The store an engine feeds. */
	public MjBuffer buffer() {
		return buffer;
	}
}
