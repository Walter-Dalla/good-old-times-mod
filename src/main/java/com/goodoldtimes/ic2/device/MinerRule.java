package com.goodoldtimes.ic2.device;

import com.goodoldtimes.ic2.device.MinerSite.Drill;
import com.goodoldtimes.ic2.device.MinerSite.Kind;
import com.goodoldtimes.ic2.device.MinerSite.PipeSlot;

/**
 * The miner: one tick of its work on a {@link MinerSite}. The spec is the "Minerador" section of
 * {@code docs/modpack/industrialcraft-2-mineracao.md}.
 */
public final class MinerRule {
	/** EU the miner holds at most. */
	public static final int CAPACITY = 1000;
	/** Largest packet the miner takes; above it the miner blows up. */
	public static final int MAX_INPUT = 32;
	/** Tier of the charge slot: the lapotron crystal is refused (pack config). */
	public static final int CHARGE_TIER = 1;
	/** Energy the miner needs above to work. */
	public static final int WORK_THRESHOLD = 100;
	/** Ticker value at which the target block is mined. */
	public static final int MINE_TICKS = 200;
	/** Ticks of withdrawing per pipe piece pulled up. */
	public static final int WITHDRAW_TICKS = 20;
	/** Drill charge spent per block mined. */
	public static final int DRILL_USE = 50;
	public static final int DIAMOND_DRILL_USE = 80;
	/** Tier at which the working miner charges the scanner and the drill from its own energy. */
	public static final int SCANNER_CHARGE_TIER = 2;
	public static final int DRILL_CHARGE_TIER = 1;
	/**
	 * Value of {@link #targetY()} when there is no target. Not -1 as in 1.2.5, whose world started at
	 * y 0: here the shaft goes below 0.
	 */
	public static final int NO_TARGET = Integer.MIN_VALUE;

	private int energy;
	private int targetX;
	private int targetY = NO_TARGET;
	private int targetZ;
	private int ticker;
	private String stuckOn;
	private boolean active;

	public int energy() {
		return energy;
	}

	public void setEnergy(int energy) {
		this.energy = energy;
	}

	public int targetX() {
		return targetX;
	}

	public int targetY() {
		return targetY;
	}

	public int targetZ() {
		return targetZ;
	}

	public boolean hasTarget() {
		return targetY != NO_TARGET;
	}

	public void setTarget(int x, int y, int z) {
		targetX = x;
		targetY = y;
		targetZ = z;
	}

	/** The mining ticker; negative while stuck. */
	public int ticker() {
		return ticker;
	}

	public void setTicker(int ticker) {
		this.ticker = ticker;
	}

	/** Name of the block the miner is stuck on; null when it never got stuck since the last mined block. */
	public String stuckOn() {
		return stuckOn;
	}

	public void setStuckOn(String stuckOn) {
		this.stuckOn = stuckOn;
	}

	public boolean stuck() {
		return ticker < 0;
	}

	/** Whether the block shows active: the miner was working at the end of its last tick. */
	public boolean active() {
		return active;
	}

	/** Whether the energy net may send a packet: room for a whole packet. */
	public boolean demandsEnergy() {
		return energy <= CAPACITY - MAX_INPUT;
	}

	/** Adds a packet of at most {@link #MAX_INPUT}; answers the part that did not fit. */
	public int inject(int amount) {
		energy += amount;
		if (energy > CAPACITY) {
			int left = energy - CAPACITY;
			energy = CAPACITY;
			return left;
		}
		return 0;
	}

	/** Pipes, a mining drill or a diamond drill in place, and not stuck. */
	public boolean canOperate(MinerSite site) {
		Drill drill = site.drill();
		return site.pipeSlot() == PipeSlot.PIPE && (drill == Drill.MINING || drill == Drill.DIAMOND) && !stuck();
	}

	public boolean operating(MinerSite site) {
		return energy > WORK_THRESHOLD && canOperate(site);
	}

	/**
	 * One game tick.
	 *
	 * @return the 1.95b "save me" flag: a draw from the charge slot, a mined block, a block put back
	 *         from the pipe slot, or a change of the working state. As in 1.95b, the work step
	 *         overwrites the draw's flag, so a tick that draws and then works without mining
	 *         answers false; the world side marks the block entity changed on its own slot edits.
	 */
	public boolean tick(MinerSite site) {
		boolean wasOperating = operating(site);
		if (wasOperating) {
			energy--;
			energy -= site.chargeScanner(energy, SCANNER_CHARGE_TIER);
			Drill drill = site.drill();
			if (drill == Drill.MINING || drill == Drill.DIAMOND) {
				energy -= site.chargeDrill(energy, DRILL_CHARGE_TIER);
			}
		}
		boolean changed = false;
		if (energy <= CAPACITY) {
			int drawn = site.drawFromChargeSlot(CAPACITY - energy);
			energy += drawn;
			changed = drawn > 0;
		}
		if (wasOperating) {
			// 1.95b overwrote the charge-slot flag here, not combined it.
			changed = mine(site);
		} else if (site.drill() == Drill.NONE) {
			if (energy >= 2 && canWithdraw(site)) {
				targetY = NO_TARGET;
				ticker++;
				energy -= 2;
				if (ticker >= WITHDRAW_TICKS) {
					ticker = 0;
					changed = withdrawPipe(site);
				}
			} else if (stuck()) {
				ticker = 0;
			}
		}
		active = operating(site);
		return changed || wasOperating != active;
	}

