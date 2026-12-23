package com.goodoldtimes.forestry.apiculture;

import com.goodoldtimes.forestry.apiculture.BeeTables.Species;
import com.goodoldtimes.forestry.apiculture.BeeTables.Territory;
import com.goodoldtimes.forestry.apiculture.BeeTables.Tolerance;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The genes of a bee: one ordered pair of alleles per {@link Gene}, in the order of the enum. The order inside
 * a pair is saved data, because it decides which allele is active when neither or both are dominant.
 */
public record Genome(List<Pair> pairs) {
	/** The genes in chromosome order. The order is the saved form of a genome: never change it. */
	public enum Gene {
		SPECIES(""),
		SPEED("speed_"),
		LIFESPAN("lifespan_"),
		FERTILITY("fertility_"),
		TEMPERATURE_TOLERANCE("tolerance_"),
		NOCTURNAL("bool_"),
		HUMIDITY_TOLERANCE("tolerance_"),
		TOLERANT_FLYER("bool_"),
		CAVE_DWELLING("bool_"),
		FLOWER_PROVIDER("flowers_"),
		FLOWERING("flowering_"),
		TERRITORY("territory_"),
		EFFECT("effect_");

		private final String prefix;

		Gene(String prefix) {
			this.prefix = prefix;
		}

		/** The key of the gene in the maps of {@link BeeTables}. */
		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}

		/** Whether the allele exists and is of this gene's kind. */
		public boolean accepts(String allele) {
			if (allele == null) {
				return false;
			}
			return this == SPECIES ? BeeTables.SPECIES.containsKey(allele)
					: allele.startsWith(prefix) && BeeTables.ALLELES.containsKey(allele);
		}
	}

	/** The two alleles of a gene. */
	public record Pair(String primary, String secondary) {
	}

	private static final int GENES = Gene.values().length;

	/** @throws IllegalArgumentException if a gene is missing or an allele is unknown or of another kind */
	public Genome {
		pairs = List.copyOf(pairs);
		if (pairs.size() != GENES) {
			throw new IllegalArgumentException("A genome has " + GENES + " genes, not " + pairs.size());
		}
		for (Gene gene : Gene.values()) {
			Pair pair = pairs.get(gene.ordinal());
			check(gene, pair.primary());
			check(gene, pair.secondary());
		}
	}

	private static void check(Gene gene, String allele) {
		if (!gene.accepts(allele)) {
			throw new IllegalArgumentException("Not an allele of " + gene.key() + ": " + allele);
		}
	}

	/** The pure genome of a species: its template on both sides. */
	public static Genome template(String species) {
		Species row = BeeTables.SPECIES.get(species);
		if (row == null) {
			throw new IllegalArgumentException("Unknown species: " + species);
		}
		Map<String, String> side = new LinkedHashMap<>(row.template());
		side.put(Gene.SPECIES.key(), species);
		return of(side, side);
	}

	/** A genome from its primary and its secondary alleles, each map with the 13 genes by {@link Gene#key()}. */
	public static Genome of(Map<String, String> primarySide, Map<String, String> secondarySide) {
		if (primarySide.size() != GENES || secondarySide.size() != GENES) {
			throw new IllegalArgumentException("Each side of a genome has " + GENES + " genes");
		}
		List<Pair> pairs = new ArrayList<>();
		for (Gene gene : Gene.values()) {
			pairs.add(new Pair(primarySide.get(gene.key()), secondarySide.get(gene.key())));
		}
		return new Genome(pairs);
	}

	/** The saved form: primary then secondary allele of each gene. */
	public List<String> asText() {
		List<String> text = new ArrayList<>();
		for (Pair pair : pairs) {
			text.add(pair.primary());
			text.add(pair.secondary());
		}
		return List.copyOf(text);
	}

	/** Reads {@link #asText()} back. @throws IllegalArgumentException on a wrong length or a wrong allele */
	public static Genome fromText(List<String> text) {
		if (text.size() != 2 * GENES) {
			throw new IllegalArgumentException("A genome has " + 2 * GENES + " alleles, not " + text.size());
		}
		List<Pair> pairs = new ArrayList<>();
		for (int i = 0; i < text.size(); i += 2) {
			pairs.add(new Pair(text.get(i), text.get(i + 1)));
		}
		return new Genome(pairs);
	}

	public Pair pair(Gene gene) {
		return pairs.get(gene.ordinal());
	}

	/** The allele that counts: the primary if dominant, else the secondary if dominant, else the primary. */
	public String active(Gene gene) {
		return secondaryIsActive(gene) ? pair(gene).secondary() : pair(gene).primary();
	}

	/** The other allele of the pair. */
	public String inactive(Gene gene) {
		return secondaryIsActive(gene) ? pair(gene).primary() : pair(gene).secondary();
	}

	private boolean secondaryIsActive(Gene gene) {
		Pair pair = pair(gene);
		return !dominant(gene, pair.primary()) && dominant(gene, pair.secondary());
	}

	private static boolean dominant(Gene gene, String allele) {
		return gene == Gene.SPECIES ? BeeTables.SPECIES.get(allele).dominant() : BeeTables.ALLELES.get(allele).dominant();
	}

	private Object value(Gene gene) {
		return BeeTables.ALLELES.get(active(gene)).value();
	}

	/** The id of the active species. */
	public String species() {
		return active(Gene.SPECIES);
	}

	public float speed() {
		return (Float) value(Gene.SPEED);
	}

	public int lifespan() {
		return (Integer) value(Gene.LIFESPAN);
	}

	public int fertility() {
		return (Integer) value(Gene.FERTILITY);
	}

	public Tolerance temperatureTolerance() {
		return (Tolerance) value(Gene.TEMPERATURE_TOLERANCE);
	}

	public boolean nocturnal() {
		return (Boolean) value(Gene.NOCTURNAL);
	}

	public Tolerance humidityTolerance() {
		return (Tolerance) value(Gene.HUMIDITY_TOLERANCE);
	}

	public boolean tolerantFlyer() {
		return (Boolean) value(Gene.TOLERANT_FLYER);
	}

	public boolean caveDwelling() {
		return (Boolean) value(Gene.CAVE_DWELLING);
	}

	/** The id of the active flower allele. */
	public String flowerProvider() {
		return active(Gene.FLOWER_PROVIDER);
	}

	public int flowering() {
		return (Integer) value(Gene.FLOWERING);
	}

	/** The size of the area in x, y and z. */
	public int[] territory() {
		Territory size = (Territory) value(Gene.TERRITORY);
		return new int[] {size.x(), size.y(), size.z()};
	}

	/** The id of the active effect allele. */
	public String effect() {
		return active(Gene.EFFECT);
	}
}
