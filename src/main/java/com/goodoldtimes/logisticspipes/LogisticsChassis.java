package com.goodoldtimes.logisticspipes;

import com.goodoldtimes.GoodOldTimes;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** Registers the chassis pipes and their modules of Logistics Pipes. */
public final class LogisticsChassis {
	/** The module slots of a chassis, {@code good-old-times:logistics_chassis}. */
	public static final ExtendedMenuType<ChassisMenu, ChassisMenu.Opening> CHASSIS_MENU = Registry.register(BuiltInRegistries.MENU,
			GoodOldTimes.id("logistics_chassis"), new ExtendedMenuType<>(ChassisMenu::client, ChassisMenu.Opening.CODEC));

	private LogisticsChassis() {
	}

	/** Called from {@code LogisticsPipes.register()}. */
	public static void register() {
		SinkModules.register();
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			if (kind.chassis()) {
				PipeLogics.register(kind, ChassisLogic::new);
			}
		}
	}
}
