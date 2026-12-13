package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.ic2.DynamiteBlock;
import com.goodoldtimes.ic2.DynamiteEntity;
import com.goodoldtimes.ic2.Ic2Explosives;
import com.goodoldtimes.ic2.PrimedExplosiveEntity;
import com.goodoldtimes.ic2.RemoteItem;
import com.goodoldtimes.ic2.explosion.PointExplosionRule;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the IndustrialCraft 2 explosive area. */
public class Ic2ExplosiveGameTests {
	/** Centre of a dirt box that spans the structure from x and z 0 to 6, y 1 to 7. */
	private static final BlockPos CENTRE = new BlockPos(3, 4, 3);
	/** Where an explosive stands, on a stone block, in the middle of the structure. */
	private static final BlockPos SPOT = new BlockPos(3, 2, 3);

	/**
	 * Power 5.5 inside dirt: the rays cross about two dirt blocks, so the centre and its neighbours
	 * go (and drop dirt at drop rate 1), the obsidian beside the centre stays, and the box's corner,
	 * out of reach, stays.
	 */
	@GameTest
	public void explosionRemovesWeakBlocksAndKeepsObsidian(GameTestHelper helper) {
		for (int x = 0; x <= 6; x++) {
			for (int y = 1; y <= 7; y++) {
				for (int z = 0; z <= 6; z++) {
					helper.setBlock(new BlockPos(x, y, z), Blocks.DIRT);
				}
			}
		}
		BlockPos obsidian = CENTRE.east();
		helper.setBlock(obsidian, Blocks.OBSIDIAN);
		BlockPos at = helper.absolutePos(CENTRE);
		Ic2Explosives.explode(helper.getLevel(), readAs(at.getX()), readAs(at.getY()), readAs(at.getZ()), 5.5F, 1.0F);
		helper.assertBlockPresent(Blocks.AIR, CENTRE);
		helper.assertBlockPresent(Blocks.AIR, CENTRE.west());
		helper.assertBlockPresent(Blocks.AIR, CENTRE.above());
		helper.assertBlockPresent(Blocks.OBSIDIAN, obsidian);
		helper.assertBlockPresent(Blocks.DIRT, new BlockPos(0, 1, 0));
		helper.assertBlockPresent(Blocks.DIRT, new BlockPos(6, 7, 6));
		helper.assertItemEntityPresent(Items.DIRT, CENTRE, 5.0);
		helper.succeed();
	}

	/**
	 * A redstone block placed under an industrial TNT primes it at once: the block becomes the
	 * primed entity with a 60-tick fuse, still there 58 ticks later and gone (exploded, breaking the
	 * dirt two blocks away) a few ticks after the fuse runs out.
	 */
	@GameTest(maxTicks = 100, padding = 16)
	public void industrialTntExplodesSixtyTicksAfterRedstone(GameTestHelper helper) {
		BlockPos dirt = SPOT.south(2);
		helper.setBlock(SPOT, Ic2Explosives.INDUSTRIAL_TNT);
		helper.setBlock(dirt, Blocks.DIRT);
		// below, not beside: at a negative x the explosion reads the cell one block east as its centre
		helper.setBlock(SPOT.below(), Blocks.REDSTONE_BLOCK);
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		PrimedExplosiveEntity primed = helper.findOneEntity(Ic2Explosives.PRIMED);
		check(helper, primed.getFuse() == 60, "fuse " + primed.getFuse());
		check(helper, primed.getBlockState().is(Ic2Explosives.INDUSTRIAL_TNT), "shows " + primed.getBlockState());
		helper.startSequence()
				.thenExecuteAfter(58, () -> {
					helper.assertEntityPresent(Ic2Explosives.PRIMED);
					helper.assertBlockPresent(Blocks.DIRT, dirt);
				})
				.thenExecuteAfter(5, () -> {
					helper.assertEntityNotPresent(Ic2Explosives.PRIMED);
					helper.assertBlockPresent(Blocks.AIR, dirt);
				})
				.thenSucceed();
	}

