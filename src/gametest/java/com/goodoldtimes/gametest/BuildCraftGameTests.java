package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.EngineBlock;
import com.goodoldtimes.buildcraft.EngineBlockEntity;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.EngineMenu;
import com.goodoldtimes.buildcraft.MjSides;
import com.goodoldtimes.buildcraft.OilDepositFeature;
import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.energy.EngineFuel;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.energy.SteamEngineRule;
import com.goodoldtimes.forestry.ForestryContainers;
import com.goodoldtimes.forestry.ForestryFluids;
import com.goodoldtimes.ic2.Ic2Materials;

import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** In-world checks of BuildCraft: the oil and the fuel, the engines. */
public class BuildCraftGameTests {
	/** Where the oil source of the bucket test is placed. */
	private static final BlockPos SOURCE = new BlockPos(3, 2, 3);
	/** The block between the two sources of {@link #oilMakesNoNewSource}. */
	private static final BlockPos MIDDLE = new BlockPos(3, 2, 3);

	/** An oil source placed in the world is a source of oil; the bucket takes it whole and leaves air. */
	@GameTest
	public void oilBucketRoundTrip(GameTestHelper helper) {
		helper.setBlock(SOURCE, BuildCraftFluids.OIL_BLOCK);
		BlockState state = helper.getBlockState(SOURCE);
		FluidState fluid = state.getFluidState();
		check(helper, fluid.getType() == BuildCraftFluids.OIL && fluid.isSource(), "placed oil holds " + fluid);
		ItemStack bucket = ((BucketPickup) state.getBlock()).pickupBlock(null, helper.getLevel(), helper.absolutePos(SOURCE), state);
		check(helper, bucket.is(BuildCraftFluids.OIL_BUCKET) && bucket.getCount() == 1, "picked up " + bucket);
		check(helper, helper.getBlockState(SOURCE).isAir(), "left behind " + helper.getBlockState(SOURCE));
		helper.succeed();
	}

	/**
	 * Two oil sources with one empty block between them, on stone and walled in by stone: water
	 * would make the middle a third source; oil leaves it flowing.
	 */
	@GameTest(maxTicks = 80)
	public void oilMakesNoNewSource(GameTestHelper helper) {
		BlockPos west = MIDDLE.west();
		BlockPos east = MIDDLE.east();
		for (BlockPos pos : new BlockPos[] {west, MIDDLE, east}) {
			helper.setBlock(pos.below(), Blocks.STONE);
			helper.setBlock(pos.north(), Blocks.STONE);
			helper.setBlock(pos.south(), Blocks.STONE);
		}
		helper.setBlock(west.west(), Blocks.STONE);
		helper.setBlock(east.east(), Blocks.STONE);
		helper.setBlock(west, BuildCraftFluids.OIL_BLOCK);
		helper.setBlock(east, BuildCraftFluids.OIL_BLOCK);
		helper.runAfterDelay(6 * BuildCraftFluids.OIL_TICK_DELAY, () -> {
			FluidState middle = helper.getBlockState(MIDDLE).getFluidState();
			check(helper, middle.getType() == BuildCraftFluids.OIL, "the middle holds " + middle);
			check(helper, !middle.isSource(), "the middle became a source");
			check(helper, helper.getBlockState(west).getFluidState().isSource() && helper.getBlockState(east).getFluidState().isSource(),
					"a source was lost");
			helper.succeed();
		});
	}

	/** The fuel is never a block and its bucket cannot pour, but a tank reads one bucket of fuel in it. */
	@GameTest
	public void fuelIsNeverABlock(GameTestHelper helper) {
		BlockState legacy = BuildCraftFluids.FUEL.defaultFluidState().createLegacyBlock();
		check(helper, legacy.isAir(), "the fuel's block is " + legacy);
		check(helper, !(BuildCraftFluids.FUEL_BUCKET instanceof BucketItem), "the fuel bucket is a BucketItem");
		ItemStack stack = new ItemStack(BuildCraftFluids.FUEL_BUCKET);
		Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
		check(helper, storage != null, "no fluid storage in the fuel bucket");
		long fuel = 0;
		for (StorageView<FluidVariant> view : storage) {
			if (view.getResource().equals(FluidVariant.of(BuildCraftFluids.FUEL))) {
				fuel += view.getAmount();
			}
		}
		check(helper, fuel == FluidConstants.BUCKET, "fuel in the bucket: " + fuel);
		helper.succeed();
	}

