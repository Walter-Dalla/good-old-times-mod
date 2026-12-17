package com.goodoldtimes.forestry;

import java.util.function.BiFunction;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Forestry's three mills (the forester, the rainmaker and the treetap mill) and what they burn: the
 * catalyst and the two rain charges. Called from {@link Forestry#register()}.
 */
public final class ForestryMills {
	/** The id of the forester's block, item, block entity type and menu. */
	public static final String FORESTER_ID = "forester";
	/** The id of the rainmaker's block, item and block entity type. */
	public static final String RAINMAKER_ID = "rainmaker";
	/** The id of the treetap mill's block, item and block entity type, the mod word in front (ids.md rule 2). */
	public static final String TREETAP_ID = "forestry_treetap";

	public static final MillBlock FORESTER = block(FORESTER_ID, ForesterBlockEntity::new);
	public static final BlockItem FORESTER_ITEM = item(FORESTER_ID, FORESTER);
	public static final BlockEntityType<ForesterBlockEntity> FORESTER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(FORESTER_ID), FabricBlockEntityTypeBuilder.create(ForesterBlockEntity::new, FORESTER).build());
	/** The forester's screen. */
	public static final MenuType<ForesterMenu> FORESTER_MENU = Registry.register(BuiltInRegistries.MENU, GoodOldTimes.id(FORESTER_ID),
			new MenuType<>(ForesterMenu::client, FeatureFlags.VANILLA_SET));

	public static final MillBlock RAINMAKER = block(RAINMAKER_ID, RainmakerBlockEntity::new);
	public static final BlockItem RAINMAKER_ITEM = item(RAINMAKER_ID, RAINMAKER);
	public static final BlockEntityType<RainmakerBlockEntity> RAINMAKER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(RAINMAKER_ID), FabricBlockEntityTypeBuilder.create(RainmakerBlockEntity::new, RAINMAKER).build());

	public static final MillBlock TREETAP = block(TREETAP_ID, TreetapMillBlockEntity::new);
	public static final BlockItem TREETAP_ITEM = item(TREETAP_ID, TREETAP);
	public static final BlockEntityType<TreetapMillBlockEntity> TREETAP_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id(TREETAP_ID), FabricBlockEntityTypeBuilder.create(TreetapMillBlockEntity::new, TREETAP).build());

	/** What the forester uses up, one for each plant it grows. */
	public static final Item CATALYST = CoreItems.register("catalyst", Item::new, new Item.Properties());
	/** Makes the rainmaker start the rain. */
	public static final Item IODINE_CHARGE = CoreItems.register("iodine_charge", Item::new, new Item.Properties());
	/** Makes the rainmaker stop the rain. */
	public static final Item DISSIPATION_CHARGE = CoreItems.register("dissipation_charge", Item::new, new Item.Properties());

	private ForestryMills() {
	}

	private static MillBlock block(String id, BiFunction<BlockPos, BlockState, ? extends MillBlockEntity> blockEntity) {
		return CoreBlocks.register(id, properties -> new MillBlock(properties, blockEntity), FactoryMachineBlock.machineProperties(),
				CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	}

	private static BlockItem item(String id, MillBlock block) {
		return CoreItems.register(id, properties -> new BlockItem(block, properties), new Item.Properties().useBlockDescriptionPrefix());
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.FORESTRY, FORESTER_ITEM, RAINMAKER_ITEM, TREETAP_ITEM, CATALYST, IODINE_CHARGE,
				DISSIPATION_CHARGE);
		FactoryMachineBlockEntity.registerLookups(FORESTER_ENTITY);
		FactoryMachineBlockEntity.registerLookups(TREETAP_ENTITY);
		// The rainmaker uses no MJ, so engines and power pipes must not find a receiver in it.
		ItemStorage.SIDED.registerForBlockEntity(ContainerStorage::of, RAINMAKER_ENTITY);
	}
}
