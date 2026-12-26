package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.core.HandRefill;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the shared core: the tin blocks, the tin generation, the creative tabs, the generated files and the hand refill. */
public class CoreGameTests {
	private static final String[] TIN_FEATURES = {"ore_tin", "ore_tin_large"};
	/** Side of the test box; the empty gametest structure is 8 x 8 x 8. */
	private static final int BOX = 8;
	private static final int TRIES = 20;
	/** The hotbar column the hand refill tests use: not the first, so an index that forgets the column fails. */
	private static final int COLUMN = 4;
	/** Distance in slots from the hotbar to the three rows above it, nearest first. */
	private static final int[] ROWS = {27, 18, 9};
	/** Longer than eating a bread takes. */
	private static final int EATING_TICKS = 40;
	private static final List<String> TAB_IDS = List.of("ironchests", "ic2", "advancedmachines", "compactsolars", "buildcraft_core",
			"buildcraft_builders", "buildcraft_energy", "buildcraft_factory", "buildcraft_transport", "buildcraft_silicon",
			"logisticspipes", "forestry", "redpower_core", "redpower_world", "redpower_lighting", "redpower_wiring",
			"redpower_logic", "redpower_machine", "redpower_control", "wireless_redstone", "enderstorage", "portalgun",
			"musicbox", "equivalentexchange");
	/** The tabs that have no item yet. The first item of each tab removes its line, and the set goes with the last one. */
	private static final Set<CoreCreativeTab.Tab> TABS_STILL_TO_BE_FILLED = Set.of(
			CoreCreativeTab.Tab.REDPOWER_MACHINE,
			CoreCreativeTab.Tab.REDPOWER_CONTROL);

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

