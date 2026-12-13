package com.goodoldtimes.client.datagen;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.energy.CableType;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the IndustrialCraft 2 batteries: models and recipes; called from {@link Ic2Data#addProviders}. */
final class Ic2ItemsData {
	private Ic2ItemsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** Each battery is flat, textured by {@code item/<id>}, whatever its charge. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : Ic2ElectricItems.items()) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "IC2 electric item models";
		}
	}

	/**
	 * The battery recipes of {@code docs/modpack/industrialcraft-2-itens.md} § Receitas: the three
	 * rechargeable ones are electric shaped recipes, the single-use battery's four shapes plain ones.
	 * The energy crystal's shape with the industrial diamond is not written.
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
					Item cable = Ic2.cableItem(CableType.COPPER_CABLE);
					ElectricRecipes.shaped(output, key("re_battery"), Ic2ElectricItems.RE_BATTERY, 1, " C /TRT/TRT",
							Map.of('C', ingredient(cable), 'T', tag(CoreTags.TIN_INGOTS), 'R', tag(ConventionalItemTags.REDSTONE_DUSTS)),
							"has_tin_ingot", has(CoreTags.TIN_INGOTS));
					ElectricRecipes.shaped(output, key("energy_crystal"), Ic2ElectricItems.ENERGY_CRYSTAL, 1, "RRR/RDR/RRR",
							Map.of('R', tag(ConventionalItemTags.REDSTONE_DUSTS), 'D', tag(ConventionalItemTags.DIAMOND_GEMS)),
							"has_diamond", has(ConventionalItemTags.DIAMOND_GEMS));
					ElectricRecipes.shaped(output, key("lapotron_crystal"), Ic2ElectricItems.LAPOTRON_CRYSTAL, 1, "LCL/LDL/LCL",
							Map.of('L', tag(ConventionalItemTags.LAPIS_GEMS), 'C', ingredient(Ic2Materials.ELECTRONIC_CIRCUIT),
									'D', ingredient(Ic2ElectricItems.ENERGY_CRYSTAL)),
							"has_energy_crystal", has(Ic2ElectricItems.ENERGY_CRYSTAL));

					Ingredient coalDust = tag(Ic2MaterialsData.COAL_DUSTS);
					Ingredient hydratedCoalDust = ingredient(Ic2Materials.HYDRATED_COAL_DUST);
					singleUse("single_use_battery", 5, coalDust, "C", "R", "D");
					singleUse("single_use_battery_alt", 5, coalDust, "C", "D", "R");
					singleUse("single_use_battery_from_hydrated_coal_dust", 8, hydratedCoalDust, "C", "D", "R");
					singleUse("single_use_battery_from_hydrated_coal_dust_alt", 8, hydratedCoalDust, "C", "R", "D");
				}

				/** One column of three: copper cable ({@code C}) on top, then redstone ({@code R}) and a coal dust ({@code D}). */
				private void singleUse(String name, int count, Ingredient dust, String... rows) {
					ShapedRecipeBuilder builder = shaped(RecipeCategory.MISC, Ic2ElectricItems.SINGLE_USE_BATTERY, count);
					for (String row : rows) {
						builder.pattern(row);
					}
					builder.define('C', Ic2.cableItem(CableType.COPPER_CABLE)).define('R', ConventionalItemTags.REDSTONE_DUSTS).define('D', dust);
					builder.unlockedBy("has_redstone", has(ConventionalItemTags.REDSTONE_DUSTS)).save(output, key(name));
				}

				private Ingredient ingredient(Item item) {
					return Ingredient.of(item);
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String name) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(name));
		}

		@Override
		public String getName() {
			return "IC2 electric item recipes";
		}
	}
}
