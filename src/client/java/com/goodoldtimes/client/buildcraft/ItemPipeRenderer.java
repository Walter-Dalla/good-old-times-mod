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

	/** How many copies a stack of {@code count} items shows. */
	static int copies(int count) {
		if (count > 20) {
			return 4;
		}
		if (count > 5) {
			return 3;
		}
		return count > 1 ? 2 : 1;
	}

	/**
	 * The item as it is {@code partialTicks} after the last tick: moved on by its speed, never past
	 * the centre or the exit face, the same limits the client's tick keeps.
	 */
	static TravelingItem<ItemStack> between(TravelingItem<ItemStack> item, float partialTicks) {
		if (item.entry() == null) {
			return item;
		}
		double limit = item.toCentre() ? TravelingItem.toCentre(item.entry()) : TravelingItem.pathLength(item.entry(), item.exit());
		double progress = Math.min(item.progress() + (double) partialTicks * item.speed(), limit);
		return new TravelingItem<>(item.stack(), item.entry(), item.exit(), Math.max(progress, item.progress()), item.speed());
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
			TravelingItem.Place place = between(item, partialTicks).place();
			state.items.add(new Shown(render, place.x(), place.y(), place.z(), copies(item.stack().getCount()),
					render.getModelBoundingBox()));
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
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
	}
}
