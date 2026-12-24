package com.goodoldtimes.client.wirelessredstone;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.DevicePayloads.NeedlePayload;
import com.goodoldtimes.wirelessredstone.DevicePayloads.Reading;
import com.goodoldtimes.wirelessredstone.RemoteItem;
import com.goodoldtimes.wirelessredstone.WirelessDevices;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.ether.NeedleRule;
import com.goodoldtimes.wirelessredstone.ether.NeedleRule.Needle;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Registry;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Client side of the remote and the triangulator: the remote in the frequency screen, where it works
 * as well, the needles of the triangulators, and the tints of the two.
 */
public final class WirelessDevicesClient {
	/** The needle of one frequency, the same in every triangulator tuned to it. */
	private static final class Dial {
		private Reading reading = Reading.OFF;
		private Needle needle = Needle.STILL;
		private int frame = NeedleProperty.NONE;

		/** One tick, with the player looking to {@code yaw}. */
		void tick(float yaw) {
			if (!reading.isOn()) {
				needle = needle.slowed();
				frame = NeedleProperty.NONE;
				return;
			}
			needle = needle.turnedTo(reading.direction().map(direction -> NeedleRule.target(direction, yaw)).orElseGet(() -> NeedleRule.anyAngle(RANDOM)));
			frame = NeedleRule.frame(needle.angle());
		}
	}

	private static final RandomGenerator RANDOM = new Random();
	/** By frequency, those the server told of; emptied on leaving it. */
	private static final Map<Integer, Dial> DIALS = new ConcurrentHashMap<>();

	private WirelessDevicesClient() {
	}

	public static void register() {
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, GoodOldTimes.id("wireless_frequency"), FrequencyTint.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, GoodOldTimes.id("wireless_needle"), NeedleTint.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, GoodOldTimes.id("wireless_needle"), NeedleProperty.MAP_CODEC);
		WirelessDevices.nameColoursWith(WirelessFrequencyClient::colour);
		FrequencyScreen.onRightClick(WirelessDevicesClient::pressInScreen);
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof FrequencyScreen) {
				ScreenMouseEvents.afterMouseRelease(screen).register((released, event, taken) -> {
					if (event.isRightMouse()) {
						releaseInScreen(client);
					}
					return taken;
				});
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(NeedlePayload.TYPE,
				(payload, context) -> DIALS.computeIfAbsent(payload.frequency(), frequency -> new Dial()).reading = payload.reading());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> DIALS.clear());
		ClientTickEvents.END_CLIENT_TICK.register(WirelessDevicesClient::tickNeedles);
		ClientTickEvents.START_CLIENT_TICK.register(WirelessDevicesClient::tickRemote);
	}

	private static void tickNeedles(Minecraft client) {
		if (client.player != null && !client.isPaused()) {
			float yaw = client.player.getYRot();
			DIALS.values().forEach(dial -> dial.tick(yaw));
		}
	}

	/** The drawing of the needle on a frequency, or {@link NeedleProperty#NONE} when it is not drawn. */
	static int needleFrame(int frequency) {
		Dial dial = DIALS.get(frequency);
		return dial == null ? NeedleProperty.NONE : dial.frame;
	}

	private static void pressInScreen() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.gameMode == null || client.player.isSecondaryUseActive()) {
			return;
		}
		for (InteractionHand hand : InteractionHand.values()) {
			if (client.player.getItemInHand(hand).getItem() instanceof RemoteItem) {
				client.gameMode.useItem(client.player, hand);
				return;
			}
		}
	}

	/** Sent even when the remote is not known to be on: the server may not have answered the press yet. */
	private static void releaseInScreen(Minecraft client) {
		if (client.player != null && client.gameMode != null && (RemoteItem.isOn(client.player) || !client.player.isUsingItem())) {
			client.gameMode.releaseUsingItem(client.player);
		}
	}

	/** While the remote is on, any screen but the frequency one turns it off, and the drop key does nothing. */
	private static void tickRemote(Minecraft client) {
		if (client.player == null || client.gameMode == null || !RemoteItem.isOn(client.player)) {
			return;
		}
		Screen screen = client.gui.screen();
		if (screen != null && !(screen instanceof FrequencyScreen)) {
			client.gameMode.releaseUsingItem(client.player);
			return;
		}
		// Before the game reads the key in this tick. A drop would take the remote out of the hand while it transmits.
		while (client.options.keyDrop.consumeClick()) {
			continue;
		}
	}

	/** {@code good-old-times:wireless_frequency}: the colour of the frequency the stack carries, white when it has none. */
	public record FrequencyTint() implements ItemTintSource {
		public static final MapCodec<FrequencyTint> MAP_CODEC = MapCodec.unit(new FrequencyTint());

		@Override
		public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
			return WirelessFrequencyClient.argb(WirelessFrequency.of(stack));
		}

		@Override
		public MapCodec<FrequencyTint> type() {
			return MAP_CODEC;
		}
	}

	/**
	 * {@code good-old-times:wireless_needle}: the colour of a part of the needle, which depends on the
	 * colour of the frequency but is not that colour.
	 *
	 * @param tip whether the part is the pointing half, and not the back and the sides
	 */
	public record NeedleTint(boolean tip) implements ItemTintSource {
		public static final MapCodec<NeedleTint> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				Codec.BOOL.fieldOf("tip").forGetter(NeedleTint::tip)).apply(instance, NeedleTint::new));

		@Override
		public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
			int colour = WirelessFrequencyClient.colour(WirelessFrequency.of(stack));
			return tip ? NeedleRule.tipColour(colour) : NeedleRule.sideColour(colour);
		}

		@Override
		public MapCodec<NeedleTint> type() {
			return MAP_CODEC;
		}
	}
}
