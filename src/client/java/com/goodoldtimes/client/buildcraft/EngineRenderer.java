package com.goodoldtimes.client.buildcraft;

import java.util.EnumMap;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.EngineBlock;
import com.goodoldtimes.buildcraft.EngineBlockEntity;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.energy.EnergyStage;
import com.mojang.blaze3d.vertex.PoseStack;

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
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * Draws the moving parts of the three engines, turned to the block's facing: the slab pushed
 * along the facing by the piston's stroke, the bellows (a 10 × 2 × 10 box repeated every two
 * pixels up to the slab) and the trunk in the colour of the stage. The static block model keeps
 * only the base slab ({@code block/<kind>_base}).
 * <p>
 * Every part is laid out pointing up, in pixels of the block (0 to 16), and the pose turns it
 * about the block's centre ({@link #turn}). Textures: {@code textures/entity/engine/<kind>.png}
 * (the slab), {@code chamber.png} (the bellows) and {@code trunk_<colour>.png}, the original 64 ×
 * 32 sheets, copied whole by {@code tools/cut-sprites.py} from the rows of {@code
 * tools/tables/sprites/}. The block models read copies of the same sheets under {@code
 * textures/block/}, with the face UVs of these parts.
 */
public class EngineRenderer implements BlockEntityRenderer<EngineBlockEntity, EngineRenderer.State> {
	/** Furthest the slab goes from rest, in pixels: just short of the trunk's top. */
	static final float MAX_STEP = 7.99F;
	/** Height of one bellows box, in pixels. */
	static final int CHAMBER_PITCH = 2;

	static final ModelPart SLAB = part(64, 32, 0, 4, 0, 16, 4, 16);
	static final ModelPart CHAMBER = part(64, 32, 3, 4, 3, 10, 2, 10);
	static final ModelPart TRUNK = part(64, 32, 4, 4, 4, 8, 12, 8);
	private static final Map<EngineKind, Identifier> SLAB_TEXTURES = new EnumMap<>(EngineKind.class);
	private static final Identifier CHAMBER_TEXTURE = texture("chamber");

	static {
		for (EngineKind kind : EngineKind.values()) {
			SLAB_TEXTURES.put(kind, texture(kind.id()));
		}
	}

	public EngineRenderer(BlockEntityRendererProvider.Context context) {
	}

	private static Identifier texture(String name) {
		return GoodOldTimes.id("textures/entity/engine/" + name + ".png");
	}

	/** {@code textures/entity/engine/trunk_<colour>.png}: blue, green, yellow, red; the explosion stage is red. */
	static Identifier trunkTexture(EnergyStage stage) {
		return texture(switch (stage) {
			case BLUE -> "trunk_blue";
			case GREEN -> "trunk_green";
			case YELLOW -> "trunk_yellow";
			case RED, EXPLOSION -> "trunk_red";
		});
	}

	/** One box at (x, y, z) of size (w, h, d), its texture at (0, 0) of a sheet of the given size. */
	private static ModelPart part(int sheetWidth, int sheetHeight, float x, float y, float z, float w, float h, float d) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("box", CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, w, h, d), PartPose.ZERO);
		return LayerDefinition.create(mesh, sheetWidth, sheetHeight).bakeRoot();
	}

	/**
	 * How far the slab is from rest, in pixels: out in the first half of the stroke, back in the
	 * second. A progress of 1 or more (the client's stroke ran past its end, waiting for the next
	 * sync) is the piston at rest.
	 */
	static float step(float progress) {
		if (progress >= 1.0F || progress <= 0.0F) {
			return 0.0F;
		}
		return progress > 0.5F ? MAX_STEP - (progress - 0.5F) * 2.0F * MAX_STEP : progress * 2.0F * MAX_STEP;
	}

	/** The turn from pointing up to {@code facing}, the same the block state gives the base slab: about x, then about y. */
	static Quaternionf turn(Direction facing) {
		return switch (facing) {
			case UP -> new Quaternionf();
			case DOWN -> new Quaternionf().rotationX(-Mth.PI);
			default -> new Quaternionf().rotationY(-Mth.DEG_TO_RAD * (facing.toYRot() + 180.0F)).rotateX(-Mth.HALF_PI);
		};
	}

	/** How many bellows boxes stand under the slab: one every two pixels while their offset is at most {@code step + 2}. */
	static int chambers(float step) {
		int count = 0;
		for (int i = 0; i <= step + CHAMBER_PITCH; i += CHAMBER_PITCH) {
			count++;
		}
		return count;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(EngineBlockEntity engine, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(engine, state, partialTicks, cameraPosition, breakProgress);
		state.kind = engine.kind();
		state.facing = engine.getBlockState().getValueOrElse(EngineBlock.FACING, Direction.UP);
		state.stage = engine.stage();
		state.step = step(engine.progress());
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.rotateAround(turn(state.facing), 0.5F, 0.5F, 0.5F);
		int light = state.lightCoords;

		poseStack.pushPose();
		poseStack.translate(0.0F, state.step / 16.0F, 0.0F);
		submit(collector, SLAB, poseStack, RenderTypes.entitySolid(SLAB_TEXTURES.get(state.kind)), light);
		poseStack.popPose();

		RenderType chamber = RenderTypes.entitySolid(CHAMBER_TEXTURE);
		int chambers = chambers(state.step);
		for (int i = 0; i < chambers; i++) {
			poseStack.pushPose();
			poseStack.translate(0.0F, i * CHAMBER_PITCH / 16.0F, 0.0F);
			submit(collector, CHAMBER, poseStack, chamber, light);
			poseStack.popPose();
		}

		submit(collector, TRUNK, poseStack, RenderTypes.entitySolid(trunkTexture(state.stage)), light);
		poseStack.popPose();
	}

	/** A part with its own texture (no atlas: the UV mapping is the identity). */
	private static void submit(SubmitNodeCollector collector, ModelPart part, PoseStack poseStack, RenderType renderType, int light) {
		collector.submitModelPart(part, poseStack, renderType, light, OverlayTexture.NO_OVERLAY, null);
	}

	public static final class State extends BlockEntityRenderState {
		public EngineKind kind = EngineKind.REDSTONE;
		public Direction facing = Direction.UP;
		public EnergyStage stage = EnergyStage.BLUE;
		/** Slab offset from rest, in pixels. */
		public float step;
	}
}
