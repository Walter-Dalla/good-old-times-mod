package com.goodoldtimes.client.datagen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.BackplaneBlock;
import com.goodoldtimes.redpower.ExpanderBlock;
import com.goodoldtimes.redpower.RedPowerControl;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Data of RedPower control: recipes, loot and models of the blocks and items of {@link RedPowerControl}. */
final class RedPowerControlData {
	private RedPowerControlData() {
	}

	private static TagKey<Item> itemTag(String id) {
		return TagKey.create(Registries.ITEM, Identifier.parse(id));
	}

	/** An item of the mod that another class registers. */
	private static Item modItem(String id) {
		return BuiltInRegistries.ITEM.getOptional(GoodOldTimes.id(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Recipes::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Models::new);
		RedPowerDisksData.addProviders(pack);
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
					shaped(RecipeCategory.REDSTONE, RedPowerControl.REDPOWER_CPU_ITEM, 1).pattern("WWW").pattern("RDR").pattern("WBW")
							.define('B', modItem("ribbon_cable"))
							.define('W', itemTag("minecraft:planks"))
							.define('R', modItem("red_doped_wafer"))
							.define('D', Items.DIAMOND_BLOCK)
							.unlockedBy("has_ribbon_cable", has(modItem("ribbon_cable")))
							.save(output, key("redpower_cpu"));
					shaped(RecipeCategory.REDSTONE, RedPowerControl.BACKPLANE_ITEM, 1).pattern("ICI").pattern("IGI").pattern("ICI")
							.define('C', modItem("fine_copper_wire"))
							.define('I', Items.IRON_BARS)
							.define('G', Items.GOLD_INGOT)
							.unlockedBy("has_fine_copper_wire", has(modItem("fine_copper_wire")))
							.save(output, key("backplane"));
					shaped(RecipeCategory.REDSTONE, RedPowerControl.RAM_MODULE, 1).pattern("IRI").pattern("RDR").pattern("IRI")
							.define('R', modItem("red_doped_wafer"))
							.define('I', Items.IRON_BARS)
							.define('D', Items.DIAMOND)
							.unlockedBy("has_red_doped_wafer", has(modItem("red_doped_wafer")))
							.save(output, key("ram_module"));
					shaped(RecipeCategory.REDSTONE, RedPowerControl.REDPOWER_MONITOR_ITEM, 1).pattern("GWW").pattern("GPR").pattern("GBW")
							.define('B', modItem("ribbon_cable"))
							.define('G', Items.GLASS)
							.define('P', modItem("lime_lumar"))
							.define('R', modItem("red_doped_wafer"))
							.define('W', itemTag("minecraft:planks"))
							.unlockedBy("has_ribbon_cable", has(modItem("ribbon_cable")))
							.save(output, key("redpower_monitor"));
					shaped(RecipeCategory.REDSTONE, RedPowerControl.IO_EXPANDER_ITEM, 1).pattern("WCW").pattern("WRW").pattern("WBW")
							.define('B', modItem("ribbon_cable"))
							.define('C', modItem("bundled_cable"))
							.define('R', modItem("red_doped_wafer"))
							.define('W', itemTag("minecraft:planks"))
							.unlockedBy("has_ribbon_cable", has(modItem("ribbon_cable")))
							.save(output, key("io_expander"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower control recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(RedPowerControl.REDPOWER_CPU);
			dropSelf(RedPowerControl.REDPOWER_MONITOR);
			// Both, always: an explosion destroys neither.
			add(RedPowerControl.BACKPLANE, LootTable.lootTable()
					.withPool(LootPool.lootPool().setRolls(ContextIntProviders.exactly(1)).add(LootItem.lootTableItem(RedPowerControl.BACKPLANE_ITEM)))
					.withPool(LootPool.lootPool().setRolls(ContextIntProviders.exactly(1))
							.when(MatchBlock.blockMatches(blocks, RedPowerControl.BACKPLANE,
									StatePropertiesPredicate.Builder.properties().hasProperty(BackplaneBlock.MODULE, true)))
							.add(LootItem.lootTableItem(RedPowerControl.RAM_MODULE))));
			// As the backplane, whole after an explosion too.
			add(RedPowerControl.IO_EXPANDER, LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ContextIntProviders.exactly(1))
					.add(LootItem.lootTableItem(RedPowerControl.IO_EXPANDER_ITEM))));
		}

		@Override
		public String getName() {
			return "RedPower control loot";
		}
	}

