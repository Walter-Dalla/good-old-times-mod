import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.BeeTables.Mutation;
import com.goodoldtimes.forestry.apiculture.BeeTables.Species;
import com.goodoldtimes.forestry.apiculture.BeeTables.Territory;
import com.goodoldtimes.forestry.apiculture.BeeTables.Tolerance;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.EnumHumidity;
import forestry.api.apiculture.EnumTemperature;
import forestry.api.apiculture.EnumTolerance;
import forestry.api.apiculture.IAllele;
import forestry.api.apiculture.IAlleleSpecies;
import forestry.api.apiculture.IChromosome;
import forestry.api.apiculture.IFlowerProvider;
import forestry.api.apiculture.IMutation;
import forestry.apiculture.genetics.Allele;
import forestry.apiculture.genetics.AlleleArea;
import forestry.apiculture.genetics.AlleleFlowers;
import forestry.apiculture.genetics.AlleleTolerance;
import forestry.apiculture.genetics.Bee;
import forestry.apiculture.genetics.Calendar;
import forestry.apiculture.genetics.Chromosome;
import forestry.apiculture.genetics.EnumChromosome;
import forestry.apiculture.genetics.Genome;
import forestry.apiculture.genetics.MutationTimeLimited;
import forestry.utils.Vect;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.minecraft.world.World;

/** The original's genetics, fed with the alleles and the mutations of our tables and answering in our ids. */
final class Original {
	private static final class SpeciesAllele extends Allele implements IAlleleSpecies {
		private final Species row;

		SpeciesAllele(int id, Species row) {
			super(id, row.dominant());
			this.row = row;
		}

		@Override
		public EnumTemperature getTemperature() {
			return EnumTemperature.valueOf(row.temperature().toUpperCase(Locale.ROOT));
		}

		@Override
		public EnumHumidity getHumidity() {
			return EnumHumidity.valueOf(row.humidity().toUpperCase(Locale.ROOT));
		}
	}

	/** Sees no flower anywhere, and writes down where it was asked. */
	private static final class NoFlower implements IFlowerProvider {
		private final List<List<Integer>> asked = new ArrayList<>();

		@Override
		public boolean isAcceptedFlower(World world, int species, int x, int y, int z) {
			asked.add(List.of(x, y, z));
			return false;
		}

		@Override
		public boolean growFlower(World world, int species, int x, int y, int z) {
			return false;
		}

		@Override
		public String getDescription() {
			return "";
		}
	}

	/** Biome ids of the climates start here; below it are those of 1.2.5, by their place in the table. */
	private static final int CLIMATES = 100;

	private final List<String> names = new ArrayList<>();
	private final Map<String, IAllele> alleles = new HashMap<>();
	private final Map<IMutation, String> mutations = new HashMap<>();
	private final List<String> biomes = List.copyOf(BeeTables.CLIMATE.keySet());
	private final World world = new World();
	private final NoFlower flowers = new NoFlower();
	private List<String> mutated;

	Original() {
		for (Species row : BeeTables.SPECIES.values()) {
			add(row.id(), new SpeciesAllele(names.size(), row));
		}
		for (BeeTables.Allele row : BeeTables.ALLELES.values()) {
			int id = names.size();
			add(row.id(), switch (row.value()) {
				case Tolerance tolerance -> new AlleleTolerance(id, tolerance(tolerance), row.dominant());
				case Territory size -> new AlleleArea(id, new Vect(size.x(), size.y(), size.z()), row.dominant());
				case String kind -> new AlleleFlowers(id, flowers, row.dominant());
				default -> new Allele(id, row.dominant());
			});
		}
		for (Mutation row : BeeTables.MUTATIONS) {
			if (row.registered()) {
				mutations.put(mutation(row), row.id());
			}
		}
		BeeManager.breedingManager = where -> mutation -> mutated.add(mutations.get(mutation));
		for (Temperature temperature : Temperature.values()) {
			for (Humidity humidity : Humidity.values()) {
				EnumTemperature.getBiomeIds(EnumTemperature.valueOf(temperature.name())).add(climate(temperature, humidity));
				EnumHumidity.getBiomeIds(EnumHumidity.valueOf(humidity.name())).add(climate(temperature, humidity));
			}
		}
	}

