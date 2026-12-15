package com.goodoldtimes.gametest;

import java.util.HashSet;
import java.util.Set;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.logisticspipes.LogisticsItems;
import com.goodoldtimes.logisticspipes.logic.ModuleKind;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** In-world checks of Logistics Pipes: the pipe kit and its saved data. */
public class LogisticsKitGameTests {
	/** Nine kinds, nine items, each under the id of its kind; the lookup works both ways and a plain item has no kind. */
	@GameTest
	public void everyModuleKindHasItsItem(GameTestHelper helper) {
		Set<Item> items = new HashSet<>();
		for (ModuleKind kind : ModuleKind.values()) {
			Item item = LogisticsItems.module(kind);
			items.add(item);
			check(helper, BuiltInRegistries.ITEM.getKey(item).equals(GoodOldTimes.id(kind.id())), kind + " is " + item);
			check(helper, LogisticsItems.moduleKind(item) == kind, item + " is of kind " + LogisticsItems.moduleKind(item));
		}
		check(helper, items.size() == 9, items.size() + " module items");
		check(helper, LogisticsItems.moduleKind(Items.STONE) == null, "stone is a module");
		check(helper, LogisticsItems.moduleKind(LogisticsItems.REMOTE_ORDERER) == null, "the remote orderer is a module");
		helper.succeed();
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, Component.literal(message));
	}
}
