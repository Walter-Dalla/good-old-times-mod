import com.goodoldtimes.ee2.machine.CondenserRule;
import ee.EEMaps;
import ee.ItemKleinStar;
import ee.Orientations;
import ee.TileCondenser;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.Item;
import net.minecraft.ItemStack;

/**
 * Runs CondenserRule beside the tick of the original's condenser, on random contents and feeds, and counts the
 * differences; also what a pipe takes out. {@code --sample} runs fewer cases.
 */
public class Compare {
	/** Cheap to dear: cobblestone, wood of two kinds, iron, gold, dark matter, red matter, a chest, a stick of 16, what has no value. */
	private static final int[][] ITEMS = {{4, 64, 0, 1}, {5, 64, 0, 8}, {265, 64, 0, 256}, {266, 64, 0, 2048}, {1006, 64, 0, 139_264},
			{1007, 64, 0, 466_944}, {54, 64, 0, 64}, {368, 16, 0, 1024}, {7, 64, 0, 0}, {257, 1, 250, 776}, {276, 1, 1561, 16_388}, {351, 64, 0, 0}};
	private static final int STAR = 1021;

	private static int differences;

	public static void main(String[] args) {
		for (int[] item : ITEMS) {
			new Item(item[0], item[1], item[2]);
			EEMaps.VALUES.put(item[0], item[3]);
		}
		new ItemKleinStar(STAR);
		EEMaps.VALUES.put(STAR, 24_576);
		EEMaps.WITH_METADATA.put("351#4", 864);
		EEMaps.WITH_METADATA.put("351#1", 8);
		int cases = Arrays.asList(args).contains("--sample") ? 3000 : 50_000;
		long[] counts = new long[2];
		for (int n = 0; n < cases; n++) {
			run(n, counts);
		}
		System.out.println("ticks that changed the content: " + counts[0] + ", energies refused: " + counts[1]);
		script("cobblestone for iron, 1 per tick", new ItemStack(265, 1, 0), new ItemStack(4, 64, 0), 0, 600);
		script("one gold for iron", new ItemStack(265, 1, 0), new ItemStack(266, 1, 0), 0, 3);
		script("a chest and red matter are eaten", new ItemStack(4, 1, 0), new ItemStack(54, 1, 0), 0, 2);
		script("red matter for diamond picks", new ItemStack(257, 1, 0), new ItemStack(1007, 2, 0), 0, 4);
		script("a worn target", new ItemStack(257, 1, 1), new ItemStack(4, 64, 0), 900_000, 50);
		System.out.println("cases=" + cases + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}

	private static ItemStack stack(Random random, int kinds) {
		if (random.nextInt(25) == 0) {
			return new ItemStack(STAR, 1, 0);
		}
		int[] item = ITEMS[random.nextInt(kinds)];
		int metadata = item[2] > 0 ? random.nextBoolean() ? 0 : 1 + random.nextInt(item[2] - 1)
				: item[0] == 351 ? random.nextInt(5) : random.nextInt(8) == 0 ? 1 : 0;
		return new ItemStack(item[0], random.nextBoolean() ? item[1] : 1 + random.nextInt(item[1]), metadata);
	}

	/** One condenser for thirty ticks. */
	private static void run(int seed, long[] counts) {
		// The first draws of seeds in a row are nearly the same.
		Random random = new Random(seed * 0x9E3779B97F4A7C15L);
		TileCondenser tile = new TileCondenser();
		int kinds = 1 + random.nextInt(ITEMS.length);
		int full = random.nextInt(3) == 0 ? 1000 : random.nextInt(1000);
		for (int slot = 1; slot < tile.items.length; slot++) {
			tile.items[slot] = random.nextInt(1000) < full ? stack(random, kinds) : null;
		}
		tile.items[0] = random.nextInt(8) == 0 ? null : stack(random, kinds);
		if (tile.items[0] != null && random.nextBoolean()) {
			tile.items[0].size = 1;
		}
		tile.scaledEnergy = switch (random.nextInt(4)) {
			case 0 -> 0;
			case 1 -> random.nextInt(200_000);
			case 2 -> random.nextInt(CondenserRule.CAPACITY);
			default -> CondenserRule.CAPACITY - random.nextInt(100_000);
		};
		tile.condenseOn = random.nextInt(4) == 0;
		tile.attractionOn = random.nextInt(4) == 0;
		Ours ours = new Ours(tile);
		for (int tick = 1; tick <= 30; tick++) {
			String what = "seed " + seed + ", tick " + tick;
			int amount = random.nextInt(random.nextBoolean() ? 100 : 100_000);
			boolean add = random.nextInt(4) > 0;
			boolean taken = tile.receiveEnergy(amount, (byte) 1, add);
			counts[1] += taken ? 0 : 1;
			check(what + ", feed", taken, ours.rule.receive(amount, !add));
			check(what + ", screen", tile.latentEnergy() + " " + tile.getCondenserProgressScaled(102), ours.rule.emc() + " " + ours.rule.progress(102));
			if (random.nextInt(4) == 0) {
				ItemStack out = tile.extractItem(true, Orientations.values()[random.nextInt(7)]);
				check(what + ", pipe", String.valueOf(out), String.valueOf(ours.takeOut()));
			}
			String before = Arrays.toString(tile.items);
			tile.tick();
			boolean changed = ours.rule.tick();
			counts[0] += changed ? 1 : 0;
			// A thing made and eaten in one tick could leave the content as it was, so only the other way is asked.
			check(what + ", says that it changed", true, changed || before.equals(Arrays.toString(tile.items)));
			if (!check(what, tile.scaledEnergy + " " + Arrays.toString(tile.items), ours.rule.energy() + " " + Arrays.toString(ours.items))) {
				return;
			}
		}
	}

	private static void script(String what, ItemStack target, ItemStack food, int energy, int ticks) {
		TileCondenser tile = new TileCondenser();
		tile.items[0] = target;
		tile.items[1] = food;
		tile.scaledEnergy = energy;
		Ours ours = new Ours(tile);
		for (int tick = 0; tick < ticks; tick++) {
			tile.tick();
			ours.rule.tick();
		}
		List<ItemStack> left = Arrays.stream(tile.items).skip(1).filter(s -> s != null).toList();
		System.out.println(what + ", " + ticks + " ticks: energy=" + tile.scaledEnergy + ", content=" + left);
		check(what, tile.scaledEnergy + " " + Arrays.toString(tile.items), ours.rule.energy() + " " + Arrays.toString(ours.items));
	}

	private static boolean check(String what, Object original, Object ours) {
		boolean equal = original.equals(ours);
		if (!equal && differences++ < 5) {
			System.out.println("  DIFF " + what + "\n    original=" + original + "\n    ours=    " + ours);
		}
		return equal;
	}

	/** Our rule over stacks of its own. */
	private static class Ours implements CondenserRule.Condenser<ItemStack> {
		final ItemStack[] items;
		final CondenserRule<ItemStack> rule = new CondenserRule<>(this);

		Ours(TileCondenser tile) {
			items = Arrays.stream(tile.items).map(s -> s == null ? null : s.copy()).toArray(ItemStack[]::new);
			rule.load(tile.scaledEnergy);
		}

		ItemStack takeOut() {
			for (int slot = 0; slot < CondenserRule.SLOTS; slot++) {
				if (rule.givesOut(slot)) {
					ItemStack one = withCount(items[slot], 1);
					take(slot, 1);
					return one;
				}
			}
			return null;
		}

		@Override
		public ItemStack get(int slot) {
			return items[slot];
		}

		@Override
		public void set(int slot, ItemStack stack) {
			items[slot] = stack;
		}

		@Override
		public int count(ItemStack stack) {
			return stack.size;
		}

		@Override
		public int maxCount(ItemStack stack) {
			return stack.getMaxSize();
		}

		@Override
		public ItemStack withCount(ItemStack stack, int count) {
			return new ItemStack(stack.id, count, stack.metadata);
		}

		@Override
		public boolean same(ItemStack one, ItemStack other) {
			return one.matchesItem(other);
		}

		@Override
		public int value(ItemStack stack) {
			return EEMaps.getEMC(stack);
		}

		@Override
		public boolean isWorn(ItemStack stack) {
			return stack.isDamageable() && stack.metadata > 0;
		}

		@Override
		public boolean isKleinStar(ItemStack stack) {
			return stack.id == STAR;
		}

		@Override
		public ItemStack product(ItemStack target) {
			return withCount(target, 1);
		}

		@Override
		public boolean isTarget(ItemStack stack, ItemStack target) {
			return stack.matchesItem(target);
		}
	}
}
