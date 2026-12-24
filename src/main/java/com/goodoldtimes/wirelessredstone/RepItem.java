package com.goodoldtimes.wirelessredstone;

import java.util.Optional;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.wirelessredstone.ether.RepRule;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseCooldown;
import net.minecraft.world.level.Level;

/**
 * The redstone ether pulse in the hand ({@code docs/modpack/wireless-redstone.md}, section "Rastreador e
 * REP no mundo"): thrown, or, with one of the player's in the air, set off there. {@link RepRule} decides.
 */
public class RepItem extends Item {
	/**
	 * The cooldown of the throw. It is not the item's own: the game refuses every use of an item on
	 * cooldown, and the one in the air must go off inside the {@link RepRule#THROW_DELAY}.
	 */
	private static final Identifier THROW = GoodOldTimes.id("rep_throw");

	public RepItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!(level instanceof ServerLevel server)) {
			return InteractionResult.CONSUME;
		}
		RepEntity flying = RepEntity.thrownBy(server, player);
		switch (RepRule.use(flying != null, isThrowOnCooldown(player) ? 1 : 0)) {
			case DETONATE -> flying.detonate();
			case THROW -> {
				player.getItemInHand(hand).consume(1, player);
				TrackerItem.playThrow(server, player);
				RepEntity.throwFrom(server, player);
				player.getCooldowns().addCooldown(THROW, RepRule.THROW_DELAY);
			}
			case NOTHING -> {
			}
		}
		return InteractionResult.CONSUME;
	}

	/** The game only answers for a stack, so one that belongs to the cooldown of the throw is asked about. */
	private static boolean isThrowOnCooldown(Player player) {
		ItemStack asked = new ItemStack(WirelessEntities.REP);
		asked.set(DataComponents.USE_COOLDOWN, new UseCooldown(1.0F, Optional.of(THROW)));
		return player.getCooldowns().isOnCooldown(asked);
	}
}
