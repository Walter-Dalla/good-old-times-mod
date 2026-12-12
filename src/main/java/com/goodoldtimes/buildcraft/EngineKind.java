package com.goodoldtimes.buildcraft;

import java.util.function.Function;

import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.energy.EngineRule;
import com.goodoldtimes.buildcraft.energy.RedstoneEngineRule;
import com.goodoldtimes.buildcraft.energy.SteamEngineRule;

/**
 * The three engines of BuildCraft Energy 3.1.5, each a block under its own id with the rule of its
 * kind; the three share one block entity type ({@link BuildCraftEnergy#BLOCK_ENTITY}).
 */
public enum EngineKind {
	/** The wooden engine of 3.1.5: runs on redstone alone. */
	REDSTONE("redstone_engine", engine -> new RedstoneEngineRule(engine::explode)),
	/** The stone engine: burns furnace fuel from its slot. */
	STEAM("steam_engine", engine -> new SteamEngineRule(engine::explode, engine::takeFuel)),
	/** The iron engine: burns liquid fuel from its tank, cooled by water. */
	COMBUSTION("combustion_engine", engine -> new CombustionEngineRule(engine::explode, engine::tryBucket));

	private final String id;
	private final Function<EngineBlockEntity, EngineRule> rule;

	EngineKind(String id, Function<EngineBlockEntity, EngineRule> rule) {
		this.id = id;
		this.rule = rule;
	}

	/** The path of the block, its item and (for the kinds with a screen) its menu. */
	public String id() {
		return id;
	}

	/** Whether a click without the wrench opens a screen (and the kind has a menu type under its id). */
	public boolean hasMenu() {
		return this == STEAM || this == COMBUSTION;
	}

	/** A new rule of this kind, bound to {@code engine}'s callbacks. */
	EngineRule createRule(EngineBlockEntity engine) {
		return rule.apply(engine);
	}
}
