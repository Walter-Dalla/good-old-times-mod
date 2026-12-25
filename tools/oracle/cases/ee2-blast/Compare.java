import com.goodoldtimes.ee2.nova.BlastKind;
import com.goodoldtimes.ee2.nova.BlastRule;
import com.goodoldtimes.ee2.nova.BlastRule.Cell;
import com.goodoldtimes.ee2.nova.BlastRule.Drop;
import com.goodoldtimes.ee2.nova.BlastRule.Hit;
import com.goodoldtimes.ee2.nova.BlastRule.Loot;
import com.goodoldtimes.ee2.nova.BlastRule.Point;
import com.goodoldtimes.ee2.nova.BlastWorld;
import ee.Combustion;
import ee.EntityLootBall;
import ee.ExplosionNova;
import ee.SpecialBlock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import net.minecraft.Block;
import net.minecraft.BlockPos;
import net.minecraft.Entity;
import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.PlayerEntity;
import net.minecraft.World;

/**
 * Runs BlastRule beside the original's nova and combustion, in worlds of random blocks, and counts the differences: the
 * blocks destroyed and their order, the push and the damage of each entity, and the loot ball. {@code --sample} runs
 * fewer cases. What the original lost past 64 stacks is counted, and has to be what ours leaves on the ground.
 */
public class Compare {
	/** Declared resistance of the blocks 1 to n; the last three have another one in place. */
	private static final float[] DECLARED = {0, 0.5F, 2, 6, 12, 12.5F, 29.9F, 30, 100, 1200, 3_600_000, 0, 6, 0};
	private static final float[] IN_PLACE = {1_000_000, 90, 5};
	private static final int KINDS = 90;

	private static int differences;
	private static long lost;

