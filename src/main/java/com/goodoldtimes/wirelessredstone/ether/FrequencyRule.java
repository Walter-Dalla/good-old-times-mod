package com.goodoldtimes.wirelessredstone.ether;

import java.util.Arrays;
import java.util.List;
import java.util.OptionalInt;

/**
 * The numbers of the frequency screens, with no game class: the steps, the colours and what pays
 * them, the pages of the sniffer. The spec is the section "Frequência" of
 * {@code docs/modpack/wireless-redstone.md}.
 */
public final class FrequencyRule {
	/** What the step buttons add or take away. */
	public static final List<Integer> STEPS = List.of(1, 10, 100, 1000);
	/** Pages of the sniffer. */
	public static final int PAGES = 5;
	/** Frequencies of a page. */
	public static final int PAGE_SIZE = 1000;
	/** The lumar that takes the colour away, named as {@link Colour#lumar}. */
	public static final String REMOVER = "white";

	/** The colours, in the order of their numbers: {@link Ether#colour} is the ordinal. */
	public enum Colour {
		RED("red", 0xFFB3312C),
		GREEN("green", 0xFF336600),
		BROWN("brown", 0xFF51301A),
		BLUE("blue", 0xFF253192),
		PURPLE("purple", 0xFF7B2FBE),
		CYAN("cyan", 0xFF287697),
		LIGHT_GRAY("light_gray", 0xFF848484),
		GRAY("gray", 0xFF434343),
		PINK("pink", 0xFFD88198),
		LIME("lime", 0xFF41CD34),
		YELLOW("yellow", 0xFFDECF2A),
		LIGHT_BLUE("light_blue", 0xFF6689D3),
		MAGENTA("magenta", 0xFFC354CD),
		ORANGE("orange", 0xFFEB8844);

		private final String lumar;
		private final int argb;

		Colour(String lumar, int argb) {
			this.lumar = lumar;
			this.argb = argb;
		}

		/** The game's name of the dye colour of the lumar that pays it, such as {@code light_gray}. */
		public String lumar() {
			return lumar;
		}

		/** The colour as drawn, alpha first. */
		public int argb() {
			return argb;
		}
	}

	private FrequencyRule() {
	}

	/** Whether a device may be set to the number: 0, none, to 5000. */
	public static boolean isSettable(int frequency) {
		return frequency >= Ether.NO_FREQUENCY && frequency <= Ether.MAX_FREQUENCY;
	}

	/**
	 * The frequency after a step button. Over the top it goes to 0 and under the bottom to 5000,
	 * whatever the size of the step: what is left of the step is lost.
	 */
	public static int step(int frequency, int change) {
		int stepped = frequency + change;
		if (stepped > Ether.MAX_FREQUENCY) {
			return Ether.NO_FREQUENCY;
		}
		return stepped < Ether.NO_FREQUENCY ? Ether.MAX_FREQUENCY : stepped;
	}

	/**
	 * The colour number a lumar gives a frequency: 0 to 13, {@link Ether#NO_COLOUR} for the
	 * {@link #REMOVER}, or empty for one that pays nothing, the black.
	 *
	 * @param dye the game's name of the lumar's dye colour
	 */
	public static OptionalInt paidWith(String dye) {
		if (dye.equals(REMOVER)) {
			return OptionalInt.of(Ether.NO_COLOUR);
		}
		return Arrays.stream(Colour.values()).filter(colour -> colour.lumar.equals(dye)).mapToInt(Colour::ordinal).findFirst();
	}

	/** The first frequency of a page of the sniffer, counted from 0. */
	public static int firstOfPage(int page) {
		return page * PAGE_SIZE + 1;
	}

	/** The page of the sniffer a frequency is on, counted from 0. */
	public static int pageOf(int frequency) {
		return (frequency - 1) / PAGE_SIZE;
	}
}
