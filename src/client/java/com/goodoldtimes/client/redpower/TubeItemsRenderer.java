package com.goodoldtimes.client.redpower;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.redpower.TubeBlockEntity;
import com.goodoldtimes.redpower.TubeCore;
import com.goodoldtimes.redpower.machine.TubeItem;
import com.goodoldtimes.redpower.machine.TubeShape;
import com.goodoldtimes.redpower.micro.MicroGeometry.Corner;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws every item on its way through a tube, where {@link TubeShape#place} says, with a frame of its colour around a
 * painted one. As in the original, each is the small item that lies on the ground, still and without its bobbing: a flat
 * one turns to the camera, and a stack of more than 1, 5 or 20 shows 2, 3 or 4 copies, scattered the same way every frame.
 */
final class TubeItemsRenderer implements BlockEntityRenderer<TubeBlockEntity, TubeItemsRenderer.State> {
	private static final Identifier SHEET = GoodOldTimes.id("textures/block/redpower/machine1.png");
	/** How far below the line of the items the middle of a block item is; a flat one is on the line. */
	private static final float BLOCK_DROP = 0.025F;
	/** How far above that line the middle of a block that is drawn flat is. */
	private static final float FLAT_BLOCK_RISE = 0.1F;
	/** The mod's own blocks that are drawn flat and were blocks in the bag too; its pipes and cables were items there. */
	private static final Set<Identifier> FLAT_BLOCKS = Set.of(GoodOldTimes.id("rubber_sapling"), GoodOldTimes.id("indigo_flower"),
			GoodOldTimes.id("interdiction_torch"), GoodOldTimes.id("land_mark"), GoodOldTimes.id("path_mark"));
	/** Largest scatter of the copies of a stack, in blocks. */
	private static final float BLOCK_SCATTER = 0.2F;
	private static final float FLAT_SCATTER = 0.15F;
	private static final long SCATTER_SEED = 187L;
	/** Of the colours 1 to 16, in this order. */
	private static final List<TubeShape.Piece> MARKS = IntStream.rangeClosed(1, 16).mapToObj(TubeShape::mark).toList();

	private final ItemModelResolver itemModelResolver;

	TubeItemsRenderer(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TubeBlockEntity tube, State state, float partialTicks, Vec3 cameraPosition, @Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(tube, state, partialTicks, cameraPosition, breakProgress);
		state.items.clear();
		state.frames.clear();
		if (!(tube.core() instanceof TubeCore core)) {
			return;
		}
		int seed = (int) tube.getBlockPos().asLong();
		for (TubeItem<ItemStack> item : core.items()) {
			TubeShape.Place place = TubeShape.place(item, partialTicks);
			if (item.colour > 0) {
				state.frames.add(new Frame(MARKS.get(item.colour - 1), place));
			}
			ItemStackRenderState render = new ItemStackRenderState();
			itemModelResolver.updateForTopItem(render, item.stack, ItemDisplayContext.GROUND, tube.getLevel(), null, seed + state.items.size());
			if (!render.isEmpty()) {
				state.items.add(new Shown(render, place, copies(item.stack.getCount()), wasABlock(item.stack), render.getModelBoundingBox()));
			}
		}
	}

	/**
	 * Whether 1.2.5 had it as a block and not as an item that places one, by its number: a door, a sign, a repeater, a cake,
	 * a reed, a brewing stand and a cauldron were items, and so is what has the name of an item today, as redstone and seeds.
	 */
	private static boolean wasABlock(ItemStack stack) {
		if (!(stack.getItem() instanceof BlockItem item) || !item.getDescriptionId().startsWith("block.")) {
			return false;
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		if (!id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
			return FLAT_BLOCKS.contains(id);
		}
		return switch (item.getBlock()) {
			case DoorBlock _, SignBlock _, DiodeBlock _, CakeBlock _, SugarCaneBlock _, BrewingStandBlock _, AbstractCauldronBlock _ -> false;
			default -> true;
		};
	}

	private static float rise(boolean flat, boolean block) {
		return flat ? block ? FLAT_BLOCK_RISE : 0 : -BLOCK_DROP;
	}

	private static int copies(int count) {
		return count > 20 ? 4 : count > 5 ? 3 : count > 1 ? 2 : 1;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		for (Shown shown : state.items) {
			submit(shown, state.lightCoords, poseStack, collector, camera);
		}
		if (!state.frames.isEmpty()) {
			// What is submitted is drawn later, when this state may be of another frame.
			List<Frame> frames = List.copyOf(state.frames);
			int light = state.lightCoords;
			collector.submitCustomGeometry(poseStack, RenderTypes.entityCutoutCull(SHEET), (pose, out) -> frames.forEach(frame -> draw(frame, light, pose, out)));
		}
	}

	private static void submit(Shown shown, int light, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		boolean flat = !shown.render.usesBlockLight();
		float scatter = flat ? FLAT_SCATTER : BLOCK_SCATTER;
		Random random = new Random(SCATTER_SEED);
		AABB box = shown.box;
		poseStack.pushPose();
		poseStack.translate(shown.place.x(), shown.place.y() + rise(flat, shown.block), shown.place.z());
		for (int copy = 0; copy < shown.copies; copy++) {
			poseStack.pushPose();
			if (copy > 0) {
				poseStack.translate(offset(random, scatter), offset(random, scatter), offset(random, scatter));
			}
			if (flat) {
				poseStack.rotate(Axis.YP.rotationDegrees(180.0F - camera.yRot));
			}
			poseStack.translate(-(box.minX + box.maxX) / 2.0, -(box.minY + box.maxY) / 2.0, -(box.minZ + box.maxZ) / 2.0);
			shown.render.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();
		}
		poseStack.popPose();
	}

	private static float offset(Random random, float scatter) {
		return (random.nextFloat() * 2.0F - 1.0F) * scatter;
	}

	private static void draw(Frame frame, int light, PoseStack.Pose pose, VertexConsumer out) {
		float x = frame.place.x() - 0.5F;
		float y = frame.place.y() - 0.5F;
		float z = frame.place.z() - 0.5F;
		for (TubeShape.Side side : frame.piece.sides()) {
			Direction normal = Direction.from3DDataValue(side.face());
			for (Corner corner : side.corners()) {
				out.addVertex(pose, corner.x() + x, corner.y() + y, corner.z() + z)
						.setColor(side.colour())
						.setUv(TubeDraw.onTheSheet(side.tile() % TubeShape.SHEET, corner.u()), TubeDraw.onTheSheet(side.tile() / TubeShape.SHEET, corner.v()))
						.setOverlay(OverlayTexture.NO_OVERLAY)
						.setLight(light)
						.setNormal(pose, normal.getStepX(), normal.getStepY(), normal.getStepZ());
			}
		}
	}

	/** One item to draw: its model, where its middle is, how many copies, whether it is a block to {@link #wasABlock} and the model's box. */
	private record Shown(ItemStackRenderState render, TubeShape.Place place, int copies, boolean block, AABB box) {
	}

	/** The frame of a painted item. */
	private record Frame(TubeShape.Piece piece, TubeShape.Place place) {
	}

	static final class State extends BlockEntityRenderState {
		private final List<Shown> items = new ArrayList<>();
		private final List<Frame> frames = new ArrayList<>();
	}
}