	/**
	 * Every tab shows at least one item, but for those still to be filled, which show none; the single tab the
	 * whole mod once had is not registered.
	 */
	@GameTest
	public void noTabIsEmptyAndTheOldOneIsGone(GameTestHelper helper) {
		for (CoreCreativeTab.Tab tab : CoreCreativeTab.Tab.values()) {
			if (TABS_STILL_TO_BE_FILLED.contains(tab)) {
				helper.assertTrue(shown(helper, tab).isEmpty(), tab + " has items: remove it from the tabs still to be filled");
			} else {
				helper.assertFalse(shown(helper, tab).isEmpty(), tab + " is empty");
			}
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

	/** The last block placed: the stack just above comes to the hand and the two rows above it come down. */
	@GameTest
	public void lastBlockPlacedIsRefilledFromTheColumn(GameTestHelper helper) {
		BlockPos floor = new BlockPos(3, 1, 3);
		helper.setBlock(floor, Blocks.STONE);
		withPlayer(helper, player -> {
			column(player, new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COBBLESTONE, 5), new ItemStack(Items.COBBLESTONE, 6),
					new ItemStack(Items.COBBLESTONE, 7));
			useOn(helper, player, floor);
			helper.assertBlockPresent(Blocks.COBBLESTONE, floor.above());
			assertColumn(helper, player, new ItemStack(Items.COBBLESTONE, 5), new ItemStack(Items.COBBLESTONE, 6),
					new ItemStack(Items.COBBLESTONE, 7), ItemStack.EMPTY);
		});
	}

	/** A pickaxe that breaks on a block is replaced by the worn one above, wear kept. */
	@GameTest
	public void brokenToolIsRefilledIgnoringWear(GameTestHelper helper) {
		BlockPos stone = new BlockPos(3, 1, 3);
		helper.setBlock(stone, Blocks.STONE);
		withPlayer(helper, player -> {
			ItemStack last = worn(Items.IRON_PICKAXE, new ItemStack(Items.IRON_PICKAXE).getMaxDamage() - 1);
			column(player, last, worn(Items.IRON_PICKAXE, 10), worn(Items.IRON_PICKAXE, 20), ItemStack.EMPTY);
			helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(stone)), "the stone was not mined");
			assertColumn(helper, player, worn(Items.IRON_PICKAXE, 10), worn(Items.IRON_PICKAXE, 20), ItemStack.EMPTY, ItemStack.EMPTY);
		});
	}

	/** The last item used in the air. */
	@GameTest
	public void lastSnowballThrownIsRefilled(GameTestHelper helper) {
		withPlayer(helper, player -> {
			column(player, new ItemStack(Items.SNOWBALL), new ItemStack(Items.SNOWBALL, 5), ItemStack.EMPTY, ItemStack.EMPTY);
			use(helper, player);
			assertColumn(helper, player, new ItemStack(Items.SNOWBALL, 5), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
		});
	}

	/**
	 * A chestplate put on by a right-click leaves the hand empty without being spent: the one above
	 * stays in its row. The player of {@link #withPlayer} answers that it is in creative mode, where
	 * the hand keeps the armour, so this one is made in survival.
	 */
	@GameTest
	public void equippingArmourDoesNotPullTheSpareDown(GameTestHelper helper) {
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
		player.getInventory().setSelectedSlot(COLUMN);
		ItemStack chestplate = new ItemStack(Items.IRON_CHESTPLATE);
		column(player, chestplate.copy(), chestplate, ItemStack.EMPTY, ItemStack.EMPTY);
		use(helper, player);
		assertStack(helper, chestplate, player.getItemBySlot(EquipmentSlot.CHEST), "chest");
		assertColumn(helper, player, ItemStack.EMPTY, chestplate, ItemStack.EMPTY, ItemStack.EMPTY);
		helper.succeed();
	}

	/** A different item in a row stops the rows above it; in the nearest row, it stops everything. */
	@GameTest
	public void refillStopsAtADifferentItem(GameTestHelper helper) {
		withPlayer(helper, player -> {
			column(player, new ItemStack(Items.SNOWBALL), new ItemStack(Items.SNOWBALL, 5), new ItemStack(Items.DIRT), new ItemStack(Items.SNOWBALL, 7));
			use(helper, player);
			assertColumn(helper, player, new ItemStack(Items.SNOWBALL, 5), ItemStack.EMPTY, new ItemStack(Items.DIRT), new ItemStack(Items.SNOWBALL, 7));

			column(player, new ItemStack(Items.SNOWBALL), new ItemStack(Items.DIRT), new ItemStack(Items.SNOWBALL, 6), new ItemStack(Items.SNOWBALL, 7));
			use(helper, player);
			assertColumn(helper, player, ItemStack.EMPTY, new ItemStack(Items.DIRT), new ItemStack(Items.SNOWBALL, 6), new ItemStack(Items.SNOWBALL, 7));
		});
	}

	/** Eating ends after the use, outside the refill: the last bread leaves the hand empty. */
	@GameTest
	public void eatingTheLastBreadDoesNotRefill(GameTestHelper helper) {
		withPlayer(helper, player -> {
			player.getFoodData().setFoodLevel(5);
			column(player, new ItemStack(Items.BREAD), new ItemStack(Items.BREAD, 5), ItemStack.EMPTY, ItemStack.EMPTY);
			use(helper, player);
			helper.assertTrue(player.isUsingItem(), "the player is not eating");
			for (int tick = 0; tick < EATING_TICKS && player.isUsingItem(); tick++) {
				player.doTick();
			}
			helper.assertTrue(player.getFoodData().getFoodLevel() > 5, "the bread was not eaten");
			assertColumn(helper, player, ItemStack.EMPTY, new ItemStack(Items.BREAD, 5), ItemStack.EMPTY, ItemStack.EMPTY);
		});
	}

	/** Another kind of the same item is another item: the last splash potion thrown leaves it above. */
	@GameTest
	public void variantIsNotMixed(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack healing = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HEALING);
			ItemStack harming = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HARMING);
			column(player, healing.copy(), harming, ItemStack.EMPTY, ItemStack.EMPTY);
			use(helper, player);
			assertColumn(helper, player, ItemStack.EMPTY, harming, ItemStack.EMPTY, ItemStack.EMPTY);

			column(player, healing.copy(), healing, ItemStack.EMPTY, ItemStack.EMPTY);
			use(helper, player);
			assertColumn(helper, player, healing, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
		});
	}

	/** The cow takes the wheat itself, so the hand stays empty. */
	@GameTest
	public void feedingTheLastWheatDoesNotRefill(GameTestHelper helper) {
		withPlayer(helper, player -> {
			column(player, new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT, 5), ItemStack.EMPTY, ItemStack.EMPTY);
			player.interactOn(helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 1, 3)), InteractionHand.MAIN_HAND, Vec3.ZERO);
			assertColumn(helper, player, ItemStack.EMPTY, new ItemStack(Items.WHEAT, 5), ItemStack.EMPTY, ItemStack.EMPTY);
		});
	}

	/** The composter takes the item itself, so the hand stays empty. */
	@GameTest
	public void lastItemTakenByABlockDoesNotRefill(GameTestHelper helper) {
		BlockPos composter = new BlockPos(3, 1, 3);
		helper.setBlock(composter, Blocks.COMPOSTER);
		withPlayer(helper, player -> {
			column(player, new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT, 5), ItemStack.EMPTY, ItemStack.EMPTY);
			useOn(helper, player, composter);
			assertColumn(helper, player, ItemStack.EMPTY, new ItemStack(Items.WHEAT, 5), ItemStack.EMPTY, ItemStack.EMPTY);
		});
	}

	/** The last dye on a sheep and the last saddle on a pig, the two items of 1.2.5 used on a creature. */
	@GameTest
	public void lastItemUsedOnACreatureIsRefilled(GameTestHelper helper) {
		withPlayer(helper, player -> {
			Item red = Items.DYE.red();
			Sheep sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, new BlockPos(3, 1, 3));
			sheep.setColor(DyeColor.WHITE);
			column(player, new ItemStack(red), new ItemStack(red, 5), ItemStack.EMPTY, ItemStack.EMPTY);
			player.interactOn(sheep, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertValueEqual(DyeColor.RED, sheep.getColor(), "colour of the sheep");
			assertColumn(helper, player, new ItemStack(red, 5), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);

			column(player, new ItemStack(Items.SADDLE), new ItemStack(Items.SADDLE), ItemStack.EMPTY, ItemStack.EMPTY);
			player.interactOn(helper.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(5, 1, 5)), InteractionHand.MAIN_HAND, Vec3.ZERO);
			assertColumn(helper, player, new ItemStack(Items.SADDLE), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
		});
	}

	/** Creative mode spends nothing: the last block placed and the last dye on a sheep move no stack. */
	@GameTest
	public void creativeModeMovesNothing(GameTestHelper helper) {
		BlockPos floor = new BlockPos(5, 1, 5);
		helper.setBlock(floor, Blocks.STONE);
		withPlayer(helper, player -> {
			player.setGameMode(GameType.CREATIVE);
			ItemStack stone = new ItemStack(Items.COBBLESTONE);
			column(player, stone.copy(), new ItemStack(Items.COBBLESTONE, 5), new ItemStack(Items.COBBLESTONE, 6), new ItemStack(Items.COBBLESTONE, 7));
			useOn(helper, player, floor);
			helper.assertBlockPresent(Blocks.COBBLESTONE, floor.above());
			assertColumn(helper, player, stone, new ItemStack(Items.COBBLESTONE, 5), new ItemStack(Items.COBBLESTONE, 6), new ItemStack(Items.COBBLESTONE, 7));

			Item red = Items.DYE.red();
			Sheep sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, new BlockPos(3, 1, 3));
			sheep.setColor(DyeColor.WHITE);
			column(player, new ItemStack(red), new ItemStack(red, 5), new ItemStack(red, 6), new ItemStack(red, 7));
			player.interactOn(sheep, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertValueEqual(DyeColor.RED, sheep.getColor(), "colour of the sheep");
			assertColumn(helper, player, new ItemStack(red), new ItemStack(red, 5), new ItemStack(red, 6), new ItemStack(red, 7));
		});
	}

	/** A sword that breaks in an attack is replaced, and what the off hand holds stays there. */
	@GameTest
	public void weaponBrokenInAnAttackKeepsTheOffHand(GameTestHelper helper) {
		withPlayer(helper, player -> {
			ItemStack last = worn(Items.IRON_SWORD, new ItemStack(Items.IRON_SWORD).getMaxDamage() - 1);
			column(player, last, worn(Items.IRON_SWORD, 10), ItemStack.EMPTY, ItemStack.EMPTY);
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH, 3));
			player.attack(helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 1, 3)));
			assertColumn(helper, player, worn(Items.IRON_SWORD, 10), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
			assertStack(helper, new ItemStack(Items.TORCH, 3), player.getOffhandItem(), "off hand");
		});
	}

	/** A held refill waits for the method's return, happens even when it throws, and holds nothing after. */
	@GameTest
	public void heldRefillIsReleasedWhenTheMethodThrows(GameTestHelper helper) {
		withPlayer(helper, player -> {
			column(player, new ItemStack(Items.SNOWBALL), new ItemStack(Items.SNOWBALL, 5), ItemStack.EMPTY, ItemStack.EMPTY);
			boolean thrown = false;
			try {
				HandRefill.holding(player, () -> {
					HandRefill.watching(player, () -> {
						player.getMainHandItem().shrink(1);
						return null;
					});
					helper.assertTrue(player.getMainHandItem().isEmpty(), "refilled before the method returned");
					throw new IllegalStateException("planted");
				});
			} catch (IllegalStateException expected) {
				thrown = true;
			}
			helper.assertTrue(thrown, "the exception was swallowed");
			assertColumn(helper, player, new ItemStack(Items.SNOWBALL, 5), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);

			column(player, new ItemStack(Items.SNOWBALL), new ItemStack(Items.SNOWBALL, 6), ItemStack.EMPTY, ItemStack.EMPTY);
			HandRefill.watching(player, () -> {
				player.getMainHandItem().shrink(1);
				return null;
			});
			assertColumn(helper, player, new ItemStack(Items.SNOWBALL, 6), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
		});
	}

	/** Runs {@code test} with a survival player standing in the structure, taken out of the game at the end. */
	private static void withPlayer(GameTestHelper helper, Consumer<ServerPlayer> test) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setGameMode(GameType.SURVIVAL);
			player.snapTo(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
			player.getInventory().setSelectedSlot(COLUMN);
			test.accept(player);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** Puts a stack in the hand and one in each row above it, nearest first. */
	private static void column(ServerPlayer player, ItemStack hand, ItemStack... above) {
		Inventory inventory = player.getInventory();
		inventory.setItem(COLUMN, hand);
		for (int row = 0; row < ROWS.length; row++) {
			inventory.setItem(COLUMN + ROWS[row], above[row].copy());
		}
	}

	private static void assertColumn(GameTestHelper helper, ServerPlayer player, ItemStack hand, ItemStack... above) {
		assertStack(helper, hand, player.getMainHandItem(), "hand");
		for (int row = 0; row < ROWS.length; row++) {
			assertStack(helper, above[row], player.getInventory().getItem(COLUMN + ROWS[row]), "row " + (row + 1) + " above the hand");
		}
	}

	private static void assertStack(GameTestHelper helper, ItemStack expected, ItemStack found, String where) {
		helper.assertTrue(ItemStack.matches(expected, found), where + ": expected " + expected + ", found " + found);
	}

	private static ItemStack worn(Item item, int damage) {
		ItemStack stack = new ItemStack(item);
		stack.setDamageValue(damage);
		return stack;
	}

	/** The server's handling of a right-click in the air. */
	private static void use(GameTestHelper helper, ServerPlayer player) {
		player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
	}

	/** The server's handling of a right-click on the top face of the block at {@code pos}. */
	private static void useOn(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		BlockPos absolute = helper.absolutePos(pos);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(absolute).add(0.0, 0.5, 0.0), Direction.UP, absolute, false));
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
