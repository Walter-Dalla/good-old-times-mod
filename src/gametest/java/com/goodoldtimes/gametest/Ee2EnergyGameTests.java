package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.ee2.CollectorBlock;
import com.goodoldtimes.ee2.CollectorBlockEntity;
import com.goodoldtimes.ee2.CollectorMenu;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Energy;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.EnergyMachineBlock;
import com.goodoldtimes.ee2.EnergyMachineBlockEntity;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.RelayBlock;
import com.goodoldtimes.ee2.RelayBlockEntity;
import com.goodoldtimes.ee2.RelayMenu;
import com.goodoldtimes.ee2.energy.CollectorLevel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the energy collectors and relays of Equivalent Exchange 2. */
public class Ee2EnergyGameTests {
	private static final BlockPos MACHINE = new BlockPos(3, 2, 3);
	private static final List<CollectorBlock> COLLECTORS = List.of(Ee2Energy.ENERGY_COLLECTOR, Ee2Energy.ENERGY_COLLECTOR_MK2,
			Ee2Energy.ENERGY_COLLECTOR_MK3);
	/** Scaled units from a redstone (64 EMC) to a coal (128 EMC). */
	private static final int REDSTONE_TO_COAL = 64 * 80;

	// Light and production.

	@GameTest(maxTicks = 400, skyAccess = true)
	public void atNoonUnderTheSkyTheyMake16And48And160(GameTestHelper helper) {
		produces(helper, () -> { }, action -> at(helper, ClockTimeMarkers.NOON, action), 16, 48, 160);
	}

	/** Each lights the block above itself with its own light less 1, more than the 4 of the night sky. */
	@GameTest(maxTicks = 400, skyAccess = true)
	public void atNightTheyWorkByTheirOwnLight(GameTestHelper helper) {
		produces(helper, () -> { }, action -> at(helper, ClockTimeMarkers.MIDNIGHT, action), 7, 33, 150);
	}

	@GameTest(maxTicks = 400)
	public void sealedInACaveTheyWorkByTheirOwnLight(GameTestHelper helper) {
		produces(helper, () -> {
			for (BlockPos pos : BlockPos.betweenClosed(MACHINE.offset(-1, -1, -1), MACHINE.offset(1, 2, 1))) {
				if (!pos.equals(MACHINE) && !pos.equals(MACHINE.above())) {
					helper.setBlock(pos, Blocks.STONE);
				}
			}
		}, action -> at(helper, ClockTimeMarkers.NOON, action), 7, 33, 150);
	}

	/** Inside a full block there is no light: 0 + 1. */
	@GameTest(maxTicks = 400, skyAccess = true)
	public void withAFullBlockOnTopTheyMakeTheLeast(GameTestHelper helper) {
		produces(helper, () -> helper.setBlock(MACHINE.above(), Blocks.STONE), action -> at(helper, ClockTimeMarkers.NOON, action), 1, 3, 10);
	}

	@GameTest(maxTicks = 400, skyAccess = true)
	public void underASlabAStairOrFarmlandTheLightBesideItCounts(GameTestHelper helper) {
		GameTestSequence steps = helper.startSequence();
		for (Block cover : List.of(Blocks.STONE_SLAB, Blocks.OAK_STAIRS, Blocks.FARMLAND)) {
			afterLight(helper, steps.thenExecute(() -> {
				helper.setBlock(MACHINE, Ee2Energy.ENERGY_COLLECTOR);
				helper.setBlock(MACHINE.above(), cover);
			})).thenExecute(() -> at(helper, ClockTimeMarkers.NOON, () -> checkProduction(helper, 16, "under " + cover)));
		}
		steps.thenSucceed();
	}

	@GameTest(maxTicks = 400, dimension = "minecraft:the_nether")
	public void inTheNetherTheyMakeTheMostUnderAFullBlockToo(GameTestHelper helper) {
		produces(helper, () -> helper.setBlock(MACHINE.above(), Blocks.STONE), Runnable::run, 16, 48, 160);
	}

	@GameTest(maxTicks = 400, dimension = "minecraft:the_end", skyAccess = true)
	public void inTheEndTheSkyGivesNoLight(GameTestHelper helper) {
		produces(helper, () -> { }, Runnable::run, 7, 33, 150);
	}

	/** What each level stores in one tick with nobody beside it to take it. */
	private static void produces(GameTestHelper helper, Runnable surroundings, Consumer<Runnable> during, int... expected) {
		surroundings.run();
		GameTestSequence steps = helper.startSequence();
		for (int level = 0; level < COLLECTORS.size(); level++) {
			CollectorBlock block = COLLECTORS.get(level);
			int made = expected[level];
			afterLight(helper, steps.thenExecute(() -> helper.setBlock(MACHINE, block)))
					.thenExecute(() -> during.accept(() -> checkProduction(helper, made, block.toString())));
		}
		steps.thenSucceed();
	}

	/** Goes on once the light engine, which works beside the ticks, has spread what was placed. */
	private static GameTestSequence afterLight(GameTestHelper helper, GameTestSequence steps) {
		AtomicReference<CompletableFuture<?>> spread = new AtomicReference<>();
		return steps.thenExecute(() -> {
			ChunkPos chunk = ChunkPos.containing(helper.absolutePos(MACHINE));
			spread.set(helper.getLevel().getChunkSource().getLightEngine().waitForPendingTasks(chunk.x(), chunk.z()));
		}).thenWaitUntil(() -> check(helper, spread.get().isDone(), "the light has not spread"));
	}

	private static void checkProduction(GameTestHelper helper, int expected, String what) {
		CollectorBlockEntity collector = helper.getBlockEntity(MACHINE, CollectorBlockEntity.class);
		int before = collector.store();
		tick(helper, collector);
		check(helper, collector.store() - before == expected, what + " made " + (collector.store() - before) + ", expected " + expected);
	}

	// Packets.

