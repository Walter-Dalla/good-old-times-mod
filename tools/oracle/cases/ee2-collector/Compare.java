import ee.EEBase;
import ee.EEItem;
import java.util.Random;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Runs CollectorRule beside the original's three collectors, among takers, other collectors and chests, and counts
 * the nets that differ in anything seen at the end of a tick. {@code --sample}: fewer nets, for the planted faults.
 */
public class Compare {
	private static final int HUGE = 1 << 30;
	private static final int TICKS = 200;

	private static int differences;
	private static int cases;
	private static int fixedNets;

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		fixed();
		Random random = new Random(26);
		for (int n = 0; n < (sample ? 4000 : 40_000); n++) {
			EEBase.factor = new float[] {1.0F, 0.9F, 0.729F, 0.1F}[random.nextInt(4)];
			run("net " + n, randomNet(random), TICKS);
		}
		System.out.println("nets left where ours keeps items the original loses: " + fixedNets);
		System.out.println("cases=" + cases + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}

	/** Differs once at most: from there on the two are not the same net. */
	private static void run(String what, Net net, int ticks) {
		cases++;
		for (int tick = 1; tick <= ticks; tick++) {
			String difference = net.tick();
			if (net.fixed) {
				fixedNets++;
				return;
			}
			if (difference != null) {
				if (differences++ < 3) {
					System.out.println("  DIFF " + what + ", tick " + tick + difference);
				}
				return;
			}
		}
	}

	private static Net randomNet(Random random) {
		Net net = new Net();
		net.world.light = random.nextInt(16);
		net.world.dimension.yeetsWater = random.nextInt(10) == 0;
		int machines = 1 + random.nextInt(8);
		net.randomCollector(new int[] {0, 0, 0}, random);
		for (int i = 1; i < machines; i++) {
			int[] at = net.freePlace(random);
			switch (random.nextInt(4)) {
				case 0 -> net.randomCollector(at, random);
				case 1 -> net.chest(at, 1 + random.nextInt(6), random.nextBoolean(), random);
				default -> net.taker(at, random.nextInt(3) == 0 ? HUGE : random.nextInt(300), random.nextInt(40), new int[] {0, 4, 12, 40}[random.nextInt(4)]);
			}
		}
		return net;
	}

	private static void fixed() {
		for (float factor : new float[] {1.0F, 0.9F, 0.729F}) {
			EEBase.factor = factor;
			for (int level = 1; level <= 3; level++) {
				for (int light = 0; light < 16; light++) {
					String what = "level " + level + ", light " + light + ", factor " + factor;
					run(what + ", alone", alone(level, light), 50);
					run(what + ", huge 10 huge", takers(level, light, HUGE, 10, HUGE), 50);
					run(what + ", two takers", takers(level, light, HUGE, HUGE), 50);
					run(what + ", six takers", takers(level, light, HUGE, HUGE, HUGE, HUGE, HUGE, HUGE), 50);
					Net limit = new Net();
					limit.world.light = light;
					limit.collector(new int[] {0, 0, 0}, level, items(level), new int[] {800_000, 2_400_000, 4_800_000}[level - 1] - 200, 0);
					run(what + ", near the limit", limit, 250);
				}
			}
		}
		EEBase.factor = 1;
		ItemStack[] jam = items(1);
		jam[0] = new ItemStack(Item.REDSTONE, 2);
		jam[10] = new ItemStack(Item.COAL, 1);
		Net jammed = one(1, jam, 0);
		run("lock = coal, two redstone", jammed, 5000);
		// Redstone added to the jam, on both sides.
		Net.CollectorMachine machine = (Net.CollectorMachine) jammed.machines.get(0);
		machine.original.items[1] = new ItemStack(Item.REDSTONE, 5);
		machine.items[1] = Net.ours(machine.original.items[1]);
		run("lock = coal, redstone added later", jammed, 5000);
		System.out.println("the jam: " + machine.ours());
		ItemStack[] rod = items(1);
		rod[0] = new ItemStack(Item.BLAZE_ROD, 3);
		rod[2] = new ItemStack(Item.REDSTONE, 3);
		run("a blaze rod in slot 0", one(1, rod, 0), 5000);
		for (int level = 1; level <= 3; level++) {
			ItemStack[] star = items(level);
			star[0] = Net.star(1, 49_990);
			star[1] = new ItemStack(Item.REDSTONE, 3);
			run("a star that fills up", one(level, star, 5000), 2000);
		}
		otherFuels();
		itemsTheOriginalLoses();
	}

	/** Each of the four alone, then on the way to a lock, then as the lock. */
	private static void otherFuels() {
		for (ItemStack fuel : new ItemStack[] {Net.stack(Net.LAVA_CELL, 3), Net.stack(Net.URANIUM_DROP, 3), Net.nikolite(3), Net.stack(Net.OIL_BUCKET, 1)}) {
			ItemStack[] alone = items(1);
			alone[3] = fuel.copy();
			run("a fuel with no next step", one(1, alone, 700_000), 100);
			ItemStack[] towards = items(1);
			towards[3] = fuel.copy();
			towards[10] = new ItemStack(EEItem.aeternalisFuel, 1);
			run("a fuel towards a lock", one(1, towards, 4_000_000), 100);
			ItemStack[] lock = items(1);
			lock[3] = new ItemStack(Item.REDSTONE, 5);
			lock[10] = fuel.copy();
			lock[10].size = 1;
			run("a fuel as the lock", one(1, lock, 4_000_000), 100);
		}
	}

	private static void itemsTheOriginalLoses() {
		ItemStack[] full = items(1);
		full[0] = new ItemStack(Item.REDSTONE, 1);
		full[9] = Net.nikolite(64);
		full[10] = Net.nikolite(1);
		Net chest = one(1, full, 0);
		chest.chest(Net.side(0), 1, false, null);
		loses("a full stack of nikolite to the chest", chest, 1, "chest rubyx64", "chest nikolitex64");
		ItemStack[] buckets = items(1);
		buckets[0] = Net.stack(Net.OIL_BUCKET, 2);
		buckets[10] = Net.stack(Net.URANIUM_DROP, 1);
		loses("a stack of oil buckets", one(1, buckets, (4096 - 2816) * 80), 0, " bucketx1 -", " oil_bucketx1 -");
	}

	/** One tick after which each side has its own text, and ours says that it is on purpose. */
	private static void loses(String what, Net net, int machine, String original, String ours) {
		cases++;
		net.tick();
		Net.Machine seen = net.machines.get(machine);
		if (net.fixed && seen.original().contains(original) && seen.ours().contains(ours)) {
			fixedNets++;
			return;
		}
		differences++;
		System.out.println("  NOT AS DECLARED " + what + "\n    original=" + seen.original() + "\n    ours=    " + seen.ours());
	}

	private static ItemStack[] items(int level) {
		return new ItemStack[new int[] {11, 15, 19}[level - 1]];
	}

	private static Net one(int level, ItemStack[] items, int store) {
		Net net = new Net();
		net.world.light = 15;
		net.collector(new int[] {0, 0, 0}, level, items, store, 0);
		return net;
	}

	private static Net alone(int level, int light) {
		Net net = one(level, items(level), 0);
		net.world.light = light;
		return net;
	}

	private static Net takers(int level, int light, int... caps) {
		Net net = alone(level, light);
		for (int side = 0; side < caps.length; side++) {
			net.taker(Net.side(side), caps[side], 0, 0);
		}
		return net;
	}
}
