package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.item.ElectricSpec;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A rechargeable battery: the RE battery and the two crystals. Its bar shows the charge. Used in
 * the hand, a battery that {@code chargesHotbar} (the RE battery) shares its charge with the
 * electric items of the hotbar ({@code docs/modpack/industrialcraft-2-itens.md} § Baterias).
 */
public class BatteryItem extends Item implements ElectricItem {
	private final ElectricSpec spec;
	private final boolean chargesHotbar;

	public BatteryItem(Item.Properties properties, ElectricSpec spec, boolean chargesHotbar) {
		super(properties);
		this.spec = spec;
		this.chargesHotbar = chargesHotbar;
	}

	@Override
	public ElectricSpec spec() {
		return spec;
	}

	/**
	 * Offers up to twice the transfer limit to each electric item of the hotbar, in order, skipping
	 * itself; both ends refuse by tier, so only items of the battery's own tier take any. Stops at
	 * the first item that takes nothing.
	 */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack battery = player.getItemInHand(hand);
		if (!chargesHotbar || Ic2Electric.charge(battery) <= 0) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			Inventory inventory = player.getInventory();
			boolean moved = false;
			for (int slot = 0; slot < Inventory.SELECTION_SIZE; slot++) {
				ItemStack other = inventory.getItem(slot);
				if (other == battery || !(other.getItem() instanceof ElectricItem item)) {
					continue;
				}
				int itemTier = item.spec().tier();
				int offered = Ic2Electric.discharge(battery, 2 * spec.transferLimit(), itemTier, true, true);
				int taken = Ic2Electric.charge(other, offered, spec.tier(), true, false);
				Ic2Electric.discharge(battery, taken, itemTier, true, false);
				if (taken == 0) {
					break;
				}
				moved = true;
			}
			inventory.setChanged();
			if (moved) {
				Ic2Sounds.play(level, player, Ic2Sounds.BATTERY_USE);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return Ic2Electric.barVisible(stack);
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Ic2Electric.barWidth(stack);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return Ic2Electric.barColor(stack);
	}
}