	private void add(String name, IAllele allele) {
		names.add(name);
		alleles.put(name, allele);
	}

	private static EnumTolerance tolerance(Tolerance tolerance) {
		return EnumTolerance.valueOf(tolerance.degree() == 0 ? "NONE" : tolerance.direction() + "_" + tolerance.degree());
	}

	private forestry.apiculture.genetics.Mutation mutation(Mutation row) {
		IAllele[] template = new IAllele[EnumChromosome.values().length];
		template[EnumChromosome.SPECIES.ordinal()] = alleles.get(row.result());
		BeeTables.SPECIES.get(row.result()).template()
				.forEach((gene, allele) -> template[EnumChromosome.valueOf(gene.toUpperCase(Locale.ROOT)).ordinal()] = alleles.get(allele));
		IAllele a = alleles.get(row.a());
		IAllele b = alleles.get(row.b());
		int[] dates = row.fromToDayMonth();
		// each one adds itself to the list of the original
		var mutation = dates.length == 0 ? new forestry.apiculture.genetics.Mutation(a, b, template, row.chance())
				: new MutationTimeLimited(a, b, template, row.chance(), new MutationTimeLimited.DayMonth(dates[0], dates[1]),
						new MutationTimeLimited.DayMonth(dates[2], dates[3]));
		row.biomes().forEach(biome -> mutation.restrictBiome(biomes.indexOf(biome)));
		return mutation;
	}

	private static int climate(Temperature temperature, Humidity humidity) {
		return CLIMATES + temperature.ordinal() * Humidity.values().length + humidity.ordinal();
	}

	private Genome genome(com.goodoldtimes.forestry.apiculture.Genome ours) {
		IChromosome[] chromosomes = new Chromosome[EnumChromosome.values().length];
		for (Gene gene : Gene.values()) {
			Pair pair = ours.pair(gene);
			chromosomes[EnumChromosome.valueOf(gene.name()).ordinal()] = new Chromosome(alleles.get(pair.primary()), alleles.get(pair.secondary()));
		}
		return new Genome(chromosomes);
	}

	private String name(IAllele allele) {
		return names.get(allele.getId());
	}

	/** The active and the inactive allele. */
	Pair activeAndInactive(com.goodoldtimes.forestry.apiculture.Genome ours, Gene gene) {
		Genome genome = genome(ours);
		int place = EnumChromosome.valueOf(gene.name()).ordinal();
		return new Pair(name(genome.getActiveAllele(place)), name(genome.getInactiveAllele(place)));
	}

	/** One of the young, all its pairs; the ids of its mutations go to {@code happened}. */
	List<Pair> offspring(com.goodoldtimes.forestry.apiculture.Genome queen, com.goodoldtimes.forestry.apiculture.Genome mate, String biome,
			int day, int month, Random random, List<String> happened) {
		Calendar.day = day;
		Calendar.month = month;
		world.random = random;
		mutated = happened;
		Bee bee = new Bee(genome(queen));
		bee.mate = genome(mate);
		IChromosome[] young = ((Bee) bee.createOffspring(world, biomes.indexOf(biome), 0, 0, 0)).genome.getChromosomes();
		List<Pair> pairs = new ArrayList<>();
		for (Gene gene : Gene.values()) {
			IChromosome chromosome = young[EnumChromosome.valueOf(gene.name()).ordinal()];
			pairs.add(new Pair(name(chromosome.getPrimaryAllele()), name(chromosome.getSecondaryAllele())));
		}
		return pairs;
	}

	boolean accepts(com.goodoldtimes.forestry.apiculture.Genome ours, Temperature temperature, Humidity humidity) {
		return new Bee(genome(ours)).checkBiomeHazard(world, climate(temperature, humidity), 0, 0, 0);
	}

	/** Where a bee with this territory looks for flowers, in order. */
	List<List<Integer>> scan(int[] territory) {
		Genome genome = genome(com.goodoldtimes.forestry.apiculture.Genome.template("forest"));
		genome.getChromosomes()[EnumChromosome.TERRITORY.ordinal()] =
				new Chromosome(new AlleleArea(-1, new Vect(territory[0], territory[1], territory[2])));
		flowers.asked.clear();
		new Bee(genome).hasFlower(world, 0, 0, 0, 0);
		return List.copyOf(flowers.asked);
	}
}