	/** 16 in two parts of 8, each with the bonus of the relay that takes it. */
	@GameTest(maxTicks = 400, skyAccess = true)
	public void betweenTwoRelaysEachGetsHalfAndItsOwnBonus(GameTestHelper helper) {
		helper.setBlock(MACHINE, Ee2Energy.ENERGY_COLLECTOR);
		afterLight(helper, helper.startSequence()).thenExecute(() -> {
			RelayBlockEntity west = place(helper, MACHINE.west(), Ee2Energy.ANTIMATTER_RELAY, RelayBlockEntity.class);
			RelayBlockEntity east = place(helper, MACHINE.east(), Ee2Energy.ANTIMATTER_RELAY_MK2, RelayBlockEntity.class);
			CollectorBlockEntity collector = helper.getBlockEntity(MACHINE, CollectorBlockEntity.class);
			int store = collector.store();
			at(helper, ClockTimeMarkers.NOON, () -> tick(helper, collector));
			tick(helper, west);
			tick(helper, east);
			check(helper, west.scaledEnergy() == 8 + 4 && east.scaledEnergy() == 8 + 12, "got " + west.scaledEnergy() + " and " + east.scaledEnergy());
			check(helper, collector.store() == store, "the collector kept " + (collector.store() - store));
		}).thenSucceed();
	}

	// Work of the collector.

