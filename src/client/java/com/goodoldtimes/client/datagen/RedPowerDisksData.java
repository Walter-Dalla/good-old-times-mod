package com.goodoldtimes.client.datagen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.DiskDriveBlock;
import com.goodoldtimes.redpower.RedPowerDisks;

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

/** Data of the disk drive and the disks of RedPower 2's computer: recipes, loot and models. */
final class RedPowerDisksData {
	private RedPowerDisksData() {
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
					shaped(RecipeCategory.MISC, RedPowerDisks.FLOPPY_DISK, 1).pattern("WWW").pattern("W W").pattern("WIW")
							.define('I', Items.IRON_INGOT)
							.define('W', itemTag("minecraft:planks"))
							.unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
							.save(output, key("floppy_disk"));
					shapeless(RecipeCategory.MISC, RedPowerDisks.FORTH_BOOT_DISK, 1)
							.requires(RedPowerDisks.FLOPPY_DISK)
							.requires(Items.REDSTONE)
							.unlockedBy("has_floppy_disk", has(RedPowerDisks.FLOPPY_DISK))
							.save(output, key("forth_boot_disk"));
					shaped(RecipeCategory.REDSTONE, RedPowerDisks.DISK_DRIVE_ITEM, 1).pattern("WWW").pattern("WMR").pattern("WBW")
							.define('M', modItem("blulectric_motor"))
							.define('W', itemTag("minecraft:planks"))
							.define('R', modItem("red_doped_wafer"))
							.define('B', modItem("ribbon_cable"))
							.unlockedBy("has_blulectric_motor", has(modItem("blulectric_motor")))
							.save(output, key("disk_drive"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String id) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
		}

		@Override
		public String getName() {
			return "RedPower disks recipes";
		}
	}

	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(RedPowerDisks.DISK_DRIVE);
		}

		@Override
		public String getName() {
			return "RedPower disks loot";
		}
	}

	/**
	 * The faces of the drive are tiles of the original sheet, drawn from it whole ({@code RenderDiskDrive.java:23-41}); its front is
	 * the north of the model. Whether it is at work comes before whether it has a disk.
	 */
	static final class Models extends FabricModelProvider {
		private static final String SHEET = GoodOldTimes.id("block/redpower/control").toString();
		private static final String PARTICLE = "minecraft:block/stone";
		private static final int FRONT_EMPTY = 25;
		private static final int FRONT_LOADED = 26;
		private static final int FRONT_ACTIVE = 27;
		private static final int SIDE = 28;

		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			Identifier empty = drive(generators, "block/disk_drive", FRONT_EMPTY);
			Identifier loaded = drive(generators, "block/disk_drive_loaded", FRONT_LOADED);
			Identifier active = drive(generators, "block/disk_drive_active", FRONT_ACTIVE);
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(RedPowerDisks.DISK_DRIVE)
					.with(PropertyDispatch.initial(DiskDriveBlock.ACTIVE, DiskDriveBlock.DISK)
							.generate((atWork, disk) -> BlockModelGenerators.plainVariant(atWork ? active : disk ? loaded : empty)))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(RedPowerDisks.DISK_DRIVE, empty);
		}

		/** A full cube with a front. The grille of both sides is toward the front, so one of them is mirrored. */
		private static Identifier drive(BlockModelGenerators generators, String path, int front) {
			Identifier model = GoodOldTimes.id(path);
			double[] side = tile(SIDE);
			double[] top = tile(29);
			Map<String, double[]> tiles = Map.of("down", tile(23), "up", new double[] {top[2], top[3], top[0], top[1]}, "north", tile(front),
					"south", tile(22), "west", new double[] {side[2], side[1], side[0], side[3]}, "east", side);
			Map<String, String> faces = new HashMap<>();
			BoxModels.FACES.forEach(face -> faces.put(face, "#sheet"));
			generators.modelOutput.accept(model, () -> BoxModels.model(BoxModels.BLOCK, BoxModels.textures("particle", PARTICLE, "sheet", SHEET),
					List.of(BoxModels.element(new int[] {0, 0, 0}, new int[] {16, 16, 16}, faces, tiles, BoxModels.FACES))));
			return model;
		}

		/** The place of a tile of the sheet, 16 of them to a row, in the 16 x 16 units of a model. */
		private static double[] tile(int index) {
			int column = index % 16;
			int row = index / 16;
			return new double[] {column, row, column + 1, row + 1};
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(RedPowerDisks.FLOPPY_DISK, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(RedPowerDisks.FORTH_BOOT_DISK, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "RedPower disks models";
		}
	}
}
