package com.goodoldtimes.ee2.pedestal.effect;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.pedestal.PedestalContext;
import com.goodoldtimes.ee2.pedestal.PedestalEffect;
import com.goodoldtimes.ee2.ring.ArcaneRingItem;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.phys.Vec3;

/** Swiftwolf's Rending Gale on a pedestal: lightning on the monsters near, more of it in bad weather, and now and then a loose bolt. */
public final class StormEffect implements PedestalEffect {
	private static final int LOOSE_CHANCE = 1000;
	private static final int STRIKE_CHANCE = 60;
	private static final int LOOSE_REACH = 5;

	@Override
	public void tick(PedestalContext context) {
		if (context.justActivated()) {
			context.setCooldown(ItemReach.COOLDOWN);
		}
		if (!context.activated()) {
			return;
		}
		ServerLevel level = context.level();
		RandomSource random = level.getRandom();
		if (random.nextInt(LOOSE_CHANCE / ((level.isRaining() ? 2 : 1) * (level.isThundering() ? 2 : 1))) == 0) {
			BlockPos struck = looseTarget(level, context.pos());
			if (struck != null) {
				ArcaneRingItem.bolt(level, Vec3.atLowerCornerOf(struck));
			}
		}
		for (Monster monster : level.getEntitiesOfClass(Monster.class, ItemReach.box(context.pos()))) {
			if (random.nextInt(STRIKE_CHANCE) == 0) {
				strike(level, monster, random);
			}
		}
	}

	/**
	 * The highest block of the first column around the pedestal that has any, by x and then by z: over the ground always the
	 * corner of lowest x and z. The original meant that corner, and by a slip added its x to the pedestal's z.
	 *
	 * @return null when no column has a block
	 */
	public static @Nullable BlockPos looseTarget(ServerLevel level, BlockPos pedestal) {
		for (int x = -LOOSE_REACH; x <= LOOSE_REACH; x++) {
			for (int z = -LOOSE_REACH; z <= LOOSE_REACH; z++) {
				BlockPos column = pedestal.offset(x, 0, z);
				if (level.hasChunkAt(column)) {
					int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1;
					if (top >= level.getMinY()) {
						return column.atY(top);
					}
				}
			}
		}
		return null;
	}

	private static void strike(ServerLevel level, Monster monster, RandomSource random) {
		ArcaneRingItem.bolt(level, monster.position());
		WeatherData weather = level.getWeatherData();
		if (!level.canSeeSky(monster.blockPosition()) || !weather.isThundering() && !weather.isRaining()) {
			return;
		}
		int most = weather.isThundering() ? 3 : 2;
		// The limit is drawn again for each bolt, so the last ones are rarer.
		for (int i = 0; i <= random.nextInt(most); i++) {
			ArcaneRingItem.bolt(level, monster.position());
		}
	}
}
