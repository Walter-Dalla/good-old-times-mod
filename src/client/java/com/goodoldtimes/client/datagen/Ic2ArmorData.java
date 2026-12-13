package com.goodoldtimes.client.datagen;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.generator.GeneratorKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.triggers.Criterion;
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
import net.minecraft.world.item.crafting.Ingredient;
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
			look(assets, Ic2Armor.NANO_ASSET, true);
			look(assets, Ic2Armor.BATPACK_ASSET, false);
			look(assets, Ic2Armor.LAPPACK_ASSET, false);
			look(assets, Ic2Armor.SOLAR_ASSET, false);
			look(assets, Ic2Armor.STATIC_ASSET, false);
			look(assets, Ic2Armor.JETPACK_ASSET, false);
			look(assets, Ic2Armor.ELECTRIC_JETPACK_ASSET, false);
			look(assets, Ic2Armor.QUANTUM_ASSET, true);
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
	 * The recipes of {@code docs/modpack/industrialcraft-2-armaduras.md} § Receitas: the nano and
	 * quantum suits, batpack, lappack and electric jetpack are electric shaped recipes, the others
	 * plain ones. The iridium plate's
	 * shape with the industrial diamond is not written: the item does not exist. The batpack's two
	 * 1.95b shapes (charged or empty RE battery) are one recipe, the battery being one id.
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

					// Electric results carry the summed charge of their electric ingredients.
					Ingredient carbonPlate = Ingredient.of(Ic2Materials.CARBON_PLATE);
					Ingredient crystal = Ingredient.of(Ic2ElectricItems.ENERGY_CRYSTAL);
					Criterion<?> hasCarbonPlate = has(Ic2Materials.CARBON_PLATE);
					ElectricRecipes.shaped(output, key("nano_helmet"), Ic2Armor.NANO_HELMET, 1, "CcC/CGC",
							Map.of('C', carbonPlate, 'c', crystal, 'G', tag(ConventionalItemTags.GLASS_BLOCKS_COLORLESS)), "has_carbon_plate", hasCarbonPlate);
					ElectricRecipes.shaped(output, key("nano_chestplate"), Ic2Armor.NANO_CHESTPLATE, 1, "C C/CcC/CCC",
							Map.of('C', carbonPlate, 'c', crystal), "has_carbon_plate", hasCarbonPlate);
					ElectricRecipes.shaped(output, key("nano_leggings"), Ic2Armor.NANO_LEGGINGS, 1, "CcC/C C/C C",
							Map.of('C', carbonPlate, 'c', crystal), "has_carbon_plate", hasCarbonPlate);
					ElectricRecipes.shaped(output, key("nano_boots"), Ic2Armor.NANO_BOOTS, 1, "C C/CcC",
							Map.of('C', carbonPlate, 'c', crystal), "has_carbon_plate", hasCarbonPlate);
					ElectricRecipes.shaped(output, key("batpack"), Ic2Armor.BATPACK, 1, "BCB/BTB/B B",
							Map.of('B', Ingredient.of(Ic2ElectricItems.RE_BATTERY), 'C', Ingredient.of(Ic2Materials.ELECTRONIC_CIRCUIT),
									'T', tag(CoreTags.TIN_INGOTS)),
							"has_re_battery", has(Ic2ElectricItems.RE_BATTERY));
					ElectricRecipes.shaped(output, key("lappack"), Ic2Armor.LAPPACK, 1, "LAL/LBL/L L",
							Map.of('L', tag(ConventionalItemTags.STORAGE_BLOCKS_LAPIS), 'A', Ingredient.of(Ic2Materials.ADVANCED_CIRCUIT),
									'B', Ingredient.of(Ic2Armor.BATPACK)),
							"has_batpack", has(Ic2Armor.BATPACK));

					Item cable = Ic2.cableItem(CableType.COPPER_CABLE);
					Item solarPanel = Ic2Generators.item(GeneratorKind.SOLAR_PANEL);
					plain("solar_helmet", Ic2Armor.SOLAR_HELMET, Map.of('I', tag(ConventionalItemTags.IRON_INGOTS), 'S', Ingredient.of(solarPanel),
							'C', Ingredient.of(cable)), "III", "ISI", "CCC");
					plain("solar_helmet_alt", Ic2Armor.SOLAR_HELMET, Map.of('H', Ingredient.of(Items.IRON_HELMET), 'S', Ingredient.of(solarPanel),
							'C', Ingredient.of(cable)), " H ", " S ", "CCC");
					plain("static_boots", Ic2Armor.STATIC_BOOTS, Map.of('I', tag(ConventionalItemTags.IRON_INGOTS), 'S', tag(ItemTags.WOOL),
							'C', Ingredient.of(cable)), "I I", "ISI", "CCC");
					plain("static_boots_alt", Ic2Armor.STATIC_BOOTS, Map.of('H', Ingredient.of(Items.IRON_BOOTS), 'S', tag(ItemTags.WOOL),
							'C', Ingredient.of(cable)), " H ", " S ", "CCC");

					shaped(RecipeCategory.MISC, Ic2Armor.FUEL_CAN).pattern(" TT").pattern("T T").pattern("TTT")
							.define('T', CoreTags.TIN_INGOTS).unlockedBy("has_tin_ingot", has(CoreTags.TIN_INGOTS)).save(output, key("fuel_can"));
					shaped(RecipeCategory.COMBAT, Ic2Armor.JETPACK).pattern("ICI").pattern("IFI").pattern("R R")
							.define('I', Ic2MaterialsData.REFINED_IRON_INGOTS).define('C', Ic2Materials.ELECTRONIC_CIRCUIT)
							.define('F', Ic2Armor.FUEL_CAN).define('R', ConventionalItemTags.REDSTONE_DUSTS)
							.unlockedBy("has_fuel_can", has(Ic2Armor.FUEL_CAN)).save(output, key("jetpack"));
					Ingredient glowstone = tag(ConventionalItemTags.GLOWSTONE_DUSTS);
					ElectricRecipes.shaped(output, key("electric_jetpack"), Ic2Armor.ELECTRIC_JETPACK, 1, "ICI/IBI/G G",
							Map.of('I', tag(Ic2MaterialsData.REFINED_IRON_INGOTS), 'C', Ingredient.of(Ic2Materials.ADVANCED_CIRCUIT),
									'B', Ingredient.of(Ic2.storageItem(StorageTier.BATBOX)), 'G', glowstone),
							"has_advanced_circuit", has(Ic2Materials.ADVANCED_CIRCUIT));

					Ingredient iridium = Ingredient.of(Ic2Armor.IRIDIUM_PLATE);
					Ingredient lapotron = Ingredient.of(Ic2ElectricItems.LAPOTRON_CRYSTAL);
					Criterion<?> hasIridium = has(Ic2Armor.IRIDIUM_PLATE);
					ElectricRecipes.shaped(output, key("quantum_helmet"), Ic2Armor.QUANTUM_HELMET, 1, " n /ILI/CGC",
							Map.of('n', Ingredient.of(Ic2Armor.NANO_HELMET), 'I', iridium, 'L', lapotron,
									'C', Ingredient.of(Ic2Materials.ADVANCED_CIRCUIT), 'G', Ingredient.of(Ic2Construction.REINFORCED_GLASS_ITEM)),
							"has_iridium_plate", hasIridium);
					ElectricRecipes.shaped(output, key("quantum_chestplate"), Ic2Armor.QUANTUM_CHESTPLATE, 1, "AnA/ILI/IAI",
							Map.of('n', Ingredient.of(Ic2Armor.NANO_CHESTPLATE), 'I', iridium, 'L', lapotron, 'A', Ingredient.of(Ic2Materials.ADVANCED_ALLOY)),
							"has_iridium_plate", hasIridium);
					ElectricRecipes.shaped(output, key("quantum_leggings"), Ic2Armor.QUANTUM_LEGGINGS, 1, "MLM/InI/G G",
							Map.of('M', Ingredient.of(Ic2Materials.MACHINE_BLOCK_ITEM), 'L', lapotron, 'I', iridium,
									'n', Ingredient.of(Ic2Armor.NANO_LEGGINGS), 'G', glowstone),
							"has_iridium_plate", hasIridium);
					ElectricRecipes.shaped(output, key("quantum_boots"), Ic2Armor.QUANTUM_BOOTS, 1, "InI/RLR",
							Map.of('I', iridium, 'n', Ingredient.of(Ic2Armor.NANO_BOOTS), 'R', Ingredient.of(Ic2Armor.RUBBER_BOOTS), 'L', lapotron),
							"has_iridium_plate", hasIridium);
				}

				private void plain(String name, Item result, Map<Character, Ingredient> key, String... rows) {
					ShapedRecipeBuilder builder = shaped(RecipeCategory.COMBAT, result);
					for (String row : rows) {
						builder.pattern(row);
					}
					key.forEach(builder::define);
					builder.unlockedBy("has_copper_cable", has(Ic2.cableItem(CableType.COPPER_CABLE))).save(output, key(name));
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
