import com.goodoldtimes.wirelessredstone.ether.JamRule;
import java.util.Objects;
import java.util.Random;

/**
 * Leaves a block, a player or a creature near jammers that come and go, and runs the original's four steps of each
 * tick beside JamRule: every tick, what happens to the target and its clock. Bolts take from 1 to 30 ticks to arrive,
 * and some are cut on the way.
 *
 * <p>With --sample, fewer targets: enough for a planted fault.
 */
public class Compare {
	private static final int TICKS = 3000;

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !sample) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		Random random = new Random(5);
		boolean good = true;
		for (JamRule rule : JamRule.values()) {
			long[] count = new long[6];
			for (int target = sample ? 150 : 3000; target > 0; target--) {
				follow(rule, random, count);
			}
			System.out.println(rule + ": cases=" + count[0] + " differences=" + count[1] + " (bolts " + count[2] + ", arrivals that jam " + count[3]
					+ ", freed " + count[4] + ", drawn " + count[5] + ")");
			good &= count[1] == 0 && count[2] > 0 && count[3] > 0 && count[4] > 0 && count[5] > 0;
		}
		System.exit(good ? 0 : 1);
	}

	private static void follow(JamRule rule, Random random, long[] count) {
		boolean block = rule == JamRule.BLOCK;
		RedstoneEther ether = RedstoneEther.ethers.get(0);
		RedstoneEther.jammedentities.clear();
		ether.jammednodes.clear();
		ether.jammerset.clear();
		long seed = random.nextLong();
		Random ours = new Random(seed);
		World world = new World();
		world.random = new Random(seed);
		world.time = random.nextInt(600);
		RedstoneEtherFrequency.world = world;
		if (block) {
			world.node = new BlockCoord(random.nextInt(9) - 4, 64, random.nextInt(9) - 4);
		} else {
			world.creature = rule == JamRule.PLAYER ? new PlayerEntity() : new MobEntity();
			world.creature.world = world;
			world.creature.y = 64;
		}
		Integer clock = null;
		int arrival = -1;
		for (int tick = 0; tick < TICKS; tick++) {
			if (tick == 0 || random.nextInt(300) == 0) {
				BlockCoord jammer = new BlockCoord(random.nextInt(25) - 12, 60 + random.nextInt(9), random.nextInt(25) - 12);
				if (!block || jammer.compareTo(world.node) != 0) {
					ether.jammerset.add(jammer);
				}
			}
			if (ether.jammerset.size() > 2 || random.nextInt(700) == 0) {
				ether.jammerset.pollFirst();
			}
			if (!block && random.nextInt(50) == 0) {
				world.creature.x = random.nextDouble() * 16 - 8;
				world.creature.z = random.nextDouble() * 16 - 8;
			}
			// A transmitter in the ether changes: drawn anew, when in range, whatever its clock was.
			if (block && world.inEther && arrival < 0 && random.nextInt(900) == 0) {
				RedstoneEther.setTransmitter(world, world.node.x, world.node.y, world.node.z, 1, true);
				if (isNear(ether, world)) {
					clock = rule.start(ours::nextInt);
				}
			}
			if (arrival == tick) {
				if (random.nextInt(5) > 0) {
					if (block) {
						RedstoneEther.jamNode(world, world.node, 0, 1);
					} else {
						RedstoneEther.jamEntity(world.creature, true);
					}
					clock = JamRule.term(ours::nextInt);
					count[3]++;
				} else if (block) {
					RedstoneEther.unjamTile(world, world.node.x, world.node.y, world.node.z);
					clock = null;
				}
				arrival = -1;
			}

			world.time++;
			world.event = "NONE";
			RedstoneEther.tick(world);
			JamRule.Step step = clock == null ? new JamRule.Step(0, JamRule.Event.NONE) : rule.tick(clock, () -> isNear(ether, world));
			if (clock != null) {
				clock = step.event() == JamRule.Event.FREE ? null : (Integer) step.clock();
			}
			for (BlockCoord jammer : ether.jammerset) {
				if ((block ? isNear(jammer, world) : isInBox(jammer, world.creature)) && rule.isDrawnAgain(world.time, clock == null ? 0 : clock)) {
					clock = rule.start(ours::nextInt);
					count[5]++;
				}
			}
			count[0]++;
			if (step.event() == JamRule.Event.FREE) {
				count[4]++;
			} else if (step.event() == JamRule.Event.BOLT) {
				count[2]++;
				if (arrival < 0) {
					arrival = tick + 1 + random.nextInt(30);
				}
			}
			Integer theirs = (Integer) (block ? ether.jammednodes.get(world.node) : RedstoneEther.jammedentities.get(world.creature));
			if (!step.event().name().equals(world.event) || !Objects.equals(clock, theirs)) {
				count[1]++;
				if (count[1] <= 2) {
					System.out.println("  DIFF " + rule + " at tick " + tick + ": original " + world.event + " " + theirs + ", ours " + step.event() + " " + clock);
				}
				return;
			}
		}
	}

	private static boolean isNear(RedstoneEther ether, World world) {
		for (BlockCoord jammer : ether.jammerset) {
			if (isNear(jammer, world)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isNear(BlockCoord jammer, World world) {
		double x = jammer.x - (world.node == null ? world.creature.x : world.node.x);
		double y = jammer.y - (world.node == null ? world.creature.y : world.node.y);
		double z = jammer.z - (world.node == null ? world.creature.z : world.node.z);
		return JamRule.isInRange(x * x + y * y + z * z);
	}

	/** The original draws the creatures of a box of 20 blocks around the jammer, corners included. */
	private static boolean isInBox(BlockCoord jammer, Entity creature) {
		return Math.abs(creature.x - jammer.x - 0.5) < 10 && Math.abs(creature.y - jammer.y - 0.5) < 10 && Math.abs(creature.z - jammer.z - 0.5) < 10;
	}
}