	/** As in 1.95b, a player breaking an industrial TNT by hand primes it with the full fuse; nothing drops. */
	@GameTest
	public void industrialTntBrokenByHandPrimes(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		helper.setBlock(SPOT, Ic2Explosives.INDUSTRIAL_TNT);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.gameMode.destroyBlock(helper.absolutePos(SPOT));
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		PrimedExplosiveEntity primed = helper.findOneEntity(Ic2Explosives.PRIMED);
		check(helper, primed.getFuse() == 60, "fuse " + primed.getFuse());
		helper.assertItemEntityNotPresent(Ic2Explosives.INDUSTRIAL_TNT_ITEM, SPOT, 3.0);
		primed.discard();
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/** An industrial TNT an explosion reaches is primed with the shorter fuse, 7 to 21 ticks. */
	@GameTest
	public void industrialTntHitByAnExplosionPrimesWithAShortFuse(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		helper.setBlock(SPOT, Ic2Explosives.INDUSTRIAL_TNT);
		BlockPos at = helper.absolutePos(SPOT.west());
		Ic2Explosives.explode(helper.getLevel(), readAs(at.getX()), readAs(at.getY()), readAs(at.getZ()), 3.0F, 1.0F);
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		PrimedExplosiveEntity primed = helper.findOneEntity(Ic2Explosives.PRIMED);
		check(helper, primed.getFuse() >= 7 && primed.getFuse() <= 21, "fuse " + primed.getFuse());
		helper.assertItemEntityNotPresent(Ic2Explosives.INDUSTRIAL_TNT_ITEM, SPOT, 3.0);
		primed.discard();
		helper.succeed();
	}

	/**
	 * A nuke placed by a player and then given a redstone signal is primed with a 300-tick fuse and
	 * carries that player as its igniter. The entity is removed before it can explode.
	 */
	@GameTest
	public void nukeIsPrimedForThreeHundredTicks(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		helper.setBlock(SPOT, Ic2Explosives.NUKE_BLOCK);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos at = helper.absolutePos(SPOT);
		Ic2Explosives.NUKE_BLOCK.setPlacedBy(helper.getLevel(), at, helper.getBlockState(SPOT), player, new ItemStack(Ic2Explosives.NUKE_ITEM));
		helper.setBlock(SPOT.east(), Blocks.REDSTONE_BLOCK);
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		PrimedExplosiveEntity primed = helper.findOneEntity(Ic2Explosives.PRIMED);
		check(helper, primed.getFuse() == 300, "fuse " + primed.getFuse());
		check(helper, primed.getBlockState().is(Ic2Explosives.NUKE_BLOCK), "shows " + primed.getBlockState());
		check(helper, player.getUUID().equals(primed.igniter()), "igniter " + primed.igniter());
		primed.discard();
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/** Unlike the industrial TNT, a nuke broken by hand is not primed: it drops itself. */
	@GameTest
	public void nukeBrokenByHandDropsItself(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		helper.setBlock(SPOT, Ic2Explosives.NUKE_BLOCK);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.gameMode.destroyBlock(helper.absolutePos(SPOT));
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		helper.assertEntityNotPresent(Ic2Explosives.PRIMED);
		helper.assertItemEntityPresent(Ic2Explosives.NUKE_ITEM, SPOT, 3.0);
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/**
	 * A cow three blocks east of a primed industrial TNT is hurt and pushed east by its blast, with
	 * the game's explosion damage.
	 */
	@GameTest(padding = 16)
	public void industrialTntBlastHurtsAndPushesACow(GameTestHelper helper) {
		Cow cow = blast(helper, Ic2Explosives.INDUSTRIAL_TNT.defaultBlockState());
		double startX = cow.getX();
		helper.startSequence().thenExecuteAfter(4, () -> {
			helper.assertEntityNotPresent(Ic2Explosives.PRIMED);
			check(helper, cow.getHealth() < cow.getMaxHealth(), "not hurt: " + cow.getHealth());
			check(helper, cow.getLastDamageSource() != null && cow.getLastDamageSource().is(DamageTypes.EXPLOSION),
					"damage " + cow.getLastDamageSource());
			check(helper, cow.getX() > startX + 0.1, "not pushed east: " + startX + " -> " + cow.getX());
		}).thenSucceed();
	}

	/**
	 * An explosion with the nuke's damage type hurts with it. Power 5.5 instead of the nuke's 35,
	 * which would reach the neighbouring tests.
	 */
	@GameTest(padding = 16)
	public void nukeBlastHurtsWithTheNukeDamageType(GameTestHelper helper) {
		Cow cow = blastWithPower(helper);
		helper.startSequence().thenExecuteAfter(4, () -> {
			check(helper, cow.getLastDamageSource() != null && cow.getLastDamageSource().is(Ic2Explosives.NUKE),
					"damage " + cow.getLastDamageSource());
		}).thenSucceed();
	}

	/**
	 * The dynamite's point explosion inside dirt: the three-by-three box around its centre goes and
	 * drops dirt, the obsidian inside the box stays, and the dirt two blocks away stays.
	 */
	@GameTest
	public void pointExplosionBreaksTheThreeByThreeBox(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos raw = helper.absolutePos(CENTRE);
		// world coordinates: where the structure lands varies, and a negative x or z moves the centre one block down
		BlockPos centre = new BlockPos(PointExplosionRule.centre(raw.getX()), raw.getY(), PointExplosionRule.centre(raw.getZ()));
		for (BlockPos at : BlockPos.betweenClosed(centre.offset(-2, -2, -2), centre.offset(2, 2, 2))) {
			level.setBlockAndUpdate(at, Blocks.DIRT.defaultBlockState());
		}
		BlockPos obsidian = centre.east();
		level.setBlockAndUpdate(obsidian, Blocks.OBSIDIAN.defaultBlockState());
		Ic2Explosives.explodePoint(level, raw, 1.0F, 1.0F, 0.8F);
		for (BlockPos at : BlockPos.betweenClosed(centre.offset(-1, -1, -1), centre.offset(1, 1, 1))) {
			if (!at.equals(obsidian)) {
				check(helper, level.getBlockState(at).isAir(), "not removed: " + at.immutable());
			}
		}
		check(helper, level.getBlockState(obsidian).is(Blocks.OBSIDIAN), "obsidian gone");
		for (BlockPos at : List.of(centre.west(2), centre.above(2), centre.north(2), centre.offset(2, 2, 2))) {
			check(helper, level.getBlockState(at).is(Blocks.DIRT), "dirt gone at " + at);
		}
		check(helper, !level.getEntitiesOfClass(ItemEntity.class, new AABB(centre).inflate(2.0), item -> item.getItem().is(Items.DIRT)).isEmpty(),
				"no dirt dropped");
		helper.succeed();
	}

	/**
	 * The point explosion in an open room (world coordinates, see the test above): a stick of
	 * dynamite on obsidian beside the centre is lit with the 5-tick fuse, and a cow a block and a
	 * half east of the centre is hurt with the game's explosion damage and pushed east.
	 */
	@GameTest
	public void pointExplosionLightsDynamiteAndHurtsACow(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos raw = helper.absolutePos(CENTRE);
		BlockPos centre = new BlockPos(PointExplosionRule.centre(raw.getX()), raw.getY(), PointExplosionRule.centre(raw.getZ()));
		BlockPos stick = centre.west();
		level.setBlockAndUpdate(stick.below(), Blocks.OBSIDIAN.defaultBlockState());
		level.setBlockAndUpdate(stick, Ic2Explosives.DYNAMITE_BLOCK.defaultBlockState());
		level.setBlockAndUpdate(centre.east().below(), Blocks.OBSIDIAN.defaultBlockState());
		Cow cow = EntityTypes.COW.create(level, EntitySpawnReason.MOB_SUMMONED);
		check(helper, cow != null, "no cow");
		cow.setNoAi(true);
		cow.snapTo(centre.getX() + 1.5, centre.getY(), centre.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(cow);
		Ic2Explosives.explodePoint(level, raw, 1.0F, 1.0F, 0.8F);
		check(helper, level.getBlockState(stick).isAir(), "stick still a block");
		List<DynamiteEntity> lit = level.getEntitiesOfClass(DynamiteEntity.class, new AABB(stick).inflate(1.0));
		check(helper, lit.size() == 1 && lit.get(0).getFuse() == DynamiteBlock.BLAST_FUSE, "lit " + lit);
		check(helper, cow.getHealth() < cow.getMaxHealth(), "not hurt: " + cow.getHealth());
		check(helper, cow.getLastDamageSource() != null && cow.getLastDamageSource().is(DamageTypes.EXPLOSION),
				"damage " + cow.getLastDamageSource());
		check(helper, cow.getDeltaMovement().x > 0.1, "not pushed east: " + cow.getDeltaMovement());
		lit.forEach(DynamiteEntity::discard);
		cow.discard();
		helper.succeed();
	}

	/** A lit stick whose fuse runs out explodes: it is gone and the dirt beside it is removed. */
	@GameTest
	public void litStickExplodesWhenItsFuseRunsOut(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(SPOT);
		level.setBlockAndUpdate(at.below(), Blocks.OBSIDIAN.defaultBlockState());
		level.setBlockAndUpdate(at.north(), Blocks.DIRT.defaultBlockState());
		level.setBlockAndUpdate(at.south(), Blocks.DIRT.defaultBlockState());
		DynamiteEntity stick = DynamiteEntity.standing(level, at, 2);
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					check(helper, stick.isRemoved(), "still there, fuse " + stick.getFuse());
					check(helper, level.getBlockState(at.north()).isAir() && level.getBlockState(at.south()).isAir(), "dirt left");
					check(helper, level.getBlockState(at.below()).is(Blocks.OBSIDIAN), "obsidian gone");
				})
				.thenSucceed();
	}

	/**
	 * A redstone block placed beside a stick of dynamite standing on stone lights it: the block goes
	 * and a still stick with a 40-tick fuse stands at its centre. Removed before it explodes.
	 */
	@GameTest
	public void dynamiteBlockLightsUnderRedstone(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		helper.setBlock(SPOT, Ic2Explosives.DYNAMITE_BLOCK.defaultBlockState().setValue(DynamiteBlock.SUPPORT, Direction.DOWN));
		helper.assertBlockPresent(Ic2Explosives.DYNAMITE_BLOCK, SPOT);
		helper.setBlock(SPOT.east(), Blocks.REDSTONE_BLOCK);
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		DynamiteEntity lit = helper.findOneEntity(Ic2Explosives.DYNAMITE_ENTITY);
		check(helper, lit.getFuse() == DynamiteBlock.LIT_FUSE, "fuse " + lit.getFuse());
		BlockPos at = helper.absolutePos(SPOT);
		check(helper, lit.position().equals(new Vec3(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5)), "at " + lit.position());
		lit.discard();
		helper.succeed();
	}

	/** A player breaking a stick of dynamite lights it with the 40-tick fuse; nothing drops. */
	@GameTest
	public void dynamiteBlockBrokenByHandLights(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		helper.setBlock(SPOT, Ic2Explosives.DYNAMITE_BLOCK);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.gameMode.destroyBlock(helper.absolutePos(SPOT));
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		DynamiteEntity lit = helper.findOneEntity(Ic2Explosives.DYNAMITE_ENTITY);
		check(helper, lit.getFuse() == DynamiteBlock.LIT_FUSE, "fuse " + lit.getFuse());
		helper.assertItemEntityNotPresent(Ic2Explosives.DYNAMITE, SPOT, 3.0);
		lit.discard();
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/** A stick of dynamite that loses every block it could lean on is lit with the 5-tick fuse. */
	@GameTest
	public void dynamiteBlockWithoutSupportLightsShort(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		helper.setBlock(SPOT, Ic2Explosives.DYNAMITE_BLOCK);
		helper.setBlock(SPOT.below(), Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		DynamiteEntity lit = helper.findOneEntity(Ic2Explosives.DYNAMITE_ENTITY);
		check(helper, lit.getFuse() == DynamiteBlock.BLAST_FUSE, "fuse " + lit.getFuse());
		lit.discard();
		helper.succeed();
	}

	/**
	 * A player on stone throws dynamite straight down: one item used, a stick with a 100-tick fuse
	 * that lands on the stone, is still there 98 ticks later and then explodes, breaking the stone.
	 */
	@GameTest(maxTicks = 120)
	public void thrownDynamiteExplodesAfterItsFuse(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockPos at = helper.absolutePos(SPOT);
		player.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 90.0F);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Explosives.DYNAMITE, 2));
		Ic2Explosives.DYNAMITE.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, player.getMainHandItem().getCount() == 1, "count " + player.getMainHandItem().getCount());
		DynamiteEntity thrown = helper.findOneEntity(Ic2Explosives.DYNAMITE_ENTITY);
		check(helper, thrown.getFuse() == DynamiteEntity.THROWN_FUSE, "fuse " + thrown.getFuse());
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.startSequence()
				.thenExecuteAfter(98, () -> {
					helper.assertEntityPresent(Ic2Explosives.DYNAMITE_ENTITY);
					helper.assertBlockPresent(Blocks.STONE, SPOT.below());
				})
				.thenExecuteAfter(5, () -> {
					helper.assertEntityNotPresent(Ic2Explosives.DYNAMITE_ENTITY);
					helper.assertBlockPresent(Blocks.AIR, SPOT.below());
				})
				.thenSucceed();
	}

