package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.AssemblyRecipe;
import com.goodoldtimes.buildcraft.AssemblyTableBlock;
import com.goodoldtimes.buildcraft.BuildCraftGates;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftSilicon;
import com.goodoldtimes.buildcraft.LaserBlock;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.block.dispatch.VariantMutator;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/**
 * Data of BuildCraft Silicon and the gates: the models and loot of the laser and the assembly
 * table, the flat models of the chipsets, wires and gates, and the assembly recipes.
 * Called from {@link BuildCraftData#addProviders}.
 */
final class BuildCraftSiliconData {
	private BuildCraftSiliconData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Loot::new);
		pack.addProvider(AssemblyRecipes::new);
	}

	/** Both blocks drop themselves; the assembly table's contents vanish when it is broken. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(BuildCraftSilicon.LASER);
			dropSelf(BuildCraftSilicon.ASSEMBLY_TABLE);
		}

		@Override
		public String getName() {
			return "BuildCraft Silicon loot";
		}
	}

	/**
	 * The laser as a cube turned to its six facings (its {@code _top} face is the one it emits
	 * from), the assembly table as a low box, and flat models for the chipsets, wires and gates.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			laser(generators);
			assemblyTable(generators);
		}

		/** The model points its top face up; each facing turns it, as the vanilla piston does. */
		private static void laser(BlockModelGenerators generators) {
			Identifier model = ModelTemplates.CUBE_BOTTOM_TOP.create(BuildCraftSilicon.LASER,
					TextureMapping.cubeBottomTop(BuildCraftSilicon.LASER), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(BuildCraftSilicon.LASER, BlockModelGenerators.plainVariant(model))
					.with(PropertyDispatch.modify(LaserBlock.FACING).generate(Models::turnTo)));
			generators.registerSimpleItemModel(BuildCraftSilicon.LASER, model);
		}

		/** The turn that takes a face pointing up to {@code facing}. */
		private static VariantMutator turnTo(Direction facing) {
			return switch (facing) {
				case UP -> variant -> variant;
				case DOWN -> BlockModelGenerators.X_ROT_180;
				case NORTH -> BlockModelGenerators.X_ROT_270;
				case SOUTH -> BlockModelGenerators.X_ROT_90;
				case EAST -> BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_90);
				case WEST -> BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_270);
			};
		}

		/** One box as high as the block ({@link AssemblyTableBlock#HEIGHT} sixteenths), its own top, bottom and side. */
		private static void assemblyTable(BlockModelGenerators generators) {
			Identifier top = TextureMapping.getBlockTexture(BuildCraftSilicon.ASSEMBLY_TABLE, "_top").sprite();
			Identifier bottom = TextureMapping.getBlockTexture(BuildCraftSilicon.ASSEMBLY_TABLE, "_bottom").sprite();
			Identifier side = TextureMapping.getBlockTexture(BuildCraftSilicon.ASSEMBLY_TABLE, "_side").sprite();
			Identifier model = GoodOldTimes.id("block/" + BuildCraftSilicon.ASSEMBLY_TABLE_ID);
			generators.modelOutput.accept(model, () -> lowBox(top, bottom, side));
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(BuildCraftSilicon.ASSEMBLY_TABLE,
					BlockModelGenerators.plainVariant(model)));
			generators.registerSimpleItemModel(BuildCraftSilicon.ASSEMBLY_TABLE, model);
		}

		private static JsonObject lowBox(Identifier top, Identifier bottom, Identifier side) {
			JsonObject model = new JsonObject();
			model.addProperty("parent", "minecraft:block/block");
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", side.toString());
			textures.addProperty("top", top.toString());
			textures.addProperty("bottom", bottom.toString());
			textures.addProperty("side", side.toString());
			model.add("textures", textures);
			JsonObject element = new JsonObject();
			element.add("from", vector(0, 0, 0));
			element.add("to", vector(16, AssemblyTableBlock.HEIGHT, 16));
			JsonObject faces = new JsonObject();
			for (Direction face : Direction.values()) {
				JsonObject entry = new JsonObject();
				entry.addProperty("texture", face == Direction.UP ? "#top" : face == Direction.DOWN ? "#bottom" : "#side");
				if (face == Direction.DOWN) {
					entry.addProperty("cullface", "down");
				}
				faces.add(face.getSerializedName(), entry);
			}
			element.add("faces", faces);
			JsonArray elements = new JsonArray();
			elements.add(element);
			model.add("elements", elements);
			return model;
		}

		private static JsonArray vector(int x, int y, int z) {
			JsonArray vector = new JsonArray();
			vector.add(x);
			vector.add(y);
			vector.add(z);
			return vector;
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : List.of(BuildCraftSilicon.REDSTONE_CHIPSET, BuildCraftSilicon.REDSTONE_IRON_CHIPSET,
					BuildCraftSilicon.REDSTONE_GOLDEN_CHIPSET, BuildCraftSilicon.REDSTONE_DIAMOND_CHIPSET, BuildCraftGates.RED_PIPE_WIRE,
					BuildCraftGates.BLUE_PIPE_WIRE, BuildCraftGates.GREEN_PIPE_WIRE, BuildCraftGates.YELLOW_PIPE_WIRE, BuildCraftGates.GATE,
					BuildCraftGates.IRON_AND_GATE, BuildCraftGates.IRON_OR_GATE, BuildCraftGates.GOLD_AND_GATE, BuildCraftGates.GOLD_OR_GATE,
					BuildCraftGates.DIAMOND_AND_GATE, BuildCraftGates.DIAMOND_OR_GATE)) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "BuildCraft Silicon models";
		}
	}

	/** Saves one assembly recipe as {@code good-old-times:assembly/<path of the result>}. No advancement. */
	static void assembly(RecipeOutput output, List<Item> ingredients, int energy, Item result, int count) {
		String name = BuiltInRegistries.ITEM.getKey(result).getPath();
		ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(AssemblyRecipe.ID.getPath() + "/" + name));
		output.accept(key, new AssemblyRecipe(ingredients, energy, new ItemStackTemplate(result, count)), null);
	}

	/** The assembly table's recipes of BuildCraft 3.1.5, and the two crafting recipes of the laser and the table. */
	static final class AssemblyRecipes extends FabricRecipeProvider {
		AssemblyRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes,
				BootstrapContext<Advancement> advancements) {
			return new RecipeProvider(recipes, advancements) {
				@Override
				public void buildRecipes() {
					assembly(output, List.of(Items.REDSTONE), 10000, BuildCraftSilicon.REDSTONE_CHIPSET, 1);
					assembly(output, List.of(Items.REDSTONE, Items.IRON_INGOT), 20000, BuildCraftSilicon.REDSTONE_IRON_CHIPSET, 1);
					assembly(output, List.of(Items.REDSTONE, Items.GOLD_INGOT), 40000, BuildCraftSilicon.REDSTONE_GOLDEN_CHIPSET, 1);
					assembly(output, List.of(Items.REDSTONE, Items.DIAMOND), 80000, BuildCraftSilicon.REDSTONE_DIAMOND_CHIPSET, 1);
					// Eight wires per recipe: a dye, redstone and an iron ingot.
					assembly(output, List.of(Items.DYE.red(), Items.REDSTONE, Items.IRON_INGOT), 500, BuildCraftGates.RED_PIPE_WIRE, 8);
					assembly(output, List.of(Items.LAPIS_LAZULI, Items.REDSTONE, Items.IRON_INGOT), 500, BuildCraftGates.BLUE_PIPE_WIRE, 8);
					assembly(output, List.of(Items.DYE.green(), Items.REDSTONE, Items.IRON_INGOT), 500, BuildCraftGates.GREEN_PIPE_WIRE, 8);
					assembly(output, List.of(Items.DYE.yellow(), Items.REDSTONE, Items.IRON_INGOT), 500, BuildCraftGates.YELLOW_PIPE_WIRE, 8);
					assembly(output, List.of(BuildCraftSilicon.REDSTONE_CHIPSET), 20000, BuildCraftGates.GATE, 1);
					List<Item> iron = List.of(BuildCraftSilicon.REDSTONE_IRON_CHIPSET, BuildCraftGates.RED_PIPE_WIRE);
					assembly(output, iron, 40000, BuildCraftGates.IRON_AND_GATE, 1);
					assembly(output, iron, 40000, BuildCraftGates.IRON_OR_GATE, 1);
					List<Item> gold = List.of(BuildCraftSilicon.REDSTONE_GOLDEN_CHIPSET, BuildCraftGates.RED_PIPE_WIRE, BuildCraftGates.BLUE_PIPE_WIRE);
					assembly(output, gold, 80000, BuildCraftGates.GOLD_AND_GATE, 1);
					assembly(output, gold, 80000, BuildCraftGates.GOLD_OR_GATE, 1);
					List<Item> diamond = List.of(BuildCraftSilicon.REDSTONE_DIAMOND_CHIPSET, BuildCraftGates.RED_PIPE_WIRE,
							BuildCraftGates.BLUE_PIPE_WIRE, BuildCraftGates.GREEN_PIPE_WIRE, BuildCraftGates.YELLOW_PIPE_WIRE);
					assembly(output, diamond, 160000, BuildCraftGates.DIAMOND_AND_GATE, 1);
					assembly(output, diamond, 160000, BuildCraftGates.DIAMOND_OR_GATE, 1);
					shaped(RecipeCategory.MISC, BuildCraftSilicon.LASER_ITEM).pattern("ORR").pattern("DDR").pattern("ORR")
							.define('O', Items.OBSIDIAN).define('R', Items.REDSTONE).define('D', Items.DIAMOND)
							.unlockedBy("has_diamond", has(Items.DIAMOND)).save(output, key(BuildCraftSilicon.LASER_ID));
					shaped(RecipeCategory.MISC, BuildCraftSilicon.ASSEMBLY_TABLE_ITEM).pattern("ORO").pattern("ODO").pattern("OGO")
							.define('O', Items.OBSIDIAN).define('R', Items.REDSTONE).define('D', Items.DIAMOND)
							.define('G', BuildCraftItems.DIAMOND_GEAR).unlockedBy("has_diamond_gear", has(BuildCraftItems.DIAMOND_GEAR))
							.save(output, key(BuildCraftSilicon.ASSEMBLY_TABLE_ID));
					}

				private ResourceKey<Recipe<?>> key(String id) {
					return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
				}
			};
		}

		@Override
		public String getName() {
			return "BuildCraft Silicon assembly recipes";
		}
	}
}
