package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.buildcraft.BuildCraftFactory;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.FactoryMachine;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.MiningWellBlockEntity;
import com.goodoldtimes.buildcraft.QuarryBlock;
import com.goodoldtimes.buildcraft.QuarryBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjBuffer;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.factory.DigKind;
import com.goodoldtimes.buildcraft.factory.MiningWellRule;
import com.goodoldtimes.buildcraft.factory.QuarryArea;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import com.goodoldtimes.buildcraft.factory.QuarryArm;
import com.goodoldtimes.buildcraft.factory.QuarryScan;
import com.goodoldtimes.buildcraft.transport.PipeKind;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.TicketStorage;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of the mining well, the mining pipe, the frame and the quarry of BuildCraft Factory. */
public class BuildCraftFactoryGameTests {
	/** The well's spot; the cells below it, down to the structure's floor, are set by each test. */
	private static final BlockPos WELL = new BlockPos(3, 5, 3);
	/** MJ given to the well on each tick it is fed: one dig's worth. */
	private static final float FEED = MiningWellRule.WORK_COST;
	/** Ticks a fed well is left to run into what stops it. */
	private static final int RUN_TICKS = 20;
	/**
	 * Two digs' worth plus the 1 MJ the store may lose at a loss mark in between: enough for two
	 * digs, never for a third.
	 */
	private static final float TWO_DIGS = 2 * MiningWellRule.WORK_COST + 1;
	/** An air structure the quarry's default box fits in, behind a quarry at {@link #QUARRY}. */
	private static final String QUARRY_AREA = "good-old-times-gametest:quarry_area";
	/**
	 * The quarry's spot, facing west: its box lies east of it, x 2 to 12, y 1 to 5, z 1 to 11; the
	 * dug columns are x 3 to 11, z 2 to 10.
	 */
	private static final BlockPos QUARRY = new BlockPos(1, 1, 6);
	/** First and last dug column on x and z, in test coordinates. */
	private static final int DIG_X_MIN = 3;
	private static final int DIG_X_MAX = 11;
	private static final int DIG_Z_MIN = 2;
	private static final int DIG_Z_MAX = 10;
	/** MJ given to the quarry on each tick: more than either phase takes, so the store fills. */
	private static final float QUARRY_FEED = 100;
	/** Long enough for the frame (about 350 ticks) and the first digs. */
	private static final int QUARRY_TICKS = 1500;
	/** The idle ticks after which a quarry of these tests lets its chunks go; more than a queued frame action waits. */
	private static final int IDLE_WINDOW = 40;
	/** Long enough for a mend of one piece (about 25 ticks) and for a wrong dig after it to reach its block. */
	private static final int FINISHED_MEND_TICKS = 300;
	/** The ticket level of a quarry's chunks. */
	private static final int TICKET_LEVEL = 31;

	/**
	 * A well over three stone blocks over bedrock, a chest east of it, 25 MJ a tick: the three cells
	 * become mining pipe, the chest holds the three cobblestone, and once on the bedrock the well
	 * asks power pipes for nothing.
	 */
	@GameTest(maxTicks = 100)
	public void miningWellDigsAColumnIntoAChest(GameTestHelper helper) {
		for (int i = 1; i <= 3; i++) {
			helper.setBlock(WELL.below(i), Blocks.STONE);
		}
		helper.setBlock(WELL.below(4), Blocks.BEDROCK);
		helper.setBlock(WELL.east(), Blocks.CHEST);
		MiningWellBlockEntity well = well(helper);
		feed(helper, well);
		helper.succeedWhen(() -> {
			for (int i = 1; i <= 3; i++) {
				check(helper, helper.getBlockState(WELL.below(i)).is(BuildCraftFactory.MINING_PIPE), "no pipe " + i + " below the well");
			}
			int held = BuildCraftItemPipeGameTests.chest(helper, WELL.east()).countItem(Items.COBBLESTONE);
			check(helper, held == 3, "the chest holds " + held + " cobblestone");
			check(helper, helper.getBlockState(WELL.below(4)).is(Blocks.BEDROCK), "the bedrock is gone");
			check(helper, well.mjReceiver().powerRequest() == 0, "the well still asks " + well.mjReceiver().powerRequest());
		});
	}

	/**
	 * Lava (a source held in by stone) right under a well fed 25 MJ a tick: it stays, and the well
	 * asks power pipes for nothing. The well keeps spending what it is given, so its store is not checked.
	 */
	@GameTest(maxTicks = RUN_TICKS + 20)
	public void miningWellStopsOnLava(GameTestHelper helper) {
		BlockPos lava = WELL.below();
		walledIn(helper, lava);
		helper.setBlock(lava, Blocks.LAVA);
		MiningWellBlockEntity well = well(helper);
		feed(helper, well);
		helper.runAfterDelay(RUN_TICKS, () -> {
			check(helper, helper.getBlockState(lava).is(Blocks.LAVA), "the lava is now " + helper.getBlockState(lava));
			check(helper, well.mjReceiver().powerRequest() == 0, "the well still asks " + well.mjReceiver().powerRequest());
			helper.succeed();
		});
	}

