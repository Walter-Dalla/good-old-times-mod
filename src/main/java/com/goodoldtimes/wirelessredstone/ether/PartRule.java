package com.goodoldtimes.wirelessredstone.ether;

import java.util.function.IntUnaryOperator;

/**
 * How the pearl of a wireless part looks, with no game class: where it is, how it turns, bobs and
 * glows, and how it blinks around a jam; and the point a bolt leaves from or ends at.
 *
 * <p>A type is {@link #TRANSMITTER}, {@link #RECEIVER} or {@link #JAMMER}. The original numbers them
 * otherwise. A place is {x, y, z} in blocks for a part that lies on the floor of its block, unturned:
 * its caller turns it by the face and the rotation of the part.
 *
 * <p>In the citations, {@code Tx}, {@code Rx}, {@code Jam} and {@code Part} are {@code TileRPTransmitter},
 * {@code TileRPReceiver}, {@code TileRPJammer} and {@code TileRPWireless} of WR-CBE RedPower 1.2.2, and
 * {@code Ether} is {@code RedstoneEther} of WR-CBE Core 1.2.2.
 */
public final class PartRule {
	public static final int TRANSMITTER = 0;
	public static final int RECEIVER = 1;
	public static final int JAMMER = 2;

	/** Ticks between two steps of a blink (Part:82, :88, :97). */
	public static final int BLINK_TICKS = 3;

	/** The time of a turn or of a bob starts over after this many ticks (Ether:1049, :1055). */
	private static final int TIME_WRAP = 100_000;
	private static final float TICKS_PER_SECOND = 20.0F;
	/** Turns a second on a frequency near 0, and what each frequency adds (Ether:1050). */
	private static final float BASE_SPEED = 0.02F;
	private static final double SPEED_PER_FREQUENCY = 5.960000038146972E-4;
	/** One turn in radians, as the original rounds it (Ether:1051). */
	private static final float TURN = 6.2832F;
	/** The radians a tick adds to a bob: 7 degrees (Ether:1056, with the speed of Tx:80, Rx:74, Jam:67). */
	private static final double BOB_RADIANS = 0.017453;
	private static final int BOB_SPEED = 7;

	private PartRule() {
	}

	/**
	 * The angle, in radians, a pearl has turned after some time: none on frequency 0, and faster the
	 * higher the frequency (Ether:1044-1052).
	 */
	public static float rotation(long time, int frequency, float partial) {
		if (frequency == Ether.NO_FREQUENCY) {
			return 0.0F;
		}
		float ticks = (int) (time % TIME_WRAP) + partial;
		return (float) (ticks / TICKS_PER_SECOND * (SPEED_PER_FREQUENCY * frequency + BASE_SPEED)) * TURN;
	}

	/**
	 * The offset of the pearl of a transmitter, which turns while it is on (Tx:42-50); told what it already
	 * does, it stays as it was. Stopped and started again, it goes on from the angle it rested at.
	 *
	 * <p>A quirk of the original, kept: a pearl stopped in the tick it started, or a whole number of
	 * 100000 ticks later, gets 0, which says "turning", and goes on turning.
	 *
	 * @param offset 0 or above: turning since that time; below 0: stopped, the ticks it had turned
	 * @param time   the time of the world
	 */
	public static int spinOffset(int offset, long time, boolean turning) {
		if (turning && offset < 0) {
			return (int) ((time + offset) % TIME_WRAP);
		}
		return turning ? offset : stopped(offset, time);
	}

	/**
	 * The offset of the pearl of a receiver, which turns, lit or not, unless it is jammed (Rx:50-58).
	 * Otherwise as {@link #spinOffset}, the quirk included, and with one more, kept as well: the time that
	 * starts over is not made up for, so a receiver freed when that time is below the ticks it had turned
	 * stays still, at another angle, until a later jam ends.
	 */
	public static int receiverSpinOffset(int offset, long time, boolean turning) {
		if (turning && offset < 0) {
			return offset + (int) (time % TIME_WRAP);
		}
		return turning ? offset : stopped(offset, time);
	}

	private static int stopped(int offset, long time) {
		return offset < 0 ? offset : -(int) ((time - offset) % TIME_WRAP);
	}

