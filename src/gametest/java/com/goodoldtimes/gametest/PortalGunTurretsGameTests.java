package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.goodoldtimes.portalgun.PortalGunSounds;
import com.goodoldtimes.portalgun.PortalGunTurrets;
import com.goodoldtimes.portalgun.TurretBulletEntity;
import com.goodoldtimes.portalgun.TurretEntity;
import com.goodoldtimes.portalgun.rule.BulletRule;
import com.goodoldtimes.portalgun.rule.TurretCycle;
import com.goodoldtimes.portalgun.rule.TurretRule;
import com.goodoldtimes.portalgun.rule.TurretRule.Kind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * In-world checks of Portal Gun: the turrets and their bullet. Every test stands in a closed stone
 * {@link #room}: turrets see 20 blocks and would shoot at the animals of the tests beside them.
 */
public class PortalGunTurretsGameTests {
	/** Cells of the room on each side, walls included. */
	private static final int ROOM = 8;
	/** A roll that leaves a guard item placing a guard. */
	private static final int PLAIN = 1;
	/** Out of the range of {@link #HIGH} too. */
	private static final int HIGHEST = 200;
	/** A place under the surface of a pool one block deep. */
	private static final Vec3 IN_FLUID = new Vec3(3.5, 1.5, 3.5);
	/** Ticks in which a choir finds itself ready, waits and starts the song, with some to spare. */
	private static final int SUNG = 2 * TurretRule.SCAN_PERIOD + TurretCycle.SONG_DELAY + 5;
	/** A height out of the range at which the players of the other tests make turrets sing. */
	private static final int HIGH = 100;
	/** Ticks in which a turret sees its target and opens all the way, with some to spare. */
	private static final int OPENED = TurretRule.SCAN_PERIOD + TurretCycle.OPEN + 5;

	/** Each item, used on the floor, leaves its turret in the middle of the cell above, facing as the player to 45 degrees, and is used up. */
	@GameTest
	public void turretItemPlacesATurretOfItsKind(GameTestHelper helper) {
		room(helper);
		TurretEntity faulty = use(helper, PortalGunTurrets.FAULTY_TURRET, new BlockPos(2, 0, 2), 50.0F);
		check(helper, faulty.kind() == Kind.FAULTY, "the faulty item placed " + faulty.kind());
		check(helper, faulty.bodyYaw() == 45.0F && faulty.getYRot() == 45.0F, "body at " + faulty.bodyYaw() + ", head at " + faulty.getYRot());
		check(helper, faulty.position().distanceTo(helper.absoluteVec(new Vec3(2.5, 1.0, 2.5))) < 1.0E-3, "it stands at " + faulty.position());
		TurretEntity singing = use(helper, PortalGunTurrets.SINGING_TURRET, new BlockPos(5, 0, 2), 0.0F);
		check(helper, singing.kind() == Kind.SINGING, "the singing item placed " + singing.kind());
		TurretEntity guard = use(helper, PortalGunTurrets.GUARD_TURRET, new BlockPos(2, 0, 5), 0.0F);
		check(helper, guard.kind() != Kind.FAULTY, "the guard item placed " + guard.kind());
		TurretEntity plain = TurretEntity.place(helper.getLevel(), helper.absolutePos(new BlockPos(5, 1, 5)), Kind.GUARD, 0.0F, PLAIN);
		check(helper, plain.kind() == Kind.GUARD && plain.bodyYaw() == 0.0F, "the plain roll placed " + plain.kind() + " at " + plain.bodyYaw());
		check(helper, plain.getHealth() == 1.0F && plain.getMaxHealth() == 1.0F, "health " + plain.getHealth());
		helper.succeed();
	}

	/** Roll 0 of the guard item is the singing turret, turned towards the player; no other roll and no other item is. */
	@GameTest
	public void guardItemPlacesASingingTurretOnTheChosenRoll(GameTestHelper helper) {
		room(helper);
		TurretEntity rolled = turret(helper, Kind.GUARD, new BlockPos(2, 1, 2), 90.0F, 0);
		check(helper, rolled.kind() == Kind.SINGING && rolled.bodyYaw() == 270.0F, "roll 0 placed " + rolled.kind() + " at " + rolled.bodyYaw());
		TurretEntity last = turret(helper, Kind.GUARD, new BlockPos(5, 1, 2), 90.0F, TurretRule.DIFFERENT_CHANCE);
		check(helper, last.kind() == Kind.GUARD && last.bodyYaw() == 90.0F, "the last roll placed " + last.kind() + " at " + last.bodyYaw());
		TurretEntity faulty = turret(helper, Kind.FAULTY, new BlockPos(2, 1, 5), 90.0F, 0);
		check(helper, faulty.kind() == Kind.FAULTY, "roll 0 of the faulty item placed " + faulty.kind());
		helper.succeed();
	}

	/** The singing item's turret faces the player who placed it. */
	@GameTest
	public void singingItemPlacesItsTurretTurnedAround(GameTestHelper helper) {
		room(helper);
		TurretEntity singing = use(helper, PortalGunTurrets.SINGING_TURRET, new BlockPos(3, 0, 3), -80.0F);
		check(helper, singing.bodyYaw() == 90.0F && singing.getYRot() == 90.0F, "body at " + singing.bodyYaw() + ", head at " + singing.getYRot());
		helper.succeed();
	}

	/** With its nearest player 140 blocks up, the game's despawn check leaves the turret. */
	@GameTest
	public void turretNeverDespawns(GameTestHelper helper) {
		room(helper);
		TurretEntity turret = turret(helper, Kind.GUARD, new BlockPos(3, 1, 3), 0.0F, PLAIN);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			player.snapTo(helper.absoluteVec(new Vec3(3.5, 141.0, 3.5)));
			turret.checkDespawn();
			check(helper, !turret.isRemoved(), "the turret despawned");
			check(helper, turret.requiresCustomPersistence(), "the turret may despawn");
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
		helper.succeed();
	}

	/** Kind and body yaw are saved under their keys and come back, the head in line with the body. */
	@GameTest
	public void turretDataSurvivesSaving(GameTestHelper helper) {
		room(helper);
		TurretEntity turret = turret(helper, Kind.FAULTY, new BlockPos(3, 1, 3), 135.0F, PLAIN);
		CompoundTag tag = save(helper, turret);
		check(helper, tag.getStringOr("kind", "").equals("faulty"), "saved kind " + tag.get("kind"));
		check(helper, tag.getFloatOr("body_yaw", -1.0F) == 135.0F, "saved body yaw " + tag.get("body_yaw"));
		TurretEntity loaded = load(helper, tag);
		check(helper, loaded.kind() == Kind.FAULTY, "loaded " + loaded.kind());
		check(helper, loaded.bodyYaw() == 135.0F && loaded.getYRot() == 135.0F, "loaded body at " + loaded.bodyYaw() + ", head at " + loaded.getYRot());
		helper.succeed();
	}

	/** A guard opens all the way for a cow in front of it; one that has the cow behind stays closed. */
	@GameTest(maxTicks = 60)
	public void guardOpensOnACowInFrontAndNotBehind(GameTestHelper helper) {
		room(helper);
		TurretEntity facing = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 0.0F, PLAIN);
		TurretEntity turned = turret(helper, Kind.GUARD, new BlockPos(1, 1, 3), 180.0F, PLAIN);
		helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 1, 5)).setPermanentlyInvulnerable(true);
		helper.startSequence()
				.thenExecuteAfter(OPENED, () -> {
					check(helper, facing.retraction() == TurretCycle.OPEN, "facing the cow: " + facing.retraction());
					check(helper, turned.retraction() == 0, "its back to the cow: " + turned.retraction());
				})
				.thenSucceed();
	}

	/** A player and a tamed wolf in front leave a guard closed; the same wolf, wild again, opens it. */
	@GameTest(maxTicks = 80)
	public void guardIgnoresPlayersAndTamedWolves(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 0.0F, PLAIN);
		Wolf wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(2, 1, 5));
		wolf.setTame(true, false);
		wolf.setPermanentlyInvulnerable(true);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.snapTo(helper.absoluteVec(new Vec3(4.5, 1.0, 5.5)));
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(player));
		helper.startSequence()
				.thenExecuteAfter(OPENED, () -> {
					check(helper, guard.retraction() == 0, "a player or a tamed wolf opened it: " + guard.retraction());
					wolf.setTame(false, false);
				})
				.thenExecuteAfter(OPENED, () -> check(helper, guard.retraction() == TurretCycle.OPEN, "a wild wolf: " + guard.retraction()))
				.thenSucceed();
	}

	/** A wall of glass hides a cow from a guard; a wall of iron bars does not. */
	@GameTest(maxTicks = 80)
	public void guardDoesNotSeeThroughAWall(GameTestHelper helper) {
		room(helper);
		wall(helper, Blocks.GLASS);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 0.0F, PLAIN);
		helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 1, 5)).setPermanentlyInvulnerable(true);
		helper.startSequence()
				.thenExecuteAfter(OPENED, () -> {
					check(helper, guard.retraction() == 0, "it saw the cow through glass: " + guard.retraction());
					wall(helper, Blocks.IRON_BARS);
				})
				.thenExecuteAfter(OPENED, () -> check(helper, guard.retraction() == TurretCycle.OPEN, "behind iron bars: " + guard.retraction()))
				.thenSucceed();
	}

	/** A cow ahead on the map but too high is out of the cone; on the floor it is in. */
	@GameTest(maxTicks = 80)
	public void guardDoesNotSeeACowFarAboveIt(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 3), 0.0F, PLAIN);
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 5, 5));
		cow.setNoGravity(true);
		cow.setPermanentlyInvulnerable(true);
		helper.startSequence()
				.thenExecuteAfter(OPENED, () -> {
					check(helper, guard.retraction() == 0, "it saw the cow above: " + guard.retraction());
					cow.snapTo(helper.absoluteVec(new Vec3(3.5, 1.0, 5.5)));
				})
				.thenExecuteAfter(OPENED, () -> check(helper, guard.retraction() == TurretCycle.OPEN, "the cow on the floor: " + guard.retraction()))
				.thenSucceed();
	}

	/**
	 * With its cow gone a guard stays open through the search, its head leaving the body's line, and
	 * then closes with the head back. The loss is seen up to 10 ticks late, the search takes 120 and
	 * the closing 10.
	 */
	@GameTest(maxTicks = 220)
	public void guardSearchesThenClosesWhenTheTargetIsGone(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 0.0F, PLAIN);
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 1, 5));
		cow.setPermanentlyInvulnerable(true);
		float[] widest = {0.0F};
		helper.startSequence()
				.thenExecuteAfter(OPENED, () -> {
					check(helper, guard.retraction() == TurretCycle.OPEN, "the cow: " + guard.retraction());
					cow.discard();
				})
				.thenExecuteFor(TurretCycle.SEARCH - 1, () -> {
					check(helper, guard.retraction() == TurretCycle.OPEN, "closed during the search: " + guard.retraction());
					widest[0] = Math.max(widest[0], guard.getYRot() - guard.bodyYaw());
				})
				.thenExecuteAfter(TurretRule.SCAN_PERIOD + TurretCycle.OPEN + 5, () -> {
					check(helper, guard.retraction() == 0, "after the search: " + guard.retraction());
					check(helper, widest[0] == 20.0F, "the widest look to the right was " + widest[0]);
					check(helper, guard.getYRot() == guard.bodyYaw(), "head at " + guard.getYRot());
				})
				.thenSucceed();
	}

	/** A guard shoots a zombie dead: 2 of damage on 1 hit in 5. */
	@GameTest(maxTicks = 1200)
	public void guardKillsAZombieInFront(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 0.0F, PLAIN);
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(3, 1, 5));
		helper.succeedWhen(() -> {
			check(helper, zombie.isDeadOrDying(), "the zombie has " + zombie.getHealth());
			check(helper, zombie.getLastHurtByMob() == guard, "killed by " + zombie.getLastHurtByMob());
		});
	}

	/** Of two bullets, the one at iron bars is on the far side two ticks later and the one at glass is gone. */
	@GameTest
	public void bulletGoesThroughIronBars(GameTestHelper helper) {
		room(helper);
		wall(helper, Blocks.IRON_BARS);
		helper.setBlock(new BlockPos(5, 2, 3), Blocks.GLASS);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 180.0F, PLAIN);
		TurretBulletEntity through = bullet(helper, guard, new Vec3(2.5, 2.5, 1.9), new Vec3(0.0, 0.0, 1.0));
		TurretBulletEntity stopped = bullet(helper, guard, new Vec3(5.5, 2.5, 1.9), new Vec3(0.0, 0.0, 1.0));
		helper.startSequence()
				.thenExecuteAfter(3, () -> {
					check(helper, !through.isRemoved(), "iron bars stopped the bullet");
					double z = helper.relativeVec(through.position()).z;
					check(helper, z > 4.0, "the bullet is at z " + z);
					check(helper, stopped.isRemoved(), "the bullet went through glass");
				})
				.thenSucceed();
	}

	/** Twenty bullets of one guard end on another and leave it unhurt. */
	@GameTest
	public void turretShotByATurretIsNotHurt(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 0.0F, PLAIN);
		TurretEntity other = turret(helper, Kind.GUARD, new BlockPos(3, 1, 5), 0.0F, PLAIN);
		List<TurretBulletEntity> bullets = IntStream.range(0, 20)
				.mapToObj(i -> bullet(helper, guard, new Vec3(3.5, 2.0, 2.5), new Vec3(0.0, 0.0, 2.0))).toList();
		helper.startSequence()
				.thenExecuteAfter(4, () -> {
					check(helper, bullets.stream().allMatch(TurretBulletEntity::isRemoved), "a bullet flew on");
					check(helper, other.isAlive() && other.getHealth() == 1.0F, "the turret has " + other.getHealth());
				})
				.thenSucceed();
	}

	/** A bullet that meets nothing is still there before its life ends, and gone after it. */
	@GameTest
	public void bulletIsGoneAfterItsLife(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 1), 180.0F, PLAIN);
		TurretBulletEntity bullet = bullet(helper, guard, new Vec3(3.5, 4.5, 3.5), new Vec3(0.0, 0.0, 0.01));
		helper.startSequence()
				.thenExecuteAfter(BulletRule.LIFE - 1, () -> check(helper, !bullet.isRemoved(), "gone before its life ended"))
				.thenExecuteAfter(4, () -> check(helper, bullet.isRemoved(), "still there after its life"))
				.thenSucceed();
	}

	/** A faulty turret opens on a cow and follows it, and for 60 ticks no bullet is seen. */
	@GameTest(maxTicks = 100)
	public void faultyTurretNeverFires(GameTestHelper helper) {
		room(helper);
		TurretEntity faulty = turret(helper, Kind.FAULTY, new BlockPos(3, 1, 1), 0.0F, PLAIN);
		helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 1, 5));
		helper.startSequence()
				.thenExecuteFor(60, () -> {
					int bullets = bullets(helper);
					check(helper, bullets == 0, bullets + " bullets");
				})
				.thenExecute(() -> check(helper, faulty.retraction() == TurretCycle.OPEN, "it did not open: " + faulty.retraction()))
				.thenSucceed();
	}

	/** Moving fast on the ground a guard and a singing turret fall over, each leaving one item of its kind; a held one does not. */
	@GameTest(maxTicks = 60)
	public void pushedTurretFallsOverAndDropsItsItem(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(2, 1, 2), 0.0F, PLAIN);
		TurretEntity singing = turret(helper, Kind.SINGING, new BlockPos(2, 1, 5), 0.0F, PLAIN);
		TurretEntity held = turret(helper, Kind.GUARD, new BlockPos(5, 1, 5), 0.0F, PLAIN);
		held.pickedUp();
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					check(helper, guard.isAlive() && singing.isAlive(), "one fell over standing still");
					for (TurretEntity turret : List.of(guard, singing, held)) {
						turret.setDeltaMovement(0.2, 0.0, 0.0);
					}
				})
				.thenExecuteAfter(2, () -> {
					check(helper, guard.isDeadOrDying() && singing.isDeadOrDying(), "a pushed turret stands");
					check(helper, dropped(helper, PortalGunTurrets.GUARD_TURRET) == 1, dropped(helper, PortalGunTurrets.GUARD_TURRET) + " guard items");
					check(helper, dropped(helper, PortalGunTurrets.SINGING_TURRET) == 1, dropped(helper, PortalGunTurrets.SINGING_TURRET) + " singing items");
					check(helper, held.isAlive(), "the held turret fell over");
				})
				.thenSucceed();
	}

	/** Held, a guard opens with no target and stays open past a whole search; put down, it closes. */
	@GameTest(maxTicks = 220)
	public void heldTurretStaysOpenUntilPutDown(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 3), 0.0F, PLAIN);
		guard.pickedUp();
		helper.startSequence()
				.thenExecuteAfter(TurretCycle.OPEN + TurretCycle.SEARCH + 20, () -> {
					check(helper, guard.isHeld() && guard.retraction() == TurretCycle.OPEN, "held: " + guard.retraction());
					guard.putDown();
				})
				.thenExecuteAfter(TurretCycle.OPEN + 2, () -> check(helper, guard.retraction() == 0, "put down: " + guard.retraction()))
				.thenSucceed();
	}

	/** Set on fire a turret takes no damage, stands until its fuse is over, then is gone with no item. */
	@GameTest(maxTicks = 60)
	public void burningTurretExplodesAfterItsFuseAndDropsNothing(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 3), 0.0F, PLAIN);
		guard.hurtServer(helper.getLevel(), helper.getLevel().damageSources().inFire(), 1.0F);
		guard.knockOver();
		check(helper, guard.isAlive() && guard.isOnFire(), "fire killed it at once");
		helper.startSequence()
				.thenExecuteAfter(TurretCycle.BURN_FUSE - 2, () -> check(helper, guard.isAlive(), "gone before its fuse ended"))
				.thenExecuteAfter(5, () -> {
					check(helper, guard.isRemoved(), "still there after its fuse");
					check(helper, dropped(helper, PortalGunTurrets.GUARD_TURRET) == 0, "it left its item");
				})
				.thenSucceed();
	}

	/** Low on air under water, a turret is lost even when the water goes, and leaves no item. */
	@GameTest(maxTicks = 80)
	public void drownedTurretLeavesNoItem(GameTestHelper helper) {
		room(helper);
		BlockPos.betweenClosed(1, 1, 1, 6, 2, 6).forEach(pos -> helper.setBlock(pos, Blocks.WATER));
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 3), 0.0F, PLAIN);
		guard.setAirSupply(TurretCycle.DROWN_AIR + 3);
		helper.startSequence()
				.thenExecuteAfter(15, () -> BlockPos.betweenClosed(1, 1, 1, 6, 2, 6).forEach(pos -> helper.setBlock(pos, Blocks.AIR)))
				.thenExecuteAfter(15, () -> check(helper, guard.isAlive(), "gone too soon"))
				.thenExecuteAfter(25, () -> {
					check(helper, guard.isRemoved(), "it did not drown");
					check(helper, dropped(helper, PortalGunTurrets.GUARD_TURRET) == 0, "it left its item");
				})
				.thenSucceed();
	}

	/** Cyan dye is used up and sets a turret bouncing until it dies, leaving its item. */
	@GameTest(maxTicks = 1200)
	public void cyanDyeMakesATurretBounceThenDie(GameTestHelper helper) {
		room(helper);
		TurretEntity faulty = turret(helper, Kind.FAULTY, new BlockPos(3, 1, 3), 0.0F, PLAIN);
		dye(helper, faulty);
		helper.succeedWhen(() -> {
			check(helper, faulty.isDeadOrDying(), "it still bounces");
			check(helper, dropped(helper, PortalGunTurrets.FAULTY_TURRET) == 1, dropped(helper, PortalGunTurrets.FAULTY_TURRET) + " items");
		});
	}

	/** A bouncing guard opens and fires in an empty room. */
	@GameTest(maxTicks = 60)
	public void bouncyGuardFiresWithNoTarget(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 3), 0.0F, PLAIN);
		dye(helper, guard);
		helper.succeedWhen(() -> {
			check(helper, guard.retraction() > TurretCycle.WILD_FIRE_PAST, "open " + guard.retraction());
			check(helper, bullets(helper) > 0, "no bullet");
		});
	}

	/** Bouncing is not saved: the loaded turret is an ordinary one. */
	@GameTest
	public void bouncyTurretIsOrdinaryAfterSaving(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 3), 0.0F, PLAIN);
		dye(helper, guard);
		check(helper, !load(helper, save(helper, guard)).isBouncy(), "the loaded turret bounces");
		guard.discard();
		helper.succeed();
	}

	/** Of two turrets side by side, 0.03 apart, the first to move knocks the other over and stands. */
	@GameTest
	public void turretTouchedByATurretFallsOver(GameTestHelper helper) {
		room(helper);
		TurretEntity one = turret(helper, Kind.GUARD, new BlockPos(3, 1, 3), 0.0F, PLAIN);
		TurretEntity other = turret(helper, Kind.GUARD, new BlockPos(4, 1, 3), 0.0F, PLAIN);
		other.snapTo(one.position().add(TurretRule.WIDTH + 0.03, 0.0, 0.0));
		helper.startSequence()
				.thenExecuteAfter(3, () -> {
					check(helper, one.isDeadOrDying() != other.isDeadOrDying(), "fallen: " + one.isDeadOrDying() + ", " + other.isDeadOrDying());
					check(helper, dropped(helper, PortalGunTurrets.GUARD_TURRET) == 1, dropped(helper, PortalGunTurrets.GUARD_TURRET) + " items");
				})
				.thenSucceed();
	}

	/** A fall of one block is nothing to a turret, and one of two blocks kills it. */
	@GameTest(maxTicks = 60)
	public void turretBreaksInALongFall(GameTestHelper helper) {
		room(helper);
		TurretEntity low = turret(helper, Kind.GUARD, new BlockPos(2, 2, 2), 0.0F, PLAIN);
		TurretEntity high = turret(helper, Kind.GUARD, new BlockPos(5, 3, 5), 0.0F, PLAIN);
		helper.startSequence()
				.thenExecuteAfter(20, () -> {
					check(helper, low.isAlive() && low.onGround(), "a fall of one block killed it");
					check(helper, high.isDeadOrDying(), "it survived two blocks");
				})
				.thenSucceed();
	}

	/** Four singing turrets that see each other, with a player near, start the song once; when one is gone it stops. */
	@GameTest(maxTicks = 120)
	public void fourSingingTurretsStartTheSong(GameTestHelper helper) {
		room(helper);
		List<TurretEntity> choir = singing(helper, new BlockPos(2, 1, 2), new BlockPos(4, 1, 2), new BlockPos(2, 1, 4), new BlockPos(4, 1, 4));
		listener(helper, new Vec3(6.0, 1.0, 6.0));
		helper.startSequence()
				.thenExecuteAfter(SUNG, () -> {
					check(helper, leaders(choir) == 1, leaders(choir) + " turrets started the song");
					choir.getFirst().discard();
				})
				.thenExecuteAfter(TurretRule.SCAN_PERIOD + 2, () -> check(helper, leaders(choir.subList(1, 4)) == 0, "three turrets still sing"))
				.thenSucceed();
	}

	/** Three are no choir. */
	@GameTest(maxTicks = 100)
	public void threeSingingTurretsStaySilent(GameTestHelper helper) {
		room(helper);
		staysSilent(helper, singing(helper, new BlockPos(2, 1, 2), new BlockPos(4, 1, 2), new BlockPos(2, 1, 4)));
	}

	/** Four singing turrets and a guard, all in sight of each other: each sees four, and none is ready. */
	@GameTest(maxTicks = 100)
	public void fiveTurretsThatAllSeeEachOtherStaySilent(GameTestHelper helper) {
		room(helper);
		turret(helper, Kind.GUARD, new BlockPos(3, 1, 3), 0.0F, PLAIN);
		staysSilent(helper, singing(helper, new BlockPos(2, 1, 1), new BlockPos(4, 1, 1), new BlockPos(2, 1, 5), new BlockPos(4, 1, 5)));
	}

	/**
	 * Three turrets in a corner see each other and the one in the middle, so they are ready; the one
	 * in the far corner sees only the middle one. The middle one sees four, is not ready itself, and
	 * still sings with the three that are.
	 */
	@GameTest(maxTicks = 100)
	public void turretThatSeesFourStillSingsWithThreeReady(GameTestHelper helper) {
		room(helper);
		List<TurretEntity> turrets = singing(helper, new BlockPos(4, 1, 4), new BlockPos(1, 1, 1), new BlockPos(1, 1, 2), new BlockPos(2, 1, 1),
				new BlockPos(6, 1, 6));
		listener(helper, new Vec3(6.0, 1.0, 2.0));
		helper.startSequence()
				.thenExecuteAfter(SUNG, () -> {
					check(helper, turrets.getFirst().leadsSong(), "the middle turret is silent");
					check(helper, leaders(turrets) == 1, leaders(turrets) + " turrets started the song");
				})
				.thenSucceed();
	}

	/** A choir 100 blocks above every player of the tests is silent, and sings once a player comes. */
	@GameTest(maxTicks = 200)
	public void singingTurretsFarFromAnyPlayerStaySilent(GameTestHelper helper) {
		List<BlockPos> cells = List.of(new BlockPos(2, HIGH, 2), new BlockPos(4, HIGH, 2), new BlockPos(2, HIGH, 4), new BlockPos(4, HIGH, 4));
		cells.forEach(cell -> helper.setBlock(cell.below(), Blocks.STONE));
		List<TurretEntity> choir = singing(helper, cells.toArray(BlockPos[]::new));
		helper.runBeforeTestEnd(() -> {
			choir.forEach(TurretEntity::discard);
			cells.forEach(cell -> helper.setBlock(cell.below(), Blocks.AIR));
		});
		helper.startSequence()
				.thenExecuteAfter(SUNG, () -> {
					check(helper, choir.stream().allMatch(TurretEntity::isAlive), "a turret fell");
					check(helper, leaders(choir) == 0, "they sing to nobody");
					listener(helper, new Vec3(3.5, HIGH, 3.5));
				})
				.thenExecuteAfter(SUNG, () -> check(helper, leaders(choir) == 1, leaders(choir) + " turrets started the song for the player"))
				.thenSucceed();
	}

	private static List<TurretEntity> singing(GameTestHelper helper, BlockPos... cells) {
		return Stream.of(cells).map(cell -> turret(helper, Kind.SINGING, cell, 0.0F, PLAIN)).toList();
	}

	private static long leaders(List<TurretEntity> turrets) {
		return turrets.stream().filter(TurretEntity::leadsSong).count();
	}

	/** A player at a place of the test until its end. */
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

	/**
	 * The packets of {@code sound} played within three blocks of a place of the test, so not by another
	 * test. A packet is up to a block off in x and z where gametests run, and right in y.
	 */
	private static List<ClientboundSoundPacket> heard(GameTestHelper helper, List<Packet<?>> sent, SoundEvent sound, Vec3 near) {
		Vec3 place = helper.absoluteVec(near);
		return sent.stream().filter(ClientboundSoundPacket.class::isInstance).map(ClientboundSoundPacket.class::cast)
				.filter(packet -> packet.getSound().value() == sound
						&& new Vec3(packet.getX(), packet.getY(), packet.getZ()).distanceTo(place) < 3.0)
				.toList();
	}

	/** With a player near, none of {@code turrets} starts the song. */
	private static void staysSilent(GameTestHelper helper, List<TurretEntity> turrets) {
		listener(helper, new Vec3(6.0, 1.0, 6.0));
		helper.startSequence()
				.thenExecuteAfter(SUNG, () -> {
					check(helper, turrets.stream().allMatch(TurretEntity::isAlive), "a turret fell");
					check(helper, leaders(turrets) == 0, leaders(turrets) + " turrets started the song");
				})
				.thenSucceed();
	}

	/** A survival player uses one of two cyan dyes on {@code turret}. */
	private static void dye(GameTestHelper helper, TurretEntity turret) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack dye = new ItemStack(Items.DYE.pick(DyeColor.CYAN), 2);
		player.setItemInHand(InteractionHand.MAIN_HAND, dye);
		turret.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		check(helper, dye.getCount() == 1, dye.getCount() + " dyes left of two");
		check(helper, turret.isBouncy(), "the dye did nothing");
	}

	/** How many {@code item} lie in the room. */
	private static int dropped(GameTestHelper helper, Item item) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.absoluteAABB(new AABB(0, 0, 0, ROOM, ROOM, ROOM)),
				entity -> entity.getItem().is(item)).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
	}

	/** A bullet flies on just above the surface of water, in the cell that holds it, and through waterlogged iron bars. */
	@GameTest
	public void bulletPassesOverWaterAndThroughWetBars(GameTestHelper helper) {
		room(helper);
		BlockPos.betweenClosed(1, 1, 1, 6, 1, 6).forEach(pos -> helper.setBlock(pos, Blocks.WATER));
		BlockPos.betweenClosed(1, 3, 3, 6, 3, 3).forEach(pos -> helper.setBlock(pos,
				Blocks.IRON_BARS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true)));
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(1, 1, 1), 180.0F, PLAIN);
		TurretBulletEntity over = bullet(helper, guard, new Vec3(3.5, 1.95, 3.5), new Vec3(0.0, 0.0, 0.1));
		TurretBulletEntity through = bullet(helper, guard, new Vec3(5.5, 3.5, 1.9), new Vec3(0.0, 0.0, 1.0));
		helper.startSequence()
				.thenExecuteAfter(3, () -> {
					check(helper, !over.isRemoved(), "it ended above the water");
					check(helper, !through.isRemoved(), "waterlogged bars stopped it");
					double z = helper.relativeVec(through.position()).z;
					check(helper, z > 4.0, "the bullet is at z " + z);
				})
				.thenSucceed();
	}

	/** The sound of a hit comes from where the bullet met the cow, not from its feet. One bullet in five hits. */
	@GameTest
	public void hitSoundPlaysWhereTheBulletMetTheCow(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(1, 1, 1), 180.0F, PLAIN);
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(3, 1, 4));
		cow.setPermanentlyInvulnerable(true);
		List<Packet<?>> sent = sentTo(helper, listener(helper, new Vec3(5.5, 1.0, 1.5)));
		IntStream.range(0, 100).forEach(i -> bullet(helper, guard, new Vec3(3.5, 2.0, 2.5), new Vec3(0.0, 0.0, 2.0)));
		helper.startSequence()
				.thenExecuteAfter(3, () -> {
					List<ClientboundSoundPacket> hits = heard(helper, sent, PortalGunSounds.TURRET_BULLET_HIT, new Vec3(3.5, 2.0, 4.0));
					double height = helper.absoluteVec(new Vec3(3.5, 2.0, 4.0)).y;
					check(helper, !hits.isEmpty(), "no hit was heard");
					check(helper, hits.stream().allMatch(hit -> Math.abs(hit.getY() - height) < 0.2), "a hit was heard away from the bullet's height");
				})
				.thenSucceed();
	}

	/** The item of a turret knocked over appears 0.15 to 0.85 from its feet on every axis, and cannot be picked up at once. */
	@GameTest
	public void droppedItemAppearsBesideTheFeet(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(3, 1, 3), 0.0F, PLAIN);
		guard.knockOver();
		List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, guard.getBoundingBox().inflate(1.0));
		check(helper, items.size() == 1, items.size() + " items");
		Vec3 offset = items.getFirst().position().subtract(guard.position());
		check(helper, Stream.of(offset.x, offset.y, offset.z).allMatch(axis -> axis > 0.149 && axis < 0.851), "the item is at " + offset);
		check(helper, items.getFirst().hasPickUpDelay(), "it can be picked up at once");
		helper.succeed();
	}

	/** A bullet ends in water and leaves a bubble; one in the air above it flies on. */
	@GameTest
	public void bulletEndsInWater(GameTestHelper helper) {
		List<Packet<?>> sent = endsIn(helper, Blocks.WATER);
		Vec3 place = helper.absoluteVec(IN_FLUID);
		helper.startSequence()
				.thenExecuteAfter(3, () -> check(helper, sent.stream().anyMatch(packet -> packet instanceof ClientboundLevelParticlesPacket particles
						&& particles.particle() == ParticleTypes.BUBBLE
						&& new Vec3(particles.x(), particles.y(), particles.z()).distanceTo(place) < 1.0), "no bubble"))
				.thenSucceed();
	}

	/** A bullet ends in lava; one in the air above it flies on. */
	@GameTest
	public void bulletEndsInLava(GameTestHelper helper) {
		endsIn(helper, Blocks.LAVA);
		helper.startSequence().thenIdle(3).thenSucceed();
	}

	/**
	 * Two slow bullets, one at {@link #IN_FLUID} in a pool of {@code fluid} and one in the air above:
	 * two ticks later only the second is there.
	 *
	 * @return what a player near is sent
	 */
	private static List<Packet<?>> endsIn(GameTestHelper helper, Block fluid) {
		room(helper);
		BlockPos.betweenClosed(1, 1, 1, 6, 1, 6).forEach(pos -> helper.setBlock(pos, fluid));
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(1, 3, 1), 180.0F, PLAIN);
		List<Packet<?>> sent = sentTo(helper, listener(helper, new Vec3(5.5, 3.0, 1.5)));
		TurretBulletEntity inside = bullet(helper, guard, IN_FLUID, new Vec3(0.0, 0.0, 0.1));
		TurretBulletEntity above = bullet(helper, guard, IN_FLUID.add(0.0, 1.5, 0.0), new Vec3(0.0, 0.0, 0.1));
		helper.startSequence().thenExecuteAfter(2, () -> {
			check(helper, inside.isRemoved(), "it flies in the fluid");
			check(helper, !above.isRemoved(), "the one in the air is gone");
		});
		return sent;
	}

	/**
	 * Of a hundred bullets through one player, some miss and are heard by that player alone; the one
	 * beside, who hears the hits, is sent none of it.
	 */
	@GameTest
	public void bulletThatMissesAPlayerWhizzesOnlyForThem(GameTestHelper helper) {
		room(helper);
		TurretEntity guard = turret(helper, Kind.GUARD, new BlockPos(1, 1, 1), 180.0F, PLAIN);
		Vec3 at = new Vec3(3.5, 1.0, 4.5);
		List<Packet<?>> target = sentTo(helper, listener(helper, at));
		List<Packet<?>> beside = sentTo(helper, listener(helper, new Vec3(5.5, 1.0, 4.5)));
		IntStream.range(0, 100).forEach(i -> bullet(helper, guard, new Vec3(3.5, 2.0, 2.5), new Vec3(0.0, 0.0, 2.0)));
		helper.startSequence()
				.thenExecuteAfter(3, () -> {
					check(helper, !heard(helper, target, PortalGunSounds.TURRET_BULLET_PASS, at).isEmpty(), "the player heard no bullet pass");
					check(helper, !heard(helper, beside, PortalGunSounds.TURRET_BULLET_HIT, at).isEmpty(), "the other player heard no hit");
					check(helper, heard(helper, beside, PortalGunSounds.TURRET_BULLET_PASS, at).isEmpty(), "the other player heard one pass");
				})
				.thenSucceed();
	}

	/**
	 * A player is sent the song once and nothing that stops it, until one of the four turrets is gone.
	 * High above the other tests, whose choirs would stop it too.
	 */
	@GameTest(maxTicks = 120)
	public void choirStopsTheSongWhenATurretLeaves(GameTestHelper helper) {
		List<BlockPos> cells = List.of(new BlockPos(2, HIGHEST, 2), new BlockPos(4, HIGHEST, 2), new BlockPos(2, HIGHEST, 4), new BlockPos(4, HIGHEST, 4));
		cells.forEach(cell -> helper.setBlock(cell.below(), Blocks.STONE));
		List<TurretEntity> choir = singing(helper, cells.toArray(BlockPos[]::new));
		helper.runBeforeTestEnd(() -> {
			choir.forEach(TurretEntity::discard);
			cells.forEach(cell -> helper.setBlock(cell.below(), Blocks.AIR));
		});
		Vec3 middle = new Vec3(3.5, HIGHEST, 3.5);
		List<Packet<?>> sent = sentTo(helper, listener(helper, middle));
		helper.startSequence()
				.thenExecuteAfter(SUNG, () -> {
					int songs = heard(helper, sent, PortalGunSounds.TURRET_SERENADE, middle).size();
					check(helper, songs == 1, songs + " songs");
					check(helper, songStops(sent) == 0, "the song was stopped with four turrets");
					choir.getFirst().discard();
				})
				.thenExecuteAfter(TurretRule.SCAN_PERIOD + 2, () -> check(helper, songStops(sent) > 0, "the song goes on with three turrets"))
				.thenSucceed();
	}

	private static long songStops(List<Packet<?>> sent) {
		return sent.stream().filter(packet -> packet instanceof ClientboundStopSoundPacket stop
				&& PortalGunSounds.TURRET_SERENADE.location().equals(stop.getName()) && stop.getSource() == SoundSource.RECORDS).count();
	}

	/** A bullet of {@code turret} at a place of the test, moving {@code velocity} a tick. */
	private static TurretBulletEntity bullet(GameTestHelper helper, TurretEntity turret, Vec3 at, Vec3 velocity) {
		return TurretBulletEntity.launch(helper.getLevel(), turret, helper.absoluteVec(at), velocity);
	}

	private static int bullets(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(TurretBulletEntity.class, helper.absoluteAABB(new AABB(0, 0, 0, ROOM, ROOM, ROOM))).size();
	}

	/** Fills the plane z = 3 of the room. */
	private static void wall(GameTestHelper helper, Block block) {
		BlockPos.betweenClosed(1, 1, 3, 6, 6, 3).forEach(pos -> helper.setBlock(pos, block));
	}

	/** A closed stone box, empty inside from 1 to 6 on every axis. */
	private static void room(GameTestHelper helper) {
		int last = ROOM - 1;
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, last, last, last)) {
			boolean wall = pos.getX() % last == 0 || pos.getY() % last == 0 || pos.getZ() % last == 0;
			helper.setBlock(pos, wall ? Blocks.STONE : Blocks.AIR);
		}
	}

	private static TurretEntity turret(GameTestHelper helper, Kind item, BlockPos cell, float yaw, int roll) {
		return TurretEntity.place(helper.getLevel(), helper.absolutePos(cell), item, yaw, roll);
	}

	/** A survival player with {@code yaw} uses one {@code item} on the top of {@code floor}; the turret that stands there. */
	private static TurretEntity use(GameTestHelper helper, Item item, BlockPos floor, float yaw) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setYRot(yaw);
		ItemStack stack = new ItemStack(item, 2);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos clicked = helper.absolutePos(floor);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(clicked), Direction.UP, clicked, false)));
		check(helper, stack.getCount() == 1, stack.getCount() + " left of two");
		List<TurretEntity> placed = helper.getLevel().getEntitiesOfClass(TurretEntity.class, new AABB(clicked.above()));
		check(helper, placed.size() == 1, placed.size() + " turrets on the clicked block");
		return placed.getFirst();
	}

	private static CompoundTag save(GameTestHelper helper, TurretEntity turret) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		turret.saveWithoutId(output);
		return output.buildResult();
	}

	/** A turret with the data of {@code tag}, not added to the level. */
	private static TurretEntity load(GameTestHelper helper, CompoundTag tag) {
		TurretEntity loaded = new TurretEntity(PortalGunTurrets.TEST_TURRET, helper.getLevel());
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		return loaded;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
