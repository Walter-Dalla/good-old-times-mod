package com.goodoldtimes.client.wirelessredstone;

import java.util.List;
import java.util.function.Consumer;

import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Quad;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Vertex;
import com.goodoldtimes.wirelessredstone.TrackerEntity;
import com.goodoldtimes.wirelessredstone.WirelessFrequency;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the tracker, in the world and as an item, from {@link TrackerGeometry}. What it draws of the
 * original is listed in {@code docs/modpack/wireless-redstone.md}, section "Rastreador e REP no mundo".
 */
public class TrackerRenderer extends EntityRenderer<TrackerEntity, TrackerRenderer.State> {
	private static final Identifier PEARL_TEXTURE = GoodOldTimes.id("textures/entity/wirelessredstone/hedron.png");
	private static final SpriteId OBSIDIAN = Sheets.BLOCKS_MAPPER.defaultNamespaceApply("obsidian");
	/** How much lower than its point on the target the base is drawn, along the way it stands. */
	private static final double SUNK = 0.2;

	private final TextureAtlasSprite obsidian;

	public TrackerRenderer(EntityRendererProvider.Context context) {
		super(context);
		obsidian = context.getSprites().get(OBSIDIAN);
	}

	/** What is drawn of one tracker. */
	public static class State extends EntityRenderState {
		int frequency;
		long time;
		float partial;
		boolean isItem;
		/** From the tracker to the point where it sticks to its target; null when it has none. */
		@Nullable Vec3 place;
		/** The way it stands on its target. */
		Vector3f outwards = new Vector3f(0.0F, 1.0F, 0.0F);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TrackerEntity tracker, State state, float partialTick) {
		super.extractRenderState(tracker, state, partialTick);
		state.frequency = tracker.frequency();
		state.time = tracker.level().getGameTime();
		state.partial = partialTick;
		state.isItem = tracker.isItem();
		state.place = null;
		Entity target = tracker.shownTarget();
		if (target != null) {
			float yaw = target instanceof LivingEntity living ? Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot) : target.getYRot(partialTick);
			Vec3 offset = tracker.offset(yaw);
			state.place = target.getPosition(partialTick).add(0.0, target.getBbHeight() / 2.0 - tracker.getBbHeight(), 0.0).add(offset)
					.subtract(tracker.getPosition(partialTick));
			state.outwards = offset.lengthSqr() == 0.0 ? new Vector3f(0.0F, 1.0F, 0.0F) : offset.toVector3f().normalize();
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		if (state.place != null) {
			poseStack.translate(state.place);
			poseStack.rotate(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), state.outwards));
			poseStack.translate(0.0, -SUNK, 0.0);
		} else if (state.isItem) {
			// It turns and bobs like a dropped item.
			float age = state.time + state.partial;
			poseStack.rotate(Axis.YP, age / 20.0F);
			poseStack.translate(0.0, Mth.sin(age / 10.0F) * 0.1 + SUNK, 0.0);
		}
		submitTracker(poseStack, collector, obsidian, state.frequency, state.time, state.partial, state.lightCoords, false);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	/**
	 * The base and the pearl, over the pose's origin.
	 *
	 * @param isShaded whether the light turns with the pose, as in the hand and the inventory; the original
	 *                 draws it with no shading, so in the world every face has the light of the top
	 */
	private static void submitTracker(PoseStack poseStack, SubmitNodeCollector collector, TextureAtlasSprite obsidian, int frequency,
			long time, float partial, int light, boolean isShaded) {
		RenderType baseType = OBSIDIAN.renderType(RenderTypes::entityCutout);
		collector.submitCustomGeometry(poseStack, baseType, (pose, out) -> {
			for (Quad quad : TrackerGeometry.base()) {
				for (Vertex vertex : quad.vertices()) {
					put(pose, out, vertex, obsidian.getU(vertex.u()), obsidian.getV(vertex.v()), 1.0F, light, isShaded);
				}
			}
		});
		List<Quad> pearl = TrackerGeometry.pearl(time, partial, frequency);
		float shine = TrackerGeometry.light(frequency);
		collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(PEARL_TEXTURE), (pose, out) -> {
			for (Quad quad : pearl) {
				for (Vertex vertex : quad.vertices()) {
					put(pose, out, vertex, vertex.u(), vertex.v(), shine, light, isShaded);
				}
			}
		});
	}

	private static void put(PoseStack.Pose pose, VertexConsumer out, Vertex vertex, float u, float v, float shine, int light, boolean isShaded) {
		out.addVertex(pose, (float) vertex.x(), (float) vertex.y(), (float) vertex.z())
				.setColor(shine, shine, shine, 1.0F)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light);
		if (isShaded) {
			out.setNormal(pose, 0.0F, 1.0F, 0.0F);
		} else {
			out.setNormal(0.0F, 1.0F, 0.0F);
		}
	}

	/** The tracker as an item: the same drawing, over the middle of the item's cube. */
	public static final class Item implements SpecialModelRenderer<Integer> {
		/** Asked at each drawing: while the models are baked the atlas has no sprites yet. */
		private final SpriteGetter sprites;

		private Item(SpriteGetter sprites) {
			this.sprites = sprites;
		}

		@Override
		public void submit(@Nullable Integer frequency, PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay,
				boolean foil, int outlineColour) {
			Minecraft minecraft = Minecraft.getInstance();
			ClientLevel level = minecraft.level;
			poseStack.pushPose();
			poseStack.translate(0.5, 0.5, 0.5);
			submitTracker(poseStack, collector, sprites.get(OBSIDIAN), frequency == null ? 0 : frequency, level == null ? 0L : level.getGameTime(),
					level == null ? 0.0F : minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false), light, true);
			poseStack.popPose();
		}

		/** The corners of the box around the base and the pearl. */
		@Override
		public void getExtents(Consumer<Vector3fc> output) {
			float reach = (float) TrackerGeometry.BASE_REACH;
			for (int corner = 0; corner < 8; corner++) {
				output.accept(new Vector3f(0.5F + ((corner & 1) == 0 ? -reach : reach),
						0.5F + (float) ((corner & 2) == 0 ? TrackerGeometry.BASE_BOTTOM : TrackerGeometry.PEARL_HEIGHT + 0.1),
						0.5F + ((corner & 4) == 0 ? -reach : reach)));
			}
		}

		@Override
		public Integer extractArgument(ItemStack stack) {
			return WirelessFrequency.of(stack);
		}

		/** The renderer's type, {@code good-old-times:wireless_tracker}, with no field. */
		public record Unbaked() implements SpecialModelRenderer.Unbaked<Integer> {
			public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

			@Override
			public SpecialModelRenderer<Integer> bake(SpecialModelRenderer.BakingContext context) {
				return new Item(context.sprites());
			}

			@Override
			public MapCodec<Unbaked> type() {
				return MAP_CODEC;
			}
		}
	}

	/**
	 * An item model whose drawing moves: the inventory keeps the picture of an item until its model says it
	 * is animated, and the game's special model only says so with the enchantment glint.
	 */
	public record Moving(ItemModel model) implements ItemModel {
		@Override
		public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context,
				@Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			state.setAnimated();
			model.update(state, stack, resolver, context, level, owner, seed);
		}

		/** The model's type, {@code good-old-times:moving}: {@code model} is the one that is drawn. */
		public record Unbaked(ItemModel.Unbaked model) implements ItemModel.Unbaked {
			public static final MapCodec<Unbaked> MAP_CODEC = ItemModels.CODEC.fieldOf("model").xmap(Unbaked::new, Unbaked::model);

			@Override
			public MapCodec<Unbaked> type() {
				return MAP_CODEC;
			}

			@Override
			public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transform) {
				return new Moving(model.bake(context, transform));
			}

			@Override
			public void resolveDependencies(Resolver resolver) {
				model.resolveDependencies(resolver);
			}
		}
	}
}
