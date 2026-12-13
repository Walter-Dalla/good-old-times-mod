package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.Ic2MachineGameTests.check;

import java.util.List;

import com.goodoldtimes.ic2.EuStorageBlock;
import com.goodoldtimes.ic2.EuStorageBlockEntity;
import com.goodoldtimes.ic2.Ic2;
import com.goodoldtimes.ic2.Ic2Construction;
import com.goodoldtimes.ic2.Ic2Devices;
import com.goodoldtimes.ic2.Ic2Electric;
import com.goodoldtimes.ic2.Ic2ElectricItems;
import com.goodoldtimes.ic2.Ic2Materials;
import com.goodoldtimes.ic2.Ic2Tools;
import com.goodoldtimes.ic2.IronFenceBlock;
import com.goodoldtimes.ic2.LuminatorBlock;
import com.goodoldtimes.ic2.LuminatorBlockEntity;
import com.goodoldtimes.ic2.MachineBlock;
import com.goodoldtimes.ic2.MagnetizerBlockEntity;
import com.goodoldtimes.ic2.TeleporterBlockEntity;
import com.goodoldtimes.ic2.TeslaBlockEntity;
import com.goodoldtimes.ic2.device.SmallDeviceRules;
import com.goodoldtimes.ic2.device.TeleporterRule;
import com.goodoldtimes.ic2.energy.CableType;
import com.goodoldtimes.ic2.energy.EuSide;
import com.goodoldtimes.ic2.energy.StorageTier;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of the IndustrialCraft 2 device area. Numbers come from {@link TeleporterRule},
 * {@link SmallDeviceRules} and {@code docs/modpack/industrialcraft-2-aparelhos.md}.
 */
