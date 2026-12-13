package com.goodoldtimes.client.ic2;

import org.joml.Vector3f;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.MiningLaserEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a beam of the mining laser as a thin glowing streak, one block long, trailing behind the
 * entity along its direction: two crossed strips of {@code textures/entity/mining_laser.png}, so it
 * reads from any side.
 */
public class MiningLaserRenderer extends EntityRenderer<MiningLaserEntity, MiningLaserRenderer.State> {
	private static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/mining_laser.png");
	/** Length of the streak, the distance a beam moves in a tick. */
	private static final float LENGTH = 1.0f;
	/** Half the width of each strip. */
	private static final float HALF_WIDTH = 0.06f;

	public MiningLaserRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	/** The direction of the beam, a unit vector. */
	public static class State extends EntityRenderState {
		final Vector3f direction = new Vector3f(0.0f, 0.0f, 1.0f);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(MiningLaserEntity entity, State state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		Vec3 motion = entity.getDeltaMovement();
		Vec3 direction = motion.lengthSqr() > 1.0e-6 ? motion.normalize() : Entity.calculateViewVector(entity.getXRot(), entity.getYRot());
		state.direction.set((float) direction.x, (float) direction.y, (float) direction.z);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		Vector3f direction = new Vector3f(state.direction);
		Vector3f side = new Vector3f(direction).cross(0.0f, 1.0f, 0.0f);
		if (side.lengthSquared() < 1.0e-6f) {
			side.set(1.0f, 0.0f, 0.0f);
		}
		side.normalize();
		Vector3f across = new Vector3f(direction).cross(side).normalize();
		collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(TEXTURE), (pose, buffer) -> {
			strip(pose, buffer, direction, side, across);
			strip(pose, buffer, direction, across, side);
		});
		super.submit(state, poseStack, collector, camera);
	}

	/** One strip, {@code width} wide, from the entity back along {@code direction}; both faces. */
	private static void strip(PoseStack.Pose pose, VertexConsumer buffer, Vector3f direction, Vector3f width, Vector3f normal) {
		Vector3f tail = new Vector3f(direction).mul(-LENGTH);
		Vector3f half = new Vector3f(width).mul(HALF_WIDTH);
		Vector3f a = new Vector3f(half);
		Vector3f b = new Vector3f(half).negate();
		Vector3f c = new Vector3f(tail).sub(half);
		Vector3f d = new Vector3f(tail).add(half);
		vertex(pose, buffer, a, 0.0f, 0.0f, normal);
		vertex(pose, buffer, b, 0.0f, 1.0f, normal);
		vertex(pose, buffer, c, 1.0f, 1.0f, normal);
		vertex(pose, buffer, d, 1.0f, 0.0f, normal);
		Vector3f back = new Vector3f(normal).negate();
		vertex(pose, buffer, d, 1.0f, 0.0f, back);
		vertex(pose, buffer, c, 1.0f, 1.0f, back);
		vertex(pose, buffer, b, 0.0f, 1.0f, back);
		vertex(pose, buffer, a, 0.0f, 0.0f, back);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vector3f at, float u, float v, Vector3f normal) {
		buffer.addVertex(pose, at.x, at.y, at.z)
				.setColor(-1)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightCoordsUtil.FULL_BRIGHT)
				.setNormal(pose, normal.x, normal.y, normal.z);
	}
}
