package com.goodoldtimes.ic2.generator;

/** Where a wind mill stands, as the world side sees it. */
public interface WindSite {
	/** The mill's height. */
	int y();

	/**
	 * The non-air blocks in the box 9 wide, 7 high (2 below to 4 above) and 9 deep centred on the
	 * mill, minus 1 for the mill itself; asked on the first tick and then every 1024 ticks.
	 */
	int obstruction();

	boolean thundering();

	boolean raining();
}
