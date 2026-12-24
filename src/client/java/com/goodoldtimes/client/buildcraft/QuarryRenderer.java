package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.QuarryBlockEntity;
import com.goodoldtimes.buildcraft.factory.QuarryArea;
import com.goodoldtimes.buildcraft.silicon.PowerAverage;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws what the quarry shows of its work, from the block entity's synced state
 * ({@link QuarryRenderGeometry} for the sizes). In the dig phase, the mechanical arm at the synced
 * head: the beams along x and z and the upright in {@code quarry_arm.png}, the head in
 * {@code quarry_head.png}. In the frame phase, the box's twelve edges as striped lasers and the
 * builder robot, a cube in {@code builder_robot.png} drifting inside the box on a path of its own,
 * with the builder robot's energy laser ({@link BuilderRenderer#line}) to the cell of the next frame
 * action when there is one. Nothing before the box is known.
 * <p>
 * The laser is the builder's: {@code energy_laser_1} to {@code _4} by the mean fill of the robot's
 * queue ({@link QuarryBlockEntity#queuedCount()}) over the last 100 ticks, its texture running along
 * the beam ({@link RobotBeamGeometry}).
 * <p>
 * A quarry that is not moving keeps its last synced state, so the arm stands still; only the
 * robot's path runs on the client clock. The arm and the outline reach far from the quarry: the
 * renderer draws off screen, in view while the camera is within {@link #VIEW_DISTANCE} of the box.
 */
public class QuarryRenderer implements BlockEntityRenderer<QuarryBlockEntity, QuarryRenderer.State> {
	private static final Identifier ARM_TEXTURE = texture("quarry_arm");
	private static final Identifier HEAD_TEXTURE = texture("quarry_head");
	private static final Identifier LASER_TEXTURE = texture("laser_stripes");
	private static final Identifier ROBOT_TEXTURE = texture("builder_robot");
	/** Blocks from the camera to the nearest point of the box within which the quarry is drawn. */
	static final int VIEW_DISTANCE = 96;

	/** The laser's power while each quarry has its robot. Weak: a quarry that leaves the world takes its own with it. */
	private final Map<QuarryBlockEntity, PowerAverage> averages = new WeakHashMap<>();

	public QuarryRenderer(BlockEntityRendererProvider.Context context) {
	}

	private static Identifier texture(String name) {
		return GoodOldTimes.id("textures/entity/factory/" + name + ".png");
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(QuarryBlockEntity quarry, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(quarry, state, partialTicks, cameraPosition, breakProgress);
		state.arm = new ArrayList<>();
		state.head = new ArrayList<>();
		state.lasers = new ArrayList<>();
		state.robot = new ArrayList<>();
		state.beamFrom = null;
		state.beamTo = null;
		QuarryArea box = quarry.box();
		if (box == null || quarry.phase() == QuarryBlockEntity.Phase.DIG) {
			averages.remove(quarry);
		}
		if (box == null) {
			return;
		}
		BlockPos pos = quarry.getBlockPos();
		Level level = quarry.getLevel();
		if (quarry.phase() == QuarryBlockEntity.Phase.DIG) {
			double[][] arm = QuarryRenderGeometry.arm(box, pos.getY(), quarry.headX(), quarry.headY(), quarry.headZ());
			add(state.arm, arm[QuarryRenderGeometry.X_BEAM], pos, level, state.lightCoords);
			add(state.arm, arm[QuarryRenderGeometry.Z_BEAM], pos, level, state.lightCoords);
			add(state.arm, arm[QuarryRenderGeometry.UPRIGHT], pos, level, state.lightCoords);
			add(state.head, arm[QuarryRenderGeometry.HEAD], pos, level, state.lightCoords);
			return;
		}
		for (double[] edge : QuarryRenderGeometry.outline(box)) {
			for (double[] piece : QuarryRenderGeometry.pieces(edge)) {
				state.lasers.add(new Piece(relative(piece, pos), LightCoordsUtil.FULL_BRIGHT));
			}
		}
		PowerAverage average = averages.computeIfAbsent(quarry, key -> new PowerAverage());
		if (level != null) {
			average.advance(level.getGameTime(), RobotBeamGeometry.power(quarry.queuedCount()));
		}
		double time = level == null ? 0.0 : level.getGameTime() + (double) partialTicks;
		double[] centre = QuarryRenderGeometry.robot(box, pos.asLong(), time);
		double half = QuarryRenderGeometry.ROBOT / 2;
		add(state.robot, new double[] {centre[0] - half, centre[1] - half, centre[2] - half,
				centre[0] + half, centre[1] + half, centre[2] + half}, pos, level, state.lightCoords);
		QuarryArea.Cell queued = quarry.queuedCell();
		if (queued != null) {
			state.beamFrom = new Vec3(centre[0] - pos.getX(), centre[1] - pos.getY(), centre[2] - pos.getZ());
			state.beamTo = BuilderRenderer.centre(queued, pos);
			state.beamLevel = RobotBeamGeometry.level(average.mean());
			state.beamStage = RobotBeamGeometry.stage(time);
		}
	}

	/** The box's one-block pieces, relative to the quarry, each lit by the block of its low corner. */
	private static void add(List<Piece> pieces, double[] box, BlockPos pos, @Nullable Level level, int fallback) {
		for (double[] piece : QuarryRenderGeometry.pieces(box)) {
			pieces.add(new Piece(relative(piece, pos), RenderBoxes.light(level, piece[0], piece[1], piece[2], fallback)));
		}
	}

	private static float[] relative(double[] box, BlockPos pos) {
		return new float[] {(float) (box[0] - pos.getX()), (float) (box[1] - pos.getY()), (float) (box[2] - pos.getZ()),
				(float) (box[3] - pos.getX()), (float) (box[4] - pos.getY()), (float) (box[5] - pos.getZ())};
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		submit(collector, poseStack, ARM_TEXTURE, state.arm);
		submit(collector, poseStack, HEAD_TEXTURE, state.head);
		submit(collector, poseStack, LASER_TEXTURE, state.lasers);
		submit(collector, poseStack, ROBOT_TEXTURE, state.robot);
		Vec3 from = state.beamFrom;
		Vec3 to = state.beamTo;
		if (from != null && to != null) {
			BuilderRenderer.line(collector, poseStack, LaserRenderer.beam(state.beamStage),
					RenderTypes.entitySolid(BuilderRenderer.laser(state.beamLevel)), from, to);
		}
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
		return VIEW_DISTANCE;
	}

	/** In view while the camera is near the quarry, any point of its box, or the arm down to the head. */
	@Override
	public boolean shouldRender(QuarryBlockEntity quarry, Vec3 cameraPosition) {
		BlockPos pos = quarry.getBlockPos();
		QuarryArea box = quarry.box();
		double minX = pos.getX();
		double minY = pos.getY();
		double minZ = pos.getZ();
		double maxX = pos.getX() + 1.0;
		double maxY = pos.getY() + 1.0;
		double maxZ = pos.getZ() + 1.0;
		if (box != null) {
			minX = Math.min(minX, box.xMin());
			minY = Math.min(minY, box.yMin());
			minZ = Math.min(minZ, box.zMin());
			maxX = Math.max(maxX, box.xMax() + 1.0);
			maxY = Math.max(maxY, box.yMax() + 1.0);
			maxZ = Math.max(maxZ, box.zMax() + 1.0);
		}
		if (quarry.phase() == QuarryBlockEntity.Phase.DIG) {
			minY = Math.min(minY, quarry.headY());
		}
		Vec3 nearest = new Vec3(Math.clamp(cameraPosition.x, minX, maxX), Math.clamp(cameraPosition.y, minY, maxY),
				Math.clamp(cameraPosition.z, minZ, maxZ));
		return nearest.closerThan(cameraPosition, getViewDistance());
	}

	public static final class State extends BlockEntityRenderState {
		/** Pieces of the beams and the upright, of the head, of the outline and of the robot. */
		public List<Piece> arm = List.of();
		public List<Piece> head = List.of();
		public List<Piece> lasers = List.of();
		public List<Piece> robot = List.of();
		/** Ends of the robot's beam, relative to the quarry; null when there is none. */
		public @Nullable Vec3 beamFrom;
		public @Nullable Vec3 beamTo;
		/** Texture number of the beam, 1 to 4, and the place of its running texture. */
		public int beamLevel = 1;
		public int beamStage;
	}
}
