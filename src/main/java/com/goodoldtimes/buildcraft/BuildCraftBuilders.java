package com.goodoldtimes.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/**
 * Registration of BuildCraft Builders: the marks and the filler. Called from {@link BuildCraft#register()}.
 */
public final class BuildCraftBuilders {
	/**
	 * The land mark: a post that breaks at once, gives light 7, has no collision and is broken by a
	 * piston, as a 1.2.5 decoration.
	 */
	public static final LandMarkBlock LAND_MARK = CoreBlocks.register("land_mark", LandMarkBlock::new, markProperties(),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem LAND_MARK_ITEM = CoreItems.register("land_mark", properties -> new BlockItem(LAND_MARK, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** The block entity of the land mark, {@code good-old-times:land_mark}. */
	public static final BlockEntityType<LandMarkBlockEntity> LAND_MARK_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("land_mark"),
			FabricBlockEntityTypeBuilder.create(LandMarkBlockEntity::new, LAND_MARK).build());

	/** The path mark: the land mark's post, with the same properties. */
	public static final PathMarkBlock PATH_MARK = CoreBlocks.register("path_mark", PathMarkBlock::new, markProperties(),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem PATH_MARK_ITEM = CoreItems.register("path_mark", properties -> new BlockItem(PATH_MARK, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** The block entity of the path mark, {@code good-old-times:path_mark}. */
	public static final BlockEntityType<PathMarkBlockEntity> PATH_MARK_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("path_mark"),
			FabricBlockEntityTypeBuilder.create(PathMarkBlockEntity::new, PATH_MARK).build());

	private BuildCraftBuilders() {
	}

	/** The properties both marks share. */
	private static BlockBehaviour.Properties markProperties() {
		return BlockBehaviour.Properties.of()
				.instabreak()
				.noCollision()
				.noOcclusion()
				.lightLevel(state -> LandMarkBlock.LIGHT)
				.pushReaction(PushReaction.POPPED);
	}

	/** Called once from {@link BuildCraft#register()}. */
	static void register() {
		CoreCreativeTab.add(LAND_MARK_ITEM);
		CoreCreativeTab.add(PATH_MARK_ITEM);
	}
}
