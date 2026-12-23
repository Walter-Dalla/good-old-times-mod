package com.goodoldtimes.forestry;

import java.util.Locale;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;

/**
 * Why a Forestry machine does nothing, as its screen tells it: an icon of the error sheet and a
 * text. The names are those of the rules' statuses and travel to the screen by their order.
 */
public enum ForestryError {
	/** Nothing wrong: no icon and no text. */
	OK(-1),
	INVALID_BIOME(2),
	NO_SKY(16),
	NOT_RAINING(4),
	NOT_GLOOMY(9),
	NO_RECIPE(0),
	IS_RAINING(3),
	NOT_DAY(11),
	NOT_LUCID(10),
	NO_FLOWER(13),
	NO_QUEEN(14),
	NO_DRONE(15),
	NO_SPACE(17);

	private final int icon;

	ForestryError(int icon) {
		this.icon = icon;
	}

	/** The error of a rule's status, which has the same name. */
	public static ForestryError of(Enum<?> status) {
		return valueOf(status.name());
	}

	/** The index of the icon in the error sheet, -1 for {@link #OK}. */
	public int icon() {
		return icon;
	}

	/** The lang key of the text, or null for {@link #OK}. */
	public @Nullable String langKey() {
		return this == OK ? null : "error." + GoodOldTimes.MOD_ID + ".forestry." + name().toLowerCase(Locale.ROOT);
	}
}
