package com.goodoldtimes.forestry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.BackpackItem.Kind;
import com.goodoldtimes.forestry.storage.BackpackRule;
import com.goodoldtimes.forestry.storage.BackpackRule.Mode;
import com.goodoldtimes.forestry.storage.ResupplyRule;
import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Registration of the six backpacks in two tiers and the apiarist's bag, with the components of their stacks. */
public final class ForestryBackpacks {
	private static final Codec<Mode> MODE_CODEC = Codec.stringResolver(ForestryBackpacks::id, ForestryBackpacks::mode);
	/** The mode of a backpack, {@code good-old-times:backpack_mode}: the lower-case name of a {@link Mode}. Saved and sent. */
	public static final DataComponentType<Mode> MODE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("backpack_mode"), DataComponentType.<Mode>builder()
					.persistent(MODE_CODEC)
					.networkSynchronized(ByteBufCodecs.idMapper(index -> Mode.values()[index], Mode::ordinal))
					.build());
	/** The counter of {@link ResupplyRule}, {@code good-old-times:backpack_resupply}; only on a backpack in {@link Mode#RESUPPLY}. Saved and sent. */
	public static final DataComponentType<Integer> RESUPPLY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("backpack_resupply"), DataComponentType.<Integer>builder()
					.persistent(Codec.intRange(ResupplyRule.START, ResupplyRule.READY))
					.networkSynchronized(ByteBufCodecs.VAR_INT)
					.build());
	/** The machines of Forestry the apiarist's bag trades with, {@code good-old-times:apiarist_bag_targets}. */
	public static final TagKey<Block> APIARIST_BAG_TARGETS = TagKey.create(Registries.BLOCK, GoodOldTimes.id("apiarist_bag_targets"));

	public static final BackpackItem MINER_BACKPACK = CoreItems.register("miner_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.MINER, BackpackItem.TIER_1_SLOTS), new Item.Properties());
	public static final BackpackItem DIGGER_BACKPACK = CoreItems.register("digger_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.DIGGER, BackpackItem.TIER_1_SLOTS), new Item.Properties());
	public static final BackpackItem FORESTER_BACKPACK = CoreItems.register("forester_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.FORESTER, BackpackItem.TIER_1_SLOTS), new Item.Properties());
	public static final BackpackItem HUNTER_BACKPACK = CoreItems.register("hunter_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.HUNTER, BackpackItem.TIER_1_SLOTS), new Item.Properties());
	public static final BackpackItem ADVENTURER_BACKPACK = CoreItems.register("adventurer_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.ADVENTURER, BackpackItem.TIER_1_SLOTS), new Item.Properties());
	public static final BackpackItem BUILDER_BACKPACK = CoreItems.register("builder_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.BUILDER, BackpackItem.TIER_1_SLOTS), new Item.Properties());
	public static final BackpackItem WOVEN_MINER_BACKPACK = CoreItems.register("woven_miner_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.MINER, BackpackItem.TIER_2_SLOTS), new Item.Properties());
	public static final BackpackItem WOVEN_DIGGER_BACKPACK = CoreItems.register("woven_digger_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.DIGGER, BackpackItem.TIER_2_SLOTS), new Item.Properties());
	public static final BackpackItem WOVEN_FORESTER_BACKPACK = CoreItems.register("woven_forester_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.FORESTER, BackpackItem.TIER_2_SLOTS), new Item.Properties());
	public static final BackpackItem WOVEN_HUNTER_BACKPACK = CoreItems.register("woven_hunter_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.HUNTER, BackpackItem.TIER_2_SLOTS), new Item.Properties());
	public static final BackpackItem WOVEN_ADVENTURER_BACKPACK = CoreItems.register("woven_adventurer_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.ADVENTURER, BackpackItem.TIER_2_SLOTS), new Item.Properties());
	public static final BackpackItem WOVEN_BUILDER_BACKPACK = CoreItems.register("woven_builder_backpack",
			properties -> new BackpackItem(properties, BackpackItem.Kind.BUILDER, BackpackItem.TIER_2_SLOTS), new Item.Properties());
	public static final BackpackItem APIARIST_BAG = CoreItems.register("apiarist_bag",
			properties -> new BackpackItem(properties, BackpackItem.Kind.APIARIST, BackpackItem.APIARIST_SLOTS), new Item.Properties());

	/** The screen of all of them, {@code good-old-times:backpack}. */
	public static final ExtendedMenuType<BackpackMenu, BackpackMenu.Opening> MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("backpack"), new ExtendedMenuType<>(BackpackMenu::client, BackpackMenu.Opening.STREAM_CODEC));

	/** Every item of this class, in the order of the creative tab. */
	public static final List<BackpackItem> ALL = List.of(MINER_BACKPACK, DIGGER_BACKPACK, FORESTER_BACKPACK, HUNTER_BACKPACK,
			ADVENTURER_BACKPACK, BUILDER_BACKPACK, WOVEN_MINER_BACKPACK, WOVEN_DIGGER_BACKPACK, WOVEN_FORESTER_BACKPACK,
			WOVEN_HUNTER_BACKPACK, WOVEN_ADVENTURER_BACKPACK, WOVEN_BUILDER_BACKPACK, APIARIST_BAG);

	/** The slots of a player a backpack works from. */
	private static final int CARRIED_SLOTS = Inventory.INVENTORY_SIZE;
	/** Those and the armor: the stacks a pickup or a backpack tops off. */
	private static final int PLAYER_SLOTS = CARRIED_SLOTS + 4;

	private ForestryBackpacks() {
	}

	/** The name of a mode in the saved stack, the models and the lang keys. */
	public static String id(Mode mode) {
		return mode.name().toLowerCase(Locale.ROOT);
	}

	/** The mode of that name, or null. */
	private static @Nullable Mode mode(String id) {
		return Arrays.stream(Mode.values()).filter(mode -> id(mode).equals(id)).findFirst().orElse(null);
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, ALL.toArray(BackpackItem[]::new));
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(ForestryBackpacks::tickResupply));
	}

	/**
	 * A player picks {@code stack} up: tops off the player's stacks and fills the backpacks that take it, and
	 * returns how many are left for the game. The stack itself is not changed.
	 */
	public static int onPickup(ServerPlayer player, ItemStack stack) {
		ForestryBeeAdvancements.onPickup(player, stack);
		int left = offer(player, stack, stack.getCount(), List.of(Kind.APIARIST),
				openKind(player) == Kind.APIARIST || player.containerMenu instanceof ApiaristChestMenu);
		return left == 0 ? 0 : offer(player, stack, left, Kind.BACKPACKS, isBackpackOpen(player));
	}

	private static int offer(ServerPlayer player, ItemStack stack, int count, List<Kind> kinds, boolean screenOpen) {
		List<Kind> accepting = kinds.stream().filter(kind -> kind.accepts(stack)).toList();
		if (screenOpen || accepting.isEmpty()) {
			return count;
		}
		BackpackContents.Names names = new BackpackContents.Names();
		List<BackpackContents> backpacks = carried(player, accepting).stream().map(backpack -> new BackpackContents(backpack, names)).toList();
		int left = BackpackRule.pickUp(names.stack(stack.copyWithCount(count)), names.slots(player.getInventory(), PLAYER_SLOTS),
				backpacks.stream().map(BackpackContents::pack).toList(), false);
		backpacks.forEach(BackpackContents::save);
		return left;
	}

	/** One tick of the backpacks of a player that refill the player's stacks. */
	public static void tickResupply(ServerPlayer player) {
		Inventory inventory = player.getInventory();
		// 0 until the player first moves an item in a screen: the count is not saved and only grows
		if (inventory.getTimesChanged() == 0 || isBackpackOpen(player)) {
			return;
		}
		for (ItemStack backpack : carried(player, Kind.BACKPACKS)) {
			if (BackpackItem.mode(backpack) != Mode.RESUPPLY) {
				continue;
			}
			BackpackContents.Names names = new BackpackContents.Names();
			BackpackContents contents = new BackpackContents(backpack, names);
			int counter = backpack.getOrDefault(RESUPPLY, ResupplyRule.START);
			int next = ResupplyRule.tick(counter, names.slots(inventory, PLAYER_SLOTS), contents.pack());
			if (next != counter) {
				backpack.set(RESUPPLY, next);
			}
			contents.save();
		}
	}

	/** The backpacks of these kinds a player carries: by kind, then by slot, both tiers together. */
	private static List<ItemStack> carried(ServerPlayer player, List<Kind> kinds) {
		List<ItemStack> backpacks = new ArrayList<>();
		for (Kind kind : kinds) {
			for (int slot = 0; slot < CARRIED_SLOTS; slot++) {
				ItemStack stack = player.getInventory().getItem(slot);
				if (stack.getItem() instanceof BackpackItem backpack && backpack.kind() == kind) {
					backpacks.add(stack);
				}
			}
		}
		return backpacks;
	}

	/** The kind of the backpack whose screen a player has open, or null. */
	private static @Nullable Kind openKind(ServerPlayer player) {
		return player.containerMenu instanceof BackpackMenu menu ? menu.type().kind() : null;
	}

	/** Whether the open screen is of one of the six kinds; the apiarist's bag does not count. */
	private static boolean isBackpackOpen(ServerPlayer player) {
		Kind open = openKind(player);
		return open != null && open != Kind.APIARIST;
	}
}
