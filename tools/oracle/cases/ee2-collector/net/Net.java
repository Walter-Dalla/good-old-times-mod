import com.goodoldtimes.ee2.energy.CollectorLevel;
import com.goodoldtimes.ee2.energy.CollectorRule;
import com.goodoldtimes.ee2.energy.EmcNode;
import com.goodoldtimes.ee2.energy.MachineSlots;
import com.goodoldtimes.ee2.energy.MachineStack;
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
	static final Item[] FUELS = {Item.COAL, Item.REDSTONE, Item.GUNPOWDER, Item.GLOWSTONE_DUST, EEItem.alchemicalCoal, Item.BLAZE_POWDER, Item.BLAZE_ROD,
			null, EEItem.mobiusFuel, EEItem.aeternalisFuel};
	static final Item[] STARS = {EEItem.kleinStar1, EEItem.kleinStar2, EEItem.kleinStar3, EEItem.kleinStar4, EEItem.kleinStar5, EEItem.kleinStar6};
	private static final String[] STAR_NAMES = {"ein", "zwei", "drei", "vier", "sphere", "omega"};
	private static final Map<Integer, String> NAMES = new HashMap<>();
	private static final Map<String, Integer> IDS = new HashMap<>();

	static {
		name(263, "minecraft:coal", 128);
		name(331, "minecraft:redstone", 64);
		name(289, "minecraft:gunpowder", 192);
		name(348, "minecraft:glowstone_dust", 384);
		name(1001, "good-old-times:alchemical_coal", 512);
		name(377, "minecraft:blaze_powder", 768);
		name(369, "minecraft:blaze_rod", 1536);
		name(Block.GLOWSTONE.id, "minecraft:glowstone", 1536);
		name(1002, "good-old-times:mobius_fuel", 2048);
		name(1003, "good-old-times:aeternalis_fuel", 8192);
		name(1004, "good-old-times:dark_matter", 139264);
		name(4, "minecraft:cobblestone", 1);
		name(257, "minecraft:iron_pickaxe", 776);
		name(7, "minecraft:bedrock", 0);
		for (int i = 0; i < STARS.length; i++) {
			name(STARS[i].id, "good-old-times:klein_star_" + STAR_NAMES[i], 24576 << 2 * i);
		}
		values(263).put(1, 32);
		EEMaps.InitFuelItems();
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
	private final Map<List<Integer>, EmcNode> nodes = new HashMap<>();
	private final Map<List<Integer>, MachineStack[]> chests = new HashMap<>();

	private static void name(int id, String name, int emc) {
		NAMES.put(id, name);
		IDS.put(name, id);
		if (emc > 0) {
			values(id).put(0, emc);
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
		return item == null ? new ItemStack(Block.GLOWSTONE.id, size, 0) : new ItemStack(item, size);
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
			default -> stack(FUELS[random.nextInt(FUELS.length)], size);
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

	static MachineStack ours(ItemStack stack) {
		if (stack == null) {
			return null;
		}
		if (stack.id == Item.COAL.id && stack.metadata == 1) {
			return MachineStack.of("minecraft:charcoal", stack.size);
		}
		boolean worn = stack.id == TOOL.id && stack.metadata > 0;
		return new MachineStack(NAMES.get(stack.id), stack.size, stack.points, worn ? stack.metadata : null);
	}

	/** The value the caller of the rules gives, from the original's own tables. */
	static int emc(MachineStack stack) {
		if (stack.id().equals("minecraft:charcoal")) {
			return EEMaps.getEMC(Item.COAL.id, 1);
		}
		int id = IDS.get(stack.id());
		for (int i = 0; i < STARS.length; i++) {
			if (STARS[i].id == id) {
				return EEMaps.getEMC(star(i + 1, (int) stack.points()));
			}
		}
		return EEMaps.getEMC(new ItemStack(id, 1, stack.data() == null ? 0 : (Integer) stack.data()));
	}

	/** Our slots, starting with what the original's hold. */
	static MachineStack[] ours(ItemStack[] items) {
		return Arrays.stream(items).map(Net::ours).toArray(MachineStack[]::new);
	}

	static MachineSlots slots(MachineStack[] items) {
		return new MachineSlots() {
			@Override
			public MachineStack get(int slot) {
				return items[slot];
			}

			@Override
			public void set(int slot, MachineStack stack) {
				items[slot] = stack;
			}
		};
	}

	static String text(MachineStack[] items) {
		StringBuilder text = new StringBuilder();
		for (MachineStack item : items) {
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
			items[size - 1] = random.nextInt(4) == 0 ? randomStack(random) : stack(FUELS[random.nextInt(FUELS.length)], 1);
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
		MachineStack[] ours = ours(chest.items);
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
		world.entities.forEach(entity -> original.append(" drop").append(text(new MachineStack[] {ours(entity.item)})));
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
		final MachineStack[] items;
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
			rule = new CollectorRule(CollectorLevel.values()[level - 1], slots(this.items), around(at[0], at[1], at[2]), Net::emc, this);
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
		public boolean store(MachineStack stack) {
			for (int[] side : CHEST_SIDES) {
				MachineStack[] chest = chests.get(List.of(at[0] + side[0], at[1] + side[1], at[2] + side[2]));
				if (chest != null) {
					return storeIn(chest, stack);
				}
			}
			return false;
		}

		private static boolean storeIn(MachineStack[] chest, MachineStack stack) {
			for (int i = 0; i < chest.length; i++) {
				if (chest[i] != null && chest[i].withCount(1).equals(stack.withCount(1)) && chest[i].count() + stack.count() <= 64) {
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
		public void drop(MachineStack lock) {
			drops.add(" drop" + text(new MachineStack[] {lock}));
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
