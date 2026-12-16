package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** In-world checks of the shared core: the tin blocks, the tin generation, the creative tabs and the generated files. */
public class CoreGameTests {
	private static final String[] TIN_FEATURES = {"ore_tin", "ore_tin_large"};
	/** Side of the test box; the empty gametest structure is 8 x 8 x 8. */
	private static final int BOX = 8;
	private static final int TRIES = 20;
	private static final List<String> TAB_IDS = List.of("ironchests", "ic2", "advancedmachines", "compactsolars", "buildcraft_core",
			"buildcraft_builders", "buildcraft_energy", "buildcraft_factory", "buildcraft_transport", "buildcraft_silicon",
			"logisticspipes", "forestry", "redpower_core", "redpower_world", "redpower_lighting", "enderstorage", "portalgun",
			"musicbox");

	/** The tin ore resists like the game's iron ore (1.2.5 gave both 5, on the old scale). */
	@GameTest
	public void tinOreResistsLikeIronOre(GameTestHelper helper) {
		helper.assertValueEqual(Blocks.IRON_ORE.getExplosionResistance(), CoreBlocks.TIN_ORE.getExplosionResistance(), "explosion resistance");
		helper.assertValueEqual(Blocks.IRON_ORE.defaultDestroyTime(), CoreBlocks.TIN_ORE.defaultDestroyTime(), "hardness");
		helper.succeed();
	}

