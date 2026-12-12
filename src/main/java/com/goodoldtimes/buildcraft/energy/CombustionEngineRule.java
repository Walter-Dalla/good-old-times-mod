package com.goodoldtimes.buildcraft.energy;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * The combustion engine: burns liquid fuel from a tank, heats up, is held at a heat threshold by
 * the coolant tank, and is penalised for 600 ticks after losing power. Its stage comes from heat.
 */
public final class CombustionEngineRule extends EngineRule {
	/** Units of each tank; 1000 units are one bucket. */
	public static final int TANK = 10000;
	public static final int BUCKET = 1000;
	public static final int MAX_HEAT = 100000;
	/** Above this heat the coolant is spent to bring it back. */
	public static final int COOLANT_THRESHOLD = 49000;
	/** Heat lost per tick while penalised or unpowered. */
	public static final int COOLING = 10;
	/** Ticks of penalty after losing power, counted only at heat 0 or below. */
	public static final int PENALTY = 600;

	private final Consumer<CombustionEngineRule> tryBucket;
	private EngineFuel fuel;
	private int fuelQty;
	private int coolantQty;
	private int burnTime;
	private int heat;
	private int penaltyCooling;
	private boolean lastPowered;

	/**
	 * @param tryBucket called every tick: checks the item slot and, when a dry run accepts a whole
	 *                  {@link #BUCKET}, fills it through {@link #fillFuel} or {@link #fillCoolant}
	 */
	public CombustionEngineRule(IntConsumer explode, Consumer<CombustionEngineRule> tryBucket) {
		super(explode);
		this.tryBucket = tryBucket;
	}

	@Override
	public int maxEnergy() {
		return 100000;
	}

	@Override
	public int maxExtracted() {
		return 500;
	}

	@Override
	public int maxReceived() {
		return 2000;
	}

	@Override
	public int explosionRange() {
		return 8;
	}

	@Override
	protected float pistonSpeed(EnergyStage stage) {
		return switch (stage) {
			case BLUE -> 0.04F;
			case GREEN -> 0.05F;
			case YELLOW -> 0.06F;
			case RED -> 0.07F;
			case EXPLOSION -> 0.0F;
		};
	}

	/** From heat: 25000, 50000, 75000, 100000, upper bounds included. */
	@Override
	public EnergyStage stage() {
		if (heat <= MAX_HEAT / 4) {
			return EnergyStage.BLUE;
		} else if (heat <= MAX_HEAT / 2) {
			return EnergyStage.GREEN;
		} else if (heat <= MAX_HEAT * 3.0F / 4.0F) {
			return EnergyStage.YELLOW;
		} else if (heat <= MAX_HEAT) {
			return EnergyStage.RED;
		}
		return EnergyStage.EXPLOSION;
	}

	@Override
	public boolean burning() {
		return fuelQty > 0 && penaltyCooling == 0 && powered();
	}

	@Override
	public boolean active() {
		return penaltyCooling <= 0;
	}

	/** The common loss, then the bucket, the coolant, the cooling and the penalty count. */
	@Override
	protected void update(boolean powered, long worldTime) {
		super.update(powered, worldTime);
		tryBucket.accept(this);
		if (heat > COOLANT_THRESHOLD) {
			int extraHeat = heat - COOLANT_THRESHOLD;
			if (coolantQty > extraHeat) {
				coolantQty -= extraHeat;
				heat = COOLANT_THRESHOLD;
			} else {
				heat -= coolantQty;
				coolantQty = 0;
			}
		}
		if (heat > 0 && (penaltyCooling > 0 || !powered)) {
			heat -= COOLING;
		}
		if (heat <= 0 && penaltyCooling > 0) {
			penaltyCooling--;
		}
	}

	/** Only with a fuel kind recorded: burns while powered; losing power starts the penalty. */
	@Override
	protected void burn(boolean powered) {
		if (fuel == null) {
			return;
		}
		if (penaltyCooling <= 0 && powered) {
			lastPowered = true;
			if (burnTime > 0 || fuelQty > 0) {
				if (burnTime > 0) {
					burnTime--;
				} else {
					fuelQty--;
					burnTime = fuel.totalBurningTime() / 1000;
				}
				addEnergy(fuel.perTick());
				heat += fuel.perTick();
			}
		} else if (penaltyCooling <= 0 && lastPowered) {
			lastPowered = false;
			penaltyCooling = PENALTY;
		}
	}

	/**
	 * Fills the fuel tank: nothing while it holds another kind, else what fits. A filling (not a
	 * dry run) records the kind.
	 *
	 * @return the units accepted
	 */
	public int fillFuel(EngineFuel kind, int units, boolean doFill) {
		if (fuelQty > 0 && fuel != kind) {
			return 0;
		}
		int accepted;
		if (fuelQty + units <= TANK) {
			accepted = units;
			if (doFill) {
				fuelQty += units;
			}
		} else {
			accepted = TANK - fuelQty;
			if (doFill) {
				fuelQty = TANK;
			}
		}
		if (doFill) {
			fuel = kind;
		}
		return accepted;
	}

	/** Fills the coolant tank with what fits; returns the units accepted. */
	public int fillCoolant(int units, boolean doFill) {
		int accepted;
		if (coolantQty + units <= TANK) {
			accepted = units;
			if (doFill) {
				coolantQty += units;
			}
		} else {
			accepted = TANK - coolantQty;
			if (doFill) {
				coolantQty = TANK;
			}
		}
		return accepted;
	}

	/** Fuel against the tank, times {@code scale}. */
	public int scaledFuel(int scale) {
		return (int) ((float) fuelQty / TANK * scale);
	}

	/** Coolant against the tank, times {@code scale}. */
	public int scaledCoolant(int scale) {
		return (int) ((float) coolantQty / TANK * scale);
	}

	/** The kind recorded in the fuel tank, or null; it stays after the tank empties. */
	public EngineFuel fuel() {
		return fuel;
	}

	public void setFuel(EngineFuel fuel) {
		this.fuel = fuel;
	}

	public int fuelQty() {
		return fuelQty;
	}

	public void setFuelQty(int fuelQty) {
		this.fuelQty = fuelQty;
	}

	public int coolantQty() {
		return coolantQty;
	}

	public void setCoolantQty(int coolantQty) {
		this.coolantQty = coolantQty;
	}

	public int burnTime() {
		return burnTime;
	}

	public void setBurnTime(int burnTime) {
		this.burnTime = burnTime;
	}

	public int heat() {
		return heat;
	}

	public void setHeat(int heat) {
		this.heat = heat;
	}

	public int penaltyCooling() {
		return penaltyCooling;
	}

	public void setPenaltyCooling(int penaltyCooling) {
		this.penaltyCooling = penaltyCooling;
	}

	public boolean lastPowered() {
		return lastPowered;
	}

	public void setLastPowered(boolean lastPowered) {
		this.lastPowered = lastPowered;
	}
}
