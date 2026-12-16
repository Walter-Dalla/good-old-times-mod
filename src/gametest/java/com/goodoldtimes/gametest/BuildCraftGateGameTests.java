package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.buildcraft.BuildCraftBuilders;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftFactory;
import com.goodoldtimes.buildcraft.EngineBlockEntity;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.BuildCraftFactoryMachines;
import com.goodoldtimes.buildcraft.BuildCraftFluids;
import com.goodoldtimes.buildcraft.BuildCraftGates;
import com.goodoldtimes.buildcraft.FactoryPumpBlockEntity;
import com.goodoldtimes.buildcraft.FillerBlockEntity;
import com.goodoldtimes.buildcraft.GateNeighbourStatements;
import com.goodoldtimes.buildcraft.MiningWellBlockEntity;
import com.goodoldtimes.buildcraft.QuarryBlockEntity;
import com.goodoldtimes.buildcraft.builders.FillerRule;
import com.goodoldtimes.buildcraft.energy.CombustionEngineRule;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.GateMenu;
import com.goodoldtimes.buildcraft.GateStatements;
import com.goodoldtimes.buildcraft.FluidPipeBlockEntity;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.PipeGate;
import com.goodoldtimes.buildcraft.PowerPipeBlockEntity;
import com.goodoldtimes.buildcraft.StructurePipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.gate.GateLogic;
import com.goodoldtimes.buildcraft.gate.Ic2Statements;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.buildcraft.gate.WireColor;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.ic2.ElectricMachineBlockEntity;
import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.GeneratorBlock;
import com.goodoldtimes.ic2.GeneratorBlockEntity;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Generators;
import com.goodoldtimes.ic2.Ic2Machines;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.StorageTier;
import com.goodoldtimes.ic2.generator.GeneratorKind;
import com.goodoldtimes.ic2.machine.MachineKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;

