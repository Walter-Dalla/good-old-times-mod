package com.goodoldtimes.ic2;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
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
 * teleporter (its block, item and block entity type) and the frequency transmitter.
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

	private Ic2Devices() {
	}

	static void register() {
		CoreCreativeTab.add(TELEPORTER_ITEM);
		CoreCreativeTab.add(FREQUENCY_TRANSMITTER);
		Ic2Sounds.blockLoop(TELEPORTER, Ic2Sounds.TELE_CHARGED_LOOP);
	}
}
