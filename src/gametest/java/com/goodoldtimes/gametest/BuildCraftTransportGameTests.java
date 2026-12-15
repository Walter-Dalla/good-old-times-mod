package com.goodoldtimes.gametest;

import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.buildcraft.BuildCraftTransport;
import com.goodoldtimes.buildcraft.EngineBlock;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.GenericPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.PipeKind;
import com.goodoldtimes.buildcraft.transport.PipeTransport;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.AABB;

/** In-world checks of the BuildCraft pipes as blocks: their block entities, their arms and their shape. */
public class BuildCraftTransportGameTests {
	/** The structure pipe, placed, has its block entity (for its wires and gate). */
	@GameTest
	public void structurePipeHasItsBlockEntity(GameTestHelper helper) {
		checkBlockEntities(helper, PipeTransport.STRUCTURE, BuildCraftTransport.STRUCTURE_PIPE);
		helper.succeed();
	}

	/** Each of BuildCraft's 17 pipes, placed, has the block entity of its transport, reporting its kind. */
	@GameTest
	public void everyBuildcraftPipeStillHasItsBlockEntity(GameTestHelper helper) {
		checkBlockEntities(helper, PipeTransport.ITEMS, BuildCraftTransport.ITEM_PIPE);
		checkBlockEntities(helper, PipeTransport.FLUIDS, BuildCraftTransport.FLUID_PIPE);
		checkBlockEntities(helper, PipeTransport.POWER, BuildCraftTransport.POWER_PIPE);
		checkBlockEntities(helper, PipeTransport.STRUCTURE, BuildCraftTransport.STRUCTURE_PIPE);
		helper.succeed();
	}

	/**
	 * Pairs of pipes side by side, each pair on its own row: joined only by the rule of their kinds.
	 * Cobblestone with cobblestone and golden waterproof with golden waterproof join; wood with wood,
	 * stone with cobblestone, golden with golden transport, obsidian with stripes and a transport
	 * pipe with a waterproof pipe do not.
	 */
	@GameTest
	public void pipesJoinByTheRule(GameTestHelper helper) {
		PipeKind[][] pairs = {
			{PipeKind.COBBLESTONE_TRANSPORT_PIPE, PipeKind.COBBLESTONE_TRANSPORT_PIPE},
			{PipeKind.WOODEN_TRANSPORT_PIPE, PipeKind.WOODEN_TRANSPORT_PIPE},
			{PipeKind.STONE_TRANSPORT_PIPE, PipeKind.COBBLESTONE_TRANSPORT_PIPE},
			{PipeKind.GOLDEN_TRANSPORT_PIPE, PipeKind.GOLDEN_TRANSPORT_PIPE},
			{PipeKind.OBSIDIAN_TRANSPORT_PIPE, PipeKind.STRIPES_TRANSPORT_PIPE},
			{PipeKind.COBBLESTONE_TRANSPORT_PIPE, PipeKind.COBBLESTONE_WATERPROOF_PIPE},
			{PipeKind.GOLDEN_WATERPROOF_PIPE, PipeKind.GOLDEN_WATERPROOF_PIPE}};
		boolean[] joined = {true, false, false, false, false, false, true};
		BlockPos[] wests = new BlockPos[pairs.length];
		for (int i = 0; i < pairs.length; i++) {
			wests[i] = new BlockPos(1 + 3 * (i % 2), 2, 1 + 2 * (i / 2));
			helper.setBlock(wests[i], BuildCraftTransport.block(pairs[i][0]));
			helper.setBlock(wests[i].east(), BuildCraftTransport.block(pairs[i][1]));
		}
		helper.runAfterDelay(2, () -> {
			for (int i = 0; i < pairs.length; i++) {
				String pair = pairs[i][0] + " with " + pairs[i][1];
				check(helper, arm(helper, wests[i], Direction.EAST) == joined[i], pair + ": west pipe's arm east is " + !joined[i]);
				check(helper, arm(helper, wests[i].east(), Direction.WEST) == joined[i], pair + ": east pipe's arm west is " + !joined[i]);
			}
			helper.succeed();
		});
	}

