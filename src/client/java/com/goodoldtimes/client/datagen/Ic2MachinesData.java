package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Machines;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.MachineRecipe;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.machine.MachineKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

/**
 * Data of the IndustrialCraft 2 processing machines; called from {@link Ic2Data#addProviders}. The
 * macerator, extractor and compressor recipes ({@link MachineRecipe}), written by
 * {@link MachineRecipeBuilder}; the crafting-table recipes of the machines outside the common
 * cycle ({@link Crafting}); the recycler's blacklist; the loot and models of the machines.
 */
final class Ic2MachinesData {
	private static final TagKey<Item> TIN_ORES = CoreTags.TIN_ORE_ITEMS;
	/** No silver ore exists in the mod yet; the tag is written empty so the recipe loads and any mod's silver ore joins it. */
	private static final TagKey<Item> SILVER_ORES = item("ores/silver");

	private Ic2MachinesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(SILVER_ORES);
		CoreData.itemTag(Ic2Machines.RECYCLER_BLACKLIST, Items.GLASS_PANE, Items.STICK, Items.SNOWBALL, Ic2Construction.SCAFFOLD_ITEM);
		pack.addProvider(Recipes::new);
		pack.addProvider(Crafting::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	private static TagKey<Item> item(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	/** The registry path of an item, without the namespace. */
	static String path(ItemLike item) {
		return BuiltInRegistries.ITEM.getKey(item.asItem()).getPath();
	}

	/**
	 * One machine recipe for the datagen, saved as {@code good-old-times:<process>/<name>}, so each
	 * machine's recipes sit in their own folder ({@code recipe/macerating/…}). No advancement.
	 */
	static final class MachineRecipeBuilder {
		private final MachineRecipe.Process process;
		private final Ingredient ingredient;
		private final int count;
		private final ItemStackTemplate result;

		private MachineRecipeBuilder(MachineRecipe.Process process, Ingredient ingredient, int count, ItemStackTemplate result) {
			this.process = process;
			this.ingredient = ingredient;
			this.count = count;
			this.result = result;
		}

		/** {@code count} of {@code ingredient} become {@code resultCount} of {@code result}. */
		static MachineRecipeBuilder of(MachineRecipe.Process process, Ingredient ingredient, int count, ItemLike result, int resultCount) {
			return new MachineRecipeBuilder(process, ingredient, count, new ItemStackTemplate(result.asItem(), resultCount));
		}

		/** One of {@code ingredient} becomes {@code resultCount} of {@code result}. */
		static MachineRecipeBuilder of(MachineRecipe.Process process, Ingredient ingredient, ItemLike result, int resultCount) {
			return of(process, ingredient, 1, result, resultCount);
		}

		void save(RecipeOutput output, String name) {
			Identifier id = GoodOldTimes.id(process.id().getPath() + "/" + name);
			output.accept(ResourceKey.create(Registries.RECIPE, id), new MachineRecipe(process, ingredient, count, result), null);
		}
	}

	/**
	 * The recipes of 1.2.5 whose inputs exist now (coffee beans and construction foam wait for their
	 * runs; the spider eye and the coolant cell of the crops are in Ic2CropsData). Owner's decision: an ore block and a raw metal both give two dusts,
	 * read through the common tags.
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
					macerating(tag(ConventionalItemTags.IRON_ORES), "iron_ore", Ic2Materials.IRON_DUST, 2);
					macerating(tag(ConventionalItemTags.IRON_RAW_MATERIALS), "raw_iron", Ic2Materials.IRON_DUST, 2);
					macerating(tag(ConventionalItemTags.GOLD_ORES), "gold_ore", Ic2Materials.GOLD_DUST, 2);
					macerating(tag(ConventionalItemTags.GOLD_RAW_MATERIALS), "raw_gold", Ic2Materials.GOLD_DUST, 2);
					macerating(tag(ConventionalItemTags.COPPER_ORES), "copper_ore", Ic2Materials.COPPER_DUST, 2);
					macerating(tag(ConventionalItemTags.COPPER_RAW_MATERIALS), "raw_copper", Ic2Materials.COPPER_DUST, 2);
					macerating(tag(TIN_ORES), "tin_ore", Ic2Materials.TIN_DUST, 2);
					macerating(tag(SILVER_ORES), "silver_ore", Ic2Materials.SILVER_DUST, 2);
					macerating(tag(ConventionalItemTags.IRON_INGOTS), "iron_ingot", Ic2Materials.IRON_DUST, 1);
					macerating(tag(Ic2MaterialsData.REFINED_IRON_INGOTS), "refined_iron_ingot", Ic2Materials.IRON_DUST, 1);
					macerating(tag(ConventionalItemTags.GOLD_INGOTS), "gold_ingot", Ic2Materials.GOLD_DUST, 1);
					macerating(tag(ConventionalItemTags.COPPER_INGOTS), "copper_ingot", Ic2Materials.COPPER_DUST, 1);
					macerating(tag(CoreTags.TIN_INGOTS), "tin_ingot", Ic2Materials.TIN_DUST, 1);
					macerating(tag(CoreTags.SILVER_INGOTS), "silver_ingot", Ic2Materials.SILVER_DUST, 1);
					macerating(Items.COAL, Ic2Materials.COAL_DUST, 1);
					macerating(tag(ItemTags.WOOL), "wool", Items.STRING, 1);
					macerating(Items.GRAVEL, Items.FLINT, 1);
					macerating(Items.STONE, Items.COBBLESTONE, 1);
					macerating(Items.COBBLESTONE, Items.SAND, 1);
					macerating(Items.SANDSTONE, Items.SAND, 1);
					macerating(Items.ICE, Items.SNOWBALL, 1);
					macerating(Items.CLAY, Ic2Materials.CLAY_DUST, 2);
					macerating(Items.GLOWSTONE, Items.GLOWSTONE_DUST, 4);
					macerating(Items.BONE, Items.BONE_MEAL, 5);
					macerating(Ic2Materials.PLANTBALL, Items.DIRT, 8);
					macerating(Items.BLAZE_ROD, Items.BLAZE_POWDER, 5);

					extracting(Ic2Materials.BIO_CELL, Ic2Materials.BIOFUEL_CELL);
					extracting(Ic2Materials.HYDRATED_COAL_CELL, Ic2Materials.COALFUEL_CELL);
					extracting(Ic2Materials.WATER_CELL, Ic2Materials.COOLANT_CELL);

					compressing(Ic2Materials.PLANTBALL, 1, Ic2Materials.COMPRESSED_PLANTS);
					compressing(Ic2Materials.HYDRATED_COAL_DUST, 1, Ic2Materials.HYDRATED_COAL);
					compressing(Items.NETHERRACK, 3, Items.NETHER_BRICKS);
					compressing(Items.SAND, 1, Items.SANDSTONE);
					compressing(Items.SNOWBALL, 1, Items.ICE);
					compressing(Ic2Materials.WATER_CELL, 1, Items.SNOWBALL);
					compressing(Ic2Materials.MIXED_METAL_INGOT, 1, Ic2Materials.ADVANCED_ALLOY);
					compressing(Ic2Materials.CARBON_MESH, 1, Ic2Materials.CARBON_PLATE);
					compressing(Ic2Materials.COAL_BALL, 1, Ic2Materials.COMPRESSED_COAL_BALL);
					compressing(Ic2Materials.COAL_CHUNK, 1, Items.DIAMOND);
				}

				private void macerating(Ingredient ingredient, String name, ItemLike result, int resultCount) {
					MachineRecipeBuilder.of(MachineRecipe.Process.MACERATING, ingredient, result, resultCount).save(output, name);
				}

				/** Named after the input item. */
				private void macerating(ItemLike input, ItemLike result, int resultCount) {
					macerating(Ingredient.of(input), path(input), result, resultCount);
				}

				private void extracting(ItemLike input, ItemLike result) {
					MachineRecipeBuilder.of(MachineRecipe.Process.EXTRACTING, Ingredient.of(input), result, 1)
							.save(output, path(input));
				}

				private void compressing(ItemLike input, int count, ItemLike result) {
					MachineRecipeBuilder.of(MachineRecipe.Process.COMPRESSING, Ingredient.of(input), count, result, 1)
							.save(output, path(input));
				}
			};
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 machine recipes";
		}
	}

	/**
	 * The crafting-table recipes of the machines outside the common cycle, as in 1.2.5; each saved
	 * under the id of the machine it makes. The mass fabricator has none yet: it needs the lapotron
	 * crystal (ic2-electric-items).
	 */
	static final class Crafting extends FabricRecipeProvider {
		Crafting(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					ItemLike inductionFurnace = Ic2Machines.INDUCTION_FURNACE_ITEM;
					save(inductionFurnace, shaped(inductionFurnace, "CCC", "CFC", "CMC")
							.define('C', ConventionalItemTags.COPPER_INGOTS)
							.define('F', Ic2Machines.electricItem(MachineKind.ELECTRIC_FURNACE))
							.define('M', Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM)
							.unlockedBy("has_advanced_machine_block", has(Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM)));
					ItemLike canningMachine = Ic2Machines.CANNING_MACHINE_ITEM;
					save(canningMachine, shaped(canningMachine, "TCT", "TMT", "TTT")
							.define('T', CoreTags.TIN_INGOTS)
							.define('C', Ic2Materials.ELECTRONIC_CIRCUIT)
							.define('M', Ic2Materials.MACHINE_BLOCK_ITEM)
							.unlockedBy("has_machine_block", has(Ic2Materials.MACHINE_BLOCK_ITEM)));
					ItemLike electrolyzer = Ic2Machines.ELECTROLYZER_ITEM;
					save(electrolyzer, shaped(electrolyzer, "c c", "cCc", "EME")
							.define('c', Ic2.cableItem(CableType.COPPER_CABLE))
							.define('C', Ic2Materials.ELECTRONIC_CIRCUIT)
							.define('E', Ic2Materials.EMPTY_CELL)
							.define('M', Ic2Materials.MACHINE_BLOCK_ITEM)
							.unlockedBy("has_machine_block", has(Ic2Materials.MACHINE_BLOCK_ITEM)));
				}

				private ShapedRecipeBuilder shaped(ItemLike result, String top, String middle, String bottom) {
					return shaped(RecipeCategory.MISC, result).pattern(top).pattern(middle).pattern(bottom);
				}

				/** Saved under the result's id. */
				private void save(ItemLike result, ShapedRecipeBuilder builder) {
					builder.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(path(result))));
				}
			};
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 machine crafting";
		}
	}

	/**
	 * As in 1.2.5: the electric furnace and the iron furnace drop themselves, the induction furnace and
	 * the mass fabricator an advanced machine casing, the other machines (canning machine and electrolyzer included) a machine casing (the wrench that saves the machine
	 * comes later).
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (MachineKind kind : Ic2Machines.electricKinds()) {
				if (kind == MachineKind.ELECTRIC_FURNACE) {
					dropSelf(Ic2Machines.electricBlock(kind));
				} else {
					dropOther(Ic2Machines.electricBlock(kind), Ic2Materials.MACHINE_BLOCK_ITEM);
				}
			}
			dropSelf(Ic2Machines.IRON_FURNACE);
			dropOther(Ic2Machines.INDUCTION_FURNACE, Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM);
			dropOther(Ic2Machines.CANNING_MACHINE, Ic2Materials.MACHINE_BLOCK_ITEM);
			dropOther(Ic2Machines.ELECTROLYZER, Ic2Materials.MACHINE_BLOCK_ITEM);
			dropOther(Ic2Machines.MASS_FABRICATOR, Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 machine loot";
		}
	}

	/**
	 * A cube per machine and per look, the front texture on the north face and the side texture on
	 * the other five, the {@code _active} pair for the working look; the block state turns the cube
	 * so that the front sits on the horizontal {@code facing}. The item shows the idle cube. The
	 * same form as {@code Ic2Data.Models.facingMachine}, copied so the two files stay independent.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (MachineKind kind : Ic2Machines.electricKinds()) {
				facingMachine(generators, Ic2Machines.electricBlock(kind));
			}
			facingMachine(generators, Ic2Machines.IRON_FURNACE);
			facingMachine(generators, Ic2Machines.INDUCTION_FURNACE);
			facingMachine(generators, Ic2Machines.CANNING_MACHINE);
			facingMachine(generators, Ic2Machines.ELECTROLYZER);
			fabricator(generators, Ic2Machines.MASS_FABRICATOR);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		/** Writes the two cubes, the block state over {@code active} and {@code facing}, and the item model. */
		static void facingMachine(BlockModelGenerators generators, Block block) {
			Identifier idle = ModelTemplates.CUBE.create(block, faces(block, ""), generators.modelOutput);
			Identifier lit = ModelTemplates.CUBE.createWithSuffix(block, "_active", faces(block, "_active"), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
					.with(PropertyDispatch.initial(MachineBlock.ACTIVE)
							.select(false, BlockModelGenerators.plainVariant(idle))
							.select(true, BlockModelGenerators.plainVariant(lit)))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(block, idle);
		}

		/**
		 * The mass fabricator: a third cube, {@code _scrap}, for running with amplifier; the block state
		 * picks the look over {@code active} and {@code scrap} (idle whenever {@code active} is false).
		 */
		static void fabricator(BlockModelGenerators generators, Block block) {
			Identifier idle = ModelTemplates.CUBE.create(block, faces(block, ""), generators.modelOutput);
			Identifier lit = ModelTemplates.CUBE.createWithSuffix(block, "_active", faces(block, "_active"), generators.modelOutput);
			Identifier amplified = ModelTemplates.CUBE.createWithSuffix(block, "_scrap", faces(block, "_scrap"), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
					.with(PropertyDispatch.initial(MachineBlock.ACTIVE, MachineBlock.Fabricator.SCRAP)
							.generate((active, scrap) -> BlockModelGenerators.plainVariant(!active ? idle : scrap ? amplified : lit)))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(block, idle);
		}

		/** {@code block/<id>_front<look>} on the north face, {@code block/<id>_side<look>} on the rest. */
		private static TextureMapping faces(Block block, String look) {
			Material front = TextureMapping.getBlockTexture(block, "_front" + look);
			Material side = TextureMapping.getBlockTexture(block, "_side" + look);
			return new TextureMapping()
					.put(TextureSlot.NORTH, front)
					.put(TextureSlot.SOUTH, side)
					.put(TextureSlot.EAST, side)
					.put(TextureSlot.WEST, side)
					.put(TextureSlot.UP, side)
					.put(TextureSlot.DOWN, side)
					.put(TextureSlot.PARTICLE, side);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 machine models";
		}
	}
}
