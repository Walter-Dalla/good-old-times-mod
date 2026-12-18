package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PortalGunTurrets;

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
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the turrets. Called from {@link PortalGunData#addProviders}. */
final class PortalGunTurretsData {
	private PortalGunTurretsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
	}

	private static ResourceKey<Recipe<?>> key(String id) {
		return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
	}

	/** The guard turret from iron, redstone and obsidian; the furnace spoils a guard or a singing one into a faulty one. */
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
					shaped(RecipeCategory.REDSTONE, PortalGunTurrets.GUARD_TURRET)
							.pattern("###").pattern("#R#").pattern("X X")
							.define('#', Items.IRON_INGOT)
							.define('R', Items.REDSTONE)
							.define('X', Items.OBSIDIAN)
							.unlockedBy("has_redstone", has(Items.REDSTONE))
							.save(output, key("guard_turret"));
					smeltToFaulty(PortalGunTurrets.GUARD_TURRET, "guard_turret");
					smeltToFaulty(PortalGunTurrets.SINGING_TURRET, "singing_turret");
				}

				/** The original gives no experience for this smelting. */
				private void smeltToFaulty(Item turret, String name) {
					SimpleCookingRecipeBuilder.smelting(Ingredient.of(turret), RecipeCategory.REDSTONE, CookingBookCategory.MISC,
									PortalGunTurrets.FAULTY_TURRET, 0.0F, 200)
							.unlockedBy("has_" + name, has(turret))
							.save(output, key("faulty_turret_from_smelting_" + name));
				}
			};
		}

		@Override
		public String getName() {
			return "Portal Gun turrets recipes";
		}
	}

	/** The three items are flat, textured by {@code item/<id>}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : List.of(PortalGunTurrets.GUARD_TURRET, PortalGunTurrets.SINGING_TURRET, PortalGunTurrets.FAULTY_TURRET)) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "Portal Gun turrets models";
		}
	}
}
