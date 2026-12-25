package com.goodoldtimes.redpower;

/** RedPower 2's logic gates. */
public final class RedPowerLogic {
	private RedPowerLogic() {
	}

	public static void register() {
		RedPowerClock.register();
		GatePayloads.register();
	}
}
