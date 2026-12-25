package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.WirelessPartItems;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Wireless Redstone parts: tags, recipes and loot of the plain blocks and items of {@link WirelessPartItems}. */
final class WirelessPartItemsData {
	private WirelessPartItemsData() {
	}

	private static TagKey<Item> itemTag(String id) {
		return TagKey.create(Registries.ITEM, Identifier.parse(id));
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
	}

	static final class Recipes extends FabricRecipeProvider {
		Recipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					shaped(RecipeCategory.MISC, WirelessPartItems.WIRELESS_TRANSMITTER, 1).pattern("t  ").pattern("s  ").pattern("fww")
							.define('t', modItem("wireless_transceiver"))
							.define('s', itemTag("c:rods/obsidian"))
							.define('f', modItem("stone_wafer"))
							.define('w', modItem("stone_wire"))
							.unlockedBy("has_wireless_transceiver", has(modItem("wireless_transceiver")))
							.save(output, key("wireless_transmitter"));
					shaped(RecipeCategory.MISC, WirelessPartItems.WIRELESS_RECEIVER, 1).pattern("t  ").pattern("s  ").pattern("fww")
							.define('t', modItem("receiver_dish"))
							.define('s', itemTag("c:rods/obsidian"))
							.define('f', modItem("stone_wafer"))
							.define('w', modItem("stone_wire"))
							.unlockedBy("has_receiver_dish", has(modItem("receiver_dish")))
							.save(output, key("wireless_receiver"));
					shaped(RecipeCategory.MISC, WirelessPartItems.WIRELESS_JAMMER, 1).pattern("t  ").pattern("s  ").pattern("fww")
							.define('t', modItem("blaze_transceiver"))
							.define('s', Items.BLAZE_ROD)
							.define('f', modItem("stone_wafer"))
							.define('w', modItem("stone_wire"))
							.unlockedBy("has_blaze_transceiver", has(modItem("blaze_transceiver")))
							.save(output, key("wireless_jammer"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Wireless Redstone parts recipes";
		}
	}
}
