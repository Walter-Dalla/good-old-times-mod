package com.goodoldtimes.client.musicbox;

import java.util.List;
import java.util.Optional;

import com.goodoldtimes.musicbox.MusicBoxPayloads;
import com.goodoldtimes.musicbox.MusicBoxRule;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.JukeboxSong;

/**
 * The music box's song screen ({@code docs/modpack/musicbox.md} § Tela): {@code <} and {@code >}
 * walk the jukebox songs sorted by id, wrapping at both ends, and each click chooses at once. No
 * menu and no slots; it pauses a single-player game, as the original did.
 */
public final class MusicBoxScreen extends Screen {
	private final BlockPos pos;
	/** Ids of the client level's jukebox songs as text, sorted. */
	private final List<String> songs;
	private int index;
	/** The song shown, {@code ""} for none. */
	private String song;

	public MusicBoxScreen(BlockPos pos, String song) {
		super(Component.translatable("block.good-old-times.music_box"));
		this.pos = pos;
		this.song = song;
		this.songs = songIds(Minecraft.getInstance().level);
		this.index = MusicBoxRule.indexOf(songs, song);
	}

	/** Receiver of {@link MusicBoxPayloads.OpenScreen}; runs on the client thread. */
	static void receive(MusicBoxPayloads.OpenScreen payload, ClientPlayNetworking.Context context) {
		context.client().setScreenAndShow(new MusicBoxScreen(payload.pos(), payload.song()));
	}

	@Override
	protected void init() {
		int y = MusicBoxScreenGeometry.buttonY(height);
		addRenderableWidget(Button.builder(Component.literal("<"), button -> choose(MusicBoxRule.previous(index, songs.size())))
				.bounds(MusicBoxScreenGeometry.previousX(width), y, MusicBoxScreenGeometry.BUTTON_WIDTH, MusicBoxScreenGeometry.BUTTON_HEIGHT)
				.build());
		addRenderableWidget(Button.builder(Component.literal(">"), button -> choose(MusicBoxRule.next(index, songs.size())))
				.bounds(MusicBoxScreenGeometry.nextX(width), y, MusicBoxScreenGeometry.BUTTON_WIDTH, MusicBoxScreenGeometry.BUTTON_HEIGHT)
				.build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		if (!song.isEmpty()) {
			graphics.centeredText(font, songName(song), MusicBoxScreenGeometry.nameX(width), MusicBoxScreenGeometry.nameY(height),
					MusicBoxScreenGeometry.NAME_COLOUR);
		}
	}

	/** Shows the song at {@code chosen} and sends the choice to the server. */
	private void choose(int chosen) {
		if (chosen < 0 || chosen >= songs.size()) {
			return;
		}
		index = chosen;
		song = songs.get(chosen);
		if (ClientPlayNetworking.canSend(MusicBoxPayloads.SelectSong.TYPE)) {
			ClientPlayNetworking.send(new MusicBoxPayloads.SelectSong(pos, song));
		}
	}

	/** The song's description; an id the registry does not know is shown as its text. */
	private static Component songName(String id) {
		return registry(Minecraft.getInstance().level)
				.flatMap(songs -> Optional.ofNullable(Identifier.tryParse(id)).flatMap(songs::getOptional))
				.map(JukeboxSong::description)
				.orElse(Component.literal(id));
	}

	private static List<String> songIds(ClientLevel level) {
		return registry(level)
				.map(songs -> songs.keySet().stream().map(Identifier::toString).sorted().toList())
				.orElse(List.of());
	}

	private static Optional<Registry<JukeboxSong>> registry(ClientLevel level) {
		return level == null ? Optional.empty() : Optional.of(level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG));
	}
}
