package com.goodoldtimes.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreTags;
import com.goodoldtimes.ic2.DynamiteBlock;
import com.goodoldtimes.ic2.DynamiteItem;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Devices;
import com.goodoldtimes.ic2.Ic2Explosives;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Resources;
import com.goodoldtimes.ic2.energy.CableType;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricCodecDataProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

/** Data of the IndustrialCraft 2 explosives area: models, loot and recipes; called from {@link Ic2Data#addProviders}. */
final class Ic2ExplosivesData {
	private Ic2ExplosivesData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Loot::new);
		pack.addProvider(Recipes::new);
		pack.addProvider(Dispensing::new);
	}

	/** The dispense behaviour list of the two dynamite items: one entry, the stick shooter of {@link DynamiteItem.Dispense}. */
	static final class Dispensing extends FabricCodecDataProvider<List<DispenseBehavior>> {
		Dispensing(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries, Registries.DISPENSE_BEHAVIOR, DispenseBehavior.LIST_CODEC);
		}

		@Override
		protected void configure(BiConsumer<Identifier, List<DispenseBehavior>> provider, HolderLookup.Provider registries) {
			provider.accept(Ic2Explosives.DISPENSE_DYNAMITE.identifier(), List.of(DynamiteItem.Dispense.INSTANCE));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 explosive dispense behaviours";
		}
	}

	/** Each explosive is a cube with its own side, top and bottom, as the game's TNT. */
	static final class Models extends FabricModelProvider {
		Models(FabricPackOutput output) {
			super(output);
		}

		@Override
		public void generateBlockStateModels(BlockModelGenerators generators) {
			generators.createTrivialBlock(Ic2Explosives.INDUSTRIAL_TNT, TexturedModel.CUBE_BOTTOM_TOP);
			generators.createTrivialBlock(Ic2Explosives.NUKE_BLOCK, TexturedModel.CUBE_BOTTOM_TOP);
			dynamite(generators, Ic2Explosives.DYNAMITE_BLOCK);
			dynamite(generators, Ic2Explosives.DYNAMITE_REMOTE_BLOCK);
		}

		/**
		 * A stick drawn as a torch: the floor model standing, the wall model turned away from the
		 * block it leans on (the wall model leans on the west block).
		 */
		private static void dynamite(BlockModelGenerators generators, Block block) {
			TextureMapping texture = TextureMapping.torch(block);
			MultiVariant floor = BlockModelGenerators.plainVariant(ModelTemplates.TORCH.create(block, texture, generators.modelOutput));
			MultiVariant wall = BlockModelGenerators.plainVariant(
					ModelTemplates.WALL_TORCH.createWithSuffix(block, "_wall", texture, generators.modelOutput));
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
					.with(PropertyDispatch.initial(DynamiteBlock.SUPPORT)
							.select(Direction.DOWN, floor)
							.select(Direction.WEST, wall)
							.select(Direction.NORTH, wall.with(BlockModelGenerators.Y_ROT_90))
							.select(Direction.EAST, wall.with(BlockModelGenerators.Y_ROT_180))
							.select(Direction.SOUTH, wall.with(BlockModelGenerators.Y_ROT_270))));
		}

		@Override
		public void generateItemModels(ItemModelGenerators generators) {
			generators.generateFlatItem(Ic2Explosives.DYNAMITE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Explosives.STICKY_DYNAMITE, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(Ic2Explosives.DYNAMITE_REMOTE_CONTROL, ModelTemplates.FLAT_ITEM);
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 explosive models";
		}
	}

	/**
	 * Each explosive drops itself when a player breaks it and the block does not prime instead
	 * (see {@code ExplosiveBlock#playerDestroy}); an explosion primes it and never drops it.
	 */
	static final class Loot extends FabricBlockLootSubProvider {
		Loot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
			super(output, registries);
		}

		@Override
		public void generate() {
			dropSelf(Ic2Explosives.INDUSTRIAL_TNT);
			dropSelf(Ic2Explosives.NUKE_BLOCK);
			// a stick of dynamite never drops: a player breaking it lights it
			add(Ic2Explosives.DYNAMITE_BLOCK, noDrop());
			add(Ic2Explosives.DYNAMITE_REMOTE_BLOCK, noDrop());
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 explosive loot";
		}
	}

	/** The recipes of {@code docs/modpack/industrialcraft-2-explosivos.md} § Receitas. */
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
					shaped(RecipeCategory.REDSTONE, Ic2Explosives.INDUSTRIAL_TNT_ITEM, 4).pattern("FFF").pattern("TTT").pattern("FFF")
							.define('F', Items.FLINT).define('T', Items.TNT)
							.unlockedBy("has_tnt", has(Items.TNT))
							.save(output, key("industrial_tnt"));
					shaped(RecipeCategory.REDSTONE, Ic2Explosives.INDUSTRIAL_TNT_ITEM, 4).pattern("FTF").pattern("FTF").pattern("FTF")
							.define('F', Items.FLINT).define('T', Items.TNT)
							.unlockedBy("has_tnt", has(Items.TNT))
							.save(output, key("industrial_tnt_columns"));
					shaped(RecipeCategory.REDSTONE, Ic2Explosives.NUKE_ITEM).pattern("GUG").pattern("UGU").pattern("GUG")
							.define('G', Items.GUNPOWDER).define('U', Ic2Materials.URANIUM_INGOT)
							.unlockedBy("has_uranium_ingot", has(Ic2Materials.URANIUM_INGOT))
							.save(output, key("nuke"));
					shaped(RecipeCategory.REDSTONE, Ic2Explosives.DYNAMITE, 8).pattern("S").pattern("T")
							.define('S', Items.STRING).define('T', Ic2Explosives.INDUSTRIAL_TNT_ITEM)
							.unlockedBy("has_industrial_tnt", has(Ic2Explosives.INDUSTRIAL_TNT_ITEM))
							.save(output, key("dynamite"));
					shaped(RecipeCategory.REDSTONE, Ic2Explosives.STICKY_DYNAMITE, 8).pattern("DDD").pattern("DRD").pattern("DDD")
							.define('D', Ic2Explosives.DYNAMITE).define('R', Ic2Resources.STICKY_RESIN)
							.unlockedBy("has_dynamite", has(Ic2Explosives.DYNAMITE))
							.save(output, key("sticky_dynamite"));
					shaped(RecipeCategory.REDSTONE, Ic2Explosives.DYNAMITE_REMOTE_CONTROL).pattern(" c ").pattern("GCG").pattern("TTT")
							.define('c', Ic2.cableItem(CableType.COPPER_CABLE)).define('G', Items.GLOWSTONE_DUST)
							.define('C', Ic2Materials.ELECTRONIC_CIRCUIT).define('T', Items.TNT)
							.unlockedBy("has_electronic_circuit", has(Ic2Materials.ELECTRONIC_CIRCUIT))
							.save(output, key("dynamite_remote_control"));
					shaped(RecipeCategory.REDSTONE, Ic2Explosives.DYNAMITE_REMOTE_CONTROL).pattern(" C ").pattern("TLT").pattern(" F ")
							.define('C', Ic2.cableItem(CableType.COPPER_CABLE)).define('T', CoreTags.TIN_INGOTS)
							.define('L', Items.LAPIS_LAZULI).define('F', Ic2Devices.FREQUENCY_TRANSMITTER)
							.unlockedBy("has_frequency_transmitter", has(Ic2Devices.FREQUENCY_TRANSMITTER))
							.save(output, key("dynamite_remote_control_from_tin"));
				}
			};
		}

		private static ResourceKey<Recipe<?>> key(String path) {
			return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(path));
		}

		@Override
		public String getName() {
			return "IndustrialCraft 2 explosive recipes";
		}
	}
}
