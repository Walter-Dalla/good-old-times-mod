package com.goodoldtimes.ee2;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The transmutation tablet in the hand ({@code docs/modpack/equivalent-exchange-2-mesa.md} § Mesa portátil): used, or
 * with the extra key, it opens the same screen as the block, over the same state of the player.
 */
public class PortableTabletItem extends Item implements Ee2KeyItem {
	public PortableTabletItem(Item.Properties properties) {
		super(properties);
	}

	/** Also reached by a click on a block that does nothing itself. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer server) {
			TransmutationMenu.openPortable(server);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		TransmutationMenu.openPortable(player);
	}
}
