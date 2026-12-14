package com.goodoldtimes.forestry;

import java.util.function.Function;

import com.goodoldtimes.forestry.energy.BiogasEngineRule;
import com.goodoldtimes.forestry.energy.ElectricalEngineRule;
import com.goodoldtimes.forestry.energy.ForestryEngineRule;
import com.goodoldtimes.forestry.energy.PeatEngineRule;

/**
 * The three engines of Forestry, each a block under its own id with the rule of its kind and the
 * slots it keeps. The peat-fired and the biogas engine share one block entity type
 * ({@link ForestryEnergy#ENGINE_BLOCK_ENTITY}); the electrical engine has its own, because it is
 * a node of the EU network.
 */
public enum ForestryEngineKind {
	/** Burns peat from its fuel slot, ash into four waste slots. */
	PEAT_FIRED("peat_fired_engine", 5, engine -> new PeatEngineRule(engine.peatInventory())),
	/** Burns fluid from its fuel tank, warmed by lava; one slot for the containers poured in. */
	BIOGAS("biogas_engine", 1, engine -> new BiogasEngineRule(engine.containerSlot())),
	/** Turns EU into MJ; no slot. */
	ELECTRICAL("electrical_engine", 0, engine -> new ElectricalEngineRule());

	private final String id;
	private final int slots;
	private final Function<ForestryEngineBlockEntity, ForestryEngineRule> rule;

	ForestryEngineKind(String id, int slots, Function<ForestryEngineBlockEntity, ForestryEngineRule> rule) {
		this.id = id;
		this.slots = slots;
		this.rule = rule;
	}

	/** The path of the block, its item and (for the kinds with a screen) its menu. */
	public String id() {
		return id;
	}

	/** How many item slots the engine keeps. */
	public int slots() {
		return slots;
	}

	/** Whether a plain click opens a screen (the electrical engine has none). */
	public boolean hasMenu() {
		return this != ELECTRICAL;
	}

	/** A new rule of this kind, bound to {@code engine}'s callbacks. */
	ForestryEngineRule createRule(ForestryEngineBlockEntity engine) {
		return rule.apply(engine);
	}
}
