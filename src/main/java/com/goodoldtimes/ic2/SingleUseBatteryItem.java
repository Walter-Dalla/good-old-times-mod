package com.goodoldtimes.ic2;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The single-use battery: not electric. Used in the hand, it spreads {@link #ENERGY} EU over the
 * electric items of the hotbar as a tier-1 source ignoring the transfer limit, and one battery is
 * spent when any EU was taken ({@code docs/modpack/industrialcraft-2-itens.md} § Baterias). In a
 * discharge slot it is worth the same {@link #ENERGY}.
 */
public class SingleUseBatteryItem extends Item {
	/** EU one battery holds. */
	public static final int ENERGY = 1000;
	private static final int TIER = 1;

	public SingleUseBatteryItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		ItemStack batteries = player.getItemInHand(hand);
		Inventory inventory = player.getInventory();
		int energy = ENERGY;
		for (int slot = 0; slot < Inventory.SELECTION_SIZE && energy > 0; slot++) {
			ItemStack other = inventory.getItem(slot);
			if (other != batteries && Ic2Electric.isElectric(other)) {
				energy -= Ic2Electric.charge(other, energy, TIER, true, false);
			}
		}
		if (energy < ENERGY) {
			batteries.consume(1, player);
			inventory.setChanged();
		}
		return InteractionResult.SUCCESS;
	}
}
