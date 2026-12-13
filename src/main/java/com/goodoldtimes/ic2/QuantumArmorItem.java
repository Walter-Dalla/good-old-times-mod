package com.goodoldtimes.ic2;

import org.jspecify.annotations.Nullable;

import com.goodoldtimes.ic2.item.ElectricSpec;
import com.goodoldtimes.ic2.item.QuantumRule;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.phys.Vec3;

/**
 * A piece of the quantum suit ({@code docs/modpack/industrialcraft-2-armaduras.md} § Traje
 * quântico): electric armour that, worn, does its piece's part of {@link QuantumRule} each server
 * tick, paid from its own charge past the transfer limit. The helmet gives air and food and
 * removes poison, the chestplate puts out fire, the leggings and the boots spend for the speed and
 * jumps they give and the boots soak falls. The speed itself is applied on the player's client
 * from the same {@link #leggings} and {@link #boots} calls with the local keys.
 */
public class QuantumArmorItem extends ElectricArmorItem {
	/** 1000000 EU, transfer limit 1000, tier 3, gives no energy. */
	public static final ElectricSpec SPEC = new ElectricSpec(1000000, 1000, 3, false);
	public static final double RATIO = 1.0;
	public static final double CHESTPLATE_RATIO = 1.1;
	public static final int EU_PER_DAMAGE = 30;
	/** The pack's setting: the leggings push while sprinting, not while Boost is held. */
	public static final boolean SPEED_ON_SPRINT = true;
	/**
	 * The advancement of a player whose worn helmet, after its tick, holds less than the cost of
	 * feeding while the player's food level is 0.
	 */
	public static final String STARVE_ADVANCEMENT = "starve_with_q_helmet";

	private final EquipmentSlot worn;

	public QuantumArmorItem(Item.Properties properties, ArmorType type) {
		super(properties, SPEC, slot(type), ratio(type), EU_PER_DAMAGE);
		this.worn = type.getSlot();
	}

	public static double ratio(ArmorType type) {
		return type == ArmorType.CHESTPLATE ? CHESTPLATE_RATIO : RATIO;
	}

	/**
	 * The leggings' push for a player wearing {@code stack}; the same call on both sides.
	 *
	 * @param movement the player's speed as this side knows it
	 */
	public static QuantumRule.Leggings leggings(Player player, ItemStack stack, QuantumRule.State state, Vec3 movement) {
		return QuantumRule.leggings(state, Ic2Electric.charge(stack), player.onGround(), player.isInWater(), movement.x, movement.z,
				player.isSprinting(), Ic2Keys.isDown(player, Ic2Keys.Key.BOOST), Ic2Keys.isDown(player, Ic2Keys.Key.JUMP), SPEED_ON_SPRINT);
	}

	/**
	 * The boots' tick for a player wearing {@code stack}; the same call on both sides.
	 *
	 * @param movement the player's speed as this side knows it
	 */
	public static QuantumRule.Boots boots(Player player, ItemStack stack, QuantumRule.State state, Vec3 movement) {
		return QuantumRule.boots(state, Ic2Electric.charge(stack), player.onGround(), player.isInWater(), movement.x, movement.y,
				movement.z, Ic2Keys.isDown(player, Ic2Keys.Key.JUMP), Ic2Keys.isDown(player, Ic2Keys.Key.BOOST), (float) player.fallDistance);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (slot != worn || !(entity instanceof Player player)) {
			return;
		}
		switch (worn) {
			case HEAD -> {
				QuantumRule.Helmet helmet = QuantumRule.helmet(Ic2Electric.charge(stack), player.getAirSupply(), player.getFoodData().getFoodLevel());
				if (helmet.air() != player.getAirSupply()) {
					player.setAirSupply(helmet.air());
				}
				if (helmet.feed()) {
					player.getFoodData().eat(QuantumRule.FOOD_POINTS, QuantumRule.FOOD_SATURATION_MODIFIER);
				}
				player.removeEffect(MobEffects.POISON);
				spend(stack, helmet.spent());
				if (!Ic2Electric.canUse(stack, QuantumRule.FOOD_COST) && player.getFoodData().getFoodLevel() == 0
						&& player instanceof ServerPlayer serverPlayer) {
					Ic2Advancements.award(serverPlayer, STARVE_ADVANCEMENT);
				}
			}
			case CHEST -> {
				if (QuantumRule.CHESTPLATE_PUTS_OUT_FIRE && player.isOnFire()) {
					player.clearFire();
				}
			}
			case LEGS -> spend(stack, leggings(player, stack, Ic2Quantum.state(player), player.getKnownMovement()).spent());
			case FEET -> {
				QuantumRule.State state = Ic2Quantum.state(player);
				boolean fullJump = state.jumpCharge() == 1.0F;
				QuantumRule.Boots boots = boots(player, stack, state, player.getKnownMovement());
				// A full jump charge spent this tick is the first tick of a boosted jump.
				if (fullJump && state.jumpCharge() < 1.0F) {
					Ic2Sounds.play(level, player, Ic2Sounds.QUANTUM_BOOTS);
				}
				if (boots.fallDistance() != (float) player.fallDistance) {
					player.fallDistance = boots.fallDistance();
				}
				spend(stack, boots.spent());
			}
			default -> {
			}
		}
	}

	private static void spend(ItemStack stack, int amount) {
		if (amount > 0) {
			Ic2Electric.discharge(stack, amount, Integer.MAX_VALUE, true, false);
		}
	}
}
