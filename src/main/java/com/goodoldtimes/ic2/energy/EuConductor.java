package com.goodoldtimes.ic2.energy;

/** A node that passes EU on, losing some on the way: a cable. */
public interface EuConductor extends EuNode {
	/** EU lost per block crossed. */
	double loss();

	/** Energy the insulation absorbs; above it, whoever touches the conductor is shocked. */
	int insulationAbsorption();

	/** Energy at which the insulation breaks. */
	int insulationBreakdown();

	/** Energy at which the conductor itself burns. */
	int conductorBreakdown();

	/** The insulation broke down. */
	void removeInsulation();

	/** The conductor burnt. */
	void removeConductor();
}
