package com.goodoldtimes.gametest;

import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Reactor;
import com.goodoldtimes.ic2.ReactorBlock;
import com.goodoldtimes.ic2.ReactorBlockEntity;
import com.goodoldtimes.ic2.ReactorMenu;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.reactor.ReactorGrid;
import com.goodoldtimes.ic2.reactor.ReactorHeat;
import com.goodoldtimes.ic2.reactor.ReactorPart;
import com.goodoldtimes.ic2.reactor.ReactorRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * In-world checks of the IndustrialCraft 2 reactor area. A BatBox stands beside the reactor, its
 * input face touching: every packet arrives whole.
 */
public class Ic2ReactorGameTests {
	/** The middle of the empty 8 × 8 × 8 structure, two blocks above its floor. */
	private static final BlockPos A = new BlockPos(3, 2, 3);
	/** East of {@link #A}: the BatBox. */
	private static final BlockPos B = A.east();
	private static final int TICKS = 10;
	/** Long enough for at least two reactor ticks, whatever the phase. */
	private static final int TWO_REACTOR_TICKS = 2 * ReactorRule.TICK_PERIOD + 5;

	/**
	 * A uranium cell alone pulses once per reactor tick: 10 EU per game tick go out, every game
	 * tick, and the cell has worn by one use per reactor tick.
	 */
	@GameTest(maxTicks = 100)
	public void reactorWithOneUraniumCellEmitsTenEuPerTick(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		EuStorageBlockEntity batBox = batBox(helper, B);
		reactor.setItem(0, new ItemStack(Ic2Reactor.URANIUM_CELL));
		int[] before = new int[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, reactor.output() == 10, "output " + reactor.output()))
				.thenExecute(() -> {
					before[0] = batBox.buffer().energy();
					check(helper, reactor.getItem(0).getDamageValue() == 1, "the cell has damage " + reactor.getItem(0).getDamageValue());
				})
				.thenExecuteAfter(TICKS, () -> check(helper, batBox.buffer().energy() - before[0] == 10 * TICKS,
						"the BatBox got " + (batBox.buffer().energy() - before[0]) + " EU in " + TICKS + " ticks"))
				.thenSucceed();
	}

	/** Under a redstone signal the uranium does not pulse: no output, no wear, no heat. */
	@GameTest(maxTicks = 100)
	public void reactorStopsUnderRedstone(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		EuStorageBlockEntity batBox = batBox(helper, B);
		helper.setBlock(A.above(), Blocks.REDSTONE_BLOCK);
		reactor.setItem(0, new ItemStack(Ic2Reactor.URANIUM_CELL));
		helper.runAfterDelay(TWO_REACTOR_TICKS, () -> {
			check(helper, reactor.output() == 0, "output " + reactor.output());
			check(helper, reactor.getItem(0).is(Ic2Reactor.URANIUM_CELL) && reactor.getItem(0).getDamageValue() == 0,
					"the cell is " + reactor.getItem(0) + " with damage " + reactor.getItem(0).getDamageValue());
			check(helper, reactor.heat() == 0, "heat " + reactor.heat());
			check(helper, batBox.buffer().energy() == 0, "the BatBox holds " + batBox.buffer().energy());
			helper.succeed();
		});
	}

	/** What is no reactor part is thrown out at the next reactor tick. */
	@GameTest(maxTicks = 100)
	public void reactorThrowsOutWhatIsNoPart(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		reactor.setItem(1, new ItemStack(Items.STONE));
		helper.runAfterDelay(TWO_REACTOR_TICKS, () -> {
			check(helper, reactor.getItem(1).isEmpty(), "slot 1 holds " + reactor.getItem(1));
			helper.assertItemEntityPresent(Items.STONE);
			helper.succeed();
		});
	}

	/**
	 * A chamber on the reactor makes the grid 4 columns wide: a part in the fourth column (slot 3)
	 * stays there, where a reactor alone would throw it out.
	 */
	@GameTest(maxTicks = 100)
	public void chamberWidensTheReactorGridByOneColumn(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		check(helper, reactor.size() == 3, "a reactor alone has size " + reactor.size());
		helper.setBlock(A.above(), Ic2Reactor.REACTOR_CHAMBER);
		check(helper, reactor.size() == 4, "with a chamber the size is " + reactor.size());
		reactor.setItem(3, new ItemStack(Ic2Reactor.REACTOR_PLATING));
		helper.runAfterDelay(TWO_REACTOR_TICKS, () -> {
			check(helper, reactor.getItem(3).is(Ic2Reactor.REACTOR_PLATING), "slot 3 holds " + reactor.getItem(3));
			helper.assertItemEntityNotPresent(Ic2Reactor.REACTOR_PLATING);
			helper.succeed();
		});
	}

	/** A chamber whose reactor goes pops off as its own item. */
	@GameTest
	public void chamberDropsWhenTheReactorIsRemoved(GameTestHelper helper) {
		reactor(helper, A);
		helper.setBlock(A.above(), Ic2Reactor.REACTOR_CHAMBER);
		helper.setBlock(A, Blocks.AIR);
		helper.succeedWhen(() -> {
			check(helper, helper.getBlockState(A.above()).isAir(), "the chamber is still there: " + helper.getBlockState(A.above()));
			helper.assertItemEntityPresent(Ic2Reactor.REACTOR_CHAMBER_ITEM);
		});
	}

	/** With no sink of its own, the reactor's output goes out through its chamber: a BatBox on the chamber gets 10 EU a tick. */
	@GameTest(maxTicks = 100)
	public void chamberSendsWhatTheReactorCouldNot(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		helper.setBlock(A.above(), Ic2Reactor.REACTOR_CHAMBER);
		EuStorageBlockEntity batBox = batBox(helper, A.above(2));
		reactor.setItem(0, new ItemStack(Ic2Reactor.URANIUM_CELL));
		int[] before = new int[1];
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, reactor.output() == 10, "output " + reactor.output()))
				.thenExecute(() -> before[0] = batBox.buffer().energy())
				.thenExecuteAfter(TICKS, () -> check(helper, batBox.buffer().energy() - before[0] == 10 * TICKS,
						"the BatBox got " + (batBox.buffer().energy() - before[0]) + " EU in " + TICKS + " ticks"))
				.thenSucceed();
	}

	/**
	 * The screen of a reactor alone has 3 columns of 6 rows before the player's 36 slots; a grid
	 * slot takes reactor parts and refuses anything else, and shift-clicking a block of dirt from
	 * the hotbar leaves the reactor empty.
	 */
	@GameTest
	public void reactorMenuRefusesItemsThatAreNotParts(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ReactorMenu menu = ReactorMenu.server(1, player.getInventory(), reactor);
		int grid = 3 * 6;
		check(helper, menu.slots.size() == grid + 36, "the menu has " + menu.slots.size() + " slots");
		Slot first = menu.getSlot(0);
		check(helper, !first.mayPlace(new ItemStack(Items.DIRT)), "a grid slot takes dirt");
		check(helper, !first.mayPlace(new ItemStack(Items.DIAMOND)), "a grid slot takes a diamond");
		check(helper, first.mayPlace(new ItemStack(Ic2Reactor.URANIUM_CELL)), "a grid slot refuses a uranium cell");
		check(helper, first.mayPlace(new ItemStack(Items.ICE)), "a grid slot refuses ice");
		check(helper, first.mayPlace(new ItemStack(Items.WATER_BUCKET)), "a grid slot refuses a water bucket");
		player.getInventory().setItem(0, new ItemStack(Items.DIRT));
		int hotbarFirst = grid + 27;
		menu.quickMoveStack(player, hotbarFirst);
		check(helper, player.getInventory().getItem(0).is(Items.DIRT), "the dirt left the hotbar");
		for (int slot = 0; slot < ReactorBlockEntity.SLOTS; slot++) {
			check(helper, reactor.getItem(slot).isEmpty(), "reactor slot " + slot + " holds " + reactor.getItem(slot));
		}
		helper.succeed();
	}

	/**
	 * Every reactor part is the item {@link Ic2Reactor#itemOf} gives, and that item's stack reads
	 * back as the part; the parts that wear stack to 1 with 10000 damage at most, the others carry
	 * no damage.
	 */
	@GameTest
	public void everyPartReadsBackFromItsItem(GameTestHelper helper) {
		for (ReactorPart part : ReactorPart.values()) {
			ItemStack stack = new ItemStack(Ic2Reactor.itemOf(part));
			check(helper, Ic2Reactor.partOf(stack) == part, part + " reads back as " + Ic2Reactor.partOf(stack));
			if (part.wears()) {
				check(helper, stack.getMaxDamage() == 10000 && stack.getMaxStackSize() == 1,
						part + " has max damage " + stack.getMaxDamage() + " and stacks to " + stack.getMaxStackSize());
			} else {
				check(helper, !stack.isDamageableItem(), part + " takes damage");
			}
		}
		check(helper, Ic2Reactor.partOf(ItemStack.EMPTY) == null, "an empty stack is a part");
		check(helper, Ic2Reactor.partOf(new ItemStack(Items.STONE)) == null, "stone is a part");
		helper.succeed();
	}

	/** On a reactor of size 3, slot 8 (row 0, column 8) stands for slot 2, the last column in use of that row. */
	@GameTest
	public void slotBeyondTheSizeReachesTheLastColumn(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		reactor.setItem(8, new ItemStack(Ic2Reactor.REACTOR_PLATING));
		check(helper, reactor.getItem(2).is(Ic2Reactor.REACTOR_PLATING), "slot 2 holds " + reactor.getItem(2));
		check(helper, reactor.getItem(8).is(Ic2Reactor.REACTOR_PLATING), "slot 8 reads " + reactor.getItem(8));
		check(helper, reactor.removeItemNoUpdate(8).is(Ic2Reactor.REACTOR_PLATING) && reactor.getItem(2).isEmpty(),
				"taking slot 8 left slot 2 with " + reactor.getItem(2));
		helper.succeed();
	}

	/** Heat and output are saved and read back. */
	@GameTest
	public void reactorSavesHeatAndOutput(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		CompoundTag tag = reactor.saveWithoutMetadata(helper.getLevel().registryAccess());
		tag.putInt("heat", 70000);
		tag.putInt("output", 30);
		reactor.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		check(helper, reactor.heat() == 70000 && reactor.output() == 30, "loaded heat " + reactor.heat() + ", output " + reactor.output());
		CompoundTag saved = reactor.saveWithoutMetadata(helper.getLevel().registryAccess());
		check(helper, saved.getIntOr("heat", -1) == 70000 && saved.getIntOr("output", -1) == 30, "saved " + saved);
		// The block stays until the batch ends: at this heat its next reactor tick would blow up among the other tests.
		reactor.setHeat(0);
		helper.succeed();
	}

	/**
	 * A reactor alone (maximum heat 10000) at 7600 heat sits at a ratio near 0.76, past radiation
	 * (0.7) and below the random fire (0.85): the pig beside it takes radiation damage. Stone keeps
	 * the pig in its place: an IC2 blast of a test in a structure nearby could push it, without hurting
	 * it, out of the radiation's reach of 3 blocks before the first reactor tick.
	 */
	@GameTest(maxTicks = 100)
	public void hotReactorHurtsTheMobBesideIt(GameTestHelper helper) {
		ReactorBlockEntity reactor = reactor(helper, A);
		reactor.setHeat(7600);
		for (Direction side : Direction.values()) {
			if (side != Direction.WEST) {
				helper.setBlock(A.east().relative(side), Blocks.STONE);
			}
		}
		Pig pig = helper.spawn(EntityTypes.PIG, A.east());
		helper.succeedWhen(() -> {
			check(helper, pig.getHealth() < pig.getMaxHealth(), "the pig has " + pig.getHealth() + " of " + pig.getMaxHealth()
					+ " · pig at " + pig.position() + " · pig removed " + pig.isRemoved() + " · reactor heat " + reactor.heat()
					+ " · reactor removed " + reactor.isRemoved() + " · block at reactor " + helper.getBlockState(A)
					+ " · last damage " + pig.getLastDamageSource());
			check(helper, pig.getLastDamageSource() != null && pig.getLastDamageSource().is(Ic2Reactor.RADIATION),
					"the pig was hurt by " + pig.getLastDamageSource());
		});
	}

	/**
	 * The bands (0 none, 1 below 40, 2 below 80, 3 from 80), then in the world: one uranium cell
	 * (10 EU) sets level 1, a second one beside it (40 EU) level 2, a square of four (120 EU) level
	 * 3, and a redstone signal (no output) level 0.
	 */
	@GameTest(maxTicks = 300)
	public void reactorOutputLevelFollowsTheOutputBands(GameTestHelper helper) {
		int[][] bands = {{0, 0}, {1, 1}, {39, 1}, {40, 2}, {79, 2}, {80, 3}, {2400, 3}};
		for (int[] band : bands) {
			check(helper, ReactorBlock.outputLevel(band[0]) == band[1], "output " + band[0] + " has level " + ReactorBlock.outputLevel(band[0]));
		}
		ReactorBlockEntity reactor = reactor(helper, A);
		reactor.setItem(0, new ItemStack(Ic2Reactor.URANIUM_CELL));
		helper.startSequence()
				.thenWaitUntil(() -> checkLevel(helper, reactor, 10, 1))
				.thenExecute(() -> reactor.setItem(1, new ItemStack(Ic2Reactor.URANIUM_CELL)))
				.thenWaitUntil(() -> checkLevel(helper, reactor, 40, 2))
				.thenExecute(() -> {
					reactor.setItem(9, new ItemStack(Ic2Reactor.URANIUM_CELL));
					reactor.setItem(10, new ItemStack(Ic2Reactor.URANIUM_CELL));
				})
				.thenWaitUntil(() -> checkLevel(helper, reactor, 120, 3))
				.thenExecute(() -> helper.setBlock(A.above(), Blocks.REDSTONE_BLOCK))
				.thenWaitUntil(() -> checkLevel(helper, reactor, 0, 0))
				.thenSucceed();
	}

	private static void checkLevel(GameTestHelper helper, ReactorBlockEntity reactor, int output, int level) {
		int shown = helper.getBlockState(A).getValue(ReactorBlock.OUTPUT_LEVEL);
		check(helper, reactor.output() == output && shown == level, "output " + reactor.output() + ", level " + shown);
	}

	/**
	 * At 6000 heat (ratio 0.6, past 0.5) every reactor tick draws a block within 2 and removes it if
	 * it is water. Around the reactor, every other block of the 5 × 5 × 5 cube is a water source and
	 * the rest glass, inside a glass shell: no water can flow, so a removed source stays gone.
	 */
	@GameTest(maxTicks = 400)
	public void hotReactorEvaporatesWater(GameTestHelper helper) {
		BlockPos centre = new BlockPos(3, 3, 3);
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-3, -3, -3), centre.offset(3, 3, 3))) {
			helper.setBlock(pos, Blocks.GLASS);
		}
		int sources = 0;
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-2, -2, -2), centre.offset(2, 2, 2))) {
			if (Math.floorMod(pos.getX() + pos.getY() + pos.getZ() - 9, 2) == 1) {
				helper.setBlock(pos, Blocks.WATER);
				sources++;
			}
		}
		ReactorBlockEntity reactor = reactor(helper, centre);
		reactor.setHeat(6000);
		int placed = sources;
		helper.succeedWhen(() -> {
			int left = waterSources(helper, centre);
			check(helper, left < placed, left + " of " + placed + " water sources left");
		});
	}

	/** Meltdown power: 10, plus 3 per uranium cell, less 1 per plating, at most 45. */
	@GameTest
	public void meltdownPowerFollowsTheCellsAndPlatings(GameTestHelper helper) {
		checkPower(helper, grid(1, 0), 13.0F);
		checkPower(helper, grid(12, 0), 45.0F);
		checkPower(helper, grid(3, 4), 15.0F);
		helper.succeed();
	}

	/**
	 * A reactor with one uranium cell at its maximum heat, closed in a box of obsidian that the
	 * power-13 explosion cannot break: after its next reactor tick the reactor block is gone and
	 * the box still stands.
	 */
	@GameTest(maxTicks = 100)
	public void reactorAtFullHeatIsReplacedByAnExplosion(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(A.offset(-1, -1, -1), A.offset(1, 1, 1))) {
			helper.setBlock(pos, Blocks.OBSIDIAN);
		}
		ReactorBlockEntity reactor = reactor(helper, A);
		reactor.setItem(0, new ItemStack(Ic2Reactor.URANIUM_CELL));
		reactor.setHeat(ReactorHeat.maxHeat(ReactorRule.MIN_SIZE, 0) + 10);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.AIR, A);
			helper.assertBlockPresent(Blocks.OBSIDIAN, A.above());
			helper.assertBlockPresent(Blocks.OBSIDIAN, A.east());
		});
	}

	/** A grid with {@code cells} uranium cells and then {@code platings} platings, row by row. */
	private static ReactorGrid grid(int cells, int platings) {
		ReactorGrid grid = new ReactorGrid();
		for (int n = 0; n < cells + platings; n++) {
			grid.set(n % ReactorGrid.COLUMNS, n / ReactorGrid.COLUMNS, ReactorGrid.Cell.of(n < cells ? ReactorPart.URANIUM_CELL : ReactorPart.REACTOR_PLATING));
		}
		return grid;
	}

	private static void checkPower(GameTestHelper helper, ReactorGrid grid, float expected) {
		float power = ReactorBlockEntity.meltdownPower(grid);
		check(helper, power == expected, "power " + power + ", expected " + expected);
	}

	private static int waterSources(GameTestHelper helper, BlockPos centre) {
		int n = 0;
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-2, -2, -2), centre.offset(2, 2, 2))) {
			if (helper.getBlockState(pos).is(Blocks.WATER)) {
				n++;
			}
		}
		return n;
	}

	private static ReactorBlockEntity reactor(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Ic2Reactor.NUCLEAR_REACTOR);
		return helper.getBlockEntity(pos, ReactorBlockEntity.class);
	}

	/** An empty BatBox whose output faces up: every other face takes energy in. */
	private static EuStorageBlockEntity batBox(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.UP));
		return helper.getBlockEntity(pos, EuStorageBlockEntity.class);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
