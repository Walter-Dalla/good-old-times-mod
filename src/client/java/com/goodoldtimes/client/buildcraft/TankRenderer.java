package com.goodoldtimes.client.buildcraft;

import com.goodoldtimes.buildcraft.TankBlockEntity;
import com.goodoldtimes.buildcraft.factory.TankColumn;
import com.mojang.blaze3d.vertex.PoseStack;

import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the liquid a tank block holds, as the 1.2.5 tank renderer: one box of the liquid's still
 * sprite, inset on the four sides, from the block's floor up to the block's share of its own
 * capacity, in {@value #STAGES} height steps. Each block of a column draws only its own liquid.
 */
public class TankRenderer implements BlockEntityRenderer<TankBlockEntity, TankRenderer.State> {
	/** Height steps of the liquid; a full block is drawn at step {@value #STAGES} - 1. */
	static final int STAGES = 100;
	/** Inset of the liquid box on x and z, inside the glass. */
	static final float MIN_XZ = 0.135F;
	static final float MAX_XZ = 0.865F;

	public TankRenderer(BlockEntityRendererProvider.Context context) {
	}

	/** Height of the liquid in block units for {@code amount} units: {@code step / STAGES}. */
	static float height(int amount) {
		int clamped = Math.min(Math.max(amount, 0), TankColumn.CAPACITY);
		int step = (int) ((float) clamped / TankColumn.CAPACITY * (STAGES - 1));
		return step / (float) STAGES;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TankBlockEntity tank, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(tank, state, partialTicks, cameraPosition, breakProgress);
		state.sprite = null;
		FluidVariant fluid = tank.fluid();
		int amount = tank.amount();
		if (amount <= 0 || fluid.isBlank()) {
			return;
		}
		state.height = height(amount);
		if (state.height <= 0.0F) {
			return;
		}
		state.sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
				.get(fluid.getFluid().defaultFluidState()).stillMaterial().sprite();
		int colour = tank.getLevel() instanceof ClientLevel level
				? FluidVariantRendering.getColor(fluid, level, tank.getBlockPos())
				: FluidVariantRendering.getColor(fluid);
		state.colour = 0xFF000000 | colour;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		TextureAtlasSprite sprite = state.sprite;
		if (sprite == null) {
			return;
		}
		float[] bounds = {MIN_XZ, 0.0F, MIN_XZ, MAX_XZ, state.height, MAX_XZ};
		int colour = state.colour;
		int light = state.lightCoords;
		collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(sprite.atlasLocation()),
				(pose, out) -> FluidPipeRenderer.box(pose, out, sprite, colour, light, bounds));
	}

	public static final class State extends BlockEntityRenderState {
		/** Still sprite of the liquid; null draws nothing. */
		public @Nullable TextureAtlasSprite sprite;
		/** Opaque ARGB tint of the liquid. */
		public int colour = -1;
		/** Top of the liquid, in block units. */
		public float height;
	}
}
