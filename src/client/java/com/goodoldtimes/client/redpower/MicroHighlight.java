package com.goodoldtimes.client.redpower;

import java.util.List;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.redpower.MicroPart;
import com.goodoldtimes.redpower.MicroPlacement;
import com.goodoldtimes.redpower.RedPowerMicro;
import com.goodoldtimes.redpower.micro.MicroAim;
import com.goodoldtimes.redpower.micro.MicroGeometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadView;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * What the aim shows: the outline and the cracks of the part aimed at, and, with a microblock in hand, the
 * regions of the face and the part where a click would put it.
 * Spec: {@code docs/modpack/redpower-2-hospedeiro.md}, § Mira e prévia.
 */
final class MicroHighlight {
	/** How far off the surface the lines and the preview are, so that they do not fight with it. */
	private static final double OFF = 0.002;
	private static final int GRID_COLOUR = ARGB.black(230);
	/** The original's lines are 3 wide, and the game's outline of then was 2. */
	private static final float GRID_WIDTH = 1.5F;
	private static final float PREVIEW_STRENGTH = 0.8F;

	private record Grid(BlockPos pos, List<MicroAim.Line> lines, float width) {
	}

	/** A part not placed yet, with the light there. */
	private record Preview(BlockPos pos, Mesh box, float[] lightByFace) {
	}

	private record Cracks(BlockPos pos, Mesh box, int stage, boolean transparent) {
	}

	// Of this frame, worked out where the game works out its outline.
	private static @Nullable Grid grid;
	private static @Nullable Preview preview;
	private static @Nullable Cracks cracks;

	private MicroHighlight() {
	}

	static void register() {
		LevelRenderEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register(MicroHighlight::extract);
		LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register(MicroHighlight::submit);
	}

