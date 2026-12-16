package com.goodoldtimes.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Registration of BuildCraft Silicon: the laser, the assembly table, the chipsets and the recipe
 * type. The four chipsets are plain items, one id each (the original kept them as damage values of
 * one item). Called from {@link BuildCraft#register()}.
 */
public final class BuildCraftSilicon {
	public static final Item REDSTONE_CHIPSET = plain("redstone_chipset");
	public static final Item REDSTONE_IRON_CHIPSET = plain("redstone_iron_chipset");
	public static final Item REDSTONE_GOLDEN_CHIPSET = plain("redstone_golden_chipset");
	public static final Item REDSTONE_DIAMOND_CHIPSET = plain("redstone_diamond_chipset");

	/** Id of the assembly table's block, item, block entity and menu. */
	public static final String ASSEMBLY_TABLE_ID = "assembly_table";

	/** The assembly table: metal, strength 0.5, a pickaxe mines it fastest; a low table light passes over. */
	public static final AssemblyTableBlock ASSEMBLY_TABLE = CoreBlocks.register(ASSEMBLY_TABLE_ID, AssemblyTableBlock::new,
			BlockBehaviour.Properties.of().strength(0.5F).sound(BlockSoundSets.METAL).noOcclusion(), CoreBlocks.Tool.PICKAXE,
			CoreBlocks.Tier.ANY);
	public static final BlockItem ASSEMBLY_TABLE_ITEM = CoreItems.register(ASSEMBLY_TABLE_ID,
			properties -> new BlockItem(ASSEMBLY_TABLE, properties), new Item.Properties().useBlockDescriptionPrefix());
	/** The assembly table's block entity, {@code good-old-times:assembly_table}. */
	public static final BlockEntityType<AssemblyTableBlockEntity> ASSEMBLY_TABLE_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(ASSEMBLY_TABLE_ID),
			FabricBlockEntityTypeBuilder.create(AssemblyTableBlockEntity::new, ASSEMBLY_TABLE).build());
	/** The screen of the assembly table, {@code good-old-times:assembly_table}; the opening data is the table's position. */
	private static final ExtendedMenuType<AssemblyTableMenu, BlockPos> ASSEMBLY_TABLE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id(ASSEMBLY_TABLE_ID), new ExtendedMenuType<>(AssemblyTableMenu::client, BlockPos.STREAM_CODEC));

	/** Id of the laser's block, item and block entity. */
	public static final String LASER_ID = "buildcraft_laser";

	/** The laser: metal, strength 0.5, a pickaxe mines it fastest; a full block that does not hide its neighbours. */
	public static final LaserBlock LASER = CoreBlocks.register(LASER_ID, LaserBlock::new,
			BlockBehaviour.Properties.of().strength(0.5F).sound(BlockSoundSets.METAL).noOcclusion(), CoreBlocks.Tool.PICKAXE,
			CoreBlocks.Tier.ANY);
	public static final BlockItem LASER_ITEM = CoreItems.register(LASER_ID, properties -> new BlockItem(LASER, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The laser's block entity, {@code good-old-times:buildcraft_laser}. */
	public static final BlockEntityType<LaserBlockEntity> LASER_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(LASER_ID), FabricBlockEntityTypeBuilder.create(LaserBlockEntity::new, LASER).build());

	private BuildCraftSilicon() {
	}

	private static Item plain(String path) {
		return CoreItems.register(path, Item::new, new Item.Properties());
	}

	/** The menu type of the assembly table. */
	public static ExtendedMenuType<AssemblyTableMenu, BlockPos> assemblyTableMenu() {
		return ASSEMBLY_TABLE_MENU;
	}

	/** Called once from {@link BuildCraft#register()}. */
	static void register() {
		Registry.register(BuiltInRegistries.RECIPE_TYPE, AssemblyRecipe.ID, AssemblyRecipe.TYPE);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, AssemblyRecipe.ID, AssemblyRecipe.SERIALIZER);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_SILICON, LASER_ITEM);
		// Engines and power pipes fill the laser through every face.
		BuildCraftEnergy.MJ.registerForBlockEntity((laser, context) -> laser.mjReceiver(), LASER_BLOCK_ENTITY);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_SILICON, ASSEMBLY_TABLE_ITEM);
		// Pipes reach the 12 slots from every face.
		ItemStorage.SIDED.registerForBlockEntity(ContainerStorage::of, ASSEMBLY_TABLE_BLOCK_ENTITY);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_SILICON, REDSTONE_CHIPSET);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_SILICON, REDSTONE_IRON_CHIPSET);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_SILICON, REDSTONE_GOLDEN_CHIPSET);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_SILICON, REDSTONE_DIAMOND_CHIPSET);
	}
}
