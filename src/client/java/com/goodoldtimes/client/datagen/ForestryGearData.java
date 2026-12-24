package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryGear;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Forestry gear: the recipes and models of {@link ForestryGear}. */
final class ForestryGearData {
	private ForestryGearData() {
	}

	private static TagKey<Item> itemTag(String id) {
		return TagKey.create(Registries.ITEM, Identifier.parse(id));
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(MachineRecipes::new);
		pack.addProvider(LinkRecipes::new);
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
					shaped(RecipeCategory.MISC, ForestryGear.HONEYED_SLICE, 4).pattern("DDD").pattern("DBD").pattern("DDD")
							.define('D', modItem("honey_drop"))
							.define('B', Items.BREAD)
							.unlockedBy("has_honey_drop", has(modItem("honey_drop")))
							.save(output, key("honeyed_slice"));
					shaped(RecipeCategory.MISC, ForestryGear.HONEY_POT, 1).pattern("D D").pattern(" C ").pattern("D D")
							.define('D', modItem("honey_drop"))
							.define('C', modItem("wax_capsule"))
							.unlockedBy("has_honey_drop", has(modItem("honey_drop")))
							.save(output, key("honey_pot"));
					shaped(RecipeCategory.MISC, ForestryGear.AMBROSIA, 1).pattern("DCD").pattern("JJJ").pattern("DDD")
							.define('D', modItem("honeydew"))
							.define('C', modItem("wax_capsule"))
							.define('J', modItem("royal_jelly"))
							.unlockedBy("has_honeydew", has(modItem("honeydew")))
							.save(output, key("ambrosia"));
					shaped(RecipeCategory.TOOLS, ForestryGear.INFUSER, 1).pattern("B").pattern("I").pattern("B")
							.define('B', itemTag("c:ingots/bronze"))
							.define('I', Items.IRON_INGOT)
							.unlockedBy("has_ingots_bronze", has(itemTag("c:ingots/bronze")))
							.save(output, key("infuser"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Forestry gear recipes";
		}
	}

	static final class MachineRecipes extends FabricRecipeProvider {
		MachineRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					TableRecipes.accept(output, registries, "forestry_carpenter", "carton",
							"{\"pattern\": [\" P \", \"P P\", \" P \"], \"key\": {\"P\": \"good-old-times:wood_pulp\"}, \"result\": {\"id\": \"good-old-times:carton\", \"count\": 2}, \"fluid\": \"minecraft:water\", \"amount\": 1000, \"time\": 5}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "pickaxe_kit",
							"{\"pattern\": [\"BBB\", \" S \", \" S \"], \"key\": {\"B\": \"#c:ingots/bronze\", \"S\": \"good-old-times:impregnated_stick\"}, \"box\": \"good-old-times:carton\", \"result\": {\"id\": \"good-old-times:pickaxe_kit\"}, \"time\": 20}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "shovel_kit",
							"{\"pattern\": [\"B\", \"S\", \"S\"], \"key\": {\"B\": \"#c:ingots/bronze\", \"S\": \"good-old-times:impregnated_stick\"}, \"box\": \"good-old-times:carton\", \"result\": {\"id\": \"good-old-times:shovel_kit\"}, \"time\": 20}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "bronze_ingot_from_broken_bronze_pickaxe",
							"{\"pattern\": [\"X\"], \"key\": {\"X\": \"good-old-times:broken_bronze_pickaxe\"}, \"result\": {\"id\": \"good-old-times:bronze_ingot\", \"count\": 2}, \"time\": 5}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "bronze_ingot_from_broken_bronze_shovel",
							"{\"pattern\": [\"X\"], \"key\": {\"X\": \"good-old-times:broken_bronze_shovel\"}, \"result\": {\"id\": \"good-old-times:bronze_ingot\"}, \"time\": 5}");
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry gear machine recipes";
		}
	}

