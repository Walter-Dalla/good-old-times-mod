package com.goodoldtimes.gametest;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.micro.Micro;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What the gametests of the microblocks share: a player that clicks and aims at a chosen point, and what is there after. */
final class RedPowerMicroKit {
	private static final Identifier LISTENER_ID = Identifier.fromNamespaceAndPath("good-old-times-gametest", "notice_listener");
	private static final Set<BlockPos> NOTICES = new HashSet<>();
	/** A block that remembers the notices of its neighbours. */
	static final Block LISTENER = Registry.register(BuiltInRegistries.BLOCK, LISTENER_ID,
			new Listener(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, LISTENER_ID))));

	private static final Identifier ANSWERER_ID = Identifier.fromNamespaceAndPath("good-old-times-gametest", "notice_answerer");
	/** A block that answers each notice at once with one to all its neighbours, as a wire that changes does. */
	static final Block ANSWERER = Registry.register(BuiltInRegistries.BLOCK, ANSWERER_ID,
			new Answerer(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, ANSWERER_ID))));

	private static final class Answerer extends Block {
		private Answerer(Properties properties) {
			super(properties);
		}

		@Override
		protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, @Nullable Orientation orientation,
				boolean movedByPiston) {
			super.neighborChanged(state, level, pos, neighbour, orientation, movedByPiston);
			level.updateNeighborsAt(pos, this);
		}
	}

	private static final class Listener extends Block {
		private Listener(Properties properties) {
			super(properties);
		}

		@Override
		protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour, @Nullable Orientation orientation,
				boolean movedByPiston) {
			super.neighborChanged(state, level, pos, neighbour, orientation, movedByPiston);
			NOTICES.add(pos.immutable());
		}
	}

	private RedPowerMicroKit() {
	}

	/** Registers the kit's block; called from a static block of each class that uses it. */
	static void register() {
	}

	/** Whether the listener at a place had a notice since the last question. */
	static boolean heard(GameTestHelper helper, BlockPos pos) {
		return NOTICES.remove(helper.absolutePos(pos));
	}

	static MicroPart part(String shape, String material) {
		return new MicroPart(Micro.Shape.parse(shape), material);
	}

	static ItemStack stack(String shape, String material, int count) {
		return RedPowerMicro.stack(Micro.Shape.parse(shape), material, count);
	}

	/** A player in the level, out of the way of what the test places; it leaves with the test. */
	static ServerPlayer player(GameTestHelper helper, GameType mode) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.runBeforeTestEnd(() -> helper.getLevel().getServer().getPlayerList().remove(player));
		player.gameMode.changeGameModeForPlayer(mode);
		player.snapTo(helper.absoluteVec(new Vec3(0.5, 1.0, 0.5)));
		return player;
	}

	/** As {@link #player}, with what the server sends it in {@code channel}. */
	static ServerPlayer recordedPlayer(GameTestHelper helper, GameType mode, EmbeddedChannel channel) {
		MinecraftServer server = helper.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "recorded-player"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		channel.pipeline().addLast(connection);
		channel.pipeline().fireChannelActive();
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		helper.runBeforeTestEnd(() -> server.getPlayerList().remove(player));
		player.gameMode.changeGameModeForPlayer(mode);
		return player;
	}

	/** Uses the item in hand on a block, at a point inside it, through the game's own handling of a right click. */
	static void click(GameTestHelper helper, ServerPlayer player, BlockPos pos, Direction face, Vec3 at) {
		BlockPos clicked = helper.absolutePos(pos);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atLowerCornerOf(clicked).add(at), face, clicked, false));
	}

	/** Clicks with a stack; returns what is left of it. */
	static ItemStack click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, Direction face, Vec3 at) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		click(helper, player, pos, face, at);
		return player.getMainHandItem();
	}

	/** Puts the player's eyes at one point of the structure, looking at another. */
	static void aim(GameTestHelper helper, ServerPlayer player, Vec3 eyes, Vec3 at) {
		player.snapTo(helper.absoluteVec(eyes).subtract(0, player.getEyeHeight(), 0));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, helper.absoluteVec(at));
	}

	static boolean isHost(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).is(RedPowerMicro.BLOCK);
	}

	static MicroHostBlockEntity host(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, MicroHostBlockEntity.class);
	}

	/** A new block with its first part. */
	static MicroHostBlockEntity put(GameTestHelper helper, BlockPos pos, int place, MicroPart part) {
		helper.setBlock(pos, RedPowerMicro.BLOCK);
		MicroHostBlockEntity host = host(helper, pos);
		helper.assertTrue(host.add(place, part), "the part of the scene was refused at " + place);
		return host;
	}

	/** The items lying in the structure. */
	static List<ItemStack> dropped(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1)).stream().map(ItemEntity::getItem).toList();
	}
}
