package com.goodoldtimes.ee2.ring;

import java.util.List;
import java.util.Set;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Emc;
import com.goodoldtimes.ee2.Ee2Materials;
import com.goodoldtimes.ee2.Ee2Passive;
import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Runs {@link DensityRule} on a player's inventory, for the gem and the void ring. In a chest or a bag they follow another rule. */
final class Density {
	/** Cheapest first. */
	private static final List<Item> PRODUCTS = List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Ee2Materials.DARK_MATTER, Ee2Materials.RED_MATTER);
	/** What is eaten, besides leaves. */
	private static final Set<Item> MATERIALS = Set.of(Items.COBBLESTONE, Items.DIRT, Items.SAND, Items.NETHERRACK, Items.SOUL_SAND, Items.GRAVEL,
			Items.SANDSTONE, Items.CHISELED_SANDSTONE, Items.CUT_SANDSTONE, Items.OBSIDIAN, Items.SNOW_BLOCK, Items.IRON_INGOT, Items.GOLD_INGOT,
			Items.DIAMOND, Ee2Materials.DARK_MATTER);

	private Density() {
	}

	/** Makes one product when the EMC held pays it, chooses what is eaten and eats one. */
	static void condense(ItemStack holder, ServerPlayer player) {
		Item target = target(holder);
		if (target != null) {
			int made = DensityRule.product(value(target), PRODUCTS.stream().mapToInt(Density::value).toArray());
			if (made >= 0) {
				make(holder, player, PRODUCTS.get(made));
			}
		}
		List<ItemStack> inventory = player.getInventory().getNonEquipmentItems();
		int held = inventory.stream().filter(stack -> stack.is(Items.COBBLESTONE)).mapToInt(ItemStack::getCount).sum();
		int slot = DensityRule.target(inventory.stream().mapToInt(stack -> isMaterial(stack, held) ? Ee2Emc.of(stack) : 0).toArray());
		if (slot >= 0) {
			target = inventory.get(slot).getItem();
			Identifier id = BuiltInRegistries.ITEM.getKey(target);
			if (!id.equals(holder.get(Ee2Passive.DENSITY_TARGET))) {
				holder.set(Ee2Passive.DENSITY_TARGET, id);
			}
		}
		// The choice of an earlier tick stands while there is no other, so the spared cobblestones go too.
		if (target != null && PowerPayer.payItem(player, target, 1)) {
			store(holder, stored(holder) + value(target));
		}
	}

	/** Gives back the EMC held in the dearest matter it pays, as far as there is room. */
	static void release(ItemStack holder, ServerPlayer player) {
		if (stored(holder) == 0) {
			return;
		}
		for (Item product : PRODUCTS.reversed()) {
			while (make(holder, player, product)) {
				// One at a time, each in the first slot with room.
			}
		}
		while (make(holder, player, Items.COBBLESTONE)) {
			// The same.
		}
	}

	private static boolean make(ItemStack holder, ServerPlayer player, Item product) {
		long left = stored(holder) - value(product);
		if (left < 0 || !push(player, product)) {
			return false;
		}
		store(holder, left);
		return true;
	}

	/** Puts one of the item in the first slot that is empty or has room for it; whether one did. */
	private static boolean push(ServerPlayer player, Item item) {
		ItemStack made = new ItemStack(item);
		List<ItemStack> inventory = player.getInventory().getNonEquipmentItems();
		for (int slot = 0; slot < inventory.size(); slot++) {
			ItemStack held = inventory.get(slot);
			if (held.isEmpty()) {
				player.getInventory().setItem(slot, made);
				return true;
			}
			if (ItemStack.isSameItemSameComponents(held, made) && held.getCount() < held.getMaxStackSize()) {
				held.grow(1);
				return true;
			}
		}
		return false;
	}

	private static boolean isMaterial(ItemStack stack, int cobblestone) {
		return (MATERIALS.contains(stack.getItem()) || stack.is(ItemTags.LEAVES)) && !(stack.is(Items.COBBLESTONE) && DensityRule.sparesCobblestone(cobblestone));
	}

	private static int value(Item item) {
		return Ee2Emc.of(new ItemStack(item));
	}

	private static Item target(ItemStack holder) {
		Identifier id = holder.get(Ee2Passive.DENSITY_TARGET);
		return id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
	}

	private static long stored(ItemStack holder) {
		return holder.getOrDefault(Ee2Components.STORED_EMC, 0L);
	}

	private static void store(ItemStack holder, long emc) {
		if (emc == 0) {
			holder.remove(Ee2Components.STORED_EMC);
		} else {
			holder.set(Ee2Components.STORED_EMC, emc);
		}
	}
}
