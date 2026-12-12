package com.goodoldtimes.ic2.item;

/**
 * One tick of the jetpacks with numbers in and out: when the pack fires, the hover toggle and
 * what one tick of flight does to the vertical speed, the forward push and the charge. The
 * numbers are the ones 1.2.5 really had, quirks included. Spec: the "Jetpacks" section of
 * {@code docs/modpack/industrialcraft-2-armaduras.md}.
 */
public final class JetpackRule {
	/** Fuel the fuel jetpack can hold. */
	public static final int FUEL_CAPACITY = 18000;
	/** Fuel of a freshly filled fuel jetpack. */
	public static final int FUEL_FULL = 17998;
	/** EU the electric jetpack can hold. */
	public static final int ELECTRIC_CAPACITY = 30000;
	/**
	 * Charge the electric jetpack's fade compares with: 1.2.5 used the item's durability, not its
	 * capacity, so it only fades at 1 EU or less.
	 */
	public static final int ELECTRIC_FADE_REFERENCE = 25;
	/** Fuel spent per tick flying: the 9 asked for plus the 4 the fuel reading lost at each use. */
	public static final int FUEL_SPEND = 13;
	/** Fuel spent per tick hovering: 6 plus the same 4. */
	public static final int FUEL_SPEND_HOVERING = 10;
	public static final int ELECTRIC_SPEND = 7;
	public static final int ELECTRIC_SPEND_HOVERING = 4;
	/** Ticks before the hover mode can be switched again. */
	public static final int TOGGLE_TICKS = 10;
	/** Hovering, the pack fires on its own when falling faster than this. */
	public static final float HOVER_FIRES_BELOW = -0.35F;
	/** Thrust fades over the last blocks below the ceiling. */
	public static final int CEILING_FADE_BLOCKS = 25;
	/** The electric pack's ceiling is the build height divided by this. */
	public static final float ELECTRIC_CEILING_DIVISOR = 1.28F;

	private static final float MAX_RISE = 0.6F;

	/**
	 * The hover state after this tick.
	 *
	 * @param hover   hover mode now, also the mode this tick's flight uses
	 * @param timer   ticks left before the next switch, to store
	 * @param toggled whether the mode switched this tick (the caller tells the player)
	 */
	public record Toggle(boolean hover, int timer, boolean toggled) {
	}

	/**
	 * What one tick of flight does.
	 *
	 * @param flew          whether the pack fired with charge; when true the caller also clears
	 *                      the fall distance
	 * @param verticalSpeed the new vertical speed
	 * @param forwardPush   speed added towards where the player looks, horizontal
	 * @param spent         fuel or EU to take from the pack
	 */
	public record Flight(boolean flew, double verticalSpeed, double forwardPush, int spent) {
	}

	private JetpackRule() {
	}

	/** Highest flight height: the build height, the electric pack that height / 1.28. */
	public static int ceiling(int buildHeight, boolean electric) {
		return electric ? (int) (buildHeight / ELECTRIC_CEILING_DIVISOR) : buildHeight;
	}

	/**
	 * Jump + Mode Switch with the timer at 0 switches the mode and sets the timer; the timer then
	 * goes down 1 every tick.
	 */
	public static Toggle toggle(boolean hover, int timer, boolean jump, boolean modeSwitch) {
		boolean toggled = jump && modeSwitch && timer == 0;
		boolean newHover = toggled ? !hover : hover;
		int newTimer = toggled ? TOGGLE_TICKS : timer;
		if (newTimer > 0) {
			newTimer--;
		}
		return new Toggle(newHover, newTimer, toggled);
	}

	/** Whether the pack fires this tick: jump held, or hovering and falling fast. */
	public static boolean fires(boolean jump, boolean hover, double verticalSpeed) {
		return jump || hover && verticalSpeed < HOVER_FIRES_BELOW;
	}

	/**
	 * One tick of flight, once {@link #fires} said so.
	 *
	 * @param charge        fuel or EU in the pack
	 * @param electric      the electric pack
	 * @param hover         hover mode (after {@link #toggle})
	 * @param jump          jump key held
	 * @param forward       forward key held
	 * @param y             the player's height
	 * @param ceiling       {@link #ceiling}
	 * @param verticalSpeed the player's vertical speed now
	 */
	public static Flight fly(int charge, boolean electric, boolean hover, boolean jump, boolean forward, double y,
			int ceiling, double verticalSpeed) {
		if (charge <= 0) {
			return new Flight(false, verticalSpeed, 0, 0);
		}

		float power = electric ? 0.7F : 1.0F;
		float fadeBelow = electric ? 0.05F : 0.2F;
		int reference = electric ? ELECTRIC_FADE_REFERENCE : FUEL_CAPACITY;
		if ((float) charge / reference <= fadeBelow) {
			power *= charge / (reference * fadeBelow);
		}

		double push = 0;
		if (forward) {
			float thrust = hover ? 0.5F : 0.15F;
			if (electric) {
				thrust += 0.15F;
			}
			float forwardPower = power * thrust * 2.0F;
			if (forwardPower > 0.0F) {
				push = moveRelative(0.4F * forwardPower, 0.02F);
			}
		}

		double height = y;
		if (height > ceiling - CEILING_FADE_BLOCKS) {
			if (height > ceiling) {
				height = ceiling;
			}
			power = (float) (power * ((ceiling - height) / (double) CEILING_FADE_BLOCKS));
		}

		double speed = Math.min(verticalSpeed + power * 0.2F, MAX_RISE);
		if (hover) {
			float maxHover = electric && jump ? 0.1F : -0.1F;
			if (speed > maxHover) {
				speed = maxHover;
				if (verticalSpeed > speed) {
					speed = verticalSpeed;
				}
			}
		}

		int spend = electric
				? hover ? ELECTRIC_SPEND_HOVERING : ELECTRIC_SPEND
				: hover ? FUEL_SPEND_HOVERING : FUEL_SPEND;
		return new Flight(true, speed, push, Math.min(spend, charge));
	}

	/** The game's push along the look direction for a forward input and a scale, as a length. */
	private static float moveRelative(float input, float scale) {
		float length = (float) Math.sqrt(input * input);
		if (length < 0.01F) {
			return 0;
		}
		if (length < 1.0F) {
			length = 1.0F;
		}
		return input * (scale / length);
	}
}
