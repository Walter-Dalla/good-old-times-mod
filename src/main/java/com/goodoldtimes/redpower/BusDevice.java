package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;

/** A device of the computer's bus. Never null from the lookup for a block that is one; runs on the server thread. */
public interface BusDevice {
	BlockApiLookup<BusDevice, Void> LOOKUP = BlockApiLookup.get(GoodOldTimes.id("redbus"), BusDevice.class, Void.class);
	int address();                     // 0-255
	void address(int address);         // saved by the device
	int read(int register);            // register 0-255; any int may come back and no reader masks it: the monitor answers -128 to 127 for a screen cell, and the processor depends on the sign
	void write(int register, int value);   // register 0-255, value 0-255
}