/** In-world checks of the wires and gates on pipes: their state, their clicks, their signal. */
public class BuildCraftGateGameTests {
	/**
	 * A structure pipe saved before it had a block entity loads without one: the level makes it
	 * again the first time it is asked for.
	 */
	@GameTest
	public void structurePipeGetsItsBlockEntityBack(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_STRUCTURE_PIPE));
		BlockPos at = helper.absolutePos(pos);
		helper.getLevel().removeBlockEntity(at);
		BlockEntity entity = helper.getLevel().getBlockEntity(at);
		check(helper, entity instanceof StructurePipeBlockEntity, "the structure pipe came back with " + entity);
		helper.succeed();
	}

	/**
	 * Wires, gate kind, statements and parameters come back after a save and a load; a pipe saved
	 * without them loads bare, and a statement id nobody knows loads as an empty slot.
	 */
	@GameTest
	public void wiresAndGateSurviveSaveAndLoad(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		GenericPipeBlockEntity saved = pipe(helper, pos);
		CompoundTag bare = saved.saveWithoutMetadata(helper.getLevel().registryAccess());
		PipeGate gate = saved.gate();
		gate.addWire(WireColor.RED);
		gate.addWire(WireColor.YELLOW);
		gate.setKind(GateKind.AND_3);
		gate.setTrigger(0, Statements.INVENTORY_CONTAINS);
		gate.setParameter(0, new ItemStack(Items.COBBLESTONE, 5));
		gate.setAction(0, Statements.REDSTONE);
		gate.setTrigger(3, Statements.PIPE_EMPTY);
		gate.setAction(3, Statements.RED_SIGNAL);
		CompoundTag tag = saved.saveWithoutMetadata(helper.getLevel().registryAccess());

		PipeGate loaded = load(helper, pos, tag).gate();
		check(helper, loaded.wires().equals(java.util.Set.of(WireColor.RED, WireColor.YELLOW)), "wires " + loaded.wires());
		check(helper, loaded.kind() == GateKind.AND_3, "kind " + loaded.kind());
		check(helper, loaded.trigger(0) == Statements.INVENTORY_CONTAINS, "trigger 0 " + loaded.trigger(0));
		check(helper, loaded.parameter(0).is(Items.COBBLESTONE) && loaded.parameter(0).getCount() == 1, "parameter 0 " + loaded.parameter(0));
		check(helper, loaded.action(0) == Statements.REDSTONE, "action 0 " + loaded.action(0));
		check(helper, loaded.trigger(3) == Statements.PIPE_EMPTY, "trigger 3 " + loaded.trigger(3));
		check(helper, loaded.action(3) == Statements.RED_SIGNAL, "action 3 " + loaded.action(3));
		for (int slot : new int[] {1, 2, 4, 5, 6, 7}) {
			check(helper, loaded.trigger(slot) == null && loaded.action(slot) == null && loaded.parameter(slot).isEmpty(),
					"slot " + slot + " is not empty");
		}

		PipeGate plain = load(helper, pos, bare).gate();
		check(helper, plain.wires().isEmpty() && plain.kind() == GateKind.NONE, "a bare pipe loads with " + plain.wires() + " and " + plain.kind());

		tag.getCompoundOrEmpty("gate").getListOrEmpty("triggers").set(0, StringTag.valueOf("no_such_trigger"));
		tag.getCompoundOrEmpty("gate").getListOrEmpty("actions").set(3, StringTag.valueOf("no_such_action"));
		PipeGate unknown = load(helper, pos, tag).gate();
		check(helper, unknown.trigger(0) == null && unknown.action(3) == null, "unknown ids load as " + unknown.trigger(0) + " and " + unknown.action(3));
		check(helper, unknown.trigger(3) == Statements.PIPE_EMPTY, "a known id next to unknown ones loads as " + unknown.trigger(3));
		helper.succeed();
	}

	/**
	 * Two red wires clicked on a pipe: the first is used up and set, the second stays in the hand.
	 * The same for two iron AND gates; a gold OR gate on the gated pipe stays in the hand and the
	 * kind does not change. A pipe item clicked on the pipe sets nothing.
	 */
	@GameTest
	public void wireAndGateAreConsumedOnce(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		PipeGate gate = pipe(helper, pos).gate();
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftGates.RED_PIPE_WIRE, 2));
		helper.useBlock(pos, player);
		check(helper, gate.wired(WireColor.RED), "the first wire was not set");
		check(helper, player.getMainHandItem().getCount() == 1, "after the first wire the hand holds " + player.getMainHandItem());
		helper.useBlock(pos, player);
		check(helper, player.getMainHandItem().getCount() == 1, "after the second wire the hand holds " + player.getMainHandItem());
		check(helper, gate.wires().equals(java.util.Set.of(WireColor.RED)), "wires " + gate.wires());

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftGates.IRON_AND_GATE, 2));
		helper.useBlock(pos, player);
		check(helper, gate.kind() == GateKind.AND_2, "the gate was not set: " + gate.kind());
		check(helper, player.getMainHandItem().getCount() == 1, "after the first gate the hand holds " + player.getMainHandItem());
		helper.useBlock(pos, player);
		check(helper, player.getMainHandItem().getCount() == 1, "after the second gate the hand holds " + player.getMainHandItem());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftGates.GOLD_OR_GATE));
		helper.useBlock(pos, player);
		check(helper, player.getMainHandItem().getCount() == 1 && gate.kind() == GateKind.AND_2,
				"a second gate kind changed the pipe to " + gate.kind() + ", hand " + player.getMainHandItem());

		BlockPos bare = new BlockPos(1, 2, 1);
		helper.setBlock(bare, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuildCraftTransport.item(PipeKind.COBBLESTONE_TRANSPORT_PIPE)));
		helper.useBlock(bare, player);
		PipeGate untouched = pipe(helper, bare).gate();
		check(helper, untouched.wires().isEmpty() && !untouched.hasGate(), "a pipe item set " + untouched.wires() + " " + untouched.kind());
		helper.succeed();
	}

	/** A broken pipe drops each of its wires and its gate, besides itself. */
	@GameTest
	public void brokenPipeDropsItsWiresAndGate(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_STRUCTURE_PIPE));
		PipeGate gate = pipe(helper, pos).gate();
		gate.addWire(WireColor.RED);
		gate.addWire(WireColor.GREEN);
		gate.setKind(GateKind.OR_3);
		helper.destroyBlock(pos);
		helper.assertItemEntityCountIs(BuildCraftGates.RED_PIPE_WIRE, pos, 2.0, 1);
		helper.assertItemEntityCountIs(BuildCraftGates.GREEN_PIPE_WIRE, pos, 2.0, 1);
		helper.assertItemEntityCountIs(BuildCraftGates.GOLD_OR_GATE, pos, 2.0, 1);
		helper.assertItemEntityNotPresent(BuildCraftGates.BLUE_PIPE_WIRE, pos, 2.0);
		helper.assertItemEntityNotPresent(BuildCraftGates.YELLOW_PIPE_WIRE, pos, 2.0);
		helper.succeed();
	}

	/** Three joined pipes with a red wire, the first broadcasting on it: 255, 254, 253. */
	@GameTest
	public void wireCarriesTheSignalAlongThreePipes(GameTestHelper helper) {
		BlockPos first = new BlockPos(1, 2, 3);
		BlockPos[] line = {first, first.east(), first.east(2)};
		for (BlockPos pos : line) {
			helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
			pipe(helper, pos).gate().addWire(WireColor.RED);
		}
		pipe(helper, first).gate().setBroadcast(WireColor.RED, true);
		helper.runAfterDelay(5, () -> {
			checkStrengths(helper, line, WireColor.RED, 255, 254, 253);
			check(helper, pipe(helper, line[2]).gate().signal().strength(WireColor.BLUE) == 0, "the blue colour, with no wire, has a signal");
			helper.succeed();
		});
	}

	/**
	 * A stone pipe and a cobblestone pipe do not join, so a wire stops between them; with a structure
	 * pipe between the two, the wire goes through: 255, 254, 253.
	 */
	@GameTest
	public void structurePipeBridgesAWire(GameTestHelper helper) {
		BlockPos stone = new BlockPos(1, 2, 1);
		helper.setBlock(stone, BuildCraftTransport.block(PipeKind.STONE_TRANSPORT_PIPE));
		helper.setBlock(stone.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		BlockPos bridged = new BlockPos(1, 2, 4);
		BlockPos[] line = {bridged, bridged.east(), bridged.east(2)};
		helper.setBlock(line[0], BuildCraftTransport.block(PipeKind.STONE_TRANSPORT_PIPE));
		helper.setBlock(line[1], BuildCraftTransport.block(PipeKind.COBBLESTONE_STRUCTURE_PIPE));
		helper.setBlock(line[2], BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		for (BlockPos pos : new BlockPos[] {stone, stone.east(), line[0], line[1], line[2]}) {
			pipe(helper, pos).gate().addWire(WireColor.BLUE);
		}
		pipe(helper, stone).gate().setBroadcast(WireColor.BLUE, true);
		pipe(helper, line[0]).gate().setBroadcast(WireColor.BLUE, true);
		helper.runAfterDelay(5, () -> {
			checkStrengths(helper, new BlockPos[] {stone, stone.east()}, WireColor.BLUE, 255, 0);
			checkStrengths(helper, line, WireColor.BLUE, 255, 254, 253);
			helper.succeed();
		});
	}

	/**
	 * A gated pipe whose redstone output is on gives 15 to a lamp and to a pipe it does not join,
	 * and nothing to the pipe it is connected to; at the next gate resolution, with no trigger
	 * true, the output goes off again.
	 */
	@GameTest
	public void gatedPipeEmitsRedstoneAwayFromConnectedPipes(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.west(), BuildCraftTransport.block(PipeKind.STONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north(), Blocks.REDSTONE_LAMP);
		helper.runAfterDelay(2, () -> {
			PipeGate gate = pipe(helper, pos).gate();
			gate.setKind(GateKind.SINGLE);
			check(helper, emitted(helper, pos, Direction.NORTH) == 0, "a pipe with its output off gives " + emitted(helper, pos, Direction.NORTH));
			gate.setRedstoneOutput(true);
			check(helper, emitted(helper, pos, Direction.EAST) == 0, "the connected pipe gets " + emitted(helper, pos, Direction.EAST));
			check(helper, emitted(helper, pos, Direction.WEST) == 15, "the pipe it does not join gets " + emitted(helper, pos, Direction.WEST));
			check(helper, emitted(helper, pos, Direction.NORTH) == 15, "the lamp gets " + emitted(helper, pos, Direction.NORTH));
			check(helper, emitted(helper, pos, Direction.UP) == 15, "the air above gets " + emitted(helper, pos, Direction.UP));
			check(helper, helper.getBlockState(pos.north()).getValue(RedstoneLampBlock.LIT), "the lamp is not lit");
			helper.runAfterDelay(GateLogic.PERIOD + 1, () -> {
				check(helper, !gate.redstoneOutput(), "the gate resolution left the output on");
				check(helper, emitted(helper, pos, Direction.NORTH) == 0, "after the resolution the lamp gets " + emitted(helper, pos, Direction.NORTH));
				helper.succeed();
			});
		});
	}

	/**
	 * The update tag of an item, a fluid and a power pipe (the last two write their own) carries the
	 * wires, the gate, the lit wires and whether the gate is active; a bare pipe sends both off.
	 */
	@GameTest
	public void updateTagCarriesTheGateToTheClient(GameTestHelper helper) {
		PipeKind[] kinds = {PipeKind.COBBLESTONE_TRANSPORT_PIPE, PipeKind.COBBLESTONE_WATERPROOF_PIPE, PipeKind.STONE_CONDUCTIVE_PIPE};
		for (int i = 0; i < kinds.length; i++) {
			BlockPos pos = new BlockPos(1 + 2 * i, 2, 1);
			BlockPos bare = new BlockPos(1 + 2 * i, 2, 4);
			helper.setBlock(pos, BuildCraftTransport.block(kinds[i]));
			helper.setBlock(bare, BuildCraftTransport.block(kinds[i]));
			PipeGate gate = pipe(helper, pos).gate();
			gate.addWire(WireColor.BLUE);
			gate.setKind(GateKind.AND_3);
			gate.setAction(0, Statements.BLUE_SIGNAL);
			gate.setBroadcast(WireColor.BLUE, true);
			CompoundTag tag = pipe(helper, pos).getUpdateTag(helper.getLevel().registryAccess());
			String kind = kinds[i].toString();
			check(helper, tag.getByteOr("wires", (byte) 0) == 1 << WireColor.BLUE.ordinal(), kind + ": wires " + tag.getByteOr("wires", (byte) 0));
			check(helper, tag.getByteOr("wires_lit", (byte) 0) == 1 << WireColor.BLUE.ordinal(), kind + ": lit " + tag.getByteOr("wires_lit", (byte) 0));
			check(helper, tag.getBooleanOr("gate_active", false), kind + ": the gate is not active in the update tag");
			check(helper, tag.getCompoundOrEmpty("gate").getStringOr("kind", "").equals("AND_3"), kind + ": gate " + tag.getCompoundOrEmpty("gate"));
			check(helper, tag.getCompoundOrEmpty("gate").getListOrEmpty("actions").getStringOr(0, "").equals("blue_signal"),
					kind + ": actions " + tag.getCompoundOrEmpty("gate"));
			CompoundTag plain = pipe(helper, bare).getUpdateTag(helper.getLevel().registryAccess());
			check(helper, plain.getByteOr("wires_lit", (byte) 1) == 0 && !plain.getBooleanOr("gate_active", true),
					kind + ": a bare pipe sends " + plain);
		}
		helper.succeed();
	}

	/**
	 * A cobblestone item put in a gated pipe: the items trigger holds, with no parameter and with
	 * cobblestone, not with diamond, and the pipe is no longer empty; a bare pipe beside reads empty.
	 */
	@GameTest
	public void pipeItemsTriggerSeesATravellingItem(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 2, 1);
		BlockPos other = new BlockPos(4, 2, 1);
		helper.setBlock(pos.north(), Blocks.CHEST);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(other, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		PipeGate gate = pipe.gate();
		gate.setKind(GateKind.AND_3);
		gate.setTrigger(0, Statements.PIPE_ITEMS);
		gate.setTrigger(1, Statements.PIPE_ITEMS);
		gate.setParameter(1, new ItemStack(Items.COBBLESTONE));
		gate.setTrigger(2, Statements.PIPE_ITEMS);
		gate.setParameter(2, new ItemStack(Items.DIAMOND));
		gate.setTrigger(3, Statements.PIPE_EMPTY);
		check(helper, !gate.triggerValue(0) && gate.triggerValue(3), "before any item: items " + gate.triggerValue(0) + ", empty " + gate.triggerValue(3));

		check(helper, BuildCraftItemPipeGameTests.insert(helper, pos, Direction.NORTH, new ItemStack(Items.COBBLESTONE)) == 1, "the pipe did not take the item");
		check(helper, gate.triggerValue(0), "the items trigger without parameter does not see the item");
		check(helper, gate.triggerValue(1), "the items trigger with cobblestone does not see the item");
		check(helper, !gate.triggerValue(2), "the items trigger with diamond sees the cobblestone");
		check(helper, !gate.triggerValue(3), "the pipe reads empty with an item in it");
		GenericPipeBlockEntity bare = pipe(helper, other);
		check(helper, GateStatements.active(bare, Statements.PIPE_EMPTY, ItemStack.EMPTY), "the bare pipe is not empty");
		check(helper, !GateStatements.active(bare, Statements.PIPE_ITEMS, ItemStack.EMPTY), "the bare pipe has items");
		check(helper, !GateStatements.active(pipe, Statements.PIPE_LIQUIDS, ItemStack.EMPTY), "the item pipe carries liquid");
		helper.succeed();
	}

	/**
	 * A waterproof pipe between a tank that refuses everything: empty at first (pipe_empty holds,
	 * pipe_liquids does not); once water shows in a face section, pipe_liquids holds with no
	 * parameter, with a water bucket and with an item holding no liquid, not with a lava bucket, and
	 * pipe_empty no longer holds.
	 */
	@GameTest(maxTicks = 100)
	public void pipeLiquidsTriggerSeesTheLiquid(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		BuildCraftFluidPipeGameTests.tank(helper, pos.west(), 0);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.STONE_WATERPROOF_PIPE));
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		check(helper, GateStatements.active(pipe, Statements.PIPE_EMPTY, ItemStack.EMPTY), "the new pipe is not empty");
		check(helper, !GateStatements.active(pipe, Statements.PIPE_LIQUIDS, ItemStack.EMPTY), "the new pipe carries liquid");
		Storage<FluidVariant> inlet = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.WEST);
		check(helper, inlet != null, "no fluid storage on the face on the tank");
		try (Transaction transaction = Transaction.openOuter()) {
			check(helper, inlet.insert(FluidVariant.of(Fluids.WATER), 100 * FluidPipeBlockEntity.DROPLETS_PER_UNIT, transaction) > 0, "the pipe took no water");
			transaction.commit();
		}
		helper.succeedWhen(() -> {
			check(helper, GateStatements.active(pipe, Statements.PIPE_LIQUIDS, ItemStack.EMPTY), "no water seen yet");
			check(helper, GateStatements.active(pipe, Statements.PIPE_LIQUIDS, new ItemStack(Items.WATER_BUCKET)), "the water bucket does not match");
			check(helper, GateStatements.active(pipe, Statements.PIPE_LIQUIDS, new ItemStack(Items.COBBLESTONE)), "an item with no liquid does not match any");
			check(helper, !GateStatements.active(pipe, Statements.PIPE_LIQUIDS, new ItemStack(Items.LAVA_BUCKET)), "the lava bucket matches water");
			check(helper, !GateStatements.active(pipe, Statements.PIPE_EMPTY, ItemStack.EMPTY), "the pipe with water reads empty");
			check(helper, !GateStatements.active(pipe, Statements.PIPE_ENERGY, ItemStack.EMPTY), "the liquid pipe carries energy");
		});
	}

	/**
	 * A conductive pipe before a test receiver: empty at first (pipe_empty holds, pipe_energy does
	 * not); while MJ goes through it, pipe_energy holds and pipe_empty does not.
	 */
	@GameTest(maxTicks = 100)
	public void pipeEnergyTriggerSeesThePower(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.STONE_CONDUCTIVE_PIPE));
		BuildCraftPowerPipeGameTests.receiver(helper, pos.east(), new BuildCraftPowerPipeGameTests.TestReceiver(100));
		PowerPipeBlockEntity pipe = BuildCraftPowerPipeGameTests.pipeAt(helper, pos);
		check(helper, GateStatements.active(pipe, Statements.PIPE_EMPTY, ItemStack.EMPTY), "the new pipe is not empty");
		check(helper, !GateStatements.active(pipe, Statements.PIPE_ENERGY, ItemStack.EMPTY), "the new pipe carries energy");
		helper.onEachTick(() -> pipe.rule().receive(MjSide.WEST, 10.0, helper.getLevel().getGameTime()));
		helper.succeedWhen(() -> {
			check(helper, GateStatements.active(pipe, Statements.PIPE_ENERGY, ItemStack.EMPTY), "no power seen yet");
			check(helper, !GateStatements.active(pipe, Statements.PIPE_EMPTY, ItemStack.EMPTY), "the pipe with power reads empty");
			check(helper, !GateStatements.active(pipe, Statements.PIPE_ITEMS, ItemStack.EMPTY), "the power pipe carries items");
		});
	}

	/**
	 * The neighbour path, with a test trigger and action offered by a test provider for sponges: a
	 * gated pipe with a dry sponge on two sides and a pipe on a third lists its own statements first
	 * and the test ones once, after them; the test trigger (true for a wet sponge or any block entity)
	 * ignores the neighbouring pipe and holds once one sponge is wet. A pipe without a gate offers
	 * nothing.
	 */
	@GameTest
	public void neighbourTriggerReadsTheBlocksBesideThePipe(GameTestHelper helper) {
		TestNeighbour.register();
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north(), Blocks.SPONGE);
		helper.setBlock(pos.south(), Blocks.SPONGE);
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		BlockPos at = helper.absolutePos(pos);
		check(helper, GateStatements.offeredTriggers(helper.getLevel(), at).isEmpty(), "a pipe without a gate offers triggers");
		pipe.gate().setKind(GateKind.SINGLE);

		List<Statements.Trigger> triggers = GateStatements.offeredTriggers(helper.getLevel(), at);
		List<Statements.Trigger> own = GateStatements.pipeTriggers(pipe);
		check(helper, triggers.subList(0, own.size()).equals(own), "the pipe's triggers do not come first: " + triggers);
		check(helper, triggers.size() == own.size() + 1 && triggers.getLast().equals(TestNeighbour.TRIGGER), "offered triggers " + triggers);
		List<Statements.Action> actions = GateStatements.offeredActions(helper.getLevel(), at);
		List<Statements.Action> ownActions = GateStatements.pipeActions(pipe);
		check(helper, actions.subList(0, ownActions.size()).equals(ownActions), "the pipe's actions do not come first: " + actions);
		check(helper, actions.size() == ownActions.size() + 1 && actions.getLast().equals(TestNeighbour.ACTION), "offered actions " + actions);

		pipe.gate().setTrigger(0, TestNeighbour.TRIGGER);
		check(helper, !GateStatements.isPipeTrigger(TestNeighbour.TRIGGER), "the test trigger reads the pipe");
		check(helper, !pipe.gate().triggerValue(0), "the neighbouring pipe or a dry sponge made the trigger hold");
		helper.setBlock(pos.south(), Blocks.WET_SPONGE);
		check(helper, pipe.gate().triggerValue(0), "the wet sponge does not make the trigger hold");
		helper.succeed();
	}

	/** A test-only trigger and action, read and offered for sponges; registered once, outside the statement registries. */
	private static final class TestNeighbour {
		static final Statements.Trigger TRIGGER = new Statements.Trigger("gametest_wet_neighbour", false);
		static final Statements.Action ACTION = new Statements.Action("gametest_neighbour_action");

		static {
			GateStatements.registerNeighbourTrigger(TRIGGER, (neighbour, parameter) -> neighbour.state().is(Blocks.WET_SPONGE) || neighbour.entity() != null);
			GateStatements.registerNeighbourProvider(new GateStatements.NeighbourProvider() {
				@Override
				public List<Statements.Trigger> triggers(GateStatements.Neighbour neighbour) {
					return sponge(neighbour) ? List.of(TRIGGER) : List.of();
				}

				@Override
				public List<Statements.Action> actions(GateStatements.Neighbour neighbour) {
					return sponge(neighbour) ? List.of(ACTION) : List.of();
				}
			});
		}

		/** Runs the class's registration (once, on first use). */
		static void register() {
		}

		private static boolean sponge(GateStatements.Neighbour neighbour) {
			return neighbour.state().is(Blocks.SPONGE) || neighbour.state().is(Blocks.WET_SPONGE);
		}
	}

	/**
	 * A red wire along two pipes, the second with an iron gate: its red signal trigger holds while
	 * the first pipe broadcasts and drops when it stops; the inactive trigger the other way round.
	 */
	@GameTest
	public void signalTriggerFollowsTheWire(GameTestHelper helper) {
		BlockPos first = new BlockPos(1, 2, 1);
		BlockPos second = first.east();
		for (BlockPos pos : new BlockPos[] {first, second}) {
			helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
			pipe(helper, pos).gate().addWire(WireColor.RED);
		}
		PipeGate gate = pipe(helper, second).gate();
		gate.setKind(GateKind.AND_2);
		gate.setTrigger(0, Statements.RED_SIGNAL_ACTIVE);
		gate.setTrigger(1, Statements.RED_SIGNAL_INACTIVE);
		check(helper, GateStatements.pipeTriggers(pipe(helper, second)).contains(Statements.RED_SIGNAL_ACTIVE), "the iron gate does not offer the red signal");
		check(helper, !gate.triggerValue(0) && gate.triggerValue(1), "with no signal: active " + gate.triggerValue(0) + ", inactive " + gate.triggerValue(1));
		pipe(helper, first).gate().setBroadcast(WireColor.RED, true);
		helper.runAfterDelay(5, () -> {
			check(helper, gate.triggerValue(0) && !gate.triggerValue(1), "while broadcasting: active " + gate.triggerValue(0) + ", inactive " + gate.triggerValue(1));
			pipe(helper, first).gate().setBroadcast(WireColor.RED, false);
			helper.runAfterDelay(5, () -> {
				check(helper, !gate.triggerValue(0) && gate.triggerValue(1), "after the broadcast: active " + gate.triggerValue(0) + ", inactive " + gate.triggerValue(1));
				helper.succeed();
			});
		});
	}

	/**
	 * A simple gate set through its menu to trigger {@code redstone_active} and action
	 * {@code redstone}: with the lever beside the pipe off, the lamp on the other side stays dark;
	 * within 10 ticks of pulling the lever, it lights.
	 */
	@GameTest(maxTicks = 100)
	public void gateTurnsRedstoneInputIntoRedstoneOutput(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 3, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.east(), Blocks.REDSTONE_LAMP);
		lever(helper, pos.west());
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		GateMenu menu = menu(helper, pipe);
		choose(helper, menu, 0, Statements.REDSTONE_ACTIVE, Statements.REDSTONE);
		helper.runAfterDelay(GateLogic.PERIOD + 1, () -> {
			check(helper, !helper.getBlockState(pos.east()).getValue(RedstoneLampBlock.LIT), "the lamp is lit with the lever off");
			helper.pullLever(pos.west());
			helper.runAfterDelay(GateLogic.PERIOD, () -> {
				check(helper, helper.getBlockState(pos.east()).getValue(RedstoneLampBlock.LIT), "the lamp is not lit 10 ticks after the lever");
				helper.succeed();
			});
		});
	}

	/**
	 * A gold gate beside a chest holding cobblestone, its menu opened by a mock player: one tick
	 * later the menu's synced mask lights {@code inventory_contains} (slot 0), not
	 * {@code inventory_empty} (slot 1), as the server reads the chest; the client screen draws
	 * from that mask.
	 */
	@GameTest(maxTicks = 20)
	public void gateMenuSyncsWhichTriggersHold(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 2, 1);
		helper.setBlock(pos.north(), Blocks.CHEST);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		BlockEntity chest = helper.getLevel().getBlockEntity(helper.absolutePos(pos.north()));
		check(helper, chest instanceof ChestBlockEntity, "no chest: " + chest);
		((ChestBlockEntity) chest).setItem(0, new ItemStack(Items.COBBLESTONE));
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		PipeGate gate = pipe.gate();
		gate.setKind(GateKind.AND_3);
		gate.setTrigger(0, Statements.INVENTORY_CONTAINS);
		gate.setTrigger(1, Statements.INVENTORY_EMPTY);
		GateMenu menu = menu(helper, pipe);
		helper.runAfterDelay(1, () -> {
			check(helper, menu.lit(0), "inventory_contains is not lit beside a chest with cobblestone");
			check(helper, !menu.lit(1), "inventory_empty is lit beside a chest with cobblestone");
			check(helper, !menu.lit(2) && !menu.lit(3), "an empty trigger slot is lit");
			helper.succeed();
		});
	}

	/**
	 * An iron AND gate with {@code redstone_active} and {@code pipe_empty} on the redstone action:
	 * the empty pipe alone leaves the output off; with the lever on too, it goes on.
	 */
	@GameTest(maxTicks = 100)
	public void andGateNeedsBothTriggers(GameTestHelper helper) {
		twoTriggers(helper, GateKind.AND_2, Statements.PIPE_EMPTY, false, true);
	}

	/**
	 * An iron OR gate with {@code redstone_active} and {@code pipe_items} on the redstone action:
	 * neither holds and the output is off; the lever alone turns it on.
	 */
	@GameTest(maxTicks = 100)
	public void orGateNeedsOne(GameTestHelper helper) {
		twoTriggers(helper, GateKind.OR_2, Statements.PIPE_ITEMS, false, true);
	}

	/**
	 * A gated pipe with {@code redstone_active} and {@code other} (always the same value in the test)
	 * on the redstone action, read before and after pulling the lever beside it.
	 */
	private static void twoTriggers(GameTestHelper helper, GateKind kind, Statements.Trigger other, boolean before, boolean after) {
		BlockPos pos = new BlockPos(3, 3, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		lever(helper, pos.west());
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(kind);
		GateMenu menu = menu(helper, pipe);
		choose(helper, menu, 0, Statements.REDSTONE_ACTIVE, Statements.REDSTONE);
		choose(helper, menu, 1, other, Statements.REDSTONE);
		helper.runAfterDelay(GateLogic.PERIOD + 1, () -> {
			check(helper, pipe.gate().redstoneOutput() == before, kind + " with the lever off gives " + pipe.gate().redstoneOutput());
			helper.pullLever(pos.west());
			helper.runAfterDelay(GateLogic.PERIOD + 1, () -> {
				check(helper, pipe.gate().redstoneOutput() == after, kind + " with the lever on gives " + pipe.gate().redstoneOutput());
				helper.succeed();
			});
		});
	}

	/**
	 * An iron gate on a pipe with a red wire, action {@code red_signal} on {@code redstone_inactive}
	 * (no redstone around): the next pipe with a red wire reads 254.
	 */
	@GameTest
	public void gateActionLightsTheWire(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 3, 3);
		BlockPos next = pos.east();
		for (BlockPos at : new BlockPos[] {pos, next}) {
			helper.setBlock(at, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
			pipe(helper, at).gate().addWire(WireColor.RED);
		}
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.AND_2);
		GateMenu menu = menu(helper, pipe);
		choose(helper, menu, 0, Statements.REDSTONE_INACTIVE, Statements.RED_SIGNAL);
		helper.runAfterDelay(GateLogic.PERIOD + 5, () -> {
			checkStrengths(helper, new BlockPos[] {pos, next}, WireColor.RED, 255, 254);
			helper.succeed();
		});
	}

	/**
	 * The menu refuses a slot beyond the gate's count, an index outside the offered list, a
	 * parameter on a gate without parameter slots or for a trigger without parameter; it takes a
	 * parameter as one item of the cursor's kind without using it, and a new trigger empties it.
	 */
	@GameTest
	public void menuRefusesASlotBeyondTheKind(GameTestHelper helper) {
		BlockPos single = new BlockPos(1, 3, 1);
		helper.setBlock(single, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		GenericPipeBlockEntity singlePipe = pipe(helper, single);
		singlePipe.gate().setKind(GateKind.SINGLE);
		GateMenu menu = menu(helper, singlePipe);
		int redstone = menu.offeredTriggers().indexOf(Statements.REDSTONE_ACTIVE);
		int items = menu.offeredTriggers().indexOf(Statements.PIPE_ITEMS);
		check(helper, redstone >= 0 && items >= 0, "the simple gate offers " + menu.offeredTriggers());
		check(helper, !click(helper, menu, GateMenu.triggerButton(1, redstone)), "slot 1 of a simple gate took a trigger");
		check(helper, !click(helper, menu, GateMenu.actionButton(1, 0)), "slot 1 of a simple gate took an action");
		check(helper, singlePipe.gate().trigger(1) == null && singlePipe.gate().action(1) == null, "slot 1 was set");
		check(helper, !click(helper, menu, GateMenu.triggerButton(0, menu.offeredTriggers().size())), "an index past the list was taken");
		check(helper, click(helper, menu, GateMenu.triggerButton(0, items)), "slot 0 refused the items trigger");
		menu.setCarried(new ItemStack(Items.COBBLESTONE, 5));
		check(helper, !click(helper, menu, GateMenu.parameterButton(0)), "a simple gate took a parameter");

		BlockPos gold = new BlockPos(4, 3, 1);
		helper.setBlock(gold, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		GenericPipeBlockEntity goldPipe = pipe(helper, gold);
		goldPipe.gate().setKind(GateKind.AND_3);
		GateMenu goldMenu = menu(helper, goldPipe);
		goldMenu.setCarried(new ItemStack(Items.COBBLESTONE, 5));
		check(helper, click(helper, goldMenu, GateMenu.triggerButton(3, goldMenu.offeredTriggers().indexOf(Statements.PIPE_EMPTY))),
				"slot 3 of a gold gate refused a trigger");
		check(helper, !click(helper, goldMenu, GateMenu.parameterButton(3)), "pipe_empty took a parameter");
		check(helper, !click(helper, goldMenu, GateMenu.triggerButton(4, 0)), "slot 4 of a gold gate took a trigger");
		check(helper, click(helper, goldMenu, GateMenu.triggerButton(0, goldMenu.offeredTriggers().indexOf(Statements.PIPE_ITEMS))),
				"slot 0 of a gold gate refused the items trigger");
		check(helper, click(helper, goldMenu, GateMenu.parameterButton(0)), "the items trigger refused a parameter");
		ItemStack parameter = goldPipe.gate().parameter(0);
		check(helper, parameter.is(Items.COBBLESTONE) && parameter.getCount() == 1, "parameter " + parameter);
		check(helper, goldMenu.getCarried().getCount() == 5, "the cursor holds " + goldMenu.getCarried());
		click(helper, goldMenu, GateMenu.triggerButton(0, goldMenu.offeredTriggers().indexOf(Statements.PIPE_EMPTY)));
		check(helper, goldPipe.gate().trigger(0) == Statements.PIPE_EMPTY && goldPipe.gate().parameter(0).isEmpty(),
				"a new trigger kept the parameter " + goldPipe.gate().parameter(0));
		check(helper, click(helper, goldMenu, GateMenu.triggerButton(0, GateMenu.CLEAR)) && goldPipe.gate().trigger(0) == null,
				"clear left " + goldPipe.gate().trigger(0));
		helper.succeed();
	}

	/**
	 * A provider registered by the test, twice, that offers one trigger (always true) and one action
	 * on golden transport pipes only, beside a trigger and an action every pipe already offers.
	 */
	private static final class TestPipeProvider implements GateStatements.PipeProvider {
		static final Statements.Trigger TRIGGER = new Statements.Trigger("gametest_golden_pipe", false);
		static final Statements.Action ACTION = new Statements.Action("gametest_golden_action");

		static {
			GateStatements.registerPipeTrigger(TRIGGER, (pipe, parameter) -> true);
			TestPipeProvider provider = new TestPipeProvider();
			GateStatements.registerPipeProvider(provider);
			GateStatements.registerPipeProvider(provider);
		}

		/** Runs the class's registration (once, on first use). */
		static void register() {
		}

		@Override
		public List<Statements.Trigger> triggers(GenericPipeBlockEntity pipe) {
			return pipe.kind() == PipeKind.GOLDEN_TRANSPORT_PIPE ? List.of(Statements.PIPE_EMPTY, TRIGGER) : List.of();
		}

		@Override
		public List<Statements.Action> actions(GenericPipeBlockEntity pipe) {
			return pipe.kind() == PipeKind.GOLDEN_TRANSPORT_PIPE ? List.of(Statements.REDSTONE, ACTION) : List.of();
		}
	}

	/**
	 * A golden and a cobblestone pipe side by side, each with a simple gate: the golden one offers the
	 * provider's statements, once, after the ones it had; the cobblestone one, and a golden pipe
	 * without a gate, do not.
	 */
	@GameTest
	public void pipeProviderOffersItsStatementsOnThatPipeOnly(GameTestHelper helper) {
		TestPipeProvider.register();
		BlockPos golden = new BlockPos(2, 2, 2);
		BlockPos cobblestone = golden.east();
		BlockPos bare = golden.west();
		helper.setBlock(golden, BuildCraftTransport.block(PipeKind.GOLDEN_TRANSPORT_PIPE));
		helper.setBlock(cobblestone, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(bare, BuildCraftTransport.block(PipeKind.GOLDEN_TRANSPORT_PIPE));
		pipe(helper, golden).gate().setKind(GateKind.SINGLE);
		pipe(helper, cobblestone).gate().setKind(GateKind.SINGLE);

		List<Statements.Trigger> triggers = GateStatements.offeredTriggers(helper.getLevel(), helper.absolutePos(golden));
		List<Statements.Action> actions = GateStatements.offeredActions(helper.getLevel(), helper.absolutePos(golden));
		List<Statements.Trigger> plainTriggers = GateStatements.offeredTriggers(helper.getLevel(), helper.absolutePos(cobblestone));
		List<Statements.Action> plainActions = GateStatements.offeredActions(helper.getLevel(), helper.absolutePos(cobblestone));
		check(helper, !plainTriggers.isEmpty() && !plainTriggers.contains(TestPipeProvider.TRIGGER), "the cobblestone pipe offers " + plainTriggers);
		check(helper, plainActions.equals(List.of(Statements.REDSTONE)), "the cobblestone pipe offers " + plainActions);
		// Both carry items, so the golden pipe offers the same and then the provider's own.
		List<Statements.Trigger> expected = new ArrayList<>(plainTriggers);
		expected.add(TestPipeProvider.TRIGGER);
		check(helper, triggers.equals(expected), "the golden pipe offers " + triggers);
		check(helper, actions.equals(List.of(Statements.REDSTONE, TestPipeProvider.ACTION)), "the golden pipe offers " + actions);
		check(helper, GateStatements.pipeTriggers(pipe(helper, bare)).isEmpty() && GateStatements.pipeActions(pipe(helper, bare)).isEmpty(),
				"a pipe without a gate offers statements");
		helper.succeed();
	}

	/** The menu of a gate on a golden pipe takes the provider's trigger and action; the trigger reads true. */
	@GameTest
	public void pipeProviderStatementCanBeChosenInTheGateMenu(GameTestHelper helper) {
		TestPipeProvider.register();
		BlockPos pos = new BlockPos(2, 2, 2);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.GOLDEN_TRANSPORT_PIPE));
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		choose(helper, menu(helper, pipe), 0, TestPipeProvider.TRIGGER, TestPipeProvider.ACTION);
		check(helper, pipe.gate().trigger(0) == TestPipeProvider.TRIGGER && pipe.gate().action(0) == TestPipeProvider.ACTION,
				"the slot holds " + pipe.gate().trigger(0) + " and " + pipe.gate().action(0));
		check(helper, pipe.gate().triggerValue(0), "the provider's trigger does not hold");
		helper.succeed();
	}

	/**
	 * The pipe hears its own gate: the actions that hold at each resolution, an empty list when none
	 * does, one last empty list after the gate is gone, and nothing without a gate.
	 */
	@GameTest(maxTicks = 100)
	public void gateGivesThePipeItsActions(GameTestHelper helper) {
		TestPipeProvider.register();
		BlockPos pos = new BlockPos(2, 2, 2);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.GOLDEN_TRANSPORT_PIPE));
		HearingPipe pipe = new HearingPipe(helper.absolutePos(pos), helper.getBlockState(pos));
		helper.getLevel().setBlockEntity(pipe);
		CompoundTag bare = pipe.saveWithFullMetadata(helper.getLevel().registryAccess());
		helper.runAfterDelay(GateLogic.PERIOD + 1, () -> {
			check(helper, pipe.heard.isEmpty(), "with no gate the pipe heard " + pipe.heard);
			pipe.gate().setKind(GateKind.AND_2);
			pipe.gate().setTrigger(0, TestPipeProvider.TRIGGER);
			pipe.gate().setAction(0, TestPipeProvider.ACTION);
			pipe.gate().setTrigger(1, TestPipeProvider.TRIGGER);
			pipe.gate().setAction(1, Statements.REDSTONE);
			helper.runAfterDelay(GateLogic.PERIOD, () -> {
				check(helper, pipe.heard.equals(List.of(List.of(Statements.REDSTONE, TestPipeProvider.ACTION))), "the pipe heard " + pipe.heard);
				pipe.heard.clear();
				pipe.gate().setTrigger(0, null);
				pipe.gate().setTrigger(1, null);
				helper.runAfterDelay(GateLogic.PERIOD, () -> {
					check(helper, pipe.heard.equals(List.of(List.of())), "with no action the pipe heard " + pipe.heard);
					pipe.heard.clear();
					pipe.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), bare));
					helper.runAfterDelay(3 * GateLogic.PERIOD, () -> {
						check(helper, pipe.heard.equals(List.of(List.of())), "without its gate the pipe heard " + pipe.heard);
						helper.succeed();
					});
				});
			});
		});
	}

	/** Keeps what its gate tells it. */
	private static final class HearingPipe extends ItemPipeBlockEntity {
		private final List<List<Statements.Action>> heard = new ArrayList<>();

		HearingPipe(BlockPos pos, BlockState state) {
			super(pos, state);
		}

		@Override
		public void gateActions(List<Statements.Action> active) {
			heard.add(active);
		}
	}

	/** Puts the offered {@code trigger} and {@code action} in {@code slot} through the menu's buttons. */
	private static void choose(GameTestHelper helper, GateMenu menu, int slot, Statements.Trigger trigger, Statements.Action action) {
		int t = menu.offeredTriggers().indexOf(trigger);
		int a = menu.offeredActions().indexOf(action);
		check(helper, t >= 0 && a >= 0, trigger.id() + " or " + action.id() + " is not offered: " + menu.offeredTriggers() + " " + menu.offeredActions());
		check(helper, click(helper, menu, GateMenu.triggerButton(slot, t)), "the menu refused " + trigger.id());
		check(helper, click(helper, menu, GateMenu.actionButton(slot, a)), "the menu refused " + action.id());
	}

	/** Presses the menu button {@code id} as a mock player. */
	private static boolean click(GameTestHelper helper, GateMenu menu, int id) {
		return menu.clickMenuButton(helper.makeMockPlayer(GameType.SURVIVAL), id);
	}

	/**
	 * A chest beside a gated pipe offers the four inventory triggers. Empty: empty and space hold,
	 * contains and full do not; one cobblestone: contains holds, and with a dirt parameter it does
	 * not. Every slot with 63 cobblestone: full holds; space holds for a cobblestone parameter (a
	 * stack not full) and not for dirt.
	 */
	@GameTest
	public void inventoryTriggersFollowAChest(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north(), Blocks.CHEST);
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		List<Statements.Trigger> offered = GateStatements.offeredTriggers(helper.getLevel(), helper.absolutePos(pos));
		check(helper, offered.containsAll(GateNeighbourStatements.INVENTORY), "a chest does not offer the inventory triggers: " + offered);
		check(helper, !offered.contains(Statements.LIQUID_EMPTY), "a chest offers the liquid triggers: " + offered);

		ItemStack none = ItemStack.EMPTY;
		ItemStack dirt = new ItemStack(Items.DIRT);
		ItemStack cobblestone = new ItemStack(Items.COBBLESTONE);
		reads(helper, pipe, Statements.INVENTORY_EMPTY, none, true);
		reads(helper, pipe, Statements.INVENTORY_SPACE, none, true);
		reads(helper, pipe, Statements.INVENTORY_CONTAINS, none, false);
		reads(helper, pipe, Statements.INVENTORY_FULL, none, false);

		ChestBlockEntity chest = helper.getBlockEntity(pos.north(), ChestBlockEntity.class);
		chest.setItem(0, new ItemStack(Items.COBBLESTONE));
		reads(helper, pipe, Statements.INVENTORY_CONTAINS, none, true);
		reads(helper, pipe, Statements.INVENTORY_EMPTY, none, false);
		reads(helper, pipe, Statements.INVENTORY_CONTAINS, cobblestone, true);
		reads(helper, pipe, Statements.INVENTORY_CONTAINS, dirt, false);

		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			chest.setItem(slot, new ItemStack(Items.COBBLESTONE, 63));
		}
		reads(helper, pipe, Statements.INVENTORY_FULL, none, true);
		reads(helper, pipe, Statements.INVENTORY_SPACE, none, false);
		reads(helper, pipe, Statements.INVENTORY_SPACE, cobblestone, true);
		reads(helper, pipe, Statements.INVENTORY_SPACE, dirt, false);
		helper.succeed();
	}

	/**
	 * A tank beside a gated pipe offers the four liquid triggers. Empty: empty and space hold. One
	 * bucket of water: contains holds, also for a water bucket parameter, not for a lava bucket;
	 * space holds for water and not for lava. Filled to the top: full holds and space does not.
	 */
	@GameTest
	public void liquidTriggersFollowATank(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north(), BuildCraftFactoryMachines.TANK);
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		List<Statements.Trigger> offered = GateStatements.offeredTriggers(helper.getLevel(), helper.absolutePos(pos));
		check(helper, offered.containsAll(GateNeighbourStatements.LIQUID), "a tank does not offer the liquid triggers: " + offered);
		check(helper, !offered.contains(Statements.INVENTORY_EMPTY), "a tank offers the inventory triggers: " + offered);

		ItemStack none = ItemStack.EMPTY;
		ItemStack water = new ItemStack(Items.WATER_BUCKET);
		ItemStack lava = new ItemStack(Items.LAVA_BUCKET);
		reads(helper, pipe, Statements.LIQUID_EMPTY, none, true);
		reads(helper, pipe, Statements.LIQUID_SPACE, none, true);
		reads(helper, pipe, Statements.LIQUID_CONTAINS, none, false);
		reads(helper, pipe, Statements.LIQUID_FULL, none, false);

		fillTank(helper, pos.north(), FluidConstants.BUCKET);
		reads(helper, pipe, Statements.LIQUID_EMPTY, none, false);
		reads(helper, pipe, Statements.LIQUID_CONTAINS, none, true);
		reads(helper, pipe, Statements.LIQUID_CONTAINS, water, true);
		reads(helper, pipe, Statements.LIQUID_CONTAINS, lava, false);
		reads(helper, pipe, Statements.LIQUID_SPACE, water, true);
		reads(helper, pipe, Statements.LIQUID_SPACE, lava, false);
		reads(helper, pipe, Statements.LIQUID_FULL, none, false);

		fillTank(helper, pos.north(), 100 * FluidConstants.BUCKET);
		reads(helper, pipe, Statements.LIQUID_FULL, none, true);
		reads(helper, pipe, Statements.LIQUID_SPACE, none, false);
		helper.succeed();
	}

	/**
	 * A refinery beside a gated pipe offers the machine triggers and no machine action. Empty, it
	 * reads inactive; with a bucket of oil its recipe matches and it reads active.
	 */
	@GameTest(maxTicks = 100)
	public void machineTriggerFollowsTheRefinery(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north(), BuildCraftFactoryMachines.REFINERY);
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		BlockPos at = helper.absolutePos(pos);
		List<Statements.Trigger> offered = GateStatements.offeredTriggers(helper.getLevel(), at);
		check(helper, offered.containsAll(GateNeighbourStatements.MACHINE), "a refinery does not offer the machine triggers: " + offered);
		List<Statements.Action> actions = GateStatements.offeredActions(helper.getLevel(), at);
		check(helper, !actions.contains(Statements.ON), "a refinery offers the machine actions: " + actions);
		reads(helper, pipe, Statements.MACHINE_ACTIVE, ItemStack.EMPTY, false);
		reads(helper, pipe, Statements.MACHINE_INACTIVE, ItemStack.EMPTY, true);

		Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos.north()), Direction.UP);
		check(helper, storage != null, "no fluid storage on the refinery");
		try (Transaction transaction = Transaction.openOuter()) {
			storage.insert(FluidVariant.of(BuildCraftFluids.OIL), FluidConstants.BUCKET, transaction);
			transaction.commit();
		}
		helper.succeedWhen(() -> {
			reads(helper, pipe, Statements.MACHINE_ACTIVE, ItemStack.EMPTY, true);
			reads(helper, pipe, Statements.MACHINE_INACTIVE, ItemStack.EMPTY, false);
		});
	}

	/** A quarry reads active while it builds its frame, as in the original (it has not dug a block yet). */
	@GameTest
	public void machineTriggerHoldsWhileTheQuarryBuildsItsFrame(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north(), BuildCraftFactory.QUARRY);
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		QuarryBlockEntity quarry = helper.getBlockEntity(pos.north(), QuarryBlockEntity.class);
		check(helper, quarry.phase() == QuarryBlockEntity.Phase.FRAME, "the quarry is in phase " + quarry.phase());
		reads(helper, pipe, Statements.MACHINE_ACTIVE, ItemStack.EMPTY, true);
		reads(helper, pipe, Statements.MACHINE_INACTIVE, ItemStack.EMPTY, false);
		helper.succeed();
	}

	/**
	 * A mining well over bedrock reads active until, fed MJ, it meets the bedrock and stops; then
	 * it reads inactive. A pump on the other side changes nothing: the machine trigger holds for
	 * any neighbour, and a pump always reads active.
	 */
	@GameTest(maxTicks = 100)
	public void machineTriggerFollowsTheWellAndThePump(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north().below(), Blocks.BEDROCK);
		helper.setBlock(pos.north(), BuildCraftFactory.MINING_WELL);
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		MiningWellBlockEntity well = helper.getBlockEntity(pos.north(), MiningWellBlockEntity.class);
		check(helper, well.gateActive(), "a new well reads inactive");
		reads(helper, pipe, Statements.MACHINE_ACTIVE, ItemStack.EMPTY, true);
		helper.onEachTick(() -> well.mjReceiver().receive(25, MjSide.WEST));
		helper.runAfterDelay(60, () -> {
			check(helper, !well.rule().digging(), "the well did not stop at the bedrock");
			reads(helper, pipe, Statements.MACHINE_ACTIVE, ItemStack.EMPTY, false);
			reads(helper, pipe, Statements.MACHINE_INACTIVE, ItemStack.EMPTY, true);
			helper.setBlock(pos.south(), BuildCraftFactoryMachines.PUMP);
			FactoryPumpBlockEntity pump = helper.getBlockEntity(pos.south(), FactoryPumpBlockEntity.class);
			check(helper, pump.gateActive(), "the pump reads inactive");
			reads(helper, pipe, Statements.MACHINE_ACTIVE, ItemStack.EMPTY, true);
			helper.succeed();
		});
	}

	/**
	 * A filler beside a gated pipe offers on, off and loop. A gate whose trigger holds (no redstone
	 * reaches the pipe) with the off action sets the filler to off at its next resolution.
	 */
	@GameTest(maxTicks = 100)
	public void gateActionOffStopsTheFiller(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north(), BuildCraftBuilders.FILLER);
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		List<Statements.Action> actions = GateStatements.offeredActions(helper.getLevel(), helper.absolutePos(pos));
		check(helper, actions.containsAll(GateNeighbourStatements.MACHINE_ACTIONS), "a filler does not offer on, off and loop: " + actions);
		FillerBlockEntity filler = helper.getBlockEntity(pos.north(), FillerBlockEntity.class);
		check(helper, filler.mode() != FillerRule.Mode.OFF, "the filler starts off");
		choose(helper, menu(helper, pipe), 0, Statements.REDSTONE_INACTIVE, Statements.OFF);
		helper.runAfterDelay(GateLogic.PERIOD + 5, () -> {
			check(helper, filler.mode() == FillerRule.Mode.OFF, "the filler is " + filler.mode());
			helper.succeed();
		});
	}

	/**
	 * A redstone engine beside a gated pipe offers only the four heat triggers, and the one of its
	 * stage holds as its energy rises (a tenth, two fifths, three fifths, nine tenths of the
	 * maximum). A steam engine adds the inventory four, a combustion engine the liquid four, read on
	 * its tanks: empty, then holding water once it has coolant.
	 */
	@GameTest
	public void engineHeatTriggerFollowsTheStage(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north(), BuildCraftEnergy.block(EngineKind.REDSTONE));
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		BlockPos at = helper.absolutePos(pos);
		List<Statements.Trigger> offered = GateStatements.offeredTriggers(helper.getLevel(), at);
		List<Statements.Trigger> neighbours = offered.subList(GateStatements.pipeTriggers(pipe).size(), offered.size());
		check(helper, neighbours.equals(GateNeighbourStatements.ENGINE_HEAT), "a redstone engine offers " + neighbours);

		EngineBlockEntity engine = helper.getBlockEntity(pos.north(), EngineBlockEntity.class);
		int max = engine.rule().maxEnergy();
		float[] shares = {0.1F, 0.4F, 0.6F, 0.9F};
		for (int i = 0; i < shares.length; i++) {
			engine.rule().setEnergy((int) (max * shares[i]));
			for (int j = 0; j < GateNeighbourStatements.ENGINE_HEAT.size(); j++) {
				reads(helper, pipe, GateNeighbourStatements.ENGINE_HEAT.get(j), ItemStack.EMPTY, i == j);
			}
		}

		helper.setBlock(pos.north(), BuildCraftEnergy.block(EngineKind.STEAM));
		List<Statements.Trigger> steam = GateStatements.neighbourTriggers(helper.getLevel(), at);
		check(helper, steam.equals(concat(GateNeighbourStatements.ENGINE_HEAT, GateNeighbourStatements.INVENTORY)), "a steam engine offers " + steam);
		reads(helper, pipe, Statements.INVENTORY_EMPTY, ItemStack.EMPTY, true);

		helper.setBlock(pos.north(), BuildCraftEnergy.block(EngineKind.COMBUSTION));
		List<Statements.Trigger> combustion = GateStatements.neighbourTriggers(helper.getLevel(), at);
		check(helper, combustion.equals(concat(GateNeighbourStatements.ENGINE_HEAT, GateNeighbourStatements.LIQUID)),
				"a combustion engine offers " + combustion);
		reads(helper, pipe, Statements.LIQUID_EMPTY, ItemStack.EMPTY, true);
		EngineBlockEntity combustionEngine = helper.getBlockEntity(pos.north(), EngineBlockEntity.class);
		((CombustionEngineRule) combustionEngine.rule()).fillCoolant(CombustionEngineRule.BUCKET, true);
		reads(helper, pipe, Statements.LIQUID_EMPTY, ItemStack.EMPTY, false);
		reads(helper, pipe, Statements.LIQUID_CONTAINS, new ItemStack(Items.WATER_BUCKET), true);
		reads(helper, pipe, Statements.LIQUID_CONTAINS, new ItemStack(Items.LAVA_BUCKET), false);
		helper.succeed();
	}

	/**
	 * A BatBox beside a gated pipe offers the energy buffer, charge and discharge triggers, and not
	 * the work or fuel ones. Empty: empty and has room hold. Filled to its capacity: full and has
	 * energy hold. The charge and discharge slots are read by their role from the pipe's side (the
	 * north face, which only shows the charge slot to a hopper): nothing in them reads false for all
	 * six; an RE battery reads empty at 0, partial at half and full at its maximum.
	 */
	@GameTest
	public void ic2CapacitorTriggersFollowABatBox(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north(), Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.UP));
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		List<Statements.Trigger> offered = GateStatements.offeredTriggers(helper.getLevel(), helper.absolutePos(pos));
		check(helper, offered.containsAll(Ic2Statements.CAPACITOR) && offered.containsAll(Ic2Statements.CHARGE)
				&& offered.containsAll(Ic2Statements.DISCHARGE), "a BatBox does not offer its triggers: " + offered);
		check(helper, !offered.contains(Ic2Statements.WORKING) && !offered.contains(Ic2Statements.HAS_FUEL),
				"a BatBox offers the work or fuel triggers: " + offered);

		ItemStack none = ItemStack.EMPTY;
		reads(helper, pipe, Ic2Statements.CAPACITOR_EMPTY, none, true);
		reads(helper, pipe, Ic2Statements.CAPACITOR_HAS_ROOM, none, true);
		reads(helper, pipe, Ic2Statements.CAPACITOR_HAS_ENERGY, none, false);
		reads(helper, pipe, Ic2Statements.CAPACITOR_FULL, none, false);
		for (Statements.Trigger slotTrigger : concat(Ic2Statements.CHARGE, Ic2Statements.DISCHARGE)) {
			reads(helper, pipe, slotTrigger, none, false);
		}

		EuStorageBlockEntity batBox = helper.getBlockEntity(pos.north(), EuStorageBlockEntity.class);
		batBox.buffer().setEnergy(StorageTier.BATBOX.capacity());
		reads(helper, pipe, Ic2Statements.CAPACITOR_FULL, none, true);
		reads(helper, pipe, Ic2Statements.CAPACITOR_HAS_ENERGY, none, true);
		reads(helper, pipe, Ic2Statements.CAPACITOR_EMPTY, none, false);
		reads(helper, pipe, Ic2Statements.CAPACITOR_HAS_ROOM, none, false);

		int max = Ic2ElectricItems.RE_BATTERY.spec().maxCharge();
		batBox.setItem(EuStorageBlockEntity.CHARGE_SLOT, battery(0));
		batBox.setItem(EuStorageBlockEntity.DISCHARGE_SLOT, battery(max / 2));
		reads(helper, pipe, Ic2Statements.CHARGE_EMPTY, none, true);
		reads(helper, pipe, Ic2Statements.CHARGE_PARTIAL, none, false);
		reads(helper, pipe, Ic2Statements.CHARGE_FULL, none, false);
		reads(helper, pipe, Ic2Statements.DISCHARGE_PARTIAL, none, true);
		reads(helper, pipe, Ic2Statements.DISCHARGE_EMPTY, none, false);
		reads(helper, pipe, Ic2Statements.DISCHARGE_FULL, none, false);
		batBox.setItem(EuStorageBlockEntity.CHARGE_SLOT, battery(max));
		reads(helper, pipe, Ic2Statements.CHARGE_FULL, none, true);
		reads(helper, pipe, Ic2Statements.CHARGE_EMPTY, none, false);
		batBox.setItem(EuStorageBlockEntity.DISCHARGE_SLOT, new ItemStack(Items.REDSTONE));
		reads(helper, pipe, Ic2Statements.DISCHARGE_EMPTY, none, false);
		reads(helper, pipe, Ic2Statements.DISCHARGE_PARTIAL, none, false);
		reads(helper, pipe, Ic2Statements.DISCHARGE_FULL, none, false);
		helper.succeed();
	}

	/**
	 * A generator offers the energy buffer, charge, work and fuel triggers, not the discharge ones.
	 * Without fuel: no fuel holds. A coal in its fuel slot is burned on its next tick: has fuel
	 * holds and no fuel does not. A generator never reads as working, as in the original.
	 */
	@GameTest(maxTicks = 100)
	public void ic2FuelTriggerFollowsAGenerator(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north(), Ic2Generators.block(GeneratorKind.GENERATOR).defaultBlockState().setValue(GeneratorBlock.FACING, Direction.NORTH));
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		List<Statements.Trigger> offered = GateStatements.offeredTriggers(helper.getLevel(), helper.absolutePos(pos));
		check(helper, offered.containsAll(Ic2Statements.CAPACITOR) && offered.containsAll(Ic2Statements.CHARGE)
				&& offered.containsAll(Ic2Statements.WORK) && offered.containsAll(Ic2Statements.FUEL),
				"a generator does not offer its triggers: " + offered);
		check(helper, !offered.contains(Ic2Statements.DISCHARGE_EMPTY), "a generator offers the discharge triggers: " + offered);
		reads(helper, pipe, Ic2Statements.NO_FUEL, ItemStack.EMPTY, true);
		reads(helper, pipe, Ic2Statements.HAS_FUEL, ItemStack.EMPTY, false);
		reads(helper, pipe, Ic2Statements.CAPACITOR_EMPTY, ItemStack.EMPTY, true);

		helper.getBlockEntity(pos.north(), GeneratorBlockEntity.class).setItem(GeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
		helper.succeedWhen(() -> {
			reads(helper, pipe, Ic2Statements.HAS_FUEL, ItemStack.EMPTY, true);
			reads(helper, pipe, Ic2Statements.NO_FUEL, ItemStack.EMPTY, false);
			reads(helper, pipe, Ic2Statements.WORKING, ItemStack.EMPTY, false);
			reads(helper, pipe, Ic2Statements.NOT_WORKING, ItemStack.EMPTY, true);
		});
	}

	/**
	 * A macerator offers the energy buffer, discharge and work triggers, not the charge or fuel
	 * ones. Idle: not working holds. Given energy and a cobblestone it lights: working holds and not
	 * working does not.
	 */
	@GameTest(maxTicks = 100)
	public void ic2WorkingTriggerFollowsAMacerator(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(pos.north(), Ic2Machines.electricBlock(MachineKind.MACERATOR));
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		List<Statements.Trigger> offered = GateStatements.offeredTriggers(helper.getLevel(), helper.absolutePos(pos));
		check(helper, offered.containsAll(Ic2Statements.CAPACITOR) && offered.containsAll(Ic2Statements.DISCHARGE)
				&& offered.containsAll(Ic2Statements.WORK), "a macerator does not offer its triggers: " + offered);
		check(helper, !offered.contains(Ic2Statements.CHARGE_EMPTY) && !offered.contains(Ic2Statements.HAS_FUEL),
				"a macerator offers the charge or fuel triggers: " + offered);
		reads(helper, pipe, Ic2Statements.WORKING, ItemStack.EMPTY, false);
		reads(helper, pipe, Ic2Statements.NOT_WORKING, ItemStack.EMPTY, true);

		ElectricMachineBlockEntity macerator = helper.getBlockEntity(pos.north(), ElectricMachineBlockEntity.class);
		macerator.buffer().setEnergy(macerator.buffer().ceiling());
		macerator.setItem(ElectricMachineBlockEntity.INPUT_SLOT, new ItemStack(Items.COBBLESTONE));
		reads(helper, pipe, Ic2Statements.CAPACITOR_HAS_ENERGY, ItemStack.EMPTY, true);
		helper.succeedWhen(() -> {
			reads(helper, pipe, Ic2Statements.WORKING, ItemStack.EMPTY, true);
			reads(helper, pipe, Ic2Statements.NOT_WORKING, ItemStack.EMPTY, false);
		});
	}

	/**
	 * A detector cable between a charged BatBox and an empty one, beside a gated pipe, offers the
	 * flow pair. Before its second reading nothing has flowed: not flowing holds. Once energy has
	 * passed: flowing holds. With the source emptied: not flowing again.
	 */
	@GameTest(maxTicks = 160)
	public void ic2FlowTriggerFollowsTheDetectorCable(GameTestHelper helper) {
		BlockPos detector = new BlockPos(3, 1, 3);
		helper.setBlock(detector.west(), Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.EAST));
		helper.getBlockEntity(detector.west(), EuStorageBlockEntity.class).buffer().setEnergy(3200);
		helper.setBlock(detector, Ic2.cableBlock(CableType.EU_DETECTOR_CABLE));
		helper.setBlock(detector.east(), Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState().setValue(EuStorageBlock.FACING, Direction.UP));
		BlockPos pos = detector.north();
		helper.setBlock(pos, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		GenericPipeBlockEntity pipe = pipe(helper, pos);
		pipe.gate().setKind(GateKind.SINGLE);
		List<Statements.Trigger> offered = GateStatements.offeredTriggers(helper.getLevel(), helper.absolutePos(pos));
		check(helper, offered.containsAll(Ic2Statements.FLOW), "a detector cable does not offer the flow triggers: " + offered);
		reads(helper, pipe, Ic2Statements.ENERGY_NOT_FLOWING, ItemStack.EMPTY, true);
		reads(helper, pipe, Ic2Statements.ENERGY_FLOWING, ItemStack.EMPTY, false);
		helper.startSequence()
				.thenExecuteAfter(60, () -> {
					reads(helper, pipe, Ic2Statements.ENERGY_FLOWING, ItemStack.EMPTY, true);
					reads(helper, pipe, Ic2Statements.ENERGY_NOT_FLOWING, ItemStack.EMPTY, false);
					helper.getBlockEntity(detector.west(), EuStorageBlockEntity.class).buffer().setEnergy(0);
				})
				.thenExecuteAfter(60, () -> {
					reads(helper, pipe, Ic2Statements.ENERGY_FLOWING, ItemStack.EMPTY, false);
					reads(helper, pipe, Ic2Statements.ENERGY_NOT_FLOWING, ItemStack.EMPTY, true);
				})
				.thenSucceed();
	}

	/**
	 * The charge slot of a generator and the discharge slot of a macerator, each beside its own
	 * gated pipe. Generator: an empty RE battery reads charge empty, a half one partial, a full one
	 * full; its discharge triggers read false (it has no such slot); beside it, a block that is not
	 * a detector cable, energy not flowing holds and flowing does not. Macerator: a full battery in
	 * its lower slot reads discharge full, a half one partial; its charge triggers read false.
	 */
	@GameTest
	public void ic2ChargeAndDischargeSlotsOfAGeneratorAndAMacerator(GameTestHelper helper) {
		BlockPos generatorPipeAt = new BlockPos(1, 2, 3);
		helper.setBlock(generatorPipeAt, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(generatorPipeAt.north(),
				Ic2Generators.block(GeneratorKind.GENERATOR).defaultBlockState().setValue(GeneratorBlock.FACING, Direction.NORTH));
		GenericPipeBlockEntity generatorPipe = pipe(helper, generatorPipeAt);
		generatorPipe.gate().setKind(GateKind.SINGLE);
		GeneratorBlockEntity generator = helper.getBlockEntity(generatorPipeAt.north(), GeneratorBlockEntity.class);
		int max = Ic2ElectricItems.RE_BATTERY.spec().maxCharge();
		ItemStack none = ItemStack.EMPTY;

		generator.setItem(GeneratorBlockEntity.CHARGE_SLOT, battery(0));
		reads(helper, generatorPipe, Ic2Statements.CHARGE_EMPTY, none, true);
		reads(helper, generatorPipe, Ic2Statements.CHARGE_PARTIAL, none, false);
		reads(helper, generatorPipe, Ic2Statements.CHARGE_FULL, none, false);
		generator.setItem(GeneratorBlockEntity.CHARGE_SLOT, battery(max / 2));
		reads(helper, generatorPipe, Ic2Statements.CHARGE_PARTIAL, none, true);
		reads(helper, generatorPipe, Ic2Statements.CHARGE_EMPTY, none, false);
		generator.setItem(GeneratorBlockEntity.CHARGE_SLOT, battery(max));
		reads(helper, generatorPipe, Ic2Statements.CHARGE_FULL, none, true);
		reads(helper, generatorPipe, Ic2Statements.CHARGE_PARTIAL, none, false);
		for (Statements.Trigger discharge : Ic2Statements.DISCHARGE) {
			reads(helper, generatorPipe, discharge, none, false);
		}
		reads(helper, generatorPipe, Ic2Statements.ENERGY_NOT_FLOWING, none, true);
		reads(helper, generatorPipe, Ic2Statements.ENERGY_FLOWING, none, false);

		BlockPos maceratorPipeAt = new BlockPos(5, 2, 3);
		helper.setBlock(maceratorPipeAt, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(maceratorPipeAt.north(), Ic2Machines.electricBlock(MachineKind.MACERATOR));
		GenericPipeBlockEntity maceratorPipe = pipe(helper, maceratorPipeAt);
		maceratorPipe.gate().setKind(GateKind.SINGLE);
		ElectricMachineBlockEntity macerator = helper.getBlockEntity(maceratorPipeAt.north(), ElectricMachineBlockEntity.class);
		macerator.setItem(ElectricMachineBlockEntity.LOWER_SLOT, battery(max));
		reads(helper, maceratorPipe, Ic2Statements.DISCHARGE_FULL, none, true);
		reads(helper, maceratorPipe, Ic2Statements.DISCHARGE_PARTIAL, none, false);
		reads(helper, maceratorPipe, Ic2Statements.DISCHARGE_EMPTY, none, false);
		macerator.setItem(ElectricMachineBlockEntity.LOWER_SLOT, battery(max / 2));
		reads(helper, maceratorPipe, Ic2Statements.DISCHARGE_PARTIAL, none, true);
		reads(helper, maceratorPipe, Ic2Statements.DISCHARGE_FULL, none, false);
		for (Statements.Trigger charge : Ic2Statements.CHARGE) {
			reads(helper, maceratorPipe, charge, none, false);
		}
		helper.succeed();
	}

	/** An RE battery holding {@code charge} EU. */
	private static ItemStack battery(int charge) {
		ItemStack stack = new ItemStack(Ic2ElectricItems.RE_BATTERY);
		stack.set(Ic2Electric.CHARGE, charge);
		return stack;
	}

	private static <T> List<T> concat(List<T> first, List<T> second) {
		List<T> both = new java.util.ArrayList<>(first);
		both.addAll(second);
		return both;
	}

	/** Pours up to {@code droplets} of water into the tank at {@code pos}. */
	private static void fillTank(GameTestHelper helper, BlockPos pos, long droplets) {
		Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), Direction.UP);
		check(helper, storage != null, "no fluid storage at " + pos);
		try (Transaction transaction = Transaction.openOuter()) {
			storage.insert(FluidVariant.of(Fluids.WATER), droplets, transaction);
			transaction.commit();
		}
	}

	/** Checks that {@code trigger} with {@code parameter} reads {@code expected} for the gate on {@code pipe}. */
	private static void reads(GameTestHelper helper, GenericPipeBlockEntity pipe, Statements.Trigger trigger, ItemStack parameter, boolean expected) {
		boolean value = GateStatements.active(pipe, trigger, parameter);
		check(helper, value == expected, trigger.id() + " with " + parameter + " reads " + value + ", not " + expected);
	}

	/** The server menu over the gate of {@code pipe}, opened by a mock player. */
	private static GateMenu menu(GameTestHelper helper, GenericPipeBlockEntity pipe) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		return GateMenu.server(1, player.getInventory(), pipe);
	}

	/** An unpowered lever on a stone floor at {@code pos} (the stone below, out of the pipe's reach). */
	private static void lever(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos.below(), Blocks.STONE);
		helper.setBlock(pos, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
	}

	/** The redstone the pipe at {@code pos} gives to its neighbour on {@code side}. */
	private static int emitted(GameTestHelper helper, BlockPos pos, Direction side) {
		return helper.getLevel().getSignal(helper.absolutePos(pos), side.getOpposite());
	}

	private static void checkStrengths(GameTestHelper helper, BlockPos[] line, WireColor color, int... expected) {
		for (int i = 0; i < line.length; i++) {
			int strength = pipe(helper, line[i]).gate().signal().strength(color);
			check(helper, strength == expected[i], color + " at " + line[i] + " is " + strength + ", not " + expected[i]);
		}
	}

	private static GenericPipeBlockEntity load(GameTestHelper helper, BlockPos pos, CompoundTag tag) {
		ItemPipeBlockEntity loaded = new ItemPipeBlockEntity(helper.absolutePos(pos), helper.getBlockState(pos));
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		return loaded;
	}

	private static GenericPipeBlockEntity pipe(GameTestHelper helper, BlockPos pos) {
		BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
		check(helper, entity instanceof GenericPipeBlockEntity, "no pipe at " + pos + ": " + entity);
		return (GenericPipeBlockEntity) entity;
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
