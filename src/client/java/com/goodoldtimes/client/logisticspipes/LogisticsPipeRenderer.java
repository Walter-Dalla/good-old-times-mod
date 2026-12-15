package com.goodoldtimes.client.logisticspipes;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.GenericPipeBlock;
import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.energy.MjSide;
import com.goodoldtimes.client.buildcraft.ItemPipeRenderer;
import com.goodoldtimes.client.buildcraft.PipeOverlayRenderer;
import com.goodoldtimes.logisticspipes.LogisticsPipeBlockEntity;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws a logistics pipe as BuildCraft's item pipes, and over each arm that leads to another
 * logistics pipe the texture of a routed arm, in place of the not routed one of the block model. The
 * arm a chassis points with keeps its own texture.
 */
public class LogisticsPipeRenderer extends ItemPipeRenderer {
	private static final MjSide[] SIDES = MjSide.values();
	private static final Identifier PIPE_ROUTED = GoodOldTimes.id("textures/block/logistics_pipe_routed.png");
	private static final Identifier CHASSIS_ROUTED = GoodOldTimes.id("textures/block/logistics_chassis_routed.png");

	public LogisticsPipeRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected List<PipeOverlayRenderer.Part> extraParts(ItemPipeBlockEntity pipe) {
		if (!(pipe instanceof LogisticsPipeBlockEntity logistics)) {
			return List.of();
		}
		Set<Direction> routed = logistics.routedFaces();
		if (routed.isEmpty()) {
			return List.of();
		}
		BlockState state = pipe.getBlockState();
		Direction pointed = state.hasProperty(GenericPipeBlock.TARGET) ? state.getValue(GenericPipeBlock.TARGET).direction() : null;
		Identifier texture = logistics.logisticsKind().chassis() ? CHASSIS_ROUTED : PIPE_ROUTED;
		List<PipeOverlayRenderer.Part> parts = new ArrayList<>(routed.size());
		for (Direction face : routed) {
			if (face != pointed && state.getValue(GenericPipeBlock.CONNECTED.get(face))) {
				parts.add(new PipeOverlayRenderer.Part(texture, LogisticsOverlayGeometry.armShell(SIDES[face.ordinal()])));
			}
		}
		return parts;
	}
}
