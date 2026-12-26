package com.goodoldtimes.redpower;

import java.util.Arrays;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/** Registration of RedPower 2's eleven item machines, in the order of their creative tab. */
public final class RedPowerMachines {
	public static final MachineBlock DEPLOYER = CoreBlocks.register("deployer", properties -> new MachineBlock(properties, MachineKind.DEPLOYER), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final MachineBlock BLOCK_BREAKER = CoreBlocks.register("block_breaker", properties -> new MachineBlock(properties, MachineKind.BLOCK_BREAKER), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final MachineBlock TRANSPOSER = CoreBlocks.register("transposer", properties -> new MachineBlock(properties, MachineKind.TRANSPOSER), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final MachineBlock REDPOWER_FILTER = CoreBlocks.register("redpower_filter", properties -> new MachineBlock(properties, MachineKind.FILTER), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final MachineBlock ITEM_DETECTOR = CoreBlocks.register("item_detector", properties -> new MachineBlock(properties, MachineKind.ITEM_DETECTOR), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final MachineBlock REGULATOR = CoreBlocks.register("regulator", properties -> new MachineBlock(properties, MachineKind.REGULATOR), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final MachineBlock EJECTOR = CoreBlocks.register("ejector", properties -> new MachineBlock(properties, MachineKind.EJECTOR), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final MachineBlock REDPOWER_RELAY = CoreBlocks.register("redpower_relay", properties -> new MachineBlock(properties, MachineKind.RELAY), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final MachineBlock BUFFER_CHEST = CoreBlocks.register("buffer_chest", properties -> new MachineBlock(properties, MachineKind.BUFFER_CHEST), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 2.0F), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final MachineBlock IGNITER = CoreBlocks.register("igniter", properties -> new MachineBlock(properties, MachineKind.IGNITER), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final MachineBlock ASSEMBLER = CoreBlocks.register("assembler", properties -> new MachineBlock(properties, MachineKind.ASSEMBLER), BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.instrument(NoteBlockInstrument.BASEDRUM)
			.requiresCorrectToolForDrops()
			.strength(2.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem DEPLOYER_ITEM = CoreItems.register("deployer", properties -> new BlockItem(DEPLOYER, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem BLOCK_BREAKER_ITEM = CoreItems.register("block_breaker", properties -> new BlockItem(BLOCK_BREAKER, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem TRANSPOSER_ITEM = CoreItems.register("transposer", properties -> new BlockItem(TRANSPOSER, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem REDPOWER_FILTER_ITEM = CoreItems.register("redpower_filter", properties -> new BlockItem(REDPOWER_FILTER, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem ITEM_DETECTOR_ITEM = CoreItems.register("item_detector", properties -> new BlockItem(ITEM_DETECTOR, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem REGULATOR_ITEM = CoreItems.register("regulator", properties -> new BlockItem(REGULATOR, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem EJECTOR_ITEM = CoreItems.register("ejector", properties -> new BlockItem(EJECTOR, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem REDPOWER_RELAY_ITEM = CoreItems.register("redpower_relay", properties -> new BlockItem(REDPOWER_RELAY, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem BUFFER_CHEST_ITEM = CoreItems.register("buffer_chest", properties -> new BlockItem(BUFFER_CHEST, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem IGNITER_ITEM = CoreItems.register("igniter", properties -> new BlockItem(IGNITER, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	public static final BlockItem ASSEMBLER_ITEM = CoreItems.register("assembler", properties -> new BlockItem(ASSEMBLER, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** The block entity of all of them, id {@code good-old-times:redpower_machine}. */
	public static final BlockEntityType<MachineBlockEntity> MACHINE_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("redpower_machine"),
			FabricBlockEntityTypeBuilder.create(MachineBlockEntity::new, Arrays.stream(MachineKind.values()).map(MachineKind::block).toArray(Block[]::new)).build());

	/** The screen of all of them, id {@code good-old-times:redpower_machine}; the opening data says which one it is. */
	public static final ExtendedMenuType<MachineMenu, MachineKind> MACHINE_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("redpower_machine"), new ExtendedMenuType<>(MachineMenu::client, MachineKind.STREAM_CODEC));

	private RedPowerMachines() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_MACHINE, DEPLOYER_ITEM, BLOCK_BREAKER_ITEM, TRANSPOSER_ITEM,
				REDPOWER_FILTER_ITEM, ITEM_DETECTOR_ITEM, REGULATOR_ITEM, EJECTOR_ITEM, REDPOWER_RELAY_ITEM,
				BUFFER_CHEST_ITEM, IGNITER_ITEM, ASSEMBLER_ITEM);
		TubePort.LOOKUP.registerForBlockEntity((machine, context) -> machine.kind().has(MachineKind.Trait.TUBE_PORT) ? machine : null, MACHINE_ENTITY);
		ItemStorage.SIDED.registerForBlockEntity(MachineBlockEntity::storage, MACHINE_ENTITY);
		MachinePayloads.register();
	}
}
