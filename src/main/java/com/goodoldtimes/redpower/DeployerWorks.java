package com.goodoldtimes.redpower;

/** The works of the deployer, the igniter and the assembler, which do nothing yet. */
final class DeployerWorks {
	private DeployerWorks() {
	}

	static MachineWork of(MachineKind kind) {
		return MachineWork.IDLE;
	}
}
