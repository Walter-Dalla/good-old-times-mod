package com.goodoldtimes.ic2.construction;

import java.util.ArrayList;
import java.util.List;

/**
 * The toolbox: what fits in it, which hotbar slots an empty one packs and where a full one puts its
 * stacks back (spec: {@code docs/modpack/industrialcraft-2-espuma.md} § Caixa de ferramentas).
 */
public final class ToolboxRule {
	/** The hotbar slots, 0 to 8. */
	public static final int HOTBAR = 9;
	/** Stacks one toolbox keeps. */
	public static final int CAPACITY = 8;

	private ToolboxRule() {
	}

	/**
	 * Whether a stack fits in the toolbox.
	 *
	 * @param boxable        the item says for itself whether it fits
	 * @param saysYes        its answer, read only when {@code boxable}
	 * @param maxStack       its stack limit
	 * @param scaffoldOrPipe it is the wooden scaffold or the mining pipe
	 */
	public static boolean fits(boolean boxable, boolean saysYes, int maxStack, boolean scaffoldOrPipe) {
		if (boxable) {
			return saysYes;
		}
		return maxStack <= 1 || scaffoldOrPipe;
	}

	/**
	 * The hotbar slots an empty toolbox takes, left to right.
	 *
	 * @param fits        per hotbar slot, whether it holds a stack that fits (false for an empty slot)
	 * @param toolboxSlot the hotbar slot of the toolbox in use, skipped; -1 when it is not in the hotbar
	 * @return at most {@link #CAPACITY} slots, in order
	 */
	public static List<Integer> pack(boolean[] fits, int toolboxSlot) {
		List<Integer> taken = new ArrayList<>();
		for (int slot = 0; slot < Math.min(HOTBAR, fits.length) && taken.size() < CAPACITY; slot++) {
			if (slot != toolboxSlot && fits[slot]) {
				taken.add(slot);
			}
		}
		return taken;
	}

	/**
	 * Where each stored stack goes when a full toolbox is opened: the n-th stack into the n-th empty
	 * hotbar slot from the left.
	 *
	 * @param empty  per hotbar slot, whether it is empty
	 * @param stacks the stacks stored
	 * @return per stored stack, its hotbar slot, or -1 when it is dropped at the player
	 */
	public static int[] unpack(boolean[] empty, int stacks) {
		int[] to = new int[stacks];
		int next = 0;
		for (int slot = 0; slot < Math.min(HOTBAR, empty.length) && next < stacks; slot++) {
			if (empty[slot]) {
				to[next++] = slot;
			}
		}
		for (; next < stacks; next++) {
			to[next] = -1;
		}
		return to;
	}
}
