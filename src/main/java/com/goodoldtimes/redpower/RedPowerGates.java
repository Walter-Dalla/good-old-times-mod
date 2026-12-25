package com.goodoldtimes.redpower;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.redpower.logic.GateKind;

import net.minecraft.world.item.Item;

/** The items of the 25 logic gates, in the order of {@link GateKind}, which is the one of the creative tab. */
public final class RedPowerGates {
	public static final GateItem REDPOWER_TIMER = CoreItems.register("redpower_timer", properties -> new GateItem(properties, GateKind.TIMER), new Item.Properties());
	public static final GateItem SEQUENCER = CoreItems.register("sequencer", properties -> new GateItem(properties, GateKind.SEQUENCER), new Item.Properties());
	public static final GateItem STATE_CELL = CoreItems.register("state_cell", properties -> new GateItem(properties, GateKind.STATE_CELL), new Item.Properties());
	public static final GateItem RS_LATCH = CoreItems.register("rs_latch", properties -> new GateItem(properties, GateKind.RS_LATCH), new Item.Properties());
	public static final GateItem NOR_GATE = CoreItems.register("nor_gate", properties -> new GateItem(properties, GateKind.NOR), new Item.Properties());
	public static final GateItem REDPOWER_OR_GATE = CoreItems.register("redpower_or_gate", properties -> new GateItem(properties, GateKind.OR), new Item.Properties());
	public static final GateItem NAND_GATE = CoreItems.register("nand_gate", properties -> new GateItem(properties, GateKind.NAND), new Item.Properties());
	public static final GateItem REDPOWER_AND_GATE = CoreItems.register("redpower_and_gate", properties -> new GateItem(properties, GateKind.AND), new Item.Properties());
	public static final GateItem XNOR_GATE = CoreItems.register("xnor_gate", properties -> new GateItem(properties, GateKind.XNOR), new Item.Properties());
	public static final GateItem XOR_GATE = CoreItems.register("xor_gate", properties -> new GateItem(properties, GateKind.XOR), new Item.Properties());
	public static final GateItem PULSE_FORMER = CoreItems.register("pulse_former", properties -> new GateItem(properties, GateKind.PULSE_FORMER), new Item.Properties());
	public static final GateItem TOGGLE_LATCH = CoreItems.register("toggle_latch", properties -> new GateItem(properties, GateKind.TOGGLE_LATCH), new Item.Properties());
	public static final GateItem NOT_GATE = CoreItems.register("not_gate", properties -> new GateItem(properties, GateKind.NOT), new Item.Properties());
	public static final GateItem BUFFER_GATE = CoreItems.register("buffer_gate", properties -> new GateItem(properties, GateKind.BUFFER), new Item.Properties());
	public static final GateItem MULTIPLEXER = CoreItems.register("multiplexer", properties -> new GateItem(properties, GateKind.MULTIPLEXER), new Item.Properties());
	public static final GateItem REDPOWER_REPEATER = CoreItems.register("redpower_repeater", properties -> new GateItem(properties, GateKind.REPEATER), new Item.Properties());
	public static final GateItem SYNCHRONIZER = CoreItems.register("synchronizer", properties -> new GateItem(properties, GateKind.SYNCHRONIZER), new Item.Properties());
	public static final GateItem RANDOMIZER = CoreItems.register("randomizer", properties -> new GateItem(properties, GateKind.RANDOMIZER), new Item.Properties());
	public static final GateItem TRANSPARENT_LATCH = CoreItems.register("transparent_latch", properties -> new GateItem(properties, GateKind.TRANSPARENT_LATCH), new Item.Properties());
	public static final GateItem LIGHT_SENSOR = CoreItems.register("light_sensor", properties -> new GateItem(properties, GateKind.LIGHT_SENSOR), new Item.Properties());
	public static final GateItem NULL_CELL = CoreItems.register("null_cell", properties -> new GateItem(properties, GateKind.NULL_CELL), new Item.Properties());
	public static final GateItem INVERT_CELL = CoreItems.register("invert_cell", properties -> new GateItem(properties, GateKind.INVERT_CELL), new Item.Properties());
	public static final GateItem NON_INVERT_CELL = CoreItems.register("non_invert_cell", properties -> new GateItem(properties, GateKind.NON_INVERT_CELL), new Item.Properties());
	public static final GateItem REDPOWER_COUNTER = CoreItems.register("redpower_counter", properties -> new GateItem(properties, GateKind.COUNTER), new Item.Properties());
	public static final GateItem BUS_TRANSCEIVER = CoreItems.register("bus_transceiver", properties -> new GateItem(properties, GateKind.BUS_TRANSCEIVER), new Item.Properties());

	private RedPowerGates() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_LOGIC, REDPOWER_TIMER, SEQUENCER, STATE_CELL, RS_LATCH, NOR_GATE,
				REDPOWER_OR_GATE, NAND_GATE, REDPOWER_AND_GATE, XNOR_GATE, XOR_GATE, PULSE_FORMER, TOGGLE_LATCH,
				NOT_GATE, BUFFER_GATE, MULTIPLEXER, REDPOWER_REPEATER, SYNCHRONIZER, RANDOMIZER, TRANSPARENT_LATCH,
				LIGHT_SENSOR, NULL_CELL, INVERT_CELL, NON_INVERT_CELL, REDPOWER_COUNTER, BUS_TRANSCEIVER);
	}
}
