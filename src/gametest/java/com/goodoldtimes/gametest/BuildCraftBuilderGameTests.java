package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.chest;
import static com.goodoldtimes.gametest.BuildCraftItemPipeGameTests.pipe;
import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import java.util.List;

import com.goodoldtimes.buildcraft.ArchitectBlock;
import com.goodoldtimes.buildcraft.ArchitectBlockEntity;
import com.goodoldtimes.buildcraft.AreaProvider;
import com.goodoldtimes.buildcraft.AssemblyTableBlockEntity;
import com.goodoldtimes.buildcraft.AutoWorkbenchBlockEntity;
import com.goodoldtimes.buildcraft.BuildCraftFactory;
import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.buildcraft.RefineryBlock;
import com.goodoldtimes.buildcraft.RefineryBlockEntity;
import com.goodoldtimes.buildcraft.BlueprintBlockRules;
import com.goodoldtimes.buildcraft.BlueprintCell;
import com.goodoldtimes.buildcraft.BlueprintItem;
import com.goodoldtimes.buildcraft.BlueprintStore;
import com.goodoldtimes.buildcraft.BuildCraftBlueprints;
import com.goodoldtimes.buildcraft.BuildCraftBuilders;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftFactoryMachines;
import com.goodoldtimes.buildcraft.BuildCraftGates;
import com.goodoldtimes.buildcraft.BuildCraftSilicon;
import com.goodoldtimes.buildcraft.BlueprintLibraryBlockEntity;
import com.goodoldtimes.buildcraft.FillerBlockEntity;
import com.goodoldtimes.buildcraft.LaserBlock;
import com.goodoldtimes.buildcraft.BuildCraftItems;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.BuilderBlock;
import com.goodoldtimes.buildcraft.BuilderBlockEntity;
import com.goodoldtimes.buildcraft.DiamondPipeMenu;
import com.goodoldtimes.buildcraft.EngineBlock;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.FluidPipeBlockEntity;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.LandMarkBlock;
import com.goodoldtimes.buildcraft.PathMarkBlockEntity;
import com.goodoldtimes.buildcraft.TankBlockEntity;
import com.goodoldtimes.buildcraft.builders.Blueprint;
import com.goodoldtimes.buildcraft.builders.Box;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import com.goodoldtimes.buildcraft.gate.WireColor;
import com.goodoldtimes.buildcraft.transport.DiamondFilter;
import com.goodoldtimes.buildcraft.transport.PipeKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * In-world checks of the builder of BuildCraft Builders. The 8 x 8 x 8 test area gets a stone floor at
 * y = 1; templates and blueprints are written straight into the world's {@link BlueprintStore} and
 * MJ is put straight into the builder's store, 25 every tick.
 */
public class BuildCraftBuilderGameTests {
	private static final int FLOOR_Y = 1;
	private static final int SIZE = 8;

