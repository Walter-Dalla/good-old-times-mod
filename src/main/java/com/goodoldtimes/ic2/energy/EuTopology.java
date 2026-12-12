package com.goodoldtimes.ic2.energy;

/** Where the network looks for nodes. The world side answers from the loaded blocks. */
public interface EuTopology {
	/** The node at {@code pos}, or {@code null} when there is none. */
	EuNode at(EuPos pos);
}
