import com.goodoldtimes.forestry.storage.BackpackRule.Mode;
import com.goodoldtimes.forestry.storage.BackpackRule.Pack;
import com.goodoldtimes.forestry.storage.BackpackRule.Slots;
import com.goodoldtimes.forestry.storage.BackpackRule.Stack;
import com.goodoldtimes.forestry.storage.ResupplyRule;
import forestry.PickupHandler;
import forestry.TileMachine;
import forestry.apiculture.ContainerApiaristInventory;
import forestry.apiculture.ItemBeeGE;
import forestry.apiculture.MachineApiaristChest;
import forestry.config.ForestryItem;
import forestry.storage.ContainerBackpack;
import forestry.storage.ItemBackpack;
import forestry.storage.ResupplyHandler;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.Chests;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Runs BackpackRule and ResupplyRule beside the original's own methods on random inventories and counts the differences. */
public class Compare {
	private static final int CASES = 200_000;
	/** The most one slot holds of each item; the last one is a bee. */
	private static final int[] MAX = {64, 64, 16, 1, 64, 1};
	private static final int BEE = MAX.length - 1;
	/** The kinds in the order they are served; the last one is the apiarist bag. */
	private static final int APIARIST = 6;
	private static final int[] CHESTS = {0, 15, 26, 27, 54, 125};

	private static final Random random = new Random(30);
	private static Faults.Rules rules;
	private static int differences;

	/** Our side of an inventory. */
	record Side(Stack[] stacks) implements Slots {
		@Override
		public int size() {
			return stacks.length;
		}

		@Override
		public Stack get(int slot) {
			return stacks[slot];
		}

		@Override
		public void set(int slot, Stack stackOrNull) {
			stacks[slot] = stackOrNull;
		}
	}

	/** A backpack the player carries, on both sides. */
	record Carried(ItemStack original, Side ours) {
		int kind() {
			return original.item.kind;
		}

		Mode mode() {
			return Mode.values()[Math.min(3, original.damage)];
		}

		Pack pack(Mode mode) {
			return new Pack(mode, accepts(original.item), ours);
		}
	}

	/** One player with backpacks, on both sides. */
	record Case(PlayerEntity player, Side ours, List<Carried> carried) {
		/** The backpacks as the caller of our rules hands them over: by kind, then by slot. */
		List<Carried> served() {
			return carried.stream().sorted((a, b) -> a.kind() - b.kind()).toList();
		}

		String original() {
			return text(all(player)) + carried.stream().map(c -> text(c.original.contents)).toList();
		}

		String rules() {
			return text(ours) + carried.stream().map(c -> text(c.ours)).toList();
		}
	}

	public static void main(String[] args) {
		int fault = args.length == 2 && args[0].equals("--fault") ? Integer.parseInt(args[1]) : 0;
		rules = Faults.planted(fault);
		ItemBeeGE.bee = BEE;
		modes();
		int modes = differences;
		int served = 0;
		int apart = 0;
		for (int n = 0; n < CASES; n++) {
			served += chest() ? 1 : 0;
		}
		int chests = differences - modes;
		for (int n = 0; n < CASES; n++) {
			apart += pickup() ? 0 : 1;
		}
		int pickups = differences - modes - chests;
		for (int n = 0; n < CASES / 20; n++) {
			resupply();
		}
		System.out.println("differences: mode cycle " + modes + ", chest " + chests + " (traded " + served + " of " + CASES
				+ "), pickup " + pickups + ", resupply " + (differences - modes - chests - pickups));
		System.out.println("set apart: " + apart + " pickups of an item no carried backpack accepts, which our rule leaves to the game");
		System.out.println("cases=" + (2 * CASES + CASES / 20) + " differences=" + differences);
		System.exit(differences == 0 ? 0 : 1);
	}

	private static void check(String what, Object original, Object ours) {
		if (!original.equals(ours) && differences++ < 5) {
			System.out.println("  DIFF " + what + "\n    original=" + original + "\n    ours=    " + ours);
		}
	}

	private static Predicate<String> accepts(ItemBackpack item) {
		return key -> item.valid.contains(Integer.parseInt(key));
	}

