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
 * capacity, in {@value #STAGES} height steps; the lowest step is a thin film on the floor, so any
 * liquid at all shows. Each block of a column draws only its own liquid.
 */
public class TankRenderer implements BlockEntityRenderer<TankBlockEntity, TankRenderer.State> {
	/** Height steps of the liquid; a full block is drawn at step {@value #STAGES} - 1. */
	static final int STAGES = 100;
	/** Inset of the liquid box on x and z, inside the glass. */
	static final float MIN_XZ = 0.135F;
	static final float MAX_XZ = 0.865F;

	public TankRenderer(BlockEntityRendererProvider.Context context) {
	}

	/** Height of the thin film drawn at step 0, where the original drew a flat box on the floor. */
	static final float FILM = 0.01F;

	/**
	 * Height of the liquid in block units for {@code amount} units: {@code step / STAGES}, at
	 * least {@link #FILM} for any liquid at all; 0 for none.
	 */
	static float height(int amount) {
		if (amount <= 0) {
			return 0.0F;
		}
		int clamped = Math.min(amount, TankColumn.CAPACITY);
		int step = (int) ((float) clamped / TankColumn.CAPACITY * (STAGES - 1));
		return Math.max(step / (float) STAGES, FILM);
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
