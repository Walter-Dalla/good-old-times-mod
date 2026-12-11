package com.goodoldtimes.client;

import com.goodoldtimes.client.ironchests.IronChestsClient;

import net.fabricmc.api.ClientModInitializer;

public class GoodOldTimesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		IronChestsClient.register();
	}
}
