import com.goodoldtimes.redpower.micro.BenchRefillRule;
import com.goodoldtimes.redpower.micro.BenchRefillRule.Move;
import com.goodoldtimes.redpower.micro.BenchRefillRule.Stack;
import eloraam.base.ContainerAdvBench;
import eloraam.base.TileAdvBench;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.crafting.CraftingManager;
import net.minecraft.entity.mob.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.slot.CraftingResultSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * The project table of the original beside BenchRefillRule, over random grids and stocks of few kinds of item: the
 * last use, the 27 slots after one craft, and the crafts and the 27 slots after a whole shift-craft. The destination
 * of the shift-craft has always room: that test is the menu's. With --sample, fewer cases: enough for a planted fault.
 */
public class Compare {
	private static final Item STONE = new Item(1, 64, 0, false, null);
	private static final Item WOOL = new Item(2, 64, 0, true, null);
	private static final Item BUCKET = new Item(3, 1, 0, false, null);
	private static final Item WATER = new Item(4, 1, 0, false, BUCKET);
	private static final Item TOOL = new Item(5, 1, 10, false, null);
	private static final Item PEARL = new Item(6, 16, 0, false, null);
	/** A container that stacks, full and empty: the swap moves the whole stack. */
	private static final Item BOWL = new Item(7, 64, 0, false, null);
	private static final Item SOUP = new Item(8, 64, 0, false, BOWL);
	/** Stacks while it is new, not when it is worn. */
	private static final Item PLATE = new Item(9, 64, 10, false, null);
	private static final List<Item> ITEMS = List.of(STONE, WOOL, BUCKET, WATER, TOOL, PEARL, BOWL, SOUP, PLATE);
	private static final Item[] RESULTS = {STONE, PEARL, TOOL, WOOL};

