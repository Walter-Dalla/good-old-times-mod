package com.goodoldtimes.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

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
 * ({@link Tab}); none for the whole mod. Other packages list their items with {@link #add(Tab, ItemLike...)}
 * during initialization; a tab shows them in that order and takes its first one as icon.
 * {@link #addSearchOnly} lists stacks that only the search finds.
 */
public final class CoreCreativeTab {
	private static final Map<Tab, List<ItemLike>> TAB_ENTRIES = new EnumMap<>(Tab.class);
	private static final Map<Tab, List<Supplier<List<ItemStack>>>> SEARCH_ONLY = new EnumMap<>(Tab.class);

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
		REDPOWER_WIRING("redpower_wiring"),
		REDPOWER_LOGIC("redpower_logic"),
		REDPOWER_MACHINE("redpower_machine"),
		REDPOWER_CONTROL("redpower_control"),
		WIRELESS_REDSTONE("wireless_redstone"),
		ENDER_STORAGE("enderstorage"),
		PORTAL_GUN("portalgun"),
		MUSIC_BOX("musicbox"),
		EQUIVALENT_EXCHANGE("equivalentexchange");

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

	/**
	 * Adds stacks to the search of {@code tab} and not to its page, after its normal entries. The supplier is
	 * read each time the tab is built: an {@link ItemStack} cannot be built during initialization.
	 */
	public static void addSearchOnly(Tab tab, Supplier<List<ItemStack>> stacks) {
		searchOnly(tab).add(stacks);
	}

	/** The registry key of {@code tab}. */
	public static ResourceKey<CreativeModeTab> key(Tab tab) {
		return tab.key;
	}

	static void register() {
		// The shared metals, in the tab of each mod that had its own (docs/modpack/materiais.md).
		add(Tab.IC2, CoreItems.TIN_ORE, CoreItems.TIN_BLOCK, CoreItems.TIN_INGOT, CoreItems.BRONZE_INGOT);
		add(Tab.FORESTRY, CoreItems.TIN_ORE, CoreItems.TIN_INGOT, CoreItems.BRONZE_INGOT);
		add(Tab.REDPOWER_CORE, CoreItems.SILVER_INGOT, CoreItems.TIN_INGOT);
		add(Tab.REDPOWER_WORLD, CoreItems.TIN_ORE);
		for (Tab tab : Tab.values()) {
			register(tab.key, tab.titleKey, entries(tab), searchOnly(tab));
		}
	}

	private static List<ItemLike> entries(Tab tab) {
		return TAB_ENTRIES.computeIfAbsent(tab, unused -> new ArrayList<>());
	}

	private static List<Supplier<List<ItemStack>>> searchOnly(Tab tab) {
		return SEARCH_ONLY.computeIfAbsent(tab, unused -> new ArrayList<>());
	}

	/** Both lists are read when the tab is shown, so what is added later still appears. */
	private static void register(ResourceKey<CreativeModeTab> key, String titleKey, List<ItemLike> entries,
			List<Supplier<List<ItemStack>>> searchOnly) {
		CreativeModeTab tab = FabricCreativeModeTab.builder()
				.title(Component.translatable(titleKey))
				.icon(() -> entries.isEmpty() ? ItemStack.EMPTY : new ItemStack(entries.getFirst()))
				.displayItems((parameters, output) -> {
					entries.forEach(output::accept);
					searchOnly.forEach(stacks -> stacks.get()
							.forEach(stack -> output.accept(stack, CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY)));
				})
				.build();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, key, tab);
	}
}
