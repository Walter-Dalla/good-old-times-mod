package com.goodoldtimes.forestry.apiculture;

import com.goodoldtimes.forestry.apiculture.BreedingRule.Rolls;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the effect alleles of a working queen do, how often, and how much the apiarist's armour holds back. */
public final class EffectRule {
	public enum Kind {
		NOTHING, HURT_LIVING, HURT_MONSTERS, HURT_PLAYERS, REGENERATE, POISON, GIVE_EXPERIENCE, FREEZE_WATER,
		/** Hurts the living and destroys one block. */
		RADIATE,
		/** Lights the fuse of an explosion at the apiary. */
		LIGHT_FUSE,
		IGNITE
	}

	/**
	 * An effect allele. {@code interval} is in ticks, 0 when it never fires; a {@code combinable} one also runs
	 * as the inactive allele beside another combinable one.
	 */
	public record Effect(String id, int interval, boolean combinable, Kind kind) {
	}

	/** Who carries out what {@link #tick} decides. */
	public interface Fire {
		/** Does the effect once. Returns the force of the explosion whose fuse it lit, 0 for none. */
		int fire(Effect effect);

		/** The fuse has burnt down. */
		void explode(int force);
	}

	/** The effects by the id of their allele. */
	public static final Map<String, Effect> EFFECTS = effects();

	/** The numbers of the state: {@link #SLOT} for the active effect, then as many for the inactive one. */
	public static final int STATE = 8;
	/**
	 * The numbers of one effect: the ticks since it last fired, the intervals left on the fuse (0 when none is
	 * lit), the force of that explosion, and one that is always 0. They stay when the bee
	 * changes, but an active effect that does nothing clears its own.
	 */
	public static final int SLOT = 4;
	private static final int TICKS = 0;
	private static final int FUSE = 1;
	private static final int FORCE = 2;

	public static final int MONSTER_DAMAGE = 2;
	public static final int REGENERATION_TICKS = 100;
	/** Level II: it heals every 25 ticks, as level I did in 1.2.5; today's level I takes 50. */
	public static final int REGENERATION_AMPLIFIER = 1;
	public static final int EXPERIENCE = 2;
	/** The spots a glacial bee tries each time; each may freeze. */
	public static final int FREEZE_TRIES = 10;
	/** The spots a radioactive bee tries each time; the first block destroyed ends it. */
	public static final int DESTROY_TRIES = 20;
	/** The intervals between the hiss and the explosion. */
	public static final int FUSE_INTERVALS = 2;
	/** The bound of the roll that {@link #chance} is compared with. */
	public static final int CHANCE_BOUND = 1000;

	// by armour pieces worn, from none to four
	private static final List<Integer> DAMAGE = List.of(4, 3, 2, 1, 0);
	private static final List<Integer> POISON_TICKS = List.of(2000, 1400, 800, 400, 0);
	private static final List<Integer> POISON_CHANCE = List.of(50, 50, 50, 50, 0);
	private static final List<Integer> CHANCE = List.of(50, 35, 20, 5, 0);
	private static final List<Integer> FIRE_SECONDS = List.of(500, 350, 200, 50, 0);
	/** A whole suit lights no fuse, but its wearer still counts as the last player seen: see {@link #lightFuse}. */
	private static final List<Integer> EXPLOSION_FORCE = List.of(12, 10, 8, 6, 12);

	private EffectRule() {
	}

	private static Map<String, Effect> effects() {
		Map<String, Effect> effects = new LinkedHashMap<>();
		for (BeeTables.Allele allele : BeeTables.ALLELES.values()) {
			if (allele.value() instanceof BeeTables.Effect row) {
				effects.put(allele.id(), new Effect(allele.id(), row.interval(), row.combinable(), kind(row.kind())));
			}
		}
		return Collections.unmodifiableMap(effects);
	}

	private static Kind kind(String name) {
		return switch (name) {
			case "none" -> Kind.NOTHING;
			case "aggressive" -> Kind.HURT_LIVING;
			case "heroic" -> Kind.HURT_MONSTERS;
			case "misanthrope" -> Kind.HURT_PLAYERS;
			case "beatific" -> Kind.REGENERATE;
			case "miasmic" -> Kind.POISON;
			case "exploration" -> Kind.GIVE_EXPERIENCE;
			case "glacial" -> Kind.FREEZE_WATER;
			case "radioactive" -> Kind.RADIATE;
			case "creeper" -> Kind.LIGHT_FUSE;
			case "ignition" -> Kind.IGNITE;
			default -> throw new IllegalArgumentException("no effect of kind " + name);
		};
	}

