package com.goodoldtimes.client.datagen;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ee2.Ee2Armor;
import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.armor.MatterArmorItem;
import com.goodoldtimes.ee2.armor.MatterArmorRule.Matter;
import com.goodoldtimes.ee2.element.ElementComponents;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/**
 * Data of the matter armour of {@link Ee2Armor}: recipes, models and worn looks. The pieces are in no armour tag of the
 * game: those only make an item enchantable, and these are not.
 */
final class Ee2ArmorData {
	private Ee2ArmorData() {
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Models::new);
		pack.addProvider(Looks::new);
	}

	/**
	 * The worn looks, {@code assets/good-old-times/equipment/<set>.json}. As in the original the red leggings wear the image of
	 * the other pieces: their file under {@code humanoid_leggings} is that same image.
	 */
	static final class Looks implements DataProvider {
		private final PackOutput.PathProvider paths;

		Looks(FabricPackOutput output) {
			this.paths = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "equipment");
		}

		@Override
		public CompletableFuture<?> run(CachedOutput cache) {
			Map<Identifier, EquipmentClientInfo> looks = new LinkedHashMap<>();
			for (Matter matter : Matter.values()) {
				Identifier id = MatterArmorItem.look(matter).identifier();
				EquipmentClientInfo.Layer layer = new EquipmentClientInfo.Layer(id);
				looks.put(id, EquipmentClientInfo.builder().addLayers(EquipmentClientInfo.LayerType.HUMANOID, layer)
						.addLayers(EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS, layer).build());
			}
			return DataProvider.saveAll(cache, EquipmentClientInfo.CODEC, paths, looks);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 armor looks";
		}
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
					shaped(RecipeCategory.TOOLS, Ee2Armor.DARK_MATTER_HELMET, 1).pattern("XXX").pattern("X X")
							.define('X', modItem("dark_matter"))
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("dark_matter_helmet"));
					shaped(RecipeCategory.TOOLS, Ee2Armor.DARK_MATTER_CHESTPLATE, 1).pattern("X X").pattern("XXX").pattern("XXX")
							.define('X', modItem("dark_matter"))
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("dark_matter_chestplate"));
					shaped(RecipeCategory.TOOLS, Ee2Armor.DARK_MATTER_LEGGINGS, 1).pattern("XXX").pattern("X X").pattern("X X")
							.define('X', modItem("dark_matter"))
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("dark_matter_leggings"));
					shaped(RecipeCategory.TOOLS, Ee2Armor.DARK_MATTER_BOOTS, 1).pattern("X X").pattern("X X")
							.define('X', modItem("dark_matter"))
							.unlockedBy("has_dark_matter", has(modItem("dark_matter")))
							.save(output, key("dark_matter_boots"));
					shaped(RecipeCategory.TOOLS, Ee2Armor.RED_MATTER_HELMET, 1).pattern("XXX").pattern("XAX")
							.define('X', modItem("red_matter"))
							.define('A', Ee2Armor.DARK_MATTER_HELMET)
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("red_matter_helmet"));
					shaped(RecipeCategory.TOOLS, Ee2Armor.RED_MATTER_CHESTPLATE, 1).pattern("XAX").pattern("XXX").pattern("XXX")
							.define('X', modItem("red_matter"))
							.define('A', Ee2Armor.DARK_MATTER_CHESTPLATE)
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("red_matter_chestplate"));
					shaped(RecipeCategory.TOOLS, Ee2Armor.RED_MATTER_LEGGINGS, 1).pattern("XXX").pattern("XAX").pattern("X X")
							.define('X', modItem("red_matter"))
							.define('A', Ee2Armor.DARK_MATTER_LEGGINGS)
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("red_matter_leggings"));
					shaped(RecipeCategory.TOOLS, Ee2Armor.RED_MATTER_BOOTS, 1).pattern("XAX").pattern("X X")
							.define('X', modItem("red_matter"))
							.define('A', Ee2Armor.DARK_MATTER_BOOTS)
							.unlockedBy("has_red_matter", has(modItem("red_matter")))
							.save(output, key("red_matter_boots"));
					upgrade("abyss_helmet", Ee2Armor.ABYSS_HELMET, Ee2Armor.RED_MATTER_HELMET, Ingredient.of(modItem("evertide_amulet")), idle("soul_stone"));
					upgrade("infernal_armor", Ee2Armor.INFERNAL_ARMOR, Ee2Armor.RED_MATTER_CHESTPLATE, Ingredient.of(modItem("volcanite_amulet")), idle("body_stone"));
					upgrade("gravity_greaves", Ee2Armor.GRAVITY_GREAVES, Ee2Armor.RED_MATTER_LEGGINGS, idle("gem_of_eternal_density"), Ingredient.of(modItem("watch_of_flowing_time")));
					upgrade("hurricane_boots", Ee2Armor.HURRICANE_BOOTS, Ee2Armor.RED_MATTER_BOOTS, idle("swiftwolfs_rending_gale"), idle("swiftwolfs_rending_gale"));
				}

				/** A red matter piece, a full Klein Star Omega and two items of power. */
				private void upgrade(String id, Item upgraded, Item piece, Ingredient first, Ingredient second) {
					Ingredient fullStar = DefaultCustomIngredients.components(Ingredient.of(Ee2Klein.KLEIN_STAR_OMEGA),
							components -> components.set(Ee2Components.KLEIN_POINTS, Ee2Klein.KLEIN_STAR_OMEGA.capacity()));
					shapeless(RecipeCategory.TOOLS, upgraded, 1).requires(piece).requires(fullStar).requires(first).requires(second)
							.unlockedBy("has_klein_star_omega", has(Ee2Klein.KLEIN_STAR_OMEGA))
							.save(output, key(id));
				}

				/** The item switched off: the original asks for it so, and takes an amulet or a watch in any state. */
				private Ingredient idle(String id) {
					return DefaultCustomIngredients.components(Ingredient.of(modItem(id)),
							components -> components.remove(Ee2Components.ACTIVE).remove(ElementComponents.PUSHING));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 armor recipes";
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
			generators.generateFlatItem(Ee2Armor.DARK_MATTER_HELMET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Armor.DARK_MATTER_CHESTPLATE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Armor.DARK_MATTER_LEGGINGS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Armor.DARK_MATTER_BOOTS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Armor.RED_MATTER_HELMET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Armor.RED_MATTER_CHESTPLATE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Armor.RED_MATTER_LEGGINGS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Armor.RED_MATTER_BOOTS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Armor.ABYSS_HELMET, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Armor.INFERNAL_ARMOR, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Armor.GRAVITY_GREAVES, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ee2Armor.HURRICANE_BOOTS, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Equivalent Exchange 2 armor models";
		}
	}
}
