package com.goodoldtimes.client;

import com.goodoldtimes.client.advancedmachines.AdvancedMachinesClient;
import com.goodoldtimes.client.buildcraft.BuildCraftClient;
import com.goodoldtimes.client.compactsolars.CompactSolarsClient;
import com.goodoldtimes.client.ee2.Ee2Client;
import com.goodoldtimes.client.enderstorage.EnderStorageClient;
import com.goodoldtimes.client.forestry.ForestryClient;
import com.goodoldtimes.client.ic2.Ic2Client;
import com.goodoldtimes.client.ironchests.IronChestsClient;
import com.goodoldtimes.client.logisticspipes.LogisticsPipesClient;
import com.goodoldtimes.client.musicbox.MusicBoxClient;
import com.goodoldtimes.client.portalgun.PortalGunClient;
import com.goodoldtimes.client.redpower.RedPowerClient;
import com.goodoldtimes.client.wirelessredstone.WirelessRedstoneClient;

import net.fabricmc.api.ClientModInitializer;

public class GoodOldTimesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Same order as GoodOldTimes.onInitialize; the core has no client registration.
		IronChestsClient.register();
		Ic2Client.register();
		AdvancedMachinesClient.register();
		CompactSolarsClient.register();
		BuildCraftClient.register();
		LogisticsPipesClient.register();
		ForestryClient.register();
		RedPowerClient.register();
		WirelessRedstoneClient.register();
		EnderStorageClient.register();
		PortalGunClient.register();
		MusicBoxClient.register();
		Ee2Client.register();
	}
}
