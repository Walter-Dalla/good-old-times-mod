package com.goodoldtimes.gametest;

import com.goodoldtimes.forestry.BioGeneratorBlock;
import com.goodoldtimes.forestry.BioGeneratorBlockEntity;
import com.goodoldtimes.forestry.BioGeneratorMenu;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryEnergy;
import com.goodoldtimes.forestry.ForestryEngineBlock;
import com.goodoldtimes.forestry.ForestryEngineBlockEntity;
import com.goodoldtimes.forestry.ForestryEngineKind;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.forestry.ForestryGenerator;
import com.goodoldtimes.forestry.LiquidContainerItem;
import com.goodoldtimes.forestry.energy.BioGeneratorRule;
import com.goodoldtimes.forestry.energy.ForestryEngineRule;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.energy.StorageTier;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;

/** In-world checks of Forestry's bio generator: its slot, the EU it sends, its store, engines facing it, the save. */
public class ForestryGeneratorGameTests {
	/** The generator under test. */
	private static final BlockPos GENERATOR = new BlockPos(3, 2, 3);
	/** Ticks before the first reading. */
	private static final int WARM_UP = 5;
	/** Ticks between two readings (even: biofuel uses a unit every second tick). */
	private static final int MEASURED = 10;
	/** Ticks a cool engine would need to start a stroke and pass its middle, with room to spare. */
	private static final int STROKE_TICKS = 40;

	/** A biofuel bucket in the slot of a generator with a full store: the tank gets 1000 units and the empty bucket stays. */
	@GameTest
	public void biofuelBucketFillsTheTank(GameTestHelper helper) {
		BioGeneratorBlockEntity generator = generatorAt(helper);
		// a full store burns no fuel, so the tank shows exactly what the bucket poured
		generator.rule().setStored(BioGeneratorRule.MAX_STORED);
		generator.setItem(BioGeneratorBlockEntity.CONTAINER_SLOT, new ItemStack(ForestryFluids.BIOFUEL_BUCKET));
		helper.runAfterDelay(2, () -> {
			BioGeneratorRule rule = generator.rule();
			check(helper, rule.tank().amount() == 1000 && BioGeneratorRule.BIOFUEL.equals(rule.tank().fluid()),
					"tank " + rule.tank().amount() + " of " + rule.tank().fluid());
			ItemStack slot = generator.getItem(BioGeneratorBlockEntity.CONTAINER_SLOT);
			check(helper, slot.is(Items.BUCKET) && slot.getCount() == 1, "the slot holds " + slot);
			helper.succeed();
		});
	}

	/**
	 * Two cans of biofuel in the slot: each tick pours one and uses it up, and no empty can stays in
	 * the slot or falls.
	 */
	@GameTest
	public void stackOfTwoBiofuelCansEmptiesOnePerTick(GameTestHelper helper) {
		ItemStack cans = filled(ForestryContainers.CAN, ForestryFluids.BIOFUEL, 2);
		BioGeneratorBlockEntity generator = fullGeneratorHolding(helper, cans.copy());
		BioGeneratorRule rule = generator.rule();
		tickOnce(helper, generator);
		ItemStack slot = generator.getItem(BioGeneratorBlockEntity.CONTAINER_SLOT);
		check(helper, rule.tank().amount() == 1000 && BioGeneratorRule.BIOFUEL.equals(rule.tank().fluid()),
				"after a tick: " + rule.tank().amount() + " of " + rule.tank().fluid());
		check(helper, slot.is(cans.getItem()) && slot.getCount() == 1, "after a tick the slot holds " + slot);
		tickOnce(helper, generator);
		check(helper, rule.tank().amount() == 2000, "after two ticks: " + rule.tank().amount());
		checkUsedUp(helper, generator);
		helper.succeed();
	}

