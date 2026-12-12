package com.goodoldtimes.buildcraft;

/** Registration of BuildCraft: the fluids of BuildCraft Energy ({@link BuildCraftFluids}). */
public final class BuildCraft {
	private BuildCraft() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		BuildCraftFluids.register();
	}
}
