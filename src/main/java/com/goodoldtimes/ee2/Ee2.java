package com.goodoldtimes.ee2;

import com.goodoldtimes.ee2.energy.TimeFactor;

/** Registration of Equivalent Exchange 2: its components and sounds, then one class per area. */
public final class Ee2 {
	private Ee2() {
	}

	/** Called once from {@code GoodOldTimes.onInitialize}. */
	public static void register() {
		Ee2Components.register();
		Ee2Sounds.register();
		Ee2Materials.register();
		Ee2Emc.register();
		Ee2Klein.register();
		Ee2Power.register();
		Ee2Passive.register();
		Ee2Tablet.register();
		Ee2Stone.register();
		Ee2Chest.register();
		Ee2Bag.register();
		TimeFactor.register();
		Ee2Energy.register();
		Ee2Machines.register();
		Ee2Pedestal.register();
		Ee2Torch.register();
		Ee2Nova.register();
		Ee2Tools.register();
		Ee2Armor.register();
		Ee2Elements.register();
		Ee2Rings.register();
		Ee2Devices.register();
	}
}