	private static long diffs;

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !sample) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		int cases = sample ? 200_000 : 2_000_000;
		long total = 0;
		Random random = new Random(26);
		long lastUses = 0;
		long refilled = 0;
		long swapped = 0;
		for (int n = 0; n < cases; n++) {
			ItemStack[] start = slots(random);
			recipes(random.nextInt());
			PlayerEntity player = new PlayerEntity();
			player.full = random.nextBoolean();
			TileAdvBench table = table(start);
			ContainerAdvBench theirs = new ContainerAdvBench(player, table);
			boolean last = theirs.slotCraft.isLastUse();
			theirs.slotCraft.onItemRemoved(null);

			ItemStack[] ours = copy(start);
			boolean ourLast = BenchRefillRule.lastUse(grid(ours), stock(ours));
			List<Move> moves = craft(player, ours);
			lastUses += last ? 1 : 0;
			refilled += moves.stream().filter(move -> !move.swap()).count();
			swapped += moves.stream().filter(Move::swap).count();
			if (last != ourLast || !text(ours).equals(text(table.contents))) {
				diff("craft", start, last + " " + text(table.contents), ourLast + " " + text(ours));
			}
		}
		System.out.println("one craft: cases=" + cases + " last uses=" + lastUses + " refills=" + refilled + " swaps=" + swapped + " differences=" + diffs);
		total += diffs;
		diffs = 0;

		long[] stops = new long[4];
		for (int n = 0; n < cases; n++) {
			ItemStack[] start = slots(random);
			recipes(random.nextInt());
			PlayerEntity player = new PlayerEntity();
			player.full = random.nextBoolean();
			TileAdvBench table = table(start);
			ContainerAdvBench theirs = new ContainerAdvBench(player, table);
			theirs.shiftCraft();
			ItemStack[] ours = copy(start);
			int crafts = shiftCraft(player, ours, stops);
			if (crafts != theirs.slotCraft.crafts || !text(ours).equals(text(table.contents))) {
				diff("shift-craft", start, theirs.slotCraft.crafts + " " + text(table.contents), crafts + " " + text(ours));
			}
		}
		System.out.println("shift-craft: cases=" + cases + " stopped at the limit=" + stops[0] + " before the last use=" + stops[1]
				+ " with no result=" + stops[2] + " with another result=" + stops[3] + " differences=" + diffs);
		total += diffs;
		boolean everyBranch = lastUses > 0 && refilled > 0 && swapped > 0 && Arrays.stream(stops).allMatch(stop -> stop > 0);
		if (!everyBranch) {
			System.out.println("a branch was never reached");
		}
		System.exit(total == 0 && everyBranch ? 0 : 1);
	}

	private static void diff(String what, ItemStack[] start, String original, String ours) {
		if (diffs++ < 3) {
			System.out.println("  DIFF " + what + " of " + text(start) + "\n    original " + original + "\n    ours     " + ours);
		}
	}

	// ---- the random table ----
	private static ItemStack[] slots(Random random) {
		Item[] kinds = new Item[1 + random.nextInt(4)];
		Arrays.setAll(kinds, i -> ITEMS.get(random.nextInt(ITEMS.size())));
		int gridCount = random.nextInt(4) == 0 ? 64 : 1 + random.nextInt(3);
		int stockFill = random.nextInt(4);
		ItemStack[] slots = new ItemStack[27];
		for (int slot = 0; slot < 27; slot++) {
			if (slot < 9 ? random.nextInt(3) == 0 : random.nextInt(4) >= stockFill) {
				continue;
			}
			Item item = kinds[random.nextInt(kinds.length)];
			int metadata = item.kinds ? random.nextInt(2) : item.maxDamage > 0 && random.nextBoolean() ? 1 + random.nextInt(3) : 0;
			int count = slot < 9 ? 1 + random.nextInt(gridCount) : 1 + random.nextInt(random.nextBoolean() ? 3 : 64);
			slots[slot] = new ItemStack(item.id, Math.min(count, item.stack), metadata);
		}
		return slots;
	}

	/** What a grid makes: any function of what lies in each cell, so that it changes when a cell does. */
	private static void recipes(int seed) {
		CraftingManager.recipes = grid -> {
			int hash = 0;
			boolean empty = true;
			for (int slot = 0; slot < 9; slot++) {
				ItemStack held = grid.getItem(slot);
				empty &= held == null;
				hash = hash * 31 + (held == null ? 0 : held.id * 8 + (held.getItem().kinds ? held.metadata : 0));
			}
			int pick = new Random(hash * 0x9E3779B97F4A7C15L ^ seed).nextInt(12);
			Item made = RESULTS[pick % 4];
			return empty || pick >= 10 ? null : new ItemStack(made.id, made.stack == 1 ? 1 : 1 + pick / 4, 0);
		};
	}

	private static TileAdvBench table(ItemStack[] start) {
		TileAdvBench table = new TileAdvBench();
		table.contents = copy(start);
		return table;
	}

	private static ItemStack[] copy(ItemStack[] slots) {
		ItemStack[] copy = new ItemStack[slots.length];
		Arrays.setAll(copy, i -> slots[i] == null ? null : slots[i].copy());
		return copy;
	}

	private static String text(ItemStack[] slots) {
		StringBuilder text = new StringBuilder();
		for (int slot = 0; slot < 27; slot++) {
			ItemStack held = slots[slot];
			text.append(slot == 9 ? " | " : " ").append(held == null ? "-" : held.size + "x" + held.id + ":" + held.metadata);
		}
		return text.toString();
	}

	// ---- our side, as the menu runs it ----
	/** What the rule sees: the kind of an item is part of its key, its wear is not. */
	private static Stack stack(ItemStack held) {
		if (held == null) {
			return null;
		}
		Item item = held.getItem();
		return new Stack(item.kinds ? item.id + ":" + held.metadata : item.id, held.size, held.isStackable(),
				item.getRecipeRemainder() == null ? null : item.getRecipeRemainder().id);
	}

	private static Stack[] stacks(ItemStack[] slots, int from, int to) {
		Stack[] stacks = new Stack[to - from];
		Arrays.setAll(stacks, i -> stack(slots[from + i]));
		return stacks;
	}

	private static Stack[] grid(ItemStack[] slots) {
		return stacks(slots, 0, 9);
	}

	private static Stack[] stock(ItemStack[] slots) {
		return stacks(slots, 9, 27);
	}

	/** The crafting of the game alone, then the moves of the rule. */
	private static List<Move> craft(PlayerEntity player, ItemStack[] slots) {
		Stack[] before = grid(slots);
		new CraftingResultSlot(player, new Slots(slots), null, 0, 0, 0).onItemRemoved(null);
		List<Move> moves = new ArrayList<>(BenchRefillRule.afterTake(before, grid(slots), stock(slots)));
		for (Move move : moves) {
			ItemStack spare = slots[9 + move.stock()];
			if (move.swap()) {
				slots[9 + move.stock()] = slots[move.grid()];
				slots[move.grid()] = spare;
			} else {
				slots[move.grid()] = spare.split(1);
				slots[9 + move.stock()] = spare.size == 0 ? null : spare;
			}
		}
		return moves;
	}

	private static int shiftCraft(PlayerEntity player, ItemStack[] slots, long[] stops) {
		ItemStack first = CraftingManager.recipes.apply(new Slots(slots));
		if (first == null) {
			return 0;
		}
		int limit = BenchRefillRule.shiftCraftLimit(first.getMaxSize());
		int crafts = 0;
		int made = 0;
		ItemStack now = first;
		while (true) {
			made += now.size;
			craft(player, slots);
			crafts++;
			now = CraftingManager.recipes.apply(new Slots(slots));
			boolean last = BenchRefillRule.lastUse(grid(slots), stock(slots));
			if (!BenchRefillRule.shiftCraftGoesOn(made, limit, last, stack(now), stack(first))) {
				stops[made >= limit ? 0 : last ? 1 : now == null ? 2 : 3]++;
				return crafts;
			}
		}
	}

	private record Slots(ItemStack[] slots) implements Inventory {
		@Override
		public int getSize() {
			return 9;
		}

		@Override
		public ItemStack getItem(int slot) {
			return slots[slot];
		}

		@Override
		public void setItem(int slot, ItemStack item) {
			slots[slot] = item;
		}

		@Override
		public ItemStack removeItem(int slot, int amount) {
			ItemStack taken = slots[slot].split(amount);
			if (slots[slot].size == 0) {
				slots[slot] = null;
			}
			return taken;
		}
	}
}
