package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.ForestryFarmKit.check;
import static com.goodoldtimes.gametest.ForestryFarmKit.count;
import static com.goodoldtimes.gametest.ForestryFarmKit.place;
import static com.goodoldtimes.gametest.ForestryFarmKit.reload;

import java.util.Objects;

import com.goodoldtimes.forestry.ForesterBlockEntity;
import com.goodoldtimes.forestry.ForesterMenu;
import com.goodoldtimes.forestry.ForestryMills;
import com.goodoldtimes.forestry.ForestrySoil;
import com.goodoldtimes.forestry.MillBlockEntity;
import com.goodoldtimes.forestry.cultivation.MillRule;
import com.goodoldtimes.ic2.Ic2Resources;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * In-world checks of Forestry's three mills: the forester, the rainmaker and the tree tap. A mill
 * reaches ten blocks around it, past the test's own structure, so the tests where one fires keep
 * {@link #APART} from their neighbours.
 */
public final class ForestryMillGameTests {
	private static final BlockPos MACHINE = new BlockPos(7, 2, 0);
	/** Three cells of the mills' areas, in the order a search meets them. */
	private static final BlockPos EDGE = new BlockPos(0, 2, 7);
	/** These two have room for a tree between the walls of the test, but their leaves touch. */
	private static final BlockPos FIRST = new BlockPos(2, 2, 2);
	private static final BlockPos SECOND = new BlockPos(5, 2, 5);
	/** The padding of a test where a mill fires. */
	private static final int APART = 16;
	/** MJ of one work step of a mill that uses energy: it arms once and has none left. */
	private static final float ONE_STEP = 200.0F;
	/** Ticks from the arming to the firing, the tick of the arming counted. */
	private static final int FORESTER_TICKS = 303;
	/** A tick more or less, for the order in which the test and the mill run within one. */
	private static final int TOLERANCE = 1;
	/** Longer than any mill turns. */
	private static final int LONGEST_TURN = 400;

	@GameTest
	public void millSavesChargeProgressStageAndSpeed(GameTestHelper helper) {
		ForesterBlockEntity mill = place(helper, MACHINE, ForestryMills.FORESTER, ForesterBlockEntity.class);
		turnTo(mill, 3);
		MillRule.Saved turning = mill.mill().save();
		check(helper, turning.progress() > 0.5F && turning.stage() == 2, "the turn is " + turning);
		MillRule.Saved loaded = reload(helper, MACHINE, ForesterBlockEntity.class).mill().save();
		check(helper, loaded.equals(turning), loaded + " after " + turning);
		helper.succeed();
	}

	/** In the game's own ticks, read by the charge: full until the tick before, 0 on the tick it fires. */
	@GameTest(maxTicks = LONGEST_TURN, padding = APART)
	public void foresterFiresThreeHundredAndThreeTicksAfterArming(GameTestHelper helper) {
		ForesterBlockEntity mill = forester(helper, 1);
		mill.mj().setStored(ONE_STEP);
		checkFiresAfter(helper, mill, FORESTER_TICKS);
	}

	@GameTest(skyAccess = true, padding = APART)
	public void foresterGrowsASaplingAndUsesOneCatalyst(GameTestHelper helper) {
		ForesterBlockEntity mill = forester(helper, 3);
		plant(helper, FIRST, Blocks.DIRT, Blocks.BIRCH_SAPLING);
		turn(helper, mill);
		helper.assertBlockPresent(Blocks.BIRCH_LOG, FIRST);
		checkCatalyst(helper, mill, 2);
		helper.succeed();
	}

	/** Neither the two azaleas, which the game's sapling tag holds, nor a propagule still hanging from its tree. */
	@GameTest(skyAccess = true, padding = APART)
	public void foresterLeavesAnAzaleaAlone(GameTestHelper helper) {
		ForesterBlockEntity mill = forester(helper, 3);
		plant(helper, FIRST, Blocks.DIRT, Blocks.AZALEA);
		plant(helper, SECOND, Blocks.DIRT, Blocks.FLOWERING_AZALEA);
		helper.setBlock(EDGE.above(), Blocks.MANGROVE_LEAVES);
		helper.setBlock(EDGE, Blocks.MANGROVE_PROPAGULE.defaultBlockState().setValue(MangrovePropaguleBlock.HANGING, true));
		turn(helper, mill);
		helper.assertBlockPresent(Blocks.AZALEA, FIRST);
		helper.assertBlockPresent(Blocks.FLOWERING_AZALEA, SECOND);
		helper.assertBlockPresent(Blocks.MANGROVE_PROPAGULE, EDGE);
		checkCatalyst(helper, mill, 3);
		helper.succeed();
	}

	/** What the server sends replaces a turn the client ran ahead, whatever it got to. */
	@GameTest
	public void clientTurnIsOverwrittenByTheServersTag(GameTestHelper helper) {
		ForesterBlockEntity server = forester(helper, 0);
		turnTo(server, 3);
		ForesterBlockEntity client = new ForesterBlockEntity(server.getBlockPos(), server.getBlockState());
		client.mill().arm(0.025F);
		while (client.charge() < 5) {
			client.mill().update();
		}
		client.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
				server.getUpdateTag(helper.getLevel().registryAccess())));
		check(helper, client.mill().save().equals(server.mill().save()), client.mill().save() + " and not " + server.mill().save());
		check(helper, client.charge() == 3 && client.progress() == server.progress() && client.speed() == 0.02F,
				"charge " + client.charge() + ", progress " + client.progress() + ", speed " + client.speed());
		helper.succeed();
	}

	/** One firing each, one catalyst each. */
	@GameTest(skyAccess = true, padding = APART)
	public void foresterGrowsWheatAndBothTreeGermlings(GameTestHelper helper) {
		ForesterBlockEntity mill = forester(helper, 4);
		plant(helper, EDGE, Blocks.FARMLAND, Blocks.WHEAT);
		plant(helper, FIRST, ForestrySoil.HUMUS, ForestrySoil.SAPLING_GERMLING);
		turn(helper, mill);
		helper.assertBlockProperty(EDGE, CropBlock.AGE, CropBlock.MAX_AGE);
		helper.assertBlockPresent(ForestrySoil.SAPLING_GERMLING, FIRST);
		checkCatalyst(helper, mill, 3);
		turn(helper, mill);
		helper.assertBlockPresent(Blocks.OAK_LOG, FIRST);
		checkCatalyst(helper, mill, 2);

		// the leaves of the first tree would stop the second
		for (BlockPos pos : BlockPos.betweenClosed(FIRST.offset(-2, 0, -2), FIRST.offset(2, 6, 2))) {
			helper.setBlock(pos, Blocks.AIR);
		}
		plant(helper, SECOND, ForestrySoil.HUMUS, ForestrySoil.RUBBER_GERMLING);
		turn(helper, mill);
		helper.assertBlockPresent(Ic2Resources.RUBBER_WOOD, SECOND);
		checkCatalyst(helper, mill, 1);
		helper.succeed();
	}

	@GameTest(skyAccess = true, padding = APART)
	public void foresterSkipsTheMushroomGermlingAndTheRubberSaplingOfIc2(GameTestHelper helper) {
		ForesterBlockEntity mill = forester(helper, 3);
		plant(helper, FIRST, Blocks.MYCELIUM, ForestrySoil.MUSHROOM_GERMLING);
		plant(helper, SECOND, Blocks.DIRT, Ic2Resources.RUBBER_SAPLING);
		turn(helper, mill);
		helper.assertBlockPresent(ForestrySoil.MUSHROOM_GERMLING, FIRST);
		helper.assertBlockPresent(Ic2Resources.RUBBER_SAPLING, SECOND);
		checkCatalyst(helper, mill, 3);
		helper.succeed();
	}

	/** Two work steps, 200 MJ each, and the mill stays at rest. */
	@GameTest
	public void foresterWithoutCatalystStillDrainsEnergy(GameTestHelper helper) {
		ForesterBlockEntity mill = forester(helper, 0);
		// takes the loss of the store that is due now
		run(helper, mill, 1);
		mill.mj().setStored(500.0F);
		run(helper, mill, 1);
		check(helper, mill.mj().stored() == 300.0F, "MJ " + mill.mj().stored() + " after one step");
		run(helper, mill, 2);
		check(helper, mill.mj().stored() == 100.0F, "MJ " + mill.mj().stored() + " after the second");
		check(helper, mill.charge() == 0, "armed at charge " + mill.charge());
		helper.succeed();
	}

	/** Wheat planted behind the search, after the first firing, is what a search that started again would grow. */
	@GameTest(skyAccess = true, padding = APART)
	public void foresterSearchGoesOnAfterReload(GameTestHelper helper) {
		ForesterBlockEntity mill = forester(helper, 2);
		plant(helper, FIRST, Blocks.DIRT, Blocks.BIRCH_SAPLING);
		plant(helper, SECOND, Blocks.DIRT, Blocks.BIRCH_SAPLING);
		turn(helper, mill);
		helper.assertBlockPresent(Blocks.BIRCH_LOG, FIRST);
		helper.assertBlockPresent(Blocks.BIRCH_SAPLING, SECOND);
		checkCatalyst(helper, mill, 1);

		plant(helper, EDGE, Blocks.FARMLAND, Blocks.WHEAT);
		ForesterBlockEntity loaded = reload(helper, MACHINE, ForesterBlockEntity.class);
		turn(helper, loaded);
		helper.assertBlockPresent(Blocks.BIRCH_LOG, SECOND);
		helper.assertBlockProperty(EDGE, CropBlock.AGE, 0);
		checkCatalyst(helper, loaded, 0);
		helper.succeed();
	}

	@GameTest
	public void pipeInsertsOnlyCatalyst(GameTestHelper helper) {
		ForesterBlockEntity mill = forester(helper, 1);
		for (Direction side : Direction.values()) {
			check(helper, inserted(helper, mill, side, ForestryMills.CATALYST) == 1, "refused catalyst on " + side);
			for (Item other : new Item[] {Items.BONE_MEAL, Items.OAK_SAPLING, ForestryMills.IODINE_CHARGE}) {
				check(helper, inserted(helper, mill, side, other) == 0, "took " + other + " on " + side);
			}
			try (Transaction transaction = Transaction.openOuter()) {
				check(helper, slots(helper, mill, side).extract(ItemVariant.of(ForestryMills.CATALYST), 1, transaction) == 0,
						"gave the catalyst on " + side);
			}
		}
		helper.succeed();
	}

	/** One slot above the player's 36, opened by a click under the block's own name. */
	@GameTest
	public void foresterMenuHasOneSlot(GameTestHelper helper) {
		ForesterBlockEntity mill = forester(helper, 5);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			helper.useBlock(MACHINE, player);
			check(helper, player.containerMenu instanceof ForesterMenu, "the click opened " + player.containerMenu);
			Slot slot = player.containerMenu.getSlot(0);
			check(helper, player.containerMenu.slots.size() == 1 + 36, player.containerMenu.slots.size() + " slots");
			check(helper, slot.x == 50 && slot.y == 36, "the slot is at " + slot.x + ", " + slot.y);
			check(helper, slot.getItem().is(ForestryMills.CATALYST) && slot.getItem().getCount() == 5, "the slot holds " + slot.getItem());
			check(helper, ForesterMenu.client(0, player.getInventory()).slots.size() == 1 + 36, "the client has other slots");
			check(helper, mill.getDisplayName().equals(ForestryMills.FORESTER.getName()), "the title is " + mill.getDisplayName());
			player.closeContainer();
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	private static ForesterBlockEntity forester(GameTestHelper helper, int catalyst) {
		ForesterBlockEntity mill = place(helper, MACHINE, ForestryMills.FORESTER, ForesterBlockEntity.class);
		mill.setItem(0, new ItemStack(ForestryMills.CATALYST, catalyst));
		return mill;
	}

	private static void checkCatalyst(GameTestHelper helper, ForesterBlockEntity mill, int expected) {
		check(helper, count(mill, ForestryMills.CATALYST) == expected, count(mill, ForestryMills.CATALYST) + " catalyst left");
	}

	private static void plant(GameTestHelper helper, BlockPos pos, Block ground, Block plant) {
		helper.setBlock(pos.below(), ground);
		helper.setBlock(pos, plant);
	}

	private static Storage<ItemVariant> slots(GameTestHelper helper, MillBlockEntity mill, Direction side) {
		return Objects.requireNonNull(ItemStorage.SIDED.find(helper.getLevel(), mill.getBlockPos(), side));
	}

	/** 1 when the mill would take the item from a pipe on that side, else 0. */
	private static long inserted(GameTestHelper helper, MillBlockEntity mill, Direction side, Item item) {
		try (Transaction transaction = Transaction.openOuter()) {
			return slots(helper, mill, side).insert(ItemVariant.of(item), 1, transaction);
		}
	}

	/** Turns the mill's rule alone to this charge, at a speed no forester has. */
	private static void turnTo(MillBlockEntity mill, int charge) {
		mill.mill().arm(0.02F);
		while (mill.charge() < charge) {
			mill.mill().update();
		}
	}

	/** Runs the mill's own ticker this many times within one game tick. */
	private static void run(GameTestHelper helper, MillBlockEntity mill, int ticks) {
		BlockState state = mill.getBlockState();
		@SuppressWarnings("unchecked")
		BlockEntityTicker<BlockEntity> ticker = (BlockEntityTicker<BlockEntity>) Objects
				.requireNonNull(state.getTicker(helper.getLevel(), mill.getType()));
		for (int tick = 0; tick < ticks; tick++) {
			ticker.tick(helper.getLevel(), mill.getBlockPos(), state, mill);
		}
	}

	/** Gives the mill one work step's MJ and runs it, within one game tick, until it has fired. */
	private static void turn(GameTestHelper helper, MillBlockEntity mill) {
		mill.mj().setStored(ONE_STEP);
		run(helper, mill, 1);
		check(helper, mill.charge() > 0, "the mill was not armed");
		for (int tick = 0; tick < LONGEST_TURN && mill.charge() > 0; tick++) {
			run(helper, mill, 1);
		}
		check(helper, mill.charge() == 0, "the mill never fired");
	}

	/** Succeeds when the mill, about to be armed, fires on its tick {@code expected}; it must have been at full charge until then. */
	private static void checkFiresAfter(GameTestHelper helper, MillBlockEntity mill, int expected) {
		long[] armed = {-1};
		int[] before = {0};
		helper.onEachTick(() -> {
			int charge = mill.charge();
			if (charge > 0 && armed[0] < 0) {
				armed[0] = helper.getTick();
			} else if (charge == 0 && armed[0] >= 0) {
				long ticks = helper.getTick() - armed[0] + 1;
				check(helper, before[0] == MillRule.FULL_CHARGE, "fired from charge " + before[0]);
				check(helper, Math.abs(ticks - expected) <= TOLERANCE, "fired after " + ticks + " ticks");
				helper.succeed();
			}
			before[0] = charge;
		});
	}
}