	/**
	 * The oil deposit's world over the test level: it sees the sand and the air of a column built
	 * here and its top, and {@code setOil} leaves an oil source. No ceiling over the structure, so the
	 * column is the highest block. The rule itself never runs here: it writes at absolute depths,
	 * outside the structure, in a world kept between runs.
	 */
	@GameTest(skyAccess = true)
	public void oilWorldAdapterReadsAndWrites(GameTestHelper helper) {
		BlockPos sand = new BlockPos(2, 2, 2);
		helper.setBlock(sand.below(), Blocks.STONE);
		helper.setBlock(sand, Blocks.SAND);
		BlockPos at = helper.absolutePos(sand);
		OilDepositFeature.LevelWorld world = new OilDepositFeature.LevelWorld(helper.getLevel(), new OilDepositFeature(), at);
		check(helper, world.isSand(at.getX(), at.getY(), at.getZ()) && !world.isAir(at.getX(), at.getY(), at.getZ()), "the sand is not seen");
		check(helper, world.isAir(at.getX(), at.getY() + 1, at.getZ()), "the air above the sand is not seen");
		check(helper, !world.isSand(at.getX(), at.getY() - 1, at.getZ()), "the stone reads as sand");
		check(helper, world.top(at.getX(), at.getZ()) == at.getY(), "top " + world.top(at.getX(), at.getZ()) + ", sand at " + at.getY());
		world.setOil(at.getX(), at.getY() + 1, at.getZ());
		FluidState oil = helper.getBlockState(sand.above()).getFluidState();
		check(helper, oil.getType() == BuildCraftFluids.OIL && oil.isSource(), "setOil left " + helper.getBlockState(sand.above()));
		check(helper, world.isOil(at.getX(), at.getY() + 1, at.getZ()), "the oil is not seen");
		// no spill around the structure before the next run
		helper.setBlock(sand.above(), Blocks.AIR);
		helper.succeed();
	}

	/** Where the engine of the one-engine tests stands. */
	private static final BlockPos ENGINE = new BlockPos(3, 2, 3);

	/** Each face of the rules is the game's direction of the same name, both ways. */
	@GameTest
	public void mjSidesPairTheSixFaces(GameTestHelper helper) {
		Map<MjSide, Direction> pairs = Map.of(MjSide.DOWN, Direction.DOWN, MjSide.UP, Direction.UP, MjSide.NORTH, Direction.NORTH,
				MjSide.SOUTH, Direction.SOUTH, MjSide.WEST, Direction.WEST, MjSide.EAST, Direction.EAST);
		pairs.forEach((side, direction) -> {
			check(helper, MjSides.direction(side) == direction, side + " gives " + MjSides.direction(side));
			check(helper, MjSides.of(direction) == side, direction + " gives " + MjSides.of(direction));
		});
		helper.succeed();
	}

