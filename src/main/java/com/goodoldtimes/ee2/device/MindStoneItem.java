package com.goodoldtimes.ee2.device;

import java.util.function.UnaryOperator;

import com.goodoldtimes.ee2.Ee2Devices;
import com.goodoldtimes.ee2.device.MindStoneRule.State;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;
import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The mind stone: takes the player's experience while it is switched on, and gives back a level at each use. Rule:
 * {@link MindStoneRule}. What the player owes is kept by {@code ExperienceDebtMixin}.
 */
public class MindStoneItem extends Item implements Ee2HotbarItem {
	public MindStoneItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer server) {
			change(player.getItemInHand(hand), server, MindStoneRule::giveBack);
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public void onToggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
		DeviceSupport.toggle(stack, level, player);
	}

	@Override
	public boolean hasDuration() {
		return true;
	}

	@Override
	public void renew(ItemStack stack, ServerPlayer player) {
		PowerPayer.setDuration(player, this, StoneItem.FREE_TICKS);
	}

	@Override
	public void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
		change(stack, player, MindStoneRule::store);
	}

	/** The total the game keeps for the score is left alone, as in the original. */
	private static void change(ItemStack stack, ServerPlayer player, UnaryOperator<State> rule) {
		State before = new State(player.experienceLevel, player.experienceProgress, stack.getOrDefault(Ee2Devices.STORED_EXPERIENCE, 0L));
		State after = rule.apply(before);
		if (after.equals(before)) {
			return;
		}
		player.experienceLevel = after.level();
		player.experienceProgress = after.progress();
		if (after.stored() > 0) {
			stack.set(Ee2Devices.STORED_EXPERIENCE, after.stored());
		} else {
			stack.remove(Ee2Devices.STORED_EXPERIENCE);
		}
		// The game itself only sends the bar when the total changes.
		player.connection.send(new ClientboundSetExperiencePacket(after.progress(), player.totalExperience, after.level()));
	}
}
