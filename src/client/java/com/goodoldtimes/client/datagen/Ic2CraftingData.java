package com.goodoldtimes.client.datagen;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.Ic2Machines;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.MachineRecipe;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.energy.TransformerTier;
import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.machine.MachineKind;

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

	private Ic2CraftingData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(MachineRecipes::new);
		pack.addProvider(UuMatterRecipes::new);
	}

	private static TagKey<Item> c(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	/** An ingredient with the criterion that unlocks a recipe using it and a name for that criterion. */
	private record In(Ingredient ingredient, Criterion<?> has, String name) {
	}

	private static ResourceKey<Recipe<?>> key(String name) {
		return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(name));
	}

	/** A recipe provider with the helpers of this file: grid rows separated by {@code /}, ingredients as {@link In}. */
	private abstract static class TableRecipes extends RecipeProvider {
		TableRecipes(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
			super(recipes, advancements);
		}

		/** A shaped recipe; {@code rows} are the pattern's rows separated by {@code /}. */
		final void shaped(String name, ItemLike result, int count, String rows, Map<Character, In> key) {
			ShapedRecipeBuilder builder = shaped(RecipeCategory.MISC, result, count);
			for (String row : rows.split("/")) {
				builder.pattern(row);
			}
			key.forEach((symbol, ingredient) -> builder.define(symbol, ingredient.ingredient()));
			In first = key.get(rows.replace(" ", "").replace("/", "").charAt(0));
			builder.unlockedBy("has_" + first.name(), first.has()).save(output, key(name));
		}

		final void shapeless(String name, ItemLike result, int count, In... ingredients) {
			ShapelessRecipeBuilder builder = shapeless(RecipeCategory.MISC, result, count);
			for (In ingredient : ingredients) {
				builder.requires(ingredient.ingredient());
			}
			builder.unlockedBy("has_" + ingredients[0].name(), ingredients[0].has()).save(output, key(name));
		}

		final In in(ItemLike item) {
			return new In(Ingredient.of(item), has(item), BuiltInRegistries.ITEM.getKey(item.asItem()).getPath());
		}

		final In in(TagKey<Item> tag) {
			return new In(tag(tag), has(tag), tag.location().getPath().replace('/', '_'));
		}
	}

	static final class Recipes extends FabricRecipeProvider {
		Recipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new TableRecipes(recipes, advancements) {
				@Override
				public void buildRecipes() {
					materials();
					machines();
					batteryRecipes();
				}

				/** The machines, generators and upgrades made without a battery or a crystal. */
				private void machines() {
					In iron = in(ConventionalItemTags.IRON_INGOTS);
					In refinedIron = in(Ic2MaterialsData.REFINED_IRON_INGOTS);
					In machine = in(Ic2Materials.MACHINE_BLOCK_ITEM);
					In circuit = in(Ic2Materials.ELECTRONIC_CIRCUIT);
					In generator = in(Ic2Generators.item(GeneratorKind.GENERATOR));
					In glass = in(ConventionalItemTags.GLASS_BLOCKS_COLORLESS);
					In redstone = in(ConventionalItemTags.REDSTONE_DUSTS);
					In copperCable = in(Ic2.cableItem(CableType.COPPER_CABLE));

					shaped("iron_furnace", Ic2Machines.IRON_FURNACE_ITEM, 1, "III/I I/III", Map.of('I', iron));
					shaped("iron_furnace_from_furnace", Ic2Machines.IRON_FURNACE_ITEM, 1, " I /I I/IFI",
							Map.of('I', iron, 'F', in(ConventionalItemTags.PLAYER_WORKSTATIONS_FURNACES)));
					shaped("electric_furnace", Ic2Machines.electricItem(MachineKind.ELECTRIC_FURNACE), 1, " C /RFR",
							Map.of('C', circuit, 'R', redstone, 'F', in(Ic2Machines.IRON_FURNACE_ITEM)));
					shaped("macerator", Ic2Machines.electricItem(MachineKind.MACERATOR), 1, "FFF/SMS/ C ",
							Map.of('F', in(Items.FLINT), 'S', in(ConventionalItemTags.NORMAL_COBBLESTONES), 'M', machine, 'C', circuit));
					shaped("extractor", Ic2Machines.electricItem(MachineKind.EXTRACTOR), 1, "TMT/TCT", Map.of('T', in(Ic2Resources.TREETAP), 'M', machine, 'C', circuit));
					shaped("compressor", Ic2Machines.electricItem(MachineKind.COMPRESSOR), 1, "S S/SMS/SCS", Map.of('S', in(Items.STONE), 'M', machine, 'C', circuit));
					shaped("recycler", Ic2Machines.electricItem(MachineKind.RECYCLER), 1, " G /DMD/IDI", Map.of('G', in(ConventionalItemTags.GLOWSTONE_DUSTS),
							'D', in(Items.DIRT), 'M', in(Ic2Machines.electricItem(MachineKind.COMPRESSOR)), 'I', refinedIron));

					shaped("geothermal_generator", Ic2Generators.item(GeneratorKind.GEOTHERMAL), 1, "gCg/gCg/IGI",
							Map.of('g', glass, 'C', in(Ic2Materials.EMPTY_CELL), 'I', refinedIron, 'G', generator));
					shaped("water_mill", Ic2Generators.item(GeneratorKind.WATER_MILL), 2, "SPS/PGP/SPS",
							Map.of('S', in(ConventionalItemTags.WOODEN_RODS), 'P', in(ItemTags.PLANKS), 'G', generator));
					shaped("ic2_solar_panel", Ic2Generators.item(GeneratorKind.SOLAR_PANEL), 1, "CgC/gCg/cGc",
							Map.of('C', in(Ic2MaterialsData.COAL_DUSTS), 'g', glass, 'c', circuit, 'G', generator));
					shaped("wind_mill", Ic2Generators.item(GeneratorKind.WIND_MILL), 1, "I I/ G /I I", Map.of('I', iron, 'G', generator));

					shaped("overclocker_upgrade", Ic2Materials.OVERCLOCKER_UPGRADE, 1, "CCC/WEW",
							Map.of('C', in(Ic2Materials.COOLANT_CELL), 'W', copperCable, 'E', circuit));
					shaped("transformer_upgrade", Ic2Materials.TRANSFORMER_UPGRADE, 1, "GGG/WTW/GEG", Map.of('G', glass,
							'W', in(Ic2.cableItem(CableType.DOUBLE_INSULATED_GOLD_CABLE)), 'T', in(Ic2.transformerItem(TransformerTier.MV)), 'E', circuit));
				}

				/**
				 * The blocks whose recipes take an RE battery, an energy crystal or a lapotron crystal
				 * ({@code R/mod_IC2.java}). The original wrote each RE battery recipe twice, for the
				 * empty and the charged battery; here the battery is one item, so once. Plain shaped
				 * recipes: the charge of the ingredients is lost, as it was.
				 */
				private void batteryRecipes() {
					In planks = in(ItemTags.PLANKS);
					In cable = in(Ic2.cableItem(CableType.COPPER_CABLE));
					In battery = in(Ic2ElectricItems.RE_BATTERY);
					In energyCrystal = in(Ic2ElectricItems.ENERGY_CRYSTAL);
					In lapotron = in(Ic2ElectricItems.LAPOTRON_CRYSTAL);
					In machine = in(Ic2Materials.MACHINE_BLOCK_ITEM);
					In advancedMachine = in(Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM);
					In circuit = in(Ic2Materials.ELECTRONIC_CIRCUIT);
					In advancedCircuit = in(Ic2Materials.ADVANCED_CIRCUIT);

					shaped("batbox", Ic2.storageItem(StorageTier.BATBOX), 1, "PCP/BBB/PPP", Map.of('P', planks, 'C', cable, 'B', battery));
					shaped("mfe", Ic2.storageItem(StorageTier.MFE), 1, "cCc/CMC/cCc", Map.of('c', cable, 'C', energyCrystal, 'M', machine));
					shaped("mfsu", Ic2.storageItem(StorageTier.MFSU), 1, "LCL/LML/LAL",
							Map.of('L', lapotron, 'C', advancedCircuit, 'M', in(Ic2.storageItem(StorageTier.MFE)), 'A', advancedMachine));
					shaped("hv_transformer", Ic2.transformerItem(TransformerTier.HV), 1, " c /CED/ c ",
							Map.of('c', cable, 'C', circuit, 'E', in(Ic2.transformerItem(TransformerTier.MV)), 'D', energyCrystal));
					shaped("ic2_generator", Ic2Generators.item(GeneratorKind.GENERATOR), 1, "B/M/F",
							Map.of('B', battery, 'M', machine, 'F', in(ConventionalItemTags.PLAYER_WORKSTATIONS_FURNACES)));
					shaped("ic2_generator_alt", Ic2Generators.item(GeneratorKind.GENERATOR), 1, " B /III/ F ",
							Map.of('B', battery, 'I', in(Ic2MaterialsData.REFINED_IRON_INGOTS), 'F', in(Ic2Machines.IRON_FURNACE_ITEM)));
					shaped("energy_storage_upgrade", Ic2Materials.ENERGY_STORAGE_UPGRADE, 1, "www/WBW/wEw",
							Map.of('w', planks, 'W', cable, 'B', battery, 'E', circuit));
					shaped("mass_fabricator", Ic2Machines.MASS_FABRICATOR_ITEM, 1, "GCG/ALA/GCG",
							Map.of('G', in(ConventionalItemTags.GLOWSTONE_DUSTS), 'C', advancedCircuit, 'A', advancedMachine, 'L', lapotron));
				}

				/** {@code S/mod_IC2.java:912-1913}: the parts, dusts, cells and vanilla items the pack's settings turn on. */
				private void materials() {
					In refinedIron = in(Ic2MaterialsData.REFINED_IRON_INGOTS);
					In redstone = in(ConventionalItemTags.REDSTONE_DUSTS);
					In glowstone = in(ConventionalItemTags.GLOWSTONE_DUSTS);
					In tin = in(CoreTags.TIN_INGOTS);
					In coalDust = in(Ic2MaterialsData.COAL_DUSTS);
					In copperDust = in(Ic2MaterialsData.COPPER_DUSTS);
					In tinDust = in(Ic2MaterialsData.TIN_DUSTS);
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
					shaped("scrap_box", Ic2Materials.SCRAP_BOX, 1, "SSS/SSS/SSS", Map.of('S', in(Ic2Materials.SCRAP)));

					shapeless("sticky_piston_from_sticky_resin", Items.STICKY_PISTON, 1, in(Items.PISTON), resin);
					shaped("torch_from_sticky_resin", Items.TORCH, 4, "R/I", Map.of('R', resin, 'I', stick));
					// The pack's IC2.cfg turns these four on (enableCrafting{Bucket,GlowstoneDust,Gunpowder,Rail}).
					shaped("bucket_from_tin_ingot", Items.BUCKET, 1, "T T/ T ", Map.of('T', tin));
					shaped("glowstone_dust_from_gold_dust", Items.GLOWSTONE_DUST, 1, "RGR/GRG/RGR", Map.of('R', redstone, 'G', in(Ic2MaterialsData.GOLD_DUSTS)));
					shaped("gunpowder_from_coal_dust", Items.GUNPOWDER, 3, "RCR/CRC/RCR", Map.of('R', redstone, 'C', coalDust));
					shaped("rail_from_bronze_ingot", Items.RAIL, 8, "B B/BsB/B B", Map.of('B', in(CoreTags.BRONZE_INGOTS), 's', stick));
				}

				/** The ring of eight around an empty centre. */
				private void plantball(String name, int count, In plant) {
					shaped(name, Ic2Materials.PLANTBALL, count, "PPP/P P/PPP", Map.of('P', plant));
				}
			};
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 crafting recipes";
		}
	}

	/**
	 * The extractor and compressor recipes over the resources of the run, written with the form and
	 * builder of {@link Ic2MachinesData}: sticky resin, rubber sapling and rubber wood give rubber
	 * ({@code S/ic2/common/TileEntityExtractor.java}, {@code S/mod_IC2.java}, ore class
	 * {@code woodRubber}); the uranium drop and the uranium ore give refined uranium.
	 */
	static final class MachineRecipes extends FabricRecipeProvider {
		MachineRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					Item rubber = Ic2Resources.RUBBER;
					save(MachineRecipe.Process.EXTRACTING, Ingredient.of(Ic2Resources.STICKY_RESIN), rubber, 3, "sticky_resin");
					save(MachineRecipe.Process.EXTRACTING, Ingredient.of(Ic2Resources.RUBBER_SAPLING_ITEM), rubber, 1, "rubber_sapling");
					save(MachineRecipe.Process.EXTRACTING, Ingredient.of(Ic2Resources.RUBBER_WOOD_ITEM), rubber, 1, "rubber_wood");
					save(MachineRecipe.Process.COMPRESSING, tag(Ic2ResourcesData.URANIUM_RAW_MATERIALS), Ic2Materials.URANIUM_INGOT, 1, "uranium_drop");
					save(MachineRecipe.Process.COMPRESSING, tag(Ic2ResourcesData.URANIUM_ORE_ITEMS), Ic2Materials.URANIUM_INGOT, 1, "uranium_ore");
				}

				private void save(MachineRecipe.Process process, Ingredient input, Item result, int count, String name) {
					Ic2MachinesData.MachineRecipeBuilder.of(process, input, result, count).save(output, name);
				}
			};
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 machine recipes over resources";
		}
	}

	/**
	 * The UU-matter recipes of {@code S/mod_IC2.java}, in the spec's order, each the occupied
	 * rectangle of its 1.2.5 grid: today a crafting recipe sees the grid already cut to that
	 * rectangle, so the position inside the 3 × 3 grid is lost. Two pairs became the same shape; by
	 * the owner's decision (2026-12-12) the first of each stays (stone, ink sac) and the oak log and
	 * the chiseled stone bricks are left out, as are the water and lava blocks, which have no item.
	 * Files {@code recipe/uu_matter/<result>.json}.
	 */
	static final class UuMatterRecipes extends FabricRecipeProvider {
		UuMatterRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new TableRecipes(recipes, advancements) {
				@Override
				public void buildRecipes() {
					uu(Items.STONE, 16, "M");
					uu(Items.GLASS, 32, " M /M M/ M ");
					uu(Items.GRASS_BLOCK, 16, "M/M");
					uu(Items.MOSSY_COBBLESTONE, 16, " M /M M");
					uu(Items.SANDSTONE, 16, " M/M ");
					uu(Items.SNOW_BLOCK, 4, "M M");
					uu(Items.IRON_ORE, 2, "M M/ M /M M");
					uu(Items.GOLD_ORE, 2, " M /MMM/ M ");
					uu(Items.OBSIDIAN, 12, "M M/M M");
					uu(Items.NETHERRACK, 16, "  M/ M /M  ");
					uu(Items.GLOWSTONE, 8, " M /M M/MMM");
					uu(Items.CACTUS, 48, " M /MMM/M M");
					uu(Items.VINE, 24, "M/M/M");
					uu(Items.WOOL.white(), 12, "M M/   / M ");
					uu(Items.COAL, 20, "  M/M  /  M");
					uu(Items.DIAMOND, 1, "MMM/MMM/MMM");
					uu(Items.REDSTONE, 24, " M /MMM");
					uu(Items.LAPIS_LAZULI, 9, "M /M /MM");
					uu(Items.FEATHER, 32, " M / M /M M");
					uu(Items.SNOWBALL, 16, "MMM");
					uu(Items.GUNPOWDER, 15, "MMM/M  /MMM");
					uu(Items.CLAY_BALL, 48, "MM/M /MM");
					uu(Items.COCOA_BEANS, 32, "MM /  M/MM ");
					uu(Items.INK_SAC, 48, "MM/MM/M ");
					uu(Items.SUGAR_CANE, 48, "M M/M M/M M");
					uu(Items.FLINT, 32, " M/MM/MM");
					uu(Items.BONE, 32, "M /MM/M ");
					uu(Ic2Resources.STICKY_RESIN, 21, "M M/   /M M");
					uu(Ic2Materials.IRIDIUM_ORE, 1, "MMM/ M /MMM");
					uu(Items.MYCELIUM, 24, "M M/MMM");
					uu(Items.COPPER_ORE, 5, "  M/M M");
					uu(CoreItems.TIN_ORE, 5, "M M/  M");
				}

				private void uu(ItemLike result, int count, String rows) {
					shaped("uu_matter/" + BuiltInRegistries.ITEM.getKey(result.asItem()).getPath(), result, count, rows,
							Map.of('M', in(Ic2Materials.UU_MATTER)));
				}
			};
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 UU-matter recipes";
		}
	}
}
