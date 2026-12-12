package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.Ic2Keys;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** In-world checks of the IndustrialCraft 2 item keys and the mining laser. */
public class Ic2LaserGameTests {
	/** Each payload replaces the player's keys; a player who never sent one has none down. */
	@GameTest
	public void keyStateOfAPlayerIsWhatTheLastPayloadSaid(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			for (Ic2Keys.Key key : Ic2Keys.Key.values()) {
				check(helper, !Ic2Keys.isDown(player, key), key + " down before any payload");
			}
			Ic2Keys.receive(Ic2Keys.KeysPayload.of(Ic2Keys.Key.MODE_SWITCH, Ic2Keys.Key.BOOST), context(helper, player));
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH), "mode switch not down");
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.BOOST), "boost not down");
			check(helper, !Ic2Keys.isDown(player, Ic2Keys.Key.ALT), "alt down");

			Ic2Keys.receive(Ic2Keys.KeysPayload.of(Ic2Keys.Key.ALT, Ic2Keys.Key.JUMP, Ic2Keys.Key.FORWARD), context(helper, player));
			check(helper, !Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH), "mode switch still down");
			check(helper, !Ic2Keys.isDown(player, Ic2Keys.Key.BOOST), "boost still down");
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.ALT), "alt not down");
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.JUMP), "jump not down");
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.FORWARD), "forward not down");

			Ic2Keys.receive(Ic2Keys.KeysPayload.of(), context(helper, player));
			for (Ic2Keys.Key key : Ic2Keys.Key.values()) {
				check(helper, !Ic2Keys.isDown(player, key), key + " down after an empty payload");
			}
		} finally {
			Ic2Keys.onDisconnect(player.connection, helper.getLevel().getServer());
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** The server forgets a player's keys when the player's connection ends. */
	@GameTest
	public void keyStateIsDroppedWhenThePlayerLeaves(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			Ic2Keys.receive(Ic2Keys.KeysPayload.of(Ic2Keys.Key.MODE_SWITCH), context(helper, player));
			check(helper, Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH), "mode switch not down");
			Ic2Keys.onDisconnect(player.connection, helper.getLevel().getServer());
			check(helper, !Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH), "mode switch still down after leaving");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** What the receiver gets from a connection, without one. */
	private static ServerPlayNetworking.Context context(GameTestHelper helper, ServerPlayer player) {
		return new ServerPlayNetworking.Context() {
			@Override
			public MinecraftServer server() {
				return helper.getLevel().getServer();
			}

			@Override
			public ServerPlayer player() {
				return player;
			}

			@Override
			public PacketSender responseSender() {
				// the receiver answers nothing
				return null;
			}
		};
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
