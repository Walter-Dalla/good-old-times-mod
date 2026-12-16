package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.core.CoreCreativeTab;
import com.goodoldtimes.ic2.item.ElectricRule;
import com.goodoldtimes.ic2.item.ElectricSpec;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The single reader and writer of the charge of a stack ({@code docs/modpack/industrialcraft-2-itens.md}
 * § Regra de carga). The charge is the {@link #CHARGE} component; a stack without it holds 0. A
 * stack whose item stacks above one is kept at one while it holds charge, so two charged
 * batteries never merge and an empty one stacks again.
 */
public final class Ic2Electric {
	/** EU held by an electric stack, saved with it and sent to the client. */
	public static final DataComponentType<Integer> CHARGE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, GoodOldTimes.id("charge"),
			DataComponentType.<Integer>builder()
					.persistent(ExtraCodecs.NON_NEGATIVE_INT)
					.networkSynchronized(ByteBufCodecs.VAR_INT)
					// The held item would replay its raise animation at every change of charge.
					.ignoreSwapAnimation()
					.build());

	/** Worn pieces in the order the original walks them: feet first. */
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};

	private Ic2Electric() {
	}

	public static boolean isElectric(ItemStack stack) {
		return stack.getItem() instanceof ElectricItem;
	}

	/** Whether the stack is an electric item that gives energy to machines, storage and the hand. */
	public static boolean provides(ItemStack stack) {
		return stack.getItem() instanceof ElectricItem item && item.spec().providesEnergy();
	}

	/** EU held; 0 without the component or for an item that is not electric. */
	public static int charge(ItemStack stack) {
		return stack.getOrDefault(CHARGE, 0);
	}

	/**
	 * Charges the stack from a source of {@code tier}; returns the EU that entered. Nothing for an
	 * item that is not electric or a stack of more than one.
	 */
	public static int charge(ItemStack stack, int amount, int tier, boolean ignoreLimit, boolean simulate) {
		if (!(stack.getItem() instanceof ElectricItem item) || stack.getCount() > 1) {
			return 0;
		}
		int held = charge(stack);
		int moved = ElectricRule.charge(held, item.spec(), amount, tier, ignoreLimit);
		if (!simulate && moved > 0) {
			write(stack, held + moved);
		}
		return moved;
	}

	/** Takes EU out of the stack for a sink of {@code tier}; returns the EU that left. */
	public static int discharge(ItemStack stack, int amount, int tier, boolean ignoreLimit, boolean simulate) {
		if (!(stack.getItem() instanceof ElectricItem item) || stack.getCount() > 1) {
			return 0;
		}
		int held = charge(stack);
		int moved = ElectricRule.discharge(held, item.spec(), amount, tier, ignoreLimit);
		if (!simulate && moved > 0) {
			write(stack, held - moved);
		}
		return moved;
	}

	public static boolean canUse(ItemStack stack, int amount) {
		return charge(stack) >= amount;
	}

	/**
	 * Spends {@code amount} only when all of it is there, feeding the stack from the player's worn
	 * providers before and after. Server side only: on the client nothing is spent.
	 */
	public static boolean use(ItemStack stack, int amount, @Nullable Player player) {
		if (!isElectric(stack) || player != null && player.level().isClientSide()) {
			return false;
		}
		chargeFromArmor(stack, player);
		if (discharge(stack, amount, Integer.MAX_VALUE, true, true) != amount) {
			return false;
		}
		discharge(stack, amount, Integer.MAX_VALUE, true, false);
		chargeFromArmor(stack, player);
		return true;
	}

	/** Each worn piece that provides energy, of a tier at least the stack's, fills the stack with what it can. */
	private static void chargeFromArmor(ItemStack stack, @Nullable Player player) {
		if (player == null || !(stack.getItem() instanceof ElectricItem item)) {
			return;
		}
		boolean changed = false;
		for (EquipmentSlot slot : ARMOR) {
			ItemStack worn = player.getItemBySlot(slot);
			if (worn.getItem() instanceof ElectricItem piece && piece.spec().providesEnergy() && piece.spec().tier() >= item.spec().tier()) {
				int room = charge(stack, Integer.MAX_VALUE, Integer.MAX_VALUE, true, true);
				int given = discharge(worn, room, Integer.MAX_VALUE, true, false);
				if (given > 0) {
					charge(stack, given, Integer.MAX_VALUE, true, false);
					changed = true;
				}
			}
		}
		if (changed) {
			player.getInventory().setChanged();
		}
	}

	/** A single stack of {@code item}, full when it is electric. */
	public static ItemStack charged(Item item) {
		ItemStack stack = new ItemStack(item);
		charge(stack, Integer.MAX_VALUE, Integer.MAX_VALUE, true, false);
		return stack;
	}

	/**
	 * Lists each item in the mod's creative tab as a full stack followed by an empty one, in place
	 * of {@link CoreCreativeTab#add} for an electric item.
	 */
	public static void addToCreativeTab(CoreCreativeTab.Tab tab, Item... items) {
		CoreCreativeTab.add(tab, items);
		CreativeModeTabEvents.modifyOutputEvent(CoreCreativeTab.key(tab)).register(output -> {
			for (Item item : items) {
				output.insertBefore(item, charged(item));
			}
		});
	}

	/**
	 * The bar shows on every electric stack except an empty one that stacks, as the original's
	 * empty RE battery had none.
	 */
	public static boolean barVisible(ItemStack stack) {
		return isElectric(stack) && (charge(stack) > 0 || stack.getMaxStackSize() == 1);
	}

	/** Charge over max charge, in the game's bar width, rounded as the durability bar. */
	public static int barWidth(ItemStack stack) {
		return Math.clamp(Math.round(Item.MAX_BAR_WIDTH * fill(stack)), 0, Item.MAX_BAR_WIDTH);
	}

	/** The durability bar's colours: green full, red empty. */
	public static int barColor(ItemStack stack) {
		return Mth.hsvToRgb(Math.max(0.0F, fill(stack)) / 3.0F, 1.0F, 1.0F);
	}

	private static float fill(ItemStack stack) {
		if (!(stack.getItem() instanceof ElectricItem item) || item.spec().maxCharge() <= 0) {
			return 0.0F;
		}
		return (float) charge(stack) / item.spec().maxCharge();
	}

	/**
	 * Writes the charge; at 0 the component goes away, and a stack that stacks is kept at one while
	 * charged. The stack size goes back to the item's own value rather than being removed: removing
	 * a component the item has by default marks it as removed on the stack, which would neither
	 * stack nor merge with a fresh one.
	 */
	private static void write(ItemStack stack, int charge) {
		int stackSize = stack.getItem().getDefaultMaxStackSize();
		if (charge > 0) {
			stack.set(CHARGE, charge);
			if (stackSize > 1) {
				stack.set(DataComponents.MAX_STACK_SIZE, 1);
			}
		} else {
			stack.remove(CHARGE);
			if (stackSize > 1) {
				stack.set(DataComponents.MAX_STACK_SIZE, stackSize);
			}
		}
	}
}
