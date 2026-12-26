package com.goodoldtimes.redpower;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The items of RedPower 2's wires and cables; the creative tab lists them in this order, and the jacketed ones only in its search. */
public final class RedPowerWires {
	private static final int NO_COLOUR = -1;

	public static final WireItem RED_ALLOY_WIRE = wire("red_alloy_wire", WireKind.RED_ALLOY, NO_COLOUR);
	/** One for each colour, by its number: white first. */
	public static final List<WireItem> DYE_INSULATED_WIRE = ofEachColour("_insulated_wire", WireKind.INSULATED);
	public static final WireItem BUNDLED_CABLE = wire("bundled_cable", WireKind.CABLE, NO_COLOUR);
	/** One for each colour, by its number: white first. */
	public static final List<WireItem> DYE_BUNDLED_CABLE = ofEachColour("_bundled_cable", WireKind.CABLE);
	public static final WireItem BLUE_ALLOY_WIRE = wire("blue_alloy_wire", WireKind.BLUE_ALLOY, NO_COLOUR);

	/** The cable of the computer. */
	public static final WireItem RIBBON_CABLE = wire("ribbon_cable", WireKind.RIBBON, NO_COLOUR);

	public static final JacketItem JACKETED_WIRE = jacketed("jacketed_wire", WireKind.RED_ALLOY);
	public static final JacketItem JACKETED_CABLE = jacketed("jacketed_cable", WireKind.CABLE);
	public static final JacketItem JACKETED_BLUE_ALLOY_WIRE = jacketed("jacketed_blue_alloy_wire", WireKind.BLUE_ALLOY);

	private RedPowerWires() {
	}

	private static WireItem wire(String id, WireKind kind, int colour) {
		return CoreItems.register(id, properties -> new WireItem(properties, kind, colour), new Item.Properties());
	}

	private static JacketItem jacketed(String id, WireKind kind) {
		return CoreItems.register(id, properties -> new JacketItem(properties, kind), new Item.Properties());
	}

	/** The three jacketed wires, each in every material. Not before the game has its registries. */
	private static List<ItemStack> jackets() {
		return Stream.of(JACKETED_WIRE, JACKETED_CABLE, JACKETED_BLUE_ALLOY_WIRE)
				.flatMap(item -> JacketItem.materials().stream().map(material -> item.stack(material.id(), 1))).toList();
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
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_WIRING, RIBBON_CABLE);
		CoreCreativeTab.addSearchOnly(CoreCreativeTab.Tab.REDPOWER_WIRING, RedPowerWires::jackets);
	}
}
