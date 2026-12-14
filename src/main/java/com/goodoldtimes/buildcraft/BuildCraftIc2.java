package com.goodoldtimes.buildcraft;

import com.goodoldtimes.buildcraft.gate.Ic2Statements;

/**
 * BuildCraft's side of IndustrialCraft 2, as the pack had it: the IC2 gate triggers and the
 * blueprint rules of the IC2 blocks ({@code docs/modpack/buildcraft-ic2.md}). The IC2 code knows
 * nothing of BuildCraft; this reads the IC2 blocks through their getters. Called last from
 * {@link BuildCraft#register()}.
 */
public final class BuildCraftIc2 {
	private BuildCraftIc2() {
	}

	public static void register() {
		Ic2Statements.register();
		Ic2GateStatements.register();
		Ic2BlueprintRules.register();
	}
}
