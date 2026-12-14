package com.goodoldtimes.client.portalgun;

import java.util.List;

import com.goodoldtimes.portalgun.rule.ColourRule;
import com.goodoldtimes.portalgun.rule.SparkRule;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * One spark of a shot that opens no portal ({@code docs/modpack/portal-gun.md}, section Projétil):
 * its start, fall and death come from {@link SparkRule}, with this particle's random; it collides
 * with blocks, is tinted with the shot's colour at the portal gain and keeps the light of its place.
 */
public class PortalSparkParticle extends SingleQuadParticle {
	/** Side of the spark's collision box. */
	private static final float BOX = 0.01F;

	private final SparkRule.Spark spark;

	PortalSparkParticle(ClientLevel level, double x, double y, double z, ColorParticleOption option, SpriteSet sprites) {
		super(level, x, y, z, sprites.first());
		this.spark = SparkRule.spawn(this.random::nextDouble);
		setSprite(sprites.get(spark.sprite(), SparkRule.SPRITES - 1));
		this.quadSize *= SparkRule.SIZE_FACTOR;
		setSize(BOX, BOX);
		this.xd = spark.vx();
		this.yd = spark.vy();
		this.zd = spark.vz();
		int rgb = channel(option.getRed()) << 16 | channel(option.getGreen()) << 8 | channel(option.getBlue());
		int tinted = ColourRule.tint(rgb, ColourRule.GAIN_PORTAL);
		setColor((tinted >> 16 & 0xFF) / 255.0F, (tinted >> 8 & 0xFF) / 255.0F, (tinted & 0xFF) / 255.0F);
	}

	private static int channel(float value) {
		return Math.clamp(Math.round(value * 255.0F), 0, 255);
	}

	@Override
	public void tick() {
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;
		SparkRule.tick(spark, this::moveSpark, this.random::nextDouble);
		this.xd = spark.vx();
		this.yd = spark.vy();
		this.zd = spark.vz();
		if (!spark.alive()) {
			remove();
		}
	}

	/** Moves by the spark's speeds against the blocks; a blocked axis loses its speed. */
	private SparkRule.Contact moveSpark(SparkRule.Spark moving) {
		Vec3 wanted = new Vec3(moving.vx(), moving.vy(), moving.vz());
		AABB box = getBoundingBox();
		Vec3 moved = Entity.collideBoundingBox((Entity) null, wanted, box, this.level, List.of());
		setBoundingBox(box.move(moved));
		setLocationFromBoundingbox();
		moving.setVelocity(moved.x != wanted.x ? 0.0 : moving.vx(), moved.y != wanted.y ? 0.0 : moving.vy(),
				moved.z != wanted.z ? 0.0 : moving.vz());
		boolean onGround = moved.y != wanted.y && wanted.y < 0.0;
		this.onGround = onGround;
		return new SparkRule.Contact(onGround, insideBlock());
	}

	/** A solid block in the spark's cell, or a liquid whose surface is above the spark. */
	private boolean insideBlock() {
		BlockPos pos = BlockPos.containing(this.x, this.y, this.z);
		BlockState state = this.level.getBlockState(pos);
		FluidState fluid = state.getFluidState();
		if (!fluid.isEmpty()) {
			return this.y < pos.getY() + fluid.getHeight(this.level, pos);
		}
		return state.isSolid();
	}

	/** The light of the place blended towards full by the spark's age, which never advances. */
	@Override
	protected int getLightCoords(float partialTick) {
		int base = super.getLightCoords(partialTick);
		int lifetime = Math.max(1, spark.lifetime());
		return LightCoordsUtil.pack(blend(LightCoordsUtil.block(base), lifetime), blend(LightCoordsUtil.sky(base), lifetime));
	}

	private int blend(int light, int lifetime) {
		return Math.round(SparkRule.brightness(light / 15.0F, this.age, lifetime) * 15.0F);
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}

	/** Makes the sparks of {@code PortalGun.PORTAL_SPARK}; the speed the server sends is ignored. */
	public record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
		@Override
		public Particle createParticle(ColorParticleOption option, ClientLevel level, double x, double y, double z, double xd,
				double yd, double zd, RandomSource random) {
			return new PortalSparkParticle(level, x, y, z, option, sprites);
		}
	}
}
