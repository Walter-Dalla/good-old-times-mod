package com.goodoldtimes.gametest;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.portalgun.CubeEntity;
import com.goodoldtimes.portalgun.FaceDeviceBlock;
import com.goodoldtimes.portalgun.HeatBeamBlockEntity;
import com.goodoldtimes.portalgun.HeatBeamEmitterBlock;
import com.goodoldtimes.portalgun.PelletDeviceBlockEntity;
import com.goodoldtimes.portalgun.PelletEntity;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunEnergy;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.TurretEntity;
import com.goodoldtimes.portalgun.rule.BeamRule;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.CubeRule;
import com.goodoldtimes.portalgun.rule.PelletRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.ProjectileRule;
import com.goodoldtimes.portalgun.rule.TurretRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Portal Gun: the energy pellet and the heat beam with their devices. */
public class PortalGunEnergyGameTests {
	private static final List<Block> PELLET_DEVICES = List.of(PortalGunEnergy.PELLET_LAUNCHER, PortalGunEnergy.PELLET_CATCHER);
	private static final List<Block> BEAM_DEVICES = List.of(PortalGunEnergy.HEAT_BEAM_EMITTER, PortalGunEnergy.HEAT_BEAM_RECEIVER,
			PortalGunEnergy.HEAT_BEAM_SENSOR);
	private static final BlockPos EMITTER = new BlockPos(3, 2, 1);

	/** Each device is placed on the six faces of stone, looking away from it, and on no face of glass. */
	@GameTest
	public void launcherAndCatcherNeedASolidFace(GameTestHelper helper) {
		needASolidFace(helper, PELLET_DEVICES);
	}

	@GameTest
	public void beamDevicesNeedASolidFace(GameTestHelper helper) {
		needASolidFace(helper, BEAM_DEVICES);
	}

	/** Each device, on the six faces, is gone with one item of it left when its support is; a block beside it may go. */
	@GameTest
	public void devicesGoWhenTheSupportGoes(GameTestHelper helper) {
		goWithTheSupport(helper, PELLET_DEVICES);
	}

	@GameTest
	public void beamDevicesGoWhenTheSupportGoes(GameTestHelper helper) {
		goWithTheSupport(helper, BEAM_DEVICES);
	}

