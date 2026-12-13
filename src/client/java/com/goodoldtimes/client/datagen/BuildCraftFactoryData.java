package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftFactory;
import com.goodoldtimes.buildcraft.BuildCraftFactoryMachines;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.FrameBlock;
import com.goodoldtimes.buildcraft.TankBlock;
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
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/**
 * Data of BuildCraft Factory: the models, block states, loot and the six recipes of the eight
 * blocks. The refinery's block model is a hand-written file ({@code block/refinery}); only its
 * block state and item model are generated here. Called from {@link BuildCraftData#addProviders}.
 */
final class BuildCraftFactoryData {
	private BuildCraftFactoryData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
	}

	/** Every block drops itself, except the mining pipe and the frame, which drop nothing. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(BuildCraftFactory.MINING_WELL);
			dropSelf(BuildCraftFactory.QUARRY);
			dropSelf(BuildCraftFactoryMachines.AUTO_WORKBENCH);
			dropSelf(BuildCraftFactoryMachines.TANK);
			dropSelf(BuildCraftFactoryMachines.PUMP);
			dropSelf(BuildCraftFactoryMachines.REFINERY);
			add(BuildCraftFactory.MINING_PIPE, noDrop());
			add(BuildCraftFactory.FRAME, noDrop());
		}

		@Override
		public String getName() {
			return "BuildCraft Factory loot";
		}
	}

	/** The six crafting-table recipes of the factory machines in 3.1.5, one result each. */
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
					shaped(RecipeCategory.MISC, BuildCraftFactory.MINING_WELL_ITEM).pattern("iri").pattern("igi").pattern("ipi")
							.define('i', Items.IRON_INGOT).define('r', Items.REDSTONE).define('g', BuildCraftItems.IRON_GEAR)
							.define('p', Items.IRON_PICKAXE).unlockedBy("has_iron_gear", has(BuildCraftItems.IRON_GEAR))
							.save(output, key("mining_well"));
					shaped(RecipeCategory.MISC, BuildCraftFactory.QUARRY_ITEM).pattern("iri").pattern("gig").pattern("dpd")
							.define('i', BuildCraftItems.IRON_GEAR).define('r', Items.REDSTONE).define('g', BuildCraftItems.GOLD_GEAR)
							.define('d', BuildCraftItems.DIAMOND_GEAR).define('p', Items.DIAMOND_PICKAXE)
							.unlockedBy("has_diamond_gear", has(BuildCraftItems.DIAMOND_GEAR)).save(output, key("quarry"));
					shaped(RecipeCategory.MISC, BuildCraftFactoryMachines.AUTO_WORKBENCH_ITEM).pattern(" g ").pattern("gwg").pattern(" g ")
							.define('g', BuildCraftItems.WOODEN_GEAR).define('w', Items.CRAFTING_TABLE)
							.unlockedBy("has_wooden_gear", has(BuildCraftItems.WOODEN_GEAR)).save(output, key("auto_workbench"));
					shaped(RecipeCategory.MISC, BuildCraftFactoryMachines.PUMP_ITEM).pattern("T").pattern("W")
							.define('T', BuildCraftFactoryMachines.TANK_ITEM).define('W', BuildCraftFactory.MINING_WELL_ITEM)
							.unlockedBy("has_tank", has(BuildCraftFactoryMachines.TANK_ITEM)).save(output, key("buildcraft_pump"));
					shaped(RecipeCategory.MISC, BuildCraftFactoryMachines.TANK_ITEM).pattern("ggg").pattern("g g").pattern("ggg")
							.define('g', Items.GLASS).unlockedBy("has_glass", has(Items.GLASS)).save(output, key("buildcraft_tank"));
					shaped(RecipeCategory.MISC, BuildCraftFactoryMachines.REFINERY_ITEM).pattern("RTR").pattern("TGT")
							.define('R', Items.REDSTONE_TORCH).define('T', BuildCraftFactoryMachines.TANK_ITEM)
							.define('G', BuildCraftItems.DIAMOND_GEAR).unlockedBy("has_tank", has(BuildCraftFactoryMachines.TANK_ITEM))
							.save(output, key("refinery"));
				}

				private ResourceKey<Recipe<?>> key(String id) {
					return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
				}
			};
		}

		@Override
		public String getName() {
			return "BuildCraft Factory recipes";
		}
	}

	/**
	 * The mining well and the quarry as oriented cubes written here (their front on the north face
	 * of the model, turned to {@code facing}); the mining pipe, the tank and the frame as boxes; the
	 * pump and the automatic crafting table as plain cubes; the refinery's block state and item
	 * point at its hand-written model. The tank, the pump's tube, the quarry's arm and the
	 * refinery's fluids are drawn by block entity renderers: these are the static shells.
	 */
	static final class Models extends FabricModelProvider {
		/** The refinery's block model, a hand-written file. */
		private static final Identifier REFINERY_MODEL = GoodOldTimes.id("block/refinery");

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			miningWell(generators);
			quarry(generators);
			miningPipe(generators);
			frame(generators);
			tank(generators);
			Identifier pump = ModelTemplates.CUBE_BOTTOM_TOP.create(BuildCraftFactoryMachines.PUMP,
					TextureMapping.cubeBottomTop(BuildCraftFactoryMachines.PUMP), generators.modelOutput);
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(BuildCraftFactoryMachines.PUMP,
					BlockModelGenerators.plainVariant(pump)));
			generators.registerSimpleItemModel(BuildCraftFactoryMachines.PUMP, pump);
			Identifier workbench = ModelTemplates.CUBE_COLUMN.create(BuildCraftFactoryMachines.AUTO_WORKBENCH,
					TextureMapping.column(TextureMapping.getBlockTexture(BuildCraftFactoryMachines.AUTO_WORKBENCH, "_side"),
							TextureMapping.getBlockTexture(BuildCraftFactoryMachines.AUTO_WORKBENCH, "_top")),
					generators.modelOutput);
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(BuildCraftFactoryMachines.AUTO_WORKBENCH,
					BlockModelGenerators.plainVariant(workbench)));
			generators.registerSimpleItemModel(BuildCraftFactoryMachines.AUTO_WORKBENCH, workbench);
			generators.blockStateOutput.accept(MultiVariantGenerator
					.dispatch(BuildCraftFactoryMachines.REFINERY, BlockModelGenerators.plainVariant(REFINERY_MODEL))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(BuildCraftFactoryMachines.REFINERY, REFINERY_MODEL);
		}

		/** Front, back (opposite the front and under the block), side and top. */
		private static void miningWell(BlockModelGenerators generators) {
			Block block = BuildCraftFactory.MINING_WELL;
			Identifier front = sprite(block, "_front");
			Identifier back = sprite(block, "_back");
			Identifier side = sprite(block, "_side");
			Identifier top = sprite(block, "_top");
			Identifier model = GoodOldTimes.id("block/mining_well");
			generators.modelOutput.accept(model, () -> cube(back, top, front, back, side, side));
			facingBlock(generators, block, model);
		}

		/** Front, top, and the side texture on the other four faces. */
		private static void quarry(BlockModelGenerators generators) {
			Block block = BuildCraftFactory.QUARRY;
			Identifier front = sprite(block, "_front");
			Identifier side = sprite(block, "_side");
			Identifier top = sprite(block, "_top");
			Identifier model = GoodOldTimes.id("block/quarry");
			generators.modelOutput.accept(model, () -> cube(side, top, front, side, side, side));
			facingBlock(generators, block, model);
		}

		private static void facingBlock(BlockModelGenerators generators, Block block, Identifier model) {
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(block, model);
		}

		/** One box 4 to 12 wide and the full height. */
		private static void miningPipe(BlockModelGenerators generators) {
			Block block = BuildCraftFactory.MINING_PIPE;
			Identifier texture = TextureMapping.getBlockTexture(block).sprite();
			Identifier model = GoodOldTimes.id("block/buildcraft_mining_pipe");
			generators.modelOutput.accept(model, () -> box(new int[] {4, 0, 4, 12, 16, 12}, texture, texture, texture));
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
			generators.registerSimpleItemModel(block, model);
		}

		/** The core 4 to 12 always, one arm (the north one, turned) per connected face. */
		private static void frame(BlockModelGenerators generators) {
			Block block = BuildCraftFactory.FRAME;
			Identifier texture = TextureMapping.getBlockTexture(block).sprite();
			Identifier core = GoodOldTimes.id("block/buildcraft_frame_core");
			Identifier arm = GoodOldTimes.id("block/buildcraft_frame_arm");
			generators.modelOutput.accept(core, () -> box(new int[] {4, 4, 4, 12, 12, 12}, texture, texture, texture));
			generators.modelOutput.accept(arm, () -> box(new int[] {4, 4, 0, 12, 12, 4}, texture, texture, texture));
			MultiPartGenerator parts = MultiPartGenerator.multiPart(block);
			parts.with(BlockModelGenerators.plainVariant(core));
			for (Direction direction : Direction.values()) {
				parts.with(new ConditionBuilder().term(FrameBlock.CONNECTED.get(direction), true), armVariant(arm, direction));
			}
			generators.blockStateOutput.accept(parts);
			generators.registerSimpleItemModel(block, core);
		}

		/** The north arm turned to {@code direction}. */
		private static MultiVariant armVariant(Identifier armModel, Direction direction) {
			MultiVariant north = BlockModelGenerators.plainVariant(armModel);
			return switch (direction) {
				case NORTH -> north;
				case EAST -> north.with(BlockModelGenerators.Y_ROT_90);
				case SOUTH -> north.with(BlockModelGenerators.Y_ROT_180);
				case WEST -> north.with(BlockModelGenerators.Y_ROT_270);
				case UP -> north.with(BlockModelGenerators.X_ROT_270);
				case DOWN -> north.with(BlockModelGenerators.X_ROT_90);
			};
		}

		/** One box 2 to 14 wide and the full height, the side texture changing with {@code stacked}; the item is the single tank. */
		private static void tank(BlockModelGenerators generators) {
			Block block = BuildCraftFactoryMachines.TANK;
			Identifier end = sprite(block, "_top");
			Identifier single = GoodOldTimes.id("block/buildcraft_tank");
			Identifier stacked = GoodOldTimes.id("block/buildcraft_tank_stacked");
			Identifier singleSide = sprite(block, "_side");
			Identifier stackedSide = sprite(block, "_side_stacked");
			generators.modelOutput.accept(single, () -> box(new int[] {2, 0, 2, 14, 16, 14}, singleSide, end, singleSide));
			generators.modelOutput.accept(stacked, () -> box(new int[] {2, 0, 2, 14, 16, 14}, stackedSide, end, stackedSide));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
					.with(PropertyDispatch.initial(TankBlock.STACKED)
							.select(false, BlockModelGenerators.plainVariant(single))
							.select(true, BlockModelGenerators.plainVariant(stacked))));
			generators.registerSimpleItemModel(block, single);
		}

		private static Identifier sprite(Block block, String suffix) {
			return TextureMapping.getBlockTexture(block, suffix).sprite();
		}

		/** A full cube, one texture per face. */
		private static JsonObject cube(Identifier down, Identifier up, Identifier north, Identifier south, Identifier west,
				Identifier east) {
			JsonObject model = new JsonObject();
			model.addProperty("parent", "minecraft:block/block");
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", west.toString());
			textures.addProperty("down", down.toString());
			textures.addProperty("up", up.toString());
			textures.addProperty("north", north.toString());
			textures.addProperty("south", south.toString());
			textures.addProperty("west", west.toString());
			textures.addProperty("east", east.toString());
			model.add("textures", textures);
			JsonObject element = new JsonObject();
			element.add("from", vector(0, 0, 0));
			element.add("to", vector(16, 16, 16));
			JsonObject faces = new JsonObject();
			for (Direction face : Direction.values()) {
				JsonObject side = new JsonObject();
				side.addProperty("texture", "#" + face.getSerializedName());
				side.addProperty("cullface", face.getSerializedName());
				faces.add(face.getSerializedName(), side);
			}
			element.add("faces", faces);
			JsonArray elements = new JsonArray();
			elements.add(element);
			model.add("elements", elements);
			return model;
		}

		/** A model of one box: {@code side} on the four horizontal faces, {@code end} up and down. */
		private static JsonObject box(int[] box, Identifier side, Identifier end, Identifier particle) {
			JsonObject model = new JsonObject();
			model.addProperty("parent", "minecraft:block/block");
			JsonObject textures = new JsonObject();
			textures.addProperty("particle", particle.toString());
			textures.addProperty("side", side.toString());
			textures.addProperty("end", end.toString());
			model.add("textures", textures);
			JsonObject element = new JsonObject();
			element.add("from", vector(box[0], box[1], box[2]));
			element.add("to", vector(box[3], box[4], box[5]));
			JsonObject faces = new JsonObject();
			for (Direction face : Direction.values()) {
				JsonObject entry = new JsonObject();
				entry.addProperty("texture", face.getAxis().isVertical() ? "#end" : "#side");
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
		}

		@Override
		public String getName() {
			return "BuildCraft Factory models";
		}
	}
}
