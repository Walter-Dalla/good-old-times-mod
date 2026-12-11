package com.goodoldtimes.core;

/** Registration of what the recreated mods share: items, tags and the creative tab. */
public final class Core {
	private Core() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}, before any recreated mod registers. */
	public static void register() {
		CoreItems.init();
		CoreCreativeTab.register();
	}
}
