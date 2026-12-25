import com.goodoldtimes.ee2.machine.FurnaceLevel;
import com.goodoldtimes.ee2.machine.FurnaceRule;
import ee.EEBase;
import ee.Known;
import ee.Original;
import ee.TileDMFurnace;
import ee.TileRMFurnace;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.SmeltingManager;

/**
 * Runs FurnaceRule beside the tick of the original's two furnaces, on random contents, time factors and feeds, and
 * counts the differences. The chest and the draws are the same sequence for both. {@code --sample} runs fewer cases.
 *
 * <p>The three defects we do not repeat are mended in the original (slice.py) for the random cases; {@link #declared}
 * then builds each one on purpose, with the original as it was, and checks what it lost and what ours keeps.
 */
public class Compare {
	private static final Item BUCKET = new Item(325, 1);
	private static final Item HUSK = new Item(1031, 64);
	/** Two ores, a plain one, one that gives two, one of a small stack, one that leaves a husk, one of a product with metadata, one with none. */
	private static final ItemStack[] INPUTS = {one(14, 0), one(15, 0), one(4, 0), one(12, 0), one(1030, 0), one(1032, 0), one(17, 0), one(1033, 0)};
	private static final ItemStack[] FUELS = {one(5, 0), one(6, 0), one(280, 0), one(263, 1), one(327, 0), one(1001, 0), one(1002, 0), one(1003, 0),
			one(1021, 0), one(4, 0)};
	private static final float[] FACTORS = {1, 1, 1, 0.9F, 0.81F, 0.45F, 0.3F, 0.1F, 0.05F};

	private static int differences;

	private static ItemStack one(int id, int metadata) {
		// The furnace's own fuels are made by the class that names them, so that their items exist once.
		Item item = Item.ALL.get(id);
		return new ItemStack(item == null ? new Item(id, id == 1034 ? 16 : id == 1021 ? 1 : 64) : item, 1, metadata);
	}

	private static ItemStack many(int id, int metadata, int count) {
		ItemStack stack = one(id, metadata);
		stack.size = count;
		return stack;
	}

	private static void product(int input, ItemStack product) {
		SmeltingManager.RESULTS.put(input + "#0", product);
	}

