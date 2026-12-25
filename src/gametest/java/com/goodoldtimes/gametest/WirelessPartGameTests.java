package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.BuildCraftTransportGameTests.check;

import com.goodoldtimes.redpower.MicroHostBlock;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroHostSwap;
import com.goodoldtimes.redpower.logic.FaceFrame;
import com.goodoldtimes.redpower.wiring.WireClass;
import com.goodoldtimes.wirelessredstone.WirelessPartBlock;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.WirelessPartCore.View;
import com.goodoldtimes.wirelessredstone.WirelessParts;
import com.goodoldtimes.wirelessredstone.ether.PartRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * The parts of Wireless Redstone that lie on a face of a block: transmitter, receiver and jammer. Frequencies 4200 to
 * 4299.
 */
public class WirelessPartGameTests {
	private static final BlockPos PART = new BlockPos(3, 3, 3);

	private static WirelessPartBlock block(int type) {
		return switch (type) {
			case PartRule.TRANSMITTER -> WirelessParts.TRANSMITTER;
			case PartRule.RECEIVER -> WirelessParts.RECEIVER;
			default -> WirelessParts.JAMMER;
		};
	}

	/** Puts a part at a position of the level, on a block of stone. */
	private static WirelessPartCore put(GameTestHelper helper, BlockPos at, int type, int face, int rotation) {
		ServerLevel level = helper.getLevel();
		level.setBlockAndUpdate(at.relative(Direction.from3DDataValue(face)), Blocks.STONE.defaultBlockState());
		WirelessPartCore part = new WirelessPartCore(type, face, rotation);
		check(helper, MicroHostSwap.place(level, at, block(type), part), "the part of the scene was refused at " + at);
		return part;
	}

	private static View view(BlockEntity host) {
		return (View) ((MicroHostBlockEntity) host).core().renderData();
	}

	/** What the block entity becomes after a save and a load, out of the level. */
	private static BlockEntity reread(GameTestHelper helper, BlockEntity host) {
		ServerLevel level = helper.getLevel();
		CompoundTag saved = host.saveWithFullMetadata(level.registryAccess());
		return BlockEntity.loadStatic(host.getBlockPos(), host.getBlockState(), saved, level.registryAccess());
	}

	@GameTest
	public void aPartSavesItsInputAndItsFrequency(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(PART);
		for (int type : new int[] {PartRule.TRANSMITTER, PartRule.RECEIVER, PartRule.JAMMER}) {
			put(helper, at, type, 2, 3);
			MicroHostBlockEntity host = helper.getBlockEntity(PART, MicroHostBlockEntity.class);
			CompoundTag saved = host.saveWithFullMetadata(helper.getLevel().registryAccess());
			CompoundTag core = saved.getCompoundOrEmpty("core");
			core.putInt("frequency", 4200);
			core.putBoolean("powered", true);
			BlockEntity read = BlockEntity.loadStatic(at, host.getBlockState(), saved, helper.getLevel().registryAccess());
			View expected = new View(type, 2, 3, true, false, 4200, 0, 0);
			helper.assertValueEqual(view(read), expected, "read from the saved keys");
			helper.assertValueEqual(view(reread(helper, read)), expected, "saved and read again");
			helper.setBlock(PART, Blocks.AIR);
		}
		helper.succeed();
	}

	/** The back joins redstone; the other sides a ribbon cable on a transmitter and a receiver, and nothing on a jammer. */
	@GameTest
	public void onlyTheBackOfAPartJoinsRedstone(GameTestHelper helper) {
		BlockPos at = helper.absolutePos(PART);
		for (int type : new int[] {PartRule.TRANSMITTER, PartRule.RECEIVER, PartRule.JAMMER}) {
			WirelessPartCore part = put(helper, at, type, 0, 1);
			helper.assertValueEqual(helper.getBlockState(PART).getValue(MicroHostBlock.LIGHT), 9, "light of type " + type);
			int back = FaceFrame.worldFace(0, 1, FaceFrame.BACK);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				int expected = side.get3DDataValue() == back ? WireClass.REDSTONE : type == PartRule.JAMMER ? -1 : WireClass.RIBBON;
				helper.assertValueEqual(part.connectClass(side), expected, "class to " + side + " of type " + type);
			}
			helper.setBlock(PART, Blocks.AIR);
		}
		helper.succeed();
	}
}
