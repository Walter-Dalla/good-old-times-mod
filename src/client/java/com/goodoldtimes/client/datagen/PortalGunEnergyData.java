package com.goodoldtimes.client.datagen;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.FaceDeviceBlock;
import com.goodoldtimes.portalgun.PortalGunEnergy;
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

/** Data of the pellet and heat beam devices. Called from {@link PortalGunData#addProviders}. */
final class PortalGunEnergyData {
	private PortalGunEnergyData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
	}

	/** Empty tables: the block entity of a device drops its item whatever removes it. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(PortalGunEnergy.PELLET_LAUNCHER, noDrop());
			add(PortalGunEnergy.PELLET_CATCHER, noDrop());
			add(PortalGunEnergy.HEAT_BEAM_EMITTER, noDrop());
			add(PortalGunEnergy.HEAT_BEAM_RECEIVER, noDrop());
			add(PortalGunEnergy.HEAT_BEAM_SENSOR, noDrop());
		}

		@Override
		public String getName() {
			return "Portal Gun energy loot";
		}
	}

	/** The five crafting-table recipes of the original. */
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
					shaped(RecipeCategory.REDSTONE, PortalGunEnergy.PELLET_LAUNCHER_ITEM).pattern("I I").pattern("I I").pattern("GRG")
							.define('I', Items.IRON_INGOT).define('G', Items.GOLD_INGOT).define('R', Items.REDSTONE)
							.unlockedBy("has_gold_ingot", has(Items.GOLD_INGOT)).save(output, key("pellet_launcher"));
					shaped(RecipeCategory.REDSTONE, PortalGunEnergy.PELLET_CATCHER_ITEM).pattern("O O").pattern("I I").pattern("GRG")
							.define('O', Items.OBSIDIAN).define('I', Items.IRON_INGOT).define('G', Items.GOLD_INGOT).define('R', Items.REDSTONE)
							.unlockedBy("has_gold_ingot", has(Items.GOLD_INGOT)).save(output, key("pellet_catcher"));
					shaped(RecipeCategory.REDSTONE, PortalGunEnergy.HEAT_BEAM_EMITTER_ITEM).pattern("OOP").pattern("OTD").pattern("OOP")
							.define('O', Items.OBSIDIAN).define('P', Items.GLASS_PANE).define('T', Items.REDSTONE_TORCH).define('D', Items.DIAMOND)
							.unlockedBy("has_diamond", has(Items.DIAMOND)).save(output, key("heat_beam_emitter"));
					shaped(RecipeCategory.REDSTONE, PortalGunEnergy.HEAT_BEAM_RECEIVER_ITEM).pattern("PIP").pattern("IOI").pattern("PIP")
							.define('P', Items.GLASS_PANE).define('I', Items.IRON_INGOT).define('O', Items.OBSIDIAN)
							.unlockedBy("has_obsidian", has(Items.OBSIDIAN)).save(output, key("heat_beam_receiver"));
					shaped(RecipeCategory.REDSTONE, PortalGunEnergy.HEAT_BEAM_SENSOR_ITEM).pattern(" I ").pattern(" G ").pattern("ORO")
							.define('I', Items.IRON_INGOT).define('G', Items.GLASS).define('O', Items.OBSIDIAN).define('R', Items.REDSTONE)
							.unlockedBy("has_obsidian", has(Items.OBSIDIAN)).save(output, key("heat_beam_sensor"));
				}

				private ResourceKey<Recipe<?>> key(String id) {
					return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
				}
			};
		}

		@Override
		public String getName() {
			return "Portal Gun energy recipes";
		}
	}

	/**
	 * Each device as one box the size of its shape, with {@code _front} on the face that looks away
	 * from the support and {@code _side} on the rest. The models look north and are turned to
	 * {@code facing}; a kind with {@code active} has a second one with {@code _front_on}. The beam
	 * devices' items are flat.
	 */
	static final class Models extends FabricModelProvider {
		private static final double[] BACK = {16, 16, 16};
		private static final double CATCHER_FRONT = 16 - 4;
		private static final double PLATE_FRONT = 16 - 1.6;
		private static final double SENSOR_FRONT = 16 - 10.4;
		private static final double SENSOR_LOW = 8 - 3.2;
		private static final double SENSOR_HIGH = 8 + 3.2;

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Block launcher = PortalGunEnergy.PELLET_LAUNCHER;
			Identifier cube = GoodOldTimes.id("block/pellet_launcher");
			String side = sprite(launcher, "_side");
			generators.modelOutput.accept(cube,
					() -> BoxModels.cube(side, side, sprite(launcher, "_front"), sprite(launcher, "_back"), side, side));
			turned(generators, launcher, cube);
			generators.registerSimpleItemModel(launcher, cube);

			Block catcher = PortalGunEnergy.PELLET_CATCHER;
			withActive(generators, catcher, new double[] {0, 0, CATCHER_FRONT}, BACK);
			generators.registerSimpleItemModel(catcher, GoodOldTimes.id("block/pellet_catcher"));

			double[] plate = {0, 0, PLATE_FRONT};
			Block emitter = PortalGunEnergy.HEAT_BEAM_EMITTER;
			turned(generators, emitter, box(generators, emitter, "", plate, BACK));
			withActive(generators, PortalGunEnergy.HEAT_BEAM_RECEIVER, plate, BACK);
			withActive(generators, PortalGunEnergy.HEAT_BEAM_SENSOR, new double[] {SENSOR_LOW, SENSOR_LOW, SENSOR_FRONT},
					new double[] {SENSOR_HIGH, SENSOR_HIGH, 16});
		}

		private static void turned(BlockModelGenerators generators, Block block, Identifier model) {
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
					.with(BlockModelGenerators.ROTATION_FACING));
		}

		/** The box with the front off and on, by {@code active}. */
		private static void withActive(BlockModelGenerators generators, Block block, double[] from, double[] to) {
			Identifier off = box(generators, block, "", from, to);
			Identifier on = box(generators, block, "_on", from, to);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
					.with(PropertyDispatch.initial(FaceDeviceBlock.ACTIVE)
							.select(false, BlockModelGenerators.plainVariant(off))
							.select(true, BlockModelGenerators.plainVariant(on)))
					.with(BlockModelGenerators.ROTATION_FACING));
		}

		/** One box; a face that lies on the edge of the block is hidden behind a full neighbour there. */
		private static Identifier box(BlockModelGenerators generators, Block block, String look, double[] from, double[] to) {
			Identifier model = TextureMapping.getBlockTexture(block, look).sprite();
			String side = sprite(block, "_side");
			Map<String, String> faces = BoxModels.faces("#side", "#side", "#side");
			faces.put("north", "#front");
			Set<String> culled = new HashSet<>(Set.of("south"));
			if (from[0] == 0) {
				culled.addAll(List.of("down", "up", "west", "east"));
			}
			JsonObject json = BoxModels.model(BoxModels.BLOCK,
					BoxModels.textures("particle", side, "side", side, "front", sprite(block, "_front" + look)),
					List.of(BoxModels.element(from, to, faces, Map.of(), culled)));
			generators.modelOutput.accept(model, () -> json);
			return model;
		}

		private static String sprite(Block block, String suffix) {
			return TextureMapping.getBlockTexture(block, suffix).sprite().toString();
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(PortalGunEnergy.HEAT_BEAM_EMITTER_ITEM, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(PortalGunEnergy.HEAT_BEAM_RECEIVER_ITEM, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(PortalGunEnergy.HEAT_BEAM_SENSOR_ITEM, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Portal Gun energy models";
		}
	}
}
