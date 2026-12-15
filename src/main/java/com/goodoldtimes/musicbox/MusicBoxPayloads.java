package com.goodoldtimes.musicbox;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.goodoldtimes.GoodOldTimes;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The three payloads of the music box. {@code song} is the id of a jukebox song as text
 * ({@code minecraft:cat}), or {@code ""} for none. Every send checks
 * {@link ServerPlayNetworking#canSend}: the mock player of a gametest accepts no channel.
 */
public final class MusicBoxPayloads {
	/** The 1.2.5 stream was heard over 16 × 4 blocks ({@code SoundEngine.playRecord}). */
	public static final double HEARD_WITHIN = 64.0;
	/** A choice counts only from a player this close to the box's centre. */
	private static final double SELECT_WITHIN_SQR = 8.0 * 8.0;

	/** Broadcasts of {@link Play} per box position, one per broadcast whatever the recipients; for the gametests. */
	public static final Map<BlockPos, Integer> PLAYS_SENT = new ConcurrentHashMap<>();

	private MusicBoxPayloads() {
	}

	/** Open the screen of the box at {@code pos}, showing {@code song}; id {@code good-old-times:music_box_open}, server to client. */
	public record OpenScreen(BlockPos pos, String song) implements CustomPacketPayload {
		public static final Type<OpenScreen> TYPE = new Type<>(GoodOldTimes.id("music_box_open"));
		public static final StreamCodec<ByteBuf, OpenScreen> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, OpenScreen::pos, ByteBufCodecs.STRING_UTF8, OpenScreen::song, OpenScreen::new);

		@Override
		public Type<OpenScreen> type() {
			return TYPE;
		}
	}

	/** Play {@code song} from the box at {@code pos}; id {@code good-old-times:music_box_play}, server to client. */
	public record Play(BlockPos pos, String song) implements CustomPacketPayload {
		public static final Type<Play> TYPE = new Type<>(GoodOldTimes.id("music_box_play"));
		public static final StreamCodec<ByteBuf, Play> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Play::pos, ByteBufCodecs.STRING_UTF8, Play::song, Play::new);

		@Override
		public Type<Play> type() {
			return TYPE;
		}
	}

	/** Choose {@code song} for the box at {@code pos}; id {@code good-old-times:music_box_select}, client to server. */
	public record SelectSong(BlockPos pos, String song) implements CustomPacketPayload {
		public static final Type<SelectSong> TYPE = new Type<>(GoodOldTimes.id("music_box_select"));
		public static final StreamCodec<ByteBuf, SelectSong> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, SelectSong::pos, ByteBufCodecs.STRING_UTF8, SelectSong::song, SelectSong::new);

		@Override
		public Type<SelectSong> type() {
			return TYPE;
		}
	}

	/** Sends {@link OpenScreen} to {@code player}, when its connection accepts it. */
	public static void sendOpenScreen(ServerPlayer player, BlockPos pos, String song) {
		if (ServerPlayNetworking.canSend(player, OpenScreen.TYPE)) {
			ServerPlayNetworking.send(player, new OpenScreen(pos, song));
		}
	}

	/** Sends {@link Play} to every player within {@link #HEARD_WITHIN} of the box's centre, and counts the broadcast. */
	public static void broadcastPlay(ServerLevel level, BlockPos pos, String song) {
		Play payload = new Play(pos, song);
		for (ServerPlayer player : PlayerLookup.around(level, Vec3.atCenterOf(pos), HEARD_WITHIN)) {
			if (ServerPlayNetworking.canSend(player, Play.TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
		PLAYS_SENT.merge(pos.immutable(), 1, Integer::sum);
	}

	/**
	 * A song chosen on the screen. Ignored, silently, unless the box at {@code pos} in the player's
	 * level is a music box within 8 blocks of the player and the song is a known jukebox song.
	 */
	public static void receiveSelect(SelectSong payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		ServerLevel level = player.level();
		BlockPos pos = payload.pos();
		if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof MusicBoxBlockEntity box)) {
			return;
		}
		if (player.distanceToSqr(Vec3.atCenterOf(pos)) > SELECT_WITHIN_SQR) {
			return;
		}
		Identifier id = Identifier.tryParse(payload.song());
		if (id == null || !level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).containsKey(id)) {
			return;
		}
		box.setSong(id.toString());
	}
}
