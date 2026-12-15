package com.goodoldtimes.gametest;

import com.goodoldtimes.musicbox.MusicBox;
import com.goodoldtimes.musicbox.MusicBoxBlockEntity;
import com.goodoldtimes.musicbox.MusicBoxPayloads;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of MusicBox ({@code docs/modpack/musicbox.md}). */
public class MusicBoxGameTests {
	private static final BlockPos BOX = new BlockPos(1, 2, 1);

	/** The song and the powered flag come back after a save and a load into a fresh entity. */
	@GameTest
	public void musicBoxKeepsItsSongAndPoweredFlag(GameTestHelper helper) {
		helper.setBlock(BOX, MusicBox.BLOCK);
		MusicBoxBlockEntity saved = helper.getBlockEntity(BOX, MusicBoxBlockEntity.class);
		check(helper, saved.song().isEmpty() && !saved.powered(), "new box: song '" + saved.song() + "', powered " + saved.powered());
		saved.setSong("minecraft:cat");
		CompoundTag tag = saved.saveWithoutMetadata(helper.getLevel().registryAccess());
		check(helper, tag.contains("Song") && tag.contains("Powered"), "saved keys " + tag);

		MusicBoxBlockEntity loaded = new MusicBoxBlockEntity(saved.getBlockPos(), saved.getBlockState());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		check(helper, loaded.song().equals("minecraft:cat"), "song " + loaded.song());
		check(helper, loaded.powered() == saved.powered(), "powered " + loaded.powered());
		helper.succeed();
	}

	/**
	 * A redstone block beside the box plays it once, and a held signal never again; taken away and
	 * put back, it plays a second time.
	 */
	@GameTest(maxTicks = 40)
	public void risingEdgePlaysOnce(GameTestHelper helper) {
		BlockPos signal = BOX.east();
		BlockPos key = helper.absolutePos(BOX);
		MusicBoxPayloads.PLAYS_SENT.remove(key);
		helper.setBlock(BOX, MusicBox.BLOCK);
		helper.setBlock(signal, Blocks.REDSTONE_BLOCK);
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					check(helper, plays(key) == 1, "after the first edge: " + plays(key));
					check(helper, helper.getBlockEntity(BOX, MusicBoxBlockEntity.class).powered(), "powered flag not set under a signal");
				})
				.thenExecuteAfter(5, () -> {
					check(helper, plays(key) == 1, "held signal played again: " + plays(key));
					helper.setBlock(signal, Blocks.AIR);
				})
				.thenExecuteAfter(3, () -> {
					check(helper, !helper.getBlockEntity(BOX, MusicBoxBlockEntity.class).powered(), "still powered without a signal");
					check(helper, plays(key) == 1, "losing the signal played: " + plays(key));
					helper.setBlock(signal, Blocks.REDSTONE_BLOCK);
				})
				.thenExecuteAfter(5, () -> {
					check(helper, plays(key) == 2, "after the second edge: " + plays(key));
					MusicBoxPayloads.PLAYS_SENT.remove(key);
				})
				.thenSucceed();
	}

	/** A known song chosen by a player beside the box is stored. */
	@GameTest
	public void selectAcceptsAKnownSongNearby(GameTestHelper helper) {
		MusicBoxBlockEntity box = select(helper, 1.0, "minecraft:cat");
		check(helper, box.song().equals("minecraft:cat"), "song '" + box.song() + "'");
		helper.succeed();
	}

	/** A song that is not a jukebox song is ignored. */
	@GameTest
	public void selectRejectsAnUnknownSong(GameTestHelper helper) {
		MusicBoxBlockEntity box = select(helper, 1.0, "minecraft:nope");
		check(helper, box.song().isEmpty(), "song '" + box.song() + "'");
		helper.succeed();
	}

	/** A choice from a player 20 blocks away is ignored. */
	@GameTest
	public void selectRejectsAFarPlayer(GameTestHelper helper) {
		MusicBoxBlockEntity box = select(helper, 20.0, "minecraft:cat");
		check(helper, box.song().isEmpty(), "song '" + box.song() + "'");
		helper.succeed();
	}

	/**
	 * A click by a server player succeeds and leaves the box as it was. The mock player accepts no
	 * channel, so the guarded {@code OpenScreen} send is skipped: this covers the path, not the packet.
	 */
	@GameTest
	@SuppressWarnings("removal") // the only test player with a connection (docs/fabric-delta/26.4.md § Rede e teclas)
	public void clickOpensTheScreenWithoutChangingTheBox(GameTestHelper helper) {
		helper.setBlock(BOX, MusicBox.BLOCK);
		MusicBoxBlockEntity box = helper.getBlockEntity(BOX, MusicBoxBlockEntity.class);
		box.setSong("minecraft:cat");
		BlockPos at = helper.absolutePos(BOX);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			Vec3 centre = Vec3.atCenterOf(at);
			player.setPos(centre.x + 1.0, centre.y, centre.z);
			BlockHitResult hit = new BlockHitResult(centre, Direction.EAST, at, false);
			InteractionResult result = helper.getLevel().getBlockState(at).useWithoutItem(helper.getLevel(), player, hit);
			check(helper, result == InteractionResult.SUCCESS, "click gave " + result);
			check(helper, box.song().equals("minecraft:cat") && !box.powered(), "box changed: song '" + box.song() + "', powered " + box.powered());
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** Places a box, then a mock player {@code dx} blocks east of its centre sends {@code song} for it. */
	@SuppressWarnings("removal") // the only test player with a connection (docs/fabric-delta/26.4.md § Rede e teclas)
	private static MusicBoxBlockEntity select(GameTestHelper helper, double dx, String song) {
		helper.setBlock(BOX, MusicBox.BLOCK);
		MusicBoxBlockEntity box = helper.getBlockEntity(BOX, MusicBoxBlockEntity.class);
		BlockPos at = helper.absolutePos(BOX);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			Vec3 centre = Vec3.atCenterOf(at);
			player.setPos(centre.x + dx, centre.y, centre.z);
			MusicBoxPayloads.receiveSelect(new MusicBoxPayloads.SelectSong(at, song), context(helper, player));
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		return box;
	}

	private static int plays(BlockPos key) {
		return MusicBoxPayloads.PLAYS_SENT.getOrDefault(key, 0);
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
