package com.goodoldtimes.redpower;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.mojang.serialization.Codec;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/** Registration of the disk drive and the disks of RedPower 2's computer; the creative tab lists the items in this order. */
public final class RedPowerDisks {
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

	private RedPowerDisks() {
	}

	private static DataComponentType<String> text(String id) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GoodOldTimes.id(id), DataComponentType.<String>builder()
				.persistent(Codec.string(0, LONGEST_TEXT)).networkSynchronized(ByteBufCodecs.stringUtf8(LONGEST_TEXT)).build());
	}

	static void register() {
		CoreCreativeTab.add(CoreCreativeTab.Tab.REDPOWER_CONTROL, FLOPPY_DISK, FORTH_BOOT_DISK);
	}
}
