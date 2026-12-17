package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PortalGunGear;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the gun pedestal and the fall boots. Called from {@link PortalGunData#addProviders}. */
final class PortalGunGearData {
	private PortalGunGearData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
		pack.addProvider(EquipmentAssets::new);
	}

	private static ResourceKey<Recipe<?>> key(String id) {
		return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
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
					shaped(RecipeCategory.REDSTONE, PortalGunGear.PEDESTAL_ITEM)
							.pattern(" X ").pattern(" # ").pattern("#R#")
							.define('#', Items.IRON_INGOT)
							.define('R', Items.REDSTONE)
							.define('X', Items.OBSIDIAN)
							.unlockedBy("has_redstone", has(Items.REDSTONE))
							.save(output, key("portal_gun_pedestal"));
					shaped(RecipeCategory.COMBAT, PortalGunGear.FALL_BOOT)
							.pattern("# #").pattern("#O#").pattern("#O#")
							.define('#', Items.IRON_INGOT)
							.define('O', Items.OBSIDIAN)
							.unlockedBy("has_obsidian", has(Items.OBSIDIAN))
							.save(output, key("fall_boot"));
					shapeless(RecipeCategory.COMBAT, PortalGunGear.FALL_BOOTS)
							.requires(PortalGunGear.FALL_BOOT, 2)
							.unlockedBy("has_fall_boot", has(PortalGunGear.FALL_BOOT))
							.save(output, key("fall_boots"));
					shapeless(RecipeCategory.COMBAT, PortalGunGear.FALL_BOOT, 2)
							.requires(PortalGunGear.FALL_BOOTS)
							.unlockedBy("has_fall_boots", has(PortalGunGear.FALL_BOOTS))
							.save(output, key("fall_boot_from_fall_boots"));
				}
			};
		}

		@Override
		public String getName() {
			return "Portal Gun gear recipes";
		}
	}

	/** The worn look of the fall boots, {@code textures/entity/equipment/humanoid/fall_boots.png}; the game's own provider writes only the game's looks. */
	static final class EquipmentAssets implements DataProvider {
		private final PackOutput.PathProvider paths;

		EquipmentAssets(FabricPackOutput output) {
			this.paths = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "equipment");
		}

		@Override
		public CompletableFuture<?> run(CachedOutput cache) {
			Identifier id = PortalGunGear.FALL_BOOTS_ASSET.identifier();
			EquipmentClientInfo look = EquipmentClientInfo.builder()
					.addLayers(EquipmentClientInfo.LayerType.HUMANOID, new EquipmentClientInfo.Layer(id))
					.build();
			return DataProvider.saveAll(cache, EquipmentClientInfo.CODEC, paths, Map.of(id, look));
		}

		@Override
		public String getName() {
			return "Portal Gun gear equipment assets";
		}
	}

	/** Every item of the area is flat, textured by {@code item/<id>}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : List.of(PortalGunGear.PEDESTAL_ITEM, PortalGunGear.FALL_BOOT, PortalGunGear.FALL_BOOTS)) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "Portal Gun gear models";
		}
	}
}
