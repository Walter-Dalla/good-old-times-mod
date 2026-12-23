package com.goodoldtimes.core;

/** Registration of what the recreated mods share: blocks, items, tags, the creative tab and the hand refill. */
public final class Core {
	private Core() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}, before any recreated mod registers. */
	public static void register() {
		CoreBlocks.init();
		CoreItems.init();
		CoreCreativeTab.register();
		HandRefill.register();
	}
}
