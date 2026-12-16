package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;

/** Registers the provider and request pipes of Logistics Pipes. */
public final class LogisticsRequesting {
	/** The screen of a provider pipe or module, {@code good-old-times:logistics_provider}. */
	public static final ExtendedMenuType<StockMenu, StockMenu.Opening> PROVIDER_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("logistics_provider"), new ExtendedMenuType<>(LogisticsRequesting::providerMenu, StockMenu.Opening.STREAM_CODEC));

	private LogisticsRequesting() {
	}

	private static StockMenu providerMenu(int containerId, Inventory inventory, StockMenu.Opening opening) {
		return StockMenu.client(PROVIDER_MENU, containerId, inventory, opening);
	}

	/** Called from {@code LogisticsPipes.register()}. */
	public static void register() {
		PipeLogics.register(LogisticsPipeKind.PROVIDER, ProviderLogic::new);
		PipeLogics.register(LogisticsPipeKind.REQUEST, RequestLogic::new);
		OrderPayloads.register();
		// The history goes with the pipe, whatever opens the screen.
		LogisticsClicks.ORDERER.set((player, pipe) -> {
			OrderPayloads.open(player, pipe.getBlockPos(), pipe.logic(RequestLogic.class) != null);
			return InteractionResult.SUCCESS;
		});
	}
}
