package com.goodoldtimes.buildcraft.builders;

import java.util.Arrays;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * A template or a blueprint, free of any game class: a box of cells read by x, y and z, an anchor
 * inside it and a name. The cell type is left to the caller: the pure rules never look inside a
 * cell; the game layer gives cells that carry a block state, the block entity data and the stored
 * requirements. A template uses {@link Boolean} cells ("block" or "no block").
 *
 * <p>A null cell is "nothing": no block in a template, air in a blueprint.
 *
 * <p>Cells are treated as values: a copy or a rotation shares them, so the caller's cell type must
 * not be changed after it is put in a blueprint (rotating gives a new cell).
 *
 * @param <C> the cell type
 */
public final class Blueprint<C> {
	/** What the architect table writes. */
	public enum Kind {
		/** "Block" or "no block" for every cell; built with whatever materials the builder has. */
		TEMPLATE,
		/** Every block of the box, built with its own requirements. */
		BLUEPRINT
	}

	/** The cells a blueprint covers when its anchor is put at a position, both ends included. */
	public record Box(int xMin, int yMin, int zMin, int xMax, int yMax, int zMax) {
	}

	/** Reads a cell of the world box, in coordinates relative to the box's minimum corner. */
	@FunctionalInterface
	public interface CellReader<C> {
		C read(int x, int y, int z);
	}

	/** Whether a cell of the world box, relative to its minimum corner, holds a block (not air). */
	@FunctionalInterface
	public interface Occupancy {
		boolean occupied(int x, int y, int z);
	}

	private final Kind kind;
	private int sizeX;
	private final int sizeY;
	private int sizeZ;
	private int anchorX;
	private int anchorY;
	private int anchorZ;
	private String name;
	private Object[] cells;

	/** An empty blueprint (every cell nothing), anchored at its minimum corner, with no name. */
	public Blueprint(Kind kind, int sizeX, int sizeY, int sizeZ) {
		if (sizeX <= 0 || sizeY <= 0 || sizeZ <= 0) {
			throw new IllegalArgumentException("size " + sizeX + "x" + sizeY + "x" + sizeZ);
		}
		this.kind = Objects.requireNonNull(kind);
		this.sizeX = sizeX;
		this.sizeY = sizeY;
		this.sizeZ = sizeZ;
		this.cells = new Object[sizeX * sizeY * sizeZ];
	}

	/**
	 * The template of a box: a cell is "block" where the world holds a block and "no block" where
	 * it holds air; with the architect table powered the two are swapped. Every cell is set
	 * (never null), as the original wrote one mark per cell.
	 */
	public static Blueprint<Boolean> captureTemplate(int sizeX, int sizeY, int sizeZ, Occupancy world, boolean powered) {
		Blueprint<Boolean> result = new Blueprint<>(Kind.TEMPLATE, sizeX, sizeY, sizeZ);
		for (int x = 0; x < sizeX; x++) {
			for (int y = 0; y < sizeY; y++) {
				for (int z = 0; z < sizeZ; z++) {
					result.set(x, y, z, templateMark(world.occupied(x, y, z), powered));
				}
			}
		}
		return result;
	}

	/** The mark of one template cell: "block" when occupied, swapped when the table is powered. */
	public static boolean templateMark(boolean occupied, boolean powered) {
		return occupied != powered;
	}

	/** The blueprint of a box: every cell as the reader gives it (air included). */
	public static <C> Blueprint<C> captureBlueprint(int sizeX, int sizeY, int sizeZ, CellReader<C> world) {
		Blueprint<C> result = new Blueprint<>(Kind.BLUEPRINT, sizeX, sizeY, sizeZ);
		for (int x = 0; x < sizeX; x++) {
			for (int y = 0; y < sizeY; y++) {
				for (int z = 0; z < sizeZ; z++) {
					result.set(x, y, z, world.read(x, y, z));
				}
			}
		}
		return result;
	}

	/**
	 * Left turns the architect table gives a capture, from the facing of its front (the side that
	 * looked at the player who placed it), as steps on x and z. The capture is turned so that a
	 * table whose front looks west (toward negative x) keeps it as it is.
	 */
	public static int captureLeftTurns(int frontX, int frontZ) {
		return (4 - buildLeftTurns(frontX, frontZ)) % 4;
	}

	/**
	 * Left turns the builder gives a blueprint before building, from the facing of its front, as
	 * steps on x and z: none looking west, one looking north, two looking east, three looking
	 * south. They undo the turns of a capture by a table with the same facing.
	 */
	public static int buildLeftTurns(int frontX, int frontZ) {
		if (frontX < 0 && frontZ == 0) {
			return 0;
		}
		if (frontX == 0 && frontZ < 0) {
			return 1;
		}
		if (frontX > 0 && frontZ == 0) {
			return 2;
		}
		if (frontX == 0 && frontZ > 0) {
			return 3;
		}
		throw new IllegalArgumentException("not a horizontal facing: " + frontX + "," + frontZ);
	}

