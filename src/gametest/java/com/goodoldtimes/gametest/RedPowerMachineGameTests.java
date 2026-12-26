package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;

import com.goodoldtimes.redpower.MachineBlock;
import com.goodoldtimes.redpower.MachineBlockEntity;
import com.goodoldtimes.redpower.MachineBlockEntity.Flag;
import com.goodoldtimes.redpower.MachineKind;
import com.goodoldtimes.redpower.RedPowerHandTools;
import com.goodoldtimes.redpower.TubePort;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.wiring.WireKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.Vec3;

/** The item machines of RedPower 2: what they have in common, the transposer, the block breaker and the machines that store. */
public final class RedPowerMachineGameTests {
	private static final BlockPos POS = new BlockPos(3, 3, 3);
	private static final int NO_COLOUR = -1;

	static {
		RedPowerWireKit.register();
	}

	private static MachineBlockEntity machine(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, MachineBlockEntity.class);
	}

	private static MachineBlockEntity place(GameTestHelper helper, BlockPos pos, MachineKind kind, Direction output) {
		helper.setBlock(pos, kind.block().defaultBlockState().setValue(MachineBlock.FACING, output));
		return machine(helper, pos);
	}

	/** Far away the output looks where the player looks; near, a player who stands higher aims it down and one far below, up. */
	@GameTest
	public void everyMachineIsPlacedFacingThePlayerAndDropsItself(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(POS.below(), Blocks.STONE);
		for (MachineKind kind : MachineKind.values()) {
			for (Direction looking : Direction.Plane.HORIZONTAL) {
				placeFrom(helper, player, kind, new Vec3(0.5, 0, 0.5).relative(looking, -4), looking, looking);
			}
			placeFrom(helper, player, kind, new Vec3(0.5, 0, 1.9), Direction.NORTH, Direction.NORTH);
			placeFrom(helper, player, kind, new Vec3(0.5, 0.5, 1.9), Direction.NORTH, Direction.DOWN);
			placeFrom(helper, player, kind, new Vec3(0.5, -2, 1.9), Direction.NORTH, Direction.UP);
			// The original measures from the corner of the block, and not from its middle.
			placeFrom(helper, player, kind, new Vec3(0.5, 0.5, 2.1), Direction.NORTH, Direction.NORTH);

			helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
			helper.assertItemEntityCountIs(kind.block().asItem(), POS, 2, 1);
		}
		helper.succeed();
	}

	private static void placeFrom(GameTestHelper helper, Player player, MachineKind kind, Vec3 from, Direction looking, Direction output) {
		helper.setBlock(POS, Blocks.AIR);
		player.snapTo(Vec3.atLowerCornerOf(helper.absolutePos(POS)).add(from), looking.toYRot(), 0);
		helper.placeAt(player, new ItemStack(kind.block()), POS.below(), Direction.UP);
		helper.assertBlockPresent(kind.block(), POS);
		helper.assertValueEqual(helper.getBlockState(POS).getValue(MachineBlock.FACING), output, "output of " + kind + " placed from " + from);
	}

	@GameTest
	public void screwdriverTurnsAMachine(GameTestHelper helper) {
		for (MachineKind kind : new MachineKind[] {MachineKind.TRANSPOSER, MachineKind.BUFFER_CHEST}) {
			place(helper, POS, kind, Direction.DOWN);
			ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RedPowerHandTools.SCREWDRIVER));
			for (int turn = 1; turn <= 6; turn++) {
				RedPowerMicroKit.click(helper, player, POS, Direction.UP, new Vec3(0.5, 1, 0.5));
				helper.assertValueEqual(machine(helper, POS).rotation(), turn % 6, "rotation after " + turn + " clicks");
			}
			player.setShiftKeyDown(true);
			RedPowerMicroKit.click(helper, player, POS, Direction.UP, new Vec3(0.5, 1, 0.5));
			helper.assertValueEqual(machine(helper, POS).rotation(), 0, "rotation after a click of a player who sneaks");
			helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 6, "wear of the screwdriver");
		}
		helper.succeed();
	}

	@GameTest
	public void machineKeepsItsRotationAndFlagsAcrossAReload(GameTestHelper helper) {
		for (Flag flag : Flag.values()) {
			MachineBlockEntity before = place(helper, POS, MachineKind.TRANSPOSER, Direction.WEST);
			before.set(flag, true);
			RedPowerHostKit.unloadAndLoad(helper, POS);
			MachineBlockEntity after = machine(helper, POS);
			helper.assertValueEqual(after.outputFace(), Direction.WEST, "output");
			for (Flag each : Flag.values()) {
				helper.assertValueEqual(after.is(each), each == flag, "flag " + each + " with " + flag + " saved");
			}
			helper.assertValueEqual(helper.getBlockState(POS).getValue(MachineBlock.ACTIVE), flag == Flag.ACTIVE, "drawn as active");
			helper.setBlock(POS, Blocks.AIR);
		}
		helper.succeed();
	}

	/** Dust turns to the ten machines, on the work face too; the buffer chest is no machine. */
	@GameTest
	public void dustTurnsToEveryMachine(GameTestHelper helper) {
		for (MachineKind kind : MachineKind.values()) {
			for (Direction output : Direction.Plane.HORIZONTAL) {
				place(helper, POS, kind, output);
				helper.setBlock(POS.west().below(), Blocks.STONE);
				helper.setBlock(POS.west(), Blocks.REDSTONE_WIRE);
				// Dust with nothing beside it is a cross; what lies to the north shows whether it points at the machine alone.
				helper.setBlock(POS.west().north().below(), Blocks.STONE);
				helper.setBlock(POS.west().north(), Blocks.REDSTONE_WIRE);
				boolean turns = helper.getBlockState(POS.west()).getValue(RedstoneWireBlock.EAST) == RedstoneSide.SIDE;
				helper.assertValueEqual(turns, kind != MachineKind.BUFFER_CHEST, "dust turns to " + kind + " with the output to the " + output);
				helper.setBlock(POS.west(), Blocks.AIR);
				helper.setBlock(POS.west().north(), Blocks.AIR);
			}
		}
		helper.succeed();
	}

	/** Red alloy joins all but the buffer chest; not the work face of the breaker, the deployer and the assembler. It powers them all the same. */
	@GameTest
	public void wiresJoinAMachineButOnAWorkFaceApart(GameTestHelper helper) {
		for (MachineKind kind : MachineKind.values()) {
			boolean apart = kind == MachineKind.BLOCK_BREAKER || kind == MachineKind.DEPLOYER || kind == MachineKind.ASSEMBLER;
			for (Direction output : Direction.values()) {
				MachineBlockEntity machine = place(helper, POS, kind, output);
				helper.assertValueEqual(machine.signalNode() != null, apart, kind + " is a node of the wire network");
				WireCore wire = onStone(helper, POS.west(), WireKind.RED_ALLOY, NO_COLOUR);
				boolean joins = kind != MachineKind.BUFFER_CHEST && !(apart && output == Direction.EAST);
				helper.assertValueEqual(wire.renderData().connected() != 0, joins, "a wire to the west joins " + kind + " with the output to the " + output);
				helper.setBlock(POS.west(), Blocks.AIR);
			}
		}
		helper.succeed();
	}

	/** A turn that puts the work face before a wire lets it go, and the next turn joins it again. */
	@GameTest
	public void wireFollowsAMachineThatTurns(GameTestHelper helper) {
		MachineBlockEntity breaker = place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.UP);
		WireCore wire = onStone(helper, POS.west(), WireKind.RED_ALLOY, NO_COLOUR);
		helper.assertTrue(wire.renderData().connected() != 0, "not joined");
		breaker.rotate(0, false, Direction.EAST.get3DDataValue());
		helper.assertValueEqual(wire.renderData().connected(), 0, "joined to the work face");
		breaker.rotate(0, false, Direction.NORTH.get3DDataValue());
		helper.assertTrue(wire.renderData().connected() != 0, "not joined after the second turn");
		helper.setBlock(POS, Blocks.AIR);
		helper.assertValueEqual(wire.renderData().connected(), 0, "joined to nothing");
		helper.succeed();
	}

	@GameTest
	public void onlyTheTubeKindsArePorts(GameTestHelper helper) {
		for (MachineKind kind : MachineKind.values()) {
			place(helper, POS, kind, Direction.EAST);
			boolean port = switch (kind) {
				case DEPLOYER, IGNITER, ASSEMBLER, BUFFER_CHEST -> false;
				default -> true;
			};
			helper.assertValueEqual(TubePort.LOOKUP.find(helper.getLevel(), helper.absolutePos(POS), null) != null, port, kind + " is a tube port");
		}
		helper.succeed();
	}

	// ---- the pulse, the output and the queue ----

	private static final BlockPos FRONT = POS.west();
	private static final BlockPos OUT = POS.east();
	private static final BlockPos LEVER = POS.above();

	private static void redstone(GameTestHelper helper, boolean on) {
		helper.setBlock(LEVER, on ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
	}

	/** Takes the redstone away and gives it back. */
	private static void pulse(GameTestHelper helper) {
		redstone(helper, false);
		redstone(helper, true);
	}

	private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.CHEST);
		return helper.getBlockEntity(pos, ChestBlockEntity.class);
	}

	private static ChestBlockEntity fullChest(GameTestHelper helper, BlockPos pos) {
		ChestBlockEntity chest = chest(helper, pos);
		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			chest.setItem(slot, new ItemStack(Items.GRAVEL, 64));
		}
		return chest;
	}

	private static TubePort.Travel travel(Item item, int count) {
		TubePort.Travel travel = new TubePort.Travel();
		travel.stack = new ItemStack(item, count);
		travel.mode = 1;
		return travel;
	}

	// ---- the transposer ----

	@GameTest(maxTicks = 60)
	public void transposerTakesOneItemPerPulse(GameTestHelper helper) {
		MachineBlockEntity transposer = place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		ChestBlockEntity from = chest(helper, FRONT);
		ChestBlockEntity to = chest(helper, OUT);
		from.setItem(3, new ItemStack(Items.APPLE, 5));
		from.setItem(7, new ItemStack(Items.BREAD, 5));
		redstone(helper, true);
		helper.assertValueEqual(from.getItem(3).getCount() * 10 + to.getItem(0).getCount(), 41, "apples left, and apples moved");
		// Still active: the pulse is lost.
		pulse(helper);
		helper.assertValueEqual(to.getItem(0).getCount(), 1, "apples after a pulse too soon");
		redstone(helper, false);
		helper.startSequence()
				.thenIdle(7)
				.thenExecute(() -> {
					helper.assertFalse(transposer.is(Flag.ACTIVE), "it is still active");
					redstone(helper, true);
					helper.assertValueEqual(to.getItem(0).getCount(), 2, "apples after the second pulse");
					helper.assertValueEqual(from.getItem(7).getCount(), 5, "bread");
				})
				.thenSucceed();
	}

	/** Whole stacks, up to two blocks away and one and a half to each side; a solid face in front stops it. */
	@GameTest(maxTicks = 40)
	public void transposerSucksLooseItems(GameTestHelper helper) {
		MachineBlockEntity transposer = place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		ChestBlockEntity to = chest(helper, OUT);
		lay(helper, Items.APPLE, 12, new Vec3(1.3, 3.5, 4.8));
		lay(helper, Items.BREAD, 3, new Vec3(2.5, 3.5, 3.5));
		lay(helper, Items.CARROT, 1, new Vec3(2.5, 3.5, 5.6));
		helper.setBlock(FRONT, Blocks.STONE);
		redstone(helper, true);
		helper.assertTrue(to.isEmpty(), "it sucked through stone");
		helper.setBlock(FRONT, Blocks.AIR);
		redstone(helper, false);
		helper.startSequence()
				.thenIdle(7)
				.thenExecute(() -> {
					helper.assertFalse(transposer.is(Flag.ACTIVE), "it is still active");
					helper.getEntities(EntityTypes.ITEM).forEach(Entity::discard);
					lay(helper, Items.APPLE, 12, new Vec3(1.3, 3.5, 4.8));
					lay(helper, Items.BREAD, 3, new Vec3(2.5, 3.5, 3.5));
					lay(helper, Items.CARROT, 1, new Vec3(2.5, 3.5, 5.6));
					redstone(helper, true);
					helper.assertValueEqual(to.countItem(Items.APPLE), 12, "apples");
					helper.assertValueEqual(to.countItem(Items.BREAD), 3, "bread");
					helper.assertValueEqual(to.countItem(Items.CARROT), 0, "carrots, which lay too far to the side");
				})
				.thenSucceed();
	}

	private static ItemEntity lay(GameTestHelper helper, Item item, int count, Vec3 at) {
		Vec3 there = helper.absoluteVec(at);
		ItemEntity entity = new ItemEntity(helper.getLevel(), there.x, there.y, there.z, new ItemStack(item, count), 0, 0, 0);
		entity.setNoGravity(true);
		helper.getLevel().addFreshEntity(entity);
		return entity;
	}

	/** With no redstone it swallows what lies on it; with redstone it does not. */
	@GameTest(maxTicks = 80)
	public void transposerSwallowsWhatTouchesIt(GameTestHelper helper) {
		place(helper, POS, MachineKind.TRANSPOSER, Direction.DOWN);
		ChestBlockEntity to = chest(helper, POS.below());
		Vec3 above = Vec3.upFromBottomCenterOf(POS, 1.4);
		helper.spawnItem(Items.APPLE, above).setDeltaMovement(Vec3.ZERO);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertValueEqual(to.countItem(Items.APPLE), 1, "apples"))
				.thenExecute(() -> helper.setBlock(POS.west(), Blocks.REDSTONE_BLOCK))
				.thenIdle(12)
				.thenExecute(() -> helper.spawnItem(Items.BREAD, above).setDeltaMovement(Vec3.ZERO))
				.thenIdle(20)
				.thenExecute(() -> {
					helper.assertValueEqual(to.countItem(Items.BREAD), 0, "bread swallowed with redstone");
					helper.setBlock(POS.west(), Blocks.AIR);
				})
				.thenWaitUntil(() -> helper.assertValueEqual(to.countItem(Items.BREAD), 1, "bread"))
				.thenSucceed();
	}

	/** One item at a time, from a cart that stands against it; and never by a pulse. */
	@GameTest(maxTicks = 160)
	public void transposerEmptiesAChestMinecart(GameTestHelper helper) {
		place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		ChestBlockEntity to = chest(helper, OUT);
		MinecartChest cart = cart(helper, FRONT, 0.46);
		cart.setItem(5, new ItemStack(Items.APPLE, 3));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertValueEqual(to.countItem(Items.APPLE), 1, "apples after the first"))
				.thenIdle(3)
				.thenExecute(() -> helper.assertValueEqual(to.countItem(Items.APPLE), 1, "apples before its next round"))
				.thenWaitUntil(() -> helper.assertValueEqual(to.countItem(Items.APPLE), 3, "apples"))
				.thenExecute(() -> {
					helper.assertTrue(cart.isEmpty(), "the cart still has something");
					cart.setItem(0, new ItemStack(Items.BREAD));
					redstone(helper, true);
				})
				.thenIdle(12)
				.thenExecute(() -> helper.assertValueEqual(to.countItem(Items.BREAD), 0, "bread taken with redstone"))
				.thenSucceed();
	}

	/** On a rail that ends at the machine, with its middle this far from it. */
	private static MinecartChest cart(GameTestHelper helper, BlockPos rail, double from) {
		helper.setBlock(rail.below(), Blocks.STONE);
		helper.setBlock(rail, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST));
		double x = rail.getX() < POS.getX() ? POS.getX() - from : POS.getX() + 1 + from;
		return helper.spawn(EntityTypes.CHEST_MINECART, new Vec3(x, rail.getY() + 0.0625, rail.getZ() + 0.5));
	}

	@GameTest
	public void transposerFillsAChestMinecart(GameTestHelper helper) {
		MachineBlockEntity transposer = place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		MinecartChest cart = cart(helper, OUT, 0.5);
		chest(helper, FRONT).setItem(0, new ItemStack(Items.APPLE, 5));
		redstone(helper, true);
		helper.assertTrue(cart.getItem(0).is(Items.APPLE) && !transposer.isWaiting(), "the cart has " + cart.getItem(0));
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void transposerPassesAnItemComingByTube(GameTestHelper helper) {
		MachineBlockEntity transposer = place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		ChestBlockEntity to = chest(helper, OUT);
		TubePort port = TubePort.LOOKUP.find(helper.getLevel(), helper.absolutePos(POS), null);
		int in = Direction.WEST.get3DDataValue();
		helper.assertValueEqual(port.sides(), 1 << in | 1 << Direction.EAST.get3DDataValue(), "sides that tubes join");
		helper.assertTrue(port.tubeClass() == 0 && !port.routes() && !port.hasRoute(in, travel(Items.APPLE, 1)), "it answers as a tube");
		helper.assertFalse(port.canEnter(in, 0, travel(Items.APPLE, 1)) || port.canEnter(in, 2, travel(Items.APPLE, 1))
				|| port.canEnter(Direction.UP.get3DDataValue(), 1, travel(Items.APPLE, 1)), "it takes what it should not");
		helper.assertTrue(port.canEnter(in, 1, travel(Items.APPLE, 8)) && port.enter(in, 1, travel(Items.APPLE, 8)), "it refused the apples");
		helper.assertValueEqual(to.countItem(Items.APPLE), 8, "apples in the chest");
		helper.assertTrue(transposer.is(Flag.ACTIVE), "it is not active");
		redstone(helper, true);
		helper.assertFalse(port.canEnter(in, 1, travel(Items.APPLE, 1)) || port.enter(in, 1, travel(Items.APPLE, 1)), "it is open with redstone");
		redstone(helper, false);
		transposer.queue(new ItemStack(Items.BREAD), 0);
		helper.assertFalse(port.canEnter(in, 1, travel(Items.APPLE, 1)), "it is open with something waiting");
		helper.succeed();
	}

	// ---- the block breaker ----

	/** Blocks that ask for a pickaxe drop as if mined with one. */
	@GameTest(maxTicks = 60)
	public void breakerBreaksObsidianAndSendsTheDrop(GameTestHelper helper) {
		MachineBlockEntity breaker = place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.EAST);
		ChestBlockEntity to = chest(helper, OUT);
		helper.setBlock(FRONT, Blocks.OBSIDIAN);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.AIR, FRONT);
		helper.assertValueEqual(to.countItem(Items.OBSIDIAN), 1, "obsidian");
		redstone(helper, false);
		helper.startSequence()
				.thenIdle(7)
				.thenExecute(() -> {
					helper.assertFalse(breaker.is(Flag.ACTIVE), "it is still active");
					helper.setBlock(FRONT, Blocks.STONE);
					redstone(helper, true);
					helper.assertValueEqual(to.countItem(Items.COBBLESTONE), 1, "cobblestone");
				})
				.thenSucceed();
	}

	@GameTest
	public void breakerLeavesBedrock(GameTestHelper helper) {
		MachineBlockEntity breaker = place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.EAST);
		for (Block block : new Block[] {Blocks.BEDROCK, Blocks.BARRIER, Blocks.COMMAND_BLOCK}) {
			helper.setBlock(FRONT, block);
			pulse(helper);
			helper.assertBlockPresent(block, FRONT);
			helper.assertFalse(breaker.is(Flag.ACTIVE), "it is active before " + block);
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void breakerDeletesWaterAndLava(GameTestHelper helper) {
		place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.EAST);
		ChestBlockEntity to = chest(helper, OUT);
		cageFront(helper);
		helper.setBlock(FRONT, Blocks.WATER);
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.AIR, FRONT);
		redstone(helper, false);
		helper.startSequence()
				.thenIdle(7)
				.thenExecute(() -> {
					helper.setBlock(FRONT, Blocks.LAVA);
					redstone(helper, true);
					helper.assertBlockPresent(Blocks.AIR, FRONT);
					helper.assertTrue(to.isEmpty(), "something came out");
				})
				.thenSucceed();
	}

	private static void cageFront(GameTestHelper helper) {
		for (Direction side : Direction.values()) {
			if (side != Direction.EAST) {
				helper.setBlock(FRONT.relative(side), Blocks.STONE);
			}
		}
	}

	@GameTest(maxTicks = 60)
	public void breakerDoesNothingWhilePlugged(GameTestHelper helper) {
		MachineBlockEntity breaker = place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.EAST);
		ChestBlockEntity to = fullChest(helper, OUT);
		helper.setBlock(FRONT, Blocks.DIRT);
		redstone(helper, true);
		helper.setBlock(FRONT, Blocks.STONE);
		helper.startSequence()
				.thenIdle(8)
				.thenExecute(() -> pulse(helper))
				.thenIdle(12)
				.thenExecute(() -> {
					pulse(helper);
					helper.assertBlockPresent(Blocks.STONE, FRONT);
					helper.assertTrue(breaker.isPlugged() && breaker.is(Flag.ACTIVE), "it is not plugged");
					to.setItem(0, ItemStack.EMPTY);
					redstone(helper, false);
				})
				.thenIdle(20)
				.thenExecute(() -> {
					helper.assertTrue(to.getItem(0).is(Items.DIRT), "the chest got " + to.getItem(0));
					redstone(helper, true);
					helper.assertBlockPresent(Blocks.AIR, FRONT);
				})
				.thenSucceed();
	}

	/** The chest goes out by the machine; what was in it falls where it stood, as when a player breaks it. */
	@GameTest
	public void breakerSpillsAChest(GameTestHelper helper) {
		place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.EAST);
		ChestBlockEntity to = chest(helper, OUT);
		chest(helper, FRONT).setItem(2, new ItemStack(Items.APPLE, 9));
		redstone(helper, true);
		helper.assertValueEqual(to.countItem(Items.CHEST), 1, "chests");
		helper.assertItemEntityCountIs(Items.APPLE, FRONT, 1.5, 9);
		helper.succeed();
	}

	/** Redstone in front of the drill is only a block to break. */
	@GameTest
	public void breakerDoesNotReadRedstoneOnItsWorkFace(GameTestHelper helper) {
		MachineBlockEntity breaker = place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.EAST);
		helper.setBlock(FRONT, Blocks.REDSTONE_BLOCK);
		helper.assertFalse(breaker.is(Flag.POWERED), "it is powered by its work face");
		redstone(helper, true);
		helper.assertBlockPresent(Blocks.AIR, FRONT);
		helper.succeed();
	}

	/** A wire on the floor beside it gives it a pulse. */
	@GameTest
	public void wirePulsesTheBreaker(GameTestHelper helper) {
		place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.EAST);
		helper.setBlock(FRONT, Blocks.DIRT);
		onStone(helper, POS.south(), WireKind.RED_ALLOY, NO_COLOUR);
		helper.setBlock(POS.south(2), Blocks.REDSTONE_BLOCK);
		helper.assertBlockPresent(Blocks.AIR, FRONT);
		helper.succeed();
	}
}