	/** A refractory capsule of biomass in the slot: the tank gets 1000 units and nothing is left. */
	@GameTest
	public void biomassCapsuleIsUsedUp(GameTestHelper helper) {
		BioGeneratorBlockEntity generator = fullGeneratorHolding(helper,
				filled(ForestryContainers.REFRACTORY_CAPSULE, ForestryFluids.BIOMASS, 1));
		BioGeneratorRule rule = generator.rule();
		tickOnce(helper, generator);
		check(helper, rule.tank().amount() == 1000 && BioGeneratorRule.BIOMASS.equals(rule.tank().fluid()),
				"tank " + rule.tank().amount() + " of " + rule.tank().fluid());
		checkUsedUp(helper, generator);
		helper.succeed();
	}

	/**
	 * The biogas engine's new fuels are not the generator's: their cans and the milk bucket stay in
	 * the slot, and automation puts in only the containers of biomass and biofuel.
	 */
	@GameTest
	public void canOfANonFuelStaysInTheSlot(GameTestHelper helper) {
		ItemStack[] refused = {filled(ForestryContainers.CAN, ForestryFluids.SEED_OIL, 1),
				filled(ForestryContainers.CAN, ForestryFluids.HONEY, 1), new ItemStack(Items.MILK_BUCKET)};
		for (ItemStack container : refused) {
			BioGeneratorBlockEntity generator = fullGeneratorHolding(helper, container.copy());
			tickOnce(helper, generator);
			check(helper, generator.rule().tank().amount() == 0, "the tank took " + container);
			ItemStack slot = generator.getItem(BioGeneratorBlockEntity.CONTAINER_SLOT);
			check(helper, ItemStack.matches(slot, container), "the slot holds " + slot + ", not " + container);
			check(helper, !generator.canPlaceItemThroughFace(BioGeneratorBlockEntity.CONTAINER_SLOT, container, Direction.UP),
					"automation puts in " + container);
		}
		BioGeneratorBlockEntity generator = generatorAt(helper);
		for (ItemStack container : new ItemStack[] {filled(ForestryContainers.CAN, ForestryFluids.BIOFUEL, 1),
				filled(ForestryContainers.WAX_CAPSULE, ForestryFluids.BIOMASS, 1), new ItemStack(ForestryFluids.BIOMASS_BUCKET)}) {
			check(helper, generator.canPlaceItemThroughFace(BioGeneratorBlockEntity.CONTAINER_SLOT, container, Direction.UP),
					"automation does not put in " + container);
		}
		helper.succeed();
	}

