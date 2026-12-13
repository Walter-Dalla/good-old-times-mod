package com.goodoldtimes.client.datagen;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.ScaffoldBlock;
import com.goodoldtimes.ic2.construction.ScaffoldRule;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Data of the IndustrialCraft 2 construction blocks: tags, recipes, loot and models. Called from
 * {@link Ic2Data#addProviders}.
 */
final class Ic2ConstructionData {
	private static final TagKey<Block> BRONZE_STORAGE_BLOCKS = blockTag("storage_blocks/bronze");
	private static final TagKey<Block> URANIUM_STORAGE_BLOCKS = blockTag("storage_blocks/uranium");
	private static final TagKey<Item> BRONZE_STORAGE_BLOCK_ITEMS = itemTag("storage_blocks/bronze");
	private static final TagKey<Item> URANIUM_STORAGE_BLOCK_ITEMS = itemTag("storage_blocks/uranium");
	private static final TagKey<Item> URANIUM_INGOTS = itemTag("ingots/uranium");

	private Ic2ConstructionData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		CoreData.blockTag(BRONZE_STORAGE_BLOCKS, Ic2Construction.BRONZE_BLOCK);
		CoreData.blockTag(URANIUM_STORAGE_BLOCKS, Ic2Construction.URANIUM_BLOCK);
		CoreData.blockTag(ConventionalBlockTags.STORAGE_BLOCKS, Ic2Construction.BRONZE_BLOCK, Ic2Construction.URANIUM_BLOCK);
		CoreData.itemTag(BRONZE_STORAGE_BLOCK_ITEMS, Ic2Construction.BRONZE_BLOCK_ITEM);
		CoreData.itemTag(URANIUM_STORAGE_BLOCK_ITEMS, Ic2Construction.URANIUM_BLOCK_ITEM);
		CoreData.itemTag(ConventionalItemTags.STORAGE_BLOCKS, Ic2Construction.BRONZE_BLOCK_ITEM, Ic2Construction.URANIUM_BLOCK_ITEM);
		CoreData.blockTag(BlockTags.DOORS, Ic2Construction.REINFORCED_DOOR);
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
	}

	private static TagKey<Block> blockTag(String path) {
		return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", path));
	}

	private static TagKey<Item> itemTag(String path) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
	}

	/**
	 * Nine ingots make a metal block and the block gives the nine back, for bronze and uranium; the
	 * reinforced stone, glass and door as 1.2.5 made them.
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
					storage(Ic2Construction.BRONZE_BLOCK_ITEM, CoreTags.BRONZE_INGOTS, CoreItems.BRONZE_INGOT, "bronze");
					storage(Ic2Construction.URANIUM_BLOCK_ITEM, URANIUM_INGOTS, Ic2Materials.URANIUM_INGOT, "uranium");
					shaped(RecipeCategory.BUILDING_BLOCKS, Ic2Construction.REINFORCED_STONE_ITEM, 8)
							.pattern("SSS").pattern("SAS").pattern("SSS")
							.define('S', Items.STONE)
							.define('A', Ic2Materials.ADVANCED_ALLOY)
							.unlockedBy("has_advanced_alloy", has(Ic2Materials.ADVANCED_ALLOY))
							.save(output, key("reinforced_stone"));
					shaped(RecipeCategory.BUILDING_BLOCKS, Ic2Construction.REINFORCED_GLASS_ITEM, 7)
							.pattern("GAG").pattern("GGG").pattern("GAG")
							.define('G', Items.GLASS)
							.define('A', Ic2Materials.ADVANCED_ALLOY)
							.unlockedBy("has_advanced_alloy", has(Ic2Materials.ADVANCED_ALLOY))
							.save(output, key("reinforced_glass"));
					shaped(RecipeCategory.BUILDING_BLOCKS, Ic2Construction.REINFORCED_GLASS_ITEM, 7)
							.pattern("GGG").pattern("AGA").pattern("GGG")
							.define('G', Items.GLASS)
							.define('A', Ic2Materials.ADVANCED_ALLOY)
							.unlockedBy("has_advanced_alloy", has(Ic2Materials.ADVANCED_ALLOY))
							.save(output, key("reinforced_glass_sideways"));
					shaped(RecipeCategory.REDSTONE, Ic2Construction.REINFORCED_DOOR_ITEM)
							.pattern("SS").pattern("SS").pattern("SS")
							.define('S', Ic2Construction.REINFORCED_STONE_ITEM)
							.unlockedBy("has_reinforced_stone", has(Ic2Construction.REINFORCED_STONE_ITEM))
							.save(output, key("reinforced_door"));
					shaped(RecipeCategory.DECORATIONS, Ic2Construction.IRON_FENCE_ITEM, 12)
							.pattern("III").pattern("III")
							.define('I', Ic2MaterialsData.REFINED_IRON_INGOTS)
							.unlockedBy("has_refined_iron_ingot", has(Ic2MaterialsData.REFINED_IRON_INGOTS))
							.save(output, key("iron_fence"));
					shaped(RecipeCategory.DECORATIONS, Ic2Construction.RUBBER_SHEET_ITEM, 3)
							.pattern("RRR").pattern("RRR")
							.define('R', Ic2Resources.RUBBER)
							.unlockedBy("has_rubber", has(Ic2Resources.RUBBER))
							.save(output, key("rubber_sheet"));
					shaped(RecipeCategory.BUILDING_BLOCKS, Ic2Construction.SCAFFOLD_ITEM, 16)
							.pattern("PPP").pattern(" s ").pattern("s s")
							.define('P', ItemTags.PLANKS)
							.define('s', Items.STICK)
							.unlockedBy("has_planks", has(ItemTags.PLANKS))
							.save(output, key("scaffold"));
					shaped(RecipeCategory.BUILDING_BLOCKS, Ic2Construction.IRON_SCAFFOLD_ITEM, 16)
							.pattern("PPP").pattern(" s ").pattern("s s")
							.define('P', Ic2MaterialsData.REFINED_IRON_INGOTS)
							.define('s', Ic2Construction.IRON_FENCE_ITEM)
							.unlockedBy("has_iron_fence", has(Ic2Construction.IRON_FENCE_ITEM))
							.save(output, key("iron_scaffold"));
				}

				private void storage(ItemLike block, TagKey<Item> ingots, ItemLike ingot, String metal) {
					shaped(RecipeCategory.BUILDING_BLOCKS, block)
							.pattern("###").pattern("###").pattern("###")
							.define('#', ingots)
							.unlockedBy("has_" + metal + "_ingot", has(ingots))
							.save(output, key(metal + "_block"));
					shapeless(RecipeCategory.MISC, ingot, 9)
							.requires(block)
							.unlockedBy("has_" + metal + "_block", has(block))
							.save(output, key(metal + "_ingot_from_" + metal + "_block"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 construction recipes";
		}
	}

	/**
	 * The construction blocks drop themselves, except the reinforced glass (only to Silk Touch, like
	 * the game's glass) and the door (one item, from its lower half).
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ic2Construction.BRONZE_BLOCK);
			dropSelf(Ic2Construction.URANIUM_BLOCK);
			dropSelf(Ic2Construction.REINFORCED_STONE);
			dropWhenSilkTouch(Ic2Construction.REINFORCED_GLASS);
			add(Ic2Construction.REINFORCED_DOOR, createDoorTable(Ic2Construction.REINFORCED_DOOR));
			dropSelf(Ic2Construction.IRON_FENCE);
			dropSelf(Ic2Construction.RUBBER_SHEET);
			scaffold(Ic2Construction.SCAFFOLD, Items.STICK);
			scaffold(Ic2Construction.IRON_SCAFFOLD, Ic2Construction.IRON_FENCE_ITEM);
		}

		/** The scaffold itself, and what reinforced it when it is broken reinforced. */
		private void scaffold(ScaffoldBlock block, ItemLike reinforcement) {
			ScaffoldRule.Kind kind = block.kind();
			add(block, createSingleItemTable(block).withPool(applyExplosionCondition(block, LootPool.lootPool()
					.setRolls(ContextIntProviders.exactly(1))
					.when(MatchBlock.blockMatches(blocks, block,
							StatePropertiesPredicate.Builder.properties().hasProperty(ScaffoldBlock.STRENGTH, kind.reinforced())))
					.add(LootItem.lootTableItem(reinforcement)
							.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(kind.reinforcingCost())))))));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 construction loot";
		}
	}

	/**
	 * The bronze block, the reinforced stone and glass are one texture all round; the uranium block
	 * has its own top and bottom; the door uses the game's door models and a flat item; the iron
	 * fence the game's fence models; the rubber sheet the game's two-pixel layer; the scaffolds a
	 * column with their own sides once reinforced.
	 */
	static final class Models extends FabricModelProvider {
		/** The game's two-pixel layer, {@code minecraft:block/snow_height2}, retextured: the sheet is one eighth of a block. */
		private static final ModelTemplate SHEET = new ModelTemplate(Optional.of(Identifier.withDefaultNamespace("block/snow_height2")),
				Optional.empty(), TextureSlot.TEXTURE, TextureSlot.PARTICLE);

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialCube(Ic2Construction.BRONZE_BLOCK);
			generators.createTrivialBlock(Ic2Construction.URANIUM_BLOCK, TexturedModel.COLUMN);
			generators.createTrivialCube(Ic2Construction.REINFORCED_STONE);
			generators.createTrivialCube(Ic2Construction.REINFORCED_GLASS);
			generators.createDoor(Ic2Construction.REINFORCED_DOOR);
			ironFence(generators);
			Identifier sheet = SHEET.create(Ic2Construction.RUBBER_SHEET, new TextureMapping()
					.put(TextureSlot.TEXTURE, TextureMapping.getBlockTexture(Ic2Construction.RUBBER_SHEET))
					.put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(Ic2Construction.RUBBER_SHEET)), generators.modelOutput);
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(Ic2Construction.RUBBER_SHEET,
					BlockModelGenerators.plainVariant(sheet)));
			scaffold(generators, Ic2Construction.SCAFFOLD);
			scaffold(generators, Ic2Construction.IRON_SCAFFOLD);
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		/**
		 * The game's fence post and rails, with the iron fence texture: the 1.2.5 pole (0.375 to
		 * 0.625) and rails (0.375 to 0.5625 and 0.75 to 0.9375, two pixels wide) match them.
		 */
		/**
		 * A scaffold: one texture on top and bottom, another on the sides, and other sides once it
		 * is reinforced (the {@code _reinforced} model, used at the kind's reinforced strength).
		 */
		private static void scaffold(BlockModelGenerators generators, ScaffoldBlock block) {
			Material top = TextureMapping.getBlockTexture(block, "_top");
			Identifier plain = ModelTemplates.CUBE_COLUMN.create(block, new TextureMapping()
					.put(TextureSlot.END, top).put(TextureSlot.SIDE, TextureMapping.getBlockTexture(block, "_side")), generators.modelOutput);
			Identifier reinforced = ModelTemplates.CUBE_COLUMN.createWithSuffix(block, "_reinforced", new TextureMapping()
					.put(TextureSlot.END, top).put(TextureSlot.SIDE, TextureMapping.getBlockTexture(block, "_reinforced")), generators.modelOutput);
			int full = block.kind().reinforced();
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(PropertyDispatch.initial(ScaffoldBlock.STRENGTH)
					.generate(strength -> BlockModelGenerators.plainVariant(strength == full ? reinforced : plain))));
			generators.registerSimpleItemModel(block, plain);
		}

		private static void ironFence(BlockModelGenerators generators) {
			TextureMapping texture = TextureMapping.defaultTexture(Ic2Construction.IRON_FENCE);
			Identifier post = ModelTemplates.FENCE_POST.create(Ic2Construction.IRON_FENCE, texture, generators.modelOutput);
			Identifier side = ModelTemplates.FENCE_SIDE.create(Ic2Construction.IRON_FENCE, texture, generators.modelOutput);
			generators.blockStateOutput.accept(BlockModelGenerators.createFence(Ic2Construction.IRON_FENCE,
					BlockModelGenerators.plainVariant(post), BlockModelGenerators.plainVariant(side)));
			generators.registerSimpleItemModel(Ic2Construction.IRON_FENCE,
					ModelTemplates.FENCE_INVENTORY.create(Ic2Construction.IRON_FENCE, texture, generators.modelOutput));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 construction models";
		}
	}
}
