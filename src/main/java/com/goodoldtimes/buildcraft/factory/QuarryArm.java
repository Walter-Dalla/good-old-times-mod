package com.goodoldtimes.buildcraft.factory;

import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;

/**
 * The quarry's dig phase, free of any game class: the head of the arm, where it goes, how fast,
 * and the cycle of finding a block, reaching it and digging it.
 *
 * <p>The head moves in the XZ plane along the straight line fixed when the target was set, and
 * vertically at half that speed; each axis snaps onto the target once it is closer than twice the
 * speed. Every tick a target is pending, the arm takes {@code 2 + stored / 1000} MJ from the store
 * (all or nothing) and moves {@code 0.015 + taken / 200} blocks: a fuller store digs faster.
 */
public final class QuarryArm {
	/** Store values of the frame phase. */
	public static final int BUILD_MIN_RECEIVED = 25;
	public static final int BUILD_MAX_RECEIVED = 25;
	public static final int BUILD_ACTIVATION = 25;
	/** Store values of the dig phase. */
	public static final int DIG_MIN_RECEIVED = 30;
	public static final int DIG_MAX_RECEIVED = 200;
	public static final int DIG_ACTIVATION = 50;
	/** The store's capacity in both phases. */
	public static final int CAPACITY = 7000;
	/** The speed the arm has before its first move. */
	public static final double INITIAL_SPEED = 0.03;
	/** The head starts this far inside the box's first corner, on x and on z. */
	public static final double HEAD_CORNER_OFFSET = 0.75;
	/** The fraction of a block added to the head's start height. */
	public static final double HEAD_LIFT = 0.25;
	/** The head starts this many whole blocks below the frame's top. */
	public static final int HEAD_BELOW_TOP = 2;
	/** Added to the dug width to make the reach the home point is centred on. */
	public static final double HOME_REACH_EXTRA = 0.5;
	/** The home point is this many blocks above the quarry. */
	public static final int HOME_ABOVE_QUARRY = 2;
	/** MJ a move takes with an empty store. */
	public static final float MOVE_BASE_ENERGY = 2.0F;
	/** Each this many MJ stored add one MJ to a move. */
	public static final float STORED_PER_EXTRA_ENERGY = 1000.0F;
	/** The step of a move with no MJ counted. */
	public static final double BASE_STEP = 0.015;
	/** MJ taken for one more block of step. */
	public static final float ENERGY_PER_BLOCK_STEP = 200.0F;

	/** Everything a save keeps. */
	public record Saved(double headX, double headY, double headZ, double targetX, double targetY, double targetZ,
			double angle, boolean movingXZ, boolean movingY, boolean digging, boolean inProcess, Cell target) {
	}

	private final QuarryArea box;
	private final int quarryY;
	private double headX;
	private double headY;
	private double headZ;
	private double targetX;
	private double targetY;
	private double targetZ;
	private double angle;
	private boolean movingXZ;
	private boolean movingY;
	private boolean digging;
	private boolean inProcess;
	private double speed = INITIAL_SPEED;
	private Cell target;

	/**
	 * A new arm, its head over the first inner corner of the box, two blocks below the frame's
	 * top; not digging yet.
	 */
	public QuarryArm(QuarryArea box, int quarryY) {
		this.box = box;
		this.quarryY = quarryY;
		this.headX = box.xMin() + HEAD_CORNER_OFFSET;
		this.headY = quarryY + box.sizeY() - 1 + HEAD_LIFT - HEAD_BELOW_TOP;
		this.headZ = box.zMin() + HEAD_CORNER_OFFSET;
		this.targetX = headX;
		this.targetY = headY;
		this.targetZ = headZ;
	}

	/** An arm loaded from a save. */
	public QuarryArm(QuarryArea box, int quarryY, Saved saved) {
		this(box, quarryY);
		this.headX = saved.headX();
		this.headY = saved.headY();
		this.headZ = saved.headZ();
		this.targetX = saved.targetX();
		this.targetY = saved.targetY();
		this.targetZ = saved.targetZ();
		this.angle = saved.angle();
		this.movingXZ = saved.movingXZ();
		this.movingY = saved.movingY();
		this.digging = saved.digging();
		this.inProcess = saved.inProcess();
		this.target = saved.target();
	}