	/** Sneaking and using it in the air, from every number the original keeps the mode in. */
	private static void modes() {
		for (int damage = 0; damage <= ResupplyRule.READY; damage++) {
			ItemStack stack = new ItemStack(100, 1, 1);
			stack.damage = damage;
			ItemBackpack item = new ItemBackpack(0, 15, Set.of());
			Mode before = Mode.valueOf(item.getMode(stack).name());
			item.startUsing(stack, null, new PlayerEntity());
			check("mode after " + before, item.getMode(stack).name(), before.next().name());
			if (before == Mode.RECEIVE) {
				check("counter at the start", stack.damage, ResupplyRule.START);
			}
		}
	}

	/** Sneaking and using it on a block; whether the two traded. */
	private static boolean chest() {
		ItemBackpack[] items = items();
		ItemStack stack = backpack(items[random.nextInt(items.length)], 100);
		Side ours = side(stack.contents);
		Mode mode = Mode.values()[Math.min(3, stack.damage)];
		int slots = CHESTS[random.nextInt(CHESTS.length)];
		int block = random.nextInt(5);
		BlockEntity target = switch (block) {
			case 0 -> new ChestBlockEntity(slots);
			case 1, 2 -> new TileMachine(slots);
			case 3 -> new Chests(slots);
			default -> new BlockEntity();
		};
		if (target instanceof TileMachine machine) {
			machine.machine = block == 2 ? new MachineApiaristChest() : new Object();
		}
		ItemStack[] chest = target instanceof Chests inventory ? inventory.items : new ItemStack[0];
		fill(chest, chest.length);
		Side ourChest = side(chest);

		World world = new World();
		world.target = target;
		boolean traded = stack.item.onItemUseFirst(stack, new PlayerEntity(), world, 0, 0, 0, 0);
		boolean serves = rules.serves(block == 0, chest.length, block == 1 || block == 2, block == 2 && stack.item.kind == APIARIST);
		if (serves) {
			rules.exchange(mode, ours, accepts(stack.item), ourChest);
		}
		check("block " + block + " of " + chest.length + " slots, " + mode,
				traded + text(stack.contents) + text(chest), serves + text(ours) + text(ourChest));
		return traded;
	}

	/** A pickup; false when no carried backpack accepts the item, where the two differ on purpose. */
	private static boolean pickup() {
		Case it = player();
		int id = random.nextInt(MAX.length);
		ItemEntity entity = new ItemEntity();
		entity.item = new ItemStack(id, 1 + random.nextInt(MAX[id]), MAX[id]);
		Stack picked = stack(entity.item);
		it.player.menu = switch (random.nextInt(4)) {
			case 0 -> new ContainerBackpack();
			case 1 -> new ContainerApiaristInventory();
			default -> new Object();
		};
		boolean screenOpen = id == BEE ? it.player.menu instanceof ContainerApiaristInventory : it.player.menu instanceof ContainerBackpack;
		List<Pack> packs = it.served().stream().map(c -> c.pack(c.mode())).toList();
		String before = it.rules();
		int left = rules.pickUp(picked, it.ours, packs, screenOpen);
		if (packs.stream().noneMatch(p -> p.accepts().test(picked.item()))) {
			check("a pickup left alone", before + picked.count(), it.rules() + left);
			return false;
		}
		new PickupHandler().onItemPickup(it.player, entity);
		check("pickup of " + picked + ", " + it.player.menu.getClass().getSimpleName(), it.original() + entity.item.size, it.rules() + left);
		return true;
	}

	/** Fifty ticks of one player. */
	private static void resupply() {
		Case it = player();
		it.player.menu = random.nextInt(4) == 0 ? new ContainerBackpack() : new Object();
		int[] counters = it.carried.stream().mapToInt(c -> c.original.damage).toArray();
		List<Mode> modes = it.carried.stream().map(Carried::mode).toList();
		for (int tick = 0; tick < 50; tick++) {
			ResupplyHandler.instance.resupply(it.player);
			if (!(it.player.menu instanceof ContainerBackpack)) {
				for (Carried carried : it.served()) {
					int i = it.carried.indexOf(carried);
					if (carried.kind() != APIARIST && modes.get(i) == Mode.RESUPPLY) {
						counters[i] = rules.tick(counters[i], it.ours, carried.pack(Mode.RESUPPLY));
					} else if (carried.kind() != APIARIST) {
						check("counter out of the mode", ResupplyRule.START, rules.tick(counters[i], it.ours, carried.pack(modes.get(i))));
					}
				}
			}
			check("resupply, tick " + tick, it.original() + it.carried.stream().map(c -> c.original.damage).toList(),
					it.rules() + Arrays.stream(counters).boxed().toList());
		}
	}

