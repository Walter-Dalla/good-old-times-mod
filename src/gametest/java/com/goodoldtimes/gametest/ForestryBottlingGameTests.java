package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Objects;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.forestry.FactoryMachineBlockEntity;
import com.goodoldtimes.forestry.ForestryBottling;
import com.goodoldtimes.forestry.ForestryError;
import com.goodoldtimes.forestry.RainTankBlockEntity;
import com.goodoldtimes.forestry.RainTankMenu;
import com.goodoldtimes.forestry.factory.RainTankRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * In-world checks of Forestry's bottler and rain tank. The weather belongs to the whole test level,
 * which other tests share: {@link #run} sets it, ticks the machine as often as asked within one
 * game tick and puts it back.
 */
public class ForestryBottlingGameTests {
	/** The machine under test, far enough from the walls for the biome of the test area to hold. */
	private static final BlockPos MACHINE = new BlockPos(4, 2, 4);
	/** Ticks the light engine is given to follow the blocks placed. */
	private static final int LIGHT_TICKS = 10;
	/** Ticks a hopper is given to pass one item. */
	private static final int HOPPER_TICKS = 20;
	/** Work steps of one container in the rain tank: one starts the fill, ten count it. */
	private static final int FILL_STEPS = 11;

	/** The class is registered and the game runs it. */
	@GameTest
	public void shellLoads(GameTestHelper helper) {
		helper.succeed();
	}

	/** Rain, a biome where it falls, open sky: 10 units on each tick, and no error. */
	@GameTest(skyAccess = true)
	public void rainTankGainsTenWaterPerTickInRain(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			int before = tank.rule().tank().amount();
			run(helper, tank, 7, true);
			checkError(helper, tank, ForestryError.OK);
			check(helper, tank.rule().tank().amount() - before == 70, "gained " + (tank.rule().tank().amount() - before));
			check(helper, RainTankRule.WATER.equals(tank.rule().tank().fluid()), "fluid " + tank.rule().tank().fluid());
			tank.rule().tank().setAmount(RainTankRule.TANK_CAPACITY - 5);
			run(helper, tank, 2, true);
			check(helper, tank.rule().tank().amount() == RainTankRule.TANK_CAPACITY, "full at " + tank.rule().tank().amount());
			helper.succeed();
		});
	}

	/** A stone two blocks up covers it: no sky, in the rain and in clear weather, and no water. */
	@GameTest(skyAccess = true)
	public void rainTankReportsNoSkyUnderARoof(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		helper.setBlock(MACHINE.above(2), Blocks.STONE);
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			for (boolean rain : new boolean[] {true, false}) {
				checkGathersNothing(helper, tank, rain, ForestryError.NO_SKY);
			}
			helper.succeed();
		});
	}

	/** Open sky in a biome where rain falls, but clear weather. */
	@GameTest(skyAccess = true)
	public void rainTankReportsNotRainingInClearWeather(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			checkGathersNothing(helper, tank, false, ForestryError.NOT_RAINING);
			helper.succeed();
		});
	}

	/** Where nothing falls and where snow does, the biome is the reason, whatever the weather. */
	@GameTest(skyAccess = true)
	public void rainTankRefusesADesertAndASnowyBiome(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.DESERT);
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			for (ResourceKey<Biome> biome : List.of(Biomes.DESERT, Biomes.SNOWY_PLAINS)) {
				helper.setBiome(biome);
				check(helper, helper.getLevel().getBiome(tank.getBlockPos()).is(biome), "the biome is not " + biome);
				for (boolean rain : new boolean[] {true, false}) {
					checkGathersNothing(helper, tank, rain, ForestryError.INVALID_BIOME);
				}
			}
			helper.setBiome(Biomes.PLAINS);
			run(helper, tank, 1, true);
			checkError(helper, tank, ForestryError.OK);
			helper.succeed();
		});
	}

	/**
	 * A bucket and 2500 units: the first step takes both the bucket and 1000 units, the eleventh
	 * gives the water bucket, and each uses exactly 30 MJ; the twelfth finds nothing and uses none.
	 */
	@GameTest
	public void rainTankFillsABucketWithEnergy(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		settle(helper, tank);
		tank.rule().tank().fill(RainTankRule.WATER, 2500, true);
		tank.setItem(RainTankRule.EMPTY_SLOT, new ItemStack(Items.BUCKET));
		MjReceiver receiver = BuildCraftEnergy.MJ.find(helper.getLevel(), tank.getBlockPos(), null);
		check(helper, receiver != null && receiver.minReceived() == 5 && receiver.maxReceived() == 30, "the MJ receiver");
		receiver.receive(29.0F, MjSide.values()[0]);
		run(helper, tank, 3, false);
		check(helper, tank.rule().fillingTime() == 0 && tank.mj().stored() == 29.0F, "worked on 29 MJ");
		for (int step = 1; step <= FILL_STEPS; step++) {
			check(helper, tank.getItem(RainTankRule.PRODUCT_SLOT).isEmpty(), "filled before step " + step);
			check(helper, poweredStep(helper, tank) == 30.0F, "step " + step + " did not use 30 MJ");
			check(helper, tank.getItem(RainTankRule.EMPTY_SLOT).isEmpty(), "the empty bucket stayed at step " + step);
			check(helper, tank.rule().tank().amount() == 1500, "tank " + tank.rule().tank().amount() + " at step " + step);
		}
		checkSlot(helper, tank, RainTankRule.PRODUCT_SLOT, Items.WATER_BUCKET, 1);
		check(helper, poweredStep(helper, tank) == 0.0F, "a step with nothing to do used MJ");
		helper.succeed();
	}

	/** A glass bottle takes a whole bucket of water too, and comes out as the game's bottle of water. */
	@GameTest
	public void rainTankFillsAGlassBottle(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		settle(helper, tank);
		tank.rule().tank().fill(RainTankRule.WATER, 3000, true);
		tank.setItem(RainTankRule.EMPTY_SLOT, new ItemStack(Items.GLASS_BOTTLE, 2));
		for (int step = 0; step < FILL_STEPS; step++) {
			poweredStep(helper, tank);
		}
		checkSlot(helper, tank, RainTankRule.PRODUCT_SLOT, Items.POTION, 1);
		PotionContents contents = tank.getItem(RainTankRule.PRODUCT_SLOT).getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
		check(helper, contents.is(Potions.WATER), "the bottle holds " + contents);
		check(helper, tank.rule().tank().amount() == 2000, "tank " + tank.rule().tank().amount());
		// a bottle of water does not stack: the second waits for the slot
		check(helper, poweredStep(helper, tank) == 0.0F, "a second fill started with the product slot full");
		checkSlot(helper, tank, RainTankRule.EMPTY_SLOT, Items.GLASS_BOTTLE, 1);
		helper.succeed();
	}

	/** Water and a bucket but no MJ: nothing moves. */
	@GameTest
	public void rainTankDoesNothingWithoutEnergy(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		tank.rule().tank().fill(RainTankRule.WATER, 2500, true);
		tank.setItem(RainTankRule.EMPTY_SLOT, new ItemStack(Items.BUCKET));
		run(helper, tank, 3 * FILL_STEPS, false);
		check(helper, tank.rule().tank().amount() == 2500 && tank.rule().fillingTime() == 0, "the tank worked without energy");
		checkSlot(helper, tank, RainTankRule.EMPTY_SLOT, Items.BUCKET, 1);
		check(helper, tank.getItem(RainTankRule.PRODUCT_SLOT).isEmpty(), "a product without energy");
		helper.succeed();
	}

	/** From every face: lava is refused, water goes in up to 30000 units and comes out, and an abort undoes it. */
	@GameTest
	public void pipeSideStorageTakesWaterOnlyAndDrains(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		FluidVariant water = FluidVariant.of(Fluids.WATER);
		long unit = FactoryMachineBlockEntity.DROPLETS_PER_UNIT;
		for (Direction side : Direction.values()) {
			tank.rule().tank().setAmount(0);
			Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), tank.getBlockPos(), side);
			check(helper, storage != null && storage.supportsInsertion() && storage.supportsExtraction(), "closed on " + side);
			try (Transaction transaction = Transaction.openOuter()) {
				check(helper, storage.insert(FluidVariant.of(Fluids.LAVA), 1000 * unit, transaction) == 0, "took lava on " + side);
				check(helper, storage.insert(water, 1000 * unit, transaction) == 1000 * unit, "refused water on " + side);
			}
			check(helper, tank.rule().tank().amount() == 0, "an aborted fill left " + tank.rule().tank().amount());
			try (Transaction transaction = Transaction.openOuter()) {
				check(helper, storage.insert(water, 40000 * unit, transaction) == 30000 * unit, "capacity on " + side);
				check(helper, storage.extract(FluidVariant.of(Fluids.LAVA), unit, transaction) == 0, "gave lava on " + side);
				check(helper, storage.extract(water, 400 * unit + unit / 2, transaction) == 400 * unit, "drained wrong on " + side);
				transaction.commit();
			}
			check(helper, tank.rule().tank().amount() == 29600, "tank " + tank.rule().tank().amount() + " on " + side);
		}
		helper.succeed();
	}

	/**
	 * A hopper above passes the bucket and keeps the cobblestone; filled, the bucket goes to the
	 * hopper below. A side takes only empty containers for water and gives only the product.
	 */
	@GameTest(maxTicks = 3 * HOPPER_TICKS)
	public void hopperFeedsEmptyBucketsAndTakesFilled(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		helper.setBlock(MACHINE.above(), Blocks.HOPPER);
		helper.setBlock(MACHINE.below(), Blocks.HOPPER);
		HopperBlockEntity above = helper.getBlockEntity(MACHINE.above(), HopperBlockEntity.class);
		HopperBlockEntity below = helper.getBlockEntity(MACHINE.below(), HopperBlockEntity.class);
		above.setItem(0, new ItemStack(Items.COBBLESTONE));
		above.setItem(1, new ItemStack(Items.BUCKET));
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			checkSlot(helper, tank, RainTankRule.EMPTY_SLOT, Items.BUCKET, 1);
			check(helper, above.getItem(0).is(Items.COBBLESTONE), "the hopper passed the cobblestone");
			check(helper, below.isEmpty(), "the empty bucket left");
			for (Direction side : Direction.values()) {
				Storage<ItemVariant> storage = Objects.requireNonNull(ItemStorage.SIDED.find(helper.getLevel(), tank.getBlockPos(), side));
				try (Transaction transaction = Transaction.openOuter()) {
					check(helper, storage.insert(ItemVariant.of(Items.WATER_BUCKET), 1, transaction) == 0, "took a full bucket on " + side);
					check(helper, storage.insert(ItemVariant.of(Items.BUCKET), 1, transaction) == 1, "refused a bucket on " + side);
					check(helper, storage.extract(ItemVariant.of(Items.BUCKET), 1, transaction) == 0, "gave an empty bucket on " + side);
				}
			}
			tank.rule().tank().fill(RainTankRule.WATER, 1000, true);
			for (int step = 0; step < FILL_STEPS; step++) {
				poweredStep(helper, tank);
			}
			checkSlot(helper, tank, RainTankRule.PRODUCT_SLOT, Items.WATER_BUCKET, 1);
			helper.runAfterDelay(HOPPER_TICKS, () -> {
				check(helper, tank.getItem(RainTankRule.PRODUCT_SLOT).isEmpty(), "the product stayed");
				check(helper, below.hasAnyMatching(stack -> stack.is(Items.WATER_BUCKET)), "the hopper below has no water bucket");
				helper.succeed();
			});
		});
	}

	/**
	 * Saved four steps into a fill and loaded into a new block entity, the rain tank keeps its
	 * water, MJ and slots and gives the bucket after the seven steps left; a product waiting for
	 * its slot comes back too.
	 */
	@GameTest
	public void fieldsSurviveSaveAndLoad(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		tank.rule().tank().fill(RainTankRule.WATER, 2500, true);
		tank.setItem(RainTankRule.EMPTY_SLOT, new ItemStack(Items.BUCKET, 3));
		for (int step = 0; step < 4; step++) {
			poweredStep(helper, tank);
		}
		tank.mj().setStored(55.5F);
		RainTankBlockEntity back = reloaded(helper, tank);
		check(helper, back.mj().stored() == 55.5F, "MJ " + back.mj().stored());
		check(helper, back.rule().tank().amount() == 1500, "tank " + back.rule().tank().amount());
		check(helper, back.rule().fillingTime() == 7 && back.rule().fillingTotalTime() == 10,
				"steps " + back.rule().fillingTime() + " of " + back.rule().fillingTotalTime());
		checkSlot(helper, back, RainTankRule.EMPTY_SLOT, Items.BUCKET, 2);
		for (int step = 0; step < 7; step++) {
			check(helper, back.getItem(RainTankRule.PRODUCT_SLOT).isEmpty(), "filled " + step + " steps after the load");
			poweredStep(helper, back);
		}
		checkSlot(helper, back, RainTankRule.PRODUCT_SLOT, Items.WATER_BUCKET, 1);

		tank.rule().restore(200, 0, 10, "minecraft:bucket", "minecraft:water_bucket");
		RainTankBlockEntity waiting = reloaded(helper, tank);
		check(helper, "minecraft:water_bucket".equals(waiting.rule().pendingProduct()), "pending " + waiting.rule().pendingProduct());
		check(helper, "minecraft:bucket".equals(waiting.rule().usedEmpty()), "used empty " + waiting.rule().usedEmpty());
		poweredStep(helper, waiting);
		checkSlot(helper, waiting, RainTankRule.PRODUCT_SLOT, Items.WATER_BUCKET, 1);
		helper.succeed();
	}

	/** The screen's menu reads back the water (a full tank included), its fluid, both step counts and each error. */
	@GameTest(skyAccess = true)
	public void everyMenuValueIsReadBack(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		RainTankMenu menu = RainTankMenu.server(0, player.getInventory(), tank);
		check(helper, menu.tankFluid(0) == null, "a new tank reads " + menu.tankFluid(0));
		helper.runAfterDelay(LIGHT_TICKS, () -> {
			for (int water : new int[] {300, RainTankRule.TANK_CAPACITY}) {
				tank.rule().restore(water, 7, 10, "minecraft:bucket", null);
				check(helper, menu.water() == water, "water " + water + " read as " + menu.water());
			}
			check(helper, menu.tankFluid(0) == Fluids.WATER, "fluid " + menu.tankFluid(0));
			check(helper, menu.fillingTime() == 7, "steps left " + menu.fillingTime());
			check(helper, menu.fillingTotalTime() == 10, "steps " + menu.fillingTotalTime());
			run(helper, tank, 1, true);
			check(helper, menu.error() == ForestryError.OK, "error " + menu.error());
			run(helper, tank, 1, false);
			check(helper, menu.error() == ForestryError.NOT_RAINING, "error " + menu.error());
			helper.setBiome(Biomes.DESERT);
			run(helper, tank, 1, false);
			check(helper, menu.error() == ForestryError.INVALID_BIOME, "error " + menu.error());
			check(helper, RainTankMenu.client(0, player.getInventory()).slots.size() == menu.slots.size(), "the client has other slots");
			helper.succeed();
		});
	}

	/** By hand nothing goes into the product slot, not even merged by a shift-click; the product comes out. */
	@GameTest
	public void handNeverFillsTheProductSlot(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		tank.setItem(RainTankRule.PRODUCT_SLOT, new ItemStack(Items.COBBLESTONE));
		player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 5));
		RainTankMenu menu = RainTankMenu.server(0, player.getInventory(), tank);
		check(helper, !menu.getSlot(RainTankRule.PRODUCT_SLOT).mayPlace(new ItemStack(Items.COBBLESTONE)), "the product slot takes items");
		// the first hotbar slot comes after the two of the machine and the 27 of the inventory
		menu.quickMoveStack(player, 2 + 27);
		checkSlot(helper, tank, RainTankRule.EMPTY_SLOT, Items.COBBLESTONE, 5);
		checkSlot(helper, tank, RainTankRule.PRODUCT_SLOT, Items.COBBLESTONE, 1);
		menu.quickMoveStack(player, RainTankRule.PRODUCT_SLOT);
		check(helper, tank.getItem(RainTankRule.PRODUCT_SLOT).isEmpty(), "the product stayed");
		helper.succeed();
	}

	/** The tank's look steps up at 5, 30, 60 and 90 percent of its own 30000 units, and goes out in the update tag. */
	@GameTest
	public void clientsGetHowTheTankLooks(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		int[][] looks = {{0, 0}, {1499, 0}, {1500, 1}, {8999, 1}, {9000, 2}, {17999, 2}, {18000, 3}, {26999, 3}, {27000, 4}, {30000, 4}};
		for (int[] look : looks) {
			tank.rule().restore(look[0], 0, 0, null, null);
			check(helper, tank.resourceLook().level() == look[1], look[0] + " units look like " + tank.resourceLook().level());
			CompoundTag sent = tank.getUpdateTag(helper.getLevel().registryAccess()).getCompoundOrEmpty("resourceLook");
			check(helper, sent.getIntOr("level", -1) == look[1] && RainTankRule.WATER.equals(sent.getStringOr("fluid", "")), "sent " + sent);
		}
		check(helper, tank.productLook().equals(FactoryMachineBlockEntity.TankLook.EMPTY), "a tank it does not have");
		helper.succeed();
	}

	/** Broken, the rain tank spills both slots. */
	@GameTest
	public void breakingDropsTheContents(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		tank.setItem(RainTankRule.EMPTY_SLOT, new ItemStack(Items.BUCKET, 3));
		tank.setItem(RainTankRule.PRODUCT_SLOT, new ItemStack(Items.WATER_BUCKET));
		helper.destroyBlock(MACHINE);
		check(helper, dropped(helper, Items.BUCKET) == 3, "on the ground: " + dropped(helper, Items.BUCKET) + " buckets");
		check(helper, dropped(helper, Items.WATER_BUCKET) == 1, "on the ground: " + dropped(helper, Items.WATER_BUCKET) + " water buckets");
		helper.succeed();
	}

	/** Any pickaxe is the tool, a shovel and the hand are not; the block drops one rain tank, at the hardness of 1.2.5. */
	@GameTest
	public void pickaxeIsTheToolAndItDropsItself(GameTestHelper helper) {
		RainTankBlockEntity tank = rainTankIn(helper, Biomes.PLAINS);
		BlockState state = tank.getBlockState();
		check(helper, state.requiresCorrectToolForDrops(), "any tool will do");
		check(helper, new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), "a wooden pickaxe is not the tool");
		check(helper, !new ItemStack(Items.DIAMOND_SHOVEL).isCorrectToolForDrops(state), "a shovel is the tool");
		check(helper, state.getDestroySpeed(helper.getLevel(), tank.getBlockPos()) == 1.5F, "hardness");
		check(helper, state.getBlock().getExplosionResistance() == 1.5F, "blast resistance " + state.getBlock().getExplosionResistance());
		List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), tank.getBlockPos(), tank, null, new ItemStack(Items.WOODEN_PICKAXE));
		check(helper, drops.size() == 1 && drops.getFirst().is(ForestryBottling.RAIN_TANK_ITEM) && drops.getFirst().getCount() == 1, "drops " + drops);
		helper.succeed();
	}

	/** Places a rain tank in a test area of that biome. */
	private static RainTankBlockEntity rainTankIn(GameTestHelper helper, ResourceKey<Biome> biome) {
		helper.setBiome(biome);
		helper.setBlock(MACHINE, ForestryBottling.RAIN_TANK);
		return helper.getBlockEntity(MACHINE, RainTankBlockEntity.class);
	}

	/** Runs the machine's own ticker {@code ticks} times at once, with or without rain on the level. */
	private static void run(GameTestHelper helper, FactoryMachineBlockEntity machine, int ticks, boolean rain) {
		ServerLevel level = helper.getLevel();
		BlockState state = machine.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) state.getTicker(level, machine.getType());
		float rainBefore = level.getRainLevel(1.0F);
		level.setRainLevel(rain ? 1.0F : 0.0F);
		try {
			for (int tick = 0; tick < ticks; tick++) {
				Objects.requireNonNull(ticker).tick(level, machine.getBlockPos(), state, machine);
			}
		} finally {
			level.setRainLevel(rainBefore);
		}
	}

	/** One tick without rain takes the loss of the MJ store that is due now, so the next ones of this game tick lose none. */
	private static void settle(GameTestHelper helper, FactoryMachineBlockEntity machine) {
		run(helper, machine, 1, false);
	}

	/** One tick with a full MJ store and no rain; the MJ it used. */
	private static float poweredStep(GameTestHelper helper, FactoryMachineBlockEntity machine) {
		machine.mj().setStored(machine.mj().capacity());
		run(helper, machine, 1, false);
		return machine.mj().capacity() - machine.mj().stored();
	}

	/** A new block entity with what {@code tank} saves. */
	private static RainTankBlockEntity reloaded(GameTestHelper helper, RainTankBlockEntity tank) {
		CompoundTag tag = tank.saveWithFullMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(tank.getBlockPos(), tank.getBlockState(), tag, helper.getLevel().registryAccess());
		check(helper, loaded instanceof RainTankBlockEntity, "loaded " + loaded);
		loaded.setLevel(helper.getLevel());
		return (RainTankBlockEntity) loaded;
	}

	private static void checkGathersNothing(GameTestHelper helper, RainTankBlockEntity tank, boolean rain, ForestryError error) {
		int before = tank.rule().tank().amount();
		run(helper, tank, 3, rain);
		checkError(helper, tank, error);
		check(helper, tank.rule().tank().amount() == before, "gained " + (tank.rule().tank().amount() - before));
	}

	private static void checkError(GameTestHelper helper, RainTankBlockEntity tank, ForestryError error) {
		check(helper, tank.error() == error, "error " + tank.error() + " instead of " + error);
	}

	private static void checkSlot(GameTestHelper helper, FactoryMachineBlockEntity machine, int slot, Item item, int count) {
		ItemStack stack = machine.getItem(slot);
		check(helper, stack.is(item) && stack.getCount() == count, "slot " + slot + " holds " + stack);
	}

	private static int dropped(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item))
				.mapToInt(ItemStack::getCount).sum();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
