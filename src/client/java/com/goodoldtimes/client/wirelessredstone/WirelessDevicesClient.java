package com.goodoldtimes.client.wirelessredstone;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.wirelessredstone.RemoteGesture.View;
import com.goodoldtimes.wirelessredstone.DevicePayloads.NeedlePayload;
import com.goodoldtimes.wirelessredstone.DevicePayloads.Reading;
import com.goodoldtimes.wirelessredstone.DevicePayloads.ReleasePayload;
import com.goodoldtimes.wirelessredstone.RemoteItem;
import com.goodoldtimes.wirelessredstone.WirelessDevices;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.goodoldtimes.wirelessredstone.ether.NeedleRule;
import com.goodoldtimes.wirelessredstone.ether.NeedleRule.Needle;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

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
import org.lwjgl.sdl.SDLMouse;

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

	/** What the button of the remote was doing in the last tick. */
	private static RemoteGesture gesture = RemoteGesture.IDLE;

	private WirelessDevicesClient() {
	}

	public static void register() {
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, GoodOldTimes.id("wireless_frequency"), FrequencyTint.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, GoodOldTimes.id("wireless_needle"), NeedleTint.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, GoodOldTimes.id("wireless_needle"), NeedleProperty.MAP_CODEC);
		WirelessDevices.nameColoursWith(WirelessFrequencyClient::colour);
		FrequencyScreen.onRightClick(WirelessDevicesClient::pressInScreen);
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

	/** A right click in the frequency screen: the same use as in the world. */
	private static void pressInScreen() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.gameMode == null) {
			return;
		}
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack held = client.player.getItemInHand(hand);
			if (held.getItem() instanceof RemoteItem) {
				if (gesture.pressesInScreen(RemoteItem.isLit(held), client.player.isSecondaryUseActive())) {
					client.gameMode.useItem(client.player, hand);
				}
				return;
			}
		}
	}

	/** Before the game reads its keys in this tick: tells the server of the release, and keeps the drop key from a remote that is on. */
	private static void tickRemote(Minecraft client) {
		if (client.player == null) {
			gesture = RemoteGesture.IDLE;
			return;
		}
		ItemStack main = client.player.getMainHandItem();
		ItemStack off = client.player.getOffhandItem();
		Screen screen = client.gui.screen();
		View view = screen == null ? View.WORLD : screen instanceof FrequencyScreen ? View.FREQUENCY_SCREEN : View.OTHER_SCREEN;
		gesture = gesture.tick(view, isUseHeld(client, view), main.getItem() instanceof RemoteItem || off.getItem() instanceof RemoteItem,
				RemoteItem.isLit(main) || RemoteItem.isLit(off));
		if (gesture.tellsRelease() && ClientPlayNetworking.canSend(ReleasePayload.TYPE)) {
			ClientPlayNetworking.send(new ReleasePayload());
		}
		// The original refuses to drop a remote that is on.
		while (RemoteItem.isLit(main) && client.options.keyDrop.consumeClick()) {
			continue;
		}
	}

	/**
	 * Whether the button that uses an item is down, or, in the frequency screen, the right button, which
	 * does it there whatever the key bindings say. Asked of the device: the game lets go of its key mappings when a screen opens.
	 */
	private static boolean isUseHeld(Minecraft client, View view) {
		int buttons = SDLMouse.nSDL_GetMouseState(0L, 0L);
		InputConstants.Key use = KeyMappingHelper.getBoundKeyOf(client.options.keyUse);
		boolean isUseDown = switch (use.getType()) {
			case MOUSE -> isPressed(buttons, use.getValue());
			case KEYBOARD -> !use.equals(InputConstants.UNKNOWN) && InputConstants.isKeyDown(use.getValue());
		};
		return isUseDown || view == View.FREQUENCY_SCREEN && isPressed(buttons, InputConstants.MOUSE_BUTTON_RIGHT);
	}

	/** Buttons count from 1, and each is one bit of the state. */
	private static boolean isPressed(int buttons, int button) {
		return (buttons & 1 << button - 1) != 0;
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
