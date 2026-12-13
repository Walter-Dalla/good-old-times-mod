package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Reactor;
import com.goodoldtimes.ic2.ReactorBlock;
import com.goodoldtimes.ic2.generator.GeneratorKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of the IndustrialCraft 2 reactor: models, loot tables and recipes; called from {@link Ic2Data#addProviders}. */
final class Ic2ReactorData {
	private Ic2ReactorData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Recipes::new);
	}

	/**
	 * The crafting-table recipes of the reactor, its chamber and its parts, as the spec's "Receitas"
	 * table lists them; a recipe is saved under its result's id, the second one for the uranium
	 * cell under {@code uranium_cell_from_re_enriched_uranium_cell}. The coolant cell comes from
	 * the extractor (Ic2MachinesData).
	 */
	static final class Recipes extends FabricRecipeProvider {
		/** Damage of the depleted isotope cell made from a near-depleted one: 9999 of 10000 worn. */
		static final int FRESH_ISOTOPE_DAMAGE = 9999;
		private static final TagKey<Item> URANIUM_INGOTS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/uranium"));

		Recipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					Ingredient alloy = Ingredient.of(Ic2Materials.ADVANCED_ALLOY);
					Ingredient copper = tag(ConventionalItemTags.COPPER_INGOTS);
					Ingredient advancedCircuit = Ingredient.of(Ic2Materials.ADVANCED_CIRCUIT);
					Ingredient plating = Ingredient.of(Ic2Reactor.REACTOR_PLATING);

					shaped(RecipeCategory.MISC, Ic2Reactor.NUCLEAR_REACTOR_ITEM).pattern("AcA").pattern("CGC").pattern("AcA")
							.define('A', alloy).define('c', advancedCircuit).define('C', Ingredient.of(Ic2Reactor.REACTOR_CHAMBER_ITEM))
							.define('G', Ingredient.of(Ic2Generators.item(GeneratorKind.GENERATOR)))
							.unlockedBy("has_reactor_chamber", has(Ic2Reactor.REACTOR_CHAMBER_ITEM)).save(output, key("nuclear_reactor"));
					shaped(RecipeCategory.MISC, Ic2Reactor.REACTOR_CHAMBER_ITEM).pattern("ACA").pattern("PMP").pattern("APA")
							.define('A', alloy).define('C', Ingredient.of(Ic2Reactor.HEAT_DISPERSER)).define('P', plating)
							.define('M', Ingredient.of(Ic2Materials.MACHINE_BLOCK_ITEM))
							.unlockedBy("has_reactor_plating", has(Ic2Reactor.REACTOR_PLATING)).save(output, key("reactor_chamber"));
					shaped(RecipeCategory.MISC, Ic2Reactor.REACTOR_PLATING).pattern(" C ").pattern("CAC").pattern(" C ")
							.define('C', copper).define('A', alloy)
							.unlockedBy("has_advanced_alloy", has(Ic2Materials.ADVANCED_ALLOY)).save(output, key("reactor_plating"));
					shaped(RecipeCategory.MISC, Ic2Reactor.HEAT_DISPERSER).pattern("ici").pattern("CPC")
							.define('i', copper).define('c', advancedCircuit).define('C', Ingredient.of(Ic2Materials.COOLANT_CELL)).define('P', plating)
							.unlockedBy("has_reactor_plating", has(Ic2Reactor.REACTOR_PLATING)).save(output, key("heat_disperser"));
					shapeless(RecipeCategory.MISC, Ic2Reactor.URANIUM_CELL).requires(Ic2Materials.EMPTY_CELL).requires(tag(URANIUM_INGOTS))
							.unlockedBy("has_uranium_ingot", has(URANIUM_INGOTS)).save(output, key("uranium_cell"));
					shaped(RecipeCategory.MISC, Ic2Reactor.NEAR_DEPLETED_URANIUM_CELL, 8).pattern("CCC").pattern("CUC").pattern("CCC")
							.define('C', Ingredient.of(Ic2Materials.EMPTY_CELL)).define('U', tag(URANIUM_INGOTS))
							.unlockedBy("has_uranium_ingot", has(URANIUM_INGOTS)).save(output, key("near_depleted_uranium_cell"));
					shapeless(RecipeCategory.MISC, Ic2Reactor.URANIUM_CELL).requires(Ic2Reactor.RE_ENRICHED_URANIUM_CELL)
							.requires(tag(Ic2MaterialsData.COAL_DUSTS))
							.unlockedBy("has_re_enriched_uranium_cell", has(Ic2Reactor.RE_ENRICHED_URANIUM_CELL))
							.save(output, key("uranium_cell_from_re_enriched_uranium_cell"));
					shapeless(RecipeCategory.MISC, new ItemStackTemplate(Ic2Reactor.DEPLETED_ISOTOPE_CELL,
							DataComponentPatch.builder().set(DataComponents.DAMAGE, FRESH_ISOTOPE_DAMAGE).build()))
							.requires(Ic2Reactor.NEAR_DEPLETED_URANIUM_CELL).requires(tag(Ic2MaterialsData.COAL_DUSTS))
							.unlockedBy("has_near_depleted_uranium_cell", has(Ic2Reactor.NEAR_DEPLETED_URANIUM_CELL))
							.save(output, key("depleted_isotope_cell"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String name) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(name));
		}

		@Override
		public String getName() {
			return "IC2 reactor recipes";
		}
	}

	/**
	 * Mined, the reactor drops a fuel generator (in 1.2.5 it was one of the generator block's kinds,
	 * which all dropped the generator but the water mill) and the chamber a machine block.
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropOther(Ic2Reactor.NUCLEAR_REACTOR, Ic2Generators.item(GeneratorKind.GENERATOR));
			dropOther(Ic2Reactor.REACTOR_CHAMBER, Ic2Materials.MACHINE_BLOCK_ITEM);
		}

		@Override
		public String getName() {
			return "IC2 reactor loot";
		}
	}

	/**
	 * The reactor is a cube with {@code block/nuclear_reactor_side} around and
	 * {@code block/nuclear_reactor_top} above and below, the {@code _active} pair while it is on;
	 * the chamber has {@code block/reactor_chamber_side} around and the machine block above and
	 * below. The items show the idle cubes; the parts are flat items, each textured by
	 * {@code item/<id>}.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			ReactorBlock reactor = Ic2Reactor.NUCLEAR_REACTOR;
			Identifier idle = ModelTemplates.CUBE_BOTTOM_TOP.create(reactor, reactorFaces(""), generators.modelOutput);
			Identifier on = ModelTemplates.CUBE_BOTTOM_TOP.createWithSuffix(reactor, "_active", reactorFaces("_active"), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(reactor)
					.with(PropertyDispatch.initial(ReactorBlock.ACTIVE)
							.select(false, BlockModelGenerators.plainVariant(idle))
							.select(true, BlockModelGenerators.plainVariant(on))));
			generators.registerSimpleItemModel(reactor, idle);

			Material casing = TextureMapping.getBlockTexture(Ic2Materials.MACHINE_BLOCK);
			TextureMapping chamberFaces = new TextureMapping()
					.put(TextureSlot.SIDE, TextureMapping.getBlockTexture(Ic2Reactor.REACTOR_CHAMBER, "_side"))
					.put(TextureSlot.TOP, casing)
					.put(TextureSlot.BOTTOM, casing);
			Identifier chamber = ModelTemplates.CUBE_BOTTOM_TOP.create(Ic2Reactor.REACTOR_CHAMBER, chamberFaces, generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(Ic2Reactor.REACTOR_CHAMBER,
					BlockModelGenerators.plainVariant(chamber)));
			generators.registerSimpleItemModel(Ic2Reactor.REACTOR_CHAMBER, chamber);
		}

		private static TextureMapping reactorFaces(String look) {
			Material top = TextureMapping.getBlockTexture(Ic2Reactor.NUCLEAR_REACTOR, "_top" + look);
			return new TextureMapping()
					.put(TextureSlot.SIDE, TextureMapping.getBlockTexture(Ic2Reactor.NUCLEAR_REACTOR, "_side" + look))
					.put(TextureSlot.TOP, top)
					.put(TextureSlot.BOTTOM, top);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : new Item[] {Ic2Reactor.URANIUM_CELL, Ic2Reactor.NEAR_DEPLETED_URANIUM_CELL, Ic2Reactor.DEPLETED_ISOTOPE_CELL,
					Ic2Reactor.RE_ENRICHED_URANIUM_CELL, Ic2Reactor.REACTOR_PLATING, Ic2Reactor.HEAT_DISPERSER}) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "IC2 reactor models";
		}
	}
}
