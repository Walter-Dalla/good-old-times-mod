package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.CfPackItem;
import com.goodoldtimes.ic2.FoamWallBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Armor;
import com.goodoldtimes.ic2.Ic2Crops;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Explosives;
import com.goodoldtimes.ic2.Ic2Foam;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Reactor;
import com.goodoldtimes.ic2.MachineRecipe;
import com.goodoldtimes.ic2.PainterItem;
import com.goodoldtimes.ic2.SprayerItem;
import com.goodoldtimes.ic2.SprayerRefillRecipe;
import com.goodoldtimes.ic2.ToolboxItem;
import com.goodoldtimes.ic2.energy.CableType;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.ItemLike;

/**
 * Data of the IndustrialCraft 2 construction foam: recipes and models. Called from
 * {@link Ic2Data#addProviders}.
 */
final class Ic2FoamData {
	private Ic2FoamData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
		// The items that say whether they fit in the toolbox, as 1.95b's own items answered.
		CoreData.itemTag(ToolboxItem.BOXABLE, Ic2ElectricItems.RE_BATTERY, Ic2ElectricItems.SINGLE_USE_BATTERY, Ic2Explosives.DYNAMITE,
				Ic2Explosives.STICKY_DYNAMITE, Ic2Crops.FERTILIZER, Ic2Crops.HYDRATION_CELL);
		for (CableType type : CableType.values()) {
			CoreData.itemTag(ToolboxItem.BOXABLE, Ic2.cableItem(type));
		}
		CoreData.itemTag(ToolboxItem.NOT_BOXABLE, Ic2Foam.TOOLBOX, Ic2Armor.FUEL_CAN, Ic2Armor.FILLED_FUEL_CAN, Ic2Reactor.URANIUM_CELL,
				Ic2Materials.COOLANT_CELL, Ic2Reactor.DEPLETED_ISOTOPE_CELL, Ic2Reactor.REACTOR_PLATING, Ic2Reactor.HEAT_DISPERSER);
	}

	private static ResourceKey<Recipe<?>> key(String id) {
		return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
	}

	/** A component patch that sets the damage, for a result or an ingredient that is a partly spent item. */
	static DataComponentPatch damaged(int damage) {
		return DataComponentPatch.builder().set(DataComponents.DAMAGE, damage).build();
	}

	/**
	 * Saves a shaped recipe whose result carries {@code components} (the vanilla builder writes only
	 * a plain item); {@code rows} are the pattern's rows separated by {@code /}.
	 */
	static void shapedWithComponents(RecipeOutput output, String id, Item result, DataComponentPatch components, String rows,
			Map<Character, Ingredient> key, String criterionName, Criterion<?> criterion) {
		List<String> pattern = List.of(rows.split("/"));
		ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(output.lookup(Registries.ITEM), RecipeCategory.TOOLS, result);
		pattern.forEach(builder::pattern);
		key.forEach(builder::define);
		builder.unlockedBy(criterionName, criterion);
		builder.save(new WithResult(output, ShapedRecipePattern.of(key, pattern), new ItemStackTemplate(result, components)), key(id));
	}

	/**
	 * The foam (shapeless, three from clay dust, water, redstone and coal dust), the pellet
	 * (compressor, from foam), the sprayer (cobblestone and a stick, born empty) and the CF pack
	 * (two empty sprayers, a circuit, tin and four empty fuel cans; born half full), the blank painter (wool and iron) and the 16 painters (a blank painter and a dye).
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
					foam(Items.WATER_BUCKET, "construction_foam");
					foam(Ic2Materials.WATER_CELL, "construction_foam_from_water_cell");
					Ic2MachinesData.MachineRecipeBuilder.of(MachineRecipe.Process.COMPRESSING, Ingredient.of(Ic2Foam.CONSTRUCTION_FOAM_ITEM),
							Ic2Foam.CF_PELLET, 1).save(output, "construction_foam");
					shapedWithComponents(output, "cf_sprayer", Ic2Foam.CF_SPRAYER, damaged(SprayerItem.EMPTY), "SS /Ss /  S",
							Map.of('S', Ingredient.of(Items.COBBLESTONE), 's', Ingredient.of(Items.STICK)), "has_cobblestone",
							has(Items.COBBLESTONE));
					Ingredient emptySprayer = DefaultCustomIngredients.components(Ingredient.of(Ic2Foam.CF_SPRAYER), damaged(SprayerItem.EMPTY));
					shapedWithComponents(output, "cf_pack", Ic2Foam.CF_PACK, damaged(CfPackItem.CRAFTED), "SCS/FTF/F F",
							Map.of('S', emptySprayer, 'C', Ingredient.of(Ic2Materials.ELECTRONIC_CIRCUIT), 'F', Ingredient.of(Ic2Armor.FUEL_CAN),
									'T', tag(CoreTags.TIN_INGOTS)), "has_cf_sprayer", has(Ic2Foam.CF_SPRAYER));
					SpecialRecipeBuilder.special(() -> SprayerRefillRecipe.INSTANCE).save(output, key("sprayer_refill"));
					shaped(RecipeCategory.TOOLS, Ic2Foam.PAINTER).pattern(" CC").pattern(" IC").pattern("I  ")
							.define('C', ItemTags.WOOL).define('I', Items.IRON_INGOT)
							.unlockedBy("has_iron_ingot", has(Items.IRON_INGOT)).save(output, key("painter"));
					for (PainterItem painter : Ic2Foam.painters()) {
						// The blue painter takes any blue dye, as 1.95b took every dye the ore dictionary called blue.
						Ingredient dye = painter.colour() == DyeColor.BLUE ? tag(ConventionalItemTags.BLUE_DYES)
								: Ingredient.of(Items.DYE.pick(painter.colour()));
						shapeless(RecipeCategory.TOOLS, painter).requires(Ic2Foam.PAINTER).requires(dye)
								.unlockedBy("has_painter", has(Ic2Foam.PAINTER))
								.save(output, key(BuiltInRegistries.ITEM.getKey(painter).getPath()));
					}
					shaped(RecipeCategory.TOOLS, Ic2Foam.TOOLBOX).pattern("ICI").pattern("III")
							.define('C', Items.CHEST).define('I', Ic2MaterialsData.REFINED_IRON_INGOTS)
							.unlockedBy("has_refined_iron_ingot", has(Ic2MaterialsData.REFINED_IRON_INGOTS)).save(output, key("toolbox"));
				}

				private void foam(ItemLike water, String id) {
					shapeless(RecipeCategory.BUILDING_BLOCKS, Ic2Foam.CONSTRUCTION_FOAM_ITEM, 3)
							.requires(Ic2Materials.CLAY_DUST)
							.requires(water)
							.requires(Items.REDSTONE)
							.requires(Ic2Materials.COAL_DUST)
							.unlockedBy("has_clay_dust", has(Ic2Materials.CLAY_DUST))
							.save(output, key(id));
				}
			};
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 foam recipes";
		}
	}

	/** Passes everything through, with the shaped recipe's result replaced by {@code result}. */
	private record WithResult(RecipeOutput output, ShapedRecipePattern pattern, ItemStackTemplate result) implements RecipeOutput {
		@Override
		public void accept(ResourceKey<Recipe<?>> id, Recipe<?> recipe, AdvancementHolder advancement) {
			if (!(recipe instanceof ShapedRecipe shaped)) {
				throw new IllegalStateException("not a shaped recipe: " + id);
			}
			output.accept(id, new ShapedRecipe(new Recipe.CommonInfo(shaped.showNotification()),
					new CraftingRecipe.CraftingBookInfo(shaped.category(), shaped.group()), pattern, result), advancement);
		}

		@Override
		public Advancement.Builder advancement() {
			return output.advancement();
		}

		@Override
		public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> registry) {
			return output.lookup(registry);
		}

		/** Deprecated in the game, but abstract: passed through as the rest. */
		@Override
		@SuppressWarnings("deprecation")
		public <S> Stream<Holder.Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> registry) {
			return output.listContextElements(registry);
		}

		@Override
		public Identifier getRecipeIdentifier(Identifier identifier) {
			return output.getRecipeIdentifier(identifier);
		}
	}

	/** The foam one texture all round; the wall one cube per colour ({@code construction_foam_wall_<colour>}); the painters flat, held as tools. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(Ic2Foam.CONSTRUCTION_FOAM);
			FoamWallBlock wall = Ic2Foam.CONSTRUCTION_FOAM_WALL;
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(wall).with(PropertyDispatch.initial(FoamWallBlock.COLOR)
					.generate(color -> {
						String suffix = "_" + color.getName();
						Identifier model = ModelTemplates.CUBE_ALL.createWithSuffix(wall, suffix,
								TextureMapping.cube(TextureMapping.getBlockTexture(wall, suffix)), generators.modelOutput);
						return BlockModelGenerators.plainVariant(model);
					})));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Foam.CF_PELLET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Foam.CF_SPRAYER, ModelTemplates.FLAT_HANDHELD_ITEM);
			generators.generateFlatItem(Ic2Foam.CF_PACK, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Foam.PAINTER, ModelTemplates.FLAT_HANDHELD_ITEM);
			for (PainterItem painter : Ic2Foam.painters()) {
				generators.generateFlatItem(painter, ModelTemplates.FLAT_HANDHELD_ITEM);
			}
			// The toolbox is drawn closed while it holds something: item/toolbox_full.
			Identifier open = generators.createFlatItemModel(Ic2Foam.TOOLBOX, ModelTemplates.FLAT_ITEM);
			Identifier closed = generators.createFlatItemModel(Ic2Foam.TOOLBOX, "_full", ModelTemplates.FLAT_ITEM);
			generators.generateBooleanDispatch(Ic2Foam.TOOLBOX, ItemModelUtils.hasComponent(DataComponents.CONTAINER),
					ItemModelUtils.plainModel(closed), ItemModelUtils.plainModel(open));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 foam models";
		}
	}
}
