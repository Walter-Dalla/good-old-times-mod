package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.redpower.RedPowerTools;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.advancements.predicates.entity.EntityTypePredicate;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypeIds;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.AddValue;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;

/** Data of RedPower 2's tools and enchantment, added from {@link RedPowerData}. */
final class RedPowerToolsData {
	private RedPowerToolsData() {
	}

	/** Queues into {@link CoreData}; called only from its static initializer, through {@link RedPowerData#worldgen}. */
	static void worldgen() {
		CoreData.enchantments(RedPowerToolsData::disjunction);
	}

	/**
	 * Disjunction: any sword, weight 10, levels 1 to 5, from 5 + 8 a level to 20 more, 6 of damage a
	 * level to an enderman, alone among the damage enchantments. Not to the ender dragon: in 1.2.5 no damage
	 * enchantment acted on the parts of its body, which are what a player hits.
	 */
	private static void disjunction(BootstrapContext<Enchantment> context) {
		HolderGetter<EntityType<?>> entities = context.lookup(Registries.ENTITY_TYPE);
		HolderSet<EntityType<?>> targets = HolderSet.direct(entities.getOrThrow(EntityTypeIds.ENDERMAN));
		context.register(RedPowerTools.DISJUNCTION, Enchantment.enchantment(Enchantment.definition(
						context.lookup(Registries.ITEM).getOrThrow(ItemTags.SWORDS), 10, 5,
						Enchantment.dynamicCost(13, 8), Enchantment.dynamicCost(33, 8), 2, EquipmentSlotGroup.MAINHAND))
				.exclusiveWith(context.lookup(Registries.ENCHANTMENT).getOrThrow(EnchantmentTags.DAMAGE_EXCLUSIVE))
				.withEffect(EnchantmentEffectComponents.DAMAGE, new AddValue(LevelBasedValue.perLevel(6.0F)),
						LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
								EntityPredicate.Builder.entity().entityType(new EntityTypePredicate(targets))))
				.build(RedPowerTools.DISJUNCTION.identifier()));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		for (RedPowerTools.GemTools tools : RedPowerTools.gemTools()) {
			CoreData.itemTag(ItemTags.PICKAXES, tools.pickaxe());
			CoreData.itemTag(ItemTags.AXES, tools.axe());
			CoreData.itemTag(ItemTags.SHOVELS, tools.shovel());
			CoreData.itemTag(ItemTags.SWORDS, tools.sword());
			CoreData.itemTag(ItemTags.HOES, tools.hoe());
		}
		CoreData.itemTag(ItemTags.SWORDS, RedPowerTools.ATHAME);
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
		pack.addProvider(EnchantmentTagsData::new);
	}

	/** The only writer of enchantment tags of the pack: Disjunction as the game's own sword enchantments of the table. */
	static final class EnchantmentTagsData extends FabricTagsProvider<Enchantment> {
		EnchantmentTagsData(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, Registries.ENCHANTMENT, registries);
		}

		@Override
		protected void addTags(HolderLookup.Provider registries) {
			builder(EnchantmentTags.DAMAGE_EXCLUSIVE).add(RedPowerTools.DISJUNCTION);
			builder(EnchantmentTags.NON_TREASURE).add(RedPowerTools.DISJUNCTION);
			builder(EnchantmentTags.IN_ENCHANTING_TABLE).add(RedPowerTools.DISJUNCTION);
		}

		@Override
		public String getName() {
			return "RedPower enchantment tags";
		}
	}

	/** Each recipe is saved under its result's id and unlocked by its material. */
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
					for (RedPowerTools.GemTools tools : RedPowerTools.gemTools()) {
						tool(RecipeCategory.TOOLS, tools.pickaxe(), tools.gem(), "MMM", " S ", " S ");
						tool(RecipeCategory.TOOLS, tools.axe(), tools.gem(), "MM", "MS", " S");
						tool(RecipeCategory.TOOLS, tools.shovel(), tools.gem(), "M", "S", "S");
						tool(RecipeCategory.COMBAT, tools.sword(), tools.gem(), "M", "M", "S");
						tool(RecipeCategory.TOOLS, tools.hoe(), tools.gem(), "MM", " S", " S");
					}
					sickle(RedPowerTools.WOODEN_SICKLE, ItemTags.PLANKS);
					sickle(RedPowerTools.STONE_SICKLE, ItemTags.STONE_TOOL_MATERIALS);
					sickle(RedPowerTools.IRON_SICKLE, ConventionalItemTags.IRON_INGOTS);
					sickle(RedPowerTools.GOLDEN_SICKLE, ConventionalItemTags.GOLD_INGOTS);
					sickle(RedPowerTools.DIAMOND_SICKLE, ConventionalItemTags.DIAMOND_GEMS);
					sickle(RedPowerTools.RUBY_SICKLE, RedPowerTools.RUBY.gem());
					sickle(RedPowerTools.EMERALD_SICKLE, RedPowerTools.EMERALD.gem());
					sickle(RedPowerTools.SAPPHIRE_SICKLE, RedPowerTools.SAPPHIRE.gem());
					tool(RecipeCategory.COMBAT, RedPowerTools.ATHAME, CoreTags.SILVER_INGOTS, "M", "S");
				}

				private void sickle(Item result, TagKey<Item> material) {
					tool(RecipeCategory.TOOLS, result, material, " M ", "  M", "SM ");
				}

				/** The material ({@code M}) and sticks ({@code S}) in {@code rows}. */
				private void tool(RecipeCategory category, Item result, TagKey<Item> material, String... rows) {
					ShapedRecipeBuilder builder = shaped(category, result);
					for (String row : rows) {
						builder.pattern(row);
					}
					builder.define('M', material).define('S', Items.STICK).unlockedBy("has_material", has(material)).save(output, key(result));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(Item result) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(BuiltInRegistries.ITEM.getKey(result).getPath()));
		}

		@Override
		public String getName() {
			return "RedPower tools recipes";
		}
	}

	/** Each tool is held like the game's tools, textured by {@code item/<id>}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			RedPowerTools.gemTools().forEach(tools -> tools.items().forEach(item -> handheld(generators, item)));
			RedPowerTools.sickles().forEach(item -> handheld(generators, item));
			handheld(generators, RedPowerTools.ATHAME);
		}

		private static void handheld(ItemModelGenerators generators, Item item) {
			generators.generateFlatItem(item, ModelTemplates.FLAT_HANDHELD_ITEM);
		}

		@Override
		public String getName() {
			return "RedPower tools models";
		}
	}
}
