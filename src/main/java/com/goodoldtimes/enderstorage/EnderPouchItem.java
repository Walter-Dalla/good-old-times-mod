package com.goodoldtimes.enderstorage;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The ender pouch ({@code docs/modpack/enderstorage.md} § Bolsa): one to a stack, with a frequency
 * like the chest's. Used on an ender chest it takes that chest's frequency; used anywhere else it
 * opens its frequency's inventory from wherever the player is.
 */
public class EnderPouchItem extends Item {
	public EnderPouchItem(Properties properties) {
		super(properties);
	}

	/** Reached when the player sneaks; standing, {@link EnderChestBlock#useItemOn} calls {@link #takeFrequency} first. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		return takeFrequency(context.getItemInHand(), context.getLevel(), context.getClickedPos());
	}

	/**
	 * The pouch {@code stack} takes the frequency of the ender chest at {@code pos}; {@code PASS}
	 * when there is no ender chest there, so the click goes on to {@link #use}.
	 */
	static InteractionResult takeFrequency(ItemStack stack, Level level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof EnderChestBlockEntity chest)) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			stack.set(EnderStorage.FREQUENCY, chest.frequency());
		}
		return InteractionResult.SUCCESS;
	}

	/** Opens the pouch's frequency in the three-row chest screen, with no title, as the chest does. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel server) {
			int frequency = player.getItemInHand(hand).getOrDefault(EnderStorage.FREQUENCY, 0);
			EnderInventory inventory = EnderStorageState.get(server.getServer()).inventory(frequency);
			player.openMenu(new SimpleMenuProvider((containerId, playerInventory, opener) -> ChestMenu.threeRows(containerId, playerInventory, inventory),
					Component.empty()));
		}
		return InteractionResult.SUCCESS;
	}
}
