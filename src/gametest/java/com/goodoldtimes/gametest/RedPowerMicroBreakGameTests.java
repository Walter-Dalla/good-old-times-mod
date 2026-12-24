package com.goodoldtimes.gametest;

import static com.goodoldtimes.gametest.RedPowerMicroKit.aim;
import static com.goodoldtimes.gametest.RedPowerMicroKit.dropped;
import static com.goodoldtimes.gametest.RedPowerMicroKit.host;
import static com.goodoldtimes.gametest.RedPowerMicroKit.isHost;
import static com.goodoldtimes.gametest.RedPowerMicroKit.part;
import static com.goodoldtimes.gametest.RedPowerMicroKit.player;
import static com.goodoldtimes.gametest.RedPowerMicroKit.put;
import static com.goodoldtimes.gametest.RedPowerMicroKit.stack;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import com.goodoldtimes.redpower.MicroHostBlockEntity;

import io.netty.channel.embedded.EmbeddedChannel;

import net.fabricmc.fabric.api.event.player.PlayerPickItemEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** In-world checks of the breaking of microblocks: the part aimed at, its time and its item. */
public class RedPowerMicroBreakGameTests {
	private static final BlockPos POS = new BlockPos(3, 3, 3);
	/** Places: the bottom face, the top edge of the north side, the upright edge of the north and the west. */
	private static final int BOTTOM = 0;
	private static final int TOP_NORTH = 22;
	private static final int NORTH_WEST = 18;

	static {
		RedPowerMicroKit.register();
	}

	/** Looks south at a point of the north side of the block. */
	private static void look(GameTestHelper helper, ServerPlayer player, double x, double y) {
		aim(helper, player, new Vec3(POS.getX() + x, POS.getY() + y, 0.5), new Vec3(POS.getX() + x, POS.getY() + y, POS.getZ()));
	}

	private static void lookAtTheCover(GameTestHelper helper, ServerPlayer player) {
		look(helper, player, 0.5, 0.1);
	}

	private static void lookAtTheStrip(GameTestHelper helper, ServerPlayer player) {
		look(helper, player, 0.5, 0.9);
	}

	private static MicroHostBlockEntity coverAndStrip(GameTestHelper helper, String cover, String strip) {
		MicroHostBlockEntity host = put(helper, POS, BOTTOM, part("cover_2", cover));
		helper.assertTrue(host.add(TOP_NORTH, part("strip_2", strip)), "the strip of the scene was refused");
		return host;
	}

	private static void assertDropped(GameTestHelper helper, ItemStack... expected) {
		List<ItemStack> dropped = dropped(helper);
		helper.assertTrue(dropped.size() == expected.length && ItemStack.listMatches(dropped, List.of(expected)), "dropped " + dropped);
	}

	private static float progress(GameTestHelper helper, ServerPlayer player) {
		return helper.getBlockState(POS).getDestroyProgress(player, helper.getLevel(), helper.absolutePos(POS));
	}

