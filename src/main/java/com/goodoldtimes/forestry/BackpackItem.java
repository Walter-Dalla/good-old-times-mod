package com.goodoldtimes.forestry;

import java.util.List;
import java.util.Locale;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.storage.BackpackRule.Mode;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * A backpack of Forestry, or the apiarist's bag: stores the items of its {@link Kind} in its own stack
 * ({@link BackpackContents}). What it does on its own is its {@link Mode}
 * ({@code docs/modpack/forestry-mochilas.md}).
 */
public final class BackpackItem extends Item {
	public static final int TIER_1_SLOTS = 15;
	/** Slots of a woven backpack. */
	public static final int TIER_2_SLOTS = 45;
	public static final int APIARIST_SLOTS = 125;

	/** What a backpack is for, in the order they collect and resupply. */
	public enum Kind {
		MINER(3545213),
		DIGGER(3554501),
		FORESTER(3437607),
		HUNTER(4268565),
		ADVENTURER(8370370),
		BUILDER(14498362),
		/** The apiarist's bag: for bees, and it never resupplies the player. */
		APIARIST(12882493);

		/** The kinds of the original's backpacks proper, every one but the bag. */
		static final List<Kind> BACKPACKS = List.of(MINER, DIGGER, FORESTER, HUNTER, ADVENTURER, BUILDER);

		private final int colour;
		private final TagKey<Item> accepted;

		Kind(int colour) {
			this.colour = colour;
			accepted = TagKey.create(Registries.ITEM, GoodOldTimes.id("backpack/" + name().toLowerCase(Locale.ROOT)));
		}

		/** The tint of the cloth, RGB. */
		public int colour() {
			return colour;
		}

		/** The items the backpack stores, {@code good-old-times:backpack/<kind>}. */
		public TagKey<Item> accepted() {
			return accepted;
		}

		public boolean accepts(ItemStack stack) {
			return stack.is(accepted);
		}
	}

	private final Kind kind;
	private final int slots;

	/** One to a stack; the tooltip has its own count of the contents, in place of the game's list. */
	public BackpackItem(Properties properties, Kind kind, int slots) {
		super(properties.stacksTo(1)
				.component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.CONTAINER, true)));
		this.kind = kind;
		this.slots = slots;
	}

	public Kind kind() {
		return kind;
	}

	/** How many stacks it holds. */
	public int slots() {
		return slots;
	}

	/** The stack's mode; {@link Mode#NORMAL} when it has none. */
	public static Mode mode(ItemStack stack) {
		return stack.getOrDefault(ForestryBackpacks.MODE, Mode.NORMAL);
	}
}
