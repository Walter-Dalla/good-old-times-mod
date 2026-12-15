package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.redpower.AlloyFurnaceBlock;
import com.goodoldtimes.redpower.AlloyRecipe;
import com.goodoldtimes.redpower.RedPowerAlloy;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.redpower.RedPowerOres;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricAdvancementProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/** Data of RedPower 2's alloy furnace, added from {@link RedPowerData}. */
final class RedPowerAlloyData {
	private static final TagKey<Item> TIN_NUGGETS = item("nuggets/tin");
	private static final TagKey<Item> SILVER_NUGGETS = item("nuggets/silver");

	private RedPowerAlloyData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(AlloyRecipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Advancements::new);
	}

	private static TagKey<Item> item(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	/** Eight blocks of bricks around an empty centre. */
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
					shaped(RecipeCategory.DECORATIONS, RedPowerAlloy.ALLOY_FURNACE_ITEM)
							.pattern("###").pattern("# #").pattern("###")
							.define('#', Items.BRICKS)
							.unlockedBy("has_bricks", has(Items.BRICKS))
							.save(output);
				}
			};
		}

		@Override
		public String getName() {
			return "RedPower alloy recipes";
		}
	}

	/**
	 * The 39 recipes of the furnace, under {@code recipe/alloy_smelting/}. When two match, the furnace
	 * makes the one with the lowest id, so an id also says which comes first. No advancements.
	 */
	static final class AlloyRecipes extends FabricRecipeProvider {
		AlloyRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					alloys();
					scrap();
					nuggetsAndWires();
					silicon();
				}

				private void alloys() {
					// Iron is taken before copper: "from" sorts before "with".
					alloy("red_alloy_ingot_from_iron_ingot", RedPowerMaterials.RED_ALLOY_INGOT, 1, part(Items.REDSTONE, 4), part(Items.IRON_INGOT, 1));
					alloy("red_alloy_ingot_with_copper_ingot", RedPowerMaterials.RED_ALLOY_INGOT, 1,
							part(Items.REDSTONE, 4), part(ConventionalItemTags.COPPER_INGOTS, 1));
					alloy("brass_ingot", RedPowerMaterials.BRASS_INGOT, 4, part(CoreTags.TIN_INGOTS, 1), part(ConventionalItemTags.COPPER_INGOTS, 3));
					alloy("tinplate", RedPowerMaterials.TINPLATE, 4, part(CoreTags.TIN_INGOTS, 1), part(Items.IRON_INGOT, 2));
					alloy("blue_alloy_ingot", RedPowerMaterials.BLUE_ALLOY_INGOT, 1, part(CoreTags.SILVER_INGOTS, 1), part(RedPowerOres.NIKOLITE, 4));
				}

				private void scrap() {
					melt(Items.RAIL, 8, Items.IRON_INGOT, 3);
					melt(Items.BUCKET, 1, Items.IRON_INGOT, 3);
					melt(Items.MINECART, 1, Items.IRON_INGOT, 5);
					melt(Items.IRON_DOOR, 1, Items.IRON_INGOT, 6);
					melt(Items.IRON_BARS, 8, Items.IRON_INGOT, 3);
					melt(Items.IRON_SWORD, 1, Items.IRON_INGOT, 2);
					melt(Items.IRON_PICKAXE, 1, Items.IRON_INGOT, 3);
					melt(Items.IRON_AXE, 1, Items.IRON_INGOT, 3);
					melt(Items.IRON_SHOVEL, 1, Items.IRON_INGOT, 1);
					melt(Items.IRON_HOE, 1, Items.IRON_INGOT, 2);
					melt(Items.IRON_HELMET, 1, Items.IRON_INGOT, 5);
					melt(Items.IRON_CHESTPLATE, 1, Items.IRON_INGOT, 8);
					melt(Items.IRON_LEGGINGS, 1, Items.IRON_INGOT, 7);
					melt(Items.IRON_BOOTS, 1, Items.IRON_INGOT, 4);
					melt(Items.GOLDEN_SWORD, 1, Items.GOLD_INGOT, 2);
					melt(Items.GOLDEN_PICKAXE, 1, Items.GOLD_INGOT, 3);
					melt(Items.GOLDEN_AXE, 1, Items.GOLD_INGOT, 3);
					melt(Items.GOLDEN_SHOVEL, 1, Items.GOLD_INGOT, 1);
					melt(Items.GOLDEN_HOE, 1, Items.GOLD_INGOT, 2);
					melt(Items.GOLDEN_HELMET, 1, Items.GOLD_INGOT, 5);
					melt(Items.GOLDEN_CHESTPLATE, 1, Items.GOLD_INGOT, 8);
					melt(Items.GOLDEN_LEGGINGS, 1, Items.GOLD_INGOT, 7);
					melt(Items.GOLDEN_BOOTS, 1, Items.GOLD_INGOT, 4);
				}

				private void nuggetsAndWires() {
					alloy("gold_ingot_from_gold_nugget", Items.GOLD_INGOT, 1, part(ConventionalItemTags.GOLD_NUGGETS, 9));
					alloy("iron_ingot_from_iron_nugget", Items.IRON_INGOT, 1, part(ConventionalItemTags.IRON_NUGGETS, 9));
					alloy("silver_ingot_from_silver_nugget", CoreItems.SILVER_INGOT, 1, part(SILVER_NUGGETS, 9));
					alloy("copper_ingot_from_copper_nugget", Items.COPPER_INGOT, 1, part(ConventionalItemTags.COPPER_NUGGETS, 9));
					alloy("tin_ingot_from_tin_nugget", CoreItems.TIN_INGOT, 1, part(TIN_NUGGETS, 9));
					melt(RedPowerMaterials.FINE_COPPER_WIRE, 1, Items.COPPER_INGOT, 1);
					melt(RedPowerMaterials.FINE_IRON_WIRE, 1, Items.IRON_INGOT, 1);
				}

				private void silicon() {
					alloy("silicon_boule_from_coal", RedPowerMaterials.SILICON_BOULE, 1, part(Items.COAL, 8), part(Items.SAND, 8));
					alloy("silicon_boule_from_charcoal", RedPowerMaterials.SILICON_BOULE, 1, part(Items.CHARCOAL, 8), part(Items.SAND, 8));
					alloy("blue_doped_wafer", RedPowerMaterials.BLUE_DOPED_WAFER, 1,
							part(RedPowerMaterials.SILICON_WAFER, 1), part(RedPowerOres.NIKOLITE, 4));
					alloy("red_doped_wafer", RedPowerMaterials.RED_DOPED_WAFER, 1, part(RedPowerMaterials.SILICON_WAFER, 1), part(Items.REDSTONE, 4));
				}

				/** {@code taken} of one item back to ingots, as {@code <ingot>_from_<item>}. */
				private void melt(Item input, int taken, Item ingot, int count) {
					alloy(path(ingot) + "_from_" + path(input), ingot, count, part(input, taken));
				}

				private void alloy(String name, Item result, int count, AlloyRecipe.Part... parts) {
					output.accept(ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(AlloyRecipe.ID.getPath() + "/" + name)),
							new AlloyRecipe(List.of(parts), new ItemStackTemplate(result, count)), null);
				}

				private AlloyRecipe.Part part(Item item, int count) {
					return new AlloyRecipe.Part(Ingredient.of(item), count);
				}

				private AlloyRecipe.Part part(TagKey<Item> items, int count) {
					return new AlloyRecipe.Part(tag(items), count);
				}
			};
		}

		private static String path(Item item) {
			return BuiltInRegistries.ITEM.getKey(item).getPath();
		}

		@Override
		public String getName() {
			return "RedPower alloy smelting recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(RedPowerAlloy.ALLOY_FURNACE);
		}

		@Override
		public String getName() {
			return "RedPower alloy loot";
		}
	}

	/** The "RedPower 2" tab, under {@code advancement/redpower/}: each one is earned by having an item. */
	static final class Advancements extends FabricAdvancementProvider {
		Advancements(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generateAdvancement(HolderLookup.Provider registries, Consumer<AdvancementHolder> writer) {
			HolderGetter<Item> items = registries.lookupOrThrow(Registries.ITEM);
			AdvancementHolder root = save(writer, "root", Advancement.Builder.advancement()
					.rootDisplay(RedPowerAlloy.ALLOY_FURNACE_ITEM, text("root", "title"), text("root", "description"),
							GoodOldTimes.id("block/alloy_furnace_side"), AdvancementType.TASK, false, false, false), items, Items.BRICKS);
			AdvancementHolder furnace = task(writer, "alloy_furnace", root, items, RedPowerAlloy.ALLOY_FURNACE_ITEM);
			task(writer, "red_alloy", furnace, items, RedPowerMaterials.RED_ALLOY_INGOT);
			task(writer, "blue_alloy", furnace, items, RedPowerMaterials.BLUE_ALLOY_INGOT);
			task(writer, "brass", furnace, items, RedPowerMaterials.BRASS_INGOT);
		}

		/** An advancement with the wanted item as its icon. */
		private static AdvancementHolder task(Consumer<AdvancementHolder> writer, String name, AdvancementHolder parent, HolderGetter<Item> items,
				Item wanted) {
			return save(writer, name, Advancement.Builder.advancement().parent(parent)
					.display(wanted, text(name, "title"), text(name, "description"), AdvancementType.TASK, true, true, false), items, wanted);
		}

		private static AdvancementHolder save(Consumer<AdvancementHolder> writer, String name, Advancement.Builder builder, HolderGetter<Item> items,
				Item wanted) {
			AdvancementHolder holder = builder
					.addCriterion("has", InventoryChangeTrigger.TriggerInstance.hasItems(ItemPredicate.Builder.item().of(items, wanted)))
					.build(GoodOldTimes.id("redpower/" + name));
			writer.accept(holder);
			return holder;
		}

		private static Component text(String name, String part) {
			return Component.translatable("advancements.good-old-times.redpower." + name + "." + part);
		}

		@Override
		public String getName() {
			return "RedPower alloy advancements";
		}
	}

	/** One cube unlit and one lit, which differ in the front; the block state turns the front to {@code facing}. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Block furnace = RedPowerAlloy.ALLOY_FURNACE;
			Identifier unlit = ModelTemplates.CUBE_ORIENTABLE.create(furnace, TextureMapping.orientableCubeOnlyTop(furnace), generators.modelOutput);
			Identifier lit = ModelTemplates.CUBE_ORIENTABLE.createWithSuffix(furnace, "_lit", TextureMapping.orientableCubeOnlyTop(furnace)
					.put(TextureSlot.FRONT, TextureMapping.getBlockTexture(furnace, "_front_lit")), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(furnace)
					.with(PropertyDispatch.initial(AlloyFurnaceBlock.LIT)
							.select(false, BlockModelGenerators.plainVariant(unlit))
							.select(true, BlockModelGenerators.plainVariant(lit)))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(furnace, unlit);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "RedPower alloy models";
		}
	}
}
