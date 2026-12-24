package com.goodoldtimes.wirelessredstone.ether;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.TreeSet;
import java.util.random.RandomGenerator;

/**
 * The needle of the triangulator, with no game class: where it wants to point, how it swings and
 * which pixels of the 16 by 16 icon it paints. The spec is the section "Triangulador" of
 * {@code docs/modpack/wireless-redstone.md}.
 *
 * <p>Angles are in radians. At angle pi the needle points to the top of the icon: straight ahead.
 */
public final class NeedleRule {
	/** Share of the way to the target the needle gains as speed each tick. */
	public static final double PULL = 0.1;
	/** Share of the speed that is left after each tick. */
	public static final double FRICTION = 0.8;
	/** Side of the icon, in pixels. */
	public static final int SIZE = 16;

	/** A pixel of {@link #pixels} the needle does not paint. */
	public static final byte EMPTY = 0;
	/** A pixel of the needle's back and sides. */
	public static final byte SIDE = 1;
	/** A pixel of the pointing half. */
	public static final byte TIP = 2;

	/** Every distinct drawing of the needle, by angle from 0 up. */
	private static final List<byte[]> DRAWINGS = new ArrayList<>();
	private static final Map<ByteBuffer, Integer> NUMBERS = new LinkedHashMap<>();

	static {
		for (double angle : samples()) {
			byte[] pixels = draw((float) angle);
			if (NUMBERS.putIfAbsent(ByteBuffer.wrap(pixels), DRAWINGS.size()) == null) {
				DRAWINGS.add(pixels);
			}
		}
	}

	/** How many distinct drawings the needle has. */
	public static final int FRAMES = DRAWINGS.size();

	/** The needle: where it points and how much it turned in the last tick. */
	public record Needle(float angle, float speed) {
		public static final Needle STILL = new Needle(0.0F, 0.0F);

		/** One tick towards the target. */
		public Needle turnedTo(double target) {
			double way = target - angle;
			while (way < -Math.PI) {
				way += Math.PI * 2.0;
			}
			while (way >= Math.PI) {
				way -= Math.PI * 2.0;
			}
			float turn = (float) ((float) (speed + Math.clamp(way, -1.0, 1.0) * PULL) * FRICTION);
			return new Needle(angle + turn, turn);
		}

		/** One tick with the frequency off: the needle slows down where it is. It is not drawn then. */
		public Needle slowed() {
			return turnedTo(angle);
		}
	}

	/** Where something that transmits stands; for a block, the middle of its cell. */
	public record Emitter(double x, double z) {
	}

	private NeedleRule() {
	}

	/**
	 * The direction, in the world, the emitters pull the needle to: the sum of the way to each one
	 * over its distance squared. The height does not count.
	 *
	 * @param emitters those that are on, on the needle's frequency and in the player's dimension
	 * @return empty when there is none or they cancel out; the needle then spins, {@link #anyAngle}, as
	 *         it does when the player itself carries one of the emitters
	 */
	public static OptionalDouble direction(double playerX, double playerZ, Collection<Emitter> emitters) {
		double x = 0.0;
		double z = 0.0;
		for (Emitter emitter : emitters) {
			double wayX = emitter.x - playerX;
			double wayZ = emitter.z - playerZ;
			double pull = 1.0 / (wayX * wayX + wayZ * wayZ);
			// Exactly at the player's place it has no direction; the original's needle broke there for good.
			if (Double.isFinite(pull)) {
				x += wayX * pull;
				z += wayZ * pull;
			}
		}
		return x == 0.0 && z == 0.0 ? OptionalDouble.empty() : OptionalDouble.of(Math.atan2(-x, z));
	}

	/** The angle of the needle for a direction of the world and the player's yaw, in degrees. */
	public static double target(double direction, float yaw) {
		return (yaw + 180.0F) * Math.PI / 180.0 - direction;
	}

	/** The target of a needle with no direction: another one each tick. */
	public static double anyAngle(RandomGenerator random) {
		return random.nextDouble() * (Math.PI * 2.0);
	}

	/** The number of the drawing for an angle, from 0 to {@link #FRAMES}, excluded. */
	public static int frame(float angle) {
		// Every angle has its drawing in the table; only a NaN has none.
		return NUMBERS.getOrDefault(ByteBuffer.wrap(draw(angle)), 0);
	}

	/** The pixels of a drawing, row by row from the top: {@link #EMPTY}, {@link #SIDE} or {@link #TIP}. */
	public static byte[] pixels(int frame) {
		return DRAWINGS.get(frame).clone();
	}

	/** The colour of the pointing half, alpha first: red, or blue on the frequencies whose colour is near red. */
	public static int tipColour(int colour) {
		return switch (colour) {
			case 0, 8, 12, 13 -> 0xFF0000FF;
			default -> 0xFFFF0000;
		};
	}

	/** The colour of the back and the sides, alpha first: a grey that shows on the frequency's colour. */
	public static int sideColour(int colour) {
		return switch (colour) {
			case 6, 8, 9, 10, 11 -> 0xFF404040;
			default -> 0xFF808080;
		};
	}

	private static byte[] draw(float angle) {
		float down = (float) Math.cos(angle);
		float right = (float) Math.sin(angle);
		byte[] pixels = new byte[SIZE * SIZE];
		// The sides: a short line across, flattened to half as every height of the drawing.
		for (int i = -4; i <= 4; i++) {
			paint(pixels, 8.5 + (double) right * i * 0.3, 7.5 - (double) down * i * 0.3 * 0.5, SIDE);
		}
		// The needle over it, from the back to the tip.
		for (int i = -8; i <= 16; i++) {
			paint(pixels, 8.5 + (double) right * i * 0.3, 7.5 + (double) down * i * 0.3 * 0.5, i < 0 ? SIDE : TIP);
		}
		return pixels;
	}

	private static void paint(byte[] pixels, double column, double row, byte value) {
		pixels[(int) row * SIZE + (int) column] = value;
	}

	/**
	 * Angles that show every drawing: each one where some point of the needle goes over the edge of a
	 * pixel, and the middle of each stretch between two of them.
	 */
	private static List<Double> samples() {
		TreeSet<Double> edges = new TreeSet<>(List.of(0.0, Math.PI / 2.0, Math.PI, Math.PI * 1.5, Math.PI * 2.0));
		for (int i = 1; i <= 16; i++) {
			for (double edge = 0.5; edge <= i * 0.3; edge++) {
				addMirrored(edges, Math.asin(edge / (i * 0.3)));
				if (edge <= i * 0.3 * 0.5) {
					addMirrored(edges, Math.acos(edge / (i * 0.3 * 0.5)));
				}
			}
		}
		List<Double> samples = new ArrayList<>();
		for (double edge : edges) {
			if (!samples.isEmpty()) {
				samples.add((samples.getLast() + edge) / 2.0);
			}
			samples.add(edge);
		}
		return samples;
	}

	private static void addMirrored(TreeSet<Double> edges, double angle) {
		edges.addAll(List.of(angle, Math.PI - angle, Math.PI + angle, Math.PI * 2.0 - angle));
	}
}
