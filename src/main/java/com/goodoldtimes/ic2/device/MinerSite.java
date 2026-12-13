package com.goodoldtimes.ic2.device;

/**
 * What the miner's rule asks the world: the blocks around the shaft, the miner's slots and the
 * pumps beside it ({@code docs/modpack/industrialcraft-2-mineracao.md} § Minerador).
 */
public interface MinerSite {
	/** What a block is, for the miner. */
	enum Kind {
		AIR,
		/** A mining pipe. */
		PIPE,
		/** The lowest piece of the pipe. */
		TIP,
		WATER_SOURCE,
		WATER_FLOWING,
		LAVA_SOURCE,
		LAVA_FLOWING,
		/**
		 * Any other block the drill in the slot can take: one that needs no tool, a cobweb, or one
		 * the drill is the correct tool for.
		 */
		MINABLE,
		/** Any other breakable block the drill in the slot cannot take. */
		NOT_MINABLE,
		/** A block no tool breaks (bedrock and the like). */
		UNBREAKABLE;

		public boolean water() {
			return this == WATER_SOURCE || this == WATER_FLOWING;
		}

		public boolean lava() {
			return this == LAVA_SOURCE || this == LAVA_FLOWING;
		}

		public boolean fluid() {
			return water() || lava();
		}

		public boolean pipe() {
			return this == PIPE || this == TIP;
		}
	}

	/** What the drill slot holds. */
	enum Drill {
		NONE,
		/** The mining drill. */
		MINING,
		/** The diamond drill. */
		DIAMOND,
		/** Anything else. */
		OTHER
	}

	/** What the pipe slot holds. */
	enum PipeSlot {
		NONE,
		/** Mining pipes. */
		PIPE,
		/** A block item other than the pipe, put back when the pipe is pulled up. */
		BLOCK,
		/** Anything else. */
		OTHER
	}

	/** The miner's own position. */
	int x();

	int y();

	int z();

	/** The block's kind; outside the level's height, {@link Kind#UNBREAKABLE}. */
	Kind kind(int x, int y, int z);

	/** The block's display name, kept while the miner is stuck on it. */
	String name(int x, int y, int z);

	/** The scanner value of the block ({@link com.goodoldtimes.ic2.item.ScannerRule.Ore}); 0 for none. */
	int oreValue(int x, int y, int z);

	/** Removes the block; what it drops goes to the inventories beside the miner, the rest on the ground. */
	void breakBlock(int x, int y, int z);

	/** Removes the block with no drops (a fluid source a pump took). */
	void clear(int x, int y, int z);

	void placePipe(int x, int y, int z);

	void placeTip(int x, int y, int z);

	Drill drill();

	PipeSlot pipeSlot();

	/** Takes one item from the pipe slot. */
	void takePipe();

	/** Places one block of the pipe slot's block item and takes it from the slot. */
	void placeFromPipeSlot(int x, int y, int z);

	/** The drill in the slot spends {@code eu} of its charge (as much as it has). */
	void useDrill(int eu);

	/** EU moved from the charge slot into the miner, at most {@code room}. */
	int drawFromChargeSlot(int room);

	/** EU moved from the miner into the scanner in its slot, as an electric item charge at {@code tier}; 0 with no scanner. */
	int chargeScanner(int amount, int tier);

	/** EU moved from the miner into the drill in its slot, as an electric item charge at {@code tier}; 0 with no drill. */
	int chargeDrill(int amount, int tier);

	/**
	 * The scanner in its slot pays one layer scan (its {@code ScannerRule.Scanner.cost()}) and the
	 * answer is its range ({@code range()}); 0 with no scanner or when its charge cannot pay.
	 */
	int startLayerScan();

	/** Whether a pump beside the miner (six sides) can take fluid now ({@code PumpRule.canHarvest}). */
	boolean pumpReady();

	/** Whether any pump stands beside the miner (six sides). */
	boolean pumpBeside();

	/**
	 * The first pump beside the miner that can take fluid takes a source of the fluid of
	 * {@code source}, {@link Kind#WATER_SOURCE} or {@link Kind#LAVA_SOURCE} ({@code PumpRule.pumpThis}).
	 */
	void usePump(Kind source);
}
