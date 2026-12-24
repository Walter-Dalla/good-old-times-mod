package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.wirelessredstone.ether.Ether;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * What a wireless block entity calls, and what it implements, to be in the ether. The ether knows it
 * as a position and looks the block entity up each time, so nothing outlives an unload.
 *
 * <p>A block entity gives four notices:
 * <ul>
 * <li><b>placed</b>, or tuned to a frequency: {@link #addTransmitter} or {@link #addReceiver};
 * <li><b>loaded</b>, from {@code setLevel}: {@link #loaded}, and nothing else. It runs inside the
 * load of the chunk, where asking the level for a chunk stops the server for good; {@code loaded}
 * only takes note, and the work is done at the end of the tick;
 * <li><b>unloaded</b>: nothing. A transmitter in an unloaded area goes on transmitting. In
 * particular {@code setRemoved}, and Fabric's {@code BLOCK_ENTITY_UNLOAD}, come both when the block
 * breaks and when its chunk unloads: neither may take the node out;
 * <li><b>removed</b>, or tuned to another frequency: {@link #removeTransmitter} or
 * {@link #removeReceiver}. The hook is {@code preRemoveSideEffects}, which comes only when the block
 * really leaves.
 * </ul>
 *
 * <p>On frequency 0, which is none, every call does nothing.
 */
public final class WirelessNode {
	/** A block entity of the ether; implemented through {@link Transmitter} or {@link Receiver}. */
	public interface Tuned {
		/** The frequency it is tuned to, 0 for none. */
		int frequency();
	}

	/** A block entity that transmits. */
	public interface Transmitter extends Tuned {
		/** Whether its redstone input is on: what it transmits when it enters the ether again. */
		boolean transmits();
	}

	/** A block entity that receives. */
	public interface Receiver extends Tuned {
		/**
		 * Told the state of its frequency: when it registers, after it loads, and at each change. It
		 * may come twice with the same state, and may change blocks.
		 */
		void frequencyChanged(boolean on);
	}

	private WirelessNode() {
	}

	/** Puts a transmitter, off, in the ether. */
	public static void addTransmitter(ServerLevel level, BlockPos pos, int frequency) {
		setTransmitter(level, pos, frequency, false);
	}

	/** Turns a transmitter on or off. */
	public static void setTransmitter(ServerLevel level, BlockPos pos, int frequency, boolean on) {
		if (frequency != Ether.NO_FREQUENCY) {
			EtherState.get(level.getServer()).setTransmitter(frequency, EtherState.node(level, pos), on);
		}
	}

	/** Takes a transmitter out of the ether. */
	public static void removeTransmitter(ServerLevel level, BlockPos pos, int frequency) {
		if (frequency != Ether.NO_FREQUENCY) {
			EtherState.get(level.getServer()).removeTransmitter(frequency, EtherState.node(level, pos));
		}
	}

	/** Registers a receiver, which is told the present state of the frequency. */
	public static void addReceiver(ServerLevel level, BlockPos pos, int frequency) {
		EtherState.get(level.getServer()).ether().addReceiver(frequency, EtherState.node(level, pos));
	}

	/** Takes a receiver out of the ether. */
	public static void removeReceiver(ServerLevel level, BlockPos pos, int frequency) {
		EtherState.get(level.getServer()).ether().removeReceiver(frequency, EtherState.node(level, pos));
	}

	/**
	 * Takes note that a block entity loaded. At the end of the tick a receiver is registered again and
	 * told the state of its frequency, and a transmitter confirms its entry with {@link Transmitter#transmits}.
	 *
	 * @param receiver whether it is a {@link Receiver}, and not a {@link Transmitter}
	 */
	public static void loaded(ServerLevel level, BlockPos pos, int frequency, boolean receiver) {
		if (frequency != Ether.NO_FREQUENCY) {
			WirelessWorld.queueLoaded(EtherState.node(level, pos), frequency, receiver);
		}
	}

	/** Whether anything, in any dimension, transmits on the frequency. */
	public static boolean isOn(MinecraftServer server, int frequency) {
		return EtherState.get(server).ether().isOn(frequency);
	}
}
