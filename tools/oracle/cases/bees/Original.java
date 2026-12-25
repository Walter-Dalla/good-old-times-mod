import com.goodoldtimes.forestry.apiculture.BeeTables;
import com.goodoldtimes.forestry.apiculture.BeeTables.Ee2Requirement;
import com.goodoldtimes.forestry.apiculture.BeeTables.Mutation;
import com.goodoldtimes.forestry.apiculture.BeeTables.Product;
import com.goodoldtimes.forestry.apiculture.BeeTables.Species;
import com.goodoldtimes.forestry.apiculture.BeeTables.Territory;
import com.goodoldtimes.forestry.apiculture.BeeTables.Tolerance;
import com.goodoldtimes.forestry.apiculture.ClimateRule;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Humidity;
import com.goodoldtimes.forestry.apiculture.ClimateRule.Temperature;
import com.goodoldtimes.forestry.apiculture.Genome.Gene;
import com.goodoldtimes.forestry.apiculture.Genome.Pair;
import forestry.EnumErrorCode;
import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.EnumHumidity;
import forestry.api.apiculture.EnumTemperature;
import forestry.api.apiculture.EnumTolerance;
import forestry.api.apiculture.IAllele;
import forestry.api.apiculture.IAlleleSpecies;
import forestry.api.apiculture.IChromosome;
import forestry.api.apiculture.IFlowerProvider;
import forestry.api.apiculture.IMutation;
import forestry.apiculture.FlowerProviderNetherwart;
import forestry.apiculture.FlowerProviderWheat;
import forestry.apiculture.genetics.Allele;
import forestry.apiculture.genetics.AlleleArea;
import forestry.apiculture.genetics.AlleleBoolean;
import forestry.apiculture.genetics.AlleleFloat;
import forestry.apiculture.genetics.AlleleFlowers;
import forestry.apiculture.genetics.AlleleInteger;
import forestry.apiculture.genetics.AlleleTolerance;
import forestry.apiculture.genetics.Bee;
import forestry.apiculture.genetics.Calendar;
import forestry.apiculture.genetics.Chromosome;
import forestry.apiculture.genetics.EnumChromosome;
import forestry.apiculture.genetics.Genome;
import forestry.apiculture.genetics.IJubilanceProvider;
import forestry.apiculture.genetics.JubilanceDefault;
import forestry.apiculture.genetics.JubilanceReqRes;
import forestry.apiculture.genetics.MutationEMC;
import forestry.apiculture.genetics.MutationTimeLimited;
import forestry.utils.Vect;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

/** The original's genetics, fed with the alleles and the mutations of our tables and answering in our ids. */
final class Original {
	private static final class SpeciesAllele extends Allele implements IAlleleSpecies {
		private final Species row;
		private final IJubilanceProvider jubilance;

		SpeciesAllele(int id, Species row) {
			super(id, row.dominant());
			this.row = row;
			jubilance = row.jubilanceBlock() == null ? new JubilanceDefault()
					: new JubilanceReqRes(new ItemStack(EE2_BLOCK, row.jubilanceBlock().meta(), null));
		}

		/** The original's map has no order of its own: here it is that of the table, given to both sides. */
		private static HashMap<ItemStack, Integer> inTableOrder(List<Product> products) {
			HashMap<ItemStack, Integer> map = new LinkedHashMap<>();
			products.forEach(product -> map.put(new ItemStack(1, 0, product), product.chance()));
			return map;
		}

		@Override
		public HashMap<ItemStack, Integer> getProducts() {
			return inTableOrder(row.products());
		}

		@Override
		public HashMap<ItemStack, Integer> getSpecialty() {
			return inTableOrder(row.specialties());
		}

		@Override
		public boolean isJubilant(World world, int biome, int x, int y, int z) {
			return jubilance.isJubilant(world, biome, this, x, y, z);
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

	/** Writes down where it was asked for a flower or for a place to grow one. */
	private static final class Flowers implements IFlowerProvider {
		private final List<List<Integer>> asked = new ArrayList<>();
		private boolean everywhere;
		/** The try that grows, from 1. */
		private int growsAt;

		@Override
		public boolean isAcceptedFlower(World world, int species, int x, int y, int z) {
			asked.add(List.of(x, y, z));
			return everywhere;
		}

		@Override
		public boolean growFlower(World world, int species, int x, int y, int z) {
			asked.add(List.of(x, y, z));
			return asked.size() == growsAt;
		}

		@Override
		public String getDescription() {
			return "";
		}
	}

	/** Biome ids of the climates start here; below it are those of 1.2.5, by their place in the table. */
	private static final int CLIMATES = 100;
	/** A biome in no list of the original. */
	private static final int NO_LEVEL = 99;
	/** The block with the two matter blocks, by metadata; 0 below the apiary is anything else. */
	private static final int EE2_BLOCK = 200;

	/** By level, from 1. */
	private static final List<Class<? extends BlockEntity>> RELAYS = List.of(ee.TileRelay.class, ee.TileRelay2.class, ee.TileRelay3.class);
	/** The offsets in x and z of the sides, in the order of ours. */
	private static final List<List<Integer>> SIDES = List.of(List.of(1, 0), List.of(-1, 0), List.of(0, 1), List.of(0, -1));

	private final List<String> names = new ArrayList<>();
	private final Map<String, IAllele> alleles = new HashMap<>();
	private final Map<IMutation, String> mutations = new HashMap<>();
	private final List<String> biomes = List.copyOf(BeeTables.CLIMATE.keySet());
	private final World world = new World();
	private final Flowers flowers = new Flowers();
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
				case Boolean value -> new AlleleBoolean(id, value, row.dominant());
				case Integer value -> new AlleleInteger(id, value, row.dominant());
				case Float value -> new AlleleFloat(id, value, row.dominant());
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
		for (String biome : biomes) {
			EnumTemperature.getBiomeIds(EnumTemperature.valueOf(ClimateRule.temperature125(biome).name())).add(biomes.indexOf(biome));
			EnumHumidity.getBiomeIds(EnumHumidity.valueOf(ClimateRule.humidity125(biome).name())).add(biomes.indexOf(biome));
		}
		Biome.DESERT.id = biomes.indexOf("desert");
		Biome.DESERT_HILLS.id = biomes.indexOf("desert_hills");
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
		var mutation = row.ee2() != null ? ee2Mutation(a, b, template, row.chance(), row.ee2())
				: dates.length == 0 ? new forestry.apiculture.genetics.Mutation(a, b, template, row.chance())
				: new MutationTimeLimited(a, b, template, row.chance(), new MutationTimeLimited.DayMonth(dates[0], dates[1]),
						new MutationTimeLimited.DayMonth(dates[2], dates[3]));
		row.biomes().forEach(biome -> mutation.restrictBiome(biomes.indexOf(biome)));
		return mutation;
	}

