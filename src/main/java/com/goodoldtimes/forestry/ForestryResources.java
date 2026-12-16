package com.goodoldtimes.forestry;

import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * Registration of the Forestry world resources: the apatite ore and the apatite it drops, bog
 * earth and the peat it turns into, bituminous peat, ash, Forestry's fertilizer and compost. The
 * creative tab lists them in field order. Called from {@link Forestry#register()}.
 */
public final class ForestryResources {
	/** Burn time of peat in a furnace, in ticks (eight items). */
	public static final int PEAT_BURN_TICKS = 1600;

	/**
	 * Apatite ore: stone, hardness 3, resistance 3 (1.2.5 set 5, stored x 3 and read / 5, as the tin
	 * ore's), a stone pickaxe or better, else nothing drops. It drops one {@link #APATITE}.
	 */
	public static final Block APATITE_ORE = CoreBlocks.register("apatite_ore", Block::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(3.0F, 3.0F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.STONE);

	/** Bog earth: hardness 0.5, grass sound, a shovel mines it fast and the hand also collects it. */
	public static final BogEarthBlock BOG_EARTH = CoreBlocks.register("bog_earth", BogEarthBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.DIRT)
			.strength(0.5F)
			.sound(BlockSoundSets.GRASS)
			.randomTicks(), CoreBlocks.Tool.SHOVEL, CoreBlocks.Tier.ANY);

	public static final BlockItem APATITE_ORE_ITEM = CoreItems.register("apatite_ore", properties -> new BlockItem(APATITE_ORE, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem BOG_EARTH_ITEM = CoreItems.register("bog_earth", properties -> new BlockItem(BOG_EARTH, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final Item APATITE = plain("apatite");
	/** Peat, from mature bog earth; a furnace fuel of {@link #PEAT_BURN_TICKS} ticks. */
	public static final Item PEAT = CoreItems.register("peat", Item::new, new Item.Properties().component(DataComponents.COOKING_FUEL,
			new CookingFuel(new ResolvableInt.Constant(PEAT_BURN_TICKS),
					ResolvableFloat.fromKey(ContextFloatProviders.COOKING_DEFAULT_SPEED_MULTIPLIER))));
	public static final Item BITUMINOUS_PEAT = plain("bituminous_peat");
	public static final Item ASH = plain("ash");
	/** Forestry's fertilizer; IndustrialCraft 2's is {@code fertilizer}. */
	public static final Item FORESTRY_FERTILIZER = plain("forestry_fertilizer");
	public static final Item COMPOST = plain("compost");

	private ForestryResources() {
	}

	private static Item plain(String path) {
		return CoreItems.register(path, Item::new, new Item.Properties());
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, APATITE_ORE_ITEM, BOG_EARTH_ITEM, APATITE, PEAT, BITUMINOUS_PEAT, ASH, FORESTRY_FERTILIZER, COMPOST);
	}
}
