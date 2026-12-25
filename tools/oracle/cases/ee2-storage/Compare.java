import com.goodoldtimes.ee2.storage.AttractRule;
import com.goodoldtimes.ee2.storage.AttractRule.Params;
import com.goodoldtimes.ee2.storage.AttractRule.Piece;
import com.goodoldtimes.ee2.storage.AttractRule.Vec;
import com.goodoldtimes.ee2.storage.CondenseRule.Eaten;
import com.goodoldtimes.ee2.storage.CondenseRule.Product;
import com.goodoldtimes.ee2.storage.CondenseRule.Step;
import com.goodoldtimes.ee2.storage.RepairRule;
import com.goodoldtimes.ee2.storage.StorageEffects;
import com.goodoldtimes.ee2.storage.StorageEffects.Slot;
import ee.AlchemyBagData;
import ee.EEItem;
import ee.EEMaps;
import ee.EntityLootBall;
import ee.ItemKleinStar;
import ee.ModLoader;
import ee.Storage;
import ee.TileAlchChest;
import ee.TileCondenser;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.block.BlockWithBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Box;

/**
 * Runs the rules of com.goodoldtimes.ee2.storage beside the original's chest, bag and energy condenser on random storages and counts the
 * differences. {@code --fault <n>} plants one wrong rule; {@code --faults} plants each, and exits 0 only when all are caught.
 *
 * <p>The original's array has only the visible slots here, so the slots it hid, a named fix of ours, are out of the
 * comparison; so are the deletion of what does not fit and an entity at the exact centre.
 */
public class Compare {
	private static final int CASES = 100_000;
	private static final double HALF = 0.125;
	private static final Map<String, String> IDS = Map.of(
			"1006", StorageEffects.TALISMAN_OF_REPAIR, "1010", StorageEffects.GEM_OF_ETERNAL_DENSITY,
			"1011", StorageEffects.VOID_RING, "1012", StorageEffects.BLACK_HOLE_BAND);
	private static final Item CHEST_BLOCK = new Item(54);
	private static final Item TOOL = tool(new Item(1020));
	private static final Item STAR = tool(new ItemKleinStar(1021));
	/** Cheap materials, the chain, then what is never eaten. The last one is worth as much as red matter. */
	private static final Item[] ITEMS = {new Item(4), new Item(5), new Item(6), Item.IRON_INGOT, Item.GOLD_INGOT, Item.DIAMOND,
			EEItem.darkMatter, EEItem.redMatter, CHEST_BLOCK, TOOL, STAR, new Item(7), new Item(1022)};
	private static final int[] VALUES = {1, 32, 128, 256, 2048, 8192, 139264, 466944, 8, 768, 8192, 0, 466944};
	private static final List<Product> CHAIN = List.of(EEItem.redMatter, EEItem.darkMatter, Item.DIAMOND, Item.GOLD_INGOT, Item.IRON_INGOT)
			.stream().map(item -> new Product("" + item.id, VALUES[Arrays.asList(ITEMS).indexOf(item)], item.max)).toList();
	private static final Item[] SWITCHES = {EEItem.repairCharm, EEItem.eternalDensity, EEItem.voidRing, EEItem.attractionRing, new Item(4)};

	private static Random random;
	private static Faults.Rules rules;
	private static int differences;
	private static boolean quiet;

	private static Item tool(Item item) {
		item.damageable = true;
		item.max = 1;
		return item;
	}

	public static void main(String[] args) {
		new BlockWithBlockEntity(CHEST_BLOCK.id);
		for (int i = 0; i < ITEMS.length; i++) {
			EEMaps.values.put(ITEMS[i].id, VALUES[i]);
		}
		EEMaps.chargedItems.put(0, STAR.id);
		if (args.length == 1 && args[0].equals("--faults")) {
			quiet = true;
			boolean caught = true;
			for (int fault = 1; fault <= Faults.COUNT; fault++) {
				int found = compare(fault);
				System.out.println("fault " + fault + ": differences=" + found + (found == 0 ? " NOT CAUGHT" : ""));
				caught &= found > 0;
			}
			System.exit(caught ? 0 : 1);
		}
		System.exit(compare(args.length == 2 && args[0].equals("--fault") ? Integer.parseInt(args[1]) : 0) == 0 ? 0 : 1);
	}

	private static int compare(int fault) {
		random = new Random(9);
		rules = Faults.planted(fault);
		differences = 0;
		int made = 0;
		int grabbed = 0;
		int taken = 0;
		for (int n = 0; n < CASES; n++) {
			effects(owner());
			repair(owner());
			made += condense(random.nextInt(3) == 0 ? new TileCondenser() : owner());
			grabbed += attract(n % 2 == 0);
			taken += push(owner()) ? 1 : 0;
		}
		if (!quiet) {
			System.out.println("products made: " + made + ", entities grabbed: " + grabbed + ", stacks taken: " + taken + " of " + CASES);
			System.out.println("cases=" + 5 * CASES + " differences=" + differences);
		}
		return differences;
	}

