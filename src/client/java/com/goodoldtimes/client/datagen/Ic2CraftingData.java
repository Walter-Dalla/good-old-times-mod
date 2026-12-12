package com.goodoldtimes.client.datagen;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.energy.CableType;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

/**
 * Data of the IndustrialCraft 2 crafting-table recipes that cross the areas of the run (materials,
 * machines, generators), as 1.95b shaped them; called from {@link Ic2Data#addProviders}. A recipe
 * is saved under its result's id; a second one for the same result under
 * {@code <result>_from_<what>} or {@code <result>_alt}. An ingredient is a {@code c:} tag when one
 * exists that holds exactly the 1.2.5 item in the game (the metals, gems and dusts, and the
 * {@code normal}/{@code colorless} block tags), the item itself otherwise.
 */
final class Ic2CraftingData {
	private static final TagKey<Item> REFINED_IRON_INGOTS = c("ingots/refined_iron");
	private static final TagKey<Item> COAL_DUSTS = c("dusts/coal");
	private static final TagKey<Item> COPPER_DUSTS = c("dusts/copper");
	private static final TagKey<Item> TIN_DUSTS = c("dusts/tin");
	private static final TagKey<Item> GOLD_DUSTS = c("dusts/gold");

	private Ic2CraftingData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
	}

	private static TagKey<Item> c(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	/** An ingredient with the criterion that unlocks a recipe using it and a name for that criterion. */
	private record In(Ingredient ingredient, Criterion<?> has, String name) {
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
					materials();
				}

				/** {@code S/mod_IC2.java:912-1913}: the parts, dusts, cells and vanilla items the pack's settings turn on. */
				private void materials() {
					In refinedIron = in(REFINED_IRON_INGOTS);
					In redstone = in(ConventionalItemTags.REDSTONE_DUSTS);
					In glowstone = in(ConventionalItemTags.GLOWSTONE_DUSTS);
					In tin = in(CoreTags.TIN_INGOTS);
					In coalDust = in(COAL_DUSTS);
					In copperDust = in(COPPER_DUSTS);
					In tinDust = in(TIN_DUSTS);
					In machine = in(Ic2Materials.MACHINE_BLOCK_ITEM);
					In alloy = in(Ic2Materials.ADVANCED_ALLOY);
					In carbonPlate = in(Ic2Materials.CARBON_PLATE);
					In cable = in(Ic2.cableItem(CableType.COPPER_CABLE));
					In circuit = in(Ic2Materials.ELECTRONIC_CIRCUIT);
					In lapis = in(ConventionalItemTags.LAPIS_GEMS);
					In cell = in(Ic2Materials.EMPTY_CELL);
					In waterBucket = in(ConventionalItemTags.WATER_BUCKETS);
					In waterCell = in(Ic2Materials.WATER_CELL);
					In compressedCoalBall = in(Ic2Materials.COMPRESSED_COAL_BALL);
					In resin = in(Ic2Resources.STICKY_RESIN);
					In stick = in(ConventionalItemTags.WOODEN_RODS);

					shaped("machine_block", Ic2Materials.MACHINE_BLOCK_ITEM, 1, "III/I I/III", Map.of('I', refinedIron));
					shapeless("refined_iron_ingot_from_machine_block", Ic2Materials.REFINED_IRON_INGOT, 8, machine);
					shaped("advanced_machine_block", Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM, 1, " A /CMC/ A ",
							Map.of('A', alloy, 'C', carbonPlate, 'M', machine));
					shaped("advanced_machine_block_alt", Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM, 1, " C /AMA/ C ",
							Map.of('A', alloy, 'C', carbonPlate, 'M', machine));
					shaped("electronic_circuit", Ic2Materials.ELECTRONIC_CIRCUIT, 1, "CCC/RIR/CCC", Map.of('C', cable, 'R', redstone, 'I', refinedIron));
					shaped("electronic_circuit_alt", Ic2Materials.ELECTRONIC_CIRCUIT, 1, "CRC/CIC/CRC", Map.of('C', cable, 'R', redstone, 'I', refinedIron));
					shaped("advanced_circuit", Ic2Materials.ADVANCED_CIRCUIT, 1, "RGR/LCL/RGR",
							Map.of('R', redstone, 'G', glowstone, 'L', lapis, 'C', circuit));
					shaped("advanced_circuit_alt", Ic2Materials.ADVANCED_CIRCUIT, 1, "RLR/GCG/RLR",
							Map.of('R', redstone, 'G', glowstone, 'L', lapis, 'C', circuit));

					plantball("plantball", 1, in(ConventionalItemTags.WHEAT_CROPS));
					plantball("plantball_from_sugar_cane", 1, in(ConventionalItemTags.SUGAR_CANE_CROPS));
					plantball("plantball_from_wheat_seeds", 1, in(ConventionalItemTags.WHEAT_SEEDS));
					plantball("plantball_from_leaves", 1, in(ItemTags.LEAVES));
					plantball("plantball_from_saplings", 2, in(ItemTags.SAPLINGS));
					plantball("plantball_from_short_grass", 1, in(Items.SHORT_GRASS));

					shaped("carbon_fibre", Ic2Materials.CARBON_FIBRE, 1, "CC/CC", Map.of('C', coalDust));
					shapeless("carbon_mesh", Ic2Materials.CARBON_MESH, 1, in(Ic2Materials.CARBON_FIBRE), in(Ic2Materials.CARBON_FIBRE));
					shaped("coal_ball", Ic2Materials.COAL_BALL, 1, "CCC/CFC/CCC", Map.of('C', coalDust, 'F', in(Items.FLINT)));
					shaped("coal_chunk", Ic2Materials.COAL_CHUNK, 1, "###/#O#/###",
							Map.of('#', compressedCoalBall, 'O', in(ConventionalItemTags.NORMAL_OBSIDIANS)));
					shaped("coal_chunk_from_iron_block", Ic2Materials.COAL_CHUNK, 1, "###/#O#/###",
							Map.of('#', compressedCoalBall, 'O', in(ConventionalItemTags.STORAGE_BLOCKS_IRON)));
					shaped("coal_chunk_from_bricks", Ic2Materials.COAL_CHUNK, 1, "###/#O#/###", Map.of('#', compressedCoalBall, 'O', in(Items.BRICKS)));

					shaped("small_iron_dust", Ic2Materials.SMALL_IRON_DUST, 1, "CTC/TCT/CTC", Map.of('C', copperDust, 'T', tinDust));
					shaped("small_iron_dust_alt", Ic2Materials.SMALL_IRON_DUST, 1, "TCT/CTC/TCT", Map.of('C', copperDust, 'T', tinDust));
					shapeless("iron_dust_from_small_iron_dust", Ic2Materials.IRON_DUST, 1, in(Ic2Materials.SMALL_IRON_DUST),
							in(Ic2Materials.SMALL_IRON_DUST));
					shaped("hydrated_coal_dust", Ic2Materials.HYDRATED_COAL_DUST, 8, "CCC/CWC/CCC", Map.of('C', coalDust, 'W', waterBucket));
					shaped("hydrated_coal_dust_from_water_cell", Ic2Materials.HYDRATED_COAL_DUST, 8, "CCC/CWC/CCC", Map.of('C', coalDust, 'W', waterCell));
					shapeless("hydrated_coal_dust_shapeless", Ic2Materials.HYDRATED_COAL_DUST, 1, coalDust, waterBucket);
					shapeless("hydrated_coal_dust_shapeless_from_water_cell", Ic2Materials.HYDRATED_COAL_DUST, 1, coalDust, waterCell);
					shapeless("bronze_dust", Ic2Materials.BRONZE_DUST, 2, tinDust, copperDust, copperDust, copperDust);
					shaped("mixed_metal_ingot", Ic2Materials.MIXED_METAL_INGOT, 2, "III/BBB/TTT",
							Map.of('I', refinedIron, 'B', in(CoreTags.BRONZE_INGOTS), 'T', tin));

					shaped("empty_cell", Ic2Materials.EMPTY_CELL, 16, " T /T T/ T ", Map.of('T', tin));
					shapeless("water_cell", Ic2Materials.WATER_CELL, 1, cell, waterBucket);
					shapeless("lava_cell", Ic2Materials.LAVA_CELL, 1, cell, in(ConventionalItemTags.LAVA_BUCKETS));
					shapeless("obsidian_from_cells", Items.OBSIDIAN, 1, waterCell, waterCell, in(Ic2Materials.LAVA_CELL), in(Ic2Materials.LAVA_CELL));
					shapeless("hydrated_coal_cell", Ic2Materials.HYDRATED_COAL_CELL, 1, cell, in(Ic2Materials.HYDRATED_COAL));
					shapeless("bio_cell", Ic2Materials.BIO_CELL, 1, cell, in(Ic2Materials.COMPRESSED_PLANTS));
					shaped("tin_can", Ic2Materials.TIN_CAN, 4, "T T/TTT", Map.of('T', tin));

					shapeless("sticky_piston_from_sticky_resin", Items.STICKY_PISTON, 1, in(Items.PISTON), resin);
					shaped("torch_from_sticky_resin", Items.TORCH, 4, "R/I", Map.of('R', resin, 'I', stick));
					// The pack's IC2.cfg turns these four on (enableCrafting{Bucket,GlowstoneDust,Gunpowder,Rail}).
					shaped("bucket_from_tin_ingot", Items.BUCKET, 1, "T T/ T ", Map.of('T', tin));
					shaped("glowstone_dust_from_gold_dust", Items.GLOWSTONE_DUST, 1, "RGR/GRG/RGR", Map.of('R', redstone, 'G', in(GOLD_DUSTS)));
					shaped("gunpowder_from_coal_dust", Items.GUNPOWDER, 3, "RCR/CRC/RCR", Map.of('R', redstone, 'C', coalDust));
					shaped("rail_from_bronze_ingot", Items.RAIL, 8, "B B/BsB/B B", Map.of('B', in(CoreTags.BRONZE_INGOTS), 's', stick));
				}

				/** The ring of eight around an empty centre. */
				private void plantball(String name, int count, In plant) {
					shaped(name, Ic2Materials.PLANTBALL, count, "PPP/P P/PPP", Map.of('P', plant));
				}

				/** A shaped recipe; {@code rows} are the pattern's rows separated by {@code /}. */
				private void shaped(String name, ItemLike result, int count, String rows, Map<Character, In> key) {
					ShapedRecipeBuilder builder = shaped(RecipeCategory.MISC, result, count);
					for (String row : rows.split("/")) {
						builder.pattern(row);
					}
					key.forEach((symbol, ingredient) -> builder.define(symbol, ingredient.ingredient()));
					In first = key.get(rows.replace(" ", "").replace("/", "").charAt(0));
					builder.unlockedBy("has_" + first.name(), first.has()).save(output, key(name));
				}

				private void shapeless(String name, ItemLike result, int count, In... ingredients) {
					ShapelessRecipeBuilder builder = shapeless(RecipeCategory.MISC, result, count);
					for (In ingredient : ingredients) {
						builder.requires(ingredient.ingredient());
					}
					builder.unlockedBy("has_" + ingredients[0].name(), ingredients[0].has()).save(output, key(name));
				}

				private In in(ItemLike item) {
					return new In(Ingredient.of(item), has(item), BuiltInRegistries.ITEM.getKey(item.asItem()).getPath());
				}

				private In in(TagKey<Item> tag) {
					return new In(tag(tag), has(tag), tag.location().getPath().replace('/', '_'));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String name) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(name));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 crafting recipes";
		}
	}
}
