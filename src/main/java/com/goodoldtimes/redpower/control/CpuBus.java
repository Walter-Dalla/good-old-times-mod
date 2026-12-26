package com.goodoldtimes.redpower.control;

/** What the processor asks outside itself. */
public interface CpuBus {
	/** The device that answers this bus address now, or null. The core keeps a device it was given until its next tick and asks again only after a null. */
	Device find(int address);
	/** Memory beyond the first 8 KiB: bank 0-6 is (address >> 13) - 1, offset 0-8191. Answers 0-255; 255 where no memory module is. */
	int readBank(int bank, int offset);
	/** The low 8 bits of value are stored; nothing happens where no memory module is. */
	void writeBank(int bank, int offset, int value);
	/** The halt instruction ran and the core is already halted: the block lights a fire in the cell above it when that cell is air. */
	void fire();
	/** One device as the core sees it; {@code BusDevice::read} and {@code BusDevice::write} fit it. */
	interface Device {
		int read(int register);               // register 0-255; any int may come back and the core never masks it
		void write(int register, int value);  // register 0-255, value 0-255
	}
}
