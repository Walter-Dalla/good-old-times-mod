package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.Ee2Elements;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.WeatherData;

/** The shot of the Evertide Amulet: it hardens the lava it passes, leaves water where it ends, and high in the sky brings rain. */
public class WaterEssenceEntity extends EssenceEntity {
	/** Above this height a rising shot ends in rain. */
	private static final double SKY = 256.0;
	private static final int RAIN = 600;
	/** The farthest flow of lava, 1 beside the source, that turns into cobblestone. */
	private static final int NEAR_FLOW = 4;

	public WaterEssenceEntity(EntityType<? extends WaterEssenceEntity> type, Level level) {
		super(type, level);
	}

	public static WaterEssenceEntity fire(ServerLevel level, ServerPlayer shooter) {
		return launch(new WaterEssenceEntity(Ee2Elements.WATER_ESSENCE, level), level, shooter, SPEED);
	}

	@Override
	protected boolean ignores(Entity entity, ServerPlayer shooter) {
		return entity == shooter;
	}

	@Override
	protected boolean passes(ServerLevel level, ServerPlayer shooter) {
		boolean inSky = getY() > SKY && getDeltaMovement().y > 0.0;
		if (inSky) {
			WeatherData weather = level.getWeatherData();
			weather.setClearWeatherTime(0);
			weather.setRainTime(weather.isRaining() ? weather.getRainTime() + RAIN : RAIN);
			weather.setRaining(true);
		}
		BlockPos here = blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(here.offset(-1, -1, -1), here.offset(1, 1, 1))) {
			BlockState state = level.hasChunkAt(pos) ? level.getBlockState(pos) : Blocks.AIR.defaultBlockState();
			if (state.is(Blocks.LAVA) && state.getValue(LiquidBlock.LEVEL) <= NEAR_FLOW && mayChange(level, pos)) {
				Block hard = state.getFluidState().isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE;
				level.setBlock(pos, hard.defaultBlockState(), Block.UPDATE_ALL);
				Liquids.smoke(level, pos);
			}
		}
		return inSky;
	}

	@Override
	protected void hitEntity(ServerLevel level, ServerPlayer shooter, Entity target) {
		pour(level, cellOf(target));
	}

	@Override
	protected void hitBlock(ServerLevel level, ServerPlayer shooter) {
		pour(level, blockPosition());
	}

	/** Water in the air; lava that rests turns into obsidian, lava still on the move into cobblestone. */
	private void pour(ServerLevel level, BlockPos pos) {
		if (level.isOutsideBuildHeight(pos) || !mayChange(level, pos)) {
			return;
		}
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) {
			level.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
		} else if (state.is(Blocks.LAVA)) {
			boolean moves = level.getFluidTicks().hasScheduledTick(pos, state.getFluidState().getType());
			level.setBlock(pos, (moves ? Blocks.COBBLESTONE : Blocks.OBSIDIAN).defaultBlockState(), Block.UPDATE_ALL);
		}
	}
}
