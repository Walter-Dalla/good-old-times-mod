package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.EngineBlock;
import com.goodoldtimes.buildcraft.EngineBlockEntity;
import com.goodoldtimes.buildcraft.EngineKind;
import com.goodoldtimes.buildcraft.energy.EnergyStage;
import com.goodoldtimes.client.core.UprightTurn;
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
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the moving parts of the three engines, turned to the block's facing: the slab pushed
 * along the facing by the piston's stroke, the bellows (a 10 × 2 × 10 box repeated every two
 * pixels up to the slab) and the trunk in the colour of the stage. The static block model keeps
 * only the base slab ({@code block/<kind>_base}).
 * <p>
 * Every part is laid out pointing up, in pixels of the block (0 to 16), and the pose turns it
 * about the block's centre ({@link UprightTurn}). Textures: {@code textures/entity/engine/<kind>.png}
 * (the slab), {@code chamber.png} (the bellows) and {@code trunk_<colour>.png}, the original 64 ×
 * 32 sheets, copied whole by {@code tools/cut-sprites.py} from the rows of {@code
 * tools/tables/sprites/}. The block models read copies of the same sheets under {@code
 * textures/block/}, with the face UVs of these parts; the item's ({@code block/<kind>}) is the base
 * and the {@link #boxes} at {@link #ITEM_PROGRESS}, on whole pixels.
 */
public class EngineRenderer implements BlockEntityRenderer<EngineBlockEntity, EngineRenderer.State> {
	/** Furthest the slab goes from rest, in pixels: just short of the trunk's top. */
	static final float MAX_STEP = 7.99F;
	/** Height of one bellows box, in pixels. */
	static final int CHAMBER_PITCH = 2;
	/** Progress of the stroke the item shows, pointing up and in the blue stage. */
	static final float ITEM_PROGRESS = 0.25F;

	static final ModelPart SLAB = part(64, 32, 0, 4, 0, 16, 4, 16);
	static final ModelPart CHAMBER = part(64, 32, 3, 4, 3, 10, 2, 10);
	static final ModelPart TRUNK = part(64, 32, 4, 4, 4, 8, 12, 8);
	private static final Map<EngineKind, Identifier> SLAB_TEXTURES = new EnumMap<>(EngineKind.class);
	private static final Identifier CHAMBER_TEXTURE = texture("chamber");

	/** One box drawn: {@code part} pushed {@code offset} pixels along the facing. */
	record Box(ModelPart part, float offset) {
	}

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

	/** How many bellows boxes stand under the slab: one every two pixels while their offset is at most {@code step + 2}. */
	static int chambers(float step) {
		int count = 0;
		for (int i = 0; i <= step + CHAMBER_PITCH; i += CHAMBER_PITCH) {
			count++;
		}
		return count;
	}

	/** The boxes drawn at {@code progress}, in the order drawn: the slab, the bellows from the base up and the trunk. */
	static List<Box> boxes(float progress) {
		float step = step(progress);
		List<Box> boxes = new ArrayList<>();
		boxes.add(new Box(SLAB, step));
		int chambers = chambers(step);
		for (int i = 0; i < chambers; i++) {
			boxes.add(new Box(CHAMBER, i * CHAMBER_PITCH));
		}
		boxes.add(new Box(TRUNK, 0.0F));
		return boxes;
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
		state.boxes = boxes(engine.progress());
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.rotateAround(UprightTurn.rotation(state.facing), 0.5F, 0.5F, 0.5F);
		for (Box box : state.boxes) {
			poseStack.pushPose();
			poseStack.translate(0.0F, box.offset() / 16.0F, 0.0F);
			submit(collector, box.part(), poseStack, RenderTypes.entitySolid(texture(box.part(), state)), state.lightCoords);
			poseStack.popPose();
		}
		poseStack.popPose();
	}

	private static Identifier texture(ModelPart part, State state) {
		if (part == SLAB) {
			return SLAB_TEXTURES.get(state.kind);
		}
		return part == CHAMBER ? CHAMBER_TEXTURE : trunkTexture(state.stage);
	}

	/** A part with its own texture (no atlas: the UV mapping is the identity). */
	private static void submit(SubmitNodeCollector collector, ModelPart part, PoseStack poseStack, RenderType renderType, int light) {
		collector.submitModelPart(part, poseStack, renderType, light, OverlayTexture.NO_OVERLAY, null);
	}

	public static final class State extends BlockEntityRenderState {
		public EngineKind kind = EngineKind.REDSTONE;
		public Direction facing = Direction.UP;
		public EnergyStage stage = EnergyStage.BLUE;
		/** The boxes of the stroke's progress. */
		List<Box> boxes = List.of();
	}
}
