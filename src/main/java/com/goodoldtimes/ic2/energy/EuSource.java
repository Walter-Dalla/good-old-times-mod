package com.goodoldtimes.ic2.energy;

/** A node that emits EU into the network. */
public interface EuSource extends EuNode {
	/**
	 * The largest packet this source sends. It also bounds discovery: a path whose loss would
	 * reach it is never walked.
	 */
	int maxOutput();
}
