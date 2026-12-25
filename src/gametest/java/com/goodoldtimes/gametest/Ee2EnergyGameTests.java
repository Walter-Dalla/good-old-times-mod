package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.ee2.CollectorBlock;
import com.goodoldtimes.ee2.CollectorBlockEntity;
import com.goodoldtimes.ee2.Ee2Chest;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Energy;
import com.goodoldtimes.ee2.Ee2Klein;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.EnergyMachineBlock;
import com.goodoldtimes.ee2.EnergyMachineBlockEntity;
import com.goodoldtimes.ee2.KleinStarItem;
import com.goodoldtimes.ee2.RelayBlockEntity;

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
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of the energy collectors and relays of Equivalent Exchange 2. */
public class Ee2EnergyGameTests {
	private static final BlockPos MACHINE = new BlockPos(3, 2, 3);
	private static final List<CollectorBlock> COLLECTORS = List.of(Ee2Energy.ENERGY_COLLECTOR, Ee2Energy.ENERGY_COLLECTOR_MK2,
			Ee2Energy.ENERGY_COLLECTOR_MK3);
	/** Ticks until the light of a placed or removed block has spread. */
	private static final int LIGHT_DELAY = 15;
	/** Scaled units from a redstone (64 EMC) to a coal (128 EMC). */
	private static final int REDSTONE_TO_COAL = 64 * 80;

	// Light and production.

	@GameTest(maxTicks = 100, skyAccess = true)
	public void atNoonUnderTheSkyTheyMake16And48And160(GameTestHelper helper) {
		produces(helper, () -> { }, action -> at(helper, ClockTimeMarkers.NOON, action), 16, 48, 160);
	}

	/** Each lights the block above itself with its own light less 1, more than the 4 of the night sky. */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void atNightTheyWorkByTheirOwnLight(GameTestHelper helper) {
		produces(helper, () -> { }, action -> at(helper, ClockTimeMarkers.MIDNIGHT, action), 7, 33, 150);
	}

	@GameTest(maxTicks = 100)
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
	@GameTest(maxTicks = 100, skyAccess = true)
	public void withAFullBlockOnTopTheyMakeTheLeast(GameTestHelper helper) {
		produces(helper, () -> helper.setBlock(MACHINE.above(), Blocks.STONE), action -> at(helper, ClockTimeMarkers.NOON, action), 1, 3, 10);
	}

	@GameTest(maxTicks = 100, skyAccess = true)
	public void underASlabAStairOrFarmlandTheLightBesideItCounts(GameTestHelper helper) {
		GameTestSequence steps = helper.startSequence();
		for (Block cover : List.of(Blocks.STONE_SLAB, Blocks.OAK_STAIRS, Blocks.FARMLAND)) {
			steps.thenExecute(() -> {
				helper.setBlock(MACHINE, Ee2Energy.ENERGY_COLLECTOR);
				helper.setBlock(MACHINE.above(), cover);
			}).thenExecuteAfter(LIGHT_DELAY, () -> at(helper, ClockTimeMarkers.NOON, () -> checkProduction(helper, 16, "under " + cover)));
		}
		steps.thenSucceed();
	}

	@GameTest(maxTicks = 100, dimension = "minecraft:the_nether")
	public void inTheNetherTheyMakeTheMostUnderAFullBlockToo(GameTestHelper helper) {
		produces(helper, () -> helper.setBlock(MACHINE.above(), Blocks.STONE), Runnable::run, 16, 48, 160);
	}

	@GameTest(maxTicks = 100, dimension = "minecraft:the_end", skyAccess = true)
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
			steps.thenExecute(() -> helper.setBlock(MACHINE, block))
					.thenExecuteAfter(LIGHT_DELAY, () -> during.accept(() -> checkProduction(helper, made, block.toString())));
		}
		steps.thenSucceed();
	}

	private static void checkProduction(GameTestHelper helper, int expected, String what) {
		CollectorBlockEntity collector = helper.getBlockEntity(MACHINE, CollectorBlockEntity.class);
		int before = collector.store();
		tick(helper, collector);
		check(helper, collector.store() - before == expected, what + " made " + (collector.store() - before) + ", expected " + expected);
	}

	// Packets.

	/** 16 in two parts of 8, each with the bonus of the relay that takes it. */
	@GameTest(maxTicks = 60, skyAccess = true)
	public void betweenTwoRelaysEachGetsHalfAndItsOwnBonus(GameTestHelper helper) {
		helper.setBlock(MACHINE, Ee2Energy.ENERGY_COLLECTOR);
		helper.runAfterDelay(LIGHT_DELAY, () -> {
			RelayBlockEntity west = place(helper, MACHINE.west(), Ee2Energy.ANTIMATTER_RELAY, RelayBlockEntity.class);
			RelayBlockEntity east = place(helper, MACHINE.east(), Ee2Energy.ANTIMATTER_RELAY_MK2, RelayBlockEntity.class);
			CollectorBlockEntity collector = helper.getBlockEntity(MACHINE, CollectorBlockEntity.class);
			int store = collector.store();
			at(helper, ClockTimeMarkers.NOON, () -> tick(helper, collector));
			tick(helper, west);
			tick(helper, east);
			check(helper, west.scaledEnergy() == 8 + 4 && east.scaledEnergy() == 8 + 12, "got " + west.scaledEnergy() + " and " + east.scaledEnergy());
			check(helper, collector.store() == store, "the collector kept " + (collector.store() - store));
			helper.succeed();
		});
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
