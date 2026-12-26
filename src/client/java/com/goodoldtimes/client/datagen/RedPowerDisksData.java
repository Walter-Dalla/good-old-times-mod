package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerDisks;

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
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower disks: tags, recipes, loot and models of the plain blocks and items of {@link RedPowerDisks}. */
final class RedPowerDisksData {
	private RedPowerDisksData() {
	}

	private static TagKey<Item> itemTag(String id) {
		return TagKey.create(Registries.ITEM, Identifier.parse(id));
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
					shaped(RecipeCategory.MISC, RedPowerDisks.FLOPPY_DISK, 1).pattern("WWW").pattern("W W").pattern("WIW")
							.define('I', Items.IRON_INGOT)
							.define('W', itemTag("minecraft:planks"))
							.unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
							.save(output, key("floppy_disk"));
					shapeless(RecipeCategory.MISC, RedPowerDisks.FORTH_BOOT_DISK, 1)
							.requires(RedPowerDisks.FLOPPY_DISK)
							.requires(Items.REDSTONE)
							.unlockedBy("has_floppy_disk", has(RedPowerDisks.FLOPPY_DISK))
							.save(output, key("forth_boot_disk"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower disks recipes";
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
			generators.generateFlatItem(RedPowerDisks.FLOPPY_DISK, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerDisks.FORTH_BOOT_DISK, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "RedPower disks models";
		}
	}
}
