package com.goodoldtimes.client.datagen;

import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.redpower.RedPowerOres;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

import net.minecraft.world.item.Items;

/** The fuel tag of Equivalent Exchange 2: its own list, then what its integrations with the other mods add. */
final class Ee2EmcData {
	private Ee2EmcData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(Ee2Emc.FUELS,
				Items.REDSTONE, Items.BLAZE_POWDER, Items.COAL, Items.CHARCOAL, Items.BLAZE_ROD, Items.GLOWSTONE, Items.GLOWSTONE_DUST, Items.GUNPOWDER,
				Ee2Materials.ALCHEMICAL_COAL, Ee2Materials.MOBIUS_FUEL, Ee2Materials.AETERNALIS_FUEL,
				Ic2Materials.LAVA_CELL, Ic2Resources.URANIUM_DROP, RedPowerOres.NIKOLITE, BuildCraftFluids.OIL_BUCKET);
	}
}
