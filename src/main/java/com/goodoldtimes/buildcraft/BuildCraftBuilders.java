package com.goodoldtimes.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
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

	/** Id of the filler's block, item, block entity and menu. */
	static final String FILLER_ID = "filler";

	/** The filler: metal, strength 0.5, a pickaxe mines it fastest. */
	public static final FillerBlock FILLER = CoreBlocks.register(FILLER_ID, FillerBlock::new,
			BlockBehaviour.Properties.of().strength(0.5F).sound(BlockSoundSets.METAL), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem FILLER_ITEM = CoreItems.register(FILLER_ID, properties -> new BlockItem(FILLER, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The filler's block entity, {@code good-old-times:filler}. */
	public static final BlockEntityType<FillerBlockEntity> FILLER_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(FILLER_ID), FabricBlockEntityTypeBuilder.create(FillerBlockEntity::new, FILLER).build());
	/** The screen of the filler, {@code good-old-times:filler}. */
	private static final MenuType<FillerMenu> FILLER_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(FILLER_ID),
			new MenuType<>(FillerMenu::client, FeatureFlags.VANILLA_SET));

	private BuildCraftBuilders() {
	}

	/** The menu type of the filler. */
	public static MenuType<FillerMenu> fillerMenu() {
		return FILLER_MENU;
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
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_BUILDERS, LAND_MARK_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_BUILDERS, PATH_MARK_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_BUILDERS, FILLER_ITEM);
		BuildCraftEnergy.MJ.registerForBlockEntity((filler, context) -> filler.mjReceiver(), FILLER_BLOCK_ENTITY);
		// pipes and hoppers reach the material slots only (the filler's sided slots)
		ItemStorage.SIDED.registerForBlockEntity(ContainerStorage::of, FILLER_BLOCK_ENTITY);
	}
}
