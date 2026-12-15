package com.goodoldtimes.client.logisticspipes;

import com.goodoldtimes.logisticspipes.LogisticsRequesting;
import com.goodoldtimes.logisticspipes.OrderPayloads;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.BlockPos;

/** Client registration of Logistics Pipes: the requesting pipes' client side. */
public final class LogisticsRequestingClient {
	private LogisticsRequestingClient() {
	}

	/** Called from {@code LogisticsPipesClient.register()}. */
	public static void register() {
		MenuScreens.register(LogisticsCoreClient.screens(), LogisticsRequesting.PROVIDER_MENU, StockScreen::new);
		ClientPlayNetworking.registerGlobalReceiver(OrderPayloads.OpenOrder.TYPE, (payload, context) -> open(context.client(), payload));
		ClientPlayNetworking.registerGlobalReceiver(OrderPayloads.ListReply.TYPE, (payload, context) -> showList(context.client(), payload));
		ClientPlayNetworking.registerGlobalReceiver(OrderPayloads.HistoryReply.TYPE, (payload, context) -> showHistory(context.client(), payload));
	}

	private static void open(Minecraft client, OrderPayloads.OpenOrder payload) {
		OrderScreen screen = new OrderScreen(payload.pos(), payload.history());
		client.gui.setScreen(screen);
		screen.requestList();
	}

	private static void showList(Minecraft client, OrderPayloads.ListReply payload) {
		OrderScreen screen = orderScreen(client, payload.pos());
		if (screen != null) {
			screen.setEntries(payload.entries());
		}
	}

	private static void showHistory(Minecraft client, OrderPayloads.HistoryReply payload) {
		OrderScreen screen = orderScreen(client, payload.pos());
		if (screen != null) {
			client.gui.setScreen(new StatsScreen(screen, payload.item(), payload.counts()));
		}
	}

	/** The open order screen of the pipe at {@code pos}; null when the player has left it. */
	private static @Nullable OrderScreen orderScreen(Minecraft client, BlockPos pos) {
		return client.gui.screen() instanceof OrderScreen screen && screen.pos().equals(pos) ? screen : null;
	}
}
