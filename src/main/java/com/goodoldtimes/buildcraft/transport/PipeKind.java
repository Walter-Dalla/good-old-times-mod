package com.goodoldtimes.buildcraft.transport;

import java.util.Arrays;
import java.util.List;

import com.goodoldtimes.buildcraft.energy.MjBuffer;

/**
 * The kinds of pipe, free of any game class: what each carries, what it is made of, its MJ store
 * (for the five that have one) and its liquid or power numbers. The first 17 are BuildCraft's own
 * pipes, in creative-tab order ({@link #buildcraft()}); the last is the kind every pipe of Logistics
 * Pipes reports, with no block or item under its id.
 */
public enum PipeKind {
	WOODEN_TRANSPORT_PIPE("wooden_transport_pipe", PipeTransport.ITEMS, PipeMaterial.WOOD, new Store(1, 64, 1, 64, 64, 1)),
	COBBLESTONE_TRANSPORT_PIPE("cobblestone_transport_pipe", PipeTransport.ITEMS, PipeMaterial.COBBLESTONE, null),
	STONE_TRANSPORT_PIPE("stone_transport_pipe", PipeTransport.ITEMS, PipeMaterial.STONE, null),
	IRON_TRANSPORT_PIPE("iron_transport_pipe", PipeTransport.ITEMS, PipeMaterial.IRON, null),
	GOLDEN_TRANSPORT_PIPE("golden_transport_pipe", PipeTransport.ITEMS, PipeMaterial.GOLD, null),
	DIAMOND_TRANSPORT_PIPE("diamond_transport_pipe", PipeTransport.ITEMS, PipeMaterial.DIAMOND, null),
	OBSIDIAN_TRANSPORT_PIPE("obsidian_transport_pipe", PipeTransport.ITEMS, PipeMaterial.OBSIDIAN, new Store(1, 64, 1, 256, 1, 1)),
	STRIPES_TRANSPORT_PIPE("stripes_transport_pipe", PipeTransport.ITEMS, PipeMaterial.STRIPES, new Store(1, 1, 1, 1, 1, 1)),
	WOODEN_WATERPROOF_PIPE("wooden_waterproof_pipe", PipeTransport.FLUIDS, PipeMaterial.WOOD, new Store(1, 1, 1, 1, 1, 1)),
	COBBLESTONE_WATERPROOF_PIPE("cobblestone_waterproof_pipe", PipeTransport.FLUIDS, PipeMaterial.COBBLESTONE, null),
	STONE_WATERPROOF_PIPE("stone_waterproof_pipe", PipeTransport.FLUIDS, PipeMaterial.STONE, null),
	IRON_WATERPROOF_PIPE("iron_waterproof_pipe", PipeTransport.FLUIDS, PipeMaterial.IRON, null),
	GOLDEN_WATERPROOF_PIPE("golden_waterproof_pipe", PipeTransport.FLUIDS, PipeMaterial.GOLD, null),
	WOODEN_CONDUCTIVE_PIPE("wooden_conductive_pipe", PipeTransport.POWER, PipeMaterial.WOOD, new Store(1, 1000, 1, 1000, 1, 100)),
	STONE_CONDUCTIVE_PIPE("stone_conductive_pipe", PipeTransport.POWER, PipeMaterial.STONE, null),
	GOLDEN_CONDUCTIVE_PIPE("golden_conductive_pipe", PipeTransport.POWER, PipeMaterial.GOLD, null),
	COBBLESTONE_STRUCTURE_PIPE("cobblestone_structure_pipe", PipeTransport.STRUCTURE, PipeMaterial.COBBLESTONE, null),
	/** Every pipe of Logistics Pipes, whose blocks are registered by that mod under their own ids. */
	LOGISTICS_PIPE("logistics_pipe", PipeTransport.ITEMS, PipeMaterial.LOGISTICS, null);

	private static final List<PipeKind> BUILDCRAFT = Arrays.stream(values()).filter(kind -> kind != LOGISTICS_PIPE).toList();

	/** Liquid units a liquid pipe passes per tick, but the golden one. */
	public static final int FLOW = 20;
	/** Ticks a liquid takes to cross a liquid pipe, but the golden one. */
	public static final int DELAY = 6;
	/** Liquid units the golden liquid pipe passes per tick. */
	public static final int GOLDEN_FLOW = 80;
	/** Ticks a liquid takes to cross the golden liquid pipe. */
	public static final int GOLDEN_DELAY = 2;
	/** Fraction of the MJ a power pipe loses, but the golden one. */
	public static final double POWER_LOSS = 0.01;
	/** Fraction of the MJ the golden power pipe loses. */
	public static final double GOLDEN_POWER_LOSS = 0.001;

	private final String id;
	private final PipeTransport transport;
	private final PipeMaterial material;
	private final Store store;

	PipeKind(String id, PipeTransport transport, PipeMaterial material, Store store) {
		this.id = id;
		this.transport = transport;
		this.material = material;
		this.store = store;
	}

	/** BuildCraft's own 17 pipes, in creative-tab order: the kinds with a block and an item of their own. Unmodifiable. */
	public static List<PipeKind> buildcraft() {
		return BUILDCRAFT;
	}

	/** The registry path, under the mod's namespace; only a name for {@link #LOGISTICS_PIPE}. */
	public String id() {
		return id;
	}

	public PipeTransport transport() {
		return transport;
	}

	public PipeMaterial material() {
		return material;
	}

	/** A new MJ store with this kind's numbers each call, or null for a kind with no store. */
	public MjBuffer newBuffer() {
		if (store == null) {
			return null;
		}
		return new MjBuffer(store.minReceived, store.maxReceived, store.minActivation, store.capacity,
				store.loss, store.lossPeriod);
	}

	/** Liquid units passed per tick; 0 for a kind that does not carry liquids. */
	public int flow() {
		if (transport != PipeTransport.FLUIDS) {
			return 0;
		}
		return material == PipeMaterial.GOLD ? GOLDEN_FLOW : FLOW;
	}

	/** Ticks a liquid takes to cross; 0 for a kind that does not carry liquids. */
	public int delay() {
		if (transport != PipeTransport.FLUIDS) {
			return 0;
		}
		return material == PipeMaterial.GOLD ? GOLDEN_DELAY : DELAY;
	}

	/** Fraction of the MJ lost in this pipe; 0 for a kind that does not carry power. */
	public double powerLoss() {
		if (transport != PipeTransport.POWER) {
			return 0;
		}
		return material == PipeMaterial.GOLD ? GOLDEN_POWER_LOSS : POWER_LOSS;
	}

	/** The numbers of a kind's MJ store. */
	private record Store(int minReceived, int maxReceived, int minActivation, int capacity, int loss, int lossPeriod) {
	}
}
