package com.goodoldtimes.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import com.goodoldtimes.enderstorage.EnderInventory;
import com.goodoldtimes.enderstorage.EnderStorageState;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * In-world checks of EnderStorage ({@code docs/modpack/enderstorage.md}). The saved data persists
 * between runs and tests run together: each test uses its own frequency and clears it first.
 */
public class EnderStorageGameTests {
	private static final int SHARED = 0x101;
	private static final int CODEC = 0x102;
	private static final int CODEC_MASKED = 0x103;
	private static final int EDGES = 0x104;

	/** Two lookups of one frequency give the same inventory; another frequency gives another one. */
	@GameTest
	public void enderInventoryIsSharedByFrequency(GameTestHelper helper) {
		EnderStorageState state = EnderStorageState.get(helper.getLevel().getServer());
		EnderInventory inventory = cleared(helper, SHARED);
		check(helper, state.inventory(SHARED) == inventory, "a second inventory for one frequency");
		check(helper, state.inventory(SHARED + 4096) == inventory, "frequency not masked to 12 bits");
		check(helper, state.inventory(SHARED + 1) != inventory, "two frequencies share an inventory");
		check(helper, inventory.getContainerSize() == 27 && inventory.getMaxStackSize() == 64,
				"size " + inventory.getContainerSize() + ", stack " + inventory.getMaxStackSize());
		helper.succeed();
	}

	/**
	 * The store goes through its codec unchanged: same stacks in the same slots; a saved slot 40 is
	 * dropped, a frequency above 4095 is masked and an empty inventory is not written.
	 */
	@GameTest
	public void enderStorageSurvivesTheCodec(GameTestHelper helper) {
		RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, helper.getLevel().registryAccess());
		EnderStorageState state = new EnderStorageState();
		state.inventory(CODEC).setItem(0, new ItemStack(Items.COBBLESTONE, 5));
		state.inventory(CODEC).setItem(26, new ItemStack(Items.DIAMOND, 3));
		state.inventory(CODEC_MASKED).setItem(4, new ItemStack(Items.STICK, 7));
		state.inventory(0x105);
		CompoundTag saved = (CompoundTag) EnderStorageState.CODEC.encodeStart(ops, state).getOrThrow();
		ListTag inventories = saved.getListOrEmpty("inventories");
		check(helper, inventories.size() == 2, "saved inventories " + saved);

		for (int i = 0; i < inventories.size(); i++) {
			CompoundTag entry = inventories.getCompoundOrEmpty(i);
			if (entry.getIntOr("frequency", -1) == CODEC) {
				CompoundTag outside = new CompoundTag();
				outside.putInt("slot", 40);
				outside.put("item", ItemStack.CODEC.encodeStart(ops, new ItemStack(Items.GOLD_INGOT)).getOrThrow());
				entry.getListOrEmpty("items").add(outside);
			} else {
				entry.putInt("frequency", CODEC_MASKED + 4096);
			}
		}

		EnderStorageState back = EnderStorageState.CODEC.parse(ops, saved).getOrThrow();
		EnderInventory inventory = back.inventory(CODEC);
		check(helper, inventory.getItem(0).is(Items.COBBLESTONE) && inventory.getItem(0).getCount() == 5, "slot 0 " + inventory.getItem(0));
		check(helper, inventory.getItem(26).is(Items.DIAMOND) && inventory.getItem(26).getCount() == 3, "slot 26 " + inventory.getItem(26));
		check(helper, filled(inventory) == 2, "slots filled " + filled(inventory) + ": the slot 40 entry was not dropped");
		EnderInventory masked = back.inventory(CODEC_MASKED);
		check(helper, masked.getItem(4).is(Items.STICK) && masked.getItem(4).getCount() == 7, "masked frequency slot 4 " + masked.getItem(4));
		helper.succeed();
	}

	/** Two menus opening and two closing tell the open listener twice: open, then closed. */
	@GameTest
	public void openCountNotifiesOnlyOnTheEdges(GameTestHelper helper) {
		BiConsumer<Integer, Boolean> previous = EnderStorageState.openListener();
		List<Boolean> calls = new ArrayList<>();
		EnderStorageState.setOpenListener((frequency, open) -> {
			if (frequency == EDGES) {
				calls.add(open);
			}
			if (previous != null) {
				previous.accept(frequency, open);
			}
		});
		try {
			EnderInventory inventory = cleared(helper, EDGES);
			Player first = helper.makeMockPlayer(GameType.SURVIVAL);
			Player second = helper.makeMockPlayer(GameType.SURVIVAL);
			inventory.startOpen(first);
			inventory.startOpen(second);
			check(helper, inventory.openCount() == 2, "open count " + inventory.openCount());
			inventory.stopOpen(first);
			inventory.stopOpen(second);
			inventory.stopOpen(second);
			check(helper, inventory.openCount() == 0, "open count after closing " + inventory.openCount());
			check(helper, calls.equals(List.of(true, false)), "listener calls " + calls);
		} finally {
			EnderStorageState.setOpenListener(previous);
		}
		helper.succeed();
	}

	/** The world's inventory of {@code frequency}, emptied. */
	private static EnderInventory cleared(GameTestHelper helper, int frequency) {
		EnderInventory inventory = EnderStorageState.get(helper.getLevel().getServer()).inventory(frequency);
		inventory.clearContent();
		return inventory;
	}

	private static int filled(EnderInventory inventory) {
		int filled = 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (!inventory.getItem(slot).isEmpty()) {
				filled++;
			}
		}
		return filled;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}
}
