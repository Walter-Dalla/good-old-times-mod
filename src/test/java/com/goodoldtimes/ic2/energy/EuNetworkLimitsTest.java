package com.goodoldtimes.ic2.energy;

import static com.goodoldtimes.ic2.energy.EuFakes.at;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ic2.energy.EuFakes.Cable;
import com.goodoldtimes.ic2.energy.EuFakes.Grid;
import com.goodoldtimes.ic2.energy.EuFakes.Shocks;
import com.goodoldtimes.ic2.energy.EuFakes.Sink;
import com.goodoldtimes.ic2.energy.EuFakes.Source;

/** What a delivery does to the cables of its path: shock, broken insulation, burnt conductor. */
class EuNetworkLimitsTest {
	private final Grid grid = new Grid();
	private final Shocks shocks = new Shocks();
	private final EuNetwork network = new EuNetwork(grid, shocks);

	/** Source at x = 0, the cables from x = 1 on, a sink after the last one. */
	private List<Cable> path(int output, CableType... types) {
		grid.put(at(0), new Source(output));
		List<Cable> cables = new ArrayList<>();
		for (int i = 0; i < types.length; i++) {
			cables.add(grid.put(at(i + 1), new Cable(types[i])));
		}
		grid.put(at(types.length + 1), new Sink());
		return cables;
	}

	@Test
	void tinCableShocksAndBurnsAt32() {
		Cable cable = path(32, CableType.ULTRA_LOW_CURRENT_CABLE).get(0);

		network.emit(at(0), 32);

		assertEquals(List.of(Map.of(at(1), 29)), shocks.calls);
		assertEquals(1, cable.conductorRemovals);
		assertEquals(0, cable.insulationRemovals);
	}

	@Test
	void bareCopperShocksButHolds32() {
		Cable cable = path(32, CableType.UNINSULATED_COPPER_CABLE).get(0);

		network.emit(at(0), 32);

		assertEquals(List.of(Map.of(at(1), 24)), shocks.calls);
		assertEquals(0, cable.conductorRemovals);
	}

	@Test
	void insulatedCopperCarries32Safely() {
		Cable cable = path(32, CableType.COPPER_CABLE).get(0);

		network.emit(at(0), 32);

		assertEquals(List.of(), shocks.calls);
		assertEquals(0, cable.conductorRemovals);
		assertEquals(0, cable.insulationRemovals);
	}

	@Test
	void insulatedCopperBurnsAt128() {
		Cable cable = path(128, CableType.COPPER_CABLE).get(0);

		network.emit(at(0), 128);

		assertEquals(List.of(Map.of(at(1), 96)), shocks.calls);
		assertEquals(1, cable.conductorRemovals);
	}

	@Test
	void onlyTheUnderInsulatedCablesOfAMixedPathAreListed() {
		List<Cable> cables = path(32, CableType.COPPER_CABLE, CableType.UNINSULATED_COPPER_CABLE);

		network.emit(at(0), 32);

		// 32 is not above the 32 the insulated cable absorbs.
		assertEquals(List.of(Map.of(at(2), 24)), shocks.calls);
		assertEquals(0, cables.get(0).conductorRemovals);
		assertEquals(0, cables.get(1).conductorRemovals);
	}

	@Test
	void energyAtTheInsulationBreakdownStripsTheInsulation() {
		Cable cable = path(10000, CableType.INSULATED_HV_CABLE).get(0);

		network.emit(at(0), CableType.INSULATION_BREAKDOWN);

		assertEquals(List.of(Map.of(at(1), 9001 - 128)), shocks.calls);
		assertEquals(1, cable.insulationRemovals);
		assertEquals(1, cable.conductorRemovals);
	}
}
