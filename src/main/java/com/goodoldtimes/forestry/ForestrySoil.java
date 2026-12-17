package com.goodoldtimes.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.forestry.cultivation.GermlingRule;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The ground of Forestry's farms: humus, the three germlings the planters plant (blocks with no
 * item) and the tag of the blocks a planter never clears. Called from {@link Forestry#register()}.
 */
public final class ForestrySoil {
	/** Humus: the values of {@link ForestryResources#BOG_EARTH}. */
	public static final HumusBlock HUMUS = CoreBlocks.register("humus", HumusBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.DIRT)
			.strength(0.5F)
			.sound(BlockSoundSets.GRASS)
			.randomTicks(), CoreBlocks.Tool.SHOVEL, CoreBlocks.Tier.ANY);
	public static final BlockItem HUMUS_ITEM = CoreItems.register("humus", properties -> new BlockItem(HUMUS, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final GermlingBlock SAPLING_GERMLING = germling("sapling_germling", GermlingRule.Kind.SAPLING);
	public static final GermlingBlock RUBBER_GERMLING = germling("rubber_germling", GermlingRule.Kind.RUBBER);
	public static final GermlingBlock MUSHROOM_GERMLING = germling("mushroom_germling", GermlingRule.Kind.MUSHROOM);

	/** The blocks a planter leaves alone when it clears its site; the germlings are not among them. */
	public static final TagKey<Block> PLANTER_HOLY = TagKey.create(Registries.BLOCK, GoodOldTimes.id("planter_holy"));

	private ForestrySoil() {
	}

	/** Breaks at once, by hand, with the stone sound: the original gave the block no sound of its own. */
	private static GermlingBlock germling(String id, GermlingRule.Kind kind) {
		return CoreBlocks.register(id, properties -> new GermlingBlock(kind, properties), BlockBehaviour.Properties.of()
				.mapColor(MapColor.PLANT)
				.noCollision()
				.randomTicks()
				.instabreak()
				.pushReaction(PushReaction.POPPED), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, HUMUS_ITEM);
	}
}
