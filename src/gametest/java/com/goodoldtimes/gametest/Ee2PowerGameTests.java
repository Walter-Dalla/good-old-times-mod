package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;

import com.goodoldtimes.ee2.Ee2KeyItem;
import com.goodoldtimes.ee2.Ee2Power;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** In-world checks of the keys and the charge of chargeable items of Equivalent Exchange 2. */
public class Ee2PowerGameTests {
	/** Writes down the hooks it is asked for, and whether each got the stack in the hand. */
	private static final class RecordingItem implements Ee2KeyItem {
		private final List<String> calls = new ArrayList<>();
		private final ItemStack held;

		private RecordingItem(ItemStack held) {
			this.held = held;
		}

		private void record(String hook, ItemStack stack) {
			calls.add(stack == held ? hook : hook + " with another stack");
		}

		@Override
		public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("release", stack);
		}

		@Override
		public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("toggle", stack);
		}

		@Override
		public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
			record("extra", stack);
		}
	}

	@GameTest
	public void anItemThatIsNotOfTheModIgnoresTheKeys(GameTestHelper helper) {
		ServerPlayer player = join(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		for (int key = -1; key <= 4; key++) {
			Ee2Power.handle(player, key);
		}
		ItemStack held = player.getMainHandItem();
		leave(player);
		check(helper, ItemStack.matches(held, new ItemStack(Items.STICK)), "the stick became " + held);
		helper.succeed();
	}

	@GameTest
	public void eachKeyReachesItsHook(GameTestHelper helper) {
		List<String> hooks = hooksOf(helper, 0, 2, 3);
		check(helper, hooks.equals(List.of("extra", "toggle", "release")), "hooks called: " + hooks);
		helper.succeed();
	}

	@GameTest
	public void anUnknownKeyIsIgnored(GameTestHelper helper) {
		List<String> hooks = hooksOf(helper, -1, 4, Integer.MAX_VALUE);
		check(helper, hooks.isEmpty(), "hooks called: " + hooks);
		helper.succeed();
	}

	/** The hooks {@code keys} reach, in order, on an item that writes them down. */
	private static List<String> hooksOf(GameTestHelper helper, int... keys) {
		ServerPlayer player = join(helper);
		ItemStack stack = new ItemStack(Items.STICK);
		RecordingItem item = new RecordingItem(stack);
		for (int key : keys) {
			Ee2Power.dispatch(item, stack, helper.getLevel(), player, key, false);
		}
		leave(player);
		return item.calls;
	}

	@SuppressWarnings("removal")
	private static ServerPlayer join(GameTestHelper helper) {
		return helper.makeMockServerPlayerInLevel();
	}

	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
