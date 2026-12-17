package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.ForestryFarmKit.check;
import static com.goodoldtimes.gametest.ForestryFarmKit.count;
import static com.goodoldtimes.gametest.ForestryFarmKit.lying;

import java.util.Objects;
import java.util.function.Predicate;

import com.goodoldtimes.forestry.ForestryPlanters;
import com.goodoldtimes.forestry.ForestrySoil;
import com.goodoldtimes.forestry.PlanterBlockEntity;
import com.goodoldtimes.forestry.PlanterMenu;
import com.goodoldtimes.forestry.cultivation.PlanterKind;
import com.goodoldtimes.forestry.cultivation.PlanterRule;
import com.goodoldtimes.ic2.Ic2Resources;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * In-world checks of Forestry's seven planters: the arboretum, the farm, the pumpkin farm, the peat bog, the mushroom farm, the nether wart farm and the rubber plantation.
 * <p>
 * A farm is wider than the test structure, so every test has {@link #PADDING} around it, empties the
 * whole {@link #AREA} first and leaves it empty. The planter stands near one corner of the structure,
 * which puts the opposite corner of its farm, where every walk begins, inside. The machine's own ticker
 * is run as often as needed within one game tick.
 */
public final class ForestryPlanterGameTests {
	/** Blocks kept free around the structure. */
	private static final int PADDING = 16;
	private static final BlockPos PLANTER = new BlockPos(7, 2, 7);
	/** How far from the planter a test empties the world, to each side; the widest farm reaches 8. */
	private static final int AREA = 9;
	private static final int AREA_TOP = 10;
	/** The first cell of the ring of soil of an arboretum, and the cell the first germling goes to. */
	private static final BlockPos FIRST_SOIL = PLANTER.offset(-6, 0, -6);
	private static final BlockPos FIRST_PLANT = FIRST_SOIL.above();
	/** More steps than any farm needs to be finished. */
	private static final int MANY_STEPS = 600;
	/** Ticks a hopper is given to pass four items. */
	private static final int HOPPER_TICKS = 50;

	/** The first soil cell holds a chest: the humus takes its place, what it held falls and the chest is lost. */
	@GameTest(padding = PADDING)
	public void soilSwapDropsTheChestContentsButNotTheChest(GameTestHelper helper) {
		PlanterBlockEntity planter = clearedPlanter(helper, PlanterKind.ARBORETUM);
		ForestryFarmKit.place(helper, FIRST_SOIL, Blocks.CHEST, ChestBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND, 3));
		planter.setItem(1, new ItemStack(ForestrySoil.HUMUS_ITEM));
		steps(helper, planter, 1);
		helper.assertBlockPresent(ForestrySoil.HUMUS, FIRST_SOIL);
		check(helper, lying(helper, Items.DIAMOND) == 3, lying(helper, Items.DIAMOND) + " diamonds on the ground");
		check(helper, lying(helper, Items.CHEST) == 0, "the chest itself dropped");
		check(helper, planter.isEmpty(), "the humus was not used up");
		finish(helper);
	}

	/** A log in the way is cut and dropped, sand where the soil goes is kept as waste, and the ring is laid and planted whole. */
	@GameTest(padding = PADDING)
	public void arboretumClearsLaysHumusAndPlants(GameTestHelper helper) {
		PlanterBlockEntity planter = planter(helper, PlanterKind.ARBORETUM);
		helper.setBlock(FIRST_PLANT.above(), Blocks.OAK_LOG);
		clear(helper, planter);
		helper.assertBlockPresent(Blocks.AIR, FIRST_PLANT.above());
		check(helper, lying(helper, Items.OAK_LOG) == 1, lying(helper, Items.OAK_LOG) + " logs on the ground");
		helper.setBlock(FIRST_SOIL, Blocks.SAND);
		planter.setItem(0, new ItemStack(ForestrySoil.HUMUS_ITEM, 64));
		planter.setItem(1, new ItemStack(ForestrySoil.HUMUS_ITEM, 24));
		planter.setItem(4, new ItemStack(Items.OAK_SAPLING, 44));
		steps(helper, planter, MANY_STEPS);
		int humus = blocks(helper, state -> state.is(ForestrySoil.HUMUS));
		int germlings = blocks(helper, state -> state.is(ForestrySoil.SAPLING_GERMLING));
		check(helper, humus == 88 && germlings == 44, humus + " humus and " + germlings + " germlings");
		helper.assertBlockPresent(ForestrySoil.SAPLING_GERMLING, FIRST_PLANT);
		checkSlot(helper, planter, PlanterRule.FIRST_WASTE_SLOT, Items.SAND, 1);
		check(helper, count(planter, ForestrySoil.HUMUS_ITEM) == 0 && count(planter, Items.OAK_SAPLING) == 0, "soil or saplings are left");
		finish(helper);
	}

	@GameTest(padding = PADDING)
	public void arboretumPlantsARubberGermlingFromARubberSapling(GameTestHelper helper) {
		PlanterBlockEntity planter = clearedPlanter(helper, PlanterKind.ARBORETUM);
		planter.setItem(0, new ItemStack(ForestrySoil.HUMUS_ITEM));
		planter.setItem(4, new ItemStack(Ic2Resources.RUBBER_SAPLING_ITEM));
		steps(helper, planter, MANY_STEPS);
		helper.assertBlockPresent(ForestrySoil.RUBBER_GERMLING, FIRST_PLANT);
		check(helper, planter.isEmpty(), "the humus or the sapling is left");
		finish(helper);
	}

	/** The azalea, which is no sapling here, neither is planted nor holds back the propagule behind it. */
	@GameTest(padding = PADDING)
	public void arboretumPlantsAPropaguleAndLeavesAnAzaleaInItsSlot(GameTestHelper helper) {
		PlanterBlockEntity planter = clearedPlanter(helper, PlanterKind.ARBORETUM);
		planter.setItem(0, new ItemStack(ForestrySoil.HUMUS_ITEM));
		planter.setItem(4, new ItemStack(Items.AZALEA));
		planter.setItem(5, new ItemStack(Items.FLOWERING_AZALEA));
		planter.setItem(6, new ItemStack(Items.MANGROVE_PROPAGULE));
		steps(helper, planter, MANY_STEPS);
		helper.assertBlockPresent(ForestrySoil.SAPLING_GERMLING, FIRST_PLANT);
		checkSlot(helper, planter, 4, Items.AZALEA, 1);
		checkSlot(helper, planter, 5, Items.FLOWERING_AZALEA, 1);
		check(helper, planter.getItem(6).isEmpty(), "the propagule is left");
		finish(helper);
	}

	/** Dry farmland and the sixteen springs among it; dirt and grass where it goes are kept as sand. */
	@GameTest(padding = PADDING)
	public void farmLaysFarmlandAndItsWater(GameTestHelper helper) {
		PlanterBlockEntity planter = clearedPlanter(helper, PlanterKind.FORESTRY_FARM);
		helper.setBlock(PLANTER.offset(-7, 0, -7), Blocks.DIRT);
		helper.setBlock(PLANTER.offset(-7, 0, -6), Blocks.GRASS_BLOCK);
		planter.setItem(0, new ItemStack(Items.DIRT, 64));
		planter.setItem(1, new ItemStack(Items.DIRT, 64));
		steps(helper, planter, MANY_STEPS);
		int farmland = blocks(helper, state -> state.is(Blocks.FARMLAND) && state.getValue(FarmlandBlock.MOISTURE) == 0);
		int springs = blocks(helper, state -> state.is(Blocks.WATER) && state.getFluidState().isSource());
		check(helper, farmland == 128 && springs == 16, farmland + " dry farmland and " + springs + " springs");
		helper.assertBlockPresent(Blocks.WATER, PLANTER.offset(-6, 0, -6));
		checkSlot(helper, planter, PlanterRule.FIRST_WASTE_SLOT, Items.SAND, 2);
		check(helper, count(planter, Items.DIRT) == 0, "dirt is left");
		finish(helper);
	}

	/** Bricks stay anywhere; stone stays only on the border and in the middle, which an arboretum does not clear. */
	@GameTest(padding = PADDING)
	public void clearingSparesHolyBlocksAndIgnoredCells(GameTestHelper helper) {
		PlanterBlockEntity planter = planter(helper, PlanterKind.ARBORETUM);
		BlockPos border = PLANTER.offset(-7, 1, -6);
		BlockPos middle = PLANTER.offset(-3, 1, -3);
		helper.setBlock(FIRST_PLANT, Blocks.STONE);
		helper.setBlock(FIRST_SOIL, Blocks.WATER);
		helper.setBlock(FIRST_SOIL.south(), Blocks.BRICKS);
		helper.setBlock(border, Blocks.STONE);
		helper.setBlock(middle, Blocks.STONE);
		clear(helper, planter);
		helper.assertBlockPresent(Blocks.AIR, FIRST_PLANT);
		helper.assertBlockPresent(Blocks.AIR, FIRST_SOIL);
		helper.assertBlockPresent(Blocks.BRICKS, FIRST_SOIL.south());
		helper.assertBlockPresent(Blocks.STONE, border);
		helper.assertBlockPresent(Blocks.STONE, middle);
		check(helper, lying(helper, Items.COBBLESTONE) == 1, lying(helper, Items.COBBLESTONE) + " cobblestone on the ground");
		finish(helper);
	}

	/** A sapling in the first soil slot is not planted and holds back the others, until it is taken out. */
	@GameTest(padding = PADDING)
	public void germlingInSlotZeroIsNeverPlanted(GameTestHelper helper) {
		PlanterBlockEntity planter = clearedPlanter(helper, PlanterKind.ARBORETUM);
		planter.setItem(0, new ItemStack(Items.OAK_SAPLING));
		planter.setItem(1, new ItemStack(ForestrySoil.HUMUS_ITEM));
		planter.setItem(4, new ItemStack(Items.OAK_SAPLING));
		steps(helper, planter, MANY_STEPS);
		helper.assertBlockPresent(ForestrySoil.HUMUS, FIRST_SOIL);
		helper.assertBlockPresent(Blocks.AIR, FIRST_PLANT);
		checkSlot(helper, planter, 0, Items.OAK_SAPLING, 1);
		checkSlot(helper, planter, 4, Items.OAK_SAPLING, 1);
		planter.setItem(0, ItemStack.EMPTY);
		steps(helper, planter, MANY_STEPS);
		helper.assertBlockPresent(ForestrySoil.SAPLING_GERMLING, FIRST_PLANT);
		check(helper, planter.isEmpty(), "the second sapling is left");
		finish(helper);
	}

	/** With nothing to do every step still takes 20 MJ; below 20 there is no step. */
	@GameTest(padding = PADDING)
	public void idlePlanterStillDrainsEnergy(GameTestHelper helper) {
		PlanterBlockEntity planter = clearedPlanter(helper, PlanterKind.PEAT_BOG);
		for (int step = 0; step < 5; step++) {
			planter.mj().setStored(100);
			run(helper, planter, 1);
			check(helper, planter.mj().stored() == 80, "100 MJ became " + planter.mj().stored());
		}
		planter.mj().setStored(19);
		run(helper, planter, 1);
		check(helper, planter.mj().stored() == 19, "19 MJ became " + planter.mj().stored());
		finish(helper);
	}

	/** Reloaded with the ring half laid: the same walks, the site is not cleared again, and the farm gets finished. */
	@GameTest(padding = PADDING)
	public void planterGoesOnAfterReload(GameTestHelper helper) {
		PlanterBlockEntity planter = clearedPlanter(helper, PlanterKind.ARBORETUM);
		planter.setItem(0, new ItemStack(ForestrySoil.HUMUS_ITEM, 64));
		planter.setItem(1, new ItemStack(ForestrySoil.HUMUS_ITEM, 24));
		planter.setItem(4, new ItemStack(Items.OAK_SAPLING, 44));
		steps(helper, planter, 40);
		int laid = blocks(helper, state -> state.is(ForestrySoil.HUMUS));
		check(helper, laid > 0 && laid < 88, laid + " humus before the reload");
		PlanterRule.Saved before = planter.rule().save();
		check(helper, before.cleared() && before.soil().x() > 0, "the walks before the reload: " + before);
		CompoundTag tag = planter.saveWithoutMetadata(helper.getLevel().registryAccess());
		for (String key : new String[] {"IsCleared", "SiteCursor", "SoilCursor", "WaterCursor", "PlantationCursor"}) {
			check(helper, tag.contains(key), "no " + key + " in " + tag);
		}
		float stored = planter.mj().stored();
		helper.setBlock(FIRST_PLANT.above(2), Blocks.STONE);

		planter = ForestryFarmKit.reload(helper, PLANTER, PlanterBlockEntity.class);
		check(helper, planter.rule().save().equals(before), "reloaded as " + planter.rule().save() + " instead of " + before);
		check(helper, planter.mj().stored() == stored, "reloaded with " + planter.mj().stored() + " MJ");
		check(helper, count(planter, ForestrySoil.HUMUS_ITEM) == 88 - laid, "reloaded with " + count(planter, ForestrySoil.HUMUS_ITEM) + " humus");
		steps(helper, planter, MANY_STEPS);
		int humus = blocks(helper, state -> state.is(ForestrySoil.HUMUS));
		int germlings = blocks(helper, state -> state.is(ForestrySoil.SAPLING_GERMLING));
		check(helper, humus == 88 && germlings == 44, humus + " humus and " + germlings + " germlings");
		helper.assertBlockPresent(Blocks.STONE, FIRST_PLANT.above(2));
		finish(helper);
	}

	/** Reloaded with the site half cleared: it goes on from the same cell, and what was put behind it stays. */
	@GameTest(padding = PADDING)
	public void clearingGoesOnAfterReload(GameTestHelper helper) {
		PlanterBlockEntity planter = planter(helper, PlanterKind.ARBORETUM);
		helper.setBlock(FIRST_PLANT, Blocks.STONE);
		helper.setBlock(FIRST_PLANT.above(2), Blocks.STONE);
		while (!helper.getBlockState(FIRST_PLANT).isAir()) {
			steps(helper, planter, 1);
		}
		helper.setBlock(FIRST_PLANT, Blocks.STONE);
		planter = ForestryFarmKit.reload(helper, PLANTER, PlanterBlockEntity.class);
		check(helper, !planter.rule().save().cleared(), "cleared already");
		clear(helper, planter);
		helper.assertBlockPresent(Blocks.STONE, FIRST_PLANT);
		helper.assertBlockPresent(Blocks.AIR, FIRST_PLANT.above(2));
		finish(helper);
	}

	@GameTest(padding = PADDING)
	public void breakingSpillsTheTwelveSlots(GameTestHelper helper) {
		PlanterBlockEntity planter = planter(helper, PlanterKind.PEAT_BOG);
		for (int slot = 0; slot < PlanterRule.SLOTS; slot++) {
			planter.setItem(slot, new ItemStack(Items.DIAMOND));
		}
		helper.destroyBlock(PLANTER);
		check(helper, lying(helper, Items.DIAMOND) == PlanterRule.SLOTS, lying(helper, Items.DIAMOND) + " diamonds on the ground");
		finish(helper);
	}

	/** Humus goes to the first slot and a sapling to the fifth; cobblestone stays in the hopper. */
	@GameTest(padding = PADDING, maxTicks = HOPPER_TICKS + 20)
	public void hopperFeedsSoilAndGermlingsIntoTheirOwnSlots(GameTestHelper helper) {
		PlanterBlockEntity planter = planter(helper, PlanterKind.ARBORETUM);
		HopperBlockEntity hopper = ForestryFarmKit.place(helper, PLANTER.above(), Blocks.HOPPER, HopperBlockEntity.class);
		hopper.setItem(0, new ItemStack(Items.COBBLESTONE));
		hopper.setItem(1, new ItemStack(Items.OAK_SAPLING, 2));
		hopper.setItem(2, new ItemStack(ForestrySoil.HUMUS_ITEM, 2));
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			checkSlot(helper, planter, 0, ForestrySoil.HUMUS_ITEM, 2);
			checkSlot(helper, planter, PlanterRule.FIRST_GERMLING_SLOT, Items.OAK_SAPLING, 2);
			check(helper, count(planter, Items.COBBLESTONE) == 0 && count(hopper, Items.COBBLESTONE) == 1, "the cobblestone moved");
			finish(helper);
		});
	}

	/** Through every face only the waste item comes out, and only from the waste slots; it does not go back in. */
	@GameTest(padding = PADDING)
	public void onlyWasteCanBePulled(GameTestHelper helper) {
		PlanterBlockEntity planter = planter(helper, PlanterKind.ARBORETUM);
		for (Direction side : Direction.values()) {
			planter.clearContent();
			planter.setItem(0, new ItemStack(ForestrySoil.HUMUS_ITEM));
			planter.setItem(1, new ItemStack(Items.SAND));
			planter.setItem(4, new ItemStack(Items.OAK_SAPLING));
			planter.setItem(8, new ItemStack(ForestrySoil.HUMUS_ITEM));
			planter.setItem(9, new ItemStack(Items.SAND, 5));
			Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), planter.getBlockPos(), side);
			check(helper, storage != null, "no items through " + side);
			try (Transaction transaction = Transaction.openOuter()) {
				check(helper, storage.extract(ItemVariant.of(ForestrySoil.HUMUS_ITEM), 64, transaction) == 0, "humus came out of " + side);
				check(helper, storage.extract(ItemVariant.of(Items.OAK_SAPLING), 64, transaction) == 0, "a sapling came out of " + side);
				check(helper, storage.extract(ItemVariant.of(Items.SAND), 64, transaction) == 5, "not the 5 sand came out of " + side);
				check(helper, storage.insert(ItemVariant.of(Items.SAND), 1, transaction) == 0, "sand went in through " + side);
				transaction.commit();
			}
			checkSlot(helper, planter, 1, Items.SAND, 1);
		}
		finish(helper);
	}

	/** A pipe on top takes no waste and still rules the chest out; one at a side takes it. */
	@GameTest(padding = PADDING)
	public void wasteGoesToASidePipeAndNeverToAChestWhileAPipeExists(GameTestHelper helper) {
		PlanterBlockEntity planter = clearedPlanter(helper, PlanterKind.ARBORETUM);
		ChestBlockEntity chest = ForestryFarmKit.place(helper, PLANTER.east(), Blocks.CHEST, ChestBlockEntity.class);
		ForestryFarmKit.pipe(helper, PLANTER.above());
		planter.setItem(8, new ItemStack(Items.SAND, 3));
		steps(helper, planter, 2);
		checkSlot(helper, planter, 8, Items.SAND, 3);
		ForestryFarmKit.pipe(helper, PLANTER.west());
		steps(helper, planter, 3);
		check(helper, planter.getItem(8).isEmpty(), "the pipe left " + planter.getItem(8));
		check(helper, chest.isEmpty(), "waste went to the chest");
		finish(helper);
	}

	@GameTest(padding = PADDING)
	public void wasteGoesToAChestBesideItWithNoPipe(GameTestHelper helper) {
		PlanterBlockEntity planter = clearedPlanter(helper, PlanterKind.ARBORETUM);
		ChestBlockEntity above = ForestryFarmKit.place(helper, PLANTER.above(), Blocks.CHEST, ChestBlockEntity.class);
		ChestBlockEntity beside = ForestryFarmKit.place(helper, PLANTER.east(), Blocks.CHEST, ChestBlockEntity.class);
		planter.setItem(8, new ItemStack(Items.SAND, 64));
		planter.setItem(11, new ItemStack(Items.SAND, 10));
		steps(helper, planter, 1);
		check(helper, planter.isEmpty(), "waste is left in the planter");
		check(helper, count(beside, Items.SAND) == 74 && above.isEmpty(), count(beside, Items.SAND) + " sand in the chest beside");
		finish(helper);
	}

	/** The waste of the peat bog is dirt, the soil of the farm beside it, which a pipe could put in. */
	@GameTest(padding = PADDING)
	public void wasteNeverEntersAPlanterBesideIt(GameTestHelper helper) {
		PlanterBlockEntity planter = clearedPlanter(helper, PlanterKind.PEAT_BOG);
		PlanterBlockEntity farm = ForestryFarmKit.place(helper, PLANTER.west(), ForestryPlanters.block(PlanterKind.FORESTRY_FARM),
				PlanterBlockEntity.class);
		check(helper, farm.canPlaceItemThroughFace(0, new ItemStack(Items.DIRT), Direction.EAST), "the farm refuses dirt");
		planter.setItem(8, new ItemStack(Items.DIRT, 5));
		steps(helper, planter, 3);
		checkSlot(helper, planter, 8, Items.DIRT, 5);
		check(helper, farm.isEmpty(), "the farm took the waste");
		finish(helper);
	}

	/** Twelve, eight and eight slots before the 36 of the player, on both sides, under the name of the block. */
	@GameTest(padding = PADDING)
	public void menuShowsTheSlotsOfItsLayout(GameTestHelper helper) {
		for (PlanterKind kind : PlanterKind.values()) {
			PlanterBlockEntity planter = planter(helper, kind);
			Inventory inventory = helper.makeMockPlayer(GameType.SURVIVAL).getInventory();
			boolean all = kind.layout() == PlanterKind.Layout.ALL;
			int shown = all ? 12 : 8;
			for (PlanterMenu menu : new PlanterMenu[] {PlanterMenu.server(1, inventory, planter),
					PlanterMenu.client(1, inventory, planter.getBlockPos())}) {
				check(helper, menu.kind() == kind, "menu of " + menu.kind() + " for " + kind);
				check(helper, menu.slots.size() == shown + 36, menu.slots.size() + " slots for " + kind);
				checkPlace(helper, menu.getSlot(0), all ? 19 : 34, 35);
				checkPlace(helper, menu.getSlot(3), all ? 37 : 52, 53);
				checkPlace(helper, menu.getSlot(4), all ? 71 : 107, 35);
				checkPlace(helper, menu.getSlot(7), all ? 89 : 125, 53);
				checkPlace(helper, menu.getSlot(shown - 1), all ? 141 : 125, 53);
				checkPlace(helper, menu.getSlot(shown), 8, 84);
			}
			check(helper, planter.getDisplayName().equals(ForestryPlanters.block(kind).getName()), "titled " + planter.getDisplayName());
		}
		finish(helper);
	}

	/** The second group of the peat bog's screen is the waste, by click and by shift-click; the germling slots are out of reach. */
	@GameTest(padding = PADDING)
	public void peatBogScreenEditsTheWasteAndNeverTheGermlings(GameTestHelper helper) {
		PlanterBlockEntity planter = planter(helper, PlanterKind.PEAT_BOG);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		PlanterMenu menu = PlanterMenu.server(1, player.getInventory(), planter);
		for (int slot = 0; slot < PlanterRule.SLOTS; slot++) {
			planter.setItem(slot, new ItemStack(Items.DIAMOND, slot + 1));
		}
		for (int slot = 0; slot < 4; slot++) {
			check(helper, menu.getSlot(slot).getItem().getCount() == slot + 1, "screen slot " + slot + " shows another slot");
			check(helper, menu.getSlot(slot + 4).getItem().getCount() == slot + 9, "screen slot " + (slot + 4) + " is not a waste slot");
		}
		for (int slot = 0; slot < PlanterRule.SLOTS; slot++) {
			boolean germling = slot >= PlanterRule.FIRST_GERMLING_SLOT && slot < PlanterRule.FIRST_WASTE_SLOT;
			planter.setItem(slot, germling ? ItemStack.EMPTY : new ItemStack(Items.STONE, 64));
		}
		planter.setItem(11, ItemStack.EMPTY);
		// the first slot of the player inventory, then the next one with every shown slot full
		player.getInventory().setItem(9, new ItemStack(Items.DIRT, 64));
		player.getInventory().setItem(10, new ItemStack(Items.DIRT, 64));
		menu.quickMoveStack(player, 8);
		checkSlot(helper, planter, 11, Items.DIRT, 64);
		menu.quickMoveStack(player, 9);
		check(helper, player.getInventory().getItem(10).getCount() == 64, "dirt went to a slot that is not shown");
		for (int slot = PlanterRule.FIRST_GERMLING_SLOT; slot < PlanterRule.FIRST_WASTE_SLOT; slot++) {
			check(helper, planter.getItem(slot).isEmpty(), "germling slot " + slot + " holds " + planter.getItem(slot));
		}
		finish(helper);
	}

	private static void checkPlace(GameTestHelper helper, Slot slot, int x, int y) {
		check(helper, slot.x == x && slot.y == y, "slot " + slot.index + " at " + slot.x + ", " + slot.y);
	}

	/** A planter in an emptied area. */
	private static PlanterBlockEntity planter(GameTestHelper helper, PlanterKind kind) {
		empty(helper);
		PlanterBlockEntity planter = ForestryFarmKit.place(helper, PLANTER, ForestryPlanters.block(kind), PlanterBlockEntity.class);
		check(helper, planter.kind() == kind, "placed " + planter.kind());
		// takes the loss of the MJ store that is due now, so the next steps of this game tick lose none
		run(helper, planter, 1);
		return planter;
	}

	/** A planter in an emptied area, past its clearing. */
	private static PlanterBlockEntity clearedPlanter(GameTestHelper helper, PlanterKind kind) {
		PlanterBlockEntity planter = planter(helper, kind);
		clear(helper, planter);
		return planter;
	}

	private static void clear(GameTestHelper helper, PlanterBlockEntity planter) {
		for (int step = 0; step < MANY_STEPS && !planter.rule().save().cleared(); step++) {
			steps(helper, planter, 1);
		}
		check(helper, planter.rule().save().cleared(), "still clearing after " + MANY_STEPS + " steps");
	}

	/** Ends the test with the area empty: no farm is left to grow or flow next to the other tests. */
	private static void finish(GameTestHelper helper) {
		empty(helper);
		helper.killAllEntities();
		helper.succeed();
	}

	private static void empty(GameTestHelper helper) {
		for (BlockPos pos : area()) {
			helper.getLevel().setBlock(helper.absolutePos(pos), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	private static Iterable<BlockPos> area() {
		return BlockPos.betweenClosed(PLANTER.offset(-AREA, -1, -AREA), PLANTER.offset(AREA, AREA_TOP, AREA));
	}

	private static int blocks(GameTestHelper helper, Predicate<BlockState> wanted) {
		int found = 0;
		for (BlockPos pos : area()) {
			if (wanted.test(helper.getBlockState(pos))) {
				found++;
			}
		}
		return found;
	}

	/** Runs the planter's own ticker {@code ticks} times at once, on the MJ it has. */
	private static void run(GameTestHelper helper, PlanterBlockEntity planter, int ticks) {
		BlockState state = planter.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(helper.getLevel(), planter.getType());
		for (int tick = 0; tick < ticks; tick++) {
			Objects.requireNonNull(ticker).tick(helper.getLevel(), planter.getBlockPos(), state, planter);
		}
	}

	/** That many work steps, each with a full MJ store. */
	private static void steps(GameTestHelper helper, PlanterBlockEntity planter, int count) {
		for (int step = 0; step < count; step++) {
			planter.mj().setStored(planter.mj().capacity());
			run(helper, planter, 1);
		}
	}

	private static void checkSlot(GameTestHelper helper, PlanterBlockEntity planter, int slot, Item item, int count) {
		ItemStack stack = planter.getItem(slot);
		check(helper, stack.is(item) && stack.getCount() == count, "slot " + slot + " holds " + stack);
	}
}
