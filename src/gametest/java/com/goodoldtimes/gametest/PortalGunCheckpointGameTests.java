package com.goodoldtimes.gametest;

import java.util.List;

import com.goodoldtimes.portalgun.CheckpointBlockEntity;
import com.goodoldtimes.portalgun.FixturePayloads;
import com.goodoldtimes.portalgun.GunPedestalEntity;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunCubes;
import com.goodoldtimes.portalgun.PortalGunFixtures;
import com.goodoldtimes.portalgun.PortalGunGear;
import com.goodoldtimes.portalgun.PortalNetwork;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.CheckpointRule;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Options;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Restore;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Trigger;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.storage.TagValueInput;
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
