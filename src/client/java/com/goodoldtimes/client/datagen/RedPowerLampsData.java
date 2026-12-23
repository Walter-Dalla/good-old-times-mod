package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.RedPowerLamps;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower lighting: tags, recipes and loot of the plain blocks and items of {@link RedPowerLamps}. */
final class RedPowerLampsData {
	private RedPowerLampsData() {
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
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
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.WHITE_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("white_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("white_lumar")))
							.save(output, key("white_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.ORANGE_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("orange_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("orange_lumar")))
							.save(output, key("orange_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.MAGENTA_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("magenta_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("magenta_lumar")))
							.save(output, key("magenta_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.LIGHT_BLUE_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("light_blue_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("light_blue_lumar")))
							.save(output, key("light_blue_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.YELLOW_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("yellow_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("yellow_lumar")))
							.save(output, key("yellow_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.LIME_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("lime_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("lime_lumar")))
							.save(output, key("lime_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.PINK_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("pink_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("pink_lumar")))
							.save(output, key("pink_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.GRAY_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("gray_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("gray_lumar")))
							.save(output, key("gray_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.LIGHT_GRAY_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("light_gray_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("light_gray_lumar")))
							.save(output, key("light_gray_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.CYAN_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("cyan_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("cyan_lumar")))
							.save(output, key("cyan_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.PURPLE_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("purple_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("purple_lumar")))
							.save(output, key("purple_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.BLUE_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("blue_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("blue_lumar")))
							.save(output, key("blue_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.BROWN_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("brown_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("brown_lumar")))
							.save(output, key("brown_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.GREEN_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("green_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("green_lumar")))
							.save(output, key("green_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.RED_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("red_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("red_lumar")))
							.save(output, key("red_lamp"));
					shaped(RecipeCategory.REDSTONE, RedPowerLamps.BLACK_LAMP_ITEM, 1).pattern("GLG").pattern("GLG").pattern("GRG")
							.define('L', modItem("black_lumar"))
							.define('G', Items.GLASS)
							.define('R', Items.REDSTONE)
							.unlockedBy("has_lumar", has(modItem("black_lumar")))
							.save(output, key("black_lamp"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower lighting recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(RedPowerLamps.WHITE_LAMP);
			dropSelf(RedPowerLamps.ORANGE_LAMP);
			dropSelf(RedPowerLamps.MAGENTA_LAMP);
			dropSelf(RedPowerLamps.LIGHT_BLUE_LAMP);
			dropSelf(RedPowerLamps.YELLOW_LAMP);
			dropSelf(RedPowerLamps.LIME_LAMP);
			dropSelf(RedPowerLamps.PINK_LAMP);
			dropSelf(RedPowerLamps.GRAY_LAMP);
			dropSelf(RedPowerLamps.LIGHT_GRAY_LAMP);
			dropSelf(RedPowerLamps.CYAN_LAMP);
			dropSelf(RedPowerLamps.PURPLE_LAMP);
			dropSelf(RedPowerLamps.BLUE_LAMP);
			dropSelf(RedPowerLamps.BROWN_LAMP);
			dropSelf(RedPowerLamps.GREEN_LAMP);
			dropSelf(RedPowerLamps.RED_LAMP);
			dropSelf(RedPowerLamps.BLACK_LAMP);
		}

		@Override
		public String getName() {
			return "RedPower lighting loot";
		}
	}
}
