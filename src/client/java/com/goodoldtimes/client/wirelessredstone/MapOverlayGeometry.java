package com.goodoldtimes.client.wirelessredstone;

/**
 * The arithmetic of the layer of the wireless map, with no game class: the spin, the corners and the
 * shade of the squares of a point. The place of a point on the map comes from the server. The spec is
 * the section "Mapa sem fio" of {@code docs/modpack/wireless-redstone.md}.
 */
final class MapOverlayGeometry {
	/** The colour of a frequency that has none: red, and not the white of the other devices. */
	static final int NO_COLOUR = 0xFFFF0000;

	private static final long SPIN_CYCLE = 100000L;
	private static final float TICKS_PER_SECOND = 20.0F;
	/** Turns a second of frequency 0, and what each frequency adds. */
	private static final float SLOWEST = 0.02F;
	private static final double FASTER_BY = 5.960000038146972E-4;
	private static final float TURN = 6.2832F;

	/** The two squares of a point, in drawing order. */
	enum Square {
		OUTER(0.75F, 0.5F),
		INNER(0.6F, 1.0F);

		private final float size;
		private final float light;

		Square(float size, float light) {
			this.size = size;
			this.light = light;
		}
	}

	/** A place on the map, in pixels. */
	record Corner(float x, float z) {
	}

	private MapOverlayGeometry() {
	}

	/** The angle of the squares of a frequency, in radians, at a time of the world: 0.02 to 3 turns a second. */
	static float spin(long worldTime, int frequency) {
		if (frequency == 0) {
			return 0.0F;
		}
		int time = (int) (worldTime % SPIN_CYCLE);
		return (float) (time / TICKS_PER_SECOND * (FASTER_BY * frequency + SLOWEST)) * TURN;
	}

	/** The corners of a square around a point: at angle 0 the left, the bottom, the right and the top one. */
	static Corner[] corners(Square square, float x, float z, float angle) {
		float sin = (float) (Math.sin(angle) * square.size);
		float cos = (float) (Math.cos(angle) * square.size);
		return new Corner[] {
				new Corner(x - cos, z + sin),
				new Corner(x + sin, z + cos),
				new Corner(x + cos, z - sin),
				new Corner(x - sin, z - cos)
		};
	}

	/** The colour of a square, alpha first and opaque: that of the frequency, at half brightness in the outer one. */
	static int shade(Square square, int argb) {
		return 0xFF000000 | channel(argb >> 16, square) << 16 | channel(argb >> 8, square) << 8 | channel(argb, square);
	}

	private static int channel(int value, Square square) {
		return (int) ((value & 0xFF) * square.light);
	}
}