	/**
	 * A path mark beside the builder linked to a second one 5 blocks east, on the same row. The
	 * builder's first tick takes the path (its first point moved to the builder) and the two marks
	 * leave as items. A one-cell template anchored one block south of its cell is then repeated along
	 * the path, one copy per block from the builder to the far mark (6 copies, stepped in jshell):
	 * 6 cobblestone in a row, 6 taken from the material slot, and the builder ends done.
	 */
	@GameTest(maxTicks = 600)
	public void builderRepeatsATemplateAlongAPath(GameTestHelper helper) {
		floor(helper);
		BlockPos builderPos = new BlockPos(1, 2, 2);
		BlockPos near = new BlockPos(2, 2, 2);
		BlockPos far = new BlockPos(6, 2, 2);
		for (BlockPos pos : new BlockPos[] { near, far }) {
			helper.setBlock(pos, BuildCraftBuilders.PATH_MARK.defaultBlockState().setValue(LandMarkBlock.FACING, Direction.UP));
		}
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.useBlock(near, player);
		ItemStack template = template(helper, oneCellSouth(), "row");
		BuilderBlockEntity[] builder = new BuilderBlockEntity[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.getBlockEntity(near, PathMarkBlockEntity.class).links().isLinkedTo(cell(helper, far)),
						"the path marks did not link"))
				.thenExecute(() -> builder[0] = placeBuilder(helper, builderPos))
				.thenIdle(2)
				.thenExecute(() -> {
					List<Cell> expected = List.of(cell(helper, builderPos), cell(helper, far));
					check(helper, builder[0].path().equals(expected), "the builder took the path " + builder[0].path());
					check(helper, helper.getBlockState(near).isAir() && helper.getBlockState(far).isAir(), "the path marks stayed");
					int marks = helper.getEntities(EntityTypes.ITEM).stream()
							.filter(item -> item.getItem().is(BuildCraftBuilders.PATH_MARK_ITEM)).mapToInt(item -> item.getItem().getCount()).sum();
					check(helper, marks == 2, marks + " path marks dropped, not 2");
					builder[0].setItem(1, new ItemStack(Items.COBBLESTONE, 10));
					builder[0].setItem(BuilderBlockEntity.TEMPLATE_SLOT, template);
					builder[0].buffer().setStored(12);
					check(helper, builder[0].box() != null && !builder[0].done(), "the builder set up no build along the path");
					checkRoundTrip(helper, builder[0]);
					helper.onEachTick(() -> builder[0].buffer().setStored(BuilderBlockEntity.MJ_PER_STEP));
				})
				.thenWaitUntil(() -> check(helper, builder[0].done() && builder[0].queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					for (int x = 1; x <= 6; x++) {
						check(helper, helper.getBlockState(new BlockPos(x, 2, 3)).is(Blocks.COBBLESTONE), "no cobblestone at x " + x);
					}
					int placed = count(helper, Blocks.COBBLESTONE);
					check(helper, placed == 6, placed + " cobblestone placed, not 6");
					check(helper, builder[0].getItem(1).getCount() == 4, "the material slot holds " + builder[0].getItem(1));
					check(helper, !builder[0].gateActive(), "the done builder is active");
				})
				.thenSucceed();
	}

	/**
	 * A 3 x 1 x 3 template of "block" cells south of the builder and 9 cobblestone in its first
	 * material slot. Each work takes the 25 MJ of the full store: nine works hand out one cell each
	 * and the tenth ends the build, so 10 x 25 MJ in all. The 9 cells end as cobblestone and the
	 * slot ends empty.
	 */
	@GameTest(maxTicks = 600)
	public void builderBuildsATemplateFromItsMaterials(GameTestHelper helper) {
		floor(helper);
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		builder.setItem(1, new ItemStack(Items.COBBLESTONE, 9));
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, template(helper, filled(3, 1, 3), "floor"));
		int[] works = countWorks(helper, builder);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					for (int x = 1; x <= 3; x++) {
						for (int z = 2; z <= 4; z++) {
							check(helper, helper.getBlockState(new BlockPos(x, 2, z)).is(Blocks.COBBLESTONE), "no cobblestone at " + x + ", " + z);
						}
					}
					check(helper, count(helper, Blocks.COBBLESTONE) == 9, count(helper, Blocks.COBBLESTONE) + " cobblestone placed, not 9");
					check(helper, builder.getItem(1).isEmpty(), "the material slot holds " + builder.getItem(1));
					check(helper, works[0] == 10, works[0] + " works of 25 MJ, not 10");
				})
				.thenSucceed();
	}

	/** The store kept at its 25 MJ while the robot's queue has room: two ticks are two works. */
	@GameTest(maxTicks = 200)
	public void builderWorksEveryTickWithPower(GameTestHelper helper) {
		floor(helper);
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		builder.setItem(1, new ItemStack(Items.COBBLESTONE, 9));
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, template(helper, filled(3, 1, 3), "rhythm"));
		int[] works = countWorks(helper, builder);
		int[] before = new int[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, works[0] > 0, "the builder did not start"))
				.thenExecute(() -> before[0] = works[0])
				.thenIdle(2)
				.thenExecute(() -> check(helper, works[0] - before[0] == 2, works[0] - before[0] + " works in two ticks, not 2"))
				.thenSucceed();
	}

	/**
	 * A 3 x 1 x 1 blueprint whose first cell is cobblestone and the other two air, built where the
	 * world holds dirt in those two: the dirt is cleared (dropping nothing, as the original) and the
	 * cobblestone built.
	 */
	@GameTest(maxTicks = 600)
	public void builderClearsWhatTheBlueprintLeavesEmpty(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(new BlockPos(2, 2, 2), Blocks.DIRT);
		helper.setBlock(new BlockPos(3, 2, 2), Blocks.DIRT);
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 3, 1, 1);
		blueprint.set(0, 0, 0, BlueprintCell.of(Blocks.COBBLESTONE.defaultBlockState()));
		blueprint.setAnchor(0, 0, -1);
		blueprint.setName("clear");
		builder.setItem(1, new ItemStack(Items.COBBLESTONE, 1));
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, written(helper, blueprint, new ItemStack(BuildCraftBlueprints.BLUEPRINT)));
		countWorks(helper, builder);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(new BlockPos(1, 2, 2)).is(Blocks.COBBLESTONE), "no cobblestone in the first cell");
					check(helper, helper.getBlockState(new BlockPos(2, 2, 2)).isAir(), "the second cell holds " + helper.getBlockState(new BlockPos(2, 2, 2)));
					check(helper, helper.getBlockState(new BlockPos(3, 2, 2)).isAir(), "the third cell holds " + helper.getBlockState(new BlockPos(3, 2, 2)));
					check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "the clearing dropped " + helper.getEntities(EntityTypes.ITEM));
				})
				.thenSucceed();
	}

	/**
	 * A one-cell cobblestone blueprint and no material, the builder told the world is not creative
	 * (the gametest world is): after 60 ticks the cell is still air, the builder is not done and lists
	 * one cobblestone as needed. One cobblestone put in its slot is then used and the cell built.
	 */
	@GameTest(maxTicks = 600)
	public void builderWaitsForAMissingRequirement(GameTestHelper helper) {
		floor(helper);
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		builder.setCreativeOverride(false);
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 1, 1, 1);
		blueprint.set(0, 0, 0, BlueprintCell.of(Blocks.COBBLESTONE.defaultBlockState()));
		blueprint.setAnchor(0, 0, -1);
		blueprint.setName("stone");
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, written(helper, blueprint, new ItemStack(BuildCraftBlueprints.BLUEPRINT)));
		countWorks(helper, builder);
		BlockPos cell = new BlockPos(1, 2, 2);
		helper.startSequence()
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, helper.getBlockState(cell).isAir(), "the cell was built with nothing: " + helper.getBlockState(cell));
					check(helper, !builder.done() && builder.gateActive(), "the waiting builder is done");
					List<ItemStack> needed = builder.neededItems();
					check(helper, needed.size() == 1 && needed.get(0).is(Items.COBBLESTONE) && needed.get(0).getCount() == 1,
							"the builder needs " + needed);
					builder.setItem(1, new ItemStack(Items.COBBLESTONE, 1));
				})
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(cell).is(Blocks.COBBLESTONE), "the cell holds " + helper.getBlockState(cell));
					check(helper, builder.getItem(1).isEmpty(), "the material slot holds " + builder.getItem(1));
				})
				.thenSucceed();
	}

	/**
	 * A 3 x 1 x 3 cobblestone blueprint paid with 9 named cobblestone (the world not creative), saved
	 * and loaded while the robot holds some of them: one tick later the slot holds, names kept, all
	 * that is not placed. With MJ again the 9 cells are built from them, none left over.
	 */
	@GameTest(maxTicks = 900)
	public void robotStacksReturnAfterAReload(GameTestHelper helper) {
		floor(helper);
		BuilderBlockEntity[] builder = {placeBuilder(helper, BUILDER)};
		ItemStack material = new ItemStack(Items.COBBLESTONE, 9);
		material.set(DataComponents.CUSTOM_NAME, Component.literal("robot"));
		startCobblestoneBlueprint(helper, builder[0], material);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, held(helper, builder[0]) >= 2 && count(helper, Blocks.COBBLESTONE) >= 1, "the robot holds too little"))
				.thenExecute(() -> {
					builder[0] = reload(helper);
					builder[0].setCreativeOverride(false);
					builder[0].buffer().setStored(0);
				})
				.thenExecuteAfter(1, () -> {
					int placed = count(helper, Blocks.COBBLESTONE);
					ItemStack back = builder[0].getItem(1);
					check(helper, back.getCount() + placed == 9, "slot 1 holds " + back + " with " + placed + " placed");
					check(helper, ItemStack.isSameItemSameComponents(back, material), "the name was lost: " + back);
					check(helper, builder[0].queued() == 0, "the robot came back with " + builder[0].queued() + " actions");
					check(helper, held(helper, reload(helper)) == 0, "a second save still held stacks");
					builder[0] = helper.getBlockEntity(BUILDER, BuilderBlockEntity.class);
					builder[0].setCreativeOverride(false);
					countWorks(helper, builder[0]);
				})
				.thenWaitUntil(() -> check(helper, builder[0].done() && builder[0].queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					check(helper, count(helper, Blocks.COBBLESTONE) == 9, count(helper, Blocks.COBBLESTONE) + " cobblestone placed, not 9");
					check(helper, builder[0].getItem(1).isEmpty(), "slot 1 still holds " + builder[0].getItem(1));
					check(helper, held(helper, builder[0]) == 0, "the robot still holds stacks");
				})
				.thenSucceed();
	}

	/**
	 * A template whose 3 cobblestone are all taken, the material slots then filled with dirt: after a
	 * save and load the cobblestone not placed yet falls at the builder, the slots being full.
	 */
	@GameTest(maxTicks = 600)
	public void robotStacksThatDoNotFitFallAtTheBuilder(GameTestHelper helper) {
		floor(helper);
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		for (int slot = 2; slot < BuilderBlockEntity.SLOTS; slot++) {
			builder.setItem(slot, new ItemStack(Items.DIRT, 64));
		}
		builder.setItem(1, new ItemStack(Items.COBBLESTONE, 3));
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, template(helper, filled(3, 1, 1), "full"));
		countWorks(helper, builder);
		int[] held = new int[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.getItem(1).isEmpty(), "cobblestone left in the slot"))
				.thenExecute(() -> {
					held[0] = held(helper, builder);
					check(helper, held[0] > 0 && held[0] + count(helper, Blocks.COBBLESTONE) == 3, "the robot holds " + held[0]);
					builder.setItem(1, new ItemStack(Items.DIRT, 64));
					reload(helper).buffer().setStored(0);
				})
				.thenExecuteAfter(1, () -> {
					int fallen = BuildCraftItemPipeGameTests.groundCount(helper, Items.COBBLESTONE);
					check(helper, fallen == held[0], fallen + " cobblestone fell, the robot held " + held[0]);
				})
				.thenSucceed();
	}

	/**
	 * A builder broken while its robot holds stacks drops them with its slots, 9 in all with the ones
	 * placed; a copy of that builder built from a blueprint gets none of them.
	 */
	@GameTest(maxTicks = 600)
	public void brokenBuilderDropsWhatTheRobotHolds(GameTestHelper helper) {
		floor(helper);
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		startCobblestoneBlueprint(helper, builder, new ItemStack(Items.COBBLESTONE, 9));
		BlockPos copy = new BlockPos(6, 2, 6);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, held(helper, builder) >= 2, "the robot holds too little"))
				.thenExecute(() -> {
					BlueprintCell captured = BlueprintBlockRules.capture(helper.getLevel(), helper.absolutePos(BUILDER));
					helper.setBlock(BUILDER, Blocks.AIR);
					int fallen = BuildCraftItemPipeGameTests.groundCount(helper, Items.COBBLESTONE);
					int placed = count(helper, Blocks.COBBLESTONE);
					check(helper, fallen + placed == 9, fallen + " cobblestone fell with " + placed + " placed");
					BlueprintBlockRules.build(captured, helper.getLevel(), helper.absolutePos(copy));
				})
				.thenExecuteAfter(2, () -> check(helper, helper.getBlockEntity(copy, BuilderBlockEntity.class).isEmpty(), "the copy got the robot's stacks"))
				.thenSucceed();
	}

	/**
	 * Owner decision 1: a barrel holding 5 diamonds is captured by the default rule (state and the
	 * whole block entity data) and built from one barrel item, the world not creative: the new barrel
	 * holds the 5 diamonds too, and the barrel item is used.
	 */
	@GameTest(maxTicks = 600)
	public void builderRebuildsABarrelWithItsContents(GameTestHelper helper) {
		floor(helper);
		BlockPos source = new BlockPos(6, 2, 6);
		helper.setBlock(source, Blocks.BARREL);
		helper.getBlockEntity(source, BarrelBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND, 5));
		BlueprintCell captured = BlueprintBlockRules.capture(helper.getLevel(), helper.absolutePos(source));
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 1, 1, 1);
		blueprint.set(0, 0, 0, captured);
		blueprint.setAnchor(0, 0, -1);
		blueprint.setName("barrel");
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		builder.setCreativeOverride(false);
		builder.setItem(1, new ItemStack(Items.BARREL, 1));
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, written(helper, blueprint, new ItemStack(BuildCraftBlueprints.BLUEPRINT)));
		countWorks(helper, builder);
		BlockPos cell = new BlockPos(1, 2, 2);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(cell).is(Blocks.BARREL), "the cell holds " + helper.getBlockState(cell));
					ItemStack inside = helper.getBlockEntity(cell, BarrelBlockEntity.class).getItem(0);
					check(helper, inside.is(Items.DIAMOND) && inside.getCount() == 5, "the rebuilt barrel holds " + inside);
					check(helper, builder.getItem(1).isEmpty(), "the material slot holds " + builder.getItem(1));
				})
				.thenSucceed();
	}

	/**
	 * A 3 x 1 x 1 template and no material in the builder: the 3 cobblestone come from the chest north
	 * of it (a neighbour inventory), which ends empty.
	 */
	@GameTest(maxTicks = 600)
	public void builderTakesMaterialsFromAChestBesideIt(GameTestHelper helper) {
		floor(helper);
		BlockPos chestPos = BUILDER.north();
		helper.setBlock(chestPos, Blocks.CHEST);
		Container chest = helper.getBlockEntity(chestPos, ChestBlockEntity.class);
		chest.setItem(0, new ItemStack(Items.COBBLESTONE, 3));
		BuilderBlockEntity builder = placeBuilder(helper, BUILDER);
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, template(helper, filled(3, 1, 1), "wall"));
		countWorks(helper, builder);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					for (int x = 1; x <= 3; x++) {
						check(helper, helper.getBlockState(new BlockPos(x, 2, 2)).is(Blocks.COBBLESTONE), "no cobblestone at x " + x);
					}
					check(helper, chest.isEmpty(), "the chest still holds " + chest.getItem(0));
				})
				.thenSucceed();
	}

	/**
	 * A builder placed facing west and turned once with the wrench faces south (a quarter to the
	 * left). A 2 x 1 x 1 template, a line from one block south of its anchor going east, is then
	 * built turned three times left (§ Giros: front south): the line lands one block east of the
	 * builder, from its row going north.
	 */
	@GameTest(maxTicks = 600)
	public void builderTurnsTheBuildByItsFacing(GameTestHelper helper) {
		floor(helper);
		BlockPos pos = new BlockPos(3, 2, 3);
		BuilderBlockEntity builder = placeBuilder(helper, pos);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftItems.WRENCH));
		helper.useBlock(pos, player);
		check(helper, helper.getBlockState(pos).getValue(BuilderBlock.FACING) == Direction.SOUTH,
				"the wrench turned the builder to " + helper.getBlockState(pos).getValue(BuilderBlock.FACING));
		builder.setItem(1, new ItemStack(Items.COBBLESTONE, 2));
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, template(helper, filled(2, 1, 1), "line"));
		countWorks(helper, builder);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(new BlockPos(4, 2, 3)).is(Blocks.COBBLESTONE), "no cobblestone east of the builder");
					check(helper, helper.getBlockState(new BlockPos(4, 2, 2)).is(Blocks.COBBLESTONE), "no cobblestone north-east of the builder");
					check(helper, count(helper, Blocks.COBBLESTONE) == 2, count(helper, Blocks.COBBLESTONE) + " cobblestone placed, not 2");
				})
				.thenSucceed();
	}

	/**
	 * Asking for an area beside a position whose neighbours' chunks are not loaded finds none and
	 * loads no chunk (without the guard, reading a neighbour's block entity would load it).
	 */
	@GameTest
	public void areaProviderNearbyLoadsNoChunk(GameTestHelper helper) {
		BlockPos far = helper.absolutePos(new BlockPos(1, 2, 1)).offset(100_000, 0, 100_000);
		check(helper, !helper.getLevel().isLoaded(far.east()), "the far chunk is already loaded");
		check(helper, AreaProvider.nearby(helper.getLevel(), far) == null, "an area was found in unloaded chunks");
		for (Direction direction : AreaProvider.NEIGHBOURS) {
			check(helper, !helper.getLevel().isLoaded(far.relative(direction)), "asking loaded the chunk " + direction);
		}
		helper.succeed();
	}

	/**
	 * A 3 x 1 x 3 piece captured cell by cell and built by a builder facing north (one left turn):
	 * a steam engine facing north, a tank holding 1000 units of water, a wooden pipe with a red wire
	 * pulling from the chest north of it (a second chest east of it), and a diamond pipe with an iron
	 * ingot in the first slot of its north row. The engine and the tank keep no block entity data;
	 * the wooden pipe costs the pipe and the wire. Rebuilt turned: the engine faces east, the tank is
	 * empty, the wooden pipe keeps its wire and pulls from the chest now east of it (put back by the
	 * post-processing over the chest south of it, the one it would pick by itself), and the iron
	 * ingot sits in the first slot of the east row.
	 */
	@GameTest(maxTicks = 900)
	public void enginePipeAndTankAreRebuiltTurned(GameTestHelper helper) {
		floor(helper);
		BlockPos origin = new BlockPos(4, 2, 4);
		helper.setBlock(origin, Blocks.CHEST);
		helper.setBlock(origin.offset(1, 0, 1), Blocks.CHEST);
		BlockPos woodSource = origin.offset(0, 0, 1);
		helper.setBlock(woodSource, BuildCraftTransport.block(PipeKind.WOODEN_TRANSPORT_PIPE).defaultBlockState()
				.setValue(GenericPipeBlock.TARGET, GenericPipeBlock.Target.NORTH));
		pipe(helper, woodSource).gate().addWire(WireColor.RED);
		BlockPos diamondSource = origin.offset(0, 0, 2);
		helper.setBlock(diamondSource, BuildCraftTransport.block(PipeKind.DIAMOND_TRANSPORT_PIPE));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		DiamondPipeMenu menu = pipe(helper, diamondSource).filterMenu(1, player.getInventory());
		menu.setCarried(new ItemStack(Items.IRON_INGOT));
		menu.clicked(DiamondFilter.index(MjSide.NORTH, 0), 0, ContainerInput.PICKUP, player);
		menu.setCarried(ItemStack.EMPTY);
		BlockPos engineSource = origin.offset(2, 0, 2);
		helper.setBlock(engineSource, BuildCraftEnergy.block(EngineKind.STEAM).defaultBlockState().setValue(EngineBlock.FACING, Direction.NORTH));
		BlockPos tankSource = origin.offset(2, 0, 0);
		helper.setBlock(tankSource, BuildCraftFactoryMachines.TANK);
		try (Transaction transaction = Transaction.openOuter()) {
			helper.getBlockEntity(tankSource, TankBlockEntity.class).fluidStorage(null)
					.insert(FluidVariant.of(Fluids.WATER), 1000 * FluidPipeBlockEntity.DROPLETS_PER_UNIT, transaction);
			transaction.commit();
		}
		BuilderBlockEntity[] builder = new BuilderBlockEntity[1];
		BlockPos diamond = new BlockPos(0, 2, 1);
		BlockPos wood = new BlockPos(1, 2, 1);
		BlockPos eastChest = new BlockPos(2, 2, 1);
		BlockPos southChest = new BlockPos(1, 2, 2);
		BlockPos engine = new BlockPos(0, 2, 3);
		BlockPos tank = new BlockPos(2, 2, 3);
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> {
					check(helper, helper.getBlockState(woodSource).getValue(GenericPipeBlock.TARGET) == GenericPipeBlock.Target.NORTH,
							"the source wooden pipe pulls from " + helper.getBlockState(woodSource).getValue(GenericPipeBlock.TARGET));
					check(helper, helper.getBlockEntity(tankSource, TankBlockEntity.class).amount() == 1000, "the source tank is not full");
					BlueprintCell engineCell = BlueprintBlockRules.capture(helper.getLevel(), helper.absolutePos(engineSource));
					BlueprintCell tankCell = BlueprintBlockRules.capture(helper.getLevel(), helper.absolutePos(tankSource));
					check(helper, !engineCell.hasBlockEntityData() && !tankCell.hasBlockEntityData(), "the engine or the tank kept its data");
					List<ItemStack> woodCost = BlueprintBlockRules.requirements(
							BlueprintBlockRules.capture(helper.getLevel(), helper.absolutePos(woodSource)));
					check(helper, woodCost.size() == 2 && woodCost.get(0).is(BuildCraftTransport.item(PipeKind.WOODEN_TRANSPORT_PIPE))
							&& woodCost.get(1).is(BuildCraftGates.RED_PIPE_WIRE), "the wooden pipe costs " + woodCost);
					Blueprint<BlueprintCell> blueprint = captured(helper, origin, 3, 1, 3);
					blueprint.setAnchor(0, 0, -2);
					blueprint.setName("machines");
					builder[0] = placeBuilder(helper, new BlockPos(4, 2, 1), Direction.NORTH);
					builder[0].setItem(BuilderBlockEntity.TEMPLATE_SLOT, written(helper, blueprint, new ItemStack(BuildCraftBlueprints.BLUEPRINT)));
					countWorks(helper, builder[0]);
				})
				.thenWaitUntil(() -> check(helper, builder[0].done() && builder[0].queued() == 0, "the builder is not done"))
				.thenIdle(2)
				.thenExecute(() -> {
					check(helper, helper.getBlockState(engine).is(BuildCraftEnergy.block(EngineKind.STEAM))
							&& helper.getBlockState(engine).getValue(EngineBlock.FACING) == Direction.EAST, "the engine was rebuilt as " + helper.getBlockState(engine));
					check(helper, helper.getBlockState(tank).is(BuildCraftFactoryMachines.TANK)
							&& helper.getBlockEntity(tank, TankBlockEntity.class).amount() == 0, "the tank was rebuilt as " + helper.getBlockState(tank));
					check(helper, helper.getBlockState(eastChest).is(Blocks.CHEST) && helper.getBlockState(southChest).is(Blocks.CHEST),
							"the chests were not rebuilt");
					check(helper, helper.getBlockState(wood).getValue(GenericPipeBlock.TARGET) == GenericPipeBlock.Target.EAST,
							"the rebuilt wooden pipe pulls from " + helper.getBlockState(wood).getValue(GenericPipeBlock.TARGET));
					check(helper, pipe(helper, wood).gate().wired(WireColor.RED), "the rebuilt wooden pipe lost its wire");
					ItemPipeBlockEntity filter = pipe(helper, diamond);
					check(helper, filter.filterSlot(DiamondFilter.index(MjSide.EAST, 0)).is(Items.IRON_INGOT)
							&& filter.filterSlot(DiamondFilter.index(MjSide.NORTH, 0)).isEmpty(), "the diamond pipe's filter did not turn");
					chest(helper, eastChest).setItem(0, new ItemStack(Items.COBBLESTONE));
					chest(helper, southChest).setItem(0, new ItemStack(Items.DIRT));
					helper.onEachTick(() -> pipe(helper, wood).buffer().setStored(64));
				})
				.thenWaitUntil(() -> check(helper, chest(helper, eastChest).countItem(Items.COBBLESTONE) == 0, "the wooden pipe pulls nothing from the east"))
				.thenExecute(() -> check(helper, chest(helper, southChest).countItem(Items.DIRT) == 1, "the wooden pipe pulled from the south"))
				.thenSucceed();
	}

	/**
	 * A row of a filler, a laser facing north and a blueprint library, captured and built by a builder
	 * facing north (one left turn). The filler holds a brick and a glass in its pattern grid, 64
	 * cobblestone as material and a box from 1, 0, 0 to 2, 1, 1 away from it; the library holds a
	 * paper. The filler's cell costs the filler, the brick and the glass. Rebuilt: the filler has the
	 * same grid, no material, and the box turned around it (stepped in jshell: from 1, 2, 2 to 2, 3, 3
	 * with the filler at 2, 2, 1); the laser faces east; the library is empty.
	 */
	@GameTest(maxTicks = 600)
	public void fillerIsRebuiltWithItsPatternGrid(GameTestHelper helper) {
		floor(helper);
		BlockPos fillerSource = new BlockPos(5, 2, 5);
		helper.setBlock(fillerSource, BuildCraftBuilders.FILLER);
		FillerBlockEntity source = helper.getBlockEntity(fillerSource, FillerBlockEntity.class);
		BlockPos at = helper.absolutePos(fillerSource);
		CompoundTag boxTag = new CompoundTag();
		boxTag.putIntArray("box", new int[] { at.getX() + 1, at.getY(), at.getZ(), at.getX() + 2, at.getY() + 1, at.getZ() + 1 });
		source.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), boxTag));
		source.setItem(0, new ItemStack(Items.BRICKS));
		source.setItem(4, new ItemStack(Items.GLASS));
		source.setItem(9, new ItemStack(Items.COBBLESTONE, 64));
		helper.setBlock(fillerSource.east(), BuildCraftSilicon.LASER.defaultBlockState().setValue(LaserBlock.FACING, Direction.NORTH));
		helper.setBlock(fillerSource.east(2), BuildCraftBlueprints.BLUEPRINT_LIBRARY);
		helper.getBlockEntity(fillerSource.east(2), BlueprintLibraryBlockEntity.class).setItem(0, new ItemStack(Items.PAPER));
		List<ItemStack> cost = BlueprintBlockRules.requirements(BlueprintBlockRules.capture(helper.getLevel(), at));
		check(helper, cost.size() == 3 && cost.get(0).is(BuildCraftBuilders.FILLER_ITEM) && cost.get(1).is(Items.BRICKS) && cost.get(2).is(Items.GLASS),
				"the filler costs " + cost);
		Blueprint<BlueprintCell> blueprint = captured(helper, fillerSource, 3, 1, 1);
		blueprint.setAnchor(0, 0, -2);
		blueprint.setName("filler");
		BuilderBlockEntity builder = placeBuilder(helper, new BlockPos(4, 2, 1), Direction.NORTH);
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, written(helper, blueprint, new ItemStack(BuildCraftBlueprints.BLUEPRINT)));
		countWorks(helper, builder);
		BlockPos filler = new BlockPos(2, 2, 1);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, builder.done() && builder.queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(filler).is(BuildCraftBuilders.FILLER), "the cell holds " + helper.getBlockState(filler));
					FillerBlockEntity rebuilt = helper.getBlockEntity(filler, FillerBlockEntity.class);
					check(helper, rebuilt.getItem(0).is(Items.BRICKS) && rebuilt.getItem(4).is(Items.GLASS), "the grid was not rebuilt");
					for (int slot = 9; slot < rebuilt.getContainerSize(); slot++) {
						check(helper, rebuilt.getItem(slot).isEmpty(), "material slot " + slot + " holds " + rebuilt.getItem(slot));
					}
					BlockPos min = helper.absolutePos(new BlockPos(1, 2, 2));
					BlockPos max = helper.absolutePos(new BlockPos(2, 3, 3));
					Box expected = new Box(Math.min(min.getX(), max.getX()), min.getY(), Math.min(min.getZ(), max.getZ()),
							Math.max(min.getX(), max.getX()), max.getY(), Math.max(min.getZ(), max.getZ()));
					check(helper, expected.equals(rebuilt.box()), "the rebuilt box is " + rebuilt.box() + ", not " + expected);
					BlockPos laser = new BlockPos(2, 2, 2);
					check(helper, helper.getBlockState(laser).is(BuildCraftSilicon.LASER)
							&& helper.getBlockState(laser).getValue(LaserBlock.FACING) == Direction.EAST, "the laser was rebuilt as " + helper.getBlockState(laser));
					BlockPos library = new BlockPos(2, 2, 3);
					check(helper, helper.getBlockState(library).is(BuildCraftBlueprints.BLUEPRINT_LIBRARY)
							&& helper.getBlockEntity(library, BlueprintLibraryBlockEntity.class).isEmpty(), "the library was not rebuilt empty");
				})
				.thenSucceed();
	}

	/**
	 * The chain of the run: four land marks give the box x 1 to 3, y 2 to 3, z 1 to 3 to an architect
	 * table west of the origin mark (front west, no turn); inside, a stone, a barrel holding 5
	 * diamonds and a glass. The blank blueprint the table writes goes into a builder at 0, 2, 5,
	 * front west, not creative, fed with MJ and with one stone, one barrel and one glass: the copy
	 * lands two blocks south of the box (z 5 to 7) and matches it block by block, the barrel holding
	 * its 5 diamonds (owner decision 1), and every material is used.
	 */
	@GameTest(maxTicks = 1500)
	public void markedBoxIsCopiedAndRebuilt(GameTestHelper helper) {
		floor(helper);
		BlockPos origin = new BlockPos(1, 2, 1);
		for (BlockPos mark : new BlockPos[] { origin, new BlockPos(3, 2, 1), new BlockPos(1, 2, 3) }) {
			helper.setBlock(mark, BuildCraftBuilders.LAND_MARK.defaultBlockState().setValue(LandMarkBlock.FACING, Direction.UP));
		}
		BlockPos onY = origin.above();
		helper.setBlock(onY.west(), Blocks.STONE);
		helper.setBlock(onY, BuildCraftBuilders.LAND_MARK.defaultBlockState().setValue(LandMarkBlock.FACING, Direction.EAST));
		helper.useBlock(origin, helper.makeMockPlayer(GameType.SURVIVAL));
		helper.setBlock(new BlockPos(2, 2, 2), Blocks.STONE);
		BlockPos barrel = new BlockPos(3, 2, 2);
		helper.setBlock(barrel, Blocks.BARREL);
		helper.getBlockEntity(barrel, BarrelBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND, 5));
		helper.setBlock(new BlockPos(3, 3, 3), Blocks.GLASS);
		BlockPos tablePos = new BlockPos(0, 2, 1);
		helper.setBlock(tablePos, BuildCraftBlueprints.ARCHITECT_TABLE.defaultBlockState().setValue(ArchitectBlock.FACING, Direction.WEST));
		ArchitectBlockEntity table = helper.getBlockEntity(tablePos, ArchitectBlockEntity.class);
		table.setItem(ArchitectBlockEntity.INPUT_SLOT, new ItemStack(BuildCraftBlueprints.BLUEPRINT));
		BuilderBlockEntity[] builder = new BuilderBlockEntity[1];
		int copyOffset = 4;
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, BlueprintItem.written(table.getItem(ArchitectBlockEntity.OUTPUT_SLOT)).isPresent(),
						"the architect table wrote nothing yet"))
				.thenExecute(() -> {
					check(helper, helper.getBlockState(origin).isAir(), "the origin mark stayed");
					builder[0] = placeBuilder(helper, new BlockPos(0, 2, 5));
					builder[0].setCreativeOverride(false);
					builder[0].setItem(1, new ItemStack(Items.STONE));
					builder[0].setItem(2, new ItemStack(Items.BARREL));
					builder[0].setItem(3, new ItemStack(Items.GLASS));
					builder[0].setItem(BuilderBlockEntity.TEMPLATE_SLOT, table.removeItemNoUpdate(ArchitectBlockEntity.OUTPUT_SLOT));
					countWorks(helper, builder[0]);
				})
				.thenWaitUntil(() -> check(helper, builder[0].done() && builder[0].queued() == 0, "the builder is not done"))
				.thenExecute(() -> {
					for (int x = 1; x <= 3; x++) {
						for (int y = 2; y <= 3; y++) {
							for (int z = 1; z <= 3; z++) {
								BlockPos source = new BlockPos(x, y, z);
								BlockPos copy = source.south(copyOffset);
								check(helper, helper.getBlockState(copy) == helper.getBlockState(source),
										"the copy at " + copy + " holds " + helper.getBlockState(copy) + ", not " + helper.getBlockState(source));
							}
						}
					}
					ItemStack inside = helper.getBlockEntity(barrel.south(copyOffset), BarrelBlockEntity.class).getItem(0);
					check(helper, inside.is(Items.DIAMOND) && inside.getCount() == 5, "the copied barrel holds " + inside);
					for (int slot = 1; slot <= 3; slot++) {
						check(helper, builder[0].getItem(slot).isEmpty(), "material slot " + slot + " holds " + builder[0].getItem(slot));
					}
				})
				.thenSucceed();
	}

	/**
	 * Six blocks at z 5, each captured, turned once left and built straight by its rule two rows
	 * north (z 3): a refinery facing north with an oil filter in each slot and 100 units of oil; an
	 * automatic crafting table with planks in its grid; a frame; an architect table facing north and
	 * a builder facing north, each holding an item; an assembly table holding a redstone. The refinery
	 * faces east with its two filters and no oil; the crafting table costs itself and the planks and
	 * is built with them; the frame costs nothing; the architect table and the builder face east,
	 * empty, and cost their item; the assembly table is built empty and costs its item.
	 */
	@GameTest
	public void factoryAndOwnBlocksKeepWhatTheirRulesSay(GameTestHelper helper) {
		floor(helper);
		FluidVariant oil = FluidVariant.of(BuildCraftFluids.OIL);
		BlockPos refinery = new BlockPos(1, 2, 5);
		helper.setBlock(refinery, BuildCraftFactoryMachines.REFINERY.defaultBlockState().setValue(RefineryBlock.FACING, Direction.NORTH));
		RefineryBlockEntity sourceRefinery = helper.getBlockEntity(refinery, RefineryBlockEntity.class);
		sourceRefinery.setFilter(0, oil);
		sourceRefinery.setFilter(1, oil);
		try (Transaction transaction = Transaction.openOuter()) {
			long poured = sourceRefinery.fluidStorage(null).insert(oil, 100 * FluidPipeBlockEntity.DROPLETS_PER_UNIT, transaction);
			transaction.commit();
			check(helper, poured > 0, "the source refinery took no oil");
		}
		BlockPos workbench = new BlockPos(2, 2, 5);
		helper.setBlock(workbench, BuildCraftFactoryMachines.AUTO_WORKBENCH);
		helper.getBlockEntity(workbench, AutoWorkbenchBlockEntity.class).grid().setItem(0, new ItemStack(Items.OAK_PLANKS, 2));
		BlockPos frame = new BlockPos(3, 2, 5);
		helper.setBlock(frame, BuildCraftFactory.FRAME);
		BlockPos architect = new BlockPos(4, 2, 5);
		helper.setBlock(architect, BuildCraftBlueprints.ARCHITECT_TABLE.defaultBlockState().setValue(ArchitectBlock.FACING, Direction.NORTH));
		helper.getBlockEntity(architect, ArchitectBlockEntity.class).setItem(ArchitectBlockEntity.INPUT_SLOT, new ItemStack(BuildCraftBlueprints.TEMPLATE));
		BlockPos builderPos = new BlockPos(5, 2, 5);
		placeBuilder(helper, builderPos, Direction.NORTH).setItem(1, new ItemStack(Items.COBBLESTONE, 3));
		BlockPos assembly = new BlockPos(6, 2, 5);
		helper.setBlock(assembly, BuildCraftSilicon.ASSEMBLY_TABLE);
		helper.getBlockEntity(assembly, AssemblyTableBlockEntity.class).setItem(0, new ItemStack(Items.REDSTONE));

		List<ItemStack> refineryCost = rebuildTurned(helper, refinery);
		BlockPos refineryCopy = refinery.north(2);
		RefineryBlockEntity copy = helper.getBlockEntity(refineryCopy, RefineryBlockEntity.class);
		check(helper, helper.getBlockState(refineryCopy).getValue(RefineryBlock.FACING) == Direction.EAST, "the refinery faces "
				+ helper.getBlockState(refineryCopy).getValue(RefineryBlock.FACING));
		check(helper, oil.equals(copy.rule().filter(0)) && oil.equals(copy.rule().filter(1)), "the refinery lost its filters");
		check(helper, copy.amount(0) == 0 && copy.amount(1) == 0, "the refinery kept its oil");
		check(helper, refineryCost.size() == 1 && refineryCost.get(0).is(BuildCraftFactoryMachines.REFINERY.asItem()), "the refinery costs " + refineryCost);

		List<ItemStack> workbenchCost = rebuildTurned(helper, workbench);
		ItemStack grid = helper.getBlockEntity(workbench.north(2), AutoWorkbenchBlockEntity.class).grid().getItem(0);
		check(helper, grid.is(Items.OAK_PLANKS) && grid.getCount() == 2, "the crafting table's grid holds " + grid);
		check(helper, workbenchCost.size() == 2 && workbenchCost.get(0).is(BuildCraftFactoryMachines.AUTO_WORKBENCH.asItem())
				&& workbenchCost.get(1).is(Items.OAK_PLANKS) && workbenchCost.get(1).getCount() == 2, "the crafting table costs " + workbenchCost);

		List<ItemStack> frameCost = rebuildTurned(helper, frame);
		check(helper, helper.getBlockState(frame.north(2)).is(BuildCraftFactory.FRAME), "no frame rebuilt");
		check(helper, frameCost.isEmpty(), "the frame costs " + frameCost);

		List<ItemStack> architectCost = rebuildTurned(helper, architect);
		check(helper, helper.getBlockState(architect.north(2)).getValue(ArchitectBlock.FACING) == Direction.EAST, "the architect table did not turn");
		check(helper, helper.getBlockEntity(architect.north(2), ArchitectBlockEntity.class).isEmpty(), "the architect table was not built empty");
		check(helper, architectCost.size() == 1 && architectCost.get(0).is(BuildCraftBlueprints.ARCHITECT_TABLE_ITEM), "the architect table costs " + architectCost);

		List<ItemStack> builderCost = rebuildTurned(helper, builderPos);
		check(helper, helper.getBlockState(builderPos.north(2)).getValue(BuilderBlock.FACING) == Direction.EAST, "the builder did not turn");
		check(helper, helper.getBlockEntity(builderPos.north(2), BuilderBlockEntity.class).isEmpty(), "the builder was not built empty");
		check(helper, builderCost.size() == 1 && builderCost.get(0).is(BuildCraftBlueprints.BUILDER_ITEM), "the builder costs " + builderCost);

		List<ItemStack> assemblyCost = rebuildTurned(helper, assembly);
		check(helper, helper.getBlockEntity(assembly.north(2), AssemblyTableBlockEntity.class).isEmpty(), "the assembly table was not built empty");
		check(helper, assemblyCost.size() == 1 && assemblyCost.get(0).is(BuildCraftSilicon.ASSEMBLY_TABLE_ITEM), "the assembly table costs " + assemblyCost);
		helper.succeed();
	}

	// helpers

	/**
	 * Captures the block at {@code source}, turns its cell once left and builds it by its rule two
	 * blocks north; returns what the turned cell costs.
	 */
	private static List<ItemStack> rebuildTurned(GameTestHelper helper, BlockPos source) {
		BlueprintCell cell = BlueprintBlockRules.rotateLeft(BlueprintBlockRules.capture(helper.getLevel(), helper.absolutePos(source)));
		BlueprintBlockRules.build(cell, helper.getLevel(), helper.absolutePos(source.north(2)));
		return BlueprintBlockRules.requirements(cell);
	}

	/**
	 * A blueprint of the world cells from {@code origin} (test coordinates) over the given size, each
	 * captured by its block rule; air stays nothing. Anchored at its minimum corner, unnamed.
	 */
	private static Blueprint<BlueprintCell> captured(GameTestHelper helper, BlockPos origin, int sizeX, int sizeY, int sizeZ) {
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, sizeX, sizeY, sizeZ);
		for (int x = 0; x < sizeX; x++) {
			for (int y = 0; y < sizeY; y++) {
				for (int z = 0; z < sizeZ; z++) {
					BlueprintCell cell = BlueprintBlockRules.capture(helper.getLevel(), helper.absolutePos(origin.offset(x, y, z)));
					if (cell != null) {
						blueprint.set(x, y, z, cell);
					}
				}
			}
		}
		return blueprint;
	}

	/**
	 * Saves the builder and reads the tag into a fresh one: the items, box, done, MJ and path come
	 * back as they were.
	 */
	private static void checkRoundTrip(GameTestHelper helper, BuilderBlockEntity builder) {
		CompoundTag tag = builder.saveWithoutMetadata(helper.getLevel().registryAccess());
		BuilderBlockEntity fresh = new BuilderBlockEntity(builder.getBlockPos(), builder.getBlockState());
		fresh.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		for (int slot = 0; slot < BuilderBlockEntity.SLOTS; slot++) {
			check(helper, ItemStack.matches(fresh.getItem(slot), builder.getItem(slot)), "slot " + slot + " read back as " + fresh.getItem(slot));
		}
		check(helper, java.util.Objects.equals(fresh.box(), builder.box()), "the box read back as " + fresh.box() + ", not " + builder.box());
		check(helper, fresh.done() == builder.done(), "done read back as " + fresh.done());
		check(helper, fresh.buffer().stored() == builder.buffer().stored(), "the MJ read back as " + fresh.buffer().stored());
		check(helper, fresh.path().equals(builder.path()), "the path read back as " + fresh.path() + ", not " + builder.path());
	}

	/** Starts, in a builder that pays, a 3 x 1 x 3 cobblestone blueprint south of it from {@code material} in slot 1, with MJ every tick. */
	private static void startCobblestoneBlueprint(GameTestHelper helper, BuilderBlockEntity builder, ItemStack material) {
		Blueprint<BlueprintCell> blueprint = new Blueprint<>(Blueprint.Kind.BLUEPRINT, 3, 1, 3);
		for (int x = 0; x < 3; x++) {
			for (int z = 0; z < 3; z++) {
				blueprint.set(x, 0, z, BlueprintCell.of(Blocks.COBBLESTONE.defaultBlockState()));
			}
		}
		blueprint.setAnchor(0, 0, -1);
		blueprint.setName("robot");
		builder.setCreativeOverride(false);
		builder.setItem(1, material.copy());
		builder.setItem(BuilderBlockEntity.TEMPLATE_SLOT, written(helper, blueprint, new ItemStack(BuildCraftBlueprints.BLUEPRINT)));
		countWorks(helper, builder);
	}

	/** Items a save of the builder holds for its robot. */
	private static int held(GameTestHelper helper, BuilderBlockEntity builder) {
		CompoundTag tag = builder.saveWithoutMetadata(helper.getLevel().registryAccess());
		return TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag).read("robotItems", ItemStack.CODEC.listOf())
				.orElse(List.of()).stream().mapToInt(ItemStack::getCount).sum();
	}

	/** Saves the builder at {@link #BUILDER} and puts in its place a block entity loaded from the save. */
	private static BuilderBlockEntity reload(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BuilderBlockEntity saved = helper.getBlockEntity(BUILDER, BuilderBlockEntity.class);
		level.setBlockEntity(BlockEntity.loadStatic(saved.getBlockPos(), saved.getBlockState(), saved.saveWithFullMetadata(level.registryAccess()),
				level.registryAccess()));
		return helper.getBlockEntity(BUILDER, BuilderBlockEntity.class);
	}

	/** The builder's spot in the tests that place a build south of it. */
	private static final BlockPos BUILDER = new BlockPos(1, 2, 1);

	/**
	 * Keeps the builder's store full, 25 MJ every tick it is below that; returns the count of works,
	 * one each time the store is found empty (a work takes all 25 MJ; the 1 MJ loss never empties it).
	 */
	private static int[] countWorks(GameTestHelper helper, BuilderBlockEntity builder) {
		int[] works = new int[1];
		builder.buffer().setStored(BuilderBlockEntity.MJ_PER_STEP);
		helper.onEachTick(() -> {
			float stored = builder.buffer().stored();
			if (stored < BuilderBlockEntity.MJ_PER_STEP) {
				if (stored == 0) {
					works[0]++;
				}
				builder.buffer().setStored(BuilderBlockEntity.MJ_PER_STEP);
			}
		});
		return works;
	}

	/** A template of the given size, every cell "block", anchored one block north of its north-west corner. */
	private static Blueprint<Boolean> filled(int sizeX, int sizeY, int sizeZ) {
		Blueprint<Boolean> template = new Blueprint<>(Blueprint.Kind.TEMPLATE, sizeX, sizeY, sizeZ);
		for (int x = 0; x < sizeX; x++) {
			for (int y = 0; y < sizeY; y++) {
				for (int z = 0; z < sizeZ; z++) {
					template.set(x, y, z, true);
				}
			}
		}
		template.setAnchor(0, 0, -1);
		return template;
	}

	/** Stone under the whole test area, at y = 1. */
	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				helper.setBlock(new BlockPos(x, FLOOR_Y, z), Blocks.STONE);
			}
		}
	}

	/** A builder whose front looks west (no turn), with an empty store. */
	private static BuilderBlockEntity placeBuilder(GameTestHelper helper, BlockPos pos) {
		return placeBuilder(helper, pos, Direction.WEST);
	}

	/** A builder whose front looks {@code front}, with an empty store. */
	private static BuilderBlockEntity placeBuilder(GameTestHelper helper, BlockPos pos, Direction front) {
		helper.setBlock(pos, BuildCraftBlueprints.BUILDER.defaultBlockState().setValue(BuilderBlock.FACING, front));
		return helper.getBlockEntity(pos, BuilderBlockEntity.class);
	}

	/** A template of one "block" cell, anchored one block north of it: the cell lands one block south of the anchor. */
	private static Blueprint<Boolean> oneCellSouth() {
		Blueprint<Boolean> template = new Blueprint<>(Blueprint.Kind.TEMPLATE, 1, 1, 1);
		template.set(0, 0, 0, true);
		template.setAnchor(0, 0, -1);
		return template;
	}

	/** A template item written with {@code template}, stored under {@code name} in the world's store. */
	private static ItemStack template(GameTestHelper helper, Blueprint<Boolean> template, String name) {
		template.setName(name);
		return written(helper, template, new ItemStack(BuildCraftBlueprints.TEMPLATE));
	}

	/** {@code stack} written with the entry {@code blueprint} gets in the world's store. */
	private static ItemStack written(GameTestHelper helper, Blueprint<?> blueprint, ItemStack stack) {
		BlueprintStore store = BlueprintStore.get(helper.getLevel().getServer());
		int number = store.store(blueprint).orElseThrow();
		BlueprintItem.write(stack, number, store.get(number).orElseThrow().name());
		return stack;
	}

	/** The world cell of a position given in test coordinates. */
	private static Cell cell(GameTestHelper helper, BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		return new Cell(at.getX(), at.getY(), at.getZ());
	}

	/** Blocks of {@code block} above the floor of the test area. */
	private static int count(GameTestHelper helper, Block block) {
		int result = 0;
		for (int x = 0; x < SIZE; x++) {
			for (int y = FLOOR_Y + 1; y < SIZE; y++) {
				for (int z = 0; z < SIZE; z++) {
					if (helper.getBlockState(new BlockPos(x, y, z)).is(block)) {
						result++;
					}
				}
			}
		}
		return result;
	}
}
