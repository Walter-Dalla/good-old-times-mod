package com.goodoldtimes.client.enderstorage;

import java.util.BitSet;

import com.goodoldtimes.enderstorage.EnderFrequency;
import com.goodoldtimes.enderstorage.EnderOpenPayload;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * The frequencies the server says are open (someone has a chest or a pouch of that frequency open),
 * as the pouch item shows them: an open bag while its frequency is open. Filled by
 * {@link EnderOpenPayload} and emptied on leaving the server ({@link EnderStorageClient} wires
 * both). Read and written on the client thread: Fabric runs play payload handlers there.
 */
public final class EnderOpenFrequencies {
	private static final BitSet OPEN = new BitSet(EnderFrequency.MAX + 1);

	private EnderOpenFrequencies() {
	}

	static void receive(EnderOpenPayload payload, ClientPlayNetworking.Context context) {
		OPEN.set(EnderFrequency.masked(payload.frequency()), payload.open());
	}

	static void clear() {
		OPEN.clear();
	}

	/** Whether {@code frequency} is open, as last told by the server. */
	public static boolean isOpen(int frequency) {
		return OPEN.get(EnderFrequency.masked(frequency));
	}
}
