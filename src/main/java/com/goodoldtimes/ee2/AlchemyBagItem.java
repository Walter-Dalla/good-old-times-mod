package com.goodoldtimes.ee2;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * An alchemy bag of one colour ({@code docs/modpack/equivalent-exchange-2-armazenamento.md} § Bolsa alquímica): opens
 * the content its player has for that colour ({@link AlchemyBagState}). The item itself holds nothing.
 */
public class AlchemyBagItem extends Item implements Ee2KeyItem {
	private final DyeColor colour;

	public AlchemyBagItem(Properties properties, DyeColor colour) {
		super(properties);
		this.colour = colour;
	}

	public DyeColor colour() {
		return colour;
	}

	/** Also what a click on a block that does nothing itself comes to. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer opener) {
			open(player.getItemInHand(hand), opener);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void onExtra(ItemStack stack, ServerLevel level, ServerPlayer player) {
		open(stack, player);
	}

	private void open(ItemStack bag, ServerPlayer player) {
		Container content = AlchemyBagState.of(player.level().getServer()).container(player.getUUID(), colour);
		player.openMenu(new SimpleMenuProvider((containerId, inventory, opener) -> new AlchemicalStorageMenu(containerId, inventory, content, this::mayUse),
				bag.getHoverName()));
	}

	/**
	 * Whether the open menu stays: while the player has a bag of the colour, on the cursor too. A dead player keeps it
	 * until the respawn, when the stack on the cursor falls into the world; closed before, the stack would go into the
	 * inventory that was already dropped and be lost.
	 */
	private boolean mayUse(Player player) {
		return player.isDeadOrDying() || isOfThisColour(player.containerMenu.getCarried()) || player.getInventory().contains(this::isOfThisColour);
	}

	private boolean isOfThisColour(ItemStack stack) {
		return stack.getItem() instanceof AlchemyBagItem bag && bag.colour == colour;
	}
}
