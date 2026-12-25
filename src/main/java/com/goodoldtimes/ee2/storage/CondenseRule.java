package com.goodoldtimes.ee2.storage;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.storage.StorageEffects.Slot;

/**
 * The condensing of a storage with a Gem of Eternal Density or a Void Ring: cheap items become EMC kept on the
 * working item, and that EMC becomes the dearest product of the chain it can pay.
 */
public final class CondenseRule {
	/** Items eaten in one step, at most. */
	private static final int EATEN_PER_STEP = 10;

	private CondenseRule() {
	}

	/** What the chain makes, with the item's default components. {@code maxCount} is the size of a full stack. */
	public record Product(String id, int value, int maxCount) {
	}

	/** {@code count} items taken from a slot. */
	public record Eaten(int slot, int count) {
	}

	/**
	 * What one step changes.
	 *
	 * @param stored EMC on the working item afterwards
	 * @param eaten what to take from each slot, before the product goes in; a slot may appear only once
	 * @param product the product made, one item, or null
	 * @param productSlot where it goes, empty by then or with room in its stack; -1 without a product
	 */
	public record Step(long stored, List<Eaten> eaten, Product product, int productSlot) {
		public Step {
			eaten = List.copyOf(eaten);
		}
	}

	/**
	 * One tick of condensing. The caller marks as {@code excluded} what is never eaten: Klein stars, red matter
	 * and blocks that hold content.
	 *
	 * <p>The products are tried from the dearest down. The first one that the cheaper materials plus the stored
	 * EMC can pay takes the step, even when it is not finished in it, and the ones after it wait. A product is
	 * tried only while the cheapest material of the storage is worth less than it.
	 *
	 * <p>The original could put a product in a slot past the visible ones, where it was lost. Here, with no
	 * visible slot to take it, the product is not made and its EMC stays on the working item.
	 *
	 * @param first the first slot of the storage proper: what lies before it counts in the sum that says whether a
	 *     product can be paid, as the target of the energy condenser does, but not as the cheapest material, and is
	 *     neither eaten nor added to
	 * @param working the slot of the working item, which is neither eaten nor added to; it may lie before {@code first}
	 * @param stored EMC on the working item
	 * @param chain the products, dearest first
	 */
	public static Step step(List<Slot> slots, int first, int working, long stored, int visible, List<Product> chain) {
		int size = Math.min(visible, slots.size());
		List<Slot> materials = new ArrayList<>(slots.subList(0, size));
		if (working >= 0 && working < size) {
			materials.set(working, Slot.EMPTY);
		}
		int cheapest = cheapest(materials.subList(Math.min(first, size), size));
		for (Product product : chain) {
			if (cheapest >= product.value()) {
				break;
			}
			if (worth(materials, product.value()) + stored >= product.value()) {
				return work(slots, materials, first, stored, product);
			}
		}
		return new Step(stored, List.of(), null, -1);
	}

	private static Step work(List<Slot> slots, List<Slot> materials, int first, long stored, Product product) {
		int[] left = new int[materials.size()];
		List<Eaten> eaten = new ArrayList<>();
		int budget = EATEN_PER_STEP;
		for (int i = first; i < left.length; i++) {
			Slot slot = materials.get(i);
			left[i] = Math.max(0, slots.get(i).count());
			if (budget > 0 && isMaterial(slot) && slot.value() < product.value()) {
				int count = Math.min(budget, slot.count());
				eaten.add(new Eaten(i, count));
				stored += (long) slot.value() * count;
				left[i] -= count;
				budget -= count;
			}
		}
		if (stored >= product.value()) {
			for (int i = first; i < left.length; i++) {
				if (left[i] == 0 || materials.get(i).mergeKey().equals(product.id()) && left[i] < product.maxCount()) {
					return new Step(stored - product.value(), eaten, product, i);
				}
			}
		}
		return new Step(stored, eaten, null, -1);
	}

	/** Value of the cheapest material; 0 without any, so that the stored EMC alone can still pay a product. */
	private static int cheapest(List<Slot> materials) {
		return materials.stream().filter(CondenseRule::isMaterial).mapToInt(Slot::value).min().orElse(0);
	}

	/** EMC of every material worth less than {@code value}. */
	private static long worth(List<Slot> materials, int value) {
		return materials.stream()
				.filter(slot -> isMaterial(slot) && slot.value() < value)
				.mapToLong(slot -> (long) slot.value() * slot.count())
				.sum();
	}

	private static boolean isMaterial(Slot slot) {
		return !slot.isEmpty() && !slot.excluded() && slot.value() > 0;
	}
}