	/**
	 * Sticky dynamite flying east into a stone wall stays where it hit, burning its fuse four ticks
	 * per tick; when the wall goes, it falls.
	 */
	@GameTest
	public void stickyDynamiteStaysOnTheWall(GameTestHelper helper) {
		BlockPos wall = SPOT.east();
		helper.setBlock(wall, Blocks.STONE);
		BlockPos at = helper.absolutePos(SPOT);
		BlockPos wallAt = helper.absolutePos(wall);
		DynamiteEntity sticky = new DynamiteEntity(Ic2Explosives.STICKY_DYNAMITE_ENTITY, helper.getLevel());
		sticky.setPos(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5);
		Vec3 towardWall = Vec3.atCenterOf(wallAt).subtract(Vec3.atCenterOf(at)).scale(0.8);
		sticky.setDeltaMovement(towardWall);
		helper.getLevel().addFreshEntity(sticky);
		Vec3[] stuckAt = new Vec3[1];
		int[] fuseAt = new int[1];
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					check(helper, sticky.inGround() && wallAt.equals(sticky.stuckTo()), "not stuck: " + sticky.stuckTo());
					stuckAt[0] = sticky.position();
					fuseAt[0] = sticky.getFuse();
				})
				.thenExecuteAfter(5, () -> {
					check(helper, sticky.position().equals(stuckAt[0]), "moved: " + stuckAt[0] + " -> " + sticky.position());
					check(helper, sticky.getFuse() == fuseAt[0] - 5 * (1 + DynamiteEntity.STICKY_BURN), "fuse " + fuseAt[0] + " -> " + sticky.getFuse());
					helper.setBlock(wall, Blocks.AIR);
				})
				.thenExecuteAfter(3, () -> {
					check(helper, sticky.getY() < stuckAt[0].y, "did not fall: " + sticky.position());
					sticky.discard();
				})
				.thenSucceed();
	}

	/**
	 * A remote used on a stick of dynamite links it (the block becomes the linked one); used in the
	 * air, the stick goes and a stick lit with the 5-tick fuse stands in its place.
	 */
	@GameTest
	public void remoteDetonatesTheLinkedDynamite(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		helper.setBlock(SPOT, Ic2Explosives.DYNAMITE_BLOCK);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Explosives.DYNAMITE_REMOTE_CONTROL));
		BlockPos at = helper.absolutePos(SPOT);
		Ic2Explosives.DYNAMITE_REMOTE_CONTROL.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
		helper.assertBlockPresent(Ic2Explosives.DYNAMITE_REMOTE_BLOCK, SPOT);
		check(helper, RemoteItem.isLinked(helper.getLevel(), at), "not on the list");
		Ic2Explosives.DYNAMITE_REMOTE_CONTROL.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		check(helper, !RemoteItem.isLinked(helper.getLevel(), at), "still on the list");
		DynamiteEntity lit = helper.findOneEntity(Ic2Explosives.DYNAMITE_ENTITY);
		check(helper, lit.getFuse() == DynamiteBlock.BLAST_FUSE, "fuse " + lit.getFuse());
		lit.discard();
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/**
	 * A dispenser holding two sticky dynamite, powered, shoots one lit sticky stick with the
	 * 100-tick fuse (a few ticks burnt) and keeps the other.
	 */
	@GameTest
	public void dispenserShootsStickyDynamite(GameTestHelper helper) {
		helper.setBlock(SPOT, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
		DispenserBlockEntity dispenser = helper.getBlockEntity(SPOT, DispenserBlockEntity.class);
		dispenser.insertItem(new ItemStack(Ic2Explosives.STICKY_DYNAMITE, 2));
		helper.setBlock(SPOT.below(), Blocks.REDSTONE_BLOCK);
		helper.startSequence()
				.thenExecuteAfter(6, () -> {
					DynamiteEntity shot = helper.findOneEntity(Ic2Explosives.STICKY_DYNAMITE_ENTITY);
					check(helper, shot.getFuse() < DynamiteEntity.THROWN_FUSE && shot.getFuse() > DynamiteEntity.THROWN_FUSE - 10,
							"fuse " + shot.getFuse());
					check(helper, dispenser.countItem(Ic2Explosives.STICKY_DYNAMITE) == 1, "left " + dispenser.countItem(Ic2Explosives.STICKY_DYNAMITE));
					helper.assertEntityNotPresent(Ic2Explosives.DYNAMITE_ENTITY);
					shot.discard();
				})
				.thenSucceed();
	}

	/**
	 * Dynamite used on the top of a stone block stands a stick on it and uses one item; a player in
	 * adventure mode, who may not build, places nothing and keeps the item.
	 */
	@GameTest
	public void dynamiteIsPlacedOnlyWhereThePlayerMayBuild(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ic2Explosives.DYNAMITE, 2));
		BlockPos stone = helper.absolutePos(SPOT.below());
		BlockHitResult top = new BlockHitResult(Vec3.atCenterOf(stone), Direction.UP, stone, false);
		player.setGameMode(GameType.ADVENTURE);
		Ic2Explosives.DYNAMITE.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top));
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		check(helper, player.getMainHandItem().getCount() == 2, "adventure used " + player.getMainHandItem().getCount());
		player.setGameMode(GameType.SURVIVAL);
		Ic2Explosives.DYNAMITE.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top));
		helper.assertBlockPresent(Ic2Explosives.DYNAMITE_BLOCK, SPOT);
		check(helper, player.getMainHandItem().getCount() == 1, "survival count " + player.getMainHandItem().getCount());
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	/** A cow on stone three blocks east of {@link #SPOT}, and {@code state} primed at the spot with a 1-tick fuse. */
	private static Cow blast(GameTestHelper helper, BlockState state) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		BlockPos cowAt = SPOT.east(3);
		helper.setBlock(cowAt.below(), Blocks.STONE);
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, cowAt);
		PrimedExplosiveEntity.prime(helper.getLevel(), helper.absolutePos(SPOT), state, 1, null);
		return cow;
	}

	/** A cow on stone three blocks east of {@link #SPOT}, and an explosion of power 5.5 with the nuke's damage type at the spot. */
	private static Cow blastWithPower(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.STONE);
		BlockPos cowAt = SPOT.east(3);
		helper.setBlock(cowAt.below(), Blocks.STONE);
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, cowAt);
		BlockPos at = helper.absolutePos(SPOT);
		Ic2Explosives.explode(helper.getLevel(), at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 5.5F, 0.05F, Ic2Explosives.NUKE, null);
		return cow;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	/**
	 * A coordinate the explosion reads as block {@code block}: it truncates toward zero, so a
	 * negative block is read from half a block below it (where the test structure lands varies).
	 */
	private static double readAs(int block) {
		return block >= 0 ? block + 0.5 : block - 0.5;
	}
}
