package com.goodoldtimes.ic2;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * IndustrialCraft 2's construction foam wall: what the foam hardens into. It has one of the 16
 * colours and is born light grey; it drops nothing and has no item. Spec:
 * {@code docs/modpack/industrialcraft-2-espuma.md}.
 */
public class FoamWallBlock extends Block {
	/** The wall's colour, one texture each. */
	public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);
	/** Colour of a wall the foam hardens into. */
	public static final DyeColor HARDENED = DyeColor.LIGHT_GRAY;

	public FoamWallBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(COLOR, HARDENED));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(COLOR);
	}
}
