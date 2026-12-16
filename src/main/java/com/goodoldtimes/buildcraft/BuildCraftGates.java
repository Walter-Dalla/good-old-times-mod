package com.goodoldtimes.buildcraft;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.gate.WireColor;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * Registration of BuildCraft Gates: the four pipe wires and the seven gates, plain items of 64 to
 * the stack, one id per colour and one per gate kind (the original kept the gates as damage values
 * of one item, from the simple gate to the diamond OR gate). A wire or a gate is used on a pipe,
 * which keeps it; a click on a pipe with a gate opens the gate menu, of the same id as the simple
 * gate. Called from {@link BuildCraft#register()}.
 */
public final class BuildCraftGates {
	public static final Item RED_PIPE_WIRE = plain("red_pipe_wire");
	public static final Item BLUE_PIPE_WIRE = plain("blue_pipe_wire");
	public static final Item GREEN_PIPE_WIRE = plain("green_pipe_wire");
	public static final Item YELLOW_PIPE_WIRE = plain("yellow_pipe_wire");

	/** Id of the simple gate's item and of the gate menu. */
	public static final String GATE_ID = "buildcraft_gate";

	/** The simple gate, {@code buildcraft_gate}: the mod word in front, as a generic noun. */
	public static final Item GATE = plain(GATE_ID);
	public static final Item IRON_AND_GATE = plain("iron_and_gate");
	public static final Item IRON_OR_GATE = plain("iron_or_gate");
	public static final Item GOLD_AND_GATE = plain("gold_and_gate");
	public static final Item GOLD_OR_GATE = plain("gold_or_gate");
	public static final Item DIAMOND_AND_GATE = plain("diamond_and_gate");
	public static final Item DIAMOND_OR_GATE = plain("diamond_or_gate");

	/** The gate screen's menu type, under {@link #GATE_ID}; the opening data is the pipe's position. */
	private static final ExtendedMenuType<GateMenu, BlockPos> GATE_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(GATE_ID),
			new ExtendedMenuType<>(GateMenu::client, BlockPos.STREAM_CODEC));

	private static final Map<WireColor, Item> WIRES = new EnumMap<>(WireColor.class);
	private static final Map<GateKind, Item> GATES = new EnumMap<>(GateKind.class);
	private static final Map<Item, WireColor> COLOR_OF = new HashMap<>();
	private static final Map<Item, GateKind> KIND_OF = new HashMap<>();

	static {
		WIRES.put(WireColor.RED, RED_PIPE_WIRE);
		WIRES.put(WireColor.BLUE, BLUE_PIPE_WIRE);
		WIRES.put(WireColor.GREEN, GREEN_PIPE_WIRE);
		WIRES.put(WireColor.YELLOW, YELLOW_PIPE_WIRE);
		GATES.put(GateKind.SINGLE, GATE);
		GATES.put(GateKind.AND_2, IRON_AND_GATE);
		GATES.put(GateKind.OR_2, IRON_OR_GATE);
		GATES.put(GateKind.AND_3, GOLD_AND_GATE);
		GATES.put(GateKind.OR_3, GOLD_OR_GATE);
		GATES.put(GateKind.AND_4, DIAMOND_AND_GATE);
		GATES.put(GateKind.OR_4, DIAMOND_OR_GATE);
		WIRES.forEach((color, item) -> COLOR_OF.put(item, color));
		GATES.forEach((kind, item) -> KIND_OF.put(item, kind));
	}

	private BuildCraftGates() {
	}

	private static Item plain(String path) {
		return CoreItems.register(path, Item::new, new Item.Properties());
	}

	/** The menu type of the gate screen. */
	public static ExtendedMenuType<GateMenu, BlockPos> gateMenu() {
		return GATE_MENU;
	}

	/** The wire item of {@code color}. */
	public static Item wire(WireColor color) {
		return WIRES.get(color);
	}

	/** The gate item of {@code kind}; null for {@link GateKind#NONE}. */
	public static @Nullable Item gate(GateKind kind) {
		return GATES.get(kind);
	}

	/** The colour of a wire item, or null when {@code item} is not a wire. */
	public static @Nullable WireColor wireColor(Item item) {
		return COLOR_OF.get(item);
	}

	/** The kind of a gate item, or null when {@code item} is not a gate. */
	public static @Nullable GateKind gateKind(Item item) {
		return KIND_OF.get(item);
	}

	/** Called once from {@link BuildCraft#register()}. */
	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_TRANSPORT, RED_PIPE_WIRE, BLUE_PIPE_WIRE, GREEN_PIPE_WIRE, YELLOW_PIPE_WIRE, GATE, IRON_AND_GATE, IRON_OR_GATE,
				GOLD_AND_GATE, GOLD_OR_GATE, DIAMOND_AND_GATE, DIAMOND_OR_GATE);
		GateNeighbourStatements.register();
	}
}
