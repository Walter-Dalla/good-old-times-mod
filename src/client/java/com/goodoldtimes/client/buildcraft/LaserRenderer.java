package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.LaserBlock;
import com.goodoldtimes.buildcraft.LaserBlockEntity;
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
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the laser's beam from the block entity's synced state, as the 3.1.5 energy laser: a beam
 * one pixel thick from {@link LaserBlockEntity#BEAM_START} out of the block's centre along its
 * facing to the synced end point on the assembly table, made of a box one block long repeated
 * along it (the last one cut to what remains), unlit. The texture follows the mean power of the
 * beam's last 100 ticks ({@link LaserBlockEntity#meanPower()}): {@code energy_laser_1} up to 1 MJ,
 * {@code _2} up to 2, {@code _3} up to 3, {@code _4} above. The box's texture start slides along the sheet, one of {@link #STAGES} places
 * every {@link #STAGE_TICKS} ticks, so the beam seems to flow, as the original's did.
 * <p>
 * No beam while the laser has no target. The beam reaches a few blocks out: the renderer draws
 * off screen, in view while the camera is within the view distance of the box holding the beam.
 */
public class LaserRenderer implements BlockEntityRenderer<LaserBlockEntity, LaserRenderer.State> {
	private static final Identifier[] TEXTURES = {texture(1), texture(2), texture(3), texture(4)};
	/** Size of each texture, in pixels. */
	private static final int SHEET_WIDTH = 64;
	private static final int SHEET_HEIGHT = 32;
	/** Places of the box's texture start along the sheet, from {@link #STAGES} pixels in down to 1. */
	static final int STAGES = 40;
	/** Ticks each place lasts. */
	static final int STAGE_TICKS = 3;
	/** Shortest last piece drawn. */
	private static final float MIN_REST = 1.0e-4F;

	private final ModelPart[] beams = new ModelPart[STAGES];

	public LaserRenderer(BlockEntityRendererProvider.Context context) {
		for (int i = 0; i < STAGES; i++) {
			MeshDefinition mesh = new MeshDefinition();
			mesh.getRoot().addOrReplaceChild("beam", CubeListBuilder.create().texOffs(STAGES - i, 0).addBox(0.0F, -0.5F, -0.5F, 16.0F, 1.0F, 1.0F),
					PartPose.ZERO);
			beams[i] = LayerDefinition.create(mesh, SHEET_WIDTH, SHEET_HEIGHT).bakeRoot();
		}
	}

	private static Identifier texture(int level) {
		return GoodOldTimes.id("textures/entity/silicon/energy_laser_" + level + ".png");
	}

	/** Texture number, 1 to 4, for the mean MJ a tick. */
	static int textureLevel(float meanPower) {
		if (meanPower <= 1.0F) {
			return 1;
		}
		if (meanPower <= 2.0F) {
			return 2;
		}
		return meanPower <= 3.0F ? 3 : 4;
	}

	/** Index of the beam box shown at {@code time} ticks. */
	static int stage(double time) {
		return (int) Math.floorMod((long) Math.floor(time / STAGE_TICKS), (long) STAGES);
	}

	/** The beam's start relative to the laser's block: the centre, {@link LaserBlockEntity#BEAM_START} along {@code facing}. */
	static Vec3 start(Direction facing) {
		return new Vec3(0.5 + facing.getStepX() * LaserBlockEntity.BEAM_START, 0.5 + facing.getStepY() * LaserBlockEntity.BEAM_START,
				0.5 + facing.getStepZ() * LaserBlockEntity.BEAM_START);
	}

	private static Direction facing(LaserBlockEntity laser) {
		BlockState state = laser.getBlockState();
		return state.hasProperty(LaserBlock.FACING) ? state.getValue(LaserBlock.FACING) : Direction.UP;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(LaserBlockEntity laser, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(laser, state, partialTicks, cameraPosition, breakProgress);
		state.from = null;
		state.to = null;
		if (laser.target() == null) {
			return;
		}
		BlockPos pos = laser.getBlockPos();
		state.from = start(facing(laser));
		state.to = new Vec3(laser.beamX() - pos.getX(), laser.beamY() - pos.getY(), laser.beamZ() - pos.getZ());
		state.texture = textureLevel(laser.meanPower());
		Level level = laser.getLevel();
		state.stage = stage(level == null ? 0.0 : level.getGameTime() + (double) partialTicks);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		Vec3 from = state.from;
		Vec3 to = state.to;
		if (from == null || to == null) {
			return;
		}
		Vec3 beam = to.subtract(from);
		double length = beam.length();
		if (length < 1.0e-6) {
			return;
		}
		// Turned as the old laser: about y towards the end's horizontal direction, then about z up to it.
		float yaw = (float) Math.toDegrees(Math.atan2(beam.z, beam.x));
		float pitch = (float) Math.toDegrees(Math.atan2(beam.y, Math.sqrt(beam.x * beam.x + beam.z * beam.z)));
		ModelPart part = beams[state.stage];
		RenderType renderType = RenderTypes.entitySolid(TEXTURES[state.texture - 1]);
		poseStack.pushPose();
		poseStack.translate(from.x, from.y, from.z);
		poseStack.rotate(Axis.YP.rotationDegrees(-yaw));
		poseStack.rotate(Axis.ZP.rotationDegrees(pitch));
		int whole = (int) Math.floor(length);
		for (int i = 0; i < whole; i++) {
			collector.submitModelPart(part, poseStack, renderType, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, null);
			poseStack.translate(1.0F, 0.0F, 0.0F);
		}
		float rest = (float) (length - whole);
		if (rest > MIN_REST) {
			poseStack.scale(rest, 1.0F, 1.0F);
			collector.submitModelPart(part, poseStack, renderType, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, null);
		}
		poseStack.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	/** In view while the camera is near the box holding the laser's block and the beam's end. */
	@Override
	public boolean shouldRender(LaserBlockEntity laser, Vec3 cameraPosition) {
		BlockPos pos = laser.getBlockPos();
		double minX = pos.getX();
		double minY = pos.getY();
		double minZ = pos.getZ();
		double maxX = pos.getX() + 1.0;
		double maxY = pos.getY() + 1.0;
		double maxZ = pos.getZ() + 1.0;
		if (laser.target() != null) {
			minX = Math.min(minX, laser.beamX());
			minY = Math.min(minY, laser.beamY());
			minZ = Math.min(minZ, laser.beamZ());
			maxX = Math.max(maxX, laser.beamX());
			maxY = Math.max(maxY, laser.beamY());
			maxZ = Math.max(maxZ, laser.beamZ());
		}
		Vec3 nearest = new Vec3(Math.clamp(cameraPosition.x, minX, maxX), Math.clamp(cameraPosition.y, minY, maxY),
				Math.clamp(cameraPosition.z, minZ, maxZ));
		return nearest.closerThan(cameraPosition, getViewDistance());
	}

	public static final class State extends BlockEntityRenderState {
		/** Ends of the beam relative to the laser's block; null with the beam off. */
		public @Nullable Vec3 from;
		public @Nullable Vec3 to;
		/** Texture number, 1 to 4. */
		public int texture = 1;
		/** Index of the beam box, 0 to {@link LaserRenderer#STAGES} - 1. */
		public int stage;
	}
}
