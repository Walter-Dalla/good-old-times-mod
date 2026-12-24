package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.portalgun.CubeEntity;
import com.goodoldtimes.portalgun.DissolvingFieldBlock;
import com.goodoldtimes.portalgun.FaceDeviceBlock;
import com.goodoldtimes.portalgun.GrabHolding;
import com.goodoldtimes.portalgun.GrabbedBlockEntity;
import com.goodoldtimes.portalgun.GunPedestalEntity;
import com.goodoldtimes.portalgun.LaunchPlateBlock;
import com.goodoldtimes.portalgun.MoonPull;
import com.goodoldtimes.portalgun.PelletDeviceBlockEntity;
import com.goodoldtimes.portalgun.PelletEntity;
import com.goodoldtimes.portalgun.PortalBlockEntity;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunCubes;
import com.goodoldtimes.portalgun.PortalGunEnergy;
import com.goodoldtimes.portalgun.PortalGunFixtures;
import com.goodoldtimes.portalgun.PortalGunGear;
import com.goodoldtimes.portalgun.PortalGunSounds;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.RadioEntity;
import com.goodoldtimes.portalgun.TurretBulletEntity;
import com.goodoldtimes.portalgun.TurretEntity;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.CubeRule;
import com.goodoldtimes.portalgun.rule.GrabRule;
import com.goodoldtimes.portalgun.rule.MoonRule;
import com.goodoldtimes.portalgun.rule.PedestalRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.TurretCycle;
import com.goodoldtimes.portalgun.rule.TurretRule.Kind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of Portal Gun: what the devices do to each other and to the portals. Most tests
 * stand in a closed stone {@link #room}, which holds the portals and keeps the turrets from seeing
 * the animals of the tests beside them.
 */
public class PortalGunLinksGameTests {
	/** Ticks in which a turret has looked for a target and begun to open. */
	private static final int SEEN = 30;
	/** In {@link #twoRooms}, the block of the wall between them that takes a portal in the north room. */
	private static final BlockPos NEAR_WALL = new BlockPos(3, 1, 4);
	/** In {@link #twoRooms}, the block of the west wall that takes a portal in the south room. */
	private static final BlockPos FAR_WALL = new BlockPos(0, 1, 5);
	/** Two blocks before the eyes of {@link #holder}, for something as small as the radio. */
	private static final Vec3 IN_HAND = new Vec3(3.5, 3.4, 3.5);
	/** The value of the option with which the key catches any entity. */
	private static final int ANYTHING = 1;
	/** Cells of the room on each side, walls included. */
	private static final int ROOM = 8;
	/** A roll that leaves a guard item placing a guard. */
	private static final int PLAIN = 1;
	private static final double CLOSE = 1.0E-6;

	/**
	 * A pedestal standing in a linked floor portal and a block a player holds there stay; let go, the
	 * same block goes through.
	 */
	@GameTest
	public void pedestalAndHeldBlockNeverTravel(GameTestHelper helper) {
		room(helper);
		ChannelKey key = key("pedestalAndHeldBlockNeverTravel");
		BlockPos cell = open(helper, key, PortalColour.BLUE, new BlockPos(2, 0, 5), Direction.UP, 0.0F);
		open(helper, key, PortalColour.ORANGE, new BlockPos(5, 0, 5), Direction.UP, 0.0F);
		Vec3 inside = Vec3.atBottomCenterOf(cell);
		GunPedestalEntity pedestal = pedestal(helper, new BlockPos(3, 1, 3));
		pedestal.snapTo(inside);
		tickPortal(helper, cell);
		check(helper, pedestal.position().equals(inside), "the pedestal went to " + pedestal.position());
		pedestal.discard();

		ServerPlayer player = holder(helper);
		GrabbedBlockEntity block = GrabbedBlockEntity.lift(helper.getLevel(), inFront(helper, player, Blocks.GOLD_BLOCK));
		toggle(helper, player);
		check(helper, GrabHolding.isHeld(block), "the block was not caught");
		block.setPos(inside);
		tickPortal(helper, cell);
		check(helper, block.position().equals(inside), "held, the block went to " + block.position());
		toggle(helper, player);
		tickPortal(helper, cell);
		check(helper, block.position().distanceTo(inside) > 1.0, "let go, the block stayed");
		block.discard();
		close(helper, key);
		helper.succeed();
	}

	/**
	 * A pellet that bounced twice flies into the upper cell of a wall portal and leaves the other one
	 * the opposite way, half a block over its upper cell, as fast as before, with its bounces forgotten
	 * and without either portal sound.
	 */
	@GameTest(maxTicks = 60)
	public void pelletCrossesAPortalPair(GameTestHelper helper) {
		room(helper);
		ChannelKey key = key("pelletCrossesAPortalPair");
		open(helper, key, PortalColour.BLUE, new BlockPos(1, 2, 7), Direction.NORTH, 0.0F);
		open(helper, key, PortalColour.ORANGE, new BlockPos(5, 2, 7), Direction.NORTH, 0.0F);
		List<Packet<?>> sent = sentTo(helper, player(helper, new Vec3(3.5, 4.0, 4.5)));
		PelletEntity pellet = PelletEntity.launch(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 2)), Direction.SOUTH, null);
		double speed = pellet.getDeltaMovement().z;
		pellet.turnBack();
		pellet.turnBack();
		check(helper, pellet.bounces() == 2 && pellet.getDeltaMovement().z == speed, "not ready: " + pellet.bounces());
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.relativeVec(pellet.position()).x > 3.0, "the pellet is at " + helper.relativeVec(pellet.position())))
				.thenExecute(() -> {
					Vec3 at = helper.relativeVec(pellet.position());
					check(helper, Math.abs(at.x - 5.5) < CLOSE && Math.abs(at.y - 2.5) < CLOSE, "it left at " + at);
					check(helper, pellet.getDeltaMovement().distanceTo(new Vec3(0.0, 0.0, -speed)) < CLOSE, "it moves " + pellet.getDeltaMovement());
					check(helper, pellet.bounces() == 0, pellet.bounces() + " bounces");
					check(helper, heard(helper, sent, PortalGunSounds.ENTER) == 0 && heard(helper, sent, PortalGunSounds.EXIT) == 0, "a portal sound played");
					pellet.discard();
					close(helper, key);
				})
				.thenSucceed();
	}

	/**
	 * Through two floor portals turned from each other, a turret whose head is 30 degrees off its body
	 * leaves with the body where the head looks.
	 */
	@GameTest
	public void turretBodyTurnsToItsHeadThroughAPortal(GameTestHelper helper) {
		room(helper);
		ChannelKey key = key("turretBodyTurnsToItsHeadThroughAPortal");
		BlockPos cell = open(helper, key, PortalColour.BLUE, new BlockPos(2, 0, 3), Direction.UP, 0.0F);
		BlockPos exit = open(helper, key, PortalColour.ORANGE, new BlockPos(5, 0, 5), Direction.UP, 90.0F);
		float turn = (portal(helper, exit).plane().type() - portal(helper, cell).plane().type()) * 90.0F;
		check(helper, turn % 360.0F != 0.0F, "the pair does not turn anything");
		TurretEntity turret = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 0.0F);
		turret.setPos(Vec3.atBottomCenterOf(cell));
		turret.setYRot(30.0F);
		tickPortal(helper, cell);
		check(helper, turret.position().distanceTo(Vec3.atBottomCenterOf(exit)) < 0.2, "the turret is at " + turret.position());
		float expected = (30.0F + turn + 360.0F) % 360.0F;
		check(helper, turret.bodyYaw() == expected, "its body faces " + turret.bodyYaw() + ", not " + expected);
		check(helper, (turret.getYRot() + 360.0F) % 360.0F == expected, "its head faces " + turret.getYRot() + ", not " + expected);
		close(helper, key);
		helper.succeed();
	}

	/**
	 * From the lower cell of a wall portal to a ceiling, a thing whose position was once the middle of
	 * its box leaves lower by half its height: 0.4625 for a grabbed block, 0.125 for an item.
	 */
	@GameTest
	public void grabbedBlockAndItemLeaveACeilingLowerByHalfTheirHeight(GameTestHelper helper) {
		room(helper);
		ChannelKey key = key("grabbedBlockAndItemLeaveACeilingLowerByHalfTheirHeight");
		BlockPos cell = open(helper, key, PortalColour.BLUE, new BlockPos(2, 2, 7), Direction.NORTH, 0.0F);
		BlockPos exit = open(helper, key, PortalColour.ORANGE, new BlockPos(5, 7, 3), Direction.DOWN, 0.0F);
		helper.setBlock(new BlockPos(3, 3, 2), Blocks.GOLD_BLOCK);
		GrabbedBlockEntity block = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(new BlockPos(3, 3, 2)));
		ItemEntity item = item(helper, new Vec3(3.5, 3.0, 4.5));
		leavesCeilingAt(helper, block, cell, exit, 0.3 - 0.4625);
		leavesCeilingAt(helper, item, cell, exit, 0.3 - 0.125);
		close(helper, key);
		helper.succeed();
	}

	/** {@code entity} walks into the wall cell 0.3 over its base and its feet leave {@code height} over the base of the ceiling cell. */
	private static void leavesCeilingAt(GameTestHelper helper, Entity entity, BlockPos cell, BlockPos exit, double height) {
		entity.setPos(cell.getX() + 0.5, cell.getY() + 0.3, cell.getZ() + 1.0 - entity.getBbWidth() / 2.0);
		entity.setDeltaMovement(0.0, 0.0, 0.1);
		tickPortal(helper, cell);
		Vec3 expected = new Vec3(exit.getX() + 0.5, exit.getY() + height, exit.getZ() + 0.5);
		check(helper, entity.position().distanceTo(expected) < CLOSE, entity + " left at " + entity.position() + ", not " + expected);
		entity.discard();
	}

	/** A bullet that reaches a cell of the dissolving field ends there with the break particle and no sound. */
	@GameTest
	public void bulletEndsInTheDissolvingField(GameTestHelper helper) {
		room(helper);
		helper.setBlock(new BlockPos(3, 2, 4), PortalGunFixtures.DISSOLVING_FIELD.defaultBlockState().setValue(DissolvingFieldBlock.AXIS, Direction.Axis.X));
		TurretEntity turret = turret(helper, Kind.GUARD, new BlockPos(1, 1, 1), 180.0F);
		List<Packet<?>> sent = sentTo(helper, player(helper, new Vec3(5.5, 3.0, 2.5)));
		TurretBulletEntity bullet = TurretBulletEntity.launch(helper.getLevel(), turret, helper.absoluteVec(new Vec3(3.5, 2.5, 2.5)), new Vec3(0.0, 0.0, 1.0));
		helper.startSequence()
				.thenExecuteAfter(4, () -> {
					Vec3 at = helper.relativeVec(bullet.position());
					check(helper, bullet.isRemoved() && at.z < 4.6, "the bullet went on to " + at);
					check(helper, heard(helper, sent, PortalGunSounds.TURRET_RICOCHET) == 0, "it ricocheted");
					long particles = sent.stream().filter(packet -> packet instanceof ClientboundLevelParticlesPacket shown
							&& shown.particle().getType() == ParticleTypes.BLOCK).count();
					check(helper, particles == 1, particles + " break particles");
				})
				.thenSucceed();
	}

	/**
	 * A turret in the way of a pellet falls and the pellet flies on as it did, to bounce off the wall
	 * behind; a held one stays up and sends the pellet back, which counts a bounce.
	 */
	@GameTest(maxTicks = 60)
	public void pelletKnocksATurretOverAndFliesOn(GameTestHelper helper) {
		room(helper);
		TurretEntity turret = turret(helper, Kind.GUARD, new BlockPos(2, 1, 3), 0.0F);
		TurretEntity held = turret(helper, Kind.GUARD, new BlockPos(5, 1, 3), 0.0F);
		held.pickedUp();
		PelletEntity flying = pellet(helper, new BlockPos(2, 1, 0));
		PelletEntity returned = pellet(helper, new BlockPos(5, 1, 0));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.relativeVec(flying.position()).z > 4.5, "the pellet is at " + helper.relativeVec(flying.position())))
				.thenExecute(() -> {
					check(helper, turret.isDeadOrDying(), "the turret stands");
					check(helper, flying.bounces() == 0 && flying.getDeltaMovement().z > 0.0, "the pellet turned: " + flying.getDeltaMovement());
					check(helper, !held.isDeadOrDying(), "the held turret fell");
					check(helper, returned.bounces() == 1 && returned.getDeltaMovement().z < 0.0,
							"off the held turret: " + returned.bounces() + " bounces, " + returned.getDeltaMovement());
					flying.discard();
					returned.discard();
				})
				.thenSucceed();
	}

	/** A cube turned by 45 degrees, its middle a little to the east of the pellet's way, sends the pellet to the west: one bounce, with its sound. */
	@GameTest(maxTicks = 40)
	public void pelletBouncesOffACube(GameTestHelper helper) {
		room(helper);
		CubeEntity cube = cube(helper, new BlockPos(3, 1, 4));
		cube.setPos(cube.getX() + 0.2, cube.getY(), cube.getZ());
		cube.setYRot(45.0F);
		List<Packet<?>> sent = sentTo(helper, player(helper, new Vec3(5.5, 4.0, 2.5)));
		PelletEntity pellet = pellet(helper, new BlockPos(3, 1, 0));
		double speed = pellet.getDeltaMovement().z;
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, pellet.bounces() > 0, "no bounce at " + helper.relativeVec(pellet.position())))
				.thenExecute(() -> {
					check(helper, pellet.bounces() == 1, pellet.bounces() + " bounces");
					check(helper, pellet.getDeltaMovement().distanceTo(new Vec3(-speed, 0.0, 0.0)) < CLOSE, "it moves " + pellet.getDeltaMovement());
					check(helper, heard(helper, sent, PortalGunSounds.PELLET_BOUNCE) == 1, "bounce sounds " + heard(helper, sent, PortalGunSounds.PELLET_BOUNCE));
					pellet.discard();
				})
				.thenSucceed();
	}

	/** A block out of its place sends the pellet back the way it came, with a bounce. */
	@GameTest(maxTicks = 40)
	public void pelletTurnsBackFromAGrabbedBlock(GameTestHelper helper) {
		room(helper);
		GrabbedBlockEntity block = floatingBlock(helper, new BlockPos(3, 2, 4));
		PelletEntity pellet = pellet(helper, new BlockPos(3, 2, 0));
		double speed = pellet.getDeltaMovement().z;
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, pellet.bounces() > 0, "no bounce at " + helper.relativeVec(pellet.position())))
				.thenExecute(() -> {
					check(helper, pellet.bounces() == 1 && pellet.getDeltaMovement().z == -speed, pellet.bounces() + " bounces, " + pellet.getDeltaMovement());
					check(helper, helper.relativeVec(pellet.position()).z < 4.0, "it went into the block: " + helper.relativeVec(pellet.position()));
					check(helper, !block.isRemoved(), "the block is gone");
					pellet.discard();
				})
				.thenSucceed();
	}

	/** A pellet flies through a pedestal, which stands as before. */
	@GameTest(maxTicks = 40)
	public void pelletIgnoresAPedestal(GameTestHelper helper) {
		room(helper);
		GunPedestalEntity pedestal = pedestal(helper, new BlockPos(3, 1, 3));
		PelletEntity pellet = pellet(helper, new BlockPos(3, 1, 0));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, helper.relativeVec(pellet.position()).z > 4.5, "the pellet is at " + helper.relativeVec(pellet.position())))
				.thenExecute(() -> {
					check(helper, pellet.bounces() == 0 && !pellet.isRemoved(), "the pellet met something");
					check(helper, !pedestal.isRemoved(), "the pedestal is gone");
					pellet.discard();
				})
				.thenSucceed();
	}

	/** A radio hit by a pellet is gone but for one item of it; the pellet ends with a loud burst and its launcher waits to fire again. */
	@GameTest(maxTicks = 40)
	public void pelletDestroysARadioAndBursts(GameTestHelper helper) {
		room(helper);
		RadioEntity radio = radio(helper, new Vec3(3.5, 1.0, 4.5));
		BlockPos launcher = new BlockPos(3, 1, 1);
		helper.setBlock(launcher, PortalGunEnergy.PELLET_LAUNCHER.defaultBlockState().setValue(FaceDeviceBlock.FACING, Direction.SOUTH));
		List<Packet<?>> sent = sentTo(helper, player(helper, new Vec3(5.5, 4.0, 2.5)));
		PelletEntity pellet = PelletEntity.launch(helper.getLevel(), helper.absolutePos(launcher), Direction.SOUTH, helper.absolutePos(launcher));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, pellet.isRemoved(), "the pellet is at " + helper.relativeVec(pellet.position())))
				.thenExecute(() -> {
					check(helper, radio.isRemoved(), "the radio is still there");
					List<ItemEntity> items = inRoom(helper, ItemEntity.class);
					check(helper, items.size() == 1 && items.getFirst().getItem().is(PortalGunCubes.RADIO_ITEM)
							&& items.getFirst().getItem().getCount() == 1, "items " + items);
					check(helper, inRoom(helper, PelletEntity.class).isEmpty(), "a pellet is left");
					check(helper, sent.stream().anyMatch(packet -> packet instanceof ClientboundSoundPacket played
							&& played.getSound().value() == PortalGunSounds.PELLET_BURST && played.getVolume() == 1.0F), "no loud burst");
					check(helper, helper.getBlockEntity(launcher, PelletDeviceBlockEntity.class).launcher().refire() > 0, "the launcher was not told");
				})
				.thenSucceed();
	}

	/** A cube that falls on a turret knocks it over. */
	@GameTest(maxTicks = 60)
	public void cubeDroppedOnATurretKnocksItOver(GameTestHelper helper) {
		room(helper);
		TurretEntity turret = turret(helper, Kind.GUARD, new BlockPos(3, 1, 3), 0.0F);
		cube(helper, new BlockPos(3, 5, 3));
		helper.succeedWhen(() -> check(helper, turret.isDeadOrDying(), "the turret stands"));
	}

	/** A cube standing a little away leaves a turret alone; pushed into it, it knocks it over, but not one that is held. */
	@GameTest(maxTicks = 40)
	public void cubePushedIntoATurretKnocksItOver(GameTestHelper helper) {
		room(helper);
		CubeEntity cube = cube(helper, new BlockPos(2, 1, 2));
		CubeEntity other = cube(helper, new BlockPos(2, 1, 5));
		TurretEntity turret = turret(helper, Kind.GUARD, new BlockPos(3, 1, 2), 0.0F);
		TurretEntity held = turret(helper, Kind.GUARD, new BlockPos(3, 1, 5), 0.0F);
		for (TurretEntity each : List.of(turret, held)) {
			each.setPos(each.getX() + 0.1, each.getY(), each.getZ());
		}
		held.pickedUp();
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					check(helper, !turret.isDeadOrDying(), "it fell before the push");
					cube.setDeltaMovement(0.5, 0.0, 0.0);
					other.setDeltaMovement(0.5, 0.0, 0.0);
				})
				.thenExecuteAfter(2, () -> {
					check(helper, turret.isDeadOrDying(), "the turret stands");
					check(helper, !held.isDeadOrDying(), "the held turret fell");
				})
				.thenSucceed();
	}

	/** A turret on top of a cube stays there, up. */
	@GameTest(maxTicks = 40)
	public void turretStandingOnACubeStays(GameTestHelper helper) {
		room(helper);
		CubeEntity cube = cube(helper, new BlockPos(3, 1, 3));
		TurretEntity turret = turret(helper, Kind.GUARD, new BlockPos(3, 2, 3), 0.0F);
		helper.startSequence()
				.thenExecuteAfter(25, () -> {
					check(helper, !turret.isDeadOrDying(), "the turret fell over");
					check(helper, Math.abs(turret.getY() - cube.getBoundingBox().maxY) < 1.0E-3, "the turret is at " + helper.relativeVec(turret.position()));
				})
				.thenSucceed();
	}

	/** A cube that stands on a block out of its place, a little off its middle, does not push it aside. */
	@GameTest(maxTicks = 40)
	public void cubeOnAGrabbedBlockDoesNotPushIt(GameTestHelper helper) {
		room(helper);
		GrabbedBlockEntity block = floatingBlock(helper, new BlockPos(3, 2, 3));
		Vec3 place = block.position();
		CubeEntity cube = cube(helper, new BlockPos(3, 3, 3));
		cube.setPos(cube.getX() + 0.2, cube.getY(), cube.getZ());
		helper.startSequence()
				.thenExecuteAfter(15, () -> {
					check(helper, Math.abs(cube.getY() - block.getBoundingBox().maxY) < 1.0E-3, "the cube is at " + helper.relativeVec(cube.position()));
					check(helper, block.position().equals(place), "the block went to " + helper.relativeVec(block.position()));
					block.discard();
				})
				.thenSucceed();
	}

	/** A turret on a floor plate is thrown up and says so. */
	@GameTest(maxTicks = 40)
	public void plateLaunchesATurretAndItSpeaks(GameTestHelper helper) {
		room(helper);
		BlockPos plate = floorPlate(helper);
		List<Packet<?>> sent = sentTo(helper, player(helper, new Vec3(1.5, 4.0, 1.5)));
		TurretEntity turret = turret(helper, Kind.GUARD, plate, 0.0F);
		double[] highest = {0.0};
		helper.succeedWhen(() -> {
			highest[0] = Math.max(highest[0], helper.relativeVec(turret.position()).y);
			check(helper, highest[0] > 2.0, "it rose to " + highest[0]);
			check(helper, heard(helper, sent, PortalGunSounds.TURRET_VOICE_LAUNCHED) == 1,
					"it spoke " + heard(helper, sent, PortalGunSounds.TURRET_VOICE_LAUNCHED) + " times");
		});
	}

	/**
	 * A pedestal in a cell of a floor plate is not thrown, nor is a block a player holds there. The plate
	 * leaves at the next change beside it, with the pedestal so near, and no plate can be put there again.
	 */
	@GameTest(maxTicks = 40)
	public void plateIgnoresAPedestal(GameTestHelper helper) {
		room(helper);
		BlockPos plate = floorPlate(helper);
		ServerPlayer player = holder(helper);
		GrabbedBlockEntity block = GrabbedBlockEntity.lift(helper.getLevel(), inFront(helper, player, Blocks.GOLD_BLOCK));
		toggle(helper, player);
		block.setPos(helper.absoluteVec(new Vec3(3.5, 1.1, 4.5)));
		block.setDeltaMovement(Vec3.ZERO);
		touch(helper, plate.south(), block);
		check(helper, block.getDeltaMovement().equals(Vec3.ZERO), "held, the block was thrown: " + block.getDeltaMovement());
		toggle(helper, player);
		touch(helper, plate.south(), block);
		check(helper, block.getDeltaMovement().y > 0.5, "let go, the block was not thrown: " + block.getDeltaMovement());
		block.discard();
		helper.setBlock(plate, helper.getBlockState(plate).setValue(LaunchPlateBlock.LAUNCHING, false));
		GunPedestalEntity pedestal = pedestal(helper, plate);
		Vec3 place = pedestal.position();
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, plate);
					check(helper, !helper.getBlockState(plate).getValue(LaunchPlateBlock.LAUNCHING), "the plate launched");
					check(helper, pedestal.position().equals(place), "the pedestal is at " + helper.relativeVec(pedestal.position()));
					helper.setBlock(plate.west(), Blocks.STONE);
					helper.assertBlockPresent(Blocks.AIR, plate);
					helper.assertBlockPresent(Blocks.AIR, plate.south());
					usePlate(helper, plate.below());
					helper.assertBlockPresent(Blocks.AIR, plate);
				})
				.thenSucceed();
	}

	/** A block that falls on a floor plate is thrown up as it is, and does not become a block there. */
	@GameTest(maxTicks = 60)
	public void flyingBlockIsLaunchedByAPlateInsteadOfLanding(GameTestHelper helper) {
		room(helper);
		BlockPos plate = floorPlate(helper);
		helper.setBlock(plate.above(3), Blocks.GOLD_BLOCK);
		GrabbedBlockEntity block = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(plate.above(3)));
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, plate);
			check(helper, block.getDeltaMovement().y > 0.5, "it moves " + block.getDeltaMovement());
			check(helper, !block.isRemoved(), "it became a block");
			block.discard();
		});
	}

	/** A guard opens for a cow it can see only through a pair of wall portals, looks at the portal, and its bullets get there. */
	@GameTest(maxTicks = 100)
	public void guardSeesACowThroughAPairOfWallPortals(GameTestHelper helper) {
		ChannelKey key = key("guardSeesACowThroughAPairOfWallPortals");
		twoRooms(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 0.0F);
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(4, 1, 5));
		open(helper, key, PortalColour.BLUE, NEAR_WALL, Direction.NORTH, 0.0F);
		open(helper, key, PortalColour.ORANGE, FAR_WALL, Direction.EAST, 90.0F);
		helper.succeedWhen(() -> {
			check(helper, guard.retraction() == TurretCycle.OPEN, "retraction " + guard.retraction());
			check(helper, Math.abs(guard.getYRot()) < 1.0F, "its head faces " + guard.getYRot());
			check(helper, cow.getHealth() < cow.getMaxHealth(), "the cow was not hit");
			close(helper, key);
		});
	}

	/** The same cow is not seen through one portal alone, nor with a floor portal as the second; the pair of the walls shows it. */
	@GameTest(maxTicks = 140)
	public void guardDoesNotSeeThroughAnUnlinkedPortal(GameTestHelper helper) {
		ChannelKey key = key("guardDoesNotSeeThroughAnUnlinkedPortal");
		twoRooms(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 0.0F);
		helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(4, 1, 5));
		open(helper, key, PortalColour.BLUE, NEAR_WALL, Direction.NORTH, 0.0F);
		helper.startSequence()
				.thenExecuteAfter(SEEN, () -> {
					check(helper, guard.retraction() == 0, "unlinked, retraction " + guard.retraction());
					open(helper, key, PortalColour.ORANGE, new BlockPos(2, 0, 5), Direction.UP, 90.0F);
				})
				.thenExecuteAfter(SEEN, () -> {
					check(helper, guard.retraction() == 0, "to a floor portal, retraction " + guard.retraction());
					open(helper, key, PortalColour.ORANGE, FAR_WALL, Direction.EAST, 90.0F);
				})
				.thenExecuteAfter(SEEN, () -> {
					check(helper, guard.retraction() > 0, "the linked pair shows nothing");
					close(helper, key);
				})
				.thenSucceed();
	}

	/** With a cow in its own room nearer than the one through the portals, the guard looks at it; once that one is gone, at the portal. */
	@GameTest(maxTicks = 120)
	public void guardTakesTheShorterWay(GameTestHelper helper) {
		ChannelKey key = key("guardTakesTheShorterWay");
		twoRooms(helper);
		TurretEntity guard = turret(helper, Kind.FAULTY, new BlockPos(3, 1, 1), 0.0F);
		Cow near = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(1, 1, 3));
		helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(4, 1, 5));
		open(helper, key, PortalColour.BLUE, NEAR_WALL, Direction.NORTH, 0.0F);
		open(helper, key, PortalColour.ORANGE, FAR_WALL, Direction.EAST, 90.0F);
		helper.startSequence()
				.thenExecuteAfter(SEEN, () -> {
					check(helper, near.isAlive(), "the near cow is dead");
					check(helper, guard.getYRot() > 30.0F, "its head faces " + guard.getYRot() + ", not the near cow");
					near.discard();
				})
				.thenExecuteAfter(25, () -> {
					check(helper, guard.retraction() == TurretCycle.OPEN, "retraction " + guard.retraction());
					check(helper, Math.abs(guard.getYRot()) < 1.0F, "its head faces " + guard.getYRot() + ", not the portal");
					close(helper, key);
				})
				.thenSucceed();
	}

	/** As in the original, a radio leaves a guard closed when seen directly and opens it when seen through portals. */
	@GameTest(maxTicks = 100)
	public void guardShootsAtARadioOnlyThroughPortals(GameTestHelper helper) {
		ChannelKey key = key("guardShootsAtARadioOnlyThroughPortals");
		twoRooms(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 0.0F);
		RadioEntity radio = radio(helper, new Vec3(3.5, 1.0, 3.5));
		helper.startSequence()
				.thenExecuteAfter(SEEN, () -> {
					check(helper, guard.retraction() == 0, "it saw the radio: " + guard.retraction());
					radio.setPos(helper.absoluteVec(new Vec3(4.5, 1.0, 5.5)));
					open(helper, key, PortalColour.BLUE, NEAR_WALL, Direction.NORTH, 0.0F);
					open(helper, key, PortalColour.ORANGE, FAR_WALL, Direction.EAST, 90.0F);
				})
				.thenWaitUntil(() -> check(helper, guard.retraction() > 0, "it does not see the radio"))
				.thenExecute(() -> close(helper, key))
				.thenSucceed();
	}

	/** With the pack's options the key leaves a cube where it is, with the failure sound, and a radio and a turret too. */
	@GameTest
	public void packOptionsRefuseACube(GameTestHelper helper) {
		room(helper);
		ServerPlayer player = holder(helper);
		List<Packet<?>> sent = sentTo(helper, player);
		refuses(helper, player, cube(helper, new BlockPos(3, 3, 3)), GrabRule.GRAB_ENTITY_MODE);
		check(helper, heard(helper, sent, PortalGunSounds.GRAB_FAIL) == 1, "failure sounds " + heard(helper, sent, PortalGunSounds.GRAB_FAIL));
		refuses(helper, player, radio(helper, IN_HAND), GrabRule.GRAB_ENTITY_MODE);
		refuses(helper, player, turret(helper, Kind.GUARD, new BlockPos(3, 3, 3), 0.0F), GrabRule.GRAB_ENTITY_MODE);
		helper.succeed();
	}

	/**
	 * With the option on, a cube and a radio are caught with an empty hand and follow the look without
	 * falling, the cube level and turned as the player, the radio facing the player; let go, the cube falls.
	 */
	@GameTest(maxTicks = 80)
	public void withAnotherEntityModeACubeIsHeldWithoutTheGun(GameTestHelper helper) {
		room(helper);
		ServerPlayer player = holder(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		CubeEntity cube = cube(helper, new BlockPos(3, 3, 3));
		toggleWithMode(helper, player, 2);
		check(helper, GrabHolding.heldBy(player) == cube, "it holds " + GrabHolding.heldBy(player));
		player.setYRot(20.0F);
		RadioEntity[] radio = {null};
		helper.startSequence()
				.thenExecuteAfter(20, () -> {
					check(helper, GrabHolding.heldBy(player) == cube, "the cube was let go");
					check(helper, farFromHoldPoint(player, cube) < 0.05, "the cube is " + farFromHoldPoint(player, cube) + " from the hold point");
					check(helper, cube.getYRot() == 20.0F && cube.pitch() == 0.0F, "the cube is turned " + cube.getYRot() + ", " + cube.pitch());
					toggle(helper, player);
					check(helper, !GrabHolding.isHeld(cube), "the cube is still held");
				})
				.thenExecuteAfter(5, () -> {
					check(helper, cube.getDeltaMovement().y < 0.0, "let go, the cube does not fall: " + cube.getDeltaMovement());
					cube.discard();
					player.setYRot(0.0F);
					radio[0] = radio(helper, IN_HAND);
					toggleWithMode(helper, player, 2);
					check(helper, GrabHolding.heldBy(player) == radio[0], "it holds " + GrabHolding.heldBy(player));
				})
				.thenExecuteAfter(10, () -> {
					check(helper, GrabHolding.heldBy(player) == radio[0], "the radio was let go");
					check(helper, Math.abs(Mth.wrapDegrees(radio[0].getYRot() - 180.0F)) < 1.0E-3, "the radio faces " + radio[0].getYRot());
					toggle(helper, player);
				})
				.thenSucceed();
	}

	/**
	 * A held turret opens, says so, turns with the player and is not knocked over while it is swung
	 * around; with the gun out of the hand it is let go, and knows it.
	 */
	@GameTest(maxTicks = 80)
	public void heldTurretOpensAndSpeaks(GameTestHelper helper) {
		room(helper);
		ServerPlayer player = holder(helper);
		List<Packet<?>> sent = sentTo(helper, player);
		TurretEntity turret = turret(helper, Kind.GUARD, new BlockPos(3, 3, 3), 0.0F);
		toggleWithMode(helper, player, 3);
		check(helper, GrabHolding.heldBy(player) == turret && turret.isHeld(), "it holds " + GrabHolding.heldBy(player));
		player.setYRot(50.0F);
		helper.startSequence()
				.thenExecuteAfter(25, () -> {
					check(helper, turret.isAlive() && turret.isHeld(), "the turret fell");
					check(helper, turret.retraction() == TurretCycle.OPEN, "retraction " + turret.retraction());
					check(helper, turret.bodyYaw() == 50.0F, "its body faces " + turret.bodyYaw());
					check(helper, heard(helper, sent, PortalGunSounds.TURRET_VOICE_PICKUP) == 1,
							"it spoke " + heard(helper, sent, PortalGunSounds.TURRET_VOICE_PICKUP) + " times");
					player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				})
				.thenExecuteAfter(2, () -> {
					check(helper, GrabHolding.heldBy(player) == null, "held without the gun");
					check(helper, !turret.isHeld(), "the turret does not know it was let go");
				})
				.thenSucceed();
	}

	/** Even with the option that takes anything, a pedestal, a pellet and a bouncing turret are refused. */
	@GameTest
	public void pedestalAndPelletAreNeverGrabbed(GameTestHelper helper) {
		room(helper);
		ServerPlayer player = holder(helper);
		refuses(helper, player, pedestal(helper, new BlockPos(3, 3, 3)), ANYTHING);
		PelletEntity pellet = pellet(helper, new BlockPos(3, 3, 2));
		pellet.setPos(player.getEyePosition().add(0.0, 0.0, 2.0));
		refuses(helper, player, pellet, ANYTHING);
		TurretEntity turret = turret(helper, Kind.GUARD, new BlockPos(3, 3, 3), 0.0F);
		Player dyer = helper.makeMockPlayer(GameType.SURVIVAL);
		dyer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.pick(DyeColor.CYAN)));
		dyer.interactOn(turret, InteractionHand.MAIN_HAND, Vec3.ZERO);
		check(helper, turret.isBouncy(), "the dye did nothing");
		refuses(helper, player, turret, ANYTHING);
		helper.succeed();
	}

	/** A powered rail lifted from the top of a slope takes the power off the rail one step down: the cells around the one below are told. */
	@GameTest(maxTicks = 40)
	public void liftedRailCutsThePowerOfTheSlopeBelow(GameTestHelper helper) {
		BlockPos top = new BlockPos(3, 3, 3);
		BlockPos slope = top.east().below();
		helper.setBlock(top.below(), Blocks.STONE);
		helper.setBlock(slope.below(), Blocks.STONE);
		helper.setBlock(top, Blocks.POWERED_RAIL.defaultBlockState().setValue(PoweredRailBlock.SHAPE, RailShape.EAST_WEST));
		helper.setBlock(slope, Blocks.POWERED_RAIL.defaultBlockState().setValue(PoweredRailBlock.SHAPE, RailShape.ASCENDING_WEST));
		helper.setBlock(top.west(), Blocks.REDSTONE_BLOCK);
		check(helper, helper.getBlockState(slope).getValue(PoweredRailBlock.POWERED), "the slope has no power");
		GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(top)).discard();
		helper.succeedWhen(() -> check(helper, !helper.getBlockState(slope).getValue(PoweredRailBlock.POWERED), "the slope still has power"));
	}

	/**
	 * A piston's head lifted takes its base away, and a base lifted its head, as when they are broken.
	 * The head let fall cannot stand on the floor and leaves the only piston item.
	 */
	@GameTest(maxTicks = 60)
	public void liftedPistonLeavesNoHalfBehind(GameTestHelper helper) {
		room(helper);
		BlockPos base = new BlockPos(3, 2, 3);
		for (boolean head : new boolean[] {true, false}) {
			helper.setBlock(base, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.UP).setValue(PistonBaseBlock.EXTENDED, true));
			helper.setBlock(base.above(), Blocks.PISTON_HEAD.defaultBlockState().setValue(PistonHeadBlock.FACING, Direction.UP));
			GrabbedBlockEntity lifted = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(head ? base.above() : base));
			helper.assertBlockPresent(Blocks.AIR, base);
			helper.assertBlockPresent(Blocks.AIR, base.above());
			check(helper, inRoom(helper, ItemEntity.class).isEmpty(), (head ? "the head" : "the base") + " left " + inRoom(helper, ItemEntity.class));
			if (!head) {
				lifted.discard();
			}
		}
		helper.succeedWhen(() -> {
			check(helper, inRoom(helper, GrabbedBlockEntity.class).isEmpty(), "the head has not landed");
			List<ItemEntity> items = inRoom(helper, ItemEntity.class);
			check(helper, items.size() == 1 && items.getFirst().getItem().is(Items.PISTON) && items.getFirst().getItem().getCount() == 1, "items " + items);
			items.getFirst().discard();
		});
	}

	/** Slowly into a wall and out of a floor, the radio jumps as a creature does, where a dropped item is only lifted by 0.1. */
	@GameTest
	public void radioJumpsOutOfAFloorPortalAsACreature(GameTestHelper helper) {
		room(helper);
		ChannelKey key = key("radioJumpsOutOfAFloorPortalAsACreature");
		BlockPos cell = open(helper, key, PortalColour.BLUE, new BlockPos(2, 2, 7), Direction.NORTH, 0.0F);
		open(helper, key, PortalColour.ORANGE, new BlockPos(5, 0, 3), Direction.UP, 0.0F);
		RadioEntity radio = radio(helper, new Vec3(3.5, 3.0, 4.5));
		ItemEntity item = item(helper, new Vec3(3.5, 3.0, 4.5));
		for (Entity entity : List.of(radio, item)) {
			entity.setPos(cell.getX() + 0.5, cell.getY() + 0.3, cell.getZ() + 1.0 - entity.getBbWidth() / 2.0);
			entity.setDeltaMovement(0.0, 0.0, 0.01);
			tickPortal(helper, cell);
		}
		check(helper, radio.getDeltaMovement().y == 0.42, "the radio leaves at " + radio.getDeltaMovement());
		check(helper, Math.abs(item.getDeltaMovement().y - 0.11) < CLOSE, "the item leaves at " + item.getDeltaMovement());
		radio.discard();
		item.discard();
		close(helper, key);
		helper.succeed();
	}

	/** A floor plate throws a radio with a creature's speed: up 0.5 by strength, against 0.36 for a thing. */
	@GameTest(maxTicks = 40)
	public void plateThrowsARadioAsACreature(GameTestHelper helper) {
		room(helper);
		BlockPos plate = floorPlate(helper);
		RadioEntity radio = radio(helper, Vec3.atBottomCenterOf(plate));
		double[] fastest = {0.0};
		helper.succeedWhen(() -> {
			fastest[0] = Math.max(fastest[0], radio.getDeltaMovement().y);
			// Strength 3 and one tick of the radio's own fall: (1.5 - 0.08) * 0.98; a thing would leave at (1.08 - 0.08) * 0.98.
			check(helper, Math.abs(fastest[0] - 1.3916) < 1.0E-4, "it rose at most at " + fastest[0]);
			radio.discard();
		});
	}

	/** A pedestal knocked down leaves the gun it held as it was: channel, colour and name. */
	@GameTest
	public void knockedDownPedestalLeavesItsGunAsItWas(GameTestHelper helper) {
		room(helper);
		helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
		GunPedestalEntity pedestal = pedestal(helper, new BlockPos(3, 2, 3));
		ItemStack gun = new ItemStack(PortalGun.PORTAL_GUN);
		gun.set(PortalGun.CHANNEL, PortalChannel.COOP_B);
		gun.set(PortalGun.LAST, PortalColour.ORANGE);
		gun.set(DataComponents.CUSTOM_NAME, Component.literal("Spare"));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, gun.copy());
		pedestal.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		check(helper, ItemStack.matches(pedestal.gun(), gun), "the pedestal holds " + pedestal.gun());
		for (int i = 0; i < PedestalRule.HITS; i++) {
			pedestal.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1.0F);
		}
		check(helper, pedestal.isRemoved(), "the pedestal stands");
		List<ItemStack> guns = inRoom(helper, ItemEntity.class).stream().map(ItemEntity::getItem).filter(stack -> stack.is(PortalGun.PORTAL_GUN)).toList();
		check(helper, guns.size() == 1 && ItemStack.matches(guns.getFirst(), gun), "it left " + guns);
		inRoom(helper, ItemEntity.class).forEach(Entity::discard);
		helper.succeed();
	}

	/** The pull of a moon portal takes what no player can break, and each of those blocks can fly; air and bedrock it leaves. */
	@GameTest
	public void moonPortalLiftsABarrierAndNotBedrock(GameTestHelper helper) {
		BlockPos cell = new BlockPos(3, 3, 3);
		for (Block block : List.of(Blocks.BARRIER, Blocks.COMMAND_BLOCK, Blocks.END_PORTAL_FRAME, Blocks.OBSIDIAN)) {
			check(helper, MoonPull.pulls(block.defaultBlockState()), block + " is refused");
			helper.setBlock(cell, block);
			GrabbedBlockEntity grabbed = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(cell));
			check(helper, grabbed != null && grabbed.state().is(block), block + " was not lifted");
			grabbed.discard();
			helper.assertBlockPresent(Blocks.AIR, cell);
		}
		for (Block block : List.of(Blocks.AIR, Blocks.CAVE_AIR, Blocks.BEDROCK)) {
			check(helper, !MoonPull.pulls(block.defaultBlockState()), block + " is taken");
		}
		helper.succeed();
	}

	/**
	 * A pulled block taken past the reach of a moon portal is given no more speed: 40 ticks later it has
	 * gone on with the one it had, neither slower nor falling, and closing the portal does not land it.
	 */
	@GameTest(maxTicks = 1500)
	public void pulledBlockPastTheRadiusStaysInTheAir(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ChannelKey key = key("pulledBlockPastTheRadiusStaysInTheAir");
		BlockPos.betweenClosed(0, 0, 0, ROOM - 1, 0, ROOM - 1).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		open(helper, key, PortalColour.ORANGE, new BlockPos(3, 0, 4), Direction.UP, 0.0F);
		PortalNetwork.of(level).openMoon(level, key, PortalColour.BLUE);
		BlockPos cell = new BlockPos(3, 5, 4);
		helper.setBlock(cell, Blocks.GOLD_BLOCK);
		Vec3 far = helper.absoluteVec(new Vec3(3.5, 1.5 + MoonRule.RADIUS + 2.0, 4.5));
		Vec3 speed = new Vec3(0.0, 0.05, 0.0);
		List<GrabbedBlockEntity> flying = new ArrayList<>();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertBlockNotPresent(Blocks.GOLD_BLOCK, cell))
				.thenExecute(() -> {
					// The barriers the game puts around a test fly too.
					inRoom(helper, GrabbedBlockEntity.class).stream().filter(block -> block.state().is(Blocks.GOLD_BLOCK)).forEach(flying::add);
					check(helper, flying.size() == 1 && flying.getFirst().isPulled(), "pulled: " + flying);
					flying.getFirst().setPos(far);
					flying.getFirst().setDeltaMovement(speed);
				})
				.thenExecuteAfter(40, () -> close(helper, key))
				.thenExecuteAfter(2, () -> {
					GrabbedBlockEntity block = flying.getFirst();
					boolean stays = !block.isRemoved() && block.isPulled();
					Vec3 left = block.getDeltaMovement();
					double risen = block.getY() - far.y;
					block.discard();
					check(helper, stays, "the block landed or was let go");
					check(helper, left.distanceTo(speed) < CLOSE, "its speed is " + left);
					check(helper, risen > 40 * speed.y, "it rose " + risen);
				})
				.thenSucceed();
	}

	private static ChannelKey key(String player) {
		return new ChannelKey(PortalChannel.SELF, player);
	}

	/** Opens a portal on {@code face} of {@code hit}; the cell that owns its link, the lower one on a wall, as a place of the level. */
	private static BlockPos open(GameTestHelper helper, ChannelKey key, PortalColour colour, BlockPos hit, Direction face, float yaw) {
		PortalNetwork.Opened opened = PortalNetwork.of(helper.getLevel()).open(helper.getLevel(), key, colour, helper.absolutePos(hit), face, yaw)
				.orElseThrow(() -> helper.assertionException(Component.literal("no portal on " + hit)));
		return opened.firstPlane().top() ? opened.second() : opened.first();
	}

	private static void close(GameTestHelper helper, ChannelKey key) {
		PortalNetwork.of(helper.getLevel()).closeKey(helper.getLevel(), key);
	}

	/** The portal at {@code cell}, a place of the level. */
	private static PortalBlockEntity portal(GameTestHelper helper, BlockPos cell) {
		return (PortalBlockEntity) helper.getLevel().getBlockEntity(cell);
	}

	/** One tick of the portal cell at {@code cell}, a place of the level. */
	private static void tickPortal(GameTestHelper helper, BlockPos cell) {
		ServerLevel level = helper.getLevel();
		PortalBlockEntity.serverTick(level, cell, level.getBlockState(cell), portal(helper, cell));
	}

	private static TurretEntity turret(GameTestHelper helper, Kind kind, BlockPos cell, float yaw) {
		return TurretEntity.place(helper.getLevel(), helper.absolutePos(cell), kind, yaw, PLAIN);
	}

	private static RadioEntity radio(GameTestHelper helper, Vec3 at) {
		RadioEntity radio = new RadioEntity(PortalGunCubes.TEST_RADIO, helper.getLevel());
		radio.setPos(helper.absoluteVec(at));
		helper.getLevel().addFreshEntity(radio);
		return radio;
	}

	/** A room with a wall across it at z = 4: three cells deep to the north of it, two to the south. */
	private static void twoRooms(GameTestHelper helper) {
		room(helper);
		for (BlockPos pos : BlockPos.betweenClosed(1, 1, 4, 6, 6, 4)) {
			helper.setBlock(pos, Blocks.STONE);
		}
	}

	/** A weight cube standing in {@code cell}. */
	private static CubeEntity cube(GameTestHelper helper, BlockPos cell) {
		return CubeEntity.place(helper.getLevel(), helper.absolutePos(cell), CubeRule.Kind.WEIGHT, 0.0F);
	}

	private static GunPedestalEntity pedestal(GameTestHelper helper, BlockPos cell) {
		GunPedestalEntity pedestal = new GunPedestalEntity(PortalGunGear.PEDESTAL, helper.getLevel());
		pedestal.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(cell)));
		helper.getLevel().addFreshEntity(pedestal);
		return pedestal;
	}

	/** A gold block out of its place that hangs where it was, in {@code cell}. */
	private static GrabbedBlockEntity floatingBlock(GameTestHelper helper, BlockPos cell) {
		helper.setBlock(cell, Blocks.GOLD_BLOCK);
		GrabbedBlockEntity block = GrabbedBlockEntity.lift(helper.getLevel(), helper.absolutePos(cell));
		block.setPulled(true);
		return block;
	}

	/** A plate on the room's floor with its cells at (3, 1, 3), returned, and the one south of it. */
	private static BlockPos floorPlate(GameTestHelper helper) {
		BlockPos first = new BlockPos(3, 1, 3);
		usePlate(helper, first.below());
		helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, first);
		helper.assertBlockPresent(PortalGunFixtures.LAUNCH_PLATE, first.south());
		return first;
	}

	/** A player looking south uses a plate item on the top of {@code floor}. */
	private static void usePlate(GameTestHelper helper, BlockPos floor) {
		Player user = helper.makeMockPlayer(GameType.SURVIVAL);
		user.setYRot(0.0F);
		ItemStack stack = new ItemStack(PortalGunFixtures.LAUNCH_PLATE_ITEM);
		user.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos pos = helper.absolutePos(floor);
		stack.useOn(new UseOnContext(user, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5), Direction.UP, pos, false)));
	}

	/** What the game does each tick an entity overlaps the cell. */
	private static void touch(GameTestHelper helper, BlockPos cell, Entity entity) {
		BlockPos pos = helper.absolutePos(cell);
		helper.getLevel().getBlockState(pos).entityInside(helper.getLevel(), pos, entity, InsideBlockEffectApplier.NOOP, true);
	}

	/** A pellet of no launcher that leaves the block at {@code from} to the south. */
	private static PelletEntity pellet(GameTestHelper helper, BlockPos from) {
		return PelletEntity.launch(helper.getLevel(), helper.absolutePos(from), Direction.SOUTH, null);
	}

	private static <T extends Entity> List<T> inRoom(GameTestHelper helper, Class<T> type) {
		return helper.getLevel().getEntitiesOfClass(type, helper.absoluteAABB(new AABB(0, 0, 0, ROOM, ROOM, ROOM)));
	}

	/** A stone lying at a place of the test. */
	private static ItemEntity item(GameTestHelper helper, Vec3 at) {
		Vec3 place = helper.absoluteVec(at);
		ItemEntity item = new ItemEntity(helper.getLevel(), place.x, place.y, place.z, new ItemStack(Items.STONE), 0.0, 0.0, 0.0);
		helper.getLevel().addFreshEntity(item);
		return item;
	}

	/** A player at a place of the test until its end. */
	private static ServerPlayer player(GameTestHelper helper, Vec3 at) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setNoGravity(true);
		player.snapTo(helper.absoluteVec(at));
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(player));
		return player;
	}

	/** A player near the north wall with a portal gun, looking level to the south, until the test ends. */
	private static ServerPlayer holder(GameTestHelper helper) {
		ServerPlayer player = player(helper, new Vec3(3.5, 2.0, 1.5));
		player.setYRot(0.0F);
		player.setYHeadRot(0.0F);
		player.setXRot(0.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PortalGun.PORTAL_GUN));
		return player;
	}

	/** Puts {@code block} two blocks before the player's eyes; its place in the level. */
	private static BlockPos inFront(GameTestHelper helper, ServerPlayer player, Block block) {
		BlockPos cell = BlockPos.containing(player.getEyePosition().add(player.getLookAngle().scale(2.0)));
		helper.getLevel().setBlock(cell, block.defaultBlockState(), Block.UPDATE_ALL);
		return cell;
	}

	/** The grab key of {@code player}. */
	/** {@link #toggle} with another value of the option that says which entities are caught. */
	private static void toggleWithMode(GameTestHelper helper, ServerPlayer player, int mode) {
		GrabHolding.setOptionsForTest(new GrabHolding.Options(mode, GrabRule.GRAB_BLOCK_WHITELIST, GrabRule.GRAB_BLOCK_LIST));
		try {
			toggle(helper, player);
		} finally {
			GrabHolding.setOptionsForTest(null);
		}
	}

	/** The key catches nothing with {@code thing} right in front of the player; removes it. */
	private static void refuses(GameTestHelper helper, ServerPlayer player, Entity thing, int mode) {
		Vec3 eyes = player.getEyePosition();
		Vec3 reach = eyes.add(player.getLookAngle().scale(GrabRule.REACH));
		check(helper, thing.getBoundingBox().inflate(thing.getPickRadius()).clip(eyes, reach).isPresent() || !thing.isPickable(),
				"the player does not look at " + thing);
		toggleWithMode(helper, player, mode);
		check(helper, GrabHolding.heldBy(player) == null && !GrabHolding.isHeld(thing), "it holds " + GrabHolding.heldBy(player));
		thing.discard();
	}

	private static double farFromHoldPoint(ServerPlayer player, Entity entity) {
		Vec3 point = player.getEyePosition().add(player.getLookAngle().scale(GrabRule.HOLD_DISTANCE));
		return entity.getBoundingBox().getCenter().distanceTo(point);
	}

	private static void toggle(GameTestHelper helper, ServerPlayer player) {
		GrabHolding.grab(new GrabHolding.GrabPayload(GrabHolding.GrabPayload.TOGGLE), new ServerPlayNetworking.Context() {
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

	/** How many times {@code sound} played in the room, so not in another test; a packet is up to a block off there. */
	private static long heard(GameTestHelper helper, List<Packet<?>> sent, SoundEvent sound) {
		Vec3 centre = helper.absoluteVec(new Vec3(ROOM / 2.0, ROOM / 2.0, ROOM / 2.0));
		return sent.stream().filter(packet -> packet instanceof ClientboundSoundPacket played && played.getSound().value() == sound
				&& new Vec3(played.getX(), played.getY(), played.getZ()).distanceTo(centre) < ROOM).count();
	}

	/** A closed stone box, empty inside from 1 to 6 on every axis. */
	private static void room(GameTestHelper helper) {
		int last = ROOM - 1;
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, last, last, last)) {
			boolean wall = pos.getX() % last == 0 || pos.getY() % last == 0 || pos.getZ() % last == 0;
			helper.setBlock(pos, wall ? Blocks.STONE : Blocks.AIR);
		}
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
