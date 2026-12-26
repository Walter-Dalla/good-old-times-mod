package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.redpower.DiskDriveBlockEntity;
import com.goodoldtimes.redpower.MachineBlock;
import com.goodoldtimes.redpower.MachineBlockEntity;
import com.goodoldtimes.redpower.MachineBlockEntity.Flag;
import com.goodoldtimes.redpower.MachineKind;
import com.goodoldtimes.redpower.MachineMenu;
import com.goodoldtimes.redpower.RedPowerDisks;
import com.goodoldtimes.redpower.RedPowerHandTools;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.wiring.WireKind;
import com.goodoldtimes.wirelessredstone.WirelessEntities;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/** The machines of RedPower 2 that act on the world by the work face: the deployer, the igniter and the assembler. */
public final class RedPowerDeployerGameTests {
	/** The machine; the redstone goes under it, or over it when it acts downward. */
	private static final BlockPos POS = new BlockPos(3, 4, 3);
	private static final BlockPos FRONT = POS.east();

	private static MachineBlockEntity machine(GameTestHelper helper) {
		return helper.getBlockEntity(POS, MachineBlockEntity.class);
	}

	/** A machine at rest that acts towards {@code work}. */
	private static MachineBlockEntity place(GameTestHelper helper, MachineKind kind, Direction work) {
		helper.setBlock(POS, kind.block().defaultBlockState().setValue(MachineBlock.FACING, work.getOpposite()));
		return machine(helper);
	}

	private static MachineBlockEntity deployer(GameTestHelper helper, Direction work, Item... items) {
		MachineBlockEntity machine = place(helper, MachineKind.DEPLOYER, work);
		for (int slot = 0; slot < items.length; slot++) {
			machine.inventory().setItem(slot, new ItemStack(items[slot]));
		}
		return machine;
	}

