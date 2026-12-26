package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.AlloyRecipe;
import com.goodoldtimes.redpower.JacketRecipe;
import com.goodoldtimes.redpower.RedPowerMaterials;
import com.goodoldtimes.redpower.RedPowerWires;
import com.goodoldtimes.redpower.WireItem;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/**
 * The recipes of the items of {@link RedPowerWires}. Spec: {@code RedPowerWiring-2.0pr5b2/RedPowerWiring.java:34-145}
 * and, for the ribbon cable, {@code RedPowerControl-2.0pr5b2/RedPowerControl.java:143}.
 */
final class RedPowerWiresData {
	private RedPowerWiresData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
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
					shaped(RecipeCategory.REDSTONE, RedPowerWires.RED_ALLOY_WIRE, 12).pattern("R").pattern("R").pattern("R")
							.define('R', RedPowerMaterials.RED_ALLOY_INGOT)
							.unlockedBy("has_red_alloy_ingot", has(RedPowerMaterials.RED_ALLOY_INGOT)).save(output);
					shaped(RecipeCategory.REDSTONE, RedPowerWires.BLUE_ALLOY_WIRE, 12).pattern("WBW").pattern("WBW").pattern("WBW")
							.define('B', RedPowerMaterials.BLUE_ALLOY_INGOT).define('W', ItemTags.WOOL)
							.unlockedBy("has_blue_alloy_ingot", has(RedPowerMaterials.BLUE_ALLOY_INGOT)).save(output);
					shaped(RecipeCategory.REDSTONE, RedPowerWires.RIBBON_CABLE, 8).pattern("C").pattern("C").pattern("C")
							.define('C', RedPowerMaterials.FINE_COPPER_WIRE)
							.unlockedBy("has_fine_copper_wire", has(RedPowerMaterials.FINE_COPPER_WIRE)).save(output);
					for (DyeColor colour : DyeColor.values()) {
						wiresOf(colour);
					}
					recolour(RedPowerWires.DYE_INSULATED_WIRE);
					recolour(RedPowerWires.DYE_BUNDLED_CABLE);

					melt(RedPowerWires.RED_ALLOY_WIRE, 4, RedPowerMaterials.RED_ALLOY_INGOT, 1);
					RedPowerWires.DYE_INSULATED_WIRE.forEach(wire -> melt(wire, 4, RedPowerMaterials.RED_ALLOY_INGOT, 1));
					melt(RedPowerWires.BUNDLED_CABLE, 8, RedPowerMaterials.RED_ALLOY_INGOT, 5);
					RedPowerWires.DYE_BUNDLED_CABLE.forEach(cable -> melt(cable, 8, RedPowerMaterials.RED_ALLOY_INGOT, 5));
					melt(RedPowerWires.BLUE_ALLOY_WIRE, 4, RedPowerMaterials.BLUE_ALLOY_INGOT, 1);

					SpecialRecipeBuilder.special(() -> JacketRecipe.INSTANCE).save(output, key("redpower_jacket"));
					melt(RedPowerWires.JACKETED_WIRE, 4, RedPowerMaterials.RED_ALLOY_INGOT, 1);
					melt(RedPowerWires.JACKETED_CABLE, 8, RedPowerMaterials.RED_ALLOY_INGOT, 5);
					melt(RedPowerWires.JACKETED_BLUE_ALLOY_WIRE, 4, RedPowerMaterials.BLUE_ALLOY_INGOT, 1);
				}

				/** The wire in wool of its colour, the plain cable from five of that wire, and the cable dyed. */
				private void wiresOf(DyeColor colour) {
					WireItem insulated = RedPowerWires.DYE_INSULATED_WIRE.get(colour.getId());
					shaped(RecipeCategory.REDSTONE, insulated, 12).pattern("WRW").pattern("WRW").pattern("WRW")
							.define('R', RedPowerMaterials.RED_ALLOY_INGOT).define('W', Items.WOOL.pick(colour))
							.unlockedBy("has_red_alloy_ingot", has(RedPowerMaterials.RED_ALLOY_INGOT)).save(output);
					shaped(RecipeCategory.REDSTONE, RedPowerWires.BUNDLED_CABLE, 2).pattern("SWS").pattern("WWW").pattern("SWS")
							.define('W', insulated).define('S', Items.STRING)
							.unlockedBy("has_insulated_wire", has(insulated)).save(output, key("bundled_cable_from_" + colour.getName()));
					shapeless(RecipeCategory.REDSTONE, RedPowerWires.DYE_BUNDLED_CABLE.get(colour.getId()), 1)
							.requires(RedPowerWires.BUNDLED_CABLE).requires(tag(ConventionalItemTags.COLOR_DYES.pick(colour))).requires(Items.PAPER)
							.unlockedBy("has_bundled_cable", has(RedPowerWires.BUNDLED_CABLE)).save(output);
				}

				/** One of any other colour, with the dye. */
				private void recolour(List<WireItem> byColour) {
					for (DyeColor to : DyeColor.values()) {
						for (DyeColor from : DyeColor.values()) {
							if (from != to) {
								WireItem dyed = byColour.get(from.getId());
								WireItem result = byColour.get(to.getId());
								shapeless(RecipeCategory.REDSTONE, result, 1)
										.requires(dyed).requires(tag(ConventionalItemTags.COLOR_DYES.pick(to)))
										.unlockedBy("has_" + path(dyed), has(dyed)).save(output, key(path(result) + "_from_" + from.getName()));
							}
						}
					}
				}

				/**
				 * Wires of one item back to ingots in the alloy furnace, which makes the matching recipe with the lowest id:
				 * by their name these come after the alloys, as in the original's list.
				 */
				private void melt(Item wire, int taken, Item ingot, int count) {
					output.accept(key(AlloyRecipe.ID.getPath() + "/wire_melt_" + path(wire)),
							new AlloyRecipe(List.of(new AlloyRecipe.Part(Ingredient.of(wire), taken)), new ItemStackTemplate(ingot, count)), null);
				}
			};
		}

		private static String path(Item item) {
			return BuiltInRegistries.ITEM.getKey(item).getPath();
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower wire recipes";
		}
	}
}
