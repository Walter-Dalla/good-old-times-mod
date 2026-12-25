import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.goodoldtimes.ee2.power.DropListRule;
import com.goodoldtimes.ee2.power.DropListRule.Pile;

/**
 * Adds the same random drops to the list of the original and to DropListRule, comparing the stacks and their order after
 * each one, and then drops both as a loot ball, which passes every stack through the rule again.
 *
 * <p>The original loses items in two ways that ours does not, and both are checked, not skipped. The rest of a drop
 * that fills the last stack: there ours must be the original's list with exactly that rest after it, and the original
 * goes on from ours. The tag of a joined stack: asserted once, apart, since a kind of ours never joins another.
 *
 * <p>With --sample, fewer lists: enough for a planted fault.
 */
public class Compare {
	private static final ItemEECharged TOOL = new ItemEECharged();
	private static long differences;
	private static long rests;

	public static void main(String[] args) {
		boolean sample = args.length == 1 && args[0].equals("--sample");
		if (args.length > 0 && !sample) {
			throw new IllegalArgumentException(String.join(" ", args));
		}
		Random random = new Random(7);
		int lists = sample ? 20_000 : 1_000_000;
		long additions = 0;
		for (int n = 0; n < lists; n++) {
			ItemStack tool = empty();
			List<Pile> ours = List.of();
			int kinds = 1 + random.nextInt(10);
			for (int left = random.nextInt(30); left > 0; left--) {
				int kind = random.nextInt(kinds);
				int max = ItemStack.MAX[kind / 2];
				int count = 1 + random.nextInt(random.nextInt(3) == 0 ? max : Math.min(4, max));
				ours = add(tool, ours, new Pile(kind, count, max));
				additions++;
			}
			eject(tool, ours);
		}
		System.out.println("additions: cases=" + additions + " differences=" + differences);
		System.out.println("the rest of a full stack lost by the original and kept by ours, known: " + rests);
		int tags = tagKept() ? 0 : 1;
		System.out.println("the tag of a joined stack, lost by the original and known: cases=1 differences=" + tags);
		System.exit(differences + tags == 0 && rests > 0 ? 0 : 1);
	}

	/** The next list of ours; the original's is left equal to it, also after a loss. */
	private static List<Pile> add(ItemStack tool, List<Pile> piles, Pile drop) {
		TOOL.addToDroplist(tool, new ItemStack(drop.kind() / 2, drop.count(), drop.kind() % 2));
		List<Pile> theirs = read(tool);
		List<Pile> ours = DropListRule.add(piles, drop);
		int lost = total(piles) + drop.count() - total(theirs);
		List<Pile> expected = new ArrayList<>(theirs);
		if (lost > 0) {
			rests++;
			expected.add(new Pile(drop.kind(), lost, drop.max()));
			// The original can only lose a part of the drop, after filling the last stack with the other part.
			if (lost >= drop.count() || theirs.getLast().kind() != drop.kind() || theirs.getLast().count() != drop.max()) {
				expected.clear();
			}
		}
		if (!ours.equals(expected)) {
			if (differences++ < 5) {
				System.out.println("  DIFF " + piles + " + " + drop + ": original " + theirs + ", ours " + ours);
			}
		}
		if (!ours.equals(theirs)) {
			write(tool, ours);
		}
		return ours;
	}

	/** The ball of the original, beside one filled with ours; it is empty-handed exactly when the list is empty. */
	private static void eject(ItemStack tool, List<Pile> piles) {
		ItemEECharged.dropped = null;
		TOOL.ejectDropList(new World(), tool, 0, 0, 0);
		long before = rests;
		ItemStack ball = empty();
		List<Pile> ours = List.of();
		for (Pile pile : piles) {
			ours = add(ball, ours, pile);
		}
		if (piles.isEmpty() != (ItemEECharged.dropped == null)) {
			differences++;
		} else if (!piles.isEmpty()) {
			List<Pile> theirs = read(ItemEECharged.dropped);
			boolean lost = rests > before;
			// After a loss the balls part ways; each addition was already compared, so only that it did lose is left.
			if (lost ? total(theirs) >= total(ours) : !theirs.equals(ours)) {
				if (differences++ < 5) {
					System.out.println("  DIFF ball of " + piles + ": original " + theirs + ", ours " + ours);
				}
			}
			if (!read(tool).isEmpty()) {
				differences++;
			}
		}
	}

	/** Two stacks of one item, the second with a tag: one stack without it in the original, two in ours. */
	private static boolean tagKept() {
		ItemStack tool = empty();
		ItemStack tagged = new ItemStack(0, 1, 0);
		tagged.setNbt(new NbtCompound());
		TOOL.addToDroplist(tool, new ItemStack(0, 1, 0));
		TOOL.addToDroplist(tool, tagged);
		ItemStack[] theirs = TOOL.getDroplist(tool);
		List<Pile> ours = DropListRule.add(DropListRule.add(List.of(), new Pile(0, 1, 64)), new Pile(1, 1, 64));
		return theirs.length == 1 && theirs[0].size == 2 && theirs[0].nbt == null && ours.equals(List.of(new Pile(0, 1, 64), new Pile(1, 1, 64)));
	}

	private static ItemStack empty() {
		ItemStack tool = new ItemStack(new Item());
		tool.setNbt(new NbtCompound());
		TOOL.cleanDroplist(tool);
		return tool;
	}

	private static List<Pile> read(ItemStack tool) {
		List<Pile> piles = new ArrayList<>();
		for (ItemStack stack : TOOL.getDroplist(tool)) {
			if (stack != null) {
				piles.add(new Pile(stack.id * 2 + stack.metadata, stack.size, stack.getMaxSize()));
			}
		}
		return piles;
	}

	private static void write(ItemStack tool, List<Pile> piles) {
		NbtList list = new NbtList();
		for (Pile pile : piles) {
			NbtCompound entry = new NbtCompound();
			new ItemStack(pile.kind() / 2, pile.count(), pile.kind() % 2).writeNbt(entry);
			list.addElement(entry);
		}
		tool.nbt.put("droplist", list);
	}

	private static int total(List<Pile> piles) {
		return piles.stream().mapToInt(Pile::count).sum();
	}
}
