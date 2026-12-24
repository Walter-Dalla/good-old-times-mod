package com.goodoldtimes.forestry;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The habitat locator: used, it opens its screen. Its needle points at its {@link ForestryApiary#HABITAT_TARGET}. */
final class HabitatLocatorItem extends Item {
	HabitatLocatorItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide()) {
			player.openMenu(new SimpleMenuProvider(
					(containerId, inventory, opener) -> HabitatLocatorMenu.server(containerId, inventory, hand),
					Component.translatable(getDescriptionId())));
		}
		return InteractionResult.SUCCESS;
	}
}