	/**
	 * Under the well: air, then water (a source held in by stone), then stone. With two digs' worth
	 * of MJ, the air and the water become mining pipe and the stone stays: each costs 25 MJ, the
	 * same as a solid block.
	 */
	@GameTest(maxTicks = RUN_TICKS + 20)
	public void miningWellDigsThroughWaterAndAir(GameTestHelper helper) {
		BlockPos air = WELL.below();
		BlockPos water = WELL.below(2);
		BlockPos stone = WELL.below(3);
		helper.setBlock(air, Blocks.AIR);
		walledIn(helper, water);
		helper.setBlock(water, Blocks.WATER);
		MiningWellBlockEntity well = well(helper);
		well.mjReceiver().receive(TWO_DIGS, MjSide.WEST);
		helper.runAfterDelay(RUN_TICKS, () -> {
			check(helper, helper.getBlockState(air).is(BuildCraftFactory.MINING_PIPE), "the air is now " + helper.getBlockState(air));
			check(helper, helper.getBlockState(water).is(BuildCraftFactory.MINING_PIPE), "the water is now " + helper.getBlockState(water));
			check(helper, helper.getBlockState(stone).is(Blocks.STONE), "the stone is now " + helper.getBlockState(stone));
			check(helper, well.buffer().stored() < MiningWellRule.WORK_COST, "the well still holds " + well.buffer().stored() + " MJ");
			helper.succeed();
		});
	}

	/**
	 * A well over one stone block over bedrock, with a cobblestone transport pipe east of it leading
	 * to a chest and no inventory beside the well: the cobblestone goes into the pipe and reaches the
	 * chest, none on the ground.
	 */
	@GameTest(maxTicks = 400)
	public void miningWellFeedsAPipe(GameTestHelper helper) {
		helper.setBlock(WELL.below(), Blocks.STONE);
		helper.setBlock(WELL.below(2), Blocks.BEDROCK);
		BlockPos pipe = WELL.east();
		helper.setBlock(pipe, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pipe.east(), Blocks.CHEST);
		MiningWellBlockEntity well = well(helper);
		feed(helper, well);
		helper.succeedWhen(() -> {
			int held = BuildCraftItemPipeGameTests.chest(helper, pipe.east()).countItem(Items.COBBLESTONE);
			check(helper, held == 1, "the chest after the pipe holds " + held + " cobblestone");
			check(helper, helper.getBlockEntity(pipe, ItemPipeBlockEntity.class).items().isEmpty(), "the pipe still holds items");
			check(helper, BuildCraftItemPipeGameTests.groundCount(helper, Items.COBBLESTONE) == 0, "cobblestone on the ground");
		});
	}

	/** A barrier under a well fed 25 MJ a tick stays, and the well asks power pipes for nothing. */
	@GameTest(maxTicks = RUN_TICKS + 20)
	public void miningWellLeavesIndestructibleBlocks(GameTestHelper helper) {
		helper.setBlock(WELL.below(), Blocks.BARRIER);
		MiningWellBlockEntity well = well(helper);
		feed(helper, well);
		helper.runAfterDelay(RUN_TICKS, () -> {
			check(helper, helper.getBlockState(WELL.below()).is(Blocks.BARRIER), "the barrier is now " + helper.getBlockState(WELL.below()));
			check(helper, well.mjReceiver().powerRequest() == 0, "the well still asks " + well.mjReceiver().powerRequest());
			helper.succeed();
		});
	}

	/**
	 * How a digging machine sorts the cases the well tests do not reach: flowing lava blocks, the
	 * snow layer is soft, a waterlogged slab is solid, and a position that is not loaded blocks.
	 */
	@GameTest
	public void digKindSortsTheEdgeCases(GameTestHelper helper) {
		BlockPos flowingLava = new BlockPos(1, 2, 1);
		BlockPos snow = new BlockPos(3, 2, 1);
		BlockPos slab = new BlockPos(5, 2, 1);
		helper.setBlock(flowingLava, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 2));
		helper.setBlock(snow, Blocks.SNOW);
		helper.setBlock(slab, Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
		checkKind(helper, flowingLava, DigKind.BLOCKING);
		checkKind(helper, snow, DigKind.SOFT);
		checkKind(helper, slab, DigKind.SOLID);
		BlockPos unloaded = helper.absolutePos(BlockPos.ZERO).offset(1_000_000, 0, 1_000_000);
		check(helper, !helper.getLevel().isLoaded(unloaded), "the far position is loaded");
		DigKind far = FactoryMachine.digKind(helper.getLevel(), unloaded);
		check(helper, far == DigKind.BLOCKING, "an unloaded position is " + far);
		helper.succeed();
	}

