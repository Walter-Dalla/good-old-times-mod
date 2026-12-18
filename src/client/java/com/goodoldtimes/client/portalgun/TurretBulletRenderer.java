package com.goodoldtimes.client.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.TurretBulletEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Draws a turret's bullet ({@code docs/modpack/portal-gun-torretas.md}, section "Bala") as a short
 * bright streak: one unlit quad along its motion, turned about that line to face the camera. As the
 * original's, the streak is {@link #LENGTH} long and reaches {@link #AHEAD} past the bullet, the rest
 * trailing behind.
 */
public class TurretBulletRenderer extends EntityRenderer<TurretBulletEntity, TurretBulletRenderer.State> {
	private static final Identifier TEXTURE = GoodOldTimes.id("textures/entity/portalgun/turret_bullet.png");
	/** Length of the streak, in blocks. */
	private static final float LENGTH = 0.9F;
	/** How far the streak reaches ahead of the bullet's position. */
	private static final float AHEAD = 0.225F;
	/** Width of the streak, in blocks. */
	private static final float WIDTH = 0.15F;

	public TurretBulletRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	/** The unit direction of the bullet's motion; zero when it stands still. */
	public static class State extends EntityRenderState {
		final Vector3f along = new Vector3f();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TurretBulletEntity bullet, State state, float partialTick) {
		super.extractRenderState(bullet, state, partialTick);
		Vec3 motion = bullet.getDeltaMovement();
		double length = motion.length();
		if (length > 1.0E-6) {
			state.along.set((float) (motion.x / length), (float) (motion.y / length), (float) (motion.z / length));
		} else {
			state.along.zero();
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		Vector3f along = state.along;
		if (along.lengthSquared() > 0.0F) {
			Vector3f toCamera = new Vector3f((float) (camera.pos.x - state.x), (float) (camera.pos.y - state.y),
					(float) (camera.pos.z - state.z));
			Vector3f side = along.cross(toCamera, new Vector3f());
			if (side.lengthSquared() < 1.0E-8F) {
				// Seen straight along its line: any side will do.
				side = along.cross(Math.abs(along.y()) < 0.9F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F),
						new Vector3f());
			}
			side.normalize(WIDTH / 2.0F);
			float centre = AHEAD - LENGTH / 2.0F;
			poseStack.pushPose();
			poseStack.translate(along.x() * centre, along.y() * centre, along.z() * centre);
			PelletRenderer.submitQuad(collector, poseStack, TEXTURE, along.mul(LENGTH / 2.0F, new Vector3f()), side);
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
	}
}
