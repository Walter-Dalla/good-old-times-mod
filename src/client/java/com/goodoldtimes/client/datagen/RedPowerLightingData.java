package com.goodoldtimes.client.datagen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.redpower.LampBlock;
import com.goodoldtimes.redpower.RedPowerLighting;
import com.goodoldtimes.redpower.RedPowerMaterials;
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
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** Data of RedPower 2's lamps: recipes, loot and models of {@link RedPowerLighting}. Added from {@link RedPowerData}. */
final class RedPowerLightingData {
	private RedPowerLightingData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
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
					RedPowerLighting.lampItems().forEach((colour, lamp) -> {
						Item lumar = RedPowerMaterials.lumar().get(colour);
						shaped(RecipeCategory.REDSTONE, lamp)
								.pattern("GLG").pattern("GLG").pattern("GRG")
								.define('G', Items.GLASS)
								.define('L', lumar)
								.define('R', Items.REDSTONE)
								.unlockedBy("has_lumar", has(lumar))
								.save(output);
					});
				}
			};
		}

		@Override
		public String getName() {
			return "RedPower lighting recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			RedPowerLighting.lamps().values().forEach(this::dropSelf);
		}

		@Override
		public String getName() {
			return "RedPower lighting loot";
		}
	}

	static final class Models extends FabricModelProvider {
		/** How far the glow of a lit lamp stands out of the block on each side, in model units: 5% of the block. */
		private static final double GLOW_OUT = 0.8;
		private static final int BLOCK_SIZE = 16;
		/** The brightest a model element can be, whatever the light around the block. */
		private static final int FULL_BRIGHT = 15;

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			RedPowerLighting.lamps().values().forEach(lamp -> lamp(generators, lamp));
		}

		/** Unlit a plain cube, which is also the item; lit the model of {@link #lit}. */
		private static void lamp(BlockModelGenerators generators, LampBlock lamp) {
			Identifier unlit = ModelTemplates.CUBE_ALL.create(lamp, TextureMapping.cube(lamp), generators.modelOutput);
			Identifier lit = ModelLocationUtils.getModelLocation(lamp, "_lit");
			Identifier litTexture = TextureMapping.getBlockTexture(lamp, "_lit").sprite();
			Identifier glowTexture = TextureMapping.getBlockTexture(lamp, "_glow").sprite();
			generators.modelOutput.accept(lit, () -> lit(litTexture, glowTexture));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(lamp)
					.with(BlockModelGenerators.createBooleanModelDispatch(LampBlock.LIT,
							BlockModelGenerators.plainVariant(lit), BlockModelGenerators.plainVariant(unlit))));
			generators.registerSimpleItemModel(lamp, unlit);
		}

		/** The lit cube inside a slightly larger translucent box, both at full brightness on every face. */
		private static JsonObject lit(Identifier lamp, Identifier glow) {
			JsonObject model = BoxModels.model(BoxModels.BLOCK,
					BoxModels.textures("particle", lamp.toString(), "lamp", lamp.toString(), "glow", glow.toString()),
					List.of(brightBox("#lamp", 0, BLOCK_SIZE, BoxModels.FACES),
							brightBox("#glow", -GLOW_OUT, BLOCK_SIZE + GLOW_OUT, List.of())));
			model.addProperty("ambientocclusion", false);
			return model;
		}

		/**
		 * A box from {@code from} to {@code to} on the three axes, the whole texture on each face. Every
		 * face is shaded as the top one, so none is darker. {@code culled} names the faces hidden behind a full neighbour.
		 */
		private static JsonObject brightBox(String texture, double from, double to, List<String> culled) {
			Map<String, double[]> uvs = new HashMap<>();
			BoxModels.FACES.forEach(face -> uvs.put(face, new double[] {0, 0, BLOCK_SIZE, BLOCK_SIZE}));
			JsonObject box = BoxModels.element(new double[] {from, from, from}, new double[] {to, to, to},
					BoxModels.faces(texture, texture, texture), uvs, culled);
			box.addProperty("shade_direction_override", Direction.UP.getSerializedName());
			box.addProperty("light_emission", FULL_BRIGHT);
			return box;
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "RedPower lighting models";
		}
	}
}
