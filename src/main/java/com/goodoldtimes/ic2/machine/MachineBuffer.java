package com.goodoldtimes.ic2.machine;

/**
 * The energy of an electric machine, free of any game class. A packet above the max input blows
 * the machine up; the machine wants energy while one more whole packet fits under its ceiling.
 */
public final class MachineBuffer {
	private final int storage;
	private final int baseMaxInput;
	private final boolean plain;
	private final Runnable explode;
	private Upgrades upgrades = Upgrades.NONE;
	private int energy;

	/**
	 * A machine whose ceiling is storage + extra storage + max input − 1.
	 *
	 * @param storage  energy of one operation (EU per tick × ticks)
	 * @param maxInput largest packet without upgrades
	 * @param explode  run when a packet above the max input arrives; the world side removes the
	 *                 block and makes the explosion
	 */
	public MachineBuffer(int storage, int maxInput, Runnable explode) {
		this(storage, maxInput, explode, false);
	}

	private MachineBuffer(int storage, int maxInput, Runnable explode, boolean plain) {
		this.storage = storage;
		this.baseMaxInput = maxInput;
		this.explode = explode;
		this.plain = plain;
	}

	/** A machine whose ceiling is the storage itself, with no "+ max input − 1" (induction furnace). */
	public static MachineBuffer plain(int storage, int maxInput, Runnable explode) {
		return new MachineBuffer(storage, maxInput, explode, true);
	}

	/** Applies the machine's upgrades to the max input and the ceiling. */
	public void upgrades(Upgrades upgrades) {
		this.upgrades = upgrades;
	}

	/** The upgrades last applied. */
	public Upgrades upgrades() {
		return upgrades;
	}

	public int energy() {
		return energy;
	}

	/**
	 * Sets the energy as is, with no clamp: the saved value of a machine that a redstone dust left
	 * above its ceiling loads whole, as in the original. On load, apply the upgrades first with
	 * {@link #upgrades(Upgrades)}: max input, ceiling and demand depend on them.
	 */
	public void setEnergy(int energy) {
		this.energy = energy;
	}

	/** Largest packet taken without exploding, with the upgrades. */
	public int maxInput() {
		return upgrades.maxInput(baseMaxInput);
	}

	/** The most the machine keeps from packets. */
	public int ceiling() {
		int ceiling = storage + upgrades.extraStorage();
		return plain ? ceiling : ceiling + maxInput() - 1;
	}

	/** Wants energy while a whole packet of the max input still fits. */
	public boolean demands() {
		return energy <= ceiling() - maxInput();
	}

	/**
	 * A packet from the network: added, then everything above the ceiling is given back. When a
	 * redstone dust had pushed the energy above the ceiling, that surplus goes back too, as in the
	 * original.
	 *
	 * @return the energy above the ceiling after adding; 0 when the packet was too big and the
	 *         machine exploded
	 */
	public int inject(int amount) {
		if (amount > maxInput()) {
			explode.run();
			return 0;
		}
		energy += amount;
		int rest = 0;
		if (energy > ceiling()) {
			rest = energy - ceiling();
			energy = ceiling();
		}
		return rest;
	}

	/** Energy from the lower slot (redstone dust): added whole, even past the ceiling. */
	public void add(int eu) {
		energy += eu;
	}

	/**
	 * Spends {@code eu}.
	 *
	 * @return false, with nothing taken, when there is less than {@code eu}
	 */
	public boolean take(int eu) {
		if (energy < eu) {
			return false;
		}
		energy -= eu;
		return true;
	}
}
