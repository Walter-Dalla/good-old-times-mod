package com.goodoldtimes.wirelessredstone;

import com.goodoldtimes.wirelessredstone.ether.Ether;
import com.goodoldtimes.wirelessredstone.ether.TrackerRule;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The tracker in the hand ({@code docs/modpack/wireless-redstone.md}, section "Rastreador e REP no mundo"):
 * thrown when it has a frequency, tuned when the player sneaks.
 */
public class TrackerItem extends Item {
	public TrackerItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isShiftKeyDown()) {
			if (player instanceof ServerPlayer tuner) {
				FrequencyPayloads.open(tuner, hand);
			}
			return InteractionResult.CONSUME;
		}
		int frequency = WirelessFrequency.of(stack);
		if (!TrackerRule.isThrown(frequency)) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			stack.consume(1, player);
			playThrow(server, player);
			TrackerEntity.throwFrom(server, player, frequency);
		}
		return InteractionResult.CONSUME;
	}

	/** The sound of both thrown devices: the bow's, low. */
	static void playThrow(ServerLevel level, Player player) {
		RandomSource random = level.getRandom();
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.5F,
				0.4F / (random.nextFloat() * 0.4F + 0.8F));
	}

	/** With a frequency, the name ends in its number. */
	@Override
	public Component getName(ItemStack stack) {
		int frequency = WirelessFrequency.of(stack);
		return frequency == Ether.NO_FREQUENCY ? super.getName(stack) : Component.translatable(getDescriptionId() + ".tuned", frequency);
	}
}
