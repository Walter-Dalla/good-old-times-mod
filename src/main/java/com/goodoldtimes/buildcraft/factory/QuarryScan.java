package com.goodoldtimes.buildcraft.factory;

import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import java.util.BitSet;

/**
 * Finds the next block the quarry digs, free of any game class.
 *
 * <p>The dug area is the inside of the box's frame. Layers go from three above the quarry down
 * to the world's minimum height. A layer whose height is even ({@code Math.floorMod}) walks x
 * forward, an odd one backward; inside it, z goes forward when the x index (counted from the
 * area's first column) and the layer have the same parity, else backward. A
 * {@link DigKind#BLOCKING} cell closes its column for every layer below; a {@link DigKind#SOFT}
 * cell is passed over; the first {@link DigKind#SOLID} cell is the target.
 *
 * <p>The search resumes just after the last target instead of starting again from the top, so
 * the layers already found empty of solid cells are not read again. A cell behind the resume
 * point that becomes solid again (a falling block, something placed) is found only when the
 * quarry starts a new scan (reloaded from no saved point, or reset).
 */
public final class QuarryScan {
	/** The first layer searched is this many blocks above the quarry. */
	public static final int TOP_ABOVE_QUARRY = 3;

	/** Reads the kind of one cell. */
	public interface Cells {
		DigKind kind(int x, int y, int z);
	}

	private final QuarryArea area;
	private final int minY;
	private final int sizeX;
	private final int sizeZ;
	private final BitSet blocked;
	private int layer;
	private int index;

	/**
	 * A new scan from the top.
	 *
	 * @param quarryY height of the quarry block
	 * @param minY    lowest layer dug, the world's minimum height
	 */
	public QuarryScan(QuarryArea area, int quarryY, int minY) {
		this(area, minY, quarryY + TOP_ABOVE_QUARRY, 0, new long[0]);
	}

	/**
	 * A scan loaded from a save.
	 *
	 * @param layer   height of the layer the next search starts in
	 * @param index   position, in walking order, inside that layer
	 * @param blocked the closed columns, as {@link #blockedColumns()} gave them
	 */
	public QuarryScan(QuarryArea area, int minY, int layer, int index, long[] blocked) {
		this.area = area;
		this.minY = minY;
		this.sizeX = area.digSizeX();
		this.sizeZ = area.digSizeZ();
		this.blocked = BitSet.valueOf(blocked);
		this.layer = layer;
		this.index = Math.max(0, index);
	}

	/**
	 * The next solid cell, or null when none is left; the search goes on after it the next time.
	 */
	public Cell next(Cells cells) {
		int perLayer = sizeX * sizeZ;
		for (; layer >= minY; layer--, index = 0) {
			int layerParity = Math.floorMod(layer, 2);
			for (; index < perLayer; index++) {
				int xi = index / sizeZ;
				int searchX = layerParity == 0 ? xi : sizeX - 1 - xi;
				int zi = index % sizeZ;
				int searchZ = Math.floorMod(searchX, 2) == layerParity ? zi : sizeZ - 1 - zi;
				int column = searchX * sizeZ + searchZ;
				if (blocked.get(column)) {
					continue;
				}
				int x = area.xMin() + searchX + 1;
				int z = area.zMin() + searchZ + 1;
				DigKind kind = cells.kind(x, layer, z);
				if (kind == DigKind.BLOCKING) {
					blocked.set(column);
				} else if (kind == DigKind.SOLID) {
					index++;
					return new Cell(x, layer, z);
				}
			}
		}
		return null;
	}

	/**
	 * Closes the column of a cell the quarry found blocking when it got there (lava that flowed
	 * into the target meanwhile), as a new search from the top would.
	 */
	public void markBlocking(int x, int z) {
		int searchX = x - area.xMin() - 1;
		int searchZ = z - area.zMin() - 1;
		if (searchX >= 0 && searchX < sizeX && searchZ >= 0 && searchZ < sizeZ) {
			blocked.set(searchX * sizeZ + searchZ);
		}
	}

	/** Height of the layer the next search starts in, for saving; below the minimum when done. */
	public int layer() {
		return layer;
	}

	/** Position inside that layer, in walking order, for saving. */
	public int index() {
		return index;
	}

	/** The closed columns, for saving. */
	public long[] blockedColumns() {
		return blocked.toLongArray();
	}
}
