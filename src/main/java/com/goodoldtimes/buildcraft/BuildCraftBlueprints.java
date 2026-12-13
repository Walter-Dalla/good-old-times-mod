package com.goodoldtimes.buildcraft;

/**
 * Registration of the blueprints of BuildCraft Builders: the template, the blueprint, the architect table, the builder, the library and the blueprint store. Called from {@link BuildCraft#register()}.
 */
public final class BuildCraftBlueprints {
	private BuildCraftBlueprints() {
	}

	/** Called once from {@link BuildCraft#register()}. */
	static void register() {
		BlueprintBlockRules.registerVanillaRules();
	}
}
