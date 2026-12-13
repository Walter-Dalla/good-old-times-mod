package com.goodoldtimes.client.datagen;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.energy.CableType;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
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

/**
 * Data of the IndustrialCraft 2 tools: models, recipes and the game's tool tags of the bronze
 * tools; called from {@link Ic2Data#addProviders}.
 */
final class Ic2ToolsData {
	private Ic2ToolsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(ItemTags.PICKAXES, Ic2Tools.BRONZE_PICKAXE);
		CoreData.itemTag(ItemTags.AXES, Ic2Tools.BRONZE_AXE);
		CoreData.itemTag(ItemTags.SHOVELS, Ic2Tools.BRONZE_SHOVEL);
		CoreData.itemTag(ItemTags.SWORDS, Ic2Tools.BRONZE_SWORD);
		CoreData.itemTag(ItemTags.HOES, Ic2Tools.BRONZE_HOE);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** Each tool is held like the game's tools, textured by {@code item/<id>}, whatever its charge. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : Ic2Tools.items()) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_HANDHELD_ITEM);
			}
			for (Item item : Ic2Tools.bronzeTools()) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_HANDHELD_ITEM);
			}
			// The saber's model follows its on state: item/nano_saber_active while the component is there.
			Identifier off = generators.createFlatItemModel(Ic2Tools.NANO_SABER, ModelTemplates.FLAT_HANDHELD_ITEM);
			Identifier on = generators.createFlatItemModel(Ic2Tools.NANO_SABER, "_active", ModelTemplates.FLAT_HANDHELD_ITEM);
			generators.generateBooleanDispatch(Ic2Tools.NANO_SABER, ItemModelUtils.hasComponent(Ic2Tools.SABER_ACTIVE),
					ItemModelUtils.plainModel(on), ItemModelUtils.plainModel(off));
		}

		@Override
		public String getName() {
			return "IC2 tool models";
		}
	}

	/** The tool recipes of {@code docs/modpack/industrialcraft-2-ferramentas.md} § Receitas. */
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
					Ingredient iron = tag(Ic2MaterialsData.REFINED_IRON_INGOTS);
					Ingredient circuit = Ingredient.of(Ic2Materials.ELECTRONIC_CIRCUIT);
					Ingredient battery = Ingredient.of(Ic2ElectricItems.RE_BATTERY);
					electric(Ic2Tools.MINING_DRILL, " I /ICI/IBI", Map.of('I', iron, 'C', circuit, 'B', battery));
					electric(Ic2Tools.DIAMOND_DRILL, " D /DdD",
							Map.of('D', tag(ConventionalItemTags.DIAMOND_GEMS), 'd', Ingredient.of(Ic2Tools.MINING_DRILL)));
					electric(Ic2Tools.CHAINSAW, " II/ICI/BI ", Map.of('I', iron, 'C', circuit, 'B', battery));
					electric(Ic2Tools.ELECTRIC_HOE, "II / C / B ", Map.of('I', iron, 'C', circuit, 'B', battery));
					electric(Ic2Tools.ELECTRIC_TREETAP, "  W/ C /B  ", Map.of('W', Ingredient.of(Ic2Resources.TREETAP), 'C', circuit, 'B', battery));

					Ingredient glowstone = tag(ConventionalItemTags.GLOWSTONE_DUSTS);
					Ingredient cable = Ingredient.of(Ic2.cableItem(CableType.COPPER_CABLE));
					electric(Ic2Tools.NANO_SABER, "GA /GA /CcC", Map.of('G', glowstone, 'A', Ingredient.of(Ic2Materials.ADVANCED_ALLOY),
							'C', Ingredient.of(Ic2Materials.CARBON_PLATE), 'c', Ingredient.of(Ic2ElectricItems.ENERGY_CRYSTAL)));
					electric(Ic2Tools.OD_SCANNER, " G /CBC/ccc", Map.of('G', glowstone, 'C', circuit, 'B', battery, 'c', cable));
					Ingredient advanced = Ingredient.of(Ic2Materials.ADVANCED_CIRCUIT);
					electric(Ic2Tools.OV_SCANNER, " G /GCG/cSc", Map.of('G', glowstone, 'C', advanced, 'c', cable, 'S', Ingredient.of(Ic2Tools.OD_SCANNER)));
					// 1.95b's second shape takes a charged RE battery in the scanner's place; with one battery id, any charge.
					ElectricRecipes.shaped(output, key("ov_scanner_alt"), Ic2Tools.OV_SCANNER, 1, " G /GCG/cSc",
							Map.of('G', glowstone, 'C', advanced, 'c', cable, 'S', battery), "has_electronic_circuit", has(Ic2Materials.ELECTRONIC_CIRCUIT));
					electric(Ic2Tools.ELECTRIC_WRENCH, "  W/ C /B  ", Map.of('W', Ingredient.of(Ic2Tools.WRENCH), 'C', circuit, 'B', battery));
					shaped(RecipeCategory.TOOLS, Ic2Tools.EU_METER).pattern(" G ").pattern("cCc").pattern("c c")
							.define('G', ConventionalItemTags.GLOWSTONE_DUSTS).define('c', Ic2.cableItem(CableType.COPPER_CABLE))
							.define('C', Ic2Materials.ELECTRONIC_CIRCUIT)
							.unlockedBy("has_electronic_circuit", has(Ic2Materials.ELECTRONIC_CIRCUIT)).save(output, key(Ic2Tools.EU_METER));
					shaped(RecipeCategory.TOOLS, Ic2Tools.WRENCH).pattern("B B").pattern("BBB").pattern(" B ")
							.define('B', CoreTags.BRONZE_INGOTS)
							.unlockedBy("has_bronze_ingot", has(CoreTags.BRONZE_INGOTS)).save(output, key(Ic2Tools.WRENCH));
					shaped(RecipeCategory.TOOLS, Ic2Tools.CUTTER).pattern("A A").pattern(" A ").pattern("I I")
							.define('A', Ic2MaterialsData.REFINED_IRON_INGOTS).define('I', ConventionalItemTags.IRON_INGOTS)
							.unlockedBy("has_refined_iron", has(Ic2MaterialsData.REFINED_IRON_INGOTS)).save(output, key(Ic2Tools.CUTTER));

					bronze(Ic2Tools.BRONZE_PICKAXE, RecipeCategory.TOOLS, "BBB", " S ", " S ");
					bronze(Ic2Tools.BRONZE_AXE, RecipeCategory.TOOLS, "BB", "SB", "S ");
					bronze(Ic2Tools.BRONZE_SHOVEL, RecipeCategory.TOOLS, "B", "S", "S");
					bronze(Ic2Tools.BRONZE_SWORD, RecipeCategory.COMBAT, "B", "B", "S");
					bronze(Ic2Tools.BRONZE_HOE, RecipeCategory.TOOLS, "BB", "S ", "S ");
				}

				/** An electric tool, born with the summed charge of the electric ingredients; unlocked by the electronic circuit. */
				private void electric(Item result, String rows, Map<Character, Ingredient> key) {
					ElectricRecipes.shaped(output, key(result), result, 1, rows, key, "has_electronic_circuit", has(Ic2Materials.ELECTRONIC_CIRCUIT));
				}

				/** Bronze ingots ({@code B}) and sticks ({@code S}) in {@code rows}. */
				private void bronze(Item result, RecipeCategory category, String... rows) {
					ShapedRecipeBuilder builder = shaped(category, result);
					for (String row : rows) {
						builder.pattern(row);
					}
					builder.define('B', CoreTags.BRONZE_INGOTS).define('S', Items.STICK)
							.unlockedBy("has_bronze_ingot", has(CoreTags.BRONZE_INGOTS)).save(output, key(result));
				}
			};
		}

		/** The recipe saved under its result's id. */
		private static ResourceKey<Recipe<?>> key(Item result) {
			return key(BuiltInRegistries.ITEM.getKey(result).getPath());
		}

		private static ResourceKey<Recipe<?>> key(String name) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(name));
		}

		@Override
		public String getName() {
			return "IC2 tool recipes";
		}
	}
}
