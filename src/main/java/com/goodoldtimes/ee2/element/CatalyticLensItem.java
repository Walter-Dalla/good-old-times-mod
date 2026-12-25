package com.goodoldtimes.ee2.element;

import com.goodoldtimes.ee2.Ee2Sounds;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The Catalytic Lens: a catalyst that digs up to 64 deep, and whose release key fires the shot of the Hyperkinetic Lens. */
public class CatalyticLensItem extends DestructionCatalystItem {
	public CatalyticLensItem(Item.Properties properties) {
		super(properties, 7);
	}

	@Override
	protected boolean clickSoundsWhileWaiting() {
		return false;
	}

	/** Neither waits for the tunnel nor makes it wait. */
	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		sound(level, player, Ee2Sounds.WALL, 1.0F, 1.0F);
		int charge = charge(stack);
		// 1, and one more from each of the charges 3, 5 and 7.
		HyperkinesisEntity.fire(level, player, (charge + 1) / 2, 1 + Math.max(0, charge - 1) / 2);
	}
}
