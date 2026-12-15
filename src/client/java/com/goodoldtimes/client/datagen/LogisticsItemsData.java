package com.goodoldtimes.client.datagen;

import java.util.concurrent.CompletableFuture;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftSilicon;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.logisticspipes.LogisticsBlocks;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.LogisticsPipeKind;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;

import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

/** Data of the items of Logistics Pipes: the flat models of {@link LogisticsItems} and the 38 crafting recipes. */
final class LogisticsItemsData {
	private LogisticsItemsData() {
	}

	static void addProviders(FabricDataGenerator.Pack pack) {
		pack.addProvider(Models::new);
		pack.addProvider(Recipes::new);
	}

	/** The crafting-table recipes of the pipes, the chassis, the tools and the modules; the second recipe of a result ends in {@code _from_chipset}. */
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
					pipes();
					chassisAndTools();
					modules();
				}

				/** One recipe: {@code keys} are pairs of a symbol and its item; the recipe unlocks on {@code trigger}. */
				private void make(String id, ItemLike result, int count, ItemLike trigger, String[] rows, Object... keys) {
					ShapedRecipeBuilder builder = shaped(RecipeCategory.MISC, result, count);
					for (String row : rows) {
						builder.pattern(row);
					}
					for (int i = 0; i < keys.length; i += 2) {
						builder.define((Character) keys[i], (ItemLike) keys[i + 1]);
					}
					builder.unlockedBy("has_" + BuiltInRegistries.ITEM.getKey(trigger.asItem()).getPath(), has(trigger)).save(output, key(id));
				}

				private void pipes() {
					Item basic = LogisticsBlocks.item(LogisticsPipeKind.BASIC);
					Item diamondPipe = BuildCraftTransport.item(PipeKind.DIAMOND_TRANSPORT_PIPE);
					String[] ring = { "grg", "GdG", "grg" };
					make("basic_logistics_pipe", basic, 8, diamondPipe, ring, 'g', Items.GLASS, 'r', Items.REDSTONE_TORCH,
							'G', BuildCraftItems.GOLD_GEAR, 'd', diamondPipe);
					make("basic_logistics_pipe_from_chipset", basic, 8, diamondPipe, ring, 'g', Items.GLASS, 'r', Items.REDSTONE_TORCH,
							'G', BuildCraftSilicon.REDSTONE_GOLDEN_CHIPSET, 'd', diamondPipe);
					make("request_logistics_pipe", LogisticsBlocks.item(LogisticsPipeKind.REQUEST), 1, basic, new String[] { "gPg" },
							'P', basic, 'g', BuildCraftItems.GOLD_GEAR);
					make("request_logistics_pipe_from_chipset", LogisticsBlocks.item(LogisticsPipeKind.REQUEST), 1, basic,
							new String[] { "gPg" }, 'P', basic, 'g', BuildCraftSilicon.REDSTONE_GOLDEN_CHIPSET);
					make("provider_logistics_pipe", LogisticsBlocks.item(LogisticsPipeKind.PROVIDER), 1, basic, new String[] { "d", "P" },
							'P', basic, 'd', Items.GLOWSTONE_DUST);
					make("crafting_logistics_pipe", LogisticsBlocks.item(LogisticsPipeKind.CRAFTING), 1, basic, new String[] { "dPd" },
							'P', basic, 'd', Items.GLOWSTONE_DUST);
					make("satellite_logistics_pipe", LogisticsBlocks.item(LogisticsPipeKind.SATELLITE), 1, basic, new String[] { "rPr" },
							'P', basic, 'r', Items.REDSTONE);
					make("supplier_logistics_pipe", LogisticsBlocks.item(LogisticsPipeKind.SUPPLIER), 1, basic, new String[] { "lPl" },
							'P', basic, 'l', Items.LAPIS_LAZULI);
					make("builder_supplier_logistics_pipe", LogisticsBlocks.item(LogisticsPipeKind.BUILDER_SUPPLIER), 1, basic,
							new String[] { "iPy" }, 'P', basic, 'i', Items.INK_SAC, 'y', Items.DYE.yellow());
					make("liquid_supplier_logistics_pipe", LogisticsBlocks.item(LogisticsPipeKind.LIQUID_SUPPLIER), 1, basic,
							new String[] { " B ", "lPl", " B " }, 'P', basic, 'l', Items.LAPIS_LAZULI, 'B', Items.BUCKET);
				}

				private void chassisAndTools() {
					Item basic = LogisticsBlocks.item(LogisticsPipeKind.BASIC);
					String[] ring = { "iii", "iPi", "iii" };
					String[] cross = { " i ", "iPi" };
					LogisticsPipeKind[] chassis = { LogisticsPipeKind.CHASSIS_MK1, LogisticsPipeKind.CHASSIS_MK2,
							LogisticsPipeKind.CHASSIS_MK3, LogisticsPipeKind.CHASSIS_MK4 };
					ItemLike[] materials = { Items.REDSTONE, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND };
					ItemLike[] chipsets = { BuildCraftSilicon.REDSTONE_CHIPSET, BuildCraftSilicon.REDSTONE_IRON_CHIPSET,
							BuildCraftSilicon.REDSTONE_GOLDEN_CHIPSET, BuildCraftSilicon.REDSTONE_DIAMOND_CHIPSET };
					for (int i = 0; i < chassis.length; i++) {
						Item result = LogisticsBlocks.item(chassis[i]);
						make(chassis[i].id(), result, 1, basic, ring, 'P', basic, 'i', materials[i]);
						make(chassis[i].id() + "_from_chipset", result, 1, basic, cross, 'P', basic, 'i', chipsets[i]);
					}
					make(LogisticsPipeKind.CHASSIS_MK5.id(), LogisticsBlocks.item(LogisticsPipeKind.CHASSIS_MK5), 1, basic,
							new String[] { "gig", "iPi", "gig" }, 'P', basic, 'i', Items.DIAMOND_BLOCK, 'g', Items.GOLD_BLOCK);
					make("logistics_network_monitor", LogisticsItems.NETWORK_MONITOR, 1, BuildCraftItems.GOLD_GEAR,
							new String[] { "g g", " G ", " g " }, 'g', Items.GOLD_INGOT, 'G', BuildCraftItems.GOLD_GEAR);
					make("logistics_remote_orderer", LogisticsItems.REMOTE_ORDERER, 1, BuildCraftItems.DIAMOND_GEAR,
							new String[] { "gg", "gg", "DD" }, 'g', Items.GLASS, 'D', BuildCraftItems.DIAMOND_GEAR);
				}

				private void modules() {
					Item blank = LogisticsItems.module(ModuleKind.BLANK);
					make("logistics_module_blank", blank, 1, Items.PAPER, new String[] { "prp", "prp", "pgp" },
							'p', Items.PAPER, 'r', Items.REDSTONE, 'g', Items.GOLD_NUGGET);
					String[] gear = { "CGC", "rBr", "CrC" };
					String[] chipset = { " G ", "rBr", "CrC" };
					module(ModuleKind.ITEM_SINK, gear, chipset, Items.DYE.green(), BuildCraftItems.IRON_GEAR, BuildCraftSilicon.REDSTONE_IRON_CHIPSET);
					module(ModuleKind.PASSIVE_SUPPLIER, gear, chipset, Items.DYE.red(), BuildCraftItems.IRON_GEAR, BuildCraftSilicon.REDSTONE_IRON_CHIPSET);
					module(ModuleKind.EXTRACTOR, gear, chipset, Items.LAPIS_LAZULI, BuildCraftItems.IRON_GEAR, BuildCraftSilicon.REDSTONE_IRON_CHIPSET);
					module(ModuleKind.POLYMORPHIC_ITEM_SINK, gear, chipset, Items.DYE.orange(), BuildCraftItems.IRON_GEAR,
							BuildCraftSilicon.REDSTONE_IRON_CHIPSET);
					module(ModuleKind.QUICK_SORT, gear, chipset, Items.LAPIS_LAZULI, BuildCraftItems.DIAMOND_GEAR, BuildCraftSilicon.REDSTONE_DIAMOND_CHIPSET);
					module(ModuleKind.PROVIDER, gear, chipset, Items.LAPIS_LAZULI, BuildCraftItems.GOLD_GEAR, BuildCraftSilicon.REDSTONE_GOLDEN_CHIPSET);
					Item terminus = LogisticsItems.module(ModuleKind.TERMINUS);
					make("logistics_module_terminus", terminus, 1, blank, new String[] { "CGD", "rBr", "DrC" }, 'C', Items.INK_SAC,
							'D', Items.DYE.purple(), 'G', BuildCraftItems.IRON_GEAR, 'r', Items.REDSTONE, 'B', blank);
					make("logistics_module_terminus_from_chipset", terminus, 1, blank, new String[] { " G ", "rBr", "CrD" }, 'C', Items.INK_SAC,
							'D', Items.DYE.purple(), 'G', BuildCraftSilicon.REDSTONE_IRON_CHIPSET, 'r', Items.REDSTONE, 'B', blank);
					Item extractor = LogisticsItems.module(ModuleKind.EXTRACTOR);
					Item mk2 = LogisticsItems.module(ModuleKind.EXTRACTOR_MK2);
					make("logistics_module_extractor_mk2", mk2, 1, extractor, new String[] { "U", "B" }, 'U', BuildCraftItems.GOLD_GEAR, 'B', extractor);
					make("logistics_module_extractor_mk2_from_chipset", mk2, 1, extractor, new String[] { "U", "B" }, 'U',
							BuildCraftSilicon.REDSTONE_GOLDEN_CHIPSET, 'B', extractor);
				}

				/** A module made around the blank one: with a gear ({@code gear} rows) or with a chipset ({@code chipset} rows). */
				private void module(ModuleKind kind, String[] gearRows, String[] chipsetRows, ItemLike dye, ItemLike gear, ItemLike chipset) {
					Item blank = LogisticsItems.module(ModuleKind.BLANK);
					Item result = LogisticsItems.module(kind);
					String id = kind.id();
					make(id, result, 1, blank, gearRows, 'C', dye, 'G', gear, 'r', Items.REDSTONE, 'B', blank);
					make(id + "_from_chipset", result, 1, blank, chipsetRows, 'C', dye, 'G', chipset, 'r', Items.REDSTONE, 'B', blank);
				}

				private ResourceKey<Recipe<?>> key(String id) {
					return ResourceKey.create(Registries.RECIPE, GoodOldTimes.id(id));
				}
			};
		}

		@Override
		public String getName() {
			return "Logistics Pipes recipes";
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
			generators.generateFlatItem(LogisticsItems.NETWORK_MONITOR, ModelTemplates.FLAT_ITEM);
			generators.generateFlatItem(LogisticsItems.REMOTE_ORDERER, ModelTemplates.FLAT_ITEM);
			for (ModuleKind kind : ModuleKind.values()) {
				generators.generateFlatItem(LogisticsItems.module(kind), ModelTemplates.FLAT_ITEM);
			}
		}

		@Override
		public String getName() {
			return "Logistics Pipes item models";
		}
	}
}
