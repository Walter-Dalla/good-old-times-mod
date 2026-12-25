package com.goodoldtimes.gametest;

import java.util.List;
import java.util.UUID;

import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Nova;
import com.goodoldtimes.ee2.LootBallEntity;
import com.goodoldtimes.ee2.NovaBlock;
import com.goodoldtimes.ee2.NovaBlockEntity;
import com.goodoldtimes.ee2.NovaLevel;
import com.goodoldtimes.ee2.NovaPrimedEntity;
import com.goodoldtimes.ee2.nova.BlastBinding;
import com.goodoldtimes.ee2.nova.BlastRule;
import com.goodoldtimes.ee2.nova.BlastRule.Hit;
import com.goodoldtimes.ee2.nova.BlastRule.Point;
import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the novas of Equivalent Exchange 2. */
public class Ee2NovaGameTests {
	private static final BlockPos SPOT = new BlockPos(3, 2, 3);

	/** EntityNovaPrimed.java:11 and EntityCataclysmPrimed.java:11 with TileNovaCatalyst.java:264: 30 to 89 and 40 to 119 ticks. */
	@GameTest
	public void theFuseStaysWithinItsBounds(GameTestHelper helper) {
		helper.setBlock(SPOT.below(), Blocks.REDSTONE_BLOCK);
		for (int i = 0; i < 20; i++) {
			for (NovaLevel nova : NovaLevel.values()) {
				helper.setBlock(SPOT, Ee2Nova.block(nova));
				helper.assertBlockPresent(Blocks.AIR, SPOT);
				NovaPrimedEntity lit = onlyLit(helper);
				int least = nova == NovaLevel.CATALYST ? 30 : 40;
				int most = nova == NovaLevel.CATALYST ? 89 : 119;
				check(helper, lit.nova() == nova, "lit as " + lit.nova());
				check(helper, lit.getFuse() >= least && lit.getFuse() <= most, nova + " with a fuse of " + lit.getFuse());
				lit.discard();
			}
		}
		helper.succeed();
	}

