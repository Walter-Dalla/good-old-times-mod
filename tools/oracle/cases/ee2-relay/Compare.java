import com.goodoldtimes.ee2.energy.EnergyStack;
import com.goodoldtimes.ee2.energy.RelayLevel;
import com.goodoldtimes.ee2.energy.RelayRule;
import ee.EEBase;
import ee.EEItem;
import ee.Relay;
import ee.TileRelay;
import ee.TileRelay2;
import ee.TileRelay3;
import java.util.Collections;
import java.util.Random;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Runs RelayRule, and CollectorRule beside it, against the original's relays and collectors in networks, and counts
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
		Random random = new Random(27);
		for (int n = 0; n < (sample ? 4000 : 10_000); n++) {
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

	/** Up to four collectors, two relays and three takers, close together, ticked in a random order. */
	private static Net randomNet(Random random) {
		Net net = new Net();
		net.world.light = random.nextInt(16);
		net.world.dimension.yeetsWater = random.nextInt(10) == 0;
		relay(net, new int[] {0, 0, 0}, 1 + random.nextInt(3), random);
		if (random.nextBoolean()) {
			relay(net, net.freePlace(random), 1 + random.nextInt(3), random);
		}
		for (int i = random.nextInt(5); i > 0; i--) {
			net.randomCollector(net.freePlace(random), random);
		}
		for (int i = random.nextInt(4); i > 0; i--) {
			net.taker(net.freePlace(random), random.nextInt(3) == 0 ? HUGE : random.nextInt(random.nextBoolean() ? 100 : 700), random.nextInt(80), 0);
		}
		if (random.nextInt(4) == 0) {
			net.chest(net.freePlace(random), 1 + random.nextInt(6), random.nextBoolean(), random);
		}
		Collections.shuffle(net.machines, random);
		return net;
	}

	private static void relay(Net net, int[] at, int level, Random random) {
		RelayLevel kind = RelayLevel.values()[level - 1];
		ItemStack[] items = new ItemStack[kind.slots()];
		int full = random.nextInt(4) == 0 ? 0 : random.nextInt(11);
		for (int i = 0; i < items.length; i++) {
			if (random.nextInt(10) < full) {
				items[i] = Net.randomStack(random);
			}
		}
		if (random.nextInt(3) == 0) {
			items[0] = Net.randomStar(random);
		}
		if (random.nextInt(2) == 0) {
			items[items.length - 1] = Net.randomStar(random);
		}
		int maximum = kind.maximum() * 80;
		int stock = switch (random.nextInt(6)) {
			case 0, 1 -> maximum - random.nextInt(1200);
			case 2 -> random.nextInt(kind.output() * 2);
			case 3 -> 0;
			default -> random.nextInt(random.nextBoolean() ? 20_000 : maximum);
		};
		new RelayMachine(net, at, level, items, stock, random.nextInt(kind.burnInterval() + 1));
	}

	private static void fixed() {
		for (float factor : new float[] {1.0F, 0.9F}) {
			EEBase.factor = factor;
			for (int level = 1; level <= 3; level++) {
				int output = RelayLevel.values()[level - 1].output();
				for (int stock : new int[] {0, 63, 64, 65, 79, 80, 81, 160, output - 1, output, output + 1, 639, 640, 641, 700, 10_000}) {
					String what = "level " + level + ", factor " + factor + ", stock " + stock;
					run(what + ", one taker", takers(level, stock, null, HUGE), 20);
					run(what + ", two takers", takers(level, stock, null, HUGE, HUGE), 20);
					run(what + ", three takers", takers(level, stock, null, HUGE, HUGE, HUGE), 20);
					run(what + ", huge 10 huge", takers(level, stock, null, HUGE, 10, HUGE), 20);
					run(what + ", huge 63 huge", takers(level, stock, null, HUGE, 63, HUGE), 20);
					run(what + ", six takers", takers(level, stock, null, HUGE, HUGE, HUGE, HUGE, HUGE, HUGE), 20);
					run(what + ", a star to charge", takers(level, stock, Net.star(1, 0)), 20);
					run(what + ", a star and a taker", takers(level, stock, Net.star(1, 0), HUGE), 20);
				}
				Net passing = net(level, 0, null);
				passing.taker(Net.side(0), HUGE, 0, 0);
				passing.taker(Net.side(1), 10, 0, 0);
				passing.taker(Net.side(2), HUGE, 0, 0);
				passing.world.light = 15;
				passing.collector(Net.side(3), 1, new ItemStack[11], 0, 0);
				run("level " + level + ", a packet between huge 10 huge", passing, 20);
			}
			Net crowd = net(1, 100_000 * 80 - 164, null);
			crowd.world.light = 15;
			for (int side = 0; side < 6; side++) {
				crowd.collector(Net.side(side), 3, new ItemStack[19], 0, 0);
			}
			Collections.reverse(crowd.machines);
			run("six collectors around a relay almost full", crowd, 50);
			System.out.println("maximum 8000000: " + crowd.machines.get(6).ours());
			Net pair = net(1, 5000, null);
			new RelayMachine(pair, Net.side(4), 2, new ItemStack[14], 5000, 0);
			run("a relay beside a relay", pair, 50);
			ItemStack[] matter = new ItemStack[8];
			matter[1] = new ItemStack(Item.REDSTONE, 3);
			matter[3] = new ItemStack(EEItem.darkMatter, 2);
			Net stuck = new Net();
			new RelayMachine(stuck, new int[] {0, 0, 0}, 1, matter, 0, 0);
			run("dark matter in the first relay", stuck, 200);
			System.out.println("dark matter: " + stuck.machines.get(0).ours());
		}
	}

	private static Net net(int level, int stock, ItemStack star) {
		Net net = new Net();
		ItemStack[] items = new ItemStack[RelayLevel.values()[level - 1].slots()];
		items[items.length - 1] = star;
		new RelayMachine(net, new int[] {0, 0, 0}, level, items, stock, 0);
		return net;
	}

	private static Net takers(int level, int stock, ItemStack star, int... caps) {
		Net net = net(level, stock, star);
		for (int side = 0; side < caps.length; side++) {
			net.taker(Net.side(side), caps[side], 0, 0);
		}
		return net;
	}

	private static final class RelayMachine implements Net.Machine {
		private final Relay original;
		private final RelayRule rule;
		private final EnergyStack[] items;

		private RelayMachine(Net net, int[] at, int level, ItemStack[] items, int stock, int counter) {
			original = level == 1 ? new TileRelay() : level == 2 ? new TileRelay2() : new TileRelay3();
			RelayLevel kind = RelayLevel.values()[level - 1];
			if (original.items.length != items.length || original.getLightValue() != kind.light() || original.relayBonus() != kind.bonus()) {
				throw new IllegalStateException("slots, light or bonus of level " + level);
			}
			this.items = Net.ours(items);
			original.items = items;
			original.scaledEnergy = stock;
			original.arrayCounter = counter;
			rule = new RelayRule(kind, Net.slots(this.items), net.around(at[0], at[1], at[2]), Net::emc);
			rule.load(stock, counter);
			net.put(at[0], at[1], at[2], original, rule, this);
		}

		@Override
		public void tick() {
			original.tick();
			rule.tick(Net.reciprocal());
		}

		@Override
		public String original() {
			return "relay " + original.scaledEnergy + " +" + original.accumulate + " counter " + original.arrayCounter + Net.text(Net.ours(original.items));
		}

		@Override
		public String ours() {
			return "relay " + rule.stock() + " +" + rule.accumulated() + " counter " + rule.counter() + Net.text(items);
		}
	}
}
