package com.goodoldtimes.portalgun;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Registration of the pellet launcher and catcher with their pellet, and the heat beam emitter, receiver and sensor. Called from {@link PortalGun#register()}. */
public final class PortalGunEnergy {
	public static final PelletDeviceBlock PELLET_LAUNCHER = CoreBlocks.register("pellet_launcher", PelletDeviceBlock::launcher,
			FaceDeviceBlock.deviceProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final PelletDeviceBlock PELLET_CATCHER = CoreBlocks.register("pellet_catcher", PelletDeviceBlock::catcher,
			FaceDeviceBlock.deviceProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final HeatBeamEmitterBlock HEAT_BEAM_EMITTER = CoreBlocks.register("heat_beam_emitter", HeatBeamEmitterBlock::new,
			FaceDeviceBlock.deviceProperties().noCollision(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final HeatBeamReceiverBlock HEAT_BEAM_RECEIVER = CoreBlocks.register("heat_beam_receiver",
			properties -> new HeatBeamReceiverBlock(HeatBeamReceiverBlock.Kind.RECEIVER, properties),
			FaceDeviceBlock.deviceProperties().noCollision(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);
	public static final HeatBeamReceiverBlock HEAT_BEAM_SENSOR = CoreBlocks.register("heat_beam_sensor",
			properties -> new HeatBeamReceiverBlock(HeatBeamReceiverBlock.Kind.SENSOR, properties),
			FaceDeviceBlock.deviceProperties(), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem PELLET_LAUNCHER_ITEM = item("pellet_launcher", PELLET_LAUNCHER);
	public static final BlockItem PELLET_CATCHER_ITEM = item("pellet_catcher", PELLET_CATCHER);
	public static final BlockItem HEAT_BEAM_EMITTER_ITEM = item("heat_beam_emitter", HEAT_BEAM_EMITTER);
	public static final BlockItem HEAT_BEAM_RECEIVER_ITEM = item("heat_beam_receiver", HEAT_BEAM_RECEIVER);
	public static final BlockItem HEAT_BEAM_SENSOR_ITEM = item("heat_beam_sensor", HEAT_BEAM_SENSOR);

	/** The state of a pellet launcher or catcher, id {@code good-old-times:pellet_device}. */
	public static final BlockEntityType<PelletDeviceBlockEntity> PELLET_DEVICE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("pellet_device"),
			FabricBlockEntityTypeBuilder.create(PelletDeviceBlockEntity::new, PELLET_LAUNCHER, PELLET_CATCHER).build());
	/** The state of a heat beam emitter, receiver or sensor, id {@code good-old-times:heat_beam_device}. */
	public static final BlockEntityType<HeatBeamBlockEntity> HEAT_BEAM_DEVICE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("heat_beam_device"),
			FabricBlockEntityTypeBuilder.create(HeatBeamBlockEntity::new, HEAT_BEAM_EMITTER, HEAT_BEAM_RECEIVER, HEAT_BEAM_SENSOR).build());

	private PortalGunEnergy() {
	}

	public static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.PORTAL_GUN, PELLET_LAUNCHER_ITEM, PELLET_CATCHER_ITEM, HEAT_BEAM_EMITTER_ITEM,
				HEAT_BEAM_RECEIVER_ITEM, HEAT_BEAM_SENSOR_ITEM);
	}

	/** The item of a device; it does not stack, as in the original. */
	private static BlockItem item(String path, Block block) {
		return CoreItems.register(path, properties -> new BlockItem(block, properties),
				new Item.Properties().useBlockDescriptionPrefix().stacksTo(1));
	}
}
