package com.goodoldtimes.redpower.machine;

/** Which tubes join, and where an item goes. No Minecraft class. */
public final class TubeRouter {
	/** The class of an unpainted tube and of every machine; a tube painted with colour n, 1-16, has class n. */
	public static final int PLAIN = 0;
	/** The class of an accelerator. */
	public static final int ACCELERATOR = 17;
	/** The class of an unpainted magtube; one painted with colour n has 18 + n. */
	public static final int MAGTUBE = 18;
	private static final int LAST = MAGTUBE + 16;

	private TubeRouter() {
	}

	/** Whether ports of these two classes join, in either order. */
	public static boolean compatible(int a, int b) {
		int low = Math.min(a, b);
		int high = Math.max(a, b);
		if (low == high || high == ACCELERATOR) {
			return true;
		}
		return high < ACCELERATOR ? low == PLAIN : low >= ACCELERATOR && low <= MAGTUBE && high <= LAST;
	}
}
