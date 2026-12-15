package com.goodoldtimes.client.datagen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.enderstorage.EnderChestItemRenderer;
import com.goodoldtimes.client.enderstorage.EnderPouchModelProperties;
import com.goodoldtimes.enderstorage.EnderChestDyeRecipe;
import com.goodoldtimes.enderstorage.EnderFrequency;
import com.goodoldtimes.enderstorage.EnderStorage;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.RangeSelectItemModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Data of EnderStorage: the ender chest's loot table, the recipes and the models of the chest and the pouch. */
final class EnderStorageData {
	private EnderStorageData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Loot::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
	}

	/** The chest drops itself with its frequency; the contents stay with the frequency. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(EnderStorage.ENDER_CHEST, LootTable.lootTable().withPool(applyExplosionCondition(EnderStorage.ENDER_CHEST, LootPool.lootPool()
					.setRolls(ContextIntProviders.exactly(1))
					.add(LootItem.lootTableItem(EnderStorage.ENDER_CHEST)
							.apply(CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
									.include(EnderStorage.FREQUENCY))))));
		}

		@Override
		public String getName() {
			return "EnderStorage loot";
		}
	}

	/**
	 * One chest and one pouch per wool colour, born with the three colours of that wool
	 * ({@code ender_chest_<colour>}, {@code ender_pouch_<colour>}), and the recolouring of a chest
	 * with three dyes ({@code ender_chest_dye}).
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
					for (int colour = 0; colour < EnderFrequency.COLOURS; colour++) {
						String name = EnderFrequency.colourName(colour);
						DataComponentPatch frequency = DataComponentPatch.builder()
								.set(EnderStorage.FREQUENCY, EnderFrequency.of(colour, colour, colour)).build();
						Ingredient wool = Ingredient.of(Items.WOOL.pick(DyeColor.byId(colour)));
						Ic2FoamData.shapedWithComponents(output, "ender_chest_" + name, EnderStorage.ENDER_CHEST_ITEM, frequency, "bWb/OCO/bpb",
								Map.of('b', Ingredient.of(Items.BLAZE_ROD), 'W', wool, 'O', Ingredient.of(Items.OBSIDIAN),
										'C', Ingredient.of(Items.CHEST), 'p', Ingredient.of(Items.ENDER_PEARL)),
								"has_ender_pearl", has(Items.ENDER_PEARL));
						Ic2FoamData.shapedWithComponents(output, "ender_pouch_" + name, EnderStorage.ENDER_POUCH, frequency, "blb/lpl/bWb",
								Map.of('b', Ingredient.of(Items.BLAZE_POWDER), 'l', Ingredient.of(Items.LEATHER),
										'p', Ingredient.of(Items.ENDER_PEARL), 'W', wool),
								"has_ender_pearl", has(Items.ENDER_PEARL));
					}
					SpecialRecipeBuilder.special(() -> EnderChestDyeRecipe.INSTANCE)
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("ender_chest_dye")));
				}
			};
		}

		@Override
		public String getName() {
			return "EnderStorage recipes";
		}
	}

	/**
	 * Blockstate and a particle-only block model (obsidian breaking particles; a block entity
	 * renderer draws the chest); the chest item drawn as the chest by its special model
	 * ({@code good-old-times:ender_chest}); the pouch composed of a flat model per texture of
	 * {@code textures/item/ender_pouch/}.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createParticleOnlyBlock(EnderStorage.ENDER_CHEST, Blocks.OBSIDIAN);
			// As the game's chests: a base model with the block display transforms and the obsidian particle.
			Identifier chestBase = ModelTemplates.CHEST_INVENTORY.create(EnderStorage.ENDER_CHEST_ITEM, TextureMapping.particle(Blocks.OBSIDIAN),
					generators.modelOutput);
			generators.itemModelOutput.accept(EnderStorage.ENDER_CHEST_ITEM,
					ItemModelUtils.specialModel(chestBase, new EnderChestItemRenderer.Unbaked()));
			generators.itemModelOutput.accept(EnderStorage.ENDER_POUCH, pouch(generators));
		}

		/**
		 * The pouch as the original's four sprite layers: the bag, open while its frequency is open,
		 * then one dot per button in its colour (button index 0 uses the {@code button_1_*} textures).
		 */
		private static ItemModel.Unbaked pouch(BlockModelGenerators generators) {
			List<ItemModel.Unbaked> layers = new ArrayList<>();
			layers.add(ItemModelUtils.conditional(new EnderPouchModelProperties.Open(),
					pouchLayer(generators, "open"), pouchLayer(generators, "closed")));
			for (int button = 0; button < EnderFrequency.BUTTONS; button++) {
				List<RangeSelectItemModel.Entry> entries = new ArrayList<>();
				for (int colour = 0; colour < EnderFrequency.COLOURS; colour++) {
					String texture = "button_" + (button + 1) + "_" + EnderFrequency.colourName(colour);
					entries.add(ItemModelUtils.override(pouchLayer(generators, texture), colour));
				}
				layers.add(ItemModelUtils.rangeSelect(new EnderPouchModelProperties.Colour(button), entries));
			}
			return ItemModelUtils.composite(layers.toArray(ItemModel.Unbaked[]::new));
		}

		/** A flat item model {@code item/ender_pouch/<name>} on the texture of the same name. */
		private static ItemModel.Unbaked pouchLayer(BlockModelGenerators generators, String name) {
			Identifier path = GoodOldTimes.id("item/ender_pouch/" + name);
			return ItemModelUtils.plainModel(ModelTemplates.FLAT_ITEM.create(path, TextureMapping.layer0(new Material(path)),
					generators.modelOutput));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "EnderStorage models";
		}
	}
}