	/** Broken by a player in survival or in creative, or replaced with air, each device drops its item once. */
	@GameTest
	public void devicesDropOneItemHoweverRemoved(GameTestHelper helper) {
		BlockPos at = new BlockPos(3, 2, 3);
		helper.setBlock(at.below(), Blocks.STONE);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.snapTo(helper.absoluteVec(new Vec3(5.5, 2.0, 3.5)));
			for (Block block : List.of(PortalGunEnergy.PELLET_LAUNCHER, PortalGunEnergy.PELLET_CATCHER, PortalGunEnergy.HEAT_BEAM_EMITTER,
					PortalGunEnergy.HEAT_BEAM_RECEIVER, PortalGunEnergy.HEAT_BEAM_SENSOR)) {
				for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
					player.setGameMode(mode);
					helper.setBlock(at, block);
					check(helper, player.gameMode.destroyBlock(helper.absolutePos(at)), block + " not broken in " + mode);
					helper.assertItemEntityCountIs(block.asItem(), at, 2.0, 1);
					helper.killAllEntitiesOfClass(ItemEntity.class);
				}
				helper.setBlock(at, block);
				helper.setBlock(at, Blocks.AIR);
				helper.assertItemEntityCountIs(block.asItem(), at, 2.0, 1);
				helper.killAllEntitiesOfClass(ItemEntity.class);
			}
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/**
	 * A lamp under the support of an active device, lit through it, goes out when the device is removed.
	 * The lamp does not touch the device: only the update of the support's neighbours reaches it.
	 */
	@GameTest(maxTicks = 60)
	public void removedActiveDeviceUpdatesTheNeighboursOfItsSupport(GameTestHelper helper) {
		List<Block> devices = List.of(PortalGunEnergy.PELLET_CATCHER, PortalGunEnergy.HEAT_BEAM_RECEIVER, PortalGunEnergy.HEAT_BEAM_SENSOR);
		CompoundTag lit = new CompoundTag();
		lit.putBoolean("active", true);
		lit.putInt("timeout", 1000);
		for (int i = 0; i < devices.size(); i++) {
			BlockPos at = new BlockPos(1 + 2 * i, 4, 3);
			helper.setBlock(at.below(), Blocks.STONE);
			helper.setBlock(at, devices.get(i).defaultBlockState().setValue(FaceDeviceBlock.ACTIVE, true));
			load(helper, helper.getBlockEntity(at, BlockEntity.class), lit);
			helper.setBlock(at.below(2), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true));
		}
		helper.runAfterDelay(10, () -> {
			for (int i = 0; i < devices.size(); i++) {
				BlockPos at = new BlockPos(1 + 2 * i, 4, 3);
				helper.assertBlockProperty(at, FaceDeviceBlock.ACTIVE, true);
				helper.assertBlockProperty(at.below(2), RedstoneLampBlock.LIT, true);
				helper.setBlock(at, Blocks.AIR);
			}
		});
		helper.runAfterDelay(20, () -> {
			for (int i = 0; i < devices.size(); i++) {
				check(helper, !helper.getBlockState(new BlockPos(1 + 2 * i, 2, 3)).getValue(RedstoneLampBlock.LIT), "lamp still lit: " + devices.get(i));
			}
			helper.succeed();
		});
	}

	/** Every saved key of a launcher and of a catcher is read back and written again unchanged. */
	@GameTest
	public void pelletDeviceDataSurvivesSaving(GameTestHelper helper) {
		CompoundTag launcher = new CompoundTag();
		launcher.putBoolean("active", true);
		launcher.putInt("active_time", 7);
		launcher.putInt("release_timer", 13);
		launcher.putBoolean("powered", true);
		survivesSaving(helper, PortalGunEnergy.PELLET_LAUNCHER, launcher);
		CompoundTag catcher = new CompoundTag();
		catcher.putBoolean("active", true);
		catcher.putInt("active_time", 0);
		catcher.putInt("release_timer", 0);
		catcher.putBoolean("powered", false);
		catcher.store("origin", BlockPos.CODEC, new BlockPos(3, -4, 5));
		survivesSaving(helper, PortalGunEnergy.PELLET_CATCHER, catcher);
		helper.succeed();
	}

	/** Every saved key of an emitter and of a receiver is read back and written again unchanged. */
	@GameTest
	public void beamDeviceDataSurvivesSaving(GameTestHelper helper) {
		CompoundTag emitter = new CompoundTag();
		emitter.putBoolean("active", false);
		emitter.putBoolean("powered", true);
		emitter.putInt("timeout", 0);
		survivesSaving(helper, PortalGunEnergy.HEAT_BEAM_EMITTER, emitter);
		CompoundTag receiver = new CompoundTag();
		receiver.putBoolean("active", true);
		receiver.putBoolean("powered", false);
		receiver.putInt("timeout", 3);
		survivesSaving(helper, PortalGunEnergy.HEAT_BEAM_RECEIVER, receiver);
		survivesSaving(helper, PortalGunEnergy.HEAT_BEAM_SENSOR, receiver);
		helper.succeed();
	}

	/** An active device gives its signal to every side and, through its support, to what is behind it; an inactive one gives none. */
	@GameTest
	public void activeDevicePowersItsSupport(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos support = new BlockPos(3, 3, 3);
		helper.setBlock(support, Blocks.STONE);
		for (Block block : List.of(PortalGunEnergy.PELLET_CATCHER, PortalGunEnergy.HEAT_BEAM_RECEIVER, PortalGunEnergy.HEAT_BEAM_SENSOR)) {
			for (Direction facing : Direction.values()) {
				BlockPos at = support.relative(facing);
				BlockPos behind = helper.absolutePos(support.relative(facing.getOpposite()));
				BlockPos beside = helper.absolutePos(at.relative(facing));
				for (boolean active : new boolean[] {true, false}) {
					helper.setBlock(at, block.defaultBlockState().setValue(FaceDeviceBlock.FACING, facing).setValue(FaceDeviceBlock.ACTIVE, active));
					String what = block + " facing " + facing + " active " + active;
					check(helper, level.hasNeighborSignal(behind) == active, what + ": wrong signal behind the support");
					check(helper, level.hasNeighborSignal(beside) == active, what + ": wrong signal beside the device");
					check(helper, level.getDirectSignalTo(beside) == 0, what + ": strong signal outside the support");
				}
				helper.setBlock(at, Blocks.AIR);
			}
		}
		helper.succeed();
	}

	/** Each of the five gives light 7. */
	@GameTest
	public void devicesGiveLight(GameTestHelper helper) {
		for (Block block : PELLET_DEVICES) {
			check(helper, block.defaultBlockState().getLightEmission() == 7, block + " gives " + block.defaultBlockState().getLightEmission());
		}
		for (Block block : BEAM_DEVICES) {
			check(helper, block.defaultBlockState().getLightEmission() == 7, block + " gives " + block.defaultBlockState().getLightEmission());
		}
		helper.succeed();
	}

	/** Sand, red sand and gravel set right above a device fall at once, and so does sand that was there before it. */
	@GameTest
	public void sandAboveADeviceFalls(GameTestHelper helper) {
		List<Block> falling = List.of(Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL);
		for (int i = 0; i < falling.size(); i++) {
			BlockPos at = new BlockPos(1 + 2 * i, 2, 2);
			helper.setBlock(at.below(), Blocks.STONE);
			helper.setBlock(at, BEAM_DEVICES.get(i));
			helper.setBlock(at.above(), falling.get(i));
			check(helper, helper.getBlockState(at.above()).isAir(), falling.get(i) + " stayed above " + BEAM_DEVICES.get(i));
		}
		BlockPos under = new BlockPos(3, 2, 5);
		helper.setBlock(under.below(), Blocks.STONE);
		helper.setBlock(under.above(), Blocks.SAND);
		helper.setBlock(under, PortalGunEnergy.PELLET_CATCHER);
		check(helper, helper.getBlockState(under.above()).isAir(), "the sand stayed above a new catcher");
		check(helper, helper.getEntities(EntityTypes.FALLING_BLOCK).size() == 4, "falling " + helper.getEntities(EntityTypes.FALLING_BLOCK));
		helper.killAllEntitiesOfClass(FallingBlockEntity.class);
		helper.succeed();
	}

	/** Sand on a launcher, a full cube, lands on it and falls again, over and over, as in the original. */
	@GameTest(maxTicks = 60)
	public void sandOnALauncherNeverSettles(GameTestHelper helper) {
		BlockPos at = new BlockPos(3, 2, 3);
		helper.setBlock(at.below(), Blocks.STONE);
		helper.setBlock(at, PortalGunEnergy.PELLET_LAUNCHER);
		helper.setBlock(at.above(), Blocks.SAND);
		helper.runAfterDelay(30, () -> {
			check(helper, helper.getBlockState(at.above()).isAir(), "the sand settled on the launcher");
			check(helper, helper.getEntities(EntityTypes.FALLING_BLOCK).size() == 1, "falling " + helper.getEntities(EntityTypes.FALLING_BLOCK));
			helper.setBlock(at, Blocks.AIR);
			helper.killAllEntitiesOfClass(FallingBlockEntity.class);
			helper.succeed();
		});
	}

	/** A launcher with a signal charges for ten ticks, then a pellet leaves the middle of its face; one without a signal does nothing. */
	@GameTest(maxTicks = 60)
	public void poweredLauncherFiresAPelletAfterTheCharge(GameTestHelper helper) {
		BlockPos launcher = new BlockPos(2, 2, 1);
		placeLauncher(helper, launcher, true);
		placeLauncher(helper, new BlockPos(5, 2, 1), false);
		long[] charged = {-1};
		helper.onEachTick(() -> {
			boolean launching = launcherState(helper, launcher).launching();
			if (charged[0] < 0 && launching) {
				charged[0] = helper.getTick();
			}
			List<PelletEntity> pellets = helper.getEntities(PortalGunEnergy.ENERGY_PELLET);
			if (pellets.isEmpty()) {
				check(helper, charged[0] < 0 || helper.getTick() - charged[0] < PelletRule.CHARGE, "no pellet after the charge");
				return;
			}
			check(helper, helper.getTick() - charged[0] == PelletRule.CHARGE, "charged for " + (helper.getTick() - charged[0]));
			check(helper, pellets.size() == 1, "pellets " + pellets);
			PelletEntity pellet = pellets.getFirst();
			Vec3 born = Vec3.atCenterOf(helper.absolutePos(launcher)).add(0.0, 0.0, 0.5 + PelletRule.START_GAP);
			check(helper, pellet.position().distanceTo(born) < 1.0E-6, "born at " + pellet.position() + ", not " + born);
			check(helper, pellet.getDeltaMovement().distanceTo(new Vec3(0.0, 0.0, PelletRule.SPEED)) < 1.0E-9, "speed " + pellet.getDeltaMovement());
			helper.killAllEntitiesOfClass(PelletEntity.class);
			helper.succeed();
		});
	}

	/** Between the launcher and a wall three blocks away the pellet turns back ten times, then fades for fifteen ticks and is gone. */
	@GameTest(maxTicks = 200)
	public void pelletBouncesBetweenTwoWallsAndDiesAfterTenBounces(GameTestHelper helper) {
		BlockPos launcher = new BlockPos(3, 2, 1);
		placeLauncher(helper, launcher, false);
		helper.setBlock(launcher.south(4), Blocks.STONE);
		PelletEntity pellet = PelletEntity.launch(helper.getLevel(), helper.absolutePos(launcher), Direction.SOUTH, helper.absolutePos(launcher));
		double front = helper.absolutePos(launcher.south()).getZ();
		long[] tenth = {-1};
		helper.onEachTick(() -> {
			if (pellet.isRemoved()) {
				check(helper, tenth[0] >= 0, "gone after " + pellet.bounces() + " bounces");
				check(helper, helper.getTick() - tenth[0] == PelletRule.FADE - 1, "faded for " + (helper.getTick() - tenth[0] + 1));
				check(helper, launcherState(helper, launcher).refire() > 0, "the launcher was not told");
				helper.succeed();
				return;
			}
			check(helper, pellet.getZ() >= front && pellet.getZ() <= front + 3.0, "left the gap: " + pellet.position());
			check(helper, (pellet.bounces() >= PelletRule.MAX_BOUNCES) == (pellet.fadeTicks() > 0),
					"fade " + pellet.fadeTicks() + " after " + pellet.bounces() + " bounces");
			if (tenth[0] < 0 && pellet.bounces() == PelletRule.MAX_BOUNCES) {
				tenth[0] = helper.getTick();
			}
		});
	}

	/** A launcher that keeps its signal fires a second pellet, thirty ticks after one that burst on its first tick. */
	@GameTest(maxTicks = 100)
	public void launcherFiresAgainAfterItsPelletEnds(GameTestHelper helper) {
		BlockPos launcher = new BlockPos(3, 2, 1);
		pool(helper, launcher.south(), Blocks.WATER);
		placeLauncher(helper, launcher, true);
		long[] first = {-1};
		helper.onEachTick(() -> {
			if (helper.getEntities(PortalGunEnergy.ENERGY_PELLET).isEmpty()) {
				return;
			}
			if (first[0] < 0) {
				first[0] = helper.getTick();
				return;
			}
			// The pellet ends a tick after it is born; the launcher counts that tick as the first of its delay.
			check(helper, helper.getTick() - first[0] == PelletRule.REFIRE + PelletRule.CHARGE, "fired again after " + (helper.getTick() - first[0]));
			helper.setBlock(launcher.above(), Blocks.AIR);
			helper.killAllEntitiesOfClass(PelletEntity.class);
			helper.succeed();
		});
	}

	/** Water and lava end a pellet on the tick it is in them, with no fade. */
	@GameTest
	public void pelletDiesInWater(GameTestHelper helper) {
		List<Block> fluids = List.of(Blocks.WATER, Blocks.LAVA);
		List<PelletEntity> pellets = new ArrayList<>();
		for (int i = 0; i < fluids.size(); i++) {
			BlockPos launcher = new BlockPos(2 + 3 * i, 2, 1);
			placeLauncher(helper, launcher, false);
			pool(helper, launcher.south(), fluids.get(i));
			pellets.add(PelletEntity.launch(helper.getLevel(), helper.absolutePos(launcher), Direction.SOUTH, helper.absolutePos(launcher)));
		}
		helper.runAfterDelay(2, () -> {
			for (int i = 0; i < fluids.size(); i++) {
				check(helper, pellets.get(i).isRemoved() && pellets.get(i).fadeTicks() == 0, fluids.get(i) + ": " + pellets.get(i));
				check(helper, launcherState(helper, new BlockPos(2 + 3 * i, 2, 1)).refire() > 0, fluids.get(i) + ": the launcher was not told");
			}
			helper.succeed();
		});
	}

	/** A pellet saved after 3 bounces and loaded again shows 3 before it bounces. */
	@GameTest
	public void reloadedPelletShowsItsBounces(GameTestHelper helper) {
		PelletEntity pellet = launch(helper, new BlockPos(3, 2, 1));
		for (int i = 0; i < 3; i++) {
			pellet.turnBack();
		}
		TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		pellet.saveWithoutId(saved);
		pellet.discard();
		PelletEntity loaded = new PelletEntity(PortalGunEnergy.ENERGY_PELLET, helper.getLevel());
		check(helper, loaded.shownBounces() == 0, "a new pellet shows " + loaded.shownBounces());
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved.buildResult()));
		check(helper, loaded.bounces() == 3 && loaded.shownBounces() == 3, "it has " + loaded.bounces() + " and shows " + loaded.shownBounces());
		helper.succeed();
	}

	/** A pellet keeps its launcher, its bounces and its place in the hum. */
	@GameTest
	public void pelletDataSurvivesSaving(GameTestHelper helper) {
		CompoundTag saved = new CompoundTag();
		saved.store("launcher", BlockPos.CODEC, new BlockPos(3, -4, 5));
		saved.putInt("bounces", 6);
		saved.putInt("hum", 17);
		PelletEntity pellet = new PelletEntity(PortalGunEnergy.ENERGY_PELLET, helper.getLevel());
		pellet.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		pellet.saveWithoutId(output);
		CompoundTag again = output.buildResult();
		for (String key : saved.keySet()) {
			check(helper, saved.get(key).equals(again.get(key)), key + " wrote " + again.get(key) + ", not " + saved.get(key));
		}
		helper.succeed();
	}

	/** A cow in the way is gone with the pellet, and the launcher waits to fire again. */
	@GameTest(maxTicks = 60)
	public void pelletKillsACowItTouches(GameTestHelper helper) {
		BlockPos launcher = new BlockPos(3, 2, 1);
		PelletEntity pellet = launch(helper, launcher);
		helper.setBlock(new BlockPos(3, 1, 4), Blocks.STONE);
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 2, 4));
		helper.succeedWhen(() -> {
			check(helper, pellet.isRemoved(), "the pellet flies on");
			check(helper, cow.isRemoved() && cow.isDeadOrDying(), "the cow is there: " + cow);
			check(helper, pellet.bounces() == 0 && pellet.fadeTicks() == 0, "the pellet did not end on the cow");
			check(helper, launcherState(helper, launcher).refire() > 0, "the launcher was not told");
		});
	}

	/** A survival player in the way dies and is thrown along the pellet's way and up, but is not removed. */
	@GameTest
	public void pelletKillsAndThrowsAPlayer(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
			// Until its client says it has loaded, nothing hurts a player.
			player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
			player.snapTo(helper.absoluteVec(new Vec3(3.5, 2.0, 3.5)));
			PelletEntity pellet = launch(helper, new BlockPos(3, 2, 1));
			for (int i = 0; i < 10 && !pellet.isRemoved(); i++) {
				pellet.tick();
			}
			check(helper, pellet.isRemoved(), "the pellet flies on");
			check(helper, player.isDeadOrDying() && !player.isRemoved(), "health " + player.getHealth());
			Vec3 thrown = new Vec3(0.0, 0.42, 5.0 * PelletRule.SPEED);
			check(helper, player.getDeltaMovement().distanceTo(thrown) < 1.0E-6, "thrown at " + player.getDeltaMovement() + ", not " + thrown);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** A catcher facing the pellet takes it: it lights the lamp behind its support and its launcher does not wait to fire again. */
	@GameTest(maxTicks = 60)
	public void catcherTakesThePelletAndPowersALamp(GameTestHelper helper) {
		BlockPos launcher = new BlockPos(3, 2, 1);
		BlockPos catcher = new BlockPos(3, 2, 4);
		placeCatcher(helper, catcher);
		helper.setBlock(catcher.south(2), Blocks.REDSTONE_LAMP);
		PelletEntity pellet = launch(helper, launcher);
		helper.succeedWhen(() -> {
			check(helper, pellet.isRemoved(), "the pellet flies on");
			helper.assertBlockProperty(catcher, FaceDeviceBlock.ACTIVE, true);
			helper.assertBlockProperty(catcher.south(2), RedstoneLampBlock.LIT, true);
			check(helper, pellet.bounces() == 0, "bounces " + pellet.bounces());
			check(helper, launcherState(helper, launcher).equals(PelletRule.Launcher.IDLE), "the launcher " + launcherState(helper, launcher));
			CompoundTag saved = helper.getBlockEntity(catcher, PelletDeviceBlockEntity.class).saveCustomOnly(helper.getLevel().registryAccess());
			check(helper, saved.read("origin", BlockPos.CODEC).filter(helper.absolutePos(launcher)::equals).isPresent(), "saved " + saved);
			check(helper, saved.getBooleanOr("active", false), "saved " + saved);
		});
	}

	/** A catcher that holds a pellet turns a second one back. */
	@GameTest(maxTicks = 60)
	public void fullCatcherTurnsAPelletBack(GameTestHelper helper) {
		BlockPos catcher = new BlockPos(3, 2, 4);
		placeCatcher(helper, catcher);
		fill(helper, catcher, helper.absolutePos(new BlockPos(3, 2, 1)));
		PelletEntity pellet = launch(helper, new BlockPos(3, 2, 1));
		helper.succeedWhen(() -> {
			check(helper, pellet.bounces() == 1 && pellet.getDeltaMovement().z < 0.0, "bounces " + pellet.bounces());
			pellet.discard();
		});
	}

	/** A click lets nothing go; a sneaking click, with a gun in hand, puts the pellet out of the catcher's face and turns it off. */
	@GameTest
	public void sneakClickReleasesThePellet(GameTestHelper helper) {
		BlockPos launcher = new BlockPos(3, 2, 1);
		BlockPos catcher = new BlockPos(3, 2, 5);
		placeCatcher(helper, catcher);
		fill(helper, catcher, helper.absolutePos(launcher));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.snapTo(helper.absoluteVec(new Vec3(6.5, 2.0, 4.5)));
			click(helper, player, catcher);
			check(helper, helper.getEntities(PortalGunEnergy.ENERGY_PELLET).isEmpty(), "a plain click let the pellet go");
			player.setShiftKeyDown(true);
			click(helper, player, catcher);
			List<PelletEntity> pellets = helper.getEntities(PortalGunEnergy.ENERGY_PELLET);
			check(helper, pellets.size() == 1, "pellets " + pellets);
			helper.assertBlockProperty(catcher, FaceDeviceBlock.ACTIVE, false);
			Vec3 born = Vec3.atCenterOf(helper.absolutePos(catcher)).add(0.0, 0.0, -0.5 - PelletRule.START_GAP);
			check(helper, pellets.getFirst().position().distanceTo(born) < 1.0E-6, "born at " + pellets.getFirst().position());
			check(helper, pellets.getFirst().getDeltaMovement().z < 0.0, "speed " + pellets.getFirst().getDeltaMovement());
			TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
			pellets.getFirst().saveWithoutId(saved);
			check(helper, saved.buildResult().read("launcher", BlockPos.CODEC).filter(helper.absolutePos(launcher)::equals).isPresent(),
					"the pellet forgot its launcher");
			click(helper, player, catcher);
			check(helper, helper.getEntities(PortalGunEnergy.ENERGY_PELLET).size() == 1, "an empty catcher let a pellet go");
			fill(helper, catcher, helper.absolutePos(launcher));
			click(helper, player, catcher, new ItemStack(Items.STONE));
			check(helper, helper.getEntities(PortalGunEnergy.ENERGY_PELLET).size() == 2 && helper.getBlockState(catcher.north()).isAir(),
					"a block in hand was placed, or kept the pellet in");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.killAllEntitiesOfClass(PelletEntity.class);
		}
		helper.succeed();
	}

	/** A pellet taken to another dimension keeps its bounces and forgets its launcher, whose position is another block there. */
	@GameTest
	public void pelletForgetsItsLauncherInAnotherDimension(GameTestHelper helper) {
		PelletEntity pellet = launch(helper, new BlockPos(3, 2, 1));
		pellet.turnBack();
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		Entity moved = pellet.teleport(new TeleportTransition(nether, new Vec3(0.5, 100.0, 0.5), Vec3.ZERO, 0.0F, 0.0F, TeleportTransition.DO_NOTHING));
		check(helper, pellet.isRemoved() && moved instanceof PelletEntity && moved.level() == nether, "moved to " + moved);
		TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, nether.registryAccess());
		moved.saveWithoutId(saved);
		moved.discard();
		CompoundTag tag = saved.buildResult();
		check(helper, !tag.contains("launcher") && tag.getIntOr("bounces", 0) == 1, "saved " + tag);
		helper.succeed();
	}

	/** A pellet removed by a command tells nobody: the launcher, its signal still on, waits for the next rise of the signal. */
	@GameTest(maxTicks = 150)
	public void launcherWaitsForANewSignalWhenItsPelletIsKilled(GameTestHelper helper) {
		BlockPos launcher = new BlockPos(3, 2, 1);
		placeLauncher(helper, launcher, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertEntityPresent(PortalGunEnergy.ENERGY_PELLET))
				.thenExecute(() -> helper.getEntities(PortalGunEnergy.ENERGY_PELLET).forEach(pellet -> pellet.kill(helper.getLevel())))
				.thenExecuteFor(PelletRule.REFIRE + 2 * PelletRule.CHARGE, () -> {
					helper.assertEntityNotPresent(PortalGunEnergy.ENERGY_PELLET);
					check(helper, launcherState(helper, launcher).refire() == 0, "the launcher was told");
				})
				.thenExecute(() -> helper.setBlock(launcher.above(), Blocks.AIR))
				.thenExecuteAfter(2, () -> helper.setBlock(launcher.above(), Blocks.REDSTONE_BLOCK))
				.thenWaitUntil(() -> helper.assertEntityPresent(PortalGunEnergy.ENERGY_PELLET))
				.thenExecute(() -> {
					helper.setBlock(launcher.above(), Blocks.AIR);
					helper.killAllEntitiesOfClass(PelletEntity.class);
				})
				.thenSucceed();
	}

	/** A dropped item and an arrow in the way neither stop the pellet nor suffer. */
	@GameTest(maxTicks = 60)
	public void pelletPassesAnItemOnTheFloor(GameTestHelper helper) {
		PelletEntity pellet = launch(helper, new BlockPos(3, 2, 1));
		ItemEntity item = helper.spawnItem(Items.STICK, new Vec3(3.5, 2.4, 3.5));
		Arrow arrow = helper.spawn(EntityTypes.ARROW, new Vec3(3.5, 2.5, 4.5));
		for (Entity entity : List.of(item, arrow)) {
			entity.setNoGravity(true);
			entity.setDeltaMovement(Vec3.ZERO);
		}
		double beyond = helper.absoluteVec(new Vec3(3.5, 2.5, 5.5)).z;
		helper.succeedWhen(() -> {
			check(helper, !pellet.isRemoved() && pellet.getZ() > beyond, "the pellet is at " + pellet.position());
			check(helper, pellet.bounces() == 0 && !item.isRemoved() && !arrow.isRemoved(), "the pellet met something");
			pellet.discard();
			arrow.discard();
		});
	}

	/** A pellet that meets the edge of an empty catcher flies on through it, with no bounce, and the catcher stays empty. */
	@GameTest(maxTicks = 60)
	public void pelletPassesACatcherMetFromTheSide(GameTestHelper helper) {
		BlockPos catcher = new BlockPos(3, 2, 3);
		helper.setBlock(catcher.east(), Blocks.STONE);
		helper.setBlock(catcher, PortalGunEnergy.PELLET_CATCHER.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.WEST));
		PelletEntity pellet = launch(helper, new BlockPos(3, 2, 1));
		pellet.setPos(pellet.position().add(0.375, 0.0, 0.0));
		double beyond = helper.absoluteVec(new Vec3(3.5, 2.5, 5.5)).z;
		helper.succeedWhen(() -> {
			check(helper, !pellet.isRemoved() && pellet.getZ() > beyond, "the pellet is at " + pellet.position());
			check(helper, pellet.bounces() == 0, "bounces " + pellet.bounces());
			helper.assertBlockProperty(catcher, FaceDeviceBlock.ACTIVE, false);
			pellet.discard();
		});
	}

	/**
	 * With a signal, one segment goes from inside the emitter's cell to the face of a wall five blocks
	 * ahead, through glass and iron bars; the client gets it, the world does not save it, and it goes
	 * with the signal.
	 */
	@GameTest(maxTicks = 60)
	public void poweredEmitterBeamEndsAtTheFirstBlock(GameTestHelper helper) {
		placeEmitter(helper, true);
		helper.setBlock(EMITTER.south(5), Blocks.STONE);
		helper.setBlock(EMITTER.south(2), Blocks.GLASS);
		helper.setBlock(EMITTER.south(3), Blocks.IRON_BARS);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		helper.startSequence()
				.thenWaitUntil(() -> {
					helper.assertBlockProperty(EMITTER, HeatBeamEmitterBlock.POWERED, true);
					checkBeam(helper, emitter, 5.0);
				})
				.thenExecute(() -> {
					CompoundTag sent = emitter.getUpdateTag(helper.getLevel().registryAccess());
					HeatBeamBlockEntity client = new HeatBeamBlockEntity(emitter.getBlockPos(), emitter.getBlockState());
					load(helper, client, sent);
					check(helper, client.segments().equals(emitter.segments()), "the client has " + client.segments());
					check(helper, !emitter.saveCustomOnly(helper.getLevel().registryAccess()).contains("segments"), "the beam is saved");
					helper.setBlock(EMITTER.above(), Blocks.AIR);
				})
				.thenExecuteAfter(2, () -> {
					helper.assertBlockProperty(EMITTER, HeatBeamEmitterBlock.POWERED, false);
					check(helper, emitter.segments().isEmpty(), "without a signal: " + emitter.segments());
				})
				.thenSucceed();
	}

	@GameTest
	public void unpoweredEmitterHasNoBeam(GameTestHelper helper) {
		placeEmitter(helper, false);
		helper.runAfterDelay(5, () -> {
			HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
			check(helper, emitter.segments().isEmpty(), "segments " + emitter.segments());
			helper.assertBlockProperty(EMITTER, HeatBeamEmitterBlock.POWERED, false);
			helper.succeed();
		});
	}

	/** Straight up into the open sky the beam is one segment as long as a segment may be. */
	@GameTest(maxTicks = 60, skyAccess = true)
	public void beamReachesThirtyNineBlocksInOpenAir(GameTestHelper helper) {
		BlockPos at = new BlockPos(3, 2, 3);
		helper.setBlock(at.below(), Blocks.STONE);
		helper.setBlock(at, PortalGunEnergy.HEAT_BEAM_EMITTER);
		helper.setBlock(at.east(), Blocks.REDSTONE_BLOCK);
		helper.succeedWhen(() -> {
			List<BeamRule.Segment> segments = helper.getBlockEntity(at, HeatBeamBlockEntity.class).segments();
			check(helper, segments.size() == 1, "segments " + segments);
			Vec3 from = helper.absoluteVec(new Vec3(3.5, 2.1, 3.5));
			check(helper, vector(segments.getFirst().from()).distanceTo(from) < 1.0E-6, "from " + segments.getFirst());
			check(helper, vector(segments.getFirst().to()).distanceTo(from.add(0.0, BeamRule.LENGTH, 0.0)) < 1.0E-4, "to " + segments.getFirst());
		});
	}

	/** A cow beside the middle of the beam goes sideways out of it, flashing, with all its health; the beam goes through it to the wall. */
	@GameTest(maxTicks = 100)
	public void beamPushesACowAsideWithoutHurtingIt(GameTestHelper helper) {
		for (int x = 1; x <= 6; x++) {
			for (int z = 2; z <= 5; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}
		placeEmitter(helper, true);
		helper.setBlock(EMITTER.south(5), Blocks.STONE);
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(3.8, 2.0, 3.5));
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		double beam = helper.absoluteVec(new Vec3(3.5, 2.0, 3.5)).x;
		boolean[] flashed = {false};
		helper.onEachTick(() -> {
			check(helper, cow.getHealth() == cow.getMaxHealth(), "health " + cow.getHealth());
			if (cow.hurtTime > 0) {
				flashed[0] = true;
				checkBeam(helper, emitter, 5.0);
			}
			if (flashed[0] && cow.hurtTime == 0) {
				double aside = cow.getX() - beam;
				check(helper, aside > cow.getBbWidth() / 2.0 + BeamRule.MARGIN, "stopped " + aside + " from the beam");
				helper.succeed();
			}
		});
	}

	/** The beam ends on the wall behind a receiver, which lights the lamp beyond that wall; with the beam gone it goes off five ticks later. */
	@GameTest(maxTicks = 60)
	public void receiverPowersALampWhileLitAndStopsFiveTicksAfter(GameTestHelper helper) {
		BlockPos receiver = EMITTER.south(3);
		// Before the emitter, so it ticks before the beam of the same tick lights it.
		placeReceiver(helper, PortalGunEnergy.HEAT_BEAM_RECEIVER, receiver, Direction.NORTH);
		helper.setBlock(receiver.south(2), Blocks.REDSTONE_LAMP);
		placeEmitter(helper, true);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		long[] lit = {0, -1};
		helper.onEachTick(() -> {
			boolean active = helper.getBlockState(receiver).getValue(FaceDeviceBlock.ACTIVE);
			if (!emitter.segments().isEmpty()) {
				check(helper, active, "in the beam and off");
				helper.assertBlockProperty(receiver.south(2), RedstoneLampBlock.LIT, true);
				lit[0]++;
				lit[1] = helper.getTick();
				if (lit[0] == 2 * BeamRule.TIMEOUT) {
					helper.setBlock(EMITTER.above(), Blocks.AIR);
				}
				return;
			}
			if (lit[1] < 0) {
				return;
			}
			long dark = helper.getTick() - lit[1];
			check(helper, active == dark < BeamRule.TIMEOUT, "active " + active + ", " + dark + " ticks after the beam");
			if (!active && !helper.getBlockState(receiver.south(2)).getValue(RedstoneLampBlock.LIT)) {
				helper.succeed();
			}
		});
	}

	/** Two sensors on the floor, met from the side, are both lit and the beam goes on to the wall. */
	@GameTest(maxTicks = 60)
	public void beamPassesTwoSensorsAndActivatesBoth(GameTestHelper helper) {
		List<BlockPos> sensors = List.of(EMITTER.south(2), EMITTER.south(3));
		sensors.forEach(sensor -> placeReceiver(helper, PortalGunEnergy.HEAT_BEAM_SENSOR, sensor, Direction.UP));
		helper.setBlock(EMITTER.south(5), Blocks.STONE);
		placeEmitter(helper, true);
		helper.succeedWhen(() -> {
			checkBeam(helper, helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class), 5.0);
			sensors.forEach(sensor -> helper.assertBlockProperty(sensor, FaceDeviceBlock.ACTIVE, true));
		});
	}

	/** A boat cuts the beam; a sensor beyond it is lit all the same, since the blocks are traced first. */
	@GameTest(maxTicks = 60)
	public void sensorBehindABoatIsStillActivated(GameTestHelper helper) {
		BlockPos sensor = EMITTER.south(4);
		placeReceiver(helper, PortalGunEnergy.HEAT_BEAM_SENSOR, sensor, Direction.UP);
		helper.setBlock(EMITTER.south(5), Blocks.STONE);
		for (int x = 2; x <= 4; x++) {
			for (int z = 2; z <= 4; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}
		Boat boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(3.5, 2.0, 3.5));
		placeEmitter(helper, true);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		helper.succeedWhen(() -> {
			check(helper, emitter.segments().size() == 1, "segments " + emitter.segments());
			double end = emitter.segments().getFirst().to().z();
			check(helper, Math.abs(end - (boat.getBoundingBox().minZ - BeamRule.MARGIN)) < 1.0E-4, "the beam ends at " + end + ", the boat is " + boat.getBoundingBox());
			helper.assertBlockProperty(sensor, FaceDeviceBlock.ACTIVE, true);
		});
	}

	/** A sensor that looks at the emitter ends the beam on its front and stays off. */
	@GameTest
	public void sensorMetOnItsFrontStaysOff(GameTestHelper helper) {
		BlockPos sensor = EMITTER.south(3);
		placeReceiver(helper, PortalGunEnergy.HEAT_BEAM_SENSOR, sensor, Direction.NORTH);
		placeEmitter(helper, true);
		helper.runAfterDelay(10, () -> {
			// The post stands 0.65 out of the support, so its front is 0.35 into the cell.
			checkBeam(helper, helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class), 3.35);
			helper.assertBlockProperty(sensor, FaceDeviceBlock.ACTIVE, false);
			helper.succeed();
		});
	}

	/** A beam that only crosses the cell of a receiver and ends farther on leaves it off. */
	@GameTest
	public void beamAcrossAReceiverDoesNothing(GameTestHelper helper) {
		BlockPos receiver = EMITTER.south(2);
		placeReceiver(helper, PortalGunEnergy.HEAT_BEAM_RECEIVER, receiver, Direction.UP);
		helper.setBlock(EMITTER.south(5), Blocks.STONE);
		placeEmitter(helper, true);
		helper.runAfterDelay(10, () -> {
			checkBeam(helper, helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class), 5.0);
			helper.assertBlockProperty(receiver, FaceDeviceBlock.ACTIVE, false);
			helper.succeed();
		});
	}

	/** A receiver saved lit and loaded where no beam is goes off when its timeout ends. */
	@GameTest
	public void savedActiveReceiverStillTimesOut(GameTestHelper helper) {
		BlockPos receiver = new BlockPos(3, 2, 3);
		placeReceiver(helper, PortalGunEnergy.HEAT_BEAM_RECEIVER, receiver, Direction.UP);
		helper.setBlock(receiver, helper.getBlockState(receiver).setValue(FaceDeviceBlock.ACTIVE, true));
		CompoundTag lit = new CompoundTag();
		lit.putBoolean("active", true);
		lit.putInt("timeout", BeamRule.TIMEOUT);
		HeatBeamBlockEntity device = helper.getBlockEntity(receiver, HeatBeamBlockEntity.class);
		load(helper, device, lit);
		CompoundTag saved = device.saveCustomOnly(helper.getLevel().registryAccess());
		load(helper, device, saved);
		helper.runAfterDelay(2, () -> helper.assertBlockProperty(receiver, FaceDeviceBlock.ACTIVE, true));
		helper.runAfterDelay(BeamRule.TIMEOUT + 1, () -> {
			helper.assertBlockProperty(receiver, FaceDeviceBlock.ACTIVE, false);
			helper.succeed();
		});
	}

	/**
	 * The beam goes into the upper cell of a portal on the wall ahead and comes straight out of the
	 * upper cell of the other portal of the pair, on a wall to the side: the receiver only that portal
	 * faces is lit.
	 */
	@GameTest(maxTicks = 60)
	public void beamGoesInOnePortalAndOutTheOther(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "beamGoesInOnePortalAndOutTheOther");
		BlockPos receiver = new BlockPos(5, 2, 6);
		placeReceiver(helper, PortalGunEnergy.HEAT_BEAM_RECEIVER, receiver, Direction.WEST);
		openPortal(helper, key, PortalColour.BLUE, EMITTER.south(3), Direction.NORTH);
		openPortal(helper, key, PortalColour.ORANGE, new BlockPos(0, 2, 6), Direction.EAST);
		placeEmitter(helper, true);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		helper.succeedWhen(() -> {
			List<BeamRule.Segment> segments = emitter.segments();
			check(helper, segments.size() == 2, "segments " + segments);
			checkSegment(helper, segments.get(0), new Vec3(3.5, 2.5, 1.1), new Vec3(3.5, 2.5, 4.0));
			checkSegment(helper, segments.get(1), new Vec3(1.05, 2.5, 6.5), new Vec3(6.0, 2.5, 6.5));
			helper.assertBlockProperty(receiver, FaceDeviceBlock.ACTIVE, true);
		});
	}

	/** Into the lower cell of a portal, out of the lower cell of the other: the receiver one row down is lit. */
	@GameTest(maxTicks = 60)
	public void beamInByTheLowerCellLeavesByTheLowerCell(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "beamInByTheLowerCellLeavesByTheLowerCell");
		BlockPos receiver = new BlockPos(5, 1, 6);
		placeReceiver(helper, PortalGunEnergy.HEAT_BEAM_RECEIVER, receiver, Direction.WEST);
		// Hit one row higher, the portal's lower cell is the one in the beam's row.
		openPortal(helper, key, PortalColour.BLUE, EMITTER.south(3).above(), Direction.NORTH);
		openPortal(helper, key, PortalColour.ORANGE, new BlockPos(0, 2, 6), Direction.EAST);
		placeEmitter(helper, true);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		helper.succeedWhen(() -> {
			List<BeamRule.Segment> segments = emitter.segments();
			check(helper, segments.size() == 2, "segments " + segments);
			checkSegment(helper, segments.get(1), new Vec3(1.05, 1.5, 6.5), new Vec3(6.0, 1.5, 6.5));
			helper.assertBlockProperty(receiver, FaceDeviceBlock.ACTIVE, true);
		});
	}

	/** A portal whose pair is not open is no way on: the beam ends on the wall behind it. */
	@GameTest
	public void beamStopsAtAnUnlinkedPortal(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "beamStopsAtAnUnlinkedPortal");
		openPortal(helper, key, PortalColour.BLUE, EMITTER.south(3), Direction.NORTH);
		placeEmitter(helper, true);
		helper.runAfterDelay(10, () -> {
			checkBeam(helper, helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class), 3.0);
			helper.succeed();
		});
	}

	/**
	 * A wall portal looks down a row at the far cell of a floor portal of its pair, with a block just
	 * beyond it. The beam goes down into the floor portal, out of the wall portal, across the floor
	 * portal's cells and into it again by the side of that block, and so on: the walk ends at its cap.
	 */
	@GameTest(maxTicks = 60)
	public void beamBetweenFacingPortalsStopsAtTheCap(GameTestHelper helper) {
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "beamBetweenFacingPortalsStopsAtTheCap");
		openPortal(helper, key, PortalColour.BLUE, new BlockPos(3, 2, 0), Direction.SOUTH);
		helper.setBlock(new BlockPos(3, 0, 4), Blocks.STONE);
		helper.setBlock(new BlockPos(3, 0, 5), Blocks.STONE);
		// Flying north, the shot lays the floor portal's other cell north of the hit one.
		check(helper, PortalNetwork.of(helper.getLevel()).open(helper.getLevel(), key, PortalColour.ORANGE,
				helper.absolutePos(new BlockPos(3, 0, 5)), Direction.UP, 180.0F).isPresent(), "the floor portal did not open");
		helper.setBlock(new BlockPos(3, 1, 6), Blocks.STONE);
		BlockPos at = new BlockPos(3, 3, 5);
		helper.setBlock(at.above(), Blocks.STONE);
		helper.setBlock(at, PortalGunEnergy.HEAT_BEAM_EMITTER.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.DOWN));
		helper.setBlock(at.east(), Blocks.REDSTONE_BLOCK);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(at, HeatBeamBlockEntity.class);
		helper.succeedWhen(() -> {
			List<BeamRule.Segment> segments = emitter.segments();
			check(helper, segments.size() == BeamRule.SEGMENTS, segments.size() + " segments");
			checkSegment(helper, segments.getFirst(), new Vec3(3.5, 3.9, 5.5), new Vec3(3.5, 1.0, 5.5));
			checkSegment(helper, segments.getLast(), new Vec3(3.5, 1.5, 1.05), new Vec3(3.5, 1.5, 6.0));
		});
	}

	/**
	 * A prism cube turned to the east stops the beam, lights up and sends a second segment out of its
	 * middle to the east, which lights the receiver there.
	 */
	@GameTest(maxTicks = 60)
	public void prismCubeTurnsTheBeamAndLights(GameTestHelper helper) {
		BlockPos cell = EMITTER.south(3);
		helper.setBlock(cell.below(), Blocks.STONE);
		BlockPos receiver = new BlockPos(6, 2, 4);
		placeReceiver(helper, PortalGunEnergy.HEAT_BEAM_RECEIVER, receiver, Direction.WEST);
		// A player looking west places it turned to the east, where yaw 270 points.
		CubeEntity cube = CubeEntity.place(helper.getLevel(), helper.absolutePos(cell), CubeRule.Kind.PRISM, 270.0F);
		placeEmitter(helper, true);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		helper.succeedWhen(() -> {
			List<BeamRule.Segment> segments = emitter.segments();
			check(helper, segments.size() == 2, "segments " + segments);
			Vec3 centre = cube.getBoundingBox().getCenter();
			check(helper, Math.abs(segments.get(0).to().z() - (cube.getBoundingBox().minZ - BeamRule.MARGIN)) < 1.0E-4, "the beam reaches " + segments.get(0));
			check(helper, vector(segments.get(1).from()).distanceTo(centre) < 1.0E-6, "the second segment starts at " + segments.get(1));
			check(helper, Math.abs(segments.get(1).to().x() - helper.absoluteVec(new Vec3(7.0, 0.0, 0.0)).x) < 1.0E-4, "it ends at " + segments.get(1));
			check(helper, cube.isLit(), "the cube is dark");
			helper.assertBlockProperty(receiver, FaceDeviceBlock.ACTIVE, true);
		});
	}

	/**
	 * A prism cube rolled over sends the beam on along its roll as well as its turn: rolled up, the
	 * second segment rises. On the ground its roll settles a little every tick, so the cube is rolled
	 * up again after each one and the segment is checked against the roll it had when the beam met it.
	 */
	@GameTest(maxTicks = 60)
	public void prismCubeSendsTheBeamAlongItsRoll(GameTestHelper helper) {
		BlockPos cell = EMITTER.south(3);
		helper.setBlock(cell.below(), Blocks.STONE);
		CubeEntity cube = CubeEntity.place(helper.getLevel(), helper.absolutePos(cell), CubeRule.Kind.PRISM, 0.0F);
		roll(helper, cube, -90.0F);
		placeEmitter(helper, true);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		helper.onEachTick(() -> {
			List<BeamRule.Segment> segments = emitter.segments();
			float pitch = cube.pitch();
			if (segments.size() == 2 && pitch < -45.0F) {
				BeamRule.Segment out = segments.get(1);
				Vec3 way = vector(out.to()).subtract(vector(out.from())).normalize();
				Vec3 expected = vector(BeamRule.direction(cube.getYRot(), pitch));
				check(helper, way.distanceTo(expected) < 1.0E-4, "the beam leaves along " + way + ", the cube points " + expected);
				check(helper, way.y > 0.5, "the beam does not rise: " + way);
				helper.succeed();
			}
			roll(helper, cube, -90.0F);
		});
	}

	/** A turret in the beam stops it and burns; it is taken away before its fuse ends. */
	@GameTest(maxTicks = 60)
	public void beamSetsATurretOnFire(GameTestHelper helper) {
		BlockPos cell = EMITTER.south(3);
		helper.setBlock(cell.below(), Blocks.STONE);
		helper.setBlock(EMITTER.south(5), Blocks.STONE);
		// A faulty turret never shoots at the tests around it.
		TurretEntity turret = TurretEntity.place(helper.getLevel(), helper.absolutePos(cell), TurretRule.Kind.FAULTY, 0.0F, 1);
		placeEmitter(helper, true);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		helper.succeedWhen(() -> {
			check(helper, turret.isOnFire(), "the turret does not burn");
			List<BeamRule.Segment> segments = emitter.segments();
			check(helper, segments.size() == 1, "segments " + segments);
			double end = segments.getFirst().to().z();
			check(helper, Math.abs(end - (turret.getBoundingBox().minZ - BeamRule.MARGIN)) < 1.0E-4, "the beam ends at " + end + ", the turret is " + turret.getBoundingBox());
			turret.discard();
		});
	}

	/**
	 * A pellet flying to and fro along the beam stays at the fade count the beam gives it, and once the
	 * signal is gone it ends as many ticks later as the count has left to run.
	 */
	@GameTest(maxTicks = 100)
	public void pelletInTheBeamLivesAndEndsAfterLeavingIt(GameTestHelper helper) {
		helper.setBlock(EMITTER.south(6), Blocks.STONE);
		placeEmitter(helper, true);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		PelletEntity pellet = PelletEntity.launch(helper.getLevel(), helper.absolutePos(EMITTER.south(2)), Direction.SOUTH, null);
		int stay = 3 * PelletRule.FADE;
		long[] marks = {-1, -1};
		helper.onEachTick(() -> {
			if (!emitter.segments().isEmpty()) {
				check(helper, !pellet.isRemoved(), "the pellet ended in the beam");
				if (pellet.fadeTicks() > 0) {
					check(helper, pellet.fadeTicks() <= PelletRule.BEAM_FADE + 1, "fade " + pellet.fadeTicks() + " in the beam");
					if (marks[0] < 0) {
						marks[0] = helper.getTick();
					} else if (helper.getTick() - marks[0] == stay) {
						helper.setBlock(EMITTER.above(), Blocks.AIR);
					}
				}
				marks[1] = helper.getTick();
				return;
			}
			if (marks[1] < 0 || !pellet.isRemoved()) {
				return;
			}
			// Exact: in each tick the pellet counts before the emitter's beam sets it back, so the last
			// tick with a beam leaves it at the beam's count, and the fade runs out that many ticks later.
			long gap = helper.getTick() - marks[1];
			int left = PelletRule.FADE - PelletRule.BEAM_FADE;
			check(helper, gap == left, "the pellet ended " + gap + " ticks after the beam, not " + left);
			helper.succeed();
		});
	}

	/** A weight cube stops the beam where its grown box begins, and stays dark. */
	@GameTest(maxTicks = 60)
	public void weightCubeStopsTheBeam(GameTestHelper helper) {
		BlockPos cell = EMITTER.south(3);
		helper.setBlock(cell.below(), Blocks.STONE);
		helper.setBlock(EMITTER.south(5), Blocks.STONE);
		CubeEntity cube = CubeEntity.place(helper.getLevel(), helper.absolutePos(cell), CubeRule.Kind.WEIGHT, 0.0F);
		placeEmitter(helper, true);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		helper.succeedWhen(() -> {
			check(helper, cube.onGround(), "the cube still falls");
			List<BeamRule.Segment> segments = emitter.segments();
			check(helper, segments.size() == 1, "segments " + segments);
			double end = segments.getFirst().to().z();
			check(helper, Math.abs(end - (cube.getBoundingBox().minZ - BeamRule.MARGIN)) < 1.0E-4, "the beam ends at " + end + ", the cube is " + cube.getBoundingBox());
			check(helper, !cube.isLit(), "a weight cube lit up");
		});
	}

	/** A cube cuts the beam; a sensor beyond it is lit all the same, since the blocks are traced first. */
	@GameTest(maxTicks = 60)
	public void sensorBehindACubeIsStillActivated(GameTestHelper helper) {
		BlockPos sensor = EMITTER.south(4);
		placeReceiver(helper, PortalGunEnergy.HEAT_BEAM_SENSOR, sensor, Direction.UP);
		helper.setBlock(EMITTER.south(5), Blocks.STONE);
		BlockPos cell = EMITTER.south(2);
		helper.setBlock(cell.below(), Blocks.STONE);
		CubeEntity cube = CubeEntity.place(helper.getLevel(), helper.absolutePos(cell), CubeRule.Kind.WEIGHT, 0.0F);
		placeEmitter(helper, true);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		helper.succeedWhen(() -> {
			check(helper, emitter.segments().size() == 1, "segments " + emitter.segments());
			double end = emitter.segments().getFirst().to().z();
			check(helper, Math.abs(end - (cube.getBoundingBox().minZ - BeamRule.MARGIN)) < 1.0E-4, "the beam ends at " + end + ", the cube is " + cube.getBoundingBox());
			helper.assertBlockProperty(sensor, FaceDeviceBlock.ACTIVE, true);
		});
	}

	/**
	 * Rolls {@code cube} over to {@code pitch}. The cube has no way to be set so; in play only a knock
	 * rolls it, by a random amount, so the test writes the synced value it keeps.
	 */
	private static void roll(GameTestHelper helper, CubeEntity cube, float pitch) {
		try {
			Field field = CubeEntity.class.getDeclaredField("PITCH");
			field.setAccessible(true);
			@SuppressWarnings("unchecked")
			EntityDataAccessor<Float> accessor = (EntityDataAccessor<Float>) field.get(null);
			cube.getEntityData().set(accessor, pitch);
		} catch (ReflectiveOperationException e) {
			throw helper.assertionException(Component.literal("the cube's roll cannot be set: " + e));
		}
	}

	/** Opens the portal of {@code key} and {@code colour} on {@code face} of a stone at {@code wall}, with a stone under it. */
	private static void openPortal(GameTestHelper helper, ChannelKey key, PortalColour colour, BlockPos wall, Direction face) {
		helper.setBlock(wall, Blocks.STONE);
		helper.setBlock(wall.below(), Blocks.STONE);
		check(helper, PortalNetwork.of(helper.getLevel()).open(helper.getLevel(), key, colour, helper.absolutePos(wall), face, 0.0F)
				.isPresent(), colour + " did not open");
	}

	/** {@code segment} runs from {@code from} to {@code to}, both relative to the structure. */
	private static void checkSegment(GameTestHelper helper, BeamRule.Segment segment, Vec3 from, Vec3 to) {
		check(helper, vector(segment.from()).distanceTo(helper.absoluteVec(from)) < 1.0E-3, "from " + segment + ", not " + from);
		check(helper, vector(segment.to()).distanceTo(helper.absoluteVec(to)) < 1.0E-3, "to " + segment + ", not " + to);
	}

	/** A receiver or a sensor that looks toward {@code facing}, on stone. */
	private static void placeReceiver(GameTestHelper helper, Block block, BlockPos at, Direction facing) {
		helper.setBlock(at.relative(facing.getOpposite()), Blocks.STONE);
		helper.setBlock(at, block.defaultBlockState().setValue(FaceDeviceBlock.FACING, facing));
	}

	/** An emitter at {@link #EMITTER} that looks south, on stone, with or without a block of redstone on top. */
	private static void placeEmitter(GameTestHelper helper, boolean powered) {
		helper.setBlock(EMITTER.north(), Blocks.STONE);
		helper.setBlock(EMITTER, PortalGunEnergy.HEAT_BEAM_EMITTER.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.SOUTH));
		if (powered) {
			helper.setBlock(EMITTER.above(), Blocks.REDSTONE_BLOCK);
		}
	}

	/** The beam of the emitter at {@link #EMITTER} is one segment that ends {@code length} blocks from the near side of the emitter's cell. */
	private static void checkBeam(GameTestHelper helper, HeatBeamBlockEntity emitter, double length) {
		List<BeamRule.Segment> segments = emitter.segments();
		check(helper, segments.size() == 1, "segments " + segments);
		Vec3 cell = Vec3.atCenterOf(helper.absolutePos(EMITTER)).add(0.0, 0.0, -0.5);
		check(helper, vector(segments.getFirst().from()).distanceTo(cell.add(0.0, 0.0, 0.1)) < 1.0E-6, "from " + segments.getFirst());
		check(helper, vector(segments.getFirst().to()).distanceTo(cell.add(0.0, 0.0, length)) < 1.0E-4, "to " + segments.getFirst());
	}

	private static Vec3 vector(ProjectileRule.Point point) {
		return new Vec3(point.x(), point.y(), point.z());
	}

	/** A pellet just out of a launcher with no signal at {@code launcher}, flying south. */
	private static PelletEntity launch(GameTestHelper helper, BlockPos launcher) {
		placeLauncher(helper, launcher, false);
		return PelletEntity.launch(helper.getLevel(), helper.absolutePos(launcher), Direction.SOUTH, helper.absolutePos(launcher));
	}

	/** A catcher that looks north, on stone. */
	private static void placeCatcher(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at.south(), Blocks.STONE);
		helper.setBlock(at, PortalGunEnergy.PELLET_CATCHER.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.NORTH));
	}

	/** The catcher at {@code at} holds a pellet of {@code launcher}. */
	private static void fill(GameTestHelper helper, BlockPos at, BlockPos launcher) {
		helper.setBlock(at, helper.getBlockState(at).setValue(FaceDeviceBlock.ACTIVE, true));
		CompoundTag saved = new CompoundTag();
		saved.putBoolean("active", true);
		saved.store("origin", BlockPos.CODEC, launcher);
		load(helper, helper.getBlockEntity(at, PelletDeviceBlockEntity.class), saved);
	}

	/** A right-click of {@code player}, a portal gun in hand, on the north face of {@code pos}. */
	private static void click(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		click(helper, player, pos, new ItemStack(PortalGun.PORTAL_GUN));
	}

	private static void click(GameTestHelper helper, ServerPlayer player, BlockPos pos, ItemStack held) {
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		BlockPos absolute = helper.absolutePos(pos);
		player.gameMode.useItemOn(player, helper.getLevel(), held, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(absolute).relative(Direction.NORTH, 0.5), Direction.NORTH, absolute, false));
	}

	/** A launcher that looks south, on stone, with or without a block of redstone on top. */
	private static void placeLauncher(GameTestHelper helper, BlockPos at, boolean powered) {
		helper.setBlock(at.north(), Blocks.STONE);
		helper.setBlock(at, PortalGunEnergy.PELLET_LAUNCHER.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.SOUTH));
		if (powered) {
			helper.setBlock(at.above(), Blocks.REDSTONE_BLOCK);
		}
	}

	private static PelletRule.Launcher launcherState(GameTestHelper helper, BlockPos launcher) {
		return helper.getBlockEntity(launcher, PelletDeviceBlockEntity.class).launcher();
	}

	/** A cell of {@code fluid} with glass below, above and on the three sides away from the launcher north of it. */
	private static void pool(GameTestHelper helper, BlockPos at, Block fluid) {
		for (Direction side : Direction.values()) {
			if (side != Direction.NORTH) {
				helper.setBlock(at.relative(side), Blocks.GLASS);
			}
		}
		helper.setBlock(at, fluid);
	}

	private static void needASolidFace(GameTestHelper helper, List<Block> devices) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos support = new BlockPos(3, 3, 3);
		for (Block block : devices) {
			for (Direction face : Direction.values()) {
				helper.setBlock(support, Blocks.GLASS);
				ItemStack stack = new ItemStack(block);
				useOn(helper, player, stack, support, face);
				check(helper, helper.getBlockState(support.relative(face)).isAir() && stack.getCount() == 1, block + " on the glass, " + face);
				helper.setBlock(support, Blocks.STONE);
				useOn(helper, player, stack, support, face);
				BlockState placed = helper.getBlockState(support.relative(face));
				check(helper, placed.is(block) && placed.getValue(FaceDeviceBlock.FACING) == face, block + " on " + face + " gave " + placed);
				check(helper, stack.isEmpty(), block + ": the item was kept");
				helper.setBlock(support.relative(face), Blocks.AIR);
			}
		}
		helper.succeed();
	}

	private static void useOn(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos, Direction face) {
		BlockPos absolute = helper.absolutePos(pos);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		Vec3 at = Vec3.atCenterOf(absolute).relative(face, 0.5);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(at, face, absolute, false)));
	}

	private static void goWithTheSupport(GameTestHelper helper, List<Block> devices) {
		BlockPos support = new BlockPos(3, 3, 3);
		for (Block block : devices) {
			for (Direction facing : Direction.values()) {
				BlockPos at = support.relative(facing);
				helper.setBlock(support, Blocks.STONE);
				helper.setBlock(at, block.defaultBlockState().setValue(FaceDeviceBlock.FACING, facing));
				helper.setBlock(at.relative(facing), Blocks.STONE);
				helper.setBlock(at.relative(facing), Blocks.AIR);
				helper.assertBlockPresent(block, at);
				helper.setBlock(support, Blocks.AIR);
				helper.assertBlockPresent(Blocks.AIR, at);
			}
			helper.assertItemEntityCountIs(block.asItem(), support, 3.0, Direction.values().length);
		}
		helper.succeed();
	}

	/** {@code saved} loaded into a new block entity of {@code block} is written again as it was. */
	private static void survivesSaving(GameTestHelper helper, Block block, CompoundTag saved) {
		CompoundTag again = reload(helper, block, saved).saveCustomOnly(helper.getLevel().registryAccess());
		check(helper, again.equals(saved), block + " wrote " + again + ", not " + saved);
	}

	private static BlockEntity reload(GameTestHelper helper, Block block, CompoundTag saved) {
		BlockPos pos = new BlockPos(3, 2, 3);
		helper.setBlock(pos.below(), Blocks.STONE);
		helper.setBlock(pos, block);
		BlockEntity device = helper.getBlockEntity(pos, BlockEntity.class);
		load(helper, device, saved);
		return device;
	}

	private static void load(GameTestHelper helper, BlockEntity device, CompoundTag saved) {
		device.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
