package com.goodoldtimes.client.portalgun;

import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.PortalBlockEntity;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalGunItem;
import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.ColourRule;
import com.goodoldtimes.portalgun.rule.PortalColour;
import com.goodoldtimes.portalgun.rule.PortalPlane;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Draws one cell of a portal ({@code docs/modpack/portal-gun-portais.md}, section Bloco do portal):
 * a plane just in front of the supporting block, turned by the cell's {@link PortalPlane}, in the
 * portal's colour and unlit. The cell shows its half of {@code portal_unlinked.png} while the
 * portal has no partner, else its half of the current frame of {@code portal_linked.png}. To a
 * player holding a gun of the portal's pair, a portal hidden behind blocks also shows its outline
 * through them.
 *
 * <p>While {@link PortalView} has an image of the other side ({@link PortalView.State#LIVE}), the cell
 * shows its half of three layers instead of the linked texture ({@link PortalViewGeometry}): a disc in
 * the fog's colour, the image inside the portal's oval, and over it the rim, in the portal's colour. The
 * corners of the cell show the wall.
 */
public class PortalRenderer implements BlockEntityRenderer<PortalBlockEntity, PortalRenderer.State> {
	private static final Identifier UNLINKED = texture("portal_unlinked");
	private static final Identifier LINKED = texture("portal_linked");
	private static final Identifier OUTLINE = texture("portal_outline");
	private static final Identifier RIM_TOP = texture("portal_rim_top");
	private static final Identifier RIM_BOTTOM = texture("portal_rim_bottom");
	/** Frames of {@code portal_linked.png}, one above the other. */
	private static final int FRAMES = 8;
	/** Game ticks each frame of the linked portal is shown. */
	private static final int TICKS_PER_FRAME = 2;
	/** From the cell's centre to the plane: 0.005 in front of the supporting block. */
	private static final float DEPTH = 0.495F;
	/** The same for the disc behind the image and for the rim over it: the distances the original draws its disc and its rim at. */
	private static final float DISC_DEPTH = 0.496F * 1.005F;
	private static final float RIM_DEPTH = DEPTH * 0.995F;
	/** The drawing order of the three layers of a portal with an image, and of the outline over them. */
	private static final int DISC_ORDER = 1;
	private static final int IMAGE_ORDER = 2;
	private static final int RIM_ORDER = 3;
	private static final int OUTLINE_ORDER = 4;
	/** The halves of the oval and of the disc, by whether the cell is the upper one in quad space. */
	private static final float[] UPPER_ELLIPSE = PortalViewGeometry.ellipse(true);
	private static final float[] LOWER_ELLIPSE = PortalViewGeometry.ellipse(false);
	private static final float[] UPPER_DISC = PortalViewGeometry.disc(true);
	private static final float[] LOWER_DISC = PortalViewGeometry.disc(false);
	/** Alpha of the portal and of its outline seen through blocks, as the original's. */
	private static final int SURFACE_ALPHA = (int) (0.98F * 255.0F);
	private static final int OUTLINE_ALPHA = (int) (0.75F * 255.0F);
	/** The view through the portal: untinted and opaque. */
	private static final int VIEW_COLOUR = 0xFFFFFFFF;
	/** Blocks from the camera to the cell's centre within which the portal is drawn. */
	static final int VIEW_DISTANCE = 65;

	public PortalRenderer(BlockEntityRendererProvider.Context context) {
	}

	private static Identifier texture(String name) {
		return GoodOldTimes.id("textures/entity/portalgun/" + name + ".png");
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(PortalBlockEntity portal, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(portal, state, partialTicks, cameraPosition, breakProgress);
		PortalColour colour = portal.colour();
		BlockPos pair = portal.pair();
		Level level = portal.getLevel();
		state.draw = portal.hasData() && colour != null && pair != null && level != null;
		if (!state.draw) {
			return;
		}
		ChannelKey key = portal.key();
		state.plane = portal.plane();
		state.rgb = ColourRule.tint(ColourRule.rgb(key.channel(), colour, key.player()), ColourRule.GAIN_PORTAL);
		state.linked = portal.linked();
		state.frame = (int) (level.getGameTime() / TICKS_PER_FRAME % FRAMES);
		if (!PortalView.capturing()) {
			PortalView.seen(portal, partialTicks);
		}
		PortalView.Shown shown = PortalView.shown(portal);
		state.view = shown.state();
		state.image = shown.image();
		state.outline = hiddenFromHolder(level, portal.getBlockPos(), pair, state.plane, key, partialTicks);
	}

	/**
	 * Whether the local player holds a gun of the portal's pair and a ray from the eyes to the
	 * portal's centre (between its two cells, near the supporting block) is stopped by a block that
	 * is not right in front of a portal.
	 */
	private static boolean hiddenFromHolder(Level level, BlockPos cell, BlockPos pair, PortalPlane plane, ChannelKey key,
			float partialTicks) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || !PortalGunHeld.isGun(player.getMainHandItem())
				|| !PortalGunItem.key(player.getMainHandItem(), player).equals(key)) {
			return false;
		}
		Vec3 centre = new Vec3((cell.getX() + pair.getX()) / 2.0 + centreX(plane), (cell.getY() + pair.getY()) / 2.0 + centreY(plane),
				(cell.getZ() + pair.getZ()) / 2.0 + centreZ(plane));
		BlockHitResult hit = level.clip(new ClipContext(player.getEyePosition(partialTicks), centre, ClipContext.Block.OUTLINE,
				ClipContext.Fluid.NONE, player));
		if (hit.getType() == HitResult.Type.MISS) {
			return false;
		}
		return !level.getBlockState(hit.getBlockPos().relative(hit.getDirection())).is(PortalGun.PORTAL);
	}

	/** Where in the cell the portal's centre sits along x: near the supporting block on an x wall. */
	private static double centreX(PortalPlane plane) {
		if (plane.set() == PortalPlane.WALL && plane.type() == 2) {
			return 0.95;
		}
		return plane.set() == PortalPlane.WALL && plane.type() == 4 ? 0.05 : 0.5;
	}

	private static double centreY(PortalPlane plane) {
		return switch (plane.set()) {
			case PortalPlane.CEILING -> 0.95;
			case PortalPlane.FLOOR -> 0.05;
			default -> 0.5;
		};
	}

	private static double centreZ(PortalPlane plane) {
		if (plane.set() == PortalPlane.WALL && plane.type() == 1) {
			return 0.05;
		}
		return plane.set() == PortalPlane.WALL && plane.type() == 3 ? 0.95 : 0.5;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (!state.draw) {
			return;
		}
		PortalPlane plane = state.plane;
		poseStack.pushPose();
		poseStack.translate(0.5F, 0.5F, 0.5F);
		// The plane starts on the cell's -z side and is turned onto its wall, floor or ceiling.
		poseStack.rotateDegrees(Axis.YN, 90.0F * (plane.type() - 1));
		int tilt = switch (plane.set()) {
			case PortalPlane.CEILING -> 1;
			case PortalPlane.FLOOR -> -1;
			default -> 0;
		};
		poseStack.rotateDegrees(Axis.XP, 90.0F * tilt);
		int surface = SURFACE_ALPHA << 24 | state.rgb;
		boolean live = state.view == PortalView.State.LIVE;
		if (live) {
			// Before the ceiling's extra half turn, as the original: there the top cell is the lower one.
			submitView(plane.top() != (plane.set() == PortalPlane.CEILING), state.image, poseStack, collector, camera);
		}
		if (plane.set() == PortalPlane.CEILING) {
			poseStack.rotateDegrees(Axis.ZP, -90.0F * (plane.type() - 1));
			if (plane.type() != 2 && plane.type() != 4) {
				poseStack.rotateDegrees(Axis.ZN, 90.0F * (plane.type() + 1));
			} else {
				poseStack.rotateDegrees(Axis.ZN, 90.0F * (plane.type() - 1));
			}
		}
		// The upper half of each texture is the top cell's.
		float half = plane.top() ? 0.0F : 0.5F;
		if (live) {
			collector.order(RIM_ORDER).submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(plane.top() ? RIM_TOP : RIM_BOTTOM),
					(pose, out) -> quad(pose, out, RIM_DEPTH, surface, 0.0F, 1.0F, false));
		} else if (state.linked) {
			float v0 = (state.frame + half) / FRAMES;
			float v1 = v0 + 0.5F / FRAMES;
			collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(LINKED),
					(pose, out) -> quad(pose, out, DEPTH, surface, v0, v1, false));
		} else {
			collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(UNLINKED),
					(pose, out) -> quad(pose, out, DEPTH, surface, half, half + 0.5F, false));
		}
		if (state.outline) {
			int outline = OUTLINE_ALPHA << 24 | state.rgb;
			collector.order(OUTLINE_ORDER).submitCustomGeometry(poseStack, RenderTypes.textSeeThrough(OUTLINE),
					(pose, out) -> quad(pose, out, DEPTH, outline, half, half + 0.5F, true));
		}
		poseStack.popPose();
	}

	/** The cell's half of the fog-coloured disc and, over it, of the image inside the oval. */
	private static void submitView(boolean upper, Identifier image, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		Vector4f fog = camera.fogData.color;
		int disc = ARGB.colorFromFloat(1.0F, fog.x, fog.y, fog.z);
		collector.order(DISC_ORDER).submitCustomGeometry(poseStack, RenderTypes.debugQuads(),
				(pose, out) -> disc(pose, out, upper ? UPPER_DISC : LOWER_DISC, disc));
		collector.order(IMAGE_ORDER).submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(image),
				(pose, out) -> image(pose, out, upper ? UPPER_ELLIPSE : LOWER_ELLIPSE));
	}

	/** Quads of x, y per corner, in one colour. */
	private static void disc(PoseStack.Pose pose, VertexConsumer out, float[] corners, int argb) {
		for (int i = 0; i < corners.length; i += 2) {
			out.addVertex(pose, corners[i], corners[i + 1], -DISC_DEPTH).setColor(argb);
		}
	}

	/**
	 * Quads of x, y, u, v per corner, with the view's image. The render type still shades by the normal (a
	 * wall along x would come out at 0.74 of the image), so every corner says it looks up, which is full light.
	 */
	private static void image(PoseStack.Pose pose, VertexConsumer out, float[] corners) {
		for (int i = 0; i < corners.length; i += 4) {
			corner(pose, out, corners[i], corners[i + 1], DEPTH, corners[i + 2], corners[i + 3], VIEW_COLOUR).setNormal(0.0F, 1.0F, 0.0F);
		}
	}

	/** The whole cell, facing into it; with {@code bothFaces} also facing the supporting block. */
	private static void quad(PoseStack.Pose pose, VertexConsumer out, float depth, int argb, float v0, float v1, boolean bothFaces) {
		vertex(pose, out, -0.5F, 0.5F, depth, 0.0F, v0, argb, 1.0F);
		vertex(pose, out, -0.5F, -0.5F, depth, 0.0F, v1, argb, 1.0F);
		vertex(pose, out, 0.5F, -0.5F, depth, 1.0F, v1, argb, 1.0F);
		vertex(pose, out, 0.5F, 0.5F, depth, 1.0F, v0, argb, 1.0F);
		if (bothFaces) {
			vertex(pose, out, 0.5F, 0.5F, depth, 1.0F, v0, argb, -1.0F);
			vertex(pose, out, 0.5F, -0.5F, depth, 1.0F, v1, argb, -1.0F);
			vertex(pose, out, -0.5F, -0.5F, depth, 0.0F, v1, argb, -1.0F);
			vertex(pose, out, -0.5F, 0.5F, depth, 0.0F, v0, argb, -1.0F);
		}
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, float depth, float u, float v, int argb,
			float normalZ) {
		corner(pose, out, x, y, depth, u, v, argb).setNormal(pose, 0.0F, 0.0F, normalZ);
	}

	/** One corner, {@code depth} from the cell's centre toward the supporting block, all but its normal. */
	private static VertexConsumer corner(PoseStack.Pose pose, VertexConsumer out, float x, float y, float depth, float u, float v, int argb) {
		return out.addVertex(pose, x, y, -depth)
				.setColor(argb)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightCoordsUtil.FULL_BRIGHT);
	}

	@Override
	public int getViewDistance() {
		return VIEW_DISTANCE;
	}

	public static final class State extends BlockEntityRenderState {
		/** Whether the cell has its data; a cell without it draws nothing. */
		public boolean draw;
		public PortalPlane plane = new PortalPlane(PortalPlane.WALL, 1, false);
		/** The portal's colour at the drawing gain, 0xRRGGBB. */
		public int rgb;
		public boolean linked;
		/** Frame of the linked texture, 0 to 7. */
		public int frame;
		/** Whether the outline is drawn through the blocks that hide the portal. */
		public boolean outline;
		/** What the portal shows of the other side; with an image, its texture. */
		public PortalView.State view = PortalView.State.NONE;
		public @Nullable Identifier image;
	}
}
