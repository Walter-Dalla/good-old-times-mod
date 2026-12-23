package com.goodoldtimes.client.datagen;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.CableBlock;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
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
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Data of IndustrialCraft 2: the cable and transformer recipes, and the loot tables and models of the electric blocks and the cables. */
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
		Ic2ItemsData.addProviders(pack);
		Ic2ToolsData.addProviders(pack);
		Ic2ArmorData.addProviders(pack);
		Ic2LaserData.addProviders(pack);
		Ic2ExplosivesData.addProviders(pack);
		Ic2MiningData.addProviders(pack);
		Ic2DevicesData.addProviders(pack);
		Ic2TerraformerData.addProviders(pack);
		Ic2PersonalData.addProviders(pack);
		Ic2ConstructionData.addProviders(pack);
		Ic2FoamData.addProviders(pack);
		Ic2ReactorData.addProviders(pack);
		Ic2CropsData.addProviders(pack);
		Ic2BrewingData.addProviders(pack);
		Ic2AdvancementsData.addProviders(pack);
	}

	/**
	 * The cable and transformer recipes of 1.95b, shaped as there, each saved under its result's
	 * id, a second one for the same result under {@code <result>_alt} or {@code <result>_from_<what>}.
	 * The BatBox, MFE, MFSU and HV transformer wait for the RE battery and the crystals.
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
					ingotRow(CableType.HV_CABLE, 12, Ic2MaterialsData.REFINED_IRON_INGOTS, "has_refined_iron_ingot");
					Item glassFibre = Ic2.cableItem(CableType.GLASS_FIBRE_CABLE);
					save(shaped(RecipeCategory.REDSTONE, glassFibre, 4).pattern("GGG").pattern("RDR").pattern("GGG")
							.define('G', Items.GLASS).define('R', Items.REDSTONE).define('D', Items.DIAMOND)
							.unlockedBy("has_diamond", has(Items.DIAMOND)), CableType.GLASS_FIBRE_CABLE.id());
					save(shaped(RecipeCategory.REDSTONE, glassFibre, 6).pattern("GGG").pattern("SDS").pattern("GGG")
							.define('G', ConventionalItemTags.GLASS_BLOCKS_COLORLESS).define('S', CoreTags.SILVER_INGOTS)
							.define('D', ConventionalItemTags.DIAMOND_GEMS)
							.unlockedBy("has_silver_ingot", has(CoreTags.SILVER_INGOTS)), CableType.GLASS_FIBRE_CABLE.id() + "_from_silver_ingot");

					insulatedRows(CableType.COPPER_CABLE, 6, "RRR", "CCC", "RRR", "");
					insulatedRows(CableType.COPPER_CABLE, 6, "RCR", "RCR", "RCR", "_alt");
					insulatedCross(CableType.INSULATED_GOLD_CABLE, GOLD_INGOTS);
					insulatedCross(CableType.INSULATED_HV_CABLE, Ic2MaterialsData.REFINED_IRON_INGOTS);

					Item quadHv = Ic2.cableItem(CableType.QUAD_INSULATED_HV_CABLE);
					save(shaped(RecipeCategory.REDSTONE, Ic2.cableItem(CableType.EU_DETECTOR_CABLE)).pattern(" C ").pattern("RIR").pattern(" R ")
							.define('C', Ic2Materials.ELECTRONIC_CIRCUIT).define('R', ConventionalItemTags.REDSTONE_DUSTS).define('I', quadHv)
							.unlockedBy("has_quad_insulated_hv_cable", has(quadHv)), CableType.EU_DETECTOR_CABLE.id());
					save(shaped(RecipeCategory.REDSTONE, Ic2.cableItem(CableType.EU_SPLITTER_CABLE)).pattern(" R ").pattern("ILI").pattern(" R ")
							.define('R', ConventionalItemTags.REDSTONE_DUSTS).define('I', quadHv).define('L', Items.LEVER)
							.unlockedBy("has_quad_insulated_hv_cable", has(quadHv)), CableType.EU_SPLITTER_CABLE.id());

					// Rubber added to a cable, one step or several at once, as 1.95b lists them.
					insulate(CableType.COPPER_CABLE, "_from_uninsulated_copper_cable", CableType.UNINSULATED_COPPER_CABLE, 1);
					insulate(CableType.INSULATED_GOLD_CABLE, "_from_gold_cable", CableType.GOLD_CABLE, 1);
					insulate(CableType.DOUBLE_INSULATED_GOLD_CABLE, "", CableType.INSULATED_GOLD_CABLE, 1);
					insulate(CableType.DOUBLE_INSULATED_GOLD_CABLE, "_from_gold_cable", CableType.GOLD_CABLE, 2);
					insulate(CableType.INSULATED_HV_CABLE, "_from_hv_cable", CableType.HV_CABLE, 1);
					insulate(CableType.DOUBLE_INSULATED_HV_CABLE, "", CableType.INSULATED_HV_CABLE, 1);
					insulate(CableType.DOUBLE_INSULATED_HV_CABLE, "_from_hv_cable", CableType.HV_CABLE, 2);
					insulate(CableType.QUAD_INSULATED_HV_CABLE, "", CableType.DOUBLE_INSULATED_HV_CABLE, 1);
					insulate(CableType.QUAD_INSULATED_HV_CABLE, "_from_insulated_hv_cable", CableType.INSULATED_HV_CABLE, 2);
					insulate(CableType.QUAD_INSULATED_HV_CABLE, "_from_hv_cable", CableType.HV_CABLE, 3);

					Item copperCable = Ic2.cableItem(CableType.COPPER_CABLE);
					save(shaped(RecipeCategory.REDSTONE, Ic2.transformerItem(TransformerTier.LV)).pattern("PCP").pattern("ccc").pattern("PCP")
							.define('P', ItemTags.PLANKS).define('C', copperCable).define('c', COPPER_INGOTS)
							.unlockedBy("has_copper_cable", has(copperCable)), TransformerTier.LV.id());
					save(shaped(RecipeCategory.REDSTONE, Ic2.transformerItem(TransformerTier.MV)).pattern(" C ").pattern(" M ").pattern(" C ")
							.define('C', copperCable).define('M', Ic2Materials.MACHINE_BLOCK_ITEM)
							.unlockedBy("has_machine_block", has(Ic2Materials.MACHINE_BLOCK_ITEM)), TransformerTier.MV.id());
				}

				/** {@code count} cables from three ingots in a row. */
				private void ingotRow(CableType type, int count, TagKey<Item> ingot, String criterion) {
					save(shaped(RecipeCategory.REDSTONE, Ic2.cableItem(type), count).pattern("III").define('I', ingot)
							.unlockedBy(criterion, has(ingot)), type.id());
				}

				/** Copper ingots ({@code C}) between rubber ({@code R}) in the three rows given. */
				private void insulatedRows(CableType type, int count, String top, String middle, String bottom, String suffix) {
					save(shaped(RecipeCategory.REDSTONE, Ic2.cableItem(type), count).pattern(top).pattern(middle).pattern(bottom)
							.define('R', Ic2Resources.RUBBER).define('C', COPPER_INGOTS)
							.unlockedBy("has_rubber", has(Ic2Resources.RUBBER)), type.id() + suffix);
				}

				/** Four cables from an ingot with rubber on its four sides. */
				private void insulatedCross(CableType type, TagKey<Item> ingot) {
					save(shaped(RecipeCategory.REDSTONE, Ic2.cableItem(type), 4).pattern(" R ").pattern("RIR").pattern(" R ")
							.define('R', Ic2Resources.RUBBER).define('I', ingot)
							.unlockedBy("has_rubber", has(Ic2Resources.RUBBER)), type.id());
				}

				/** One {@code result} from one {@code cable} and {@code rubbers} rubber, no shape. */
				private void insulate(CableType result, String suffix, CableType cable, int rubbers) {
					ShapelessRecipeBuilder builder = shapeless(RecipeCategory.REDSTONE, Ic2.cableItem(result))
							.requires(Ic2.cableItem(cable)).requires(Ic2Resources.RUBBER, rubbers)
							.unlockedBy("has_rubber", has(Ic2Resources.RUBBER));
					builder.save(output, key(result.id() + suffix));
				}

				private void save(ShapedRecipeBuilder builder, String name) {
					builder.save(output, key(name));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String name) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(name));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 recipes";
		}
	}

	/**
	 * Mined, the BatBox and the LV transformer drop themselves; the MFE, the MFSU and the MV and HV
	 * transformers drop a machine block, as in 1.95b ({@code S/ic2/common/BlockElectric.java}). A
	 * cable drops itself.
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			for (StorageTier tier : StorageTier.values()) {
				drop(Ic2.storageBlock(tier), tier == StorageTier.BATBOX);
			}
			for (TransformerTier tier : TransformerTier.values()) {
				drop(Ic2.transformerBlock(tier), tier == TransformerTier.LV);
			}
			for (CableType type : CableType.values()) {
				dropSelf(Ic2.cableBlock(type));
			}
		}

		private void drop(Block block, boolean itself) {
			if (itself) {
				dropSelf(block);
			} else {
				dropOther(block, Ic2Materials.MACHINE_BLOCK_ITEM);
			}
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 loot";
		}
	}

	/**
	 * Machines: a cube per block and per look, the front texture on the north face and the side
	 * texture on the other five (the MFE has its own top and bottom), the {@code _active} pair for the
	 * lit look; the block state turns the cube so that the front sits on {@code facing}. The item shows
	 * the unlit cube.
	 * <p>
	 * Cables: a multipart block state, the centre always and one arm per connected side, over the
	 * hand-written parents {@code block/cable_centre_<thickness>} and {@code block/cable_arm_<thickness>}
	 * (the arm points north and is turned to its side), textured by {@code block/<id>}, or by
	 * {@code block/<id>_active} for an active detector or splitter, or by {@code block/<id>_<colour>}
	 * for a painted cable; under foam, the foam cube or the foam wall of the foam colour. The item is flat.
	 */
	static final class Models extends FabricModelProvider {
		private static final TextureSlot CABLE = TextureSlot.create("cable");

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			for (StorageTier tier : StorageTier.values()) {
				if (tier == StorageTier.MFE) {
					mfe(generators, Ic2.storageBlock(tier));
				} else {
					facingMachine(generators, Ic2.storageBlock(tier), EuStorageBlock.ACTIVE);
				}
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
					look(generators, parts, block, centre, arm, active ? "_active" : "", () -> new ConditionBuilder().term(CableBlock.ACTIVE, active));
				}
			} else if (block.paintable()) {
				// A black painter takes the paint off, so a black cable only comes from a command: it looks uncoloured.
				look(generators, parts, block, centre, arm, "",
						() -> new ConditionBuilder().term(CableBlock.COLOR, CableBlock.Color.NONE, CableBlock.Color.BLACK));
				for (CableBlock.Color colour : PAINTED) {
					look(generators, parts, block, centre, arm, "_" + colour.getSerializedName(), () -> new ConditionBuilder().term(CableBlock.COLOR, colour));
				}
			} else {
				look(generators, parts, block, centre, arm, "", ConditionBuilder::new);
			}
			// Under foam the cable is a cube: the foam's while soft, the wall of the foam's colour once hard.
			parts.with(new ConditionBuilder().term(CableBlock.FOAM, CableBlock.Foam.SOFT),
					BlockModelGenerators.plainVariant(GoodOldTimes.id("block/construction_foam")));
			for (CableBlock.Color colour : CableBlock.Color.values()) {
				if (colour == CableBlock.Color.NONE) {
					continue;
				}
				ConditionBuilder hard = new ConditionBuilder().term(CableBlock.FOAM, CableBlock.Foam.HARD);
				// Foam is never uncoloured; a state that says so looks like the wall foam hardens into.
				hard = colour == CableBlock.FOAM_BORN ? hard.term(CableBlock.COLOR, colour, CableBlock.Color.NONE) : hard.term(CableBlock.COLOR, colour);
				parts.with(hard, BlockModelGenerators.plainVariant(GoodOldTimes.id("block/construction_foam_wall_" + colour.getSerializedName())));
			}
			generators.blockStateOutput.accept(parts);
		}

		/** The colours a painter gives a cable: all but none and black. */
		static final List<CableBlock.Color> PAINTED = Arrays.stream(CableBlock.Color.values())
				.filter(colour -> colour != CableBlock.Color.NONE && colour != CableBlock.Color.BLACK).toList();

		/**
		 * Writes the centre and arm models of one look, textured by {@code block/<id><suffix>}, and
		 * adds them to the block state under the condition {@code when} gives, for a cable without foam.
		 */
		private static void look(BlockModelGenerators generators, MultiPartGenerator parts, CableBlock block, ModelTemplate centre, ModelTemplate arm,
				String suffix, Supplier<ConditionBuilder> when) {
			TextureMapping texture = TextureMapping.singleSlot(CABLE, TextureMapping.getBlockTexture(block, suffix));
			Identifier centreModel = centre.createWithSuffix(block, "_centre" + suffix, texture, generators.modelOutput);
			Identifier armModel = arm.createWithSuffix(block, "_arm" + suffix, texture, generators.modelOutput);
			parts.with(when.get().term(CableBlock.FOAM, CableBlock.Foam.NONE), BlockModelGenerators.plainVariant(centreModel));
			for (Direction direction : Direction.values()) {
				parts.with(when.get().term(CableBlock.FOAM, CableBlock.Foam.NONE).term(CableBlock.CONNECTED.get(direction), true),
						armVariant(armModel, direction));
			}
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

		/**
		 * The MFE, the one electric block with a top and a bottom of their own, the same in both looks.
		 * The block state puts them where 1.2.5 did: turned up or down, its front is on that face, its
		 * top looks north and its bottom south; no picture turns with the block.
		 */
		private static void mfe(BlockModelGenerators generators, Block block) {
			Identifier idle = ModelTemplates.CUBE.create(block, mfeFaces(block, ""), generators.modelOutput);
			Identifier lit = ModelTemplates.CUBE.createWithSuffix(block, "_active", mfeFaces(block, "_active"), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
					.with(PropertyDispatch.initial(EuStorageBlock.ACTIVE)
							.select(false, BlockModelGenerators.plainVariant(idle))
							.select(true, BlockModelGenerators.plainVariant(lit)))
					.with(PropertyDispatch.modify(EuStorageBlock.FACING)
							.select(Direction.DOWN, BlockModelGenerators.X_ROT_90)
							.select(Direction.UP, BlockModelGenerators.X_ROT_270.then(BlockModelGenerators.Y_ROT_180))
							.select(Direction.NORTH, BlockModelGenerators.NOP)
							.select(Direction.SOUTH, BlockModelGenerators.Y_ROT_180)
							.select(Direction.WEST, BlockModelGenerators.Y_ROT_270)
							.select(Direction.EAST, BlockModelGenerators.Y_ROT_90))
					.with(BlockModelGenerators.UV_LOCK));
			generators.registerSimpleItemModel(block, idle);
		}

		private static TextureMapping mfeFaces(Block block, String look) {
			return faces(block, look)
					.put(TextureSlot.UP, TextureMapping.getBlockTexture(block, "_top"))
					.put(TextureSlot.DOWN, TextureMapping.getBlockTexture(block, "_bottom"));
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
