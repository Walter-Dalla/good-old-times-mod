package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.WirelessItems;
import com.goodoldtimes.wirelessredstone.WirelessSniffers;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

/** Data of the sniffers of {@link WirelessSniffers}: recipes and flat models. */
final class WirelessSniffersData {
	private WirelessSniffersData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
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
					sniffer(WirelessSniffers.WIRELESS_SNIFFER, WirelessItems.RECEIVER_DISH, WirelessItems.WIRELESS_TRANSCEIVER,
							"wireless_transceiver", "wireless_sniffer");
					sniffer(WirelessSniffers.PRIVATE_SNIFFER, WirelessItems.BLAZE_RECEIVER_DISH, WirelessItems.BLAZE_TRANSCEIVER,
							"blaze_transceiver", "private_sniffer");
				}

				/** {@code transceiverId} names the criterion. */
				private void sniffer(ItemLike made, ItemLike dish, ItemLike transceiver, String transceiverId, String id) {
					shaped(RecipeCategory.MISC, made).pattern("dtd").pattern("rBr").pattern("SSS")
							.define('d', dish).define('t', transceiver).define('r', Items.REDSTONE).define('B', Items.STONE_BUTTON)
							.define('S', Items.STONE).unlockedBy("has_" + transceiverId, has(transceiver))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id)));
				}
			};
		}

		@Override
		public String getName() {
			return "Wireless Redstone sniffers recipes";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(WirelessSniffers.WIRELESS_SNIFFER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(WirelessSniffers.PRIVATE_SNIFFER, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Wireless Redstone sniffers models";
		}
	}
}
