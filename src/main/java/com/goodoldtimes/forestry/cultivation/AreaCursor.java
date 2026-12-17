package com.goodoldtimes.forestry.cultivation;

/**
 * The walk of a harvester or a mill over its area, with no game class: z first, then x, then y, from
 * the corner (0, 0, 0). The machine calls {@link #advance} before each look, so a pass never looks at
 * the start corner and its last look, with the area {@link #finished}, is at (0, top, 0) again.
 */
public final class AreaCursor {
	/** The walk as it is saved. */
	public record Saved(int x, int y, int z, boolean finished) {
	}

	private final int sizeX;
	private final int sizeY;
	private final int sizeZ;
	private int x;
	private int y;
	private int z;
	private boolean finished;

	public AreaCursor(int sizeX, int sizeY, int sizeZ) {
		this.sizeX = sizeX;
		this.sizeY = sizeY;
		this.sizeZ = sizeZ;
	}

	/** To the next cell. Past the last one the area is finished: x and z are back at 0, y stays at the top. */
	public void advance() {
		if (z < sizeZ - 1) {
			z++;
			return;
		}
		z = 0;
		if (x < sizeX - 1) {
			x++;
			return;
		}
		x = 0;
		if (y < sizeY - 1) {
			y++;
		} else {
			finished = true;
		}
	}

	/** Back to the start corner, for a new pass. */
	public void reset() {
		load(0, 0, 0, false);
	}

	public Saved save() {
		return new Saved(x, y, z, finished);
	}

	/** For loading: the saved values, as they are. */
	public void load(int x, int y, int z, boolean finished) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.finished = finished;
	}

	public int x() {
		return x;
	}

	public int y() {
		return y;
	}

	public int z() {
		return z;
	}

	/** Whether the pass is over; the machine then calls {@link #reset}. */
	public boolean finished() {
		return finished;
	}
}
