package com.goodoldtimes.gametest;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import com.goodoldtimes.portalgun.CubeEntity;
import com.goodoldtimes.portalgun.CubeVentBlock;
import com.goodoldtimes.portalgun.FaceDeviceBlock;
import com.goodoldtimes.portalgun.GrabbedBlockEntity;
import com.goodoldtimes.portalgun.GunPedestalEntity;
import com.goodoldtimes.portalgun.HeatBeamBlockEntity;
import com.goodoldtimes.portalgun.LaunchPlateBlockEntity;
import com.goodoldtimes.portalgun.PelletEntity;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunCubes;
import com.goodoldtimes.portalgun.PortalGunEnergy;
import com.goodoldtimes.portalgun.PortalGunFixtures;
import com.goodoldtimes.portalgun.PortalGunGear;
import com.goodoldtimes.portalgun.PortalGunSounds;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.RadioEntity;
import com.goodoldtimes.portalgun.SignalIndicatorBlock;
import com.goodoldtimes.portalgun.TurretBulletEntity;
import com.goodoldtimes.portalgun.TurretEntity;
import com.goodoldtimes.portalgun.rule.BeamRule;
import com.goodoldtimes.portalgun.rule.BulletRule;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.CubeRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.ProjectileRule;
import com.goodoldtimes.portalgun.rule.TurretRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of Portal Gun: whole flows through several devices, a crowd of them and a save in
 * the middle. Every device is placed by the test, inside its own structure.
 */
public class PortalGunFlowGameTests {
	/** An empty box of air, 14 by 8 by 13: room for a device six blocks from another and for a cube's throw. */
	private static final String FLOW_AREA = "good-old-times-gametest:quarry_area";
	private static final AABB FLOW_BOX = new AABB(0, 0, 0, 14, 8, 13);
	/**
	 * Around the crowd, more than a turret sees ({@link TurretRule#RANGE}) and than a bullet that misses
	 * flies in its life ({@link BulletRule#LIFE} ticks at about 4 blocks).
	 */
	private static final int CROWD_PADDING = 32;
	/** Cells of the stone room of the bullet tests on each side, walls included. */
	private static final int ROOM = 8;
	/** A roll that leaves a guard item placing a guard. */
	private static final int PLAIN = 1;

	/** The flow: a launcher with a lever beside it, facing south. */
	private static final BlockPos LAUNCHER = new BlockPos(2, 4, 1);
	private static final BlockPos LEVER = LAUNCHER.east();
	/** The catcher six blocks ahead of the launcher, facing it; its support is the stone south of it. */
	private static final BlockPos CATCHER = LAUNCHER.south(6);
	private static final BlockPos SUPPORT = CATCHER.south();
	/** Dust between the catcher's support and the vent: the catcher's signal goes through it. */
	private static final BlockPos DUST = SUPPORT.east();
	/** The vent hangs under stone, beside the dust. */
	private static final BlockPos VENT = DUST.east();
	/** The floor plate's first cell, under the vent; its other cell is east of it, and it throws east. */
	private static final BlockPos PLATE = new BlockPos(VENT.getX(), 1, VENT.getZ());
	/** Strength of the plate's throw, both ways: short enough to stay in the structure. */
	private static final int THROW = 1;

	/** The emitter of the beam tests in the default structure, facing south. */
	private static final BlockPos EMITTER = new BlockPos(3, 2, 1);

	/**
	 * A lever powers a launcher; its pellet reaches the catcher six blocks ahead; the catcher's signal
	 * goes into its support and, by the dust, to a vent; the vent's cube falls on a floor plate and is
	 * thrown off it.
	 */
	@GameTest(structure = FLOW_AREA, maxTicks = 200)
	public void leverToLandedCube(GameTestHelper helper) {
		buildFlow(helper);
		helper.startSequence()
				.thenExecuteAfter(1, () -> helper.pullLever(LEVER))
				.thenWaitUntil(() -> checkFlowEnded(helper))
				.thenSucceed();
	}

