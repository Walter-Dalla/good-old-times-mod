package com.goodoldtimes.client.datagen;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerSaws;
import com.goodoldtimes.redpower.RedPowerTools;
import com.goodoldtimes.redpower.SawItem;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricAdvancementProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower 2's saws, added from {@link RedPowerData}. */
final class RedPowerSawsData {
	private RedPowerSawsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Advancements::new);
		pack.addProvider(Models::new);
	}

	/** Three sticks over iron, with what gives the saw its edge at the tip. */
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
					shaped(RecipeCategory.TOOLS, RedPowerSaws.IRON_HANDSAW).pattern("WWW").pattern(" II").pattern(" II")
							.define('W', Items.STICK).define('I', Items.IRON_INGOT)
							.unlockedBy("has_iron_ingot", has(Items.IRON_INGOT)).save(output);
					saw(RedPowerSaws.DIAMOND_HANDSAW, 'D', Ingredient.of(Items.DIAMOND));
					saw(RedPowerSaws.RUBY_HANDSAW, 'G', tag(RedPowerTools.RUBY.gem()));
					saw(RedPowerSaws.EMERALD_HANDSAW, 'G', tag(RedPowerTools.EMERALD.gem()));
					saw(RedPowerSaws.SAPPHIRE_HANDSAW, 'G', tag(RedPowerTools.SAPPHIRE.gem()));
				}

				private void saw(SawItem saw, char sign, Ingredient edge) {
					shaped(RecipeCategory.TOOLS, saw).pattern("WWW").pattern(" II").pattern(" " + sign + sign)
							.define('W', Items.STICK).define('I', Items.IRON_INGOT).define(sign, edge)
							.unlockedBy("has_iron_ingot", has(Items.IRON_INGOT)).save(output);
				}
			};
		}

		@Override
		public String getName() {
			return "RedPower saws recipes";
		}
	}

	/** One more advancement of the "RedPower 2" tab, whose root is written by {@link RedPowerAlloyData}. */
	static final class Advancements extends FabricAdvancementProvider {
		private static final String NAME = "redpower/saw";
		private static final String KEY = "advancements.good-old-times.redpower.saw.";

		Advancements(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generateAdvancement(HolderLookup.Provider registries, Consumer<AdvancementHolder> writer) {
			// Only the id of a parent is written, so an empty holder stands for the root.
			AdvancementHolder root = Advancement.Builder.advancement().build(GoodOldTimes.id("redpower/root"));
			writer.accept(Advancement.Builder.advancement().parent(root)
					.display(RedPowerSaws.DIAMOND_HANDSAW, Component.translatable(KEY + "title"), Component.translatable(KEY + "description"),
							AdvancementType.TASK, true, true, false)
					.addCriterion("has", InventoryChangeTrigger.TriggerInstance.hasItems(
							ItemPredicate.Builder.item().of(registries.lookupOrThrow(Registries.ITEM), RedPowerSaws.DIAMOND_HANDSAW)))
					.build(GoodOldTimes.id(NAME)));
		}

		@Override
		public String getName() {
			return "RedPower saws advancements";
		}
	}

	/** Held as the fishing rod is, the other way round from a sword: 1.2.5 turned both with the same flag. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(RedPowerSaws.IRON_HANDSAW, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
			generators.generateFlatItem(RedPowerSaws.RUBY_HANDSAW, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
			generators.generateFlatItem(RedPowerSaws.EMERALD_HANDSAW, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
			generators.generateFlatItem(RedPowerSaws.SAPPHIRE_HANDSAW, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
			generators.generateFlatItem(RedPowerSaws.DIAMOND_HANDSAW, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
		}

		@Override
		public String getName() {
			return "RedPower saws models";
		}
	}
}
