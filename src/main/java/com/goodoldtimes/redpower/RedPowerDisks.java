package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreBlocks;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration of the disk drive and the disks of RedPower 2's computer; the creative tab lists the items in this order. */
public final class RedPowerDisks {
	public static final DiskDriveBlock DISK_DRIVE = CoreBlocks.register("disk_drive", DiskDriveBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.strength(1.0F, 2.0F)
			.isRedstoneConductor((state, level, pos) -> false)
			.isSuffocating((state, level, pos) -> false)
			.isViewBlocking((state, level, pos, box) -> false), CoreBlocks.Tool.PICKAXE, CoreBlocks.Tier.ANY);

	public static final BlockItem DISK_DRIVE_ITEM = CoreItems.register("disk_drive", properties -> new BlockItem(DISK_DRIVE, properties),
			new Item.Properties().useBlockDescriptionPrefix());

	/** More than any text the drive gives a disk; a forged one longer than this is refused. */
	private static final int LONGEST_TEXT = 64;

	/**
	 * The serial number of a blank disk, which names its file; absent until the drive first needs it. Saved with the stack and
	 * sent to the client. A player can forge it: only {@code DiskRule.fileName} makes a file name of it.
	 */
	public static final DataComponentType<String> SERIAL = text("disk_serial");
	/** What a program called the disk; absent until then. Saved with the stack and sent to the client. */
	public static final DataComponentType<String> LABEL = text("disk_label");

	public static final DiskItem FLOPPY_DISK = CoreItems.register("floppy_disk", DiskItem::new, new Item.Properties()
			.stacksTo(1));
	public static final DiskItem FORTH_BOOT_DISK = CoreItems.register("forth_boot_disk", DiskItem::new, new Item.Properties()
			.stacksTo(1)
			.rarity(Rarity.UNCOMMON));

	public static final BlockEntityType<DiskDriveBlockEntity> DISK_DRIVE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			GoodOldTimes.id("disk_drive"), FabricBlockEntityTypeBuilder.create(DiskDriveBlockEntity::new, DISK_DRIVE).build());

	private RedPowerDisks() {
	}

	private static DataComponentType<String> text(String id) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GoodOldTimes.id(id), DataComponentType.<String>builder()
				.persistent(Codec.string(0, LONGEST_TEXT)).networkSynchronized(ByteBufCodecs.stringUtf8(LONGEST_TEXT)).build());
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_CONTROL, FLOPPY_DISK, FORTH_BOOT_DISK, DISK_DRIVE_ITEM);
		BusDevice.LOOKUP.registerForBlockEntity((drive, context) -> drive, DISK_DRIVE_ENTITY);
	}
}
