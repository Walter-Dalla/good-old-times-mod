package com.goodoldtimes.gametest;

import java.util.Arrays;

import com.goodoldtimes.compactsolars.CompactSolars;
import com.goodoldtimes.compactsolars.SolarArrayBlockEntity;
import com.goodoldtimes.compactsolars.SolarArrayKind;
import com.goodoldtimes.compactsolars.SolarArrayMenu;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * In-world checks of Compact Solars ({@code docs/modpack/compact-solars.md}). A storage block stands
 * beside the array, its input face touching: no cable, so every packet arrives whole. The arrays
 * are given a start phase so they look at the sun on their first tick (or, to test the wait, on
 * their 64th).
 */
public class CompactSolarsGameTests {
	/** The middle of the empty 8 × 8 × 8 structure, two blocks above its floor. */
	private static final BlockPos A = new BlockPos(3, 2, 3);
	/** East of {@link #A}: the storage block. */
	private static final BlockPos B = A.east();
	private static final int TICKS = 10;
	/** The phase whose first look is on the array's first tick. */
	private static final int LOOK_AT_ONCE = 0;
	/** The phase whose first look is on the array's 64th tick. */
	private static final int LOOK_LAST = 63;
	/** A battery this far from full takes only the rest of the LV array's 8 EU. */
	private static final int BATTERY_ROOM = 4;
	private static final int RE_BATTERY_CAPACITY = 10000;

	/** An HV array under open sky at day, beside an MFSU: 512 EU a tick, in whole packets. */
	@GameTest(maxTicks = 40)
	public void hvArraySendsWholePackets(GameTestHelper helper) {
		gainsPerTick(helper, SolarArrayKind.HV, StorageTier.MFSU, 512);
	}

	/** An LV array under open sky at day fills a BatBox by 8 EU a tick. */
	@GameTest(maxTicks = 40)
	public void lvArrayFillsABatBoxBy8PerTick(GameTestHelper helper) {
		gainsPerTick(helper, SolarArrayKind.LV, StorageTier.BATBOX, 8);
	}

	private static void gainsPerTick(GameTestHelper helper, SolarArrayKind kind, StorageTier tier, int perTick) {
		ServerLevel level = clearNoon(helper);
		SolarArrayBlockEntity[] array = new SolarArrayBlockEntity[1];
		EuStorageBlockEntity[] storage = new EuStorageBlockEntity[1];
		int[] then = new int[1];
		helper.startSequence()
				.thenExecuteAfter(1, () -> {
					checkDaylight(helper, level);
					array[0] = array(helper, A, kind, LOOK_AT_ONCE);
					storage[0] = storage(helper, B, tier);
				})
				.thenExecuteAfter(5, () -> then[0] = storage[0].buffer().energy())
				.thenExecuteAfter(TICKS, () -> {
					int gained = storage[0].buffer().energy() - then[0];
					check(helper, array[0].sun(), "the array did not see the sun");
					check(helper, gained == perTick * TICKS, gained + " EU in " + TICKS + " ticks");
				})
				.thenSucceed();
	}

	/**
	 * In daylight, an array whose first look is on its 64th tick gives nothing before it, then
	 * produces; one with a stone right above it gives nothing at all.
	 */
	@GameTest(maxTicks = 120)
	public void nothingBeforeTheFirstLookNorUnderABlock(GameTestHelper helper) {
		ServerLevel level = clearNoon(helper);
		BlockPos roofed = A.south(3);
		EuStorageBlockEntity[] waiting = new EuStorageBlockEntity[1];
		EuStorageBlockEntity[] covered = new EuStorageBlockEntity[1];
		helper.startSequence()
				.thenExecuteAfter(1, () -> {
					checkDaylight(helper, level);
					array(helper, A, SolarArrayKind.LV, LOOK_LAST);
					waiting[0] = storage(helper, B, StorageTier.BATBOX);
					helper.setBlock(roofed.above(), Blocks.STONE);
					array(helper, roofed, SolarArrayKind.LV, LOOK_AT_ONCE);
					covered[0] = storage(helper, roofed.east(), StorageTier.BATBOX);
				})
				.thenExecuteAfter(50, () -> {
					check(helper, waiting[0].buffer().energy() == 0, "before its first look the array gave " + waiting[0].buffer().energy());
					check(helper, covered[0].buffer().energy() == 0, "the covered array gave " + covered[0].buffer().energy());
				})
				.thenExecuteAfter(30, () -> {
					check(helper, waiting[0].buffer().energy() > 0, "after its first look the array gave nothing");
					check(helper, covered[0].buffer().energy() == 0, "the covered array gave " + covered[0].buffer().energy());
				})
				.thenSucceed();
	}