	/** An engine takes MJ on its faces; a stone block has no receiver. */
	@GameTest
	public void engineExposesMj(GameTestHelper helper) {
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.REDSTONE));
		BlockPos stone = ENGINE.east(2);
		helper.setBlock(stone, Blocks.STONE);
		check(helper, BuildCraftEnergy.MJ.find(helper.getLevel(), helper.absolutePos(ENGINE), null) != null, "the engine has no MJ receiver");
		check(helper, BuildCraftEnergy.MJ.find(helper.getLevel(), helper.absolutePos(stone), null) == null, "the stone has an MJ receiver");
		helper.succeed();
	}

	/**
	 * Placed, an engine turns to a receiver, trying the faces from the one after up: a receiver only
	 * to the west → west; receivers north and east → north; none → it stays up. Other engines are
	 * the receivers.
	 */
	@GameTest
	public void enginePlacedBesideReceiverFacesIt(GameTestHelper helper) {
		EngineBlock engine = BuildCraftEnergy.block(EngineKind.REDSTONE);
		BlockPos westOnly = new BlockPos(2, 2, 1);
		helper.setBlock(westOnly.west(), engine);
		helper.setBlock(westOnly, engine);
		BlockPos northAndEast = new BlockPos(2, 2, 5);
		helper.setBlock(northAndEast.north(), engine);
		helper.setBlock(northAndEast.east(), engine);
		helper.setBlock(northAndEast, engine);
		BlockPos alone = new BlockPos(5, 2, 1);
		helper.setBlock(alone, engine);
		checkFacing(helper, westOnly, Direction.WEST);
		checkFacing(helper, northAndEast, Direction.NORTH);
		checkFacing(helper, alone, Direction.UP);
		helper.succeed();
	}

	/** With receivers north and east, the engine faces north; one click with the wrench turns it east. */
	@GameTest
	public void wrenchTurnsEngine(GameTestHelper helper) {
		EngineBlock engine = BuildCraftEnergy.block(EngineKind.REDSTONE);
		helper.setBlock(ENGINE.north(), engine);
		helper.setBlock(ENGINE.east(), engine);
		helper.setBlock(ENGINE, engine);
		checkFacing(helper, ENGINE, Direction.NORTH);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		helper.useBlock(ENGINE, player);
		checkFacing(helper, ENGINE, Direction.EAST);
		EngineBlockEntity placed = engineAt(helper, ENGINE);
		helper.runAfterDelay(1, () -> {
			check(helper, placed.rule().facing().name().equals(Direction.EAST.name()), "the rule faces " + placed.rule().facing());
			helper.succeed();
		});
	}

	/** A redstone block beside a redstone engine: within 45 ticks it holds energy; its unpowered twin holds none. */
	@GameTest(maxTicks = 45)
	public void poweredRedstoneEngineGainsEnergy(GameTestHelper helper) {
		BlockPos powered = new BlockPos(2, 2, 2);
		BlockPos twin = new BlockPos(5, 2, 5);
		helper.setBlock(powered, BuildCraftEnergy.block(EngineKind.REDSTONE));
		helper.setBlock(powered.west(), Blocks.REDSTONE_BLOCK);
		helper.setBlock(twin, BuildCraftEnergy.block(EngineKind.REDSTONE));
		EngineBlockEntity engine = engineAt(helper, powered);
		EngineBlockEntity unpowered = engineAt(helper, twin);
		helper.succeedWhen(() -> {
			check(helper, unpowered.rule().energy() == 0, "the unpowered engine holds " + unpowered.rule().energy());
			check(helper, engine.rule().energy() >= 1, "the powered engine holds " + engine.rule().energy());
		});
	}

	/** A redstone engine pushed above its maximum blows up (range 1) and is gone. */
	@GameTest
	public void engineExplodesAtItsRange(GameTestHelper helper) {
		EngineBlock block = BuildCraftEnergy.block(EngineKind.REDSTONE);
		helper.setBlock(ENGINE, block);
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.rule().addEnergy(engine.rule().maxEnergy() + 1);
		helper.runAfterDelay(1, () -> {
			helper.assertBlockNotPresent(block, ENGINE);
			helper.succeed();
		});
	}

	/** Coal in the slot of a powered steam engine: one coal leaves the slot, the engine burns and gains energy. */
	@GameTest
	public void steamEngineBurnsCoal(GameTestHelper helper) {
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.STEAM));
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.setItem(EngineBlockEntity.SLOT, new ItemStack(Items.COAL, 2));
		helper.setBlock(ENGINE.west(), Blocks.REDSTONE_BLOCK);
		helper.succeedWhen(() -> {
			check(helper, engine.getItem(EngineBlockEntity.SLOT).getCount() == 1, "the slot holds " + engine.getItem(EngineBlockEntity.SLOT));
			check(helper, engine.burning(), "the engine does not burn");
			check(helper, engine.rule().energy() > 0, "the engine holds no energy");
		});
	}

	/** Without a redstone signal the steam engine never takes an item. */
	@GameTest
	public void unpoweredSteamEngineTakesNoFuel(GameTestHelper helper) {
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.STEAM));
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.setItem(EngineBlockEntity.SLOT, new ItemStack(Items.COAL));
		helper.runAfterDelay(10, () -> {
			check(helper, engine.getItem(EngineBlockEntity.SLOT).getCount() == 1, "the slot holds " + engine.getItem(EngineBlockEntity.SLOT));
			check(helper, ((SteamEngineRule) engine.rule()).burnTime() == 0, "the engine burns");
			helper.succeed();
		});
	}

	/**
	 * A fuelled, powered steam engine placed beside a second (unfuelled, unpowered) steam engine
	 * turns to it and delivers: the first stroke passes its middle about 26 ticks in, at 0.02.
	 */
	@GameTest(maxTicks = 60)
	public void steamEngineFeedsEngine(GameTestHelper helper) {
		BlockPos receiver = ENGINE.west();
		helper.setBlock(receiver, BuildCraftEnergy.block(EngineKind.STEAM));
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.STEAM));
		checkFacing(helper, ENGINE, Direction.WEST);
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.setItem(EngineBlockEntity.SLOT, new ItemStack(Items.COAL));
		helper.setBlock(ENGINE.east(), Blocks.REDSTONE_BLOCK);
		EngineBlockEntity fed = engineAt(helper, receiver);
		helper.succeedWhen(() -> check(helper, fed.rule().energy() > 0, "the fed engine holds no energy"));
	}

	/** A lava bucket burns in a powered steam engine and leaves the empty bucket in the slot. */
	@GameTest
	public void steamEngineLeavesBucketRemainder(GameTestHelper helper) {
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.STEAM));
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.setItem(EngineBlockEntity.SLOT, new ItemStack(Items.LAVA_BUCKET));
		helper.setBlock(ENGINE.west(), Blocks.REDSTONE_BLOCK);
		helper.succeedWhen(() -> {
			check(helper, engine.getItem(EngineBlockEntity.SLOT).is(Items.BUCKET), "the slot holds " + engine.getItem(EngineBlockEntity.SLOT));
			check(helper, ((SteamEngineRule) engine.rule()).burnTime() > 0, "the lava does not burn");
		});
	}

	/** The item storage lookup reaches the steam engine's slot from a face; the redstone and combustion engines expose none. */
	@GameTest
	public void steamEngineSlotIsOpenToHoppers(GameTestHelper helper) {
		BlockPos redstone = ENGINE.east(2);
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.STEAM));
		helper.setBlock(redstone, BuildCraftEnergy.block(EngineKind.REDSTONE));
		ItemVariant coal = ItemVariant.of(Items.COAL);
		Storage<ItemVariant> steam = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ENGINE), Direction.UP);
		check(helper, steam != null && StorageUtil.simulateInsert(steam, coal, 1, null) == 1, "no slot open on the steam engine");
		Storage<ItemVariant> other = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(redstone), Direction.UP);
		check(helper, other == null || StorageUtil.simulateInsert(other, coal, 1, null) == 0, "a slot open on the redstone engine");
		BlockPos combustion = ENGINE.west(2);
		helper.setBlock(combustion, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		ItemVariant lava = ItemVariant.of(Items.LAVA_BUCKET);
		for (Direction direction : Direction.values()) {
			Storage<ItemVariant> closed = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(combustion), direction);
			check(helper, closed == null || StorageUtil.simulateInsert(closed, lava, 1, null) == 0,
					"the combustion engine's slot is open on " + direction);
		}
		helper.succeed();
	}

	/**
	 * Cobblestone goes into the steam engine's slot neither by shift-click (also with cobblestone
	 * already there, from a world saved before the filter) nor through any face; coal goes in both ways.
	 */
	@GameTest
	public void steamEngineRefusesWhatDoesNotBurn(GameTestHelper helper) {
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.STEAM));
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		EngineMenu menu = EngineMenu.server(1, player.getInventory(), engine);
		int hotbar = menu.slots.size() - 9;
		player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 3));
		menu.quickMoveStack(player, hotbar);
		check(helper, engine.isEmpty(), "shift-click put in " + engine.getItem(EngineBlockEntity.SLOT));
		for (Direction direction : Direction.values()) {
			Storage<ItemVariant> side = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ENGINE), direction);
			try (Transaction transaction = Transaction.openOuter()) {
				check(helper, side.insert(ItemVariant.of(Items.COBBLESTONE), 1, transaction) == 0, direction + " took cobblestone");
				check(helper, side.insert(ItemVariant.of(Items.COAL), 1, transaction) == 1, direction + " refused coal");
			}
		}
		check(helper, engine.isEmpty(), "the slot holds " + engine.getItem(EngineBlockEntity.SLOT));
		engine.setItem(EngineBlockEntity.SLOT, new ItemStack(Items.COBBLESTONE));
		menu.quickMoveStack(player, hotbar);
		check(helper, engine.getItem(EngineBlockEntity.SLOT).getCount() == 1, "cobblestone joined cobblestone");
		engine.setItem(EngineBlockEntity.SLOT, ItemStack.EMPTY);
		player.getInventory().setItem(0, new ItemStack(Items.COAL, 2));
		menu.quickMoveStack(player, hotbar);
		ItemStack slot = engine.getItem(EngineBlockEntity.SLOT);
		check(helper, slot.is(Items.COAL) && slot.getCount() == 2, "the slot holds " + slot + ", not two coals");
		helper.succeed();
	}

	/**
	 * Each container is let in by hand, pours one bucket into its tank and leaves what it should: the
	 * oil bucket and the water bucket the empty bucket, Forestry's can nothing, IC2's cell the empty
	 * cell. A bucket of milk, a can of biomass and a bottle of water (less than a bucket) are refused.
	 */
	@GameTest
	public void combustionEngineTakesAnyContainerOfItsLiquids(GameTestHelper helper) {
		checkPours(helper, new ItemStack(BuildCraftFluids.OIL_BUCKET), EngineFuel.OIL, Items.BUCKET);
		checkPours(helper, new ItemStack(ForestryContainers.filled(ForestryContainers.CAN, BuildCraftFluids.FUEL)), EngineFuel.FUEL, Items.AIR);
		checkPours(helper, new ItemStack(Items.WATER_BUCKET), null, Items.BUCKET);
		checkPours(helper, new ItemStack(Ic2Materials.WATER_CELL), null, Ic2Materials.EMPTY_CELL);
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		EngineMenu menu = EngineMenu.server(1, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), engineAt(helper, ENGINE));
		for (ItemStack refused : new ItemStack[] {new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.COAL),
				new ItemStack(ForestryContainers.filled(ForestryContainers.CAN, ForestryFluids.BIOMASS)),
				PotionContents.createItemStack(Items.POTION, Potions.WATER)}) {
			check(helper, !menu.getSlot(0).mayPlace(refused), "the slot takes " + refused);
		}
		helper.succeed();
	}

	/** {@code container} in the slot of a new combustion engine, one tick: a bucket of {@code fuel} (null: of coolant) in, {@code left} in the slot. */
	private static void checkPours(GameTestHelper helper, ItemStack container, EngineFuel fuel, Item left) {
		helper.setBlock(ENGINE, Blocks.AIR);
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		CombustionEngineRule rule = (CombustionEngineRule) engine.rule();
		EngineMenu menu = EngineMenu.server(1, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), engine);
		check(helper, menu.getSlot(0).mayPlace(container), "the slot refuses " + container);
		engine.setItem(EngineBlockEntity.SLOT, container.copy());
		EngineBlockEntity.serverTick(helper.getLevel(), engine.getBlockPos(), engine.getBlockState(), engine);
		check(helper, rule.fuelQty() == (fuel == null ? 0 : CombustionEngineRule.BUCKET) && (fuel == null || rule.fuel() == fuel),
				container + ": fuel " + rule.fuelQty() + " of " + rule.fuel());
		check(helper, rule.coolantQty() == (fuel == null ? CombustionEngineRule.BUCKET : 0), container + ": coolant " + rule.coolantQty());
		ItemStack slot = engine.getItem(EngineBlockEntity.SLOT);
		check(helper, left == Items.AIR ? slot.isEmpty() : slot.is(left) && slot.getCount() == 1, container + " left " + slot);
	}

	/** A lava bucket in the slot: the next ticks the slot holds the empty bucket and the tank 1000 units of lava. */
	@GameTest
	public void combustionEngineTakesLavaBucket(GameTestHelper helper) {
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		CombustionEngineRule rule = (CombustionEngineRule) engine.rule();
		engine.setItem(EngineBlockEntity.SLOT, new ItemStack(Items.LAVA_BUCKET));
		helper.succeedWhen(() -> {
			check(helper, engine.getItem(EngineBlockEntity.SLOT).is(Items.BUCKET), "the slot holds " + engine.getItem(EngineBlockEntity.SLOT));
			check(helper, rule.fuel() == EngineFuel.LAVA && rule.fuelQty() == CombustionEngineRule.BUCKET,
					"the tank holds " + rule.fuelQty() + " of " + rule.fuel());
		});
	}

	/** With lava in the tank, an oil bucket in the slot stays full. */
	@GameTest
	public void combustionEngineRefusesSecondFuel(GameTestHelper helper) {
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		CombustionEngineRule rule = (CombustionEngineRule) engine.rule();
		rule.fillFuel(EngineFuel.LAVA, CombustionEngineRule.BUCKET, true);
		engine.setItem(EngineBlockEntity.SLOT, new ItemStack(BuildCraftFluids.OIL_BUCKET));
		helper.runAfterDelay(5, () -> {
			check(helper, engine.getItem(EngineBlockEntity.SLOT).is(BuildCraftFluids.OIL_BUCKET), "the slot holds " + engine.getItem(EngineBlockEntity.SLOT));
			check(helper, rule.fuel() == EngineFuel.LAVA && rule.fuelQty() == CombustionEngineRule.BUCKET,
					"the tank holds " + rule.fuelQty() + " of " + rule.fuel());
			helper.succeed();
		});
	}

	/**
	 * The fluid lookup on a side face of a combustion engine (facing up): an aborted insert of one
	 * bucket of water leaves the coolant at 0, a committed one makes it 1000. The front gives no
	 * storage, and the steam engine none on any face.
	 */
	@GameTest
	public void combustionEngineTakesFluidOnItsSides(GameTestHelper helper) {
		BlockPos steam = ENGINE.east(2);
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		helper.setBlock(steam, BuildCraftEnergy.block(EngineKind.STEAM));
		checkFacing(helper, ENGINE, Direction.UP);
		CombustionEngineRule rule = (CombustionEngineRule) engineAt(helper, ENGINE).rule();
		Storage<FluidVariant> side = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ENGINE), Direction.NORTH);
		check(helper, side != null, "no fluid storage on the side");
		FluidVariant water = FluidVariant.of(Fluids.WATER);
		try (Transaction transaction = Transaction.openOuter()) {
			check(helper, side.insert(water, FluidConstants.BUCKET, transaction) == FluidConstants.BUCKET, "the bucket was not taken");
		}
		check(helper, rule.coolantQty() == 0, "an aborted insert left " + rule.coolantQty());
		try (Transaction transaction = Transaction.openOuter()) {
			side.insert(water, FluidConstants.BUCKET, transaction);
			transaction.commit();
		}
		check(helper, rule.coolantQty() == CombustionEngineRule.BUCKET, "coolant " + rule.coolantQty());
		check(helper, FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ENGINE), Direction.UP) == null, "the front takes fluid");
		for (Direction direction : Direction.values()) {
			check(helper, FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(steam), direction) == null,
					"the steam engine takes fluid on " + direction);
		}
		helper.succeed();
	}

	/** Oil in the tank, powered: energy and heat grow, the oil goes down. */
	@GameTest
	public void combustionEngineRunsOnOil(GameTestHelper helper) {
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		CombustionEngineRule rule = (CombustionEngineRule) engine.rule();
		rule.fillFuel(EngineFuel.OIL, CombustionEngineRule.BUCKET, true);
		helper.setBlock(ENGINE.west(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(15, () -> {
			check(helper, rule.energy() > 0, "energy " + rule.energy());
			check(helper, rule.heat() > 0, "heat " + rule.heat());
			check(helper, rule.fuelQty() < CombustionEngineRule.BUCKET, "oil " + rule.fuelQty());
			helper.succeed();
		});
	}

	/**
	 * A biofuel bucket in the slot of a powered engine: the empty bucket stays, the engine burns it,
	 * the menu says fuel kind 4, the kind survives a save, and a side face takes more of the fluid.
	 */
	@GameTest
	public void combustionEngineBurnsBiofuel(GameTestHelper helper) {
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		CombustionEngineRule rule = (CombustionEngineRule) engine.rule();
		engine.setItem(EngineBlockEntity.SLOT, new ItemStack(ForestryFluids.BIOFUEL_BUCKET));
		helper.setBlock(ENGINE.west(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(15, () -> {
			check(helper, engine.getItem(EngineBlockEntity.SLOT).is(Items.BUCKET), "the slot holds " + engine.getItem(EngineBlockEntity.SLOT));
			check(helper, rule.fuel() == EngineFuel.BIOFUEL && rule.fuelQty() == CombustionEngineRule.BUCKET - 1,
					"the tank holds " + rule.fuelQty() + " of " + rule.fuel());
			check(helper, rule.energy() > 0 && rule.heat() > 0, "energy " + rule.energy() + ", heat " + rule.heat());
			EngineMenu menu = EngineMenu.server(1, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), engine);
			check(helper, menu.data(EngineMenu.DATA_FUEL_KIND) == 4, "the menu says fuel kind " + menu.data(EngineMenu.DATA_FUEL_KIND));
			CombustionEngineRule back = (CombustionEngineRule) reload(helper, engine, "fuel").rule();
			check(helper, back.fuel() == EngineFuel.BIOFUEL, "loaded " + back.fuel());
			int before = rule.fuelQty();
			Storage<FluidVariant> side = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ENGINE), Direction.NORTH);
			try (Transaction transaction = Transaction.openOuter()) {
				side.insert(FluidVariant.of(ForestryFluids.BIOFUEL), FluidConstants.BUCKET, transaction);
				transaction.commit();
			}
			check(helper, rule.fuelQty() == before + CombustionEngineRule.BUCKET, "the side left " + rule.fuelQty());
			helper.succeed();
		});
	}

	/** Two oil cans: both pour, one a tick, and the slot ends empty, with no empty can. */
	@GameTest
	public void oilCanFillsTheEngineAndIsUsedUp(GameTestHelper helper) {
		CombustionEngineRule rule = engineWithContainers(helper, ForestryContainers.CAN, BuildCraftFluids.OIL, 2);
		helper.runAfterDelay(5, () -> {
			check(helper, rule.fuel() == EngineFuel.OIL && rule.fuelQty() == 2 * CombustionEngineRule.BUCKET,
					"the tank holds " + rule.fuelQty() + " of " + rule.fuel());
			checkSlotEmpty(helper);
			helper.succeed();
		});
	}

	/** A wax capsule of water goes to the coolant tank and is used up. */
	@GameTest
	public void waterCapsuleCoolsTheEngine(GameTestHelper helper) {
		CombustionEngineRule rule = engineWithContainers(helper, ForestryContainers.WAX_CAPSULE, Fluids.WATER, 1);
		helper.runAfterDelay(5, () -> {
			check(helper, rule.coolantQty() == CombustionEngineRule.BUCKET && rule.fuelQty() == 0,
					"coolant " + rule.coolantQty() + ", fuel " + rule.fuelQty());
			checkSlotEmpty(helper);
			helper.succeed();
		});
	}

	/** A refractory capsule of lava goes to the fuel tank and is used up. */
	@GameTest
	public void lavaRefractoryCapsuleFillsTheEngine(GameTestHelper helper) {
		CombustionEngineRule rule = engineWithContainers(helper, ForestryContainers.REFRACTORY_CAPSULE, Fluids.LAVA, 1);
		helper.runAfterDelay(5, () -> {
			check(helper, rule.fuel() == EngineFuel.LAVA && rule.fuelQty() == CombustionEngineRule.BUCKET,
					"the tank holds " + rule.fuelQty() + " of " + rule.fuel());
			checkSlotEmpty(helper);
			helper.succeed();
		});
	}

	/** What stays in the slot untouched: a can of a liquid that is no fuel, a bottle of water, and a can the tank has no room for. */
	@GameTest
	public void combustionEngineLeavesOtherContainers(GameTestHelper helper) {
		CombustionEngineRule rule = engineWithContainers(helper, ForestryContainers.CAN, ForestryFluids.BIOMASS, 1);
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		ItemStack biomass = engine.getItem(EngineBlockEntity.SLOT).copy();
		ItemStack bottle = PotionContents.createItemStack(Items.POTION, Potions.WATER);
		ItemStack fuel = new ItemStack(ForestryContainers.filled(ForestryContainers.CAN, BuildCraftFluids.FUEL));
		helper.runAfterDelay(3, () -> {
			checkUntouched(helper, biomass);
			engine.setItem(EngineBlockEntity.SLOT, bottle.copy());
		});
		helper.runAfterDelay(6, () -> {
			checkUntouched(helper, bottle);
			check(helper, rule.fuelQty() == 0 && rule.coolantQty() == 0, "fuel " + rule.fuelQty() + ", coolant " + rule.coolantQty());
			rule.fillFuel(EngineFuel.FUEL, CombustionEngineRule.TANK - CombustionEngineRule.BUCKET + 1, true);
			engine.setItem(EngineBlockEntity.SLOT, fuel.copy());
		});
		helper.runAfterDelay(9, () -> {
			checkUntouched(helper, fuel);
			helper.succeed();
		});
	}

	/** An unpowered combustion engine at {@link #ENGINE} with {@code count} filled containers in its slot. */
	private static CombustionEngineRule engineWithContainers(GameTestHelper helper, Item empty, Fluid fluid, int count) {
		helper.setBlock(ENGINE, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		EngineBlockEntity engine = engineAt(helper, ENGINE);
		engine.setItem(EngineBlockEntity.SLOT, new ItemStack(ForestryContainers.filled(empty, fluid), count));
		return (CombustionEngineRule) engine.rule();
	}

	private static void checkSlotEmpty(GameTestHelper helper) {
		ItemStack slot = engineAt(helper, ENGINE).getItem(EngineBlockEntity.SLOT);
		check(helper, slot.isEmpty(), "the slot holds " + slot);
	}

	private static void checkUntouched(GameTestHelper helper, ItemStack expected) {
		ItemStack slot = engineAt(helper, ENGINE).getItem(EngineBlockEntity.SLOT);
		check(helper, ItemStack.matches(slot, expected), "the slot holds " + slot + ", not " + expected);
	}

	/**
	 * Each kind saved and loaded into a new block entity, before any tick: every saved key is in the
	 * tag under its contract name and comes back with its value (energy, progress, mj, the slot; the
	 * steam engine's burn times; the combustion engine's tanks, heat, penalty and burn time).
	 */
	@GameTest
	public void engineSavesAndLoadsEveryKey(GameTestHelper helper) {
		BlockPos redstonePos = new BlockPos(1, 2, 1);
		BlockPos steamPos = new BlockPos(3, 2, 3);
		BlockPos combustionPos = new BlockPos(5, 2, 5);
		helper.setBlock(redstonePos, BuildCraftEnergy.block(EngineKind.REDSTONE));
		helper.setBlock(steamPos, BuildCraftEnergy.block(EngineKind.STEAM));
		helper.setBlock(combustionPos, BuildCraftEnergy.block(EngineKind.COMBUSTION));

		EngineBlockEntity redstone = engineAt(helper, redstonePos);
		fillCommon(redstone, 123, new ItemStack(Items.STONE, 5));
		EngineBlockEntity redstoneLoaded = reload(helper, redstone, "energy", "progress", "mj", "Items");
		checkCommon(helper, redstoneLoaded, 123, Items.STONE, 5);

		EngineBlockEntity steam = engineAt(helper, steamPos);
		fillCommon(steam, 4567, new ItemStack(Items.COAL, 3));
		SteamEngineRule steamRule = (SteamEngineRule) steam.rule();
		steamRule.setBurnTime(50);
		steamRule.setTotalBurnTime(1600);
		EngineBlockEntity steamLoaded = reload(helper, steam, "energy", "progress", "mj", "Items", "burnTime", "totalBurnTime");
		checkCommon(helper, steamLoaded, 4567, Items.COAL, 3);
		SteamEngineRule steamBack = (SteamEngineRule) steamLoaded.rule();
		check(helper, steamBack.burnTime() == 50 && steamBack.totalBurnTime() == 1600,
				"steam burn times " + steamBack.burnTime() + " / " + steamBack.totalBurnTime());

		EngineBlockEntity combustion = engineAt(helper, combustionPos);
		fillCommon(combustion, 8910, new ItemStack(Items.IRON_INGOT, 2));
		CombustionEngineRule combustionRule = (CombustionEngineRule) combustion.rule();
		combustionRule.fillFuel(EngineFuel.OIL, 2500, true);
		combustionRule.fillCoolant(3000, true);
		combustionRule.setHeat(1234);
		combustionRule.setPenaltyCooling(77);
		combustionRule.setBurnTime(5);
		EngineBlockEntity combustionLoaded = reload(helper, combustion, "energy", "progress", "mj", "Items", "fuel", "fuelQty",
				"coolantQty", "heat", "penaltyCooling", "burnTime");
		checkCommon(helper, combustionLoaded, 8910, Items.IRON_INGOT, 2);
		CombustionEngineRule back = (CombustionEngineRule) combustionLoaded.rule();
		check(helper, back.fuel() == EngineFuel.OIL && back.fuelQty() == 2500 && back.coolantQty() == 3000,
				"tanks " + back.fuelQty() + " of " + back.fuel() + ", coolant " + back.coolantQty());
		check(helper, back.heat() == 1234 && back.penaltyCooling() == 77 && back.burnTime() == 5,
				"heat " + back.heat() + ", penalty " + back.penaltyCooling() + ", burn " + back.burnTime());
		helper.succeed();
	}

	private static void fillCommon(EngineBlockEntity engine, int energy, ItemStack slot) {
		engine.rule().setEnergy(energy);
		engine.rule().setProgress(0.25F);
		engine.rule().buffer().setStored(7.5F);
		engine.setItem(EngineBlockEntity.SLOT, slot);
	}

	private static void checkCommon(GameTestHelper helper, EngineBlockEntity engine, int energy, Item item, int count) {
		check(helper, engine.rule().energy() == energy, engine.kind() + " energy " + engine.rule().energy());
		check(helper, engine.rule().progress() == 0.25F, engine.kind() + " progress " + engine.rule().progress());
		check(helper, engine.rule().buffer().stored() == 7.5F, engine.kind() + " mj " + engine.rule().buffer().stored());
		ItemStack slot = engine.getItem(EngineBlockEntity.SLOT);
		check(helper, slot.is(item) && slot.getCount() == count, engine.kind() + " slot " + slot);
	}

	/** Saves {@code engine} (checking the keys are in the tag) and loads the tag into a new block entity. */
	private static EngineBlockEntity reload(GameTestHelper helper, EngineBlockEntity engine, String... keys) {
		CompoundTag tag = engine.saveWithFullMetadata(helper.getLevel().registryAccess());
		for (String key : keys) {
			check(helper, tag.contains(key), engine.kind() + " saved no " + key + ": " + tag);
		}
		BlockEntity loaded = BlockEntity.loadStatic(engine.getBlockPos(), engine.getBlockState(), tag, helper.getLevel().registryAccess());
		check(helper, loaded instanceof EngineBlockEntity, "loaded " + loaded);
		return (EngineBlockEntity) loaded;
	}

	private static EngineBlockEntity engineAt(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, EngineBlockEntity.class);
	}

	private static void checkFacing(GameTestHelper helper, BlockPos pos, Direction expected) {
		Direction facing = helper.getBlockState(pos).getValue(EngineBlock.FACING);
		check(helper, facing == expected, "the engine at " + pos + " faces " + facing + ", not " + expected);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
