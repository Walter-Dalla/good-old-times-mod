package com.goodoldtimes.ic2.device;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.ic2.device.MinerSite.Drill;
import com.goodoldtimes.ic2.device.MinerSite.Kind;
import com.goodoldtimes.ic2.device.MinerSite.PipeSlot;

/** A world for the miner's rule: a grid of block kinds, the slots and the pumps, with a log. */
final class MinerFakes {
	private MinerFakes() {
	}

	/** Below the miner every unset block is minable stone; at its height and above, air. */
	static final class Site implements MinerSite {
		final int x;
		final int y;
		final int z;
		final Map<String, Kind> kinds = new HashMap<>();
		final Map<String, Integer> ores = new HashMap<>();
		final List<String> log = new ArrayList<>();
		Drill drill = Drill.MINING;
		PipeSlot pipeSlot = PipeSlot.PIPE;
		int pipes = 64;
		int drillUsed;
		int chargeSlot;
		int scannerRoom;
		int drillRoom;
		int scanRange;
		int scans;
		boolean pumpReady;
		boolean pumpBeside;

		Site(int x, int y, int z) {
			this.x = x;
			this.y = y;
			this.z = z;
		}

		static String key(int x, int y, int z) {
			return x + "," + y + "," + z;
		}

		Site set(int x, int y, int z, Kind kind) {
			kinds.put(key(x, y, z), kind);
			return this;
		}

		Site ore(int x, int y, int z, int value) {
			ores.put(key(x, y, z), value);
			return this;
		}

		/** Pipe pieces from under the miner down to {@code low}, the tip at {@code low}. */
		Site shaft(int low) {
			for (int py = y - 1; py > low; py--) {
				set(x, py, z, Kind.PIPE);
			}
			return set(x, low, z, Kind.TIP);
		}

		@Override
		public int x() {
			return x;
		}

		@Override
		public int y() {
			return y;
		}

		@Override
		public int z() {
			return z;
		}

		@Override
		public Kind kind(int bx, int by, int bz) {
			return kinds.getOrDefault(key(bx, by, bz), by < y ? Kind.MINABLE : Kind.AIR);
		}

		@Override
		public String name(int bx, int by, int bz) {
			return "block " + key(bx, by, bz);
		}

		@Override
		public int oreValue(int bx, int by, int bz) {
			return ores.getOrDefault(key(bx, by, bz), 0);
		}

		@Override
		public void breakBlock(int bx, int by, int bz) {
			log.add("break " + key(bx, by, bz));
			set(bx, by, bz, Kind.AIR);
		}

		@Override
		public void clear(int bx, int by, int bz) {
			log.add("clear " + key(bx, by, bz));
			set(bx, by, bz, Kind.AIR);
		}

		@Override
		public void placePipe(int bx, int by, int bz) {
			set(bx, by, bz, Kind.PIPE);
		}

		@Override
		public void placeTip(int bx, int by, int bz) {
			set(bx, by, bz, Kind.TIP);
		}

		@Override
		public Drill drill() {
			return drill;
		}

		@Override
		public PipeSlot pipeSlot() {
			return pipes > 0 ? pipeSlot : PipeSlot.NONE;
		}

		@Override
		public void takePipe() {
			pipes--;
		}

		@Override
		public void placeFromPipeSlot(int bx, int by, int bz) {
			log.add("put back " + key(bx, by, bz));
			set(bx, by, bz, Kind.MINABLE);
			pipes--;
		}

		@Override
		public void useDrill(int eu) {
			drillUsed += eu;
		}

		@Override
		public int drawFromChargeSlot(int room) {
			int drawn = Math.min(room, chargeSlot);
			chargeSlot -= drawn;
			return drawn;
		}

		@Override
		public int chargeScanner(int amount, int tier) {
			int moved = Math.max(0, Math.min(amount, scannerRoom));
			scannerRoom -= moved;
			return moved;
		}

		@Override
		public int chargeDrill(int amount, int tier) {
			int moved = Math.max(0, Math.min(amount, drillRoom));
			drillRoom -= moved;
			return moved;
		}

		@Override
		public int startLayerScan() {
			if (scanRange > 0) {
				scans++;
			}
			return scanRange;
		}

		@Override
		public boolean pumpReady() {
			return pumpReady;
		}

		@Override
		public boolean pumpBeside() {
			return pumpBeside;
		}

		@Override
		public void usePump(Kind source) {
			log.add("pump " + source);
		}
	}
}
