package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.AlchemyBagItem;
import com.goodoldtimes.ee2.Ee2Bag;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Materials;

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
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the alchemy bags of Equivalent Exchange 2 (tag, recipes and models) and the model of the loot ball. */
final class Ee2BagData {
	/** Every alchemy bag. */
	private static final TagKey<Item> ALCHEMY_BAGS = TagKey.create(Registries.ITEM, GoodOldTimes.id("ee2/alchemy_bags"));

	private Ee2BagData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(ALCHEMY_BAGS, Ee2Bag.DYE_ALCHEMY_BAG.toArray(Item[]::new));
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
					for (AlchemyBagItem bag : Ee2Bag.DYE_ALCHEMY_BAG) {
						String id = bag.colour().getName() + "_alchemy_bag";
						shaped(RecipeCategory.MISC, bag).pattern("HHH").pattern("WCW").pattern("WWW")
								.define('H', Ee2Materials.HIGH_COVALENCE_DUST)
								.define('W', Items.WOOL.pick(bag.colour()))
								.define('C', Ee2Chest.ALCHEMICAL_CHEST_ITEM)
								.unlockedBy("has_high_covalence_dust", has(Ee2Materials.HIGH_COVALENCE_DUST))
								.save(output, key(id));
						shapeless(RecipeCategory.MISC, bag)
								.requires(ALCHEMY_BAGS)
								.requires(Items.DYE.pick(bag.colour()))
								.unlockedBy("has_alchemy_bag", has(ALCHEMY_BAGS))
								.save(output, key(id + "_dyed"));
					}
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 alchemy bags recipes";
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
			for (AlchemyBagItem bag : Ee2Bag.DYE_ALCHEMY_BAG) {
				generators.generateFlatItem(bag, ModelTemplates.FLAT_ITEM);
			}
			generators.generateFlatItem(Ee2Bag.LOOT_BALL, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 alchemy bags models";
		}
	}
}
