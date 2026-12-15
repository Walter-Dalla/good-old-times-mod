package com.goodoldtimes.client.logisticspipes;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.logisticspipes.LogisticsDisplay.Route;
import com.goodoldtimes.logisticspipes.LogisticsDisplay.RoutesPayload;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** The ways through the network the server last told this client to draw; {@link LogisticsPipeRenderer} draws them. */
final class RouteDisplayClient {
	/** One beam, from a pipe's centre to the next one's, in block units from the pipe the ways start from. */
	record Beam(float[] bounds, boolean satellite) {
	}

	/** The beams of the ways from one pipe, and the box of the world that holds them all. */
	private record Shown(BlockPos pipe, List<Beam> beams, AABB box) {
	}

	private static @Nullable Shown shown;

	private RouteDisplayClient() {
	}

	/** Called from {@link LogisticsCoreClient#register()}. */
	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(RoutesPayload.TYPE, (payload, context) -> shown = shown(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> shown = null);
	}

	private static @Nullable Shown shown(RoutesPayload payload) {
		if (payload.routes().isEmpty()) {
			return null;
		}
		BlockPos pipe = payload.pipe();
		AABB box = new AABB(pipe);
		List<Beam> beams = new ArrayList<>();
		for (Route route : payload.routes()) {
			List<BlockPos> path = route.path();
			for (int i = 1; i < path.size(); i++) {
				beams.add(new Beam(LogisticsOverlayGeometry.segment(offset(pipe, path.get(i - 1)), offset(pipe, path.get(i))), route.satellite()));
				box = box.minmax(new AABB(path.get(i)));
			}
		}
		return new Shown(pipe, List.copyOf(beams), box);
	}

	private static int[] offset(BlockPos from, BlockPos to) {
		return new int[] {to.getX() - from.getX(), to.getY() - from.getY(), to.getZ() - from.getZ()};
	}

	/** The beams to draw from the pipe at {@code pos}; none for every pipe but one. */
	static List<Beam> beams(BlockPos pos) {
		Shown current = shown;
		return current != null && current.pipe().equals(pos) ? current.beams() : List.of();
	}

	/** The box that holds what is drawn from the pipe at {@code pos}: its own block, or all its beams. */
	static AABB box(BlockPos pos) {
		Shown current = shown;
		return current != null && current.pipe().equals(pos) ? current.box() : new AABB(pos);
	}
}
