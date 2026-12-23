package com.goodoldtimes.forestry;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.forestry.apiculture.HiveDropRule;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** A wild hive. A player gets its bees only with the scoop; a machine or an explosion needs no tool. */
public final class HiveBlock extends Block {
	private final String kind;

	/** @param kind the hive's key in {@link com.goodoldtimes.forestry.apiculture.BeeTables#HIVES} */
	public HiveBlock(String kind, Properties properties) {
		super(properties);
		this.kind = kind;
	}

	/** The bees of {@link HiveDropRule}; in an explosion that spoils drops, each is lost with the game's own odds. */
	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		RandomSource random = params.getLevel().getRandom();
		Float radius = params.getOptionalParameter(LootContextParams.EXPLOSION_RADIUS);
		List<ItemStack> bees = new ArrayList<>();
		for (HiveDropRule.Drop drop : HiveDropRule.roll(kind, random::nextInt)) {
			if (radius == null || random.nextFloat() <= 1.0F / radius) {
				bees.add(ForestryBees.stack(drop.kind().equals(HiveDropRule.PRINCESS) ? ForestryBees.PRINCESS : ForestryBees.DRONE, drop.genome()));
			}
		}
		return bees;
	}
}
