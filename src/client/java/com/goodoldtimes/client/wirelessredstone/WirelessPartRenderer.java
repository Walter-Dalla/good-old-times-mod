package com.goodoldtimes.client.wirelessredstone;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Quad;
import com.goodoldtimes.client.wirelessredstone.TrackerGeometry.Vertex;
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
 * <li>the pearl, which turns, bobs, glows and blinks as {@link PartRule} says, up to 64 blocks away;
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
	/** How far the original draws the pearl and the number, in blocks; the rod goes with the chunk, 32 of them at most. */
	private static final double PEARL_DISTANCE = 64.0;
	private static final int ROD_DISTANCE = 512;

	/** As the game's entities with holes in their texture and one-sided faces, but with no light by direction. */
	private static final EntityRenderPipelineVariant UNSHADED = new EntityRenderPipelineVariant("good-old-times_unshaded", ColorTargetState.DEFAULT,
			DepthStencilState.DEFAULT, EntityRenderPipelineVariant.Lighting.NONE, false, false, true, true, false, false, false, false, false);
	private static final Function<Identifier, RenderType> TYPES = Util.memoize(texture -> RenderType.create("good-old-times_unshaded",
			RenderSetup.nonOitBuilder(RenderPipelines.entity(new RenderPipelines.EntityParameters(UNSHADED, null))).withTexture("Sampler0", texture)
					.useLightmap().createRenderSetup()));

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
		/** Whether the pearl and the number are near enough. */
		boolean near;
		float angle;
		double bob;
		float light;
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
		state.brightness = level.getLightLevelDependentMagicValue(state.blockPos);
		state.near = Vec3.atCenterOf(state.blockPos).closerThan(camera, PEARL_DISTANCE);
		if (!state.near) {
			return;
		}
		long time = level.getGameTime();
		if (part.type() == PartRule.JAMMER) {
			int frequency = PartRule.jammerFrequency(jammers.getOrDefault(host, Ether.NO_FREQUENCY), level.getRandom()::nextInt);
			jammers.put(host, frequency);
			state.angle = part.on() ? 0.0F : PartRule.rotation(time, frequency, partial);
			state.light = PartRule.jammerLight(state.brightness, !part.on());
		} else {
			state.angle = PartRule.pearlAngle(part.spinOffset(), time, part.frequency(), partial);
			state.light = PartRule.pearlLight(state.brightness, part.blink(), part.jammed(), part.on(), part.frequency());
		}
		state.bob = PartRule.bob(time, state.blockPos.getX(), state.blockPos.getY(), state.blockPos.getZ(), partial, PartRule.bobAmplitude(part.type()));
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		WirelessPartCore.View part = state.part;
		if (part == null) {
			return;
		}
		if (part.type() != PartRule.RECEIVER) {
			submitRod(poseStack, collector, part.type(), part.face(), part.rotation(), state.brightness, state.lightCoords);
		}
		if (state.near) {
			submitPearl(poseStack, collector, part.type(), state.angle, state.bob, part.face(), part.rotation(), state.light, state.lightCoords);
			if (part.type() != PartRule.JAMMER) {
				FormattedCharSequence number = Component.literal(Integer.toString(part.frequency())).getVisualOrderText();
				submitNumber(poseStack, collector, number, false, part, state.lightCoords);
				submitNumber(poseStack, collector, number, true, part, state.lightCoords);
			}
		}
	}

	/** What stands on the plate of an item, under the pearl: the rod of its type, or the dish of a receiver. */
	static void submitStanding(PoseStack poseStack, SubmitNodeCollector collector, int type, int rotation, int light) {
		if (type == PartRule.RECEIVER) {
			submit(poseStack, collector, TextureAtlas.LOCATION_BLOCKS, WirelessPartDraw.obsidian(), WirelessPartGeometry.dishRods(), 0, rotation, 1.0F, light);
			submit(poseStack, collector, SHEET_TEXTURE, null, WirelessPartGeometry.dish(), 0, rotation, 1.0F, light);
		} else {
			submitRod(poseStack, collector, type, 0, rotation, 1.0F, light);
		}
	}

	private static void submitRod(PoseStack poseStack, SubmitNodeCollector collector, int type, int face, int rotation, float brightness, int light) {
		if (type == PartRule.JAMMER) {
			submit(poseStack, collector, BLAZE_TEXTURE, null, WirelessPartGeometry.blazeRod(), face, rotation, brightness, light);
		} else {
			submit(poseStack, collector, TextureAtlas.LOCATION_BLOCKS, WirelessPartDraw.obsidian(), WirelessPartGeometry.obsidianRod(), face, rotation,
					brightness, light);
		}
	}

	static void submitPearl(PoseStack poseStack, SubmitNodeCollector collector, int type, float angle, double bob, int face, int rotation, float shine,
			int light) {
		submit(poseStack, collector, PEARL_TEXTURE, null, WirelessPartGeometry.pearl(type, angle, bob), face, rotation, shine, light);
	}

	/** @param sprite where the picture is on the texture; null when the texture is the picture */
	private static void submit(PoseStack poseStack, SubmitNodeCollector collector, Identifier texture, @Nullable TextureAtlasSprite sprite, List<Quad> quads,
			int face, int rotation, float shine, int light) {
		List<Quad> turned = WirelessPartGeometry.turned(quads, face, rotation);
		collector.submitCustomGeometry(poseStack, TYPES.apply(texture), (pose, out) -> {
			for (Quad quad : turned) {
				for (Vertex corner : quad.vertices()) {
					put(pose, out, corner, sprite == null ? corner.u() : sprite.getU(corner.u()), sprite == null ? corner.v() : sprite.getV(corner.v()), shine, light);
				}
			}
		});
	}

	private static void put(PoseStack.Pose pose, VertexConsumer out, Vertex corner, float u, float v, float shine, int light) {
		out.addVertex(pose, (float) corner.x(), (float) corner.y(), (float) corner.z())
				.setColor(shine, shine, shine, 1.0F)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(light)
				.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}

	private void submitNumber(PoseStack poseStack, SubmitNodeCollector collector, FormattedCharSequence number, boolean second, WirelessPartCore.View part,
			int light) {
		Vertex from = onNumber(second, 0.0, 0.0, part);
		Vertex right = onNumber(second, WirelessPartGeometry.LETTER, 0.0, part);
		Vertex down = onNumber(second, 0.0, WirelessPartGeometry.LETTER, part);
		Vector3f across = new Vector3f((float) (right.x() - from.x()), (float) (right.y() - from.y()), (float) (right.z() - from.z()));
		Vector3f along = new Vector3f((float) (down.x() - from.x()), (float) (down.y() - from.y()), (float) (down.z() - from.z()));
		Vector3f in = across.cross(along, new Vector3f()).div((float) WirelessPartGeometry.LETTER);
		Matrix4f onPlate = new Matrix4f(new Matrix3f(across, along, in)).setTranslation((float) from.x(), (float) from.y(), (float) from.z());
		poseStack.pushPose();
		poseStack.mulPose(onPlate);
		collector.submitText(poseStack, -(font.width(number) / 2), 0.0F, number, false, Font.DisplayMode.POLYGON_OFFSET, light, BLACK, 0, 0);
		poseStack.popPose();
	}

	private static Vertex onNumber(boolean second, double right, double down, WirelessPartCore.View part) {
		return WirelessPartGeometry.turned(WirelessPartGeometry.onNumber(second, right, down), part.face(), part.rotation());
	}

	@Override
	public int getViewDistance() {
		return ROD_DISTANCE;
	}
}
