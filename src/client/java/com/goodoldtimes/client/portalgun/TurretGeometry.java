package com.goodoldtimes.client.portalgun;

import java.util.List;

import com.goodoldtimes.portalgun.rule.BulletRule;
import com.goodoldtimes.portalgun.rule.ProjectileRule.Point;
import com.goodoldtimes.portalgun.rule.TurretCycle;
import com.goodoldtimes.portalgun.rule.TurretRule;
import com.goodoldtimes.portalgun.rule.TurretRule.Kind;

/**
 * Every number of the turret's model, with no game class: its parts and boxes, where they sit on the
 * 64 x 64 skin, how far the side panels slide and where the barrels are. Units are the model's
 * pixels, y down from the top as entity models count, the feet at {@link #FEET}, the front towards
 * -z, the turret's left towards +x; the renderer draws a pixel {@link #SCALE} / 16 blocks big.
 * <p>
 * The look is ours: an egg-shaped white body on three thin legs, one round eye, and a panel on each
 * side that slides out with two short barrels. The body stands still on the body's yaw; the panels
 * turn with the head, as the original's arms did. The skins in {@code tools/textures/portalgun_turrets.py}
 * paint the same rectangles.
 */
public final class TurretGeometry {
	/** The original drew its turret this much bigger than its model. */
	public static final float SCALE = 1.15F;
	/** Height of the feet in the model. */
	public static final float FEET = 24.0F;
	/** Width and height of the skin. */
	public static final int TEXTURE_SIZE = 64;
	/** Height of the eye in the model: the rule's eye height. */
	public static final float EYE_Y = FEET - TurretRule.EYE_HEIGHT * 16.0F / SCALE;
	/** Sideways distance of the barrels from the middle, panels open: the rule's. */
	public static final float BARREL_SIDE = (float) (BulletRule.SIDE * 16.0 / SCALE);
	/** Distance of a barrel above or below the eye: the rule's. */
	public static final float BARREL_RISE = (float) (BulletRule.RISE * 16.0 / SCALE);
	/** How far a panel slides from closed to open. */
	public static final float PANEL_TRAVEL = 2.2F;
	/** A closed panel's middle, sideways: inside the body. */
	public static final float PANEL_CLOSED = BARREL_SIDE - PANEL_TRAVEL;
	/** Tint of a bouncy turret, as the original's: its cyan at 0.96. */
	public static final int BOUNCY_TINT = 0xFF278CCA;
	/** A faulty turret's laser sight is off 1 tick in this many. */
	public static final int LASER_FLICKER = 11;
	/** How far forward of the panel's middle a barrel's mouth is. */
	private static final float BARREL_MOUTH = -3.4F;
	/** The legs' tilt away from the body, in radians. */
	private static final float LEG_TILT = 0.3F;

	private TurretGeometry() {
	}

	/** A box of a part: its corner from the part's pivot, its size and its place on the skin. */
	public record Box(String name, float x, float y, float z, int width, int height, int depth, int u, int v) {
		/** Width of its rectangle on the skin: the four sides one after the other. */
		public int textureWidth() {
			return 2 * (depth + width);
		}

		/** Height of its rectangle on the skin: the top and bottom row, then the sides. */
		public int textureHeight() {
			return depth + height;
		}
	}

	/** A part: its pivot, its turn in radians about x, y and z, and its boxes. */
	public record Part(String name, float pivotX, float pivotY, float pivotZ, float xRot, float yRot, float zRot, List<Box> boxes) {
	}

	/** The body and the legs stand still. */
	public static final Part BODY = new Part("body", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, List.of(
			new Box("shell", -2.5F, 7.0F, -2.5F, 5, 11, 5, 0, 0),
			new Box("crown", -1.5F, 6.0F, -1.5F, 3, 1, 3, 20, 0),
			new Box("base", -1.5F, 18.0F, -1.5F, 3, 1, 3, 32, 0)));
	/** The eye stands still too, a part of its own: a bouncy turret's tint leaves it out, as the original's. */
	public static final Part EYE = new Part("eye", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, List.of(
			new Box("eye", -1.5F, EYE_Y - 1.5F, -3.0F, 3, 3, 1, 44, 0)));
	public static final Part LEFT_LEG = leg("left_leg", 1.2F, -1.0F, -LEG_TILT, 0.0F, -LEG_TILT, 0);
	public static final Part RIGHT_LEG = leg("right_leg", -1.2F, -1.0F, -LEG_TILT, 0.0F, LEG_TILT, 4);
	public static final Part BACK_LEG = leg("back_leg", 0.0F, 1.2F, LEG_TILT, 0.0F, 0.0F, 8);
	/** The left panel and its barrels, 1 above and 2 below; its pivot is its middle at the eye's height. */
	public static final Part LEFT_PANEL = panel("left_panel", 1.0F, 12, 32);
	/** The right panel and its barrels, 3 above and 4 below. */
	public static final Part RIGHT_PANEL = panel("right_panel", -1.0F, 22, 44);