	public Kind kind() {
		return kind;
	}

	public int sizeX() {
		return sizeX;
	}

	public int sizeY() {
		return sizeY;
	}

	public int sizeZ() {
		return sizeZ;
	}

	public int anchorX() {
		return anchorX;
	}

	public int anchorY() {
		return anchorY;
	}

	public int anchorZ() {
		return anchorZ;
	}

	/** The name given on the architect table's screen, or null when none was typed. */
	public String name() {
		return name;
	}

	public void setName(String name) {
		this.name = name == null || name.isEmpty() ? null : name;
	}

	public void setAnchor(int x, int y, int z) {
		this.anchorX = x;
		this.anchorY = y;
		this.anchorZ = z;
	}

	/** Sets the anchor to the architect table's position minus the minimum corner of the box. */
	public void anchorAtTable(int tableX, int tableY, int tableZ, int boxXMin, int boxYMin, int boxZMin) {
		setAnchor(tableX - boxXMin, tableY - boxYMin, tableZ - boxZMin);
	}

	@SuppressWarnings("unchecked")
	public C get(int x, int y, int z) {
		return (C) cells[index(x, y, z)];
	}

	public void set(int x, int y, int z, C cell) {
		cells[index(x, y, z)] = cell;
	}

	/**
	 * One left turn: the box swaps its x and z sizes, the cell that was at (x, z) goes to
	 * (old z size - 1 - z, x), and the anchor follows the same way. Seen from above, the content
	 * turns from positive x toward positive z. Each cell that is not nothing is replaced by what
	 * {@code turnCell} gives for it (the cell's own turn: a facing, an axis).
	 */
	public void rotateLeft(UnaryOperator<C> turnCell) {
		int newSizeX = sizeZ;
		int newSizeZ = sizeX;
		Object[] turned = new Object[cells.length];
		for (int x = 0; x < newSizeX; x++) {
			for (int y = 0; y < sizeY; y++) {
				for (int z = 0; z < newSizeZ; z++) {
					C old = get(z, y, sizeZ - 1 - x);
					turned[(x * sizeY + y) * newSizeZ + z] = old == null ? null : turnCell.apply(old);
				}
			}
		}
		int newAnchorX = sizeZ - 1 - anchorZ;
		int newAnchorZ = anchorX;
		cells = turned;
		sizeX = newSizeX;
		sizeZ = newSizeZ;
		anchorX = newAnchorX;
		anchorZ = newAnchorZ;
	}

	/** {@code times} left turns in a row. */
	public void rotateLeft(int times, UnaryOperator<C> turnCell) {
		for (int i = 0; i < Math.floorMod(times, 4); i++) {
			rotateLeft(turnCell);
		}
	}

	/** The box the blueprint covers when its anchor is put at (x, y, z). */
	public Box boxAt(int x, int y, int z) {
		return new Box(x - anchorX, y - anchorY, z - anchorZ,
				x + sizeX - anchorX - 1, y + sizeY - anchorY - 1, z + sizeZ - anchorZ - 1);
	}

	/** A copy with its own cell array (the cells themselves are shared). */
	public Blueprint<C> copy() {
		Blueprint<C> result = new Blueprint<>(kind, sizeX, sizeY, sizeZ);
		result.anchorX = anchorX;
		result.anchorY = anchorY;
		result.anchorZ = anchorZ;
		result.name = name;
		result.cells = cells.clone();
		return result;
	}

	/**
	 * Equal by content: same kind, sizes and anchor, and equal cells at every position (nothing
	 * only equals nothing). The name does not count.
	 */
	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof Blueprint<?> other)) {
			return false;
		}
		return kind == other.kind && sizeX == other.sizeX && sizeY == other.sizeY && sizeZ == other.sizeZ
				&& anchorX == other.anchorX && anchorY == other.anchorY && anchorZ == other.anchorZ
				&& Arrays.equals(cells, other.cells);
	}

	@Override
	public int hashCode() {
		return Objects.hash(kind, sizeX, sizeY, sizeZ, anchorX, anchorY, anchorZ, Arrays.hashCode(cells));
	}

	private int index(int x, int y, int z) {
		if (x < 0 || x >= sizeX || y < 0 || y >= sizeY || z < 0 || z >= sizeZ) {
			throw new IndexOutOfBoundsException(x + "," + y + "," + z);
		}
		return (x * sizeY + y) * sizeZ + z;
	}
}
