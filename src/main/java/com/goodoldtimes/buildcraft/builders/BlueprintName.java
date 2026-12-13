package com.goodoldtimes.buildcraft.builders;

/**
 * The name typed on the architect table's screen, as the server keeps it. The original drew the
 * name in a field 88 pixels wide and refused a letter that would pass it; no name of 88 pixels has
 * more than 88 characters, so the server cuts there. Control characters never reach a name.
 */
public final class BlueprintName {
	/** The most characters (code points) a name keeps. */
	public static final int MAX_LENGTH = 88;

	private BlueprintName() {
	}

	/**
	 * The name as kept: control characters removed, whitespace trimmed at both ends, cut at
	 * {@value #MAX_LENGTH} characters and trimmed again (a cut may end on a space). An empty result
	 * stays empty: the store gives the entry its default name.
	 */
	public static String clean(String typed) {
		if (typed == null) {
			return "";
		}
		StringBuilder kept = new StringBuilder(typed.length());
		typed.codePoints().filter(c -> !Character.isISOControl(c)).forEach(kept::appendCodePoint);
		String trimmed = kept.toString().strip();
		if (trimmed.codePointCount(0, trimmed.length()) > MAX_LENGTH) {
			trimmed = trimmed.substring(0, trimmed.offsetByCodePoints(0, MAX_LENGTH)).strip();
		}
		return trimmed;
	}
}
