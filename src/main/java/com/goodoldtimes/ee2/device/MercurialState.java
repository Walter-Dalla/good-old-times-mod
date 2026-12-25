package com.goodoldtimes.ee2.device;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import com.goodoldtimes.GoodOldTimes;

import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The two slots of each player's Mercurial Eyes, the same for every eye the player holds. One world-wide store, kept with
 * the overworld's saved data.
 *
 * <p>Saved form: {@code {eyes: [{uuid, star: {id, count, components}, target: {...}}]}}; an empty slot is left out, and so
 * is a player with both empty.
 */
public final class MercurialState extends SavedData {
	/** The slot of the Klein star that pays, and the one of the block to build. */
	public static final int STAR = 0;
	public static final int TARGET = 1;
	public static final int SLOTS = 2;

	private record SavedEye(UUID uuid, ItemStack star, ItemStack target) {
	}

	private static final Codec<SavedEye> EYE_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.CODEC.fieldOf("uuid").forGetter(SavedEye::uuid),
			ItemStack.CODEC.optionalFieldOf("star", ItemStack.EMPTY).forGetter(SavedEye::star),
			ItemStack.CODEC.optionalFieldOf("target", ItemStack.EMPTY).forGetter(SavedEye::target)).apply(instance, SavedEye::new));
	private static final Codec<MercurialState> CODEC = EYE_CODEC.listOf().fieldOf("eyes").codec()
			.xmap(MercurialState::decode, MercurialState::encode);

	/** The saved type; it has no data fixer, as {@code EnderStorageState.TYPE}. */
	public static final SavedDataType<MercurialState> TYPE = new SavedDataType<>(GoodOldTimes.id("ee2_mercurial_eye"),
			MercurialState::new, CODEC, null);

	/** In order, so the saved file is stable. */
	private final Map<UUID, Eye> eyes = new TreeMap<>();

	/** The slots of one player; every change is saved. */
	public final class Eye extends SimpleContainer {
		private Eye() {
			super(SLOTS);
		}

		@Override
		public void setChanged() {
			super.setChanged();
			setDirty();
		}

		/** The screen stays open wherever the player goes, also without the eye in the hand. */
		@Override
		public boolean stillValid(Player player) {
			return true;
		}
	}

	/** The store of the world {@code server} runs. */
	public static MercurialState of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	/** The slots of a player, always the same object while the store is loaded. */
	public Eye eye(UUID player) {
		return eyes.computeIfAbsent(player, uuid -> new Eye());
	}

	private static MercurialState decode(List<SavedEye> saved) {
		MercurialState state = new MercurialState();
		for (SavedEye entry : saved) {
			Eye eye = state.eye(entry.uuid());
			eye.items.set(STAR, entry.star());
			eye.items.set(TARGET, entry.target());
		}
		return state;
	}

	private List<SavedEye> encode() {
		List<SavedEye> saved = new ArrayList<>();
		eyes.forEach((uuid, eye) -> {
			if (!eye.isEmpty()) {
				saved.add(new SavedEye(uuid, eye.getItem(STAR), eye.getItem(TARGET)));
			}
		});
		return saved;
	}
}
