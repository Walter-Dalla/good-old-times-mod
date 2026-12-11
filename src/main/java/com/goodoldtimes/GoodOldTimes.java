package com.goodoldtimes;

import com.goodoldtimes.advancedmachines.AdvancedMachines;
import com.goodoldtimes.buildcraft.BuildCraft;
import com.goodoldtimes.compactsolars.CompactSolars;
import com.goodoldtimes.core.Core;
import com.goodoldtimes.ee2.Ee2;
import com.goodoldtimes.enderstorage.EnderStorage;
import com.goodoldtimes.forestry.Forestry;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ironchests.IronChests;
import com.goodoldtimes.logisticspipes.LogisticsPipes;
import com.goodoldtimes.musicbox.MusicBox;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.redpower.RedPower;
import com.goodoldtimes.wirelessredstone.WirelessRedstone;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GoodOldTimes implements ModInitializer {
	public static final String MOD_ID = "good-old-times";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This order is also the creative-tab order; Ee2 goes last, it values the items of the others.
		Core.register();
		IronChests.register();
		Ic2.register();
		AdvancedMachines.register();
		CompactSolars.register();
		BuildCraft.register();
		LogisticsPipes.register();
		Forestry.register();
		RedPower.register();
		WirelessRedstone.register();
		EnderStorage.register();
		PortalGun.register();
		MusicBox.register();
		Ee2.register();
		LOGGER.info("Good Old Times: inicializado");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
