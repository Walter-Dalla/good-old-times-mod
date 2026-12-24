package com.goodoldtimes.ic2;

import java.util.List;
import java.util.OptionalDouble;

import com.goodoldtimes.ic2.item.ElectricSpec;
import com.goodoldtimes.ic2.item.SaberRule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import org.jspecify.annotations.Nullable;

/**
 * The nano saber ({@code docs/modpack/industrialcraft-2-ferramentas.md} § Sabre nano). One item,
 * on or off by the {@link Ic2Tools#SABER_ACTIVE} component (absent = off). Right-click turns it
 * off, or on when it holds some charge. On, it hits for {@link SaberRule#DAMAGE_ON}, digs at
 * {@link SaberRule#SPEED_ON} every block a hand can harvest and cobweb, and pays for each hit, each
 * block and for being carried; a drain it cannot pay turns it off. Off, it hits for
 * {@link SaberRule#DAMAGE_OFF} and spends nothing.
 */
public class NanoSaberItem extends Item implements ElectricItem {
	private static final ElectricSpec SPEC = new ElectricSpec(SaberRule.CAPACITY, SaberRule.LIMIT, SaberRule.TIER, false);
	/**
	 * Whether a hit of the active saber destroys every nano piece the hit player wears, whatever
	 * its charge, as 1.95b did (30 points of damage on a piece of 27). False leaves the pieces be.
	 */
	public static final boolean HIT_BREAKS_NANO_PIECES = true;
	/** Worn pieces in the order the original walks them: feet first. */
	private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD);

	public NanoSaberItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public ElectricSpec spec() {
		return SPEC;
	}

	public static boolean isActive(ItemStack stack) {
		return stack.getOrDefault(Ic2Tools.SABER_ACTIVE, false);
	}

	/** On writes the component, off removes it, so the item model only has to ask whether it is there. */
	public static void setActive(ItemStack stack, boolean active) {
		if (active) {
			stack.set(Ic2Tools.SABER_ACTIVE, true);
		} else {
			stack.remove(Ic2Tools.SABER_ACTIVE);
		}
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (isActive(stack)) {
			setActive(stack, false);
			return InteractionResult.SUCCESS;
		}
		if (!SaberRule.canTurnOn(Ic2Electric.charge(stack))) {
			return InteractionResult.PASS;
		}
		setActive(stack, true);
		Ic2Sounds.play(level, player, Ic2Sounds.NANOSABRE_POWERUP);
		return InteractionResult.SUCCESS;
	}

	/**
	 * On, the saber's speed on cobweb and on every block a hand harvests (in 1.2.5 the speed of a
	 * tool did not count on a block the player could not harvest); 1 otherwise.
	 */
	@Override
	public float getDestroySpeed(ItemStack stack, BlockState state) {
		if (isActive(stack) && (state.is(Blocks.COBWEB) || !state.requiresCorrectToolForDrops())) {
			return SaberRule.SPEED_ON;
		}
		return 1.0F;
	}

	@Override
	public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
		return state.is(Blocks.COBWEB);
	}

	/**
	 * What a full hit of {@code player} deals with a saber on in the main hand under Weakness, 0 when
	 * none happens; empty when the saber is off, another item is held or there is no Weakness. The
	 * damage mixin on {@code Player} puts it in place of the attack damage attribute, which the game's
	 * Weakness brings to 0 before the saber's bonus is added.
	 */
	public static OptionalDouble weakenedHit(Player player) {
		ItemStack weapon = player.getMainHandItem();
		MobEffectInstance weakness = player.getEffect(MobEffects.WEAKNESS);
		if (weakness == null || !weapon.is(Ic2Tools.NANO_SABER) || !isActive(weapon)) {
			return OptionalDouble.empty();
		}
		return OptionalDouble.of(SaberRule.weakened(weakness.getAmplifier(), strengthOf(player)));
	}

	/** What the player's Strength effect adds to the attack damage. */
	private static double strengthOf(Player player) {
		MobEffectInstance strength = player.getEffect(MobEffects.STRENGTH);
		if (strength == null) {
			return 0;
		}
		double[] amount = new double[1];
		strength.getEffect().value().createModifiers(strength.getAmplifier(), (attribute, modifier) -> {
			if (attribute.is(Attributes.ATTACK_DAMAGE)) {
				amount[0] += modifier.amount();
			}
		});
		return amount[0];
	}

	/**
	 * On, adds what the on damage has above the off one, in the proportion of the attack strength; Strength
	 * is not multiplied. Nothing for a player with Weakness: {@link #weakenedHit} is already the whole hit.
	 */
	@Override
	public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
		ItemStack weapon = source.getWeaponItem();
		if (weapon == null || !weapon.is(this) || !isActive(weapon)) {
			return 0.0F;
		}
		if (source.getEntity() instanceof Player player && weakenedHit(player).isPresent()) {
			return 0.0F;
		}
		return (SaberRule.DAMAGE_ON - SaberRule.DAMAGE_OFF) * ChainsawItem.attackScale(damage, source);
	}

	/** On: a hit player loses its nano pieces, then the drains of the hit are paid one by one. */
	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (!isActive(stack) || attacker.level().isClientSide()) {
			return;
		}
		Ic2Sounds.play(attacker.level(), attacker, Ic2Sounds.NANOSABRE_SWING);
		int pieces = target instanceof Player enemy ? hitNanoPieces(enemy) : 0;
		Player player = attacker instanceof Player holder ? holder : null;
		for (int cost : SaberRule.hitDrains(pieces)) {
			drain(stack, cost, player);
		}
	}

	/**
	 * Counts the nano pieces {@code enemy} wears and, while {@link #HIT_BREAKS_NANO_PIECES}, takes
	 * each one away.
	 */
	public static int hitNanoPieces(Player enemy) {
		int pieces = 0;
		for (EquipmentSlot slot : ARMOR) {
			if (isNanoPiece(enemy.getItemBySlot(slot))) {
				pieces++;
				if (HIT_BREAKS_NANO_PIECES) {
					enemy.setItemSlot(slot, ItemStack.EMPTY);
				}
			}
		}
		return pieces;
	}

	private static boolean isNanoPiece(ItemStack stack) {
		return stack.is(Ic2Armor.NANO_HELMET) || stack.is(Ic2Armor.NANO_CHESTPLATE) || stack.is(Ic2Armor.NANO_LEGGINGS)
				|| stack.is(Ic2Armor.NANO_BOOTS);
	}

	@Override
	public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
		if (isActive(stack) && !level.isClientSide()) {
			Ic2Sounds.play(level, miner, Ic2Sounds.NANOSABRE_SWING);
			drain(stack, SaberRule.EU_PER_BLOCK, miner instanceof Player player ? player : null);
		}
		return true;
	}

	/** On and carried by a player: the drain due this tick for the inventory slot it is in. */
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
		if (!isActive(stack) || !(entity instanceof Player player)) {
			return;
		}
		int cost = SaberRule.carryCost(player.tickCount, slotOf(player.getInventory(), stack));
		if (cost > 0) {
			drain(stack, cost, player);
		}
	}

	/** The main inventory slot holding this very stack; one past the hotbar when it is elsewhere (the off hand). */
	private static int slotOf(Inventory inventory, ItemStack stack) {
		NonNullList<ItemStack> items = inventory.getNonEquipmentItems();
		for (int i = 0; i < items.size(); i++) {
			if (items.get(i) == stack) {
				return i;
			}
		}
		return SaberRule.HOTBAR_SLOTS;
	}

	/** Pays {@code cost} or turns the saber off. */
	private static void drain(ItemStack stack, int cost, @Nullable Player player) {
		if (!Ic2Electric.use(stack, cost, player)) {
			setActive(stack, false);
		}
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