	/** An item pipe between a chest and a stone block: an arm to the chest only. */
	@GameTest
	public void itemPipeJoinsAChest(GameTestHelper helper) {
		BlockPos pipe = new BlockPos(3, 2, 3);
		helper.setBlock(pipe.east(), Blocks.CHEST);
		helper.setBlock(pipe.west(), Blocks.STONE);
		helper.setBlock(pipe, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.runAfterDelay(2, () -> {
			check(helper, arm(helper, pipe, Direction.EAST), "no arm to the chest");
			check(helper, !arm(helper, pipe, Direction.WEST), "an arm to the stone block");
			helper.succeed();
		});
	}

	/** The structure pipe between a chest and a stone block: an arm to the block with a block entity only. */
	@GameTest
	public void structurePipeJoinsABlockEntity(GameTestHelper helper) {
		BlockPos pipe = new BlockPos(3, 2, 3);
		helper.setBlock(pipe.east(), Blocks.CHEST);
		helper.setBlock(pipe.west(), Blocks.STONE);
		helper.setBlock(pipe, BuildCraftTransport.block(PipeKind.COBBLESTONE_STRUCTURE_PIPE));
		helper.runAfterDelay(2, () -> {
			check(helper, arm(helper, pipe, Direction.EAST), "no arm to the chest");
			check(helper, !arm(helper, pipe, Direction.WEST), "an arm to the stone block");
			helper.succeed();
		});
	}

	/**
	 * Three lone engines, each facing up, with a pipe beside and a pipe on top (their front): a
	 * transport pipe at a steam engine and a waterproof pipe at a combustion engine are joined on
	 * the side and not on top; a conductive pipe and a transport pipe at a redstone engine are
	 * joined nowhere. The transport pipe on top of the steam engine still has the working
	 * connection: only the drawn one is refused.
	 */
	@GameTest
	public void engineRefusesPipes(GameTestHelper helper) {
		BlockPos steam = new BlockPos(1, 2, 1);
		BlockPos combustion = new BlockPos(5, 2, 1);
		BlockPos redstone = new BlockPos(1, 2, 5);
		helper.setBlock(steam, BuildCraftEnergy.block(EngineKind.STEAM));
		helper.setBlock(combustion, BuildCraftEnergy.block(EngineKind.COMBUSTION));
		helper.setBlock(redstone, BuildCraftEnergy.block(EngineKind.REDSTONE));
		helper.setBlock(steam.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(steam.above(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(combustion.west(), BuildCraftTransport.block(PipeKind.COBBLESTONE_WATERPROOF_PIPE));
		helper.setBlock(combustion.above(), BuildCraftTransport.block(PipeKind.COBBLESTONE_WATERPROOF_PIPE));
		helper.setBlock(redstone.east(), BuildCraftTransport.block(PipeKind.STONE_CONDUCTIVE_PIPE));
		helper.setBlock(redstone.above(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.runAfterDelay(2, () -> {
			for (BlockPos engine : new BlockPos[] {steam, combustion, redstone}) {
				check(helper, helper.getBlockState(engine).getValue(EngineBlock.FACING) == Direction.UP, "the engine at " + engine + " does not face up");
			}
			check(helper, arm(helper, steam.east(), Direction.WEST), "the transport pipe beside the steam engine has no arm to it");
			check(helper, !arm(helper, steam.above(), Direction.DOWN), "the transport pipe on the steam engine's front has an arm to it");
			check(helper, GenericPipeBlock.connects(helper.getLevel(), helper.absolutePos(steam.above()), PipeKind.COBBLESTONE_TRANSPORT_PIPE,
					Direction.DOWN), "the transport pipe on the steam engine's front lost the working connection");
			check(helper, arm(helper, combustion.west(), Direction.EAST), "the waterproof pipe beside the combustion engine has no arm to it");
			check(helper, !arm(helper, combustion.above(), Direction.DOWN), "the waterproof pipe on the combustion engine's front has an arm to it");
			check(helper, GenericPipeBlock.connects(helper.getLevel(), helper.absolutePos(redstone.east()), PipeKind.STONE_CONDUCTIVE_PIPE,
					Direction.WEST), "the conductive pipe beside the redstone engine has no working connection");
			check(helper, !arm(helper, redstone.east(), Direction.WEST), "the conductive pipe beside the redstone engine has an arm to it");
			check(helper, !arm(helper, redstone.above(), Direction.DOWN), "the transport pipe on the redstone engine has an arm to it");
			helper.succeed();
		});
	}

	/** A lone pipe is its core, 4 to 12 sixteenths on each axis; an arm east stretches it to the east face. */
	@GameTest
	public void pipeShapeFollowsItsArms(GameTestHelper helper) {
		BlockPos lone = new BlockPos(1, 2, 1);
		BlockPos armed = new BlockPos(1, 2, 4);
		helper.setBlock(lone, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(armed, BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.setBlock(armed.east(), BuildCraftTransport.block(PipeKind.COBBLESTONE_TRANSPORT_PIPE));
		helper.runAfterDelay(2, () -> {
			checkBounds(helper, lone, new AABB(0.25, 0.25, 0.25, 0.75, 0.75, 0.75));
			checkBounds(helper, armed, new AABB(0.25, 0.25, 0.25, 1.0, 0.75, 0.75));
			helper.succeed();
		});
	}

	private static void checkBounds(GameTestHelper helper, BlockPos pos, AABB expected) {
		BlockPos at = helper.absolutePos(pos);
		AABB outline = helper.getBlockState(pos).getShape(helper.getLevel(), at).bounds();
		AABB collision = helper.getBlockState(pos).getCollisionShape(helper.getLevel(), at).bounds();
		check(helper, outline.equals(expected), "the pipe at " + pos + " outlines " + outline + ", not " + expected);
		check(helper, collision.equals(expected), "the pipe at " + pos + " collides as " + collision + ", not " + expected);
	}

	/** Whether the pipe at {@code pos} draws its arm towards {@code side}. */
	private static boolean arm(GameTestHelper helper, BlockPos pos, Direction side) {
		return helper.getBlockState(pos).getValue(GenericPipeBlock.CONNECTED.get(side));
	}

	/**
	 * Places every pipe of {@code transport} on its own position, two blocks apart, and checks that
	 * each has a block entity of {@code type} whose kind is the block's kind.
	 */
	static void checkBlockEntities(GameTestHelper helper, PipeTransport transport, BlockEntityType<?> type) {
		int placed = 0;
		for (PipeKind kind : PipeKind.buildcraft()) {
			if (kind.transport() != transport) {
				continue;
			}
			BlockPos pos = new BlockPos(1 + 2 * (placed % 3), 2, 1 + 2 * (placed / 3));
			placed++;
			helper.setBlock(pos, BuildCraftTransport.block(kind));
			BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
			check(helper, entity != null && entity.getType() == type, kind + " has " + entity);
			check(helper, ((GenericPipeBlockEntity) entity).kind() == kind, kind + " has the block entity of " + ((GenericPipeBlockEntity) entity).kind());
		}
		check(helper, placed > 0, "no pipe carries " + transport);
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
