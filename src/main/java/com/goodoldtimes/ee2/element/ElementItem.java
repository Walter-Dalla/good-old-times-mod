package com.goodoldtimes.ee2.element;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ee2.Ee2Components;
import com.goodoldtimes.ee2.Ee2Power;
import com.goodoldtimes.ee2.Ee2Sounds;
import com.goodoldtimes.ee2.area.AreaBinding;
import com.goodoldtimes.ee2.area.Shape.Cell;
import com.goodoldtimes.ee2.charge.ChargeRule;
import com.goodoldtimes.ee2.power.Ee2HotbarItem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** What the catalysts, the lenses, the amulets and the elemental rings share: the charge with its bar, the switch and the sounds. */
public abstract class ElementItem extends Item implements Ee2HotbarItem {
	/** What a key, a use or a tick writes on the stack. */
	private static final List<DataComponentType<?>> WORK = List.of(Ee2Components.CHARGE, Ee2Components.CHARGE_GOAL, Ee2Components.CHARGE_TICKS,
			Ee2Components.FUEL, Ee2Components.ACTIVE, ElementComponents.READY, ElementComponents.PUSHING);

	private final int maxCharge;

	protected ElementItem(Item.Properties properties, int maxCharge) {
		super(properties);
		this.maxCharge = maxCharge;
	}

	@Override
	public int maxCharge() {
		return maxCharge;
	}

	protected int charge(ItemStack stack) {
		return Math.min(ChargeRule.level(stack), maxCharge);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
			useInAir(player.getItemInHand(hand), server, serverPlayer);
		}
		// The arm is swung by the server, by the items that do it.
		return InteractionResult.CONSUME;
	}

	/** The use button with no block in reach, or on one the item refused. */
	protected void useInAir(ItemStack stack, ServerLevel level, ServerPlayer player) {
	}

	/** Switches the item on or off, with the sound of each. */
	protected static void toggle(ItemStack stack, ServerLevel level, ServerPlayer player) {
		boolean on = !isOn(stack);
		if (on) {
			stack.set(Ee2Components.ACTIVE, true);
		} else {
			stack.remove(Ee2Components.ACTIVE);
		}
		switchSound(level, player, on);
	}

	protected static void switchSound(ServerLevel level, ServerPlayer player, boolean on) {
		sound(level, player, on ? Ee2Sounds.HEAL : Ee2Sounds.BREAK, 0.8F, 1.0F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
	}

	public static boolean isOn(ItemStack stack) {
		return stack.getOrDefault(Ee2Components.ACTIVE, false);
	}

	protected static void sound(ServerLevel level, ServerPlayer player, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
	}

	protected static void swing(ItemStack stack, ServerPlayer player) {
		player.swing(InteractionHand.MAIN_HAND, stack.getInteractAnimation(), true);
	}

	/** The block of the player's head, the middle of every area of these items. */
	protected static BlockPos head(Player player) {
		return AreaBinding.pos(Cell.head(player.getX(), player.getY(), player.getZ()));
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (owner instanceof ServerPlayer player) {
			Ee2Power.play(level, player, ChargeRule.tickStack(stack, maxCharge));
		}
	}

	/** Not {@code matchesIgnoringComponents}: the game says no there when one of the stacks lacks an ignored component. */
	private static boolean sameButForItsWork(ItemStack before, ItemStack after) {
		return ItemStack.matches(withoutItsWork(before), withoutItsWork(after));
	}

	private static ItemStack withoutItsWork(ItemStack stack) {
		ItemStack bare = stack.copy();
		WORK.forEach(bare::remove);
		return bare;
	}

	/** An item in the hand does not bob while it works. */
	@Override
	public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack before, ItemStack after) {
		return !sameButForItsWork(before, after);
	}

	/** Nor does that interrupt the digging. */
	@Override
	public boolean allowContinuingBlockBreaking(Player player, ItemStack before, ItemStack after) {
		return sameButForItsWork(before, after);
	}

	/** The bar shows the charge, empty on an item without any. */
	@Override
	public boolean isBarVisible(ItemStack stack) {
		return maxCharge > 0;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(fill(stack) * Item.MAX_BAR_WIDTH);
	}

	/** The durability bar's colours: green full, red empty. */
	@Override
	public int getBarColor(ItemStack stack) {
		return Mth.hsvToRgb(fill(stack) / 3.0F, 1.0F, 1.0F);
	}

	private float fill(ItemStack stack) {
		return Math.min(ChargeRule.fill(ChargeRule.state(stack), maxCharge), 1.0F);
	}
}
