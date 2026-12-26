package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerWireKit.onStone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import com.goodoldtimes.redpower.MachineBlock;
import com.goodoldtimes.redpower.MachineBlockEntity;
import com.goodoldtimes.redpower.MachineBlockEntity.Flag;
import com.goodoldtimes.redpower.MachineKind;
import com.goodoldtimes.redpower.MachineMenu;
import com.goodoldtimes.redpower.MachinePayloads;
import com.goodoldtimes.redpower.MachineWork;
import com.goodoldtimes.redpower.RedPowerHandTools;
import com.goodoldtimes.redpower.TubePort;
import com.goodoldtimes.redpower.WireCore;
import com.goodoldtimes.redpower.wiring.WireKind;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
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

	/** The wire that was there first lets the work face be, and joins any other face. */
	@GameTest
	public void wireThatWasThereFirstDoesNotJoinAWorkFaceApart(GameTestHelper helper) {
		for (MachineKind kind : List.of(MachineKind.BLOCK_BREAKER, MachineKind.DEPLOYER, MachineKind.ASSEMBLER)) {
			for (Direction output : Direction.values()) {
				WireCore wire = onStone(helper, POS.west(), WireKind.RED_ALLOY, NO_COLOUR);
				helper.assertValueEqual(wire.renderData().connected(), 0, "joined to nothing");
				place(helper, POS, kind, output);
				helper.assertValueEqual(wire.renderData().connected() != 0, output != Direction.EAST, "a wire to the west joins " + kind + " placed with the output to the " + output);
				helper.setBlock(POS, Blocks.AIR);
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

	/** Out of the way of the other tests that need a chunk with nothing around. */
	private static final int FAR = 130_000;
	private static final BlockPos FRONT = POS.west();
	private static final BlockPos OUT = POS.east();
	private static final BlockPos LEVER = POS.above();

	/** Tubes of the tests, by their place: a heavy core there is one. */
	private static final Map<BlockPos, TubePort> TUBES = new HashMap<>();

	static {
		TubePort.LOOKUP.registerForBlocks((level, pos, state, entity, context) -> TUBES.get(pos), Blocks.HEAVY_CORE);
	}

	/** A tube with room for one kind of answer. */
	private static class Tube implements TubePort {
		private final boolean route;
		private Travel entered;

		private Tube(boolean route) {
			this.route = route;
		}

		@Override
		public int sides() {
			return 63;
		}

		@Override
		public int tubeClass() {
			return 0;
		}

		@Override
		public boolean routes() {
			return true;
		}

		@Override
		public boolean canEnter(int side, int mode, Travel item) {
			return mode == 0;
		}

		@Override
		public boolean enter(int side, int mode, Travel item) {
			entered = item;
			return mode == 0 && side == Direction.WEST.get3DDataValue();
		}

		@Override
		public int weight(int side, int mode) {
			return 0;
		}

		@Override
		public boolean hasRoute(int side, Travel item) {
			return route && side == Direction.WEST.get3DDataValue();
		}
	}

	private static Tube tube(GameTestHelper helper, Tube tube) {
		TUBES.put(helper.absolutePos(OUT), tube);
		helper.setBlock(OUT, Blocks.HEAVY_CORE);
		return tube;
	}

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

	private static void assertThrown(GameTestHelper helper, Item item, int count) {
		helper.assertItemEntityCountIs(item, OUT, 1, count);
	}

	/** The wall keeps what is thrown out in the cell in front of the output. */
	private static void cage(GameTestHelper helper) {
		helper.setBlock(OUT.below(), Blocks.STONE);
		helper.setBlock(OUT.east(), Blocks.STONE);
		helper.setBlock(OUT.north(), Blocks.STONE);
		helper.setBlock(OUT.south(), Blocks.STONE);
	}

	@GameTest
	public void outputGoesToAChestInFront(GameTestHelper helper) {
		MachineBlockEntity breaker = place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.EAST);
		ChestBlockEntity chest = chest(helper, OUT);
		helper.setBlock(FRONT, Blocks.DIRT);
		redstone(helper, true);
		helper.assertTrue(chest.getItem(0).is(Items.DIRT) && !breaker.isWaiting(), "the chest has " + chest.getItem(0));
		helper.succeed();
	}

	@GameTest
	public void outputIsThrownWhenNothingIsInFront(GameTestHelper helper) {
		place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.EAST);
		helper.setBlock(FRONT, Blocks.DIRT);
		redstone(helper, true);
		assertThrown(helper, Items.DIRT, 1);
		ItemEntity thrown = helper.getEntities(EntityTypes.ITEM, OUT, 1).getFirst();
		helper.assertTrue(thrown.getDeltaMovement().distanceTo(new Vec3(0.3, 0, 0)) < 1e-6, "thrown at " + thrown.getDeltaMovement());
		helper.assertTrue(thrown.position().distanceTo(Vec3.atCenterOf(helper.absolutePos(OUT))) < 1e-3, "thrown from " + thrown.position());
		helper.succeed();
	}

	/** A tube with a route takes the item, painted; one with none is no reason to throw it. */
	@GameTest
	public void outputGoesIntoATubeThatHasARoute(GameTestHelper helper) {
		MachineBlockEntity machine = place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		Tube tube = tube(helper, new Tube(true));
		helper.assertTrue(machine.send(new ItemStack(Items.APPLE, 3), 5).isEmpty(), "the tube refused");
		helper.assertTrue(tube.entered.stack.getCount() == 3 && tube.entered.colour == 5 && tube.entered.mode == 1, "colour " + tube.entered.colour + ", mode " + tube.entered.mode);
		tube = tube(helper, new Tube(false));
		helper.assertValueEqual(machine.send(new ItemStack(Items.APPLE, 3), 5).getCount(), 3, "apples left with no route");
		helper.assertTrue(tube.entered == null, "it entered a tube with no route");
		helper.assertItemEntityNotPresent(Items.APPLE);
		helper.succeed();
	}

	/** Once per pulse, however long the redstone stays; the chest gets the item when it has room. */
	@GameTest(maxTicks = 60)
	public void fullChestPlugsTheMachineAndItDrainsLater(GameTestHelper helper) {
		MachineBlockEntity breaker = place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.EAST);
		ChestBlockEntity chest = fullChest(helper, OUT);
		helper.setBlock(FRONT, Blocks.DIRT);
		redstone(helper, true);
		helper.assertTrue(breaker.isPlugged() && breaker.isWaiting(), "it is not plugged");
		helper.startSequence()
				.thenIdle(8)
				.thenExecute(() -> {
					helper.assertTrue(breaker.isWaiting(), "it does not wait after the first round");
					chest.setItem(4, ItemStack.EMPTY);
				})
				// The first round came 5 ticks after the pulse, and the next is 10 later.
				.thenIdle(5)
				.thenExecute(() -> helper.assertTrue(chest.getItem(4).isEmpty(), "it sent before its time"))
				.thenIdle(4)
				.thenExecute(() -> {
					helper.assertTrue(chest.getItem(4).is(Items.DIRT), "the chest got " + chest.getItem(4));
					helper.assertFalse(breaker.isPlugged(), "still plugged");
				})
				.thenSucceed();
	}

	@GameTest(maxTicks = 60)
	public void pluggedMachineGoesOnAfterAReload(GameTestHelper helper) {
		place(helper, POS, MachineKind.BLOCK_BREAKER, Direction.EAST);
		ChestBlockEntity chest = fullChest(helper, OUT);
		helper.setBlock(FRONT, Blocks.DIRT);
		redstone(helper, true);
		helper.startSequence()
				.thenIdle(8)
				.thenExecute(() -> {
					RedPowerHostKit.unloadAndLoad(helper, POS);
					MachineBlockEntity breaker = machine(helper, POS);
					helper.assertTrue(breaker.isPlugged() && breaker.isWaiting() && breaker.isScheduled(), "it forgot what waits");
					helper.assertTrue(breaker.is(Flag.ACTIVE) && breaker.is(Flag.POWERED), "it forgot its flags");
					chest.setItem(4, ItemStack.EMPTY);
				})
				.thenIdle(5)
				.thenExecute(() -> helper.assertTrue(chest.getItem(4).isEmpty(), "it sent before its time"))
				.thenIdle(4)
				.thenExecute(() -> helper.assertTrue(chest.getItem(4).is(Items.DIRT), "the chest got " + chest.getItem(4)))
				.thenSucceed();
	}

	/** Unlike the breaker, a transposer that a pulse left plugged tries again only once the redstone is off. */
	@GameTest(maxTicks = 80)
	public void pluggedTransposerWaitsForTheRedstoneToGoOff(GameTestHelper helper) {
		MachineBlockEntity transposer = place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		ChestBlockEntity to = fullChest(helper, OUT);
		chest(helper, FRONT).setItem(0, new ItemStack(Items.APPLE, 5));
		redstone(helper, true);
		helper.assertTrue(transposer.isPlugged(), "it is not plugged");
		to.setItem(4, ItemStack.EMPTY);
		helper.startSequence()
				.thenIdle(30)
				.thenExecute(() -> {
					helper.assertTrue(to.getItem(4).isEmpty(), "it sent with the redstone on");
					redstone(helper, false);
				})
				.thenIdle(4)
				.thenExecute(() -> helper.assertTrue(to.getItem(4).isEmpty(), "it sent before its time"))
				.thenIdle(3)
				.thenExecute(() -> helper.assertValueEqual(to.getItem(4).getCount(), 1, "apples in the chest"))
				.thenIdle(6)
				.thenExecute(() -> helper.assertFalse(transposer.is(Flag.ACTIVE), "it is still active"))
				.thenSucceed();
	}

	/** Whichever is asked for first. */
	@GameTest(maxTicks = 40)
	public void ofTwoTicksAskedForTheEarliestIsKept(GameTestHelper helper) {
		MachineBlockEntity one = place(helper, POS, MachineKind.TRANSPOSER, Direction.UP);
		MachineBlockEntity other = place(helper, POS.east(2), MachineKind.TRANSPOSER, Direction.UP);
		one.schedule(12);
		one.schedule(4);
		other.schedule(4);
		other.schedule(12);
		helper.startSequence()
				.thenIdle(2)
				.thenExecute(() -> helper.assertTrue(one.isScheduled() && other.isScheduled(), "a tick came too soon"))
				.thenIdle(4)
				.thenExecute(() -> helper.assertFalse(one.isScheduled() || other.isScheduled(), "a later tick was kept"))
				.thenSucceed();
	}

	/** An item that comes back leaves first, before what waits, and counts in the weight. */
	@GameTest(maxTicks = 40)
	public void returnedItemIsTakenAndSentAgain(GameTestHelper helper) {
		MachineBlockEntity transposer = place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		cage(helper);
		TubePort port = TubePort.LOOKUP.find(helper.getLevel(), helper.absolutePos(POS), null);
		int out = Direction.EAST.get3DDataValue();
		TubePort.Travel back = travel(Items.APPLE, 2);
		helper.assertTrue(port.canEnter(out, 2, back) && !port.canEnter(out, 1, back) && !port.canEnter(out, 0, back), "the modes it takes on its output face");
		helper.assertTrue(port.enter(out, 2, back), "it refused what came back");
		helper.assertTrue(transposer.isPlugged() && transposer.is(Flag.ACTIVE), "it is not plugged");
		helper.assertValueEqual(port.weight(out, 2), 1, "weight");
		helper.assertValueEqual(port.weight(out, 1) + port.weight(out ^ 1, 2), 0, "weight of the other questions");
		helper.startSequence()
				.thenIdle(7)
				.thenExecute(() -> {
					helper.assertFalse(transposer.isWaiting() || transposer.isPlugged(), "it still waits");
					assertThrown(helper, Items.APPLE, 2);
				})
				.thenSucceed();
	}

	/** A tube that gives another item back in the middle of the call: it is kept, and leaves with the next tick. */
	@GameTest(maxTicks = 40)
	public void whatComesWhileItSendsIsNotLost(GameTestHelper helper) {
		MachineBlockEntity transposer = place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		int out = Direction.EAST.get3DDataValue();
		List<Item> entered = new ArrayList<>();
		tube(helper, new Tube(true) {
			@Override
			public boolean enter(int side, int mode, Travel item) {
				entered.add(item.stack.getItem());
				if (entered.size() == 1) {
					transposer.enter(out, 2, travel(Items.BREAD, 1));
				}
				return true;
			}
		});
		transposer.queue(new ItemStack(Items.APPLE), 0);
		transposer.drain();
		helper.assertValueEqual(entered, List.of(Items.APPLE), "sent at once");
		helper.assertTrue(transposer.isWaiting(), "the bread is gone");
		helper.startSequence()
				.thenIdle(7)
				.thenExecute(() -> helper.assertValueEqual(entered, List.of(Items.APPLE, Items.BREAD), "sent in the end"))
				.thenSucceed();
	}

	private static TubePort.Travel travel(Item item, int count) {
		TubePort.Travel travel = new TubePort.Travel();
		travel.stack = new ItemStack(item, count);
		travel.mode = 1;
		return travel;
	}

	@GameTest
	public void stackWithDataIsNotMergedIntoAPlainOne(GameTestHelper helper) {
		MachineBlockEntity machine = place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		ChestBlockEntity chest = fullChest(helper, OUT);
		chest.setItem(3, new ItemStack(Items.APPLE, 10));
		ItemStack named = new ItemStack(Items.APPLE, 2);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Mine"));
		ItemStack left = machine.send(named, 0);
		helper.assertTrue(ItemStack.matches(left, named) && left.getCount() == 2, "left of the named apples: " + left);
		helper.assertValueEqual(chest.getItem(3).getCount(), 10, "plain apples");
		helper.assertTrue(machine.send(new ItemStack(Items.APPLE, 2), 0).isEmpty(), "plain apples were refused");
		helper.assertValueEqual(chest.getItem(3).getCount(), 12, "apples after two plain ones");
		chest.setItem(5, ItemStack.EMPTY);
		helper.assertTrue(machine.send(named, 0).isEmpty(), "named apples were refused with a slot empty");
		helper.assertTrue(ItemStack.matches(chest.getItem(5), named), "in the empty slot: " + chest.getItem(5));
		helper.succeed();
	}

	/** The stack stays, nothing is thrown and the chunk beyond does not come. */
	@GameTest(maxTicks = 200)
	public void unloadedFrontCellRefusesTheOutput(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = helper.absolutePos(POS).offset(0, 0, FAR);
		BlockPos last = new BlockPos(far.getX() | 15, far.getY(), (far.getZ() & ~15) + 6);
		RedPowerBorderGameTests.hold(level, last, 0, true);
		helper.runBeforeTestEnd(() -> RedPowerBorderGameTests.hold(level, last, 0, false));
		level.setBlock(last, MachineKind.TRANSPOSER.block().defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		MachineBlockEntity machine = (MachineBlockEntity) level.getBlockEntity(last);
		helper.assertTrue(RedPowerBorderGameTests.gone(level, last.east()), "the chunk beyond is there before the test");
		helper.assertValueEqual(machine.send(new ItemStack(Items.APPLE, 3), 0).getCount(), 3, "apples left");
		helper.assertTrue(RedPowerBorderGameTests.gone(level, last.east()), "the output loaded the chunk beyond");
		// The game itself brings the blocks around when a block tells them; this turn tells nobody.
		level.setBlock(last, machine.getBlockState().setValue(MachineBlock.FACING, Direction.WEST), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		level.setBlock(last.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		level.neighborChanged(last, Blocks.REDSTONE_BLOCK, null);
		helper.assertTrue(machine.is(Flag.POWERED), "the redstone above was not read");
		helper.assertTrue(RedPowerBorderGameTests.gone(level, last.east()), "the chunk beyond was loaded");
		helper.succeed();
	}

	@GameTest
	public void breakingAMachineDropsWhatWaits(GameTestHelper helper) {
		MachineBlockEntity transposer = place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		transposer.queue(new ItemStack(Items.APPLE, 7), 0);
		helper.setBlock(POS, Blocks.AIR);
		helper.assertItemEntityCountIs(Items.APPLE, POS, 2, 7);
		helper.succeed();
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

	/** Plugged, it sends one stack at a time; but a cart takes all that waits in one round. */
	@GameTest(maxTicks = 40)
	public void pluggedTransposerEmptiesItsQueueIntoACart(GameTestHelper helper) {
		MachineBlockEntity transposer = place(helper, POS, MachineKind.TRANSPOSER, Direction.EAST);
		MinecartChest cart = cart(helper, OUT, 0.5);
		for (Item item : List.of(Items.APPLE, Items.BREAD, Items.CARROT)) {
			helper.assertTrue(transposer.enter(Direction.EAST.get3DDataValue(), 2, travel(item, 2)), "it refused what came back");
		}
		helper.assertTrue(transposer.isPlugged() && cart.isEmpty(), "it is not plugged, or it sent before its time");
		helper.startSequence()
				.thenIdle(7)
				.thenExecute(() -> {
					helper.assertValueEqual(cart.countItem(Items.APPLE) + cart.countItem(Items.BREAD) + cart.countItem(Items.CARROT), 6, "items in the cart after one round");
					helper.assertFalse(transposer.isWaiting() || transposer.isPlugged(), "it is still plugged");
				})
				.thenSucceed();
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

	// ---- the buffer ----

	/** By output face and then by face asked, the first of the four slots shown; {@code ALL} for the face that shows the twenty. */
	private static final int ALL = -1;
	private static final int[][] WINDOWS = {
			{0, ALL, 8, 4, 16, 12},
			{ALL, 16, 4, 0, 12, 8},
			{16, 12, 0, ALL, 8, 4},
			{12, 8, ALL, 16, 4, 0},
			{8, 4, 16, 12, 0, ALL},
			{4, 0, 12, 8, ALL, 16}
	};

	/** Puts gravel in by a face until it is refused; how many went in. */
	private static int fill(GameTestHelper helper, BlockPos pos, Direction face) {
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), face);
		try (Transaction transaction = Transaction.openOuter()) {
			int moved = (int) storage.insert(ItemVariant.of(Items.GRAVEL), 10_000, transaction);
			transaction.commit();
			return moved;
		}
	}

	private static List<Integer> occupied(MachineBlockEntity machine) {
		return IntStream.range(0, machine.inventory().getContainerSize()).filter(slot -> !machine.inventory().getItem(slot).isEmpty()).boxed().toList();
	}

	@GameTest
	public void bufferShowsFourSlotsToASideAndTwentyToTheFront(GameTestHelper helper) {
		for (Direction output : Direction.values()) {
			for (Direction face : Direction.values()) {
				helper.setBlock(POS, Blocks.AIR);
				MachineBlockEntity buffer = place(helper, POS, MachineKind.BUFFER_CHEST, output);
				int first = WINDOWS[output.get3DDataValue()][face.get3DDataValue()];
				int from = first == ALL ? 0 : first;
				int count = first == ALL ? 20 : 4;
				String where = "by the face " + face + " with the output " + output;
				helper.assertValueEqual(fill(helper, POS, face), count * 64, "gravel taken " + where);
				helper.assertValueEqual(occupied(buffer), IntStream.range(from, from + count).boxed().toList(), "slots filled " + where);
				buffer.inventory().clearContent();
			}
		}
		helper.succeed();
	}

	@GameTest
	public void bufferKeepsItsItemsAcrossAReload(GameTestHelper helper) {
		MachineBlockEntity before = place(helper, POS, MachineKind.BUFFER_CHEST, Direction.WEST);
		for (int slot = 0; slot < 20; slot++) {
			before.inventory().setItem(slot, new ItemStack(Items.APPLE, slot + 1));
		}
		RedPowerHostKit.unloadAndLoad(helper, POS);
		MachineBlockEntity after = machine(helper, POS);
		helper.assertValueEqual(after.outputFace(), Direction.WEST, "output");
		for (int slot = 0; slot < 20; slot++) {
			ItemStack stack = after.inventory().getItem(slot);
			helper.assertTrue(stack.is(Items.APPLE) && stack.getCount() == slot + 1, "in slot " + slot + ": " + stack);
		}
		helper.succeed();
	}

	@GameTest
	public void breakingABufferDropsItsSlots(GameTestHelper helper) {
		MachineBlockEntity buffer = place(helper, POS, MachineKind.BUFFER_CHEST, Direction.WEST);
		buffer.inventory().setItem(0, new ItemStack(Items.APPLE, 7));
		buffer.inventory().setItem(19, new ItemStack(Items.APPLE, 5));
		helper.setBlock(POS, Blocks.AIR);
		helper.assertItemEntityCountIs(Items.APPLE, POS, 2, 12);
		helper.succeed();
	}

	// ---- the screen ----

	/** A player beside the machine. */
	private static ServerPlayer visitor(GameTestHelper helper) {
		ServerPlayer player = RedPowerMicroKit.recordedPlayer(helper, GameType.SURVIVAL, new EmbeddedChannel());
		player.snapTo(helper.absoluteVec(new Vec3(3.5, 3, 5.5)));
		return player;
	}

	private static void clickOn(GameTestHelper helper, ServerPlayer player) {
		RedPowerMicroKit.click(helper, player, POS, Direction.UP, new Vec3(0.5, 1, 0.5));
	}

	/** Opens the menu with a click and checks how many slots of the machine it has. */
	private static MachineMenu open(GameTestHelper helper, ServerPlayer player, int slots) {
		clickOn(helper, player);
		helper.assertTrue(player.containerMenu instanceof MachineMenu, "no screen opened");
		MachineMenu menu = (MachineMenu) player.containerMenu;
		helper.assertValueEqual(menu.layout().slots().size(), slots, "slots of the layout");
		helper.assertValueEqual(menu.slots.size(), slots + 36, "slots of the menu");
		return menu;
	}

	@GameTest
	public void bufferOpensItsMenu(GameTestHelper helper) {
		MachineBlockEntity buffer = place(helper, POS, MachineKind.BUFFER_CHEST, Direction.WEST);
		buffer.inventory().setItem(6, new ItemStack(Items.APPLE, 7));
		ServerPlayer player = visitor(helper);
		player.setShiftKeyDown(true);
		clickOn(helper, player);
		helper.assertTrue(player.containerMenu == player.inventoryMenu, "it opened for a player who sneaks");
		player.setShiftKeyDown(false);
		MachineMenu menu = open(helper, player, 20);
		helper.assertTrue(menu.getSlot(6).getItem().is(Items.APPLE), "slot 6 shows " + menu.getSlot(6).getItem());
		menu.quickMoveStack(player, 6);
		helper.assertTrue(buffer.inventory().isEmpty() && player.getInventory().getItem(8).getCount() == 7, "the apples did not go to the end of the hotbar");
		menu.quickMoveStack(player, 20 + 35);
		helper.assertValueEqual(buffer.inventory().getItem(0).getCount(), 7, "apples back in the first slot");
		helper.succeed();
	}

	@GameTest
	public void machineWithNoLayoutOpensNothing(GameTestHelper helper) {
		ServerPlayer player = visitor(helper);
		for (MachineKind kind : new MachineKind[] {MachineKind.TRANSPOSER, MachineKind.BLOCK_BREAKER, MachineKind.IGNITER}) {
			place(helper, POS, kind, Direction.WEST);
			clickOn(helper, player);
			helper.assertTrue(player.containerMenu == player.inventoryMenu, kind + " opened a screen");
		}
		helper.succeed();
	}

	/** A work with a pattern of four slots, a stock of four, and all that a screen can have. */
	private static final class Panel implements MachineWork {
		private static final int MODE = 1;
		private static final int COLOUR = 2;
		private static final int SKIP = 3;
		private static final int CURRENT = 9;
		private final Map<Integer, Integer> states = new HashMap<>(Map.of(CURRENT, 2));

		@Override
		public Layout layout() {
			Identifier sheet = Identifier.withDefaultNamespace("dispenser");
			return new Layout(sheet, 166, 60,
					IntStream.range(0, 8).mapToObj(slot -> new Slot(slot, 8 + 18 * slot, 18, slot >= 4)).toList(),
					List.of(new Button(MODE, 100, 50, 14, 14, 3, "mode", 176, 0), new Button(COLOUR, 120, 50, 12, 12, Button.COLOURS, "colour", 176, 0),
							new Button(SKIP, 8, 18, 16, 16, 2, "skip", -1, 0)),
					List.of(new Mark(CURRENT, 2, 6, 16, 20, 20, sheet, 176, 0), new Mark(SKIP, 1, 8, 18, 16, 16, sheet, 176, 20)), 8, 84);
		}

		@Override
		public int button(MachineBlockEntity machine, int id) {
			return states.getOrDefault(id, 0);
		}

		@Override
		public void press(MachineBlockEntity machine, int id, int state) {
			states.put(id, state);
		}
	}

	/** The menu of a {@link Panel} over a buffer, open for the player. */
	private static MachineMenu open(GameTestHelper helper, ServerPlayer player, Panel panel) {
		MachineBlockEntity machine = place(helper, POS, MachineKind.BUFFER_CHEST, Direction.WEST);
		MachineMenu menu = MachineMenu.server(7, player.getInventory(), machine, panel);
		player.containerMenu = menu;
		return menu;
	}

	/** What the server does with a press that a client sends. */
	private static void press(GameTestHelper helper, ServerPlayer player, int containerId, int id, boolean back) {
		MachinePayloads.press(new MachinePayloads.Press(containerId, id, back), new ServerPlayNetworking.Context() {
			@Override
			public MinecraftServer server() {
				return helper.getLevel().getServer();
			}

			@Override
			public ServerPlayer player() {
				return player;
			}

			@Override
			public PacketSender responseSender() {
				// the receiver answers nothing
				return null;
			}
		});
	}

	@GameTest
	public void buttonGoesRoundItsStatesBothWays(GameTestHelper helper) {
		ServerPlayer player = visitor(helper);
		Panel panel = new Panel();
		MachineMenu menu = open(helper, player, panel);
		for (int expected : new int[] {1, 2, 0}) {
			press(helper, player, 7, Panel.MODE, false);
			helper.assertValueEqual(menu.state(Panel.MODE), expected, "mode after a left click");
		}
		press(helper, player, 7, Panel.MODE, true);
		helper.assertValueEqual(menu.state(Panel.MODE), 2, "mode one back from 0");
		press(helper, player, 7, Panel.COLOUR, true);
		helper.assertValueEqual(menu.state(Panel.COLOUR), 16, "colour one back from none");
		press(helper, player, 7, Panel.COLOUR, false);
		helper.assertValueEqual(menu.state(Panel.COLOUR), 0, "colour after the last");
		helper.assertValueEqual(menu.state(Panel.CURRENT), 2, "state of a mark");
		helper.succeed();
	}

	/** No button of that id (a mark has one that is no button), another menu, a player too far, a spectator, a machine that is gone. */
	@GameTest
	public void pressThatIsNotOfTheOpenScreenIsIgnored(GameTestHelper helper) {
		ServerPlayer player = visitor(helper);
		Panel panel = new Panel();
		MachineMenu menu = open(helper, player, panel);
		Map<Integer, Integer> before = Map.copyOf(panel.states);
		for (int id : new int[] {Panel.CURRENT, 0, -1, 4, Integer.MAX_VALUE}) {
			press(helper, player, 7, id, false);
		}
		press(helper, player, 8, Panel.MODE, false);
		Vec3 near = player.position();
		player.snapTo(near.add(0, 0, 8));
		press(helper, player, 7, Panel.MODE, false);
		player.snapTo(near);
		player.gameMode.changeGameModeForPlayer(GameType.SPECTATOR);
		press(helper, player, 7, Panel.MODE, false);
		player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
		player.containerMenu = player.inventoryMenu;
		press(helper, player, 7, Panel.MODE, false);
		player.containerMenu = menu;
		helper.assertValueEqual(panel.states, before, "states after presses that do not count");
		press(helper, player, 7, Panel.MODE, false);
		helper.assertValueEqual(menu.state(Panel.MODE), 1, "mode after a press that counts");
		helper.setBlock(POS, Blocks.AIR);
		press(helper, player, 7, Panel.MODE, false);
		helper.assertValueEqual(menu.state(Panel.MODE), 1, "mode after the machine is gone");
		helper.succeed();
	}

	/** The rest of the stack stays with the player, though the pattern has room; a button over a slot leaves the click to an item. */
	@GameTest
	public void shiftClickFillsOnlyTheSlotsTheLayoutSays(GameTestHelper helper) {
		ServerPlayer player = visitor(helper);
		MachineMenu menu = open(helper, player, new Panel());
		for (int slot = 4; slot < 8; slot++) {
			menu.getSlot(slot).set(new ItemStack(Items.APPLE, 60));
		}
		player.getInventory().setItem(0, new ItemStack(Items.APPLE, 20));
		menu.quickMoveStack(player, 8 + 27);
		helper.assertValueEqual(player.getInventory().getItem(0).getCount(), 4, "apples left to the player");
		helper.assertFalse(menu.getSlot(0).hasItem(), "the pattern was filled");
		MachineWork.Button skip = menu.layout().buttons().get(2);
		helper.assertTrue(menu.takesClick(skip), "a button over an empty slot takes no click");
		menu.setCarried(new ItemStack(Items.APPLE));
		helper.assertFalse(menu.takesClick(skip), "a button takes the click that puts an item in the slot");
		helper.assertTrue(menu.takesClick(menu.layout().buttons().get(0)), "a button away from the slots minds the cursor");
		menu.setCarried(ItemStack.EMPTY);
		menu.getSlot(0).set(new ItemStack(Items.APPLE));
		helper.assertFalse(menu.takesClick(skip), "a button takes the click on an item");
		helper.succeed();
	}

	// ---- the ejector and the relay ----

	/** Nothing by the output face, the nine slots by any other; no tube but at the output, and no item in from it. */
	@GameTest
	public void ejectorAndRelayAreFilledByAllFacesButTheOutput(GameTestHelper helper) {
		for (MachineKind kind : new MachineKind[] {MachineKind.EJECTOR, MachineKind.RELAY}) {
			for (Direction output : Direction.values()) {
				for (Direction face : Direction.values()) {
					helper.setBlock(POS, Blocks.AIR);
					MachineBlockEntity machine = place(helper, POS, kind, output);
					String where = " by the face " + face + " of " + kind + " with the output " + output;
					helper.assertValueEqual(fill(helper, POS, face), face == output ? 0 : 9 * 64, "gravel taken" + where);
					int side = face.get3DDataValue();
					helper.assertValueEqual((machine.sides() >> side & 1) == 1, face == output, "a tube joins" + where);
					helper.assertFalse(machine.canEnter(side, 1, travel(Items.APPLE, 1)), "an item enters" + where);
					machine.inventory().clearContent();
				}
			}
		}
		helper.succeed();
	}

	@GameTest
	public void ejectorAndRelayOpenTheirMenu(GameTestHelper helper) {
		ServerPlayer player = visitor(helper);
		for (MachineKind kind : new MachineKind[] {MachineKind.EJECTOR, MachineKind.RELAY}) {
			place(helper, POS, kind, Direction.EAST);
			open(helper, player, 9);
			player.closeContainer();
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 60)
	public void ejectorSendsOneItemPerPulse(GameTestHelper helper) {
		MachineBlockEntity ejector = place(helper, POS, MachineKind.EJECTOR, Direction.EAST);
		ChestBlockEntity to = chest(helper, OUT);
		ejector.inventory().setItem(3, new ItemStack(Items.APPLE, 5));
		ejector.inventory().setItem(7, new ItemStack(Items.BREAD, 5));
		redstone(helper, true);
		helper.assertValueEqual(to.countItem(Items.APPLE), 1, "apples after a pulse");
		helper.startSequence()
				.thenIdle(15)
				.thenExecute(() -> {
					helper.assertValueEqual(to.countItem(Items.APPLE), 1, "apples while the redstone stays on");
					// Still active: the pulse is lost.
					pulse(helper);
					helper.assertValueEqual(to.countItem(Items.APPLE), 1, "apples after a pulse too soon");
					redstone(helper, false);
				})
				.thenIdle(7)
				.thenExecute(() -> {
					redstone(helper, true);
					helper.assertValueEqual(to.countItem(Items.APPLE), 2, "apples after the second pulse");
					helper.assertValueEqual(ejector.inventory().getItem(3).getCount(), 3, "apples left");
					helper.assertValueEqual(to.countItem(Items.BREAD), 0, "bread");
				})
				.thenSucceed();
	}

	@GameTest(maxTicks = 80)
	public void pluggedEjectorWaitsForTheRedstoneToGoOff(GameTestHelper helper) {
		MachineBlockEntity ejector = place(helper, POS, MachineKind.EJECTOR, Direction.EAST);
		ChestBlockEntity to = fullChest(helper, OUT);
		ejector.inventory().setItem(0, new ItemStack(Items.APPLE, 5));
		redstone(helper, true);
		helper.assertTrue(ejector.isPlugged(), "it is not plugged");
		to.setItem(4, ItemStack.EMPTY);
		helper.startSequence()
				.thenIdle(30)
				.thenExecute(() -> {
					helper.assertTrue(to.getItem(4).isEmpty(), "it sent with the redstone on");
					redstone(helper, false);
				})
				.thenIdle(7)
				.thenExecute(() -> {
					helper.assertValueEqual(to.getItem(4).getCount(), 1, "apples in the chest");
					helper.assertValueEqual(ejector.inventory().getItem(0).getCount(), 4, "apples left");
				})
				.thenSucceed();
	}

	/** A whole stack every 5 ticks, the first at the look of the 10th; redstone does not stop it. */
	@GameTest(maxTicks = 60)
	public void relayPassesItemsOnWithoutAPulse(GameTestHelper helper) {
		MachineBlockEntity relay = place(helper, POS, MachineKind.RELAY, Direction.EAST);
		ChestBlockEntity to = chest(helper, OUT);
		redstone(helper, true);
		relay.inventory().setItem(2, new ItemStack(Items.APPLE, 40));
		relay.inventory().setItem(5, new ItemStack(Items.BREAD, 30));
		long[] first = new long[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertValueEqual(to.countItem(Items.APPLE), 40, "apples"))
				.thenExecute(() -> {
					first[0] = helper.getTick();
					helper.assertTrue(first[0] >= 9 && first[0] <= 12, "the first stack left at tick " + first[0]);
					helper.assertValueEqual(to.countItem(Items.BREAD), 0, "bread with the apples");
				})
				.thenWaitUntil(() -> helper.assertValueEqual(to.countItem(Items.BREAD), 30, "bread"))
				.thenExecute(() -> helper.assertValueEqual(helper.getTick() - first[0], 5L, "ticks between two stacks"))
				.thenIdle(12)
				.thenExecute(() -> helper.assertFalse(relay.is(Flag.ACTIVE), "it is active with nothing to send"))
				.thenSucceed();
	}

	/** The stack that waits is saved apart from the slots, which wait too. */
	@GameTest(maxTicks = 100)
	public void relayPluggedGoesOnAfterAReload(GameTestHelper helper) {
		MachineBlockEntity relay = place(helper, POS, MachineKind.RELAY, Direction.EAST);
		ChestBlockEntity to = fullChest(helper, OUT);
		relay.inventory().setItem(2, new ItemStack(Items.APPLE, 40));
		relay.inventory().setItem(5, new ItemStack(Items.BREAD, 30));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(relay.isPlugged(), "it is not plugged"))
				.thenIdle(12)
				.thenExecute(() -> {
					RedPowerHostKit.unloadAndLoad(helper, POS);
					MachineBlockEntity after = machine(helper, POS);
					helper.assertTrue(after.isPlugged() && after.isWaiting() && after.isScheduled() && after.is(Flag.ACTIVE), "it forgot what waits");
					helper.assertTrue(after.inventory().getItem(2).isEmpty(), "the apples are in the slot too");
					helper.assertValueEqual(after.inventory().getItem(5).getCount(), 30, "bread in the slot");
					to.setItem(4, ItemStack.EMPTY);
					to.setItem(6, ItemStack.EMPTY);
				})
				.thenWaitUntil(() -> helper.assertValueEqual(to.countItem(Items.BREAD), 30, "bread"))
				.thenExecute(() -> helper.assertValueEqual(to.countItem(Items.APPLE), 40, "apples"))
				.thenSucceed();
	}

	/** A painted stack that waits leaves with its colour after a reload. */
	@GameTest(maxTicks = 40)
	public void waitingStackKeepsItsColourAcrossAReload(GameTestHelper helper) {
		MachineBlockEntity relay = place(helper, POS, MachineKind.RELAY, Direction.EAST);
		tube(helper, new Tube(false));
		relay.queue(new ItemStack(Items.APPLE, 3), 11);
		relay.drain();
		helper.assertTrue(relay.isPlugged(), "it is not plugged");
		RedPowerHostKit.unloadAndLoad(helper, POS);
		Tube open = tube(helper, new Tube(true));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(open.entered != null, "nothing came out"))
				.thenExecute(() -> {
					helper.assertValueEqual(open.entered.colour, 11, "colour");
					helper.assertValueEqual(open.entered.stack.getCount(), 3, "apples");
				})
				.thenSucceed();
	}

	@GameTest
	public void breakingAnEjectorDropsItsSlots(GameTestHelper helper) {
		MachineBlockEntity ejector = place(helper, POS, MachineKind.EJECTOR, Direction.EAST);
		ejector.inventory().setItem(8, new ItemStack(Items.APPLE, 7));
		ejector.queue(new ItemStack(Items.APPLE, 2), 0);
		helper.setBlock(POS, Blocks.AIR);
		helper.assertItemEntityCountIs(Items.APPLE, POS, 2, 9);
		helper.succeed();
	}
}
