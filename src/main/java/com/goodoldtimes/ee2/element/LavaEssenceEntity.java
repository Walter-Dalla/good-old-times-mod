package com.goodoldtimes.ee2.element;

import java.util.List;
import java.util.Optional;

import com.goodoldtimes.ee2.Ee2Elements;
import com.goodoldtimes.ee2.FuelPayer.Slot;
import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.WeatherData;

/** The shot of the Volcanite Amulet: it dries the water it passes, burns, leaves lava where it ends, and high in the sky stops the rain. */
public class LavaEssenceEntity extends EssenceEntity {
	private static final double SLOW = 0.991F;
	/** Above this height a rising shot ends the bad weather. */
	private static final double SKY = 256.0;

	public LavaEssenceEntity(EntityType<? extends LavaEssenceEntity> type, Level level) {
		super(type, level);
	}

	public static LavaEssenceEntity fire(ServerLevel level, ServerPlayer shooter) {
		return launch(new LavaEssenceEntity(Ee2Elements.LAVA_ESSENCE, level), level, shooter, SLOW);
	}

	/** It dries the water before touching it. */
	@Override
	protected boolean diesInWater() {
		return false;
	}

	@Override
	protected boolean ignores(Entity entity, ServerPlayer shooter) {
		return entity == shooter;
	}

	@Override
	protected boolean passes(ServerLevel level, ServerPlayer shooter) {
		boolean inSky = getY() > SKY && getDeltaMovement().y > 0.0;
		if (inSky && pay(shooter, 1, 1)) {
			clearSky(level.getWeatherData());
		}
		BlockPos here = blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(here.offset(-2, -2, -2), here.offset(2, 2, 2))) {
			if (level.hasChunkAt(pos) && !level.getFluidState(pos).isEmpty() && mayChange(level, pos) && Liquids.dry(level, pos, shooter)) {
				hiss(level);
			}
		}
		return inSky;
	}

	private static void clearSky(WeatherData weather) {
		if (weather.isThundering()) {
			weather.setThundering(false);
			weather.setThunderTime(0);
		}
		if (weather.isRaining()) {
			weather.setRaining(false);
			weather.setRainTime(0);
		}
	}

	private static boolean pay(ServerPlayer shooter, int points, int redstone) {
		return PowerPayer.payStar(shooter, points) || PowerPayer.payItem(shooter, Items.REDSTONE, redstone);
	}

	/** Also what does not burn takes the payment. */
	@Override
	protected void hitEntity(ServerLevel level, ServerPlayer shooter, Entity target) {
		boolean paid = pay(shooter, 2, 2);
		if (!target.fireImmune() && !(target instanceof ServerPlayer player && HotbarGift.isFireproof(player))) {
			target.hurtServer(level, level.damageSources().lava(), paid ? 12.0F : 1.0F);
			target.igniteForSeconds(paid ? 600.0F : 10.0F);
		}
	}

	/** Paid also when the place is taken. */
	@Override
	protected void hitBlock(ServerLevel level, ServerPlayer shooter) {
		BlockPos pos = blockPosition();
		if (!level.isOutsideBuildHeight(pos) && mayChange(level, pos) && (pay(shooter, 64, 1) || payCoal(shooter, pos.getX())) && level.isEmptyBlock(pos)) {
			level.setBlock(pos, Blocks.LAVA.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	private static boolean payCoal(ServerPlayer shooter, int x) {
		Optional<List<Slot>> paid = LavaPriceRule.payCoal(PowerPayer.slots(shooter), x);
		paid.ifPresent(left -> PowerPayer.take(shooter, left));
		return paid.isPresent();
	}
}
