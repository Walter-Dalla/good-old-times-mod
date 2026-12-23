package com.goodoldtimes.client.portalgun;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.PortalGunCubes;
import com.goodoldtimes.portalgun.RadioEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the radio ({@code docs/modpack/portal-gun-dispositivos.md}) as its item model, the size of its
 * box, with the dial looking along the entity's yaw: towards whoever placed it. Whether it plays
 * changes nothing in the drawing.
 */
public class RadioRenderer extends EntityRenderer<RadioEntity, RadioRenderer.State> {
	/** The original's shadow under the radio. */
	private static final float SHADOW = 0.3F;

	private final ItemModelResolver itemModelResolver;
	/**
	 * The radio item, made at the first drawing: the renderer is built at the first resource reload,
	 * before the item components are bound, and an {@code ItemStack} made there fails the reload.
	 */
	private @Nullable ItemStack stack;

	public RadioRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.itemModelResolver = context.getItemModelResolver();
		this.shadowRadius = SHADOW;
	}

	/** The radio's item model and its yaw. */
	public static class State extends EntityRenderState {
		final ItemStackRenderState item = new ItemStackRenderState();
		float yaw;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(RadioEntity radio, State state, float partialTick) {
		super.extractRenderState(radio, state, partialTick);
		if (stack == null) {
			stack = new ItemStack(PortalGunCubes.RADIO_ITEM);
		}
		itemModelResolver.updateForNonLiving(state.item, stack, ItemDisplayContext.NONE, radio);
		state.yaw = radio.getYRot(partialTick);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.0F, state.boundingBoxHeight / 2.0F, 0.0F);
		// The model's dial faces north: half a turn less the yaw points it along the entity's look.
		poseStack.rotateDegrees(Axis.YP, 180.0F - state.yaw);
		CubeRenderer.submitCentred(state.item, state.boundingBoxWidth, poseStack, collector, state.lightCoords, state.outlineColor);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}
}
