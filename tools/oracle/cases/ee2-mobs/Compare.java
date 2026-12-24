import java.util.Map;
import java.util.TreeSet;

import com.goodoldtimes.ee2.stone.MobTransmuteRule;
import com.goodoldtimes.ee2.stone.MobTransmuteRule.Outcome;

import ee.Original;
import ee.Original.Result;

/**
 * Hits every mob class of 1.2.5 with the original's projectile and with our rule: each roll, each extra roll, in the
 * Nether or not, paid or not. {@code --fault <n>} runs one wrong rule; {@code --faults} runs each and exits 0 only when
 * all are caught. Left out: the cat, which 1.2.5 had only as a tamed ocelot.
 */
public class Compare {
	private static final int FAULTS = 5;
	/** The mobs our rule names, by the class they had. Every other class is asked under a name the rule does not know. */
	private static final Map<String, String> NAMES = Map.ofEntries(
			Map.entry("SheepEntity", "sheep"), Map.entry("CowEntity", "cow"), Map.entry("PigEntity", "pig"), Map.entry("ChickenEntity", "chicken"),
			Map.entry("MooshroomEntity", "mooshroom"), Map.entry("VillagerEntity", "villager"), Map.entry("OcelotEntity", "ocelot"),
			Map.entry("WolfEntity", "wolf"), Map.entry("SnowGolemEntity", "snow_golem"), Map.entry("IronGolemEntity", "iron_golem"),
			Map.entry("CreeperEntity", "creeper"), Map.entry("ZombieEntity", "zombie"), Map.entry("SkeletonEntity", "skeleton"),
			Map.entry("SpiderEntity", "spider"), Map.entry("CaveSpiderEntity", "cave_spider"), Map.entry("EndermanEntity", "enderman"),
			Map.entry("SilverfishEntity", "silverfish"), Map.entry("SlimeEntity", "slime"), Map.entry("GhastEntity", "ghast"),
			Map.entry("MagmaCubeEntity", "magma_cube"), Map.entry("ZombiePigmanEntity", "zombified_piglin"), Map.entry("BlazeEntity", "blaze"));

	public static void main(String[] args) {
		if (!Original.MOBS.keySet().containsAll(NAMES.keySet())) {
			throw new IllegalStateException("the original lacks one of " + new TreeSet<>(NAMES.keySet()));
		}
		if (args.length == 1 && args[0].equals("--faults")) {
			boolean allCaught = true;
			for (int fault = 1; fault <= FAULTS; fault++) {
				System.out.print("fault " + fault + ": ");
				boolean caught = compare(fault, false) > 0;
				allCaught &= caught;
				if (!caught) {
					System.out.println("  NOT CAUGHT");
				}
			}
			System.exit(allCaught ? 0 : 1);
		}
		System.exit(compare(args.length == 2 && args[0].equals("--fault") ? Integer.parseInt(args[1]) : 0, true) == 0 ? 0 : 1);
	}

	/** How many hits differ. */
	private static int compare(int fault, boolean show) {
		Faults rule = Faults.planted(fault);
		int cases = 0;
		int differences = 0;
		int changes = 0;
		for (String mob : Original.MOBS.keySet()) {
			String id = name(mob);
			for (int flags = 0; flags < 4; flags++) {
				boolean nether = (flags & 1) != 0;
				boolean pays = (flags & 2) != 0;
				for (int roll = 0; roll < MobTransmuteRule.ROLLS; roll++) {
					for (int extra = 0; extra < MobTransmuteRule.EXTRA_ROLLS; extra++) {
						Result original = Original.hit(mob, nether, pays, roll, extra);
						String theirs = original == null ? "nothing" : pays ? name(original.mob()) + " " + original.detail() + " for " + original.price()
								: "unpaid " + original.price();
						Outcome outcome = rule.pick(id, nether, roll, extra);
						String ours = outcome == null ? "nothing" : pays ? outcome.mob() + " " + outcome.detail() + " for " + outcome.price()
								: "unpaid " + outcome.price();
						cases++;
						changes += original != null && pays ? 1 : 0;
						if (!ours.equals(theirs) && differences++ < 5 && show) {
							System.out.println("  DIFF " + id + " nether=" + nether + " roll=" + roll + "/" + extra + "\n    ours     " + ours + "\n    original " + theirs);
						}
					}
				}
			}
		}
		System.out.println("cases=" + cases + " changes of the original=" + changes + " differences=" + differences);
		return changes == 0 ? -1 : differences;
	}

	private static String name(String mob) {
		return "minecraft:" + NAMES.getOrDefault(mob, mob);
	}
}
