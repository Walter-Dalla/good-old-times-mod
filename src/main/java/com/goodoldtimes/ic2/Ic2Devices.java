package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.device.SmallDeviceRules;
import com.goodoldtimes.ic2.item.WrenchRule;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Registration of the IndustrialCraft 2 devices; called from {@link Ic2#register()}. The
 * teleporter (its block, item and block entity type) and the frequency transmitter; the Tesla
 * coil, the magnetizer and the luminator.
 */
public final class Ic2Devices {
	/** The teleporter: no screen; drops an advanced machine casing (the wrench saves the teleporter itself). */
	public static final MachineBlock TELEPORTER = CoreBlocks.register("teleporter",
			properties -> new MachineBlock(TeleporterBlockEntity::new, properties) {
				@Override
				public WrenchRule.Target wrenchTarget() {
					return WrenchRule.Target.TELEPORTER;
				}
			}, BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.strength(2.0F)
					.sound(BlockSoundSets.METAL)
					.requiresCorrectToolForDrops(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final BlockItem TELEPORTER_ITEM = CoreItems.register("teleporter",
			properties -> new BlockItem(TELEPORTER, properties),
			new Item.Properties().useBlockDescriptionPrefix().rarity(Rarity.UNCOMMON));
	/** The teleporter's block entity type, id {@code good-old-times:teleporter}. */
	public static final BlockEntityType<TeleporterBlockEntity> TELEPORTER_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("teleporter"),
			FabricBlockEntityTypeBuilder.create(TeleporterBlockEntity::new, TELEPORTER).build());

	/** The teleporter a frequency transmitter remembers. Saved with the stack and sent to the client. */
	public static final DataComponentType<BlockPos> TELEPORTER_TARGET = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("teleporter_target"),
			DataComponentType.<BlockPos>builder().persistent(BlockPos.CODEC).networkSynchronized(BlockPos.STREAM_CODEC).build());
	/** The frequency transmitter: links teleporters; does not stack. */
	public static final FrequencyTransmitterItem FREQUENCY_TRANSMITTER = CoreItems.register("frequency_transmitter",
			FrequencyTransmitterItem::new, new Item.Properties().stacksTo(1));

	/** The Tesla coil: no screen; drops a machine casing (the wrench saves the coil itself). */
	public static final MachineBlock TESLA_COIL = CoreBlocks.register("tesla_coil",
			properties -> new MachineBlock(TeslaBlockEntity::new, properties), BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.strength(2.0F)
					.sound(BlockSoundSets.METAL)
					.requiresCorrectToolForDrops(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	/** The Tesla coil as an item, with its input limit in the tooltip. */
	public static final BlockItem TESLA_COIL_ITEM = CoreItems.register("tesla_coil",
			properties -> new MachineBlock.MachineItem(TESLA_COIL, SmallDeviceRules.Tesla.MAX_INPUT, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The Tesla coil's block entity type, id {@code good-old-times:tesla_coil}. */
	public static final BlockEntityType<TeslaBlockEntity> TESLA_COIL_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("tesla_coil"),
			FabricBlockEntityTypeBuilder.create(TeslaBlockEntity::new, TESLA_COIL).build());

	/** The magnetizer: no screen; drops itself. */
	public static final MachineBlock MAGNETIZER = CoreBlocks.register("magnetizer",
			properties -> new MachineBlock(MagnetizerBlockEntity::new, properties), BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.strength(2.0F)
					.sound(BlockSoundSets.METAL)
					.requiresCorrectToolForDrops(),
			CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	/** The magnetizer as an item, with its input limit in the tooltip. */
	public static final BlockItem MAGNETIZER_ITEM = CoreItems.register("magnetizer",
			properties -> new MachineBlock.MachineItem(MAGNETIZER, SmallDeviceRules.Magnetizer.MAX_INPUT, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The magnetizer's block entity type, id {@code good-old-times:magnetizer}. */
	public static final BlockEntityType<MagnetizerBlockEntity> MAGNETIZER_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("magnetizer"),
			FabricBlockEntityTypeBuilder.create(MagnetizerBlockEntity::new, MAGNETIZER).build());

	/** The luminator: glass, light 15 while lit, drops nothing. */
	public static final LuminatorBlock LUMINATOR = CoreBlocks.register("luminator", LuminatorBlock::new, BlockBehaviour.Properties.of()
					.strength(0.3F)
					.sound(BlockSoundSets.GLASS)
					.noOcclusion()
					.noLootTable()
					.lightLevel(state -> state.getValue(LuminatorBlock.LIT) ? LuminatorBlock.LIGHT : 0),
			CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	public static final BlockItem LUMINATOR_ITEM = CoreItems.register("luminator", properties -> new BlockItem(LUMINATOR, properties),
			new Item.Properties().useBlockDescriptionPrefix());
	/** The luminator's block entity type, id {@code good-old-times:luminator}. */
	public static final BlockEntityType<LuminatorBlockEntity> LUMINATOR_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id("luminator"),
			FabricBlockEntityTypeBuilder.create(LuminatorBlockEntity::new, LUMINATOR).build());

	private Ic2Devices() {
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, TELEPORTER_ITEM);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, FREQUENCY_TRANSMITTER);
		Ic2Sounds.blockLoop(TELEPORTER, Ic2Sounds.TELE_CHARGED_LOOP);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, TESLA_COIL_ITEM, MAGNETIZER_ITEM, LUMINATOR_ITEM);
		Ic2Energy.EU.registerSelf(TESLA_COIL_ENTITY, MAGNETIZER_ENTITY, LUMINATOR_ENTITY);
	}
}
