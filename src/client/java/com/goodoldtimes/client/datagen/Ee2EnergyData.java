package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Energy;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/** Data of the energy collectors and relays of Equivalent Exchange 2: recipes, loot and models. */
final class Ee2EnergyData {
	private Ee2EnergyData() {
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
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
					shaped(RecipeCategory.MISC, Ee2Energy.ENERGY_COLLECTOR_ITEM, 1).pattern("SGS").pattern("SDS").pattern("SFS")
							.define('S', Items.GLOWSTONE)
							.define('G', Items.GLASS)
							.define('D', Items.DIAMOND_BLOCK)
							.define('F', Items.FURNACE)
							.unlockedBy("has_glowstone", has(Items.GLOWSTONE))
							.save(output, key("energy_collector"));
					shaped(RecipeCategory.MISC, Ee2Energy.ENERGY_COLLECTOR_MK2_ITEM, 1).pattern("SDS").pattern("SCS").pattern("SSS")
							.define('S', Items.GLOWSTONE)
							.define('D', modItem("dark_matter"))
							.define('C', Ee2Energy.ENERGY_COLLECTOR_ITEM)
							.unlockedBy("has_glowstone", has(Items.GLOWSTONE))
							.save(output, key("energy_collector_mk2"));
					shaped(RecipeCategory.MISC, Ee2Energy.ENERGY_COLLECTOR_MK3_ITEM, 1).pattern("SDS").pattern("SCS").pattern("SSS")
							.define('S', Items.GLOWSTONE)
							.define('D', modItem("red_matter"))
							.define('C', Ee2Energy.ENERGY_COLLECTOR_MK2_ITEM)
							.unlockedBy("has_glowstone", has(Items.GLOWSTONE))
							.save(output, key("energy_collector_mk3"));
					shaped(RecipeCategory.MISC, Ee2Energy.ANTIMATTER_RELAY_ITEM, 1).pattern("OGO").pattern("OAO").pattern("OOO")
							.define('O', Items.OBSIDIAN)
							.define('G', Items.GLASS)
							.define('A', Items.DIAMOND_BLOCK)
							.unlockedBy("has_obsidian", has(Items.OBSIDIAN))
							.save(output, key("antimatter_relay"));
					shaped(RecipeCategory.MISC, Ee2Energy.ANTIMATTER_RELAY_MK2_ITEM, 1).pattern("ODO").pattern("OAO").pattern("OOO")
							.define('O', Items.OBSIDIAN)
							.define('D', modItem("dark_matter"))
							.define('A', Ee2Energy.ANTIMATTER_RELAY_ITEM)
							.unlockedBy("has_obsidian", has(Items.OBSIDIAN))
							.save(output, key("antimatter_relay_mk2"));
					shaped(RecipeCategory.MISC, Ee2Energy.ANTIMATTER_RELAY_MK3_ITEM, 1).pattern("ODO").pattern("OAO").pattern("OOO")
							.define('O', Items.OBSIDIAN)
							.define('D', modItem("red_matter"))
							.define('A', Ee2Energy.ANTIMATTER_RELAY_MK2_ITEM)
							.unlockedBy("has_obsidian", has(Items.OBSIDIAN))
							.save(output, key("antimatter_relay_mk3"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 energy recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ee2Energy.ENERGY_COLLECTOR);
			dropSelf(Ee2Energy.ENERGY_COLLECTOR_MK2);
			dropSelf(Ee2Energy.ENERGY_COLLECTOR_MK3);
			dropSelf(Ee2Energy.ANTIMATTER_RELAY);
			dropSelf(Ee2Energy.ANTIMATTER_RELAY_MK2);
			dropSelf(Ee2Energy.ANTIMATTER_RELAY_MK3);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 energy loot";
		}
	}

	/** A cube with its own top and front, and the side on every other face, the bottom included. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (Block machine : List.of(Ee2Energy.ENERGY_COLLECTOR, Ee2Energy.ENERGY_COLLECTOR_MK2, Ee2Energy.ENERGY_COLLECTOR_MK3,
					Ee2Energy.ANTIMATTER_RELAY, Ee2Energy.ANTIMATTER_RELAY_MK2, Ee2Energy.ANTIMATTER_RELAY_MK3)) {
				Identifier model = ModelTemplates.CUBE_ORIENTABLE_TOP_BOTTOM.create(machine, TextureMapping.orientableCubeOnlyTop(machine)
						.put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(machine, "_side")), generators.modelOutput);
				generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(machine, BlockModelGenerators.plainVariant(model))
						.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
				generators.registerSimpleItemModel(machine, model);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 energy models";
		}
	}
}
