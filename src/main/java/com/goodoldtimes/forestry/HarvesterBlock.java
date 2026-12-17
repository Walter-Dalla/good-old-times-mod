package com.goodoldtimes.forestry;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.forestry.cultivation.HarvesterKind;

import net.minecraft.core.BlockPos;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * One of Forestry's harvesters: a whole cube whose six faces always look the same way, with no
 * screen. What it cuts is its {@link #kind}'s, and the work is its block entity's.
 */
public class HarvesterBlock extends BaseEntityBlock {
	private final HarvesterKind kind;

	public HarvesterBlock(HarvesterKind kind, Properties properties) {
		super(properties);
		this.kind = kind;
	}

	/** The stone of {@link FactoryMachineBlock#machineProperties()}, as a full cube. */
	static BlockBehaviour.Properties harvesterProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.STONE)
				.strength(1.5F)
				.requiresCorrectToolForDrops();
	}

	public HarvesterKind kind() {
		return kind;
	}

	/** None: the game opens the menu of any container for a spectator, and a harvester has no menu. */
	@Override
	protected @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
		return null;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new HarvesterBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return level.isClientSide() ? null
				: createTickerHelper(type, ForestryHarvesters.BLOCK_ENTITY, FactoryMachineBlockEntity::serverTick);
	}
}