	/** Beside stone a lever powers, a change of a plain neighbour does not light it; a notice from the lever does, and so does a new source. */
	@GameTest
	public void onlyASourceOfRedstoneLightsIt(GameTestHelper helper) {
		helper.setBlock(SPOT, Ee2Nova.NOVA_CATALYST);
		helper.setBlock(SPOT.east(), Blocks.STONE);
		BlockPos lever = helper.absolutePos(SPOT.east(2));
		helper.getLevel().setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL)
				.setValue(LeverBlock.FACING, helper.getAbsoluteDirection(Direction.EAST)).setValue(LeverBlock.POWERED, true), Block.UPDATE_CLIENTS);
		check(helper, helper.getLevel().hasNeighborSignal(helper.absolutePos(SPOT)), "the scene has no signal");
		helper.setBlock(SPOT.above(), Blocks.STONE);
		helper.assertBlockPresent(Ee2Nova.NOVA_CATALYST, SPOT);
		helper.getLevel().updateNeighborsAt(lever.relative(helper.getAbsoluteDirection(Direction.WEST)), Blocks.LEVER);
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		onlyLit(helper).discard();

		helper.getLevel().setBlock(lever, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		helper.setBlock(SPOT, Ee2Nova.NOVA_CATALYST);
		helper.setBlock(SPOT.west(), Blocks.REDSTONE_BLOCK);
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		onlyLit(helper).discard();
		helper.succeed();
	}

	@GameTest
	public void fireBesideItLightsIt(GameTestHelper helper) {
		List<BlockPos> novas = List.of(new BlockPos(1, 2, 1), new BlockPos(5, 2, 1), new BlockPos(3, 2, 5));
		novas.forEach(pos -> helper.setBlock(pos, Ee2Nova.NOVA_CATACLYSM));
		helper.setBlock(novas.get(0).east().below(), Blocks.NETHERRACK);
		helper.setBlock(novas.get(0).east(), Blocks.FIRE);
		helper.setBlock(novas.get(1).above(), Blocks.FIRE);
		helper.startSequence().thenExecuteAfter(2, () -> {
			helper.assertBlockPresent(Blocks.AIR, novas.get(0));
			helper.assertBlockPresent(Blocks.AIR, novas.get(1));
			helper.assertBlockPresent(Ee2Nova.NOVA_CATACLYSM, novas.get(2));
			List<NovaPrimedEntity> lit = lit(helper);
			check(helper, lit.size() == 2, lit.size() + " lit");
			lit.forEach(Entity::discard);
		}).thenSucceed();
	}

	/** The left click lights it, and neither breaks it nor wears the tool. */
	@GameTest
	public void flintAndSteelLightsItWithTheLeftButton(GameTestHelper helper) {
		ServerPlayer player = player(helper, "nova-lighter", GameType.SURVIVAL);
		place(helper, player, Ee2Nova.NOVA_CATALYST);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
		leftClick(helper, player);
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		NovaPrimedEntity lit = onlyLit(helper);
		check(helper, player.getMainHandItem().getDamageValue() == 0, "the tool wore");
		check(helper, items(helper).isEmpty(), "dropped " + items(helper));
		check(helper, lit.getDeltaMovement().y == 0.2, "with a known placer it does not hop: " + lit.getDeltaMovement());
		lit.discard();
		helper.succeed();
	}

	/** Broken unlit it drops itself, once, with any tool, and in creative too, where flint and steel does not light it. */
	@GameTest
	public void brokenByHandItDropsItself(GameTestHelper helper) {
		ServerPlayer player = player(helper, "nova-breaker", GameType.SURVIVAL);
		for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
			player.setGameMode(mode);
			player.setItemInHand(InteractionHand.MAIN_HAND, mode == GameType.CREATIVE ? new ItemStack(Items.FLINT_AND_STEEL) : ItemStack.EMPTY);
			place(helper, player, Ee2Nova.NOVA_CATACLYSM);
			leftClick(helper, player);
			helper.assertBlockPresent(Blocks.AIR, SPOT);
			List<ItemEntity> items = items(helper);
			check(helper, items.size() == 1 && items.getFirst().getItem().is(Ee2Nova.NOVA_CATACLYSM_ITEM) && items.getFirst().getItem().getCount() == 1,
					mode + " dropped " + items);
			check(helper, lit(helper).isEmpty(), mode + " lit it");
			items.forEach(Entity::discard);
		}
		helper.succeed();
	}

	/** An explosion of the game leaves no block and no item, and a lit nova with no fuse that still knows its placer. */
	@GameTest
	public void anExplosionOfTheGameLightsIt(GameTestHelper helper) {
		ServerPlayer player = player(helper, "nova-exploded", GameType.SURVIVAL);
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(SPOT);
		for (Explosion.BlockInteraction interaction : List.of(Explosion.BlockInteraction.TRIGGER_BLOCK, Explosion.BlockInteraction.DESTROY)) {
			place(helper, player, Ee2Nova.NOVA_CATALYST);
			Explosion explosion = new ServerExplosion(level, null, null, new ExplosionDamageCalculator(), Vec3.atCenterOf(pos), 4, false, interaction);
			level.getBlockState(pos).onExplosionHit(level, pos, explosion, (stack, at) -> check(helper, false, "dropped " + stack));
			if (interaction == Explosion.BlockInteraction.TRIGGER_BLOCK) {
				helper.assertBlockPresent(Ee2Nova.NOVA_CATALYST, SPOT);
				check(helper, lit(helper).isEmpty(), "lit by a gust of wind");
			}
		}
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		NovaPrimedEntity lit = onlyLit(helper);
		check(helper, lit.getFuse() == 0, "a fuse of " + lit.getFuse());
		check(helper, save(helper, lit).getStringOr("player", "").equals("nova-exploded"), "the placer is not known");
		lit.discard();
		helper.succeed();
	}

	/** The name of the placer is saved with the block, and a lit nova keeps its level, its fuse and the name. */
	@GameTest
	public void bothFormsSurviveAReload(GameTestHelper helper) {
		ServerPlayer player = player(helper, "nova-saver", GameType.SURVIVAL);
		place(helper, player, Ee2Nova.NOVA_CATACLYSM);
		var registries = helper.getLevel().registryAccess();
		var saved = helper.getBlockEntity(SPOT, NovaBlockEntity.class).saveWithFullMetadata(registries);
		check(helper, saved.getStringOr("player", "").equals("nova-saver"), "the block saved " + saved);
		helper.setBlock(SPOT, Blocks.AIR);
		helper.setBlock(SPOT, Ee2Nova.NOVA_CATACLYSM);
		helper.getBlockEntity(SPOT, NovaBlockEntity.class).loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));

		helper.setBlock(SPOT.below(), Blocks.REDSTONE_BLOCK);
		NovaPrimedEntity lit = onlyLit(helper);
		NovaPrimedEntity loaded = new NovaPrimedEntity(Ee2Nova.NOVA_PRIMED, helper.getLevel());
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, save(helper, lit)));
		check(helper, loaded.nova() == NovaLevel.CATACLYSM && loaded.getFuse() == lit.getFuse(), loaded.nova() + " with a fuse of " + loaded.getFuse());
		check(helper, save(helper, loaded).getStringOr("player", "").equals("nova-saver"), "the lit nova forgot its placer");
		lit.discard();
		helper.succeed();
	}

	/** Everything weak in reach is gone and in one ball at the centre, with the first block of dark matter; the obsidian stays and the cow is unhurt. */
	@GameTest(maxTicks = 120)
	public void aCatalystTakesWhatIsAroundItAndHurtsNobody(GameTestHelper helper) {
		box(helper);
		List<BlockPos> stones = List.of(new BlockPos(1, 2, 1), new BlockPos(3, 5, 3), new BlockPos(5, 1, 5));
		stones.forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		helper.setBlock(new BlockPos(1, 2, 5), Ee2Materials.DARK_MATTER_BLOCK);
		Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(5, 1, 2));
		helper.setBlock(SPOT, Ee2Nova.NOVA_CATALYST);
		helper.setBlock(SPOT.below(), Blocks.REDSTONE_BLOCK);
		check(helper, onlyLit(helper).getDeltaMovement().equals(Vec3.ZERO), "without a placer it hops");
		helper.succeedWhen(() -> {
			List<LootBallEntity> balls = balls(helper);
			check(helper, balls.size() == 1, balls.size() + " loot balls");
			check(helper, lit(helper).isEmpty() && items(helper).isEmpty(), "a lit nova or an item is left");
			for (BlockPos pos : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(7, 7, 7))) {
				helper.assertBlockPresent(inside(pos) ? Blocks.AIR : Blocks.OBSIDIAN, pos);
			}
			List<ItemStack> held = balls.getFirst().items();
			check(helper, held.size() == 3 && count(held, Items.COBBLESTONE) == 3 && count(held, Ee2Materials.DARK_MATTER_BLOCK_ITEM) == 1
					&& count(held, Items.REDSTONE_BLOCK) == 1, "the ball holds " + held);
			check(helper, cow.getHealth() == cow.getMaxHealth() && cow.getLastDamageSource() == null, "the cow was hurt by " + cow.getLastDamageSource());
			balls.getFirst().discard();
			cow.discard();
		});
	}

	/** It explodes in the tick after its last one of fuse. The placer is left alone and gets the ball; another player is pushed, told so, and not hurt. */
	@GameTest
	public void thePlacerGetsTheBall(GameTestHelper helper) {
		box(helper);
		ServerPlayer owner = player(helper, "nova-owner", GameType.SURVIVAL);
		ServerPlayer other = player(helper, "nova-other", GameType.SURVIVAL);
		owner.snapTo(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
		other.snapTo(helper.absoluteVec(new Vec3(5.5, 1, 5.5)));
		helper.setBlock(new BlockPos(5, 3, 1), Blocks.STONE);
		place(helper, owner, Ee2Nova.NOVA_CATALYST);
		owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
		leftClick(helper, owner);
		NovaPrimedEntity lit = onlyLit(helper);
		for (int left = lit.getFuse(); left > 0; left--) {
			lit.tick();
		}
		check(helper, lit.isAlive() && lit.getFuse() == 0, "it did not last its fuse");
		Vec3 before = owner.getDeltaMovement();
		owner.syncVelocity = false;
		other.syncVelocity = false;
		lit.tick();

		check(helper, !lit.isAlive(), "it did not explode");
		check(helper, owner.getDeltaMovement().equals(before) && !owner.syncVelocity, "the placer was pushed");
		check(helper, other.getDeltaMovement().horizontalDistance() > 0.1 && other.syncVelocity, "the other player was not: " + other.getDeltaMovement());
		check(helper, owner.getLastDamageSource() == null && other.getLastDamageSource() == null, "someone was hurt");
		List<LootBallEntity> balls = balls(helper);
		check(helper, balls.size() == 1 && count(balls.getFirst().items(), Items.COBBLESTONE) == 1, "loot balls " + balls);
		Vec3 corner = Vec3.atLowerCornerOf(BlockPos.containing(owner.getX(), owner.getY() + 1.62, owner.getZ()));
		check(helper, balls.getFirst().getBoundingBox().getCenter().distanceTo(corner) < 1.0E-3, "the ball is at " + balls.getFirst().position());
		balls.getFirst().discard();
		helper.succeed();
	}

	/** A nova lights the next one, which explodes in its next tick and still knows its placer; neither leaves an item. */
	@GameTest
	public void oneNovaLightsAnother(GameTestHelper helper) {
		box(helper);
		ServerPlayer owner = player(helper, "nova-chain", GameType.SURVIVAL);
		place(helper, owner, Ee2Nova.NOVA_CATALYST);
		BlastBinding.explode(helper.getLevel(), BlastRule.NOVA, BlastRule.CATALYST_SIZE, helper.absoluteVec(new Vec3(5.5, 2.5, 3.5)), null);
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		NovaPrimedEntity second = onlyLit(helper);
		check(helper, second.getFuse() == 0, "a fuse of " + second.getFuse());
		helper.setBlock(new BlockPos(5, 3, 1), Blocks.STONE);
		second.tick();
		check(helper, !second.isAlive() && lit(helper).isEmpty(), "the second one did not explode");
		List<LootBallEntity> balls = balls(helper);
		check(helper, balls.size() == 1 && balls.getFirst().items().size() == 1 && count(balls.getFirst().items(), Items.COBBLESTONE) == 1,
				"loot balls " + balls);
		check(helper, balls.getFirst().distanceTo(owner) < 2.5, "the ball is not with the placer");
		balls.getFirst().discard();
		helper.succeed();
	}

	/** A combustion lights a nova too. */
	@GameTest
	public void aCombustionLightsANova(GameTestHelper helper) {
		box(helper);
		helper.setBlock(SPOT, Ee2Nova.NOVA_CATACLYSM);
		BlastBinding.explode(helper.getLevel(), BlastRule.COMBUSTION, BlastRule.ARMOR_SIZE, helper.absoluteVec(new Vec3(5.5, 2.5, 3.5)), null);
		helper.assertBlockPresent(Blocks.AIR, SPOT);
		NovaPrimedEntity lit = onlyLit(helper);
		check(helper, lit.nova() == NovaLevel.CATACLYSM && lit.getFuse() == 0, lit.nova() + " with a fuse of " + lit.getFuse());
		lit.discard();
		check(helper, balls(helper).isEmpty() && items(helper).isEmpty(), "it dropped something");
		helper.succeed();
	}

	/** A lit nova beside another explosion is pushed by what the rule gives for the middle of its box. */
	@GameTest
	public void aLitNovaIsPushedFromItsMiddle(GameTestHelper helper) {
		box(helper);
		helper.setBlock(SPOT, Ee2Nova.NOVA_CATALYST);
		helper.setBlock(SPOT.below(), Blocks.REDSTONE_BLOCK);
		NovaPrimedEntity lit = onlyLit(helper);
		Vec3 centre = helper.absoluteVec(new Vec3(5.5, 4, 3.5));
		Vec3 middle = lit.getBoundingBox().getCenter();
		Hit hit = BlastRule.hit(BlastRule.NOVA, BlastRule.ARMOR_SIZE, new Point(centre.x, centre.y, centre.z), new Point(middle.x, middle.y, middle.z),
				ServerExplosion.getSeenPercent(centre, lit));
		BlastBinding.explode(helper.getLevel(), BlastRule.NOVA, BlastRule.ARMOR_SIZE, centre, null);
		Vec3 pushed = lit.getDeltaMovement();
		lit.discard();
		balls(helper).forEach(Entity::discard);
		check(helper, hit.y() < -0.1 && pushed.distanceTo(new Vec3(hit.x(), hit.y(), hit.z())) < 1.0E-6, "pushed " + pushed + " and not " + hit);
		helper.succeed();
	}

	/** The damage of a combustion does not depend on the difficulty, not even in peaceful, and is of its own type. */
	@GameTest
	public void aCombustionHurtsTheSameAtEveryDifficulty(GameTestHelper helper) {
		box(helper);
		ServerLevel level = helper.getLevel();
		MinecraftServer server = level.getServer();
		Difficulty before = level.getDifficulty();
		Vec3 feet = helper.absoluteVec(new Vec3(3.5, 1, 3.5));
		Vec3 centre = feet.add(1, 1.62, 0);
		try {
			for (Difficulty difficulty : Difficulty.values()) {
				server.setDifficulty(difficulty, true);
				ServerPlayer player = player(helper, "nova-" + difficulty.getSerializedName(), GameType.SURVIVAL);
				player.snapTo(feet);
				int damage = BlastRule.hit(BlastRule.COMBUSTION, 1, new Point(0, 0, 0), new Point(-1, 0, 0), ServerExplosion.getSeenPercent(centre, player)).damage();
				BlastBinding.explode(level, BlastRule.COMBUSTION, 1, centre, null);
				check(helper, damage > 1 && player.getHealth() == player.getMaxHealth() - damage,
						difficulty + ": health " + player.getHealth() + " after a damage of " + damage);
				check(helper, player.getLastDamageSource() != null && player.getLastDamageSource().is(BlastBinding.COMBUSTION_DAMAGE),
						"hurt by " + player.getLastDamageSource());
				server.getPlayerList().remove(player);
			}
		} finally {
			server.setDifficulty(before, true);
		}
		helper.succeed();
	}

	/** Obsidian on the edges of the structure, so that no explosion leaves it, and nothing inside. */
	private static void box(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(7, 7, 7))) {
			helper.setBlock(pos, inside(pos) ? Blocks.AIR : Blocks.OBSIDIAN);
		}
	}

	private static boolean inside(BlockPos pos) {
		return Math.min(Math.min(pos.getX(), pos.getY()), pos.getZ()) > 0 && Math.max(Math.max(pos.getX(), pos.getY()), pos.getZ()) < 7;
	}

	private static List<LootBallEntity> balls(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(LootBallEntity.class, helper.getBounds().inflate(1), Entity::isAlive);
	}

	private static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static CompoundTag save(GameTestHelper helper, NovaPrimedEntity lit) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		lit.saveWithoutId(output);
		return output.buildResult();
	}

	/** Puts a nova at {@link #SPOT} as {@code player} would. */
	private static void place(GameTestHelper helper, ServerPlayer player, NovaBlock nova) {
		helper.setBlock(SPOT, nova);
		BlockState state = helper.getBlockState(SPOT);
		nova.setPlacedBy(helper.getLevel(), helper.absolutePos(SPOT), state, player, new ItemStack(nova));
	}

	private static void leftClick(GameTestHelper helper, ServerPlayer player) {
		player.gameMode.handleBlockBreakAction(helper.absolutePos(SPOT), ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP,
				helper.getLevel().getMaxY(), 0);
	}

	/** A player of this name in the level, whom damage can reach, beside {@link #SPOT}; it leaves with the test. */
	private static ServerPlayer player(GameTestHelper helper, String name, GameType mode) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		EmbeddedChannel channel = new EmbeddedChannel();
		channel.pipeline().addLast(connection);
		channel.pipeline().fireChannelActive();
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		helper.runBeforeTestEnd(() -> server.getPlayerList().remove(player));
		player.setGameMode(mode);
		player.getAbilities().invulnerable = false;
		// Nothing hurts a player whose client has not said it is ready.
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 2, 3.5)));
		return player;
	}

	private static NovaPrimedEntity onlyLit(GameTestHelper helper) {
		List<NovaPrimedEntity> lit = lit(helper);
		check(helper, lit.size() == 1, lit.size() + " lit");
		return lit.getFirst();
	}

	private static List<NovaPrimedEntity> lit(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(NovaPrimedEntity.class, helper.getBounds().inflate(1), Entity::isAlive);
	}

	private static List<ItemEntity> items(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1), Entity::isAlive);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