	public Saved saved() {
		return new Saved(headX, headY, headZ, targetX, targetY, targetZ, angle, movingXZ, movingY, digging, inProcess,
				target);
	}

	/** Sends the head towards a point; the XZ direction is fixed now, from where the head is. */
	public void setTarget(double x, double y, double z) {
		targetX = x;
		targetY = y;
		targetZ = z;
		angle = Math.atan2(z - headZ, x - headX);
		movingXZ = true;
		movingY = true;
	}

	/**
	 * Moves the head one step.
	 *
	 * @return whether the head reached its target on this step
	 */
	public boolean move(double instantSpeed) {
		boolean reached = false;
		if (movingXZ) {
			if (Math.abs(targetX - headX) < instantSpeed * 2 && Math.abs(targetZ - headZ) < instantSpeed * 2) {
				headX = targetX;
				headZ = targetZ;
				movingXZ = false;
				reached = !movingY;
			} else {
				headX += Math.cos(angle) * instantSpeed;
				headZ += Math.sin(angle) * instantSpeed;
			}
		}
		if (movingY) {
			if (Math.abs(targetY - headY) < instantSpeed * 2) {
				headY = targetY;
				movingY = false;
				reached = !movingXZ;
			} else if (targetY > headY) {
				headY += instantSpeed / 2;
			} else {
				headY -= instantSpeed / 2;
			}
		}
		return reached;
	}

	/** Starts the cycle (the quarry's first tick). */
	public void start() {
		digging = true;
	}

	/**
	 * The work of one working tick of the dig phase: with nothing pending, asks the scan for the
	 * next block and aims the head one above it; with none left, sends the head home and stops
	 * digging.
	 *
	 * @return whether a new movement started
	 */
	public boolean work(QuarryScan scan, QuarryScan.Cells cells) {
		if (inProcess || !digging) {
			return false;
		}
		Cell next = scan.next(cells);
		if (next != null) {
			target = next;
			setTarget(next.x(), next.y() + 1, next.z());
		} else {
			target = null;
			double reach = box.sizeZ() - 2 + HOME_REACH_EXTRA;
			setTarget(box.xMin() + reach / 2.0, quarryY + HOME_ABOVE_QUARRY, box.zMin() + reach / 2.0);
			digging = false;
		}
		inProcess = true;
		return true;
	}

	/**
	 * One game tick: while a movement is pending, takes {@code 2 + stored / 1000} MJ (all or
	 * nothing) and moves the head by {@code 0.015 + taken / 200}.
	 *
	 * @return the cell to dig when the head just reached it (dig it if it is still solid), else
	 *         null
	 */
	public Cell tick(MjBuffer store) {
		if (!inProcess) {
			return null;
		}
		speed = 0;
		float toUse = MOVE_BASE_ENERGY + store.stored() / STORED_PER_EXTRA_ENERGY;
		float used = store.use(toUse, toUse, true);
		if (used <= 0) {
			return null;
		}
		speed = BASE_STEP + used / ENERGY_PER_BLOCK_STEP;
		if (!move(speed)) {
			return null;
		}
		inProcess = false;
		Cell reached = target;
		target = null;
		return reached;
	}

	/** Whether the quarry still has work: false once the scan found nothing and the head went home. */
	public boolean digging() {
		return digging;
	}

	/** Whether a movement is pending. */
	public boolean inProcess() {
		return inProcess;
	}

	/** The cell being reached, or null (none, or the head going home). */
	public Cell target() {
		return target;
	}

	public double headX() {
		return headX;
	}

	public double headY() {
		return headY;
	}

	public double headZ() {
		return headZ;
	}

	public double targetX() {
		return targetX;
	}

	public double targetY() {
		return targetY;
	}

	public double targetZ() {
		return targetZ;
	}

	/** The step of the last tick, for drawing; 0 on a tick the store gave nothing. */
	public double speed() {
		return speed;
	}
}
