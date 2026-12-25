package com.goodoldtimes.ee2.device;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;
import com.goodoldtimes.ee2.power.FuelMeter;
import com.goodoldtimes.ee2.power.PowerPayer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

/**
 * The body stone feeds, the soul stone heals and the life stone does both
 * ({@code docs/modpack/equivalent-exchange-2-dispositivos.md}, Pedras do corpo, da alma e da vida): used, with the release
 * key, or by itself on the hotbar while it is switched on.
 */
public class StoneItem extends Item implements Ee2HotbarItem {
	/** Ticks a stone stays on before it renews itself, for nothing. */
	static final int FREE_TICKS = 200;
	/** A stone that is on acts at one of this many ticks. */
	public static final int INTERVAL = 10;
	/** From this food level on a stone does not feed. */
	private static final int FED = 19;
	private static final int HEALED_BY_HAND = 2;
	private static final int HEALED_BY_ITSELF = 1;

	/** The soul and life stones hit for 2 less than nothing, against the 1 of a bare hand: a blow with them does nothing. */
	public static final ItemAttributeModifiers HARMLESS = ItemAttributeModifiers.builder()
			.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, -3.0, AttributeModifier.Operation.ADD_VALUE),
					EquipmentSlotGroup.MAINHAND, ItemAttributeModifiers.Display.hidden())
			.build();

	private final boolean feeds;
	private final boolean heals;
	/** Ticks counted by the stones of this kind of each player, below {@link #INTERVAL}. */
	private final Map<UUID, Integer> counted = new HashMap<>();

	public StoneItem(Item.Properties properties, boolean feeds, boolean heals) {
		super(properties);
		this.feeds = feeds;
		this.heals = heals;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
			byHand(player.getItemInHand(hand), server, serverPlayer);
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public void onRelease(ItemStack stack, ServerLevel level, ServerPlayer player) {
		byHand(stack, level, player);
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
		PowerPayer.setDuration(player, this, FREE_TICKS);
	}

	/** The body and the soul stone count only the ticks in which they are needed, the life stone every one. */
	@Override
	public void active(ItemStack stack, ServerLevel level, ServerPlayer player) {
		if (feeds && heals) {
			if (count(player)) {
				// Two turns: with both short, each is served twice.
				if (hungry(player)) {
					serve(stack, level, player, HEALED_BY_ITSELF);
				}
				if (hurt(player)) {
					serve(stack, level, player, HEALED_BY_ITSELF);
				}
			}
		} else if ((feeds ? hungry(player) : hurt(player)) && count(player)) {
			serve(stack, level, player, HEALED_BY_ITSELF);
		}
	}

	private boolean count(ServerPlayer player) {
		return counted.merge(player.getUUID(), 1, (ticks, one) -> (ticks + one) % INTERVAL) == 0;
	}

	/** The sound comes also when there is nothing to do. */
	private void byHand(ItemStack stack, ServerLevel level, ServerPlayer player) {
		DeviceSupport.play(level, player, Ee2Sounds.HEAL, 1.0F);
		serve(stack, level, player, HEALED_BY_HAND);
	}

	/** Feeds, then heals, each only when it is short and paid by itself. */
	private void serve(ItemStack stack, ServerLevel level, ServerPlayer player, int health) {
		if (feeds && hungry(player) && pay(stack, player)) {
			player.getFoodData().eat(1, 1.0F);
		}
		if (heals && hurt(player) && pay(stack, player)) {
			player.heal(health);
			if (feeds) {
				DeviceSupport.play(level, player, Ee2Sounds.HEAL, 1.0F);
			}
		}
	}

	private static boolean hungry(ServerPlayer player) {
		return player.getFoodData().getFoodLevel() < FED;
	}

	private static boolean hurt(ServerPlayer player) {
		return player.getHealth() < player.getMaxHealth();
	}

	private static boolean pay(ItemStack stack, ServerPlayer player) {
		FuelMeter.Paid paid = FuelMeter.stoneUse(PowerPayer.fuel(stack), () -> PowerPayer.buyReagent(player));
		PowerPayer.setFuel(stack, paid.balance());
		return paid.paid();
	}
}