	/**
	 * A fed quarry in an empty area stands exactly 92 frame blocks, all on the frame cells of its
	 * box, and its store then takes the digging values.
	 */
	@GameTest(structure = QUARRY_AREA, maxTicks = QUARRY_TICKS)
	public void quarryBuildsItsFrame(GameTestHelper helper) {
		QuarryBlockEntity quarry = quarry(helper);
		helper.succeedWhen(() -> {
			QuarryArea box = quarry.box();
			check(helper, box != null && quarry.phase() == QuarryBlockEntity.Phase.DIG, "the quarry is still in " + quarry.phase());
			ServerLevel level = helper.getLevel();
			int frames = 0;
			for (int x = box.xMin(); x <= box.xMax(); x++) {
				for (int y = box.yMin(); y <= box.yMax(); y++) {
					for (int z = box.zMin(); z <= box.zMax(); z++) {
						if (level.getBlockState(new BlockPos(x, y, z)).is(BuildCraftFactory.FRAME)) {
							frames++;
						}
					}
				}
			}
			int onCells = 0;
			for (Cell cell : box.frameCells()) {
				if (level.getBlockState(new BlockPos(cell.x(), cell.y(), cell.z())).is(BuildCraftFactory.FRAME)) {
					onCells++;
				}
			}
			check(helper, frames == 92 && onCells == 92, frames + " frame blocks in the box, " + onCells + " on frame cells");
			MjBuffer buffer = quarry.buffer();
			check(helper, buffer.minReceived() == QuarryArm.DIG_MIN_RECEIVED && buffer.maxReceived() == QuarryArm.DIG_MAX_RECEIVED
					&& buffer.minActivation() == QuarryArm.DIG_ACTIVATION,
					"the store takes " + buffer.minReceived() + " to " + buffer.maxReceived() + " from " + buffer.minActivation());
			helper.setBlock(QUARRY, Blocks.AIR);
		});
	}

