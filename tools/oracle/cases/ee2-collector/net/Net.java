import com.goodoldtimes.ee2.energy.CollectorLevel;
import com.goodoldtimes.ee2.energy.CollectorRule;
import com.goodoldtimes.ee2.energy.EmcNode;
import com.goodoldtimes.ee2.energy.EnergySlots;
import com.goodoldtimes.ee2.energy.EnergyStack;
import com.goodoldtimes.ee2.energy.Neighbours;
import ee.Collector;
import ee.EEBase;
import ee.EEItem;
import ee.EEMaps;
import ee.IEEPowerNet;
import ee.ItemKleinStar;
import ee.TileAlchChest;
import ee.TileCollector;
import ee.TileCollector2;
import ee.TileCollector3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Machines side by side, each of them twice: the original's in its stub world, and ours. Both nets start equal, and
 * are ticked in the same order. Copied beside the original by slice.py, for the cases ee2-collector and ee2-relay.
 */
class Net {
	/** Up, down, +z, -z, +x, -x. */
	private static final int[][] SIDES = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};
	/** Up, down, +x, -x, +z, -z: only the first chest found is used, full or not. */
	private static final int[][] CHEST_SIDES = {SIDES[0], SIDES[1], SIDES[4], SIDES[5], SIDES[2], SIDES[3]};
	static final Item STONE = new Item(4);
	/** Worth something, worn or whole. */
	static final Item TOOL = new Item(257, 1, 250);
	/** Worth nothing. */
	static final Item BEDROCK = new Item(7);
	static final Item BUCKET = new Item(325);
	/** The fuels the other mods add, as those mods have them: only the oil bucket does not stack, and leaves its bucket. */
	static final Item LAVA_CELL = new Item(1021);
	static final Item URANIUM_DROP = new Item(1022);
	static final Item OIL_BUCKET = new Item(1023, 1, 0).leaves(BUCKET);
	/** Metadata 0 is the ruby and 6 the nikolite. */
	private static final Item RED_POWER_RESOURCE = new Item(1257);
	private static final int NIKOLITE = 6;
	private static final ItemStack[] FUELS = {new ItemStack(Item.COAL), new ItemStack(Item.REDSTONE), new ItemStack(Item.GUNPOWDER),
			new ItemStack(Item.GLOWSTONE_DUST), new ItemStack(EEItem.alchemicalCoal), new ItemStack(Item.BLAZE_POWDER), new ItemStack(Item.BLAZE_ROD),
			new ItemStack(Block.GLOWSTONE.id, 1, 0), new ItemStack(EEItem.mobiusFuel), new ItemStack(EEItem.aeternalisFuel),
			new ItemStack(LAVA_CELL), new ItemStack(URANIUM_DROP), nikolite(1), new ItemStack(OIL_BUCKET)};
	static final Item[] STARS = {EEItem.kleinStar1, EEItem.kleinStar2, EEItem.kleinStar3, EEItem.kleinStar4, EEItem.kleinStar5, EEItem.kleinStar6};
	private static final String[] STAR_NAMES = {"ein", "zwei", "drei", "vier", "sphere", "omega"};
	private static final Map<List<Integer>, String> NAMES = new HashMap<>();
	/** Id and metadata. */
	private static final Map<String, List<Integer>> KINDS = new HashMap<>();

	static {
		name(263, 0, "minecraft:coal", 128);
		name(331, 0, "minecraft:redstone", 64);
		name(289, 0, "minecraft:gunpowder", 192);
		name(348, 0, "minecraft:glowstone_dust", 384);
		name(1001, 0, "good-old-times:alchemical_coal", 512);
		name(377, 0, "minecraft:blaze_powder", 768);
		name(369, 0, "minecraft:blaze_rod", 1536);
		name(Block.GLOWSTONE.id, 0, "minecraft:glowstone", 1536);
		name(1002, 0, "good-old-times:mobius_fuel", 2048);
		name(1003, 0, "good-old-times:aeternalis_fuel", 8192);
		name(1004, 0, "good-old-times:dark_matter", 139264);
		name(4, 0, "minecraft:cobblestone", 1);
		name(257, 0, "minecraft:iron_pickaxe", 776);
		name(7, 0, "minecraft:bedrock", 0);
		for (int i = 0; i < STARS.length; i++) {
			name(STARS[i].id, 0, "good-old-times:klein_star_" + STAR_NAMES[i], 24576 << 2 * i);
		}
		name(263, 1, "minecraft:charcoal", 32);
		name(BUCKET.id, 0, "minecraft:bucket", 768);
		name(LAVA_CELL.id, 0, "good-old-times:lava_cell", 128);
		name(URANIUM_DROP.id, 0, "good-old-times:uranium_drop", 4096);
		name(OIL_BUCKET.id, 0, "good-old-times:oil_bucket", 2816);
		name(RED_POWER_RESOURCE.id, 0, "good-old-times:ruby", 1024);
		name(RED_POWER_RESOURCE.id, NIKOLITE, "good-old-times:nikolite", 128);
		EEMaps.InitFuelItems();
		EEMaps.addFuelItem(LAVA_CELL.id);
		EEMaps.addFuelItem(URANIUM_DROP.id);
		EEMaps.addFuelItem(OIL_BUCKET.id);
		EEMaps.addFuelItem(RED_POWER_RESOURCE.id, NIKOLITE);
	}

	/** A machine in both nets. */
	interface Machine {
		void tick();

		/** All that can be seen of the original's, stock and points of the stars apart. */
		String original();

		String ours();
	}

	final World world = new World();
	final List<Machine> machines = new ArrayList<>();
	/** Every delivery to a taker, in order. */
	private final StringBuilder originalLog = new StringBuilder();
	private final StringBuilder oursLog = new StringBuilder();
	private final List<String> drops = new ArrayList<>();
	/** Ours did what the original does wrong on purpose, losing items; from there on the two are not the same net. */
	boolean fixed;
	private final Map<List<Integer>, EmcNode> nodes = new HashMap<>();
	private final Map<List<Integer>, EnergyStack[]> chests = new HashMap<>();

	private static void name(int id, int metadata, String name, int emc) {
		NAMES.put(List.of(id, metadata), name);
		KINDS.put(name, List.of(id, metadata));
		if (emc > 0) {
			values(id).put(metadata, emc);
		}
	}

	@SuppressWarnings("unchecked")
	private static Map<Integer, Integer> values(int id) {
		return (Map<Integer, Integer>) EEMaps.alchemicalValues.computeIfAbsent(id, key -> new HashMap<Integer, Integer>());
	}

	/** The reciprocal ours is given, of the factor the original reads. */
	static float reciprocal() {
		return 1.0F / EEBase.factor;
	}

	static ItemStack star(int level, int points) {
		ItemStack star = new ItemStack(STARS[level - 1], 1);
		star.points = points;
		((ItemKleinStar) star.getItem()).onUpdate(star);
		return star;
	}

	static ItemStack stack(Item item, int size) {
		return new ItemStack(item, size);
	}

	static ItemStack nikolite(int size) {
		return new ItemStack(RED_POWER_RESOURCE.id, size, NIKOLITE);
	}

	/** At most what one stack holds. */
	static ItemStack fuel(Random random, int size) {
		ItemStack fuel = FUELS[random.nextInt(FUELS.length)].copy();
		fuel.size = Math.min(size, fuel.getMaxSize());
		return fuel;
	}

	/** Often full or almost, and often a fuel. */
	static ItemStack randomStack(Random random) {
		int size = random.nextInt(3) == 0 ? 64 : random.nextInt(4) == 0 ? 63 : 1 + random.nextInt(random.nextBoolean() ? 3 : 64);
		return switch (random.nextInt(14)) {
			case 0 -> stack(EEItem.darkMatter, size);
			case 1 -> stack(random.nextBoolean() ? STONE : BEDROCK, size);
			case 2 -> new ItemStack(TOOL.id, 1, random.nextInt(250));
			case 3 -> new ItemStack(Item.COAL.id, size, 1);
			case 4, 5 -> randomStar(random);
			default -> fuel(random, size);
		};
	}

	static ItemStack randomStar(Random random) {
		int level = random.nextInt(3) == 0 ? 1 + random.nextInt(6) : 1;
		int capacity = 50000 << 2 * (level - 1);
		return star(level, switch (random.nextInt(6)) {
			case 0 -> 0;
			case 1 -> capacity;
			case 2 -> capacity - 1 - random.nextInt(1000);
			case 3 -> random.nextInt(120);
			default -> random.nextInt(capacity);
		});
	}

	static EnergyStack ours(ItemStack stack) {
		if (stack == null) {
			return null;
		}
		boolean worn = stack.id == TOOL.id && stack.metadata > 0;
		String name = NAMES.get(List.of(stack.id, stack.isDamageable() ? 0 : stack.metadata));
		return new EnergyStack(name, stack.size, stack.points, worn ? stack.metadata : null);
	}

	/** One item, as the original has it. */
	private static ItemStack original(EnergyStack stack) {
		List<Integer> kind = KINDS.get(stack.id());
		for (int i = 0; i < STARS.length; i++) {
			if (STARS[i].id == kind.get(0)) {
				return star(i + 1, (int) stack.points());
			}
		}
		return new ItemStack(kind.get(0), 1, stack.data() == null ? kind.get(1) : (Integer) stack.data());
	}

	/** The value the caller of the rules gives, from the original's own tables; so are the rest of {@link #ITEMS}. */
	static int emc(EnergyStack stack) {
		return EEMaps.getEMC(original(stack));
	}

	private static final CollectorRule.Items ITEMS = new CollectorRule.Items() {
		@Override
		public int emc(EnergyStack stack) {
			return Net.emc(stack);
		}

		@Override
		public boolean isFuel(EnergyStack stack) {
			return EEMaps.isFuel(original(stack));
		}

		@Override
		public int maxCount(EnergyStack stack) {
			return original(stack).getMaxSize();
		}

		@Override
		public EnergyStack remainder(EnergyStack stack) {
			Item item = original(stack).getItem();
			return item.hasRecipeRemainder() ? ours(new ItemStack(item.getRecipeRemainder())) : null;
		}
	};

	/** Our slots, starting with what the original's hold. */
	static EnergyStack[] ours(ItemStack[] items) {
		return Arrays.stream(items).map(Net::ours).toArray(EnergyStack[]::new);
	}

	static EnergySlots slots(EnergyStack[] items) {
		return new EnergySlots() {
			@Override
			public EnergyStack get(int slot) {
				return items[slot];
			}

			@Override
			public void set(int slot, EnergyStack stack) {
				items[slot] = stack;
			}
		};
	}

	static String text(EnergyStack[] items) {
		StringBuilder text = new StringBuilder();
		for (EnergyStack item : items) {
			text.append(item == null ? " -" : " " + item.id().substring(item.id().indexOf(':') + 1) + "x" + item.count()
					+ (item.points() > 0 ? "(" + item.points() + ")" : "") + (item.data() == null ? "" : "#" + item.data()));
		}
		return text.toString();
	}

	void put(int x, int y, int z, BlockEntity original, EmcNode ours, Machine machine) {
		original.x = x;
		original.y = y;
		original.z = z;
		original.world = world;
		world.blockEntities.put(List.of(x, y, z), original);
		if (ours != null) {
			nodes.put(List.of(x, y, z), ours);
		}
		machines.add(machine);
	}

	Neighbours around(int x, int y, int z) {
		return side -> nodes.get(List.of(x + SIDES[side][0], y + SIDES[side][1], z + SIDES[side][2]));
	}

	/** A place beside one taken, still free. */
	int[] freePlace(Random random) {
		List<List<Integer>> taken = world.blockEntities.keySet().stream().sorted((a, b) -> a.toString().compareTo(b.toString())).toList();
		while (true) {
			List<Integer> from = taken.isEmpty() ? List.of(0, 0, 0) : taken.get(random.nextInt(Math.min(3, taken.size())));
			int[] side = SIDES[random.nextInt(6)];
			int[] at = {from.get(0) + side[0], from.get(1) + side[1], from.get(2) + side[2]};
			if (!world.blockEntities.containsKey(List.of(at[0], at[1], at[2]))) {
				return at;
			}
		}
	}

	static int[] side(int side) {
		return SIDES[side];
	}

	CollectorMachine collector(int[] at, int level, ItemStack[] items, int store, int accumulated) {
		return new CollectorMachine(at, level, items, store, accumulated);
	}

	CollectorMachine randomCollector(int[] at, Random random) {
		int level = 1 + random.nextInt(3);
		int size = CollectorLevel.values()[level - 1].slots();
		int limit = CollectorLevel.values()[level - 1].limit();
		ItemStack[] items = new ItemStack[size];
		int full = random.nextInt(5) == 0 ? 0 : random.nextInt(5) == 0 ? 20 : random.nextInt(11);
		ItemStack few = random.nextInt(3) == 0 ? randomStack(random) : null;
		for (int i = 0; i < size - 1; i++) {
			if (random.nextInt(20) < full * 2) {
				items[i] = few != null && random.nextBoolean() ? few.copy() : randomStack(random);
			}
		}
		if (random.nextBoolean()) {
			items[size - 1] = random.nextInt(4) == 0 ? randomStack(random) : fuel(random, 1);
		}
		int store = switch (random.nextInt(5)) {
			case 0 -> limit - random.nextInt(300);
			case 1, 2 -> random.nextInt(limit);
			case 3 -> random.nextInt(100) - 10;
			default -> random.nextInt(40_000);
		};
		return collector(at, level, items, store, random.nextInt(4) == 0 ? random.nextInt(random.nextBoolean() ? 100 : 200_000) : 0);
	}

	/** Takes up to {@code cap}, uses {@code use} per tick, and may ask for a bonus without being a relay. */
	void taker(int[] at, int cap, int use, int bonus) {
		new TakerMachine(at, cap, use, bonus);
	}

	void chest(int[] at, int size, boolean alchemical, Random random) {
		ChestBlockEntity chest = alchemical ? new TileAlchChest(size) : new ChestBlockEntity(size);
		for (int i = 0; random != null && i < size; i++) {
			chest.items[i] = random.nextInt(3) == 0 ? null : randomStack(random);
		}
		EnergyStack[] ours = ours(chest.items);
		chests.put(List.of(at[0], at[1], at[2]), ours);
		put(at[0], at[1], at[2], chest, null, new Machine() {
			@Override
			public void tick() {
			}

			@Override
			public String original() {
				return "chest" + text(Net.ours(chest.items));
			}

			@Override
			public String ours() {
				return "chest" + text(ours);
			}
		});
	}

	/** Ticks both nets once, in the order the machines were put; says where they differ, or null. */
	String tick() {
		for (Machine machine : machines) {
			machine.tick();
		}
		StringBuilder original = new StringBuilder(originalLog);
		StringBuilder ours = new StringBuilder(oursLog);
		world.entities.forEach(entity -> original.append(" drop").append(text(new EnergyStack[] {ours(entity.item)})));
		drops.forEach(ours::append);
		for (Machine machine : machines) {
			original.append("\n      ").append(machine.original());
			ours.append("\n      ").append(machine.ours());
		}
		originalLog.setLength(0);
		oursLog.setLength(0);
		return original.toString().equals(ours.toString()) ? null : "\n    original=" + original + "\n    ours=    " + ours;
	}

	final class CollectorMachine implements Machine, CollectorRule.Outlet {
		final Collector original;
		final CollectorRule rule;
		final EnergyStack[] items;
		private final int[] at;

		private CollectorMachine(int[] at, int level, ItemStack[] items, int store, int accumulated) {
			this.at = at;
			original = level == 1 ? new TileCollector() : level == 2 ? new TileCollector2() : new TileCollector3();
			if (original.items.length != items.length || original.getLightValue() != CollectorLevel.values()[level - 1].light()) {
				throw new IllegalStateException("slots or light of level " + level);
			}
			this.items = Net.ours(items);
			original.items = items;
			original.collectorSunTime = store;
			original.accumulate = accumulated;
			rule = new CollectorRule(CollectorLevel.values()[level - 1], slots(this.items), around(at[0], at[1], at[2]), ITEMS, this);
			rule.load(store, accumulated);
			put(at[0], at[1], at[2], original, rule, this);
		}

		@Override
		public void tick() {
			original.tick();
			rule.tick(world.light, world.dimension.yeetsWater, reciprocal());
		}

		@Override
		public String original() {
			return "collector " + original.collectorSunTime + " +" + original.accumulate + " sun " + original.currentSunStatus + " progress "
					+ original.currentFuelProgress + " " + original.isUsingPower + text(Net.ours(original.items));
		}

		@Override
		public String ours() {
			return "collector " + rule.store() + " +" + rule.accumulated() + " sun " + rule.sun() + " progress "
					+ rule.progress() + " " + rule.working() + text(items);
		}

		@Override
		public boolean store(EnergyStack stack) {
			for (int[] side : CHEST_SIDES) {
				EnergyStack[] chest = chests.get(List.of(at[0] + side[0], at[1] + side[1], at[2] + side[2]));
				if (chest != null) {
					boolean stored = storeIn(chest, stack);
					// The original makes rubies of a full stack of nikolite: the metadata is lost.
					fixed |= stored && stack.count() > 1 && stack.id().endsWith(":nikolite");
					return stored;
				}
			}
			return false;
		}

		private static boolean storeIn(EnergyStack[] chest, EnergyStack stack) {
			for (int i = 0; i < chest.length; i++) {
				if (chest[i] != null && chest[i].withCount(1).equals(stack.withCount(1)) && chest[i].count() + stack.count() <= ITEMS.maxCount(stack)) {
					chest[i] = chest[i].withCount(chest[i].count() + stack.count());
					return true;
				}
			}
			int free = Arrays.asList(chest).indexOf(null);
			if (free >= 0) {
				chest[free] = stack;
			}
			return free >= 0;
		}

		@Override
		public void drop(EnergyStack stack) {
			// The original puts one bucket in place of a stack of oil buckets. No lock here is a bucket.
			fixed |= stack.id().equals("minecraft:bucket");
			drops.add(" drop" + text(new EnergyStack[] {stack}));
		}
	}

	private final class TakerMachine extends BlockEntity implements Machine, IEEPowerNet, EmcNode {
		private final int number = machines.size();
		private final int cap;
		private final int use;
		private final int bonus;
		private int originalHeld;
		private int oursHeld;

		private TakerMachine(int[] at, int cap, int use, int bonus) {
			this.cap = cap;
			this.use = use;
			this.bonus = bonus;
			put(at[0], at[1], at[2], this, this, this);
		}

		@Override
		public boolean receiveEnergy(int scaled, byte side, boolean commit) {
			if (scaled > cap - originalHeld) {
				return false;
			}
			if (commit) {
				originalHeld += scaled;
				originalLog.append(' ').append(number).append(':').append(scaled);
			}
			return true;
		}

		@Override
		public boolean receive(int scaled, boolean commit) {
			if (scaled > cap - oursHeld) {
				return false;
			}
			if (commit) {
				oursHeld += scaled;
				oursLog.append(' ').append(number).append(':').append(scaled);
			}
			return true;
		}

		@Override
		public int relayBonus() {
			return bonus;
		}

		@Override
		public boolean sendEnergy(int scaled, byte side, boolean commit) {
			return false;
		}

		@Override
		public boolean passEnergy(int scaled, byte side, boolean commit) {
			return false;
		}

		@Override
		public void sendAllPackets(int scaled) {
		}

		@Override
		public void tick() {
			originalHeld = Math.max(0, originalHeld - use);
			oursHeld = Math.max(0, oursHeld - use);
		}

		@Override
		public String original() {
			return "taker " + originalHeld;
		}

		@Override
		public String ours() {
			return "taker " + oursHeld;
		}
	}
}
