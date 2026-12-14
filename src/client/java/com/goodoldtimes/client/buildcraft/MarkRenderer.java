package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.LandMarkBlockEntity;
import com.goodoldtimes.buildcraft.builders.Box;
import com.goodoldtimes.buildcraft.factory.QuarryArea;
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
 * Draws the lines of a land mark from its synced state, as the 1.2.5 marks showed them: the
 * origin of a linked group draws the twelve edges of the group's box as thin red lasers, joining
 * the centres of the corner blocks; a mark powered by redstone draws a blue laser along each axis
 * that has no partner, {@link #SIGNAL_REACH} blocks each way from its centre. The lasers are boxes
 * of the quarry outline's thickness ({@link QuarryRenderGeometry}), unlit, cut into one-block pieces
 * so the tile repeats once per block.
 * <p>
 * The lines reach far from the mark: the renderer draws off screen, in view while the camera is
 * within {@link QuarryRenderer#VIEW_DISTANCE} of any line.
 */
public class MarkRenderer implements BlockEntityRenderer<LandMarkBlockEntity, MarkRenderer.State> {
	private static final Identifier RED_TEXTURE = texture("laser_red");
	private static final Identifier BLUE_TEXTURE = texture("laser_blue");
	/** Blocks from the mark's block to the far end of a signal line, each way. */
	static final int SIGNAL_REACH = 63;

	public MarkRenderer(BlockEntityRendererProvider.Context context) {
	}

	private static Identifier texture(String name) {
		return GoodOldTimes.id("textures/entity/builders/" + name + ".png");
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(LandMarkBlockEntity mark, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(mark, state, partialTicks, cameraPosition, breakProgress);
		BlockPos pos = mark.getBlockPos();
		state.box = pieces(boxLines(mark.drawnBox()), pos);
		boolean[] signals = new boolean[3];
		for (int axis = 0; axis < 3; axis++) {
			signals[axis] = mark.drawsSignal(axis);
		}
		state.signals = pieces(signalLines(pos.getX(), pos.getY(), pos.getZ(), signals), pos);
	}

	/** The twelve edges of the box as lasers, in world coordinates; none without a box. */
	static List<double[]> boxLines(@Nullable Box box) {
		if (box == null) {
			return List.of();
		}
		QuarryArea area = new QuarryArea(box.xMin(), box.yMin(), box.zMin(), box.xMax(), box.yMax(), box.zMax());
		return List.of(QuarryRenderGeometry.outline(area));
	}

	/**
	 * The signal lasers of a mark at {@code (x, y, z)}, in world coordinates: for each axis (0 x,
	 * 1 y, 2 z) whose flag is set, one laser through the centre of the mark's block, from
	 * {@link #SIGNAL_REACH} blocks below it to {@link #SIGNAL_REACH} blocks above it on that axis.
	 */
	static List<double[]> signalLines(int x, int y, int z, boolean[] signals) {
		List<double[]> lines = new ArrayList<>();
		double offset = QuarryRenderGeometry.LASER_OFFSET;
		double thickness = QuarryRenderGeometry.LASER;
		double length = 2.0 * SIGNAL_REACH;
		if (signals[0]) {
			lines.add(new double[] {x - SIGNAL_REACH + 0.5, y + offset, z + offset, x + SIGNAL_REACH + 0.5, y + offset + thickness, z + offset + thickness});
		}
		if (signals[1]) {
			lines.add(new double[] {x + offset, y - SIGNAL_REACH + 0.5, z + offset, x + offset + thickness, y - SIGNAL_REACH + 0.5 + length, z + offset + thickness});
		}
		if (signals[2]) {
			lines.add(new double[] {x + offset, y + offset, z - SIGNAL_REACH + 0.5, x + offset + thickness, y + offset + thickness, z + SIGNAL_REACH + 0.5});
		}
		return lines;
	}

	/** The lines cut into one-block pieces, relative to the mark, unlit. */
	private static List<Piece> pieces(List<double[]> lines, BlockPos pos) {
		List<Piece> pieces = new ArrayList<>();
		for (double[] line : lines) {
			for (double[] piece : QuarryRenderGeometry.pieces(line)) {
				pieces.add(new Piece(new float[] {(float) (piece[0] - pos.getX()), (float) (piece[1] - pos.getY()), (float) (piece[2] - pos.getZ()),
						(float) (piece[3] - pos.getX()), (float) (piece[4] - pos.getY()), (float) (piece[5] - pos.getZ())},
						LightCoordsUtil.FULL_BRIGHT));
			}
		}
		return pieces;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		submit(collector, poseStack, RED_TEXTURE, state.box);
		submit(collector, poseStack, BLUE_TEXTURE, state.signals);
	}

	private static void submit(SubmitNodeCollector collector, PoseStack poseStack, Identifier texture, List<Piece> pieces) {
		if (pieces.isEmpty()) {
			return;
		}
		collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(texture), (pose, out) -> {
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

	/** In view while the camera is near the mark's block, its box or its signal lines. */
	@Override
	public boolean shouldRender(LandMarkBlockEntity mark, Vec3 cameraPosition) {
		BlockPos pos = mark.getBlockPos();
		double minX = pos.getX();
		double minY = pos.getY();
		double minZ = pos.getZ();
		double maxX = pos.getX() + 1.0;
		double maxY = pos.getY() + 1.0;
		double maxZ = pos.getZ() + 1.0;
		Box box = mark.drawnBox();
		if (box != null) {
			minX = Math.min(minX, box.xMin());
			minY = Math.min(minY, box.yMin());
			minZ = Math.min(minZ, box.zMin());
			maxX = Math.max(maxX, box.xMax() + 1.0);
			maxY = Math.max(maxY, box.yMax() + 1.0);
			maxZ = Math.max(maxZ, box.zMax() + 1.0);
		}
		if (mark.drawsSignal(0)) {
			minX = Math.min(minX, pos.getX() - SIGNAL_REACH);
			maxX = Math.max(maxX, pos.getX() + SIGNAL_REACH + 1.0);
		}
		if (mark.drawsSignal(1)) {
			minY = Math.min(minY, pos.getY() - SIGNAL_REACH);
			maxY = Math.max(maxY, pos.getY() + SIGNAL_REACH + 1.0);
		}
		if (mark.drawsSignal(2)) {
			minZ = Math.min(minZ, pos.getZ() - SIGNAL_REACH);
			maxZ = Math.max(maxZ, pos.getZ() + SIGNAL_REACH + 1.0);
		}
		Vec3 nearest = new Vec3(Math.clamp(cameraPosition.x, minX, maxX), Math.clamp(cameraPosition.y, minY, maxY),
				Math.clamp(cameraPosition.z, minZ, maxZ));
		return nearest.closerThan(cameraPosition, getViewDistance());
	}

	public static final class State extends BlockEntityRenderState {
		/** Pieces of the box's red lasers and of the blue signal lasers, relative to the mark. */
		public List<Piece> box = List.of();
		public List<Piece> signals = List.of();
	}
}