	/**
	 * An RE battery 4 EU short of full in the LV array's slot takes those 4 on the first tick with
	 * sun, and that packet is 4; afterwards the BatBox gets the whole 8.
	 */
	@GameTest(maxTicks = 40)
	public void batteryInTheSlotShrinksThePacket(GameTestHelper helper) {
		ServerLevel level = clearNoon(helper);
		SolarArrayBlockEntity[] array = new SolarArrayBlockEntity[1];
		EuStorageBlockEntity[] batBox = new EuStorageBlockEntity[1];
		helper.startSequence()
				.thenExecuteAfter(1, () -> {
					checkDaylight(helper, level);
					ItemStack battery = new ItemStack(Ic2ElectricItems.RE_BATTERY);
					Ic2Electric.charge(battery, RE_BATTERY_CAPACITY - BATTERY_ROOM, 1, true, false);
					array[0] = array(helper, A, SolarArrayKind.LV, LOOK_AT_ONCE);
					array[0].setItem(SolarArrayBlockEntity.SLOT, battery);
					batBox[0] = storage(helper, B, StorageTier.BATBOX);
				})
				.thenExecuteAfter(TICKS, () -> {
					int charge = Ic2Electric.charge(array[0].getItem(SolarArrayBlockEntity.SLOT));
					int sent = batBox[0].buffer().energy();
					check(helper, charge == RE_BATTERY_CAPACITY, "the battery holds " + charge);
					check(helper, sent > 0 && (sent + BATTERY_ROOM) % SolarArrayKind.LV.output() == 0,
							"the BatBox got " + sent + ", not a 4 and then whole packets of 8");
				})
				.thenSucceed();
	}

	/** The LV array charges at tier 1: an energy crystal (tier 2) in its slot takes nothing, and the whole 8 go out. */
	@GameTest(maxTicks = 40)
	public void lvArrayDoesNotChargeATier2Item(GameTestHelper helper) {
		ServerLevel level = clearNoon(helper);
		SolarArrayBlockEntity[] array = new SolarArrayBlockEntity[1];
		EuStorageBlockEntity[] batBox = new EuStorageBlockEntity[1];
		helper.startSequence()
				.thenExecuteAfter(1, () -> {
					checkDaylight(helper, level);
					array[0] = array(helper, A, SolarArrayKind.LV, LOOK_AT_ONCE);
					array[0].setItem(SolarArrayBlockEntity.SLOT, new ItemStack(Ic2ElectricItems.ENERGY_CRYSTAL));
					batBox[0] = storage(helper, B, StorageTier.BATBOX);
				})
				.thenExecuteAfter(TICKS, () -> {
					int charge = Ic2Electric.charge(array[0].getItem(SolarArrayBlockEntity.SLOT));
					int sent = batBox[0].buffer().energy();
					check(helper, charge == 0, "the crystal holds " + charge);
					check(helper, sent > 0 && sent % SolarArrayKind.LV.output() == 0, "the BatBox got " + sent);
				})
				.thenSucceed();
	}

