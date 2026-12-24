package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.CheckpointBlockEntity;
import com.goodoldtimes.portalgun.Checkpoints;
import com.goodoldtimes.portalgun.CubeEntity;
import com.goodoldtimes.portalgun.FixturePayloads;
import com.goodoldtimes.portalgun.GunPedestalEntity;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PelletEntity;
import com.goodoldtimes.portalgun.PortalGunCubes;
import com.goodoldtimes.portalgun.PortalGunFixtures;
import com.goodoldtimes.portalgun.PortalGunGear;
import com.goodoldtimes.portalgun.PortalGunTurrets;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.RadioEntity;
import com.goodoldtimes.portalgun.TurretEntity;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.CheckpointRule;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Options;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Restore;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Trigger;
import com.goodoldtimes.portalgun.rule.CubeRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import io.netty.channel.ChannelFutureListener;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** In-world checks of Portal Gun: the checkpoint. */
public class PortalGunCheckpointGameTests {
	/** A checkpoint of most tests, on stone. */
	private static final BlockPos CHECKPOINT = new BlockPos(3, 2, 3);

	/**
	 * Placed on a top or side face over stone; not by a bottom face, not over glass, not over air and
	 * not over another checkpoint. It leaves one item when its support goes, and when a player of
	 * either mode breaks it.
	 */
	@GameTest
	public void checkpointNeedsASolidBlockBelow(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(CHECKPOINT.below(), Blocks.STONE);
		use(helper, player, CHECKPOINT.below(), Direction.UP);
		helper.assertBlockPresent(PortalGunFixtures.TEST_CHECKPOINT, CHECKPOINT);
		use(helper, player, CHECKPOINT, Direction.UP);
		helper.assertBlockPresent(Blocks.AIR, CHECKPOINT.above());

		// Beside a stone: the cell over the glass and the one over the air refuse, the one over stone takes it.
		BlockPos wall = new BlockPos(5, 2, 5);
		helper.setBlock(wall, Blocks.STONE);
		helper.setBlock(wall.west().below(), Blocks.GLASS);
		helper.setBlock(wall.east().below(), Blocks.AIR);
		helper.setBlock(wall.south().below(), Blocks.STONE);
		use(helper, player, wall, Direction.WEST);
		use(helper, player, wall, Direction.EAST);
		use(helper, player, wall, Direction.SOUTH);
		helper.assertBlockPresent(Blocks.AIR, wall.west());
		helper.assertBlockPresent(Blocks.AIR, wall.east());
		helper.assertBlockPresent(PortalGunFixtures.TEST_CHECKPOINT, wall.south());

		// A bottom face, with a good support two cells under it.
		BlockPos roof = new BlockPos(1, 4, 1);
		helper.setBlock(roof, Blocks.STONE);
		helper.setBlock(roof.below(2), Blocks.STONE);
		use(helper, player, roof, Direction.DOWN);
		helper.assertBlockPresent(Blocks.AIR, roof.below());

		helper.setBlock(CHECKPOINT.below(), Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, CHECKPOINT);
		check(helper, takeItems(helper) == 1, "the support went and not one checkpoint dropped");
		for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
			place(helper, CHECKPOINT);
			ServerPlayer miner = playerAt(helper, CHECKPOINT.east(), mode);
			boolean broken = miner.gameMode.destroyBlock(helper.absolutePos(CHECKPOINT));
			leave(helper, miner);
			check(helper, broken, "the " + mode + " player did not break it");
			int dropped = takeItems(helper);
			check(helper, dropped == 1, "broken in " + mode + ": " + dropped + " items");
		}
		helper.succeed();
	}

	/** Sand over a checkpoint falls when a neighbour changes. */
	@GameTest
	public void sandOverACheckpointFalls(GameTestHelper helper) {
		place(helper, CHECKPOINT);
		helper.setBlock(CHECKPOINT.above(2), Blocks.STONE);
		helper.setBlock(CHECKPOINT.above(), Blocks.SAND);
		helper.setBlock(CHECKPOINT.east(), Blocks.STONE);
		helper.assertBlockPresent(Blocks.AIR, CHECKPOINT.above());
		helper.succeed();
	}

	/** A new one has the defaults; with neighbours it copies the first of x + 1, x - 1, z + 1 and z - 1. */
	@GameTest
	public void newCheckpointCopiesItsNeighboursOptions(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(CHECKPOINT.below(), Blocks.STONE);
		use(helper, player, CHECKPOINT.below(), Direction.UP);
		checkOptions(helper, CHECKPOINT, Options.DEFAULT);

		List<Direction> order = List.of(Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH);
		for (int i = 0; i < order.size(); i++) {
			place(helper, CHECKPOINT.relative(order.get(i))).setOptions(options(i));
		}
		for (int i = 0; i < order.size(); i++) {
			helper.setBlock(CHECKPOINT, Blocks.AIR);
			use(helper, player, CHECKPOINT.below(), Direction.UP);
			checkOptions(helper, CHECKPOINT, options(i));
			helper.setBlock(CHECKPOINT.relative(order.get(i)), Blocks.AIR);
		}
		helper.succeed();
	}

	/** Four sets of options, each different from the others and from the defaults. */
	private static Options options(int index) {
		return new Options(index % 2 == 0, Restore.values()[index % 3], index > 1, index == 1, false, Trigger.values()[index]);
	}

	/** Every option and the pulse are saved under their keys and read back. */
	@GameTest
	public void checkpointDataSurvivesSaving(GameTestHelper helper) {
		CheckpointBlockEntity checkpoint = place(helper, CHECKPOINT);
		CompoundTag tag = checkpoint.saveWithoutMetadata(helper.getLevel().registryAccess());
		check(helper, tag.getStringOr("restore", "").equals("none") && tag.getStringOr("trigger", "").equals("off"), "saved as " + tag);
		for (String key : List.of("enabled", "portals", "devices", "message", "powering", "power_timeout")) {
			check(helper, tag.contains(key), "no " + key + " in " + tag);
		}
		Options options = new Options(false, Restore.ALL, true, true, false, Trigger.ANY);
		checkpoint.setOptions(options);
		tag = checkpoint.saveWithoutMetadata(helper.getLevel().registryAccess());
		tag.putBoolean("powering", true);
		tag.putInt("power_timeout", CheckpointRule.POWER_TICKS - 3);
		CheckpointBlockEntity loaded = new CheckpointBlockEntity(checkpoint.getBlockPos(), checkpoint.getBlockState());
		loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		check(helper, loaded.options().equals(options), "read back as " + loaded.options());
		CompoundTag again = loaded.saveWithoutMetadata(helper.getLevel().registryAccess());
		check(helper, again.equals(tag), "saved again as " + again + ", not " + tag);
		helper.succeed();
	}

	/**
	 * The shot opens a portal over two checkpoints that stand on stone. They are no opaque blocks, so
	 * the next change beside the portal closes it, as in the original.
	 */
	@GameTest
	public void portalOverACheckpointReadsTheBlockBelow(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "portalOverACheckpoint");
		// Yaw 0 looks for the second cell along z; a checkpoint on each side serves either way.
		for (BlockPos cell : List.of(CHECKPOINT, CHECKPOINT.north(), CHECKPOINT.south(), CHECKPOINT.east(), CHECKPOINT.west())) {
			place(helper, cell);
		}
		PortalNetwork network = PortalNetwork.of(level);
		PortalNetwork.Opened opened = network.open(level, key, PortalColour.BLUE, helper.absolutePos(CHECKPOINT), Direction.UP, 0.0F)
				.orElseThrow(() -> helper.assertionException(Component.literal("no portal opened over the checkpoints")));
		check(helper, opened.first().equals(helper.absolutePos(CHECKPOINT.above())), "the portal opened at " + opened.first());
		check(helper, network.mask(key) == 1, "mask " + network.mask(key));
		level.setBlockAndUpdate(opened.first().above(), Blocks.STONE.defaultBlockState());
		check(helper, network.mask(key) == 0, "the portal stayed after a change beside it");
		check(helper, !level.getBlockState(opened.first()).is(PortalGun.PORTAL) && !level.getBlockState(opened.second()).is(PortalGun.PORTAL),
				"a cell of the portal stayed");
		helper.succeed();
	}

	/** The answer of the screen reaches the block, all six options at once. */
	@GameTest
	public void checkpointAnswerWritesTheOptions(GameTestHelper helper) {
		place(helper, CHECKPOINT);
		ServerPlayer player = playerAt(helper, CHECKPOINT.east(), GameType.SURVIVAL);
		answer(helper, player, false, 2, true, true, false, 3);
		checkOptions(helper, CHECKPOINT, new Options(false, Restore.ALL, true, true, false, Trigger.ANY));
		answer(helper, player, true, 0, false, true, true, 0);
		checkOptions(helper, CHECKPOINT, new Options(true, Restore.NONE, false, true, true, Trigger.OFF));
		leave(helper, player);
		helper.succeed();
	}

	/** More than 8 blocks away, or dead, the player changes nothing. */
	@GameTest
	public void checkpointAnswerFromFarAwayIsIgnored(GameTestHelper helper) {
		place(helper, CHECKPOINT);
		ServerPlayer player = playerAt(helper, CHECKPOINT.east(), GameType.SURVIVAL);
		player.setPos(helper.absoluteVec(Vec3.atCenterOf(CHECKPOINT).add(0.0, 8.1, 0.0)));
		answer(helper, player, false, 2, true, true, false, 3);
		checkOptions(helper, CHECKPOINT, Options.DEFAULT);
		player.setPos(helper.absoluteVec(Vec3.atCenterOf(CHECKPOINT).add(0.0, 7.9, 0.0)));
		player.setHealth(0.0F);
		answer(helper, player, false, 2, true, true, false, 3);
		checkOptions(helper, CHECKPOINT, Options.DEFAULT);
		player.setHealth(20.0F);
		answer(helper, player, false, 2, true, true, false, 3);
		checkOptions(helper, CHECKPOINT, new Options(false, Restore.ALL, true, true, false, Trigger.ANY));
		leave(helper, player);
		helper.succeed();
	}

	/** A player who may not build, in adventure mode, writes the options like any other; a spectator changes nothing. */
	@GameTest
	public void checkpointAnswerFromAnAdventurePlayerIsWritten(GameTestHelper helper) {
		place(helper, CHECKPOINT);
		// The mock of playerAt says it is in creative whatever its mode; this one says its own.
		ServerPlayer spectator = (ServerPlayer) helper.makeMockServerPlayer(GameType.SPECTATOR);
		spectator.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(CHECKPOINT.east())));
		answer(helper, spectator, false, 2, true, true, false, 3);
		checkOptions(helper, CHECKPOINT, Options.DEFAULT);
		ServerPlayer player = playerAt(helper, CHECKPOINT.east(), GameType.ADVENTURE);
		check(helper, !player.mayBuild(), "the player in adventure mode may build");
		answer(helper, player, false, 2, true, true, false, 3);
		checkOptions(helper, CHECKPOINT, new Options(false, Restore.ALL, true, true, false, Trigger.ANY));
		leave(helper, player);
		helper.succeed();
	}

	/** An ordinal that names no value drops the whole answer. */
	@GameTest
	public void checkpointAnswerWithABadOrdinalIsIgnored(GameTestHelper helper) {
		place(helper, CHECKPOINT);
		ServerPlayer player = playerAt(helper, CHECKPOINT.east(), GameType.SURVIVAL);
		for (int bad : new int[] {-1, Restore.values().length}) {
			answer(helper, player, false, bad, true, true, false, 1);
		}
		for (int bad : new int[] {-1, Trigger.values().length}) {
			answer(helper, player, false, 1, true, true, false, bad);
		}
		checkOptions(helper, CHECKPOINT, Options.DEFAULT);
		leave(helper, player);
		helper.succeed();
	}

	/**
	 * A player on the block lights a lamp under the stone it stands on. The count already goes down in
	 * the tick of the last trigger, so the signal is there for 8 more ticks and gone on the 9th.
	 */
	@GameTest(maxTicks = 60)
	public void playerTriggerPowersALampUnderTheBlockAndLetsGo(GameTestHelper helper) {
		BlockPos checkpoint = CHECKPOINT.above();
		BlockPos lamp = checkpoint.below(2);
		helper.setBlock(lamp, Blocks.REDSTONE_LAMP);
		place(helper, checkpoint).setOptions(triggered(Trigger.PLAYERS));
		ServerPlayer player = playerAt(helper, checkpoint.above(), GameType.SURVIVAL);
		int[] after = {0};
		helper.startSequence()
				.thenExecuteAfter(3, () -> {
					helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, true);
					check(helper, signal(helper, checkpoint), "no signal with the player on it");
					leave(helper, player);
				})
				.thenExecuteFor(CheckpointRule.POWER_TICKS + 2, () -> {
					boolean expected = after[0] < CheckpointRule.POWER_TICKS - 1;
					check(helper, signal(helper, checkpoint) == expected, (expected ? "no signal " : "a signal ") + after[0] + " ticks after the last trigger");
					after[0]++;
				})
				.thenWaitUntil(() -> helper.assertBlockProperty(lamp, RedstoneLampBlock.LIT, false))
				.thenSucceed();
	}

	/** A pedestal and a radio are no creatures; a cow is. A radio counts for the trigger of any entity, a pedestal does not. */
	@GameTest(maxTicks = 100)
	public void livingTriggerIgnoresAPedestalAndARadio(GameTestHelper helper) {
		CheckpointBlockEntity checkpoint = place(helper, CHECKPOINT);
		checkpoint.setOptions(triggered(Trigger.LIVING));
		Vec3 over = Vec3.atBottomCenterOf(CHECKPOINT.above());
		Entity[] standing = {new GunPedestalEntity(PortalGunGear.PEDESTAL, helper.getLevel()) {
			/** It would drop at once: a checkpoint, no opaque block, does not hold a pedestal up. */
			@Override
			public void tick() {
			}
		}};
		standing[0].snapTo(helper.absoluteVec(over));
		helper.getLevel().addFreshEntity(standing[0]);
		helper.startSequence()
				.thenExecuteFor(4, () -> check(helper, standing[0].isAlive() && !signal(helper, CHECKPOINT), "a pedestal triggers it, or went"))
				.thenExecute(() -> checkpoint.setOptions(triggered(Trigger.ANY)))
				.thenExecuteFor(4, () -> check(helper, standing[0].isAlive() && !signal(helper, CHECKPOINT), "a pedestal triggers ANY, or went"))
				.thenExecute(() -> {
					standing[0].discard();
					standing[0] = helper.spawn(PortalGunCubes.TEST_RADIO, over);
					checkpoint.setOptions(triggered(Trigger.LIVING));
				})
				.thenExecuteFor(4, () -> check(helper, standing[0].isAlive() && !signal(helper, CHECKPOINT), "a radio triggers it, or went"))
				.thenExecute(() -> checkpoint.setOptions(triggered(Trigger.ANY)))
				.thenExecuteAfter(2, () -> {
					check(helper, signal(helper, CHECKPOINT), "a radio does not trigger ANY");
					standing[0].discard();
					checkpoint.setOptions(triggered(Trigger.LIVING));
				})
				.thenExecuteAfter(CheckpointRule.POWER_TICKS + 2, () -> {
					check(helper, !signal(helper, CHECKPOINT), "the signal stays");
					standing[0] = helper.spawnWithNoFreeWill(EntityTypes.COW, over);
				})
				.thenExecuteAfter(2, () -> check(helper, signal(helper, CHECKPOINT), "a cow does not trigger it"))
				.thenExecute(() -> standing[0].discard())
				.thenSucceed();
	}

	/** With the trigger off neither a player nor a cow gives a signal; nor does a player behind a block set on the checkpoint. */
	@GameTest(maxTicks = 40)
	public void triggerOffNeverPowers(GameTestHelper helper) {
		BlockPos covered = new BlockPos(6, 2, 6);
		place(helper, CHECKPOINT).setOptions(triggered(Trigger.OFF));
		place(helper, covered).setOptions(triggered(Trigger.ANY));
		helper.setBlock(covered.above(), Blocks.GLASS);
		ServerPlayer player = playerAt(helper, CHECKPOINT.above(), GameType.SURVIVAL);
		ServerPlayer above = playerAt(helper, covered.above(2), GameType.SURVIVAL);
		Entity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, Vec3.atBottomCenterOf(CHECKPOINT.above()));
		helper.startSequence()
				.thenExecuteFor(15, () -> check(helper, !signal(helper, CHECKPOINT) && !signal(helper, covered), "a signal"))
				.thenExecute(() -> {
					leave(helper, player);
					leave(helper, above);
					cow.discard();
				})
				.thenSucceed();
	}

	/** A player on the block for several ticks gets it once, with one message. A dead player gets nothing. */
	@GameTest(maxTicks = 40)
	public void steppingOnACheckpointSetsItOnce(GameTestHelper helper) {
		BlockPos other = new BlockPos(6, 2, 6);
		place(helper, CHECKPOINT);
		place(helper, other);
		ServerPlayer player = playerAt(helper, CHECKPOINT.above(), GameType.SURVIVAL);
		List<Packet<?>> sent = sentTo(helper, player);
		ServerPlayer dead = playerAt(helper, other.above(), GameType.SURVIVAL);
		dead.setHealth(0.0F);
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					checkCurrent(helper, player, CHECKPOINT);
					checkCurrent(helper, dead, null);
					long told = sent.stream().filter(packet -> packet instanceof ClientboundSystemChatPacket chat
							&& chat.content().getContents() instanceof TranslatableContents text
							&& text.getKey().equals("message.good-old-times.test_checkpoint.reached")).count();
					check(helper, told == 1, "told " + told + " times");
					leave(helper, player);
					leave(helper, dead);
				})
				.thenSucceed();
	}

	/** With the option off, standing on it sets nothing. */
	@GameTest(maxTicks = 40)
	public void disabledCheckpointSetsNothing(GameTestHelper helper) {
		place(helper, CHECKPOINT).setOptions(triggered(Trigger.OFF));
		ServerPlayer player = playerAt(helper, CHECKPOINT.above(), GameType.SURVIVAL);
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					checkCurrent(helper, player, null);
					leave(helper, player);
				})
				.thenSucceed();
	}

	/** The far end of a row of checkpoints is the one the player has; without the block between them it is another. */
	@GameTest
	public void aConnectedRowCountsAsTheSameCheckpoint(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, new BlockPos(1, 4, 1), GameType.SURVIVAL);
		for (Direction along : List.of(Direction.EAST, Direction.NORTH)) {
			BlockPos end = CHECKPOINT.relative(along, 2);
			for (int i = 0; i <= 2; i++) {
				place(helper, CHECKPOINT.relative(along, i));
			}
			set(helper, player, CHECKPOINT);
			set(helper, player, end);
			checkCurrent(helper, player, CHECKPOINT);
			helper.setBlock(CHECKPOINT.relative(along), Blocks.STONE);
			set(helper, player, end);
			checkCurrent(helper, player, end);
			Checkpoints.forget(player);
		}
		leave(helper, player);
		helper.succeed();
	}

	/** At the same height and aligned on neither axis it sets nothing, as in the original; one block higher it does. */
	@GameTest
	public void aCheckpointOffBothAxesAtTheSameHeightSetsNothing(GameTestHelper helper) {
		BlockPos off = CHECKPOINT.offset(2, 0, 1);
		place(helper, CHECKPOINT);
		place(helper, off);
		ServerPlayer player = playerAt(helper, new BlockPos(1, 4, 1), GameType.SURVIVAL);
		set(helper, player, CHECKPOINT);
		set(helper, player, off);
		checkCurrent(helper, player, CHECKPOINT);
		place(helper, off.above());
		set(helper, player, off.above());
		checkCurrent(helper, player, off.above());
		leave(helper, player);
		helper.succeed();
	}

	/** The player whose checkpoint breaks has none; one with another checkpoint keeps it. */
	@GameTest
	public void breakingTheCheckpointForgetsIt(GameTestHelper helper) {
		BlockPos other = CHECKPOINT.offset(2, 1, 2);
		place(helper, CHECKPOINT);
		place(helper, other);
		ServerPlayer first = playerAt(helper, new BlockPos(1, 4, 1), GameType.SURVIVAL);
		ServerPlayer second = playerAt(helper, new BlockPos(1, 4, 2), GameType.SURVIVAL);
		set(helper, first, CHECKPOINT);
		set(helper, second, other);
		helper.setBlock(CHECKPOINT, Blocks.AIR);
		checkCurrent(helper, first, null);
		checkCurrent(helper, second, other);
		leave(helper, first);
		leave(helper, second);
		helper.succeed();
	}

	/** With the inventory option, the place, the rotation and every slot come back; the health does not. */
	@GameTest
	public void restoreBringsBackPositionAndInventory(GameTestHelper helper) {
		for (Restore restore : List.of(Restore.INVENTORY, Restore.NONE)) {
			boolean inventory = restore == Restore.INVENTORY;
			place(helper, CHECKPOINT).setOptions(restoring(restore, false, false));
			BlockPos away = new BlockPos(1, 4, 1);
			ServerPlayer player = playerAt(helper, away, GameType.SURVIVAL);
			player.setYRot(37.0F);
			player.setXRot(-12.0F);
			player.getInventory().setItem(3, new ItemStack(Items.DIAMOND, 5));
			player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			set(helper, player, CHECKPOINT);
			player.getInventory().setItem(3, ItemStack.EMPTY);
			player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
			player.getInventory().setItem(5, new ItemStack(Items.DIRT));
			player.setYRot(0.0F);
			player.setHealth(7.0F);
			restore(helper, player, new PortalNetwork());
			Vec3 expected = helper.absoluteVec(Vec3.atBottomCenterOf(CHECKPOINT).add(0.0, 1.01, 0.0));
			check(helper, player.position().distanceTo(expected) < 1.0E-6, restore + " left the player at " + player.position());
			check(helper, player.getYRot() == 37.0F && player.getXRot() == -12.0F, "rotation " + player.getYRot() + ", " + player.getXRot());
			check(helper, player.getInventory().getItem(3).is(Items.DIAMOND) == inventory
					&& player.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET) == inventory
					&& player.getInventory().getItem(5).isEmpty() == inventory, restore + " left the inventory " + player.getInventory().getNonEquipmentItems());
			check(helper, !inventory || player.getInventory().getItem(3).getCount() == 5, "not 5 diamonds");
			check(helper, player.getHealth() == 7.0F, "health " + player.getHealth());
			leave(helper, player);
		}
		helper.succeed();
	}

	/** With the whole player restored, health, food, experience and effects are those of the moment it was set. */
	@GameTest
	public void restoreAllBringsBackHealthToo(GameTestHelper helper) {
		place(helper, CHECKPOINT).setOptions(restoring(Restore.ALL, false, false));
		ServerPlayer player = playerAt(helper, new BlockPos(1, 4, 1), GameType.SURVIVAL);
		player.setHealth(13.0F);
		player.getFoodData().setFoodLevel(11);
		player.getFoodData().setSaturation(2.5F);
		player.giveExperiencePoints(40);
		int level = player.experienceLevel;
		float progress = player.experienceProgress;
		player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0));
		player.getInventory().setItem(0, new ItemStack(Items.DIAMOND));
		set(helper, player, CHECKPOINT);
		player.setHealth(20.0F);
		player.getFoodData().setFoodLevel(20);
		player.getFoodData().setSaturation(5.0F);
		player.giveExperiencePoints(-40);
		player.removeAllEffects();
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 600, 0));
		player.getInventory().clearContent();
		restore(helper, player, new PortalNetwork());
		check(helper, player.getHealth() == 13.0F, "health " + player.getHealth());
		check(helper, player.getFoodData().getFoodLevel() == 11 && player.getFoodData().getSaturationLevel() == 2.5F,
				"food " + player.getFoodData().getFoodLevel() + ", " + player.getFoodData().getSaturationLevel());
		check(helper, level > 0 && player.experienceLevel == level && player.experienceProgress == progress && player.totalExperience == 40,
				"experience " + player.experienceLevel + ", " + player.experienceProgress + ", " + player.totalExperience);
		check(helper, player.hasEffect(MobEffects.NIGHT_VISION) && !player.hasEffect(MobEffects.POISON), "effects " + player.getActiveEffects());
		check(helper, player.getInventory().getItem(0).is(Items.DIAMOND), "no diamond");
		leave(helper, player);
		helper.succeed();
	}

	/**
	 * The portal and the devices of the moment it was set come back, the same ones by UUID, and those
	 * made later go. The test has a network of its own and stores only what is inside it.
	 */
	@GameTest
	public void restorePutsPortalsAndDevicesBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ChannelKey key = new ChannelKey(PortalChannel.SELF, "restorePutsPortalsAndDevicesBack");
		PortalNetwork network = new PortalNetwork();
		for (int y = 1; y <= 2; y++) {
			helper.setBlock(new BlockPos(1, y, 7), Blocks.STONE);
			helper.setBlock(new BlockPos(4, y, 7), Blocks.STONE);
		}
		check(helper, network.open(level, key, PortalColour.BLUE, helper.absolutePos(new BlockPos(1, 2, 7)), Direction.NORTH, 0.0F).isPresent(),
				"blue did not open");
		place(helper, CHECKPOINT).setOptions(restoring(Restore.NONE, true, true));
		List<Entity> before = List.of(
				CubeEntity.place(level, helper.absolutePos(new BlockPos(1, 2, 1)), CubeRule.Kind.FRIENDLY, 0.0F),
				helper.spawn(PortalGunTurrets.TEST_TURRET, new BlockPos(3, 2, 1)),
				helper.spawn(PortalGunCubes.TEST_RADIO, new BlockPos(5, 2, 1)),
				helper.spawn(PortalGunGear.PEDESTAL, new BlockPos(5, 2, 5)),
				PelletEntity.launch(level, helper.absolutePos(new BlockPos(1, 4, 4)), Direction.EAST, null));
		ServerPlayer player = playerAt(helper, new BlockPos(6, 5, 6), GameType.SURVIVAL);
		Checkpoints.set(player, helper.absolutePos(CHECKPOINT), scope(helper, network));
		Set<UUID> stored = ids(before);

		network.closeKey(level, key);
		check(helper, network.open(level, key, PortalColour.ORANGE, helper.absolutePos(new BlockPos(4, 2, 7)), Direction.NORTH, 0.0F).isPresent(),
				"orange did not open");
		before.get(0).discard();
		before.get(1).setPos(before.get(1).position().add(1.0, 1.0, 0.0));
		Entity later = CubeEntity.place(level, helper.absolutePos(new BlockPos(6, 2, 3)), CubeRule.Kind.WEIGHT, 0.0F);

		restore(helper, player, network);
		check(helper, network.mask(key) == 1, "portals open: " + network.mask(key));
		check(helper, later.isRemoved(), "a cube made later stayed");
		List<Entity> after = devices(helper);
		check(helper, after.size() == stored.size() && ids(after).equals(stored), "devices " + after);
		for (Entity old : before) {
			Entity now = after.stream().filter(entity -> entity.getUUID().equals(old.getUUID())).findFirst().orElseThrow();
			check(helper, now != old && now.getType() == old.getType(), old + " came back as " + now);
		}
		CubeEntity cube = (CubeEntity) after.stream().filter(CubeEntity.class::isInstance).findFirst().orElseThrow();
		check(helper, cube.kind() == CubeRule.Kind.FRIENDLY, "the cube is " + cube.kind());
		Entity turret = after.stream().filter(TurretEntity.class::isInstance).findFirst().orElseThrow();
		check(helper, turret.position().distanceTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(3, 2, 1)))) < 1.0E-6, "the turret is at " + turret.position());
		network.closeKey(level, key);
		after.forEach(Entity::discard);
		leave(helper, player);
		helper.succeed();
	}

	/** Five devices taken away and made again leave no item. */
	@GameTest(maxTicks = 40)
	public void restoreLeavesNoItemOfTheRemovedDevices(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (BlockPos floor : List.of(new BlockPos(1, 1, 1), new BlockPos(3, 1, 1), new BlockPos(5, 1, 1), new BlockPos(5, 1, 5))) {
			helper.setBlock(floor, Blocks.STONE);
		}
		place(helper, CHECKPOINT).setOptions(restoring(Restore.NONE, false, true));
		CubeEntity.place(level, helper.absolutePos(new BlockPos(1, 2, 1)), CubeRule.Kind.WEIGHT, 0.0F);
		helper.spawn(PortalGunTurrets.TEST_TURRET, new BlockPos(3, 2, 1));
		helper.spawn(PortalGunCubes.TEST_RADIO, new BlockPos(5, 2, 1));
		helper.spawn(PortalGunGear.PEDESTAL, new BlockPos(5, 2, 5));
		PelletEntity.launch(level, helper.absolutePos(new BlockPos(1, 4, 4)), Direction.EAST, null);
		ServerPlayer player = playerAt(helper, new BlockPos(6, 5, 6), GameType.SURVIVAL);
		set(helper, player, CHECKPOINT);
		restore(helper, player, new PortalNetwork());
		helper.startSequence()
				.thenExecuteAfter(3, () -> {
					List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, helper.getBounds());
					check(helper, items.isEmpty(), "items " + items);
					check(helper, devices(helper).size() == 5, "devices " + devices(helper));
					devices(helper).forEach(Entity::discard);
					leave(helper, player);
				})
				.thenSucceed();
	}

	/** A vent with one cube stored and one released still has those two after the restore: none is doubled. */
	@GameTest(maxTicks = 120)
	public void restoredVentCubesAreAdoptedAndNotDoubled(GameTestHelper helper) {
		BlockPos vent = new BlockPos(6, 5, 2);
		for (BlockPos floor : BlockPos.betweenClosed(5, 1, 1, 7, 1, 3)) {
			helper.setBlock(floor, Blocks.STONE);
		}
		helper.setBlock(vent.above(), Blocks.STONE);
		helper.setBlock(vent, PortalGunCubes.CUBE_VENT);
		place(helper, CHECKPOINT).setOptions(restoring(Restore.NONE, false, true));
		ServerPlayer player = playerAt(helper, new BlockPos(1, 4, 1), GameType.SURVIVAL);
		List<UUID> cubes = new ArrayList<>();
		helper.startSequence()
				.thenExecuteAfter(5, () -> helper.setBlock(vent.east(), Blocks.REDSTONE_BLOCK))
				.thenExecuteAfter(60, () -> {
					List<Entity> made = devices(helper);
					check(helper, made.size() == 2 && made.stream().filter(cube -> ((CubeEntity) cube).isStored()).count() == 1, "the vent made " + made);
					cubes.addAll(ids(made));
					set(helper, player, CHECKPOINT);
					restore(helper, player, new PortalNetwork());
				})
				.thenExecuteAfter(5, () -> {
					List<Entity> now = devices(helper);
					check(helper, now.size() == 2 && ids(now).equals(Set.copyOf(cubes)), "after the restore " + now + ", not " + cubes);
					check(helper, now.stream().filter(cube -> ((CubeEntity) cube).isStored()).count() == 1, "not one of them is in the vent");
					leave(helper, player);
				})
				.thenSucceed();
	}

	/**
	 * The drops of a player who dies through the game's own path go when the inventory comes back, and
	 * stay when only the place does or when the block is gone. What another player threw, an old item
	 * and one that can be picked up soon stay.
	 */
	@GameTest
	public void deathDropsAreRemovedOnlyWhenTheInventoryComesBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos body = new BlockPos(5, 3, 5);
		for (Restore restore : Restore.values()) {
			place(helper, CHECKPOINT).setOptions(restoring(restore, false, false));
			check(helper, dropsOfADeath(helper, body, true) == (restore == Restore.NONE ? 3 : 0), "wrong drops left with " + restore);
		}
		place(helper, CHECKPOINT).setOptions(restoring(Restore.ALL, false, false));
		check(helper, dropsOfADeath(helper, body, false) == 3, "the drops of a player with no checkpoint went");

		ServerPlayer thrower = playerAt(helper, body.west(), GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(Vec3.atCenterOf(body));
		ItemEntity tossed = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.EMERALD), 0.0, 0.0, 0.0);
		tossed.setThrower(thrower);
		tossed.setPickUpDelay(40);
		ItemEntity soon = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.EMERALD), 0.0, 0.0, 0.0);
		soon.setPickUpDelay(20);
		ItemEntity far = new ItemEntity(level, at.x, at.y + 5.0, at.z, new ItemStack(Items.EMERALD), 0.0, 0.0, 0.0);
		far.setPickUpDelay(40);
		List.of(tossed, soon, far).forEach(level::addFreshEntity);
		check(helper, dropsOfADeath(helper, body, true) == 0, "the drops stayed beside the toss");
		check(helper, !tossed.isRemoved(), "what another player threw went");
		check(helper, !soon.isRemoved() && !far.isRemoved(), "an item that is no death drop went");
		List.of(tossed, soon, far).forEach(Entity::discard);
		leave(helper, thrower);
		helper.succeed();
	}

	/** Kills a player who carries 3 diamonds in {@code body}, with the checkpoint or none; says how many diamonds lie there, and takes them. */
	private static int dropsOfADeath(GameTestHelper helper, BlockPos body, boolean withCheckpoint) {
		ServerPlayer player = playerAt(helper, body, GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
		if (withCheckpoint) {
			set(helper, player, CHECKPOINT);
		}
		kill(helper, player);
		check(helper, player.getInventory().getItem(0).isEmpty(), "the player died with the diamonds");
		leave(helper, player);
		return takeItems(helper, Items.DIAMOND);
	}

	/** The checkpoint broken while the player is dead: the drops lie again where they were, and the respawn adds none. */
	@GameTest
	public void heldDropsComeBackWhenTheBlockIsBroken(GameTestHelper helper) {
		ServerPlayer player = deadWithHeldDrops(helper);
		helper.setBlock(CHECKPOINT, Blocks.AIR);
		checkGivenBack(helper);
		Checkpoints.onRespawn(player, false);
		checkNothingHeld(helper);
		check(helper, player.getInventory().isEmpty(), "the inventory came back too");
		leave(helper, player);
		helper.succeed();
	}

	/**
	 * The player leaves from the death screen, which the network thread tells: the checkpoint is gone at
	 * once, and the drops come back on the server thread, once.
	 */
	@GameTest
	public void heldDropsComeBackWhenThePlayerLeaves(GameTestHelper helper) {
		ServerPlayer player = deadWithHeldDrops(helper);
		disconnectOffTheServerThread(helper, player);
		checkCurrent(helper, player, null);
		check(helper, takeItems(helper, Items.DIAMOND) == 0 && takeItems(helper, Items.EMERALD) == 0, "the drops came on the network thread");
		helper.runAfterDelay(2, () -> {
			checkGivenBack(helper);
			checkNothingHeld(helper);
			leave(helper, player);
			helper.succeed();
		});
	}

	/**
	 * The server stops before the drops of a player who left are back: it gives them back itself, and
	 * what the disconnection left to do adds none.
	 */
	@GameTest
	public void aStopBeforeTheDisconnectionIsDoneGivesTheDropsBackOnce(GameTestHelper helper) {
		ServerPlayer player = deadWithHeldDrops(helper);
		disconnectOffTheServerThread(helper, player);
		Checkpoints.giveBackAll(helper.getLevel().getServer());
		checkGivenBack(helper);
		helper.runAfterDelay(2, () -> {
			check(helper, takeItems(helper, Items.DIAMOND) == 0 && takeItems(helper, Items.EMERALD) == 0, "the drops came twice");
			leave(helper, player);
			helper.succeed();
		});
	}

	/**
	 * A player back before the disconnection is done respawns, which gives the drops back, and reaches the
	 * checkpoint: it stays theirs, and no drop comes twice.
	 */
	@GameTest
	public void aQuickReturnKeepsTheNewCheckpoint(GameTestHelper helper) {
		ServerPlayer player = deadWithHeldDrops(helper);
		disconnectOffTheServerThread(helper, player);
		Checkpoints.onRespawn(player, false);
		checkGivenBack(helper);
		// Alive again, with the same UUID, which is all a checkpoint knows of a player.
		player.setHealth(20.0F);
		player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
		player.getInventory().setItem(9, new ItemStack(Items.EMERALD, 4));
		set(helper, player, CHECKPOINT);
		helper.runAfterDelay(2, () -> {
			checkCurrent(helper, player, CHECKPOINT);
			Checkpoints.forget(player);
			checkNothingHeld(helper);
			leave(helper, player);
			helper.succeed();
		});
	}

	/** Tells {@link Checkpoints} that {@code player} left as the network does, from another thread, and waits for that call only. */
	private static void disconnectOffTheServerThread(GameTestHelper helper, ServerPlayer player) {
		MinecraftServer server = helper.getLevel().getServer();
		Thread network = new Thread(() -> Checkpoints.onDisconnect(server, player.getUUID()), "a disconnection");
		network.start();
		try {
			network.join();
		} catch (InterruptedException e) {
			throw new IllegalStateException(e);
		}
	}

	/** The server stops while the player is dead: every stack is back in the world, once. */
	@GameTest
	public void heldDropsComeBackWhenTheServerStops(GameTestHelper helper) {
		ServerPlayer player = deadWithHeldDrops(helper);
		Checkpoints.giveBackAll(helper.getLevel().getServer());
		checkGivenBack(helper);
		checkNothingHeld(helper);
		Checkpoints.forget(player);
		leave(helper, player);
		helper.succeed();
	}

	/** The player changes level with the drops still held: they come back, once. */
	@GameTest
	public void heldDropsComeBackWhenThePlayerChangesLevel(GameTestHelper helper) {
		ServerPlayer player = deadWithHeldDrops(helper);
		Checkpoints.onLevelChange(player, helper.getLevel(), helper.getLevel());
		checkCurrent(helper, player, null);
		checkGivenBack(helper);
		checkNothingHeld(helper);
		leave(helper, player);
		helper.succeed();
	}

	/** The player respawns in another dimension than the checkpoint's: the drops come back where the death was. */
	@GameTest
	public void heldDropsComeBackAfterARespawnInAnotherDimension(GameTestHelper helper) {
		ServerPlayer player = deadWithHeldDrops(helper);
		ServerLevel nether = Objects.requireNonNull(helper.getLevel().getServer().getLevel(Level.NETHER));
		player.setServerLevel(nether);
		Checkpoints.onRespawn(player, false);
		player.setServerLevel(helper.getLevel());
		checkGivenBack(helper);
		checkNothingHeld(helper);
		Checkpoints.forget(player);
		leave(helper, player);
		helper.succeed();
	}

	/** The inventory came back with the player, so its drops never do. */
	@GameTest
	public void restoredInventoryLeavesNothingHeld(GameTestHelper helper) {
		ServerPlayer player = deadWithHeldDrops(helper);
		restore(helper, player, new PortalNetwork());
		check(helper, player.getInventory().getItem(0).is(Items.DIAMOND) && player.getInventory().getItem(9).is(Items.EMERALD),
				"the inventory did not come back");
		checkNothingHeld(helper);
		Checkpoints.forget(player);
		checkNothingHeld(helper);
		leave(helper, player);
		helper.succeed();
	}

	/** A checkpoint that restores only the place takes no drop at the death, so none is held or lost by the respawn. */
	@GameTest
	public void aDeathWithoutTheInventoryOptionHoldsNothing(GameTestHelper helper) {
		place(helper, CHECKPOINT).setOptions(restoring(Restore.NONE, false, false));
		ServerPlayer player = deadWithDrops(helper);
		check(helper, takeItems(helper, Items.DIAMOND) == 3 && takeItems(helper, Items.EMERALD) == 4, "the death took the drops");
		checkNothingHeld(helper);
		restore(helper, player, new PortalNetwork());
		checkNothingHeld(helper);
		leave(helper, player);
		helper.succeed();
	}

	/** A player who died over a checkpoint that restores the inventory; none of the drops is in the world. */
	private static ServerPlayer deadWithHeldDrops(GameTestHelper helper) {
		place(helper, CHECKPOINT).setOptions(restoring(Restore.INVENTORY, false, false));
		ServerPlayer player = deadWithDrops(helper);
		check(helper, takeItems(helper, Items.DIAMOND) == 0 && takeItems(helper, Items.EMERALD) == 0, "the death left its drops");
		return player;
	}

	/** Kills a player who has the checkpoint and carries 3 diamonds and 4 emeralds. */
	private static ServerPlayer deadWithDrops(GameTestHelper helper) {
		ServerPlayer player = playerAt(helper, new BlockPos(5, 3, 5), GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
		player.getInventory().setItem(9, new ItemStack(Items.EMERALD, 4));
		set(helper, player, CHECKPOINT);
		kill(helper, player);
		check(helper, !player.isAlive() && player.getInventory().isEmpty(), "the player did not die, or kept the items");
		return player;
	}

	/** The two stacks of {@link #deadWithDrops} lie by the body, one entity each, free for anybody; takes them. */
	private static void checkGivenBack(GameTestHelper helper) {
		Vec3 body = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(5, 3, 5)));
		AABB around = new AABB(body, body).inflate(3.0);
		List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, around,
				item -> item.getItem().is(Items.DIAMOND) || item.getItem().is(Items.EMERALD));
		check(helper, items.size() == 2 && items.stream().allMatch(item -> item.getOwner() == null && item.hasPickUpDelay()), "back came " + items);
		int diamonds = takeItems(helper, Items.DIAMOND);
		int emeralds = takeItems(helper, Items.EMERALD);
		check(helper, diamonds == 3 && emeralds == 4, "back came " + diamonds + " diamonds and " + emeralds + " emeralds");
	}

	/** What the stop of the server would give back adds nothing to this test. */
	private static void checkNothingHeld(GameTestHelper helper) {
		Checkpoints.giveBackAll(helper.getLevel().getServer());
		int diamonds = takeItems(helper, Items.DIAMOND);
		int emeralds = takeItems(helper, Items.EMERALD);
		check(helper, diamonds == 0 && emeralds == 0, diamonds + " diamonds and " + emeralds + " emeralds were still held");
	}

	/** Two players die in the same tick side by side; only the one whose checkpoint restores loses the drops. */
	@GameTest
	public void anotherPlayersDeathDropsStay(GameTestHelper helper) {
		place(helper, CHECKPOINT).setOptions(restoring(Restore.ALL, false, false));
		for (boolean withCheckpointFirst : new boolean[] {true, false}) {
			ServerPlayer saved = playerAt(helper, new BlockPos(5, 3, 5), GameType.SURVIVAL);
			ServerPlayer other = playerAt(helper, new BlockPos(6, 3, 5), GameType.SURVIVAL);
			saved.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
			other.getInventory().setItem(0, new ItemStack(Items.EMERALD, 4));
			set(helper, saved, CHECKPOINT);
			if (withCheckpointFirst) {
				kill(helper, saved);
				kill(helper, other);
			} else {
				kill(helper, other);
				kill(helper, saved);
			}
			check(helper, !saved.isAlive() && !other.isAlive(), "a player did not die");
			leave(helper, saved);
			leave(helper, other);
			int diamonds = takeItems(helper, Items.DIAMOND);
			int emeralds = takeItems(helper, Items.EMERALD);
			check(helper, diamonds == 0 && emeralds == 4, diamonds + " diamonds and " + emeralds + " emeralds left");
		}
		helper.succeed();
	}

	/**
	 * A death a totem stopped leaves its start behind until the tick ends; in the next tick the player's
	 * real death removes its own drops and not the items that came while the first was going on.
	 */
	@GameTest(maxTicks = 20)
	public void aDeathATotemStoppedRemovesNothingLater(GameTestHelper helper) {
		place(helper, CHECKPOINT).setOptions(restoring(Restore.ALL, false, false));
		ServerLevel level = helper.getLevel();
		ServerPlayer player = playerAt(helper, new BlockPos(5, 3, 5), GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
		set(helper, player, CHECKPOINT);
		loaded(player);
		player.hurtServer(level, level.damageSources().generic(), 1000.0F);
		check(helper, player.isAlive(), "the totem did not save the player");
		Vec3 at = player.position();
		ItemEntity emerald = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.EMERALD, 4), 0.0, 0.0, 0.0);
		emerald.setPickUpDelay(40);
		level.addFreshEntity(emerald);
		helper.startSequence()
				.thenExecuteAfter(1, () -> {
					player.kill(level);
					check(helper, !player.isAlive(), "the player did not die");
					leave(helper, player);
					int diamonds = takeItems(helper, Items.DIAMOND);
					int emeralds = takeItems(helper, Items.EMERALD);
					check(helper, diamonds == 0 && emeralds == 4, diamonds + " diamonds and " + emeralds + " emeralds left");
				})
				.thenSucceed();
	}

	/** A death that did not come through damage is not known to have drops: they all stay. */
	@GameTest
	public void aDeathWithoutDamageRemovesNothing(GameTestHelper helper) {
		place(helper, CHECKPOINT).setOptions(restoring(Restore.ALL, false, false));
		ServerPlayer player = playerAt(helper, new BlockPos(5, 3, 5), GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
		set(helper, player, CHECKPOINT);
		player.setHealth(0.0F);
		player.die(helper.getLevel().damageSources().genericKill());
		leave(helper, player);
		check(helper, takeItems(helper, Items.DIAMOND) == 3, "the drops went");
		helper.succeed();
	}

	/** While set, the death of the first player kills the second inside it. Server thread only. */
	private static ServerPlayer @Nullable [] nested;
	private static boolean nestingHeard;

	/** A player who dies inside another's death keeps their own drops apart: each death removes only its own. */
	@GameTest
	public void aDeathInsideAnotherKeepsItsOwnDrops(GameTestHelper helper) {
		if (!nestingHeard) {
			nestingHeard = true;
			// Heard after the checkpoint's own listener, which was registered when the mod started.
			ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
				ServerPlayer[] pair = nested;
				if (pair != null && entity == pair[0]) {
					nested = null;
					kill(pair[1].level(), pair[1]);
				}
				return true;
			});
		}
		place(helper, CHECKPOINT).setOptions(restoring(Restore.ALL, false, false));
		for (boolean outerSaved : new boolean[] {true, false}) {
			ServerPlayer outer = playerAt(helper, new BlockPos(5, 3, 5), GameType.SURVIVAL);
			ServerPlayer inner = playerAt(helper, new BlockPos(6, 3, 5), GameType.SURVIVAL);
			ServerPlayer saved = outerSaved ? outer : inner;
			(outerSaved ? outer : inner).getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
			(outerSaved ? inner : outer).getInventory().setItem(0, new ItemStack(Items.EMERALD, 4));
			set(helper, saved, CHECKPOINT);
			nested = new ServerPlayer[] {outer, inner};
			kill(helper, outer);
			check(helper, nested == null && !outer.isAlive() && !inner.isAlive(), "the deaths did not nest");
			leave(helper, outer);
			leave(helper, inner);
			int diamonds = takeItems(helper, Items.DIAMOND);
			int emeralds = takeItems(helper, Items.EMERALD);
			check(helper, diamonds == 0 && emeralds == 4, "outer saved " + outerSaved + ": " + diamonds + " diamonds and " + emeralds + " emeralds left");
		}
		helper.succeed();
	}

	/** Kills {@code player} through damage, the way the game does. */
	private static void kill(GameTestHelper helper, ServerPlayer player) {
		kill(helper.getLevel(), player);
	}

	private static void kill(ServerLevel level, ServerPlayer player) {
		loaded(player);
		player.kill(level);
	}

	/** A mock player's client never says it loaded, and until then no damage reaches the player. */
	private static void loaded(ServerPlayer player) {
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
	}

	/** A respawn after a death brings the player back; one from the End forgets the checkpoint. */
	@GameTest
	public void respawnRestoresAfterADeathAndForgetsAfterTheEnd(GameTestHelper helper) {
		place(helper, CHECKPOINT).setOptions(restoring(Restore.INVENTORY, false, false));
		Vec3 back = helper.absoluteVec(Vec3.atBottomCenterOf(CHECKPOINT).add(0.0, 1.01, 0.0));
		for (boolean alive : new boolean[] {false, true}) {
			ServerPlayer player = playerAt(helper, new BlockPos(1, 4, 1), GameType.SURVIVAL);
			player.getInventory().setItem(0, new ItemStack(Items.DIAMOND));
			set(helper, player, CHECKPOINT);
			player.getInventory().clearContent();
			Vec3 before = player.position();
			Checkpoints.onRespawn(player, alive);
			if (alive) {
				checkCurrent(helper, player, null);
				check(helper, player.position().equals(before) && player.getInventory().isEmpty(), "back from the End, it was restored");
			} else {
				checkCurrent(helper, player, CHECKPOINT);
				check(helper, player.position().distanceTo(back) < 1.0E-6 && player.getInventory().getItem(0).is(Items.DIAMOND),
						"after a death, not restored: " + player.position());
			}
			leave(helper, player);
		}
		helper.succeed();
	}

	/** The block broken between the death and the respawn: the player stays where they respawn, with nothing given. */
	@GameTest
	public void aCheckpointBrokenBeforeTheRespawnGivesNothing(GameTestHelper helper) {
		place(helper, CHECKPOINT).setOptions(restoring(Restore.ALL, false, false));
		ServerPlayer player = playerAt(helper, new BlockPos(1, 4, 1), GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.DIAMOND));
		set(helper, player, CHECKPOINT);
		player.getInventory().clearContent();
		helper.setBlock(CHECKPOINT, Blocks.AIR);
		takeItems(helper);
		Vec3 before = player.position();
		Checkpoints.onRespawn(player, false);
		check(helper, player.position().equals(before) && player.getInventory().isEmpty(), "it was restored");
		checkCurrent(helper, player, null);
		leave(helper, player);
		helper.succeed();
	}

	/** The game's scope is the dimension's own portals and every device. */
	@GameTest
	public void theWholeScopeIsTheDimension(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Checkpoints.Scope whole = Checkpoints.Scope.whole(level);
		check(helper, whole.network() == PortalNetwork.of(level), "another network");
		Entity cube = CubeEntity.place(level, helper.absolutePos(new BlockPos(1, 2, 1)), CubeRule.Kind.WEIGHT, 0.0F);
		check(helper, whole.devices().test(cube), "a cube is left out");
		cube.discard();
		helper.succeed();
	}

	/** After a change of dimension a restore moves and gives nothing. */
	@GameTest
	public void changingDimensionForgetsTheCheckpoint(GameTestHelper helper) {
		place(helper, CHECKPOINT).setOptions(restoring(Restore.ALL, false, false));
		ServerPlayer player = playerAt(helper, new BlockPos(1, 4, 1), GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.DIAMOND));
		set(helper, player, CHECKPOINT);
		checkCurrent(helper, player, CHECKPOINT);
		Checkpoints.onLevelChange(player, helper.getLevel(), helper.getLevel());
		checkCurrent(helper, player, null);
		player.getInventory().clearContent();
		Vec3 before = player.position();
		restore(helper, player, new PortalNetwork());
		check(helper, player.position().equals(before) && player.getInventory().isEmpty(), "it was restored");
		leave(helper, player);
		helper.succeed();
	}

	private static void restore(GameTestHelper helper, ServerPlayer player, PortalNetwork network) {
		Checkpoints.restore(player, scope(helper, network));
	}

	private static Options restoring(Restore restore, boolean portals, boolean devices) {
		return new Options(true, restore, portals, devices, false, Trigger.OFF);
	}

	/** The cubes, turrets, radios, pedestals and pellets inside this test. */
	private static List<Entity> devices(GameTestHelper helper) {
		return helper.getLevel().getEntities((Entity) null, helper.getBounds(), entity -> entity instanceof CubeEntity
				|| entity instanceof TurretEntity || entity instanceof RadioEntity || entity instanceof GunPedestalEntity
				|| entity instanceof PelletEntity);
	}

	private static Set<UUID> ids(List<Entity> entities) {
		return entities.stream().map(Entity::getUUID).collect(Collectors.toSet());
	}

	/** {@code player} steps on the checkpoint at {@code cell}; only what is in this test is stored. */
	private static void set(GameTestHelper helper, ServerPlayer player, BlockPos cell) {
		Checkpoints.set(player, helper.absolutePos(cell), scope(helper, new PortalNetwork()));
	}

	/** Only the portals of {@code network} and the devices inside this test: others run beside it. */
	private static Checkpoints.Scope scope(GameTestHelper helper, PortalNetwork network) {
		AABB bounds = helper.getBounds();
		return new Checkpoints.Scope(network, device -> bounds.contains(device.position()));
	}

	private static void checkCurrent(GameTestHelper helper, ServerPlayer player, @Nullable BlockPos cell) {
		BlockPos current = Checkpoints.current(player);
		BlockPos expected = cell == null ? null : helper.absolutePos(cell);
		check(helper, Objects.equals(current, expected), "the player's checkpoint is " + current + ", not " + expected);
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

			@Override
			public void send(Packet<?> packet, @Nullable ChannelFutureListener listener) {
				sent.add(packet);
			}
		};
		return sent;
	}

	private static Options triggered(Trigger trigger) {
		return new Options(false, Restore.NONE, false, false, false, trigger);
	}

	/** Whether the checkpoint at {@code cell} powers the block under it, and that block its neighbours. */
	private static boolean signal(GameTestHelper helper, BlockPos cell) {
		return helper.getLevel().hasNeighborSignal(helper.absolutePos(cell.below(2)));
	}

	private static void answer(GameTestHelper helper, ServerPlayer player, boolean enabled, int restore, boolean portals, boolean devices,
			boolean message, int trigger) {
		CheckpointBlockEntity.answer(new FixturePayloads.CheckpointSet(helper.absolutePos(CHECKPOINT), enabled, restore, portals, devices,
				message, trigger), new ServerPlayNetworking.Context() {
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

	/** A checkpoint at {@code cell} on stone, with the default options. */
	private static CheckpointBlockEntity place(GameTestHelper helper, BlockPos cell) {
		helper.setBlock(cell.below(), Blocks.STONE);
		helper.setBlock(cell, PortalGunFixtures.TEST_CHECKPOINT);
		return helper.getBlockEntity(cell, CheckpointBlockEntity.class);
	}

	private static void checkOptions(GameTestHelper helper, BlockPos cell, Options expected) {
		Options options = helper.getBlockEntity(cell, CheckpointBlockEntity.class).options();
		check(helper, options.equals(expected), cell + " has " + options + ", not " + expected);
	}

	/** A player in the level, standing in {@code cell}. */
	private static ServerPlayer playerAt(GameTestHelper helper, BlockPos cell, GameType mode) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(mode);
		player.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(cell)));
		return player;
	}

	private static void leave(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	/** Takes the checkpoint items lying in the test away and says how many there were. */
	private static int takeItems(GameTestHelper helper) {
		return takeItems(helper, PortalGunFixtures.TEST_CHECKPOINT_ITEM);
	}

	private static int takeItems(GameTestHelper helper, Item item) {
		int count = 0;
		for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds(), found -> found.getItem().is(item))) {
			count += entity.getItem().getCount();
			entity.discard();
		}
		return count;
	}

	/** A use of a checkpoint item on {@code face} of the block at {@code clicked}. */
	private static void use(GameTestHelper helper, Player player, BlockPos clicked, Direction face) {
		BlockPos pos = helper.absolutePos(clicked);
		ItemStack stack = new ItemStack(PortalGunFixtures.TEST_CHECKPOINT_ITEM);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false)));
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
