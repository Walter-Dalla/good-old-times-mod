package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.logic.ExtractorRule;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** Registers the chassis pipes and their modules of Logistics Pipes. */
public final class LogisticsChassis {
	/** The module slots of a chassis, {@code good-old-times:logistics_chassis}. */
	public static final ExtendedMenuType<ChassisMenu, ChassisMenu.Opening> CHASSIS_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("logistics_chassis"), new ExtendedMenuType<>(ChassisMenu::client, ChassisMenu.Opening.CODEC));

	/** The side of an extractor module, {@code good-old-times:logistics_extractor}. */
	public static final ExtendedMenuType<ExtractorMenu, ExtractorMenu.Opening> EXTRACTOR_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("logistics_extractor"), new ExtendedMenuType<>(ExtractorMenu::client, ExtractorMenu.Opening.CODEC));

	private LogisticsChassis() {
	}

	/** Called from {@code LogisticsPipes.register()}. */
	public static void register() {
		SinkModules.register();
		Modules.register(ModuleKind.EXTRACTOR, context -> new ExtractorModule(context, ExtractorRule.PERIOD));
		Modules.register(ModuleKind.EXTRACTOR_MK2, context -> new ExtractorModule(context, ExtractorRule.PERIOD_MK2));
		Modules.register(ModuleKind.QUICK_SORT, QuickSortModule::new);
		Modules.register(ModuleKind.PROVIDER, ProviderModule::new);
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			if (kind.chassis()) {
				PipeLogics.register(kind, ChassisLogic::new);
			}
		}
	}
}
