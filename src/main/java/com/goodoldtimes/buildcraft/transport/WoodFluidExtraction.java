package com.goodoldtimes.buildcraft.transport;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjSide;

/**
 * The wooden waterproof pipe, free of any game class: MJ from an engine buys a pulling credit, and
 * while it has credit the pipe drains the container on its source face into its own section of
 * that face, at most its flow per tick.
 *
 * @param <L> the caller's liquid, as in {@link FluidPipeRule}
 */
public final class WoodFluidExtraction<L> {
	/** Liquid units of credit one MJ buys. */
	public static final int UNITS_PER_MJ = 1000;
	/** Credit is bought only while it is at most this, so it never passes twice this. */
	public static final int CREDIT_LIMIT = 1000;

	/** The container the pipe drains. */
	public interface Source<L> {
		/** The liquid it holds, or null when it holds none. */
		L liquid();

		/**
		 * Takes up to {@code units} out.
		 *
		 * @param doDrain false only asks: nothing changes
		 * @return the units taken (or that would be taken)
		 */
		int drain(int units, boolean doDrain);
	}

	private final MjBuffer buffer = PipeKind.WOODEN_WATERPROOF_PIPE.newBuffer();
	private final FluidPipeRule<L> pipe;
	private int credit;

	/** @param pipe the wooden pipe's own liquid rule; this rule ticks it */
	public WoodFluidExtraction(FluidPipeRule<L> pipe) {
		this.pipe = pipe;
	}

	/**
	 * One server tick, in this order: the MJ store (its work buys credit), the pipe's liquid, then
	 * the pull from the source.
	 *
	 * @param sourceFace the face the pipe pulls from, or null when it points nowhere
	 * @param source     the container on that face, or null when there is none to drain; null
	 *                   also stops the MJ from buying credit. The original's list of blocks the
	 *                   wooden pipe may not drain is empty in the pack, so the rule takes no such
	 *                   list: a caller that ever needs one answers null for those blocks
	 */
	public void tick(long worldTime, MjSide sourceFace, Source<L> source, FluidPipeRule.Outlet<L> outlet) {
		boolean drainable = sourceFace != null && source != null;
		buffer.tick(worldTime, () -> buyCredit(drainable));
		pipe.tick(worldTime, outlet);
		if (credit > 0 && drainable) {
			pull(worldTime, sourceFace, source);
		}
	}

	private void buyCredit(boolean drainable) {
		// With nothing to drain the MJ is left in the store, where the loss takes it.
		if (buffer.stored() > 0 && drainable && credit <= CREDIT_LIMIT) {
			credit += (int) (buffer.use(1, 1, true) * UNITS_PER_MJ);
		}
	}

	private void pull(long worldTime, MjSide sourceFace, Source<L> source) {
		int available = source.drain(Math.min(credit, pipe.flow()), false);
		// The fill marks the source face as an input even when nothing comes, so it never turns into an output.
		int taken = pipe.fill(sourceFace, available, source.liquid(), true, worldTime);
		source.drain(taken, true);
		credit -= taken;
	}

	/** The store an engine feeds. */
	public MjBuffer buffer() {
		return buffer;
	}

	/** Liquid units the pipe may still pull. */
	public int credit() {
		return credit;
	}

	/** For loading: the saved value, as is. */
	public void setCredit(int credit) {
		this.credit = credit;
	}
}
