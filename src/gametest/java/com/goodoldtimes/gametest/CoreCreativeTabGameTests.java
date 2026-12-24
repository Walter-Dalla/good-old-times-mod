package com.goodoldtimes.gametest;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.goodoldtimes.core.CoreCreativeTab;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** In-world checks of the creative tabs' search-only entries. */
public class CoreCreativeTabGameTests {
	@GameTest
	public void aSearchOnlySupplierIsReadOnlyWhenTheTabIsBuilt(GameTestHelper helper) {
		AtomicInteger calls = new AtomicInteger();
		CoreCreativeTab.addSearchOnly(CoreCreativeTab.Tab.REDPOWER_CORE, () -> {
			calls.incrementAndGet();
			return List.of(stack());
		});
		helper.assertValueEqual(0, calls.get(), "calls before the tab is built");
		CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CoreCreativeTab.key(CoreCreativeTab.Tab.REDPOWER_CORE));
		for (int built = 1; built <= 2; built++) {
			tab.buildContents(new CreativeModeTab.ItemDisplayParameters(FeatureFlags.VANILLA_SET, false, helper.getLevel().registryAccess()));
			helper.assertValueEqual(calls.get(), built, "calls after the tab was built " + built + " times");
		}
		helper.assertTrue(has(tab.getSearchTabDisplayItems(), stack()), "the stack is not in the search list");
		helper.assertFalse(has(tab.getDisplayItems(), stack()), "the stack is in the tab's own list");
		helper.succeed();
	}

	/** A paper told apart from any other by a name of this test. */
	private static ItemStack stack() {
		ItemStack stack = new ItemStack(Items.PAPER);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal("search only test"));
		return stack;
	}

	private static boolean has(Collection<ItemStack> stacks, ItemStack wanted) {
		return stacks.stream().anyMatch(stack -> ItemStack.isSameItemSameComponents(stack, wanted));
	}
}
