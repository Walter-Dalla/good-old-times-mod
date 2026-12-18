package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.portalgun.CubeEntity;
import com.goodoldtimes.portalgun.PortalGunCubes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/**
 * Draws a test cube ({@code docs/modpack/portal-gun-dispositivos.md}, section "Cubos") as the item
 * model of its kind, the size of its box: 0.925 free, the stored size inside a vent. It is turned by
 * its yaw, its lens looking where the cube looks, and then rolled by {@link CubeEntity#pitch()}
 * around the diagonal between its right and its back, as the original rolled it. A lit prism cube is
 * drawn at full brightness.
 */
public class CubeRenderer extends EntityRenderer<CubeEntity, CubeRenderer.State> {
	/** The original's shadow under a cube. */
	private static final float SHADOW = 0.5F;
	/** The roll's axis, in the cube's own turn: the horizontal diagonal. */
	private static final float DIAGONAL = (float) Math.sqrt(0.5);

	private final ItemModelResolver itemModelResolver;

	public CubeRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.itemModelResolver = context.getItemModelResolver();
		this.shadowRadius = SHADOW;
	}

	/** The item model of the cube's kind, whether it is lit or stored, and its two angles. */
	public static class State extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		boolean lit;
		boolean stored;
		float yaw;
		float roll;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CubeEntity cube, State state, float partialTick) {
		super.extractRenderState(cube, state, partialTick);
		itemModelResolver.updateForNonLiving(state.item, new ItemStack(PortalGunCubes.cube(cube.kind())), ItemDisplayContext.NONE, cube);
		state.lit = cube.isLit();
		state.stored = cube.isStored();
		state.yaw = cube.getYRot(partialTick);
		state.roll = cube.pitch();
	}

	@Override
	protected float getShadowRadius(State state) {
		return state.stored ? 0.0F : super.getShadowRadius(state);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.0F, state.boundingBoxHeight / 2.0F, 0.0F);
		poseStack.rotateDegrees(Axis.YP, 180.0F - state.yaw);
		// The original rolled a model with its lens to the south about (1, 0, 1); ours faces north, half a turn away.
		poseStack.rotate(new Quaternionf().rotationAxis((float) Math.toRadians(-state.roll), DIAGONAL, 0.0F, DIAGONAL));
		int light = state.lit ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords;
		submitCentred(state.item, state.boundingBoxWidth, poseStack, collector, light, state.outlineColor);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	/**
	 * Submits an item model centred on the pose's origin, scaled so that its width is {@code width}
	 * blocks. Shared with {@link RadioRenderer}.
	 */
	static void submitCentred(ItemStackRenderState item, float width, PoseStack poseStack, SubmitNodeCollector collector, int light,
			int outline) {
		if (item.isEmpty()) {
			return;
		}
		AABB box = item.getModelBoundingBox();
		float scale = box.getXsize() > 0.0 ? (float) (width / box.getXsize()) : 1.0F;
		poseStack.pushPose();
		poseStack.scale(scale, scale, scale);
		poseStack.translate(-(box.minX + box.maxX) / 2.0, -(box.minY + box.maxY) / 2.0, -(box.minZ + box.maxZ) / 2.0);
		item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, outline);
		poseStack.popPose();
	}
}
