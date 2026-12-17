package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonObject;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.DissolvingFieldBlock;
import com.goodoldtimes.portalgun.LaunchPlateBlock;
import com.goodoldtimes.portalgun.PortalGunFixtures;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.SignalIndicatorBlock;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TexturedModel;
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

/** Data of the dissolving field, the launch plate, the signal indicator and the checkpoint. Called from {@link PortalGunData#addProviders}. */
final class PortalGunFixturesData {
	private PortalGunFixturesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Recipes::new);
		CoreData.blockTag(PortalNetwork.SUPPORT_BELOW, PortalGunFixtures.TEST_CHECKPOINT);
	}

	/** Block models of thin boxes, turned by the block's state, and the flat items. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			field(generators);
			indicator(generators);
			plate(generators);
			generators.createTrivialBlock(PortalGunFixtures.TEST_CHECKPOINT, TexturedModel.CUBE_BOTTOM_TOP);
		}

		/** Both drawn along z: the emitter a panel as thick as its outline, the veil a plane with no thickness. */
		private static void field(BlockModelGenerators generators) {
			Identifier emitter = model(generators, "dissolving_field_emitter", BoxModels.element(new double[] {7.2, 0.0, 0.0},
					new double[] {8.8, 16.0, 16.0}, BoxModels.faces("#all", "#all", "#all"), Map.of(), List.of()));
			generators.blockStateOutput.accept(MultiVariantGenerator
					.dispatch(PortalGunFixtures.DISSOLVING_FIELD_EMITTER, BlockModelGenerators.plainVariant(emitter))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			MultiVariant veil = BlockModelGenerators.plainVariant(model(generators, "dissolving_field",
					BoxModels.element(new int[] {8, 0, 0}, new int[] {8, 16, 16}, Map.of("west", "#all", "east", "#all"))));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(PortalGunFixtures.DISSOLVING_FIELD)
					.with(PropertyDispatch.initial(DissolvingFieldBlock.AXIS)
							.select(Direction.Axis.X, veil.with(BlockModelGenerators.Y_ROT_90))
							.select(Direction.Axis.Z, veil)));
		}

		/** A plate on the south side, the texture's middle on its front; one model off and one lit. */
		private static void indicator(BlockModelGenerators generators) {
			JsonObject plate = BoxModels.element(new int[] {3, 3, 15}, new int[] {13, 13, 16}, BoxModels.faces("#all", "#all", "#all"));
			Identifier off = model(generators, "signal_indicator_off", plate);
			Identifier on = model(generators, "signal_indicator_on", plate);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(PortalGunFixtures.SIGNAL_INDICATOR)
					.with(PropertyDispatch.initial(SignalIndicatorBlock.LIT)
							.select(false, BlockModelGenerators.plainVariant(off))
							.select(true, BlockModelGenerators.plainVariant(on)))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
		}

		/** The pad lies on the floor, or a block's height above it on a post while it launches; both turned to the support's side. */
		private static void plate(BlockModelGenerators generators) {
			Map<String, String> faces = BoxModels.faces("#all", "#all", "#all");
			Identifier flat = model(generators, "launch_plate",
					BoxModels.element(new double[] {0.0, 0.0, 0.0}, new double[] {16.0, 0.4, 16.0}, faces, Map.of(), List.of()));
			Identifier raised = model(generators, "launch_plate_raised",
					BoxModels.element(new double[] {0.0, 15.2, 0.0}, new double[] {16.0, 15.6, 16.0}, faces, Map.of(), List.of()),
					BoxModels.element(new double[] {6.0, 0.0, 6.0}, new double[] {10.0, 15.2, 10.0}, faces, Map.of(), List.of()));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(PortalGunFixtures.LAUNCH_PLATE)
					.with(PropertyDispatch.initial(LaunchPlateBlock.LAUNCHING)
							.select(false, BlockModelGenerators.plainVariant(flat))
							.select(true, BlockModelGenerators.plainVariant(raised)))
					.with(PropertyDispatch.modify(LaunchPlateBlock.FACE)
							.select(Direction.DOWN, BlockModelGenerators.NOP)
							.select(Direction.UP, BlockModelGenerators.X_ROT_180)
							.select(Direction.NORTH, BlockModelGenerators.X_ROT_270)
							.select(Direction.EAST, BlockModelGenerators.X_ROT_270.then(BlockModelGenerators.Y_ROT_90))
							.select(Direction.SOUTH, BlockModelGenerators.X_ROT_270.then(BlockModelGenerators.Y_ROT_180))
							.select(Direction.WEST, BlockModelGenerators.X_ROT_270.then(BlockModelGenerators.Y_ROT_270))));
		}

		/** Writes the model {@code block/<name>} of {@code boxes}, whose texture {@code #all} is the one of the same name. */
		private static Identifier model(BlockModelGenerators generators, String name, JsonObject... boxes) {
			Identifier id = GoodOldTimes.id("block/" + name);
			generators.modelOutput.accept(id,
					() -> BoxModels.model(BoxModels.BLOCK, BoxModels.textures("particle", id.toString(), "all", id.toString()), List.of(boxes)));
			return id;
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(PortalGunFixtures.DISSOLVING_FIELD_EMITTER_ITEM, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(PortalGunFixtures.SIGNAL_INDICATOR_ITEM, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(PortalGunFixtures.LAUNCH_PLATE_ITEM, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Portal Gun fixtures models";
		}
	}

	/** The emitter drops itself; the veil drops nothing; the indicator, the plate and the checkpoint drop their item by themselves. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(PortalGunFixtures.DISSOLVING_FIELD_EMITTER);
			add(PortalGunFixtures.SIGNAL_INDICATOR, noDrop());
			add(PortalGunFixtures.DISSOLVING_FIELD, noDrop());
			add(PortalGunFixtures.LAUNCH_PLATE, noDrop());
			add(PortalGunFixtures.TEST_CHECKPOINT, noDrop());
		}

		@Override
		public String getName() {
			return "Portal Gun fixtures loot";
		}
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
					shapeless(RecipeCategory.REDSTONE, PortalGunFixtures.DISSOLVING_FIELD_EMITTER_ITEM, 2)
							.requires(Items.IRON_INGOT).requires(Items.ENDER_PEARL).requires(Items.GLASS)
							.unlockedBy("has_ender_pearl", has(Items.ENDER_PEARL))
							.save(output, key("dissolving_field_emitter"));
					shaped(RecipeCategory.REDSTONE, PortalGunFixtures.SIGNAL_INDICATOR_ITEM).pattern("IRG")
							.define('I', Items.IRON_INGOT).define('R', Items.REDSTONE).define('G', Items.GLASS)
							.unlockedBy("has_redstone", has(Items.REDSTONE))
							.save(output, key("signal_indicator"));
					shaped(RecipeCategory.REDSTONE, PortalGunFixtures.LAUNCH_PLATE_ITEM).pattern("OGO").pattern(" RI").pattern(" II")
							.define('O', Items.OBSIDIAN).define('G', Items.GLASS).define('R', Items.REDSTONE).define('I', Items.IRON_INGOT)
							.unlockedBy("has_obsidian", has(Items.OBSIDIAN))
							.save(output, key("launch_plate"));
					shapeless(RecipeCategory.REDSTONE, PortalGunFixtures.TEST_CHECKPOINT_ITEM)
							.requires(Items.GLASS).requires(Items.PORKCHOP).requires(Items.DANDELION).requires(Items.REDSTONE)
							.unlockedBy("has_redstone", has(Items.REDSTONE))
							.save(output, key("test_checkpoint"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String path) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(path));
		}

		@Override
		public String getName() {
			return "Portal Gun fixtures recipes";
		}
	}
}
