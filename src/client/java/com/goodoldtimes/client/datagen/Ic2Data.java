package com.goodoldtimes.client.datagen;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.TransformerBlock;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.energy.TransformerTier;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Data of IndustrialCraft 2: the cable recipes, and the loot tables and models of the electric blocks and the cables. */
final class Ic2Data {
	private static final TagKey<Item> COPPER_INGOTS = ConventionalItemTags.COPPER_INGOTS;
	private static final TagKey<Item> GOLD_INGOTS = ConventionalItemTags.GOLD_INGOTS;

	private Ic2Data() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		Ic2ResourcesData.addProviders(pack);
		Ic2MaterialsData.addProviders(pack);
		Ic2MachinesData.addProviders(pack);
		Ic2GeneratorsData.addProviders(pack);
		Ic2CraftingData.addProviders(pack);
	}

	/**
	 * The four cable recipes that need nothing this run does not have, shaped as in 1.2.5, each
	 * saved under its result's id. The others wait for rubber, refined iron and circuits.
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
					ingotRow(CableType.UNINSULATED_COPPER_CABLE, 6, COPPER_INGOTS, "has_copper_ingot");
					ingotRow(CableType.GOLD_CABLE, 12, GOLD_INGOTS, "has_gold_ingot");
					ingotRow(CableType.ULTRA_LOW_CURRENT_CABLE, 9, CoreTags.TIN_INGOTS, "has_tin_ingot");
					Item glassFibre = Ic2.cableItem(CableType.GLASS_FIBRE_CABLE);
					save(shaped(RecipeCategory.REDSTONE, glassFibre, 4).pattern("GGG").pattern("RDR").pattern("GGG")
							.define('G', Items.GLASS).define('R', Items.REDSTONE).define('D', Items.DIAMOND)
							.unlockedBy("has_diamond", has(Items.DIAMOND)), CableType.GLASS_FIBRE_CABLE);
				}

				/** {@code count} cables from three ingots in a row. */
				private void ingotRow(CableType type, int count, TagKey<Item> ingot, String criterion) {
					save(shaped(RecipeCategory.REDSTONE, Ic2.cableItem(type), count).pattern("III").define('I', ingot)
							.unlockedBy(criterion, has(ingot)), type);
				}

				private void save(ShapedRecipeBuilder builder, CableType type) {
					builder.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(type.id())));
				}
			};
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (StorageTier tier : StorageTier.values()) {
				dropSelf(Ic2.storageBlock(tier));
			}
			for (TransformerTier tier : TransformerTier.values()) {
				dropSelf(Ic2.transformerBlock(tier));
			}
			for (CableType type : CableType.values()) {
				dropSelf(Ic2.cableBlock(type));
			}
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 loot";
		}
	}

	/**
	 * Machines: a cube per block and per look, the front texture on the north face and the side
	 * texture on the other five, the {@code _active} pair for the lit look; the block state turns
	 * the cube so that the front sits on {@code facing}. The item shows the unlit cube.
	 * <p>
	 * Cables: a multipart block state, the centre always and one arm per connected side, over the
	 * hand-written parents {@code block/cable_centre_<thickness>} and {@code block/cable_arm_<thickness>}
	 * (the arm points north and is turned to its side), textured by {@code block/<id>}, or by
	 * {@code block/<id>_active} for an active detector or splitter. The item is flat.
	 */
	static final class Models extends FabricModelProvider {
		private static final TextureSlot CABLE = TextureSlot.create("cable");

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (StorageTier tier : StorageTier.values()) {
				facingMachine(generators, Ic2.storageBlock(tier), EuStorageBlock.ACTIVE);
			}
			for (TransformerTier tier : TransformerTier.values()) {
				facingMachine(generators, Ic2.transformerBlock(tier), TransformerBlock.ACTIVE);
			}
			for (CableType type : CableType.values()) {
				cable(generators, Ic2.cableBlock(type));
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (CableType type : CableType.values()) {
				generators.generateFlatItem(Ic2.cableItem(type), ModelTemplates.FLAT_ITEM);
			}
		}

		/** Writes the centre and arm models of one look (and of the active look) and the multipart block state. */
		private static void cable(BlockModelGenerators generators, CableBlock block) {
			int thickness = block.type().thickness();
			ModelTemplate centre = new ModelTemplate(Optional.of(GoodOldTimes.id("block/cable_centre_" + thickness)), Optional.empty(), CABLE);
			ModelTemplate arm = new ModelTemplate(Optional.of(GoodOldTimes.id("block/cable_arm_" + thickness)), Optional.empty(), CABLE);
			MultiPartGenerator parts = MultiPartGenerator.multiPart(block);
			if (block.hasActive()) {
				for (boolean active : new boolean[] {false, true}) {
					String look = active ? "_active" : "";
					TextureMapping texture = TextureMapping.singleSlot(CABLE, TextureMapping.getBlockTexture(block, look));
					Identifier centreModel = centre.createWithSuffix(block, "_centre" + look, texture, generators.modelOutput);
					Identifier armModel = arm.createWithSuffix(block, "_arm" + look, texture, generators.modelOutput);
					parts.with(new ConditionBuilder().term(CableBlock.ACTIVE, active), BlockModelGenerators.plainVariant(centreModel));
					for (Direction direction : Direction.values()) {
						parts.with(new ConditionBuilder().term(CableBlock.CONNECTED.get(direction), true).term(CableBlock.ACTIVE, active),
								armVariant(armModel, direction));
					}
				}
			} else {
				TextureMapping texture = TextureMapping.singleSlot(CABLE, TextureMapping.getBlockTexture(block));
				Identifier centreModel = centre.createWithSuffix(block, "_centre", texture, generators.modelOutput);
				Identifier armModel = arm.createWithSuffix(block, "_arm", texture, generators.modelOutput);
				parts.with(BlockModelGenerators.plainVariant(centreModel));
				for (Direction direction : Direction.values()) {
					parts.with(new ConditionBuilder().term(CableBlock.CONNECTED.get(direction), true), armVariant(armModel, direction));
				}
			}
			generators.blockStateOutput.accept(parts);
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

		/** Writes the two cubes, the block state over {@code active} and {@code facing}, and the item model. */
		private static void facingMachine(BlockModelGenerators generators, Block block, BooleanProperty active) {
			Identifier idle = ModelTemplates.CUBE.create(block, faces(block, ""), generators.modelOutput);
			Identifier lit = ModelTemplates.CUBE.createWithSuffix(block, "_active", faces(block, "_active"), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
					.with(PropertyDispatch.initial(active)
							.select(false, BlockModelGenerators.plainVariant(idle))
							.select(true, BlockModelGenerators.plainVariant(lit)))
					.with(BlockModelGenerators.ROTATION_FACING));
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
			return "IndustrialCraft 2 models";
		}
	}
}
