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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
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
}
