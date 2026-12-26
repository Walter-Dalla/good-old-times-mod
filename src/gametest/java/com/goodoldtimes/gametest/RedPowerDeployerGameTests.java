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
import net.minecraft.world.level.block.Blocks;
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
}
