package com.goodoldtimes.ee2.stone;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.EmcTable;

/**
 * What the projectile of the Philosopher's Stone makes of a mob, and what that costs
 * ({@code docs/modpack/equivalent-exchange-2-pedra.md} § Transmutar criaturas). Mobs are entity type ids; the ones
 * later than 1.2.5 never change. Pure: no game class.
 */
public final class MobTransmuteRule {
	/** The roll goes from 0 to one less than this. */
	public static final int ROLLS = 100;
	/** The extra roll goes from 0 to one less than this: the colours and the sizes come out equally often. */
	public static final int EXTRA_ROLLS = 48;

	private static final int COLOURS = 16;
	private static final int SIZES = 3;

	private static final String SHEEP = "minecraft:sheep";
	private static final String COW = "minecraft:cow";
	private static final String PIG = "minecraft:pig";
	private static final String CHICKEN = "minecraft:chicken";
	private static final String MOOSHROOM = "minecraft:mooshroom";
	private static final String VILLAGER = "minecraft:villager";
	private static final String OCELOT = "minecraft:ocelot";
	private static final String CAT = "minecraft:cat";
	private static final String WOLF = "minecraft:wolf";
	private static final String SNOW_GOLEM = "minecraft:snow_golem";
	private static final String IRON_GOLEM = "minecraft:iron_golem";
	private static final String CREEPER = "minecraft:creeper";
	private static final String ZOMBIE = "minecraft:zombie";
	private static final String SKELETON = "minecraft:skeleton";
	private static final String SPIDER = "minecraft:spider";
	private static final String CAVE_SPIDER = "minecraft:cave_spider";
	private static final String ENDERMAN = "minecraft:enderman";
	private static final String SILVERFISH = "minecraft:silverfish";
	private static final String SLIME = "minecraft:slime";
	private static final String GHAST = "minecraft:ghast";
	private static final String MAGMA_CUBE = "minecraft:magma_cube";
	private static final String ZOMBIFIED_PIGLIN = "minecraft:zombified_piglin";
	private static final String BLAZE = "minecraft:blaze";

	/** The peaceful mobs that change by roll: the two golems have their own rule. */
	private static final Set<String> PEACEFUL = Set.of(SHEEP, COW, PIG, CHICKEN, MOOSHROOM, VILLAGER, OCELOT, CAT, WOLF);
	private static final Set<String> HOSTILE = Set.of(CREEPER, ZOMBIE, SKELETON, SPIDER, CAVE_SPIDER, ENDERMAN, SILVERFISH, SLIME, GHAST,
			MAGMA_CUBE, ZOMBIFIED_PIGLIN, BLAZE);

	/** The mobs that also count as another one, by the classes of 1.2.5, where a cat was a tamed ocelot. */
	private static final Map<String, String> KIN = Map.of(
			MOOSHROOM, COW,
			CAVE_SPIDER, SPIDER,
			MAGMA_CUBE, SLIME,
			ZOMBIFIED_PIGLIN, ZOMBIE,
			CAT, OCELOT);

	/** {@code mob} comes out of a roll below {@code below}. */
	private record Row(int below, String mob) {
	}

	private static final List<Row> PEACEFUL_ROWS = List.of(new Row(10, WOLF), new Row(30, CHICKEN), new Row(50, COW), new Row(70, PIG),
			new Row(90, SHEEP), new Row(94, VILLAGER), new Row(97, MOOSHROOM), new Row(100, OCELOT));
	private static final List<Row> HOSTILE_ROWS = List.of(new Row(15, CREEPER), new Row(30, SKELETON), new Row(45, SPIDER), new Row(60, ZOMBIE),
			new Row(75, SLIME), new Row(90, ENDERMAN), new Row(100, CAVE_SPIDER));
	private static final List<Row> NETHER_ROWS = List.of(new Row(50, ZOMBIFIED_PIGLIN), new Row(80, GHAST), new Row(95, MAGMA_CUBE),
			new Row(100, BLAZE));

	private MobTransmuteRule() {
	}

	/**
	 * What a mob becomes.
	 *
	 * @param detail the wool colour of a sheep (0 to 15), the size of a slime or magma cube (1, 2 or 4); 0 for any other
	 * @param price  the units of essence it costs
	 */
	public record Outcome(String mob, int detail, int price) {
	}

	/**
	 * What {@code mob} becomes; null leaves it alone, at no cost.
	 *
	 * @param nether    whether water evaporates in the dimension
	 * @param roll      a number drawn below {@link #ROLLS}
	 * @param extraRoll a number drawn below {@link #EXTRA_ROLLS}, for the colour or the size
	 */
	public static @Nullable Outcome pick(String mob, boolean nether, int roll, int extraRoll) {
		if (mob.equals(SNOW_GOLEM)) {
			return new Outcome(IRON_GOLEM, 0, golemPrice(EmcTable.get()));
		}
		List<Row> rows;
		if (PEACEFUL.contains(mob)) {
			rows = PEACEFUL_ROWS;
		} else if (HOSTILE.contains(mob)) {
			rows = nether ? NETHER_ROWS : HOSTILE_ROWS;
		} else {
			return null;
		}
		for (Row row : rows) {
			// A row of the mob's own kind is passed over for the next one.
			if (roll < row.below() && !row.mob().equals(mob) && !row.mob().equals(KIN.get(mob))) {
				return new Outcome(row.mob(), detail(row.mob(), extraRoll), 1);
			}
		}
		return null;
	}

	private static int detail(String mob, int extraRoll) {
		return switch (mob) {
			case SHEEP -> extraRoll % COLOURS;
			case SLIME, MAGMA_CUBE -> 1 << extraRoll % SIZES;
			default -> 0;
		};
	}

	/**
	 * The value an iron golem has over a snow golem, in glowstone dust. The snow is the layer, which has no value,
	 * where the block was meant; the division drops the rest.
	 */
	private static int golemPrice(EmcTable table) {
		int ironGolem = 4 * table.base("minecraft:iron_block") + table.base("minecraft:pumpkin");
		int snowGolem = 2 * table.base("minecraft:snow") + table.base("minecraft:pumpkin");
		return (ironGolem - snowGolem) / table.base("minecraft:glowstone_dust");
	}
}
