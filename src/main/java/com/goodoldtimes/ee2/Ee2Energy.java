package com.goodoldtimes.ee2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ee2.energy.CollectorLevel;
import com.goodoldtimes.ee2.energy.RelayLevel;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration of the energy collectors and relays of Equivalent Exchange 2. */
public final class Ee2Energy {
	public static final CollectorBlock ENERGY_COLLECTOR = collector("energy_collector", CollectorLevel.MK1);
	public static final CollectorBlock ENERGY_COLLECTOR_MK2 = collector("energy_collector_mk2", CollectorLevel.MK2);
	public static final CollectorBlock ENERGY_COLLECTOR_MK3 = collector("energy_collector_mk3", CollectorLevel.MK3);
	public static final RelayBlock ANTIMATTER_RELAY = relay("antimatter_relay", RelayLevel.MK1);
	public static final RelayBlock ANTIMATTER_RELAY_MK2 = relay("antimatter_relay_mk2", RelayLevel.MK2);
	public static final RelayBlock ANTIMATTER_RELAY_MK3 = relay("antimatter_relay_mk3", RelayLevel.MK3);

	public static final BlockItem ENERGY_COLLECTOR_ITEM = item("energy_collector", ENERGY_COLLECTOR);
	public static final BlockItem ENERGY_COLLECTOR_MK2_ITEM = item("energy_collector_mk2", ENERGY_COLLECTOR_MK2);
	public static final BlockItem ENERGY_COLLECTOR_MK3_ITEM = item("energy_collector_mk3", ENERGY_COLLECTOR_MK3);
	public static final BlockItem ANTIMATTER_RELAY_ITEM = item("antimatter_relay", ANTIMATTER_RELAY);
	public static final BlockItem ANTIMATTER_RELAY_MK2_ITEM = item("antimatter_relay_mk2", ANTIMATTER_RELAY_MK2);
	public static final BlockItem ANTIMATTER_RELAY_MK3_ITEM = item("antimatter_relay_mk3", ANTIMATTER_RELAY_MK3);

	public static final BlockEntityType<CollectorBlockEntity> COLLECTOR_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("energy_collector"),
			FabricBlockEntityTypeBuilder.create(CollectorBlockEntity::new, ENERGY_COLLECTOR, ENERGY_COLLECTOR_MK2, ENERGY_COLLECTOR_MK3).build());
	public static final BlockEntityType<RelayBlockEntity> RELAY_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("antimatter_relay"),
			FabricBlockEntityTypeBuilder.create(RelayBlockEntity::new, ANTIMATTER_RELAY, ANTIMATTER_RELAY_MK2, ANTIMATTER_RELAY_MK3).build());

	/** One type per family: the level comes with the opening. */
	public static final ExtendedMenuType<CollectorMenu, CollectorLevel> COLLECTOR_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("ee2_collector"), new ExtendedMenuType<>(CollectorMenu::client,
					ByteBufCodecs.VAR_INT.map(id -> CollectorLevel.values()[id], CollectorLevel::ordinal)));
	public static final ExtendedMenuType<RelayMenu, RelayLevel> RELAY_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("ee2_relay"), new ExtendedMenuType<>(RelayMenu::client,
					ByteBufCodecs.VAR_INT.map(id -> RelayLevel.values()[id], RelayLevel::ordinal)));

	private Ee2Energy() {
	}

	/** Stone of hardness 1.5; an explosion of 1.2.5 read the hardness of these blocks as their resistance. */
	private static CollectorBlock collector(String path, CollectorLevel level) {
		return CoreBlocks.register(path, properties -> new CollectorBlock(properties, level), machine(1.5F, level.light()),
				CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	}

	/** Stone of hardness 5; the resistance is the hardness, as the collectors'. */
	private static RelayBlock relay(String path, RelayLevel level) {
		return CoreBlocks.register(path, properties -> new RelayBlock(properties, level), machine(5.0F, level.light()),
				CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	}

	private static BlockBehaviour.Properties machine(float hardness, int light) {
		return BlockBehaviour.Properties.of()
				.mapColor(MapColor.STONE)
				.requiresCorrectToolForDrops()
				.strength(hardness, hardness)
				.lightLevel(state -> light);
	}

	private static BlockItem item(String path, Block block) {
		return CoreItems.register(path, properties -> new BlockItem(block, properties), new Item.Properties().useBlockDescriptionPrefix());
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.EQUIVALENT_EXCHANGE, ENERGY_COLLECTOR_ITEM, ENERGY_COLLECTOR_MK2_ITEM,
				ENERGY_COLLECTOR_MK3_ITEM, ANTIMATTER_RELAY_ITEM, ANTIMATTER_RELAY_MK2_ITEM, ANTIMATTER_RELAY_MK3_ITEM);
		EnergyMachineBlockEntity.registerLookup(COLLECTOR_BLOCK_ENTITY);
		EnergyMachineBlockEntity.registerLookup(RELAY_BLOCK_ENTITY);
	}
}