	private static Storage owner() {
		return random.nextBoolean() ? new TileAlchChest() : new AlchemyBagData();
	}

	private static boolean check(String what, Object original, Object ours) {
		boolean equal = original.equals(ours);
		if (!equal && differences++ < 5 && !quiet) {
			System.out.println("  DIFF " + what + "\n    original=" + original + "\n    ours=    " + ours);
		}
		return equal;
	}

	private static void effects(Storage owner) {
		owner.items = fill(1 + random.nextInt(8), SWITCHES);
		StorageEffects ours = rules.effects(slots(owner.items, s -> false));
		owner.markDirty();
		List<Integer> active = IntStream.range(0, owner.items.length).filter(i -> owner.items[i] != null && owner.items[i].active).boxed().toList();
		check("effects", new StorageEffects(owner.repairOn, owner.condenseOn, owner.attracts(), owner.condenseOn ? owner.eternalDensity : -1, active), ours);
	}

	/** Sixty ticks, with the effect going off now and then. */
	private static void repair(Storage owner) {
		owner.items = fill(4, ITEMS);
		ItemStack[] ours = copy(owner.items);
		RepairRule rule = rules.repair();
		for (int tick = 1; tick <= 60; tick++) {
			boolean on = random.nextInt(20) > 0;
			if (on) {
				owner.doRepair();
			}
			if (rule.tick(on)) {
				rules.repaired(slots(ours, s -> s.item == STAR)).forEach(i -> ours[i].metadata--);
			}
			if (!check("repair, tick " + tick, text(owner.items), text(ours))) {
				return;
			}
		}
	}

	/** Fifteen steps of one storage; how many products they make. */
	private static int condense(Storage owner) {
		owner.items = fill(1 + random.nextInt(12), Arrays.copyOf(ITEMS, 1 + random.nextInt(ITEMS.length)));
		int first = owner instanceof TileCondenser ? 1 : 0;
		int working = random.nextInt(owner.items.length);
		ItemStack gem = new ItemStack(random.nextBoolean() ? EEItem.eternalDensity : EEItem.voidRing, 1);
		gem.emc = random.nextInt(random.nextInt(3) == 0 ? 600_000 : 3000);
		owner.items[working] = gem;
		owner.eternalDensity = working;
		ItemStack[] ours = copy(owner.items);
		int made = 0;
		for (int step = 1; step <= 15; step++) {
			owner.doCondense(owner.items[working]);
			Step change = rules.step(slots(ours, s -> s.item == STAR || s.item == EEItem.redMatter || s.item == CHEST_BLOCK), first, working,
					ours[working].emc, CHAIN);
			ours[working].emc = Math.toIntExact(change.stored());
			for (Eaten eaten : change.eaten()) {
				ItemStack stack = ours[eaten.slot()];
				stack.size -= eaten.count();
				if (stack.size == 0) {
					ours[eaten.slot()] = null;
				}
			}
			if (change.product() != null) {
				made++;
				int slot = change.productSlot();
				if (ours[slot] == null) {
					ours[slot] = new ItemStack(item(change.product().id()), 1);
				} else {
					ours[slot].size++;
				}
			}
			if (!check("condense, step " + step, text(owner.items), text(ours))) {
				return made;
			}
		}
		return made;
	}

