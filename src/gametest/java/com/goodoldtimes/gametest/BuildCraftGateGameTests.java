package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.PipeGate;
import com.goodoldtimes.buildcraft.StructurePipeBlockEntity;
import com.goodoldtimes.buildcraft.gate.GateKind;
import com.goodoldtimes.buildcraft.gate.Statements;
import com.goodoldtimes.buildcraft.gate.WireColor;
import com.goodoldtimes.buildcraft.transport.PipeKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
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
