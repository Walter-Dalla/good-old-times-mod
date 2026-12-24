package com.goodoldtimes.wirelessredstone;

import java.util.function.IntUnaryOperator;

import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.FrequencyRule.Colour;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseEffects;

/** Wireless Redstone: the remote and the triangulator. */
public final class WirelessDevices {
	/** Holding its use slows nobody down and does not stop a sprint: the game's own default does both. */
	private static final UseEffects NO_SLOWDOWN = new UseEffects(true, true, 1.0F);

	public static final RemoteItem REMOTE = CoreItems.register("wireless_remote", RemoteItem::new,
			device().component(DataComponents.USE_EFFECTS, NO_SLOWDOWN));
	public static final TriangulatorItem TRIANGULATOR = CoreItems.register("wireless_triangulator", TriangulatorItem::new, device());

	private static final String NAME_KEY = "item.good-old-times.wireless_device.";
	/** The colour of a frequency, or {@link Ether#NO_COLOUR}; only a client, which draws the names, knows them. */
	private static volatile IntUnaryOperator colours = frequency -> Ether.NO_COLOUR;

	private WirelessDevices() {
	}

	/** Sets where the names of the devices take the colour of a frequency from; called by the client. */
	public static void nameColoursWith(IntUnaryOperator colourOfFrequency) {
		colours = colourOfFrequency;
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.WIRELESS_REDSTONE, REMOTE, TRIANGULATOR);
		DevicePayloads.register();
		RemoteItem.register();
		TriangulatorItem.register();
	}

	private static Item.Properties device() {
		return new Item.Properties().stacksTo(1).component(WirelessFrequency.FREQUENCY, Ether.NO_FREQUENCY);
	}

	/** The sneaking use of a device: opens its frequency screen. */
	static InteractionResult openScreen(Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer server) {
			FrequencyPayloads.open(server, hand);
		}
		return InteractionResult.CONSUME;
	}

	/** The name of a device: with its frequency, when it has one, and the colour of the frequency, when that has one. */
	static Component name(Component plain, ItemStack stack) {
		int frequency = WirelessFrequency.of(stack);
		if (frequency == Ether.NO_FREQUENCY) {
			return plain;
		}
		String number = Integer.toString(frequency);
		int colour = colours.applyAsInt(frequency);
		if (colour == Ether.NO_COLOUR) {
			return Component.translatable(NAME_KEY + "tuned", plain, number);
		}
		Component word = Component.translatable("color.minecraft." + Colour.values()[colour].lumar());
		return Component.translatable(NAME_KEY + "coloured", word, plain, number);
	}
}
