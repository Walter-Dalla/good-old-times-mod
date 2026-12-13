package com.goodoldtimes.buildcraft.transport;

import com.goodoldtimes.buildcraft.energy.MjBuffer;

/**
 * How the wooden item pipe pulls items with MJ, free of any game class. The pipe works on every
 * tick its store holds the activation minimum (1 MJ): it takes, from the first slot of the
 * source that is not empty, as many items as the smaller of that stack and the MJ held, and
 * uses that MJ. Its store then loses 64 MJ in the same tick, so nothing is kept for later.
 */
public final class WoodExtraction {
	private WoodExtraction() {
	}

	/**
	 * One tick of the pipe's store, with the pull as its work.
	 *
	 * @param store  the pipe's store, from {@code PipeKind.WOODEN_TRANSPORT_PIPE.newBuffer()}
	 * @param source the block the pipe points at, or null when it points at nothing it can pull
	 *               from (then the store only loses)
	 * @return what was taken, or null when nothing was
	 */
	public static <T> T tick(MjBuffer store, long worldTime, Source<T> source) {
		Object[] taken = new Object[1];
		store.tick(worldTime, () -> {
			if (source != null) {
				taken[0] = work(store, source);
			}
		});
		@SuppressWarnings("unchecked")
		T result = (T) taken[0];
		return result;
	}

	/**
	 * One pull: as many items as the smaller of the first stack and the MJ held (whole items;
	 * a fraction of MJ above them is used too). A source with nothing to give uses no MJ.
	 *
	 * @return what was taken, or null when nothing was
	 */
	public static <T> T work(MjBuffer store, Source<T> source) {
		int available = source.firstStack();
		if (available <= 0) {
			return null;
		}
		int count = (int) store.use(1, available, true);
		if (count <= 0) {
			return null;
		}
		return source.take(count);
	}

	/** The block the wooden pipe pulls from, seen from the pipe's side. */
	public interface Source<T> {
		/** How many items the first slot that is not empty holds; 0 when every slot is empty. */
		int firstStack();

		/** Takes {@code count} items from that slot. */
		T take(int count);
	}
}
