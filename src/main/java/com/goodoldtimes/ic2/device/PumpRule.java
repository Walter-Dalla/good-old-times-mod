package com.goodoldtimes.ic2.device;

/**
 * The pump: its charge, when it can take fluid and where the fluid goes. The spec is the "Bomba"
 * section of {@code docs/modpack/industrialcraft-2-mineracao.md}.
 */
public final class PumpRule {
	/** EU the pump holds at most. */
	public static final int CAPACITY = 200;
	/** Largest packet the pump takes; above it the pump blows up. */
	public static final int MAX_INPUT = 32;
	/** Pump charge at which the pump is ready. */
	public static final int READY = 200;
	/** Lava offered to the geothermal generators beside the pump. */
	public static final int LAVA_OFFER = 3000;
	/** The lava counts as delivered when less than this is left of the offer. */
	public static final int LAVA_DELIVERED_BELOW = 2980;

	/** The two fluids the pump turns into buckets and cells. */
	public enum Fluid {
		WATER,
		LAVA
	}

	/** What the container slot holds. */
	public enum Container {
		/** Nothing the pump can fill. */
		NONE,
		/** An empty bucket. */
		BUCKET,
		/** Empty cells. */
		CELL
	}

	/** What the pump's rule asks the world. */
	public interface Site {
		/** EU moved from the charge slot into the pump, at most {@code room}. */
		int drawFromChargeSlot(int room);

		/** The fluid of the source block right below the pump; null when it is no water or lava source. */
		Fluid sourceBelow();

		/** Removes the source block below. */
		void clearBelow();

		/**
		 * With an empty bucket in the slot and no water or lava source below: the game's bucket picks
		 * up the fluid source below, the filled bucket goes to the adjacent inventories or drops and
		 * the slot empties. False when nothing was picked up.
		 */
		boolean pickUpOtherBelow();

		Container container();

		/** Whether a chest beside the pump holds an empty bucket. */
		boolean bucketInChestBeside();

		/** An empty bucket in a chest beside the pump becomes a bucket of {@code fluid} in place; false with none. */
		boolean fillBucketInChestBeside(Fluid fluid);

		/**
		 * The container of the slot takes {@code fluid}: a bucket becomes a filled bucket, or one cell
		 * of the stack becomes a water or lava cell; the result goes to the adjacent inventories or drops.
		 */
		void fillContainer(Fluid fluid);

		/** Offers lava to the geothermal generators beside the pump, in turn; answers what is left. */
		int offerLava(int amount);
	}

	private int energy;
	private int charge;
	private boolean active;

	public int energy() {
		return energy;
	}

	public void setEnergy(int energy) {
		this.energy = energy;
	}

	/** The pump charge, 0 to {@link #READY}. */
	public int charge() {
		return charge;
	}

	public void setCharge(int charge) {
		this.charge = charge;
	}

	public boolean ready() {
		return charge >= READY;
	}

	/** Whether the block shows active. */
	public boolean active() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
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

	/**
	 * One game tick.
	 *
	 * @return the 1.95b "save me" flag: a draw from the charge slot or a pumping. As in 1.95b, a
	 *         ready pump's attempt overwrites the draw's flag; the world side marks the block
	 *         entity changed on its own slot edits.
	 */
	public boolean tick(Site site) {
		if (energy > 0 && !ready()) {
			energy--;
			charge++;
		}
		boolean changed = false;
		if (energy <= CAPACITY) {
			int drawn = site.drawFromChargeSlot(CAPACITY - energy);
			energy += drawn;
			changed = drawn > 0;
		}
		if (ready()) {
			// 1.95b overwrote the charge-slot flag here, not combined it.
			changed = pump(site);
		}
		if (active == ready() && energy > 0) {
			active = !active;
		}
		return changed;
	}

	/** Ready, with a container: in the slot or an empty bucket in a chest beside. */
	public boolean canHarvest(Site site) {
		return ready() && (site.container() != Container.NONE || site.bucketInChestBeside());
	}

	private boolean pump(Site site) {
		if (!canHarvest(site)) {
			return false;
		}
		Fluid fluid = site.sourceBelow();
		if (fluid == null) {
			if (site.container() == Container.BUCKET && site.pickUpOtherBelow()) {
				charge = 0;
				return true;
			}
			return false;
		}
		site.clearBelow();
		return pumpThis(site, fluid);
	}

	/**
	 * A source of {@code fluid} already taken from the world (by this pump or by a miner beside it)
	 * goes, in order, to a geothermal generator (lava), the slot's bucket, the slot's cells, or a
	 * bucket in a chest beside. The charge goes back to 0.
	 *
	 * @return whether the fluid went somewhere
	 */
	public boolean pumpThis(Site site, Fluid fluid) {
		charge = 0;
		if (fluid == Fluid.LAVA && site.offerLava(LAVA_OFFER) < LAVA_DELIVERED_BELOW) {
			return true;
		}
		if (site.container() != Container.NONE) {
			site.fillContainer(fluid);
			return true;
		}
		return site.fillBucketInChestBeside(fluid);
	}
}
