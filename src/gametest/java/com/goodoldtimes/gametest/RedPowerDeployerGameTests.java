package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.redpower.MachineBlock;
import com.goodoldtimes.redpower.MachineBlockEntity;
import com.goodoldtimes.redpower.MachineBlockEntity.Flag;
import com.goodoldtimes.redpower.MachineKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
}