	/** The seven kinds, each with a random list; only the apiarist bag takes bees, and nothing else. */
	private static ItemBackpack[] items() {
		ItemBackpack[] items = new ItemBackpack[APIARIST + 1];
		for (int kind = 0; kind < items.length; kind++) {
			Set<Integer> valid = new HashSet<>();
			for (int id = 0; id < BEE; id++) {
				if (random.nextInt(3) == 0) {
					valid.add(id);
				}
			}
			items[kind] = new ItemBackpack(kind, kind == APIARIST ? 125 : random.nextBoolean() ? 15 : 45,
					kind == APIARIST ? Set.of(BEE) : valid);
		}
		ForestryItem.minerBackpack = items[0];
		ForestryItem.diggerBackpack = items[1];
		ForestryItem.foresterBackpack = items[2];
		ForestryItem.hunterBackpack = items[3];
		ForestryItem.adventurerBackpack = items[4];
		ForestryItem.builderBackpack = items[5];
		ForestryItem.apiaristBackpack = items[APIARIST];
		return items;
	}

	/** A player with up to four backpacks, several of one kind at times. */
	private static Case player() {
		ItemBackpack[] items = items();
		PlayerEntity player = new PlayerEntity();
		ItemStack[] slots = player.inventory.items;
		fill(slots, slots.length);
		int many = random.nextInt(5);
		for (int n = 0; n < many; n++) {
			slots[random.nextInt(slots.length)] = backpack(items[random.nextInt(random.nextBoolean() ? 2 : items.length)], 100 + n);
		}
		List<Carried> carried = new ArrayList<>();
		for (ItemStack stack : slots) {
			if (stack != null && stack.item != null) {
				carried.add(new Carried(stack, side(stack.contents)));
			}
		}
		return new Case(player, side(all(player)), carried);
	}

	private static ItemStack backpack(ItemBackpack item, int id) {
		ItemStack stack = new ItemStack(id, 1, 1);
		stack.item = item;
		int mode = random.nextInt(4);
		stack.damage = mode < 3 ? mode : new int[] {3, 3, 20, 39, 40}[random.nextInt(5)];
		stack.contents = new ItemStack[item.slots];
		fill(stack.contents, item.slots);
		return stack;
	}

	/** Random stacks; how full it is changes from one inventory to the next. */
	private static void fill(ItemStack[] slots, int size) {
		int full = random.nextInt(11);
		for (int slot = 0; slot < size; slot++) {
			if (random.nextInt(10) < full) {
				int id = random.nextInt(MAX.length);
				slots[slot] = new ItemStack(id, random.nextInt(4) == 0 ? MAX[id] : 1 + random.nextInt(MAX[id]), MAX[id]);
			}
		}
	}

	private static ItemStack[] all(PlayerEntity player) {
		ItemStack[] all = Arrays.copyOf(player.inventory.items, 40);
		System.arraycopy(player.inventory.armor, 0, all, 36, 4);
		return all;
	}

	private static Stack stack(ItemStack stack) {
		return stack == null ? null : new Stack(String.valueOf(stack.id), stack.size, stack.max);
	}

	private static Side side(ItemStack[] stacks) {
		return new Side(Arrays.stream(stacks).map(Compare::stack).toArray(Stack[]::new));
	}

	private static String text(ItemStack[] stacks) {
		return text(side(stacks));
	}

	private static String text(Side side) {
		StringBuilder text = new StringBuilder("[");
		for (Stack stack : side.stacks) {
			text.append(stack == null ? "-" : stack.item() + "x" + stack.count()).append(' ');
		}
		return text.append(']').toString();
	}
}
