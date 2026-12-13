package com.goodoldtimes.advancedmachines;

import com.goodoldtimes.ic2.machine.Upgrades;
import java.util.EnumSet;
import java.util.Set;

/**
 * The tick of an Advanced Machines machine, free of any game class. The machine spins up while it
 * has energy and work (or a redstone signal), and the progress adds speed ÷ 30 each tick until it
 * reaches 4000. Speed and progress are 16-bit, as in 4.1, so the overflow with many overclockers
 * is the original one.
 */
public final class SpinRule {
	/** Progress of one operation. */
	public static final int MAX_PROGRESS = 4000;
	/** Max speed without overclockers, and what each overclocker adds. */
	public static final int BASE_MAX_SPEED = 7500;
	public static final int MAX_SPEED_PER_OVERCLOCKER = 500;
	/** EU per tick at max speed, and of the accelerating cost without overclockers. */
	public static final int BASE_COST = 3;
	/** Speed lost per tick while the machine does not spin. */
	public static final int SPIN_DOWN = 4;
	/** Progress per tick is speed ÷ this. */
	public static final int SPEED_PER_PROGRESS = 30;

	/** What the world side does for the tick. */
	public interface Machine {
		/** There is an input with a result, and the outputs have room for all of it. */
		boolean canOperate();

		/** The block gets a redstone signal. */
		boolean redstone();

		/** Reads the lower slot into the buffer (redstone dust, single-use battery, item). */
		void feed();

		/** Ends an operation: when it still can operate, consumes the input and places the result. */
		void finish();
	}

	/** The sound moments of a tick. */
	public enum Event {
		/** The machine lit this tick, or spun right after an END. */
		START,
		/** An operation finished. */
		END,
		/** The speed reached 0. */
		INTERRUPT
	}

	/**
	 * What a tick gave.
	 *
	 * @param active whether the machine is lit after the tick
	 * @param events the moments of the tick, in no order
	 */
	public record Tick(boolean active, Set<Event> events) {
		public Tick {
			events = Set.copyOf(events);
		}
	}

	private short speed;
	private short progress;
	private boolean active;

	public int speed() {
		return speed;
	}

	public int progress() {
		return progress;
	}

	/** Whether the machine is lit: on while it spins, off at an END and when the speed reaches 0. */
	public boolean active() {
		return active;
	}

	/** Loads the saved speed, cut to 16 bits as the original stores it. */
	public void setSpeed(int speed) {
		this.speed = (short) speed;
	}

	/** Loads the saved progress, cut to 16 bits as the original stores it. */
	public void setProgress(int progress) {
		this.progress = (short) progress;
	}

	/** EU per tick while speeding up: 3 × 2 per overclocker, cut to an int. */
	public static int acceleratingCost(Upgrades upgrades) {
		return (int) (BASE_COST * Math.pow(2.0, upgrades.overclockers()));
	}

	/** Speed added per tick while speeding up: 1.6 per overclocker, cut to an int. */
	public static int acceleration(Upgrades upgrades) {
		return (int) Math.pow(1.6, upgrades.overclockers());
	}

	/** Top speed: 7500 + 500 per overclocker. */
	public static int maxSpeed(Upgrades upgrades) {
		return BASE_MAX_SPEED + MAX_SPEED_PER_OVERCLOCKER * upgrades.overclockers();
	}

	/**
	 * One game tick.
	 *
	 * @param buffer   the machine's energy
	 * @param upgrades the upgrades in the machine's slots now
	 * @param machine  the world side
	 * @return whether the machine is lit after the tick, and the sound moments
	 */
	public Tick tick(AdvancedBuffer buffer, Upgrades upgrades, Machine machine) {
		Set<Event> events = EnumSet.noneOf(Event.class);
		if (buffer.canFeed()) {
			machine.feed();
		}

		boolean working = active;
		if (progress >= MAX_PROGRESS) {
			machine.finish();
			progress = 0;
			working = false;
			active = false;
			events.add(Event.END);
		}

		boolean canOperate = machine.canOperate();
		if (buffer.energy() > 0 && (canOperate || machine.redstone())) {
			buffer.upgrades(upgrades);
			int maxSpeed = maxSpeed(upgrades);
			if (speed < maxSpeed) {
				speed = (short) (speed + acceleration(upgrades));
				buffer.spend(acceleratingCost(upgrades));
			} else {
				speed = (short) maxSpeed;
				buffer.spend(BASE_COST);
			}
			working = true;
			if (!active) {
				events.add(Event.START);
			}
			active = true;
		} else {
			boolean wasSpinning = speed != 0;
			speed = (short) (speed - Math.min(speed, SPIN_DOWN));
			if (wasSpinning && speed == 0) {
				active = false;
				events.add(Event.INTERRUPT);
			}
		}

		if (working && progress != 0) {
			if (!canOperate || speed == 0) {
				if (!canOperate) {
					progress = 0;
				}
				working = false;
			}
		} else if (canOperate) {
			if (speed != 0) {
				working = true;
			}
		} else {
			progress = 0;
		}

		if (working && canOperate) {
			progress = (short) (progress + speed / SPEED_PER_PROGRESS);
		}
		return new Tick(active, events);
	}
}
