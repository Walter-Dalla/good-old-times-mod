package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.RefineryBlock;
import com.goodoldtimes.buildcraft.RefineryBlockEntity;
import com.goodoldtimes.buildcraft.factory.RefineryRule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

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
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws what moves in the refinery, as the 1.2.5 refinery renderer: the liquid of each of the three
 * slots as a box inside its tank (the tanks themselves are the block model,
 * {@code models/block/refinery.json}), and the two magnets that ride up and down beside the front
 * tank, placed by the animation stage.
 * <p>
 * The boxes are laid out with the front of the refinery on +X, as the original drew them, and the
 * whole drawing is turned to the block's {@code facing}: east as drawn, north a quarter turn
 * counter-clockwise seen from above, west a half turn, south three quarters. In that layout the
 * first input's tank is at the back on -Z, the second input's at the back on +Z and the result's
 * at the front, centred.
 */
public class RefineryRenderer implements BlockEntityRenderer<RefineryBlockEntity, RefineryRenderer.State> {
	static final Identifier MAGNET_TEXTURE = GoodOldTimes.id("textures/entity/factory/refinery_magnet.png");
	/** Height steps of the liquid; a full slot is drawn at step {@value #STAGES} - 1. */
	static final int STAGES = 100;
	/** Height of the thin film drawn at step 0, where the original drew a flat box on the tank's floor. */
	static final float FILM = 0.01F;
	/** Liquid boxes, {x0, z0, x1, z1} in block units, of the first input, the second input and the result. */
	private static final float[][] LIQUID_XZ = {
			{0.01F, 0.01F, 0.49F, 0.49F},
			{0.01F, 0.51F, 0.49F, 0.99F},
			{0.51F, 0.26F, 0.99F, 0.74F},
	};
	/** The magnets: half a block long on x (the front half), a quarter block tall and wide. */
	static final float MAGNET_X0 = 0.5F;
	static final float MAGNET_X1 = 1.0F;
	static final float MAGNET_SIZE = 0.25F;
	/** The second magnet sits at the far side, this much further on z than the first. */
	static final float MAGNET_GAP = 0.75F;
	/** Highest lift of a magnet, in block units, and the stages one stroke takes. */
	static final float MAGNET_TRAVEL = 0.75F;
	static final float STROKE = 100.0F;

	public RefineryRenderer(BlockEntityRendererProvider.Context context) {
	}

	/**
	 * Height of the liquid in block units for {@code amount} units of a slot: {@code step / STAGES},
	 * with {@code step} the amount's share of {@link RefineryRule#SLOT_CAPACITY} over
	 * {@code STAGES - 1} steps, rounded down; at least {@link #FILM} for any liquid at all; 0 for none.
	 */
	static float height(int amount) {
		if (amount <= 0) {
			return 0.0F;
		}
		int clamped = Math.min(amount, RefineryRule.SLOT_CAPACITY);
		int step = (int) ((float) clamped / RefineryRule.SLOT_CAPACITY * (STAGES - 1));
		return Math.max(step / (float) STAGES, FILM);
	}

	/**
	 * Lift of the two magnets, in block units, at an animation stage: the first rises over the first
	 * stroke while the second rests, they cross over the second, and swap back over the third.
	 *
	 * @return {first, second}
	 */
	static float[] magnetLifts(int stage) {
		float anim = stage;
		if (anim <= STROKE) {
			return new float[] {MAGNET_TRAVEL * anim / STROKE, 0.0F};
		}
		if (anim <= 2 * STROKE) {
			float moved = MAGNET_TRAVEL * (anim - STROKE) / STROKE;
			return new float[] {MAGNET_TRAVEL - moved, moved};
		}
		float moved = MAGNET_TRAVEL * (anim - 2 * STROKE) / STROKE;
		return new float[] {moved, MAGNET_TRAVEL - moved};
	}

	/** Degrees about +Y (counter-clockwise seen from above) that turn the drawing, front on +X, to {@code facing}. */
	static float angle(Direction facing) {
		return switch (facing) {
			case NORTH -> 90.0F;
			case SOUTH -> 270.0F;
			case WEST -> 180.0F;
			default -> 0.0F;
		};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(RefineryBlockEntity refinery, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(refinery, state, partialTicks, cameraPosition, breakProgress);
		state.angle = angle(refinery.getBlockState().getValueOrElse(RefineryBlock.FACING, Direction.EAST));
		state.lifts = magnetLifts(refinery.animationStage());
		state.liquids = new ArrayList<>();
		for (int index = 0; index < LIQUID_XZ.length; index++) {
			FluidVariant fluid = refinery.fluid(index);
			int amount = refinery.amount(index);
			if (amount <= 0 || fluid.isBlank()) {
				continue;
			}
			float[] xz = LIQUID_XZ[index];
			float[] bounds = {xz[0], 0.0F, xz[1], xz[2], height(amount), xz[3]};
			TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
					.get(fluid.getFluid().defaultFluidState()).stillMaterial().sprite();
			int colour = refinery.getLevel() instanceof ClientLevel level
					? FluidVariantRendering.getColor(fluid, level, refinery.getBlockPos())
					: FluidVariantRendering.getColor(fluid);
			state.liquids.add(new Liquid(sprite, 0xFF000000 | colour, bounds));
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		int light = state.lightCoords;
		poseStack.pushPose();
		poseStack.rotateAround(Axis.YP.rotationDegrees(state.angle), 0.5F, 0.5F, 0.5F);

		float[] first = {MAGNET_X0, state.lifts[0], 0.0F, MAGNET_X1, state.lifts[0] + MAGNET_SIZE, MAGNET_SIZE};
		float[] second = {MAGNET_X0, state.lifts[1], MAGNET_GAP, MAGNET_X1, state.lifts[1] + MAGNET_SIZE, MAGNET_GAP + MAGNET_SIZE};
		collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(MAGNET_TEXTURE), (pose, out) -> {
			RenderBoxes.box(pose, out, -1, light, first);
			RenderBoxes.box(pose, out, -1, light, second);
		});

		List<Liquid> liquids = state.liquids;
		if (!liquids.isEmpty()) {
			// Every liquid sprite is in the blocks atlas.
			collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(liquids.get(0).sprite().atlasLocation()), (pose, out) -> {
				for (Liquid liquid : liquids) {
					FluidPipeRenderer.box(pose, out, liquid.sprite(), liquid.colour(), light, liquid.bounds());
				}
			});
		}
		poseStack.popPose();
	}

	/** The liquid of one slot: still sprite, opaque ARGB tint and box in block units. */
	record Liquid(TextureAtlasSprite sprite, int colour, float[] bounds) {
	}

	public static final class State extends BlockEntityRenderState {
		/** Turn of the drawing about +Y, in degrees. */
		public float angle;
		/** Lift of the first and of the second magnet, in block units. */
		public float[] lifts = {0.0F, 0.0F};
		public List<Liquid> liquids = List.of();
	}
}
