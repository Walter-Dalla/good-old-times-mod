package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.reactor.ReactorPart;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Registration of the IndustrialCraft 2 nuclear reactor; called from {@link Ic2#register()}. The
 * parts of the reactor grid are items here, except the coolant cell ({@link Ic2Materials#COOLANT_CELL});
 * {@link #partOf} tells which {@link ReactorPart} a stack is.
 */
public final class Ic2Reactor {
	/** Gives energy and heat while it pulses; wears by one use per pulse. */
	public static final Item URANIUM_CELL = wearing("uranium_cell", ReactorPart.URANIUM_CELL);
	/** Holds heat and passes it on; each one raises the hull's maximum heat. */
	public static final Item REACTOR_PLATING = wearing("reactor_plating", ReactorPart.REACTOR_PLATING);
	/** Evens heat with its coolant and plating neighbours and with the hull. */
	public static final Item HEAT_DISPERSER = wearing("heat_disperser", ReactorPart.HEAT_DISPERSER);
	/** Re-enriched beside a pulsing uranium cell. */
	public static final Item DEPLETED_ISOTOPE_CELL = wearing("depleted_isotope_cell", ReactorPart.DEPLETED_ISOTOPE_CELL);
	/** Only heats the hull; never wears. */
	public static final Item RE_ENRICHED_URANIUM_CELL = plain("re_enriched_uranium_cell");
	/** What a uranium cell may turn into on its last use; only heats the hull, never wears. */
	public static final Item NEAR_DEPLETED_URANIUM_CELL = plain("near_depleted_uranium_cell");

	private Ic2Reactor() {
	}

	static void register() {
		CoreCreativeTab.add(URANIUM_CELL, NEAR_DEPLETED_URANIUM_CELL, DEPLETED_ISOTOPE_CELL, RE_ENRICHED_URANIUM_CELL, REACTOR_PLATING,
				HEAT_DISPERSER);
	}

	/**
	 * A part that wears: one per stack, with the part's maximum damage (the wear of the reactor
	 * grid is the item's damage).
	 */
	private static Item wearing(String id, ReactorPart part) {
		return CoreItems.register(id, Item::new, new Item.Properties().durability(part.maxDamage()));
	}

	private static Item plain(String id) {
		return CoreItems.register(id, Item::new, new Item.Properties());
	}

	/**
	 * The reactor part a stack is: the six items above, the coolant cell, ice and the water, lava
	 * and empty buckets; {@code null} for an empty stack or anything else, which the reactor does
	 * not take.
	 */
	public static @Nullable ReactorPart partOf(ItemStack stack) {
		if (stack.isEmpty()) {
			return null;
		}
		Item item = stack.getItem();
		for (ReactorPart part : ReactorPart.values()) {
			if (itemOf(part) == item) {
				return part;
			}
		}
		return null;
	}

	/** The item of a reactor part. */
	public static Item itemOf(ReactorPart part) {
		return switch (part) {
			case URANIUM_CELL -> URANIUM_CELL;
			case COOLANT_CELL -> Ic2Materials.COOLANT_CELL;
			case REACTOR_PLATING -> REACTOR_PLATING;
			case HEAT_DISPERSER -> HEAT_DISPERSER;
			case DEPLETED_ISOTOPE_CELL -> DEPLETED_ISOTOPE_CELL;
			case RE_ENRICHED_URANIUM_CELL -> RE_ENRICHED_URANIUM_CELL;
			case NEAR_DEPLETED_URANIUM_CELL -> NEAR_DEPLETED_URANIUM_CELL;
			case ICE -> Items.ICE;
			case WATER_BUCKET -> Items.WATER_BUCKET;
			case LAVA_BUCKET -> Items.LAVA_BUCKET;
			case EMPTY_BUCKET -> Items.BUCKET;
		};
	}
}