	/** The recipes between Forestry and the other mods, and those that waited for the bee products. */
	static final class LinkRecipes extends FabricRecipeProvider {
		LinkRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					shaped(RecipeCategory.BUILDING_BLOCKS, modItem("bog_earth"), 8).pattern("#Y#").pattern("YXY").pattern("#Y#")
							.define('#', Items.DIRT)
							.define('X', modItem("water_cell"))
							.define('Y', Items.SAND)
							.unlockedBy("has_water_cell", has(modItem("water_cell")))
							.save(output, Recipes.key("bog_earth_from_water_cell"));
					biomass("plantball", 400);
					biomass("compressed_plants", 500);
					TableRecipes.accept(output, registries, "forestry_centrifuge", "propolis",
							"{\"ingredient\": \"good-old-times:propolis\", \"products\": [{\"id\": \"good-old-times:sticky_resin\", \"chance\": 100}], \"time\": 20}");
					squeezedCell("water_cell", "minecraft:water");
					squeezedCell("lava_cell", "minecraft:lava");

					overBone("catalyst", "wax_capsule", "forestry_fertilizer");
					overBone("catalyst_from_can", "forestry_can", "forestry_fertilizer");
					overBone("catalyst_from_pollen", "wax_capsule", "pollen");
					overBone("catalyst_from_can_and_pollen", "forestry_can", "pollen");
					inHoney("catalyst_from_honey", "wax_capsule", "forestry_fertilizer");
					inHoney("catalyst_from_honey_and_can", "forestry_can", "forestry_fertilizer");
					inHoney("catalyst_from_honey_and_pollen", "wax_capsule", "pollen");
					inHoney("catalyst_from_honey_can_and_pollen", "forestry_can", "pollen");
					shaped(RecipeCategory.MISC, modItem("rainmaker")).pattern("X#X").pattern("#Y#").pattern("X#X")
							.define('#', Items.GLASS)
							.define('X', ForestryData.TIN_GEARS)
							.define('Y', modItem("hardened_machine"))
							.unlockedBy("has_hardened_machine", has(modItem("hardened_machine")))
							.save(output, Recipes.key("rainmaker"));
					shapeless(RecipeCategory.MISC, modItem("pipe_waterproof")).requires(modItem("beeswax"))
							.unlockedBy("has_beeswax", has(modItem("beeswax")))
							.save(output, Recipes.key("pipe_waterproof_from_beeswax"));
					TableRecipes.accept(output, registries, "forestry_carpenter", "humus",
							"{\"pattern\": [\"###\", \"#X#\", \"###\"], \"key\": {\"#\": \"minecraft:dirt\", \"X\": \"good-old-times:mulch\"}, \"result\": {\"id\": \"good-old-times:humus\", \"count\": 9}, \"fluid\": \"minecraft:water\", \"amount\": 1000, \"time\": 5}");
					charge("iodine_charge", "honey_drop", "pollen");
					charge("dissipation_charge", "honeydew", "royal_jelly");
					TableRecipes.accept(output, registries, "forestry_carpenter", "ender_pearl",
							"{\"pattern\": [\" # \", \"###\", \" # \"], \"key\": {\"#\": \"good-old-times:pulsating_mesh\"}, \"result\": {\"id\": \"minecraft:ender_pearl\"}, \"time\": 100}");
				}

				/** Three catalysts: three containers over a bone between two of the feed. */
				private void overBone(String id, String container, String feed) {
					shaped(RecipeCategory.MISC, modItem("catalyst"), 3).pattern("CCC").pattern("FBF")
							.define('C', modItem(container))
							.define('F', modItem(feed))
							.define('B', Items.BONE)
							.unlockedBy("has_" + feed, has(modItem(feed)))
							.save(output, Recipes.key(id));
				}

