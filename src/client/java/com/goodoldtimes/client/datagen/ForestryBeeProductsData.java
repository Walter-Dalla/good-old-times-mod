package com.goodoldtimes.client.datagen;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.forestry.ForestryBeeProducts;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.LiquidContainerItem;
import com.goodoldtimes.forestry.factory.LiquidContainers;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

/** Data of Forestry bee products: the recipes that make or take them and the models of {@link ForestryBeeProducts}. */
final class ForestryBeeProductsData {
	private ForestryBeeProductsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(MachineRecipes::new);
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
					shaped(RecipeCategory.MISC, ForestryBeeProducts.PULSATING_MESH, 1).pattern("P P").pattern(" P ").pattern("P P")
							.define('P', ForestryBeeProducts.PULSATING_PROPOLIS)
							.unlockedBy("has_pulsating_propolis", has(ForestryBeeProducts.PULSATING_PROPOLIS))
							.save(output, key("pulsating_mesh"));
					row("wax_capsule", ForestryBeeProducts.BEESWAX, ForestryContainers.WAX_CAPSULE);
					row("refractory_capsule", ForestryBeeProducts.REFRACTORY_WAX, ForestryContainers.REFRACTORY_CAPSULE);
					shaped(RecipeCategory.MISC, ForestryResources.BITUMINOUS_PEAT, 1).pattern(" A ").pattern("TPT").pattern(" A ")
							.define('A', ForestryResources.ASH)
							.define('T', ForestryResources.PEAT)
							.define('P', ForestryBeeProducts.PROPOLIS)
							.unlockedBy("has_propolis", has(ForestryBeeProducts.PROPOLIS))
							.save(output, key("bituminous_peat"));
					shaped(RecipeCategory.MISC, Items.TORCH, 2).pattern("W").pattern("W").pattern("S")
							.define('W', ForestryBeeProducts.BEESWAX)
							.define('S', Items.STICK)
							.unlockedBy("has_beeswax", has(ForestryBeeProducts.BEESWAX))
							.save(output, key("torch_from_beeswax"));
					shaped(RecipeCategory.MISC, Items.SLIME_BALL, 1).pattern("PLP").pattern("PLP").pattern("PLP")
							.define('P', ForestryBeeProducts.PROPOLIS)
							.define('L', ForestryBeeProducts.POLLEN)
							.unlockedBy("has_propolis", has(ForestryBeeProducts.PROPOLIS))
							.save(output, key("slime_ball_from_propolis"));
					shaped(RecipeCategory.BREWING, Items.GLISTERING_MELON_SLICE, 1).pattern("DHD").pattern("DMD").pattern("DHD")
							.define('D', ForestryBeeProducts.HONEY_DROP)
							.define('H', ForestryBeeProducts.HONEYDEW)
							.define('M', Items.MELON_SLICE)
							.unlockedBy("has_honey_drop", has(ForestryBeeProducts.HONEY_DROP))
							.save(output, key("glistering_melon_slice_from_honey_drop"));
					shaped(RecipeCategory.MISC, Items.STRING, 1).pattern("S").pattern("S").pattern("S")
							.define('S', ForestryBeeProducts.SILK_WISP)
							.unlockedBy("has_silk_wisp", has(ForestryBeeProducts.SILK_WISP))
							.save(output, key("string_from_silk_wisp"));
				}

				/** Two empty capsules from a row of three waxes. */
				private void row(String id, Item wax, ItemLike capsule) {
					shaped(RecipeCategory.MISC, capsule, 2).pattern("WWW")
							.define('W', wax)
							.unlockedBy("has_wax", has(wax))
							.save(output, key(id));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Forestry bee products recipes";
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
					TableRecipes.accept(output, registries, "forestry_centrifuge", "honey_comb",
							"{\"ingredient\": \"good-old-times:honey_comb\", \"time\": 20, \"products\": [{\"id\": \"good-old-times:beeswax\", \"chance\": 100}, {\"id\": \"good-old-times:honey_drop\", \"chance\": 90}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "cocoa_comb",
							"{\"ingredient\": \"good-old-times:cocoa_comb\", \"time\": 20, \"products\": [{\"id\": \"good-old-times:beeswax\", \"chance\": 100}, {\"id\": \"minecraft:cocoa_beans\", \"chance\": 50}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "simmering_comb",
							"{\"ingredient\": \"good-old-times:simmering_comb\", \"time\": 20, \"products\": [{\"id\": \"good-old-times:refractory_wax\", \"chance\": 100}, {\"id\": \"good-old-times:phosphor\", \"chance\": 90}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "stringy_comb",
							"{\"ingredient\": \"good-old-times:stringy_comb\", \"time\": 20, \"products\": [{\"id\": \"good-old-times:propolis\", \"chance\": 100}, {\"id\": \"good-old-times:honey_drop\", \"chance\": 40}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "dripping_comb",
							"{\"ingredient\": \"good-old-times:dripping_comb\", \"time\": 20, \"products\": [{\"id\": \"good-old-times:honeydew\", \"chance\": 100}, {\"id\": \"good-old-times:honey_drop\", \"chance\": 40}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "frozen_comb",
							"{\"ingredient\": \"good-old-times:frozen_comb\", \"time\": 20, \"products\": [{\"id\": \"good-old-times:beeswax\", \"chance\": 80}, {\"id\": \"good-old-times:honey_drop\", \"chance\": 70}, {\"id\": \"minecraft:snowball\", \"chance\": 20}, {\"id\": \"good-old-times:crystalline_pollen\", \"chance\": 20}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "silky_comb",
							"{\"ingredient\": \"good-old-times:silky_comb\", \"time\": 20, \"products\": [{\"id\": \"good-old-times:honey_drop\", \"chance\": 100}, {\"id\": \"good-old-times:silky_propolis\", \"chance\": 80}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "parched_comb",
							"{\"ingredient\": \"good-old-times:parched_comb\", \"time\": 20, \"products\": [{\"id\": \"good-old-times:beeswax\", \"chance\": 100}, {\"id\": \"good-old-times:honey_drop\", \"chance\": 90}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "mysterious_comb",
							"{\"ingredient\": \"good-old-times:mysterious_comb\", \"time\": 20, \"products\": [{\"id\": \"good-old-times:honey_drop\", \"chance\": 40}, {\"id\": \"good-old-times:pulsating_propolis\", \"chance\": 100}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "irradiated_comb",
							"{\"ingredient\": \"good-old-times:irradiated_comb\", \"time\": 20, \"products\": []}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "powdery_comb",
							"{\"ingredient\": \"good-old-times:powdery_comb\", \"time\": 20, \"products\": [{\"id\": \"good-old-times:honey_drop\", \"chance\": 20}, {\"id\": \"good-old-times:beeswax\", \"chance\": 20}, {\"id\": \"minecraft:gunpowder\", \"chance\": 90}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "reddened_comb",
							"{\"ingredient\": \"good-old-times:reddened_comb\", \"time\": 80, \"products\": [{\"id\": \"good-old-times:charged_drop\", \"count\": 2, \"chance\": 100}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "darkened_comb",
							"{\"ingredient\": \"good-old-times:darkened_comb\", \"time\": 80, \"products\": [{\"id\": \"good-old-times:charged_drop\", \"chance\": 100}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "omega_comb",
							"{\"ingredient\": \"good-old-times:omega_comb\", \"time\": 400, \"products\": [{\"id\": \"good-old-times:omega_drop\", \"chance\": 100}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "wheaten_comb",
							"{\"ingredient\": \"good-old-times:wheaten_comb\", \"time\": 20, \"products\": [{\"id\": \"good-old-times:honey_drop\", \"chance\": 20}, {\"id\": \"good-old-times:beeswax\", \"chance\": 20}, {\"id\": \"minecraft:wheat\", \"chance\": 80}]}");
					TableRecipes.accept(output, registries, "forestry_centrifuge", "silky_propolis",
							"{\"ingredient\": \"good-old-times:silky_propolis\", \"time\": 5, \"products\": [{\"id\": \"good-old-times:silk_wisp\", \"chance\": 50}, {\"id\": \"good-old-times:propolis\", \"chance\": 50}]}");
					TableRecipes.accept(output, registries, "forestry_squeezer", "honey_drop",
							"{\"ingredients\": [{\"ingredient\": \"good-old-times:honey_drop\"}], \"time\": 10, \"fluid\": \"good-old-times:honey\", \"amount\": 100, \"remnant\": {\"id\": \"good-old-times:propolis\"}, \"chance\": 5}");
					TableRecipes.accept(output, registries, "forestry_squeezer", "honeydew",
							"{\"ingredients\": [{\"ingredient\": \"good-old-times:honeydew\"}], \"time\": 10, \"fluid\": \"good-old-times:honey\", \"amount\": 100}");
					TableRecipes.accept(output, registries, "forestry_squeezer", "phosphor_with_cobblestone",
							"{\"ingredients\": [{\"ingredient\": \"good-old-times:phosphor\", \"count\": 2}, {\"ingredient\": \"minecraft:cobblestone\"}], \"time\": 10, \"fluid\": \"minecraft:lava\", \"amount\": 1600}");
					TableRecipes.accept(output, registries, "forestry_squeezer", "phosphor_with_sand",
							"{\"ingredients\": [{\"ingredient\": \"good-old-times:phosphor\", \"count\": 2}, {\"ingredient\": \"minecraft:sand\"}], \"time\": 10, \"fluid\": \"minecraft:lava\", \"amount\": 2000}");
					TableRecipes.accept(output, registries, "forestry_squeezer", "phosphor_with_dirt",
							"{\"ingredients\": [{\"ingredient\": \"good-old-times:phosphor\", \"count\": 2}, {\"ingredient\": \"minecraft:dirt\"}], \"time\": 10, \"fluid\": \"minecraft:lava\", \"amount\": 1600}");
					TableRecipes.accept(output, registries, "forestry_fermenter", "honeydew_with_honey",
							"{\"ingredient\": \"good-old-times:honeydew\", \"value\": 500, \"fluid\": \"good-old-times:honey\", \"modifier\": 1.0, \"result\": \"good-old-times:mead\"}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "woven_silk",
							"{\"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:silk_wisp\"}, \"result\": {\"id\": \"good-old-times:woven_silk\"}, \"fluid\": \"minecraft:water\", \"amount\": 500, \"time\": 10}");
					squeezeCapsules(output, registries, ForestryContainers.WAX_CAPSULE, ForestryBeeProducts.BEESWAX);
					squeezeCapsules(output, registries, ForestryContainers.REFRACTORY_CAPSULE, ForestryBeeProducts.REFRACTORY_WAX);
				}

				/** Every filled form of a capsule gives its liquid back and, now and then, the wax it is made of. */
				private void squeezeCapsules(RecipeOutput output, HolderLookup.Provider registries, LiquidContainerItem empty, Item wax) {
					for (LiquidContainerItem filled : ForestryContainers.all()) {
						if (filled.row() != null && filled.row().empty().equals(id(empty).toString())) {
							TableRecipes.accept(output, registries, "forestry_squeezer", id(filled).getPath(),
									"""
											{"ingredients": [{"ingredient": "%s"}], "time": 10, "fluid": "%s", "amount": %d,
											"remnant": {"id": "%s"}, "chance": 10}"""
											.formatted(id(filled), filled.row().fluid(), LiquidContainers.UNITS, id(wax)));
						}
					}
				}

				private static Identifier id(Item item) {
					return BuiltInRegistries.ITEM.getKey(item);
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry bee products machine recipes";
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
			Identifier comb = twoLayers(generators, "comb");
			tinted(generators, ForestryBeeProducts.HONEY_COMB, comb, 15258986, 16752939);
			tinted(generators, ForestryBeeProducts.COCOA_COMB, comb, 6766614, 16758315);
			tinted(generators, ForestryBeeProducts.SIMMERING_COMB, comb, 9967897, 16758315);
			tinted(generators, ForestryBeeProducts.STRINGY_COMB, comb, 13155943, 12429630);
			tinted(generators, ForestryBeeProducts.FROZEN_COMB, comb, 16383999, 8114616);
			tinted(generators, ForestryBeeProducts.DRIPPING_COMB, comb, 14448147, 16776960);
			tinted(generators, ForestryBeeProducts.SILKY_COMB, comb, 5277959, 14548736);
			tinted(generators, ForestryBeeProducts.PARCHED_COMB, comb, 14466579, 16776960);
			tinted(generators, ForestryBeeProducts.MYSTERIOUS_COMB, comb, 1447446, 14719487);
			tinted(generators, ForestryBeeProducts.IRRADIATED_COMB, comb, 15400947, 15662848);
			tinted(generators, ForestryBeeProducts.POWDERY_COMB, comb, 15000804, 16777215);
			tinted(generators, ForestryBeeProducts.REDDENED_COMB, comb, 4915200, 6422759);
			tinted(generators, ForestryBeeProducts.DARKENED_COMB, comb, 3487029, 3402699);
			tinted(generators, ForestryBeeProducts.OMEGA_COMB, comb, 1644825, 7196662);
			tinted(generators, ForestryBeeProducts.WHEATEN_COMB, comb, 16711567, 16777215);
			Identifier drop = twoLayers(generators, "drop");
			tinted(generators, ForestryBeeProducts.HONEY_DROP, drop, 15512621, 15255572);
			tinted(generators, ForestryBeeProducts.CHARGED_DROP, drop, 8389893, 10225415);
			tinted(generators, ForestryBeeProducts.OMEGA_DROP, drop, 1644825, 4885671);
			Identifier pollen = twoLayers(generators, "pollen");
			tinted(generators, ForestryBeeProducts.POLLEN, pollen, 10652197, 10652197);
			tinted(generators, ForestryBeeProducts.CRYSTALLINE_POLLEN, pollen, 16777215, 12975871);
			Identifier propolis = ModelTemplates.FLAT_ITEM.create(GoodOldTimes.id("item/propolis"),
					TextureMapping.layer0(texture("propolis")), generators.modelOutput);
			tinted(generators, ForestryBeeProducts.PROPOLIS, propolis, 12956238);
			tinted(generators, ForestryBeeProducts.STICKY_PROPOLIS, propolis, 13012567);
			tinted(generators, ForestryBeeProducts.PULSATING_PROPOLIS, propolis, 2936241);
			tinted(generators, ForestryBeeProducts.SILKY_PROPOLIS, propolis, 14548736);
			generators.generateFlatItem(ForestryBeeProducts.BEESWAX, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryBeeProducts.REFRACTORY_WAX, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryBeeProducts.HONEYDEW, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryBeeProducts.ROYAL_JELLY, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryBeeProducts.PHOSPHOR, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryBeeProducts.PULSATING_DUST, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryBeeProducts.PULSATING_MESH, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryBeeProducts.SILK_WISP, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryBeeProducts.WOVEN_SILK, ModelTemplates.FLAT_ITEM);
		}

		/** The model {@code item/<name>} that draws {@code <name>_base} under {@code <name>_overlay}. */
		private static Identifier twoLayers(ItemModelGenerators generators, String name) {
			return ModelTemplates.TWO_LAYERED_ITEM.create(GoodOldTimes.id("item/" + name),
					TextureMapping.layered(texture(name + "_base"), texture(name + "_overlay")), generators.modelOutput);
		}

		private static Material texture(String name) {
			return new Material(GoodOldTimes.id("item/" + name));
		}

		/** The item draws {@code model} with one constant colour per layer. */
		private static void tinted(ItemModelGenerators generators, Item item, Identifier model, int... colours) {
			generators.itemModelOutput.accept(item, ItemModelUtils.tintedModel(model,
					Arrays.stream(colours).mapToObj(ItemModelUtils::constantTint).toArray(ItemTintSource[]::new)));
		}

		@Override
		public String getName() {
			return "Forestry bee products models";
		}
	}
}
