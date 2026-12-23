package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import io.netty.buffer.ByteBuf;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import com.goodoldtimes.GoodOldTimes;
import com.goodoldtimes.ic2.item.ElectricSpec;
import com.goodoldtimes.ic2.item.JetpackRule;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The fuel jetpack ({@code docs/modpack/industrialcraft-2-armaduras.md} § Jetpacks): a chest piece
 * with no protection whose fuel is {@link #FUEL}, 0 to {@link JetpackRule#FUEL_CAPACITY}. Worn, each
 * server tick it reads the player's keys ({@link Ic2Keys}), switches the hover mode on jump + Mode
 * Switch ({@link #HOVER}) and, when the pack fires, spends its fuel and clears the fall distance.
 * The speed it gives is applied on the client that moves the player, from the same
 * {@link #flight} with the local keys. {@link Electric} is the electric jetpack.
 */
public class JetpackItem extends Item implements Ic2ArmorDamage.Absorbing {
	/** Fuel in the fuel jetpack, saved with it and sent to the client; absent = 0. */
	public static final DataComponentType<Integer> FUEL = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("jetpack_fuel"),
			DataComponentType.<Integer>builder()
					.persistent(Codec.intRange(0, JetpackRule.FUEL_CAPACITY))
					.networkSynchronized(ByteBufCodecs.VAR_INT)
					// The worn pack would replay its equip animation at every tick of flight.
					.ignoreSwapAnimation()
					.build());

	/**
	 * Hover mode and the ticks left before it can be switched again.
	 *
	 * @param enabled hover mode on
	 * @param timer   ticks before the next switch
	 */
	public record Hover(boolean enabled, int timer) {
		public static final Hover OFF = new Hover(false, 0);
		public static final Codec<Hover> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.BOOL.fieldOf("enabled").forGetter(Hover::enabled),
				Codec.intRange(0, JetpackRule.TOGGLE_TICKS).fieldOf("timer").forGetter(Hover::timer)).apply(instance, Hover::new));
		public static final StreamCodec<ByteBuf, Hover> STREAM_CODEC =
				StreamCodec.composite(ByteBufCodecs.BOOL, Hover::enabled, ByteBufCodecs.VAR_INT, Hover::timer, Hover::new);
	}

	/** The pack's hover mode and switch timer; absent = off, timer 0. */
	public static final DataComponentType<Hover> HOVER = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			GoodOldTimes.id("jetpack_hover"),
			DataComponentType.<Hover>builder()
					.persistent(Hover.CODEC)
					.networkSynchronized(Hover.STREAM_CODEC)
					.ignoreSwapAnimation()
					.build());

	public static final String HOVER_ENABLED_KEY = "message." + GoodOldTimes.MOD_ID + ".hover_mode_enabled";
	public static final String HOVER_DISABLED_KEY = "message." + GoodOldTimes.MOD_ID + ".hover_mode_disabled";

	public JetpackItem(Item.Properties properties) {
		super(properties);
	}

	/** Fuel in a fuel jetpack stack. */
	public static int fuel(ItemStack stack) {
		return stack.getOrDefault(FUEL, 0);
	}

	/** Writes the fuel, kept within 0 and the capacity; at 0 the component goes away. */
	public static void setFuel(ItemStack stack, int fuel) {
		int clamped = Math.clamp(fuel, 0, JetpackRule.FUEL_CAPACITY);
		if (clamped > 0) {
			stack.set(FUEL, clamped);
		} else {
			stack.remove(FUEL);
		}
	}

	/** A fuel jetpack with {@code fuel}. */
	public static ItemStack withFuel(Item item, int fuel) {
		ItemStack stack = new ItemStack(item);
		setFuel(stack, fuel);
		return stack;
	}

	/** The electric pack, which flies on EU. */
	public boolean electric() {
		return false;
	}

	/** Fuel or EU in the pack. */
	public int energy(ItemStack stack) {
		return fuel(stack);
	}

	/** Takes {@code amount} of fuel or EU from the pack. */
	protected void spend(ItemStack stack, int amount) {
		setFuel(stack, fuel(stack) - amount);
	}

	/** The highest flight height of this pack in {@code level}: the build height (the top, exclusive). */
	public int ceiling(Level level) {
		return JetpackRule.ceiling(level.getMaxY() + 1, electric());
	}

	/**
	 * One tick of flight for a player wearing {@code stack}, or null when the pack does not fire.
	 * The same call on both sides: the server spends and clears the fall, the player's client
	 * moves it.
	 *
	 * @param verticalSpeed the player's vertical speed as this side knows it
	 */
	public static JetpackRule.@Nullable Flight flight(Player player, ItemStack stack, boolean hover, double verticalSpeed) {
		if (!(stack.getItem() instanceof JetpackItem pack)) {
			return null;
		}
		boolean jump = Ic2Keys.isDown(player, Ic2Keys.Key.JUMP);
		if (!JetpackRule.fires(jump, hover, verticalSpeed)) {
			return null;
		}
		return JetpackRule.fly(pack.energy(stack), pack.electric(), hover, jump, Ic2Keys.isDown(player, Ic2Keys.Key.FORWARD),
				player.getY(), pack.ceiling(player.level()), verticalSpeed);
	}

	/** Whether the hover mode of the stack is on. */
	public static boolean hovering(ItemStack stack) {
		return stack.getOrDefault(HOVER, Hover.OFF).enabled();
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (slot != EquipmentSlot.CHEST || !(entity instanceof Player player)) {
			return;
		}
		Hover before = stack.getOrDefault(HOVER, Hover.OFF);
		JetpackRule.Toggle toggle = JetpackRule.toggle(before.enabled(), before.timer(),
				Ic2Keys.isDown(player, Ic2Keys.Key.JUMP), Ic2Keys.isDown(player, Ic2Keys.Key.MODE_SWITCH));
		Hover after = new Hover(toggle.hover(), toggle.timer());
		if (!after.equals(before)) {
			if (after.equals(Hover.OFF)) {
				stack.remove(HOVER);
			} else {
				stack.set(HOVER, after);
			}
		}
		if (toggle.toggled()) {
			player.sendSystemMessage(Component.translatable(toggle.hover() ? HOVER_ENABLED_KEY : HOVER_DISABLED_KEY));
		}

		JetpackRule.Flight flight = flight(player, stack, toggle.hover(), player.getKnownMovement().y);
		if (flight != null && flight.flew()) {
			spend(stack, flight.spent());
			player.resetFallDistance();
		}
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.clamp(Math.round(Item.MAX_BAR_WIDTH * fill(stack)), 0, Item.MAX_BAR_WIDTH);
	}

	/** The durability bar's colours: green full, red empty. */
	@Override
	public int getBarColor(ItemStack stack) {
		return Mth.hsvToRgb(Math.max(0.0F, fill(stack)) / 3.0F, 1.0F, 1.0F);
	}

	private static float fill(ItemStack stack) {
		return (float) fuel(stack) / JetpackRule.FUEL_CAPACITY;
	}

	/**
	 * The electric jetpack: the same pack on EU ({@link #SPEC}), with the electric numbers of
	 * {@link JetpackRule}. It gives no energy to other items.
	 */
	public static class Electric extends JetpackItem implements ElectricItem {
		/** 30000 EU, transfer limit 60, tier 1, gives no energy. */
		public static final ElectricSpec SPEC = new ElectricSpec(JetpackRule.ELECTRIC_CAPACITY, 60, 1, false);

		public Electric(Item.Properties properties) {
			super(properties);
		}

		@Override
		public ElectricSpec spec() {
			return SPEC;
		}

		@Override
		public boolean electric() {
			return true;
		}

		@Override
		public int energy(ItemStack stack) {
			return Ic2Electric.charge(stack);
		}

		/** Flight is paid past the transfer limit, as the pack's own use. */
		@Override
		protected void spend(ItemStack stack, int amount) {
			Ic2Electric.discharge(stack, amount, Integer.MAX_VALUE, true, false);
		}

		@Override
		public boolean isBarVisible(ItemStack stack) {
			return Ic2Electric.barVisible(stack);
		}

		@Override
		public int getBarWidth(ItemStack stack) {
			return Ic2Electric.barWidth(stack);
		}

		@Override
		public int getBarColor(ItemStack stack) {
			return Ic2Electric.barColor(stack);
		}
	}
}