	/** Mined with a wooden pickaxe, an array drops itself, and the item of its slot spills. */
	@GameTest
	public void brokenArrayDropsItselfAndItsItem(GameTestHelper helper) {
		SolarArrayBlockEntity array = array(helper, A, SolarArrayKind.MV, LOOK_LAST);
		array.setItem(SolarArrayBlockEntity.SLOT, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		Block.dropResources(helper.getBlockState(A), helper.getLevel(), helper.absolutePos(A), array, null,
				new ItemStack(Items.WOODEN_PICKAXE));
		helper.destroyBlock(A);
		helper.assertItemEntityPresent(CompactSolars.item(SolarArrayKind.MV), A, 2.0);
		helper.assertItemEntityPresent(Ic2ElectricItems.RE_BATTERY, A, 2.0);
		helper.succeed();
	}

	/** Each array is the wrench target of its kind: never turned, always taken out whole. */
	@GameTest
	public void eachArrayIsTheWrenchTargetOfItsKind(GameTestHelper helper) {
		check(helper, CompactSolars.block(SolarArrayKind.LV).wrenchTarget() == WrenchRule.Target.LV_SOLAR_ARRAY, "LV target");
		check(helper, CompactSolars.block(SolarArrayKind.MV).wrenchTarget() == WrenchRule.Target.MV_SOLAR_ARRAY, "MV target");
		check(helper, CompactSolars.block(SolarArrayKind.HV).wrenchTarget() == WrenchRule.Target.HV_SOLAR_ARRAY, "HV target");
		for (SolarArrayKind kind : SolarArrayKind.values()) {
			check(helper, CompactSolars.block(kind).wrenchFacing() == null, kind + " has a facing for the wrench");
		}
		helper.succeed();
	}

	/*
	 * Shift-click, as 1.2.5's ContainerCompactSolar: menu slot 0 is the array's, 1 to 27 the main
	 * inventory (player slots 9 to 35), 28 to 36 the hotbar (player slots 0 to 8).
	 */

	/** Out of the array: to the inventory, from the end of the hotbar backwards. */
	@GameTest
	public void shiftClickOutOfTheArrayGoesToTheLastHotbarSlot(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SolarArrayBlockEntity array = array(helper, A, SolarArrayKind.LV, LOOK_LAST);
		array.setItem(SolarArrayBlockEntity.SLOT, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		SolarArrayMenu menu = SolarArrayMenu.server(0, player.getInventory(), array);
		menu.quickMoveStack(player, 0);
		check(helper, array.getItem(SolarArrayBlockEntity.SLOT).isEmpty(), "the battery stayed in the array");
		check(helper, player.getInventory().getItem(8).is(Ic2ElectricItems.RE_BATTERY),
				"the battery is not in the last hotbar slot: " + player.getInventory().getItem(8));
		helper.succeed();
	}

	/** From the main inventory to the hotbar, never into the array's slot, even an electric item. */
	@GameTest
	public void shiftClickFromTheMainInventoryGoesToTheHotbar(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SolarArrayBlockEntity array = array(helper, A, SolarArrayKind.LV, LOOK_LAST);
		player.getInventory().setItem(9, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		SolarArrayMenu menu = SolarArrayMenu.server(0, player.getInventory(), array);
		menu.quickMoveStack(player, 1);
		check(helper, array.getItem(SolarArrayBlockEntity.SLOT).isEmpty(), "a shift-click put the battery in the array");
		check(helper, player.getInventory().getItem(0).is(Ic2ElectricItems.RE_BATTERY),
				"the battery is not in the first hotbar slot: " + player.getInventory().getItem(0));
		helper.succeed();
	}

	/**
	 * From the hotbar to the main inventory, but never its last slot (player slot 35): with the
	 * other 26 full, the item stays in the hotbar; with them empty, it goes to the first.
	 */
	@GameTest
	public void shiftClickFromTheHotbarSkipsTheLastMainSlot(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SolarArrayBlockEntity array = array(helper, A, SolarArrayKind.LV, LOOK_LAST);
		for (int slot = 9; slot < 35; slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
		}
		player.getInventory().setItem(0, new ItemStack(Items.DIRT, 5));
		SolarArrayMenu menu = SolarArrayMenu.server(0, player.getInventory(), array);
		menu.quickMoveStack(player, 28);
		check(helper, player.getInventory().getItem(35).isEmpty(), "the hotbar reached the last main slot");
		check(helper, player.getInventory().getItem(0).is(Items.DIRT) && player.getInventory().getItem(0).getCount() == 5,
				"the dirt left the hotbar: " + player.getInventory().getItem(0));
		check(helper, array.getItem(SolarArrayBlockEntity.SLOT).isEmpty(), "a shift-click filled the array");
		for (int slot = 9; slot < 35; slot++) {
			player.getInventory().setItem(slot, ItemStack.EMPTY);
		}
		menu.quickMoveStack(player, 28);
		check(helper, player.getInventory().getItem(9).is(Items.DIRT) && player.getInventory().getItem(0).isEmpty(),
				"the dirt did not go to the first main slot: " + player.getInventory().getItem(9));
		helper.succeed();
	}

	/** Hoppers reach the slot through every face, and only with an electric item. */
	@GameTest
	public void everyFaceTakesOnlyElectricItems(GameTestHelper helper) {
		SolarArrayBlockEntity array = array(helper, A, SolarArrayKind.HV, LOOK_LAST);
		for (Direction face : Direction.values()) {
			check(helper, Arrays.equals(array.getSlotsForFace(face), new int[] {SolarArrayBlockEntity.SLOT}),
					face + " reaches " + Arrays.toString(array.getSlotsForFace(face)));
			check(helper, array.canPlaceItemThroughFace(SolarArrayBlockEntity.SLOT, new ItemStack(Ic2ElectricItems.ENERGY_CRYSTAL), face),
					face + " refuses a crystal");
			check(helper, !array.canPlaceItemThroughFace(SolarArrayBlockEntity.SLOT, new ItemStack(Items.COBBLESTONE), face),
					face + " takes cobblestone");
		}
		helper.setBlock(A.above(), Blocks.HOPPER);
		HopperBlockEntity hopper = helper.getBlockEntity(A.above(), HopperBlockEntity.class);
		hopper.setItem(0, new ItemStack(Items.COBBLESTONE));
		hopper.setItem(1, new ItemStack(Ic2ElectricItems.RE_BATTERY));
		helper.runAfterDelay(TICKS, () -> {
			check(helper, array.getItem(SolarArrayBlockEntity.SLOT).is(Ic2ElectricItems.RE_BATTERY), "the hopper did not pass the battery");
			check(helper, hopper.getItem(0).is(Items.COBBLESTONE), "the hopper passed the cobblestone");
			helper.succeed();
		});
	}

	/** Noon and clear weather on the test level, as the IC2 solar panel test sets them. */
	private static ServerLevel clearNoon(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		level.dimensionType().defaultClock().ifPresent(clock -> level.clockManager().moveToTimeMarker(clock, ClockTimeMarkers.NOON));
		level.getWeatherData().setRaining(false);
		level.getWeatherData().setThundering(false);
		level.setRainLevel(0.0F);
		level.setThunderLevel(0.0F);
		return level;
	}

	private static void checkDaylight(GameTestHelper helper, ServerLevel level) {
		check(helper, level.isBrightOutside(), "the test level is not in daylight at noon");
		check(helper, !level.isRaining(), "it still rains on the test level");
	}

	/** Places an array of {@code kind} whose first look comes on tick {@code phase + 1}. */
	private static SolarArrayBlockEntity array(GameTestHelper helper, BlockPos pos, SolarArrayKind kind, int phase) {
		helper.setBlock(pos, CompactSolars.block(kind));
		SolarArrayBlockEntity array = helper.getBlockEntity(pos, SolarArrayBlockEntity.class);
		array.setPhaseForTest(phase);
		return array;
	}

	/** An empty storage block whose output faces up: every other face takes energy in. */
	private static EuStorageBlockEntity storage(GameTestHelper helper, BlockPos pos, StorageTier tier) {
		helper.setBlock(pos, Ic2.storageBlock(tier).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.UP));
		return helper.getBlockEntity(pos, EuStorageBlockEntity.class);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
