package com.goodoldtimes.client.datagen;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.BarrelBlock;
import com.goodoldtimes.ic2.BoozeMugItem;
import com.goodoldtimes.ic2.Ic2Brewing;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Crops;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.MachineRecipe;
import com.goodoldtimes.ic2.Ic2Resources;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.select.CustomModelDataProperty;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Data of the IndustrialCraft 2 brewing area: recipes, loot and models. */
final class Ic2BrewingData {
	private Ic2BrewingData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/**
	 * The recipes of 1.95b: the barrel from planks around a rubber wood in a column, the stone mug
	 * from seven stone in a C; a barrel or a booze mug alone in the grid comes back empty. Coffee
	 * powder from a coffee bean by hand (1) or in the macerator (3); cold coffee from a stone mug,
	 * powder and a water cell or a water bucket; any coffee in the furnace makes dark coffee; dark
	 * coffee with sugar and a milk bucket makes coffee.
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
					shaped(RecipeCategory.MISC, Ic2Brewing.BARREL_ITEM)
							.pattern("P").pattern("W").pattern("P")
							.define('P', ItemTags.PLANKS)
							.define('W', Ic2Resources.RUBBER_WOOD_ITEM)
							.unlockedBy("has_rubber_wood", has(Ic2Resources.RUBBER_WOOD_ITEM))
							.save(output, key("booze_barrel"));
					shapeless(RecipeCategory.MISC, Ic2Brewing.BARREL_ITEM)
							.requires(Ic2Brewing.BARREL_ITEM)
							.unlockedBy("has_booze_barrel", has(Ic2Brewing.BARREL_ITEM))
							.save(output, key("booze_barrel_emptied"));
					shaped(RecipeCategory.MISC, Ic2Brewing.EMPTY_MUG)
							.pattern("SS ").pattern("SSS").pattern("SS ")
							.define('S', Items.STONE)
							.unlockedBy("has_stone", has(Items.STONE))
							.save(output, key("empty_mug"));
					shapeless(RecipeCategory.MISC, Ic2Brewing.EMPTY_MUG)
							.requires(Ic2Brewing.BOOZE_MUG)
							.unlockedBy("has_booze_mug", has(Ic2Brewing.BOOZE_MUG))
							.save(output, key("empty_mug_from_booze_mug"));
					shapeless(RecipeCategory.FOOD, Ic2Brewing.COFFEE_POWDER)
							.requires(Ic2Crops.COFFEE_BEANS)
							.unlockedBy("has_coffee_beans", has(Ic2Crops.COFFEE_BEANS))
							.save(output, key("coffee_powder"));
					Ic2MachinesData.MachineRecipeBuilder.of(MachineRecipe.Process.MACERATING, Ingredient.of(Ic2Crops.COFFEE_BEANS),
							Ic2Brewing.COFFEE_POWDER, 3).save(output, "coffee_beans");
					shapeless(RecipeCategory.FOOD, Ic2Brewing.COLD_COFFEE_MUG)
							.requires(Ic2Brewing.EMPTY_MUG).requires(Ic2Brewing.COFFEE_POWDER).requires(Ic2Materials.WATER_CELL)
							.unlockedBy("has_coffee_powder", has(Ic2Brewing.COFFEE_POWDER))
							.save(output, key("cold_coffee_mug"));
					shapeless(RecipeCategory.FOOD, Ic2Brewing.COLD_COFFEE_MUG)
							.requires(Ic2Brewing.EMPTY_MUG).requires(Ic2Brewing.COFFEE_POWDER).requires(Items.WATER_BUCKET)
							.unlockedBy("has_coffee_powder", has(Ic2Brewing.COFFEE_POWDER))
							.save(output, key("cold_coffee_mug_from_water_bucket"));
					for (Item coffee : List.of(Ic2Brewing.COLD_COFFEE_MUG, Ic2Brewing.DARK_COFFEE_MUG, Ic2Brewing.COFFEE_MUG)) {
						SimpleCookingRecipeBuilder.smelting(Ingredient.of(coffee), RecipeCategory.FOOD, CookingBookCategory.FOOD,
										Ic2Brewing.DARK_COFFEE_MUG, 0.0F, 200)
								.unlockedBy("has_coffee", has(coffee))
								.save(output, key("dark_coffee_mug_from_" + BuiltInRegistries.ITEM.getKey(coffee).getPath()));
					}
					shapeless(RecipeCategory.FOOD, Ic2Brewing.COFFEE_MUG)
							.requires(Ic2Brewing.DARK_COFFEE_MUG).requires(Items.SUGAR).requires(Items.MILK_BUCKET)
							.unlockedBy("has_dark_coffee_mug", has(Ic2Brewing.DARK_COFFEE_MUG))
							.save(output, key("coffee_mug"));
				}
			};
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 brewing recipes";
		}
	}

	static ResourceKey<Recipe<?>> key(String id) {
		return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
	}

	/** A barrel broken other than by hitting it gives the wooden scaffold back and an empty barrel item. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(Ic2Brewing.BARREL, createSingleItemTable(Ic2Construction.SCAFFOLD_ITEM)
					.withPool(applyExplosionCondition(Ic2Brewing.BARREL_ITEM, LootPool.lootPool()
							.setRolls(ContextIntProviders.exactly(1))
							.add(LootItem.lootTableItem(Ic2Brewing.BARREL_ITEM)))));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 brewing loot";
		}
	}

	/**
	 * The barrel block: {@code block/booze_barrel_top} on top and bottom, {@code block/booze_barrel_side}
	 * around; with a treetap, that face shows {@code block/booze_barrel_tapped} (a north-facing model
	 * turned). The barrel item and the empty mug are flat items; the booze mug picks
	 * {@code item/booze_mug_<look>} by the first string of its custom model data, a brew when it has none.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Material top = TextureMapping.getBlockTexture(Ic2Brewing.BARREL, "_top");
			Material side = TextureMapping.getBlockTexture(Ic2Brewing.BARREL, "_side");
			Identifier plain = ModelTemplates.CUBE_COLUMN.create(Ic2Brewing.BARREL,
					new TextureMapping().put(TextureSlot.END, top).put(TextureSlot.SIDE, side), generators.modelOutput);
			Identifier tapped = ModelTemplates.CUBE.createWithSuffix(Ic2Brewing.BARREL, "_tapped", new TextureMapping()
					.put(TextureSlot.UP, top)
					.put(TextureSlot.DOWN, top)
					.put(TextureSlot.NORTH, TextureMapping.getBlockTexture(Ic2Brewing.BARREL, "_tapped"))
					.put(TextureSlot.SOUTH, side)
					.put(TextureSlot.EAST, side)
					.put(TextureSlot.WEST, side)
					.put(TextureSlot.PARTICLE, side), generators.modelOutput);
			MultiVariant north = BlockModelGenerators.plainVariant(tapped);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Brewing.BARREL)
					.with(PropertyDispatch.initial(BarrelBlock.TREETAP).generate(tap -> switch (tap) {
						case NONE -> BlockModelGenerators.plainVariant(plain);
						case NORTH -> north;
						case EAST -> north.with(BlockModelGenerators.Y_ROT_90);
						case SOUTH -> north.with(BlockModelGenerators.Y_ROT_180);
						case WEST -> north.with(BlockModelGenerators.Y_ROT_270);
					})));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Brewing.BARREL_ITEM, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Brewing.EMPTY_MUG, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Brewing.COFFEE_POWDER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Brewing.COLD_COFFEE_MUG, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Brewing.DARK_COFFEE_MUG, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Brewing.COFFEE_MUG, ModelTemplates.FLAT_ITEM);
			List<SelectItemModel.SwitchCase<String>> looks = new ArrayList<>();
			for (String look : BoozeMugItem.LOOKS) {
				Identifier model = generators.createFlatItemModel(Ic2Brewing.BOOZE_MUG, "_" + look, ModelTemplates.FLAT_ITEM);
				looks.add(ItemModelUtils.when(look, ItemModelUtils.plainModel(model)));
			}
			Identifier brew = ModelLocationUtils.getModelLocation(Ic2Brewing.BOOZE_MUG, "_" + BoozeMugItem.LOOKS.get(0));
			generators.itemModelOutput.accept(Ic2Brewing.BOOZE_MUG,
					ItemModelUtils.select(new CustomModelDataProperty(0), ItemModelUtils.plainModel(brew), looks));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 brewing models";
		}
	}
}