	@GameTest
	public void onlyTheAimedPartLeaves(GameTestHelper helper) {
		coverAndStrip(helper, "dirt", "stone");
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		lookAtTheStrip(helper, player);
		player.gameMode.destroyBlock(helper.absolutePos(POS));
		helper.assertValueEqual(host(helper, POS).parts(), Map.of(BOTTOM, part("cover_2", "dirt")), "parts left");
		assertDropped(helper, stack("strip_2", "stone", 1));
		helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "wear of the pickaxe");
		player.gameMode.destroyBlock(helper.absolutePos(POS));
		helper.assertValueEqual(host(helper, POS).parts().size(), 1, "parts after a break aimed at nothing");
		helper.succeed();
	}

	@GameTest
	public void theLastPartTakesTheBlock(GameTestHelper helper) {
		put(helper, POS, BOTTOM, part("cover_2", "glass"));
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		lookAtTheCover(helper, player);
		player.gameMode.destroyBlock(helper.absolutePos(POS));
		helper.assertBlockPresent(Blocks.AIR, POS);
		assertDropped(helper, stack("cover_2", "glass", 1));
		helper.succeed();
	}

	@GameTest
	public void inCreativeNothingDrops(GameTestHelper helper) {
		coverAndStrip(helper, "dirt", "stone");
		ServerPlayer player = player(helper, GameType.CREATIVE);
		lookAtTheCover(helper, player);
		player.gameMode.destroyBlock(helper.absolutePos(POS));
		helper.assertValueEqual(host(helper, POS).parts(), Map.of(TOP_NORTH, part("strip_2", "stone")), "parts left");
		assertDropped(helper);
		helper.succeed();
	}

	@GameTest
	public void thePartsBreakInTheTimeOfTheirMaterials(GameTestHelper helper) {
		coverAndStrip(helper, "diamond", "dirt");
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		lookAtTheCover(helper, player);
		float diamond = progress(helper, player);
		helper.assertValueEqual(diamond, Blocks.DIAMOND_BLOCK.defaultBlockState().getDestroyProgress(player, helper.getLevel(), helper.absolutePos(POS)),
				"progress on the diamond cover");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		helper.assertTrue(progress(helper, player) > diamond * 10, "the pickaxe does not speed the diamond up");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		lookAtTheStrip(helper, player);
		helper.assertTrue(progress(helper, player) > diamond * 10, "dirt takes as long as diamond");
		look(helper, player, 0.5, 0.5);
		helper.assertValueEqual(progress(helper, player), 0.0F, "progress between the parts");
		helper.succeed();
	}

	@GameTest
	public void theLowerPlaceBreaksWhereTwoPartsShareTheSide(GameTestHelper helper) {
		MicroHostBlockEntity host = put(helper, POS, NORTH_WEST, part("strip_2", "stone"));
		helper.assertTrue(host.add(BOTTOM, part("cover_2", "dirt")), "the cover of the scene was refused");
		ServerPlayer player = player(helper, GameType.CREATIVE);
		look(helper, player, 0.1, 0.1);
		player.gameMode.destroyBlock(helper.absolutePos(POS));
		helper.assertValueEqual(host.parts(), Map.of(NORTH_WEST, part("strip_2", "stone")), "parts left");
		helper.succeed();
	}

	@GameTest
	public void aMachineBreakGivesEveryPart(GameTestHelper helper) {
		MicroHostBlockEntity host = coverAndStrip(helper, "dirt", "stone");
		helper.assertTrue(host.add(NORTH_WEST, part("strip_1", "gold")), "the third part of the scene was refused");
		List<ItemStack> drops = Block.getDrops(host.getBlockState(), helper.getLevel(), host.getBlockPos(), host, null, ItemStack.EMPTY);
		helper.assertTrue(ItemStack.listMatches(drops, List.of(stack("cover_2", "dirt", 1), stack("strip_1", "gold", 1), stack("strip_2", "stone", 1))),
				"a machine gets " + drops);
		helper.succeed();
	}

	@GameTest
	public void pickBlockGivesTheAimedPart(GameTestHelper helper) {
		coverAndStrip(helper, "dirt", "stone");
		ServerPlayer player = player(helper, GameType.CREATIVE);
		lookAtTheStrip(helper, player);
		ItemStack picked = PlayerPickItemEvents.BLOCK.invoker().onPickItemFromBlock(player, helper.absolutePos(POS), helper.getBlockState(POS), false);
		helper.assertTrue(picked != null && ItemStack.matches(picked, stack("strip_2", "stone", 1)), "picked " + picked);
		look(helper, player, 0.5, 0.5);
		picked = PlayerPickItemEvents.BLOCK.invoker().onPickItemFromBlock(player, helper.absolutePos(POS), helper.getBlockState(POS), false);
		helper.assertTrue(picked == null, "picked between the parts: " + picked);
		helper.succeed();
	}

	/** To who has the chunk, the level sends the parts by itself, too early for the client: they must come once more, after the block. */
	@GameTest
	public void aBrokenPartIsResentToThePlayer(GameTestHelper helper) {
		coverAndStrip(helper, "dirt", "stone");
		BlockPos pos = helper.absolutePos(POS);
		EmbeddedChannel sent = new EmbeddedChannel();
		ServerPlayer player = RedPowerMicroKit.recordedPlayer(helper, GameType.CREATIVE, sent);
		lookAtTheStrip(helper, player);
		AtomicBoolean followed = new AtomicBoolean();
		helper.startSequence().thenExecuteAfter(2, () -> {
			// A loaded server may not have sent the chunk yet: then only what is for this player alone comes.
			followed.set(helper.getLevel().getChunkSource().chunkMap.getPlayers(ChunkPos.containing(pos), false).contains(player));
			sent.outboundMessages().clear();
			player.gameMode.destroyBlock(pos);
			helper.assertTrue(about(pos, sent).isEmpty(), "sent before the client can take it: " + about(pos, sent));
		}).thenExecuteAfter(3, () -> {
			List<?> packets = about(pos, sent);
			helper.assertValueEqual(packets.stream().filter(ClientboundBlockEntityDataPacket.class::equals).count(), followed.get() ? 2L : 1L, "times the parts were sent");
			helper.assertValueEqual(packets.subList(packets.size() - 2, packets.size()),
					List.of(ClientboundBlockUpdatePacket.class, ClientboundBlockEntityDataPacket.class), "the last packets about the block");
		}).thenSucceed();
	}

	/** The kinds of the packets about a block, in the order they were sent. */
	private static List<?> about(BlockPos pos, EmbeddedChannel sent) {
		return sent.outboundMessages().stream()
				.filter(packet -> packet instanceof ClientboundBlockUpdatePacket update && update.getPos().equals(pos)
						|| packet instanceof ClientboundBlockEntityDataPacket data && data.getPos().equals(pos))
				.<Class<?>>map(Object::getClass).toList();
	}
}
