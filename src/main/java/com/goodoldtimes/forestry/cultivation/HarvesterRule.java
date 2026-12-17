package com.goodoldtimes.forestry.cultivation;

import com.goodoldtimes.forestry.cultivation.FarmOutputRule.Face;
import com.goodoldtimes.forestry.cultivation.HarvesterKind.Cell;
import com.goodoldtimes.forestry.cultivation.HarvesterKind.Crop;
import com.goodoldtimes.forestry.cultivation.HarvesterKind.Cut;
import java.util.List;
import java.util.function.Predicate;

/**
 * A harvester at work, with no game class: it walks its area, cuts the first ripe crop it meets and,
 * in a tree, goes on up and down the trunk from there. Cells are offsets from the harvester.
 *
 * @param <S> a stack of items, as the machine keeps it
 */
public final class HarvesterRule<S> {
	/** Cells looked at in one work step, at most. */
	public static final int LOOKS_PER_STEP = 200;

	public static final int SLOTS = 8;
	/** The first slot of what is picked up; the ones before it hold what is cut. */
	public static final int FIRST_WINDFALL_SLOT = 4;

	/** The machine around the rule: its slots and the world. */
	public interface Host<S> extends HarvesterKind.Blocks {
		/** The id of the item in the slot, or null when it is empty. */
		String itemAt(int slot);

		/** The id of the stack's item. */
		String itemOf(S stack);

		/**
		 * Whether the slot still takes something of this stack: it is empty, or holds the same item
		 * below its limit.
		 */
		boolean hasRoom(int slot, S stack);

		/** Puts the stack in the slot only when all of it fits; otherwise answers false and changes nothing. */
		boolean putWhole(int slot, S stack);

		/** Removes the block and answers what it gives, both as {@code cut} says. */
		List<S> cut(int dx, int dy, int dz, Cut cut);

		/** Offers every stack lying in the area; the ones {@code keep} answers true for leave the world. */
		void collectWindfall(Predicate<S> keep);

		/** Sends the slots to the pipes or the inventories around. */
		void push();
	}

	/**
	 * The work as it is saved.
	 *
	 * @param pending the cell to look at in the next step, or null
	 */
	public record Saved(AreaCursor.Saved cursor, Cell pending) {
	}

	private final HarvesterKind kind;
	private final Host<S> host;
	private final AreaCursor cursor;
	/** The cell to look at in the next step, or null. */
	private Cell pending;

	public HarvesterRule(HarvesterKind kind, Host<S> host) {
		this.kind = kind;
		this.host = host;
		this.cursor = new AreaCursor(HarvesterKind.SIZE_XZ, kind.sizeY(), HarvesterKind.SIZE_XZ);
	}

	/**
	 * One work step.
	 *
	 * @return whether it uses its energy: always, but for a pending cell with no crop left
	 */
	public boolean work() {
		if (pending != null) {
			return workPending();
		}
		for (int looks = 0; looks < LOOKS_PER_STEP && !cursor.finished(); looks++) {
			cursor.advance();
			if (cutIfRipe(new Cell(cursor.x() + HarvesterKind.OFFSET_XZ, cursor.y() + HarvesterKind.OFFSET_Y,
					cursor.z() + HarvesterKind.OFFSET_XZ))) {
				break;
			}
		}
		host.collectWindfall(this::keepWindfall);
		host.push();
		if (cursor.finished()) {
			cursor.reset();
		}
		return true;
	}

	/** Looks at the pending cell alone; nothing is picked up nor sent in this step. */
	private boolean workPending() {
		Cell cell = pending;
		pending = null;
		if (kind.cropAt(host, cell.dx(), cell.dy(), cell.dz()) == null) {
			return false;
		}
		cutIfRipe(cell);
		return true;
	}

	private boolean cutIfRipe(Cell cell) {
		Crop crop = kind.cropAt(host, cell.dx(), cell.dy(), cell.dz());
		if (crop == null || !crop.isRipe(host, cell.dx(), cell.dy(), cell.dz())) {
			return false;
		}
		store(host.cut(cell.dx(), cell.dy(), cell.dz(), crop.cut()));
		pending = crop.next(host, cell.dx(), cell.dy(), cell.dz());
		return true;
	}

	/**
	 * Each stack goes to the first product slot with room, and is lost when that one does not take it
	 * whole. A stack with no slot at all is lost with every stack after it.
	 */
	private void store(List<S> products) {
		for (S product : products) {
			int slot = firstSlotWithRoom(product);
			if (slot < 0) {
				return;
			}
			host.putWhole(slot, product);
		}
	}

	private int firstSlotWithRoom(S product) {
		for (int slot = 0; slot < FIRST_WINDFALL_SLOT; slot++) {
			if (host.hasRoom(slot, product)) {
				return slot;
			}
		}
		return -1;
	}

	/** The whole lying stack into the first slot that takes all of it; with none, it stays on the ground. */
	private boolean keepWindfall(S lying) {
		if (!kind.isWindfall(host.itemOf(lying))) {
			return false;
		}
		for (int slot = FIRST_WINDFALL_SLOT; slot < SLOTS; slot++) {
			if (host.putWhole(slot, lying)) {
				return true;
			}
		}
		return false;
	}

	/** Whether automation may put something in the slot: never. */
	public boolean canInsert(int slot, Face face) {
		return false;
	}

	/**
	 * Whether automation may take what is in the slot by this face. The item decides, not the slot: a
	 * side sensitive harvester gives what it picks up by top and bottom, and the rest by the sides.
	 */
	public boolean canExtract(int slot, Face face) {
		String item = host.itemAt(slot);
		if (item == null) {
			return false;
		}
		boolean end = face == Face.UP || face == Face.DOWN;
		return !kind.sideSensitive() || kind.isWindfall(item) == end;
	}

	public Saved save() {
		return new Saved(cursor.save(), pending);
	}

	/** For loading: the work goes on where it stopped. */
	public void load(Saved saved) {
		AreaCursor.Saved walk = saved.cursor();
		cursor.load(walk.x(), walk.y(), walk.z(), walk.finished());
		pending = saved.pending();
	}
}