	public static void main(String[] args) {
		Item.LAVA_BUCKET.remainder = BUCKET;
		Item.ALL.get(1032).remainder = HUSK;
		product(14, one(266, 0));
		product(15, one(265, 0));
		product(4, one(1, 0));
		product(12, many(20, 0, 2));
		product(1030, one(1034, 0));
		product(1032, one(1034, 2));
		product(17, one(263, 1));
		boolean sample = Arrays.asList(args).contains("--sample");
		int cases = sample ? 3000 : 60_000;
		long changes = 0;
		for (int n = 0; n < cases; n++) {
			changes += run(n);
		}
		System.out.println("ticks that changed the content: " + changes);
		System.out.println("known, mended in the original: no room for the product " + Known.products + ", remainder of a stack " + Known.remainders
				+ ", metadata lost on the way to the chest " + Known.metadata);
		for (FurnaceLevel level : FurnaceLevel.values()) {
			declared(level);
			for (int fed = 1; fed <= 3; fed++) {
				feed(level, fed);
			}
			pace(level, 263, 0);
			pace(level, 1021, 64);
		}
		System.out.println("cases=" + cases + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}

	private static Original original(FurnaceLevel level, long seed) {
		Original tile = level == FurnaceLevel.DARK_MATTER ? new TileDMFurnace() : new TileRMFurnace();
		tile.world.random = new Random(seed);
		tile.chest = new Random(seed + 1);
		return tile;
	}

	/** One furnace for sixty ticks; how many of them changed something. */
	private static int run(int seed) {
		// The first draws of seeds in a row are nearly the same.
		Random random = new Random(seed * 0x9E3779B97F4A7C15L);
		FurnaceLevel level = FurnaceLevel.values()[seed % 2];
		Original tile = original(level, seed);
		int kinds = 1 + random.nextInt(INPUTS.length);
		int full = random.nextInt(11);
		for (int slot = 0; slot < tile.items.length; slot++) {
			if (random.nextInt(10) >= full) {
				continue;
			}
			ItemStack stack = (slot == 0 ? FUELS[random.nextInt(FUELS.length)] : INPUTS[random.nextInt(kinds)]).copy();
			boolean output = slot >= level.firstOutput();
			ItemStack product = output ? SmeltingManager.getInstance().getSmeltingResult(stack) : null;
			stack = product == null ? stack : product.copy();
			int max = stack.getMaxSize();
			stack.size = output && random.nextBoolean() ? Math.max(1, max - random.nextInt(3)) : 1 + random.nextInt(random.nextBoolean() ? Math.min(3, max) : max);
			stack.emc = stack.id == 1021 ? random.nextInt(200) : 0;
			tile.items[slot] = stack;
		}
		Ours ours = new Ours(level, tile, seed);
		boolean fed = random.nextInt(3) == 0;
		int changes = 0;
		for (int tick = 1; tick <= 60; tick++) {
			EEBase.factor = FACTORS[random.nextInt(FACTORS.length)];
			if (fed) {
				int amount = random.nextInt(4);
				boolean add = random.nextInt(5) > 0;
				boolean taken = tile.receiveEnergy(amount, (byte) 1, add);
				if (!check(level + ", seed " + seed + ", feed of tick " + tick, taken, ours.rule.receive(amount, !add))) {
					return changes;
				}
			}
			tile.dirty = false;
			tile.world.updates = 0;
			tile.tick();
			FurnaceRule.Tick step = ours.rule.tick(1.0F / EEBase.factor);
			changes += tile.dirty ? 1 : 0;
			String expected = tile.dirty + " " + (tile.world.updates > 0) + " " + state(tile) + " " + tile.getCookProgressScaled(24) + " "
					+ tile.getBurnTimeRemainingScaled(12);
			String found = step.changed() + " " + step.updated() + " " + ours.state() + " " + ours.rule.arrow(24) + " " + ours.rule.flame(12);
			if (!check(level + ", seed " + seed + ", tick " + tick, expected, found)) {
				return changes;
			}
		}
		return changes;
	}

	/** The three states where ours differs on purpose. */
	private static void declared(FurnaceLevel level) {
		int first = level.firstOutput();
		// Every output holds another product, the first with room: the original spent the input and made nothing.
		ItemStack[] start = new ItemStack[level.slots()];
		start[0] = many(263, 1, 1);
		start[1] = many(4, 0, 1);
		start[first] = many(265, 0, 5);
		for (int slot = first + 1; slot < start.length; slot++) {
			start[slot] = many(266, 0, 64);
		}
		declared(level, "no room for the product", start, level.ticks(), false,
				before -> before[1] == null && before[first].toString().equals("265#0x5"),
				after -> after[1] != null && after[1].toString().equals("4#0x1") && after[first].toString().equals("265#0x5") && after[0].size == 1);
		// A stack of fuel, and one of input, with a remainder: the original left one remainder for all of it.
		start = new ItemStack[level.slots()];
		start[0] = many(327, 0, 3);
		start[1] = many(1032, 0, 3);
		declared(level, "remainder of a stack", start, level.ticks(), false,
				before -> before[0].toString().equals("325#0x1") && before[1].toString().equals("1031#0x1"),
				after -> after[0].toString().equals("327#0x2") && after[1].toString().equals("1032#0x2"));
		start = new ItemStack[level.slots()];
		start[0] = many(327, 0, 1);
		start[1] = many(1032, 0, 1);
		declared(level, "remainder of the last one", start, level.ticks(), false,
				before -> before[0].toString().equals("325#0x1") && before[1].toString().equals("1031#0x1"),
				after -> after[0].toString().equals("325#0x1") && after[1].toString().equals("1031#0x1"));
		// Charcoal in a full slot, sent to the chest while nothing is smelted: it arrived as coal.
		start = new ItemStack[level.slots()];
		start[first + 1] = many(263, 1, 64);
		declared(level, "metadata of what is sent", start, 1, true, before -> before[first + 1] == null, after -> after[first + 1] == null,
				"[263#0x64]", "[263#1x64]");
	}

	private interface Expected {
		boolean holds(ItemStack[] items);
	}

	private static void declared(FurnaceLevel level, String what, ItemStack[] start, int ticks, boolean chest, Expected before, Expected after,
			String... pushed) {
		Known.mended = false;
		Original tile = original(level, 1);
		tile.chestOdds = chest ? 1 : Integer.MAX_VALUE;
		System.arraycopy(start, 0, tile.items, 0, start.length);
		Ours ours = new Ours(level, tile, 1);
		ours.chestOdds = tile.chestOdds;
		EEBase.factor = 1;
		for (int tick = 0; tick < ticks; tick++) {
			tile.tick();
			ours.rule.tick(1);
		}
		Known.mended = true;
		check(level + ", declared, original, " + what, true, before.holds(tile.items) && (pushed.length == 0 || tile.pushed.toString().equals(pushed[0])));
		check(level + ", declared, ours, " + what, true, after.holds(ours.items) && (pushed.length == 0 || ours.pushed.toString().equals(pushed[1])));
		System.out.println(level + ", declared difference, " + what + ":\n    original=" + state(tile) + "\n    ours=    " + ours.state());
	}

	/** No fuel and an endless input, with so many units of energy given before each tick. */
	private static void feed(FurnaceLevel level, int amount) {
		Original tile = original(level, 1);
		Ours ours = new Ours(level, tile, 1);
		int[] made = new int[2];
		EEBase.factor = 1;
		for (int tick = 0; tick < 900; tick++) {
			tile.items[1] = one(4, 0);
			ours.items[1] = one(4, 0);
			tile.receiveEnergy(amount, (byte) 1, true);
			ours.rule.receive(amount, false);
			tile.tick();
			ours.rule.tick(1);
			made[0] += tile.items[1] == null ? 1 : 0;
			made[1] += ours.items[1] == null ? 1 : 0;
		}
		System.out.println(level + ", no fuel, fed " + amount + " per tick for 900 ticks: items=" + made[0] + ", fire left=" + tile.furnaceBurnTime);
		check("feed", made[0] + " " + tile.furnaceBurnTime, made[1] + " " + ours.rule.burnTime());
	}

	/** One fuel alone and an endless input: the items made until the fire ends. */
	private static void pace(FurnaceLevel level, int fuel, int emc) {
		Original tile = original(level, 1);
		tile.items[0] = one(fuel, 0);
		tile.items[0].emc = emc;
		Ours ours = new Ours(level, tile, 1);
		EEBase.factor = 1;
		int[] made = new int[2];
		int ticks = 0;
		List<Integer> first = new ArrayList<>();
		do {
			ticks++;
			tile.items[1] = one(4, 0);
			ours.items[1] = one(4, 0);
			tile.tick();
			ours.rule.tick(1);
			if (tile.items[1] == null && ++made[0] <= 3) {
				first.add(ticks);
			}
			made[1] += ours.items[1] == null ? 1 : 0;
		} while (tile.furnaceBurnTime > 0 && ticks < 5000);
		System.out.println(level + ", fuel " + fuel + " alone: items=" + made[0] + ", fire out at tick " + ticks + ", first items at " + first
				+ ", EMC left=" + (tile.items[0] == null ? 0 : tile.items[0].emc));
		check("pace", made[0] + " " + tile.furnaceBurnTime, made[1] + " " + ours.rule.burnTime());
	}

	private static String state(Original tile) {
		return tile.furnaceBurnTime + " " + tile.furnaceCookTime + " " + Arrays.toString(tile.items) + tile.pushed;
	}

	private static boolean check(String what, Object original, Object ours) {
		boolean equal = original.equals(ours);
		if (!equal && differences++ < 5) {
			System.out.println("  DIFF " + what + "\n    original=" + original + "\n    ours=    " + ours);
		}
		return equal;
	}

	/** Our rule over stacks of its own. */
	private static class Ours implements FurnaceRule.Furnace<ItemStack> {
		final ItemStack[] items;
		final FurnaceRule<ItemStack> rule;
		final List<String> pushed = new ArrayList<>();
		int chestOdds = 4;
		private final Random draws;
		private final Random chest;

		Ours(FurnaceLevel level, Original tile, long seed) {
			items = Arrays.stream(tile.items).map(s -> s == null ? null : s.copy()).toArray(ItemStack[]::new);
			draws = new Random(seed);
			chest = new Random(seed + 1);
			rule = new FurnaceRule<>(level, this);
			if (items.length != level.slots()) {
				throw new IllegalStateException("slots of " + level);
			}
		}

		String state() {
			return rule.burnTime() + " " + rule.cookTime() + " " + Arrays.toString(items) + pushed;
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
			ItemStack copy = stack.copy();
			copy.size = count;
			return copy;
		}

		@Override
		public boolean same(ItemStack one, ItemStack other) {
			return one.matchesItem(other);
		}

		@Override
		public ItemStack result(ItemStack input) {
			ItemStack product = SmeltingManager.getInstance().getSmeltingResult(input);
			return product == null ? null : product.copy();
		}

		@Override
		public boolean isOre(ItemStack input) {
			return input.id == 14 || input.id == 15;
		}

		@Override
		public ItemStack remainder(ItemStack stack) {
			Item left = stack.getItem().remainder;
			return left == null ? null : new ItemStack(left);
		}

		@Override
		public boolean isKleinStar(ItemStack stack) {
			return stack.id == 1021;
		}

		@Override
		public boolean payKlein(int emc) {
			if (items[0].emc < emc) {
				return false;
			}
			items[0].emc -= emc;
			return true;
		}

		@Override
		public int fuelTime(ItemStack stack) {
			String id = switch (stack.id) {
				case 280 -> "minecraft:stick";
				case 263 -> "minecraft:charcoal";
				case 327 -> "minecraft:lava_bucket";
				case 1001 -> "good-old-times:alchemical_coal";
				case 1002 -> "good-old-times:mobius_fuel";
				case 1003 -> "good-old-times:aeternalis_fuel";
				default -> "other";
			};
			return FurnaceRule.fuelTime(id, stack.id == 5 || stack.id == 17, stack.id == 6);
		}

		@Override
		public boolean push(ItemStack stack) {
			boolean goes = chest.nextInt(chestOdds) == 0;
			if (goes) {
				pushed.add(stack.toString());
			}
			return goes;
		}

		@Override
		public boolean coin() {
			return draws.nextInt(2) == 0;
		}
	}
}
