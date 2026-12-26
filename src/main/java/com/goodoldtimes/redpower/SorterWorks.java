package com.goodoldtimes.redpower;

/** The works of the filter, the item detector and the regulator, which do nothing yet. */
final class SorterWorks {
	private SorterWorks() {
	}

	static MachineWork of(MachineKind kind) {
		return MachineWork.IDLE;
	}
}
