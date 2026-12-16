package com.goodoldtimes.ic2;

import java.util.List;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.core.CoreItems;
import com.goodoldtimes.ic2.item.ElectricSpec;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * Registration of the IndustrialCraft 2 batteries ({@code docs/modpack/industrialcraft-2-itens.md}
 * § Baterias) and of the {@code good-old-times:electric_shaped} recipe serializer; called from
 * {@link Ic2#register()}.
 */
public final class Ic2ElectricItems {
	/** One id for the empty and the charged battery: 16 to a stack empty, 1 charged; used in the hand, it charges the hotbar. */
	public static final BatteryItem RE_BATTERY = battery("re_battery", 16, new ElectricSpec(10000, 100, 1, true), true);
	public static final BatteryItem ENERGY_CRYSTAL = battery("energy_crystal", 1, new ElectricSpec(100000, 250, 2, true), false);
	public static final BatteryItem LAPOTRON_CRYSTAL = battery("lapotron_crystal", 1, new ElectricSpec(1000000, 600, 3, true), false);
	public static final SingleUseBatteryItem SINGLE_USE_BATTERY =
			CoreItems.register("single_use_battery", SingleUseBatteryItem::new, new Item.Properties());

	private Ic2ElectricItems() {
	}

	private static BatteryItem battery(String path, int stackSize, ElectricSpec spec, boolean chargesHotbar) {
		return CoreItems.register(path, properties -> new BatteryItem(properties, spec, chargesHotbar), new Item.Properties().stacksTo(stackSize));
	}

	/** Every item this class registers, in creative-tab order. */
	public static List<Item> items() {
		return List.of(RE_BATTERY, ENERGY_CRYSTAL, LAPOTRON_CRYSTAL, SINGLE_USE_BATTERY);
	}

	public static void register() {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, GoodOldTimes.id("electric_shaped"), ElectricShapedRecipe.SERIALIZER);
		Ic2Electric.addToCreativeTab(CoreCreativeTab.Tab.IC2, RE_BATTERY, ENERGY_CRYSTAL, LAPOTRON_CRYSTAL);
		CoreCreativeTab.add(CoreCreativeTab.Tab.IC2, SINGLE_USE_BATTERY);
	}
}