	/** The angle, in radians, of the pearl of a transmitter or a receiver now (Tx:95-99, Rx:92-96). */
	public static float pearlAngle(int offset, long time, int frequency, float partial) {
		return offset < 0 ? rotation(-offset, frequency, 0.0F) : rotation(time - offset, frequency, partial);
	}

	/**
	 * The made-up frequency whose speed the pearl of a working jammer turns at: drawn the first time and
	 * then, one time in 100, whenever it is asked, once for each frame (Jam:82-84). Switched off, the
	 * pearl stands at angle 0 (Jam:86).
	 *
	 * @param frequency the one it had, 0 for none yet
	 */
	public static int jammerFrequency(int frequency, IntUnaryOperator random) {
		return random.applyAsInt(100) == 0 || frequency == Ether.NO_FREQUENCY ? random.applyAsInt(Ether.MAX_FREQUENCY) + 1 : frequency;
	}

	/** The bits of a blink, 0 to 255, drawn when a jam starts, and when it ends if the part was jammed (Part:79-92). */
	public static int blinkStart(IntUnaryOperator random) {
		return random.applyAsInt(256);
	}

	/** The bits {@link #BLINK_TICKS} later; at 0 the blink is over (Part:94-101). */
	public static int blinkStep(int bits) {
		return bits >> 1;
	}

	/**
	 * How far a pearl is from its place, along its own axis: a sine of the time, whose phase comes from
	 * the position (Ether:1054-1057; Tx:80, Rx:74, Jam:67). On a receiver that axis leans by {@link #pearlTilt}.
	 *
	 * @param amplitude {@link #bobAmplitude}
	 */
	public static double bob(long time, int x, int y, int z, float partial, double amplitude) {
		float ticks = (int) ((time + x * 3 + y * 5 + z * 9) % TIME_WRAP) + partial;
		return Math.sin(ticks * BOB_RADIANS * BOB_SPEED) * amplitude;
	}

	/** The farthest a pearl bobs, in blocks (Tx:80, Rx:74, Jam:67). */
	public static double bobAmplitude(int type) {
		return type == TRANSMITTER ? 0.04 : 0.02;
	}

	/**
	 * The light of the pearl of a transmitter or a receiver (Tx:102-111, Rx:99-108). The lowest bit of a
	 * blink dims it; with that bit clear, it is bright while the blink lasts, or when the part is on.
	 *
	 * @param brightness of the block, 0 to 1
	 * @param bits       of the blink, 0 for none
	 */
	public static float pearlLight(float brightness, int bits, boolean jammed, boolean on, int frequency) {
		boolean dimmed = (bits & 1) == 1;
		boolean lit = bits != 0 || !jammed && on && frequency != Ether.NO_FREQUENCY;
		return (brightness + 1.0F) * (!dimmed && lit ? 0.5F : 0.25F);
	}

	/** The light of the pearl of a jammer (Jam:90-99). */
	public static float jammerLight(float brightness, boolean working) {
		return working ? (brightness + 1.0F) * 0.5F : brightness * 0.75F;
	}

	/** The place of the pearl before it bobs, from the middle of the floor of the block (Tx:78-82, Rx:77, Jam:66-68). */
	public static double[] pearlOffset(int type) {
		return type == RECEIVER ? new double[] {0.08, 0.755, 0.0} : new double[] {0.3125, 0.74, 0.0};
	}

	/** How far, in radians around z, a pearl and the axis it bobs along lean: a receiver's sits on the tilted dish (Rx:76, :83). */
	public static float pearlTilt(int type) {
		return type == RECEIVER ? 0.7854F : 0.0F;
	}

	/** The size of the pearl (Tx:91, Rx:88, Jam:77). */
	public static float pearlScale(int type) {
		return type == RECEIVER ? 0.04F : 0.06F;
	}

	/** The point a bolt leaves a jammer from, or ends at in another part, from the middle of the block (Tx:72, Rx:66, Jam:106). */
	public static double[] focusOffset(int type) {
		return type == RECEIVER ? new double[] {0.0755, 0.255, 0.0} : new double[] {0.3125, 0.24, 0.0};
	}
}
