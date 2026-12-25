package com.goodoldtimes.ee2.element;

import java.util.List;
import java.util.Optional;

import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.FuelPayer;
import com.goodoldtimes.ee2.FuelPayer.Slot;
import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.phys.Vec3;

/** The shot of the Swiftwolf's Rending Gale: in good weather it throws a creature, in bad weather it calls lightning, and high in the rain a storm. */
public class WindEssenceEntity extends EssenceEntity {
	/** From this height a rising shot ends. */
	private static final double SKY = 127.0;
	private static final int STORM = 300;
	private static final double LIFT = 1.267;
	/** The price of lightning, in units of 384 EMC. */
	private static final int LIGHTNING = 2;

	public WindEssenceEntity(EntityType<? extends WindEssenceEntity> type, Level level) {
		super(type, level);
	}

	public static WindEssenceEntity fire(ServerLevel level, ServerPlayer shooter) {
		return launch(new WindEssenceEntity(Ee2Elements.WIND_ESSENCE, level), level, shooter, SPEED);
	}

	@Override
	protected boolean passes(ServerLevel level, ServerPlayer shooter) {
		if (getY() < SKY || getDeltaMovement().y <= 0.0) {
			return false;
		}
		WeatherData weather = level.getWeatherData();
		if (weather.isRaining() && payStorm(shooter)) {
			weather.setThunderTime(weather.isThundering() ? weather.getThunderTime() + STORM : STORM);
			weather.setThundering(true);
		}
		return true;
	}

	private static boolean payStorm(ServerPlayer shooter) {
		return PowerPayer.payStar(shooter, 64) || PowerPayer.payItem(shooter, Items.REDSTONE, 1);
	}

	@Override
	protected void hitEntity(ServerLevel level, ServerPlayer shooter, Entity target) {
		BlockPos pos = cellOf(target);
		WeatherData weather = level.getWeatherData();
		if (!level.canSeeSky(pos) || !weather.isThundering() && !weather.isRaining()) {
			if (Liquids.payRedstone(shooter)) {
				Vec3 velocity = getDeltaMovement();
				target.addDeltaMovement(new Vec3(velocity.x * 2.0, LIFT, velocity.z * 2.0));
				target.needsSync = true;
				target.syncVelocity |= target instanceof Player;
			}
		} else {
			strike(level, shooter, pos);
		}
		// The original goes on to what it does on a block, so in bad weather it strikes, and is paid, twice.
		strike(level, shooter, pos);
	}

	@Override
	protected void hitBlock(ServerLevel level, ServerPlayer shooter) {
		strike(level, shooter, blockPosition());
	}

	/** Under the open sky: one bolt in the rain, two to four in a storm. */
	private static void strike(ServerLevel level, ServerPlayer shooter, BlockPos pos) {
		WeatherData weather = level.getWeatherData();
		if (!weather.isThundering() && !weather.isRaining() || !level.canSeeSky(pos) || !payLightning(shooter)) {
			return;
		}
		bolt(level, pos);
		if (weather.isThundering()) {
			for (int i = 0; i <= level.getRandom().nextInt(3); i++) {
				bolt(level, pos);
			}
		}
	}

	private static boolean payLightning(ServerPlayer shooter) {
		Optional<List<Slot>> paid = FuelPayer.payEssence(PowerPayer.slots(shooter), LIGHTNING);
		paid.ifPresent(left -> PowerPayer.take(shooter, left));
		return paid.isPresent();
	}

	private static void bolt(ServerLevel level, BlockPos pos) {
		LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
		if (bolt != null) {
			bolt.snapTo(pos.getX(), pos.getY(), pos.getZ());
			level.addFreshEntity(bolt);
		}
	}
}
