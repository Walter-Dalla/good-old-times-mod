package com.goodoldtimes.client.ironchests;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ironchests.ChestVariant;
import com.goodoldtimes.ironchests.IronChestBlock;
import com.goodoldtimes.ironchests.IronChestBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the five chests with the game's single-chest model and the skin of the variant
 * ({@code textures/entity/chest/<material>.png}, in the chest atlas), turned to the block's facing,
 * the lid at the block entity's openness with the vanilla easing. The crystal chest is drawn
 * translucent, with its top stacks as small still items inside.
 */
public class IronChestRenderer implements BlockEntityRenderer<IronChestBlockEntity, IronChestRenderer.State> {
	/**
	 * Pose scale of each item inside the crystal chest, several kinds / a single kind, on top of the
	 * {@link ItemDisplayContext#GROUND} transform (a flat item is about half a block there). The 1.2.5
	 * values (0.15 / 0.2) applied to the old dropped-item renderer; these keep the perceived size:
	 * a flat item measures about 0.25 block (4 px), 0.33 alone.
	 */
	static final float ITEM_SCALE = 0.5F;
	static final float SINGLE_ITEM_SCALE = 0.65F;
	/** Fixed places of the top stacks inside the box (block units), in list order. */
	private static final float[][] ITEM_PLACES = {
			{0.32F, 0.22F, 0.32F},
			{0.68F, 0.22F, 0.68F},
			{0.68F, 0.22F, 0.32F},
			{0.32F, 0.22F, 0.68F},
			{0.32F, 0.46F, 0.32F},
			{0.68F, 0.46F, 0.68F},
			{0.68F, 0.46F, 0.32F},
			{0.32F, 0.46F, 0.68F},
	};
	private static final float[] SINGLE_ITEM_PLACE = {0.5F, 0.32F, 0.5F};

	private final SpriteGetter sprites;
	private final ChestModel model;
	private final ItemModelResolver itemModelResolver;

	public IronChestRenderer(BlockEntityRendererProvider.Context context) {
		this.sprites = context.sprites();
		this.model = new ChestModel(context.bakeLayer(ModelLayers.CHEST));
		this.itemModelResolver = context.itemModelResolver();
	}

	/**
	 * {@code good-old-times:<material>} ({@code iron}, {@code gold}, ...: the variant id without
	 * {@code _chest}): the chest atlas maps it to {@code textures/entity/chest/<material>.png}. Also
	 * the {@code texture} of the chest item models.
	 */
	public static Identifier skin(ChestVariant variant) {
		return GoodOldTimes.id(variant.id().substring(0, variant.id().length() - "_chest".length()));
	}

	static SpriteId sprite(ChestVariant variant) {
		return Sheets.CHEST_MAPPER.apply(skin(variant));
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(IronChestBlockEntity chest, State state, float partialTicks, Vec3 cameraPosition,
			@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(chest, state, partialTicks, cameraPosition, breakProgress);
		state.variant = chest.variant();
		state.facing = chest.getBlockState().getValueOrElse(IronChestBlock.FACING, Direction.SOUTH);
		state.open = chest.getOpenNess(partialTicks);
		state.items = new ArrayList<>();
		List<ItemStack> stacks = chest.topStacks();
		int seed = (int) chest.getBlockPos().asLong();
		for (int i = 0; i < stacks.size() && i < ITEM_PLACES.length; i++) {
			ItemStackRenderState item = new ItemStackRenderState();
			itemModelResolver.updateForTopItem(item, stacks.get(i), ItemDisplayContext.GROUND, chest.getLevel(), null, seed + i);
			state.items.add(item);
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.mulPose(ChestRenderer.modelTransformation(state.facing));
		float closed = 1.0F - state.open;
		float open = 1.0F - closed * closed * closed;
		SpriteId sprite = sprite(state.variant);
		RenderType renderType = state.variant.transparent()
				? sprite.renderType(RenderTypes::entityTranslucent)
				: sprite.renderType(model.renderType());
		collector.submitModel(model, open, poseStack, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, -1, sprites.get(sprite), 0);
		if (state.breakProgress != null) {
			collector.order(1).submitCrumblingOverlay(model, open, poseStack, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, -1,
					state.breakProgress);
		}
		submitItems(state, poseStack, collector);
		poseStack.popPose();
	}

	private static void submitItems(State state, PoseStack poseStack, SubmitNodeCollector collector) {
		boolean single = state.items.size() == 1;
		float scale = single ? SINGLE_ITEM_SCALE : ITEM_SCALE;
		for (int i = 0; i < state.items.size(); i++) {
			ItemStackRenderState item = state.items.get(i);
			if (item.isEmpty()) {
				continue;
			}
			float[] place = single ? SINGLE_ITEM_PLACE : ITEM_PLACES[i];
			poseStack.pushPose();
			poseStack.translate(place[0], place[1], place[2]);
			poseStack.scale(scale, scale, scale);
			item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();
		}
	}

	public static final class State extends BlockEntityRenderState {
		public ChestVariant variant = ChestVariant.IRON;
		public Direction facing = Direction.SOUTH;
		public float open;
		public List<ItemStackRenderState> items = List.of();
	}
}
