package com.goodoldtimes.core;

import java.util.ArrayList;
import java.util.List;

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
 * The mod's single creative tab, {@code good-old-times:main}. Other packages list their
 * items with {@link #add(ItemLike...)} during initialization; the tab shows them in that order.
 */
public final class CoreCreativeTab {
	public static final ResourceKey<CreativeModeTab> KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, GoodOldTimes.id("main"));
	public static final String TITLE_KEY = "itemGroup.good-old-times.main";

	private static final List<ItemLike> ENTRIES = new ArrayList<>();

	private CoreCreativeTab() {
	}

	/** Appends items to the tab, after the ones already added. */
	public static void add(ItemLike... items) {
		ENTRIES.addAll(List.of(items));
	}

	static void register() {
		add(CoreItems.SILVER_INGOT, CoreItems.TIN_ORE, CoreItems.TIN_BLOCK, CoreItems.TIN_INGOT, CoreItems.BRONZE_INGOT);
		CreativeModeTab tab = FabricCreativeModeTab.builder()
				.title(Component.translatable(TITLE_KEY))
				.icon(() -> new ItemStack(CoreItems.SILVER_INGOT))
				.displayItems((parameters, output) -> ENTRIES.forEach(output::accept))
				.build();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, KEY, tab);
	}
}