	/** The biome modifier puts both tin passes in an Overworld biome and in no End biome. */
	@GameTest
	public void plainsHasBothTinPassesAndTheEndNone(GameTestHelper helper) {
		RegistryAccess access = helper.getLevel().registryAccess();
		Biome plains = access.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS).value();
		Biome end = access.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.THE_END).value();
		for (String id : TIN_FEATURES) {
			PlacedFeature placed = access.lookupOrThrow(Registries.PLACED_FEATURE)
					.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, GoodOldTimes.id(id))).value();
			helper.assertTrue(plains.getGenerationSettings().hasFeature(placed), "plains lacks " + id);
			helper.assertFalse(end.getGenerationSettings().hasFeature(placed), "the end has " + id);
		}
		helper.succeed();
	}

	/** Each tin vein, placed in a box of stone, leaves tin ore within 20 tries. */
	@GameTest
	public void tinVeinsReplaceStone(GameTestHelper helper) {
		for (String id : TIN_FEATURES) {
			boolean found = false;
			for (int run = 0; run < TRIES && !found; run++) {
				found = placeIn(helper, id, Blocks.STONE) > 0;
			}
			helper.assertTrue(found, id + " left no tin ore in stone in " + TRIES + " tries");
		}
		fill(helper, Blocks.AIR);
		helper.succeed();
	}

	/** No tin vein replaces deepslate: tin has no deepslate variant. */
	@GameTest
	public void tinVeinsLeaveDeepslate(GameTestHelper helper) {
		for (String id : TIN_FEATURES) {
			for (int run = 0; run < TRIES; run++) {
				int tin = placeIn(helper, id, Blocks.DEEPSLATE);
				helper.assertValueEqual(0, tin, id + " tin ore in deepslate");
			}
		}
		fill(helper, Blocks.AIR);
		helper.succeed();
	}

	/** Each original mod or module has its creative tab, registered in the order of the enum. */
	@GameTest
	public void everyTabIsRegisteredInOrder(GameTestHelper helper) {
		List<String> ids = Arrays.stream(CoreCreativeTab.Tab.values()).map(tab -> CoreCreativeTab.key(tab).identifier().toString()).toList();
		helper.assertValueEqual(TAB_IDS.stream().map(id -> GoodOldTimes.id(id).toString()).toList(), ids, "tab ids");
		int previous = -1;
		for (CoreCreativeTab.Tab tab : CoreCreativeTab.Tab.values()) {
			CreativeModeTab registered = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CoreCreativeTab.key(tab));
			helper.assertTrue(registered != null, tab + " is not registered");
			int index = BuiltInRegistries.CREATIVE_MODE_TAB.getId(registered);
			helper.assertTrue(index > previous, tab + " is registered out of order");
			previous = index;
		}
		helper.succeed();
	}

	/** Every tab shows at least one item, and the single tab the whole mod once had is not registered. */
	@GameTest
	public void noTabIsEmptyAndTheOldOneIsGone(GameTestHelper helper) {
		for (CoreCreativeTab.Tab tab : CoreCreativeTab.Tab.values()) {
			helper.assertFalse(shown(helper, tab).isEmpty(), tab + " is empty");
		}
		helper.assertFalse(BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(GoodOldTimes.id("main")), "the old single tab is registered");
		helper.succeed();
	}

	/** A metal several original mods had is in the tab of each of them, and in no other mod's. */
	@GameTest
	public void sharedMetalsAreInEachOriginalModsTab(GameTestHelper helper) {
		assertOnlyIn(helper, CoreItems.TIN_ORE, CoreCreativeTab.Tab.IC2, CoreCreativeTab.Tab.FORESTRY, CoreCreativeTab.Tab.REDPOWER_WORLD);
		assertOnlyIn(helper, CoreItems.TIN_INGOT, CoreCreativeTab.Tab.IC2, CoreCreativeTab.Tab.FORESTRY, CoreCreativeTab.Tab.REDPOWER_CORE);
		assertOnlyIn(helper, CoreItems.TIN_BLOCK, CoreCreativeTab.Tab.IC2);
		assertOnlyIn(helper, CoreItems.BRONZE_INGOT, CoreCreativeTab.Tab.IC2, CoreCreativeTab.Tab.FORESTRY);
		assertOnlyIn(helper, CoreItems.SILVER_INGOT, CoreCreativeTab.Tab.REDPOWER_CORE);
		helper.succeed();
	}

	/** A block or item registered with {@code runDatagen} not run has no generated file, so no file-only test sees it. */
	@GameTest
	public void everyRegisteredBlockAndItemHasItsGeneratedFiles(GameTestHelper helper) {
		List<String> missing = new ArrayList<>(withoutGeneratedFile(BuiltInRegistries.BLOCK, "blockstates"));
		missing.addAll(withoutGeneratedFile(BuiltInRegistries.ITEM, "items"));
		helper.assertTrue(missing.isEmpty(), "no generated file, run runDatagen: " + missing);
		helper.succeed();
	}

	/** {@code <folder>/<path>} of each id of the mod in {@code registry} with no such file in the main mod's assets. */
	private static List<String> withoutGeneratedFile(Registry<?> registry, String folder) {
		return registry.keySet().stream().filter(id -> id.getNamespace().equals(GoodOldTimes.MOD_ID))
				.map(id -> folder + "/" + id.getPath())
				.filter(file -> GoodOldTimes.class.getResource("/assets/" + GoodOldTimes.MOD_ID + "/" + file + ".json") == null)
				.sorted().toList();
	}

	private static void assertOnlyIn(GameTestHelper helper, ItemLike metal, CoreCreativeTab.Tab... expected) {
		Item item = metal.asItem();
		List<CoreCreativeTab.Tab> found = Arrays.stream(CoreCreativeTab.Tab.values())
				.filter(tab -> shown(helper, tab).stream().anyMatch(stack -> stack.is(item))).toList();
		helper.assertValueEqual(List.of(expected), found, "tabs of " + item);
	}

	private static List<ItemStack> shown(GameTestHelper helper, CoreCreativeTab.Tab id) {
		CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CoreCreativeTab.key(id));
		tab.buildContents(new CreativeModeTab.ItemDisplayParameters(FeatureFlags.VANILLA_SET, false, helper.getLevel().registryAccess()));
		return List.copyOf(tab.getDisplayItems());
	}

	/** Fills the box with {@code base}, places feature {@code id} at its centre, counts the tin ore left in the box. */
	private static int placeIn(GameTestHelper helper, String id, Block base) {
		ServerLevel level = helper.getLevel();
		Feature feature = level.registryAccess().lookupOrThrow(Registries.FEATURE)
				.getOrThrow(ResourceKey.create(Registries.FEATURE, GoodOldTimes.id(id))).value();
		fill(helper, base);
		feature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), helper.absolutePos(new BlockPos(BOX / 2, BOX / 2, BOX / 2)));
		int tin = 0;
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, BOX - 1, BOX - 1, BOX - 1)) {
			if (helper.getBlockState(pos).is(CoreBlocks.TIN_ORE)) {
				tin++;
			}
		}
		return tin;
	}

	private static void fill(GameTestHelper helper, Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, BOX - 1, BOX - 1, BOX - 1)) {
			helper.setBlock(pos, block);
		}
	}
}
