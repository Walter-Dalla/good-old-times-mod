package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.redpower.ProjectTableBlock;
import com.goodoldtimes.redpower.ProjectTableBlockEntity;
import com.goodoldtimes.redpower.RedPowerBench;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;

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
