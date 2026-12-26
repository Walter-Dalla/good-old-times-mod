package com.goodoldtimes.wirelessredstone;

import java.util.function.BiFunction;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.redpower.BusDevice;
import com.goodoldtimes.redpower.MicroHostBlockEntity;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** The wireless blocks: transmitter, receiver and jammer. Each is placed with a {@link WirelessPartCore} of its type. */
public final class WirelessParts {
	public static final WirelessPartBlock TRANSMITTER = block("wireless_transmitter", TransmitterBlockEntity::new);
	public static final WirelessPartBlock RECEIVER = block("wireless_receiver", ReceiverBlockEntity::new);
	public static final WirelessPartBlock JAMMER = block("wireless_jammer", JammerBlockEntity::new);

	public static final BlockEntityType<TransmitterBlockEntity> TRANSMITTER_ENTITY =
			entity("wireless_transmitter", TransmitterBlockEntity::new, TRANSMITTER);
	public static final BlockEntityType<ReceiverBlockEntity> RECEIVER_ENTITY = entity("wireless_receiver", ReceiverBlockEntity::new, RECEIVER);
	public static final BlockEntityType<JammerBlockEntity> JAMMER_ENTITY = entity("wireless_jammer", JammerBlockEntity::new, JAMMER);

	private WirelessParts() {
	}

	private static WirelessPartBlock block(String path, BiFunction<BlockPos, BlockState, MicroHostBlockEntity> entity) {
		return CoreBlocks.register(path, properties -> new WirelessPartBlock(properties, entity),
				BlockBehaviour.Properties.of().strength(0.1F).noOcclusion().dynamicShape(), CoreBlocks.Tool.NONE, CoreBlocks.Tier.ANY);
	}

	private static <T extends MicroHostBlockEntity> BlockEntityType<T> entity(String path, FabricBlockEntityTypeBuilder.Factory<T> factory,
			WirelessPartBlock block) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, GoodOldTimes.id(path), FabricBlockEntityTypeBuilder.create(factory, block).build());
	}

	/** Loads this class, which registers the blocks, and registers their items and, but for the jammer, their place on the bus of the computer. */
	static void register() {
		WirelessPartItems.register();
		BusDevice.LOOKUP.registerForBlockEntity((transmitter, context) -> transmitter, TRANSMITTER_ENTITY);
		BusDevice.LOOKUP.registerForBlockEntity((receiver, context) -> receiver, RECEIVER_ENTITY);
	}
}
