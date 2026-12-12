package com.goodoldtimes.ic2;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Registration of the IndustrialCraft 2 processing machines; called from {@link Ic2#register()}.
 * The three machine recipe types and their serializers ({@link MachineRecipe.Process}).
 */
public final class Ic2Machines {
	private Ic2Machines() {
	}

	static void register() {
		for (MachineRecipe.Process process : MachineRecipe.Process.values()) {
			Registry.register(BuiltInRegistries.RECIPE_TYPE, process.id(), process.type());
			Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, process.id(), process.serializer());
		}
	}
}