	/**
	 * The effects that run for these two alleles, the active one first. The inactive one runs too only when both
	 * are combinable, even if they are the same one: a pure creeper bee acts twice per interval.
	 */
	public static List<Effect> running(String active, String inactive) {
		Effect first = effect(active);
		Effect second = effect(inactive);
		return first.combinable() && second.combinable() ? List.of(first, second) : List.of(first);
	}

	/**
	 * One tick of work of the {@link #running} effects. {@code state} may have any length, what is missing
	 * counts as 0; it is left as it is, and a new one of {@link #STATE} numbers comes back.
	 */
	public static int[] tick(String active, String inactive, int[] state, Fire fire) {
		int[] next = Arrays.copyOf(state, STATE);
		int slot = 0;
		for (Effect effect : running(active, inactive)) {
			run(effect, next, slot, fire);
			slot += SLOT;
		}
		return next;
	}

	private static Effect effect(String id) {
		Effect effect = EFFECTS.get(id);
		if (effect == null) {
			throw new IllegalArgumentException("no effect " + id);
		}
		return effect;
	}

	private static void run(Effect effect, int[] state, int slot, Fire fire) {
		if (effect.kind() == Kind.NOTHING) {
			Arrays.fill(state, slot, slot + SLOT, 0);
			return;
		}
		if (++state[slot + TICKS] < effect.interval()) {
			return;
		}
		state[slot + TICKS] = 0;
		if (effect.kind() == Kind.LIGHT_FUSE && state[slot + FUSE] > 0) {
			if (--state[slot + FUSE] == 0) {
				fire.explode(state[slot + FORCE]);
			}
			return;
		}
		int force = fire.fire(effect);
		if (force > 0) {
			state[slot + FUSE] = FUSE_INTERVALS;
			state[slot + FORCE] = force;
		}
	}

	/** The size of the area an effect reaches: the territory, twice as long each way for the radioactive one. */
	public static int[] area(Effect effect, int[] territory) {
		int times = effect.kind() == Kind.RADIATE ? 2 : 1;
		return new int[] {territory[0] * times, territory[1] * times, territory[2] * times};
	}

	/** The damage to a living thing that wears {@code pieces} of the armour. Monsters take theirs whole. */
	public static int damage(Effect effect, int pieces) {
		return switch (effect.kind()) {
			case HURT_LIVING, HURT_PLAYERS, RADIATE -> DAMAGE.get(pieces);
			case HURT_MONSTERS -> MONSTER_DAMAGE;
			default -> 0;
		};
	}

	/** The chance in {@link #CHANCE_BOUND} that the effect takes hold of one target; most never miss. */
	public static int chance(Effect effect, int pieces) {
		return switch (effect.kind()) {
			case POISON -> POISON_CHANCE.get(pieces);
			case LIGHT_FUSE, IGNITE -> CHANCE.get(pieces);
			default -> CHANCE_BOUND;
		};
	}

	/** Whether the effect takes hold of one target this time. */
	public static boolean takesHold(Effect effect, int pieces, Rolls rolls) {
		return rolls.below(CHANCE_BOUND) < chance(effect, pieces);
	}

	public static int poisonTicks(int pieces) {
		return POISON_TICKS.get(pieces);
	}

	public static int fireSeconds(int pieces) {
		return FIRE_SECONDS.get(pieces);
	}

	/**
	 * Whether one of the players in the area lights the fuse: the force of the explosion, 0 when none does.
	 * {@code hiss} runs for each who does. The force is the one of the last player looked at, whoever lit it.
	 *
	 * @param pieces the armour pieces of each player
	 */
	public static int lightFuse(Effect effect, List<Integer> pieces, Rolls rolls, Runnable hiss) {
		int force = 0;
		boolean lit = false;
		for (int worn : pieces) {
			force = EXPLOSION_FORCE.get(worn);
			if (takesHold(effect, worn, rolls)) {
				hiss.run();
				lit = true;
			}
		}
		return lit ? force : 0;
	}

	/** Whether water freezes in a biome of this temperature; null, a biome without one, does not stop it. */
	public static boolean freezesAt(Temperature temperature) {
		return temperature != Temperature.WARM && temperature != Temperature.HOT && temperature != Temperature.HELLISH;
	}

	/** Whether radiation spares the block at this place from the apiary: her own column, from her down. */
	public static boolean spares(int x, int y, int z) {
		return x == 0 && z == 0 && y <= 0;
	}
}
