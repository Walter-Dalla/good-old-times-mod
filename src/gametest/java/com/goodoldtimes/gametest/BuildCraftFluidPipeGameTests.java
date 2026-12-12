package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.util.HashMap;
import java.util.Map;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.EngineBlock;
import com.goodoldtimes.buildcraft.EngineBlockEntity;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.FluidPipeBlockEntity;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.PipeTransport;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;

/**
 * In-world checks of the BuildCraft pipes that carry liquids. The mod has no tank yet: a hay block
 * placed by these tests is a test-only tank, found by the fluid lookup on every face once the test
 * gave its position one ({@link #tank}).
 */
public class BuildCraftFluidPipeGameTests {
	private static final Map<BlockPos, TestTank> TANKS = new HashMap<>();
	private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);
	private static final FluidVariant LAVA = FluidVariant.of(Fluids.LAVA);
	private static final long UNIT = FluidPipeBlockEntity.DROPLETS_PER_UNIT;

	static {
		FluidStorage.SIDED.registerForBlocks((level, pos, state, entity, side) -> TANKS.get(pos), Blocks.HAY_BLOCK);
	}

	/** Every liquid pipe, placed, has a {@code fluid_pipe} block entity of its own kind. */
	@GameTest
	public void fluidPipesHaveTheirBlockEntity(GameTestHelper helper) {
		BuildCraftTransportGameTests.checkBlockEntities(helper, PipeTransport.FLUIDS, BuildCraftTransport.FLUID_PIPE);
		helper.succeed();
	}

	/**
	 * A test tank that refuses everything, four stone waterproof pipes, a combustion engine (facing
	 * up): one bucket of water inserted in the first pipe, through its face on the tank, ends in the
	 * engine's coolant tank; on every tick the pipes plus the engine hold the 1000 units inserted.
	 */
	@GameTest(maxTicks = 400)
	public void lineCarriesWaterToTheEngine(GameTestHelper helper) {
		BlockPos tankPos = new BlockPos(0, 2, 3);
		tank(helper, tankPos, 0);
		BlockPos[] pipes = new BlockPos[4];
		for (int i = 0; i < pipes.length; i++) {
			pipes[i] = tankPos.east(i + 1);
			helper.setBlock(pipes[i], BuildCraftTransport.block(PipeKind.STONE_WATERPROOF_PIPE));
		}
		BlockPos enginePos = tankPos.east(pipes.length + 1);
		helper.setBlock(enginePos, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		CombustionEngineRule engine = (CombustionEngineRule) helper.getBlockEntity(enginePos, EngineBlockEntity.class).rule();
		int[] inserted = {0};
		helper.onEachTick(() -> {
			if (inserted[0] < CombustionEngineRule.BUCKET) {
				Storage<FluidVariant> inlet = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pipes[0]), Direction.WEST);
				check(helper, inlet != null, "no fluid storage on the first pipe's face on the tank");
				try (Transaction transaction = Transaction.openOuter()) {
					long taken = inlet.insert(WATER, (CombustionEngineRule.BUCKET - inserted[0]) * UNIT, transaction);
					check(helper, taken % UNIT == 0, "took a part of a unit: " + taken);
					inserted[0] += (int) (taken / UNIT);
					transaction.commit();
				}
			}
			int held = engine.coolantQty();
			for (BlockPos pipe : pipes) {
				held += pipeAt(helper, pipe).contents().totalUnits();
			}
			check(helper, held == inserted[0], "pipes and engine hold " + held + ", inserted " + inserted[0]);
		});
		helper.succeedWhen(() -> check(helper, engine.coolantQty() == CombustionEngineRule.BUCKET,
				"the engine's coolant is " + engine.coolantQty()));
	}

	/**
	 * A pipe holding water on a face refuses lava there, simulated or not; an aborted insert of water
	 * on another face leaves that section empty and the face no input.
	 */
	@GameTest
	public void secondLiquidIsRefused(GameTestHelper helper) {
		BlockPos pipe = new BlockPos(3, 2, 3);
		tank(helper, pipe.west(), 0);
		tank(helper, pipe.east(), 0);
		helper.setBlock(pipe, BuildCraftTransport.block(PipeKind.STONE_WATERPROOF_PIPE));
		BlockPos absolute = helper.absolutePos(pipe);
		Storage<FluidVariant> west = FluidStorage.SIDED.find(helper.getLevel(), absolute, Direction.WEST);
		Storage<FluidVariant> east = FluidStorage.SIDED.find(helper.getLevel(), absolute, Direction.EAST);
		check(helper, west != null && east != null, "no fluid storage on the faces on the tanks");
		check(helper, FluidStorage.SIDED.find(helper.getLevel(), absolute, Direction.NORTH) == null, "a storage on a face with nothing");
		try (Transaction transaction = Transaction.openOuter()) {
			check(helper, west.insert(WATER, 100 * UNIT, transaction) == 100 * UNIT, "the water was not taken");
			transaction.commit();
		}
		try (Transaction transaction = Transaction.openOuter()) {
			check(helper, west.insert(LAVA, 100 * UNIT, transaction) == 0, "the lava was taken");
			transaction.commit();
		}
		try (Transaction transaction = Transaction.openOuter()) {
			check(helper, east.insert(WATER, 100 * UNIT, transaction) == 100 * UNIT, "the aborted water was not taken");
		}
		FluidPipeBlockEntity.Contents contents = pipeAt(helper, pipe).contents();
		check(helper, contents.units(Direction.WEST) == 100 && WATER.equals(contents.fluid(Direction.WEST)),
				"west holds " + contents.units(Direction.WEST) + " of " + contents.fluid(Direction.WEST));
		check(helper, contents.units(Direction.EAST) == 0, "the aborted insert left " + contents.units(Direction.EAST));
		check(helper, !contents.isInput(Direction.EAST), "the aborted insert made the face an input");
		check(helper, contents.isInput(Direction.WEST), "the committed insert did not make the face an input");
		helper.succeed();
	}

	/**
	 * Water put in a pipe, moved on for some ticks, saved and loaded into a new block entity: every
	 * section key is in the tag and each section comes back with its amount, liquid and input mark.
	 */
	@GameTest(maxTicks = 40)
	public void savedPipeKeepsItsLiquid(GameTestHelper helper) {
		BlockPos pipe = new BlockPos(3, 2, 3);
		tank(helper, pipe.west(), 0);
		helper.setBlock(pipe, BuildCraftTransport.block(PipeKind.STONE_WATERPROOF_PIPE));
		Storage<FluidVariant> west = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pipe), Direction.WEST);
		check(helper, west != null, "no fluid storage on the face on the tank");
		try (Transaction transaction = Transaction.openOuter()) {
			west.insert(WATER, FluidConstants.BUCKET, transaction);
			transaction.commit();
		}
		helper.runAfterDelay(15, () -> {
			FluidPipeBlockEntity original = pipeAt(helper, pipe);
			CompoundTag tag = original.saveWithFullMetadata(helper.getLevel().registryAccess());
			for (String key : new String[] {"down", "up", "north", "south", "west", "east", "centre"}) {
				check(helper, tag.contains(key), "saved no " + key + ": " + tag);
			}
			BlockEntity loaded = BlockEntity.loadStatic(original.getBlockPos(), original.getBlockState(), tag, helper.getLevel().registryAccess());
			check(helper, loaded instanceof FluidPipeBlockEntity, "loaded " + loaded);
			FluidPipeBlockEntity.Contents before = original.contents();
			FluidPipeBlockEntity.Contents after = ((FluidPipeBlockEntity) loaded).contents();
			check(helper, before.totalUnits() > 0, "nothing to save");
			check(helper, after.totalUnits() == before.totalUnits(), "loaded " + after.totalUnits() + " of " + before.totalUnits());
			check(helper, after.centreUnits() == before.centreUnits() && WATER.equals(after.centreFluid()),
					"centre " + after.centreUnits() + " of " + after.centreFluid());
			for (Direction face : Direction.values()) {
				check(helper, after.units(face) == before.units(face), face + " holds " + after.units(face) + ", not " + before.units(face));
				check(helper, after.isInput(face) == before.isInput(face), face + " input " + after.isInput(face));
			}
			helper.succeed();
		});
	}

	/**
	 * A test tank holding four buckets of water, a wooden waterproof pipe with a powered redstone engine
	 * on it, two stone waterproof pipes and a combustion engine: the wooden pipe points at the tank,
	 * the redstone engine faces the wooden pipe, the combustion engine's coolant rises, and tank, pipes
	 * and combustion engine hold together the four buckets on every tick.
	 */
	@GameTest(maxTicks = 400)
	public void enginePullsLiquidThroughTheWoodenPipe(GameTestHelper helper) {
		int start = 4 * CombustionEngineRule.BUCKET;
		BlockPos tankPos = new BlockPos(0, 2, 3);
		TestTank tank = tank(helper, tankPos, start);
		try (Transaction transaction = Transaction.openOuter()) {
			tank.insert(WATER, start * UNIT, transaction);
			transaction.commit();
		}
		BlockPos wood = tankPos.east();
		BlockPos[] pipes = {wood, wood.east(), wood.east(2)};
		helper.setBlock(wood, BuildCraftTransport.block(PipeKind.WOODEN_WATERPROOF_PIPE));
		helper.setBlock(pipes[1], BuildCraftTransport.block(PipeKind.STONE_WATERPROOF_PIPE));
		helper.setBlock(pipes[2], BuildCraftTransport.block(PipeKind.STONE_WATERPROOF_PIPE));
		BlockPos combustionPos = wood.east(3);
		helper.setBlock(combustionPos, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		BlockPos redstonePos = wood.north();
		helper.setBlock(redstonePos, BuildCraftEnergy.block(EngineKind.REDSTONE));
		helper.setBlock(redstonePos.north(), Blocks.REDSTONE_BLOCK);
		CombustionEngineRule combustion = (CombustionEngineRule) helper.getBlockEntity(combustionPos, EngineBlockEntity.class).rule();
		helper.onEachTick(() -> {
			int held = tank.units() + combustion.coolantQty();
			for (BlockPos pipe : pipes) {
				held += pipeAt(helper, pipe).contents().totalUnits();
			}
			check(helper, held == start, "tank, pipes and engine hold " + held + ", not " + start);
		});
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(wood).getValue(GenericPipeBlock.TARGET) == GenericPipeBlock.Target.WEST,
					"the wooden pipe points at " + helper.getBlockState(wood).getValue(GenericPipeBlock.TARGET));
			check(helper, helper.getBlockState(redstonePos).getValue(EngineBlock.FACING) == Direction.SOUTH,
					"the redstone engine faces " + helper.getBlockState(redstonePos).getValue(EngineBlock.FACING));
			check(helper, combustion.coolantQty() > 0, "the combustion engine got no water");
		});
	}

	/**
	 * An iron waterproof pipe fed through its west face (a tank that refuses), with a tank to the north
	 * and one to the east: just placed it points north, and only the north tank gets water. A redstone
	 * block put beside it turns it (to the west, the next face that takes liquid), and taking the
	 * block away turns it again (to the east).
	 */
	@GameTest(maxTicks = 120)
	public void ironWaterproofPipeFeedsOnlyItsExit(GameTestHelper helper) {
		BlockPos pipe = new BlockPos(3, 2, 3);
		tank(helper, pipe.west(), 0);
		TestTank north = tank(helper, pipe.north(), 1000);
		TestTank east = tank(helper, pipe.east(), 1000);
		helper.setBlock(pipe, BuildCraftTransport.block(PipeKind.IRON_WATERPROOF_PIPE));
		helper.runAfterDelay(1, () -> {
			Storage<FluidVariant> west = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pipe), Direction.WEST);
			check(helper, west != null, "no fluid storage on the face on the feeding tank");
			try (Transaction transaction = Transaction.openOuter()) {
				west.insert(WATER, 200 * UNIT, transaction);
				transaction.commit();
			}
		});
		helper.runAfterDelay(80, () -> {
			check(helper, target(helper, pipe) == GenericPipeBlock.Target.NORTH, "the iron pipe points at " + target(helper, pipe));
			check(helper, north.units() == 200, "the north tank holds " + north.units());
			check(helper, east.units() == 0, "the east tank holds " + east.units());
			helper.setBlock(pipe.below(), Blocks.REDSTONE_BLOCK);
		});
		helper.runAfterDelay(82, () -> {
			check(helper, target(helper, pipe) == GenericPipeBlock.Target.WEST, "powered, the iron pipe points at " + target(helper, pipe));
			helper.setBlock(pipe.below(), Blocks.AIR);
		});
		helper.runAfterDelay(84, () -> {
			check(helper, target(helper, pipe) == GenericPipeBlock.Target.EAST, "unpowered, the iron pipe points at " + target(helper, pipe));
			helper.succeed();
		});
	}

	private static GenericPipeBlock.Target target(GameTestHelper helper, BlockPos pipe) {
		return helper.getBlockState(pipe).getValue(GenericPipeBlock.TARGET);
	}

	/**
	 * Water put in a pipe moves on: within the sync period the pipe sends the clients a sync, and its
	 * update tag is no longer the one of the empty pipe.
	 */
	@GameTest(maxTicks = 40)
	public void movingLiquidIsSynced(GameTestHelper helper) {
		BlockPos pipe = new BlockPos(3, 2, 3);
		tank(helper, pipe.west(), 0);
		helper.setBlock(pipe, BuildCraftTransport.block(PipeKind.STONE_WATERPROOF_PIPE));
		FluidPipeBlockEntity entity = pipeAt(helper, pipe);
		CompoundTag empty = entity.getUpdateTag(helper.getLevel().registryAccess());
		long start = helper.getLevel().getGameTime();
		Storage<FluidVariant> west = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pipe), Direction.WEST);
		check(helper, west != null, "no fluid storage on the face on the tank");
		try (Transaction transaction = Transaction.openOuter()) {
			west.insert(WATER, 100 * UNIT, transaction);
			transaction.commit();
		}
		helper.runAfterDelay(25, () -> {
			check(helper, entity.lastSyncTime() >= start, "no sync since the water came in: last at " + entity.lastSyncTime());
			CompoundTag now = entity.getUpdateTag(helper.getLevel().registryAccess());
			check(helper, !now.equals(empty), "the update tag did not change: " + now);
			helper.succeed();
		});
	}

	/**
	 * A wooden waterproof pipe loaded from a tag with credit and MJ keeps both and saves them back; an
	 * iron waterproof pipe beside a redstone block, saved and loaded, does not turn on its first tick
	 * nor on a neighbour change that leaves its signal as it was.
	 */
	@GameTest(maxTicks = 20)
	public void savedWoodenAndIronPipesKeepTheirState(GameTestHelper helper) {
		BlockPos wood = new BlockPos(1, 2, 1);
		helper.setBlock(wood, BuildCraftTransport.block(PipeKind.WOODEN_WATERPROOF_PIPE));
		FluidPipeBlockEntity woodEntity = pipeAt(helper, wood);
		CompoundTag woodTag = woodEntity.saveWithFullMetadata(helper.getLevel().registryAccess());
		check(helper, woodTag.contains("credit") && woodTag.contains("mj"), "the wooden pipe saved no credit or mj: " + woodTag);
		woodTag.putInt("credit", 777);
		woodTag.putFloat("mj", 0.5F);
		BlockEntity woodLoaded = BlockEntity.loadStatic(woodEntity.getBlockPos(), woodEntity.getBlockState(), woodTag, helper.getLevel().registryAccess());
		check(helper, woodLoaded instanceof FluidPipeBlockEntity, "loaded " + woodLoaded);
		FluidPipeBlockEntity woodBack = (FluidPipeBlockEntity) woodLoaded;
		check(helper, woodBack.contents().credit() == 777, "credit " + woodBack.contents().credit());
		check(helper, woodBack.mjReceiver() instanceof MjBuffer store && store.stored() == 0.5F, "mj " + woodBack.mjReceiver());
		CompoundTag again = woodBack.saveWithFullMetadata(helper.getLevel().registryAccess());
		check(helper, again.getIntOr("credit", 0) == 777 && again.getFloatOr("mj", 0.0F) == 0.5F, "saved back " + again);

		BlockPos iron = new BlockPos(4, 2, 4);
		tank(helper, iron.north(), 1000);
		tank(helper, iron.east(), 1000);
		helper.setBlock(iron, BuildCraftTransport.block(PipeKind.IRON_WATERPROOF_PIPE));
		helper.runAfterDelay(2, () -> helper.setBlock(iron.below(), Blocks.REDSTONE_BLOCK));
		helper.runAfterDelay(4, () -> {
			GenericPipeBlock.Target turned = target(helper, iron);
			FluidPipeBlockEntity ironEntity = pipeAt(helper, iron);
			CompoundTag ironTag = ironEntity.saveWithFullMetadata(helper.getLevel().registryAccess());
			BlockEntity ironLoaded = BlockEntity.loadStatic(ironEntity.getBlockPos(), ironEntity.getBlockState(), ironTag,
					helper.getLevel().registryAccess());
			check(helper, ironLoaded instanceof FluidPipeBlockEntity, "loaded " + ironLoaded);
			FluidPipeBlockEntity ironBack = (FluidPipeBlockEntity) ironLoaded;
			ironBack.setLevel(helper.getLevel());
			// The loaded pipe's first tick, then a neighbour change that keeps the signal on.
			ironBack.serverTick();
			helper.setBlock(iron.west(), Blocks.STONE);
			ironBack.neighbourChanged();
			check(helper, target(helper, iron) == turned, "loading turned the iron pipe from " + turned + " to " + target(helper, iron));
			helper.succeed();
		});
	}

	/** The test tank at {@code pos}: a hay block whose fluid lookup gives a tank of {@code capacity} units. */
	static TestTank tank(GameTestHelper helper, BlockPos pos, int capacity) {
		TestTank tank = new TestTank(capacity * UNIT);
		TANKS.put(helper.absolutePos(pos), tank);
		helper.setBlock(pos, Blocks.HAY_BLOCK);
		return tank;
	}

	static FluidPipeBlockEntity pipeAt(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, FluidPipeBlockEntity.class);
	}

	/** A plain tank of one liquid, open to insert and extract on every face. */
	static final class TestTank extends SingleVariantStorage<FluidVariant> {
		private final long capacity;

		TestTank(long capacity) {
			this.capacity = capacity;
		}

		@Override
		protected FluidVariant getBlankVariant() {
			return FluidVariant.blank();
		}

		@Override
		protected long getCapacity(FluidVariant variant) {
			return capacity;
		}

		/** Units held. */
		int units() {
			return (int) (amount / UNIT);
		}
	}
}