	/**
	 * A powered emitter, a sensor on the floor the beam passes and a receiver against the wall it ends on:
	 * both are on, and an indicator on the side of that wall is lit. Once the emitter loses its signal,
	 * all three are off within {@link BeamRule#TIMEOUT} ticks and one more.
	 */
	@GameTest(maxTicks = 80)
	public void beamLightsAnIndicator(GameTestHelper helper) {
		BlockPos sensor = EMITTER.south(2);
		BlockPos receiver = EMITTER.south(4);
		BlockPos wall = receiver.south();
		BlockPos indicator = wall.east();
		helper.setBlock(sensor.below(), Blocks.STONE);
		helper.setBlock(sensor, PortalGunEnergy.HEAT_BEAM_SENSOR.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.UP));
		// Before the emitter, so it ticks before the beam of the same tick lights it.
		helper.setBlock(wall, Blocks.STONE);
		helper.setBlock(receiver, PortalGunEnergy.HEAT_BEAM_RECEIVER.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.NORTH));
		use(helper, helper.makeMockPlayer(GameType.SURVIVAL), PortalGunFixtures.SIGNAL_INDICATOR_ITEM, wall, Direction.EAST);
		helper.assertBlockPresent(PortalGunFixtures.SIGNAL_INDICATOR, indicator);
		placeEmitter(helper);
		long[] off = {-1};
		helper.onEachTick(() -> {
			boolean sensorOn = helper.getBlockState(sensor).getValue(FaceDeviceBlock.ACTIVE);
			boolean receiverOn = helper.getBlockState(receiver).getValue(FaceDeviceBlock.ACTIVE);
			boolean lit = helper.getBlockState(indicator).getValue(SignalIndicatorBlock.LIT);
			if (off[0] < 0) {
				if (sensorOn && receiverOn && lit) {
					helper.setBlock(EMITTER.above(), Blocks.AIR);
					off[0] = helper.getTick();
				}
				return;
			}
			long since = helper.getTick() - off[0];
			if (!sensorOn && !receiverOn && !lit) {
				helper.succeed();
				return;
			}
			check(helper, since <= BeamRule.TIMEOUT + 1, since + " ticks after the signal went: sensor " + sensorOn + ", receiver " + receiverOn
					+ ", indicator " + lit);
		});
	}

	/**
	 * Eight launchers on one line of dust, each facing its own catcher six blocks away; four vents given
	 * a signal twice; twelve guards around a pen of cows that no bullet harms. At the end every catcher
	 * holds its pellet and none flies, each vent has one released cube (its second signal destroyed the
	 * first), no bullet outlived its life and no turret was hurt by the bullets of another. Any exception
	 * of the server in these ticks stops the run.
	 */
	@GameTest(structure = FLOW_AREA, padding = CROWD_PADDING, maxTicks = 2 * CubeRule.Vent.REFILL_AT + 60)
	public void aCrowdOfDevicesKeepsItsCounts(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		List<BlockPos> catchers = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			BlockPos launcher = new BlockPos(2 + i, 5, 1);
			placeFacing(helper, PortalGunEnergy.PELLET_LAUNCHER, launcher, Direction.SOUTH);
			helper.setBlock(launcher.above(), dust(Direction.EAST, Direction.WEST));
			catchers.add(launcher.south(6));
			placeFacing(helper, PortalGunEnergy.PELLET_CATCHER, launcher.south(6), Direction.NORTH);
		}
		BlockPos lineSource = new BlockPos(1, 6, 1);
		List<BlockPos> vents = IntStream.range(0, 4).mapToObj(j -> new BlockPos(11, 5, 1 + 3 * j)).toList();
		vents.forEach(vent -> hangVent(helper, vent));
		for (int x = 4; x <= 7; x++) {
			for (int z = 3; z <= 5; z += 2) {
				Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(x, 1, z));
				cow.setPermanentlyInvulnerable(true);
			}
		}
		List<TurretEntity> turrets = new ArrayList<>();
		for (int x = 3; x <= 9; x += 2) {
			turrets.add(guard(helper, new BlockPos(x, 1, 1), 0.0F));
			turrets.add(guard(helper, new BlockPos(x, 1, 7), 180.0F));
		}
		for (int z = 3; z <= 5; z += 2) {
			turrets.add(guard(helper, new BlockPos(1, 1, z), -90.0F));
			turrets.add(guard(helper, new BlockPos(10, 1, z), 90.0F));
		}
		AABB around = helper.absoluteAABB(FLOW_BOX).inflate(CROWD_PADDING);
		Map<UUID, Long> born = new HashMap<>();
		helper.onEachTick(() -> {
			for (TurretBulletEntity bullet : helper.getLevel().getEntitiesOfClass(TurretBulletEntity.class, around)) {
				long first = born.computeIfAbsent(bullet.getUUID(), uuid -> helper.getTick());
				// Seen first on the tick it was fired at the latest, it ends on the tick its age passes the life.
				check(helper, helper.getTick() - first <= BulletRule.LIFE + 1, "a bullet lives " + (helper.getTick() - first) + " ticks");
			}
		});
		helper.startSequence()
				.thenExecuteAfter(1, () -> {
					helper.setBlock(lineSource, Blocks.REDSTONE_BLOCK);
					vents.forEach(vent -> helper.setBlock(vent.east(), Blocks.REDSTONE_BLOCK));
				})
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> vents.forEach(vent -> helper.setBlock(vent.east(), Blocks.AIR)))
				.thenExecuteAfter(5, () -> vents.forEach(vent -> helper.setBlock(vent.east(), Blocks.REDSTONE_BLOCK)))
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT + 5, () -> {
					catchers.forEach(catcher -> helper.assertBlockProperty(catcher, FaceDeviceBlock.ACTIVE, true));
					List<PelletEntity> pellets = flowEntities(helper, PelletEntity.class);
					check(helper, pellets.isEmpty(), pellets.size() + " pellets fly");
					for (BlockPos vent : vents) {
						AABB below = helper.absoluteAABB(new AABB(vent.getX(), 0, vent.getZ(), vent.getX() + 1, vent.getY(), vent.getZ() + 1));
						long released = helper.getLevel().getEntitiesOfClass(CubeEntity.class, below).stream().filter(cube -> !cube.isStored()).count();
						check(helper, released == 1, "the vent at " + vent + " has " + released + " released cubes");
					}
					check(helper, !born.isEmpty(), "no turret fired");
					for (TurretEntity turret : turrets) {
						check(helper, turret.isAlive() && turret.getHealth() == turret.getMaxHealth(), "a turret has " + turret.getHealth());
					}
					turrets.forEach(Entity::discard);
					helper.setBlock(lineSource, Blocks.AIR);
					for (BlockPos catcher : catchers) {
						helper.setBlock(catcher.north(6), Blocks.AIR);
					}
				})
				.thenSucceed();
	}

	/**
	 * The flow of {@link #leverToLandedCube}, with every block entity and every entity of it saved and
	 * loaded once while the pellet flies and the vent is still closed, and again half-way through the
	 * vent's cycle. The pellet keeps its bounces and its launcher but its age starts again, the launcher
	 * keeps its charge, the catcher stays on, and the vent,
	 * whose cycle is not saved, waits idle with its released cube until the test gives it a new signal:
	 * then that cube goes and the next one is thrown.
	 */
	@GameTest(structure = FLOW_AREA, maxTicks = 300)
	public void everyDeviceGoesOnAfterASaveInTheMiddle(GameTestHelper helper) {
		buildFlow(helper);
		long[] opened = {-1};
		UUID[] first = {null};
		helper.startSequence()
				.thenExecuteAfter(1, () -> helper.pullLever(LEVER))
				.thenWaitUntil(() -> {
					List<PelletEntity> pellets = flowEntities(helper, PelletEntity.class);
					check(helper, pellets.size() == 1, pellets.size() + " pellets");
					check(helper, helper.relativeVec(pellets.getFirst().position()).z > LAUNCHER.getZ() + 2.0, "the pellet is still near the launcher");
				})
				.thenExecute(() -> {
					check(helper, !helper.getBlockState(VENT).getValue(CubeVentBlock.OPEN), "the vent opened before the pellet arrived");
					PelletEntity pellet = flowEntities(helper, PelletEntity.class).getFirst();
					CompoundTag before = save(helper, pellet);
					int age = pelletAge(helper, pellet);
					check(helper, age > 0, "the pellet has no age yet");
					CompoundTag launcherBefore = saveBlockEntity(helper, LAUNCHER);
					check(helper, launcherBefore.getIntOr("active_time", 0) > 0, "the launch is over: " + launcherBefore);
					reloadFlow(helper);
					PelletEntity loaded = flowEntities(helper, PelletEntity.class).getFirst();
					check(helper, loaded != pellet, "the pellet was not loaded again");
					CompoundTag after = save(helper, loaded);
					for (String key : List.of("launcher", "bounces")) {
						check(helper, before.get(key) != null && before.get(key).equals(after.get(key)), key + ": " + before.get(key) + " became " + after.get(key));
					}
					// As in the original, the age is not saved: it starts again.
					check(helper, pelletAge(helper, loaded) == 0, "the pellet kept the age " + pelletAge(helper, loaded) + " of " + age);
					CompoundTag launcherAfter = saveBlockEntity(helper, LAUNCHER);
					for (String key : List.of("active_time", "release_timer")) {
						check(helper, launcherBefore.get(key) != null && launcherBefore.get(key).equals(launcherAfter.get(key)),
								"the launcher's " + key + ": " + launcherBefore.get(key) + " became " + launcherAfter.get(key));
					}
				})
				.thenWaitUntil(() -> check(helper, helper.getBlockState(VENT).getValue(CubeVentBlock.OPEN), "the vent is closed"))
				.thenExecute(() -> opened[0] = helper.getTick())
				.thenExecuteAfter(CubeRule.Vent.REFILL_AT / 2, () -> {
					check(helper, helper.getTick() - opened[0] < CubeRule.Vent.REFILL_AT, "the vent's cycle is over");
					List<CubeEntity> released = released(helper);
					check(helper, released.size() == 1, "released " + released);
					first[0] = released.getFirst().getUUID();
					reloadFlow(helper);
				})
				.thenExecuteAfter(5, () -> {
					helper.assertBlockProperty(CATCHER, FaceDeviceBlock.ACTIVE, true);
					CompoundTag catcher = helper.getBlockEntity(CATCHER, BlockEntity.class).saveCustomOnly(helper.getLevel().registryAccess());
					check(helper, catcher.getBooleanOr("active", false), "the catcher saved " + catcher);
					check(helper, !helper.getBlockState(VENT).getValue(CubeVentBlock.OPEN), "the vent goes on with its cycle");
					List<CubeEntity> released = released(helper);
					check(helper, released.size() == 1 && released.getFirst().getUUID().equals(first[0]), "released " + released);
					helper.setBlock(DUST, Blocks.AIR);
				})
				.thenExecuteAfter(3, () -> helper.setBlock(DUST, dust(Direction.EAST, Direction.WEST)))
				.thenWaitUntil(() -> {
					check(helper, released(helper).stream().noneMatch(cube -> cube.getUUID().equals(first[0])), "the first cube is still there");
					checkFlowEnded(helper);
				})
				.thenSucceed();
	}

	/**
	 * Bullets of a guard pass a gun pedestal and meet the cow behind it, which is hurt in time; the same
	 * bullets with a weight cube in the way end on it, and the cow behind that never is.
	 */
	@GameTest
	public void bulletEndsOnACubeAndPassesAPedestal(GameTestHelper helper) {
		room(helper);
		// Turned to the wall, it sees neither cow and only lends the bullets its name.
		TurretEntity guard = TurretEntity.place(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), TurretRule.Kind.GUARD, 180.0F, PLAIN);
		GunPedestalEntity pedestal = add(helper, new GunPedestalEntity(PortalGunGear.PEDESTAL, helper.getLevel()), new Vec3(2.5, 1.0, 3.5));
		Cow behindPedestal = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(2, 1, 5));
		CubeEntity cube = CubeEntity.place(helper.getLevel(), helper.absolutePos(new BlockPos(5, 1, 3)), CubeRule.Kind.WEIGHT, 0.0F);
		Cow behindCube = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(5, 1, 5));
		List<TurretBulletEntity> bullets = new ArrayList<>();
		for (int i = 0; i < 50; i++) {
			bullets.add(bullet(helper, guard, new Vec3(2.5, 1.5, 1.9), new Vec3(0.0, 0.0, 1.0)));
			bullets.add(bullet(helper, guard, new Vec3(5.5, 1.5, 1.9), new Vec3(0.0, 0.0, 1.0)));
		}
		helper.startSequence()
				.thenExecuteAfter(8, () -> {
					check(helper, bullets.stream().allMatch(TurretBulletEntity::isRemoved), "a bullet flies on");
					check(helper, behindPedestal.getLastHurtByMob() == guard, "the cow behind the pedestal was not hurt");
					check(helper, behindCube.getLastHurtByMob() == null && behindCube.getHealth() == behindCube.getMaxHealth(),
							"the cow behind the cube has " + behindCube.getHealth());
					check(helper, !pedestal.isRemoved() && !cube.isRemoved(), "the pedestal or the cube is gone");
				})
				.thenSucceed();
	}

	/** Bullets end on a radio with the ricochet off a cube or a radio, and the radio stays, dropping nothing. */
	@GameTest
	public void bulletEndsOnARadioWithoutBreakingIt(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = TurretEntity.place(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), TurretRule.Kind.GUARD, 180.0F, PLAIN);
		RadioEntity radio = add(helper, new RadioEntity(PortalGunCubes.TEST_RADIO, helper.getLevel()), new Vec3(3.5, 1.0, 3.5));
		Cow behind = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 1, 5));
		List<Packet<?>> sent = sentTo(helper, listener(helper, new Vec3(5.5, 1.0, 1.5)));
		List<TurretBulletEntity> bullets = IntStream.range(0, 20)
				.mapToObj(i -> bullet(helper, guard, new Vec3(3.5, 1.2, 1.9), new Vec3(0.0, 0.0, 1.0))).toList();
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					check(helper, bullets.stream().allMatch(TurretBulletEntity::isRemoved), "a bullet flies on");
					check(helper, !radio.isRemoved(), "the radio broke");
					check(helper, dropped(helper, PortalGunCubes.RADIO_ITEM) == 0, "the radio dropped its item");
					check(helper, behind.getLastHurtByMob() == null, "the cow behind the radio was hurt");
					Vec3 at = radio.getBoundingBox().getCenter();
					List<ClientboundSoundPacket> ricochets = sent.stream().filter(ClientboundSoundPacket.class::isInstance)
							.map(ClientboundSoundPacket.class::cast)
							.filter(packet -> packet.getSound().value() == PortalGunSounds.TURRET_RICOCHET
									&& new Vec3(packet.getX(), packet.getY(), packet.getZ()).distanceTo(at) < 2.0)
							.toList();
					check(helper, !ricochets.isEmpty(), "no ricochet was heard");
					check(helper, ricochets.stream().allMatch(packet -> packet.getPitch() == BulletRule.ENTITY_RICOCHET_PITCH),
							"a ricochet off the radio at another pitch");
				})
				.thenSucceed();
	}

	/**
	 * A grabbed block is nothing to a bullet, as in the original: the bullets go through it and meet the
	 * cow behind it, which is hurt in time, and the block stays where it hangs.
	 */
	@GameTest
	public void bulletPassesAGrabbedBlock(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = TurretEntity.place(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)), TurretRule.Kind.GUARD, 180.0F, PLAIN);
		BlockPos cell = new BlockPos(3, 1, 3);
		helper.setBlock(cell, Blocks.STONE);
		GrabbedBlockEntity grabbed = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(cell));
		check(helper, grabbed != null, "the stone was not lifted");
		// Held as a pull holds it: free, it would fall and be a block again.
		grabbed.setPulled(true);
		Vec3 at = grabbed.position();
		Cow behind = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 1, 5));
		List<TurretBulletEntity> bullets = IntStream.range(0, 50)
				.mapToObj(i -> bullet(helper, guard, new Vec3(3.5, 1.5, 1.9), new Vec3(0.0, 0.0, 1.0))).toList();
		helper.startSequence()
				.thenExecuteAfter(8, () -> {
					check(helper, bullets.stream().allMatch(TurretBulletEntity::isRemoved), "a bullet flies on");
					check(helper, behind.getLastHurtByMob() == guard, "the cow behind the grabbed block was not hurt");
					check(helper, !grabbed.isRemoved() && grabbed.position().distanceTo(at) < 1.0E-6, "the grabbed block moved or is gone");
					grabbed.discard();
				})
				.thenSucceed();
	}

	/**
	 * A beam that ends on a portal linked to the moon ends there with no spark; once the moon portal is
	 * closed, the same portal, unlinked, gives the spark. The moon portal pulls what is within its reach:
	 * the emitter stands beyond it and the floor in front is of bedrock, which it cannot lift.
	 */
	@GameTest(structure = FLOW_AREA, maxTicks = 80)
	public void beamAtAMoonLinkedPortalEndsWithoutASpark(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		floor(helper, Blocks.BEDROCK);
		BlockPos emitter = new BlockPos(7, 2, 1);
		BlockPos wall = new BlockPos(7, 2, 12);
		helper.setBlock(wall, Blocks.STONE);
		helper.setBlock(wall.below(), Blocks.STONE);
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "beamAtAMoonLinkedPortalEndsWithoutASpark");
		PortalNetwork network = PortalNetwork.of(level);
		check(helper, network.open(level, key, PortalColour.BLUE, helper.absolutePos(wall), Direction.NORTH, 0.0F).isPresent(), "the portal did not open");
		helper.runBeforeTestEnd(() -> network.closeKey(level, key));
		network.openMoon(level, key, PortalColour.ORANGE);
		BlockPos portal = wall.north();
		check(helper, network.moonLinked(helper.absolutePos(portal)), "the portal is not linked to the moon");
		List<Packet<?>> sent = sentTo(helper, listener(helper, new Vec3(7.5, 3.0, 0.5)));
		helper.setBlock(emitter.north(), Blocks.STONE);
		helper.setBlock(emitter, PortalGunEnergy.HEAT_BEAM_EMITTER.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.SOUTH));
		helper.setBlock(emitter.above(), Blocks.REDSTONE_BLOCK);
		HeatBeamBlockEntity beam = helper.getBlockEntity(emitter, HeatBeamBlockEntity.class);
		Vec3 end = helper.absoluteVec(new Vec3(7.5, 2.5, 12.0));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, !beam.segments().isEmpty(), "no beam"))
				.thenExecuteFor(5, () -> {
					List<BeamRule.Segment> segments = beam.segments();
					check(helper, segments.size() == 1, "segments " + segments);
					check(helper, vector(segments.getLast().to()).distanceTo(end) < 1.0E-3, "the beam ends at " + segments.getLast());
					check(helper, sparks(sent, end) == 0, "a spark at the moon portal");
				})
				.thenExecute(() -> {
					network.closeColour(level, key, PortalColour.ORANGE);
					check(helper, !network.moonLinked(helper.absolutePos(portal)), "still linked to the moon");
				})
				.thenWaitUntil(() -> check(helper, sparks(sent, end) > 0, "no spark at the unlinked portal"))
				.thenSucceed();
	}

	/** A gun pedestal between the emitter and a receiver is no obstacle: the receiver is lit. */
	@GameTest(maxTicks = 60)
	public void beamPassesAPedestal(GameTestHelper helper) {
		BlockPos receiver = EMITTER.south(4);
		helper.setBlock(receiver.south(), Blocks.STONE);
		helper.setBlock(receiver, PortalGunEnergy.HEAT_BEAM_RECEIVER.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.NORTH));
		BlockPos cell = EMITTER.south(2);
		helper.setBlock(cell.below(), Blocks.STONE);
		GunPedestalEntity pedestal = add(helper, new GunPedestalEntity(PortalGunGear.PEDESTAL, helper.getLevel()), Vec3.atBottomCenterOf(cell));
		placeEmitter(helper);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		helper.succeedWhen(() -> {
			check(helper, !pedestal.isRemoved(), "the pedestal is gone");
			List<BeamRule.Segment> segments = emitter.segments();
			check(helper, segments.size() == 1, "segments " + segments);
			check(helper, Math.abs(helper.relativeVec(vector(segments.getFirst().to())).z - receiver.south().getZ()) < 1.0E-4,
					"the beam ends at " + segments.getFirst());
			helper.assertBlockProperty(receiver, FaceDeviceBlock.ACTIVE, true);
		});
	}

	/** A radio stops the beam where its grown box begins, as a solid thing, and is neither pushed nor burnt. */
	@GameTest(maxTicks = 60)
	public void radioStopsTheBeamAndIsNotPushed(GameTestHelper helper) {
		BlockPos cell = EMITTER.south(3);
		helper.setBlock(cell.below(), Blocks.STONE);
		helper.setBlock(EMITTER.south(5), Blocks.STONE);
		RadioEntity radio = add(helper, new RadioEntity(PortalGunCubes.TEST_RADIO, helper.getLevel()), Vec3.atBottomCenterOf(cell));
		Vec3 at = radio.position();
		placeEmitter(helper);
		HeatBeamBlockEntity emitter = helper.getBlockEntity(EMITTER, HeatBeamBlockEntity.class);
		helper.runAfterDelay(10, () -> {
			List<BeamRule.Segment> segments = emitter.segments();
			check(helper, segments.size() == 1, "segments " + segments);
			double end = segments.getFirst().to().z();
			check(helper, Math.abs(end - (radio.getBoundingBox().minZ - BeamRule.MARGIN)) < 1.0E-4, "the beam ends at " + end + ", the radio is "
					+ radio.getBoundingBox());
			check(helper, !radio.isRemoved() && !radio.isOnFire(), "the radio is gone or burns");
			check(helper, radio.position().distanceTo(at) < 1.0E-6, "the radio moved to " + radio.position());
			check(helper, radio.getDeltaMovement().horizontalDistanceSqr() == 0.0, "the radio moves at " + radio.getDeltaMovement());
			helper.succeed();
		});
	}

	/** Builds the flow of {@link #leverToLandedCube}, every device but the lever's pull. */
	private static void buildFlow(GameTestHelper helper) {
		floor(helper, Blocks.STONE);
		placeFacing(helper, PortalGunEnergy.PELLET_LAUNCHER, LAUNCHER, Direction.SOUTH);
		helper.setBlock(LEVER.below(), Blocks.STONE);
		helper.setBlock(LEVER, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR)
				.setValue(LeverBlock.FACING, Direction.NORTH));
		placeFacing(helper, PortalGunEnergy.PELLET_CATCHER, CATCHER, Direction.NORTH);
		helper.setBlock(DUST.below(), Blocks.STONE);
		helper.setBlock(DUST, dust(Direction.EAST, Direction.WEST));
		hangVent(helper, VENT);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setYRot(-90.0F);
		use(helper, player, PortalGunFixtures.LAUNCH_PLATE_ITEM, PLATE.below(), Direction.UP);
		for (BlockPos cell : List.of(PLATE, PLATE.east())) {
			helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, cell);
			helper.getBlockEntity(cell, LaunchPlateBlockEntity.class).setOptions(THROW, THROW, false);
		}
	}

	/**
	 * The end of the flow: the catcher holds the pellet, the vent has released exactly one cube that is
	 * alive, and the plate threw it east past both its cells.
	 */
	private static void checkFlowEnded(GameTestHelper helper) {
		helper.assertBlockProperty(CATCHER, FaceDeviceBlock.ACTIVE, true);
		List<CubeEntity> released = released(helper);
		check(helper, released.size() == 1, "released " + released);
		CubeEntity cube = released.getFirst();
		check(helper, cube.isAlive(), "the cube is dead");
		check(helper, !cube.getBoundingBox().intersects(helper.absoluteAABB(new AABB(PLATE))), "the cube is in the plate's cell");
		check(helper, helper.relativeVec(cube.position()).x > PLATE.getX() + 2.0, "the cube was not thrown: " + helper.relativeVec(cube.position()));
	}

	/** Saves and loads every block entity and every entity of the flow, each in its place. */
	private static void reloadFlow(GameTestHelper helper) {
		for (BlockPos pos : List.of(LAUNCHER, CATCHER, VENT, PLATE, PLATE.east())) {
			reloadBlockEntity(helper, pos);
		}
		flowEntities(helper, PelletEntity.class).forEach(pellet -> reloadEntity(helper, pellet));
		flowEntities(helper, CubeEntity.class).forEach(cube -> reloadEntity(helper, cube));
	}

	/** Puts a new block entity, loaded with the saved data of the one at {@code pos}, in its place. */
	private static void reloadBlockEntity(GameTestHelper helper, BlockPos pos) {
		BlockEntity old = helper.getBlockEntity(pos, BlockEntity.class);
		CompoundTag saved = old.saveWithoutMetadata(helper.getLevel().registryAccess());
		BlockEntity loaded = old.getType().create(old.getBlockPos(), old.getBlockState());
		check(helper, loaded != null, "no block entity of " + old.getType());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		helper.getLevel().setBlockEntity(loaded);
	}

	/** Takes {@code entity} out of the world and adds a new one loaded with its saved data, as a reload of its chunk does. */
	private static void reloadEntity(GameTestHelper helper, Entity entity) {
		CompoundTag saved = save(helper, entity);
		entity.discard();
		Entity loaded = entity.getType().create(helper.getLevel(), EntitySpawnReason.LOAD);
		check(helper, loaded != null, "no entity of " + entity.getType());
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		check(helper, helper.getLevel().addFreshEntity(loaded), "the " + entity.getType() + " could not come back");
	}

	private static CompoundTag saveBlockEntity(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, BlockEntity.class).saveCustomOnly(helper.getLevel().registryAccess());
	}

	/** The pellet's age, which it does not show: the test reads the field. */
	private static int pelletAge(GameTestHelper helper, PelletEntity pellet) {
		try {
			Field field = PelletEntity.class.getDeclaredField("age");
			field.setAccessible(true);
			return field.getInt(pellet);
		} catch (ReflectiveOperationException e) {
			throw helper.assertionException(Component.literal("the pellet's age cannot be read: " + e));
		}
	}

	private static CompoundTag save(GameTestHelper helper, Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
	}

	private static <T extends Entity> List<T> flowEntities(GameTestHelper helper, Class<T> type) {
		return helper.getLevel().getEntitiesOfClass(type, helper.absoluteAABB(FLOW_BOX));
	}

	/** The cubes out of their vents. */
	private static List<CubeEntity> released(GameTestHelper helper) {
		return flowEntities(helper, CubeEntity.class).stream().filter(cube -> !cube.isStored()).toList();
	}

	/** Stone behind {@code at} and {@code block} on it, looking away from it toward {@code facing}. */
	private static void placeFacing(GameTestHelper helper, Block block, BlockPos at, Direction facing) {
		helper.setBlock(at.relative(facing.getOpposite()), Blocks.STONE);
		helper.setBlock(at, block.defaultBlockState().setValue(FaceDeviceBlock.FACING, facing));
	}

	/** Stone above {@code at} and a vent of weight cubes hung under it, as a player hangs it. */
	private static void hangVent(GameTestHelper helper, BlockPos at) {
		helper.setBlock(at.above(), Blocks.STONE);
		use(helper, helper.makeMockPlayer(GameType.SURVIVAL), PortalGunCubes.vent(CubeRule.Kind.WEIGHT), at.above(), Direction.DOWN);
		helper.assertBlockPresent(PortalGunCubes.CUBE_VENT, at);
	}

	/** A line of dust that runs from one side to the other. */
	private static BlockState dust(Direction one, Direction other) {
		return Blocks.REDSTONE_WIRE.defaultBlockState().setValue(RedstoneWireBlock.PROPERTY_BY_DIRECTION.get(one), RedstoneSide.SIDE)
				.setValue(RedstoneWireBlock.PROPERTY_BY_DIRECTION.get(other), RedstoneSide.SIDE);
	}

	/** {@code block} under the whole flow area, its top at y 1. */
	private static void floor(GameTestHelper helper, Block block) {
		BlockPos.betweenClosed(0, 0, 0, (int) FLOW_BOX.maxX - 1, 0, (int) FLOW_BOX.maxZ - 1).forEach(pos -> helper.setBlock(pos, block));
	}

	private static TurretEntity guard(GameTestHelper helper, BlockPos cell, float yaw) {
		return TurretEntity.place(helper.getLevel(), helper.absolutePos(cell), TurretRule.Kind.GUARD, yaw, PLAIN);
	}

	/** An emitter at {@link #EMITTER} that looks south, on stone, with a block of redstone on top. */
	private static void placeEmitter(GameTestHelper helper) {
		placeFacing(helper, PortalGunEnergy.HEAT_BEAM_EMITTER, EMITTER, Direction.SOUTH);
		helper.setBlock(EMITTER.above(), Blocks.REDSTONE_BLOCK);
	}

	/** {@code entity} at a place of the test, added to the level. */
	private static <T extends Entity> T add(GameTestHelper helper, T entity, Vec3 at) {
		entity.snapTo(helper.absoluteVec(at));
		check(helper, helper.getLevel().addFreshEntity(entity), "the " + entity.getType() + " was refused");
		return entity;
	}

	/** A bullet of {@code turret} at a place of the test, moving {@code velocity} a tick. */
	private static TurretBulletEntity bullet(GameTestHelper helper, TurretEntity turret, Vec3 at, Vec3 velocity) {
		return TurretBulletEntity.launch(helper.getLevel(), turret, helper.absoluteVec(at), velocity);
	}

	private static int dropped(GameTestHelper helper, Item item) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.absoluteAABB(new AABB(0, 0, 0, ROOM, ROOM, ROOM)))
				.stream().filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
	}

	/** A closed stone box, empty inside from 1 to 6 on every axis. */
	private static void room(GameTestHelper helper) {
		int last = ROOM - 1;
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, last, last, last)) {
			boolean wall = pos.getX() % last == 0 || pos.getY() % last == 0 || pos.getZ() % last == 0;
			helper.setBlock(pos, wall ? Blocks.STONE : Blocks.AIR);
		}
	}

	/** A player of {@code item}'s use on {@code face} of {@code clicked}. */
	private static void use(GameTestHelper helper, Player player, Item item, BlockPos clicked, Direction face) {
		ItemStack stack = new ItemStack(item);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos pos = helper.absolutePos(clicked);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false)));
	}

	/** A player that hangs still at a place of the test until its end. */
	private static ServerPlayer listener(GameTestHelper helper, Vec3 at) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setNoGravity(true);
		player.snapTo(helper.absoluteVec(at));
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(player));
		return player;
	}

	/** Everything the server sends a player from now on, in order. */
	private static List<Packet<?>> sentTo(GameTestHelper helper, ServerPlayer player) {
		List<Packet<?>> sent = new ArrayList<>();
		// The constructor makes itself the player's connection.
		new ServerGamePacketListenerImpl(helper.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), player,
				CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
			@Override
			public void send(Packet<?> packet) {
				sent.add(packet);
			}
		};
		return sent;
	}

	/** The beam's sparks sent so far within half a block of {@code at}. */
	private static long sparks(List<Packet<?>> sent, Vec3 at) {
		return sent.stream().filter(packet -> packet instanceof ClientboundLevelParticlesPacket particles
				&& particles.particle().getType() == PortalGun.PORTAL_SPARK
				&& new Vec3(particles.x(), particles.y(), particles.z()).distanceTo(at) < 0.5).count();
	}

	private static Vec3 vector(ProjectileRule.Point point) {
		return new Vec3(point.x(), point.y(), point.z());
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
