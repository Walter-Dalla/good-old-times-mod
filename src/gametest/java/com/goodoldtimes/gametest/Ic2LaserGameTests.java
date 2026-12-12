package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.Ic2Keys;
import com.goodoldtimes.ic2.Ic2Laser;
import com.goodoldtimes.ic2.MiningLaserEntity;
import com.goodoldtimes.ic2.item.LaserRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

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

	/** A beam starts here, in the middle of the first block of a row along +z. */
	private static final Vec3 START = new Vec3(0.5, 2.5, 0.5);

	/** One beam of {@code mode} from {@link #START}, heading south (+z, yaw 0, pitch 0), without an owner. */
	private static MiningLaserEntity fireSouth(GameTestHelper helper, LaserRule.Mode mode) {
		return MiningLaserEntity.fire(helper.getLevel(), null, mode, helper.absoluteVec(START), 0.0f, 0.0f);
	}

	private static BlockPos row(int z) {
		return new BlockPos(0, 2, z);
	}

	/**
	 * A mining beam (power 5) breaks three stones in a row (0.63 each) and ends on the obsidian
	 * behind them, which it never breaks; the stone after the obsidian stays.
	 */
	@GameTest
	public void beamBreaksStoneAndStopsAtObsidian(GameTestHelper helper) {
		for (int z = 1; z <= 3; z++) {
			helper.setBlock(row(z), Blocks.STONE);
		}
		helper.setBlock(row(4), Blocks.OBSIDIAN);
		helper.setBlock(row(5), Blocks.STONE);
		fireSouth(helper, LaserRule.Mode.MINING);
		helper.startSequence().thenExecuteAfter(10, () -> {
			for (int z = 1; z <= 3; z++) {
				helper.assertBlockPresent(Blocks.AIR, row(z));
			}
			helper.assertBlockPresent(Blocks.OBSIDIAN, row(4));
			helper.assertBlockPresent(Blocks.STONE, row(5));
			helper.assertEntityNotPresent(Ic2Laser.BEAM);
		}).thenSucceed();
	}

	/** A low-focus beam may break one block: the first stone goes, the second stays. */
	@GameTest
	public void lowFocusBeamBreaksOneBlock(GameTestHelper helper) {
		helper.setBlock(row(1), Blocks.STONE);
		helper.setBlock(row(2), Blocks.STONE);
		fireSouth(helper, LaserRule.Mode.LOW_FOCUS);
		helper.startSequence().thenExecuteAfter(10, () -> {
			helper.assertBlockPresent(Blocks.AIR, row(1));
			helper.assertBlockPresent(Blocks.STONE, row(2));
			helper.assertEntityNotPresent(Ic2Laser.BEAM);
		}).thenSucceed();
	}

	/**
	 * An explosive beam explodes where it touches the first block. The block is glass, which a
	 * beam never breaks but an explosion does: a beam that only stopped would leave it.
	 */
	@GameTest
	public void explosiveBeamExplodesAtTheFirstBlock(GameTestHelper helper) {
		helper.setBlock(row(3), Blocks.GLASS);
		fireSouth(helper, LaserRule.Mode.EXPLOSIVE);
		helper.startSequence().thenExecuteAfter(10, () -> {
			helper.assertBlockPresent(Blocks.AIR, row(3));
			helper.assertEntityNotPresent(Ic2Laser.BEAM);
		}).thenSucceed();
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
