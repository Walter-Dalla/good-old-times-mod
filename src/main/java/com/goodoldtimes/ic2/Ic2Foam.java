package com.goodoldtimes.ic2;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 construction foam (spec:
 * {@code docs/modpack/industrialcraft-2-espuma.md}); called from {@link Ic2#register()}. Other
 * lanes read the public fields.
 */
public final class Ic2Foam {
	/**
	 * Hardness 0.01 and 1.2.5's blast resistance 10 (6 on today's scale, as in
	 * {@code industrialcraft-2-construcao.md}), wool sound, no collision, lets light through,
	 * drops nothing, ticks at random; a normal cube for redstone.
	 */
	public static final FoamBlock CONSTRUCTION_FOAM = CoreBlocks.register("construction_foam", FoamBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOL)
			.strength(0.01F, 6.0F)
			.sound(BlockSoundSets.WOOL)
			.noCollision()
			.noOcclusion()
			.isRedstoneConductor((state, level, pos) -> true)
			.noLootTable()
			.randomTicks(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem CONSTRUCTION_FOAM_ITEM = CoreItems.register("construction_foam",
			properties -> new BlockItem(CONSTRUCTION_FOAM, properties), new Item.Properties().useBlockDescriptionPrefix());
	/**
	 * Hardness 3 and 1.2.5's blast resistance 30 (18 on today's scale), stone sound, a stone
	 * pickaxe, drops nothing (not even to Silk Touch); no item.
	 */
	public static final FoamWallBlock CONSTRUCTION_FOAM_WALL = CoreBlocks.register("construction_foam_wall", FoamWallBlock::new,
			BlockBehaviour.Properties.of()
					.mapColor(MapColor.STONE)
					.requiresCorrectToolForDrops()
					.strength(3.0F, 18.0F)
					.sound(BlockSoundSets.STONE)
					.noLootTable(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.STONE);
	/** Compressed foam: the sprayer's and the CF pack's filling. */
	public static final Item CF_PELLET = CoreItems.register("cf_pellet", Item::new, new Item.Properties());
	/** One to a stack, 1602 damage points; listed full in the creative tab, born empty from the recipe. */
	public static final SprayerItem CF_SPRAYER = CoreItems.register("cf_sprayer", SprayerItem::new,
			new Item.Properties().durability(SprayerItem.MAX_DAMAGE));
	/**
	 * Worn on the chest with the batpack's look, as 1.2.5 drew it; no protection, not enchantable,
	 * not repairable, and taking hits does not wear it; 260 damage points, listed full.
	 */
	public static final CfPackItem CF_PACK = CoreItems.register("cf_pack", CfPackItem::new,
			Ic2Armor.silent(new Item.Properties().durability(CfPackItem.MAX_DAMAGE), ArmorType.CHESTPLATE, Ic2Armor.BATPACK_ASSET, false));

	/** The blank painter: no colour, stacks to 64; a coloured painter is made from it and a dye. */
	public static final Item PAINTER = CoreItems.register("painter", Item::new, new Item.Properties());

	/**
	 * The ids of the 16 painters in 1.2.5's colour order (0 black … 15 white, the dye order): the
	 * names of the original's fields, "cloud" being light blue and the greys "light grey" and "dark grey".
	 */
	private static final List<String> PAINTER_IDS = List.of("black_painter", "red_painter", "green_painter", "brown_painter", "blue_painter",
			"purple_painter", "cyan_painter", "light_grey_painter", "dark_grey_painter", "pink_painter", "lime_painter", "yellow_painter",
			"cloud_painter", "magenta_painter", "orange_painter", "white_painter");
	/** The 16 painters, in the order of {@link #PAINTER_IDS}. */
	private static final List<PainterItem> PAINTERS = new ArrayList<>();

	static {
		for (int index = 0; index < PAINTER_IDS.size(); index++) {
			// 1.2.5 colour index i is today's dye colour 15 - i.
			DyeColor colour = DyeColor.byId(PAINTER_IDS.size() - 1 - index);
			PAINTERS.add(CoreItems.register(PAINTER_IDS.get(index), properties -> new PainterItem(colour, properties),
					new Item.Properties().durability(PainterItem.USES)));
		}
	}

	/** The painter of {@code colour}. */
	public static PainterItem painter(DyeColor colour) {
		return PAINTERS.get(PAINTER_IDS.size() - 1 - colour.getId());
	}

	/** The 16 painters, in 1.2.5's colour order (black first, white last). */
	public static List<PainterItem> painters() {
		return List.copyOf(PAINTERS);
	}

	/**
	 * One to a stack; keeps up to eight hotbar stacks in the container component, and its model and
	 * name follow whether it holds any.
	 */
	public static final ToolboxItem TOOLBOX = CoreItems.register("toolbox", ToolboxItem::new, new Item.Properties().stacksTo(1));

	private Ic2Foam() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, CONSTRUCTION_FOAM_ITEM, CF_PELLET, CF_SPRAYER, CF_PACK, PAINTER);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, PAINTERS.toArray(PainterItem[]::new));
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, TOOLBOX);
		// The sprayer's refills in the crafting grid, recipe type good-old-times:sprayer_refill.
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, GoodOldTimes.id("sprayer_refill"), SprayerRefillRecipe.SERIALIZER);
	}
}