	public static void main(String[] args) {
		int plain = DECLARED.length - IN_PLACE.length;
		for (int i = 0; i < DECLARED.length; i++) {
			if (i < plain) {
				new Block(i + 1, DECLARED[i]);
			} else {
				new SpecialBlock(i + 1, DECLARED[i], IN_PLACE[i - plain]);
			}
		}
		Block.FIRE = Block.BY_ID[1];
		int cases = Arrays.asList(args).contains("--sample") ? 120 : 2500;
		long cells = 0;
		for (int n = 0; n < cases; n++) {
			cells += run(n);
		}
		System.out.println("blocks destroyed: " + cells + ", items the original lost past 64 stacks: " + lost);
		for (float strength : new float[] {0, 0.5F}) {
			count("catalyst in stone", BlastRule.NOVA, BlastRule.CATALYST_SIZE, 4, strength);
			count("catalyst in obsidian", BlastRule.NOVA, BlastRule.CATALYST_SIZE, 10, strength);
			count("catalyst in dark matter", BlastRule.NOVA, BlastRule.CATALYST_SIZE, 12, strength);
			count("cataclysm in stone", BlastRule.NOVA, BlastRule.CATACLYSM_SIZE, 4, strength);
			count("armour in stone", BlastRule.COMBUSTION, BlastRule.ARMOR_SIZE, 4, strength);
			count("armour in obsidian", BlastRule.COMBUSTION, BlastRule.ARMOR_SIZE, 10, strength);
			count("armour in dark matter", BlastRule.COMBUSTION, BlastRule.ARMOR_SIZE, 12, strength);
			for (int power = 0; power <= 6; power += 3) {
				count("lens of charge " + power + " in stone", BlastRule.COMBUSTION, BlastRule.lensSize(power), 4, strength);
			}
		}
		System.out.println("cases=" + cases + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}

	/** Blocks by a hash of the position, so that the world needs no array. */
	private static class Scene extends World implements BlastWorld {
		final int seed;
		final int filled;
		final int kinds;
		final Random drops = new Random(5);
		final List<Drop> dropped = new ArrayList<>();

		Scene(int seed, int filled, int kinds) {
			this.seed = seed;
			this.filled = filled;
			this.kinds = kinds;
		}

		@Override
		public int getBlock(int x, int y, int z) {
			if (y < 0 || y >= 256) {
				return 0;
			}
			int hash = new Random((x * 73_856_093L ^ y * 19_349_663L ^ z * 83_492_791L) + seed * 7919L).nextInt() >>> 1;
			return hash % 100 < filled ? 1 + hash / 100 % kinds : 0;
		}

		@Override
		public List<ItemStack> drop(int id) {
			List<ItemStack> stacks = new ArrayList<>();
			for (int i = drops.nextInt(3); i > 0; i--) {
				int kind = drops.nextInt(KINDS);
				Item item = new Item(kind, kind % 9 == 0 ? 1 : kind % 9 == 1 ? 16 : 64);
				ItemStack stack = new ItemStack(item, 1 + drops.nextInt(Math.min(4, item.max())));
				stacks.add(stack);
				dropped.add(new Drop("" + kind, stack.size, item.max()));
			}
			return stacks;
		}

		@Override
		public boolean loaded(int x, int y, int z) {
			return true;
		}

		@Override
		public boolean air(int x, int y, int z) {
			return getBlock(x, y, z) == 0;
		}

		@Override
		public float resistance(int x, int y, int z) {
			return DECLARED[getBlock(x, y, z) - 1];
		}

		@Override
		public float resistanceInPlace(int x, int y, int z) {
			return Block.BY_ID[getBlock(x, y, z)] instanceof SpecialBlock special ? special.inPlace : resistance(x, y, z);
		}
	}

	/** One explosion of each kind in the same place; how many cells it cleared. */
	private static int run(int seed) {
		// The first draws of seeds in a row are nearly the same.
		Random random = new Random(seed * 0x9E3779B97F4A7C15L);
		boolean nova = seed % 2 == 0;
		BlastKind kind = nova ? BlastRule.NOVA : BlastRule.COMBUSTION;
		float size = nova ? random.nextInt(4) == 0 ? BlastRule.CATACLYSM_SIZE : BlastRule.CATALYST_SIZE
				: random.nextInt(3) == 0 ? BlastRule.ARMOR_SIZE : BlastRule.lensSize(random.nextInt(8));
		Scene scene = new Scene(seed, random.nextInt(101), 1 + random.nextInt(DECLARED.length));
		Point centre = new Point(random.nextDouble() * 200 - 100, random.nextInt(5) == 0 ? random.nextDouble() * 5 : 40 + random.nextDouble() * 100,
				random.nextDouble() * 200 - 100);
		PlayerEntity owner = random.nextBoolean() ? new PlayerEntity() : null;
		List<Entity> entities = new ArrayList<>();
		for (int i = 0; i < 12; i++) {
			Entity entity = i == 0 && owner != null ? owner : new Entity();
			double spread = size * 2.2;
			entity.x = centre.x() + (random.nextDouble() * 2 - 1) * spread;
			entity.y = centre.y() + (random.nextDouble() * 2 - 1) * spread;
			entity.z = centre.z() + (random.nextDouble() * 2 - 1) * spread;
			entity.exposure = random.nextInt(4) == 0 ? 0 : random.nextFloat();
			entities.add(entity);
		}
		scene.near = entities;
		scene.random = new Random(seed);
		if (nova) {
			ExplosionNova original = new ExplosionNova(scene, owner, centre.x(), centre.y(), centre.z(), size);
			original.doExplosionA();
			original.doExplosionB();
		} else {
			Combustion original = new Combustion(scene, owner, centre.x(), centre.y(), centre.z(), size);
			original.doExplosionA();
			original.doExplosionB(true);
		}
		String what = "seed " + seed + (nova ? ", nova " : ", combustion ") + size;
		Random draws = new Random(seed);
		List<Cell> cells = BlastRule.destroyed(kind, size, centre, scene, draws::nextFloat);
		// Only a block is cleared in the world of the original.
		List<Cell> cleared = cells.stream().filter(c -> !scene.air(c.x(), c.y(), c.z())).toList();
		check(what + ", blocks in order", scene.cleared.stream().map(p -> new Cell(p.x, p.y, p.z)).toList(), cleared);
		for (Entity entity : entities) {
			Hit hit = entity == owner ? null
					: BlastRule.hit(kind, size, centre, new Point(entity.x, entity.y, entity.z), (float) entity.exposure);
			check(what + ", entity", entity.velocityX + " " + entity.velocityY + " " + entity.velocityZ + " " + entity.damage,
					hit == null ? "0.0 0.0 0.0 0" : (0.0 + hit.x()) + " " + (0.0 + hit.y()) + " " + (0.0 + hit.z()) + " " + hit.damage());
		}
		EntityLootBall ball = (EntityLootBall) scene.added;
		Point at = BlastRule.ballAt(centre, owner == null ? null : new Point(owner.x, owner.y, owner.z));
		check(what + ", ball at", new Point(ball.x, ball.y, ball.z), at);
		Loot loot = BlastRule.loot(scene.dropped);
		check(what + ", loot", Arrays.stream(ball.items).filter(Objects::nonNull).map(ItemStack::toString).toList(),
				loot.ball().stream().map(d -> d.key() + "x" + d.count()).toList());
		int all = scene.dropped.stream().mapToInt(Drop::count).sum();
		int kept = Arrays.stream(ball.items).filter(Objects::nonNull).mapToInt(s -> s.size).sum();
		lost += all - kept;
		check(what + ", on the ground", all - kept, loot.ground().stream().mapToInt(Drop::count).sum());
		return cells.size();
	}

	/** Blocks destroyed in an endless mass of one block, with every draw the same. */
	private static void count(String what, BlastKind kind, float size, int block, float draw) {
		Scene scene = new Scene(0, 100, 1) {
			@Override
			public int getBlock(int x, int y, int z) {
				return block;
			}

			@Override
			public List<ItemStack> drop(int id) {
				return List.of();
			}
		};
		scene.random = new Random() {
			@Override
			public float nextFloat() {
				return draw;
			}
		};
		if (kind == BlastRule.NOVA) {
			ExplosionNova original = new ExplosionNova(scene, null, 0.5, 100.5, 0.5, size);
			original.doExplosionA();
			original.doExplosionB();
		} else {
			Combustion original = new Combustion(scene, null, 0.5, 100.5, 0.5, size);
			original.doExplosionA();
			original.doExplosionB(true);
		}
		System.out.println(what + ", every draw " + draw + ": blocks=" + scene.cleared.size());
		check(what, scene.cleared.size(), BlastRule.destroyed(kind, size, new Point(0.5, 100.5, 0.5), scene, () -> draw).size());
	}

	private static void check(String what, Object original, Object ours) {
		if (!original.equals(ours) && differences++ < 5) {
			String one = original.toString();
			String other = ours.toString();
			System.out.println("  DIFF " + what + "\n    original=" + one.substring(0, Math.min(300, one.length())) + "\n    ours=    "
					+ other.substring(0, Math.min(300, other.length())));
		}
	}
}
