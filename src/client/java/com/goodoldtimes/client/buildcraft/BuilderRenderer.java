package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuilderBlockEntity;
import com.goodoldtimes.buildcraft.builders.Box;
import com.goodoldtimes.buildcraft.factory.QuarryArea;
import com.goodoldtimes.buildcraft.factory.QuarryArea.Cell;
import com.goodoldtimes.buildcraft.silicon.PowerAverage;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * Draws what the builder shows of its work, from the block entity's synced state, as the 3.1.5
 * builder did:
 * <ul>
 * <li>while it has a box, the box's twelve edges as striped lasers (the filler's and the quarry
 * outline's, {@link MarkRenderer#boxLines}), unlit;</li>
 * <li>while it follows a path, a line in {@code path_stripes.png} from the centre of each point to
 * the centre of the next ({@link BuilderBlockEntity#path()}), unlit;</li>
 * <li>while a build is under way, the robot, a cube on the original sheet {@code builder_robot.png}
 * lit by the block it is in, the same on its six faces ({@link #robot}), drifting inside the box
 * on a path of its own (the quarry robot's, {@link QuarryRenderGeometry#robot}: cosmetic, on the
 * client clock), and, while it has a target, its energy laser from the robot to the target cell's
 * centre. The laser's texture grows with the robot's queue, by the mean of its last 100
 * ticks, as the original's: {@code energy_laser_1} up to a quarter full, then {@code _2},
 * {@code _3} and {@code _4}, and the texture runs along the beam ({@link RobotBeamGeometry}).</li>
 * </ul>
 * Lines and lasers are the original laser model: a box one pixel thick and one block long repeated
 * along the line, the last one cut to what remains.
 * <p>
 * The box and the path reach far from the builder: the renderer draws off screen, in view while
 * the camera is within {@link QuarryRenderer#VIEW_DISTANCE} of the box or the path.
 */
public class BuilderRenderer implements BlockEntityRenderer<BuilderBlockEntity, BuilderRenderer.State> {
	private static final Identifier STRIPES = GoodOldTimes.id("textures/entity/factory/laser_stripes.png");
	private static final Identifier PATH_STRIPES = GoodOldTimes.id("textures/entity/factory/path_stripes.png");
	private static final Identifier ROBOT = GoodOldTimes.id("textures/entity/factory/builder_robot.png");
	private static final Identifier[] ENERGY_LASERS = {energyLaser(1), energyLaser(2), energyLaser(3), energyLaser(4)};
	/** Size of the path's texture and of the robot's sheet, in pixels. */
	private static final int SHEET_WIDTH = 64;
	private static final int SHEET_HEIGHT = 32;
	/** Shortest last piece of a line drawn. */
	private static final float MIN_REST = 1.0e-4F;

	/**
	 * The direction of the first of the two lights that shade a level, the same in the overworld and
	 * in the Nether, where the second one comes from below. Longer than one on purpose: the shader
	 * does not normalize it and caps the light, so this normal is lit in full in both.
	 */
	private static final Vector3fc LIT_NORMAL = new Vector3f(0.2F, 1.0F, -0.7F);
	/** The robot's cube, half a block wide, centred on the origin. */
	private static final ModelPart ROBOT_BOX = robotBox();

	/** One block of the path's line; its texture does not run, as in the original. */
	private final ModelPart pathBeam;
	/** The laser's power while each builder has its robot. Weak: a builder that leaves the world takes its own with it. */
	private final Map<BuilderBlockEntity, PowerAverage> averages = new WeakHashMap<>();

	public BuilderRenderer(BlockEntityRendererProvider.Context context) {
		this.pathBeam = pathBeam();
	}

	/** The energy laser's texture, 1 (weakest) to 4. */
	static Identifier laser(int level) {
		return ENERGY_LASERS[level - 1];
	}

	private static Identifier energyLaser(int level) {
		return GoodOldTimes.id("textures/entity/silicon/energy_laser_" + level + ".png");
	}

	/** One block of line along +x, one pixel thick, centred on the x axis. */
	private static ModelPart pathBeam() {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("beam", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -0.5F, -0.5F, 16.0F, 1.0F, 1.0F),
				PartPose.ZERO);
		return LayerDefinition.create(mesh, SHEET_WIDTH, SHEET_HEIGHT).bakeRoot();
	}

	private static ModelPart robotBox() {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("robot", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F),
				PartPose.ZERO);
		return LayerDefinition.create(mesh, SHEET_WIDTH, SHEET_HEIGHT).bakeRoot();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(BuilderBlockEntity builder, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(builder, state, partialTicks, cameraPosition, breakProgress);
		BlockPos pos = builder.getBlockPos();
		Level level = builder.getLevel();
		Box box = builder.box();
		List<Piece> lasers = new ArrayList<>();
		for (double[] line : MarkRenderer.boxLines(box)) {
			for (double[] piece : QuarryRenderGeometry.pieces(line)) {
				lasers.add(new Piece(relative(piece, pos), LightCoordsUtil.FULL_BRIGHT));
			}
		}
		state.lasers = lasers;
		List<Vec3[]> lines = new ArrayList<>();
		List<Cell> path = builder.path();
		for (int i = 1; i < path.size(); i++) {
			lines.add(new Vec3[] {centre(path.get(i - 1), pos), centre(path.get(i), pos)});
		}
		state.path = lines;
		state.robot = null;
		state.beamFrom = null;
		state.beamTo = null;
		if (box == null || builder.done()) {
			averages.remove(builder);
			return;
		}
		PowerAverage average = averages.computeIfAbsent(builder, key -> new PowerAverage());
		if (level != null) {
			average.advance(level.getGameTime(), RobotBeamGeometry.power(builder.queued()));
		}
		QuarryArea area = new QuarryArea(box.xMin(), box.yMin(), box.zMin(), box.xMax(), box.yMax(), box.zMax());
		double time = level == null ? 0.0 : level.getGameTime() + (double) partialTicks;
		double[] centre = QuarryRenderGeometry.robot(area, pos.asLong(), time);
		state.robot = new Vec3(centre[0] - pos.getX(), centre[1] - pos.getY(), centre[2] - pos.getZ());
		state.robotLight = RenderBoxes.light(level, centre[0], centre[1], centre[2], state.lightCoords);
		Cell target = builder.target();
		if (target != null) {
			state.beamFrom = state.robot;
			state.beamTo = centre(target, pos);
			state.beamLevel = RobotBeamGeometry.level(average.mean());
			state.beamStage = RobotBeamGeometry.stage(time);
		}
	}

	/** Centre of the cell, relative to the block entity at {@code pos}. */
	static Vec3 centre(Cell cell, BlockPos pos) {
		return new Vec3(cell.x() - pos.getX() + 0.5, cell.y() - pos.getY() + 0.5, cell.z() - pos.getZ() + 0.5);
	}

	private static float[] relative(double[] box, BlockPos pos) {
		return new float[] {(float) (box[0] - pos.getX()), (float) (box[1] - pos.getY()), (float) (box[2] - pos.getZ()),
				(float) (box[3] - pos.getX()), (float) (box[4] - pos.getY()), (float) (box[5] - pos.getZ())};
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		boxes(collector, poseStack, STRIPES, state.lasers);
		if (state.robot != null) {
			robot(collector, poseStack, state.robot, state.robotLight);
		}
		RenderType stripes = RenderTypes.entitySolid(PATH_STRIPES);
		for (Vec3[] line : state.path) {
			line(collector, poseStack, pathBeam, stripes, line[0], line[1]);
		}
		Vec3 from = state.beamFrom;
		Vec3 to = state.beamTo;
		if (from != null && to != null) {
			line(collector, poseStack, LaserRenderer.beam(state.beamStage), RenderTypes.entitySolid(laser(state.beamLevel)), from, to);
		}
	}

	private static void boxes(SubmitNodeCollector collector, PoseStack poseStack, Identifier texture, List<Piece> pieces) {
		if (pieces.isEmpty()) {
			return;
		}
		collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(texture), (pose, out) -> {
			for (Piece piece : pieces) {
				RenderBoxes.box(pose, out, -1, piece.light(), piece.bounds());
			}
		});
	}

	/** The robot of the builder and of the quarry, its centre at {@code centre}. */
	static void robot(SubmitNodeCollector collector, PoseStack poseStack, Vec3 centre, int light) {
		poseStack.pushPose();
		poseStack.translate(centre.x, centre.y, centre.z);
		unshaded(collector, poseStack, ROBOT_BOX, ROBOT, light);
		poseStack.popPose();
	}

	/**
	 * Submits {@code part} with the same light on every face, as the original drew with the shading
	 * by direction off: every vertex carries {@link #LIT_NORMAL}, whatever the pose.
	 */
	static void unshaded(SubmitNodeCollector collector, PoseStack poseStack, ModelPart part, Identifier texture, int light) {
		collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(texture),
				(pose, out) -> part.visit(new PoseStack(), (partPose, path, index, cube) -> {
					for (ModelPart.Polygon face : cube.polygons) {
						for (ModelPart.Vertex vertex : face.vertices()) {
							out.addVertex(pose, vertex.worldX(), vertex.worldY(), vertex.worldZ())
									.setColor(-1)
									.setUv(vertex.u(), vertex.v())
									.setOverlay(OverlayTexture.NO_OVERLAY)
									.setLight(light)
									.setNormal(LIT_NORMAL.x(), LIT_NORMAL.y(), LIT_NORMAL.z());
						}
					}
				}));
	}

	/** The laser model from {@code from} to {@code to}, turned as the old laser: about y, then about z. */
	static void line(SubmitNodeCollector collector, PoseStack poseStack, ModelPart beam, RenderType renderType, Vec3 from, Vec3 to) {
		Vec3 along = to.subtract(from);
		double length = along.length();
		if (length < 1.0e-6) {
			return;
		}
		float yaw = (float) Math.toDegrees(Math.atan2(along.z, along.x));
		float pitch = (float) Math.toDegrees(Math.atan2(along.y, Math.sqrt(along.x * along.x + along.z * along.z)));
		poseStack.pushPose();
		poseStack.translate(from.x, from.y, from.z);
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

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return QuarryRenderer.VIEW_DISTANCE;
	}

	/** In view while the camera is near the builder's block, its box or any point of its path. */
	@Override
	public boolean shouldRender(BuilderBlockEntity builder, Vec3 cameraPosition) {
		BlockPos pos = builder.getBlockPos();
		double minX = pos.getX();
		double minY = pos.getY();
		double minZ = pos.getZ();
		double maxX = pos.getX() + 1.0;
		double maxY = pos.getY() + 1.0;
		double maxZ = pos.getZ() + 1.0;
		Box box = builder.box();
		if (box != null) {
			minX = Math.min(minX, box.xMin());
			minY = Math.min(minY, box.yMin());
			minZ = Math.min(minZ, box.zMin());
			maxX = Math.max(maxX, box.xMax() + 1.0);
			maxY = Math.max(maxY, box.yMax() + 1.0);
			maxZ = Math.max(maxZ, box.zMax() + 1.0);
		}
		for (Cell point : builder.path()) {
			minX = Math.min(minX, point.x());
			minY = Math.min(minY, point.y());
			minZ = Math.min(minZ, point.z());
			maxX = Math.max(maxX, point.x() + 1.0);
			maxY = Math.max(maxY, point.y() + 1.0);
			maxZ = Math.max(maxZ, point.z() + 1.0);
		}
		Vec3 nearest = new Vec3(Math.clamp(cameraPosition.x, minX, maxX), Math.clamp(cameraPosition.y, minY, maxY),
				Math.clamp(cameraPosition.z, minZ, maxZ));
		return nearest.closerThan(cameraPosition, getViewDistance());
	}

	public static final class State extends BlockEntityRenderState {
		/** Pieces of the box's striped lasers, relative to the builder. */
		public List<Piece> lasers = List.of();
		/** The robot's centre, relative to the builder, and its light; null when there is no robot. */
		public @Nullable Vec3 robot;
		public int robotLight;
		/** The path's segments, each {from, to}, relative to the builder. */
		public List<Vec3[]> path = List.of();
		/** Ends of the robot's laser, relative to the builder; null when there is none. */
		public @Nullable Vec3 beamFrom;
		public @Nullable Vec3 beamTo;
		/** Texture number of the robot's laser, 1 to 4, and the place of its running texture. */
		public int beamLevel = 1;
		public int beamStage;
	}
}
