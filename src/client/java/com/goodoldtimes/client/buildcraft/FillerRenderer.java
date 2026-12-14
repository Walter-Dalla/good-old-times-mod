package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.FillerBlockEntity;
import com.goodoldtimes.buildcraft.builders.Box;
import com.goodoldtimes.client.buildcraft.RenderBoxes.Piece;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the filler's box from its synced state, as the 3.1.5 filler showed it: while the filler
 * has a box, the box's twelve edges as striped lasers joining the centres of the corner blocks,
 * the quarry outline's lasers ({@link MarkRenderer#boxLines}), unlit, cut into one-block pieces so
 * the stripes repeat once per block. Nothing without a box.
 * <p>
 * The box reaches far from the filler: the renderer draws off screen, in view while the camera is
 * within {@link QuarryRenderer#VIEW_DISTANCE} of the box.
 */
public class FillerRenderer implements BlockEntityRenderer<FillerBlockEntity, FillerRenderer.State> {
	private static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/factory/laser_stripes.png");

	public FillerRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(FillerBlockEntity filler, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(filler, state, partialTicks, cameraPosition, breakProgress);
		BlockPos pos = filler.getBlockPos();
		List<Piece> pieces = new ArrayList<>();
		for (double[] line : MarkRenderer.boxLines(filler.box())) {
			for (double[] piece : QuarryRenderGeometry.pieces(line)) {
				pieces.add(new Piece(new float[] {(float) (piece[0] - pos.getX()), (float) (piece[1] - pos.getY()), (float) (piece[2] - pos.getZ()),
						(float) (piece[3] - pos.getX()), (float) (piece[4] - pos.getY()), (float) (piece[5] - pos.getZ())},
						LightCoordsUtil.FULL_BRIGHT));
			}
		}
		state.lasers = pieces;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		List<Piece> pieces = state.lasers;
		if (pieces.isEmpty()) {
			return;
		}
		collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(TEXTURE), (pose, out) -> {
			for (Piece piece : pieces) {
				RenderBoxes.box(pose, out, -1, piece.light(), piece.bounds());
			}
		});
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return QuarryRenderer.VIEW_DISTANCE;
	}

	/** In view while the camera is near the filler's block or its box. */
	@Override
	public boolean shouldRender(FillerBlockEntity filler, Vec3 cameraPosition) {
		BlockPos pos = filler.getBlockPos();
		double minX = pos.getX();
		double minY = pos.getY();
		double minZ = pos.getZ();
		double maxX = pos.getX() + 1.0;
		double maxY = pos.getY() + 1.0;
		double maxZ = pos.getZ() + 1.0;
		Box box = filler.box();
		if (box != null) {
			minX = Math.min(minX, box.xMin());
			minY = Math.min(minY, box.yMin());
			minZ = Math.min(minZ, box.zMin());
			maxX = Math.max(maxX, box.xMax() + 1.0);
			maxY = Math.max(maxY, box.yMax() + 1.0);
			maxZ = Math.max(maxZ, box.zMax() + 1.0);
		}
		Vec3 nearest = new Vec3(Math.clamp(cameraPosition.x, minX, maxX), Math.clamp(cameraPosition.y, minY, maxY),
				Math.clamp(cameraPosition.z, minZ, maxZ));
		return nearest.closerThan(cameraPosition, getViewDistance());
	}

	public static final class State extends BlockEntityRenderState {
		/** Pieces of the box's striped lasers, relative to the filler. */
		public List<Piece> lasers = List.of();
	}
}