public class Ic2DeviceGameTests {
	/** The sending teleporter: a BatBox below it, a redstone block west of it. */
	private static final BlockPos FROM = new BlockPos(1, 2, 1);
	/** The target teleporter, 4 blocks east and 4 south: sqrt(32) away. */
	private static final BlockPos TO = new BlockPos(5, 2, 5);
	/** What a pig's jump from {@link #FROM} to {@link #TO} costs: weight 100 over sqrt(32), stepped in jshell. */
	private static final int PIG_COST = 3429;
	/** The player of {@link #teleporterChargesAPlayerForInventoryOffHandAndArmour}: stepped in jshell. */
	private static final int PLAYER_WEIGHT = 1256;
	/** That player's jump from {@link #FROM} to {@link #TO}, stepped in jshell. */
	private static final int PLAYER_COST = 43077;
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
	 * The transmitter remembers the first teleporter, then links the second to it and the first
	 * back (it had no target); a third use on the second leaves the link unchanged; used in the air
	 * it forgets.
	 */
	@GameTest
	public void transmitterLinksTwoTeleportersBothWays(GameTestHelper helper) {
		helper.setBlock(FROM, Ic2Devices.TELEPORTER);
		helper.setBlock(TO, Ic2Devices.TELEPORTER);
		TeleporterBlockEntity from = helper.getBlockEntity(FROM, TeleporterBlockEntity.class);
		TeleporterBlockEntity to = helper.getBlockEntity(TO, TeleporterBlockEntity.class);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack transmitter = new ItemStack(Ic2Devices.FREQUENCY_TRANSMITTER);
		player.setItemInHand(InteractionHand.MAIN_HAND, transmitter);
		BlockPos fromAt = helper.absolutePos(FROM);
		BlockPos toAt = helper.absolutePos(TO);

		InteractionResult first = Ic2Devices.FREQUENCY_TRANSMITTER.useFirst(transmitter, helper.getLevel(), fromAt, player,
				InteractionHand.MAIN_HAND, Direction.UP);
		check(helper, first.consumesAction(), "first use " + first);
		check(helper, fromAt.equals(transmitter.get(Ic2Devices.TELEPORTER_TARGET)), "remembered " + transmitter.get(Ic2Devices.TELEPORTER_TARGET));
		check(helper, from.target() == null && to.target() == null, "a teleporter got a target on the first use");

		Ic2Devices.FREQUENCY_TRANSMITTER.useFirst(transmitter, helper.getLevel(), toAt, player, InteractionHand.MAIN_HAND, Direction.UP);
		check(helper, fromAt.equals(to.target()), "second teleporter aims at " + to.target());
		check(helper, toAt.equals(from.target()), "first teleporter aims at " + from.target());
		check(helper, fromAt.equals(transmitter.get(Ic2Devices.TELEPORTER_TARGET)), "remembered " + transmitter.get(Ic2Devices.TELEPORTER_TARGET));

		Ic2Devices.FREQUENCY_TRANSMITTER.useFirst(transmitter, helper.getLevel(), toAt, player, InteractionHand.MAIN_HAND, Direction.UP);
		check(helper, fromAt.equals(to.target()) && toAt.equals(from.target()), "the link changed on a repeated use");

		InteractionResult air = Ic2Devices.FREQUENCY_TRANSMITTER.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, air.consumesAction(), "use in the air " + air);
		check(helper, !transmitter.has(Ic2Devices.TELEPORTER_TARGET), "still remembers " + transmitter.get(Ic2Devices.TELEPORTER_TARGET));
		helper.succeed();
	}

	/**
	 * A player with half a stack of cobblestone, one ender pearl in the off hand, a helmet and boots
	 * weighs 1000 + 50 + 6 + 200 = 1256; the jump to {@link #TO} costs {@link #PLAYER_COST}, taken
	 * from an MFE, and the player lands on top of the target.
	 */
	@GameTest
	public void teleporterChargesAPlayerForInventoryOffHandAndArmour(GameTestHelper helper) {
		EuStorageBlockEntity storage = pair(helper, StorageTier.MFE, StorageTier.MFE.capacity());
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 32));
			player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.ENDER_PEARL));
			player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
			Vec3 above = helper.absoluteVec(Vec3.atBottomCenterOf(FROM.above()));
			player.teleportTo(above.x, above.y, above.z);
			check(helper, TeleporterRule.cost(PLAYER_WEIGHT, Math.sqrt(FROM.distSqr(TO))) == PLAYER_COST, "the rule's cost moved");
			helper.runAfterDelay(WAIT, () -> {
				int energy = storage.buffer().energy();
				check(helper, energy == StorageTier.MFE.capacity() - PLAYER_COST, "MFE left with " + energy);
				Vec3 at = helper.relativeVec(player.position());
				check(helper, Math.abs(at.x - (TO.getX() + 0.5)) < 1.0E-6 && Math.abs(at.z - (TO.getZ() + 0.5)) < 1.0E-6
						&& Math.abs(at.y - (TO.getY() + TeleporterRule.PLAYER_ARRIVAL)) < 1.0E-6, "player at " + at);
				helper.getLevel().getServer().getPlayerList().remove(player);
				helper.succeed();
			});
		} catch (RuntimeException e) {
			helper.getLevel().getServer().getPlayerList().remove(player);
			throw e;
		}
	}

	/**
	 * A full Tesla coil with a redstone block beside it shocks the pig two blocks away on its first
	 * powered tick (25 damage kills it) and empties; the same coil without the redstone block keeps
	 * its energy.
	 */
	@GameTest
	public void teslaCoilShocksTheMobBesideItUnderRedstone(GameTestHelper helper) {
		BlockPos powered = new BlockPos(1, 1, 1);
		BlockPos idle = new BlockPos(1, 1, 7);
		helper.setBlock(powered, Ic2Devices.TESLA_COIL);
		helper.setBlock(idle, Ic2Devices.TESLA_COIL);
		TeslaBlockEntity coil = helper.getBlockEntity(powered, TeslaBlockEntity.class);
		TeslaBlockEntity unpowered = helper.getBlockEntity(idle, TeslaBlockEntity.class);
		coil.rule().setEnergy(SmallDeviceRules.Tesla.MAX_ENERGY);
		unpowered.rule().setEnergy(SmallDeviceRules.Tesla.MAX_ENERGY);
		Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, powered.east(2));
		helper.setBlock(powered.west(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(WAIT, () -> {
			check(helper, !pig.isAlive(), "the pig survived with " + pig.getHealth());
			check(helper, coil.rule().energy() == 0, "the coil kept " + coil.rule().energy());
			check(helper, unpowered.rule().energy() == SmallDeviceRules.Tesla.MAX_ENERGY,
					"the coil without signal spent energy: " + unpowered.rule().energy());
			helper.succeed();
		});
	}

	/** An armor stand is no victim: beside a full, powered coil it stands, and the coil does not empty. */
	@GameTest
	public void teslaCoilLeavesAnArmorStandAlone(GameTestHelper helper) {
		BlockPos powered = new BlockPos(1, 1, 1);
		helper.setBlock(powered, Ic2Devices.TESLA_COIL);
		TeslaBlockEntity coil = helper.getBlockEntity(powered, TeslaBlockEntity.class);
		coil.rule().setEnergy(SmallDeviceRules.Tesla.MAX_ENERGY);
		ArmorStand stand = helper.spawn(EntityTypes.ARMOR_STAND, powered.east(2));
		float health = stand.getHealth();
		helper.setBlock(powered.west(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(WAIT, () -> {
			check(helper, stand.isAlive() && stand.getHealth() == health, "the armor stand was hit: " + stand.getHealth());
			check(helper, coil.rule().energy() > 0, "the coil emptied");
			helper.succeed();
		});
	}

	/**
	 * A full magnetizer fills the three iron fences in a row above it to 15 and pays 15 EU for each;
	 * a fence past a gap in the column stays empty.
	 */
	@GameTest
	public void magnetizerChargesTheFenceColumnAboveIt(GameTestHelper helper) {
		BlockPos magnetizer = new BlockPos(1, 1, 1);
		helper.setBlock(magnetizer, Ic2Devices.MAGNETIZER);
		for (int up = 1; up <= 3; up++) {
			helper.setBlock(magnetizer.above(up), Ic2Construction.IRON_FENCE);
		}
		BlockPos pastTheGap = magnetizer.above(5);
		helper.setBlock(pastTheGap, Ic2Construction.IRON_FENCE);
		MagnetizerBlockEntity entity = helper.getBlockEntity(magnetizer, MagnetizerBlockEntity.class);
		entity.rule().setEnergy(SmallDeviceRules.Magnetizer.MAX_ENERGY);
		helper.runAfterDelay(WAIT, () -> {
			for (int up = 1; up <= 3; up++) {
				int power = helper.getBlockState(magnetizer.above(up)).getValue(IronFenceBlock.POWER);
				check(helper, power == SmallDeviceRules.Magnetizer.FULL, "fence " + up + " up holds " + power);
			}
			int past = helper.getBlockState(pastTheGap).getValue(IronFenceBlock.POWER);
			check(helper, past == 0, "the fence past the gap holds " + past);
			int energy = entity.rule().energy();
			check(helper, energy == SmallDeviceRules.Magnetizer.MAX_ENERGY - 3 * SmallDeviceRules.Magnetizer.FULL,
					"the magnetizer kept " + energy);
			helper.succeed();
		});
	}

	/**
	 * A BatBox feeds a copper cable; the luminator held by that cable lights (light 15) and stores
	 * energy, while a luminator held by stone with the same cable in front of it stays dark and
	 * empty.
	 */
	@GameTest
	public void luminatorLightsWithEnergyFromACableBehindIt(GameTestHelper helper) {
		BlockPos cable = new BlockPos(2, 1, 3);
		BlockPos fed = cable.north();
		BlockPos unfed = cable.west();
		helper.setBlock(cable, Ic2.cableBlock(CableType.COPPER_CABLE));
		helper.setBlock(unfed.west(), Blocks.STONE);
		helper.setBlock(fed, luminator(Direction.NORTH, true));
		helper.setBlock(unfed, luminator(Direction.EAST, false));
		helper.setBlock(cable.south(), Ic2.storageBlock(StorageTier.BATBOX).defaultBlockState()
				.setValue(EuStorageBlock.FACING, Direction.NORTH));
		helper.getBlockEntity(cable.south(), EuStorageBlockEntity.class).buffer().setEnergy(StorageTier.BATBOX.capacity());
		LuminatorBlockEntity lit = helper.getBlockEntity(fed, LuminatorBlockEntity.class);
		LuminatorBlockEntity dark = helper.getBlockEntity(unfed, LuminatorBlockEntity.class);
		helper.runAfterDelay(WAIT, () -> {
			check(helper, helper.getBlockState(fed).getValue(LuminatorBlock.LIT), "the luminator on the cable is dark");
			check(helper, helper.getBlockState(fed).getLightEmission() == LuminatorBlock.LIGHT,
					"light " + helper.getBlockState(fed).getLightEmission());
			check(helper, lit.rule().energy() > 0, "the luminator on the cable holds " + lit.rule().energy());
			check(helper, !helper.getBlockState(unfed).getValue(LuminatorBlock.LIT), "the luminator on stone is lit");
			check(helper, dark.rule().energy() == 0, "the luminator on stone holds " + dark.rule().energy());
			helper.succeed();
		});
	}

	/** An MFE sends packets of 128 through an insulated gold cable: the luminator on it pops and leaves nothing. */
	@GameTest
	public void luminatorPopsAboveThirtyTwo(GameTestHelper helper) {
		BlockPos cable = new BlockPos(3, 1, 3);
		BlockPos lamp = cable.north();
		helper.setBlock(cable, Ic2.cableBlock(CableType.INSULATED_GOLD_CABLE));
		helper.setBlock(lamp, luminator(Direction.NORTH, true));
		helper.setBlock(cable.south(), Ic2.storageBlock(StorageTier.MFE).defaultBlockState()
				.setValue(EuStorageBlock.FACING, Direction.NORTH));
		helper.getBlockEntity(cable.south(), EuStorageBlockEntity.class).buffer().setEnergy(StorageTier.MFE.capacity());
		check(helper, SmallDeviceRules.Luminator.pops(StorageTier.MFE.output() - 1), "an MFE packet no longer pops a luminator");
		helper.runAfterDelay(WAIT, () -> {
			helper.assertBlockNotPresent(Ic2Devices.LUMINATOR, lamp);
			helper.assertItemEntityNotPresent(Ic2Devices.LUMINATOR_ITEM, lamp, 3.0);
			helper.succeed();
		});
	}

	/** A full RE battery used on a dark luminator gives it all its 10000 EU and lights it. */
	@GameTest
	public void luminatorChargesFromAnElectricItemAndLights(GameTestHelper helper) {
		BlockPos lamp = new BlockPos(2, 2, 2);
		helper.setBlock(lamp.below(), Blocks.STONE);
		helper.setBlock(lamp, luminator(Direction.UP, false));
		LuminatorBlockEntity entity = helper.getBlockEntity(lamp, LuminatorBlockEntity.class);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack battery = Ic2Electric.charged(Ic2ElectricItems.RE_BATTERY);
		player.setItemInHand(InteractionHand.MAIN_HAND, battery);
		helper.useBlock(lamp, player);
		check(helper, entity.rule().energy() == SmallDeviceRules.Luminator.MAX_ENERGY, "the lamp holds " + entity.rule().energy());
		check(helper, Ic2Electric.charge(battery) == 0, "the battery kept " + Ic2Electric.charge(battery));
		check(helper, helper.getBlockState(lamp).getValue(LuminatorBlock.LIT), "the lamp is dark");
		helper.succeed();
	}

	/** A creeper standing in a lit luminator catches fire; one beside a dark luminator does not. */
	@GameTest
	public void litLuminatorSetsAMonsterOnFire(GameTestHelper helper) {
		BlockPos lit = new BlockPos(1, 2, 1);
		BlockPos dark = new BlockPos(5, 2, 5);
		for (BlockPos lamp : List.of(lit, dark)) {
			helper.setBlock(lamp.below(), Blocks.STONE);
			helper.setBlock(lamp, luminator(Direction.UP, false));
		}
		helper.getBlockEntity(lit, LuminatorBlockEntity.class).inject(EuSide.DOWN, SmallDeviceRules.Luminator.MAX_INPUT);
		Creeper burning = helper.spawnWithNoFreeWill(EntityTypes.CREEPER, lit);
		Creeper cold = helper.spawnWithNoFreeWill(EntityTypes.CREEPER, dark);
		helper.runAfterDelay(WAIT, () -> {
			check(helper, helper.getBlockState(lit).getValue(LuminatorBlock.LIT), "the lamp is dark");
			check(helper, burning.getRemainingFireTicks() > 0, "the creeper in the lit lamp is not burning");
			check(helper, cold.getRemainingFireTicks() <= 0, "the creeper in the dark lamp is burning");
			helper.succeed();
		});
	}

	/**
	 * A wall luminator on stone is the small lamp; its support turned to glass makes it the whole
	 * plate; the support taken away removes it, and nothing drops.
	 */
	@GameTest
	public void luminatorFollowsItsSupportAndVanishesWithoutIt(GameTestHelper helper) {
		BlockPos lamp = new BlockPos(2, 2, 2);
		BlockPos support = lamp.south();
		helper.setBlock(support, Blocks.STONE);
		helper.setBlock(lamp, luminator(Direction.NORTH, false));
		helper.setBlock(support, Blocks.GLASS);
		check(helper, helper.getBlockState(lamp).getValue(LuminatorBlock.FULL_COVER), "the lamp on glass is not a whole plate");
		helper.setBlock(support, Blocks.STONE);
		check(helper, !helper.getBlockState(lamp).getValue(LuminatorBlock.FULL_COVER), "the lamp on stone is a whole plate");
		helper.setBlock(support, Blocks.AIR);
		helper.runAfterDelay(2, () -> {
			helper.assertBlockNotPresent(Ic2Devices.LUMINATOR, lamp);
			helper.assertItemEntityNotPresent(Ic2Devices.LUMINATOR_ITEM, lamp, 3.0);
			helper.succeed();
		});
	}

	/** A dark luminator facing {@code facing}, its support of the kind {@code fullCover} says. */
	private static BlockState luminator(Direction facing, boolean fullCover) {
		return Ic2Devices.LUMINATOR.defaultBlockState().setValue(LuminatorBlock.FACING, facing).setValue(LuminatorBlock.FULL_COVER, fullCover);
	}

	private static EuStorageBlockEntity pair(GameTestHelper helper, int energy) {
		return pair(helper, StorageTier.BATBOX, energy);
	}

	/**
	 * Two teleporters, {@link #FROM} aiming at {@link #TO}; a storage block of {@code tier} holding
	 * {@code energy} below {@link #FROM} and a redstone block west of it.
	 */
	private static EuStorageBlockEntity pair(GameTestHelper helper, StorageTier tier, int energy) {
		helper.setBlock(FROM, Ic2Devices.TELEPORTER);
		helper.setBlock(TO, Ic2Devices.TELEPORTER);
		helper.setBlock(FROM.below(), Ic2.storageBlock(tier));
		EuStorageBlockEntity storage = helper.getBlockEntity(FROM.below(), EuStorageBlockEntity.class);
		storage.buffer().setEnergy(energy);
		helper.getBlockEntity(FROM, TeleporterBlockEntity.class).setTarget(helper.absolutePos(TO));
		helper.setBlock(FROM.west(), Blocks.REDSTONE_BLOCK);
		return storage;
	}
}
