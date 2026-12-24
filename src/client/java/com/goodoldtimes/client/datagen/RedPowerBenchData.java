package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerBench;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricAdvancementProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/** Data of RedPower 2's project table, added from {@link RedPowerData}. */
final class RedPowerBenchData {
	private RedPowerBenchData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Advancements::new);
	}

	/** Stone above, a crafting table and a chest below it, between planks of any wood. */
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
					shaped(RecipeCategory.DECORATIONS, RedPowerBench.PROJECT_TABLE_ITEM)
							.pattern("SSS").pattern("WTW").pattern("WCW")
							.define('S', Items.STONE)
							.define('W', ItemTags.PLANKS)
							.define('T', Items.CRAFTING_TABLE)
							.define('C', Items.CHEST)
							.unlockedBy("has_crafting_table", has(Items.CRAFTING_TABLE))
							.save(output);
				}
			};
		}

		@Override
		public String getName() {
			return "RedPower project table recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(RedPowerBench.PROJECT_TABLE);
		}

		@Override
		public String getName() {
			return "RedPower project table loot";
		}
	}

	/** One more advancement of the "RedPower 2" tab, whose root is written by {@link RedPowerAlloyData}. */
	static final class Advancements extends FabricAdvancementProvider {
		private static final String NAME = "redpower/project_table";
		private static final String KEY = "advancements.good-old-times.redpower.project_table.";

		Advancements(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generateAdvancement(HolderLookup.Provider registries, Consumer<AdvancementHolder> writer) {
			// Only the id of a parent is written, so an empty holder stands for the root.
			AdvancementHolder root = Advancement.Builder.advancement().build(GoodOldTimes.id("redpower/root"));
			writer.accept(Advancement.Builder.advancement().parent(root)
					.display(RedPowerBench.PROJECT_TABLE_ITEM, Component.translatable(KEY + "title"), Component.translatable(KEY + "description"),
							AdvancementType.TASK, true, true, false)
					.addCriterion("has", InventoryChangeTrigger.TriggerInstance.hasItems(
							ItemPredicate.Builder.item().of(registries.lookupOrThrow(Registries.ITEM), RedPowerBench.PROJECT_TABLE_ITEM)))
					.build(GoodOldTimes.id(NAME)));
		}

		@Override
		public String getName() {
			return "RedPower project table advancements";
		}
	}

	/** A cube with its own top, bottom, front and sides; the block state turns the front to {@code facing}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Block table = RedPowerBench.PROJECT_TABLE;
			Identifier model = ModelTemplates.CUBE_ORIENTABLE_TOP_BOTTOM.create(table, TextureMapping.orientableCubeOnlyTop(table)
					.put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(table, "_bottom")), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(table, BlockModelGenerators.plainVariant(model))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(table, model);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "RedPower project table models";
		}
	}
}
