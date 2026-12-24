package com.goodoldtimes.ee2;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.storage.RepairRule;
import com.goodoldtimes.ee2.storage.StorageAdapter;
import com.goodoldtimes.ee2.storage.StorageEffects;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The content of the alchemy bags ({@code docs/modpack/equivalent-exchange-2-armazenamento.md} § Bolsa alquímica).
 * It belongs to a player and a colour, not to the bag item: every bag of one colour a player carries shows the same
 * 104 slots. One world-wide store, kept with the overworld's saved data.
 *
 * <p>Saved form: {@code {bags: [{uuid, colour, items: [{Slot, id, count, components}]}]}}, the colour by the dye's name;
 * empty contents are not saved, and on read a slot outside the 104 is dropped.
 */
public final class AlchemyBagState extends SavedData {
	private record SavedBag(UUID uuid, DyeColor colour, List<ItemStackWithSlot> items) {
	}

	private static final Codec<SavedBag> BAG_CODEC = RecordCodecBuilder.create(instance -> instance.group(
			UUIDUtil.CODEC.fieldOf("uuid").forGetter(SavedBag::uuid),
			DyeColor.CODEC.fieldOf("colour").forGetter(SavedBag::colour),
			ItemStackWithSlot.CODEC.listOf().fieldOf("items").forGetter(SavedBag::items)).apply(instance, SavedBag::new));
	private static final Codec<AlchemyBagState> CODEC = BAG_CODEC.listOf().fieldOf("bags").codec()
			.xmap(AlchemyBagState::decode, AlchemyBagState::encode);

	/** The saved type; it has no data fixer, as {@code EnderStorageState.TYPE}. */
	public static final SavedDataType<AlchemyBagState> TYPE = new SavedDataType<>(GoodOldTimes.id("ee2_alchemy_bags"),
			AlchemyBagState::new, CODEC, null);

	/** In order, so the saved file is stable. */
	private final Map<UUID, Map<DyeColor, Bag>> players = new TreeMap<>();

	/** The store of the world {@code server} runs. */
	public static AlchemyBagState of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	/**
	 * The 104 slots of a player's bags of one colour, always the same object while the store is loaded: a change in
	 * it is saved.
	 */
	public Container container(UUID player, DyeColor colour) {
		return bag(player, colour);
	}

	/** The same content as {@link #container}, with what its items do. */
	Bag bag(UUID player, DyeColor colour) {
		return players.computeIfAbsent(player, uuid -> new EnumMap<>(DyeColor.class)).computeIfAbsent(colour, Bag::new);
	}

	private static AlchemyBagState decode(List<SavedBag> saved) {
		AlchemyBagState state = new AlchemyBagState();
		for (SavedBag entry : saved) {
			Bag bag = state.bag(entry.uuid(), entry.colour());
			for (ItemStackWithSlot item : entry.items()) {
				if (item.isValidInContainer(bag.getContainerSize())) {
					bag.items.set(item.slot(), item.stack());
				}
			}
		}
		return state;
	}

	private List<SavedBag> encode() {
		List<SavedBag> saved = new ArrayList<>();
		players.forEach((uuid, bags) -> bags.forEach((colour, bag) -> {
			List<ItemStackWithSlot> items = new ArrayList<>();
			for (int slot = 0; slot < bag.items.size(); slot++) {
				if (!bag.items.get(slot).isEmpty()) {
					items.add(new ItemStackWithSlot(slot, bag.items.get(slot)));
				}
			}
			if (!items.isEmpty()) {
				saved.add(new SavedBag(uuid, colour, items));
			}
		}));
		return saved;
	}

	/** One content. The effects and the repair counter are not saved: they start over when the store loads. */
	final class Bag implements Container {
		private final DyeColor colour;
		private final RepairRule repair = new RepairRule();
		private final NonNullList<ItemStack> items = NonNullList.withSize(AlchemicalStorageGeometry.SLOTS, ItemStack.EMPTY);
		private @Nullable StorageEffects effects;

		private Bag(DyeColor colour) {
			this.colour = colour;
		}

		StorageEffects effects() {
			if (effects == null) {
				effects = StorageAdapter.effects(this, items.size());
			}
			return effects;
		}

		RepairRule repair() {
			return repair;
		}

		@Override
		public int getContainerSize() {
			return items.size();
		}

		@Override
		public boolean isEmpty() {
			return items.stream().allMatch(ItemStack::isEmpty);
		}

		@Override
		public ItemStack getItem(int slot) {
			return items.get(slot);
		}

		@Override
		public ItemStack removeItem(int slot, int count) {
			ItemStack removed = ContainerHelper.removeItem(items, slot, count);
			if (!removed.isEmpty()) {
				setChanged();
			}
			return removed;
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			ItemStack removed = ContainerHelper.takeItem(items, slot);
			setChanged();
			return removed;
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			items.set(slot, stack);
			stack.limitSize(getMaxStackSize(stack));
			setChanged();
		}

		@Override
		public int getMaxStackSize() {
			return 64;
		}

		@Override
		public void setChanged() {
			setDirty();
			effects = StorageAdapter.effects(this, items.size());
		}

		/** Not a bag of its own colour: the player's last one would close the content behind it. */
		@Override
		public boolean canPlaceItem(int slot, ItemStack stack) {
			return !AlchemyBagItem.isOf(stack, colour);
		}

		/** Who may use it is the bag item's to say. */
		@Override
		public boolean stillValid(Player player) {
			return true;
		}

		/** Does nothing: the content outlives whoever shows it. */
		@Override
		public void clearContent() {
		}
	}
}
