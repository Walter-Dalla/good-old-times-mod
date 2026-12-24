package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.forestry.ForestryCrates;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.crafting.Recipe;

/** Data of Forestry crates: tags, recipes, loot and models of the plain blocks and items of {@link ForestryCrates}. */
final class ForestryCratesData {
	private ForestryCratesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(MachineRecipes::new);
		pack.addProvider(Models::new);
	}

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
					TableRecipes.accept(output, registries, "forestry_carpenter", "crate",
							"{\"time\": 20, \"fluid\": \"minecraft:water\", \"amount\": 1000, \"pattern\": [\" # \", \"# #\", \" # \"], \"key\": {\"#\": \"#minecraft:logs\"}, \"result\": {\"id\": \"good-old-times:crate\", \"count\": 24}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_oak_log",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:oak_log\"}, \"result\": {\"id\": \"good-old-times:crated_oak_log\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_oak_log",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_oak_log\"}, \"result\": {\"id\": \"minecraft:oak_log\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_cobblestone",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:cobblestone\"}, \"result\": {\"id\": \"good-old-times:crated_cobblestone\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_cobblestone",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_cobblestone\"}, \"result\": {\"id\": \"minecraft:cobblestone\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_dirt",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:dirt\"}, \"result\": {\"id\": \"good-old-times:crated_dirt\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_dirt",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_dirt\"}, \"result\": {\"id\": \"minecraft:dirt\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_stone",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:stone\"}, \"result\": {\"id\": \"good-old-times:crated_stone\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_stone",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_stone\"}, \"result\": {\"id\": \"minecraft:stone\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_bricks",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:bricks\"}, \"result\": {\"id\": \"good-old-times:crated_bricks\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_bricks",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_bricks\"}, \"result\": {\"id\": \"minecraft:bricks\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_cactus",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:cactus\"}, \"result\": {\"id\": \"good-old-times:crated_cactus\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_cactus",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_cactus\"}, \"result\": {\"id\": \"minecraft:cactus\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_sand",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:sand\"}, \"result\": {\"id\": \"good-old-times:crated_sand\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_sand",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_sand\"}, \"result\": {\"id\": \"minecraft:sand\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_obsidian",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:obsidian\"}, \"result\": {\"id\": \"good-old-times:crated_obsidian\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_obsidian",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_obsidian\"}, \"result\": {\"id\": \"minecraft:obsidian\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_netherrack",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:netherrack\"}, \"result\": {\"id\": \"good-old-times:crated_netherrack\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_netherrack",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_netherrack\"}, \"result\": {\"id\": \"minecraft:netherrack\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_soul_sand",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:soul_sand\"}, \"result\": {\"id\": \"good-old-times:crated_soul_sand\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_soul_sand",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_soul_sand\"}, \"result\": {\"id\": \"minecraft:soul_sand\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_sandstone",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:sandstone\"}, \"result\": {\"id\": \"good-old-times:crated_sandstone\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_sandstone",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_sandstone\"}, \"result\": {\"id\": \"minecraft:sandstone\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_bog_earth",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:bog_earth\"}, \"result\": {\"id\": \"good-old-times:crated_bog_earth\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_bog_earth",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_bog_earth\"}, \"result\": {\"id\": \"good-old-times:bog_earth\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_humus",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:humus\"}, \"result\": {\"id\": \"good-old-times:crated_humus\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_humus",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_humus\"}, \"result\": {\"id\": \"good-old-times:humus\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_nether_bricks",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:nether_bricks\"}, \"result\": {\"id\": \"good-old-times:crated_nether_bricks\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_nether_bricks",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_nether_bricks\"}, \"result\": {\"id\": \"minecraft:nether_bricks\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_peat",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:peat\"}, \"result\": {\"id\": \"good-old-times:crated_peat\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_peat",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_peat\"}, \"result\": {\"id\": \"good-old-times:peat\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_apatite",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:apatite\"}, \"result\": {\"id\": \"good-old-times:crated_apatite\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_apatite",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_apatite\"}, \"result\": {\"id\": \"good-old-times:apatite\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_forestry_fertilizer",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:forestry_fertilizer\"}, \"result\": {\"id\": \"good-old-times:crated_forestry_fertilizer\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_forestry_fertilizer",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_forestry_fertilizer\"}, \"result\": {\"id\": \"good-old-times:forestry_fertilizer\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_tin_ingot",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"#c:ingots/tin\"}, \"result\": {\"id\": \"good-old-times:crated_tin_ingot\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_tin_ingot",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_tin_ingot\"}, \"result\": {\"id\": \"good-old-times:tin_ingot\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_copper_ingot",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"#c:ingots/copper\"}, \"result\": {\"id\": \"good-old-times:crated_copper_ingot\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_copper_ingot",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_copper_ingot\"}, \"result\": {\"id\": \"minecraft:copper_ingot\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_bronze_ingot",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"#c:ingots/bronze\"}, \"result\": {\"id\": \"good-old-times:crated_bronze_ingot\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_bronze_ingot",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_bronze_ingot\"}, \"result\": {\"id\": \"good-old-times:bronze_ingot\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_wheat",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:wheat\"}, \"result\": {\"id\": \"good-old-times:crated_wheat\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_wheat",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_wheat\"}, \"result\": {\"id\": \"minecraft:wheat\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_mycelium",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:mycelium\"}, \"result\": {\"id\": \"good-old-times:crated_mycelium\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_mycelium",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_mycelium\"}, \"result\": {\"id\": \"minecraft:mycelium\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_mulch",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:mulch\"}, \"result\": {\"id\": \"good-old-times:crated_mulch\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_mulch",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_mulch\"}, \"result\": {\"id\": \"good-old-times:mulch\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_silver_ingot",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"#c:ingots/silver\"}, \"result\": {\"id\": \"good-old-times:crated_silver_ingot\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_silver_ingot",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_silver_ingot\"}, \"result\": {\"id\": \"good-old-times:silver_ingot\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_brass_ingot",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"#c:ingots/brass\"}, \"result\": {\"id\": \"good-old-times:crated_brass_ingot\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_brass_ingot",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_brass_ingot\"}, \"result\": {\"id\": \"good-old-times:brass_ingot\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_nikolite",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:nikolite\"}, \"result\": {\"id\": \"good-old-times:crated_nikolite\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_nikolite",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_nikolite\"}, \"result\": {\"id\": \"good-old-times:nikolite\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_cookie",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:cookie\"}, \"result\": {\"id\": \"good-old-times:crated_cookie\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_cookie",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_cookie\"}, \"result\": {\"id\": \"minecraft:cookie\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_beeswax",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:beeswax\"}, \"result\": {\"id\": \"good-old-times:crated_beeswax\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_beeswax",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_beeswax\"}, \"result\": {\"id\": \"good-old-times:beeswax\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_pollen",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:pollen\"}, \"result\": {\"id\": \"good-old-times:crated_pollen\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_pollen",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_pollen\"}, \"result\": {\"id\": \"good-old-times:pollen\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_propolis",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:propolis\"}, \"result\": {\"id\": \"good-old-times:crated_propolis\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_propolis",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_propolis\"}, \"result\": {\"id\": \"good-old-times:propolis\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_honeydew",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:honeydew\"}, \"result\": {\"id\": \"good-old-times:crated_honeydew\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_honeydew",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_honeydew\"}, \"result\": {\"id\": \"good-old-times:honeydew\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_royal_jelly",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:royal_jelly\"}, \"result\": {\"id\": \"good-old-times:crated_royal_jelly\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_royal_jelly",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_royal_jelly\"}, \"result\": {\"id\": \"good-old-times:royal_jelly\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_redstone",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:redstone\"}, \"result\": {\"id\": \"good-old-times:crated_redstone\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_redstone",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_redstone\"}, \"result\": {\"id\": \"minecraft:redstone\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_lapis_lazuli",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:lapis_lazuli\"}, \"result\": {\"id\": \"good-old-times:crated_lapis_lazuli\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_lapis_lazuli",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_lapis_lazuli\"}, \"result\": {\"id\": \"minecraft:lapis_lazuli\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_sugar_cane",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:sugar_cane\"}, \"result\": {\"id\": \"good-old-times:crated_sugar_cane\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_sugar_cane",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_sugar_cane\"}, \"result\": {\"id\": \"minecraft:sugar_cane\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_clay_ball",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:clay_ball\"}, \"result\": {\"id\": \"good-old-times:crated_clay_ball\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_clay_ball",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_clay_ball\"}, \"result\": {\"id\": \"minecraft:clay_ball\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_glowstone_dust",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:glowstone_dust\"}, \"result\": {\"id\": \"good-old-times:crated_glowstone_dust\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_glowstone_dust",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_glowstone_dust\"}, \"result\": {\"id\": \"minecraft:glowstone_dust\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_apple",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:apple\"}, \"result\": {\"id\": \"good-old-times:crated_apple\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_apple",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_apple\"}, \"result\": {\"id\": \"minecraft:apple\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_nether_wart",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:nether_wart\"}, \"result\": {\"id\": \"good-old-times:crated_nether_wart\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_nether_wart",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_nether_wart\"}, \"result\": {\"id\": \"minecraft:nether_wart\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_sticky_resin",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:sticky_resin\"}, \"result\": {\"id\": \"good-old-times:crated_sticky_resin\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_sticky_resin",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_sticky_resin\"}, \"result\": {\"id\": \"good-old-times:sticky_resin\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_rubber",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:rubber\"}, \"result\": {\"id\": \"good-old-times:crated_rubber\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_rubber",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_rubber\"}, \"result\": {\"id\": \"good-old-times:rubber\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_scrap",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:scrap\"}, \"result\": {\"id\": \"good-old-times:crated_scrap\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_scrap",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_scrap\"}, \"result\": {\"id\": \"good-old-times:scrap\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_uu_matter",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:uu_matter\"}, \"result\": {\"id\": \"good-old-times:crated_uu_matter\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_uu_matter",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_uu_matter\"}, \"result\": {\"id\": \"good-old-times:uu_matter\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_honey_comb",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:honey_comb\"}, \"result\": {\"id\": \"good-old-times:crated_honey_comb\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_honey_comb",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_honey_comb\"}, \"result\": {\"id\": \"good-old-times:honey_comb\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_cocoa_comb",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:cocoa_comb\"}, \"result\": {\"id\": \"good-old-times:crated_cocoa_comb\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_cocoa_comb",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_cocoa_comb\"}, \"result\": {\"id\": \"good-old-times:cocoa_comb\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_simmering_comb",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:simmering_comb\"}, \"result\": {\"id\": \"good-old-times:crated_simmering_comb\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_simmering_comb",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_simmering_comb\"}, \"result\": {\"id\": \"good-old-times:simmering_comb\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_stringy_comb",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:stringy_comb\"}, \"result\": {\"id\": \"good-old-times:crated_stringy_comb\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_stringy_comb",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_stringy_comb\"}, \"result\": {\"id\": \"good-old-times:stringy_comb\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_frozen_comb",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:frozen_comb\"}, \"result\": {\"id\": \"good-old-times:crated_frozen_comb\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_frozen_comb",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_frozen_comb\"}, \"result\": {\"id\": \"good-old-times:frozen_comb\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_dripping_comb",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:dripping_comb\"}, \"result\": {\"id\": \"good-old-times:crated_dripping_comb\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_dripping_comb",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_dripping_comb\"}, \"result\": {\"id\": \"good-old-times:dripping_comb\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_refractory_wax",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:refractory_wax\"}, \"result\": {\"id\": \"good-old-times:crated_refractory_wax\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_refractory_wax",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_refractory_wax\"}, \"result\": {\"id\": \"good-old-times:refractory_wax\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_phosphor",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:phosphor\"}, \"result\": {\"id\": \"good-old-times:crated_phosphor\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_phosphor",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_phosphor\"}, \"result\": {\"id\": \"good-old-times:phosphor\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_ash",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"good-old-times:ash\"}, \"result\": {\"id\": \"good-old-times:crated_ash\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_ash",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_ash\"}, \"result\": {\"id\": \"good-old-times:ash\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_charcoal",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:charcoal\"}, \"result\": {\"id\": \"good-old-times:crated_charcoal\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_charcoal",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_charcoal\"}, \"result\": {\"id\": \"minecraft:charcoal\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_gravel",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:gravel\"}, \"result\": {\"id\": \"good-old-times:crated_gravel\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_gravel",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_gravel\"}, \"result\": {\"id\": \"minecraft:gravel\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_coal",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:coal\"}, \"result\": {\"id\": \"good-old-times:crated_coal\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_coal",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_coal\"}, \"result\": {\"id\": \"minecraft:coal\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_wheat_seeds",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:wheat_seeds\"}, \"result\": {\"id\": \"good-old-times:crated_wheat_seeds\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_wheat_seeds",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_wheat_seeds\"}, \"result\": {\"id\": \"minecraft:wheat_seeds\", \"count\": 9}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "crating_oak_sapling",
							"{\"time\": 5, \"fluid\": \"minecraft:water\", \"amount\": 100, \"box\": \"good-old-times:crate\", \"pattern\": [\"###\", \"###\", \"###\"], \"key\": {\"#\": \"minecraft:oak_sapling\"}, \"result\": {\"id\": \"good-old-times:crated_oak_sapling\"}}");
					TableRecipes.accept(output, registries, "forestry_carpenter", "uncrating_oak_sapling",
							"{\"time\": 5, \"pattern\": [\"#\"], \"key\": {\"#\": \"good-old-times:crated_oak_sapling\"}, \"result\": {\"id\": \"minecraft:oak_sapling\", \"count\": 9}}");
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry crates machine recipes";
		}
	}

	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(ForestryCrates.CRATE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_OAK_LOG, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_COBBLESTONE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_DIRT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_STONE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_BRICKS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_CACTUS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_SAND, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_OBSIDIAN, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_NETHERRACK, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_SOUL_SAND, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_SANDSTONE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_BOG_EARTH, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_HUMUS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_NETHER_BRICKS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_PEAT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_APATITE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_FORESTRY_FERTILIZER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_TIN_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_COPPER_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_BRONZE_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_WHEAT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_MYCELIUM, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_MULCH, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_SILVER_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_BRASS_INGOT, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_NIKOLITE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_COOKIE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_BEESWAX, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_POLLEN, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_PROPOLIS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_HONEYDEW, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_ROYAL_JELLY, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_REDSTONE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_LAPIS_LAZULI, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_SUGAR_CANE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_CLAY_BALL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_GLOWSTONE_DUST, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_APPLE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_NETHER_WART, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_STICKY_RESIN, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_RUBBER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_SCRAP, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_UU_MATTER, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_HONEY_COMB, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_COCOA_COMB, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_SIMMERING_COMB, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_STRINGY_COMB, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_FROZEN_COMB, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_DRIPPING_COMB, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_REFRACTORY_WAX, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_PHOSPHOR, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_ASH, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_CHARCOAL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_GRAVEL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_COAL, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_WHEAT_SEEDS, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(ForestryCrates.CRATED_OAK_SAPLING, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "Forestry crates models";
		}
	}
}
