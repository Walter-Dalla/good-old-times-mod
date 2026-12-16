package com.goodoldtimes.forestry;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.buildcraft.BuildCraftEnergy;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.Ic2Energy;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Forestry's bio generator in the world: its block and item, its block entity type and its menu type
 * (all {@code good-old-times:bio_generator}) and its lookups: a source of the EU network, a tank for
 * biomass and biofuel on every face, its container slot open to automation, and an MJ receiver
 * that takes nothing. Called from {@link Forestry#register()} after the engines.
 */
public final class ForestryGenerator {
	/** The id of the block, its item, its block entity type and its menu. */
	public static final String ID = "bio_generator";

	public static final BioGeneratorBlock BLOCK = CoreBlocks.register(ID, BioGeneratorBlock::new, generatorProperties(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem ITEM = CoreItems.register(ID, properties -> new BlockItem(BLOCK, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	public static final BlockEntityType<BioGeneratorBlockEntity> BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(ID), FabricBlockEntityTypeBuilder.create(BioGeneratorBlockEntity::new, BLOCK).build());

	/** The generator's screen. */
	public static final MenuType<BioGeneratorMenu> MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(ID),
			new MenuType<>(BioGeneratorMenu::client, FeatureFlags.VANILLA_SET));

	private ForestryGenerator() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, ITEM);
		Ic2Energy.EU.registerSelf(BLOCK_ENTITY);
		FluidStorage.SIDED.registerForBlockEntity(BioGeneratorBlockEntity::fluidStorage, BLOCK_ENTITY);
		ItemStorage.SIDED.registerForBlockEntity(ContainerStorage::of, BLOCK_ENTITY);
		BuildCraftEnergy.MJ.registerForBlockEntity((generator, context) -> BioGeneratorBlockEntity.NO_MJ, BLOCK_ENTITY);
	}

	/**
	 * The machine of 1.2.5: hardness 1.5 (blast resistance following it), stone, broken with any
	 * pickaxe to drop; not a full cube, so it hides none of its neighbours' faces and carries no
	 * redstone through it.
	 */
	private static BlockBehaviour.Properties generatorProperties() {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.STONE)
				.strength(1.5F)
				.requiresCorrectToolForDrops()
				.noOcclusion()
				.isRedstoneConductor((state, level, pos) -> false);
	}
}
