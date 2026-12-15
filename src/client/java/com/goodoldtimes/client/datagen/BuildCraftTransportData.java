package com.goodoldtimes.client.datagen;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.PipeMaterial;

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
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

/**
 * Data of BuildCraft Transport: the recipes, the loot and the models of the pipes, and the recipe
 * and model of the pipe waterproof. Called from {@link BuildCraftData#addProviders}.
 */
final class BuildCraftTransportData {
	private BuildCraftTransportData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
	}

	/** Each pipe drops itself, broken with or without a tool. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (PipeKind kind : PipeKind.buildcraft()) {
				dropSelf(BuildCraftTransport.block(kind));
			}
		}

		@Override
		public String getName() {
			return "BuildCraft transport loot";
		}
	}

	/**
	 * The crafting-table recipes of the pipes in 3.1.5. The original shapes, a row in the middle of
	 * the 3 × 3 and a pair in the left column of the 2 × 2, are written as the single row or column
	 * they hold: a shaped recipe that small matches anywhere in the grid.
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
					transport(PipeKind.WOODEN_TRANSPORT_PIPE).define('M', ItemTags.PLANKS).unlockedBy("has_glass", has(Items.GLASS))
							.save(output, key(PipeKind.WOODEN_TRANSPORT_PIPE.id()));
					transport(PipeKind.COBBLESTONE_TRANSPORT_PIPE, Items.COBBLESTONE);
					transport(PipeKind.STONE_TRANSPORT_PIPE, Items.STONE);
					transport(PipeKind.IRON_TRANSPORT_PIPE, Items.IRON_INGOT);
					transport(PipeKind.GOLDEN_TRANSPORT_PIPE, Items.GOLD_INGOT);
					transport(PipeKind.DIAMOND_TRANSPORT_PIPE, Items.DIAMOND);
					transport(PipeKind.OBSIDIAN_TRANSPORT_PIPE, Items.OBSIDIAN);
					shaped(RecipeCategory.MISC, BuildCraftTransport.item(PipeKind.STRIPES_TRANSPORT_PIPE), 8).pattern("IGY")
							.define('I', Items.INK_SAC).define('G', Items.GLASS).define('Y', Items.DYE.yellow())
							.unlockedBy("has_glass", has(Items.GLASS)).save(output, key(PipeKind.STRIPES_TRANSPORT_PIPE.id()));
					shaped(RecipeCategory.MISC, BuildCraftTransport.PIPE_WATERPROOF).pattern("D").define('D', Items.DYE.green())
							.unlockedBy("has_green_dye", has(Items.DYE.green())).save(output, key("pipe_waterproof"));
					above(PipeKind.WOODEN_WATERPROOF_PIPE, 'W', BuildCraftTransport.PIPE_WATERPROOF, PipeKind.WOODEN_TRANSPORT_PIPE);
					above(PipeKind.COBBLESTONE_WATERPROOF_PIPE, 'W', BuildCraftTransport.PIPE_WATERPROOF, PipeKind.COBBLESTONE_TRANSPORT_PIPE);
					above(PipeKind.STONE_WATERPROOF_PIPE, 'W', BuildCraftTransport.PIPE_WATERPROOF, PipeKind.STONE_TRANSPORT_PIPE);
					above(PipeKind.IRON_WATERPROOF_PIPE, 'W', BuildCraftTransport.PIPE_WATERPROOF, PipeKind.IRON_TRANSPORT_PIPE);
					above(PipeKind.GOLDEN_WATERPROOF_PIPE, 'W', BuildCraftTransport.PIPE_WATERPROOF, PipeKind.GOLDEN_TRANSPORT_PIPE);
					above(PipeKind.WOODEN_CONDUCTIVE_PIPE, 'R', Items.REDSTONE, PipeKind.WOODEN_TRANSPORT_PIPE);
					above(PipeKind.STONE_CONDUCTIVE_PIPE, 'R', Items.REDSTONE, PipeKind.STONE_TRANSPORT_PIPE);
					above(PipeKind.GOLDEN_CONDUCTIVE_PIPE, 'R', Items.REDSTONE, PipeKind.GOLDEN_TRANSPORT_PIPE);
					above(PipeKind.COBBLESTONE_STRUCTURE_PIPE, 'G', Items.GRAVEL, PipeKind.COBBLESTONE_TRANSPORT_PIPE);
				}

				/** Eight transport pipes: material ({@code M}, defined by the caller), glass, material in one row. */
				private ShapedRecipeBuilder transport(PipeKind kind) {
					return shaped(RecipeCategory.MISC, BuildCraftTransport.item(kind), 8).pattern("MGM").define('G', Items.GLASS);
				}

				private void transport(PipeKind kind, ItemLike material) {
					transport(kind).define('M', material).unlockedBy("has_glass", has(Items.GLASS)).save(output, key(kind.id()));
				}

				/** One pipe of {@code result}: {@code top} (under {@code symbol}) above a pipe of {@code below}. */
				private void above(PipeKind result, char symbol, ItemLike top, PipeKind below) {
					Item pipe = BuildCraftTransport.item(below);
					shaped(RecipeCategory.MISC, BuildCraftTransport.item(result)).pattern(String.valueOf(symbol)).pattern("P")
							.define(symbol, top).define('P', pipe).unlockedBy("has_pipe", has(pipe)).save(output, key(result.id()));
				}

				private ResourceKey<Recipe<?>> key(String id) {
					return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
				}
			};
		}

		@Override
		public String getName() {
			return "BuildCraft transport recipes";
		}
	}

	/**
	 * Each pipe: a multipart block state, the centre always and one arm per connected face, over
	 * the hand-written parents {@code block/pipe_centre} and {@code block/pipe_arm} (the arm points
	 * north and is turned to its face), textured by {@code block/<id>}. A wooden pipe shows
	 * {@code block/<id>_source} on the arm of its target; an iron pipe shows {@code block/<id>} on the
	 * arm of its target and {@code block/<id>_closed} on the others; the diamond pipe shows
	 * {@code block/diamond_transport_pipe_<face>} on each arm. The item is flat, the tile
	 * {@code block/<id>}.
	 */
	static final class Models extends FabricModelProvider {
		private static final TextureSlot PIPE = TextureSlot.create("pipe");
		private static final ModelTemplate CENTRE = new ModelTemplate(Optional.of(GoodOldTimes.id("block/pipe_centre")), Optional.empty(), PIPE);
		private static final ModelTemplate ARM = new ModelTemplate(Optional.of(GoodOldTimes.id("block/pipe_arm")), Optional.empty(), PIPE);

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (PipeKind kind : PipeKind.buildcraft()) {
				pipe(generators, kind);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (PipeKind kind : PipeKind.buildcraft()) {
				GenericPipeBlock block = BuildCraftTransport.block(kind);
				Identifier model = ModelTemplates.FLAT_ITEM.create(BuildCraftTransport.item(kind),
						TextureMapping.layer0(TextureMapping.getBlockTexture(block)), generators.modelOutput);
				generators.itemModelOutput.accept(BuildCraftTransport.item(kind), ItemModelUtils.plainModel(model));
			}
			generators.generateFlatItem(BuildCraftTransport.PIPE_WATERPROOF, ModelTemplates.FLAT_ITEM);
		}

		private static void pipe(BlockModelGenerators generators, PipeKind kind) {
			GenericPipeBlock block = BuildCraftTransport.block(kind);
			MultiPartGenerator parts = MultiPartGenerator.multiPart(block);
			parts.with(BlockModelGenerators.plainVariant(CENTRE.createWithSuffix(block, "_centre", texture(block, ""), generators.modelOutput)));
			if (kind.material() == PipeMaterial.DIAMOND) {
				for (Direction direction : Direction.values()) {
					String face = "_" + direction.getSerializedName();
					Identifier coloured = ARM.createWithSuffix(block, "_arm" + face, texture(block, face), generators.modelOutput);
					parts.with(connected(direction), armVariant(coloured, direction));
				}
				generators.blockStateOutput.accept(parts);
				return;
			}
			Identifier arm = ARM.createWithSuffix(block, "_arm", texture(block, ""), generators.modelOutput);
			if (kind.material() == PipeMaterial.WOOD) {
				Identifier source = ARM.createWithSuffix(block, "_arm_source", texture(block, "_source"), generators.modelOutput);
				for (Direction direction : Direction.values()) {
					GenericPipeBlock.Target target = GenericPipeBlock.Target.of(direction);
					parts.with(connected(direction).negatedTerm(GenericPipeBlock.TARGET, target), armVariant(arm, direction));
					parts.with(connected(direction).term(GenericPipeBlock.TARGET, target), armVariant(source, direction));
				}
			} else if (kind.material() == PipeMaterial.IRON) {
				Identifier closed = ARM.createWithSuffix(block, "_arm_closed", texture(block, "_closed"), generators.modelOutput);
				for (Direction direction : Direction.values()) {
					GenericPipeBlock.Target target = GenericPipeBlock.Target.of(direction);
					parts.with(connected(direction).term(GenericPipeBlock.TARGET, target), armVariant(arm, direction));
					parts.with(connected(direction).negatedTerm(GenericPipeBlock.TARGET, target), armVariant(closed, direction));
				}
			} else {
				for (Direction direction : Direction.values()) {
					parts.with(connected(direction), armVariant(arm, direction));
				}
			}
			generators.blockStateOutput.accept(parts);
		}

		private static TextureMapping texture(GenericPipeBlock block, String suffix) {
			return TextureMapping.singleSlot(PIPE, TextureMapping.getBlockTexture(block, suffix));
		}

		private static ConditionBuilder connected(Direction direction) {
			return new ConditionBuilder().term(GenericPipeBlock.CONNECTED.get(direction), true);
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

		@Override
		public String getName() {
			return "BuildCraft transport models";
		}
	}
}
