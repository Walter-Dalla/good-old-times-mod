package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** What the screen of an item machine asks of the server. */
public final class MachinePayloads {
	private MachinePayloads() {
	}

	/**
	 * Press a button of the open menu; id {@code good-old-times:redpower_machine_press}, client to server.
	 *
	 * @param back to the state before, instead of the next
	 */
	public record Press(int containerId, int button, boolean back) implements CustomPacketPayload {
		public static final Type<Press> TYPE = new Type<>(GoodOldTimes.id("redpower_machine_press"));
		public static final StreamCodec<ByteBuf, Press> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Press::containerId, ByteBufCodecs.VAR_INT, Press::button, ByteBufCodecs.BOOL, Press::back, Press::new);

		@Override
		public Type<Press> type() {
			return TYPE;
		}
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Press.TYPE, Press.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Press.TYPE, MachinePayloads::press);
	}

	/**
	 * Receiver of {@link Press}. Ignored from a spectator, for a menu that is not the one open or not a machine's, for a
	 * machine that is gone or out of reach and for an id that is no button.
	 */
	public static void press(Press payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		if (!player.isSpectator() && player.containerMenu instanceof MachineMenu menu && menu.containerId == payload.containerId()
				&& menu.stillValid(player)) {
			menu.press(payload.button(), payload.back());
		}
	}
}
