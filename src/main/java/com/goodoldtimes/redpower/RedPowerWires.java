package com.goodoldtimes.redpower;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;

/** The items of RedPower 2's wires and cables; the creative tab lists them in this order. */
public final class RedPowerWires {
	private static final int NO_COLOUR = -1;

	public static final WireItem RED_ALLOY_WIRE = wire("red_alloy_wire", WireKind.RED_ALLOY, NO_COLOUR);
	/** One for each colour, by its number: white first. */
	public static final List<WireItem> DYE_INSULATED_WIRE = ofEachColour("_insulated_wire", WireKind.INSULATED);
	public static final WireItem BUNDLED_CABLE = wire("bundled_cable", WireKind.CABLE, NO_COLOUR);
	/** One for each colour, by its number: white first. */
	public static final List<WireItem> DYE_BUNDLED_CABLE = ofEachColour("_bundled_cable", WireKind.CABLE);
	public static final WireItem BLUE_ALLOY_WIRE = wire("blue_alloy_wire", WireKind.BLUE_ALLOY, NO_COLOUR);

	private RedPowerWires() {
	}

	private static WireItem wire(String id, WireKind kind, int colour) {
		return CoreItems.register(id, properties -> new WireItem(properties, kind, colour), new Item.Properties());
	}

	private static List<WireItem> ofEachColour(String suffix, WireKind kind) {
		return Arrays.stream(DyeColor.values()).sorted(Comparator.comparingInt(DyeColor::getId))
				.map(colour -> wire(colour.getName() + suffix, kind, colour.getId())).toList();
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WIRING, RED_ALLOY_WIRE);
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WIRING, DYE_INSULATED_WIRE.toArray(WireItem[]::new));
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WIRING, BUNDLED_CABLE);
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WIRING, DYE_BUNDLED_CABLE.toArray(WireItem[]::new));
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WIRING, BLUE_ALLOY_WIRE);
	}
}
