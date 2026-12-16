package com.goodoldtimes.buildcraft;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * The other machines of BuildCraft Factory 3.1.5 in the world: the automatic crafting table, the
 * tank, the pump and the refinery. Called from {@link BuildCraft#register()}.
 */
public final class BuildCraftFactoryMachines {
	/** Id of the automatic crafting table's block, item, block entity and menu. */
	static final String AUTO_WORKBENCH_ID = "auto_workbench";

	/** The automatic crafting table: wood, strength 1.0, an axe mines it fastest. */
	public static final AutoWorkbenchBlock AUTO_WORKBENCH = CoreBlocks.register(AUTO_WORKBENCH_ID, AutoWorkbenchBlock::new,
			BlockBehaviour.Properties.of().strength(1.0F).sound(BlockSoundSets.WOOD), CoreBlocks.Tool.AXE, CoreBlocks.Tier.ANY);
	public static final BlockItem AUTO_WORKBENCH_ITEM = CoreItems.register(AUTO_WORKBENCH_ID,
			properties -> new BlockItem(AUTO_WORKBENCH, properties), new Item.Properties().useBlockDescriptionPrefix());
	/** The automatic crafting table's block entity, {@code good-old-times:auto_workbench}. */
	public static final BlockEntityType<AutoWorkbenchBlockEntity> AUTO_WORKBENCH_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(AUTO_WORKBENCH_ID),
			FabricBlockEntityTypeBuilder.create(AutoWorkbenchBlockEntity::new, AUTO_WORKBENCH).build());
	/** The screen of the automatic crafting table, {@code good-old-times:auto_workbench}. */
	private static final MenuType<AutoWorkbenchMenu> AUTO_WORKBENCH_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id(AUTO_WORKBENCH_ID), new MenuType<>(AutoWorkbenchMenu::client, FeatureFlags.VANILLA_SET));

	/** Id of the tank's block, item and block entity. */
	static final String TANK_ID = "buildcraft_tank";

	/** The tank: glass, strength 0.5, no tool needed; light passes around its thinner column. */
	public static final TankBlock TANK = CoreBlocks.register(TANK_ID, TankBlock::new,
			BlockBehaviour.Properties.of().strength(0.5F).sound(BlockSoundSets.GLASS).noOcclusion(), CoreBlocks.Tool.NONE,
			CoreBlocks.Tier.ANY);
	public static final BlockItem TANK_ITEM = CoreItems.register(TANK_ID, properties -> new BlockItem(TANK, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The tank's block entity, {@code good-old-times:buildcraft_tank}. */
	public static final BlockEntityType<TankBlockEntity> TANK_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(TANK_ID), FabricBlockEntityTypeBuilder.create(TankBlockEntity::new, TANK).build());

	/** Id of the pump's block, item and block entity. */
	static final String PUMP_ID = "buildcraft_pump";

	/** The pump: metal, strength 5.0, a pickaxe mines it fastest. */
	public static final FactoryPumpBlock PUMP = CoreBlocks.register(PUMP_ID, FactoryPumpBlock::new,
			BlockBehaviour.Properties.of().strength(5.0F).sound(BlockSoundSets.METAL), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem PUMP_ITEM = CoreItems.register(PUMP_ID, properties -> new BlockItem(PUMP, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The pump's block entity, {@code good-old-times:buildcraft_pump}. */
	public static final BlockEntityType<FactoryPumpBlockEntity> PUMP_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(PUMP_ID), FabricBlockEntityTypeBuilder.create(FactoryPumpBlockEntity::new, PUMP).build());

	/** Id of the refinery's block, item, block entity and menu. */
	static final String REFINERY_ID = "refinery";

	/** The refinery: metal, strength 0.5, a pickaxe mines it fastest; light passes, no redstone goes through. */
	public static final RefineryBlock REFINERY = CoreBlocks.register(REFINERY_ID, RefineryBlock::new,
			BlockBehaviour.Properties.of().strength(0.5F).sound(BlockSoundSets.METAL).noOcclusion()
					.isRedstoneConductor((state, level, pos) -> false),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem REFINERY_ITEM = CoreItems.register(REFINERY_ID, properties -> new BlockItem(REFINERY, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The refinery's block entity, {@code good-old-times:refinery}. */
	public static final BlockEntityType<RefineryBlockEntity> REFINERY_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(REFINERY_ID),
			FabricBlockEntityTypeBuilder.create(RefineryBlockEntity::new, REFINERY).build());
	/** The screen of the refinery, {@code good-old-times:refinery}. */
	private static final MenuType<RefineryMenu> REFINERY_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(REFINERY_ID),
			new MenuType<>(RefineryMenu::client, FeatureFlags.VANILLA_SET));

	private BuildCraftFactoryMachines() {
	}

	/** The menu type of the automatic crafting table. */
	public static MenuType<AutoWorkbenchMenu> autoWorkbenchMenu() {
		return AUTO_WORKBENCH_MENU;
	}

	/** The menu type of the refinery. */
	public static MenuType<RefineryMenu> refineryMenu() {
		return REFINERY_MENU;
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_FACTORY, AUTO_WORKBENCH_ITEM);
		ItemStorage.SIDED.registerForBlockEntity(AutoWorkbenchBlockEntity::itemStorage, AUTO_WORKBENCH_BLOCK_ENTITY);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_FACTORY, TANK_ITEM);
		FluidStorage.SIDED.registerForBlockEntity(TankBlockEntity::fluidStorage, TANK_BLOCK_ENTITY);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_FACTORY, PUMP_ITEM);
		BuildCraftEnergy.MJ.registerForBlockEntity((pump, context) -> pump.mjReceiver(), PUMP_BLOCK_ENTITY);
		// The pump takes no fluid, but waterproof pipes beside it join it and carry what it pumps.
		FluidStorage.SIDED.registerForBlockEntity((pump, side) -> Storage.<FluidVariant>empty(), PUMP_BLOCK_ENTITY);
		CoreCreativeTab.add(CoreCreativeTab.Tab.BUILDCRAFT_FACTORY, REFINERY_ITEM);
		BuildCraftEnergy.MJ.registerForBlockEntity((refinery, context) -> refinery.mjReceiver(), REFINERY_BLOCK_ENTITY);
		FluidStorage.SIDED.registerForBlockEntity(RefineryBlockEntity::fluidStorage, REFINERY_BLOCK_ENTITY);
		// The refinery takes no item, but item pipes beside it join it, as in 1.2.5.
		ItemStorage.SIDED.registerForBlockEntity((refinery, side) -> Storage.<ItemVariant>empty(), REFINERY_BLOCK_ENTITY);
	}
}
