package com.goodoldtimes.ic2.energy;

import java.util.Map;

/** What the network reports back to the world. */
public interface EuListener {
	/**
	 * One call per delivery that passes the insulation of its path.
	 *
	 * @param excess for each conductor of the path whose insulation absorption is below the
	 *               delivered energy, the difference; the world side shocks each living thing by
	 *               the largest difference among the conductors it stands next to
	 */
	void shock(Map<EuPos, Integer> excess);
}
