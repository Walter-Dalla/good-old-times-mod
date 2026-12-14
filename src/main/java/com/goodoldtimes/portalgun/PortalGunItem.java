package com.goodoldtimes.portalgun;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.portalgun.rule.ChannelKey;
import com.goodoldtimes.portalgun.rule.GunRule;
import com.goodoldtimes.portalgun.rule.PortalChannel;
import com.goodoldtimes.portalgun.rule.PortalColour;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The portal gun ({@code docs/modpack/portal-gun.md}, section Arma). What kind of gun it is lives in the
 * three components of {@link PortalGun}: its channel, whether it is single and the colour it fired
 * last.
 */
public class PortalGunItem extends Item {
	public PortalGunItem(Item.Properties properties) {
		super(properties);
	}

	/** The stack's channel; {@link PortalChannel#DEF} when it has none. */
	public static PortalChannel channel(ItemStack stack) {
		return stack.getOrDefault(PortalGun.CHANNEL, PortalChannel.DEF);
	}

	/** Whether the stack fires one colour only; {@link GunRule.Single#NONE} when it has no value. */
	public static GunRule.Single single(ItemStack stack) {
		return stack.getOrDefault(PortalGun.SINGLE, GunRule.Single.NONE);
	}

	/** The colour the stack fired last; blue when it has none. */
	public static PortalColour last(ItemStack stack) {
		return stack.getOrDefault(PortalGun.LAST, PortalColour.BLUE);
	}

	/** The pair the stack's shots belong to when {@code player} fires it: the name counts only for {@link PortalChannel#SELF}. */
	public static ChannelKey key(ItemStack stack, Player player) {
		return ChannelKey.of(channel(stack), player.getName().getString());
	}

	/**
	 * On the server, for a player: the first single blue gun and the first single orange gun of
	 * the main inventory merge into a plain gun in the lower of the two slots, the other slot
	 * emptied ({@link GunRule#merge}). It runs whatever item the player holds.
	 */
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (owner instanceof Player player) {
			mergeSingles(player.getInventory().getNonEquipmentItems());
		}
	}

	/** The merge of {@link GunRule#merge} over {@code items}, in place. */
	static void mergeSingles(List<ItemStack> items) {
		List<GunRule.Single> kinds = new ArrayList<>(items.size());
		for (ItemStack item : items) {
			kinds.add(item.getItem() instanceof PortalGunItem ? single(item) : null);
		}
		GunRule.merge(kinds).ifPresent(merge -> {
			ItemStack merged = new ItemStack(PortalGun.PORTAL_GUN);
			merged.set(PortalGun.CHANNEL, GunRule.MERGED_CHANNEL);
			merged.set(PortalGun.SINGLE, GunRule.Single.NONE);
			merged.set(PortalGun.LAST, GunRule.MERGED_LAST);
			items.set(merge.keep(), merged);
			items.set(merge.empty(), ItemStack.EMPTY);
		});
	}

	/** A change of the gun's components never replays the equip animation, as in the original. */
	@Override
	public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
		return false;
	}
}
