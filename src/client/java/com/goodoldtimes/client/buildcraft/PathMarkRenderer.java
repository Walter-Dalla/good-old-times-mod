package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.PathMarkBlockEntity;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import com.goodoldtimes.client.buildcraft.RenderBoxes.Piece;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the line from a path mark to each mark it is linked to, as the 1.2.5 path laser: a beam one
 * pixel thick from the centre of one block to the centre of the other, made of a box one block long
 * repeated along it (the last one cut to what remains), in the original laser texture and the UV
 * layout of the original laser model, unlit. Both marks of a pair hold the link; only the one
 * lower in (x, y, z) order draws it ({@link #drawnTargets}).
 * <p>
 * A path mark powered by redstone also draws the land mark's blue signal lines
 * ({@link MarkRenderer#signalLines}) along each axis the synced state names.
 * <p>
 * The lines reach far from the mark: the renderer draws off screen, in view while the camera is
 * within {@link QuarryRenderer#VIEW_DISTANCE} of the box holding them.
 */
public class PathMarkRenderer implements BlockEntityRenderer<PathMarkBlockEntity, PathMarkRenderer.State> {
	private static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/silicon/energy_laser_1.png");
	/** The land mark's signal laser. */
	private static final Identifier SIGNAL_TEXTURE = GoodOldTimes.id("textures/entity/builders/laser_blue.png");
	/** Size of the texture, in pixels. */
	private static final int SHEET_WIDTH = 64;
	private static final int SHEET_HEIGHT = 32;
	/** Shortest last piece drawn. */
	private static final float MIN_REST = 1.0e-4F;

	private final ModelPart beam;

	public PathMarkRenderer(BlockEntityRendererProvider.Context context) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("beam", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -0.5F, -0.5F, 16.0F, 1.0F, 1.0F),
				PartPose.ZERO);
		this.beam = LayerDefinition.create(mesh, SHEET_WIDTH, SHEET_HEIGHT).bakeRoot();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PathMarkBlockEntity mark, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(mark, state, partialTicks, cameraPosition, breakProgress);
		BlockPos pos = mark.getBlockPos();
		state.targets = new ArrayList<>();
		for (Cell target : drawnTargets(cell(pos), mark.drawnLink(0), mark.drawnLink(1))) {
			state.targets.add(new Vec3(target.x() - pos.getX(), target.y() - pos.getY(), target.z() - pos.getZ()));
		}
		state.signals = new ArrayList<>();
		for (double[] line : MarkRenderer.signalLines(pos.getX(), pos.getY(), pos.getZ(), signals(mark))) {
			for (double[] piece : QuarryRenderGeometry.pieces(line)) {
				state.signals.add(new Piece(new float[] {(float) (piece[0] - pos.getX()), (float) (piece[1] - pos.getY()), (float) (piece[2] - pos.getZ()),
						(float) (piece[3] - pos.getX()), (float) (piece[4] - pos.getY()), (float) (piece[5] - pos.getZ())},
						LightCoordsUtil.FULL_BRIGHT));
			}
		}
	}

	/** The axes (0 x, 1 y, 2 z) along which the mark shows a signal line. */
	private static boolean[] signals(PathMarkBlockEntity mark) {
		boolean[] signals = new boolean[3];
		for (int axis = 0; axis < 3; axis++) {
			signals[axis] = mark.drawsSignal(axis);
		}
		return signals;
	}

	/**
	 * The linked marks whose line the mark at {@code self} draws: each link that sorts after
	 * {@code self} in (x, y, z) order, so each pair's line is drawn once.
	 */
	static List<Cell> drawnTargets(Cell self, @Nullable Cell first, @Nullable Cell second) {
		List<Cell> targets = new ArrayList<>(2);
		for (Cell link : new Cell[] { first, second }) {
			if (link != null && before(self, link)) {
				targets.add(link);
			}
		}
		return targets;
	}

	private static boolean before(Cell a, Cell b) {
		if (a.x() != b.x()) {
			return a.x() < b.x();
		}
		if (a.y() != b.y()) {
			return a.y() < b.y();
		}
		return a.z() < b.z();
	}

	private static Cell cell(BlockPos pos) {
		return new Cell(pos.getX(), pos.getY(), pos.getZ());
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		List<Piece> signals = state.signals;
		if (!signals.isEmpty()) {
			collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(SIGNAL_TEXTURE), (pose, out) -> {
				for (Piece piece : signals) {
					RenderBoxes.box(pose, out, -1, piece.light(), piece.bounds());
				}
			});
		}
		RenderType renderType = RenderTypes.entitySolid(TEXTURE);
		for (Vec3 target : state.targets) {
			double length = target.length();
			if (length < 1.0e-6) {
				continue;
			}
			// Turned as the old laser: about y towards the target's horizontal direction, then about z up to it.
			float yaw = (float) Math.toDegrees(Math.atan2(target.z, target.x));
			float pitch = (float) Math.toDegrees(Math.atan2(target.y, Math.sqrt(target.x * target.x + target.z * target.z)));
			poseStack.pushPose();
			poseStack.translate(0.5, 0.5, 0.5);
			poseStack.rotate(Axis.YP.rotationDegrees(-yaw));
			poseStack.rotate(Axis.ZP.rotationDegrees(pitch));
			int whole = (int) Math.floor(length);
			for (int i = 0; i < whole; i++) {
				collector.submitModelPart(beam, poseStack, renderType, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, null);
				poseStack.translate(1.0F, 0.0F, 0.0F);
			}
			float rest = (float) (length - whole);
			if (rest > MIN_REST) {
				poseStack.scale(rest, 1.0F, 1.0F);
				collector.submitModelPart(beam, poseStack, renderType, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, null);
			}
			poseStack.popPose();
		}
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return QuarryRenderer.VIEW_DISTANCE;
	}

	/** In view while the camera is near the box holding the mark's block, the marks it draws a line to and its signal lines. */
	@Override
	public boolean shouldRender(PathMarkBlockEntity mark, Vec3 cameraPosition) {
		BlockPos pos = mark.getBlockPos();
		double minX = pos.getX();
		double minY = pos.getY();
		double minZ = pos.getZ();
		double maxX = pos.getX() + 1.0;
		double maxY = pos.getY() + 1.0;
		double maxZ = pos.getZ() + 1.0;
		for (Cell target : drawnTargets(cell(pos), mark.drawnLink(0), mark.drawnLink(1))) {
			minX = Math.min(minX, target.x());
			minY = Math.min(minY, target.y());
			minZ = Math.min(minZ, target.z());
			maxX = Math.max(maxX, target.x() + 1.0);
			maxY = Math.max(maxY, target.y() + 1.0);
			maxZ = Math.max(maxZ, target.z() + 1.0);
		}
		if (mark.drawsSignal(0)) {
			minX = Math.min(minX, pos.getX() - MarkRenderer.SIGNAL_REACH);
			maxX = Math.max(maxX, pos.getX() + MarkRenderer.SIGNAL_REACH + 1.0);
		}
		if (mark.drawsSignal(1)) {
			minY = Math.min(minY, pos.getY() - MarkRenderer.SIGNAL_REACH);
			maxY = Math.max(maxY, pos.getY() + MarkRenderer.SIGNAL_REACH + 1.0);
		}
		if (mark.drawsSignal(2)) {
			minZ = Math.min(minZ, pos.getZ() - MarkRenderer.SIGNAL_REACH);
			maxZ = Math.max(maxZ, pos.getZ() + MarkRenderer.SIGNAL_REACH + 1.0);
		}
		Vec3 nearest = new Vec3(Math.clamp(cameraPosition.x, minX, maxX), Math.clamp(cameraPosition.y, minY, maxY),
				Math.clamp(cameraPosition.z, minZ, maxZ));
		return nearest.closerThan(cameraPosition, getViewDistance());
	}

	public static final class State extends BlockEntityRenderState {
		/** Offset from the mark's block to each linked mark whose line this mark draws. */
		public List<Vec3> targets = List.of();
		/** Pieces of the blue signal lasers, relative to the mark. */
		public List<Piece> signals = List.of();
	}
}