				/** One catalyst: a container between two of the feed, honey drops above and below. */
				private void inHoney(String id, String container, String feed) {
					shaped(RecipeCategory.MISC, modItem("catalyst")).pattern("DDD").pattern("FCF").pattern("DDD")
							.define('D', modItem("honey_drop"))
							.define('F', modItem(feed))
							.define('C', modItem(container))
							.unlockedBy("has_honey_drop", has(modItem("honey_drop")))
							.save(output, Recipes.key(id));
				}

				/** A charge of the rainmaker: gunpowder in the lower corners, the other two around an empty can. */
				private void charge(String id, String upperCorners, String sides) {
					TableRecipes.accept(output, registries, "forestry_carpenter", id,
							"{\"pattern\": [\"Z#Z\", \"#Y#\", \"X#X\"], \"key\": {\"Z\": \"good-old-times:" + upperCorners + "\", \"#\": \"good-old-times:" + sides
									+ "\", \"Y\": \"good-old-times:forestry_can\", \"X\": \"minecraft:gunpowder\"}, \"result\": {\"id\": \"good-old-times:" + id
									+ "\"}, \"fluid\": \"minecraft:water\", \"amount\": 1000, \"time\": 5}");
				}

				/** Biomass from the item with each liquid the fermenter takes; juice and honey give half as much again. */
				private void biomass(String item, int value) {
					ferment(item, "water", "minecraft:water", 1.0F, value);
					ferment(item, "apple_juice", "good-old-times:apple_juice", 1.5F, value);
					ferment(item, "honey", "good-old-times:honey", 1.5F, value);
				}

				private void ferment(String item, String with, String fluid, float modifier, int value) {
					TableRecipes.accept(output, registries, "forestry_fermenter", item + "_with_" + with,
							"{\"ingredient\": \"good-old-times:" + item + "\", \"value\": " + value + ", \"modifier\": " + modifier
									+ ", \"result\": \"good-old-times:biomass\", \"fluid\": \"" + fluid + "\"}");
				}

				/** The cell's liquid back, as from a tin can, and now and then the tin. */
				private void squeezedCell(String cell, String fluid) {
					TableRecipes.accept(output, registries, "forestry_squeezer", cell,
							"{\"ingredients\": [{\"ingredient\": \"good-old-times:" + cell + "\"}], \"time\": 10, \"fluid\": \"" + fluid
									+ "\", \"amount\": 1000, \"remnant\": {\"id\": \"good-old-times:tin_ingot\"}, \"chance\": 5}");
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry links recipes";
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
			generators.generateFlatItem(ForestryGear.FORESTRY_BRONZE_PICKAXE, ModelTemplates.FLAT_HANDHELD_ITEM);
			generators.generateFlatItem(ForestryGear.FORESTRY_BRONZE_SHOVEL, ModelTemplates.FLAT_HANDHELD_ITEM);
			generators.generateFlatItem(ForestryGear.BROKEN_BRONZE_PICKAXE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryGear.BROKEN_BRONZE_SHOVEL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryGear.PICKAXE_KIT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryGear.SHOVEL_KIT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryGear.CARTON, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryGear.HONEYED_SLICE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryGear.HONEY_POT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryGear.AMBROSIA, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryGear.INFUSER, ModelTemplates.FLAT_ITEM);
			mead(generators, ForestryGear.SHORT_MEAD, 15505945);
			mead(generators, ForestryGear.CURATIVE_MEAD, 12975871);
		}

		/** Two layers shared by both meads: the drink in its colour under the bottle, which keeps its own. */
		private static void mead(ItemModelGenerators generators, Item mead, int colour) {
			Identifier model = ModelTemplates.TWO_LAYERED_ITEM.create(mead, TextureMapping.layered(
					new Material(GoodOldTimes.id("item/mead_base")), new Material(GoodOldTimes.id("item/mead_overlay"))), generators.modelOutput);
			generators.itemModelOutput.accept(mead, ItemModelUtils.tintedModel(model, ItemModelUtils.constantTint(ARGB.opaque(colour))));
		}

		@Override
		public String getName() {
			return "Forestry gear models";
		}
	}
}
