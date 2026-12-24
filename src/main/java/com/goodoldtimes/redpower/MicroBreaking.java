package com.goodoldtimes.redpower;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.micro.MicroAim;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerPickItemEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A player takes one part of a microblock at a time, the one aimed at; picking a block gives that part too. */
public final class MicroBreaking {
	/** A block to send again, and the tick its break was refused in. */
	private record Resend(ServerPlayer player, ServerLevel level, BlockPos pos, int tick) {
	}

	private static final List<Resend> RESENDS = new ArrayList<>();

	private MicroBreaking() {
	}

	static void register() {
		PlayerBlockBreakEvents.BEFORE.register(MicroBreaking::beforeBreak);
		PlayerPickItemEvents.BLOCK.register(MicroBreaking::pick);
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof MicroHostBlockEntity host) {
				host.loadedInto();
			}
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof MicroHostBlockEntity host) {
				host.unloadedFrom(level);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(MicroBreaking::resend);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RESENDS.clear());
	}

	/** Takes the aimed part out and refuses the break of the block, which leaves by itself with its last part. */
	private static boolean beforeBreak(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
		if (!(blockEntity instanceof MicroHostBlockEntity host) || host.isEmpty()) {
			return true;
		}
		MicroAim.Hit hit = host.aimedBy(player);
		if (hit != null) {
			List<ItemStack> items = takeOut(host, hit.place());
			// The player's own client has already shown it.
			level.levelEvent(player, LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, pos, Block.getId(state));
			if (!player.hasInfiniteMaterials()) {
				items.forEach(item -> Block.popResource(level, pos, item));
				player.getMainHandItem().mineBlock(level, state, pos, player);
			}
		}
		// Another block than before when the core left its covers behind.
		if (player instanceof ServerPlayer breaker && level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof MicroHostBlockEntity) {
			RESENDS.add(new Resend(breaker, serverLevel, pos.immutable(), serverLevel.getServer().getTickCount()));
		}
		return false;
	}

	/** Takes a part of the covers or of the core out; returns its items. */
	private static List<ItemStack> takeOut(MicroHostBlockEntity host, int part) {
		if (host.isCorePart(part)) {
			return host.breakCorePart(part);
		}
		MicroPart cover = host.remove(part);
		return cover == null ? List.of() : List.of(RedPowerMicro.stack(cover.shape(), cover.material(), 1));
	}

	/**
	 * The client has put air in the place of the block, with nowhere to keep the parts, and takes the block back
	 * only when the server acknowledges the click, in its next tick. The parts sent before that are lost: they
	 * go again in the end of that tick.
	 */
	private static void resend(MinecraftServer server) {
		for (Iterator<Resend> waiting = RESENDS.iterator(); waiting.hasNext();) {
			Resend resend = waiting.next();
			if (resend.tick == server.getTickCount()) {
				continue;
			}
			waiting.remove();
			if (resend.player.level() == resend.level && resend.level.hasChunkAt(resend.pos)
					&& resend.level.getBlockEntity(resend.pos) instanceof MicroHostBlockEntity host) {
				resend.player.connection.send(new ClientboundBlockUpdatePacket(resend.level, resend.pos));
				resend.player.connection.send(host.getUpdatePacket());
			}
		}
	}

	private static @Nullable ItemStack pick(ServerPlayer player, BlockPos pos, BlockState state, boolean includeData) {
		if (!(player.level().getBlockEntity(pos) instanceof MicroHostBlockEntity host)) {
			return null;
		}
		MicroAim.Hit hit = host.aimedBy(player);
		if (hit == null) {
			return null;
		}
		if (host.isCorePart(hit.place())) {
			return host.core().drops(hit.place()).stream().findFirst().orElse(null);
		}
		MicroPart part = host.coverAt(hit.place());
		return part == null ? null : RedPowerMicro.stack(part.shape(), part.material(), 1);
	}
}