	/** With coal as the lock, the finished coal comes back from the output to slot 0 and stays before the next redstone. */
	@GameTest
	public void aProductOfTheLockComesBackAndJamsTheEntrance(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, 2 * REDSTONE_TO_COAL);
		collector.setItem(0, new ItemStack(Items.REDSTONE, 2));
		collector.setItem(10, new ItemStack(Items.COAL));
		tick(helper, collector);
		checkItem(helper, collector, 9, Items.COAL, 2);
		check(helper, collector.getItem(0).isEmpty(), "slot 0 holds " + collector.getItem(0));
		tick(helper, collector);
		checkItem(helper, collector, 0, Items.COAL, 2);
		collector.setItem(1, new ItemStack(Items.REDSTONE, 5));
		for (int i = 0; i < 20; i++) {
			tick(helper, collector);
		}
		checkItem(helper, collector, 0, Items.COAL, 2);
		check(helper, collector.countItem(Items.REDSTONE) == 5 && collector.countItem(Items.COAL) == 3,
				collector.countItem(Items.REDSTONE) + " redstone and " + collector.countItem(Items.COAL) + " coal");
		helper.succeed();
	}

	/** Up, down, east, west, south, north: the chest above is full, so the one below is not even tried. */
	@GameTest
	public void aFinishedFuelGoesToTheFirstChestOnly(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, REDSTONE_TO_COAL);
		helper.setBlock(MACHINE.below(), Blocks.CHEST);
		helper.setBlock(MACHINE.above(), Ee2Chest.ALCHEMICAL_CHEST);
		Container above = (Container) helper.getBlockEntity(MACHINE.above(), BlockEntity.class);
		Container below = (Container) helper.getBlockEntity(MACHINE.below(), BlockEntity.class);
		for (int slot = 0; slot < above.getContainerSize(); slot++) {
			above.setItem(slot, new ItemStack(Items.BEDROCK, 64));
		}
		collector.setItem(0, new ItemStack(Items.REDSTONE, 2));
		collector.setItem(10, new ItemStack(Items.COAL));
		tick(helper, collector);
		checkItem(helper, collector, 9, Items.COAL, 1);
		check(helper, below.isEmpty(), "the chest below was tried");

		above.setItem(5, ItemStack.EMPTY);
		reloadWith(helper, collector, "sunTime", REDSTONE_TO_COAL);
		tick(helper, collector(helper));
		check(helper, above.countItem(Items.COAL) == 1 && below.isEmpty(), "above " + above.countItem(Items.COAL));
		helper.succeed();
	}

	/** A relay has an item storage too, and is no chest. */
	@GameTest
	public void aFinishedFuelDoesNotGoIntoARelay(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, REDSTONE_TO_COAL);
		RelayBlockEntity relay = place(helper, MACHINE.above(), Ee2Energy.ANTIMATTER_RELAY, RelayBlockEntity.class);
		collector.setItem(0, new ItemStack(Items.REDSTONE));
		collector.setItem(10, new ItemStack(Items.COAL));
		tick(helper, collector);
		checkItem(helper, collector, 9, Items.COAL, 1);
		check(helper, relay.isEmpty(), "the relay took the coal");
		helper.succeed();
	}

	@GameTest
	public void aLockThatIsNoFuelIsThrownOut(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, 0);
		collector.setItem(0, new ItemStack(Items.REDSTONE));
		collector.setItem(10, new ItemStack(Items.DIRT, 3));
		tick(helper, collector);
		check(helper, collector.getItem(10).isEmpty(), "the lock is still there");
		checkDropped(helper, Items.DIRT, 3);
		helper.succeed();
	}

	/** One bucket of the two is used, and its empty bucket finds no slot. */
	@GameTest
	public void aPileOfOilBucketsLosesNone(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, (8192 - 2816) * 80);
		collector.setItem(0, new ItemStack(BuildCraftFluids.OIL_BUCKET, 2));
		collector.setItem(10, new ItemStack(Ee2Materials.AETERNALIS_FUEL));
		int value = Ee2Emc.of(new ItemStack(Ee2Materials.AETERNALIS_FUEL)) - Ee2Emc.of(new ItemStack(BuildCraftFluids.OIL_BUCKET));
		check(helper, value == 8192 - 2816, "a step of " + value + " EMC");
		tick(helper, collector);
		checkItem(helper, collector, 0, BuildCraftFluids.OIL_BUCKET, 1);
		checkItem(helper, collector, 9, Ee2Materials.AETERNALIS_FUEL, 1);
		checkDropped(helper, Items.BUCKET, 1);
		helper.succeed();
	}

	/** Only the 27 slots of the half beside it, and only one slot for the whole stack. */
	@GameTest
	public void aFullStackNeedsOneSlotOfTheHalfBesideTheCollector(GameTestHelper helper) {
		BlockPos near = MACHINE.east();
		BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
		helper.setBlock(near, chest.setValue(ChestBlock.TYPE, ChestType.LEFT));
		helper.setBlock(near.east(), chest.setValue(ChestBlock.TYPE, ChestType.RIGHT));
		// A lid that cannot open.
		helper.setBlock(near.above(), Blocks.STONE);
		Container half = helper.getBlockEntity(near, ChestBlockEntity.class);
		Container other = helper.getBlockEntity(near.east(), ChestBlockEntity.class);
		CollectorBlockEntity collector = fullOfMobiusFuel(helper);
		helper.assertBlockProperty(near, ChestBlock.TYPE, ChestType.LEFT);
		for (int slot = 0; slot < half.getContainerSize(); slot++) {
			half.setItem(slot, new ItemStack(Items.BEDROCK, 64));
		}
		half.setItem(4, new ItemStack(Ee2Materials.MOBIUS_FUEL, 32));
		half.setItem(5, new ItemStack(Ee2Materials.MOBIUS_FUEL, 32));
		tick(helper, collector);
		check(helper, collector.countItem(Ee2Materials.MOBIUS_FUEL) == 128 && other.isEmpty(), "it split a stack or used the other half");
		checkItem(helper, half, 4, Ee2Materials.MOBIUS_FUEL, 32);

		half.setItem(9, ItemStack.EMPTY);
		// Refused, the output moved into the grid: set the machine up again.
		collector.clearContent();
		collector = fullOfMobiusFuel(helper);
		tick(helper, collector);
		checkItem(helper, half, 9, Ee2Materials.MOBIUS_FUEL, 64);
		check(helper, collector.countItem(Ee2Materials.MOBIUS_FUEL) == 64 && other.isEmpty(), "the second stack left too");
		helper.succeed();
	}

	/** With the output full, the finished stacks of the grid and the output leave whole, on an equal stack or a free slot. */
	@GameTest
	public void fullStacksGoToTheChest(GameTestHelper helper) {
		CollectorBlockEntity collector = fullOfMobiusFuel(helper);
		helper.setBlock(MACHINE.above(), Blocks.CHEST);
		tick(helper, collector);
		Container chest = helper.getBlockEntity(MACHINE.above(), ChestBlockEntity.class);
		checkItem(helper, chest, 0, Ee2Materials.MOBIUS_FUEL, 64);
		checkItem(helper, chest, 1, Ee2Materials.MOBIUS_FUEL, 64);
		check(helper, collector.countItem(Ee2Materials.MOBIUS_FUEL) == 0, "the collector kept " + collector.countItem(Ee2Materials.MOBIUS_FUEL));
		checkItem(helper, collector, 0, Items.GLOWSTONE, 1);
		helper.succeed();
	}

	/** Two buckets piled in a slot go as one pile, and a third one does not fit on them. */
	@GameTest
	public void aPileOverTheLimitOfItsItemReachesTheChestWhole(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, 0);
		helper.setBlock(MACHINE.above(), Blocks.CHEST);
		collector.setItem(0, new ItemStack(Items.REDSTONE));
		collector.setItem(3, new ItemStack(BuildCraftFluids.OIL_BUCKET, 2));
		collector.setItem(9, new ItemStack(BuildCraftFluids.OIL_BUCKET));
		collector.setItem(10, new ItemStack(BuildCraftFluids.OIL_BUCKET));
		tick(helper, collector);
		Container chest = helper.getBlockEntity(MACHINE.above(), ChestBlockEntity.class);
		checkItem(helper, chest, 0, BuildCraftFluids.OIL_BUCKET, 2);
		checkItem(helper, chest, 1, BuildCraftFluids.OIL_BUCKET, 1);
		check(helper, collector.countItem(BuildCraftFluids.OIL_BUCKET) == 1, "only the lock stays");
		helper.succeed();
	}

	/** Glowstone waits in slot 0 for room in the output; a stack of Mobius Fuel is there and one in the grid. */
	private static CollectorBlockEntity fullOfMobiusFuel(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, 0);
		collector.setItem(0, new ItemStack(Items.GLOWSTONE));
		collector.setItem(8, new ItemStack(Ee2Materials.MOBIUS_FUEL, 64));
		collector.setItem(9, new ItemStack(Ee2Materials.MOBIUS_FUEL, 64));
		return collector;
	}

	/** Two stars piled in one slot stay two when the block breaks, on a shift-click and through a pipe. */
	@GameTest
	public void twoStarsInASlotLeaveAsTwo(GameTestHelper helper) {
		ItemStack stars = star(Ee2Klein.KLEIN_STAR_EIN, 1234);
		stars.setCount(2);
		CollectorBlockEntity collector = collector(helper, 0);
		collector.setItem(3, stars.copy());
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		AbstractContainerMenu menu = Objects.requireNonNull(collector.createMenu(1, player.getInventory(), player));
		// Menu index 2 is slot 3: level 1 lists its grid by columns.
		menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
		check(helper, collector.isEmpty() && points(player.getInventory()) == 2 * 1234, "shift-click: " + points(player.getInventory()));

		collector.setItem(0, stars.copy());
		check(helper, extract(helper, Direction.DOWN, stars) == 2 && collector.isEmpty(), "a pipe left " + collector.getItem(0));

		collector.setItem(3, stars.copy());
		helper.destroyBlock(MACHINE);
		checkDropped(helper, Ee2Klein.KLEIN_STAR_EIN, 2);
		helper.succeed();
	}

	/** Points of all the stars of a container. */
	private static long points(Container container) {
		long points = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			points += isStar(stack) ? KleinStarItem.points(stack) * stack.getCount() : 0;
		}
		return points;
	}

	// Saved state.

	/** Two stars in one slot, though a star does not stack, and a name: nothing is cut or forgotten. */
	@GameTest
	public void theCollectorGoesOnWhereItStopped(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, 12_345);
		ItemStack stars = star(Ee2Klein.KLEIN_STAR_EIN, 1234);
		stars.setCount(2);
		collector.setItem(3, stars.copy());
		ItemStack named = new ItemStack(Items.COAL, 7);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Mine"));
		collector.setItem(4, named.copy());
		collector.setItem(0, new ItemStack(Items.REDSTONE));
		check(helper, collector.receive(100, true), "a collector at work refused a packet");

		reload(helper, collector);

		CollectorBlockEntity again = collector(helper);
		check(helper, again != collector && again.store() == 12_345, "stored " + again.store());
		check(helper, ItemStack.matches(again.getItem(3), stars), "slot 3 holds " + again.getItem(3));
		check(helper, ItemStack.matches(again.getItem(4), named), "slot 4 holds " + again.getItem(4));
		CompoundTag saved = again.saveWithFullMetadata(helper.getLevel().registryAccess());
		check(helper, saved.getIntOr("accumulate", 0) == 100, "received " + saved);
		tick(helper, again);
		check(helper, ItemStack.matches(again.getItem(4), stars) && ItemStack.matches(again.getItem(5), named), "the grid did not move");
		helper.assertBlockProperty(MACHINE, EnergyMachineBlock.FACING, Direction.EAST);
		helper.succeed();
	}

	@GameTest
	public void breakingACollectorDropsWhatItHolds(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, 0);
		ItemStack star = star(Ee2Klein.KLEIN_STAR_ZWEI, 777);
		collector.setItem(2, star.copy());
		collector.setItem(10, new ItemStack(Items.COAL, 64));
		helper.destroyBlock(MACHINE);
		checkDropped(helper, Items.COAL, 64);
		check(helper, helper.getEntities(EntityTypes.ITEM, MACHINE, 3.0).stream().anyMatch(entity -> ItemStack.matches(entity.getItem(), star)),
				"the star lost its charge");
		helper.succeed();
	}

	@GameTest
	public void theFrontFacesThePlayerWhoPlacesIt(GameTestHelper helper) {
		helper.setBlock(MACHINE.below(), Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (Item item : List.of(Ee2Energy.ENERGY_COLLECTOR_ITEM, Ee2Energy.ANTIMATTER_RELAY_MK3_ITEM)) {
			for (Direction look : Direction.Plane.HORIZONTAL) {
				helper.setBlock(MACHINE, Blocks.AIR);
				player.setYRot(look.toYRot());
				helper.placeAt(player, new ItemStack(item), MACHINE.below(), Direction.UP);
				helper.assertBlockProperty(MACHINE, EnergyMachineBlock.FACING, look.getOpposite());
			}
		}
		helper.succeed();
	}

	// Relays.

	/** The 16 of a collector plus the bonus of 4 reach the next collector whole. */
	@GameTest(maxTicks = 400, skyAccess = true)
	public void aPacketCrossesARelayWithItsBonus(GameTestHelper helper) {
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, 0);
		CollectorBlockEntity from = place(helper, MACHINE.west(), Ee2Energy.ENERGY_COLLECTOR, CollectorBlockEntity.class);
		CollectorBlockEntity to = worker(helper, MACHINE.east());
		afterLight(helper, helper.startSequence()).thenExecute(() -> {
			// The machines ticked by themselves meanwhile: this puts away what the last packet brought.
			tick(helper, to);
			at(helper, ClockTimeMarkers.NOON, () -> tick(helper, from));
			check(helper, received(helper, MACHINE.east()) == 20, "it received " + received(helper, MACHINE.east()));
			tick(helper, relay);
			check(helper, relay.scaledEnergy() == 0, "the relay kept " + relay.scaledEnergy());
		}).thenSucceed();
	}

	@GameTest
	public void whatLeavesTheStockHasNoBonus(GameTestHelper helper) {
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, 128);
		worker(helper, MACHINE.east());
		tick(helper, relay);
		check(helper, received(helper, MACHINE.east()) == 64, "it received " + received(helper, MACHINE.east()));
		check(helper, relay.scaledEnergy() == 64, "left " + relay.scaledEnergy());
		helper.succeed();
	}

	/** Neither its stock nor a packet: the packet stays in the first. */
	@GameTest
	public void aRelayGivesNothingToARelay(GameTestHelper helper) {
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, 1000);
		RelayBlockEntity beside = place(helper, MACHINE.east(), Ee2Energy.ANTIMATTER_RELAY_MK3, RelayBlockEntity.class);
		check(helper, relay.receive(20, true), "a packet refused");
		tick(helper, relay);
		tick(helper, beside);
		check(helper, relay.scaledEnergy() == 1020 && beside.scaledEnergy() == 0, relay.scaledEnergy() + " and " + beside.scaledEnergy());
		helper.succeed();
	}

	@GameTest
	public void aStarInSlotZeroIsDrained(GameTestHelper helper) {
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, 0);
		relay.setItem(0, star(Ee2Klein.KLEIN_STAR_EIN, 1000));
		tick(helper, relay);
		check(helper, KleinStarItem.points(relay.getItem(0)) == 1000 - 64, "the star has " + KleinStarItem.points(relay.getItem(0)));
		check(helper, relay.scaledEnergy() == 64 * 80, "stock " + relay.scaledEnergy());
		helper.succeed();
	}

	/** Only with stock for the output of the level, and with more than the 80 of one point. */
	@GameTest
	public void theStarOfTheLastSlotIsChargedOnlyWithinTheOutput(GameTestHelper helper) {
		checkCharge(helper, Ee2Energy.ANTIMATTER_RELAY, 80, 0, 80);
		checkCharge(helper, Ee2Energy.ANTIMATTER_RELAY, 81, 1, 1);
		checkCharge(helper, Ee2Energy.ANTIMATTER_RELAY, 100 * 80, 64, 36 * 80);
		checkCharge(helper, Ee2Energy.ANTIMATTER_RELAY_MK2, 191, 0, 191);
		helper.succeed();
	}

	private static void checkCharge(GameTestHelper helper, RelayBlock block, int stock, long charged, int left) {
		RelayBlockEntity relay = relay(helper, block, stock);
		int last = relay.getContainerSize() - 1;
		relay.setItem(last, star(Ee2Klein.KLEIN_STAR_EIN, 0));
		tick(helper, relay);
		long points = KleinStarItem.points(relay.getItem(last));
		check(helper, points == charged && relay.scaledEnergy() == left, "with " + stock + ": star " + points + ", stock " + relay.scaledEnergy());
	}

	/** Two packets fit in the room of one, and what came since the last tick is lost with a reload. */
	@GameTest
	public void whatArrivesIsNeitherCountedNorSaved(GameTestHelper helper) {
		int max = 100_000 * 80;
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, max - 100);
		check(helper, relay.receive(100, true) && relay.receive(100, true), "a packet refused");
		reload(helper, relay);
		relay = helper.getBlockEntity(MACHINE, RelayBlockEntity.class);
		tick(helper, relay);
		check(helper, relay.scaledEnergy() == max - 100, "after a reload " + relay.scaledEnergy());
		check(helper, relay.receive(100, true) && relay.receive(100, true), "a packet refused");
		tick(helper, relay);
		check(helper, relay.scaledEnergy() == max + 100, "stock " + relay.scaledEnergy());
		check(helper, !relay.receive(100, true), "a full relay took a packet");
		helper.succeed();
	}

	/** One item every 20 ticks at level 1, also with a reload in between. */
	@GameTest
	public void aReloadKeepsTheTicksUntilTheNextBurn(GameTestHelper helper) {
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, 0);
		relay.setItem(0, new ItemStack(Items.COAL, 2));
		for (int i = 0; i < 5; i++) {
			tick(helper, relay);
		}
		checkItem(helper, relay, 0, Items.COAL, 1);
		reload(helper, relay);
		relay = helper.getBlockEntity(MACHINE, RelayBlockEntity.class);
		for (int i = 5; i < 20; i++) {
			tick(helper, relay);
		}
		checkItem(helper, relay, 0, Items.COAL, 1);
		tick(helper, relay);
		check(helper, relay.isEmpty() && relay.scaledEnergy() == 2 * 128 * 80, "after 21 ticks " + relay.getItem(0));
		helper.succeed();
	}

	/** Worth more than a level 1 holds: it stays in slot 0 before the coal; a level 2 burns it. */
	@GameTest
	public void darkMatterNeverBurnsInTheFirstLevel(GameTestHelper helper) {
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, 0);
		relay.setItem(0, new ItemStack(Ee2Materials.DARK_MATTER));
		relay.setItem(6, new ItemStack(Items.COAL, 8));
		for (int i = 0; i < 45; i++) {
			tick(helper, relay);
		}
		checkItem(helper, relay, 0, Ee2Materials.DARK_MATTER, 1);
		check(helper, relay.countItem(Items.COAL) == 8 && relay.scaledEnergy() == 0, "stock " + relay.scaledEnergy());

		relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY_MK2, 0);
		relay.setItem(0, new ItemStack(Ee2Materials.DARK_MATTER));
		tick(helper, relay);
		check(helper, relay.isEmpty() && relay.scaledEnergy() == 139_264 * 80, "stock " + relay.scaledEnergy());
		helper.succeed();
	}

	@GameTest
	public void anotherMachineTakesFromTheStockAllItAsksOrNothing(GameTestHelper helper) {
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, 1000);
		check(helper, !relay.takeScaled(1001) && relay.scaledEnergy() == 1000, "it gave more than it had");
		check(helper, !relay.takeScaled(-1) && relay.scaledEnergy() == 1000, "it took a negative amount");
		check(helper, relay.takeScaled(400) && relay.scaledEnergy() == 600, "left " + relay.scaledEnergy());
		reload(helper, relay);
		relay = helper.getBlockEntity(MACHINE, RelayBlockEntity.class);
		check(helper, relay.takeScaled(600) && relay.scaledEnergy() == 0, "left " + relay.scaledEnergy());
		helper.succeed();
	}

	/** Anything but a star through any face, in the last slot only at level 1. */
	@GameTest
	public void aPipeFillsARelay(GameTestHelper helper) {
		for (RelayBlock block : List.of(Ee2Energy.ANTIMATTER_RELAY, Ee2Energy.ANTIMATTER_RELAY_MK2, Ee2Energy.ANTIMATTER_RELAY_MK3)) {
			boolean first = block == Ee2Energy.ANTIMATTER_RELAY;
			for (Direction side : Direction.values()) {
				RelayBlockEntity relay = relay(helper, block, 0);
				int last = relay.getContainerSize() - 1;
				int open = first ? last + 1 : last;
				check(helper, insert(helper, side, new ItemStack(Items.BEDROCK, 64 * 30)) == 64L * open, block + " through " + side);
				check(helper, relay.getItem(last).isEmpty() != first, "the last slot holds " + relay.getItem(last));

				relay = relay(helper, block, 0);
				boolean top = side == Direction.UP;
				check(helper, insert(helper, side, star(Ee2Klein.KLEIN_STAR_EIN, 0)) == (top && first ? 1 : 0), "an empty star through " + side);
				relay.clearContent();
				check(helper, insert(helper, side, star(Ee2Klein.KLEIN_STAR_EIN, 50_000)) == (top ? 0 : 1), "a full star through " + side);
				check(helper, isStar(relay.getItem(0)) != top, "slot 0 holds " + relay.getItem(0));
			}
		}
		helper.succeed();
	}

	/** Stars only: the last slot's through the top, slot 0's through the rest, and through the top while something else lies in the last. */
	@GameTest
	public void aPipeTakesOnlyStarsFromARelay(GameTestHelper helper) {
		ItemStack drained = star(Ee2Klein.KLEIN_STAR_EIN, 5);
		ItemStack charged = star(Ee2Klein.KLEIN_STAR_EIN, 9);
		for (Direction side : Direction.values()) {
			boolean top = side == Direction.UP;
			RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, 0);
			relay.setItem(0, drained.copy());
			relay.setItem(1, new ItemStack(Items.COAL));
			check(helper, extract(helper, side, new ItemStack(Items.COAL)) == 0, "coal through " + side);
			check(helper, !top || extract(helper, side, drained) == 0, "slot 0 through the top with the last slot empty");
			relay.setItem(7, charged.copy());
			check(helper, extract(helper, side, top ? drained : charged) == 0, "the wrong star through " + side);
			check(helper, extract(helper, side, top ? charged : drained) == 1, "no star through " + side);
		}
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, 0);
		relay.setItem(0, drained.copy());
		relay.setItem(7, new ItemStack(Items.COAL));
		check(helper, extract(helper, Direction.UP, drained) == 1, "slot 0 through the top with coal in the last slot");
		helper.succeed();
	}

	// Automation.

	/** Any face: fuel from slot 0 on, never in the output nor the lock; a star only in slot 0. */
	@GameTest
	public void aPipePutsFuelAndAStarInACollector(GameTestHelper helper) {
		for (Direction side : Direction.values()) {
			CollectorBlockEntity collector = collector(helper, 0);
			check(helper, insert(helper, side, new ItemStack(Items.DIRT)) == 0, "it took dirt through " + side);
			check(helper, insert(helper, side, star(Ee2Klein.KLEIN_STAR_EIN, 0)) == 1 && isStar(collector.getItem(0)), "no star through " + side);
			check(helper, insert(helper, side, star(Ee2Klein.KLEIN_STAR_EIN, 0)) == 0, "a second star through " + side);
			for (int slot = 1; slot <= 8; slot++) {
				check(helper, insert(helper, side, new ItemStack(Items.COAL, 64)) == 64, "slot " + slot + " through " + side);
				checkItem(helper, collector, slot, Items.COAL, 64);
			}
			check(helper, insert(helper, side, new ItemStack(Items.COAL, 64)) == 0, "it filled the output or the lock through " + side);
		}
		helper.succeed();
	}

	/** Any face: the star of slot 0, and only what is finished from the rest; never the lock. */
	@GameTest
	public void aPipeTakesStarsAndFinishedFuelFromACollector(GameTestHelper helper) {
		for (Direction side : Direction.values()) {
			CollectorBlockEntity collector = collector(helper, 0);
			collector.setItem(0, star(Ee2Klein.KLEIN_STAR_EIN, 5));
			collector.setItem(1, new ItemStack(Items.REDSTONE, 4));
			collector.setItem(2, new ItemStack(Items.COAL, 5));
			collector.setItem(9, new ItemStack(Ee2Materials.AETERNALIS_FUEL, 6));
			check(helper, extract(helper, side, new ItemStack(Items.COAL)) == 0, "coal without a lock through " + side);
			collector.setItem(10, new ItemStack(Items.COAL, 7));
			check(helper, extract(helper, side, star(Ee2Klein.KLEIN_STAR_EIN, 5)) == 1, "the star through " + side);
			check(helper, extract(helper, side, new ItemStack(Items.REDSTONE)) == 0, "redstone through " + side);
			check(helper, extract(helper, side, new ItemStack(Items.COAL)) == 5, "coal through " + side);
			check(helper, extract(helper, side, new ItemStack(Ee2Materials.AETERNALIS_FUEL)) == 6, "Aeternalis Fuel through " + side);
			checkItem(helper, collector, 10, Items.COAL, 7);
		}
		helper.succeed();
	}

	/** A hopper obeys the rule of the pipes. */
	@GameTest(maxTicks = 60)
	public void aHopperObeysTheRuleOfThePipes(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, 0);
		collector.setItem(0, new ItemStack(Items.COAL));
		collector.setItem(9, new ItemStack(Ee2Materials.AETERNALIS_FUEL, 2));
		helper.setBlock(MACHINE.above(), Blocks.HOPPER);
		helper.setBlock(MACHINE.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.ENABLED, true));
		HopperBlockEntity above = helper.getBlockEntity(MACHINE.above(), HopperBlockEntity.class);
		HopperBlockEntity below = helper.getBlockEntity(MACHINE.below(), HopperBlockEntity.class);
		above.setItem(0, new ItemStack(Items.DIRT, 2));
		above.setItem(1, new ItemStack(Items.GUNPOWDER, 2));
		helper.runAfterDelay(40, () -> {
			check(helper, above.countItem(Items.DIRT) == 2 && above.countItem(Items.GUNPOWDER) == 0, "the hopper above holds " + above.getItem(0) + ", " + above.getItem(1));
			check(helper, below.countItem(Ee2Materials.AETERNALIS_FUEL) == 2, "below " + below.countItem(Ee2Materials.AETERNALIS_FUEL));
			check(helper, below.countItem(Items.COAL) + below.countItem(Items.GUNPOWDER) == 0, "the hopper below took fuel");
			helper.succeed();
		});
	}

	private static long insert(GameTestHelper helper, Direction side, ItemStack stack) {
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = storage(helper, side).insert(ItemVariant.of(stack), stack.getCount(), transaction);
			transaction.commit();
			return moved;
		}
	}

	/** Takes all it can of the item. */
	private static long extract(GameTestHelper helper, Direction side, ItemStack stack) {
		try (Transaction transaction = Transaction.openOuter()) {
			long moved = storage(helper, side).extract(ItemVariant.of(stack), Long.MAX_VALUE, transaction);
			transaction.commit();
			return moved;
		}
	}

	private static Storage<ItemVariant> storage(GameTestHelper helper, Direction side) {
		return Objects.requireNonNull(ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(MACHINE), side));
	}

	// Screens.

	/** In the Nether the light is known at once: 16. */
	@GameTest(dimension = "minecraft:the_nether")
	public void theCollectorScreenReadsWhatTheServerSends(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, 700_000);
		collector.setItem(0, star(Ee2Klein.KLEIN_STAR_ZWEI, 150_000));
		tick(helper, collector);
		CollectorMenu menu = clientMenu(helper, collector);
		check(helper, menu.sun() == 16 && menu.progress() == 24, "sun " + menu.sun() + ", progress " + menu.progress());
		check(helper, menu.storeGauge() == 42 && menu.kleinGauge() == 36, "gauges " + menu.storeGauge() + ", " + menu.kleinGauge());
		check(helper, menu.kleinPoints() == 150_000, "star " + menu.kleinPoints());
		check(helper, menu.store() == collector.store() && menu.store() > 0xFFFF, "store " + menu.store() + " of " + collector.store());
		check(helper, menu.showsKleinPoints(), "the points of a star at work are not written");

		// The gauge of the star stays after it leaves; the number does not.
		collector.setItem(0, ItemStack.EMPTY);
		tick(helper, collector);
		menu = clientMenu(helper, collector);
		check(helper, menu.kleinGauge() == 36 && !menu.showsKleinPoints() && menu.progress() == 0, "without the star " + menu.kleinGauge());

		collector = collector(helper, REDSTONE_TO_COAL / 2);
		collector.setItem(0, new ItemStack(Items.REDSTONE));
		collector.setItem(10, new ItemStack(Items.COAL));
		tick(helper, collector);
		check(helper, clientMenu(helper, collector).progress() == 12, "half way " + clientMenu(helper, collector).progress());

		// 48 times this charge does not fit in 32 bits.
		collector.setItem(0, star(Ee2Klein.KLEIN_STAR_OMEGA, 50_000_000));
		tick(helper, collector);
		menu = clientMenu(helper, collector);
		check(helper, menu.kleinGauge() < 0 && menu.kleinPoints() == 50_000_000, "a big charge " + menu.kleinGauge());
		helper.succeed();
	}

	@GameTest
	public void theRelayScreenReadsWhatTheServerSends(GameTestHelper helper) {
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, 1_000_000);
		relay.setItem(0, star(Ee2Klein.KLEIN_STAR_ZWEI, 150_000));
		relay.setItem(7, star(Ee2Klein.KLEIN_STAR_ZWEI, 100_000));
		tick(helper, relay);
		RelayMenu menu = clientMenu(helper, relay);
		check(helper, menu.burnGauge() == 0 && menu.chargeArrow() == 24, "flame " + menu.burnGauge() + ", arrow " + menu.chargeArrow());
		check(helper, menu.drainGauge() == 22 && menu.chargeGauge() == 15 && menu.stockGauge() == 12,
				"gauges " + menu.drainGauge() + ", " + menu.chargeGauge() + ", " + menu.stockGauge());
		check(helper, menu.drainPoints() == 150_000 && menu.chargePoints() == 100_000, "stars " + menu.drainPoints() + ", " + menu.chargePoints());
		check(helper, menu.stock() == relay.scaledEnergy() && menu.stock() > 0xFFFF, "stock " + menu.stock() + " of " + relay.scaledEnergy());

		ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
		worn.setDamageValue(1);
		for (ItemStack unlit : List.of(new ItemStack(Items.BEDROCK), worn)) {
			checkFlame(helper, unlit, 0);
		}
		for (ItemStack lit : List.of(new ItemStack(Items.COAL), new ItemStack(Items.IRON_PICKAXE), star(Ee2Klein.KLEIN_STAR_EIN, 0))) {
			checkFlame(helper, lit, 12);
		}
		helper.succeed();
	}

	private static void checkFlame(GameTestHelper helper, ItemStack stack, int height) {
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY, 0);
		relay.setItem(0, stack.copy());
		tick(helper, relay);
		RelayMenu menu = clientMenu(helper, relay);
		check(helper, menu.burnGauge() == height && menu.chargeArrow() == 0, stack + " gives a flame of " + menu.burnGauge());
	}

	@GameTest
	public void onlyAStandingPlayerOpensThem(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(player));
		player.snapTo(Vec3.atCenterOf(helper.absolutePos(MACHINE.above())));
		for (Block block : List.of(Ee2Energy.ENERGY_COLLECTOR, Ee2Energy.ENERGY_COLLECTOR_MK2, Ee2Energy.ENERGY_COLLECTOR_MK3,
				Ee2Energy.ANTIMATTER_RELAY, Ee2Energy.ANTIMATTER_RELAY_MK2, Ee2Energy.ANTIMATTER_RELAY_MK3)) {
			helper.setBlock(MACHINE, block);
			player.setShiftKeyDown(true);
			helper.useBlock(MACHINE, player);
			check(helper, player.containerMenu == player.inventoryMenu, "a sneaking player opened " + block);
			player.setShiftKeyDown(false);
			helper.useBlock(MACHINE, player);
			boolean right = block instanceof CollectorBlock collector
					? player.containerMenu instanceof CollectorMenu menu && menu.collectorLevel() == collector.collectorLevel()
					: player.containerMenu instanceof RelayMenu relay && relay.relayLevel() == ((RelayBlock) block).relayLevel();
			check(helper, right, block + " opened " + player.containerMenu);
			player.closeContainer();
		}
		helper.succeed();
	}

	/** Shift-click: fuel goes to the grid from its end, but its last slot; no way leads to the last slot of the hotbar. */
	@GameTest
	public void quickMovesOfACollector(GameTestHelper helper) {
		CollectorBlockEntity collector = collector(helper, 0);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Inventory inventory = player.getInventory();
		AbstractContainerMenu menu = Objects.requireNonNull(collector.createMenu(1, inventory, player));
		inventory.setItem(9, new ItemStack(Items.COAL, 3));
		inventory.setItem(10, new ItemStack(Items.DIRT, 4));
		menu.quickMoveStack(player, 11);
		checkItem(helper, collector, 6, Items.COAL, 3);
		menu.quickMoveStack(player, 12);
		checkItem(helper, inventory, 0, Items.DIRT, 4);
		check(helper, menu.quickMoveStack(player, 38).isEmpty(), "dirt left the hotbar");
		checkItem(helper, inventory, 0, Items.DIRT, 4);
		collector.setItem(10, new ItemStack(Items.REDSTONE, 5));
		menu.quickMoveStack(player, 10);
		checkItem(helper, inventory, 7, Items.REDSTONE, 5);
		menu.quickMoveStack(player, 38 + 7);
		checkItem(helper, collector, 4, Items.REDSTONE, 5);
		helper.succeed();
	}

	/** Shift-click: an item with a value goes to the grid from its end; the last slot of a level 2 stops at the sixth of the hotbar. */
	@GameTest
	public void quickMovesOfARelay(GameTestHelper helper) {
		RelayBlockEntity relay = relay(helper, Ee2Energy.ANTIMATTER_RELAY_MK2, 0);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Inventory inventory = player.getInventory();
		AbstractContainerMenu menu = Objects.requireNonNull(relay.createMenu(1, inventory, player));
		inventory.setItem(9, new ItemStack(Items.COAL, 3));
		inventory.setItem(10, new ItemStack(Items.BEDROCK, 4));
		menu.quickMoveStack(player, 14);
		checkItem(helper, relay, 12, Items.COAL, 3);
		menu.quickMoveStack(player, 15);
		checkItem(helper, inventory, 0, Items.BEDROCK, 4);
		menu.quickMoveStack(player, 41);
		checkItem(helper, inventory, 9, Items.BEDROCK, 4);
		relay.setItem(13, star(Ee2Klein.KLEIN_STAR_EIN, 9));
		menu.quickMoveStack(player, 13);
		check(helper, isStar(inventory.getItem(5)), "the star of the last slot is not in the sixth of the hotbar");
		menu.quickMoveStack(player, 12);
		checkItem(helper, inventory, 10, Items.COAL, 3);
		helper.succeed();
	}

	/** Two stars in a slot reach the screen as two. */
	@GameTest
	public void aSlotOverTheLimitOfItsItemReachesTheScreen(GameTestHelper helper) {
		ItemStack stars = star(Ee2Klein.KLEIN_STAR_EIN, 0);
		stars.setCount(2);
		Inventory inventory = helper.makeMockPlayer(GameType.SURVIVAL).getInventory();
		CollectorMenu menu = CollectorMenu.client(1, inventory, CollectorLevel.MK1);
		menu.getSlot(3).set(stars.copy());
		check(helper, menu.getSlot(3).getItem().getCount() == 2, "the screen shows " + menu.getSlot(3).getItem());
		helper.succeed();
	}

	private static CollectorMenu clientMenu(GameTestHelper helper, CollectorBlockEntity collector) {
		CollectorMenu menu = CollectorMenu.client(1, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), collector.collectorLevel());
		send(CollectorMenu.data(collector), menu);
		menu.getSlot(0).set(collector.getItem(0).copy());
		return menu;
	}

	private static RelayMenu clientMenu(GameTestHelper helper, RelayBlockEntity relay) {
		RelayMenu menu = RelayMenu.client(1, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), relay.relayLevel());
		send(RelayMenu.data(relay), menu);
		return menu;
	}

	/** The packet of a data slot carries 16 bits with their sign. */
	private static void send(ContainerData data, AbstractContainerMenu menu) {
		for (int i = 0; i < data.getCount(); i++) {
			menu.setData(i, (short) data.get(i));
		}
	}

	// Kit.

	/** A fresh collector of level 1 facing east with this much stored. */
	private static CollectorBlockEntity collector(GameTestHelper helper, int store) {
		helper.setBlock(MACHINE, Blocks.AIR);
		CollectorBlockEntity collector = place(helper, MACHINE, Ee2Energy.ENERGY_COLLECTOR, CollectorBlockEntity.class);
		reloadWith(helper, collector, "sunTime", store);
		return collector(helper);
	}

	private static CollectorBlockEntity collector(GameTestHelper helper) {
		return helper.getBlockEntity(MACHINE, CollectorBlockEntity.class);
	}

	/** A fresh relay with this much in stock. */
	private static RelayBlockEntity relay(GameTestHelper helper, RelayBlock block, int stock) {
		helper.setBlock(MACHINE, Blocks.AIR);
		reloadWith(helper, place(helper, MACHINE, block, RelayBlockEntity.class), "scaledEnergy", stock);
		return helper.getBlockEntity(MACHINE, RelayBlockEntity.class);
	}

	/** A collector that takes packets: it has a star to charge. */
	private static CollectorBlockEntity worker(GameTestHelper helper, BlockPos pos) {
		CollectorBlockEntity collector = place(helper, pos, Ee2Energy.ENERGY_COLLECTOR, CollectorBlockEntity.class);
		collector.setItem(0, star(Ee2Klein.KLEIN_STAR_OMEGA, 0));
		return collector;
	}

	/** Scaled EMC a collector received since its last tick. */
	private static int received(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, CollectorBlockEntity.class).saveWithFullMetadata(helper.getLevel().registryAccess())
				.getIntOr("accumulate", 0);
	}

	private static <T extends BlockEntity> T place(GameTestHelper helper, BlockPos pos, Block block, Class<T> type) {
		helper.setBlock(pos, block.defaultBlockState().setValue(EnergyMachineBlock.FACING, Direction.EAST));
		return helper.getBlockEntity(pos, type);
	}

	private static ItemStack star(Item item, long points) {
		ItemStack star = new ItemStack(item);
		KleinStarItem.setPoints(star, points);
		return star;
	}

	private static boolean isStar(ItemStack stack) {
		return stack.getItem() instanceof KleinStarItem;
	}

	/** Runs the machine's own ticker once. */
	private static void tick(GameTestHelper helper, EnergyMachineBlockEntity machine) {
		ServerLevel level = helper.getLevel();
		BlockState state = machine.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(level, machine.getType());
		Objects.requireNonNull(ticker).tick(level, machine.getBlockPos(), state, machine);
	}

	private static void reload(GameTestHelper helper, EnergyMachineBlockEntity machine) {
		load(helper, machine, machine.saveWithFullMetadata(helper.getLevel().registryAccess()));
	}

	/** Puts in the machine's place what its saved data gives with this value changed. */
	private static void reloadWith(GameTestHelper helper, EnergyMachineBlockEntity machine, String key, int value) {
		CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
		saved.putInt(key, value);
		load(helper, machine, saved);
	}

	private static void load(GameTestHelper helper, EnergyMachineBlockEntity machine, CompoundTag saved) {
		BlockEntity loaded = Objects.requireNonNull(machine.getType().create(machine.getBlockPos(), machine.getBlockState()));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().setBlockEntity(loaded);
	}

	/** Runs at this hour in clear weather and puts the clock and the rain back: the tests beside this one share them. */
	private static void at(GameTestHelper helper, ResourceKey<ClockTimeMarker> hour, Runnable action) {
		ServerLevel level = helper.getLevel();
		Holder<WorldClock> clock = level.dimensionType().defaultClock().orElseThrow();
		long before = level.clockManager().getInstance(clock).totalTicks();
		float rain = level.getRainLevel(1.0F);
		level.clockManager().moveToTimeMarker(clock, hour);
		level.setRainLevel(0.0F);
		refreshSky(level);
		try {
			action.run();
		} finally {
			level.clockManager().setTotalTicks(clock, before);
			level.setRainLevel(rain);
			refreshSky(level);
		}
	}

	private static void refreshSky(ServerLevel level) {
		level.environmentAttributes().invalidateTickCache();
		level.updateSkyBrightness();
	}

	private static void checkItem(GameTestHelper helper, Container container, int slot, Item item, int count) {
		ItemStack stack = container.getItem(slot);
		check(helper, stack.is(item) && stack.getCount() == count, "slot " + slot + " holds " + stack + ", expected " + count + " " + item);
	}

	private static void checkDropped(GameTestHelper helper, Item item, int count) {
		int found = helper.getEntities(EntityTypes.ITEM, MACHINE, 3.0).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item))
				.mapToInt(ItemStack::getCount).sum();
		check(helper, found == count, "dropped " + found + " " + item + ", expected " + count);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, message);
	}
}
