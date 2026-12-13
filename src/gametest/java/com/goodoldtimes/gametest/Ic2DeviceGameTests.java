package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Devices;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.TeleporterBlockEntity;
import com.goodoldtimes.ic2.device.TeleporterRule;
import com.goodoldtimes.ic2.energy.StorageTier;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of the IndustrialCraft 2 device area. Numbers come from {@link TeleporterRule}
 * and {@code docs/modpack/industrialcraft-2-aparelhos.md}.
 */
public class Ic2DeviceGameTests {
	/** The sending teleporter: a BatBox below it, a redstone block west of it. */
	private static final BlockPos FROM = new BlockPos(1, 2, 1);
	/** The target teleporter, 4 blocks east and 4 south: sqrt(32) away. */
	private static final BlockPos TO = new BlockPos(5, 2, 5);
	/** What a pig's jump from {@link #FROM} to {@link #TO} costs: weight 100 over sqrt(32), stepped in jshell. */
	private static final int PIG_COST = 3429;
	/** Ticks given to the teleporter to act. */
	private static final int WAIT = 10;

	/** A pig on the powered teleporter lands half a block above the target, paid from the BatBox below. */
	@GameTest
	public void teleporterMovesTheMobAboveItToItsTarget(GameTestHelper helper) {
		EuStorageBlockEntity storage = pair(helper, StorageTier.BATBOX.capacity());
		check(helper, TeleporterRule.cost(TeleporterRule.ANIMAL_WEIGHT, Math.sqrt(FROM.distSqr(TO))) == PIG_COST, "the rule's cost moved");
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, FROM.above());
		helper.runAfterDelay(WAIT, () -> {
			Vec3 at = helper.relativeVec(pig.position());
			check(helper, Math.abs(at.x - (TO.getX() + 0.5)) < 1.0E-6 && Math.abs(at.z - (TO.getZ() + 0.5)) < 1.0E-6, "pig at " + at);
			check(helper, at.y >= TO.getY() + 1.0 - 1.0E-6 && at.y <= TO.getY() + TeleporterRule.OTHER_ARRIVAL + 1.0E-6, "pig height " + at.y);
			int energy = storage.buffer().energy();
			check(helper, energy == StorageTier.BATBOX.capacity() - PIG_COST, "BatBox left with " + energy);
			check(helper, helper.getBlockState(FROM).getValue(MachineBlock.ACTIVE), "the teleporter is not active");
			helper.succeed();
		});
	}

	/** One EU short of the cost: the pig stays, the BatBox keeps its energy, the teleporter is still active. */
	@GameTest
	public void teleporterWithoutEnoughEnergyDoesNothing(GameTestHelper helper) {
		EuStorageBlockEntity storage = pair(helper, PIG_COST - 1);
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, FROM.above());
		helper.runAfterDelay(WAIT, () -> {
			Vec3 at = helper.relativeVec(pig.position());
			check(helper, at.distanceTo(Vec3.atBottomCenterOf(FROM.above())) < 1.0, "pig moved to " + at);
			check(helper, storage.buffer().energy() == PIG_COST - 1, "BatBox left with " + storage.buffer().energy());
			check(helper, helper.getBlockState(FROM).getValue(MachineBlock.ACTIVE), "the teleporter is not active");
			helper.succeed();
		});
	}

	/** A target that is no longer a teleporter is forgotten and the teleporter goes idle. */
	@GameTest
	public void teleporterForgetsATargetThatIsGone(GameTestHelper helper) {
		pair(helper, StorageTier.BATBOX.capacity());
		helper.setBlock(TO, Blocks.AIR);
		TeleporterBlockEntity from = helper.getBlockEntity(FROM, TeleporterBlockEntity.class);
		helper.runAfterDelay(WAIT, () -> {
			check(helper, from.target() == null, "target kept: " + from.target());
			check(helper, !helper.getBlockState(FROM).getValue(MachineBlock.ACTIVE), "the teleporter is active");
			helper.succeed();
		});
	}

	/** The wrench takes the teleporter out whole, not as the advanced machine casing it drops when broken. */
	@GameTest
	public void wrenchRemovesTheTeleporterWhole(GameTestHelper helper) {
		helper.setBlock(FROM, Ic2Devices.TELEPORTER);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack wrench = new ItemStack(Ic2Tools.WRENCH);
		player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
		BlockPos absolute = helper.absolutePos(FROM);
		Vec3 hit = Vec3.atCenterOf(absolute).add(0.0, 0.5, 0.0);
		wrench.getItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, wrench,
				new BlockHitResult(hit, Direction.UP, absolute, false)));
		helper.assertBlockPresent(Blocks.AIR, FROM);
		helper.assertItemEntityPresent(Ic2Devices.TELEPORTER_ITEM, FROM, 2.0);
		helper.assertItemEntityNotPresent(Ic2Materials.ADVANCED_MACHINE_BLOCK_ITEM, FROM, 2.0);
		helper.succeed();
	}

	/**
	 * Two teleporters, {@link #FROM} aiming at {@link #TO}; a BatBox holding {@code energy} below
	 * {@link #FROM} and a redstone block west of it.
	 */
	private static EuStorageBlockEntity pair(GameTestHelper helper, int energy) {
		helper.setBlock(FROM, Ic2Devices.TELEPORTER);
		helper.setBlock(TO, Ic2Devices.TELEPORTER);
		helper.setBlock(FROM.below(), Ic2.storageBlock(StorageTier.BATBOX));
		EuStorageBlockEntity storage = helper.getBlockEntity(FROM.below(), EuStorageBlockEntity.class);
		storage.buffer().setEnergy(energy);
		helper.getBlockEntity(FROM, TeleporterBlockEntity.class).setTarget(helper.absolutePos(TO));
		helper.setBlock(FROM.west(), Blocks.REDSTONE_BLOCK);
		return storage;
	}
}
