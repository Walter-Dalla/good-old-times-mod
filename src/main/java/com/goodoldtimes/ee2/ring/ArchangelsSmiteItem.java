package com.goodoldtimes.ee2.ring;

import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** The Archangel's Smite: arrows that seek their target, one at a click, ten at the attack button, one a tick while switched on. */
public class ArchangelsSmiteItem extends SwitchedItem {
	/** Ticks the free effect lasts before it is renewed; the arrows are paid one by one. */
	private static final int FREE_TICKS = 100;
	private static final int VOLLEY = 10;
	/** Klein star points for an arrow, or blocks of one kind. */
	private static final int PRICE = 14;
	private static final float BOW_VOLUME = 0.8F;
	private static final float LOW_PITCH = 0.8F;

	public ArchangelsSmiteItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public boolean hasDuration() {
		return true;
	}

	@Override
	public void renew(ItemStack stack, ServerPlayer player) {
		PowerPayer.setDuration(player, this, FREE_TICKS);
	}

	@Override
	public void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
		shoot(level, player, 1);
	}

	/** The bow sounds even when no arrow can be paid. */
	@Override
	public void onLeftClick(ItemStack stack, ServerLevel level, ServerPlayer player) {
		bow(level, player);
		shoot(level, player, VOLLEY);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
			bow(server, serverPlayer);
			shoot(server, serverPlayer, 1);
		}
		return InteractionResult.CONSUME;
	}

	/** The release key switches it as the toggle key does, with lower sounds. */
	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		playSwitch(level, player, flip(stack), LOW_PITCH);
	}

	private static void shoot(ServerLevel level, ServerPlayer player, int arrows) {
		for (int i = 0; i < arrows && pay(player); i++) {
			bow(level, player);
			GrimArrowEntity.shoot(level, player);
		}
	}

	private static boolean pay(ServerPlayer player) {
		return PowerPayer.payStar(player, PRICE) || PowerPayer.payItem(player, Items.ARROW, 1) || PowerPayer.payItem(player, Items.DIRT, PRICE)
				|| PowerPayer.payItem(player, Items.SAND, PRICE) || PowerPayer.payItem(player, Items.COBBLESTONE, PRICE);
	}

	private static void bow(ServerLevel level, ServerPlayer player) {
		play(level, player, SoundEvents.ARROW_SHOOT, BOW_VOLUME, drawnPitch(level.getRandom(), LOW_PITCH));
	}
}