	private static forestry.apiculture.genetics.Mutation ee2Mutation(IAllele a, IAllele b, IAllele[] template, int chance, Ee2Requirement asked) {
		Class<? extends BlockEntity> relay = RELAYS.get(asked.relay() - 1);
		try {
			return new MutationEMC(a, b, template, chance, new ItemStack(EE2_BLOCK, asked.blockBelow().meta(), null), relay,
					relay.getField("scaledEnergy"), asked.emc());
		} catch (NoSuchFieldException e) {
			throw new IllegalStateException(e);
		}
	}

	/**
	 * Puts a matter block below the apiary, by its metadata, 0 for none, and relays on its sides.
	 *
	 * @param relays the level of the relay of each side, 0 for none, and its stock
	 */
	void surround(int metaBelow, List<int[]> relays) {
		world.blockBelow = metaBelow == 0 ? 0 : EE2_BLOCK;
		world.metadataBelow = metaBelow;
		world.beside.clear();
		for (int side = 0; side < SIDES.size(); side++) {
			int[] relay = relays.get(side);
			if (relay[0] > 0) {
				world.beside.put(SIDES.get(side), relay(relay[0], relay[1]));
			}
		}
	}

	private static BlockEntity relay(int level, int stock) {
		try {
			BlockEntity relay = RELAYS.get(level - 1).getConstructor().newInstance();
			relay.getClass().getField("scaledEnergy").setInt(relay, stock);
			return relay;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	/** The stock of the relay on each side, 0 where there is none. */
	List<Integer> stocks() {
		List<Integer> stocks = new ArrayList<>();
		for (List<Integer> side : SIDES) {
			BlockEntity relay = world.beside.get(side);
			try {
				stocks.add(relay == null ? 0 : relay.getClass().getField("scaledEnergy").getInt(relay));
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
		return stocks;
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

	/** The name of the error, as the original spells it; a biome that is not of the table has no level. */
	String working(com.goodoldtimes.forestry.apiculture.Genome ours, String biome, boolean raining, boolean day, int light, boolean openSky) {
		world.raining = raining;
		world.sunny = day;
		world.light = light;
		world.sky = openSky;
		int id = biomes.contains(biome) ? biomes.indexOf(biome) : NO_LEVEL;
		int error = new Bee(genome(ours)).isWorking(world, id, 0, 0, 0);
		world.sunny = true;
		return EnumErrorCode.values()[error].name();
	}

	boolean jubilant(String species, Temperature temperature, Humidity humidity) {
		return ((IAlleleSpecies) alleles.get(species)).isJubilant(world, climate(temperature, humidity), 0, 0, 0);
	}

	/** The rows made in a cycle that found a flower. */
	List<Product> produce(com.goodoldtimes.forestry.apiculture.Genome ours, Temperature temperature, Humidity humidity, Random random) {
		world.random = random;
		flowers.everywhere = true;
		ItemStack[] made = new Bee(genome(ours)).produceStacks(world, climate(temperature, humidity), 0, 0, 0);
		flowers.everywhere = false;
		List<Product> products = new ArrayList<>();
		for (ItemStack stack : made) {
			products.add((Product) stack.row);
		}
		return products;
	}

	/** Where a bee tries to grow a flower, in order, when the try {@code growsAt} is the first that works. */
	List<List<Integer>> plant(com.goodoldtimes.forestry.apiculture.Genome ours, int growsAt, Random random) {
		world.random = random;
		flowers.asked.clear();
		flowers.growsAt = growsAt;
		new Bee(genome(ours)).plantFlowerRandom(world, 0, 0, 0, 0);
		return List.copyOf(flowers.asked);
	}

	int grownWart(int age) {
		return grown(new FlowerProviderNetherwart(), Block.NETHER_WART, age);
	}

	int grownWheat(int age) {
		return grown(new FlowerProviderWheat(), Block.WHEAT, age);
	}

	/** The metadata the provider leaves, or -1 when it does nothing. */
	private int grown(IFlowerProvider provider, Block block, int age) {
		world.block = block.id;
		world.metadata = age;
		boolean grew = provider.growFlower(world, 0, 0, 0, 0);
		world.block = 0;
		return grew ? world.metadata : -1;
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
