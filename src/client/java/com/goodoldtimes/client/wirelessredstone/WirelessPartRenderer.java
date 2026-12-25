package com.goodoldtimes.client.wirelessredstone;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Quad;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Vertex;
import com.goodoldtimes.client.wirelessredstone.WirelessPartGeometry.Pearl;
import com.goodoldtimes.client.wirelessredstone.WirelessPartGeometry.Shape;
import com.goodoldtimes.redpower.MicroHostBlockEntity;
import com.goodoldtimes.wirelessredstone.WirelessPartCore;
import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.PartRule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;

import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Draws what of a wireless part changes from one frame to the next. Of the original's {@code TileRPWirelessRenderer.java}
 * and of the rods of {@code RenderRPWireless.java}, everything is drawn:
 *
 * <ul>
 * <li>the pearl, which turns ({@link PartRule#pearlAngle}), bobs ({@link PartRule#bob}), glows and blinks
 * ({@link PartRule#pearlLight}) as {@link WirelessPartGeometry#pearlNow} puts together, up to 64 blocks away;
 * <li>the frequency of a transmitter and of a receiver, 0 too, in black on the plate, twice, to be read from both
 * sides of the part, as far as the pearl;
 * <li>the rod under the pearl of a transmitter, of obsidian, and of a jammer, of a blaze's rod, darker in a dark place
 * than the light alone makes it. The original draws it with the chunk, so it is seen from farther than the pearl.
 * </ul>
 *
 * Nothing of it is shaded by direction. The picture of the blaze is the game's own, whose rods start two rows lower than
 * in 1.2.5.
 */
final class WirelessPartRenderer implements BlockEntityRenderer<MicroHostBlockEntity, WirelessPartRenderer.State> {
	private static final Identifier PEARL_TEXTURE = GoodOldTimes.id("textures/entity/wirelessredstone/hedron.png");
	private static final Identifier SHEET_TEXTURE = GoodOldTimes.id("textures/block/wirelessredstone/part.png");
	private static final Identifier BLAZE_TEXTURE = Identifier.withDefaultNamespace("textures/entity/blaze/blaze.png");
	private static final int BLACK = 0xFF000000;
	/** In blocks: the rod is seen as far as its chunk, 32 of them at most. */
	private static final int ROD_DISTANCE = 512;

	/** As the game's entities with holes in their texture and one-sided faces, but with no light by direction. */
	private static final EntityRenderPipelineVariant UNSHADED = new EntityRenderPipelineVariant("good-old-times_unshaded", ColorTargetState.DEFAULT,
			DepthStencilState.DEFAULT, EntityRenderPipelineVariant.Lighting.NONE, false, false, true, true, false, false, false, false, false);
	private static final Function<Identifier, RenderType> TYPES = Util.memoize(texture -> RenderType.create("good-old-times_unshaded",
			RenderSetup.nonOitBuilder(RenderPipelines.entity(new RenderPipelines.EntityParameters(UNSHADED, null))).withTexture("Sampler0", texture)
					.useLightmap().createRenderSetup()));

	/** Where the two numbers are, by face, rotation and which of the two. */
	private static final List<Matrix4fc> NUMBERS = IntStream.range(0, 48).mapToObj(i -> onNumber(i % 2 == 1, i / 8, i / 2 % 4)).toList();

	private final Font font;
	/** The made-up frequency at which the pearl of each jammer turns now, as {@link PartRule#jammerFrequency} draws it. */
	private final Map<MicroHostBlockEntity, Integer> jammers = new WeakHashMap<>();

	WirelessPartRenderer(BlockEntityRendererProvider.Context context) {
		font = context.font();
	}

	/** What is drawn of one part in one frame. */
	static final class State extends BlockEntityRenderState {
		/** Null in a block with no part in it. */
		WirelessPartCore.@Nullable View part;
		/** The brightness of the place, 0 to 1. */
		float brightness;
		WirelessPartGeometry.Seen seen = new WirelessPartGeometry.Seen(false, false, false);
		/** Of a part whose pearl is seen. */
		Pearl pearl = new Pearl(0.0F, 0.0, 0.0F);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(MicroHostBlockEntity host, State state, float partial, Vec3 camera,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
		BlockEntityRenderer.super.extractRenderState(host, state, partial, camera, breaking);
		Level level = host.getLevel();
		state.part = level != null && host.getRenderData() instanceof MicroHostBlockEntity.CoreRenderData data
				&& data.core() instanceof WirelessPartCore.View view ? view : null;
		if (state.part == null) {
			return;
		}
		WirelessPartCore.View part = state.part;
		BlockPos pos = state.blockPos;
		state.seen = WirelessPartGeometry.seen(part.type(), Vec3.atCenterOf(pos).distanceToSqr(camera));
		if (!state.seen.rod() && !state.seen.pearl()) {
			return;
		}
		state.brightness = level.getLightLevelDependentMagicValue(pos);
		if (state.seen.pearl()) {
			int frequency = Ether.NO_FREQUENCY;
			if (part.type() == PartRule.JAMMER) {
				frequency = PartRule.jammerFrequency(jammers.getOrDefault(host, Ether.NO_FREQUENCY), level.getRandom()::nextInt);
				jammers.put(host, frequency);
			}
			state.pearl = WirelessPartGeometry.pearlNow(part, frequency, state.brightness, pos.getX(), pos.getY(), pos.getZ(), level.getGameTime(), partial);
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		WirelessPartCore.View part = state.part;
		if (part == null) {
			return;
		}
		if (state.seen.rod()) {
			submitRod(poseStack, collector, part.type(), part.face(), part.rotation(), state.brightness, state.lightCoords);
		}
		if (state.seen.pearl()) {
			submitPearl(poseStack, collector, part.type(), state.pearl, part.face(), part.rotation(), state.lightCoords);
		}
		if (state.seen.numbers()) {
			FormattedCharSequence number = Component.literal(Integer.toString(part.frequency())).getVisualOrderText();
			submitNumber(poseStack, collector, number, false, part, state.lightCoords);
			submitNumber(poseStack, collector, number, true, part, state.lightCoords);
		}
	}

	/** What stands on the plate of an item, under the pearl: the rod of its type, or the dish of a receiver. */
	static void submitStanding(PoseStack poseStack, SubmitNodeCollector collector, int type, int rotation, int light) {
		if (type == PartRule.RECEIVER) {
			submit(poseStack, collector, TextureAtlas.LOCATION_BLOCKS, WirelessPartDraw.obsidian(), Shape.DISH_RODS.placed(0, rotation), 1.0F, light);
			submit(poseStack, collector, SHEET_TEXTURE, null, Shape.DISH.placed(0, rotation), 1.0F, light);
		} else {
			submitRod(poseStack, collector, type, 0, rotation, 1.0F, light);
		}
	}

	private static void submitRod(PoseStack poseStack, SubmitNodeCollector collector, int type, int face, int rotation, float brightness, int light) {
		if (type == PartRule.JAMMER) {
			submit(poseStack, collector, BLAZE_TEXTURE, null, Shape.BLAZE_ROD.placed(face, rotation), brightness, light);
		} else {
			submit(poseStack, collector, TextureAtlas.LOCATION_BLOCKS, WirelessPartDraw.obsidian(), Shape.OBSIDIAN_ROD.placed(face, rotation), brightness, light);
		}
	}

	static void submitPearl(PoseStack poseStack, SubmitNodeCollector collector, int type, Pearl now, int face, int rotation, int light) {
		poseStack.pushPose();
		poseStack.mulPose(matrix(point -> WirelessPartGeometry.turned(WirelessPartGeometry.onPearl(type, now, point), face, rotation)));
		submit(poseStack, collector, PEARL_TEXTURE, null, WirelessPartGeometry.pearl(type), now.light(), light);
		poseStack.popPose();
	}

	/** The matrix that does the same to every point: where the origin and the ends of the three axes go says it all. */
	private static Matrix4f matrix(UnaryOperator<Vertex> move) {
		Vertex from = move.apply(new Vertex(0.0, 0.0, 0.0, 0.0F, 0.0F));
		return new Matrix4f(new Matrix3f(
				between(from, move.apply(new Vertex(1.0, 0.0, 0.0, 0.0F, 0.0F))),
				between(from, move.apply(new Vertex(0.0, 1.0, 0.0, 0.0F, 0.0F))),
				between(from, move.apply(new Vertex(0.0, 0.0, 1.0, 0.0F, 0.0F)))))
				.setTranslation((float) from.x(), (float) from.y(), (float) from.z());
	}

	private static Vector3f between(Vertex from, Vertex to) {
		return new Vector3f((float) (to.x() - from.x()), (float) (to.y() - from.y()), (float) (to.z() - from.z()));
	}

	/** @param sprite where the picture is on the texture; null when the texture is the picture */
	private static void submit(PoseStack poseStack, SubmitNodeCollector collector, Identifier texture, @Nullable TextureAtlasSprite sprite, List<Quad> quads,
			float shine, int light) {
		collector.submitCustomGeometry(poseStack, TYPES.apply(texture), (pose, out) -> {
			for (Quad quad : quads) {
				put(pose, out, quad.a(), sprite, shine, light);
				put(pose, out, quad.b(), sprite, shine, light);
				put(pose, out, quad.c(), sprite, shine, light);
				put(pose, out, quad.d(), sprite, shine, light);
			}
		});
	}

	private static void put(PoseStack.Pose pose, VertexConsumer out, Vertex corner, @Nullable TextureAtlasSprite sprite, float shine, int light) {
		float u = sprite == null ? corner.u() : sprite.getU(corner.u());
		float v = sprite == null ? corner.v() : sprite.getV(corner.v());
		out.addVertex(pose, (float) corner.x(), (float) corner.y(), (float) corner.z())
				.setColor(shine, shine, shine, 1.0F)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}

	private void submitNumber(PoseStack poseStack, SubmitNodeCollector collector, FormattedCharSequence number, boolean second, WirelessPartCore.View part,
			int light) {
		poseStack.pushPose();
		poseStack.mulPose(NUMBERS.get((part.face() * 4 + part.rotation()) * 2 + (second ? 1 : 0)));
		collector.submitText(poseStack, -(font.width(number) / 2), 0.0F, number, false, Font.DisplayMode.POLYGON_OFFSET, light, BLACK, 0, 0);
		poseStack.popPose();
	}

	/** From the text, whose units are those of its letters, to the block; the third axis is as long as the other two. */
	private static Matrix4fc onNumber(boolean second, int face, int rotation) {
		Vertex from = WirelessPartGeometry.turned(WirelessPartGeometry.onNumber(second, 0.0, 0.0), face, rotation);
		Vector3f right = between(from, WirelessPartGeometry.turned(WirelessPartGeometry.onNumber(second, WirelessPartGeometry.LETTER, 0.0), face, rotation));
		Vector3f down = between(from, WirelessPartGeometry.turned(WirelessPartGeometry.onNumber(second, 0.0, WirelessPartGeometry.LETTER), face, rotation));
		Vector3f in = right.cross(down, new Vector3f()).div((float) WirelessPartGeometry.LETTER);
		return new Matrix4f(new Matrix3f(right, down, in)).setTranslation((float) from.x(), (float) from.y(), (float) from.z());
	}

	@Override
	public int getViewDistance() {
		return ROD_DISTANCE;
	}
}
