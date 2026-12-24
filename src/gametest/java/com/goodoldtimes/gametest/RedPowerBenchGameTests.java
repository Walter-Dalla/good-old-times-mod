package com.goodoldtimes.gametest;

import java.util.List;
import java.util.function.BiConsumer;

import com.goodoldtimes.redpower.CraftToolItem;
import com.goodoldtimes.redpower.ProjectTableBlock;
import com.goodoldtimes.redpower.ProjectTableBlockEntity;
import com.goodoldtimes.redpower.ProjectTableMenu;
import com.goodoldtimes.redpower.RedPowerBench;
import com.goodoldtimes.redpower.RedPowerPaint;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the project table, with recipes of the game. */
public class RedPowerBenchGameTests {
	private static final BlockPos TABLE = new BlockPos(3, 3, 3);
	private static final int STOCK = ProjectTableBlockEntity.STOCK_FIRST;
	/** Two moves of a hopper, with room to spare. */
	private static final int HOPPER_TICKS = 20;

	/** The front looks at the player who places it, whichever way he looks. */
	@GameTest
	public void theFrontFacesThePlacer(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(TABLE.below(), Blocks.STONE);
		for (Direction looking : Direction.Plane.HORIZONTAL) {
			helper.setBlock(TABLE, Blocks.AIR);
			player.setYRot(looking.toYRot());
			helper.placeAt(player, new ItemStack(RedPowerBench.PROJECT_TABLE_ITEM), TABLE.below(), Direction.UP);
			helper.assertBlockProperty(TABLE, ProjectTableBlock.FACING, looking.getOpposite());
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aHopperAboveFillsOnlyTheStock(GameTestHelper helper) {
		ProjectTableBlockEntity table = table(helper);
		table.setItem(0, new ItemStack(Items.COAL));
		HopperBlockEntity hopper = hopper(helper, TABLE.above(), new ItemStack(Items.COAL, 2));
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			helper.assertTrue(hopper.isEmpty(), "the hopper keeps " + hopper.getItem(0));
			assertHolds(helper, table, 0, Items.COAL, 1);
			assertHolds(helper, table, STOCK, Items.COAL, 2);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 60)
	public void aHopperBelowPullsOnlyFromTheStock(GameTestHelper helper) {
		ProjectTableBlockEntity table = table(helper);
		table.setItem(0, new ItemStack(Items.COAL, 5));
		table.setItem(STOCK + 17, new ItemStack(Items.DIRT, 2));
		HopperBlockEntity hopper = hopper(helper, TABLE.below(), ItemStack.EMPTY);
		helper.runAfterDelay(2 * HOPPER_TICKS, () -> {
			helper.assertValueEqual(2, hopper.getItem(0).getCount(), "dirt in the hopper");
			helper.assertTrue(hopper.getItem(0).is(Items.DIRT) && hopper.getItem(1).isEmpty(), "the hopper took from the grid");
			assertHolds(helper, table, 0, Items.COAL, 5);
			helper.succeed();
		});
	}

	/** What a pipe does: every side gives and takes the stock, never the grid. */
	@GameTest
	public void everySideShowsOnlyTheStock(GameTestHelper helper) {
		ProjectTableBlockEntity table = table(helper);
		for (Direction side : Direction.values()) {
			table.clearContent();
			table.setItem(4, new ItemStack(Items.COAL, 5));
			table.setItem(STOCK, new ItemStack(Items.DIRT, 5));
			Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(TABLE), side);
			helper.assertTrue(storage != null, "no item storage on " + side);
			try (Transaction transaction = Transaction.openOuter()) {
				helper.assertValueEqual(0L, storage.extract(ItemVariant.of(Items.COAL), 5, transaction), "coal pulled from " + side);
				helper.assertValueEqual(5L, storage.extract(ItemVariant.of(Items.DIRT), 64, transaction), "dirt pulled from " + side);
				helper.assertValueEqual(18L * 64, storage.insert(ItemVariant.of(Items.COAL), 27 * 64, transaction), "coal pushed into " + side);
				transaction.commit();
			}
			assertHolds(helper, table, 4, Items.COAL, 5);
			helper.assertTrue(table.getItem(0).isEmpty(), "the grid got " + table.getItem(0));
		}
		helper.succeed();
	}

	@GameTest
	public void breakingDropsTheGridAndTheStock(GameTestHelper helper) {
		ProjectTableBlockEntity table = table(helper);
		table.setItem(0, new ItemStack(Items.COAL, 3));
		table.setItem(8, new ItemStack(Items.DIRT));
		table.setItem(STOCK, new ItemStack(Items.GRAVEL, 7));
		table.setItem(STOCK + 17, new ItemStack(Items.FLINT, 9));
		BlockPos at = helper.absolutePos(TABLE);
		helper.getLevel().destroyBlock(at, true);
		List<ItemEntity> fallen = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2.0));
		helper.assertValueEqual(3, count(fallen, Items.COAL), "coal dropped");
		helper.assertValueEqual(1, count(fallen, Items.DIRT), "dirt dropped");
		helper.assertValueEqual(7, count(fallen, Items.GRAVEL), "gravel dropped");
		helper.assertValueEqual(9, count(fallen, Items.FLINT), "flint dropped");
		helper.assertValueEqual(1, count(fallen, RedPowerBench.PROJECT_TABLE_ITEM), "tables dropped");
		helper.succeed();
	}

	@GameTest
	public void saveAndLoadKeepsTheTwentySevenSlots(GameTestHelper helper) {
		ProjectTableBlockEntity table = table(helper);
		for (int slot = 0; slot < ProjectTableBlockEntity.SLOTS; slot++) {
			table.setItem(slot, new ItemStack(Items.COAL, slot + 1));
		}
		ProjectTableBlockEntity loaded = reloaded(helper, table);
		for (int slot = 0; slot < ProjectTableBlockEntity.SLOTS; slot++) {
			assertHolds(helper, loaded, slot, Items.COAL, slot + 1);
		}
		helper.succeed();
	}

	@GameTest
	public void aCraftIsRefilledFromTheStock(GameTestHelper helper) {
		ProjectTableBlockEntity table = sticks(helper, 1);
		table.setItem(STOCK + 3, new ItemStack(Items.OAK_PLANKS, 5));
		withMenu(helper, table, (player, menu) -> {
			take(menu, player);
			helper.assertTrue(menu.getCarried().is(Items.STICK) && menu.getCarried().getCount() == 4, "made " + menu.getCarried());
			assertHolds(helper, table, 0, Items.OAK_PLANKS, 1);
			assertHolds(helper, table, 3, Items.OAK_PLANKS, 1);
			assertHolds(helper, table, STOCK + 3, Items.OAK_PLANKS, 3);
			helper.assertTrue(result(menu).is(Items.STICK), "the refilled grid shows " + result(menu));
		});
		helper.succeed();
	}

	/** The stock covers one of the two slots only: it stays where it is and the grid ends empty. */
	@GameTest
	public void theLastUseEmptiesTheGrid(GameTestHelper helper) {
		ProjectTableBlockEntity table = sticks(helper, 1);
		table.setItem(STOCK, new ItemStack(Items.OAK_PLANKS));
		withMenu(helper, table, (player, menu) -> {
			take(menu, player);
			helper.assertValueEqual(4, menu.getCarried().getCount(), "sticks made");
			assertGridIsEmpty(helper, table);
			assertHolds(helper, table, STOCK, Items.OAK_PLANKS, 1);
			helper.assertTrue(result(menu).isEmpty(), "the empty grid shows " + result(menu));
		});
		helper.succeed();
	}

	/** No milk is left in the stock, but only what stacks makes the last use: the rest is refilled. */
	@GameTest
	public void whatDoesNotStackIsNeverTheLastUse(GameTestHelper helper) {
		ProjectTableBlockEntity table = cake(helper);
		withMenu(helper, table, (player, menu) -> {
			take(menu, player);
			helper.assertTrue(menu.getCarried().is(Items.CAKE), "made " + menu.getCarried());
			assertHolds(helper, table, 3, Items.SUGAR, 1);
			assertHolds(helper, table, 8, Items.WHEAT, 1);
			helper.assertTrue(table.getItem(0).isEmpty(), "the milk's slot holds " + table.getItem(0));
		});
		helper.succeed();
	}

	@GameTest
	public void anEmptyBucketGoesToThePlayerAndTheSlotIsRefilled(GameTestHelper helper) {
		ProjectTableBlockEntity table = cake(helper);
		fillMilk(table);
		withMenu(helper, table, (player, menu) -> {
			take(menu, player);
			helper.assertValueEqual(3, player.getInventory().countItem(Items.BUCKET), "buckets of the player");
			for (int slot = 0; slot < 3; slot++) {
				assertHolds(helper, table, slot, Items.MILK_BUCKET, 1);
				helper.assertTrue(table.getItem(STOCK + 9 + slot).isEmpty(), "the stock holds " + table.getItem(STOCK + 9 + slot));
			}
		});
		helper.succeed();
	}

	@GameTest
	public void withAFullInventoryTheBucketSwapsWithTheStock(GameTestHelper helper) {
		ProjectTableBlockEntity table = cake(helper);
		fillMilk(table);
		withMenu(helper, table, (player, menu) -> {
			fillInventory(player);
			take(menu, player);
			helper.assertTrue(menu.getCarried().is(Items.CAKE), "made " + menu.getCarried());
			helper.assertValueEqual(0, player.getInventory().countItem(Items.BUCKET), "buckets of the player");
			for (int slot = 0; slot < 3; slot++) {
				assertHolds(helper, table, slot, Items.MILK_BUCKET, 1);
				assertHolds(helper, table, STOCK + 9 + slot, Items.BUCKET, 1);
			}
		});
		helper.succeed();
	}

	/** The slot still has a bottle of honey and the player has no room: the empty bottle falls. */
	@GameTest
	public void aContainerWithNowhereToGoFalls(GameTestHelper helper) {
		ProjectTableBlockEntity table = table(helper);
		table.setItem(4, new ItemStack(Items.HONEY_BOTTLE, 2));
		withMenu(helper, table, (player, menu) -> {
			fillInventory(player);
			take(menu, player);
			helper.assertTrue(menu.getCarried().is(Items.SUGAR), "made " + menu.getCarried());
			assertHolds(helper, table, 4, Items.HONEY_BOTTLE, 1);
			helper.assertValueEqual(1, count(helper.getEntities(EntityTypes.ITEM), Items.GLASS_BOTTLE), "bottles on the ground");
			helper.assertValueEqual(0, player.getInventory().countItem(Items.GLASS_BOTTLE), "bottles of the player");
		});
		helper.succeed();
	}

	/** The worn drawplate stays in its slot; the new one of the stock does not take its place. */
	@GameTest
	public void aToolThatWearsStaysInItsSlot(GameTestHelper helper) {
		ProjectTableBlockEntity table = table(helper);
		table.setItem(4, new ItemStack(RedPowerPaint.DIAMOND_DRAWPLATE));
		table.setItem(5, new ItemStack(Items.COPPER_INGOT));
		table.setItem(STOCK, new ItemStack(RedPowerPaint.DIAMOND_DRAWPLATE));
		table.setItem(STOCK + 1, new ItemStack(Items.COPPER_INGOT, 3));
		withMenu(helper, table, (player, menu) -> {
			take(menu, player);
			helper.assertFalse(menu.getCarried().isEmpty(), "nothing was made");
			assertHolds(helper, table, 4, RedPowerPaint.DIAMOND_DRAWPLATE, 1);
			helper.assertValueEqual(1, CraftToolItem.damage(table.getItem(4)), "uses spent of the drawplate");
			assertHolds(helper, table, 5, Items.COPPER_INGOT, 1);
			assertHolds(helper, table, STOCK, RedPowerPaint.DIAMOND_DRAWPLATE, 1);
			assertHolds(helper, table, STOCK + 1, Items.COPPER_INGOT, 2);
			helper.assertValueEqual(0, player.getInventory().countItem(RedPowerPaint.DIAMOND_DRAWPLATE), "drawplates of the player");
		});
		helper.succeed();
	}

	/** Three of each: two crafts, into the first inventory slot, and one of each stays. */
	@GameTest
	public void shiftCraftLeavesThePatternInTheGrid(GameTestHelper helper) {
		ProjectTableBlockEntity table = sticks(helper, 3);
		withMenu(helper, table, (player, menu) -> {
			shiftClick(menu, player, ProjectTableMenu.RESULT_SLOT);
			helper.assertValueEqual(8, player.getInventory().getItem(9).getCount(), "sticks in the first inventory slot");
			helper.assertValueEqual(8, player.getInventory().countItem(Items.STICK), "sticks of the player");
			assertHolds(helper, table, 0, Items.OAK_PLANKS, 1);
			assertHolds(helper, table, 3, Items.OAK_PLANKS, 1);
			helper.assertTrue(result(menu).is(Items.STICK), "the pattern shows " + result(menu));
			// The next one is the last use: it crafts once and empties the grid.
			shiftClick(menu, player, ProjectTableMenu.RESULT_SLOT);
			helper.assertValueEqual(12, player.getInventory().countItem(Items.STICK), "sticks after the last use");
			assertGridIsEmpty(helper, table);
		});
		helper.succeed();
	}

	@GameTest
	public void shiftCraftStopsAtOneStack(GameTestHelper helper) {
		ProjectTableBlockEntity table = sticks(helper, 64);
		withMenu(helper, table, (player, menu) -> {
			shiftClick(menu, player, ProjectTableMenu.RESULT_SLOT);
			helper.assertValueEqual(64, player.getInventory().countItem(Items.STICK), "sticks of the player");
			assertHolds(helper, table, 0, Items.OAK_PLANKS, 48);
			assertHolds(helper, table, 3, Items.OAK_PLANKS, 48);
		});
		helper.succeed();
	}

	/** The drop-all key repeats the craft as a shift-click does: it stops before the last use and at one stack. */
	@GameTest
	public void droppingTheWholeResultStopsWhereShiftCraftStops(GameTestHelper helper) {
		ProjectTableBlockEntity table = sticks(helper, 1);
		table.setItem(STOCK, new ItemStack(Items.OAK_PLANKS, 8));
		withMenu(helper, table, (player, menu) -> {
			menu.clicked(ProjectTableMenu.RESULT_SLOT, 1, ContainerInput.THROW, player);
			helper.assertValueEqual(16, count(helper.getEntities(EntityTypes.ITEM), Items.STICK), "sticks thrown until the stock ends");
			assertHolds(helper, table, 0, Items.OAK_PLANKS, 1);
			assertHolds(helper, table, 3, Items.OAK_PLANKS, 1);
			helper.assertTrue(table.getItem(STOCK).isEmpty(), "the stock keeps " + table.getItem(STOCK));
			helper.killAllEntitiesOfClass(ItemEntity.class);
			table.setItem(0, new ItemStack(Items.OAK_PLANKS, 64));
			table.setItem(3, new ItemStack(Items.OAK_PLANKS, 64));
			menu.clicked(ProjectTableMenu.RESULT_SLOT, 1, ContainerInput.THROW, player);
			helper.assertValueEqual(64, count(helper.getEntities(EntityTypes.ITEM), Items.STICK), "sticks thrown from full slots");
			assertHolds(helper, table, 0, Items.OAK_PLANKS, 48);
			helper.assertValueEqual(0, player.getInventory().countItem(Items.STICK), "sticks of the player");
			// Without the control key, one craft.
			menu.clicked(ProjectTableMenu.RESULT_SLOT, 0, ContainerInput.THROW, player);
			assertHolds(helper, table, 0, Items.OAK_PLANKS, 47);
		});
		helper.succeed();
	}

	/** With room for three sticks nothing is made; with room for five, one craft. */
	@GameTest
	public void shiftCraftStopsWhenTheResultDoesNotFit(GameTestHelper helper) {
		ProjectTableBlockEntity table = sticks(helper, 9);
		withMenu(helper, table, (player, menu) -> {
			fillInventory(player);
			player.getInventory().setItem(20, new ItemStack(Items.STICK, 61));
			shiftClick(menu, player, ProjectTableMenu.RESULT_SLOT);
			helper.assertValueEqual(61, player.getInventory().countItem(Items.STICK), "sticks without room");
			assertHolds(helper, table, 0, Items.OAK_PLANKS, 9);
			player.getInventory().setItem(20, new ItemStack(Items.STICK, 59));
			shiftClick(menu, player, ProjectTableMenu.RESULT_SLOT);
			helper.assertValueEqual(63, player.getInventory().countItem(Items.STICK), "sticks with room for one craft");
			assertHolds(helper, table, 0, Items.OAK_PLANKS, 8);
		});
		helper.succeed();
	}

	/** The grid and the player's items go to the stock, never to the grid; the stock to the end of the hotbar. */
	@GameTest
	public void shiftClickMovesThroughTheStock(GameTestHelper helper) {
		ProjectTableBlockEntity table = table(helper);
		table.setItem(2, new ItemStack(Items.COAL, 3));
		withMenu(helper, table, (player, menu) -> {
			shiftClick(menu, player, 2);
			assertHolds(helper, table, STOCK, Items.COAL, 3);
			player.getInventory().setItem(9, new ItemStack(Items.DIRT, 4));
			shiftClick(menu, player, ProjectTableMenu.INVENTORY_FIRST);
			assertHolds(helper, table, STOCK + 1, Items.DIRT, 4);
			assertGridIsEmpty(helper, table);
			shiftClick(menu, player, ProjectTableMenu.STOCK_FIRST);
			helper.assertTrue(table.getItem(STOCK).isEmpty(), "the stock keeps " + table.getItem(STOCK));
			helper.assertValueEqual(3, player.getInventory().getItem(8).getCount(), "coal in the last hotbar slot");
		});
		helper.succeed();
	}

	/** Sneaking, the table does not open and the block in the hand is placed; standing, it opens and nothing is placed. */
	@GameTest
	public void sneakingUsesTheItemInTheHandInstead(GameTestHelper helper) {
		ProjectTableBlockEntity table = table(helper);
		withMenu(helper, table, (player, menu) -> {
			player.closeContainer();
			player.setShiftKeyDown(true);
			click(helper, player);
			helper.assertTrue(player.containerMenu == player.inventoryMenu, "sneaking with an empty hand opened the table");
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 2));
			click(helper, player);
			helper.assertTrue(player.containerMenu == player.inventoryMenu, "sneaking with a block opened the table");
			helper.assertBlockPresent(Blocks.STONE, TABLE.above());
			helper.setBlock(TABLE.above(), Blocks.AIR);
			player.setShiftKeyDown(false);
			click(helper, player);
			helper.assertTrue(player.containerMenu instanceof ProjectTableMenu, "standing, the table did not open");
			helper.assertBlockPresent(Blocks.AIR, TABLE.above());
		});
		helper.succeed();
	}

	/** Two players at one table: what one takes from the grid the other can no longer craft. */
	@GameTest
	public void theResultFollowsAGridChangedByAnother(GameTestHelper helper) {
		ProjectTableBlockEntity table = sticks(helper, 1);
		withMenu(helper, table, (player, menu) -> {
			helper.assertTrue(result(menu).is(Items.STICK), "the grid shows " + result(menu));
			table.setItem(0, ItemStack.EMPTY);
			table.setItem(3, ItemStack.EMPTY);
			take(menu, player);
			helper.assertTrue(menu.getCarried().isEmpty(), "an empty grid made " + menu.getCarried());
		});
		helper.succeed();
	}

	@GameTest
	public void theGridSurvivesClosingTheScreenAndAReload(GameTestHelper helper) {
		ProjectTableBlockEntity table = sticks(helper, 2);
		withMenu(helper, table, (player, menu) -> {
			player.closeContainer();
			helper.assertValueEqual(0, player.getInventory().countItem(Items.OAK_PLANKS), "planks given back to the player");
		});
		assertHolds(helper, table, 0, Items.OAK_PLANKS, 2);
		ProjectTableBlockEntity loaded = reloaded(helper, table);
		assertHolds(helper, loaded, 0, Items.OAK_PLANKS, 2);
		assertHolds(helper, loaded, 3, Items.OAK_PLANKS, 2);
		withMenu(helper, table, (player, menu) ->
				helper.assertTrue(result(menu).is(Items.STICK), "the reopened screen shows " + result(menu)));
		helper.succeed();
	}

	/** The table keeps its items; what the cursor held falls, once. */
	@GameTest
	public void leavingTheServerLosesNothing(GameTestHelper helper) {
		ProjectTableBlockEntity table = sticks(helper, 2);
		table.setItem(STOCK, new ItemStack(Items.DIRT, 7));
		withMenu(helper, table, (player, menu) -> {
			menu.setCarried(new ItemStack(Items.COAL, 5));
			player.disconnect();
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.assertTrue(player.containerMenu == player.inventoryMenu, "the screen did not close");
		});
		assertHolds(helper, table, 0, Items.OAK_PLANKS, 2);
		assertHolds(helper, table, 3, Items.OAK_PLANKS, 2);
		assertHolds(helper, table, STOCK, Items.DIRT, 7);
		helper.assertValueEqual(5, count(helper.getEntities(EntityTypes.ITEM), Items.COAL), "coal on the ground");
		helper.succeed();
	}

	/** A table with the pattern of sticks, {@code each} planks in both slots. */
	private static ProjectTableBlockEntity sticks(GameTestHelper helper, int each) {
		ProjectTableBlockEntity table = table(helper);
		table.setItem(0, new ItemStack(Items.OAK_PLANKS, each));
		table.setItem(3, new ItemStack(Items.OAK_PLANKS, each));
		return table;
	}

	/** A table with the pattern of a cake, one of each, and in the stock enough of all but the milk. */
	private static ProjectTableBlockEntity cake(GameTestHelper helper) {
		ProjectTableBlockEntity table = table(helper);
		Item[] pattern = {Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET, Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT};
		for (int slot = 0; slot < pattern.length; slot++) {
			table.setItem(slot, new ItemStack(pattern[slot]));
		}
		table.setItem(STOCK, new ItemStack(Items.SUGAR, 2));
		table.setItem(STOCK + 1, new ItemStack(Items.EGG));
		table.setItem(STOCK + 2, new ItemStack(Items.WHEAT, 3));
		return table;
	}

	/** Three full buckets at the start of the second row of the stock. */
	private static void fillMilk(ProjectTableBlockEntity table) {
		for (int slot = 0; slot < 3; slot++) {
			table.setItem(STOCK + 9 + slot, new ItemStack(Items.MILK_BUCKET));
		}
	}

	private static void fillInventory(ServerPlayer player) {
		for (int slot = 0; slot < 36; slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
		}
	}

	/** Opens the table with a right click of a survival player, who leaves the server afterwards. */
	private static void withMenu(GameTestHelper helper, ProjectTableBlockEntity table, BiConsumer<ServerPlayer, ProjectTableMenu> actions) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.setGameMode(GameType.SURVIVAL);
			player.getInventory().clearContent();
			player.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.5)));
			helper.useBlock(TABLE, player);
			helper.assertTrue(player.containerMenu instanceof ProjectTableMenu, "the right click opened " + player.containerMenu);
			actions.accept(player, (ProjectTableMenu) player.containerMenu);
		} finally {
			PlayerList players = helper.getLevel().getServer().getPlayerList();
			if (players.getPlayers().contains(player)) {
				players.remove(player);
			}
		}
	}

	/** A right click on the top of the table with what the main hand holds, as the server receives it. */
	private static void click(GameTestHelper helper, ServerPlayer player) {
		BlockHitResult hit = new BlockHitResult(helper.absoluteVec(new Vec3(3.5, 4.0, 3.5)), Direction.UP, helper.absolutePos(TABLE), false);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
	}

	private static ItemStack result(ProjectTableMenu menu) {
		return menu.getSlot(ProjectTableMenu.RESULT_SLOT).getItem();
	}

	/** A left click on the result. */
	private static void take(ProjectTableMenu menu, ServerPlayer player) {
		menu.clicked(ProjectTableMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
	}

	private static void shiftClick(ProjectTableMenu menu, ServerPlayer player, int slot) {
		menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
	}

	private static void assertGridIsEmpty(GameTestHelper helper, ProjectTableBlockEntity table) {
		for (int slot = 0; slot < STOCK; slot++) {
			helper.assertTrue(table.getItem(slot).isEmpty(), "grid slot " + slot + " holds " + table.getItem(slot));
		}
	}

	private static ProjectTableBlockEntity table(GameTestHelper helper) {
		helper.setBlock(TABLE, RedPowerBench.PROJECT_TABLE);
		return helper.getBlockEntity(TABLE, ProjectTableBlockEntity.class);
	}

	/** The table as a world that saved it now would read it back. */
	private static ProjectTableBlockEntity reloaded(GameTestHelper helper, ProjectTableBlockEntity table) {
		CompoundTag tag = table.saveWithFullMetadata(helper.getLevel().registryAccess());
		return (ProjectTableBlockEntity) BlockEntity.loadStatic(table.getBlockPos(), table.getBlockState(), tag, helper.getLevel().registryAccess());
	}

	/** A hopper that points down. */
	private static HopperBlockEntity hopper(GameTestHelper helper, BlockPos pos, ItemStack stack) {
		helper.setBlock(pos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		HopperBlockEntity hopper = helper.getBlockEntity(pos, HopperBlockEntity.class);
		hopper.setItem(0, stack);
		return hopper;
	}

	private static void assertHolds(GameTestHelper helper, ProjectTableBlockEntity table, int slot, Item item, int count) {
		ItemStack held = table.getItem(slot);
		helper.assertTrue(held.is(item) && held.getCount() == count, "slot " + slot + " holds " + held + ", not " + count + " " + item);
	}

	private static int count(List<ItemEntity> fallen, Item item) {
		return fallen.stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}
}
