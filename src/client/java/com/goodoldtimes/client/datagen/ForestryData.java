package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.forestry.BogEarthBlock;
import com.goodoldtimes.forestry.BogEarthRule;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.forestry.ForestryItems;
import com.goodoldtimes.forestry.ForestryResources;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Data of Forestry: the models, loot, tags and recipes of the world resources, the parts and the
 * fluid buckets. Called from {@code GoodOldTimesDataGenerator}.
 */
final class ForestryData {
	static final TagKey<Item> BRONZE_GEARS = itemTag("gears/bronze");
	static final TagKey<Item> COPPER_GEARS = itemTag("gears/copper");
	static final TagKey<Item> TIN_GEARS = itemTag("gears/tin");
	static final TagKey<Item> APATITE_GEMS = itemTag("gems/apatite");
	static final TagKey<Item> ASH_DUSTS = itemTag("dusts/ash");
	static final TagKey<Item> APATITE_ORE_ITEMS = itemTag("ores/apatite");
	static final TagKey<Block> APATITE_ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores/apatite"));

	private ForestryData() {
	}

	private static TagKey<Item> itemTag(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.itemTag(BRONZE_GEARS, ForestryItems.BRONZE_GEAR);
		CoreData.itemTag(COPPER_GEARS, ForestryItems.COPPER_GEAR);
		CoreData.itemTag(TIN_GEARS, ForestryItems.TIN_GEAR);
		CoreData.itemTag(APATITE_GEMS, ForestryResources.APATITE);
		CoreData.itemTag(ASH_DUSTS, ForestryResources.ASH);
		CoreData.itemTag(APATITE_ORE_ITEMS, ForestryResources.APATITE_ORE_ITEM);
		CoreData.blockTag(APATITE_ORES, ForestryResources.APATITE_ORE);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	/**
	 * The apatite ore drops one apatite (no Fortune bonus), or itself with Silk Touch. Bog earth at
	 * the last maturity drops one peat and one dirt, else one fresh bog earth.
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			add(ForestryResources.APATITE_ORE, createSilkTouchDispatchTable(ForestryResources.APATITE_ORE,
					applyExplosionDecay(ForestryResources.APATITE_ORE, LootItem.lootTableItem(ForestryResources.APATITE))));
			add(ForestryResources.BOG_EARTH, LootTable.lootTable()
					.withPool(bogEarthPool(ForestryResources.PEAT, mature()))
					.withPool(bogEarthPool(Items.DIRT, mature()))
					.withPool(bogEarthPool(ForestryResources.BOG_EARTH_ITEM, mature().invert())));
		}

		/** Bog earth at {@link BogEarthRule#MAX_MATURITY}. */
		private LootItemCondition.Builder mature() {
			return MatchBlock.blockMatches(blocks, ForestryResources.BOG_EARTH,
					StatePropertiesPredicate.Builder.properties().hasProperty(BogEarthBlock.MATURITY, BogEarthRule.MAX_MATURITY));
		}

		private LootPool.Builder bogEarthPool(ItemLike item, LootItemCondition.Builder condition) {
			return applyExplosionCondition(ForestryResources.BOG_EARTH, LootPool.lootPool()
					.setRolls(ContextIntProviders.exactly(1))
					.when(condition)
					.add(LootItem.lootTableItem(item)));
		}

		@Override
		public String getName() {
			return "Forestry loot";
		}
	}

	/**
	 * The apatite ore is a plain cube. Bog earth shows {@code block/bog_earth} below the last
	 * maturity and {@code block/bog_earth_mature} at it; its item is the fresh look. The items are flat.
	 */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(ForestryResources.APATITE_ORE);
			BogEarthBlock bog = ForestryResources.BOG_EARTH;
			Identifier fresh = ModelTemplates.CUBE_ALL.create(bog, TextureMapping.cube(bog), generators.modelOutput);
			Identifier mature = ModelTemplates.CUBE_ALL.createWithSuffix(bog, "_mature",
					TextureMapping.cube(TextureMapping.getBlockTexture(bog, "_mature")), generators.modelOutput);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(bog).with(PropertyDispatch.initial(BogEarthBlock.MATURITY)
					.generate(maturity -> BlockModelGenerators.plainVariant(maturity >= BogEarthRule.MAX_MATURITY ? mature : fresh))));
			generators.registerSimpleItemModel(bog, fresh);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			for (Item item : new Item[] {ForestryResources.APATITE, ForestryResources.PEAT, ForestryResources.BITUMINOUS_PEAT,
					ForestryResources.ASH, ForestryResources.FORESTRY_FERTILIZER, ForestryResources.COMPOST, ForestryItems.BRONZE_GEAR,
					ForestryItems.COPPER_GEAR, ForestryItems.TIN_GEAR, ForestryItems.STURDY_MACHINE, ForestryItems.WRENCH,
					ForestryFluids.BIOMASS_BUCKET, ForestryFluids.BIOFUEL_BUCKET}) {
				generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "Forestry models";
		}
	}
}