	/**
	 * A fed quarry in the frame phase, with two or more actions queued: a block entity that loads the
	 * update tag, as the client does, reads the queue's size (the save holds four values an action),
	 * and the save does not carry it. Once the quarry digs, the tag has no size and 0 is read.
	 */
	@GameTest(structure = QUARRY_AREA, maxTicks = QUARRY_TICKS)
	public void quarrySendsItsQueueSize(GameTestHelper helper) {
		QuarryBlockEntity quarry = quarry(helper);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, savedQueueSize(helper, quarry) >= 2, "fewer than two actions queued"))
				.thenExecute(() -> {
					int size = savedQueueSize(helper, quarry);
					CompoundTag update = quarry.getUpdateTag(helper.getLevel().registryAccess());
					check(helper, quarry.phase() == QuarryBlockEntity.Phase.FRAME, "the quarry is in " + quarry.phase());
					check(helper, update.getIntOr("queue_size", -1) == size, "sent " + update + " with " + size + " queued");
					int read = readFromUpdate(helper, quarry, update).queuedCount();
					check(helper, read == size, "the client reads " + read + ", queued " + size);
					check(helper, !quarry.saveWithoutMetadata(helper.getLevel().registryAccess()).contains("queue_size"), "the queue size is saved");
				})
				.thenWaitUntil(() -> check(helper, quarry.phase() == QuarryBlockEntity.Phase.DIG, "the quarry is still in " + quarry.phase()))
				.thenExecute(() -> {
					CompoundTag update = quarry.getUpdateTag(helper.getLevel().registryAccess());
					check(helper, !update.contains("queue_size"), "a digging quarry sent " + update);
					int read = readFromUpdate(helper, quarry, update).queuedCount();
					check(helper, read == 0 && quarry.queuedCount() == 0, "digging, the client reads " + read + ", the server " + quarry.queuedCount());
					helper.setBlock(QUARRY, Blocks.AIR);
				})
				.thenSucceed();
	}

	/** How many actions a save of the quarry holds in its frame queue. */
	private static int savedQueueSize(GameTestHelper helper, QuarryBlockEntity quarry) {
		return quarry.saveWithoutMetadata(helper.getLevel().registryAccess()).getIntArray("frameQueue").map(values -> values.length / 4).orElse(0);
	}

	/** A second block entity, in no level, that loaded {@code update} as the client does. */
	private static QuarryBlockEntity readFromUpdate(GameTestHelper helper, QuarryBlockEntity quarry, CompoundTag update) {
		QuarryBlockEntity client = new QuarryBlockEntity(quarry.getBlockPos(), quarry.getBlockState());
		client.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), update));
		return client;
	}

	/** A stone block inside the box is cleared by the frame phase, and nothing drops. */
	@GameTest(structure = QUARRY_AREA, maxTicks = QUARRY_TICKS)
	public void quarryClearsTheBoxWithoutDrops(GameTestHelper helper) {
		BlockPos stone = new BlockPos(6, 3, 6);
		helper.setBlock(stone, Blocks.STONE);
		quarry(helper);
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(stone).isAir(), "the stone is now " + helper.getBlockState(stone));
			int items = helper.getEntities(EntityTypes.ITEM).size();
			check(helper, items == 0, items + " item entities in the area");
			helper.setBlock(QUARRY, Blocks.AIR);
		});
	}

	/**
	 * A stone floor under the dug columns, a chest north of the quarry: the first three cells dug are
	 * the first three the scan finds, and the chest gets their cobblestone.
	 */
	@GameTest(structure = QUARRY_AREA, maxTicks = QUARRY_TICKS)
	public void quarryDigsAndOutputsToAChest(GameTestHelper helper) {
		List<BlockPos> floor = stoneFloor(helper);
		BlockPos chest = QUARRY.north();
		helper.setBlock(chest, Blocks.CHEST);
		QuarryBlockEntity quarry = quarry(helper);
		List<Cell> dug = new ArrayList<>();
		helper.onEachTick(() -> {
			for (BlockPos pos : floor) {
				BlockPos at = helper.absolutePos(pos);
				Cell cell = new Cell(at.getX(), at.getY(), at.getZ());
				if (!dug.contains(cell) && helper.getBlockState(pos).isAir()) {
					dug.add(cell);
				}
			}
		});
		helper.succeedWhen(() -> {
			check(helper, dug.size() >= 3, dug.size() + " cells dug");
			int floorY = helper.absolutePos(floor.getFirst()).getY();
			QuarryScan scan = new QuarryScan(quarry.box(), helper.absolutePos(QUARRY).getY(), floorY);
			List<Cell> expected = new ArrayList<>();
			for (int i = 0; i < 3; i++) {
				expected.add(scan.next((x, y, z) -> y == floorY ? DigKind.SOLID : DigKind.SOFT));
			}
			check(helper, dug.subList(0, 3).equals(expected), "dug " + dug.subList(0, 3) + ", the scan's order is " + expected);
			int held = BuildCraftItemPipeGameTests.chest(helper, chest).countItem(Items.COBBLESTONE);
			check(helper, held >= 3, "the chest holds " + held + " cobblestone");
			helper.setBlock(QUARRY, Blocks.AIR);
		});
	}

	/**
	 * A digging quarry loses a frame block and gets a stone inside its box, then is saved and loaded:
	 * it goes back to the frame phase, the piece is put back and the stone cleared while the head
	 * stays where it was saved, and then the arm goes on to the target it had. A second save and load
	 * in the middle of the mend changes nothing of that.
	 */
	@GameTest(structure = QUARRY_AREA, maxTicks = QUARRY_TICKS)
	public void reloadedQuarryMendsABrokenFrame(GameTestHelper helper) {
		BlockPos broken = new BlockPos(2, 5, 6);
		BlockPos stone = new BlockPos(6, 3, 6);
		List<BlockPos> floor = stoneFloor(helper);
		QuarryBlockEntity[] quarry = {quarry(helper)};
		double[][] head = new double[1][];
		Cell[] target = new Cell[1];
		int[] dug = new int[1];
		helper.onEachTick(() -> feedReloaded(quarry[0], head[0] != null));
		helper.startSequence().thenWaitUntil(() -> check(helper, dug(helper, floor) > 0 && quarry[0].target() != null, "nothing dug yet"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(broken).is(BuildCraftFactory.FRAME), "no frame at " + broken);
					helper.setBlock(broken, Blocks.AIR);
					helper.setBlock(stone, Blocks.STONE);
					quarry[0] = reload(helper);
					head[0] = head(quarry[0]);
					target[0] = quarry[0].target();
					dug[0] = dug(helper, floor);
				}).thenExecuteAfter(3, () -> {
					check(helper, quarry[0].phase() == QuarryBlockEntity.Phase.FRAME, "the reloaded quarry is in " + quarry[0].phase());
					quarry[0] = reload(helper);
				}).thenWaitUntil(() -> {
					boolean mending = quarry[0].phase() == QuarryBlockEntity.Phase.FRAME;
					if (mending && (!Arrays.equals(head(quarry[0]), head[0]) || !target[0].equals(quarry[0].target()) || dug(helper, floor) != dug[0])) {
						throw new IllegalStateException("the arm moved on during the mend: head " + Arrays.toString(head(quarry[0])) + " from "
								+ Arrays.toString(head[0]) + ", target " + quarry[0].target() + " from " + target[0]);
					}
					check(helper, !mending, "still mending");
				}).thenExecute(() -> {
					check(helper, helper.getBlockState(broken).is(BuildCraftFactory.FRAME), "the frame is still broken");
					check(helper, helper.getBlockState(stone).isAir(), "the stone is now " + helper.getBlockState(stone));
					check(helper, target[0].equals(quarry[0].target()), "the target was " + target[0] + ", now " + quarry[0].target());
					check(helper, quarry[0].buffer().maxReceived() == QuarryArm.DIG_MAX_RECEIVED, "the store takes " + quarry[0].buffer().maxReceived());
				}).thenWaitUntil(() -> check(helper, helper.getLevel().getBlockState(at(target[0])).isAir(), "the target is not dug"))
				.thenExecute(() -> helper.setBlock(QUARRY, Blocks.AIR)).thenSucceed();
	}

	/** A digging quarry saved and loaded with every frame block in place never leaves the dig phase, and digs its target. */
	@GameTest(structure = QUARRY_AREA, maxTicks = QUARRY_TICKS)
	public void reloadedQuarryWithAWholeFrameGoesOnDigging(GameTestHelper helper) {
		List<BlockPos> floor = stoneFloor(helper);
		QuarryBlockEntity[] quarry = {quarry(helper)};
		Cell[] target = new Cell[1];
		boolean[] left = new boolean[1];
		helper.onEachTick(() -> {
			feedReloaded(quarry[0], target[0] != null);
			left[0] |= target[0] != null && quarry[0].phase() != QuarryBlockEntity.Phase.DIG;
		});
		helper.startSequence().thenWaitUntil(() -> check(helper, dug(helper, floor) > 0 && quarry[0].target() != null, "nothing dug yet"))
				.thenExecute(() -> {
					quarry[0] = reload(helper);
					target[0] = quarry[0].target();
				}).thenWaitUntil(() -> check(helper, helper.getLevel().getBlockState(at(target[0])).isAir(), "the target is not dug"))
				.thenExecute(() -> {
					check(helper, !left[0], "the reloaded quarry left the dig phase");
					helper.setBlock(QUARRY, Blocks.AIR);
				}).thenSucceed();
	}

	/**
	 * A quarry that finished (barriers under every dug column) is saved and loaded with a frame block
	 * broken and a stone where a barrier was: it puts the piece back and is done again, with nothing
	 * asked of the power pipes, no chunk held and the stone left alone.
	 */
	@GameTest(structure = QUARRY_AREA, maxTicks = QUARRY_TICKS)
	public void reloadedFinishedQuarryMendsItsFrameAndStaysDone(GameTestHelper helper) {
		List<BlockPos> floor = stoneFloor(helper);
		floor.forEach(pos -> helper.setBlock(pos, Blocks.BARRIER));
		BlockPos broken = new BlockPos(2, 5, 6);
		BlockPos stone = floor.getFirst();
		QuarryBlockEntity[] quarry = {quarry(helper)};
		boolean[] reloaded = new boolean[1];
		helper.onEachTick(() -> feedReloaded(quarry[0], reloaded[0]));
		helper.startSequence().thenWaitUntil(() -> check(helper, !quarry[0].holdsChunks(), "the quarry still works"))
				.thenExecute(() -> {
					helper.setBlock(broken, Blocks.AIR);
					helper.setBlock(stone, Blocks.STONE);
					quarry[0] = reload(helper);
					reloaded[0] = true;
				}).thenIdle(FINISHED_MEND_TICKS)
				.thenExecute(() -> {
					check(helper, helper.getBlockState(broken).is(BuildCraftFactory.FRAME), "the frame is still broken");
					check(helper, quarry[0].phase() == QuarryBlockEntity.Phase.DIG, "the quarry is in " + quarry[0].phase());
					check(helper, !quarry[0].working() && quarry[0].target() == null, "the arm digs, target " + quarry[0].target());
					check(helper, !quarry[0].holdsChunks() && !quarry[0].ticketsHeld(), "the quarry holds its chunks");
					check(helper, quarry[0].mjReceiver().powerRequest() == 0, "the quarry asks " + quarry[0].mjReceiver().powerRequest() + " MJ");
					check(helper, helper.getBlockState(stone).is(Blocks.STONE), "the stone is now " + helper.getBlockState(stone));
					helper.setBlock(QUARRY, Blocks.AIR);
				}).thenSucceed();
	}

	/**
	 * Under the box, two cells walled in by barriers, each over a stone block; around them the layer
	 * below is empty. Lava goes on the one the scan reaches first in the layer below, water on the
	 * other: the stone under the water is dug, the water stays, the stone under the lava does not.
	 */
	@GameTest(structure = QUARRY_AREA, maxTicks = QUARRY_TICKS)
	public void quarrySkipsWaterAndStopsOnLava(GameTestHelper helper) {
		BlockPos first = new BlockPos(5, 0, 6);
		BlockPos second = new BlockPos(9, 0, 6);
		for (int x = DIG_X_MIN; x <= DIG_X_MAX; x++) {
			for (int z = DIG_Z_MIN; z <= DIG_Z_MAX; z++) {
				helper.setBlock(new BlockPos(x, -1, z), Blocks.AIR);
			}
		}
		for (BlockPos cell : List.of(first, second)) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				helper.setBlock(cell.relative(side), Blocks.BARRIER);
			}
			helper.setBlock(cell.below(), Blocks.STONE);
		}
		QuarryBlockEntity quarry = quarry(helper);
		BlockPos[] lavaAndWater = new BlockPos[2];
		helper.startSequence().thenWaitUntil(() -> check(helper, quarry.box() != null, "no box yet")).thenExecute(() -> {
			int below = helper.absolutePos(first.below()).getY();
			BlockPos firstAt = helper.absolutePos(first.below());
			BlockPos secondAt = helper.absolutePos(second.below());
			QuarryScan scan = new QuarryScan(quarry.box(), helper.absolutePos(QUARRY).getY(), below);
			Cell reached = scan.next((x, y, z) -> y == below && (x == firstAt.getX() && z == firstAt.getZ()
					|| x == secondAt.getX() && z == secondAt.getZ()) ? DigKind.SOLID : DigKind.SOFT);
			boolean firstFirst = reached.x() == firstAt.getX() && reached.z() == firstAt.getZ();
			lavaAndWater[0] = firstFirst ? first : second;
			lavaAndWater[1] = firstFirst ? second : first;
			helper.setBlock(lavaAndWater[0], Blocks.LAVA);
			helper.setBlock(lavaAndWater[1], Blocks.WATER);
		}).thenWaitUntil(() -> {
			BlockPos lava = lavaAndWater[0];
			BlockPos water = lavaAndWater[1];
			check(helper, helper.getBlockState(lava.below()).is(Blocks.STONE), "the stone under the lava is now " + helper.getBlockState(lava.below()));
			check(helper, !helper.getBlockState(water.below()).is(Blocks.STONE), "the stone under the water is still there");
			check(helper, helper.getBlockState(water).is(Blocks.WATER), "the water cell is now " + helper.getBlockState(water));
			check(helper, helper.getBlockState(lava).is(Blocks.LAVA), "the lava cell is now " + helper.getBlockState(lava));
		}).thenExecute(() -> helper.setBlock(QUARRY, Blocks.AIR)).thenSucceed();
	}

	/**
	 * A working quarry holds a quarry ticket at level 31 on every chunk of its box and its own. With
	 * barriers under every dug column it finds nothing, sends the head home and lets them go. A new
	 * quarry put in its place holds them again, and once the block is removed none is left. In the
	 * Nether, so no other quarry test shares a chunk.
	 */
	@GameTest(structure = QUARRY_AREA, dimension = "minecraft:the_nether", maxTicks = QUARRY_TICKS)
	public void quarryHoldsAndReleasesItsChunks(GameTestHelper helper) {
		for (int x = DIG_X_MIN; x <= DIG_X_MAX; x++) {
			for (int z = DIG_Z_MIN; z <= DIG_Z_MAX; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.BARRIER);
			}
		}
		QuarryBlockEntity first = quarry(helper);
		BlockPos at = helper.absolutePos(QUARRY);
		List<QuarryArea.Chunk> chunks = new ArrayList<>();
		QuarryBlockEntity[] second = new QuarryBlockEntity[1];
		helper.startSequence().thenExecuteAfter(1, () -> {
			chunks.addAll(first.box().chunks(at.getX(), at.getZ()));
			checkTickets(helper, chunks, 1, "while building");
		}).thenWaitUntil(() -> check(helper, !first.holdsChunks(), "the quarry still works")).thenExecute(() -> {
			checkTickets(helper, chunks, 0, "once finished");
			helper.setBlock(QUARRY, Blocks.AIR);
			second[0] = quarry(helper);
		}).thenExecuteAfter(1, () -> {
			check(helper, second[0].holdsChunks(), "the new quarry does not work");
			checkTickets(helper, chunks, 1, "for the new quarry");
			helper.setBlock(QUARRY, Blocks.AIR);
		}).thenExecute(() -> checkTickets(helper, chunks, 0, "once removed")).thenSucceed();
	}

	/**
	 * A quarry whose box lies in chunks that are not loaded (far from the test, ticked by hand)
	 * waits: no frame work is done, no MJ spent, and it asks for its tickets on every such tick.
	 * Its tickets are dropped again through the removal hook.
	 */
	@GameTest
	public void quarryWaitsForItsChunks(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = helper.absolutePos(BlockPos.ZERO).offset(2_000_000, 0, 2_000_000);
		check(helper, !level.hasChunkAt(far), "the far position is loaded");
		BlockState state = BuildCraftFactory.QUARRY.defaultBlockState().setValue(QuarryBlock.FACING, Direction.WEST);
		QuarryBlockEntity quarry = new QuarryBlockEntity(far, state);
		quarry.setLevel(level);
		quarry.mjReceiver().receive(QUARRY_FEED, MjSide.WEST);
		for (int i = 0; i < 3; i++) {
			QuarryBlockEntity.serverTick(level, far, state, quarry);
		}
		List<QuarryArea.Chunk> chunks = quarry.box().chunks(far.getX(), far.getZ());
		checkTickets(helper, chunks, 1, "while waiting");
		quarry.preRemoveSideEffects(far, state);
		checkTickets(helper, chunks, 0, "after removal");
		float stored = quarry.buffer().stored();
		check(helper, quarry.phase() == QuarryBlockEntity.Phase.FRAME && quarry.queuedCell() == null, "the quarry worked: " + quarry.phase()
				+ ", queued " + quarry.queuedCell());
		check(helper, stored > QUARRY_FEED - QuarryArm.BUILD_ACTIVATION, "the quarry spent MJ: " + stored + " left of " + QUARRY_FEED);
		helper.succeed();
	}

	/**
	 * A quarry given 200 MJ once, with a wait of 40 ticks: it holds its tickets while it spends them
	 * and carries out what it queued (longer than the wait) and for the wait after that, then lets
	 * them go with its phase and its store as they were; one tick after MJ comes again it holds them.
	 */
	@GameTest(structure = QUARRY_AREA, maxTicks = QUARRY_TICKS)
	public void idleQuarryReleasesItsTicketsAndTakesThemBack(GameTestHelper helper) {
		helper.setBlock(QUARRY, BuildCraftFactory.QUARRY.defaultBlockState().setValue(QuarryBlock.FACING, Direction.WEST));
		QuarryBlockEntity quarry = helper.getBlockEntity(QUARRY, QuarryBlockEntity.class);
		quarry.setIdleReleaseTicks(IDLE_WINDOW);
		quarry.mjReceiver().receive(200, MjSide.WEST);
		helper.startSequence().thenWaitUntil(() -> {
			if (quarry.box() != null && !quarry.ticketsHeld()) {
				throw new IllegalStateException("the tickets went while the quarry worked");
			}
			check(helper, quarry.box() != null && quarry.buffer().stored() < QuarryArm.BUILD_ACTIVATION && quarry.queuedCell() == null, "still working");
		}).thenExecuteAfter(IDLE_WINDOW / 2, () -> check(helper, quarry.ticketsHeld(), "the tickets went inside the wait"))
				.thenExecuteAfter(IDLE_WINDOW / 2 + 2, () -> {
					check(helper, !quarry.ticketsHeld(), "the tickets are still held after the wait");
					check(helper, quarry.phase() == QuarryBlockEntity.Phase.FRAME && quarry.holdsChunks(), "the quarry is in " + quarry.phase());
					quarry.mjReceiver().receive(QUARRY_FEED, MjSide.WEST);
				}).thenExecuteAfter(1, () -> {
					check(helper, quarry.ticketsHeld(), "the tickets were not taken back");
					helper.setBlock(QUARRY, Blocks.AIR);
				}).thenSucceed();
	}

	/**
	 * The tickets themselves, on a quarry far from the test ticked by hand: on every chunk of its box
	 * up to the last tick of the wait, on none at its end, on every one again on the first tick with MJ.
	 */
	@GameTest
	public void idleQuarryTicketsLeaveTheLevel(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = helper.absolutePos(BlockPos.ZERO).offset(2_100_000, 0, 2_100_000);
		check(helper, !level.hasChunkAt(far), "the far position is loaded");
		BlockState state = BuildCraftFactory.QUARRY.defaultBlockState().setValue(QuarryBlock.FACING, Direction.WEST);
		QuarryBlockEntity quarry = new QuarryBlockEntity(far, state);
		quarry.setLevel(level);
		quarry.setIdleReleaseTicks(IDLE_WINDOW);
		for (int i = 0; i < IDLE_WINDOW - 1; i++) {
			QuarryBlockEntity.serverTick(level, far, state, quarry);
		}
		List<QuarryArea.Chunk> chunks = quarry.box().chunks(far.getX(), far.getZ());
		checkTickets(helper, chunks, 1, "inside the wait");
		QuarryBlockEntity.serverTick(level, far, state, quarry);
		checkTickets(helper, chunks, 0, "after the wait");
		QuarryBlockEntity.serverTick(level, far, state, quarry);
		checkTickets(helper, chunks, 0, "one tick later");
		quarry.mjReceiver().receive(1, MjSide.WEST);
		QuarryBlockEntity.serverTick(level, far, state, quarry);
		checkTickets(helper, chunks, 1, "with MJ again");
		quarry.preRemoveSideEffects(far, state);
		checkTickets(helper, chunks, 0, "after removal");
		helper.succeed();
	}

	/** Each chunk of {@code chunks} holds {@code expected} quarry tickets at level 31. */
	private static void checkTickets(GameTestHelper helper, List<QuarryArea.Chunk> chunks, int expected, String when) {
		for (QuarryArea.Chunk chunk : chunks) {
			int held = quarryTickets(helper, chunk);
			check(helper, held == expected, "chunk " + chunk + " holds " + held + " quarry tickets " + when);
		}
	}

	/** Quarry tickets at level 31 on {@code chunk}. */
	private static int quarryTickets(GameTestHelper helper, QuarryArea.Chunk chunk) {
		TicketStorage storage = helper.getLevel().getChunkSource().getDataStorage().computeIfAbsent(TicketStorage.TYPE);
		int count = 0;
		for (Ticket ticket : storage.getTickets(ChunkPos.pack(chunk.x(), chunk.z()))) {
			if (ticket.getType() == BuildCraftFactory.QUARRY_TICKET && ticket.getTicketLevel() == TICKET_LEVEL) {
				count++;
			}
		}
		return count;
	}

	/** Places the quarry at {@link #QUARRY} facing west, feeds it {@link #QUARRY_FEED} MJ a tick and returns its block entity. */
	private static QuarryBlockEntity quarry(GameTestHelper helper) {
		helper.setBlock(QUARRY, BuildCraftFactory.QUARRY.defaultBlockState().setValue(QuarryBlock.FACING, Direction.WEST));
		QuarryBlockEntity quarry = helper.getBlockEntity(QUARRY, QuarryBlockEntity.class);
		helper.onEachTick(() -> {
			if (!quarry.isRemoved()) {
				quarry.mjReceiver().receive(QUARRY_FEED, MjSide.WEST);
			}
		});
		return quarry;
	}

	/** Stone under every dug column, the layer below the box; its cells. */
	private static List<BlockPos> stoneFloor(GameTestHelper helper) {
		List<BlockPos> floor = new ArrayList<>();
		for (int x = DIG_X_MIN; x <= DIG_X_MAX; x++) {
			for (int z = DIG_Z_MIN; z <= DIG_Z_MAX; z++) {
				BlockPos pos = new BlockPos(x, 0, z);
				helper.setBlock(pos, Blocks.STONE);
				floor.add(pos);
			}
		}
		return floor;
	}

	/** Cells of {@code floor} already dug. */
	private static int dug(GameTestHelper helper, List<BlockPos> floor) {
		return (int) floor.stream().filter(pos -> helper.getBlockState(pos).isAir()).count();
	}

	/** Saves the quarry at {@link #QUARRY} and puts in its place a block entity loaded from the save. */
	private static QuarryBlockEntity reload(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		QuarryBlockEntity saved = helper.getBlockEntity(QUARRY, QuarryBlockEntity.class);
		level.setBlockEntity(BlockEntity.loadStatic(saved.getBlockPos(), saved.getBlockState(), saved.saveWithFullMetadata(level.registryAccess()),
				level.registryAccess()));
		return helper.getBlockEntity(QUARRY, QuarryBlockEntity.class);
	}

	/** The feed of {@link #quarry} stops with the block entity it was made for; this one goes on after a reload. */
	private static void feedReloaded(QuarryBlockEntity quarry, boolean reloaded) {
		if (reloaded && !quarry.isRemoved()) {
			quarry.mjReceiver().receive(QUARRY_FEED, MjSide.WEST);
		}
	}

	private static double[] head(QuarryBlockEntity quarry) {
		return new double[] {quarry.headX(), quarry.headY(), quarry.headZ()};
	}

	private static BlockPos at(Cell cell) {
		return new BlockPos(cell.x(), cell.y(), cell.z());
	}

	/** The block at the test position {@code pos} sorts as {@code expected}. */
	private static void checkKind(GameTestHelper helper, BlockPos pos, DigKind expected) {
		BlockState state = helper.getBlockState(pos);
		DigKind kind = FactoryMachine.digKind(helper.getLevel(), helper.absolutePos(pos));
		check(helper, kind == expected, state + " is " + kind + ", not " + expected);
	}

	/** Places the well at {@link #WELL} and returns its block entity. */
	private static MiningWellBlockEntity well(GameTestHelper helper) {
		helper.setBlock(WELL, BuildCraftFactory.MINING_WELL);
		return helper.getBlockEntity(WELL, MiningWellBlockEntity.class);
	}

	/** {@link #FEED} MJ into the well on every tick, as an engine on its west face would. */
	private static void feed(GameTestHelper helper, MiningWellBlockEntity well) {
		helper.onEachTick(() -> well.mjReceiver().receive(FEED, MjSide.WEST));
	}

	/** Stone on the four sides of {@code pos} and under it, so a fluid set there stays. */
	private static void walledIn(GameTestHelper helper, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			helper.setBlock(pos.relative(side), Blocks.STONE);
		}
		helper.setBlock(pos.below(), Blocks.STONE);
	}
}