	/**
	 * A bucket of biofuel goes in by shift-click and, in a second round, through the item lookup of a
	 * side; each time the tank gets 1000 units and the empty bucket stays, which the side does not
	 * give back. A water cell, full but of no fuel, is refused both ways.
	 */
	@GameTest
	public void bucketOfBiofuelFillsTheGenerator(GameTestHelper helper) {
		BioGeneratorBlockEntity generator = fullGeneratorHolding(helper, ItemStack.EMPTY);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BioGeneratorMenu menu = BioGeneratorMenu.server(0, player.getInventory(), generator);
		player.getInventory().setItem(0, new ItemStack(ForestryFluids.BIOFUEL_BUCKET));
		menu.quickMoveStack(player, menu.slots.size() - 9);
		tickOnce(helper, generator);
		checkPoured(helper, generator, 1000);
		generator.setItem(BioGeneratorBlockEntity.CONTAINER_SLOT, ItemStack.EMPTY);
		Storage<ItemVariant> side = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(GENERATOR), Direction.NORTH);
		ItemStack cell = new ItemStack(Ic2Materials.WATER_CELL);
		check(helper, StorageUtil.simulateInsert(side, ItemVariant.of(cell), 1, null) == 0, "the side takes a water cell");
		check(helper, !menu.getSlot(0).mayPlace(cell), "the slot takes a water cell");
		try (Transaction transaction = Transaction.openOuter()) {
			check(helper, side.insert(ItemVariant.of(ForestryFluids.BIOFUEL_BUCKET), 1, transaction) == 1, "the side refuses biofuel");
			transaction.commit();
		}
		tickOnce(helper, generator);
		checkPoured(helper, generator, 2000);
		check(helper, StorageUtil.simulateExtract(side, ItemVariant.of(Items.BUCKET), 1, null) == 0, "the side gives the empty bucket");
		helper.succeed();
	}

	private static void checkPoured(GameTestHelper helper, BioGeneratorBlockEntity generator, int units) {
		BioGeneratorRule rule = generator.rule();
		check(helper, rule.tank().amount() == units && BioGeneratorRule.BIOFUEL.equals(rule.tank().fluid()),
				"tank " + rule.tank().amount() + " of " + rule.tank().fluid());
		ItemStack slot = generator.getItem(BioGeneratorBlockEntity.CONTAINER_SLOT);
		check(helper, slot.is(Items.BUCKET) && slot.getCount() == 1, "the slot holds " + slot);
	}

	/** Shift-clicked in the generator's screen, cobblestone stays in the inventory, also with cobblestone already in the slot. */
	@GameTest
	public void shiftClickOfCobblestoneStaysInTheInventory(GameTestHelper helper) {
		BioGeneratorBlockEntity generator = fullGeneratorHolding(helper, ItemStack.EMPTY);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BioGeneratorMenu menu = BioGeneratorMenu.server(0, player.getInventory(), generator);
		player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 3));
		menu.quickMoveStack(player, menu.slots.size() - 9);
		check(helper, generator.isEmpty() && !menu.getSlot(0).mayPlace(new ItemStack(Items.COBBLESTONE)), "the slot took cobblestone");
		generator.setItem(BioGeneratorBlockEntity.CONTAINER_SLOT, new ItemStack(Items.COBBLESTONE));
		menu.quickMoveStack(player, menu.slots.size() - 9);
		check(helper, generator.getItem(BioGeneratorBlockEntity.CONTAINER_SLOT).getCount() == 1, "cobblestone joined cobblestone");
		check(helper, player.getInventory().getItem(0).getCount() == 3, "the inventory holds " + player.getInventory().getItem(0));
		helper.succeed();
	}

	/** Places a generator with {@code container} in its slot and a full store, so that it burns no fuel. */
	private static BioGeneratorBlockEntity fullGeneratorHolding(GameTestHelper helper, ItemStack container) {
		BioGeneratorBlockEntity generator = generatorAt(helper);
		generator.rule().setStored(BioGeneratorRule.MAX_STORED);
		generator.setItem(BioGeneratorBlockEntity.CONTAINER_SLOT, container);
		return generator;
	}

	/** One server tick of the generator, run here so that a check sees exactly that many. */
	private static void tickOnce(GameTestHelper helper, BioGeneratorBlockEntity generator) {
		BioGeneratorBlockEntity.serverTick(helper.getLevel(), generator.getBlockPos(), generator.getBlockState(), generator);
	}

	private static ItemStack filled(LiquidContainerItem empty, Fluid fluid, int count) {
		return new ItemStack(ForestryContainers.filled(empty, fluid), count);
	}

	/** The container was used up: the slot is empty and nothing lies on the ground. */
	private static void checkUsedUp(GameTestHelper helper, BioGeneratorBlockEntity generator) {
		ItemStack slot = generator.getItem(BioGeneratorBlockEntity.CONTAINER_SLOT);
		check(helper, slot.isEmpty(), "the slot holds " + slot);
		check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "an item fell");
	}

	/**
	 * Biofuel in the tank and a BatBox to the east (its output turned away): the BatBox gains EU,
	 * the generator keeps nothing, and the tank loses one unit every second tick.
	 */
	@GameTest
	public void biofuelFeedsABatBox(GameTestHelper helper) {
		BlockPos boxPos = GENERATOR.east();
		helper.setBlock(boxPos, Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.EAST));
		BioGeneratorBlockEntity generator = generatorAt(helper);
		generator.rule().fill(BioGeneratorRule.BIOFUEL, 1000, true);
		EuStorageBlockEntity box = helper.getBlockEntity(boxPos, EuStorageBlockEntity.class);
		helper.runAfterDelay(WARM_UP, () -> {
			int fuelBefore = generator.rule().tank().amount();
			int boxBefore = box.buffer().energy();
			check(helper, boxBefore > 0, "the BatBox holds " + boxBefore);
			helper.runAfterDelay(MEASURED, () -> {
				int fuelAfter = generator.rule().tank().amount();
				check(helper, fuelBefore - fuelAfter == MEASURED / 2,
						"tank " + fuelBefore + " then " + fuelAfter + " after " + MEASURED + " ticks");
				check(helper, box.buffer().energy() > boxBefore, "the BatBox went from " + boxBefore + " to " + box.buffer().energy());
				check(helper, generator.rule().stored() == 0, "the generator kept " + generator.rule().stored());
				helper.succeed();
			});
		});
	}

	/**
	 * No sink: from 29900 the store takes the biofuel packets back until it passes 29990 (29996
	 * after three of 32), then the fuel is no longer used and the store stays.
	 */
	@GameTest
	public void storeRisesAndStopsWithNoSink(GameTestHelper helper) {
		BioGeneratorBlockEntity generator = generatorAt(helper);
		BioGeneratorRule rule = generator.rule();
		rule.fill(BioGeneratorRule.BIOFUEL, 1000, true);
		rule.setStored(29900);
		helper.runAfterDelay(WARM_UP, () -> {
			check(helper, rule.stored() == 29996, "store " + rule.stored());
			int fuel = rule.tank().amount();
			helper.runAfterDelay(MEASURED, () -> {
				check(helper, rule.stored() == 29996, "store " + rule.stored());
				check(helper, rule.tank().amount() == fuel, "tank " + fuel + " then " + rule.tank().amount());
				helper.succeed();
			});
		});
	}

	/**
	 * A peat-fired engine holding energy, under redstone, east of the generator: it turns to the
	 * generator (an MJ receiver) and never starts a stroke, since the generator takes nothing.
	 */
	@GameTest(maxTicks = STROKE_TICKS + 5)
	public void engineFacingTheGeneratorStaysIdle(GameTestHelper helper) {
		BlockPos enginePos = GENERATOR.east();
		generatorAt(helper);
		helper.setBlock(enginePos, ForestryEnergy.block(ForestryEngineKind.PEAT_FIRED));
		Direction facing = helper.getBlockState(enginePos).getValue(ForestryEngineBlock.FACING);
		check(helper, facing == Direction.WEST, "the engine faces " + facing);
		ForestryEngineBlockEntity engine = helper.getBlockEntity(enginePos, ForestryEngineBlockEntity.class);
		engine.rule().setEnergy(1000);
		helper.setBlock(enginePos.east(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(STROKE_TICKS, () -> {
			check(helper, engine.rule().strokePart() == ForestryEngineRule.IDLE && engine.rule().progress() == 0.0F,
					"stroke part " + engine.rule().strokePart() + ", progress " + engine.rule().progress());
			check(helper, engine.rule().energy() == 1000, "energy " + engine.rule().energy());
			helper.succeed();
		});
	}

	/** Saved and loaded into a new block entity: the store, the tank, the half-tick mark and the slot come back. */
	@GameTest
	public void generatorKeepsTankStoreAndSlotThroughSave(GameTestHelper helper) {
		BioGeneratorBlockEntity generator = generatorAt(helper);
		BioGeneratorRule rule = generator.rule();
		rule.setStored(12345);
		rule.fill(BioGeneratorRule.BIOMASS, 4321, true);
		rule.setHalfTick(true);
		generator.setItem(BioGeneratorBlockEntity.CONTAINER_SLOT, new ItemStack(ForestryFluids.BIOMASS_BUCKET));
		CompoundTag tag = generator.saveWithFullMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = BlockEntity.loadStatic(generator.getBlockPos(), generator.getBlockState(), tag,
				helper.getLevel().registryAccess());
		check(helper, loaded instanceof BioGeneratorBlockEntity, "loaded " + loaded);
		BioGeneratorBlockEntity back = (BioGeneratorBlockEntity) loaded;
		BioGeneratorRule backRule = back.rule();
		check(helper, backRule.stored() == 12345, "store " + backRule.stored());
		check(helper, backRule.tank().amount() == 4321, "tank " + backRule.tank().amount());
		check(helper, BioGeneratorRule.BIOMASS.equals(backRule.tank().fluid()), "fluid " + backRule.tank().fluid());
		check(helper, backRule.halfTick(), "half-tick mark lost");
		ItemStack slot = back.getItem(BioGeneratorBlockEntity.CONTAINER_SLOT);
		check(helper, slot.is(ForestryFluids.BIOMASS_BUCKET) && slot.getCount() == 1, "slot " + slot);
		helper.succeed();
	}

	/**
	 * The screen's menu over a placed generator reads back what it holds: the tank's units and
	 * fluid (sent as raw id + 1), the capacity, and the store put back together from its two 16-bit
	 * halves, for a store of 30022 and one above 65535.
	 */
	@GameTest
	public void menuReadsBackTheGenerator(GameTestHelper helper) {
		BioGeneratorBlockEntity generator = generatorAt(helper);
		BioGeneratorRule rule = generator.rule();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BioGeneratorMenu menu = BioGeneratorMenu.server(0, player.getInventory(), generator);
		check(helper, menu.fuelFluid() == null, "a tank that never held fluid reads " + menu.fuelFluid());
		rule.fill(BioGeneratorRule.BIOFUEL, 4321, true);
		for (int stored : new int[] {30022, 70000}) {
			rule.setStored(stored);
			check(helper, menu.stored() == stored, "store " + stored + " read as " + menu.stored());
		}
		check(helper, menu.fuelQty() == 4321, "units " + menu.fuelQty());
		Fluid fluid = menu.fuelFluid();
		String id = fluid == null ? null : BuiltInRegistries.FLUID.getKey(fluid).toString();
		check(helper, BioGeneratorRule.BIOFUEL.equals(id), "fluid " + id);
		check(helper, menu.capacity() == BioGeneratorRule.MAX_STORED, "capacity " + menu.capacity());
		helper.succeed();
	}

	/** Broken, the generator spills the container in its slot. */
	@GameTest
	public void brokenGeneratorDropsItsSlot(GameTestHelper helper) {
		BioGeneratorBlockEntity generator = generatorAt(helper);
		generator.rule().setStored(BioGeneratorRule.MAX_STORED);
		generator.setItem(BioGeneratorBlockEntity.CONTAINER_SLOT, new ItemStack(Items.WATER_BUCKET));
		helper.destroyBlock(GENERATOR);
		int buckets = 0;
		for (ItemEntity entity : helper.getEntities(EntityTypes.ITEM)) {
			if (entity.getItem().is(Items.WATER_BUCKET)) {
				buckets += entity.getItem().getCount();
			}
		}
		check(helper, buckets == 1, "on the ground: " + buckets + " water buckets");
		helper.succeed();
	}

	/** Places the generator facing west and returns its block entity. */
	private static BioGeneratorBlockEntity generatorAt(GameTestHelper helper) {
		helper.setBlock(GENERATOR, ForestryGenerator.BLOCK.defaultBlockState().setValue(BioGeneratorBlock.FACING, Direction.WEST));
		return helper.getBlockEntity(GENERATOR, BioGeneratorBlockEntity.class);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