	private static void redstone(GameTestHelper helper, boolean on) {
		BlockPos at = machine(helper).workFace() == Direction.DOWN ? POS.above() : POS.below();
		helper.setBlock(at, on ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
	}

	private static void assertHolds(GameTestHelper helper, int slot, Item item, int count) {
		ItemStack stack = machine(helper).inventory().getItem(slot);
		helper.assertValueEqual(stack.getItem(), item, "item of slot " + slot);
		helper.assertValueEqual(stack.getCount(), count, "count of slot " + slot);
	}

	/** One use for each time the redstone comes on, five ticks of rest after it goes off. */
	@GameTest(maxTicks = 60)
	public void deployerPlacesABlock(GameTestHelper helper) {
		MachineBlockEntity machine = deployer(helper, Direction.EAST);
		machine.inventory().setItem(4, new ItemStack(Items.COBBLESTONE, 3));
		helper.setBlock(FRONT.below(), Blocks.STONE);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.COBBLESTONE, FRONT);
		assertHolds(helper, 4, Items.COBBLESTONE, 2);
		helper.assertTrue(machine.is(Flag.ACTIVE), "active while the redstone is on");
		helper.setBlock(FRONT, Blocks.AIR);
		redstone(helper, false);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.AIR, FRONT);
		redstone(helper, false);
		helper.runAfterDelay(8, () -> {
			helper.assertFalse(machine.is(Flag.ACTIVE), "active long after the redstone went off");
			redstone(helper, true);
			helper.assertBlockPresent(Blocks.COBBLESTONE, FRONT);
			assertHolds(helper, 4, Items.COBBLESTONE, 1);
			helper.succeed();
		});
	}

	/** Over air the block falls one cell short; over a liquid it stays in front. */
	@GameTest
	public void deployerPlacesABlockByWhatIsBelow(GameTestHelper helper) {
		deployer(helper, Direction.EAST, Items.COBBLESTONE);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.AIR, FRONT);
		helper.assertBlockPresent(Blocks.COBBLESTONE, FRONT.below());
		redstone(helper, false);
		helper.setBlock(POS, Blocks.AIR);
		helper.setBlock(FRONT.below(), Blocks.LAVA);
		deployer(helper, Direction.EAST, Items.COBBLESTONE);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.COBBLESTONE, FRONT);
		helper.assertBlockPresent(Blocks.LAVA, FRONT.below());
		helper.succeed();
	}

	/** The seed goes to the farmland; the food before it, which a player would only begin to eat, is passed over. */
	@GameTest
	public void deployerPlantsASeed(GameTestHelper helper) {
		deployer(helper, Direction.EAST, Items.BREAD, Items.WHEAT_SEEDS, Items.WHEAT_SEEDS);
		helper.setBlock(FRONT.below(), Blocks.FARMLAND);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.WHEAT, FRONT);
		assertHolds(helper, 0, Items.BREAD, 1);
		assertHolds(helper, 1, Items.AIR, 0);
		assertHolds(helper, 2, Items.WHEAT_SEEDS, 1);
		helper.succeed();
	}

	/** A disk goes into an empty drive in front, and stays in the machine when the drive has one. */
	@GameTest
	public void deployerPutsADiskInADrive(GameTestHelper helper) {
		deployer(helper, Direction.EAST, RedPowerDisks.FLOPPY_DISK, RedPowerDisks.FORTH_BOOT_DISK);
		helper.setBlock(FRONT, RedPowerDisks.DISK_DRIVE);
		DiskDriveBlockEntity drive = helper.getBlockEntity(FRONT, DiskDriveBlockEntity.class);
		redstone(helper, true);
		helper.assertTrue(drive.getItem(0).is(RedPowerDisks.FLOPPY_DISK), "the drive has " + drive.getItem(0));
		assertHolds(helper, 0, Items.AIR, 0);
		redstone(helper, false);
		helper.runAfterDelay(8, () -> {
			redstone(helper, true);
			helper.assertTrue(drive.getItem(0).is(RedPowerDisks.FLOPPY_DISK), "the drive has now " + drive.getItem(0));
			assertHolds(helper, 1, RedPowerDisks.FORTH_BOOT_DISK, 1);
			helper.succeed();
		});
	}

	@GameTest
	public void deployerEmptiesABucketAndKeepsTheBucket(GameTestHelper helper) {
		deployer(helper, Direction.EAST, Items.LAVA_BUCKET);
		// The bucket needs something to be emptied against.
		helper.setBlock(FRONT.east(), Blocks.STONE);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.LAVA, FRONT);
		assertHolds(helper, 0, Items.BUCKET, 1);
		helper.succeed();
	}

	/** Facing down a full bucket needs nothing to be emptied against, and an empty one takes what is in front. */
	@GameTest
	public void deployerUsesABucketDownward(GameTestHelper helper) {
		deployer(helper, Direction.DOWN, Items.LAVA_BUCKET);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.LAVA, POS.below());
		assertHolds(helper, 0, Items.BUCKET, 1);
		redstone(helper, false);
		helper.setBlock(POS, Blocks.AIR);
		MachineBlockEntity machine = deployer(helper, Direction.DOWN);
		machine.inventory().setItem(0, new ItemStack(Items.BUCKET, 3));
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.AIR, POS.below());
		assertHolds(helper, 0, Items.BUCKET, 2);
		assertHolds(helper, 1, Items.LAVA_BUCKET, 1);
		helper.succeed();
	}

	@GameTest
	public void deployerShearsASheep(GameTestHelper helper) {
		deployer(helper, Direction.EAST, Items.SHEARS);
		helper.setBlock(FRONT.below(), Blocks.STONE);
		Sheep sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, FRONT);
		redstone(helper, true);
		helper.assertTrue(sheep.isSheared(), "the sheep was not sheared");
		helper.assertValueEqual(machine(helper).inventory().getItem(0).getDamageValue(), 1, "wear of the shears");
		helper.succeed();
	}

	/** The lodestone is in the tag by a data file of these tests: the mod's own tag is empty. */
	@GameTest
	public void deployerSkipsATaggedItem(GameTestHelper helper) {
		deployer(helper, Direction.EAST, Items.LODESTONE, Items.COBBLESTONE);
		helper.setBlock(FRONT.below(), Blocks.STONE);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.COBBLESTONE, FRONT);
		assertHolds(helper, 0, Items.LODESTONE, 1);
		assertHolds(helper, 1, Items.AIR, 0);
		helper.succeed();
	}

	/** Gives a diamond to who touches it and then fails. */
	private static final class Faulty extends Pig {
		private final List<Player> touchedBy = new ArrayList<>();

		private Faulty(ServerLevel level) {
			super(EntityTypes.PIG, level);
		}

		@Override
		public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
			touchedBy.add(player);
			player.getInventory().add(new ItemStack(Items.DIAMOND));
			throw new IllegalStateException("a creature that fails when touched, made by a test");
		}
	}

	/** The next stack has its turn, and nothing stays with the player who used the items. */
	@GameTest
	public void deployerHandIsEmptyAfterAUseThatThrows(GameTestHelper helper) {
		deployer(helper, Direction.EAST, Items.STICK, Items.BONE);
		helper.setBlock(FRONT.below(), Blocks.STONE);
		Faulty faulty = new Faulty(helper.getLevel());
		faulty.setNoAi(true);
		faulty.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(FRONT)));
		helper.getLevel().addFreshEntity(faulty);
		redstone(helper, true);
		helper.assertValueEqual(faulty.touchedBy.size(), 2, "uses that failed");
		helper.assertTrue(faulty.touchedBy.getFirst().getInventory().isEmpty(), "the player still holds something");
		assertHolds(helper, 0, Items.STICK, 1);
		assertHolds(helper, 1, Items.BONE, 1);
		assertHolds(helper, 2, Items.DIAMOND, 2);
		faulty.discard();
		helper.succeed();
	}

	/** A block of redstone put in front of another deployer sets it off in the middle of the first one's use. */
	@GameTest
	public void deployersInARowKeepTheirItemsApart(GameTestHelper helper) {
		MachineBlockEntity first = deployer(helper, Direction.EAST, Items.REDSTONE_BLOCK, Items.STICK);
		helper.setBlock(FRONT.below(), Blocks.STONE);
		BlockPos other = FRONT.east();
		helper.setBlock(other, MachineKind.DEPLOYER.block().defaultBlockState().setValue(MachineBlock.FACING, Direction.WEST));
		MachineBlockEntity second = helper.getBlockEntity(other, MachineBlockEntity.class);
		second.inventory().setItem(0, new ItemStack(Items.COBBLESTONE));
		helper.setBlock(other.east().below(), Blocks.STONE);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.REDSTONE_BLOCK, FRONT);
		helper.assertBlockPresent(Blocks.COBBLESTONE, other.east());
		helper.assertTrue(first.inventory().getItem(0).isEmpty(), "the first kept the block it placed");
		helper.assertTrue(first.inventory().getItem(1).is(Items.STICK), "the first lost its stick");
		helper.assertTrue(second.inventory().isEmpty(), "the second holds something");
		helper.succeed();
	}

	@GameTest(maxTicks = 80)
	public void igniterLightsAndPutsOut(GameTestHelper helper) {
		MachineBlockEntity igniter = place(helper, MachineKind.IGNITER, Direction.EAST);
		helper.setBlock(FRONT.below(), Blocks.STONE);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.FIRE, FRONT);
		helper.assertTrue(igniter.is(Flag.ACTIVE), "active with the redstone on");
		// The pause: what the redstone does now waits for its end.
		redstone(helper, false);
		helper.assertBlockPresent(Blocks.FIRE, FRONT);
		helper.runAfterDelay(8, () -> {
			helper.assertBlockPresent(Blocks.AIR, FRONT);
			helper.assertFalse(igniter.is(Flag.ACTIVE), "active with the redstone off");
			// That turn at the end of the pause began no other.
			redstone(helper, true);
			helper.assertBlockPresent(Blocks.FIRE, FRONT);
		});
		helper.runAfterDelay(16, () -> {
			redstone(helper, false);
			helper.assertBlockPresent(Blocks.AIR, FRONT);
			helper.succeed();
		});
	}

	/** It lights a portal, and puts it out. */
	@GameTest(maxTicks = 40)
	public void igniterOpensAndClosesAPortal(GameTestHelper helper) {
		place(helper, MachineKind.IGNITER, Direction.EAST);
		// A frame to the east of the machine, across its look, with the machine beside the lowest cell.
		for (int up = -1; up <= 3; up++) {
			helper.setBlock(FRONT.above(up).north(), Blocks.OBSIDIAN);
			helper.setBlock(FRONT.above(up).south(2), Blocks.OBSIDIAN);
		}
		for (int up : new int[] {-1, 3}) {
			helper.setBlock(FRONT.above(up), Blocks.OBSIDIAN);
			helper.setBlock(FRONT.above(up).south(), Blocks.OBSIDIAN);
		}
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.NETHER_PORTAL, FRONT);
		helper.runAfterDelay(8, () -> {
			redstone(helper, false);
			helper.assertBlockPresent(Blocks.AIR, FRONT);
			helper.succeed();
		});
	}

	@GameTest
	public void igniterDoesNotReplaceABlock(GameTestHelper helper) {
		place(helper, MachineKind.IGNITER, Direction.EAST);
		helper.setBlock(FRONT.below(), Blocks.GRASS_BLOCK);
		for (Block block : List.of(Blocks.SHORT_GRASS, Blocks.WATER, Blocks.OAK_PLANKS)) {
			helper.setBlock(FRONT, block);
			machine(helper).set(Flag.DELAY, false);
			redstone(helper, true);
			helper.assertTrue(machine(helper).is(Flag.ACTIVE), "active over " + block);
			helper.assertBlockPresent(block, FRONT);
			machine(helper).set(Flag.DELAY, false);
			redstone(helper, false);
			helper.assertBlockPresent(block, FRONT);
		}
		helper.succeed();
	}

	/**
	 * Whether a fire over the machine lasts through many turns of its own clock, all in one tick of the game. The rain and
	 * the rule that keeps fire still far from players are the whole level's, and are put back before another test runs.
	 */
	private static boolean lasts(GameTestHelper helper, boolean rain) {
		ServerLevel level = helper.getLevel();
		BlockPos fire = helper.absolutePos(POS.above());
		level.setBlockAndUpdate(fire, Blocks.FIRE.defaultBlockState());
		int radius = level.getGameRules().get(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER);
		float wet = level.getRainLevel(1);
		level.getGameRules().set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, -1, level.getServer());
		level.setRainLevel(rain ? 1 : 0);
		try {
			helper.assertValueEqual(level.isRainingAt(fire), rain, "rain on the fire");
			// In the rain a fire that does not last goes before its age alone could end it.
			for (int turn = 0; turn < (rain ? 60 : 600) && level.getBlockState(fire).is(Blocks.FIRE); turn++) {
				if (rain) {
					level.setBlock(fire, Blocks.FIRE.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
				level.getBlockState(fire).tick(level, fire, level.getRandom());
			}
			return level.getBlockState(fire).is(Blocks.FIRE);
		} finally {
			level.setRainLevel(wet);
			level.getGameRules().set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, radius, level.getServer());
			level.setBlockAndUpdate(fire, Blocks.AIR.defaultBlockState());
		}
	}

	private static void assertLasts(GameTestHelper helper, boolean lasts, String over) {
		helper.assertValueEqual(lasts(helper, false), lasts, "fire lasts over " + over);
		helper.assertValueEqual(lasts(helper, true), lasts, "fire lasts in the rain over " + over);
	}

	/** Open to the sky for the rain, which only falls once the light of the sky is there. */
	@GameTest(skyAccess = true, setupTicks = 5)
	public void igniterFireDoesNotBurnOut(GameTestHelper helper) {
		// The biome of the test level has no rain.
		helper.setBiome(Biomes.PLAINS);
		helper.setBlock(POS, Blocks.STONE);
		assertLasts(helper, false, "stone");

		place(helper, MachineKind.IGNITER, Direction.UP);
		assertLasts(helper, false, "an igniter that is off");
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.FIRE, POS.above());
		assertLasts(helper, true, "an igniter that is on");
		RedPowerHostKit.unloadAndLoad(helper, POS);
		helper.assertTrue(machine(helper).is(Flag.ACTIVE), "on after a reload");
		assertLasts(helper, true, "an igniter that is on, after a reload");
		redstone(helper, false);
		helper.setBlock(POS, Blocks.AIR);

		place(helper, MachineKind.IGNITER, Direction.EAST);
		redstone(helper, true);
		helper.assertTrue(machine(helper).is(Flag.ACTIVE), "on, on its side");
		assertLasts(helper, false, "an igniter on its side");
		helper.succeed();
	}

	// ---- the assembler ----

	private static final int MODE = 0;
	private static final int CURRENT = 16;
	private static final int STOCK = 16;
	private static final int NO_COLOUR = -1;

	static {
		RedPowerWireKit.register();
	}

	/** Cobblestone in place 0, planks in 2 and glass in 5; two of each in the stock, in another order. The work face looks east. */
	private static MachineBlockEntity assembler(GameTestHelper helper) {
		MachineBlockEntity machine = place(helper, MachineKind.ASSEMBLER, Direction.EAST);
		helper.setBlock(FRONT.below(), Blocks.STONE);
		machine.inventory().setItem(0, new ItemStack(Items.COBBLESTONE));
		machine.inventory().setItem(2, new ItemStack(Items.OAK_PLANKS));
		machine.inventory().setItem(5, new ItemStack(Items.GLASS));
		machine.inventory().setItem(STOCK, new ItemStack(Items.GLASS, 2));
		machine.inventory().setItem(STOCK + 3, new ItemStack(Items.OAK_PLANKS, 2));
		machine.inventory().setItem(STOCK + 17, new ItemStack(Items.COBBLESTONE, 2));
		return machine;
	}

	private static int state(GameTestHelper helper, int id) {
		return machine(helper).work().button(machine(helper), id);
	}

	private static void press(GameTestHelper helper, int id, int state) {
		machine(helper).work().press(machine(helper), id, state);
	}

	/** One pulse on the machine at rest: what is in front after it, which is then taken away, and the place of the next pulse. */
	private static void pulse(GameTestHelper helper, Block placed, int next) {
		redstone(helper, true);
		helper.assertBlockPresent(placed, FRONT);
		helper.assertValueEqual(state(helper, CURRENT), next, "the next place after " + placed);
		helper.setBlock(FRONT, Blocks.AIR);
		redstone(helper, false);
	}

	/** The pattern says which, the stock gives it; a place skipped by a player is passed over, and a place emptied is not. */
	@GameTest(maxTicks = 80)
	public void assemblerWalksItsPattern(GameTestHelper helper) {
		MachineBlockEntity machine = assembler(helper);
		helper.assertValueEqual(state(helper, 1), 1, "the mark of an empty place");
		helper.assertValueEqual(state(helper, 2), 0, "the mark of a place with an item");
		pulse(helper, Blocks.COBBLESTONE, 2);
		helper.runAfterDelay(8, () -> pulse(helper, Blocks.OAK_PLANKS, 5));
		helper.runAfterDelay(16, () -> pulse(helper, Blocks.GLASS, 0));
		helper.runAfterDelay(24, () -> {
			press(helper, 2, 1);
			helper.assertValueEqual(state(helper, 2), 0, "a mark was put under an item");
			machine.inventory().setItem(2, ItemStack.EMPTY);
			machine.inventory().setItem(5, ItemStack.EMPTY);
			press(helper, 5, 1);
			pulse(helper, Blocks.COBBLESTONE, 2);
		});
		helper.runAfterDelay(32, () -> pulse(helper, Blocks.AIR, 0));
		helper.runAfterDelay(40, () -> {
			// The stock has no cobblestone left, and the one of the pattern is not touched.
			pulse(helper, Blocks.AIR, 2);
			assertHolds(helper, 0, Items.COBBLESTONE, 1);
			assertHolds(helper, STOCK, Items.GLASS, 1);
			assertHolds(helper, STOCK + 3, Items.OAK_PLANKS, 1);
			assertHolds(helper, STOCK + 17, Items.AIR, 0);
			helper.succeed();
		});
	}

	/** A cable beside the machine with the channel of one insulated wire lit: 1 + its colour, which is the place of the same number. */
	private static void light(GameTestHelper helper, int colour, boolean on) {
		if (on) {
			if (!RedPowerWireKit.isWire(helper, POS.west())) {
				onStone(helper, POS.west(), WireKind.CABLE, NO_COLOUR);
			}
			onStone(helper, POS.west(2), WireKind.INSULATED, colour);
		}
		helper.setBlock(POS.west(3), on ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
	}

	@GameTest(maxTicks = 60)
	public void assemblerChannelDeploysItsSlot(GameTestHelper helper) {
		assembler(helper);
		press(helper, MODE, 1);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.AIR, FRONT);
		light(helper, 5, true);
		RedPowerWireKit.strengthIs(helper, POS.west(), 6, 254);
		helper.assertBlockPresent(Blocks.GLASS, FRONT);
		assertHolds(helper, STOCK, Items.GLASS, 1);
		helper.assertTrue(machine(helper).is(Flag.ACTIVE), "active while the channel is lit");
		helper.setBlock(FRONT, Blocks.AIR);
		light(helper, 5, false);
		helper.runAfterDelay(8, () -> {
			helper.assertFalse(machine(helper).is(Flag.ACTIVE), "active long after the channel went off");
			helper.setBlock(POS.west(2), Blocks.AIR);
			light(helper, 2, true);
			helper.assertBlockPresent(Blocks.OAK_PLANKS, FRONT);
			press(helper, MODE, 0);
			helper.assertValueEqual(state(helper, CURRENT), 0, "the place of the sequence, which channels do not move");
			helper.succeed();
		});
	}

	@GameTest
	public void assemblerSwitchingModeChangesWhatJoinsIt(GameTestHelper helper) {
		place(helper, MachineKind.ASSEMBLER, Direction.EAST);
		WireCore cable = onStone(helper, POS.west(), WireKind.CABLE, NO_COLOUR);
		WireCore redAlloy = onStone(helper, POS.south(), WireKind.RED_ALLOY, NO_COLOUR);
		WireCore atWork = onStone(helper, FRONT, WireKind.CABLE, NO_COLOUR);
		for (int mode : new int[] {0, 1, 0}) {
			if (state(helper, MODE) != mode) {
				press(helper, MODE, mode);
			}
			helper.assertValueEqual(cable.renderData().connected() != 0, mode == 1, "the cable joins it in mode " + mode);
			helper.assertValueEqual(redAlloy.renderData().connected() != 0, mode == 0, "red alloy joins it in mode " + mode);
			helper.assertValueEqual(atWork.renderData().connected() != 0, false, "a cable joins the work face in mode " + mode);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void assemblerGoesOnAfterAReload(GameTestHelper helper) {
		assembler(helper);
		press(helper, 9, 0);
		pulse(helper, Blocks.COBBLESTONE, 2);
		helper.runAfterDelay(8, () -> {
			RedPowerHostKit.unloadAndLoad(helper, POS);
			helper.assertValueEqual(state(helper, 1), 1, "a mark after the reload");
			helper.assertValueEqual(state(helper, 9), 0, "a mark taken away, after the reload");
			pulse(helper, Blocks.OAK_PLANKS, 5);
			press(helper, MODE, 1);
			RedPowerHostKit.unloadAndLoad(helper, POS);
			helper.assertValueEqual(state(helper, MODE), 1, "the mode after the reload");
		});
		helper.runAfterDelay(16, () -> {
			light(helper, 0, true);
			helper.assertBlockPresent(Blocks.COBBLESTONE, FRONT);
			helper.succeed();
		});
	}

	/** As the screen does it: by channel too, an item put in a place and taken out leaves the place with no mark. */
	@GameTest
	public void assemblerForgetsAMarkByChannelToo(GameTestHelper helper) {
		MachineBlockEntity machine = place(helper, MachineKind.ASSEMBLER, Direction.EAST);
		press(helper, MODE, 1);
		MachineMenu menu = MachineMenu.server(7, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), machine, machine.work());
		menu.getSlot(5).set(new ItemStack(Items.GLASS));
		menu.broadcastChanges();
		menu.getSlot(5).set(ItemStack.EMPTY);
		menu.broadcastChanges();
		press(helper, MODE, 0);
		helper.assertValueEqual(state(helper, 5), 0, "the mark of a place that held an item");
		helper.assertValueEqual(state(helper, 6), 1, "the mark of a place that held none");
		helper.succeed();
	}

	// ---- one use after another ----

	/** Uses the first stack, takes away what was thrown and checks how many items are left; the machine is at rest eight ticks later. */
	private static void throwOne(GameTestHelper helper, EntityType<?> thrown, int left) {
		redstone(helper, true);
		helper.assertValueEqual(machine(helper).inventory().getItem(0).getCount(), left, "left after a use on tick " + helper.getTick());
		helper.getEntities(thrown).forEach(Entity::discard);
		redstone(helper, false);
	}

	/** The pearl of 1.2.5 could be thrown again at once. */
	@GameTest(maxTicks = 40)
	public void deployerThrowsOnePearlAfterAnother(GameTestHelper helper) {
		deployer(helper, Direction.EAST).inventory().setItem(0, new ItemStack(Items.ENDER_PEARL, 2));
		throwOne(helper, EntityTypes.ENDER_PEARL, 1);
		helper.runAfterDelay(8, () -> {
			throwOne(helper, EntityTypes.ENDER_PEARL, 0);
			helper.succeed();
		});
	}

	/** The redstone ether pulse has a delay of its own, forty ticks, which the original counted for machines too. */
	@GameTest(maxTicks = 80)
	public void deployerThrowsAPulseAgainAfterItsDelay(GameTestHelper helper) {
		deployer(helper, Direction.EAST).inventory().setItem(0, new ItemStack(WirelessEntities.REP, 2));
		throwOne(helper, WirelessEntities.REP_ENTITY, 1);
		helper.runAfterDelay(20, () -> throwOne(helper, WirelessEntities.REP_ENTITY, 1));
		helper.runAfterDelay(45, () -> {
			throwOne(helper, WirelessEntities.REP_ENTITY, 0);
			helper.succeed();
		});
	}

	// ---- what an item acts on ----

	/** A screwdriver turns what is in front, and not what is under it. */
	@GameTest
	public void deployerTurnsAMachineInFront(GameTestHelper helper) {
		deployer(helper, Direction.EAST, RedPowerHandTools.SCREWDRIVER);
		for (BlockPos pos : List.of(FRONT, FRONT.below())) {
			helper.setBlock(pos, MachineKind.TRANSPOSER.block().defaultBlockState().setValue(MachineBlock.FACING, Direction.DOWN));
		}
		redstone(helper, true);
		helper.assertBlockProperty(FRONT, MachineBlock.FACING, Direction.UP);
		helper.assertBlockProperty(FRONT.below(), MachineBlock.FACING, Direction.DOWN);
		helper.assertValueEqual(machine(helper).inventory().getItem(0).getDamageValue(), 1, "wear of the screwdriver");
		helper.succeed();
	}

	/** Bone meal and a minecart act on the block in front itself. */
	@GameTest
	public void deployerFeedsACropAndSetsACartInFront(GameTestHelper helper) {
		deployer(helper, Direction.EAST, Items.BONE_MEAL);
		helper.setBlock(FRONT.below(), Blocks.FARMLAND);
		helper.setBlock(FRONT, Blocks.WHEAT);
		redstone(helper, true);
		helper.assertTrue(helper.getBlockState(FRONT).getValue(CropBlock.AGE) > 0, "the crop did not grow");
		assertHolds(helper, 0, Items.AIR, 0);
		redstone(helper, false);

		helper.setBlock(FRONT.below(), Blocks.STONE);
		helper.setBlock(FRONT, Blocks.RAIL);
		deployer(helper, Direction.EAST, Items.MINECART).set(Flag.ACTIVE, false);
		redstone(helper, true);
		helper.assertEntityPresent(EntityTypes.MINECART, FRONT);
		assertHolds(helper, 0, Items.AIR, 0);
		helper.getEntities(EntityTypes.MINECART).forEach(Entity::discard);
		helper.succeed();
	}

	/** No armour is put on, and the next stack has its turn. */
	@GameTest
	public void deployerWearsNothing(GameTestHelper helper) {
		deployer(helper, Direction.EAST, Items.IRON_HELMET, Items.COBBLESTONE);
		helper.setBlock(FRONT.below(), Blocks.STONE);
		redstone(helper, true);
		assertHolds(helper, 0, Items.IRON_HELMET, 1);
		helper.assertBlockPresent(Blocks.COBBLESTONE, FRONT);
		helper.succeed();
	}
}
