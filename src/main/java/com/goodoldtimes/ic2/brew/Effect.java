package com.goodoldtimes.ic2.brew;

/**
 * A status effect as a drink sets it.
 *
 * @param name the path of the game's effect id, such as {@code "mining_fatigue"}
 * @param duration ticks
 * @param amplifier 0 for level I
 */
public record Effect(String name, int duration, int amplifier) {
	public static final String MINING_FATIGUE = "mining_fatigue";
	public static final String STRENGTH = "strength";
	public static final String SLOWNESS = "slowness";
	public static final String RESISTANCE = "resistance";
	public static final String NAUSEA = "nausea";
	public static final String INSTANT_DAMAGE = "instant_damage";
	public static final String FIRE_RESISTANCE = "fire_resistance";
	public static final String BLINDNESS = "blindness";
	public static final String POISON = "poison";
	public static final String SPEED = "speed";
	public static final String HASTE = "haste";
}
