package com.goodoldtimes.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * The creative tabs: one for each 1.2.5 mod, or module of a mod, that items here come from
 * ({@link Tab}). Other packages list their items with {@link #add(Tab, ItemLike...)} during
 * initialization; a tab shows them in that order and takes its first one as icon.
 */
public final class CoreCreativeTab {
	/** The old tab of the whole mod, {@code good-old-times:main}. */
	@Deprecated
	public static final ResourceKey<CreativeModeTab> KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, GoodOldTimes.id("main"));
	@Deprecated
	public static final String TITLE_KEY = "itemGroup.good-old-times.main";

	private static final List<ItemLike> ENTRIES = new ArrayList<>();
	private static final Map<Tab, List<ItemLike>> TAB_ENTRIES = new EnumMap<>(Tab.class);

	/** One tab per original mod or module, in the order they are registered. */
	public enum Tab {
		IRON_CHESTS("ironchests"),
		IC2("ic2"),
		ADVANCED_MACHINES("advancedmachines"),
		COMPACT_SOLARS("compactsolars"),
		BUILDCRAFT_CORE("buildcraft_core"),
		BUILDCRAFT_BUILDERS("buildcraft_builders"),
		BUILDCRAFT_ENERGY("buildcraft_energy"),
		BUILDCRAFT_FACTORY("buildcraft_factory"),
		BUILDCRAFT_TRANSPORT("buildcraft_transport"),
		BUILDCRAFT_SILICON("buildcraft_silicon"),
		LOGISTICS_PIPES("logisticspipes"),
		FORESTRY("forestry"),
		REDPOWER_CORE("redpower_core"),
		REDPOWER_WORLD("redpower_world"),
		REDPOWER_LIGHTING("redpower_lighting"),
		ENDER_STORAGE("enderstorage"),
		PORTAL_GUN("portalgun"),
		MUSIC_BOX("musicbox");

		private final ResourceKey<CreativeModeTab> key;
		private final String titleKey;

		Tab(String id) {
			this.key = ResourceKey.create(Registries.CREATIVE_MODE_TAB, GoodOldTimes.id(id));
			this.titleKey = "itemGroup.good-old-times." + id;
		}
	}

	private CoreCreativeTab() {
	}

	/** Appends items to {@code tab}, after the ones it already has; an item may be in several tabs. */
	public static void add(Tab tab, ItemLike... items) {
		entries(tab).addAll(List.of(items));
	}

	/** The registry key of {@code tab}. */
	public static ResourceKey<CreativeModeTab> key(Tab tab) {
		return tab.key;
	}

	/** Appends items to the old tab of the whole mod; new code calls {@link #add(Tab, ItemLike...)}. */
	@Deprecated
	public static void add(ItemLike... items) {
		ENTRIES.addAll(List.of(items));
	}

	static void register() {
		add(CoreItems.SILVER_INGOT, CoreItems.TIN_ORE, CoreItems.TIN_BLOCK, CoreItems.TIN_INGOT, CoreItems.BRONZE_INGOT);
		// The shared metals, in the tab of each mod that had its own (docs/modpack/materiais.md).
		add(Tab.IC2, CoreItems.TIN_ORE, CoreItems.TIN_BLOCK, CoreItems.TIN_INGOT, CoreItems.BRONZE_INGOT);
		add(Tab.FORESTRY, CoreItems.TIN_ORE, CoreItems.TIN_INGOT, CoreItems.BRONZE_INGOT);
		add(Tab.REDPOWER_CORE, CoreItems.SILVER_INGOT, CoreItems.TIN_INGOT);
		add(Tab.REDPOWER_WORLD, CoreItems.TIN_ORE);
		register(KEY, TITLE_KEY, ENTRIES);
		for (Tab tab : Tab.values()) {
			register(tab.key, tab.titleKey, entries(tab));
		}
	}

	private static List<ItemLike> entries(Tab tab) {
		return TAB_ENTRIES.computeIfAbsent(tab, unused -> new ArrayList<>());
	}

	/** {@code entries} is read when the tab is shown, so items added later still appear. */
	private static void register(ResourceKey<CreativeModeTab> key, String titleKey, List<ItemLike> entries) {
		CreativeModeTab tab = FabricCreativeModeTab.builder()
				.title(Component.translatable(titleKey))
				.icon(() -> entries.isEmpty() ? ItemStack.EMPTY : new ItemStack(entries.getFirst()))
				.displayItems((parameters, output) -> entries.forEach(output::accept))
				.build();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, key, tab);
	}
}
