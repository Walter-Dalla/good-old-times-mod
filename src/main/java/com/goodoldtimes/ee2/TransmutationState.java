package com.goodoldtimes.ee2;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid;
import com.goodoldtimes.ee2.transmutation.TransmutationGrid.Lock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * What each player has on the transmutation tablet between two uses: latent energy, lock and knowledge
 * ({@code docs/modpack/equivalent-exchange-2-mesa.md} § Estado de cada jogador). One world-wide store, kept with
 * the overworld's saved data.
 *
 * <p>Saved form: {@code {players: [{uuid, latent: long, lock: "none"|"fuel"|"matter", known: [id], tome: boolean}]}}.
 * On read an id that is no item is dropped.
 */
public final class TransmutationState extends SavedData {
	private record SavedPlayer(UUID uuid, long latent, Lock lock, List<String> known, boolean tome) {
	}

	private static final Codec<Lock> LOCK_CODEC = Codec.STRING.comapFlatMap(TransmutationState::lock, lock -> lock.name().toLowerCase(Locale.ROOT));
	private static final Codec<SavedPlayer> PLAYER_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.CODEC.fieldOf("uuid").forGetter(SavedPlayer::uuid),
			ExtraCodecs.NON_NEGATIVE_LONG.fieldOf("latent").forGetter(SavedPlayer::latent),
			LOCK_CODEC.fieldOf("lock").forGetter(SavedPlayer::lock),
			Codec.STRING.listOf().fieldOf("known").forGetter(SavedPlayer::known),
			Codec.BOOL.fieldOf("tome").forGetter(SavedPlayer::tome)).apply(instance, SavedPlayer::new));
	private static final Codec<TransmutationState> CODEC = PLAYER_CODEC.listOf().fieldOf("players").codec()
			.xmap(TransmutationState::decode, TransmutationState::encode);

	/** The saved type; it has no data fixer, as {@code EnderStorageState.TYPE}. */
	public static final SavedDataType<TransmutationState> TYPE = new SavedDataType<>(GoodOldTimes.id("ee2_transmutation"),
			TransmutationState::new, CODEC, null);

	/** In order, so the saved file is stable. */
	private final Map<UUID, Entry> players = new TreeMap<>();

	/** The state of one player; {@link #keep} is the only way to change it. */
	public final class Entry {
		private long latent;
		private Lock lock = Lock.NONE;
		private Set<String> known = Set.of();
		private boolean tomeRead;

		private Entry() {
		}

		/** Energy that belongs to no item on the tablet. */
		public long latent() {
			return latent;
		}

		public Lock lock() {
			return lock;
		}

		/** The ids learned one by one, without what the tome teaches. */
		public Set<String> known() {
			return known;
		}

		public boolean tomeRead() {
			return tomeRead;
		}

		/** Puts the state on a grid that knows nothing yet. */
		public void restore(TransmutationGrid grid) {
			grid.setLatent(latent);
			grid.setLock(lock);
			known.forEach(grid::learn);
			grid.setTomeRead(tomeRead);
		}

		/** Takes the state from the grid; its slots are not kept. */
		public void keep(TransmutationGrid grid) {
			latent = grid.latent();
			lock = grid.lock();
			known = grid.known();
			tomeRead = grid.tomeRead();
			setDirty();
		}
	}

	/** The store of the world {@code server} runs. */
	public static TransmutationState of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	/** The state of a player, empty the first time it is asked for. */
	public Entry entry(UUID player) {
		return players.computeIfAbsent(player, uuid -> new Entry());
	}

	private static DataResult<Lock> lock(String name) {
		for (Lock lock : Lock.values()) {
			if (lock.name().toLowerCase(Locale.ROOT).equals(name)) {
				return DataResult.success(lock);
			}
		}
		return DataResult.error(() -> "not a lock of the transmutation tablet: " + name);
	}

	private static boolean isItem(String id) {
		Identifier parsed = Identifier.tryParse(id);
		return parsed != null && BuiltInRegistries.ITEM.containsKey(parsed);
	}

	private static TransmutationState decode(List<SavedPlayer> saved) {
		TransmutationState state = new TransmutationState();
		for (SavedPlayer player : saved) {
			Entry entry = state.entry(player.uuid());
			entry.latent = player.latent();
			entry.lock = player.lock();
			entry.known = Set.copyOf(player.known().stream().filter(TransmutationState::isItem).toList());
			entry.tomeRead = player.tome();
		}
		return state;
	}

	private List<SavedPlayer> encode() {
		List<SavedPlayer> saved = new ArrayList<>();
		players.forEach((uuid, entry) -> saved.add(new SavedPlayer(uuid, entry.latent, entry.lock,
				List.copyOf(new TreeSet<>(entry.known)), entry.tomeRead)));
		return saved;
	}
}
