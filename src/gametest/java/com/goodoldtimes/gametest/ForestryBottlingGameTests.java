package com.goodoldtimes.gametest;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjReceiver;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.forestry.BottlerBlockEntity;
import com.goodoldtimes.forestry.BottlerMenu;
import com.goodoldtimes.forestry.FactoryMachineBlockEntity;
import com.goodoldtimes.forestry.ForestryBottling;
import com.goodoldtimes.forestry.ForestryBrewing;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryError;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.forestry.ForestryWorkshop;
import com.goodoldtimes.forestry.RainTankBlockEntity;
import com.goodoldtimes.forestry.RainTankMenu;
import com.goodoldtimes.forestry.energy.BiogasEngineRule.Tank;
import com.goodoldtimes.forestry.factory.BottlerRule;
import com.goodoldtimes.forestry.factory.CarpenterRule;
import com.goodoldtimes.forestry.factory.FermenterRule;
import com.goodoldtimes.forestry.factory.LiquidContainers;
import com.goodoldtimes.forestry.factory.MoistenerRule;
import com.goodoldtimes.forestry.factory.RainTankRule;
import com.goodoldtimes.forestry.factory.StillRule;
import com.goodoldtimes.ic2.Ic2Materials;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.FullItemFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.EmptyFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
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
	/** The can of water. */
	private static final Item WATER_CAN = ForestryContainers.filled(ForestryContainers.CAN, Fluids.WATER);
	/** The item of the {@link #flask}s; a plain one holds nothing. */
	private static final Item FLASK = Items.FLOWER_POT;
	/** A liquid no container of the table holds. */
	private static final Fluid BRINE = Registry.register(BuiltInRegistries.FLUID, Identifier.fromNamespaceAndPath("good-old-times-gametest", "brine"),
			new EmptyFluid(Fluid.Properties.of()) {
				@Override
				protected boolean isEmpty() {
					return false;
				}

				@Override
				public boolean isSource(FluidState state) {
					return true;
				}
			});
	private static final String FLASK_LIQUID = "liquid";
	private static final String FLASK_BUCKETS = "buckets";

	static {
		// a container of another mod: the liquid is in the stack's components, and no table lists it
		FluidStorage.ITEM.registerForItems((stack, context) -> {
			CompoundTag held = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			int buckets = held.getIntOr(FLASK_BUCKETS, 0);
			if (buckets == 0) {
				return null;
			}
			Fluid fluid = BuiltInRegistries.FLUID.getValue(Identifier.parse(held.getStringOr(FLASK_LIQUID, "")));
			return new FullItemFluidStorage(context, full -> ItemVariant.of(flask(fluid, buckets - 1, 1)), FluidVariant.of(fluid),
					FluidConstants.BUCKET);
		}, FLASK);
	}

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

	/** 2500 units of water and three cans: a can every fifth step, each step 30 MJ; the eleventh finds too little water. */
	@GameTest
	public void bottlerFillsACanInFiveSteps(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, "minecraft:water", 2500);
		bottler.setItem(BottlerRule.EMPTY_SLOT, new ItemStack(ForestryContainers.CAN, 3));
		MjReceiver receiver = BuildCraftEnergy.MJ.find(helper.getLevel(), bottler.getBlockPos(), null);
		check(helper, receiver != null && receiver.minReceived() == 5 && receiver.maxReceived() == 30, "the MJ receiver");
		check(helper, bottler.mj().capacity() == 100, "stores " + bottler.mj().capacity());
		settle(helper, bottler);
		receiver.receive(29.0F, MjSide.values()[0]);
		run(helper, bottler, 3, false);
		check(helper, bottler.rule().fillingTime() == 5 && bottler.mj().stored() == 29.0F, "worked on 29 MJ");
		for (int can = 1; can <= 2; can++) {
			for (int step = 1; step <= BottlerRule.STEPS; step++) {
				check(helper, bottler.getItem(BottlerRule.PRODUCT_SLOT).getCount() == can - 1, "can " + can + " came before step " + step);
				check(helper, poweredStep(helper, bottler) == 30.0F, "step " + step + " of can " + can + " did not use 30 MJ");
			}
			checkSlot(helper, bottler, BottlerRule.PRODUCT_SLOT, WATER_CAN, can);
			checkSlot(helper, bottler, BottlerRule.EMPTY_SLOT, ForestryContainers.CAN, 3 - can);
			checkUnits(helper, bottler, 2500 - 1000 * can);
		}
		check(helper, poweredStep(helper, bottler) == 0.0F, "a step with 500 units used MJ");
		helper.succeed();
	}

	/** Milk goes into the game's bucket, honey into a wax capsule. */
	@GameTest
	public void bottlerFillsABucketAndACapsule(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, "good-old-times:milk", 1000);
		bottler.setItem(BottlerRule.EMPTY_SLOT, new ItemStack(Items.BUCKET));
		settle(helper, bottler);
		steps(helper, bottler, BottlerRule.STEPS);
		checkSlot(helper, bottler, BottlerRule.PRODUCT_SLOT, Items.MILK_BUCKET, 1);
		checkUnits(helper, bottler, 0);

		bottler.clearContent();
		bottler.rule().restore("good-old-times:honey", 1000, null, 0, 0, null);
		bottler.setItem(BottlerRule.EMPTY_SLOT, new ItemStack(ForestryContainers.WAX_CAPSULE));
		settle(helper, bottler);
		steps(helper, bottler, BottlerRule.STEPS);
		checkSlot(helper, bottler, BottlerRule.PRODUCT_SLOT, ForestryContainers.filled(ForestryContainers.WAX_CAPSULE, ForestryFluids.HONEY), 1);
		checkUnits(helper, bottler, 0);
		helper.succeed();
	}

	/**
	 * With the product slot full it still fills one can, which waits, and stops without using MJ; with
	 * room again one free step delivers it and the next can comes five steps later.
	 */
	@GameTest
	public void bottlerWaitsWhileTheProductSlotIsFull(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, "minecraft:water", 3000);
		bottler.setItem(BottlerRule.EMPTY_SLOT, new ItemStack(ForestryContainers.CAN, 3));
		bottler.setItem(BottlerRule.PRODUCT_SLOT, new ItemStack(WATER_CAN, 64));
		settle(helper, bottler);
		steps(helper, bottler, BottlerRule.STEPS);
		check(helper, "good-old-times:forestry_can_water".equals(bottler.rule().pendingProduct()), "pending " + bottler.rule().pendingProduct());
		for (int step = 0; step < 7; step++) {
			check(helper, poweredStep(helper, bottler) == 0.0F, "used MJ with the product slot full");
		}
		checkSlot(helper, bottler, BottlerRule.PRODUCT_SLOT, WATER_CAN, 64);
		checkSlot(helper, bottler, BottlerRule.EMPTY_SLOT, ForestryContainers.CAN, 2);
		checkUnits(helper, bottler, 2000);
		bottler.setItem(BottlerRule.PRODUCT_SLOT, ItemStack.EMPTY);
		check(helper, poweredStep(helper, bottler) == 0.0F, "delivering the waiting can used MJ");
		checkSlot(helper, bottler, BottlerRule.PRODUCT_SLOT, WATER_CAN, 1);
		steps(helper, bottler, BottlerRule.STEPS - 1);
		checkSlot(helper, bottler, BottlerRule.PRODUCT_SLOT, WATER_CAN, 1);
		steps(helper, bottler, 1);
		checkSlot(helper, bottler, BottlerRule.PRODUCT_SLOT, WATER_CAN, 2);
		helper.succeed();
	}

	/**
	 * Without energy, one can of water a tick goes into the tank and no empty can is left; a can whose
	 * 1000 units do not all fit, or of another liquid, stays.
	 */
	@GameTest
	public void filledCanInTheInputSlotIsUsedUp(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, null, 0);
		bottler.setItem(BottlerRule.INPUT_SLOT, new ItemStack(WATER_CAN, 2));
		run(helper, bottler, 1, false);
		checkSlot(helper, bottler, BottlerRule.INPUT_SLOT, WATER_CAN, 1);
		checkUnits(helper, bottler, 1000);
		run(helper, bottler, 1, false);
		check(helper, bottler.isEmpty(), "something is left in the slots");
		checkUnits(helper, bottler, 2000);

		bottler.setItem(BottlerRule.INPUT_SLOT, new ItemStack(ForestryContainers.filled(ForestryContainers.CAN, Fluids.LAVA)));
		run(helper, bottler, 3, false);
		check(helper, !bottler.getItem(BottlerRule.INPUT_SLOT).isEmpty(), "lava went into water");
		checkUnits(helper, bottler, 2000);

		bottler.rule().tank().setAmount(BottlerRule.TANK_CAPACITY - 999);
		bottler.setItem(BottlerRule.INPUT_SLOT, new ItemStack(WATER_CAN));
		run(helper, bottler, 3, false);
		checkSlot(helper, bottler, BottlerRule.INPUT_SLOT, WATER_CAN, 1);
		checkUnits(helper, bottler, BottlerRule.TANK_CAPACITY - 999);
		bottler.rule().tank().setAmount(BottlerRule.TANK_CAPACITY - 1000);
		run(helper, bottler, 1, false);
		check(helper, bottler.isEmpty(), "the can stayed though its water fits");
		checkUnits(helper, bottler, BottlerRule.TANK_CAPACITY);
		helper.succeed();
	}

	/** A bucket of water leaves the empty bucket in the input slot, where it stays. */
	@GameTest
	public void waterBucketInTheInputSlotLeavesABucket(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, null, 0);
		bottler.setItem(BottlerRule.INPUT_SLOT, new ItemStack(Items.WATER_BUCKET));
		run(helper, bottler, 3, false);
		checkSlot(helper, bottler, BottlerRule.INPUT_SLOT, Items.BUCKET, 1);
		check(helper, bottler.getItem(BottlerRule.EMPTY_SLOT).isEmpty(), "the bucket moved to the other slot");
		checkUnits(helper, bottler, 1000);
		helper.succeed();
	}

	/** A bottle of water pours 1000 units and filling one takes as many; another potion is no container. */
	@GameTest
	public void waterBottleCountsAsAWholeBucket(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, null, 0);
		bottler.setItem(BottlerRule.INPUT_SLOT, PotionContents.createItemStack(Items.POTION, Potions.NIGHT_VISION));
		run(helper, bottler, 2, false);
		checkSlot(helper, bottler, BottlerRule.INPUT_SLOT, Items.POTION, 1);
		checkUnits(helper, bottler, 0);
		bottler.setItem(BottlerRule.INPUT_SLOT, PotionContents.createItemStack(Items.POTION, Potions.WATER));
		run(helper, bottler, 1, false);
		checkSlot(helper, bottler, BottlerRule.INPUT_SLOT, Items.GLASS_BOTTLE, 1);
		checkUnits(helper, bottler, 1000);

		bottler.setItem(BottlerRule.EMPTY_SLOT, new ItemStack(Items.GLASS_BOTTLE));
		settle(helper, bottler);
		steps(helper, bottler, BottlerRule.STEPS);
		checkSlot(helper, bottler, BottlerRule.PRODUCT_SLOT, Items.POTION, 1);
		PotionContents contents = bottler.getItem(BottlerRule.PRODUCT_SLOT).getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
		check(helper, contents.is(Potions.WATER), "the bottle holds " + contents);
		checkUnits(helper, bottler, 0);
		helper.succeed();
	}

	/** Wax does not take lava, and no MJ is used trying; the refractory capsule takes it. */
	@GameTest
	public void waxCapsuleIsNotFilledWithLava(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, "minecraft:lava", 1000);
		bottler.setItem(BottlerRule.EMPTY_SLOT, new ItemStack(ForestryContainers.WAX_CAPSULE));
		settle(helper, bottler);
		for (int step = 0; step < 2 * BottlerRule.STEPS; step++) {
			check(helper, poweredStep(helper, bottler) == 0.0F, "worked on wax and lava");
		}
		checkSlot(helper, bottler, BottlerRule.EMPTY_SLOT, ForestryContainers.WAX_CAPSULE, 1);
		checkUnits(helper, bottler, 1000);
		bottler.setItem(BottlerRule.EMPTY_SLOT, new ItemStack(ForestryContainers.REFRACTORY_CAPSULE));
		settle(helper, bottler);
		steps(helper, bottler, BottlerRule.STEPS);
		checkSlot(helper, bottler, BottlerRule.PRODUCT_SLOT, ForestryContainers.filled(ForestryContainers.REFRACTORY_CAPSULE, Fluids.LAVA), 1);
		helper.succeed();
	}

	/**
	 * Saved three steps into a can and loaded into a new block entity, the bottler keeps its liquid,
	 * MJ and slots and gives the can after the two steps left; a can waiting for its slot comes back too.
	 */
	@GameTest
	public void bottlerFieldsSurviveSaveAndLoad(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, "good-old-times:seed_oil", 2500);
		Item oilCan = ForestryContainers.filled(ForestryContainers.CAN, ForestryFluids.SEED_OIL);
		bottler.setItem(BottlerRule.EMPTY_SLOT, new ItemStack(ForestryContainers.CAN, 3));
		bottler.setItem(BottlerRule.INPUT_SLOT, new ItemStack(Items.WATER_BUCKET));
		settle(helper, bottler);
		steps(helper, bottler, 3);
		bottler.mj().setStored(55.5F);
		BottlerBlockEntity back = reloaded(helper, bottler);
		check(helper, back.mj().stored() == 55.5F, "MJ " + back.mj().stored());
		checkUnits(helper, back, 2500);
		check(helper, "good-old-times:seed_oil".equals(back.rule().tank().fluid()), "fluid " + back.rule().tank().fluid());
		check(helper, "good-old-times:forestry_can_seed_oil".equals(back.rule().filling()), "filling " + back.rule().filling());
		check(helper, back.rule().fillingTime() == 2 && back.rule().fillingTotalTime() == 5,
				"steps " + back.rule().fillingTime() + " of " + back.rule().fillingTotalTime());
		checkSlot(helper, back, BottlerRule.INPUT_SLOT, Items.WATER_BUCKET, 1);
		steps(helper, back, 1);
		check(helper, back.getItem(BottlerRule.PRODUCT_SLOT).isEmpty(), "filled one step after the load");
		steps(helper, back, 1);
		checkSlot(helper, back, BottlerRule.PRODUCT_SLOT, oilCan, 1);
		checkSlot(helper, back, BottlerRule.EMPTY_SLOT, ForestryContainers.CAN, 2);
		checkUnits(helper, back, 1500);

		bottler.rule().restore("good-old-times:seed_oil", 300, null, 0, 0, "good-old-times:forestry_can_seed_oil");
		BottlerBlockEntity waiting = reloaded(helper, bottler);
		check(helper, waiting.rule().filling() == null && waiting.rule().fillingTime() == 0, "filling " + waiting.rule().filling());
		check(helper, "good-old-times:forestry_can_seed_oil".equals(waiting.rule().pendingProduct()), "pending " + waiting.rule().pendingProduct());
		steps(helper, waiting, 1);
		checkSlot(helper, waiting, BottlerRule.PRODUCT_SLOT, oilCan, 1);
		helper.succeed();
	}

	/** The screen's menu reads back the liquid (a full tank included), its fluid, both step counts and no error. */
	@GameTest
	public void bottlerMenuValuesAreReadBack(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, null, 0);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BottlerMenu menu = BottlerMenu.server(0, player.getInventory(), bottler);
		check(helper, menu.tankFluid(0) == null && menu.liquid() == 0, "a new bottler reads " + menu.tankFluid(0));
		for (int units : new int[] {300, BottlerRule.TANK_CAPACITY}) {
			bottler.rule().restore("good-old-times:milk", units, "minecraft:milk_bucket", 3, 5, null);
			check(helper, menu.liquid() == units, "liquid " + units + " read as " + menu.liquid());
		}
		check(helper, menu.tankFluid(0) == ForestryFluids.MILK, "fluid " + menu.tankFluid(0));
		check(helper, menu.fillingTime() == 3, "steps left " + menu.fillingTime());
		check(helper, menu.fillingTotalTime() == 5, "steps " + menu.fillingTotalTime());
		check(helper, menu.error() == ForestryError.OK, "error " + menu.error());
		check(helper, BottlerMenu.client(0, player.getInventory()).slots.size() == menu.slots.size(), "the client has other slots");
		helper.succeed();
	}

	/** By hand anything goes into the two input slots, and a shift-click fills one and then the other, never the product between them. */
	@GameTest
	public void bottlerShiftClickSkipsTheProductSlot(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, null, 0);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack stone = new ItemStack(Items.COBBLESTONE);
		bottler.setItem(BottlerRule.EMPTY_SLOT, stone.copyWithCount(62));
		bottler.setItem(BottlerRule.PRODUCT_SLOT, stone.copy());
		player.getInventory().setItem(0, stone.copyWithCount(5));
		BottlerMenu menu = BottlerMenu.server(0, player.getInventory(), bottler);
		check(helper, menu.getSlot(BottlerRule.EMPTY_SLOT).mayPlace(stone) && menu.getSlot(BottlerRule.INPUT_SLOT).mayPlace(stone), "an input slot refuses items");
		check(helper, !menu.getSlot(BottlerRule.PRODUCT_SLOT).mayPlace(stone), "the product slot takes items");
		// the first hotbar slot comes after the three of the machine and the 27 of the inventory
		menu.quickMoveStack(player, 3 + 27);
		checkSlot(helper, bottler, BottlerRule.EMPTY_SLOT, Items.COBBLESTONE, 64);
		checkSlot(helper, bottler, BottlerRule.PRODUCT_SLOT, Items.COBBLESTONE, 1);
		checkSlot(helper, bottler, BottlerRule.INPUT_SLOT, Items.COBBLESTONE, 3);
		check(helper, player.getInventory().getItem(0).isEmpty(), "items stayed in the hand");
		helper.succeed();
	}

	/** A machine with nothing but three slots and a tank, to reach the slot code that machines share. */
	private static final class PouringMachine extends FactoryMachineBlockEntity {
		private final Tank tank = new Tank(BottlerRule.TANK_CAPACITY);
		private final Slots slots = new Slots() {
		};

		PouringMachine(BlockPos pos, BlockState state) {
			super(ForestryBottling.BOTTLER_ENTITY, pos, state, 3, new MjBuffer(5, 30, 30, 100));
		}

		/** Asks the shared code to pour the slot into the tank. */
		void pour(int slot) {
			slots.pour(slot, tank);
		}

		/** Tells the shared code that the slot's container was emptied. */
		void emptyContainer(int slot) {
			slots.emptyContainer(slot);
		}

		@Override
		public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
			return false;
		}

		@Override
		public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
			return false;
		}

		@Override
		protected boolean work() {
			return false;
		}

		@Override
		protected void update() {
		}

		@Override
		protected int workState() {
			return 0;
		}

		@Override
		protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
			throw new UnsupportedOperationException("no screen");
		}
	}

	/**
	 * The pour that machines share: a can is used up, a bucket and a bottle leave the empty one, and a
	 * container stays as it is when its 1000 units do not all fit or the tank holds another liquid.
	 */
	@GameTest
	public void sharedPourEmptiesAContainerOnlyWhenItFits(GameTestHelper helper) {
		PouringMachine machine = new PouringMachine(helper.absolutePos(MACHINE), ForestryBottling.BOTTLER.defaultBlockState());
		machine.setItem(0, new ItemStack(WATER_CAN, 2));
		machine.pour(0);
		checkSlot(helper, machine, 0, WATER_CAN, 1);
		check(helper, machine.tank.amount() == 1000 && "minecraft:water".equals(machine.tank.fluid()), "tank " + machine.tank.amount());
		machine.pour(0);
		check(helper, machine.getItem(0).isEmpty() && machine.tank.amount() == 2000, "a can is left, tank " + machine.tank.amount());
		machine.pour(0);
		check(helper, machine.getItem(0).isEmpty() && machine.tank.amount() == 2000, "an empty slot poured");
		machine.setItem(1, new ItemStack(Items.WATER_BUCKET));
		machine.pour(1);
		checkSlot(helper, machine, 1, Items.BUCKET, 1);
		machine.setItem(2, PotionContents.createItemStack(Items.POTION, Potions.WATER));
		machine.pour(2);
		checkSlot(helper, machine, 2, Items.GLASS_BOTTLE, 1);
		check(helper, machine.tank.amount() == 4000, "tank " + machine.tank.amount());

		machine.setItem(0, new ItemStack(Items.LAVA_BUCKET));
		machine.pour(0);
		checkSlot(helper, machine, 0, Items.LAVA_BUCKET, 1);
		machine.tank.setAmount(BottlerRule.TANK_CAPACITY - 999);
		machine.setItem(0, new ItemStack(WATER_CAN, 2));
		machine.setItem(1, new ItemStack(Items.WATER_BUCKET));
		machine.pour(0);
		machine.pour(1);
		checkSlot(helper, machine, 0, WATER_CAN, 2);
		checkSlot(helper, machine, 1, Items.WATER_BUCKET, 1);
		check(helper, machine.tank.amount() == BottlerRule.TANK_CAPACITY - 999, "tank " + machine.tank.amount());

		machine.emptyContainer(0);
		machine.emptyContainer(1);
		machine.setItem(2, new ItemStack(Items.COBBLESTONE, 2));
		machine.emptyContainer(2);
		checkSlot(helper, machine, 0, WATER_CAN, 1);
		checkSlot(helper, machine, 1, Items.BUCKET, 1);
		checkSlot(helper, machine, 2, Items.COBBLESTONE, 2);
		helper.succeed();
	}

	/** {@code count} containers no table lists, each with that many buckets of the liquid, given one bucket at a time. */
	private static ItemStack flask(Fluid fluid, int buckets, int count) {
		ItemStack flask = new ItemStack(FLASK, count);
		if (buckets > 0) {
			CompoundTag held = new CompoundTag();
			held.putString(FLASK_LIQUID, BuiltInRegistries.FLUID.getKey(fluid).toString());
			held.putInt(FLASK_BUCKETS, buckets);
			flask.set(DataComponents.CUSTOM_DATA, CustomData.of(held));
		}
		return flask;
	}

	/**
	 * Each factory machine empties IndustrialCraft's cells, which are used up, and containers its table
	 * does not list (a flask whose liquid is only in its components) when it uses the liquid, and keeps those of another.
	 */
	@GameTest
	public void factoryMachinesTakeAnyContainerOfTheirLiquid(GameTestHelper helper) {
		ItemStack water = new ItemStack(Ic2Materials.WATER_CELL, 2);
		ItemStack lava = new ItemStack(Ic2Materials.LAVA_CELL, 2);
		checkPours(helper, ForestryBrewing.FERMENTER, FermenterRule.SLOT_FILLED_INPUT, water, Fluids.WATER, Items.AIR);
		checkPours(helper, ForestryBrewing.STILL, StillRule.SLOT_FILLED_INPUT, flask(ForestryFluids.BIOMASS, 1, 2), ForestryFluids.BIOMASS, FLASK);
		checkPours(helper, ForestryWorkshop.CARPENTER, CarpenterRule.BOX_SLOT, water, Fluids.WATER, Items.AIR);
		checkPours(helper, ForestryWorkshop.MOISTENER, MoistenerRule.PRODUCT_SLOT, water, Fluids.WATER, Items.AIR);
		checkPours(helper, ForestryBottling.BOTTLER, BottlerRule.INPUT_SLOT, water, Fluids.WATER, Items.AIR);

		checkKeeps(helper, ForestryBrewing.FERMENTER, FermenterRule.SLOT_FILLED_INPUT, lava);
		checkKeeps(helper, ForestryBrewing.STILL, StillRule.SLOT_FILLED_INPUT, water);
		checkKeeps(helper, ForestryWorkshop.CARPENTER, CarpenterRule.BOX_SLOT, lava);
		checkKeeps(helper, ForestryWorkshop.MOISTENER, MoistenerRule.PRODUCT_SLOT, lava);
		checkKeeps(helper, ForestryBottling.BOTTLER, BottlerRule.INPUT_SLOT, flask(BRINE, 1, 2));
		helper.succeed();
	}

	/**
	 * A container that still holds liquid after one bucket pours again and again and is kept; a pile of
	 * them does not pour, since the liquid left in the one emptied would be lost.
	 */
	@GameTest
	public void factoryMachinesLoseNoLiquidOfALargeContainer(GameTestHelper helper) {
		checkLargeContainer(helper, ForestryBrewing.FERMENTER, FermenterRule.SLOT_FILLED_INPUT, Fluids.WATER);
		checkLargeContainer(helper, ForestryBrewing.STILL, StillRule.SLOT_FILLED_INPUT, ForestryFluids.BIOMASS);
		checkLargeContainer(helper, ForestryWorkshop.CARPENTER, CarpenterRule.BOX_SLOT, Fluids.WATER);
		checkLargeContainer(helper, ForestryWorkshop.MOISTENER, MoistenerRule.PRODUCT_SLOT, Fluids.WATER);
		checkLargeContainer(helper, ForestryBottling.BOTTLER, BottlerRule.INPUT_SLOT, Fluids.WATER);
		helper.succeed();
	}

	private static void checkLargeContainer(GameTestHelper helper, Block block, int slot, Fluid fluid) {
		checkKeeps(helper, block, slot, flask(fluid, 2, 2));
		FactoryMachineBlockEntity machine = machineHolding(helper, block, slot, flask(fluid, 2, 1));
		run(helper, machine, 1, false);
		check(helper, ItemStack.matches(machine.getItem(slot), flask(fluid, 1, 1)), block + " left " + machine.getItem(slot));
		checkHolds(helper, machine, fluid, 1000);
		run(helper, machine, 2, false);
		check(helper, ItemStack.matches(machine.getItem(slot), new ItemStack(FLASK)), block + " left in the end " + machine.getItem(slot));
		checkHolds(helper, machine, fluid, 2000);
	}

	/**
	 * Two of the container pour one a tick: the first is used up, the last leaves its empty form, if it has one,
	 * and nothing falls. One whose 1000 units do not all fit stays full.
	 */
	private static void checkPours(GameTestHelper helper, Block block, int slot, ItemStack two, Fluid fluid, Item left) {
		FactoryMachineBlockEntity machine = machineHolding(helper, block, slot, two);
		run(helper, machine, 1, false);
		check(helper, ItemStack.matches(machine.getItem(slot), two.copyWithCount(1)), block + " left " + machine.getItem(slot));
		checkHolds(helper, machine, fluid, 1000);
		run(helper, machine, 2, false);
		check(helper, ItemStack.matches(machine.getItem(slot), new ItemStack(left)), block + " left in the end " + machine.getItem(slot));
		checkHolds(helper, machine, fluid, 2000);
		check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), block + " dropped an item");

		Tank tank = Objects.requireNonNull(machine.resourceTank());
		tank.setAmount(tank.capacity() - 999);
		machine.setItem(slot, two.copy());
		run(helper, machine, 3, false);
		check(helper, ItemStack.matches(machine.getItem(slot), two), block + " emptied one that does not fit");
		checkHolds(helper, machine, fluid, tank.capacity() - 999);
	}

	/** Three ticks leave the container as it is and the tank empty. */
	private static void checkKeeps(GameTestHelper helper, Block block, int slot, ItemStack container) {
		FactoryMachineBlockEntity machine = machineHolding(helper, block, slot, container);
		run(helper, machine, 3, false);
		check(helper, ItemStack.matches(machine.getItem(slot), container), block + " changed " + container + " to " + machine.getItem(slot));
		check(helper, Objects.requireNonNull(machine.resourceTank()).amount() == 0, block + " took the liquid of " + container);
	}

	/** Places a new machine of that kind with a copy of the stack in the slot. */
	private static FactoryMachineBlockEntity machineHolding(GameTestHelper helper, Block block, int slot, ItemStack stack) {
		if (helper.getLevel().getBlockEntity(helper.absolutePos(MACHINE)) instanceof FactoryMachineBlockEntity before) {
			before.clearContent();
		}
		helper.setBlock(MACHINE, Blocks.AIR);
		helper.setBlock(MACHINE, block);
		FactoryMachineBlockEntity machine = helper.getBlockEntity(MACHINE, FactoryMachineBlockEntity.class);
		machine.setItem(slot, stack.copy());
		return machine;
	}

	private static void checkHolds(GameTestHelper helper, FactoryMachineBlockEntity machine, Fluid fluid, int units) {
		Tank tank = Objects.requireNonNull(machine.resourceTank());
		check(helper, tank.amount() == units && BuiltInRegistries.FLUID.getKey(fluid).toString().equals(tank.fluid()),
				machine.getBlockState() + " holds " + tank.amount() + " of " + tank.fluid());
	}

	/**
	 * A hopper on each machine but the bottler brings the containers of its liquid no table lists, and
	 * they pour; one of a liquid it does not use stays in the hopper of the fermenter and of the still.
	 * Through every face the item lookup answers the same.
	 */
	@GameTest(maxTicks = 3 * HOPPER_TICKS)
	public void hopperBringsAnyContainerOfTheLiquid(GameTestHelper helper) {
		ItemStack cell = new ItemStack(Ic2Materials.WATER_CELL);
		ItemStack lava = new ItemStack(Ic2Materials.LAVA_CELL);
		ItemStack biomass = flask(ForestryFluids.BIOMASS, 1, 1);
		BlockPos fermenterPos = new BlockPos(1, 2, 1);
		BlockPos stillPos = new BlockPos(4, 2, 1);
		BlockPos carpenterPos = new BlockPos(1, 2, 4);
		FactoryMachineBlockEntity fermenter = underAHopper(helper, fermenterPos, ForestryBrewing.FERMENTER, lava, cell);
		FactoryMachineBlockEntity still = underAHopper(helper, stillPos, ForestryBrewing.STILL, cell, biomass);
		FactoryMachineBlockEntity carpenter = underAHopper(helper, carpenterPos, ForestryWorkshop.CARPENTER, cell);
		FactoryMachineBlockEntity moistener = underAHopper(helper, MACHINE, ForestryWorkshop.MOISTENER, cell);
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			checkBrought(helper, fermenter, FermenterRule.SLOT_FILLED_INPUT, Fluids.WATER, Items.AIR);
			checkBrought(helper, still, StillRule.SLOT_FILLED_INPUT, ForestryFluids.BIOMASS, FLASK);
			checkBrought(helper, carpenter, CarpenterRule.BOX_SLOT, Fluids.WATER, Items.AIR);
			checkBrought(helper, moistener, MoistenerRule.PRODUCT_SLOT, Fluids.WATER, Items.AIR);
			check(helper, helper.getBlockEntity(fermenterPos.above(), HopperBlockEntity.class).getItem(0).is(Ic2Materials.LAVA_CELL), "the fermenter took lava");
			check(helper, helper.getBlockEntity(stillPos.above(), HopperBlockEntity.class).getItem(0).is(Ic2Materials.WATER_CELL), "the still took water");

			for (Direction side : Direction.values()) {
				checkOffered(helper, fermenter, side, cell, FermenterRule.SLOT_FILLED_INPUT);
				checkOffered(helper, fermenter, side, flask(ForestryFluids.APPLE_JUICE, 1, 1), FermenterRule.SLOT_FILLED_INPUT);
				checkOffered(helper, fermenter, side, lava, FermenterRule.NO_SLOT);
				checkOffered(helper, fermenter, side, new ItemStack(FLASK), FermenterRule.NO_SLOT);
				checkOffered(helper, still, side, biomass, StillRule.SLOT_FILLED_INPUT);
				checkOffered(helper, still, side, cell, StillRule.NO_SLOT);
				checkOffered(helper, moistener, side, cell, MoistenerRule.PRODUCT_SLOT);
				checkOffered(helper, moistener, side, flask(Fluids.WATER, 1, 1), MoistenerRule.PRODUCT_SLOT);
			}
			helper.succeed();
		});
	}

	/** Places the machine with a hopper on top that holds the stacks, in that order. */
	private static FactoryMachineBlockEntity underAHopper(GameTestHelper helper, BlockPos pos, Block block, ItemStack... stacks) {
		helper.setBlock(pos, block);
		helper.setBlock(pos.above(), Blocks.HOPPER);
		HopperBlockEntity hopper = helper.getBlockEntity(pos.above(), HopperBlockEntity.class);
		for (int slot = 0; slot < stacks.length; slot++) {
			hopper.setItem(slot, stacks[slot].copy());
		}
		return helper.getBlockEntity(pos, FactoryMachineBlockEntity.class);
	}

	private static void checkBrought(GameTestHelper helper, FactoryMachineBlockEntity machine, int slot, Fluid fluid, Item left) {
		checkHolds(helper, machine, fluid, 1000);
		check(helper, ItemStack.matches(machine.getItem(slot), new ItemStack(left)), "slot " + slot + " holds " + machine.getItem(slot));
	}

	/** One of the item offered to the side of the emptied machine goes to that slot, or nowhere when it is negative. */
	private static void checkOffered(GameTestHelper helper, FactoryMachineBlockEntity machine, Direction side, ItemStack offered, int slot) {
		machine.clearContent();
		Storage<ItemVariant> storage = Objects.requireNonNull(ItemStorage.SIDED.find(helper.getLevel(), machine.getBlockPos(), side));
		try (Transaction transaction = Transaction.openOuter()) {
			long taken = storage.insert(ItemVariant.of(offered), 1, transaction);
			check(helper, taken == (slot < 0 ? 0 : 1), machine.getBlockState() + " took " + taken + " " + offered + " on " + side);
			transaction.commit();
		}
		check(helper, slot < 0 ? machine.isEmpty() : ItemStack.matches(machine.getItem(slot), offered),
				machine.getBlockState() + " did not put " + offered + " in slot " + slot + " on " + side);
		machine.clearContent();
	}

	/** A hopper above and one at a side both feed the empties; through every face the storage takes any empty container and no filled one. */
	@GameTest(maxTicks = 3 * HOPPER_TICKS)
	public void bottlerTakesEmptyContainersFromAnyFace(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, null, 0);
		helper.setBlock(MACHINE.above(), Blocks.HOPPER);
		helper.setBlock(MACHINE.east(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.WEST));
		for (BlockPos hopper : List.of(MACHINE.above(), MACHINE.east())) {
			helper.getBlockEntity(hopper, HopperBlockEntity.class).setItem(0, new ItemStack(ForestryContainers.CAN));
		}
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			checkSlot(helper, bottler, BottlerRule.EMPTY_SLOT, ForestryContainers.CAN, 2);
			check(helper, bottler.getItem(BottlerRule.INPUT_SLOT).isEmpty(), "a can went to the input slot");
			bottler.clearContent();
			for (Direction side : Direction.values()) {
				Storage<ItemVariant> storage = Objects.requireNonNull(ItemStorage.SIDED.find(helper.getLevel(), bottler.getBlockPos(), side));
				for (Item empty : List.of(Items.BUCKET, Items.GLASS_BOTTLE, ForestryContainers.CAN, ForestryContainers.WAX_CAPSULE, ForestryContainers.REFRACTORY_CAPSULE)) {
					try (Transaction transaction = Transaction.openOuter()) {
						check(helper, storage.insert(ItemVariant.of(empty), 1, transaction) == 1, "refused " + empty + " on " + side);
						check(helper, storage.extract(ItemVariant.of(empty), 1, transaction) == 0, "gave " + empty + " back on " + side);
					}
				}
				for (Item other : List.of(Items.WATER_BUCKET, WATER_CAN, Items.COBBLESTONE)) {
					try (Transaction transaction = Transaction.openOuter()) {
						check(helper, storage.insert(ItemVariant.of(other), 1, transaction) == 0, "took " + other + " on " + side);
					}
				}
			}
			helper.succeed();
		});
	}

	/** What is no empty container stays in the hopper, the filled containers of the input slot included; the can behind them goes. */
	@GameTest(maxTicks = 3 * HOPPER_TICKS)
	public void bottlerRefusesOtherItemsFromAHopper(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, null, 0);
		helper.setBlock(MACHINE.above(), Blocks.HOPPER);
		HopperBlockEntity above = helper.getBlockEntity(MACHINE.above(), HopperBlockEntity.class);
		List<Item> refused = List.of(Items.COBBLESTONE, Items.WATER_BUCKET, WATER_CAN, Ic2Materials.WATER_CELL);
		for (int slot = 0; slot < refused.size(); slot++) {
			above.setItem(slot, new ItemStack(refused.get(slot)));
		}
		above.setItem(refused.size(), new ItemStack(ForestryContainers.CAN));
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			for (int slot = 0; slot < refused.size(); slot++) {
				check(helper, above.getItem(slot).is(refused.get(slot)), "the hopper passed " + refused.get(slot));
			}
			checkSlot(helper, bottler, BottlerRule.EMPTY_SLOT, ForestryContainers.CAN, 1);
			check(helper, bottler.getItem(BottlerRule.INPUT_SLOT).isEmpty(), "the input slot took something");
			checkUnits(helper, bottler, 0);
			helper.succeed();
		});
	}

	/** A hopper below takes the filled can, and neither the empty ones nor what waits in the input slot. */
	@GameTest(maxTicks = 3 * HOPPER_TICKS)
	public void hopperBelowTakesTheFilledCan(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, "minecraft:water", 1500);
		helper.setBlock(MACHINE.below(), Blocks.HOPPER);
		HopperBlockEntity below = helper.getBlockEntity(MACHINE.below(), HopperBlockEntity.class);
		bottler.setItem(BottlerRule.EMPTY_SLOT, new ItemStack(ForestryContainers.CAN, 2));
		bottler.setItem(BottlerRule.INPUT_SLOT, new ItemStack(Items.LAVA_BUCKET));
		helper.runAfterDelay(HOPPER_TICKS, () -> {
			check(helper, below.isEmpty(), "the hopper took something before the can was filled");
			settle(helper, bottler);
			steps(helper, bottler, BottlerRule.STEPS);
			checkSlot(helper, bottler, BottlerRule.PRODUCT_SLOT, WATER_CAN, 1);
			helper.runAfterDelay(HOPPER_TICKS, () -> {
				check(helper, bottler.getItem(BottlerRule.PRODUCT_SLOT).isEmpty(), "the filled can stayed");
				check(helper, below.countItem(WATER_CAN) == 1, "the hopper has " + below.countItem(WATER_CAN) + " filled cans");
				checkSlot(helper, bottler, BottlerRule.EMPTY_SLOT, ForestryContainers.CAN, 1);
				checkSlot(helper, bottler, BottlerRule.INPUT_SLOT, Items.LAVA_BUCKET, 1);
				helper.succeed();
			});
		});
	}

	/**
	 * From every face: each liquid of some container goes in, up to 10000 units, brine (which none holds)
	 * does not, nor a second liquid over the first; nothing comes out, and an abort undoes a fill.
	 */
	@GameTest
	public void bottlerTankFillsFromThePipeSideAndDoesNotDrain(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, null, 0);
		long unit = FactoryMachineBlockEntity.DROPLETS_PER_UNIT;
		List<String> liquids = LiquidContainers.ROWS.stream().map(LiquidContainers.Row::fluid).distinct().toList();
		check(helper, liquids.size() == 11, "liquids " + liquids);
		for (Direction side : Direction.values()) {
			Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), bottler.getBlockPos(), side);
			check(helper, storage != null && storage.supportsInsertion() && !storage.supportsExtraction(), "storage on " + side);
			for (String liquid : liquids) {
				bottler.rule().restore(null, 0, null, 0, 0, null);
				FluidVariant fluid = FluidVariant.of(BuiltInRegistries.FLUID.getValue(Identifier.parse(liquid)));
				FluidVariant second = FluidVariant.of(liquid.equals("minecraft:water") ? Fluids.LAVA : Fluids.WATER);
				try (Transaction transaction = Transaction.openOuter()) {
					check(helper, storage.insert(fluid, 1000 * unit, transaction) == 1000 * unit, "refused " + liquid + " on " + side);
				}
				checkUnits(helper, bottler, 0);
				try (Transaction transaction = Transaction.openOuter()) {
					check(helper, storage.insert(FluidVariant.of(BRINE), 1000 * unit, transaction) == 0, "took brine on " + side);
					check(helper, storage.insert(fluid, 4000 * unit, transaction) == 4000 * unit, "refused " + liquid + " on " + side);
					check(helper, storage.insert(second, 1000 * unit, transaction) == 0, "mixed liquids on " + side);
					check(helper, storage.insert(fluid, 40000 * unit, transaction) == 6000 * unit, "capacity on " + side);
					check(helper, storage.extract(fluid, 1000 * unit, transaction) == 0, "drained on " + side);
					transaction.commit();
				}
				checkUnits(helper, bottler, BottlerRule.TANK_CAPACITY);
				check(helper, liquid.equals(bottler.rule().tank().fluid()), "fluid " + bottler.rule().tank().fluid());
			}
		}
		helper.succeed();
	}

	/** Broken, the bottler spills its three slots. */
	@GameTest
	public void bottlerBreakingDropsTheContents(GameTestHelper helper) {
		BottlerBlockEntity bottler = bottlerWith(helper, null, 0);
		bottler.setItem(BottlerRule.EMPTY_SLOT, new ItemStack(ForestryContainers.CAN, 3));
		bottler.setItem(BottlerRule.PRODUCT_SLOT, new ItemStack(WATER_CAN, 2));
		bottler.setItem(BottlerRule.INPUT_SLOT, new ItemStack(Items.LAVA_BUCKET));
		helper.destroyBlock(MACHINE);
		check(helper, dropped(helper, ForestryContainers.CAN) == 3, "on the ground: " + dropped(helper, ForestryContainers.CAN) + " cans");
		check(helper, dropped(helper, WATER_CAN) == 2, "on the ground: " + dropped(helper, WATER_CAN) + " water cans");
		check(helper, dropped(helper, Items.LAVA_BUCKET) == 1, "on the ground: " + dropped(helper, Items.LAVA_BUCKET) + " lava buckets");
		helper.succeed();
	}

	/** Places a bottler with that much of a liquid in its tank. */
	private static BottlerBlockEntity bottlerWith(GameTestHelper helper, @Nullable String fluid, int units) {
		helper.setBlock(MACHINE, ForestryBottling.BOTTLER);
		BottlerBlockEntity bottler = helper.getBlockEntity(MACHINE, BottlerBlockEntity.class);
		bottler.rule().restore(fluid, units, null, 0, 0, null);
		return bottler;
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

	/** That many ticks, each with a full MJ store. */
	private static void steps(GameTestHelper helper, FactoryMachineBlockEntity machine, int count) {
		for (int step = 0; step < count; step++) {
			poweredStep(helper, machine);
		}
	}

	private static void checkUnits(GameTestHelper helper, BottlerBlockEntity bottler, int units) {
		check(helper, bottler.rule().tank().amount() == units, "tank " + bottler.rule().tank().amount() + " instead of " + units);
	}

	/** A new block entity with what {@code machine} saves. */
	private static <T extends FactoryMachineBlockEntity> T reloaded(GameTestHelper helper, T machine) {
		CompoundTag tag = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(machine.getBlockPos(), machine.getBlockState(), tag, helper.getLevel().registryAccess());
		check(helper, loaded != null && loaded.getClass() == machine.getClass(), "loaded " + loaded);
		loaded.setLevel(helper.getLevel());
		@SuppressWarnings("unchecked")
		T same = (T) loaded;
		return same;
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