	/** One tick of work on the target; true when a block was mined. */
	private boolean mine(MinerSite site) {
		if (!hasTarget()) {
			acquireTarget(site);
			return false;
		}
		if (!canReachTarget(site, targetX, targetY, targetZ)) {
			int dx = targetX - site.x();
			int dz = targetZ - site.z();
			if (Math.abs(dx) > Math.abs(dz)) {
				targetX -= Integer.signum(dx);
			} else {
				targetZ -= dz > 0 ? 1 : -1;
			}
			return false;
		}
		Kind kind = site.kind(targetX, targetY, targetZ);
		if (canMine(site, kind)) {
			stuckOn = null;
			ticker++;
			energy--;
			if (site.drill() == Drill.DIAMOND) {
				ticker += 3;
				energy -= 14;
			}
			if (ticker >= MINE_TICKS) {
				ticker = 0;
				mineBlock(site);
				return true;
			}
			return false;
		}
		if (kind.fluid() && site.pumpBeside()) {
			return false;
		}
		ticker = -1;
		stuckOn = site.name(targetX, targetY, targetZ);
		return false;
	}

	private void mineBlock(MinerSite site) {
		Drill drill = site.drill();
		if (drill == Drill.MINING) {
			site.useDrill(DRILL_USE);
		} else if (drill == Drill.DIAMOND) {
			site.useDrill(DIAMOND_DRILL_USE);
		}
		Kind kind = site.kind(targetX, targetY, targetZ);
		boolean removed;
		if (kind == Kind.AIR || kind == Kind.WATER_FLOWING || kind == Kind.LAVA_FLOWING) {
			removed = false;
		} else if (kind == Kind.WATER_SOURCE || kind == Kind.LAVA_SOURCE) {
			site.usePump(kind);
			site.clear(targetX, targetY, targetZ);
			removed = true;
		} else {
			site.breakBlock(targetX, targetY, targetZ);
			removed = true;
		}
		if (removed) {
			energy -= 2 * (site.y() - targetY);
		}
		if (targetX == site.x() && targetZ == site.z()) {
			site.placePipe(targetX, targetY, targetZ);
			site.takePipe();
			energy -= 10;
		}
		updateTip(site, targetY);
		targetY = NO_TARGET;
	}

	/**
	 * Pulls up the lowest piece; true only when a block from the pipe slot went in its place. As in
	 * 1.95b, pulling a piece with nothing put back answers false: the slot is unchanged and the
	 * world records its own block changes.
	 */
	private boolean withdrawPipe(MinerSite site) {
		int y = pipeTip(site);
		if (site.kind(site.x(), y, site.z()) != Kind.AIR) {
			site.breakBlock(site.x(), y, site.z());
		}
		boolean putBack = site.pipeSlot() == PipeSlot.BLOCK;
		if (putBack) {
			site.placeFromPipeSlot(site.x(), y, site.z());
		}
		updateTip(site, y + 1);
		return putBack;
	}

	/** Pipes from under the miner down to {@code low}, the tip at {@code low}. */
	private static void updateTip(MinerSite site, int low) {
		if (low == site.y()) {
			return;
		}
		for (int y = site.y() - 1; y > low; y--) {
			if (site.kind(site.x(), y, site.z()) != Kind.PIPE) {
				site.placePipe(site.x(), y, site.z());
			}
		}
		site.placeTip(site.x(), low, site.z());
	}

	/** The height of the lowest pipe piece under the miner; the miner's own height with none. */
	public static int pipeTip(MinerSite site) {
		int y = site.y();
		while (site.kind(site.x(), y - 1, site.z()).pipe()) {
			y--;
		}
		return y;
	}

	private static boolean canWithdraw(MinerSite site) {
		return site.kind(site.x(), site.y() - 1, site.z()).pipe();
	}

	/**
	 * With pipe under the miner and a scanner that pays its layer scan: the first block of the tip's
	 * layer, x then z ascending within the scanner's range, that is an ore the drill can mine or a
	 * lava source while a pump stands beside. Otherwise the block under the tip.
	 */
	private void acquireTarget(MinerSite site) {
		int y = pipeTip(site);
		if (y < site.y()) {
			int range = site.startLayerScan();
			if (range > 0) {
				boolean pump = site.pumpBeside();
				for (int x = site.x() - range; x <= site.x() + range; x++) {
					for (int z = site.z() - range; z <= site.z() + range; z++) {
						Kind kind = site.kind(x, y, z);
						if (site.oreValue(x, y, z) > 0 && canMine(site, kind) || pump && kind == Kind.LAVA_SOURCE) {
							setTarget(x, y, z);
							return;
						}
					}
				}
			}
		}
		setTarget(site.x(), y - 1, site.z());
	}

	/** Whether the walk from the target to the pipe column, in the target's layer, is open. */
	static boolean canReachTarget(MinerSite site, int x, int y, int z) {
		boolean first = true;
		while (x != site.x() || z != site.z()) {
			if (!first && !canPass(site.kind(x, y, z))) {
				return false;
			}
			first = false;
			int dx = x - site.x();
			int dz = z - site.z();
			if (Math.abs(dx) > Math.abs(dz)) {
				x -= Integer.signum(dx);
			} else {
				z -= dz > 0 ? 1 : -1;
			}
		}
		return true;
	}

	private static boolean canPass(Kind kind) {
		return kind == Kind.AIR || kind.fluid() || kind.pipe();
	}

	/** Whether the drill in the slot can take a block of this kind. */
	public static boolean canMine(MinerSite site, Kind kind) {
		return switch (kind) {
			case AIR, MINABLE -> true;
			case PIPE, TIP, NOT_MINABLE, UNBREAKABLE -> false;
			case WATER_SOURCE, WATER_FLOWING, LAVA_SOURCE, LAVA_FLOWING -> site.pumpReady();
		};
	}
}