	/** One tick of attraction among a few entities; how many are grabbed. */
	private static int attract(boolean chest) {
		PlayerEntity player = new PlayerEntity();
		player.x = random.nextInt(9) - 4 + random.nextDouble();
		player.y = random.nextInt(9) + random.nextDouble();
		player.z = random.nextInt(9) - 4 + random.nextDouble();
		int[] corner = {(int) Math.floor(player.x), (int) Math.floor(player.y), (int) Math.floor(player.z)};
		TileAlchChest tile = new TileAlchChest();
		tile.x = corner[0];
		tile.y = corner[1];
		tile.z = corner[2];
		Storage owner = chest ? tile : new AlchemyBagData();
		Params params = chest ? AttractRule.CHEST : AttractRule.BAG;
		List<Entity> entities = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			Entity entity = switch (random.nextInt(5)) {
				case 0 -> new ExperienceOrbEntity();
				case 1, 2 -> new EntityLootBall();
				default -> new ItemEntity();
			};
			double spread = random.nextBoolean() ? 2 : 11;
			entity.x = corner[0] + 0.5 + (random.nextDouble() * 2 - 1) * spread;
			entity.y = corner[1] + 0.5 + (random.nextDouble() * 2 - 1) * spread;
			entity.z = corner[2] + 0.5 + (random.nextDouble() * 2 - 1) * spread;
			entity.shape = Box.fromPool(entity.x - HALF, entity.y - HALF, entity.z - HALF, entity.x + HALF, entity.y + HALF, entity.z + HALF);
			entities.add(entity);
		}
		ModLoader.getMinecraftInstance().world.entities.clear();
		ModLoader.getMinecraftInstance().world.entities.addAll(entities);
		owner.attract(player);
		for (Entity entity : entities) {
			double dx = entity.x - corner[0];
			double dy = entity.y - corner[1];
			double dz = entity.z - corner[2];
			boolean drawn = !(entity instanceof ExperienceOrbEntity);
			Vec pull = drawn ? rules.pull(params, dx, dy, dz) : null;
			Vec speed = new Vec(0, 0, 0);
			for (int i = 0; pull != null && i < (entity instanceof EntityLootBall ? rules.lootBallPulls(params) : 1); i++) {
				speed = new Vec(speed.x() + pull.x(), speed.y() + pull.y(), speed.z() + pull.z());
			}
			String what = (chest ? "chest, " : "bag, ") + entity.getClass().getSimpleName() + " at " + dx + " " + dy + " " + dz;
			check("pull, " + what, speed(entity.velocityX, entity.velocityY, entity.velocityZ), speed(speed.x(), speed.y(), speed.z()));
			check("grab, " + what, owner.grabbed.contains(entity), drawn && rules.grabs(params, dx, dy, dz, HALF));
		}
		return owner.grabbed.size();
	}

	/** Ours starts from the corner and the original from the world, so the last bits of a double differ. */
	private static List<Long> speed(double x, double y, double z) {
		return List.of(Math.round(x * 1e11), Math.round(y * 1e11), Math.round(z * 1e11));
	}

	/** A dropped stack going in; whether a slot took it. */
	private static boolean push(Storage owner) {
		Item[] few = {ITEMS[0], ITEMS[1], TOOL};
		owner.items = fill(1 + random.nextInt(6), few);
		ItemStack[] ours = copy(owner.items);
		ItemEntity entity = new ItemEntity();
		entity.item = stack(few[random.nextInt(few.length)]);
		ItemStack piece = entity.item.copy();
		int slot = rules.fit(slots(ours, s -> false), new Piece(key(piece), piece.size, piece.getMaxSize()));
		if (slot >= 0 && ours[slot] == null) {
			ours[slot] = piece;
		} else if (slot >= 0) {
			ours[slot].size += piece.size;
		}
		boolean taken = owner.PushStack(entity);
		check("push of " + key(piece) + "x" + piece.size, taken + text(owner.items), (slot >= 0) + text(ours));
		return taken;
	}

	private static ItemStack[] fill(int size, Item[] from) {
		ItemStack[] slots = new ItemStack[size];
		int full = random.nextInt(11);
		for (int i = 0; i < size; i++) {
			slots[i] = random.nextInt(10) < full ? stack(from[random.nextInt(from.length)]) : null;
		}
		return slots;
	}

	/** Some stacks of a plain item have a metadata of their own, which keeps them apart from the others. */
	private static ItemStack stack(Item item) {
		ItemStack stack = new ItemStack(item, item.max == 1 ? 1 : 1 + random.nextInt(item.max));
		stack.metadata = item.damageable ? random.nextInt(4) : IDS.containsKey("" + item.id) || random.nextInt(4) > 0 ? 0 : 1;
		return stack;
	}

	private static ItemStack[] copy(ItemStack[] stacks) {
		return Arrays.stream(stacks).map(s -> s == null ? null : s.copy()).toArray(ItemStack[]::new);
	}

	private static List<Slot> slots(ItemStack[] stacks, Predicate<ItemStack> excluded) {
		return Arrays.stream(stacks).map(s -> s == null ? Slot.EMPTY
				: new Slot(IDS.getOrDefault("" + s.id, "" + s.id), key(s), s.size, EEMaps.getEMC(s), s.item.damageable ? s.metadata : 0,
						s.item.damageable ? 100 : 0, excluded.test(s))).toList();
	}

	private static String key(ItemStack stack) {
		return stack.metadata == 0 ? "" + stack.id : stack.id + "#" + stack.metadata;
	}

	private static Item item(String id) {
		Map<String, Item> items = new HashMap<>();
		Arrays.stream(ITEMS).forEach(item -> items.put("" + item.id, item));
		return items.get(id);
	}

	private static String text(ItemStack[] stacks) {
		return Arrays.stream(stacks).map(s -> s == null ? "-" : key(s) + "x" + s.size + (s.emc > 0 ? "(" + s.emc + ")" : "")).toList().toString();
	}
}