	private static void extract(LevelExtractionContext context, @Nullable HitResult target) {
		grid = null;
		preview = null;
		cracks = null;
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		// Without an outline of the game, as with the interface hidden, there is nothing of ours either.
		if (context.levelState().blockOutlineRenderState == null || player == null || client.gameMode == null
				|| !(target instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		boolean mining = client.gameMode.isDestroying();
		if (context.level().getBlockEntity(hit.getBlockPos()) instanceof MicroHostBlockEntity host) {
			outlineThePart(context, player, host, mining ? client.gameMode.getDestroyStage() : -1);
		}
		// A jacketed wire carries its material the same way, and shows no lines.
		MicroPart held = player.getMainHandItem().is(RedPowerMicro.ITEM) ? player.getMainHandItem().get(RedPowerMicro.PART) : null;
		if (!mining && held != null) {
			showThePlacement(context.level(), player, hit, held, client.getWindow().getAppropriateLineWidth() * GRID_WIDTH);
		}
	}

	private static void outlineThePart(LevelExtractionContext context, LocalPlayer player, MicroHostBlockEntity host, int stage) {
		float partialTick = context.deltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 eyes = player.getEyePosition(partialTick);
		MicroAim.Hit hit = host.aimed(eyes, eyes.add(player.getViewVector(partialTick).scale(player.blockInteractionRange() + 1.0)));
		MicroGeometry.Box box = hit == null ? null : host.box(hit.place());
		if (box == null) {
			return;
		}
		MicroPart part = host.coverAt(hit.place());
		BlockOutlineRenderState outline = context.levelState().blockOutlineRenderState;
		context.levelState().blockOutlineRenderState = new BlockOutlineRenderState(outline.pos(), outline.isTranslucent(), outline.highContrast(),
				Shapes.box(box.x0(), box.y0(), box.z0(), box.x1(), box.y1(), box.z1()));
		// The cracks of a core are not drawn yet: docs/modpack/redpower-2-hospedeiro.md, § Contrato do núcleo.
		if (stage >= 0 && part != null) {
			cracks = new Cracks(host.getBlockPos(), MicroModels.box(hit.place(), part), stage, outline.isTranslucent());
		}
	}

	private static void showThePlacement(ClientLevel level, LocalPlayer player, BlockHitResult hit, MicroPart held, float width) {
		Direction face = hit.getDirection();
		Vec3 at = hit.getLocation().subtract(Vec3.atLowerCornerOf(hit.getBlockPos())).add(face.getUnitVec3().scale(OFF));
		grid = new Grid(hit.getBlockPos(), MicroAim.faceRegions(held.shape().family(), face.get3DDataValue(), at.get(face.getAxis())), width);
		MicroPlacement.Target target = MicroPlacement.find(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		if (target != null) {
			float light = PREVIEW_STRENGTH * Lightmap.getBrightness(level.dimensionType(), level.getMaxLocalRawBrightness(target.pos()));
			float[] lightByFace = new float[Direction.values().length];
			for (Direction direction : Direction.values()) {
				lightByFace[direction.get3DDataValue()] = light * level.cardinalLighting().byFace(direction);
			}
			preview = new Preview(target.pos(), MicroModels.box(target.place(), held), lightByFace);
		}
	}

	/** The grid takes the place of the game's outline, and the preview comes after it: the lines show through. */
	private static boolean submit(LevelSubmitContext context, BlockOutlineRenderState outline) {
		Cracks cracks = MicroHighlight.cracks;
		if (cracks != null) {
			at(context, cracks.pos, poseStack ->
					context.submitNodeCollector().submitBreakingBlockModel(poseStack, List.of(), cracks.box, cracks.stage, cracks.transparent));
		}
		Preview preview = MicroHighlight.preview;
		if (preview != null) {
			Vec3 eye = context.levelState().cameraRenderState.pos.subtract(Vec3.atLowerCornerOf(preview.pos));
			at(context, preview.pos, poseStack -> context.submitNodeCollector().order(1).submitCustomGeometry(poseStack,
					RenderTypes.energySwirl(TextureAtlas.LOCATION_BLOCKS, 0, 0), (pose, out) -> preview.box.forEach(quad -> draw(pose, out, quad, eye, preview.lightByFace))));
		}
		Grid grid = MicroHighlight.grid;
		if (grid == null) {
			return true;
		}
		at(context, grid.pos, poseStack -> context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.linesTranslucentNoDepthWrite(),
				(pose, out) -> grid.lines.forEach(line -> draw(pose, out, line, grid.width))));
		return false;
	}

	private static void at(LevelSubmitContext context, BlockPos pos, Consumer<PoseStack> submit) {
		Vec3 camera = context.levelState().cameraRenderState.pos;
		PoseStack poseStack = context.poseStack();
		poseStack.pushPose();
		poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
		submit.accept(poseStack);
		poseStack.popPose();
	}

	/** Its light adds to what is behind, so only the faces turned to the eye count. */
	private static void draw(PoseStack.Pose pose, VertexConsumer out, QuadView quad, Vec3 eye, float[] lightByFace) {
		Direction face = quad.nominalFace();
		Vec3 outwards = face.getUnitVec3();
		if (eye.subtract(quad.x(0), quad.y(0), quad.z(0)).dot(outwards) <= 0) {
			return;
		}
		float light = lightByFace[face.get3DDataValue()];
		int colour = ARGB.colorFromFloat(1, light, light, light);
		for (int i = 0; i < 4; i++) {
			out.addVertex(pose, (float) (quad.x(i) + outwards.x * OFF), (float) (quad.y(i) + outwards.y * OFF), (float) (quad.z(i) + outwards.z * OFF))
					.setColor(colour)
					.setUv(quad.u(i), quad.v(i))
					.setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(LightCoordsUtil.FULL_BRIGHT)
					.setNormal(pose, (float) outwards.x, (float) outwards.y, (float) outwards.z);
		}
	}

	private static void draw(PoseStack.Pose pose, VertexConsumer out, MicroAim.Line line, float width) {
		Vec3 from = new Vec3(line.x0(), line.y0(), line.z0());
		Vec3 to = new Vec3(line.x1(), line.y1(), line.z1());
		Vec3 along = to.subtract(from).normalize();
		for (Vec3 end : List.of(from, to)) {
			out.addVertex(pose, (float) end.x, (float) end.y, (float) end.z)
					.setColor(GRID_COLOUR)
					.setNormal(pose, (float) along.x, (float) along.y, (float) along.z)
					.setLineWidth(width);
		}
	}
}
