package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.forestry.ForestryBottling;
import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.ForestryEnergy;
import com.goodoldtimes.forestry.ForestryEngineKind;
import com.goodoldtimes.forestry.ForestryGenerator;
import com.goodoldtimes.forestry.ForestryResources;
import com.goodoldtimes.forestry.ForestrySoil;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Personal;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Data of Forestry's humus and farm germlings: models, loot, the two humus recipes and the tag of
 * the blocks a planter never clears. Called from {@link ForestryData#addProviders}.
 */
final class ForestrySoilData {
	private ForestrySoilData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		holyBlocks();
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/**
	 * What the original told its planters to spare, without the farm machines, which add themselves.
	 * A block that shared its 1.2.5 id with a listed one is listed too: the other engines and pipes
	 * (Logistics Pipes' were BuildCraft's pipe block), the trade-o-mat, the wall torches.
	 */
	private static void holyBlocks() {
		CoreData.blockTag(ForestrySoil.PLANTER_HOLY, ForestrySoil.HUMUS, ForestryResources.BOG_EARTH);
		for (ForestryEngineKind kind : ForestryEngineKind.values()) {
			CoreData.blockTag(ForestrySoil.PLANTER_HOLY, ForestryEnergy.block(kind));
		}
		CoreData.blockTag(ForestrySoil.PLANTER_HOLY, ForestryGenerator.BLOCK, ForestryBottling.RAIN_TANK, ForestryBottling.BOTTLER,
				ForestryBrewing.FERMENTER, ForestryBrewing.STILL, ForestryBrewing.SQUEEZER, ForestryWorkshop.CARPENTER,
				ForestryWorkshop.MOISTENER, ForestryWorkshop.CENTRIFUGE);
		CoreData.blockTag(ForestrySoil.PLANTER_HOLY, Blocks.REDSTONE_TORCH, Blocks.REDSTONE_WALL_TORCH, Blocks.LEVER, Blocks.BRICKS,
				Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS, Blocks.BEDROCK,
				Blocks.CHEST, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.NETHER_BRICKS, Blocks.TORCH, Blocks.WALL_TORCH);
		// The members of the game's planks tag: the tag queue takes blocks, not tags.
		CoreData.blockTag(ForestrySoil.PLANTER_HOLY, Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.JUNGLE_PLANKS,
				Blocks.ACACIA_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.PALE_OAK_PLANKS, Blocks.CRIMSON_PLANKS, Blocks.WARPED_PLANKS,
				Blocks.MANGROVE_PLANKS, Blocks.BAMBOO_PLANKS, Blocks.CHERRY_PLANKS, Blocks.POPLAR_PLANKS);
		for (EngineKind kind : EngineKind.values()) {
			CoreData.blockTag(ForestrySoil.PLANTER_HOLY, BuildCraftEnergy.block(kind));
		}
		for (PipeKind kind : PipeKind.buildcraft()) {
			CoreData.blockTag(ForestrySoil.PLANTER_HOLY, BuildCraftTransport.block(kind));
		}
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			CoreData.blockTag(ForestrySoil.PLANTER_HOLY, LogisticsBlocks.block(kind));
		}
		CoreData.blockTag(ForestrySoil.PLANTER_HOLY, Ic2Personal.PERSONAL_SAFE, Ic2Personal.TRADE_O_MAT, Ic2Construction.REINFORCED_STONE,
				Ic2Construction.REINFORCED_GLASS, Ic2Construction.REINFORCED_DOOR);
		for (CableType type : CableType.values()) {
			CoreData.blockTag(ForestrySoil.PLANTER_HOLY, Ic2.cableBlock(type));
		}
	}

	/** Eight humus from eight dirt around one compost or one of Forestry's fertilizer. */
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
					humus(ForestryResources.COMPOST, "compost");
					humus(ForestryResources.FORESTRY_FERTILIZER, "fertilizer");
				}

				private void humus(Item centre, String name) {
					shaped(RecipeCategory.BUILDING_BLOCKS, ForestrySoil.HUMUS_ITEM, 8).pattern("###").pattern("#X#").pattern("###")
							.define('#', Items.DIRT).define('X', centre)
							.unlockedBy("has_" + name, has(centre))
							.save(output, ResourceKey.create(Registries.RECIPE, GoodOldTimes.id("humus_from_" + name)));
				}
			};
		}

		@Override
		public String getName() {
			return "Forestry soil recipes";
		}
	}

	/** Humus of any grade drops itself; a germling drops what it stands for, the mushroom either one. */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(ForestrySoil.HUMUS);
			dropOther(ForestrySoil.SAPLING_GERMLING, Items.OAK_SAPLING);
			dropOther(ForestrySoil.RUBBER_GERMLING, Ic2Resources.RUBBER_SAPLING_ITEM);
			add(ForestrySoil.MUSHROOM_GERMLING, LootTable.lootTable().withPool(applyExplosionCondition(ForestrySoil.MUSHROOM_GERMLING,
					LootPool.lootPool().setRolls(ContextIntProviders.exactly(1))
							.add(LootItem.lootTableItem(Items.BROWN_MUSHROOM))
							.add(LootItem.lootTableItem(Items.RED_MUSHROOM)))));
		}

		@Override
		public String getName() {
			return "Forestry soil loot";
		}
	}

	/** Humus is one cube for every grade; a germling is one cross, mature or not. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(ForestrySoil.HUMUS);
			for (Block germling : new Block[] {ForestrySoil.SAPLING_GERMLING, ForestrySoil.RUBBER_GERMLING, ForestrySoil.MUSHROOM_GERMLING}) {
				generators.createCrossBlock(germling, BlockModelGenerators.PlantType.NOT_TINTED);
			}
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "Forestry soil models";
		}
	}
}
