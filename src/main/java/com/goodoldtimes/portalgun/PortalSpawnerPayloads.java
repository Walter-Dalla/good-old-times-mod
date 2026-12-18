package com.goodoldtimes.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.SpawnerRule;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The messages of the portal spawner's screen ({@code docs/modpack/portal-gun-portais.md}, section
 * "Criador de portais"): the server opens it for the player who placed a spawner, the client answers
 * each click. A screen closed without a choice answers nothing and the defaults stand.
 */
public final class PortalSpawnerPayloads {
	/** {@link Set#button} of an answer that changes only the option. */
	public static final int OPTION_ONLY = -1;
	/** How far from the spawner, in blocks, a player may still answer. */
	private static final double REACH = 8.0;

	/**
	 * Open the screen of the spawner with a cell at {@code pos}, showing what it holds; id
	 * {@code good-old-times:portal_spawner_open}, server to client.
	 */
	public record Open(BlockPos pos, boolean closeWhenCut, PortalColour colour, PortalChannel channel) implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(GoodOldTimes.id("portal_spawner_open"));
		public static final StreamCodec<ByteBuf, Open> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Open::pos,
				ByteBufCodecs.BOOL, Open::closeWhenCut,
				ByteBufCodecs.idMapper(index -> PortalColour.values()[index], PortalColour::ordinal), Open::colour,
				ByteBufCodecs.idMapper(index -> PortalChannel.values()[index], PortalChannel::ordinal), Open::channel,
				Open::new);

		@Override
		public Type<Open> type() {
			return TYPE;
		}
	}

	/**
	 * Set the spawner with a cell at {@code pos}; id {@code good-old-times:portal_spawner_set}, client
	 * to server.
	 *
	 * @param button the button of {@link SpawnerRule#choice}, or {@link #OPTION_ONLY}
	 */
	public record Set(BlockPos pos, boolean closeWhenCut, int button) implements CustomPacketPayload {
		public static final Type<Set> TYPE = new Type<>(GoodOldTimes.id("portal_spawner_set"));
		public static final StreamCodec<ByteBuf, Set> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, Set::pos,
				ByteBufCodecs.BOOL, Set::closeWhenCut,
				ByteBufCodecs.VAR_INT, Set::button,
				Set::new);

		@Override
		public Type<Set> type() {
			return TYPE;
		}
	}

	private PortalSpawnerPayloads() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Set.TYPE, Set.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Set.TYPE, PortalSpawnerPayloads::set);
	}

	/** Opens the screen of the fresh spawner with a cell at {@code pos} for {@code player}. */
	static void open(ServerPlayer player, BlockPos pos) {
		if (ServerPlayNetworking.canSend(player, Open.TYPE)
				&& player.level().getBlockEntity(pos) instanceof PortalBlockEntity cell && cell.spawner() != null) {
			SpawnerRule.Choice choice = cell.spawner().choice();
			ServerPlayNetworking.send(player, new Open(pos, cell.spawner().closeWhenCut(), choice.colour(), choice.channel()));
		}
	}

	/**
	 * The receiver of {@link Set}: writes the option and the choice on both cells. Ignored from a dead
	 * or spectating player, one farther than 8 blocks, with an unknown button, or about a block that is
	 * no spawner of the player's dimension.
	 */
	public static void set(Set payload, ServerPlayNetworking.Context context) {
		ServerPlayer player = context.player();
		// The distance goes first: a far position must not load its chunk.
		if (payload.button() < OPTION_ONLY || payload.button() >= SpawnerRule.CHOICES || !PortalGunActions.canAct(player)
				|| player.distanceToSqr(Vec3.atCenterOf(payload.pos())) > REACH * REACH
				|| !player.mayBuild() || !player.level().mayInteract(player, payload.pos())
				|| !(player.level().getBlockEntity(payload.pos()) instanceof PortalBlockEntity cell) || cell.spawner() == null) {
			return;
		}
		PortalBlockEntity other = cell.otherSpawnerCell();
		answer(cell, payload, player);
		if (other != null) {
			answer(other, payload, player);
		}
	}

	private static void answer(PortalBlockEntity cell, Set payload, ServerPlayer player) {
		PortalBlockEntity.Spawner before = cell.spawner();
		SpawnerRule.Choice choice = payload.button() == OPTION_ONLY ? before.choice() : SpawnerRule.choice(payload.button());
		boolean ownPair = payload.button() != OPTION_ONLY && choice.channel().perPlayer();
		cell.setSpawner(new PortalBlockEntity.Spawner(before.plane(), choice, ownPair ? player.getName().getString() : before.player(),
				payload.closeWhenCut(), before.powered()));
	}
}
