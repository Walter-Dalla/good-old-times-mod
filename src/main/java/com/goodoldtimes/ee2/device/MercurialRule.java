package com.goodoldtimes.ee2.device;

import java.util.OptionalLong;
import java.util.Set;

import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.area.Shape.Face;

/**
 * Where the mercurial eye builds and what it costs ({@code docs/modpack/equivalent-exchange-2-dispositivos.md}, Olho
 * mercurial). Pure: no game class.
 */
public final class MercurialRule {
	/** The states of the build mode, in the order of its key. */
	public static final int EXTEND = 0;
	public static final int CREATE = 1;
	public static final int TRANSMUTE = 2;
	public static final int PILLAR = 3;

	/** A pillar's column goes through blocks in its first layers, this one the last. */
	private static final int LAST_LAYER_THROUGH = 4;
	/** Blocks that were placed by an item apart in 1.2.5 and share its id now. */
	private static final Set<String> ITEMS_APART = Set.of("minecraft:cake", "minecraft:cauldron", "minecraft:comparator", "minecraft:nether_wart",
			"minecraft:repeater", "minecraft:sugar_cane");

	private MercurialRule() {
	}

	/** The cell the wall or the pillar starts from. A layer of snow gives its place to the block it covers, or to the one behind and above. */
	public static Cell origin(Cell clicked, Face face, boolean snow, int mode) {
		Cell origin = clicked;
		if (snow && face == Face.UP) {
			origin = origin.offset(0, -1, 0);
		} else if (snow && face != Face.DOWN) {
			origin = origin.offset(-face.x, 1, -face.z);
		}
		return mode == CREATE ? origin.offset(face.x, face.y, face.z) : origin;
	}

	/** Whether a column of the pillar goes on past a block it cannot replace. */
	public static boolean goesThrough(int layer) {
		return layer <= LAST_LAYER_THROUGH;
	}

	/** What placing a block of value {@code cost} leaves in the star; empty = refused. */
	public static OptionalLong place(long points, int cost) {
		return cost > 0 && points >= cost ? OptionalLong.of(points - cost) : OptionalLong.empty();
	}

	/** What changing a block of value {@code from} into one of value {@code to} leaves in the star, which gets the difference back when there is one. */
	public static OptionalLong transmute(long points, long capacity, int from, int to) {
		if (from <= 0 || to <= 0) {
			return OptionalLong.empty();
		}
		long left = points - ((long) to - from);
		boolean overflows = to < from && left > capacity;
		return left < 0 || overflows ? OptionalLong.empty() : OptionalLong.of(left);
	}

	/** Whether the item with this id is the block with this id, and not an item that places it, as seeds, doors and beds were. */
	public static boolean isTheBlock(String item, String block) {
		return item.equals(block) && !block.endsWith("_door") && !block.endsWith("_bed") && !ITEMS_APART.contains(block);
	}
}
