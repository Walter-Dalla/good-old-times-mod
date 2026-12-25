package com.goodoldtimes.forestry.apiculture;

import com.goodoldtimes.forestry.apiculture.BeeTables.Product;
import com.goodoldtimes.forestry.apiculture.BeeTables.Species;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Ee2Site;
import com.goodoldtimes.forestry.apiculture.BreedingRule.Rolls;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import java.util.ArrayList;
import java.util.List;

/** The life of a queen in her apiary: when she works, what she makes and how she ages. */
public final class BeeRule {
	/** Why an apiary does nothing, by the names of the errors its screen shows. */
	public enum Status {
		OK, INVALID_BIOME, NO_SKY, IS_RAINING, NOT_DAY, NOT_LUCID, NO_FLOWER, NO_QUEEN, NO_DRONE, NO_SPACE
	}

	/** What the bee sees of the world around her apiary. */
	public interface World {
		boolean raining();

		/** Whether the rain of this place stops no bee. */
		boolean rainExempt();

		boolean day();

		/** The light one block above the apiary, from 0 to 15. */
		int light();

		boolean openSky();

		/** Null in a biome without a level, where no bee works. */
		Temperature temperature();

		/** Null in a biome without a level, where no bee works. */
		Humidity humidity();
	}

	/** At this light or less it is too dark for a bee that is not nocturnal. */
	private static final int DARK = 11;

	private BeeRule() {
	}

	/** Whether the bee works, or the first thing that stops her. */
	public static Status working(Genome genome, World at) {
		if (at.raining() && !genome.tolerantFlyer() && !at.rainExempt()) {
			return Status.IS_RAINING;
		}
		if (!at.day() && !genome.nocturnal()) {
			return Status.NOT_DAY;
		}
		if (at.light() <= DARK && !genome.nocturnal()) {
			return Status.NOT_LUCID;
		}
		if (!at.openSky() && !genome.caveDwelling()) {
			return Status.NO_SKY;
		}
		return ClimateRule.accepts(genome, at.temperature(), at.humidity()) ? Status.OK : Status.INVALID_BIOME;
	}

	/**
	 * What one cycle makes. The active species gives its products at their full chance and the inactive one at half;
	 * the specialties, only of the active one, ask for the jubilance of both.
	 */
	public static List<Product> produce(Genome genome, boolean jubilantPrimary, boolean jubilantSecondary, Rolls rolls) {
		Species primary = BeeTables.SPECIES.get(genome.species());
		Species secondary = BeeTables.SPECIES.get(genome.inactive(Gene.SPECIES));
		float speed = genome.speed();
		List<Product> made = new ArrayList<>();
		for (Product product : primary.products()) {
			roll(product, product.chance(), speed, rolls, made);
		}
		for (Product product : secondary.products()) {
			// an odd chance loses its half
			roll(product, product.chance() / 2, speed, rolls, made);
		}
		if (jubilantPrimary && jubilantSecondary) {
			for (Product product : primary.specialties()) {
				roll(product, product.chance(), speed, rolls, made);
			}
		}
		return List.copyOf(made);
	}

	private static void roll(Product product, int chance, float speed, Rolls rolls, List<Product> made) {
		if (rolls.below(100) < chance * speed) {
			made.add(product);
		}
	}

	/**
	 * Whether a species is jubilant here. Most ask for their own climate, whose levels no tolerance widens. Those
	 * with a {@code jubilanceBlock} ask only for that block of Equivalent Exchange 2 below the apiary, in any climate.
	 */
	public static boolean jubilant(String species, Temperature at, Humidity atHumidity, Ee2Site site) {
		Species row = BeeTables.SPECIES.get(species);
		if (row.jubilanceBlock() != null) {
			return site.below(row.jubilanceBlock());
		}
		return Temperature.of(row.temperature()) == at && Humidity.of(row.humidity()) == atHumidity;
	}

	/** The cycles a bee lives, which are also the health she is born with. */
	public static int maxHealth(Genome genome) {
		return genome.lifespan();
	}

	/** The health after one more cycle. */
	public static int age(int health) {
		return health > 0 ? health - 1 : health;
	}

	public static boolean alive(int health) {
		return health > 0;
	}
}
