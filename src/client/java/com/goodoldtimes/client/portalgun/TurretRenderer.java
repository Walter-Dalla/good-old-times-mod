package com.goodoldtimes.client.portalgun;

import java.util.SplittableRandom;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.portalgun.TurretEntity;
import com.goodoldtimes.portalgun.rule.TurretRule;
import com.goodoldtimes.portalgun.rule.TurretRule.Kind;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Draws a turret ({@code docs/modpack/portal-gun-torretas.md}): {@link TurretModel} in the skin of its
 * kind, the body on its own yaw and the panels on the head's, a bouncy one tinted cyan but for its eye. A dying one
 * tips over as any creature does. No name tag.
 * <p>
 * A guard or faulty turret that lives, does not bounce and is not held shows its laser sight, as the original's: a
 * thin red line from just ahead of its eye along the head's look, up to {@link TurretRule#RANGE} or the
 * first block or entity it meets (an entity's box grown by {@link #LASER_MARGIN}). A faulty turret's
 * line is off one tick in {@link TurretGeometry#LASER_FLICKER}.
 */
public class TurretRenderer extends MobRenderer<TurretEntity, TurretRenderer.State, TurretModel> {
	private static final Identifier GUARD = GoodOldTimes.id("textures/entity/portalgun/turret_guard.png");
	private static final Identifier SINGING = GoodOldTimes.id("textures/entity/portalgun/turret_singing.png");
	private static final Identifier FAULTY = GoodOldTimes.id("textures/entity/portalgun/turret_faulty.png");
	private static final Identifier LASER = GoodOldTimes.id("textures/entity/portalgun/turret_laser.png");
	private static final float SHADOW = 0.3F;
	/** The laser starts this far ahead of the eye, along the body's facing. */
	private static final double LASER_START = 0.37;
	/** How much an entity's box grows on every side for the laser. */
	private static final float LASER_MARGIN = 0.3F;
	/** Red, at 150 of 255. */
	private static final int LASER_COLOUR = 0x96FF0000;
	/** Width of the line, in blocks. */
	private static final float LASER_WIDTH = 0.025F;

	public TurretRenderer(EntityRendererProvider.Context context) {
		super(context, new TurretModel(context.bakeLayer(TurretModel.LAYER), false), SHADOW);
		addLayer(new EyeLayer(this, new TurretModel(context.bakeLayer(TurretModel.LAYER), true)));
	}

	/** The eye, drawn in the skin with no tint: a bouncy turret's cyan leaves it out, as the original's. */
	private static final class EyeLayer extends RenderLayer<State, TurretModel> {
		private final TurretModel eye;

		EyeLayer(RenderLayerParent<State, TurretModel> parent, TurretModel eye) {
			super(parent);
			this.eye = eye;
		}

		@Override
		public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
			Identifier skin = skin(state.kind);
			collector.submitModel(eye, state, poseStack, eye.renderType(skin), light, LivingEntityRenderer.getOverlayCoords(state, 0.0F),
					state.outlineColor);
		}
	}

	/** The kind, whether it bounces, and the laser's two ends from the turret's feet when it shows. */
	public static class State extends TurretModel.State {
		Kind kind = Kind.GUARD;
		boolean bouncy;
		boolean laser;
		final Vector3f laserFrom = new Vector3f();
		final Vector3f laserTo = new Vector3f();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TurretEntity turret, State state, float partialTick) {
		super.extractRenderState(turret, state, partialTick);
		state.kind = turret.kind();
		state.bouncy = turret.isBouncy();
		state.retraction = turret.retraction();
		state.previousRetraction = turret.previousRetraction();
		state.partialTick = partialTick;
		// The client turns its body to the synced yaw each tick: between two ticks it is drawn on the way.
		float bodyYaw = Mth.rotLerp(partialTick, turret.yBodyRotO, turret.yBodyRot);
		float headYaw = turret.getYRot(partialTick);
		state.bodyRot = bodyYaw;
		state.yRot = TurretGeometry.headYaw(bodyYaw, headYaw);
		state.xRot = turret.getXRot(partialTick);
		state.laser = showsLaser(turret, state) && traceLaser(turret, state, partialTick, bodyYaw, headYaw);
	}

	/** The rule of {@link TurretGeometry#showsLaser}, the faulty turret's roll made anew each tick from its id. */
	private static boolean showsLaser(TurretEntity turret, State state) {
		int roll = new SplittableRandom(turret.getId() * 31L + turret.tickCount).nextInt(TurretGeometry.LASER_FLICKER);
		return TurretGeometry.showsLaser(state.kind, turret.isAlive() && state.deathTime <= 0.0F, state.bouncy, turret.isHeldSynced(), roll);
	}

	/** One block clip and one entity look along the head; fills the laser's ends. */
	private static boolean traceLaser(TurretEntity turret, State state, float partialTick, float bodyYaw, float headYaw) {
		Vec3 feet = turret.getPosition(partialTick);
		Vec3 eye = turret.getEyePosition(partialTick);
		Vec3 look = Vec3.directionFromRotation(state.xRot, headYaw);
		Vec3 end = eye.add(look.scale(TurretRule.RANGE));
		HitResult block = turret.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, turret));
		if (block.getType() != HitResult.Type.MISS) {
			end = block.getLocation();
		}
		EntityHitResult entity = ProjectileUtil.getEntityHitResult(turret.level(), turret, eye, end,
				turret.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0), other -> met(turret, other), LASER_MARGIN);
		if (entity != null) {
			end = entity.getLocation();
		}
		double radians = Math.toRadians(bodyYaw);
		Vec3 from = eye.add(-Math.sin(radians) * LASER_START, 0.0, Math.cos(radians) * LASER_START);
		state.laserFrom.set((float) (from.x - feet.x), (float) (from.y - feet.y), (float) (from.z - feet.z));
		state.laserTo.set((float) (end.x - feet.x), (float) (end.y - feet.y), (float) (end.z - feet.z));
		return true;
	}

	private static boolean met(TurretEntity turret, Entity other) {
		return other != turret && other.isPickable() && !other.isSpectator();
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		if (state.laser) {
			Vector3f toCamera = new Vector3f((float) (camera.pos.x - state.x), (float) (camera.pos.y - state.y),
					(float) (camera.pos.z - state.z));
			TurretBulletRenderer.submitStreak(collector, poseStack, LASER, state.laserFrom, state.laserTo, LASER_WIDTH, toCamera,
					LASER_COLOUR);
		}
	}

	@Override
	public Identifier getTextureLocation(State state) {
		return skin(state.kind);
	}

	private static Identifier skin(Kind kind) {
		return switch (kind) {
			case GUARD -> GUARD;
			case SINGING -> SINGING;
			case FAULTY -> FAULTY;
		};
	}

	@Override
	protected void scale(State state, PoseStack poseStack) {
		poseStack.scale(TurretGeometry.SCALE, TurretGeometry.SCALE, TurretGeometry.SCALE);
	}

	@Override
	protected int getModelTint(State state) {
		return state.bouncy ? TurretGeometry.BOUNCY_TINT : super.getModelTint(state);
	}

	@Override
	protected boolean shouldShowName(TurretEntity turret, double distanceSquared) {
		return false;
	}
}
