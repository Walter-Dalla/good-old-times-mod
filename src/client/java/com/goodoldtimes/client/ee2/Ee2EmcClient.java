package com.goodoldtimes.client.ee2;

import com.goodoldtimes.ee2.Ee2Emc;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** The line of the tooltip that shows an item's EMC. */
public final class Ee2EmcClient {
	private Ee2EmcClient() {
	}

	static void register() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			long value = Ee2Emc.tooltipValue(stack);
			if (value > 0) {
				lines.add(Component.translatable("tooltip.good-old-times.ee2.emc", String.format("%,d", value)).withStyle(ChatFormatting.GRAY));
			}
		});
	}
}
