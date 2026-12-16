package com.goodoldtimes.client.buildcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.goodoldtimes.buildcraft.ItemPipeBlockEntity;
import com.goodoldtimes.buildcraft.transport.TravelingItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the items travelling inside an item pipe, each as a small still item at the place
 * {@link TravelingItem#place()} gives, moved on between ticks by the partial tick times its speed.
 * <p>
 * Size as the 1.2.5 pipe renderer: a block item at a quarter of a block, a flat item at half a
 * block. The {@link ItemDisplayContext#GROUND} transform already draws them at those sizes, so
 * the pose adds no scale. A flat item turns to face the camera, as the old flat sprite did; a
 * block item keeps its place. Neither spins nor bobs. A stack of more than 1, 5 or 20 items shows
 * 2, 3 or 4 copies, scattered by a random source with a fixed seed (up to 0.2 block for a block
 * item, 0.15 for a flat one), so the scatter is the same every frame.
 * <p>
 * The pipe's wires and gate are drawn too ({@link PipeOverlayRenderer}), then the boxes a subclass
 * adds ({@link #extraParts}).
 */
public class ItemPipeRenderer implements BlockEntityRenderer<ItemPipeBlockEntity, ItemPipeRenderer.State> {
	/** Height of the drawn item's centre above the line the items travel on: the middle of the pipe. */
	static final float LIFT = 0.25F;
	/** Largest scatter of the extra copies of a stack, in blocks. */
	static final float BLOCK_SCATTER = 0.2F;
	static final float FLAT_SCATTER = 0.15F;
	private static final long SCATTER_SEED = 187L;

	private final ItemModelResolver itemModelResolver;

	public ItemPipeRenderer(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(ItemPipeBlockEntity pipe, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(pipe, state, partialTicks, cameraPosition, breakProgress);
		List<TravelingItem<ItemStack>> items = pipe.items();
		state.overlay = overlay(pipe);
		state.items = new ArrayList<>(items.size());
		int seed = (int) pipe.getBlockPos().asLong();
		for (int i = 0; i < items.size(); i++) {
			TravelingItem<ItemStack> item = items.get(i);
			if (item.stack().isEmpty()) {
				continue;
			}
			ItemStackRenderState render = new ItemStackRenderState();
			itemModelResolver.updateForTopItem(render, item.stack(), ItemDisplayContext.GROUND, pipe.getLevel(), null, seed + i);
			if (render.isEmpty()) {
				continue;
			}
			TravelingItem.Place place = PipeRenderGeometry.between(item, partialTicks).place();
			state.items.add(new Shown(render, place.x(), place.y(), place.z(), PipeRenderGeometry.copies(item.stack().getCount()),
					render.getModelBoundingBox()));
		}
	}

	/** The wires, the gate and then the extra boxes of {@code pipe}. */
	private List<PipeOverlayRenderer.Part> overlay(ItemPipeBlockEntity pipe) {
		List<PipeOverlayRenderer.Part> parts = PipeOverlayRenderer.extract(pipe);
		List<PipeOverlayRenderer.Part> extra = extraParts(pipe);
		if (extra.isEmpty()) {
			return parts;
		}
		List<PipeOverlayRenderer.Part> all = new ArrayList<>(parts);
		all.addAll(extra);
		return all;
	}

	/** Textured boxes to draw on {@code pipe} besides its wires and gate, asked every frame; none for BuildCraft's own pipes. */
	protected List<PipeOverlayRenderer.Part> extraParts(ItemPipeBlockEntity pipe) {
		return List.of();
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		PipeOverlayRenderer.submit(state.overlay, poseStack, collector, state.lightCoords);
		for (Shown shown : state.items) {
			boolean flat = !shown.render.usesBlockLight();
			float scatter = flat ? FLAT_SCATTER : BLOCK_SCATTER;
			Random random = new Random(SCATTER_SEED);
			AABB box = shown.box;
			poseStack.pushPose();
			poseStack.translate(shown.x, shown.y + LIFT, shown.z);
			for (int copy = 0; copy < shown.copies; copy++) {
				poseStack.pushPose();
				if (copy > 0) {
					poseStack.translate(offset(random, scatter), offset(random, scatter), offset(random, scatter));
				}
				if (flat) {
					poseStack.rotate(Axis.YP.rotationDegrees(180.0F - camera.yRot));
				}
				poseStack.translate(-(box.minX + box.maxX) / 2.0, -(box.minY + box.maxY) / 2.0, -(box.minZ + box.maxZ) / 2.0);
				shown.render.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
				poseStack.popPose();
			}
			poseStack.popPose();
		}
	}

	private static float offset(Random random, float scatter) {
		return (random.nextFloat() * 2.0F - 1.0F) * scatter;
	}

	/** One item to draw: its model, its place in the block, how many copies and the model's box. */
	record Shown(ItemStackRenderState render, double x, double y, double z, int copies, AABB box) {
	}

	public static final class State extends BlockEntityRenderState {
		public List<Shown> items = List.of();
		public List<PipeOverlayRenderer.Part> overlay = List.of();
	}
}
