package com.goodoldtimes.client.datagen;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.equipment.EquipmentAsset;

/**
 * Data of the IndustrialCraft 2 armour: models, worn looks and recipes; called from {@link Ic2Data#addProviders}.
 */
final class Ic2ArmorData {
	private Ic2ArmorData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(EquipmentAssets::new);
	}

	/**
	 * The worn looks, {@code assets/good-old-times/equipment/<asset>.json}: the body layer reads
	 * {@code textures/entity/equipment/humanoid/<asset>.png}, the leggings layer (only for a look
	 * that has leggings) {@code humanoid_leggings/<asset>.png}. The game's own provider writes only
	 * the game's looks.
	 */
	static final class EquipmentAssets implements DataProvider {
		private final PackOutput.PathProvider paths;

		EquipmentAssets(FabricPackOutput output) {
			this.paths = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "equipment");
		}

		@Override
		public CompletableFuture<?> run(CachedOutput cache) {
			Map<Identifier, EquipmentClientInfo> assets = new LinkedHashMap<>();
			look(assets, Ic2Armor.BRONZE_ASSET, true);
			look(assets, Ic2Armor.COMPOSITE_ASSET, false);
			look(assets, Ic2Armor.RUBBER_ASSET, false);
			return DataProvider.saveAll(cache, EquipmentClientInfo.CODEC, paths, assets);
		}

		private static void look(Map<Identifier, EquipmentClientInfo> assets, ResourceKey<EquipmentAsset> asset, boolean leggings) {
			Identifier id = asset.identifier();
			EquipmentClientInfo.Builder builder = EquipmentClientInfo.builder()
					.addLayers(EquipmentClientInfo.LayerType.HUMANOID, new EquipmentClientInfo.Layer(id));
			if (leggings) {
				builder.addLayers(EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS, new EquipmentClientInfo.Layer(id));
			}
			assets.put(id, builder.build());
		}

		@Override
		public String getName() {
			return "IC2 armor equipment assets";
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
			for (Item item : Ic2Armor.items()) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "IC2 armor models";
		}
	}

	/**
	 * The recipes of {@code docs/modpack/industrialcraft-2-armaduras.md} § Receitas. The iridium
	 * plate's shape with the industrial diamond is not written: the item does not exist.
	 */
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
					shaped(RecipeCategory.MISC, Ic2Armor.IRIDIUM_PLATE)
							.pattern("IAI").pattern("ADA").pattern("IAI")
							.define('I', Ic2Materials.IRIDIUM_ORE).define('A', Ic2Materials.ADVANCED_ALLOY).define('D', ConventionalItemTags.DIAMOND_GEMS)
							.unlockedBy("has_iridium_ore", has(Ic2Materials.IRIDIUM_ORE)).save(output, key("iridium_plate"));

					bronze(Ic2Armor.BRONZE_HELMET, "BBB", "B B");
					bronze(Ic2Armor.BRONZE_CHESTPLATE, "B B", "BBB", "BBB");
					bronze(Ic2Armor.BRONZE_LEGGINGS, "BBB", "B B", "B B");
					bronze(Ic2Armor.BRONZE_BOOTS, "B B", "B B");
					compositeVest("composite_vest", "A A", "ALA", "AIA");
					compositeVest("composite_vest_alt", "A A", "AIA", "ALA");
					shaped(RecipeCategory.COMBAT, Ic2Armor.RUBBER_BOOTS).pattern("R R").pattern("R R").pattern("RWR")
							.define('R', Ic2Resources.RUBBER).define('W', ItemTags.WOOL)
							.unlockedBy("has_rubber", has(Ic2Resources.RUBBER)).save(output, key("rubber_boots"));
				}

				private void bronze(Item result, String... rows) {
					ShapedRecipeBuilder builder = shaped(RecipeCategory.COMBAT, result);
					for (String row : rows) {
						builder.pattern(row);
					}
					builder.define('B', CoreTags.BRONZE_INGOTS).unlockedBy("has_bronze_ingot", has(CoreTags.BRONZE_INGOTS))
							.save(output, key(BuiltInRegistries.ITEM.getKey(result).getPath()));
				}

				/** A leather ({@code L}) and an iron ({@code I}) chestplate in advanced alloy ({@code A}). */
				private void compositeVest(String name, String... rows) {
					ShapedRecipeBuilder builder = shaped(RecipeCategory.COMBAT, Ic2Armor.COMPOSITE_VEST);
					for (String row : rows) {
						builder.pattern(row);
					}
					builder.define('A', Ic2Materials.ADVANCED_ALLOY).define('L', Items.LEATHER_CHESTPLATE).define('I', Items.IRON_CHESTPLATE)
							.unlockedBy("has_advanced_alloy", has(Ic2Materials.ADVANCED_ALLOY)).save(output, key(name));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String name) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(name));
		}

		@Override
		public String getName() {
			return "IC2 armor recipes";
		}
	}
}