	/**
	 * The faces are tiles of the original sheet, drawn from it whole ({@code RenderCPU.java:23-39}, {@code RenderDisplay.java:23-39}, {@code RenderBackplane.java:23-44});
	 * every front looks north.
	 */
	static final class Models extends FabricModelProvider {
		private static final String SHEET = GoodOldTimes.id("block/redpower/control").toString();
		/** What flies off a block that breaks: a piece of the sheet would be any tile of it. */
		private static final String PARTICLE = "minecraft:block/stone";
		/** Height of the plate of a backplane, in pixels. */
		private static final int PLATE = 2;
		private static final int FULL = 16;

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			housing(generators, RedPowerControl.REDPOWER_CPU, GoodOldTimes.id("block/redpower_cpu"), 24);
			housing(generators, RedPowerControl.REDPOWER_MONITOR, GoodOldTimes.id("block/redpower_monitor"), 19);

			Identifier empty = GoodOldTimes.id("block/backplane");
			Identifier holding = GoodOldTimes.id("block/backplane_module");
			box(generators, empty, 0, PLATE, sides(18, 17, 16, 0, PLATE));
			box(generators, holding, 0, FULL, sides(34, 33, 32, 0, FULL));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(RedPowerControl.BACKPLANE)
					.with(PropertyDispatch.initial(BackplaneBlock.MODULE)
							.select(false, BlockModelGenerators.plainVariant(empty))
							.select(true, BlockModelGenerators.plainVariant(holding)))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(RedPowerControl.BACKPLANE, empty);
			Identifier module = GoodOldTimes.id("item/ram_module");
			box(generators, module, PLATE, FULL, sides(34, 33, 32, PLATE, FULL));
			generators.itemModelOutput.accept(RedPowerControl.RAM_MODULE, ItemModelUtils.plainModel(module));

			// Not written here: tools/extract/redpower-modem.py converts them from the original's.
			Identifier expander = GoodOldTimes.id("block/io_expander");
			// By the side of the cable, which is the back: the south and the east have a model of their own.
			Identifier other = GoodOldTimes.id("block/io_expander_south_east");
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(RedPowerControl.IO_EXPANDER)
					.with(PropertyDispatch.initial(ExpanderBlock.FACING)
							.select(Direction.NORTH, BlockModelGenerators.plainVariant(other))
							.select(Direction.EAST, BlockModelGenerators.plainVariant(expander).with(BlockModelGenerators.Y_ROT_90))
							.select(Direction.SOUTH, BlockModelGenerators.plainVariant(expander).with(BlockModelGenerators.Y_ROT_180))
							.select(Direction.WEST, BlockModelGenerators.plainVariant(other).with(BlockModelGenerators.Y_ROT_270))));
			generators.registerSimpleItemModel(RedPowerControl.IO_EXPANDER, expander);
		}

		/** The wooden box of the processor and of the monitor, which differ only in the tile of the front. */
		private static void housing(BlockModelGenerators generators, Block block, Identifier model, int front) {
			box(generators, model, 0, FULL, Map.of("down", tile(23), "up", turned(tile(21)), "north", tile(front), "south", tile(22),
					"west", tile(20), "east", tile(20)));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(block, model);
		}

		/** The tiles of a backplane between two heights, in pixels; its bottom is not drawn. */
		private static Map<String, double[]> sides(int top, int flank, int end, int from, int to) {
			return Map.of("up", turned(tile(top)), "north", strip(tile(end), from, to), "south", strip(tile(end), from, to),
					"west", strip(tile(flank), from, to), "east", strip(tile(flank), from, to));
		}

		/** The part of a tile that covers a side between two heights. */
		private static double[] strip(double[] tile, int from, int to) {
			return new double[] {tile[0], tile[3] - to / 16.0, tile[2], tile[3] - from / 16.0};
		}

		/** A box as wide as the block between two heights; only the faces with a tile are drawn. */
		private static void box(BlockModelGenerators generators, Identifier model, int from, int to, Map<String, double[]> tiles) {
			Map<String, String> faces = new HashMap<>();
			tiles.keySet().forEach(face -> faces.put(face, "#sheet"));
			List<String> culled = BoxModels.FACES.stream().filter(face -> !face.equals("up") || to == FULL).toList();
			generators.modelOutput.accept(model, () -> BoxModels.model(BoxModels.BLOCK, BoxModels.textures("particle", PARTICLE, "sheet", SHEET),
					List.of(BoxModels.element(new int[] {0, from, 0}, new int[] {FULL, to, FULL}, faces, tiles, culled))));
		}

		/** The place of a tile of the sheet, 16 of them to a row, in the 16 x 16 units of a model. */
		private static double[] tile(int index) {
			int column = index % 16;
			int row = index / 16;
			return new double[] {column, row, column + 1, row + 1};
		}

		/** Half a turn: on the top of a block the drawing goes up toward the back. */
		private static double[] turned(double[] tile) {
			return new double[] {tile[2], tile[3], tile[0], tile[1]};
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
		}

		@Override
		public String getName() {
			return "RedPower control models";
		}
	}
}