	/** Every part, in the order the model adds them. */
	public static final List<Part> PARTS = List.of(BODY, EYE, LEFT_LEG, RIGHT_LEG, BACK_LEG, LEFT_PANEL, RIGHT_PANEL);

	private static Part leg(String name, float x, float z, float xRot, float yRot, float zRot, int u) {
		return new Part(name, x, 18.0F, z, xRot, yRot, zRot, List.of(new Box(name, -0.5F, 0.0F, -0.5F, 1, 6, 1, u, 16)));
	}

	private static Part panel(String name, float side, int u, int barrelU) {
		float sign = Math.signum(side);
		return new Part(name, sign * PANEL_CLOSED, EYE_Y, 0.0F, 0.0F, 0.0F, 0.0F, List.of(
				new Box(name, -0.5F, -4.0F, -2.0F, 1, 8, 4, u, 16),
				new Box(name + "_upper_barrel", -0.5F, -BARREL_RISE - 0.5F, BARREL_MOUTH, 1, 1, 2, barrelU, 28),
				new Box(name + "_lower_barrel", -0.5F, BARREL_RISE - 0.5F, BARREL_MOUTH, 1, 1, 2, barrelU + 6, 28)));
	}

	/**
	 * How far each panel has slid out from closed, in model pixels: 0 closed, {@link #PANEL_TRAVEL}
	 * at {@link TurretCycle#OPEN}, moving evenly between two ticks.
	 */
	public static float panelOffset(int retraction, int previousRetraction, float partialTick) {
		float now = previousRetraction + (retraction - previousRetraction) * partialTick;
		return PANEL_TRAVEL * now / TurretCycle.OPEN;
	}

	/**
	 * The head's yaw from the body's, in degrees within -180 … 180, not limited: a tick may end about
	 * 50 degrees off the body, and the bullets leave along it.
	 */
	public static float headYaw(float bodyYaw, float headYaw) {
		float way = (headYaw - bodyYaw) % 360.0F;
		if (way < -180.0F) {
			way += 360.0F;
		} else if (way >= 180.0F) {
			way -= 360.0F;
		}
		return way;
	}

	/**
	 * Where the mouth of a barrel is, panels open and head straight, in blocks from the feet with x to the
	 * turret's left and z ahead, as {@link BulletRule#barrel} counts at body yaw 0.
	 *
	 * @param index 1 upper left, 2 lower left, 3 upper right, 4 lower right
	 */
	public static Point barrel(int index) {
		Part panel = index <= 2 ? LEFT_PANEL : RIGHT_PANEL;
		Box box = panel.boxes().get(index % 2 == 1 ? 1 : 2);
		float x = panel.pivotX() + Math.signum(panel.pivotX()) * PANEL_TRAVEL + box.x() + box.width() / 2.0F;
		float y = panel.pivotY() + box.y() + box.height() / 2.0F;
		float z = panel.pivotZ() + box.z();
		return new Point(blocks(x), blocks(FEET - y), blocks(-z));
	}

	/**
	 * Whether a turret shows its laser sight this tick, as the original's: a guard or a faulty one that
	 * lives, does not bounce and is not held; a faulty one's sight is off when {@code flickerRoll} is 0.
	 *
	 * @param flickerRoll uniform in 0 … {@link #LASER_FLICKER} - 1, made anew each tick
	 */
	public static boolean showsLaser(Kind kind, boolean alive, boolean bouncy, boolean held, int flickerRoll) {
		if (!alive || bouncy || held || kind == Kind.SINGING) {
			return false;
		}
		return kind != Kind.FAULTY || flickerRoll != 0;
	}

	/** Model pixels as blocks, at the drawing's {@link #SCALE}. */
	public static double blocks(float pixels) {
		return pixels * SCALE / 16.0;
	}

	/**
	 * A point of a part's box placed in the model, turned as the game turns a part: about z, then y,
	 * then x, around the pivot.
	 */
	public static double[] place(Part part, double x, double y, double z) {
		double cos = Math.cos(part.xRot());
		double sin = Math.sin(part.xRot());
		double y1 = y * cos - z * sin;
		double z1 = y * sin + z * cos;
		cos = Math.cos(part.yRot());
		sin = Math.sin(part.yRot());
		double x2 = x * cos + z1 * sin;
		double z2 = -x * sin + z1 * cos;
		cos = Math.cos(part.zRot());
		sin = Math.sin(part.zRot());
		double x3 = x2 * cos - y1 * sin;
		double y3 = x2 * sin + y1 * cos;
		return new double[] {part.pivotX() + x3, part.pivotY() + y3, part.pivotZ() + z2};
	}
}
